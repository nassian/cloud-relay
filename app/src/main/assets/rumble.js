(() => {
    if (location.origin !== 'https://cloud.boosteroid.com' ||
        !location.pathname.startsWith('/static/streaming/') || !window.relayRumble) return;

    function attach() {
        if (typeof GamepadController === 'undefined' || typeof GamepadController.vibrate !== 'function') return;
        const browserVibrate = GamepadController.vibrate;
        const pending = new Map();
        let sequence = 0;
        relayRumble.onmessage = ({ data }) => {
            const { index, serial, handled } = JSON.parse(data);
            const request = pending.get(index);
            if (!request || request.serial !== serial) return;
            pending.delete(index);
            if (!handled) browserVibrate.apply(GamepadController, request.args);
        };
        GamepadController.vibrate = function(id, left, right) {
            const slot = Object.keys(this.ids).find(key => this.ids[key] === id);
            const pad = this.controllers[slot];
            if (!pad) return browserVibrate.call(this, id, left, right);
            const serial = ++sequence;
            pending.set(pad.index, { serial, args: [id, left, right] });
            relayRumble.postMessage(JSON.stringify({ index: pad.index, name: pad.id, left, right, serial }));
        };
    }
    window.addEventListener('DOMContentLoaded', attach, { once: true });
})();
