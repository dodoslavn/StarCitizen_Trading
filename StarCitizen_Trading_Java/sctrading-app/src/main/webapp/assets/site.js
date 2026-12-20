// Jumping to a commodity from a side panel should make it obvious which one
// landed, since the cards look alike. The CSS :target outline does the work;
// this only keeps the panels in sync with where you are.
(function () {
    'use strict';

    var panelLinks = document.querySelectorAll('.panel a[href^="#"]');
    if (!panelLinks.length) return;

    function markCurrent() {
        var hash = window.location.hash;
        panelLinks.forEach(function (link) {
            link.classList.toggle('current', link.getAttribute('href') === hash);
        });
    }

    window.addEventListener('hashchange', markCurrent);
    markCurrent();
})();
