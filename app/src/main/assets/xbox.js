// Xbox resolution negotiation. Protocol research: Better xCloud and xCloud Enhanced.
// See THIRD_PARTY_NOTICES.txt. Runs before Xbox's SDK captures fetch/WebRTC methods.
(() => {
    if (window !== window.top || location.protocol !== 'https:' ||
        !(location.hostname === 'xbox.com' || location.hostname.endsWith('.xbox.com')) ||
        window.relayXboxResolutionStatus) return;

    const profiles = Object.freeze({
        auto: null,
        '720p': Object.freeze({ width: 1280, height: 720, os: 'android', alias: '720' }),
        '1080p': Object.freeze({ width: 1920, height: 1080, os: 'windows', alias: '1080' }),
        '1080p-hq': Object.freeze({ width: 1920, height: 1080, os: 'tizen', alias: '1080HQ' })
    });
    let selected = '__RESOLUTION__', session = null, error = null;
    if (!Object.hasOwn(profiles, selected)) selected = 'auto';
    window.relaySetXboxResolution = value => {
        if (Object.hasOwn(profiles, value)) selected = value;
    };
    window.relayXboxResolutionStatus = () => {
        const video = [...document.querySelectorAll('video')].find(v =>
            v.srcObject && !v.paused && v.videoWidth && v.videoHeight);
        return {
            selected, active: session?.id ?? null,
            received: video ? `${video.videoWidth} × ${video.videoHeight}` : null,
            requestPatched: session?.patched ?? false,
            dimensionMessages: session?.dimensions ?? 0, aliasMessages: session?.aliases ?? 0,
            decodeGuardActive: session?.guarded ?? false,
            realDecodeMs: session?.realDecodeMs ?? null, error
        };
    };
    window.relayXboxCanReconnect = () => /^\/stream\/[^/]+/.test(location.pathname) &&
        session?.control?.readyState === 'closed' && ![...document.querySelectorAll('video')].some(v =>
            v.srcObject?.getVideoTracks?.().some(t => t.readyState === 'live'));
    function newSession() {
        return { id: selected, profile: profiles[selected], patched: false, dimensions: 0,
            aliases: 0, guarded: false, realDecodeMs: null, control: null, requested: new WeakSet() };
    }
    function playUrl(input, init) {
        try {
            const method = String(init?.method ?? input?.method ?? 'GET').toUpperCase();
            const url = new URL(input instanceof Request ? input.url : String(input), location.href);
            return method === 'POST' && url.protocol === 'https:' &&
                /(^|\.)(xboxlive\.com|xboxservices\.com)$/.test(url.hostname) &&
                /^(?:\/v\d+)?\/sessions\/cloud\/play\/?$/.test(url.pathname);
        } catch (_) { return false; }
    }
    const nativeFetch = window.fetch;
    window.fetch = function fetch(input, init) {
        if (!playUrl(input, init)) return nativeFetch.apply(this, arguments);
        const next = newSession();
        session = next;
        error = null;
        if (!next.profile) return nativeFetch.apply(this, arguments);
        const self = this;
        return (async () => {
            let request;
            // Prepare once; network failures must not retry a session allocation.
            try {
                const original = new Request(input, init);
                const body = await original.clone().json();
                if (!body?.settings || typeof body.settings !== 'object' || Array.isArray(body.settings))
                    throw new TypeError('Unknown session request');
                const headers = new Headers(original.headers);
                const rawInfo = headers.get('x-ms-device-info');
                const info = rawInfo ? JSON.parse(rawInfo) : {};
                if (!info || typeof info !== 'object' || Array.isArray(info)) throw new TypeError('Unknown device info');
                const profile = next.profile;
                const dev = info.dev && typeof info.dev === 'object' && !Array.isArray(info.dev) ? info.dev : {};
                const desktop = profile.os !== 'android';
                info.dev = { ...dev,
                    os: { ...dev.os, name: profile.os, platform: desktop ? 'desktop' : 'mobile',
                        ...(desktop ? { ver: '22631.2715' } : {}) },
                    displayInfo: { ...dev.displayInfo,
                        dimensions: { widthInPixels: profile.width, heightInPixels: profile.height },
                        pixelDensity: { dpiX: 1, dpiY: 1 } }
                };
                body.settings.osName = profile.os;
                headers.set('x-ms-device-info', JSON.stringify(info));
                request = new Request(original, { headers, body: JSON.stringify(body) });
                next.patched = true;
            } catch (_) {
                error = 'unsupported-session-request';
                throw new TypeError('Relay could not enforce Xbox resolution. Choose Automatic to continue.');
            }
            return nativeFetch.call(self, request);
        })();
    };

    // Bind each channel to its session so a menu change cannot affect a running game.
    const channels = new WeakMap();
    const pcProto = window.RTCPeerConnection?.prototype;
    const channelProto = window.RTCDataChannel?.prototype;
    const nativeSend = channelProto?.send;
    function bind(channel, current) {
        if (!current || channels.has(channel)) return;
        channels.set(channel, current);
        if (channel.label === 'control') {
            current.control = channel;
            channel.addEventListener('open', () => requestResolution(current));
        }
    }
    function requestResolution(current) {
        const control = current.control;
        if (!current.profile || !current.dimensions || !control || control.readyState !== 'open' ||
            current.requested.has(control)) return;
        try {
            nativeSend.call(control, JSON.stringify({ message: 'userRequestedResolutionUpdate',
                resolutionAlias: current.profile.alias }));
            current.requested.add(control);
            current.aliases++;
        } catch (_) { error = 'resolution-channel-unavailable'; }
    }
    window.relayXboxRequestKeyframe = () => {
        const control = session?.control;
        if (!control || control.readyState !== 'open' || typeof nativeSend !== 'function') return false;
        try {
            nativeSend.call(control, JSON.stringify({ message: 'videoKeyframeRequested', ifrRequested: false }));
            return true;
        } catch (_) { return false; }
    };
    const nativeCreate = pcProto?.createDataChannel;
    if (typeof nativeCreate === 'function') {
        pcProto.createDataChannel = function createDataChannel() {
            const channel = nativeCreate.apply(this, arguments);
            bind(channel, session);
            return channel;
        };
    }
    if (typeof nativeSend === 'function') {
        channelProto.send = function send(data) {
            bind(this, session);
            const current = channels.get(this), profile = current?.profile;
            let dimensionMessage = false, aliasMessage = false;
            if (profile && typeof data === 'string') {
                try {
                    const message = JSON.parse(data);
                    if (this.label === 'message' && message.target === '/streaming/characteristics/dimensionschanged' &&
                        typeof message.content === 'string') {
                        const content = JSON.parse(message.content);
                        if (content && typeof content === 'object' && !Array.isArray(content)) {
                            message.content = JSON.stringify({ ...content,
                                preferredWidth: profile.width, preferredHeight: profile.height,
                                safeAreaLeft: 0, safeAreaTop: 0, safeAreaRight: profile.width,
                                safeAreaBottom: profile.height, supportsCustomResolution: true });
                            data = JSON.stringify(message);
                            dimensionMessage = true;
                        }
                    } else if (this.label === 'control' && message.message === 'userRequestedResolutionUpdate') {
                        data = JSON.stringify({ ...message, resolutionAlias: profile.alias });
                        aliasMessage = true;
                    }
                } catch (_) { /* Other text/binary channel traffic belongs to the provider. */ }
            }
            const result = nativeSend.call(this, data);
            if (dimensionMessage) current.dimensions++;
            if (aliasMessage) { current.aliases++; current.requested.add(this); }
            if (current) requestResolution(current);
            return result;
        };
    }

    // Xbox's decoder-driven quality fallback uses delta(totalDecodeTime)/delta(framesDecoded).
    // Fixed profiles cap only the feedback seen by its SDK, as Better xCloud does.
    // Keep an interval accumulator: capping the lifetime average alone allows later spikes.
    const statsSessions = new WeakMap(), originals = new Map();
    function wrapStats(proto) {
        if (typeof proto?.getStats !== 'function') return;
        const native = proto.getStats;
        originals.set(proto, native);
        proto.getStats = function getStats() {
            const result = native.apply(this, arguments);
            if (!result?.then || !session) return result;
            let bound = statsSessions.get(this);
            if (!bound) { bound = { session, streams: new Map() }; statsSessions.set(this, bound); }
            if (!bound.session.profile) return result;
            return result.then(report => {
                let output = report;
                report.forEach((value, key) => {
                    if (value.type !== 'inbound-rtp' || (value.kind ?? value.mediaType) !== 'video' ||
                        !Number.isFinite(value.framesDecoded) || value.framesDecoded <= 0 ||
                        !Number.isFinite(value.totalDecodeTime) || value.totalDecodeTime < 0) return;
                    const frames = value.framesDecoded, real = value.totalDecodeTime;
                    const previous = bound.streams.get(key);
                    const reset = !previous || frames < previous.frames || real < previous.real;
                    const deltaFrames = reset ? frames : frames - previous.frames;
                    const deltaTime = reset ? real : real - previous.real;
                    const capped = Math.min(deltaTime, deltaFrames * 0.008);
                    const total = (reset ? 0 : previous.total) + capped;
                    bound.streams.set(key, { frames, real, total });
                    if (total !== real) {
                        if (output === report) output = new Map(report);
                        output.set(key, { ...value, totalDecodeTime: total });
                        bound.session.guarded = true;
                    }
                    if (deltaFrames > 0) bound.session.realDecodeMs = 1000 * deltaTime / deltaFrames;
                });
                return output;
            });
        };
    }
    wrapStats(pcProto);
    wrapStats(window.RTCRtpReceiver?.prototype);
    // Diagnostics can explicitly read native values; video dimensions/frame counters are never changed.
    window.relayXboxRawStats = target => {
        for (const [proto, native] of originals) if (proto.isPrototypeOf(target)) return native.call(target);
        return target.getStats();
    };
})();
