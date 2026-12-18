// NVIDIA keeps its device-login flow and signed-in player session. Android opens
// the verification link and transports only device-grant token requests.
(() => {
    if (window !== window.top) return;
    let awaitingDevice = false, previousStatus, approved = false, userInfoReady = false;
    function send(value) {
        window.relayGeForceAuth?.postMessage(JSON.stringify(value));
    }
    function status(value) {
        if (value === previousStatus) return;
        previousStatus = value;
        send({ kind: 'status', value });
    }
    function endpoint(value) {
        try {
            const url = new URL(value, location.href);
            return url.origin === 'https://login.nvidia.com' &&
                ['/device/authorize', '/token', '/userinfo', '/client_token'].includes(url.pathname)
                ? url.pathname : null;
        } catch { return null; }
    }
    const replies = new Map();
    let serial = 0;
    if (window.relayGeForceAuth) window.relayGeForceAuth.onmessage = event => {
        let value;
        try { value = JSON.parse(event.data); } catch { return; }
        const request = replies.get(value.id);
        if (!request) return;
        replies.delete(value.id);
        request.cleanup();
        if (value.status > 0) request.resolve(value);
        else request.reject(new TypeError('Device authorization network request failed'));
    };
    function isDeviceGrant(path, method, body) {
        return !!window.relayGeForceAuth && path === '/token' && method === 'POST' &&
            typeof body === 'string' &&
            new URLSearchParams(body).get('grant_type') === 'urn:ietf:params:oauth:grant-type:device_code';
    }
    function deviceGrant(body) {
        const id = ++serial;
        const promise = new Promise((resolve, reject) => {
            let timer;
            const cleanup = () => {
                clearTimeout(timer);
                document.removeEventListener('visibilitychange', watch);
            };
            const watch = () => {
                clearTimeout(timer);
                if (!document.hidden) timer = setTimeout(() => {
                    replies.delete(id); cleanup();
                    send({ kind: 'cancel_device_token', id });
                    reject(new TypeError('Device authorization request timed out'));
                }, 25000);
            };
            document.addEventListener('visibilitychange', watch);
            replies.set(id, { resolve, reject, cleanup });
            watch();
            send({ kind: 'device_token', id, body });
        });
        return { promise, cancel() {
            const request = replies.get(id);
            if (!request) return;
            replies.delete(id); request.cleanup();
            send({ kind: 'cancel_device_token', id });
            request.reject(new DOMException('Request aborted', 'AbortError'));
        } };
    }
    function inspect(path, code, body) {
        if (path === '/device/authorize') {
            if (code !== 200 || !body) { status('request_failed'); return; }
            const url = body.verification_uri_complete;
            if (typeof url !== 'string') { status('request_failed'); return; }
            awaitingDevice = true;
            approved = userInfoReady = false;
            previousStatus = undefined;
            status('waiting');
            send({ kind: 'verification', url });
        } else if (awaitingDevice && path === '/token') {
            if (code === 200) { awaitingDevice = false; approved = true; status('approved'); }
            else if (!code) status('network_error');
            else if (body?.error === 'authorization_pending' || body?.error === 'slow_down') status('waiting');
            else if (body?.error === 'expired_token') status('expired');
            else if (body?.error === 'access_denied') status('denied');
            else status('request_failed');
        } else if (path === '/userinfo' || path === '/client_token') {
            if (code === 200) {
                if (path === '/userinfo') { userInfoReady = true; status('session_ready'); }
                else status('client_ready');
            }
            else if (previousStatus === 'approved') status('session_failed');
        }
    }
    // The device-login sheet can stay open after NVIDIA saves the session.
    // Wait for that exact database write to commit before reopening the library.
    // Observe only the key and transaction completion, never the stored value.
    const put = IDBObjectStore.prototype.put;
    IDBObjectStore.prototype.put = function(value, key) {
        const request = put.apply(this, arguments);
        if (key === 'starfleetSession') this.transaction.addEventListener('complete', () => {
            if (!approved || !userInfoReady) return;
            status('session_saved');
            setTimeout(() => {
                const promptVisible = document.body?.innerText.includes('gfn.link/login');
                const streaming = [...document.querySelectorAll('video')].some(v =>
                    v.srcObject?.getVideoTracks?.().some(t => t.readyState === 'live'));
                if (!document.hidden && promptVisible && !streaming) location.reload();
            }, 500);
        }, { once: true });
        return request;
    };
    const open = XMLHttpRequest.prototype.open, sendRequest = XMLHttpRequest.prototype.send;
    const abort = XMLHttpRequest.prototype.abort;
    const getHeaders = XMLHttpRequest.prototype.getAllResponseHeaders;
    const getHeader = XMLHttpRequest.prototype.getResponseHeader;
    const paths = new WeakMap(), native = new WeakMap();
    XMLHttpRequest.prototype.open = function(method, url, ...rest) {
        const old = native.get(this);
        if (old) {
            old.aborted = true; old.request.cancel(); native.delete(this);
            for (const field of ['readyState', 'status', 'statusText', 'response', 'responseText', 'responseURL']) delete this[field];
        }
        paths.set(this, { path: endpoint(url), method: method.toUpperCase(), async: rest[0] !== false });
        return open.call(this, method, url, ...rest);
    };
    XMLHttpRequest.prototype.getAllResponseHeaders = function() {
        return native.has(this) ? (this.readyState === 4 ? 'content-type: application/json\r\n' : '') : getHeaders.call(this);
    };
    XMLHttpRequest.prototype.getResponseHeader = function(name) {
        return native.has(this) ? (this.readyState === 4 && name.toLowerCase() === 'content-type' ? 'application/json' : null) : getHeader.call(this, name);
    };
    XMLHttpRequest.prototype.abort = function() {
        const state = native.get(this);
        if (!state || state.finished) return abort.call(this);
        state.aborted = true; state.finished = true; state.readyState = 0;
        state.request.cancel();
        this.dispatchEvent(new ProgressEvent('abort'));
        this.dispatchEvent(new ProgressEvent('loadend'));
    };
    XMLHttpRequest.prototype.send = function(...args) {
        const metadata = paths.get(this);
        const path = metadata?.path;
        if (path) this.addEventListener('loadend', () => {
            let body;
            // Successful token/user responses are never read or sent to Android.
            if (path === '/device/authorize' || this.status >= 400) {
                try { body = this.responseType === 'json' ? this.response : JSON.parse(this.responseText); }
                catch { /* Treat unreadable errors as a failed request. */ }
            }
            inspect(path, this.status, body);
        }, { once: true });
        if (metadata?.async && isDeviceGrant(path, metadata.method, args[0])) {
            const state = { request: deviceGrant(args[0]), readyState: 1, status: 0, body: '', aborted: false, finished: false };
            native.set(this, state);
            const response = () => {
                if (!this.responseType || this.responseType === 'text') return state.body;
                if (this.responseType === 'json') { try { return JSON.parse(state.body); } catch { return null; } }
                if (this.responseType === 'arraybuffer') return new TextEncoder().encode(state.body).buffer;
                if (this.responseType === 'blob') return new Blob([state.body], { type: 'application/json' });
                return null;
            };
            Object.defineProperties(this, {
                readyState: { configurable: true, get: () => state.readyState },
                status: { configurable: true, get: () => state.status },
                statusText: { configurable: true, get: () => state.status === 200 ? 'OK' : '' },
                responseURL: { configurable: true, get: () => state.readyState === 4 ? 'https://login.nvidia.com/token' : '' },
                response: { configurable: true, get: response },
                responseText: { configurable: true, get: () => {
                    if (this.responseType && this.responseType !== 'text') throw new DOMException('Response is not text', 'InvalidStateError');
                    return state.body;
                } }
            });
            this.dispatchEvent(new ProgressEvent('loadstart'));
            state.request.promise.then(value => {
                if (state.aborted) return;
                state.status = value.status; state.body = value.body; state.readyState = 4; state.finished = true;
                this.dispatchEvent(new Event('readystatechange'));
                this.dispatchEvent(new ProgressEvent('load'));
                this.dispatchEvent(new ProgressEvent('loadend'));
            }, () => {
                if (state.aborted) return;
                state.readyState = 4; state.finished = true;
                this.dispatchEvent(new Event('readystatechange'));
                this.dispatchEvent(new ProgressEvent('error'));
                this.dispatchEvent(new ProgressEvent('loadend'));
            });
            return;
        }
        return sendRequest.apply(this, args);
    };
    const fetchRequest = window.fetch;
    window.fetch = function(input, ...args) {
        const path = endpoint(typeof input === 'string' || input instanceof URL ? input : input.url);
        const method = (args[0]?.method || input.method || 'GET').toUpperCase();
        const body = args[0]?.body;
        if (isDeviceGrant(path, method, body)) {
            const request = deviceGrant(body), signal = args[0]?.signal;
            if (signal?.aborted) request.cancel();
            const cancel = () => request.cancel();
            signal?.addEventListener('abort', cancel, { once: true });
            return request.promise.then(value => {
                let errorBody;
                if (value.status >= 400) { try { errorBody = JSON.parse(value.body); } catch { /* No JSON error. */ } }
                inspect(path, value.status, errorBody);
                return new Response(value.body, { status: value.status, headers: { 'Content-Type': 'application/json' } });
            }, error => { inspect(path, 0); throw error; })
                .finally(() => signal?.removeEventListener('abort', cancel));
        }
        const request = fetchRequest.call(this, input, ...args);
        if (path) request.then(async response => {
            let body;
            if (path === '/device/authorize' || response.status >= 400) {
                try { body = await response.clone().json(); } catch { /* No response body to inspect. */ }
            }
            inspect(path, response.status, body);
        }, () => inspect(path, 0));
        return request;
    };
})();
