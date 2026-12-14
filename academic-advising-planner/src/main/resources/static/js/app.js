(function () {
    'use strict';

    document.addEventListener('DOMContentLoaded', function () {
        var menuToggle = document.getElementById('sidebarToggle');
        var backdrop = document.getElementById('sidebarBackdrop');

        function closeSidebar() {
            document.body.classList.remove('sidebar-open');
            if (menuToggle) {
                menuToggle.setAttribute('aria-expanded', 'false');
            }
        }

        function toggleSidebar() {
            var isOpen = document.body.classList.toggle('sidebar-open');
            if (menuToggle) {
                menuToggle.setAttribute('aria-expanded', isOpen ? 'true' : 'false');
            }
        }

        if (menuToggle) {
            menuToggle.addEventListener('click', toggleSidebar);
        }

        if (backdrop) {
            backdrop.addEventListener('click', closeSidebar);
        }

        // Modal open/close controls
        function closeAllModals() {
            document.querySelectorAll('.modal-overlay.is-open').forEach(function (modal) {
                modal.classList.remove('is-open');
                modal.setAttribute('aria-hidden', 'true');
            });
        }

        document.querySelectorAll('[data-modal-open]').forEach(function (trigger) {
            trigger.addEventListener('click', function () {
                var targetId = trigger.getAttribute('data-modal-open');
                var modal = document.getElementById(targetId);
                if (modal) {
                    modal.classList.add('is-open');
                    modal.setAttribute('aria-hidden', 'false');
                }
            });
        });

        document.querySelectorAll('[data-modal-close]').forEach(function (btn) {
            btn.addEventListener('click', function () {
                var targetId = btn.getAttribute('data-modal-close');
                var modal = targetId ? document.getElementById(targetId) : btn.closest('.modal-overlay');
                if (modal) {
                    modal.classList.remove('is-open');
                    modal.setAttribute('aria-hidden', 'true');
                }
            });
        });

        document.querySelectorAll('.modal-overlay').forEach(function (overlay) {
            overlay.addEventListener('click', function (event) {
                if (event.target === overlay) {
                    overlay.classList.remove('is-open');
                    overlay.setAttribute('aria-hidden', 'true');
                }
            });
        });

        // Collapsible drawer toggle (e.g., Manage Skills drawer)
        document.querySelectorAll('[data-drawer-toggle]').forEach(function (btn) {
            btn.addEventListener('click', function () {
                var targetId = btn.getAttribute('data-drawer-toggle');
                var drawer = document.getElementById(targetId);
                if (drawer) {
                    var isOpen = drawer.classList.toggle('is-open');
                    btn.setAttribute('aria-expanded', isOpen ? 'true' : 'false');
                }
            });
        });

        // Tab switcher (e.g., Advisors / Students tabs)
        document.querySelectorAll('[data-tab-btn]').forEach(function (tabBtn) {
            tabBtn.addEventListener('click', function () {
                var targetTab = tabBtn.getAttribute('data-tab-btn');
                document.querySelectorAll('[data-tab-btn]').forEach(function (btn) {
                    btn.classList.toggle('active', btn === tabBtn);
                });
                document.querySelectorAll('[data-tab-panel]').forEach(function (panel) {
                    panel.classList.toggle('active', panel.getAttribute('data-tab-panel') === targetTab);
                });
            });
        });

        // Notification Bell Dropdown
        var notifBellBtn = document.getElementById('notifBellBtn');
        var notifDropdown = document.getElementById('notifDropdown');

        function closeNotifications() {
            if (notifDropdown) {
                notifDropdown.classList.remove('is-open');
                notifDropdown.setAttribute('aria-hidden', 'true');
            }
            if (notifBellBtn) {
                notifBellBtn.setAttribute('aria-expanded', 'false');
            }
        }

        if (notifBellBtn && notifDropdown) {
            notifBellBtn.addEventListener('click', function (event) {
                event.stopPropagation();
                var isOpen = notifDropdown.classList.toggle('is-open');
                notifDropdown.setAttribute('aria-hidden', isOpen ? 'false' : 'true');
                notifBellBtn.setAttribute('aria-expanded', isOpen ? 'true' : 'false');
            });

            notifDropdown.addEventListener('click', function (event) {
                event.stopPropagation();
            });

            document.addEventListener('click', function () {
                closeNotifications();
            });
        }

        document.addEventListener('keydown', function (event) {
            if (event.key === 'Escape') {
                closeSidebar();
                closeAllModals();
                closeNotifications();
            }
        });
    });
})();
