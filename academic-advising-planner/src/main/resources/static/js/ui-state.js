(function () {
    'use strict';

    var THEME_KEY = 'edupath-theme';
    var SIDEBAR_KEY = 'edupath-sidebar-collapsed';
    var DESKTOP_RAIL_MIN = 993;

    function getSidebarEl() {
        return document.getElementById('appSidebar')
            || document.getElementById('app-sidebar')
            || document.querySelector('.sidebar');
    }

    function readStoredTheme() {
        try {
            var saved = localStorage.getItem(THEME_KEY);
            if (saved === 'dark' || saved === 'light') {
                return saved;
            }
        } catch (e) {
            // Ignore storage access errors
        }
        return (window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches)
            ? 'dark'
            : 'light';
    }

    function readStoredSidebarCollapsed() {
        try {
            return localStorage.getItem(SIDEBAR_KEY) === 'true';
        } catch (e) {
            return false;
        }
    }

    function syncThemeButtons(theme) {
        var isDark = theme === 'dark';
        document.querySelectorAll('#theme-toggle, .theme-toggle-btn').forEach(function (btn) {
            btn.setAttribute('aria-pressed', isDark ? 'true' : 'false');
            btn.setAttribute('title', isDark ? 'Switch to day mode' : 'Switch to night mode');
        });
    }

    function syncSidebarAccessibility(collapsed) {
        var sidebar = getSidebarEl();
        if (!sidebar) {
            return;
        }
        sidebar.querySelectorAll('.sidebar-collapse-btn, [data-sidebar-action="collapse"]').forEach(function (btn) {
            btn.setAttribute('aria-expanded', collapsed ? 'false' : 'true');
        });
        sidebar.querySelectorAll('.sidebar-logo-toggle, [data-sidebar-action="expand"]').forEach(function (btn) {
            btn.setAttribute('tabindex', collapsed ? '0' : '-1');
            btn.setAttribute('aria-hidden', collapsed ? 'false' : 'true');
        });
    }

    function hideTooltip() {
        var tip = document.getElementById('sidebar-tooltip');
        if (tip) {
            tip.classList.remove('visible', 'is-visible');
            tip.setAttribute('aria-hidden', 'true');
        }
    }

    function applyEduPathTheme(theme) {
        var normalized = theme === 'dark' ? 'dark' : 'light';
        document.documentElement.setAttribute('data-theme', normalized);
        try {
            localStorage.setItem(THEME_KEY, normalized);
        } catch (e) {
            // Ignore storage access errors
        }
        syncThemeButtons(normalized);
        window.dispatchEvent(new CustomEvent('edupath-theme-change', { detail: normalized }));
    }

    function applyEduPathSidebar(collapsed) {
        var isCollapsed = Boolean(collapsed);
        document.documentElement.setAttribute('data-sidebar', isCollapsed ? 'collapsed' : 'expanded');
        document.body.classList.toggle('sidebar-collapsed', isCollapsed);
        var sidebar = getSidebarEl();
        if (sidebar) {
            sidebar.classList.toggle('collapsed', isCollapsed);
        }
        try {
            localStorage.setItem(SIDEBAR_KEY, isCollapsed ? 'true' : 'false');
        } catch (e) {
            // Ignore storage access errors
        }
        syncSidebarAccessibility(isCollapsed);
        if (!isCollapsed) {
            hideTooltip();
        }
    }

    function syncStateFromStorage() {
        var theme = readStoredTheme();
        var collapsed = readStoredSidebarCollapsed();
        document.documentElement.setAttribute('data-theme', theme);
        document.documentElement.setAttribute('data-sidebar', collapsed ? 'collapsed' : 'expanded');
        document.body.classList.toggle('sidebar-collapsed', collapsed);
        var sidebar = getSidebarEl();
        if (sidebar) {
            sidebar.classList.toggle('collapsed', collapsed);
        }
        syncThemeButtons(theme);
        syncSidebarAccessibility(collapsed);
    }

    function ensureTooltipEl() {
        var tip = document.getElementById('sidebar-tooltip');
        if (!tip) {
            tip = document.createElement('div');
            tip.id = 'sidebar-tooltip';
            tip.className = 'sidebar-floating-tooltip';
            tip.setAttribute('role', 'tooltip');
            tip.setAttribute('aria-hidden', 'true');
            document.body.appendChild(tip);
        }
        return tip;
    }

    function bindUiControls() {
        // Theme toggle buttons (header + auth pages)
        document.querySelectorAll('#theme-toggle, .theme-toggle-btn').forEach(function (btn) {
            if (btn.dataset.uiBound === 'true') {
                return;
            }
            btn.dataset.uiBound = 'true';
            btn.addEventListener('click', function (e) {
                e.preventDefault();
                var next = document.documentElement.getAttribute('data-theme') === 'dark' ? 'light' : 'dark';
                applyEduPathTheme(next);
            });
        });

        var sidebar = getSidebarEl();
        if (!sidebar) {
            return;
        }

        // Collapse button (expanded state only)
        sidebar.querySelectorAll('.sidebar-collapse-btn, [data-sidebar-action="collapse"]').forEach(function (btn) {
            if (btn.dataset.uiBound === 'true') {
                return;
            }
            btn.dataset.uiBound = 'true';
            btn.addEventListener('click', function (e) {
                e.preventDefault();
                e.stopPropagation();
                applyEduPathSidebar(true);
            });
        });

        // Logo-to-open toggle (expands ONLY when collapsed; never bound to nav links or whole <aside>)
        sidebar.querySelectorAll('.sidebar-logo-toggle, [data-sidebar-action="expand"]').forEach(function (btn) {
            if (btn.dataset.uiBound === 'true') {
                return;
            }
            btn.dataset.uiBound = 'true';
            btn.addEventListener('click', function (e) {
                if (document.documentElement.getAttribute('data-sidebar') === 'collapsed') {
                    e.preventDefault();
                    e.stopPropagation();
                    applyEduPathSidebar(false);
                }
            });
            btn.addEventListener('keydown', function (e) {
                if (document.documentElement.getAttribute('data-sidebar') === 'collapsed'
                    && (e.key === 'Enter' || e.key === ' ')) {
                    e.preventDefault();
                    e.stopPropagation();
                    applyEduPathSidebar(false);
                }
            });
        });

        // Floating arrowless tooltip for collapsed rail icons
        var tip = ensureTooltipEl();
        sidebar.querySelectorAll('[data-tooltip]').forEach(function (item) {
            if (item.dataset.tipBound === 'true') {
                return;
            }
            item.dataset.tipBound = 'true';

            function showTip() {
                if (document.documentElement.getAttribute('data-sidebar') !== 'collapsed') {
                    return;
                }
                if (window.innerWidth < DESKTOP_RAIL_MIN) {
                    return;
                }
                var label = item.getAttribute('data-tooltip');
                if (!label) {
                    return;
                }
                var rect = item.getBoundingClientRect();
                tip.textContent = label;
                tip.style.left = Math.round(rect.right + 12) + 'px';
                tip.style.top = Math.round(rect.top + rect.height / 2) + 'px';
                tip.classList.add('visible', 'is-visible');
                tip.setAttribute('aria-hidden', 'false');
            }

            item.addEventListener('mouseenter', showTip);
            item.addEventListener('focusin', showTip);
            item.addEventListener('mouseleave', hideTooltip);
            item.addEventListener('focusout', hideTooltip);
            item.addEventListener('click', hideTooltip);
        });

        window.addEventListener('scroll', hideTooltip, true);
        window.addEventListener('resize', hideTooltip);
    }

    document.addEventListener('DOMContentLoaded', function () {
        syncStateFromStorage();
        bindUiControls();
        // Unlock transitions only after the first painted frame
        requestAnimationFrame(function () {
            requestAnimationFrame(function () {
                document.documentElement.classList.remove('preload-transitions');
            });
        });
    });

    // Restore theme & collapsed state when using browser Back/Forward cache (bfcache)
    window.addEventListener('pageshow', function () {
        syncStateFromStorage();
        hideTooltip();
    });
})();
