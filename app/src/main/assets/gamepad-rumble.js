// Forward standard Gamepad API effects to Android controller motors.
(() => {
    if (window !== window.top) return;
    if (!window.relayRumble || typeof Gamepad === 'undefined') return;
    const descriptor = Object.getOwnPropertyDescriptor(Gamepad.prototype, 'vibrationActuator');
    const browserActuator = pad => { try { return descriptor?.get?.call(pad) ?? null; } catch (e) { return null; } };
    const actuators = new Map(), pending = new Map(), playing = new Map();
    let sequence = 0;
    relayRumble.onmessage = ({ data }) => {
        const { serial, handled } = JSON.parse(data);
        const request = pending.get(serial);
        pending.delete(serial);
        if (request && !handled) request.fallback();
    };
    const level = value => Math.round(Math.min(1, Math.max(0, Number(value) || 0)) * 65535);
    function send(pad, params, fallback) {
        const serial = ++sequence;
        pending.set(serial, { fallback });
        if (pending.size > 64) pending.delete(pending.keys().next().value);
        const duration = Math.max(0, Number(params?.duration) || 0);
        relayRumble.postMessage(JSON.stringify({ index: pad.index, name: pad.id, serial,
            left: level(params?.strongMagnitude), right: level(params?.weakMagnitude),
            duration: Math.min(5000, Math.max(1, Math.round(duration))) }));
    }
    function cancel(pad) {
        const effect = playing.get(pad.index);
        if (!effect) return;
        clearTimeout(effect.timer);
        playing.delete(pad.index);
        effect.resolve('preempted');
    }
    function actuatorFor(pad) {
        let actuator = actuators.get(pad.index);
        if (!actuator || actuator.id !== pad.id) {
            actuator = { id: pad.id, value: Object.freeze({
                type: 'dual-rumble',
                effects: Object.freeze(['dual-rumble']),
                playEffect(type, params) {
                    if (type !== 'dual-rumble') return Promise.reject(new DOMException('Unsupported effect', 'NotSupportedError'));
                    const duration = Number(params?.duration ?? 0), delay = Number(params?.startDelay ?? 0);
                    if (!Number.isFinite(duration) || !Number.isFinite(delay) || duration < 0 || delay < 0 ||
                        duration > 5000 || delay > 5000) return Promise.reject(new TypeError('Invalid effect duration'));
                    cancel(pad);
                    return new Promise(resolve => {
                        const effect = { resolve, timer: null };
                        playing.set(pad.index, effect);
                        const start = () => {
                            if (playing.get(pad.index) !== effect) return;
                            const values = { ...params, startDelay: 0 };
                            if (!duration) values.strongMagnitude = values.weakMagnitude = 0;
                            send(pad, values, () => {
                                if (playing.get(pad.index) === effect)
                                    browserActuator(pad)?.playEffect?.(type, values)?.catch?.(() => {});
                            });
                            effect.timer = setTimeout(() => {
                                playing.delete(pad.index);
                                resolve('complete');
                            }, duration);
                        };
                        if (delay) {
                            send(pad, {}, () => browserActuator(pad)?.reset?.()?.catch?.(() => {}));
                            effect.timer = setTimeout(start, delay);
                        } else start();
                    });
                },
                reset() {
                    cancel(pad);
                    send(pad, {}, () => browserActuator(pad)?.reset?.()?.catch?.(() => {}));
                    return Promise.resolve('complete');
                }
            }) };
            actuators.set(pad.index, actuator);
        }
        return actuator.value;
    }
    const stop = index => actuators.get(index)?.value.reset();
    window.addEventListener('gamepaddisconnected', event => {
        stop(event.gamepad.index);
        actuators.delete(event.gamepad.index);
    });
    const stopAll = () => { for (const index of actuators.keys()) stop(index); };
    document.addEventListener('visibilitychange', () => { if (document.hidden) stopAll(); });
    window.addEventListener('pagehide', stopAll);
    Object.defineProperty(Gamepad.prototype, 'vibrationActuator', {
        configurable: true, enumerable: true,
        get() { return actuatorFor(this); }
    });
})();
