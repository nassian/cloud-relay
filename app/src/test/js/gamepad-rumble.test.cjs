const { test } = require('node:test');
const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { join } = require('node:path');
const vm = require('node:vm');
const source = readFileSync(join(__dirname, '../../main/assets/gamepad-rumble.js'), 'utf8');

function fixture({ bridge = true, iframe = false } = {}) {
    const messages = [], browserEffects = [], listeners = {}, timers = new Map();
    let now = 0, timerId = 0;
    class Gamepad {}
    Object.defineProperty(Gamepad.prototype, 'vibrationActuator', {
        configurable: true,
        get() { return {
            playEffect: (type, params) => { browserEffects.push({ type, params }); return Promise.resolve('complete'); },
            reset: () => { browserEffects.push('reset'); return Promise.resolve('complete'); }
        }; }
    });
    const original = Object.getOwnPropertyDescriptor(Gamepad.prototype, 'vibrationActuator').get;
    const context = {
        Gamepad, DOMException,
        document: { hidden: false, addEventListener(name, fn) { listeners[name] = fn; } },
        addEventListener(name, fn) { listeners[name] = fn; },
        setTimeout(fn, delay) { const id = ++timerId; timers.set(id, { fn, at: now + delay }); return id; },
        clearTimeout(id) { timers.delete(id); }
    };
    context.window = context;
    context.top = iframe ? {} : context;
    if (bridge) context.relayRumble = { postMessage(data) { messages.push(JSON.parse(data)); } };
    vm.runInNewContext(source, context);
    function pad(index = 0) {
        return Object.assign(new Gamepad(), { index, id: 'Xbox controller (Vendor: 045e Product: 0b13)' });
    }
    return {
        context, pad, messages, browserEffects, listeners, original,
        advance(ms) {
            const end = now + ms;
            while (true) {
                const next = [...timers.entries()].sort((a, b) => a[1].at - b[1].at)[0];
                if (!next || next[1].at > end) break;
                now = next[1].at; timers.delete(next[0]); next[1].fn();
            }
            now = end;
        },
        reply(message, handled) {
            context.relayRumble.onmessage({ data: JSON.stringify({ serial: message.serial, handled }) });
        }
    };
}

test('forwards controller identity, both motors and duration; resolves after the effect', async () => {
    const f = fixture(), pad = f.pad(2);
    const actuator = pad.vibrationActuator;
    assert.equal(actuator, pad.vibrationActuator);
    assert.equal(actuator.type, 'dual-rumble');
    let complete = false;
    const result = actuator.playEffect('dual-rumble', { duration: 900, strongMagnitude: 1, weakMagnitude: 0.5 });
    result.then(() => { complete = true; });
    assert.deepEqual(f.messages[0], { index: 2, name: pad.id, serial: 1, left: 65535, right: 32768, duration: 900 });
    f.reply(f.messages[0], true);
    await Promise.resolve();
    assert.equal(complete, false);
    f.advance(900);
    assert.equal(await result, 'complete');
    assert.deepEqual(f.browserEffects, []);
});

test('delays the start and reset cancels a pending effect', async () => {
    const f = fixture(), actuator = f.pad().vibrationActuator;
    const effect = actuator.playEffect('dual-rumble', { startDelay: 100, duration: 200, strongMagnitude: 1 });
    assert.equal(f.messages[0].left, 0);
    f.advance(99);
    assert.equal(f.messages.length, 1);
    f.advance(1);
    assert.equal(f.messages[1].left, 65535);
    assert.equal(f.messages[1].duration, 200);
    f.advance(200);
    assert.equal(await effect, 'complete');
    const delayed = actuator.playEffect('dual-rumble', { startDelay: 100, duration: 200, strongMagnitude: 1 });
    assert.equal(await actuator.reset(), 'complete');
    assert.equal(await delayed, 'preempted');
    const count = f.messages.length;
    f.advance(1000);
    assert.equal(f.messages.length, count);
    assert.equal(f.messages.at(-1).left, 0);
});

test('replacement preempts only the matching controller', async () => {
    const f = fixture(), a = f.pad(0).vibrationActuator, b = f.pad(1).vibrationActuator;
    const first = a.playEffect('dual-rumble', { duration: 300, strongMagnitude: 1 });
    const other = b.playEffect('dual-rumble', { duration: 500, weakMagnitude: 1 });
    const replacement = a.playEffect('dual-rumble', { duration: 100, weakMagnitude: 0.2 });
    assert.equal(await first, 'preempted');
    f.advance(100);
    assert.equal(await replacement, 'complete');
    f.advance(400);
    assert.equal(await other, 'complete');
});

test('unhandled effects fall back to the browser, but stale effects cannot restart rumble', async () => {
    const f = fixture(), actuator = f.pad().vibrationActuator;
    const first = actuator.playEffect('dual-rumble', { duration: 100, strongMagnitude: 1 });
    f.reply(f.messages[0], false);
    assert.equal(f.browserEffects.length, 1);
    assert.equal(f.browserEffects[0].params.startDelay, 0);
    await actuator.reset();
    assert.equal(await first, 'preempted');
    const next = actuator.playEffect('dual-rumble', { duration: 100, strongMagnitude: 1 });
    const message = f.messages.at(-1);
    await actuator.reset();
    f.reply(message, false);
    assert.equal(f.browserEffects.length, 1);
    assert.equal(await next, 'preempted');
});

test('hiding, leaving and disconnecting stop active effects', async () => {
    for (const event of ['visibilitychange', 'pagehide', 'gamepaddisconnected']) {
        const f = fixture(), pad = f.pad();
        const result = pad.vibrationActuator.playEffect('dual-rumble', { duration: 1000, strongMagnitude: 1 });
        f.context.document.hidden = true;
        f.listeners[event]({ gamepad: pad });
        assert.equal(await result, 'preempted');
        assert.equal(f.messages.at(-1).left, 0);
        assert.equal(f.messages.at(-1).right, 0);
    }
});

test('rejects unsupported effects and invalid durations; zero duration stops', async () => {
    const f = fixture(), actuator = f.pad().vibrationActuator;
    await assert.rejects(actuator.playEffect('trigger-rumble', {}), { name: 'NotSupportedError' });
    for (const duration of [-1, Infinity, NaN, 5001]) {
        await assert.rejects(actuator.playEffect('dual-rumble', { duration }), { name: 'TypeError' });
    }
    const result = actuator.playEffect('dual-rumble', { duration: 0, strongMagnitude: 1 });
    assert.equal(f.messages[0].left, 0);
    f.advance(0);
    assert.equal(await result, 'complete');
});

test('does not replace browser actuators in frames or without a native bridge', () => {
    for (const options of [{ iframe: true }, { bridge: false }]) {
        const f = fixture(options);
        assert.equal(Object.getOwnPropertyDescriptor(f.context.Gamepad.prototype, 'vibrationActuator').get, f.original);
    }
});

test('GeForce NOW opens its in-game overlay after extracting the shared video observer', () => {
    const f = fixture();
    f.context.relayRead = () => ({ width: 1920, height: 1080 });
    vm.runInNewContext(readFileSync(join(__dirname, '../../main/assets/geforce.js'), 'utf8'), f.context);
    // False asks the Android adapter to send Ctrl+G, rather than navigate away.
    assert.equal(f.context.relayOpenMenu(), false);
});
