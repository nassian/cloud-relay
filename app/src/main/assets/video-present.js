// Some Android WebViews (109 on the Odin 2 Portal) decode WebRTC frames without
// invalidating the host view, so the picture only moves when other page content
// changes. Repaint one transparent pixel per decoded frame to keep frames drawn.
(() => {
    if (window !== window.top) return;
    let presented, marker, shade = 0, generation = 0;
    function liveVideo() {
        return [...document.querySelectorAll('video')].filter(v =>
            v.srcObject && !v.paused && !v.ended && v.videoWidth && v.videoHeight &&
            typeof v.requestVideoFrameCallback === 'function'
        ).sort((a, b) => b.videoWidth * b.videoHeight - a.videoWidth * a.videoHeight)[0];
    }
    function stop() {
        generation++;
        presented = undefined;
        marker?.remove();
    }
    function present(v) {
        presented = v;
        // A chain left over from an earlier start of the same video would toggle
        // the marker back within the same frame and cancel the repaint.
        const chain = ++generation;
        const frame = () => {
            const parent = v.parentElement;
            if (chain !== generation || !parent) return;
            if (!marker) {
                marker = document.createElement('div');
                marker.setAttribute('aria-hidden', 'true');
                marker.style.cssText = 'position:fixed;left:0;top:0;width:1px;height:1px;' +
                    'opacity:0.01;pointer-events:none;z-index:2147483647;background:#000';
            }
            if (marker.parentElement !== parent) parent.appendChild(marker);
            shade ^= 1;
            marker.style.background = shade ? '#010101' : '#000';
            v.requestVideoFrameCallback(frame);
        };
        v.requestVideoFrameCallback(frame);
    }
    function check() {
        const v = document.hidden ? undefined : liveVideo();
        if (v === presented) return;
        stop();
        if (v) present(v);
    }
    window.relayPresentVideo = check;
    document.addEventListener('visibilitychange', check);
    setInterval(check, 1000);
})();
