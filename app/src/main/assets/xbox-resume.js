// Recover Xbox's existing media pipeline after Android returns the WebView to view.
(() => {
    if (window !== window.top || window.relayResumeXbox) return;
    let timer, epoch = 0, notifying = false;
    const state = { result: 'idle', attempts: 0, rebinds: 0 };
    window.relayXboxResumeStatus = () => ({ ...state });
    const liveVideo = () => [...document.querySelectorAll('video')].find(v =>
        v.srcObject?.getVideoTracks?.().some(t => t.readyState === 'live'));
    const frames = v => v.getVideoPlaybackQuality?.().totalVideoFrames ?? v.currentTime;
    function cancel() {
        epoch++;
        clearTimeout(timer);
    }
    function play(video) {
        if (video.paused) {
            try {
                video.play()?.catch(() => { state.result = 'play-blocked'; });
            } catch (_) { state.result = 'play-blocked'; }
        }
    }
    window.relayResumeXbox = () => {
        cancel();
        if (document.hidden) return;
        const ticket = epoch;
        state.result = 'checking'; state.attempts = state.rebinds = 0;
        let observed, previous, baseline;
        // WebView.onResume can precede its window becoming visible. Replay the SDK's
        // visibility handler only once the real document is visible. Xbox uses it to
        // re-enable video/audio tracks, resume audio and request a video keyframe.
        notifying = true;
        try { document.dispatchEvent(new Event('visibilitychange')); }
        finally { notifying = false; }
        function check() {
            if (ticket !== epoch || document.hidden) return;
            const video = liveVideo();
            if (!video) { state.result = 'no-stream'; return; }
            state.attempts++;
            const count = frames(video);
            if (video !== observed) { observed = video; baseline = previous = count; }
            else if (!video.paused && count > previous) { state.result = 'playing'; return; }
            previous = count;
            // Xbox may have left its live track disabled after native suspension.
            video.srcObject.getVideoTracks().forEach(track => { track.enabled = true; });
            play(video);
            if (state.attempts === 2) window.relayXboxRequestKeyframe?.();
            if (state.attempts === 4 && count === baseline && !state.rebinds &&
                video.srcObject.getVideoTracks().some(track => !track.muted)) {
                // Recreate only the stalled video sink, retaining the exact MediaStream,
                // peer connection, input channels and cloud session. Never reload the page.
                const stream = video.srcObject;
                video.srcObject = null;
                video.srcObject = stream;
                state.rebinds++;
                play(video);
                window.relayXboxRequestKeyframe?.();
            }
            if (state.attempts < 6) timer = setTimeout(check, state.attempts === 1 ? 250 : 1000);
            else state.result = 'stalled';
        }
        check();
    };
    document.addEventListener('visibilitychange', () => {
        if (notifying) return;
        if (document.hidden) { cancel(); state.result = 'background'; }
        else window.relayResumeXbox();
    });
    window.addEventListener('pagehide', cancel);
})();
