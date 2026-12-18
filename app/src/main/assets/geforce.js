// GeForce NOW settings and in-game overlay.
(() => {
    if (window !== window.top) return;
    window.relayOpenMenu = () => {
        // During a game the native adapter sends NVIDIA's Ctrl+G shortcut.
        if (window.relayRead?.()) return false;
        const route = '#/layout/settings/gameplay';
        if (!location.pathname.startsWith('/mall')) { location.href = '/mall/' + route; return true; }
        if (location.hash !== route) location.hash = route;
        // Select the Gameplay tab if the router kept another settings tab.
        let attempts = 0;
        const selectGameplay = () => {
            const tab = [...document.querySelectorAll('[role="tab"]')]
                .find(el => el.textContent.trim().toLowerCase() === 'gameplay');
            if (tab) { if (tab.getAttribute('aria-selected') !== 'true') tab.click(); }
            else if (++attempts < 20) setTimeout(selectGameplay, 100);
        };
        setTimeout(selectGameplay, 0);
        return true;
    };
})();
