const { test } = require('node:test');
const assert = require('node:assert/strict');
const vm = require('node:vm');
const { readFileSync } = require('node:fs');
const { join } = require('node:path');
const source = readFileSync(join(__dirname, '../../main/assets/xbox-resume.js'), 'utf8');

function fixture() {
    const listeners = new Map(), timers = new Map(), assignments = [];
    let now = 0, sequence = 0, count = 10, playCalls = 0, keyframes = 0;
    const track = { kind: 'video', readyState: 'live', enabled: false, muted: false };
    const stream = { getVideoTracks: () => [track] };
    let attached = stream;
    const video = {
        paused: true, currentTime: 0,
        get srcObject() { return attached; },
        set srcObject(value) { assignments.push(value); attached = value; },
        getVideoPlaybackQuality: () => ({ totalVideoFrames: count }),
        play() { playCalls++; this.paused = false; return Promise.resolve(); }
    };
    const context = {
        Event,
        document: {
            hidden: false,
            querySelectorAll: () => [video],
            addEventListener(name, fn) { if (!listeners.has(name)) listeners.set(name, []); listeners.get(name).push(fn); },
            dispatchEvent(event) { for (const fn of [...(listeners.get(event.type) ?? [])]) fn(event); }
        },
        addEventListener(name, fn) { listeners.set(name, [fn]); },
        setTimeout(fn, delay) { const id = ++sequence; timers.set(id, { fn, at: now + delay }); return id; },
        clearTimeout(id) { timers.delete(id); },
        relayXboxRequestKeyframe() { keyframes++; }
    };
    context.window = context; context.top = context;
    vm.runInNewContext(source, context);
    function advance(ms) {
        const end = now + ms;
        while (true) {
            const next = [...timers.entries()].sort((a,b) => a[1].at-b[1].at)[0];
            if (!next || next[1].at > end) break;
            now = next[1].at; timers.delete(next[0]); next[1].fn();
        }
        now = end;
    }
    return { context, video, track, stream, assignments, advance,
        frames(value) { count = value; },
        get playCalls() { return playCalls; }, get keyframes() { return keyframes; },
        fire(name) { context.document.dispatchEvent(new Event(name)); },
        get timerCount() { return timers.size; }
    };
}

test('foreground recovery re-enables live video, resumes playback, and leaves a healthy sink intact', () => {
    const f = fixture();
    let visibilityCalls = 0;
    f.context.document.addEventListener('visibilitychange', () => { visibilityCalls++; });
    f.context.relayResumeXbox();
    assert.equal(visibilityCalls, 1);
    assert.equal(f.track.enabled, true);
    assert.equal(f.playCalls, 1);
    f.frames(20); f.advance(250);
    assert.equal(f.context.relayXboxResumeStatus().result, 'playing');
    assert.equal(f.assignments.length, 0);
    assert.equal(f.timerCount, 0);
});

test('a stalled decoder gets keyframes and one sink rebind, retaining the exact MediaStream', () => {
    const f = fixture();
    f.context.relayResumeXbox(); f.advance(2250);
    assert.equal(f.keyframes, 2);
    assert.equal(f.context.relayXboxResumeStatus().rebinds, 1);
    assert.equal(f.assignments[0], null);
    assert.equal(f.assignments[1], f.stream);
    f.frames(30); f.advance(1000);
    assert.equal(f.context.relayXboxResumeStatus().result, 'playing');
    assert.equal(f.video.srcObject, f.stream);
});

test('recovery is bounded when frames never resume', () => {
    const f = fixture(); f.context.relayResumeXbox(); f.advance(10000);
    assert.equal(f.context.relayXboxResumeStatus().result, 'stalled');
    assert.equal(f.context.relayXboxResumeStatus().attempts, 6);
    assert.equal(f.context.relayXboxResumeStatus().rebinds, 1);
    assert.equal(f.timerCount, 0);
});

test('backgrounding cancels delayed work and does not play or enable tracks while hidden', () => {
    const f = fixture();
    f.context.document.hidden = true;
    f.context.relayResumeXbox(); f.advance(10000);
    assert.equal(f.track.enabled, false);
    assert.equal(f.playCalls, 0);
    f.context.document.hidden = false; f.fire('visibilitychange');
    const calls = f.playCalls;
    f.context.document.hidden = true; f.fire('visibilitychange'); f.advance(10000);
    assert.equal(f.context.relayXboxResumeStatus().result, 'background');
    assert.equal(f.playCalls, calls);
    assert.equal(f.assignments.length, 0);
});

test('replacement resumes cancel older retries, and ended streams are never rebound', () => {
    const f = fixture();
    f.context.relayResumeXbox(); f.context.relayResumeXbox();
    assert.equal(f.timerCount, 1);
    f.track.readyState = 'ended'; f.advance(250);
    assert.equal(f.context.relayXboxResumeStatus().result, 'no-stream');
    assert.equal(f.assignments.length, 0);
    assert.equal(f.timerCount, 0);
});

test('autoplay rejection is handled without an unhandled promise or a page reload', async () => {
    const f = fixture();
    f.video.play = () => Promise.reject(new Error('blocked'));
    f.context.relayResumeXbox();
    await Promise.resolve();
    assert.equal(f.context.relayXboxResumeStatus().result, 'play-blocked');
    assert.equal(f.assignments.length, 0);
});
