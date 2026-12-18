const { test } = require('node:test');
const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { join } = require('node:path');
const vm = require('node:vm');
const source = readFileSync(join(__dirname, '../../main/assets/stream-stats.js'), 'utf8');

function fixture() {
    let clock = 0, wall = 0;
    const intervals = new Map(), videos = [], reports = [];
    let id = 0;
    function PeerConnection() { this.connectionState = 'connected'; }
    PeerConnection.prototype.setRemoteDescription = function (description) { return Promise.resolve(description); };
    PeerConnection.prototype.getStats = function () { return Promise.resolve(reports.shift() || new Map()); };
    const context = {
        RTCPeerConnection: PeerConnection,
        performance: { now: () => clock },
        Date: { now: () => wall },
        document: { hidden: false, querySelectorAll: selector => selector === 'video' ? videos : [] },
        setInterval(fn) { const key = ++id; intervals.set(key, fn); return key; },
        clearInterval(key) { intervals.delete(key); }
    };
    context.window = context;
    vm.runInNewContext(source, context);
    return {
        context, videos, reports, intervals,
        advance(ms) { clock += ms; wall += ms; },
        async tick() { for (const fn of [...intervals.values()]) await fn(); await new Promise(r => setImmediate(r)); }
    };
}

function report({ bytes, frames, lost, received, rtt = 0.031 }) {
    return new Map([
        ['v', { id: 'v', type: 'inbound-rtp', kind: 'video', frameWidth: 1920, frameHeight: 1080,
            bytesReceived: bytes, framesDecoded: frames, packetsLost: lost, packetsReceived: received, codecId: 'c' }],
        ['c', { id: 'c', type: 'codec', mimeType: 'video/H264' }],
        ['t', { id: 't', type: 'transport', selectedCandidatePairId: 'p' }],
        ['p', { id: 'p', type: 'candidate-pair', currentRoundTripTime: rtt }]
    ]);
}

test('reports WebRTC resolution, fps, bitrate, latency, loss and codec without changing the connection', async () => {
    const f = fixture();
    const pc = new f.context.RTCPeerConnection();
    assert.equal(await pc.setRemoteDescription('offer'), 'offer');
    f.reports.push(report({ bytes: 0, frames: 0, lost: 0, received: 0 }),
        report({ bytes: 3_000_000, frames: 60, lost: 1, received: 999 }));
    assert.equal(f.context.relayStats(), null);
    await new Promise(r => setImmediate(r));
    f.advance(1000);
    f.context.relayStats();
    await f.tick();
    const stats = f.context.relayStats();
    assert.equal(stats.width, 1920);
    assert.equal(stats.height, 1080);
    assert.equal(stats.fps, 60);
    assert.equal(stats.bitrateKbps, 24000);
    assert.equal(Math.round(stats.rttMs), 31);
    assert.equal(stats.packetLoss, 0.1);
    assert.equal(stats.codec, 'H264');
});

test('falls back to the playing video element when no connection reports video', async () => {
    const f = fixture();
    const quality = { totalVideoFrames: 0 };
    f.videos.push({ srcObject: {}, paused: false, ended: false, videoWidth: 1280, videoHeight: 720,
        getVideoPlaybackQuality: () => quality });
    f.context.relayStats();
    await new Promise(r => setImmediate(r));
    f.advance(1000);
    quality.totalVideoFrames = 30;
    await f.tick();
    const stats = f.context.relayStats();
    assert.equal(stats.width, 1280);
    assert.equal(stats.height, 720);
    assert.equal(stats.fps, 30);
    assert.equal(stats.bitrateKbps, undefined);
});

test('stops collecting once the app stops polling', async () => {
    const f = fixture();
    f.context.relayStats();
    assert.equal(f.intervals.size, 1);
    f.advance(6000);
    await f.tick();
    assert.equal(f.intervals.size, 0);
    assert.equal(f.context.relayStats(), null);
    assert.equal(f.intervals.size, 1);
});
