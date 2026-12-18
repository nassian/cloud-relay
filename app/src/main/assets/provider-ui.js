// Report provider UI state without observing video-frame DOM mutations or changing playback.
(() => {
    const service = '__SERVICE__';
    const domains = { BOOSTEROID: 'boosteroid.com', GEFORCE_NOW: 'geforcenow.com', XBOX_CLOUD_GAMING: 'xbox.com' };
    const domain = domains[service];
    if (window !== window.top || location.protocol !== 'https:' || !domain ||
        !(location.hostname === domain || location.hostname.endsWith('.' + domain)) ||
        window.relayReportPlayerUi) return;
    let published, timer;
    function visible(element) {
        if (!element) return false;
        const rect = element.getBoundingClientRect();
        if (!rect.width || !rect.height || rect.right <= 0 || rect.bottom <= 0 ||
            rect.left >= innerWidth || rect.top >= innerHeight) return false;
        for (let node = element; node; node = node.parentElement) {
            if (node.hidden || node.getAttribute('aria-hidden') === 'true') return false;
            const style = getComputedStyle(node);
            if (style.display === 'none' || style.visibility === 'hidden' || Number(style.opacity) === 0) return false;
        }
        return true;
    }
    function settingsPage() {
        if (service === 'BOOSTEROID') return /^\/profile(?:\/|$)/.test(location.pathname);
        if (service === 'GEFORCE_NOW') return /(?:^|\/)settings(?:\/|$|\?)/.test(location.hash.slice(1));
        return service === 'XBOX_CLOUD_GAMING' && /\/settings(?:\/|$)/.test(location.pathname);
    }
    function menuVisible() {
        try {
            if (service === 'BOOSTEROID' && typeof menu !== 'undefined' && menu.isVisible === true) return true;
        } catch (_) { /* A provider script can still be initializing its global menu. */ }
        if (settingsPage()) return true;
        return [...document.querySelectorAll('[role="dialog"], [role="menu"], [aria-modal="true"], dialog[open]')]
            .some(visible);
    }
    function report() {
        const playing = !document.hidden && [...document.querySelectorAll('video')].some(v =>
            v.srcObject && !v.paused && !v.ended && v.videoWidth && v.videoHeight &&
            v.srcObject.getVideoTracks?.().some(t => t.readyState === 'live'));
        const next = JSON.stringify({ playing, menuVisible: !document.hidden && menuVisible() });
        if (next === published) return;
        published = next;
        window.relayPlayerUi?.postMessage(next);
    }
    function start() {
        clearInterval(timer);
        report();
        if (!document.hidden) timer = setInterval(report, 500);
    }
    window.relayReportPlayerUi = report;
    window.relayPlayerSettingsPage = settingsPage;
    document.addEventListener('DOMContentLoaded', start, { once: true });
    document.addEventListener('visibilitychange', start);
    document.addEventListener('click', () => setTimeout(report, 0), true);
    window.addEventListener('hashchange', report);
    window.addEventListener('popstate', report);
    window.addEventListener('pageshow', start);
    window.addEventListener('pagehide', () => { clearInterval(timer); published = undefined; });
    start();
})();
