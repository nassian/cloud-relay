const { test } = require('node:test');
const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { join } = require('node:path');
const vm = require('node:vm');
const source = readFileSync(join(__dirname, '../../main/assets/provider-ui.js'), 'utf8');

function fixture({ service = 'BOOSTEROID', hostname = 'cloud.boosteroid.com', protocol = 'https:', iframe = false } = {}) {
    const messages = [], panels = [], videos = [], events = {}, intervals = new Map();
    let id = 0;
    const context = {
        innerWidth: 1280, innerHeight: 720,
        location: { hostname, protocol, pathname: '/dashboard', hash: '' },
        document: {
            hidden: false,
            querySelectorAll: selector => selector === 'video' ? videos : panels,
            addEventListener(name, fn) { events[name] = fn; }
        },
        getComputedStyle: element => ({ display: 'block', visibility: 'visible', opacity: '1', ...element.style }),
        addEventListener(name, fn) { events[name] = fn; },
        setInterval(fn) { const key = ++id; intervals.set(key, fn); return key; },
        clearInterval(key) { intervals.delete(key); },
        setTimeout(fn) { fn(); },
        relayPlayerUi: { postMessage: value => messages.push(JSON.parse(value)) }
    };
    context.window = context;
    context.top = iframe ? {} : context;
    const script = source.replace('__SERVICE__', service);
    vm.runInNewContext(script, context);
    return {
        context, messages, panels, videos, events, intervals,
        report: () => context.relayReportPlayerUi?.(),
        reinstall: () => vm.runInNewContext(script, context)
    };
}

function panel(style = {}, parentElement = null, attributes = {}) {
    return { style, parentElement, getAttribute: name => attributes[name],
        getBoundingClientRect: () => ({ width: 400, height: 300, left: 20, top: 20, right: 420, bottom: 320 }) };
}

function video() {
    return { paused: false, ended: false, videoWidth: 1920, videoHeight: 1080,
        srcObject: { getVideoTracks: () => [{ readyState: 'live' }] } };
}

test('reports live gameplay and only publishes state changes', () => {
    const f = fixture();
    assert.deepEqual(f.messages, [{ playing: false, menuVisible: false }]);
    f.videos.push(video()); f.report(); f.report();
    assert.deepEqual(f.messages.at(-1), { playing: true, menuVisible: false });
    assert.equal(f.messages.length, 2);
    f.videos[0].paused = true; f.report();
    assert.deepEqual(f.messages.at(-1), { playing: false, menuVisible: false });
});

test('tracks Boosteroid native menus opened by any input method', () => {
    const f = fixture();
    f.context.menu = { isVisible: true }; f.report();
    assert.equal(f.messages.at(-1).menuVisible, true);
    f.context.menu.isVisible = false; f.report();
    assert.equal(f.messages.at(-1).menuVisible, false);
});

test('tracks visible provider dialogs and ignores hidden or transparent ancestors', () => {
    for (const hidden of [
        panel({ display: 'none' }), panel({ visibility: 'hidden' }), panel({ opacity: '0' }),
        panel({}, null, { 'aria-hidden': 'true' })
    ]) {
        const f = fixture();
        f.panels.push(panel({}, hidden)); f.report();
        assert.equal(f.messages.at(-1).menuVisible, false);
        hidden.style = {}; hidden.getAttribute = () => null; f.report();
        assert.equal(f.messages.at(-1).menuVisible, true);
        f.panels.length = 0; f.report();
        assert.equal(f.messages.at(-1).menuVisible, false);
    }
});

test('detects provider settings routes and restores state on exit', () => {
    const boosteroid = fixture();
    boosteroid.context.location.pathname = '/profile/account/main'; boosteroid.events.popstate();
    assert.equal(boosteroid.messages.at(-1).menuVisible, true);
    boosteroid.context.location.pathname = '/dashboard'; boosteroid.events.popstate();
    assert.equal(boosteroid.messages.at(-1).menuVisible, false);
    const geforce = fixture({ service: 'GEFORCE_NOW', hostname: 'play.geforcenow.com' });
    geforce.context.location.hash = '#/layout/settings/gameplay'; geforce.events.hashchange();
    assert.equal(geforce.messages.at(-1).menuVisible, true);
    geforce.context.location.hash = '#/layout/games'; geforce.events.hashchange();
    assert.equal(geforce.messages.at(-1).menuVisible, false);
    const xbox = fixture({ service: 'XBOX_CLOUD_GAMING', hostname: 'play.xbox.com' });
    xbox.context.location.pathname = '/en-US/play/settings'; xbox.events.popstate();
    assert.equal(xbox.messages.at(-1).menuVisible, true);
    xbox.context.location.pathname = '/en-US/play'; xbox.events.popstate();
    assert.equal(xbox.messages.at(-1).menuVisible, false);
});

test('stops polling when hidden or unloaded and does not stack observers on reinjection', () => {
    const f = fixture(); f.reinstall();
    assert.equal(f.intervals.size, 1);
    f.context.document.hidden = true; f.events.visibilitychange();
    assert.equal(f.intervals.size, 0);
    assert.deepEqual(f.messages.at(-1), { playing: false, menuVisible: false });
    f.context.document.hidden = false; f.events.visibilitychange();
    assert.equal(f.intervals.size, 1);
    f.events.pagehide(); assert.equal(f.intervals.size, 0);
    const before = f.messages.length;
    f.events.pageshow(); assert.equal(f.intervals.size, 1);
    assert.equal(f.messages.length, before + 1);
});

test('does not install in frames, on insecure pages, or on unrelated/lookalike origins', () => {
    for (const options of [
        { iframe: true }, { protocol: 'http:' }, { hostname: 'boosteroid.com.example.org' },
        { hostname: 'xbox.com' }, { hostname: 'geforcenow.com' }
    ]) {
        const f = fixture(options);
        assert.equal(f.intervals.size, 0);
        assert.equal(f.context.relayReportPlayerUi, undefined);
        assert.equal(f.messages.length, 0);
    }
});
