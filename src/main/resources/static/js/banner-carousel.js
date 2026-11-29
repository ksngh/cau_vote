const bannerTrack = document.querySelector('.banner-track');
const bannerDots = [...document.querySelectorAll('.banner-dots button')];
const previousBanner = document.querySelector('.banner-prev');
const nextBanner = document.querySelector('.banner-next');
const reducedBannerMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
let currentBanner = 0;

function goToBanner(index) {
    bannerTrack.scrollTo({
        left: index * bannerTrack.clientWidth,
        behavior: reducedBannerMotion.matches ? 'instant' : 'smooth'
    });
}

bannerTrack.addEventListener('scroll', () => {
    const index = Math.min(bannerDots.length - 1, Math.round(bannerTrack.scrollLeft / bannerTrack.clientWidth));
    if (currentBanner === index) return;
    bannerDots[currentBanner].setAttribute('aria-current', 'false');
    currentBanner = index;
    bannerDots[currentBanner].setAttribute('aria-current', 'true');
    previousBanner.disabled = index === 0;
    nextBanner.disabled = index === bannerDots.length - 1;
}, { passive: true });

previousBanner.addEventListener('click', () => goToBanner(currentBanner - 1));
nextBanner.addEventListener('click', () => goToBanner(currentBanner + 1));
bannerDots.forEach((dot, index) => dot.addEventListener('click', () => goToBanner(index)));
