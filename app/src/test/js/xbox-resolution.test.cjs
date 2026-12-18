const { test } = require('node:test');
const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { join } = require('node:path');
const vm = require('node:vm');
const source = readFileSync(join(__dirname, '../../main/assets/xbox.js'), 'utf8');
const PLAY = 'https://westeurope.core.gssv-play-prod.xboxlive.com/v5/sessions/cloud/play';

function fixture(profile = '1080p', { host = 'play.xbox.com', iframe = false } = {}) {
    const calls = [];
    class RTCDataChannel {
        constructor(label) { this.label = label; this.readyState = 'open'; this.sent = []; this.events = {}; }
        addEventListener(name, callback) { this.events[name] = callback; }
        send(data) { this.sent.push(data); }
    }
    class RTCPeerConnection {
        constructor() { this.report = new Map(); }
        createDataChannel(label) { return new RTCDataChannel(label); }
        getStats() { return Promise.resolve(this.report); }
    }
    class RTCRtpReceiver {
        constructor() { this.report = new Map(); }
        getStats() { return Promise.resolve(this.report); }
    }
    const nativeFetch = async function (...args) {
        calls.push(args);
        if (context.networkError) throw Error('fixture network failure');
        return new Response('{}');
    };
    const context = {
        Request, Response, Headers, URL, RTCPeerConnection, RTCRtpReceiver, RTCDataChannel,
        fetch: nativeFetch,
        location: { protocol: 'https:', hostname: host, pathname: '/stream/fixture', href: `https://${host}/stream/fixture` },
        document: { querySelectorAll: () => [] }
    };
    context.window = context;
    context.top = iframe ? {} : context;
    vm.runInNewContext(source.replace('__RESOLUTION__', profile), context);
    function options() { return {
        method: 'POST', credentials: 'include', headers: {
            authorization: 'Bearer fixture', 'content-type': 'application/json',
            'x-ms-device-info': JSON.stringify({ appInfo: { client: 'fixture' }, dev: {
                os: { name: 'android', ver: '17' }, hw: { model: 'Fixture Phone' },
                displayInfo: { dimensions: { widthInPixels: 800, heightInPixels: 360 } }
            } })
        },
        body: JSON.stringify({ titleId: 'fixture-title', settings: { osName: 'android', locale: 'da-DK', unrelated: true } })
    }; }
    return { context, calls, options, start: () => context.fetch(PLAY, options()), nativeFetch };
}

for (const [mode, os, width, height, alias] of [
    ['720p', 'android', 1280, 720, '720'],
    ['1080p', 'windows', 1920, 1080, '1080'],
    ['1080p-hq', 'tizen', 1920, 1080, '1080HQ']
]) {
    test(`${mode} negotiates its device profile, dimensions and control alias`, async () => {
        const f = fixture(mode);
        await f.start();
        assert.equal(f.calls.length, 1);
        const request = f.calls[0][0];
        const body = await request.clone().json();
        const info = JSON.parse(request.headers.get('x-ms-device-info'));
        assert.equal(body.settings.osName, os);
        assert.equal(body.settings.locale, 'da-DK');
        assert.equal(body.settings.unrelated, true);
        assert.equal(body.titleId, 'fixture-title');
        assert.equal(request.headers.get('authorization'), 'Bearer fixture');
        assert.equal(request.credentials, 'include');
        assert.equal(info.appInfo.client, 'fixture');
        assert.equal(info.dev.os.name, os);
        assert.deepEqual(info.dev.displayInfo.dimensions, { widthInPixels: width, heightInPixels: height });
        const pc = new f.context.RTCPeerConnection();
        const control = pc.createDataChannel('control'), message = pc.createDataChannel('message');
        message.send(JSON.stringify({ type: 'Message', id: 'keep-this', target: '/streaming/characteristics/dimensionschanged',
            content: JSON.stringify({ preferredWidth: 800, preferredHeight: 360, keep: true }) }));
        const sent = JSON.parse(message.sent[0]);
        assert.equal(sent.id, 'keep-this');
        const dimensions = JSON.parse(sent.content);
        assert.equal(dimensions.preferredWidth, width);
        assert.equal(dimensions.preferredHeight, height);
        assert.equal(dimensions.safeAreaRight, width);
        assert.equal(dimensions.safeAreaBottom, height);
        assert.equal(dimensions.keep, true);
        assert.equal(dimensions.supportsCustomResolution, true);
        assert.deepEqual(JSON.parse(control.sent[0]), { message: 'userRequestedResolutionUpdate', resolutionAlias: alias });
        control.send(JSON.stringify({ message: 'userRequestedResolutionUpdate', resolutionAlias: 'auto', keep: true }));
        assert.equal(JSON.parse(control.sent[1]).resolutionAlias, alias);
        assert.equal(JSON.parse(control.sent[1]).keep, true);
        assert.equal(f.context.relayXboxResolutionStatus().requestPatched, true);
    });
}

test('Automatic leaves requests, channel messages and decoder stats unchanged', async () => {
    const f = fixture('auto'), options = f.options();
    await f.context.fetch(PLAY, options);
    assert.equal(f.calls[0][0], PLAY);
    assert.equal(f.calls[0][1], options);
    const pc = new f.context.RTCPeerConnection(), control = pc.createDataChannel('control');
    const message = '{"message":"userRequestedResolutionUpdate","resolutionAlias":"720"}';
    control.send(message);
    assert.equal(control.sent[0], message);
    pc.report.set('video', { type: 'inbound-rtp', kind: 'video', framesDecoded: 100, totalDecodeTime: 3 });
    assert.equal(await pc.getStats(), pc.report);
});

test('does not alter auth, remote play, unrelated hosts, lookalikes or non-POST requests', async () => {
    const f = fixture();
    for (const url of [
        'https://login.live.com/v5/sessions/cloud/play',
        'https://evilxboxlive.com/v5/sessions/cloud/play',
        'https://xboxlive.com.evil.test/v5/sessions/cloud/play',
        'http://westeurope.core.gssv-play-prod.xboxlive.com/v5/sessions/cloud/play',
        PLAY.replace('/cloud/', '/home/'), PLAY + '/unrelated',
        'https://westeurope.core.gssv-play-prod.xboxlive.com/v5/login'
    ]) {
        const options = f.options();
        await f.context.fetch(url, options);
        assert.equal(f.calls.at(-1)[0], url);
        assert.equal(f.calls.at(-1)[1], options);
    }
    await f.context.fetch(PLAY, { method: 'GET' });
    assert.equal(f.calls.at(-1)[0], PLAY);
    assert.equal(f.context.relayXboxResolutionStatus().active, null);
});

test('supports Request input and init overrides without consuming or mutating the caller request', async () => {
    const f = fixture();
    const original = new Request(PLAY, f.options());
    const replacement = JSON.stringify({ settings: { osName: 'ios', locale: 'fr-FR' }, titleId: 'other-title' });
    await f.context.fetch(original, { body: replacement });
    assert.equal(original.bodyUsed, false);
    assert.equal((await original.json()).titleId, 'fixture-title');
    const sent = await f.calls[0][0].json();
    assert.equal(sent.titleId, 'other-title');
    assert.equal(sent.settings.locale, 'fr-FR');
    assert.equal(sent.settings.osName, 'windows');
});

test('malformed provider requests fail visibly instead of silently falling back to mobile', async () => {
    for (const body of ['invalid json', '{}', '{"settings":[]}']) {
        const f = fixture(), options = f.options(); options.body = body;
        await assert.rejects(f.context.fetch(PLAY, options), /could not enforce/);
        assert.equal(f.calls.length, 0);
        assert.equal(f.context.relayXboxResolutionStatus().error, 'unsupported-session-request');
    }
});

test('a rejected network request is never retried or allocated twice', async () => {
    const f = fixture(); f.context.networkError = true;
    await assert.rejects(f.start(), /fixture network failure/);
    assert.equal(f.calls.length, 1);
});

test('menu changes apply only to the next session and survive repeated site resolution updates', async () => {
    const f = fixture(); await f.start();
    const pc = new f.context.RTCPeerConnection(), old = pc.createDataChannel('control');
    f.context.relaySetXboxResolution('720p');
    f.context.relaySetXboxResolution('unsupported');
    assert.equal(f.context.relayXboxResolutionStatus().selected, '720p');
    const message = JSON.stringify({ message: 'userRequestedResolutionUpdate', resolutionAlias: '720' });
    old.send(message);
    assert.equal(JSON.parse(old.sent[0]).resolutionAlias, '1080');
    await f.start();
    const fresh = new f.context.RTCPeerConnection().createDataChannel('control');
    fresh.send(message);
    assert.equal(JSON.parse(fresh.sent[0]).resolutionAlias, '720');
    old.send(message);
    assert.equal(JSON.parse(old.sent[1]).resolutionAlias, '1080');
});

test('defers its alias until control opens and dimensions have been sent', async () => {
    const f = fixture(); await f.start();
    const pc = new f.context.RTCPeerConnection(), control = pc.createDataChannel('control');
    control.readyState = 'connecting';
    const channel = pc.createDataChannel('message');
    channel.send(JSON.stringify({ target: '/streaming/characteristics/dimensionschanged', content: '{}' }));
    assert.equal(control.sent.length, 0);
    control.readyState = 'open'; control.events.open(); control.events.open();
    assert.equal(control.sent.length, 1);
    const binary = new Uint8Array([0, 1, 2]); channel.send(binary);
    assert.equal(channel.sent[1], binary);
    channel.send('other text'); assert.equal(channel.sent[2], 'other text');
});

for (const type of ['RTCPeerConnection', 'RTCRtpReceiver']) {
    test(`${type}: prevents interval-based decoder downgrades and preserves real diagnostics`, async () => {
        const f = fixture(); await f.start();
        const target = new f.context[type]();
        const video = (frames, time) => ({ type: 'inbound-rtp', kind: 'video', framesDecoded: frames,
            totalDecodeTime: time, frameWidth: 1920, frameHeight: 1080, framesDropped: 7 });
        target.report = new Map([['video', video(100, 2)], ['audio', { type: 'inbound-rtp', kind: 'audio', totalDecodeTime: 50 }]]);
        const first = await target.getStats();
        assert.equal(first.get('video').totalDecodeTime, 0.8);
        assert.equal(first.get('video').framesDropped, 7);
        assert.equal(first.get('audio').totalDecodeTime, 50);
        target.report = new Map([['video', video(110, 4)]]);
        const second = await target.getStats();
        assert.ok(Math.abs((second.get('video').totalDecodeTime - 0.8) - 0.08) < 1e-10);
        assert.equal((await f.context.relayXboxRawStats(target)).get('video').totalDecodeTime, 4);
        assert.equal(f.context.relayXboxResolutionStatus().realDecodeMs, 200);
        assert.equal(f.context.relayXboxResolutionStatus().decodeGuardActive, true);
        // No new decoded frames: no artificial decode-time increment.
        target.report = new Map([['video', video(110, 5)]]);
        assert.equal((await target.getStats()).get('video').totalDecodeTime, second.get('video').totalDecodeTime);
        // Counter restart: reset the accumulator, rather than producing a negative delta.
        target.report = new Map([['video', video(1, 0.02)]]);
        assert.equal((await target.getStats()).get('video').totalDecodeTime, 0.008);
    });
}

test('status reports actual video dimensions, even when the server does not deliver the requested size', async () => {
    const f = fixture(); await f.start();
    f.context.document.querySelectorAll = () => [{ srcObject: {}, paused: false, videoWidth: 1280, videoHeight: 720 }];
    assert.equal(f.context.relayXboxResolutionStatus().received, '1280 × 720');
    assert.equal(f.context.relayXboxResolutionStatus().active, '1080p');
});

test('does not install on sign-in, insecure or lookalike pages, or in frames', () => {
    for (const options of [{ host: 'login.live.com' }, { host: 'xbox.com.evil.test' }, { iframe: true }]) {
        const f = fixture('1080p', options);
        assert.equal(f.context.fetch, f.nativeFetch);
        assert.equal(f.context.relayXboxResolutionStatus, undefined);
    }
});


test('reconnect is allowed only after the control channel closed and all live video disappeared', async () => {
    const f = fixture(); await f.start();
    const channel = new f.context.RTCPeerConnection().createDataChannel('control');
    assert.equal(f.context.relayXboxCanReconnect(), false);
    channel.readyState = 'closed';
    assert.equal(f.context.relayXboxCanReconnect(), true);
    f.context.document.querySelectorAll = () => [{srcObject: {getVideoTracks: () => [{readyState:'live'}]}}];
    assert.equal(f.context.relayXboxCanReconnect(), false);
    f.context.document.querySelectorAll = () => [];
    f.context.location.pathname = '/';
    assert.equal(f.context.relayXboxCanReconnect(), false);
});
