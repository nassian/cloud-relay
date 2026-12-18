// Observe live WebRTC video without changing provider streaming settings.
(() => {
    if (window !== window.top) return;
    let current, currentTrack, previous, rate = 0, published, lowerRate = 0, lowerSamples = 0;
    function video() {
        return [...document.querySelectorAll('video')].find(v =>
            v.srcObject && !v.paused && !v.ended && v.videoWidth && v.videoHeight &&
            v.srcObject.getVideoTracks?.().some(t => t.readyState === 'live'));
    }
    function publish(force) {
        if (!force && published === rate) return;
        published = rate;
        window.relayRefresh?.postMessage(String(rate));
    }
    function read(force = false) {
        const v = document.hidden ? null : video();
        if (!v) {
            current = currentTrack = previous = undefined;
            rate = 0;
            lowerRate = lowerSamples = 0;
            publish(force);
            return null;
        }
        const track = v.srcObject.getVideoTracks()[0];
        if (v !== current || track !== currentTrack) {
            current = v; currentTrack = track; previous = undefined; rate = 0;
            lowerRate = lowerSamples = 0;
        }
        const time = performance.now(), frames = v.getVideoPlaybackQuality?.().totalVideoFrames;
        const elapsed = previous ? time - previous.time : 0;
        let fps = null;
        if (previous && elapsed >= 1000 && elapsed < 6000 && frames >= previous.frames) {
            fps = (frames - previous.frames) * 1000 / elapsed;
            const observed = fps >= 95 ? 120 : fps >= 45 ? 60 : fps >= 24 ? 30 : 0;
            if (observed >= rate) {
                rate = observed;
                lowerRate = lowerSamples = 0;
            } else if (observed > 0) {
                // Require a sustained lower rate before switching, so a brief
                // network dip cannot cause a refresh-rate change.
                lowerSamples = lowerRate === observed ? lowerSamples + 1 : 1;
                lowerRate = observed;
                if (lowerSamples >= 5) { rate = observed; lowerRate = lowerSamples = 0; }
            } else {
                lowerRate = lowerSamples = 0;
            }
        }
        if (!previous || elapsed >= 1000) previous = { time, frames };
        publish(force);
        return { width: v.videoWidth, height: v.videoHeight, fps };
    }
    window.relayRead = () => read();
    window.relayReportRefresh = () => { read(true); };
    document.addEventListener('visibilitychange', () => read(true));
    setInterval(() => read(), 2000);
})();
