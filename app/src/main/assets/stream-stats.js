// Read-only streaming statistics for the player's stats overlay. Peer connections are noted
// when the provider applies a remote description; nothing about the connection is changed.
// Collection runs only while the app keeps polling relayStats(), and stops on its own after.
(() => {
    if (window.relayStats) return;
    const connections = new Set();
    const proto = window.RTCPeerConnection?.prototype;
    const nativeRemote = proto?.setRemoteDescription;
    if (typeof nativeRemote === 'function') {
        proto.setRemoteDescription = function setRemoteDescription() {
            connections.add(this);
            return nativeRemote.apply(this, arguments);
        };
    }
    let latest = null, previous = null, timer = null, polled = 0, frameSample = null;

    function liveVideo() {
        return [...document.querySelectorAll('video')].filter(v =>
            v.srcObject && !v.paused && !v.ended && v.videoWidth && v.videoHeight
        ).sort((a, b) => b.videoWidth * b.videoHeight - a.videoWidth * a.videoHeight)[0];
    }

    function videoFps(video, now) {
        const frames = video.getVideoPlaybackQuality?.().totalVideoFrames;
        if (typeof frames !== 'number') return null;
        const last = frameSample;
        frameSample = { video, frames, now };
        if (!last || last.video !== video || frames < last.frames || now <= last.now) return null;
        return (frames - last.frames) * 1000 / (now - last.now);
    }

    async function connectionStats(now) {
        let best = null;
        for (const pc of [...connections]) {
            if (pc.connectionState === 'closed') { connections.delete(pc); continue; }
            let report;
            try { report = await pc.getStats(); } catch (_) { continue; }
            const all = new Map();
            report.forEach(s => all.set(s.id, s));
            let video = null, pair = null;
            all.forEach(s => {
                if (s.type === 'inbound-rtp' && (s.kind || s.mediaType) === 'video' &&
                    (!video || (s.frameWidth || 0) * (s.frameHeight || 0) >
                        (video.frameWidth || 0) * (video.frameHeight || 0))) video = s;
                if (s.type === 'transport' && s.selectedCandidatePairId) pair = all.get(s.selectedCandidatePairId);
            });
            if (!pair) all.forEach(s => {
                if (s.type === 'candidate-pair' && s.state === 'succeeded' && (s.nominated || !pair)) pair = s;
            });
            if (!video) continue;
            const area = (video.frameWidth || 0) * (video.frameHeight || 0);
            if (best && area <= best.area) continue;
            best = { area, video, pair, codec: all.get(video.codecId), pc };
        }
        if (!best) { previous = null; return null; }
        const { video, pair, codec, pc } = best;
        const last = previous?.pc === pc && previous.id === video.id ? previous : null;
        previous = { pc, id: video.id, now, bytes: video.bytesReceived, frames: video.framesDecoded,
            lost: video.packetsLost, received: video.packetsReceived };
        const seconds = last ? (now - last.now) / 1000 : 0;
        const bytes = last && seconds > 0 && video.bytesReceived >= last.bytes ? video.bytesReceived - last.bytes : null;
        const frames = last && seconds > 0 && video.framesDecoded >= last.frames ? video.framesDecoded - last.frames : null;
        const lost = last && video.packetsLost >= last.lost ? video.packetsLost - last.lost : null;
        const received = last && video.packetsReceived >= last.received ? video.packetsReceived - last.received : null;
        return {
            width: video.frameWidth || 0,
            height: video.frameHeight || 0,
            fps: typeof video.framesPerSecond === 'number' ? video.framesPerSecond
                : frames !== null ? frames / seconds : null,
            bitrateKbps: bytes !== null ? bytes * 8 / seconds / 1000 : null,
            rttMs: typeof pair?.currentRoundTripTime === 'number' ? pair.currentRoundTripTime * 1000 : null,
            packetLoss: lost !== null && received !== null && lost + received > 0
                ? lost * 100 / (lost + received) : null,
            codec: codec?.mimeType?.split('/')[1] ?? null
        };
    }

    function frameStats() {
        for (const frame of document.querySelectorAll('iframe')) {
            try {
                const stats = frame.contentWindow?.relayStats?.();
                if (stats) return stats;
            } catch (_) { /* cross-origin frame */ }
        }
        return null;
    }

    async function collect() {
        if (Date.now() - polled > 5000) { clearInterval(timer); timer = null; latest = previous = null; return; }
        const now = performance.now();
        const video = document.hidden ? null : liveVideo();
        let stats = null;
        try { stats = await connectionStats(now); } catch (_) { stats = null; }
        if (video) {
            const fps = videoFps(video, now);
            stats = stats || {};
            stats.width = video.videoWidth;
            stats.height = video.videoHeight;
            if (typeof stats.fps !== 'number' && fps !== null) stats.fps = fps;
        } else if (stats && !stats.width) {
            stats = null;
        }
        latest = stats;
    }

    window.relayStats = () => {
        polled = Date.now();
        if (!timer) { timer = setInterval(collect, 1000); collect(); }
        return latest || frameStats();
    };
})();
