package com.srtech.messwise.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.srtech.messwise.BuildConfig
import com.srtech.messwise.data.Api
import com.srtech.messwise.data.int
import com.srtech.messwise.data.str
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/** What GET /app/version says. */
data class UpdateInfo(
    val minVersionCode: Int,
    val latestVersionCode: Int,
    val apkUrl: String,
    val updateUrl: String,
    val message: String,
) {
    // Release builds only download over HTTPS. Debug builds may also use the local test server.
    val canDownload: Boolean
        get() = apkUrl.startsWith("https://") || (BuildConfig.DEBUG && apkUrl.startsWith("http://10.0.2.2"))
}

/** An update the user should be told about. */
data class UpdateOffer(val info: UpdateInfo, val forced: Boolean)

class UpdateException(message: String) : Exception(message)

/**
 * In-app APK updates without the Play Store: ask the backend for the latest version,
 * download the APK, check it is really this app at a newer version, then hand it to the
 * system installer. A version below `min_version_code` must update; anything below
 * `latest_version_code` is an optional update the user may skip.
 */
class AppUpdater(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val updateDir get() = File(context.cacheDir, "updates")
    private val apkFile get() = File(updateDir, APK_NAME)

    private val downloader = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    val currentVersionCode: Long
        get() = runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
        }.getOrDefault(0L)

    /** Returns the update to offer, or null when the app is current, the user skipped it, or the check failed. */
    suspend fun check(api: Api): UpdateOffer? {
        cleanUpInstalledApk()
        val json = runCatching { api.appVersion() }.getOrNull() ?: return null
        val latest = json.int("latest_version_code")
        val info = UpdateInfo(
            minVersionCode = minOf(json.int("min_version_code"), latest),
            latestVersionCode = latest,
            apkUrl = json.str("apk_url").orEmpty().trim(),
            updateUrl = json.str("update_url").orEmpty().trim(),
            message = json.str("update_message").orEmpty().trim(),
        )
        return offerFor(info)
    }

    fun offerFor(info: UpdateInfo): UpdateOffer? {
        val current = currentVersionCode
        return when {
            current < info.minVersionCode -> UpdateOffer(info, forced = true)
            current < info.latestVersionCode && prefs.getInt(KEY_SKIPPED, 0) != info.latestVersionCode ->
                UpdateOffer(info, forced = false)
            else -> null
        }
    }

    /** "Not now" for an optional update: do not ask again until a newer version appears. */
    fun skip(info: UpdateInfo) {
        prefs.edit().putInt(KEY_SKIPPED, info.latestVersionCode).apply()
    }

    /** Downloads the APK, reporting 0..1 progress (or -1 when the size is unknown). Returns the verified file. */
    suspend fun download(info: UpdateInfo, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        if (!info.canDownload) throw UpdateException("The update link is not available.")
        updateDir.mkdirs()
        val target = apkFile
        val partial = File(updateDir, "$APK_NAME.part")
        partial.delete()

        try {
            downloader.newCall(Request.Builder().url(info.apkUrl).build()).execute().use { response ->
                if (!response.isSuccessful) throw UpdateException("The download failed (${response.code}). Try again later.")
                val body = response.body ?: throw UpdateException("The download was empty.")
                val total = body.contentLength()
                var done = 0L
                body.byteStream().use { input ->
                    partial.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            done += read
                            onProgress(if (total > 0) done.toFloat() / total else -1f)
                        }
                    }
                }
            }
        } catch (error: IOException) {
            partial.delete()
            throw UpdateException("The download was interrupted. Check your connection and try again.")
        }

        target.delete()
        if (!partial.renameTo(target)) {
            partial.delete()
            throw UpdateException("Unable to save the update.")
        }
        verify(target, info)
        target
    }

    /** The file must be this app, at the version the server announced, before it reaches the installer. */
    private fun verify(file: File, info: UpdateInfo) {
        val archive = context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
        val code = archive?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) it.longVersionCode else @Suppress("DEPRECATION") it.versionCode.toLong()
        }
        val problem = when {
            archive == null -> "The downloaded file is not a valid app."
            archive.packageName != context.packageName -> "The downloaded file is not MessWise."
            code == null || code <= currentVersionCode -> "The downloaded file is not a newer version."
            code < info.latestVersionCode -> "The downloaded file is older than the announced update."
            else -> null
        }
        if (problem != null) {
            file.delete()
            throw UpdateException(problem)
        }
    }

    /** True when Android lets this app start the installer (the "install unknown apps" switch). */
    fun canInstall(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    /** Opens the system page where the user allows this app to install updates. */
    fun openInstallPermissionSettings() {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun install(file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /** A previously downloaded APK that is ready to install, if one is still valid. */
    fun pendingApk(info: UpdateInfo): File? = apkFile.takeIf { it.exists() }?.takeIf {
        runCatching { verify(it, info) }.isSuccess
    }

    /** Fallback when the APK cannot be downloaded in the app: open the update page. */
    fun openUpdatePage(info: UpdateInfo): Boolean {
        val url = info.updateUrl.ifBlank { info.apkUrl }
        if (!url.startsWith("https://")) return false
        return runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
    }

    /** Deletes a leftover download once the app has been updated to (or past) it. */
    private fun cleanUpInstalledApk() {
        val file = apkFile
        if (!file.exists()) return
        val archive = context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
        val code = archive?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) it.longVersionCode else @Suppress("DEPRECATION") it.versionCode.toLong()
        }
        if (code == null || code <= currentVersionCode) {
            file.delete()
            File(updateDir, "$APK_NAME.part").delete()
        }
    }

    private companion object {
        const val PREFS = "app_update"
        const val KEY_SKIPPED = "skipped_version_code"
        const val APK_NAME = "MessWise-update.apk"
    }
}
