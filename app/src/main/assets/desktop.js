// Boosteroid chooses the session size from the desktop display at launch.
// The CSS viewport stays under WebView control so the menu remains usable.
(() => {
    if (location.pathname.startsWith('/auth/')) return;
    const player = location.pathname.startsWith('/static/streaming/');
    if (player) {
        // Keep the legacy desktop platform in sync with the browser's UA and UA-CH.
        Object.defineProperty(navigator, 'platform', { configurable: true, get: () => 'Linux x86_64' });
    }
    let width = __WIDTH__, height = __HEIGHT__;
    function fitPlayerViewport() {
        if (!player || !document.head) return;
        let viewport = document.querySelector('meta[name=viewport]');
        if (!viewport) {
            viewport = document.createElement('meta');
            viewport.name = 'viewport';
            document.head.append(viewport);
        }
        viewport.content = 'width=device-width, initial-scale=1, viewport-fit=cover';
    }
    window.relayDisplay = (w, h) => {
        if (width === w && height === h) return;
        width = w;
        height = h;
        fitPlayerViewport();
        window.dispatchEvent(new Event('resize'));
    };
    document.addEventListener('DOMContentLoaded', fitPlayerViewport, { once: true });
    for (const [key, read] of Object.entries({
        width: () => width, availWidth: () => width,
        height: () => height, availHeight: () => height
    })) {
        Object.defineProperty(screen, key, { configurable: true, get: read });
    }
    Object.defineProperty(window, 'devicePixelRatio', { configurable: true, get: () => 1 });

    // Use the provider's existing panel. The browser adapter falls back to
    // holding Escape when the provider changes its player interface.
    window.relayOpenMenu = () => {
        if (!player || typeof menu === 'undefined' || typeof menu.show !== 'function' || !menu.el) return false;
        if (typeof EventHandler !== 'undefined' && typeof EventHandler.release === 'function') EventHandler.release();
        menu.show(true);
        return menu.isVisible === true;
    };

    // Publish mode changes, and allow Android to re-read the selection after resume.
    // The observer never runs on video frames.
    if (player) {
        let lastRate;
        function reportSelection(force = false) {
            const rate = document.querySelector('.wrap-fps .fps-active')?.dataset.fps;
            if ((!force && rate === lastRate) || !['60', '120'].includes(rate)) return;
            lastRate = rate;
            window.relayRefresh?.postMessage(rate);
        }
        window.relayReportRefresh = () => reportSelection(true);
        document.addEventListener('DOMContentLoaded', () => {
            const choices = document.querySelector('.wrap-fps');
            if (!choices) return;
            new MutationObserver(() => reportSelection()).observe(choices, {
                subtree: true, childList: true, attributes: true, attributeFilter: ['class', 'data-fps']
            });
            reportSelection();
        }, { once: true });
    }

    let previous;
    function playingVideo(doc) {
        const video = [...doc.querySelectorAll('video')].filter(v =>
            v.srcObject && !v.paused && !v.ended && v.videoWidth && v.videoHeight
        ).sort((a, b) => b.videoWidth * b.videoHeight - a.videoWidth * a.videoHeight)[0];
        if (video) return video;
        for (const frame of doc.querySelectorAll('iframe')) {
            if (frame.contentDocument) {
                const child = playingVideo(frame.contentDocument);
                if (child) return child;
            }
        }
        return null;
    }
    window.relayRead = () => {
        const video = playingVideo(document);
        if (!video) { previous = undefined; return null; }
        const now = performance.now();
        const frames = video.getVideoPlaybackQuality?.().totalVideoFrames;
        const elapsed = previous ? now - previous.time : 0;
        const fps = previous?.video === video && frames >= previous.frames && elapsed > 0 && elapsed < 3000
            ? (frames - previous.frames) * 1000 / elapsed : null;
        previous = { video, frames, time: now };
        return { width: video.videoWidth, height: video.videoHeight, fps };
    };
})();
