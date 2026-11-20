<?php
/**
 * Plugin Name: Hojrechi TWA & PWA Verification
 * Description: Adds verified Digital Asset Links and a web app manifest for Hojrechi's trusted Android wrapper. Does not cache or intercept checkout, banking or credit traffic.
 * Version: 1.0.5
 * Author: Hojrechi
 * Requires PHP: 7.4
 * License: Proprietary
 */
if (!defined('ABSPATH')) { exit; }

/**
 * The host already routes unknown /.well-known paths to WordPress.
 * Intercept before normal template handling so no HTML/redirect is emitted.
 */
add_action('parse_request', static function ($wp) {
    $raw = isset($_SERVER['REQUEST_URI']) ? (string) $_SERVER['REQUEST_URI'] : '';
    $path = rawurldecode((string) wp_parse_url($raw, PHP_URL_PATH));
    $map = array(
        '/.well-known/assetlinks.json' => array('assetlinks.json', 'application/json; charset=utf-8'),
        '/manifest.webmanifest' => array('manifest.webmanifest', 'application/manifest+json; charset=utf-8'),
    );
    if (!isset($map[$path])) { return; }
    [$file, $mime] = $map[$path];
    $filePath = plugin_dir_path(__FILE__) . $file;
    if (!is_file($filePath)) {
        status_header(503);
        exit;
    }
    status_header(200);
    header('Content-Type: ' . $mime, true);
    header('X-Content-Type-Options: nosniff', true);
    header('Cache-Control: no-store, max-age=0, must-revalidate', true);
    header('Access-Control-Allow-Origin: *', true);
    // Explicit parentheses are essential. The wrong expression
    // $_SERVER['REQUEST_METHOD'] ?? '' === 'HEAD' exits for *GET* too,
    // returning HTTP 200 with an empty body and breaking TWA verification.
    $method = strtoupper((string) ($_SERVER['REQUEST_METHOD'] ?? 'GET'));
    if ($method === 'HEAD') { exit; }
    readfile($filePath);
    exit;
}, 0);

add_action('wp_head', static function () {
    echo '<link rel="manifest" href="https://hojrechi.com/manifest.webmanifest" />' . "\n";
    echo '<meta name="theme-color" content="#FAF6EF" />' . "\n";
}, 2);

/**
 * The native TWA splash stays over Chrome until the first web paint. On a
 * complex WordPress/WooCommerce homepage, first paint can happen long before
 * images, fonts and the document have finished loading. Paint the *same* logo
 * and orange background above the web page until its load event and first
 * post-load frames. This is isolated to standalone/fullscreen app display and
 * never runs in a regular browser tab, payment iframe, or WordPress admin.
 *
 * No URL, checkout handler, request, redirect, cache or API behavior changes.
 */
add_action('wp_head', static function () {
    $logo_path = plugin_dir_path(__FILE__) . 'assets/splash-logo.svg';
    if (!is_readable($logo_path)) { return; }
    $logo = base64_encode((string) file_get_contents($logo_path));
    if ($logo === '') { return; }

    echo '<style id="hojrechi-twa-loader-v105" data-no-optimize="1">' . "\n";
    echo 'html.hc-twa-loading::before,html.hc-twa-loading::after{content:""!important;position:fixed!important;pointer-events:auto!important;opacity:1;transition:opacity .24s ease!important;}' . "\n";
    echo 'html.hc-twa-loading::before{inset:0!important;background:#F95B00!important;z-index:2147483646!important;}' . "\n";
    echo 'html.hc-twa-loading::after{top:50%!important;left:50%!important;width:min(52vw,260px)!important;height:min(52vw,260px)!important;transform:translate(-50%,-50%)!important;background:url(data:image/svg+xml;base64,' . $logo . ') center/contain no-repeat!important;z-index:2147483647!important;}' . "\n";
    echo 'html.hc-twa-loading.hc-twa-ready::before,html.hc-twa-loading.hc-twa-ready::after{opacity:0!important;pointer-events:none!important;}' . "\n";
    echo '@media(prefers-reduced-motion:reduce){html.hc-twa-loading::before,html.hc-twa-loading::after{transition:none!important;}}' . "\n";
    echo '</style>' . "\n";
    ?>
<script id="hojrechi-twa-loader-script-v105" data-no-optimize="1" data-no-defer="1" data-cfasync="false">
(function () {
    'use strict';
    if (!window.matchMedia || !(
        window.matchMedia('(display-mode: standalone)').matches ||
        window.matchMedia('(display-mode: fullscreen)').matches
    )) return;

    // Only the first document of the TWA tab gets the long splash. Normal
    // WooCommerce navigation, login and checkout must remain responsive.
    var key = 'hojrechi_twa_first_load_v105';
    try { if (window.sessionStorage.getItem(key) === 'done') return; }
    catch (ignored) { /* Private browsing may deny session storage. */ }

    var root = document.documentElement;
    var began = performance.now();
    var done = false;
    var readyQueued = false;
    root.classList.add('hc-twa-loading');

    function reveal() {
        if (done) return;
        done = true;
        root.classList.add('hc-twa-ready');
        try { window.sessionStorage.setItem(key, 'done'); } catch (ignored) {}
        window.setTimeout(function () {
            root.classList.remove('hc-twa-loading', 'hc-twa-ready');
        }, 360);
    }

    function loaded() {
        if (readyQueued || done) return;
        readyQueued = true;
        // At least 1.5s from the start of HTML parsing, but never delay the
        // network: the browser has been loading the website concurrently.
        var remaining = Math.max(0, 1500 - (performance.now() - began));
        window.setTimeout(function () {
            var fonts = document.fonts && document.fonts.ready
                ? document.fonts.ready : Promise.resolve();
            Promise.race([
                fonts,
                new Promise(function (resolve) { window.setTimeout(resolve, 2500); })
            ]).then(function () {
                requestAnimationFrame(function () { requestAnimationFrame(reveal); });
            }, reveal);
        }, remaining);
    }

    if (document.readyState === 'complete') loaded();
    else window.addEventListener('load', loaded, {once: true});

    // Broken third-party assets must not trap a customer behind the loader.
    // After this timeout Chrome can show the site's own error/retry UI.
    window.setTimeout(reveal, 25000);
    window.addEventListener('pageshow', function (event) {
        if (event.persisted) reveal();
    });
})();
</script>
    <?php
}, 3);
