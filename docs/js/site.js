const GITHUB_URL = 'https://github.com/sayan21m/mess-wise';
const APK_URL = 'https://github.com/sayan21m/mess-wise/raw/main/app/release/MessWise.apk';
const SITE_URL = 'https://mess-wise.web.app';
const APP_VERSION = '1.0';
const APP_VERSION_CODE = 1;

function openGitHub() {
    window.open(GITHUB_URL, '_blank', 'noopener,noreferrer');
}

function downloadApk() {
    window.open(APK_URL, '_blank', 'noopener,noreferrer');
    const toast = document.getElementById('download-toast');
    if (toast) {
        toast.classList.add('is-visible');
        toast.style.opacity = '1';
        if (window.matchMedia('(min-width: 640px)').matches) {
            toast.style.transform = 'translate(-50%, 0)';
        } else {
            toast.style.transform = 'translateY(0)';
        }
        setTimeout(() => {
            toast.classList.remove('is-visible');
            toast.style.opacity = '0';
            if (window.matchMedia('(min-width: 640px)').matches) {
                toast.style.transform = 'translate(-50%, 16px)';
            } else {
                toast.style.transform = 'translateY(1rem)';
            }
        }, 3500);
    }
}

function initSiteNav() {
    const mobileBtn = document.getElementById('mobile-menu-btn');
    const mobileMenu = document.getElementById('mobile-menu');
    const mobileClose = document.getElementById('mobile-menu-close');
    const toggleMenu = (show) => {
        if (!mobileMenu) return;
        mobileMenu.style.opacity = show ? '1' : '0';
        mobileMenu.style.pointerEvents = show ? 'all' : 'none';
        document.body.style.overflow = show ? 'hidden' : 'auto';
    };
    if (mobileBtn) mobileBtn.addEventListener('click', () => toggleMenu(true));
    if (mobileClose) mobileClose.addEventListener('click', () => toggleMenu(false));
    document.querySelectorAll('.mobile-link').forEach(link =>
        link.addEventListener('click', () => toggleMenu(false))
    );

    const backToTop = document.getElementById('back-to-top');
    const scrollProgress = document.getElementById('scroll-progress');
    const siteNav = document.getElementById('site-nav');
    const navLinks = document.querySelectorAll('.nav-link[data-section]');
    const sections = [...navLinks].map(l => document.getElementById(l.dataset.section)).filter(Boolean);

    window.addEventListener('scroll', () => {
        const winScroll = document.documentElement.scrollTop;
        const height = document.documentElement.scrollHeight - document.documentElement.clientHeight;
        if (scrollProgress && height > 0) {
            scrollProgress.style.width = ((winScroll / height) * 100) + '%';
        }
        if (siteNav) {
            if (winScroll > 40) siteNav.classList.add('scrolled');
            else siteNav.classList.remove('scrolled');
        }
        if (backToTop) {
            if (winScroll > 400) {
                backToTop.style.opacity = '1';
                backToTop.style.pointerEvents = 'all';
                backToTop.style.transform = 'translateY(0)';
            } else {
                backToTop.style.opacity = '0';
                backToTop.style.pointerEvents = 'none';
                backToTop.style.transform = 'translateY(32px)';
            }
        }
        if (sections.length) {
            let current = sections[0]?.id;
            sections.forEach(section => {
                if (section.getBoundingClientRect().top <= 120) current = section.id;
            });
            navLinks.forEach(link => {
                link.classList.toggle('active', link.dataset.section === current);
            });
        }
    }, { passive: true });

    if (backToTop) {
        backToTop.addEventListener('click', () => window.scrollTo({ top: 0, behavior: 'smooth' }));
    }

    document.querySelectorAll('a[href^="#"]').forEach(anchor => {
        anchor.addEventListener('click', (e) => {
            const targetId = anchor.getAttribute('href');
            if (!targetId || targetId === '#') return;
            const target = document.querySelector(targetId);
            if (target) {
                e.preventDefault();
                target.scrollIntoView({ behavior: 'smooth', block: 'start' });
            }
        });
    });
}

// Recent Lucide releases dropped brand icons, so draw the GitHub mark ourselves.
const GITHUB_ICON_PATH = 'M12 .5C5.65.5.5 5.65.5 12c0 5.08 3.29 9.39 7.86 10.91.58.1.79-.25.79-.56v-2.17c-3.2.7-3.87-1.37-3.87-1.37-.52-1.33-1.28-1.69-1.28-1.69-1.04-.71.08-.7.08-.7 1.15.08 1.76 1.19 1.76 1.19 1.03 1.76 2.69 1.25 3.35.96.1-.75.4-1.25.73-1.54-2.55-.29-5.24-1.28-5.24-5.69 0-1.26.45-2.28 1.18-3.09-.12-.29-.51-1.46.11-3.05 0 0 .97-.31 3.17 1.18a11 11 0 0 1 5.78 0c2.2-1.49 3.17-1.18 3.17-1.18.62 1.59.23 2.76.11 3.05.74.81 1.18 1.83 1.18 3.09 0 4.42-2.69 5.39-5.25 5.68.41.36.78 1.06.78 2.14v3.17c0 .31.21.67.8.56A11.51 11.51 0 0 0 23.5 12C23.5 5.65 18.35.5 12 .5Z';

function renderGithubIcons() {
    document.querySelectorAll('i[data-lucide="github"]').forEach((el) => {
        const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
        svg.setAttribute('viewBox', '0 0 24 24');
        svg.setAttribute('fill', 'currentColor');
        svg.setAttribute('aria-hidden', 'true');
        svg.setAttribute('class', el.getAttribute('class') || '');
        const path = document.createElementNS('http://www.w3.org/2000/svg', 'path');
        path.setAttribute('d', GITHUB_ICON_PATH);
        svg.appendChild(path);
        el.replaceWith(svg);
    });
}

function initLucide() {
    renderGithubIcons();
    if (typeof lucide !== 'undefined') lucide.createIcons();
}

document.addEventListener('DOMContentLoaded', () => {
    initLucide();
    initSiteNav();
});
