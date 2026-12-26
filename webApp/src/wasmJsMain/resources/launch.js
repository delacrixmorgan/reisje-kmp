/*
 * What happens round the app: it starts it under the still arrow in index.html, says so when that doesn't
 * work, and keeps the site for the next visit (service-worker.js).
 *
 * Browsers too old for the app must be able to read this file, so it's written without the newest syntax.
 */
(function () {
    'use strict';

    const dutch = /^nl\b/i.test(navigator.language || '');
    const texts = dutch
        ? {
            old: 'Je browser is te oud voor Reisje. Werk hem bij en open deze pagina opnieuw.',
            failed: 'Reisje kon niet laden. Controleer je verbinding en probeer het opnieuw.',
            retry: 'Opnieuw proberen',
        }
        : {
            old: 'Your browser is too old for Reisje. Update it, then open this page again.',
            failed: 'Reisje couldn’t load. Check your connection, then try again.',
            retry: 'Try again',
        };
    const workers = navigator.serviceWorker;
    let launched = false;

    /** The smallest module with a WasmGC type in it. The app is made of those. */
    function canRunTheApp() {
        try {
            return WebAssembly.validate(new Uint8Array([0, 97, 115, 109, 1, 0, 0, 0, 1, 5, 1, 95, 1, 120, 0]));
        } catch (e) {
            return false;
        }
    }

    function showProblem(text, canRetry) {
        if (launched) return;
        document.documentElement.lang = dutch ? 'nl' : 'en';
        document.getElementById('launch-wait').hidden = true;
        const problem = document.getElementById('launch-problem');
        const button = problem.querySelector('button');
        problem.querySelector('p').textContent = text;
        button.textContent = texts.retry;
        button.hidden = !canRetry;
        button.onclick = function () { location.reload(); };
        problem.hidden = false;
    }

    function failed() {
        showProblem(texts.failed, true);
    }

    /**
     * A new version was downloaded during an earlier visit. It takes over here, before anything of the old one
     * runs, and the page starts again with it. Not while the site is in view in another window, which
     * still needs the old files: then the answer is no.
     */
    function useNewVersion() {
        if (!workers || !workers.controller) return Promise.resolve();
        return workers.getRegistration().then(function (registration) {
            const next = registration && registration.waiting;
            if (!next) return;
            return new Promise(function (goOn) {
                workers.addEventListener('controllerchange', function () { if (!launched) location.reload(); });
                const answer = new MessageChannel();
                answer.port1.onmessage = function (event) { if (!event.data) goOn(); };
                next.postMessage('take over', [answer.port2]);
                // Never let an update keep the app closed.
                setTimeout(goOn, 3000);
            });
        }).catch(function () {});
    }

    function startTheApp() {
        const script = document.createElement('script');
        script.src = 'webApp.js';
        script.onerror = failed;
        document.head.appendChild(script);
    }

    // Main.kt says this once the app has drawn the same picture itself.
    document.addEventListener('reisje-launched', function () {
        launched = true;
        document.getElementById('launch').remove();
        // Only now: the files the page has just loaded come from the browser's cache then, not twice from the server.
        // Only the published site has the file, so there's nothing to keep during development.
        if (workers) workers.register('service-worker.js', { updateViaCache: 'none' }).catch(function () {});
    }, { once: true });

    if (!canRunTheApp()) return showProblem(texts.old, false);
    window.addEventListener('error', failed);
    window.addEventListener('unhandledrejection', failed);
    useNewVersion().then(startTheApp);
})();
