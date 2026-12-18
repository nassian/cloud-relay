const { test } = require('node:test');
const assert = require('node:assert/strict');
const vm = require('node:vm');
const { readFileSync } = require('node:fs');
const { join } = require('node:path');
const source = readFileSync(join(__dirname, '../../main/assets/video-present.js'), 'utf8');

function element() {
    return {
        parentElement: null, children: [], style: {}, attributes: {},
        setAttribute(name, value) { this.attributes[name] = value; },
        appendChild(child) { child.remove?.(); child.parentElement = this; this.children.push(child); },
        remove() {
            if (!this.parentElement) return;
            this.parentElement.children.splice(this.parentElement.children.indexOf(this), 1);
            this.parentElement = null;
        }
    };
}

function fixture({ frameCallbacks = true } = {}) {
    const parent = element();
    const callbacks = [];
    const video = {
        paused: false, ended: false, videoWidth: 1920, videoHeight: 1080, parentElement: parent,
        srcObject: {}
    };
    if (frameCallbacks) video.requestVideoFrameCallback = fn => { callbacks.push(fn); return callbacks.length; };
    const context = {
        setInterval() {},
        document: {
            hidden: false,
            querySelectorAll: () => [video],
            createElement: () => element(),
            addEventListener() {}
        }
    };
    context.window = context; context.top = context;
    vm.runInNewContext(source, context);
    return {
        context, video, parent,
        get pending() { return callbacks.length; },
        frame() { callbacks.splice(0).forEach(fn => fn(0, {})); }
    };
}

test('each decoded frame repaints a transparent marker beside the live video', () => {
    const f = fixture();
    f.context.relayPresentVideo();
    assert.equal(f.pending, 1);
    f.frame();
    const marker = f.parent.children[0];
    assert.match(marker.style.cssText, /opacity:0\.01/);
    assert.match(marker.style.cssText, /pointer-events:none/);
    assert.equal(marker.attributes['aria-hidden'], 'true');
    const first = marker.style.background;
    f.frame();
    assert.notEqual(marker.style.background, first);
    assert.equal(f.parent.children.length, 1);
    assert.equal(f.pending, 1);
});

test('checking the same video again does not stack frame callbacks', () => {
    const f = fixture();
    f.context.relayPresentVideo();
    f.context.relayPresentVideo();
    assert.equal(f.pending, 1);
});

test('the marker is removed and callbacks stop when the stream ends or the page hides', () => {
    for (const end of [f => { f.video.paused = true; }, f => { f.context.document.hidden = true; }]) {
        const f = fixture();
        f.context.relayPresentVideo();
        f.frame();
        end(f);
        f.context.relayPresentVideo();
        assert.equal(f.parent.children.length, 0);
        f.frame();
        assert.equal(f.pending, 0);
        assert.equal(f.parent.children.length, 0);
    }
});

test('restarting the same video leaves exactly one repaint chain', () => {
    const f = fixture();
    f.context.relayPresentVideo();
    f.video.paused = true;
    f.context.relayPresentVideo();
    f.video.paused = false;
    f.context.relayPresentVideo();
    assert.equal(f.pending, 2);
    f.frame();
    assert.equal(f.pending, 1);
    const marker = f.parent.children[0];
    const first = marker.style.background;
    f.frame();
    assert.notEqual(marker.style.background, first);
    assert.equal(f.pending, 1);
});

test('WebViews without frame callbacks leave the page untouched', () => {
    const f = fixture({ frameCallbacks: false });
    f.context.relayPresentVideo();
    assert.equal(f.parent.children.length, 0);
});
