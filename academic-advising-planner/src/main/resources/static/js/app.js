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

        // Collapsible Desktop Sidebar Rail (persisted in localStorage)
        var collapseBtn = document.getElementById('sidebarCollapseBtn');
        var SIDEBAR_KEY = 'edupath.sidebar.collapsed';

        function applySidebarCollapsed(collapsed) {
            document.body.classList.toggle('sidebar-collapsed', collapsed);
            if (collapseBtn) {
                collapseBtn.innerHTML = collapsed ? '&raquo;' : '&laquo;';
                collapseBtn.setAttribute('aria-expanded', collapsed ? 'false' : 'true');
                collapseBtn.setAttribute('aria-label', collapsed ? 'Expand sidebar' : 'Collapse sidebar');
                collapseBtn.setAttribute('title', collapsed ? 'Expand sidebar' : 'Collapse sidebar');
            }
        }

        try {
            if (window.localStorage && localStorage.getItem(SIDEBAR_KEY) === 'true') {
                applySidebarCollapsed(true);
            }
        } catch (ignored) {
            // Ignore storage access errors
        }

        if (collapseBtn) {
            collapseBtn.addEventListener('click', function () {
                var nextCollapsed = !document.body.classList.contains('sidebar-collapsed');
                applySidebarCollapsed(nextCollapsed);
                try {
                    if (window.localStorage) {
                        localStorage.setItem(SIDEBAR_KEY, String(nextCollapsed));
                    }
                } catch (ignored) {
                    // Ignore storage access errors
                }
            });
        }

        // Vector SVG Password Visibility Toggles
        document.querySelectorAll('[data-password-toggle]').forEach(function (btn) {
            btn.addEventListener('click', function () {
                var targetId = btn.getAttribute('data-password-toggle');
                var input = targetId ? document.getElementById(targetId) : null;
                if (!input) {
                    return;
                }
                var show = input.type === 'password';
                input.type = show ? 'text' : 'password';
                btn.classList.toggle('is-revealed', show);
                btn.setAttribute('aria-label', show ? 'Hide password' : 'Show password');
            });
        });

        // Quick-Insert Advisor Feedback Chips
        document.querySelectorAll('.js-feedback-chip').forEach(function (chip) {
            chip.addEventListener('click', function () {
                var targetId = chip.getAttribute('data-target-textarea');
                var snippet = chip.getAttribute('data-snippet') || '';
                var textarea = targetId ? document.getElementById(targetId) : null;
                if (!textarea || !snippet) {
                    return;
                }
                var current = textarea.value ? textarea.value.trim() : '';
                if (!current) {
                    textarea.value = snippet;
                } else if (current.indexOf(snippet) === -1) {
                    textarea.value = current + '\n' + snippet;
                }
                textarea.focus();
            });
        });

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

        function resolveCsrfHeaderAndToken() {
            var metaToken = document.querySelector('meta[name="_csrf"]');
            var metaHeader = document.querySelector('meta[name="_csrf_header"]');
            if (metaToken && metaHeader) {
                return { header: metaHeader.getAttribute('content'), token: metaToken.getAttribute('content') };
            }
            var formToken = document.querySelector('#headerLogoutForm input[name="_csrf"]')
                || document.querySelector('input[name="_csrf"]');
            if (formToken) {
                return { header: 'X-CSRF-TOKEN', token: formToken.value };
            }
            return null;
        }

        function buildCsrfHeaders() {
            var headers = { 'Accept': 'application/json' };
            var csrf = resolveCsrfHeaderAndToken();
            if (csrf && csrf.token) {
                headers[csrf.header] = csrf.token;
            }
            return headers;
        }

        function updateUnreadBadge(unreadCount) {
            var badge = document.getElementById('notifBadgeCount');
            var unreadText = document.getElementById('notifUnreadText');
            if (unreadText && typeof unreadCount === 'number') {
                unreadText.textContent = unreadCount + ' unread';
            }
            if (badge && typeof unreadCount === 'number') {
                if (unreadCount <= 0) {
                    badge.style.display = 'none';
                } else {
                    badge.style.display = 'inline-flex';
                    badge.textContent = unreadCount > 99 ? '99+' : String(unreadCount);
                }
            }
        }

        function clearUnreadVisualState() {
            document.querySelectorAll('.notif-item.is-unread').forEach(function (row) {
                row.classList.remove('is-unread');
                var dot = row.querySelector('.notif-dot');
                if (dot) dot.remove();
                var viewBtn = row.querySelector('.js-notif-view-btn');
                if (viewBtn) viewBtn.setAttribute('data-notif-unread', 'false');
            });
            updateUnreadBadge(0);
        }

        function syncNotificationEmptyState() {
            var listContainer = document.getElementById('notifListContainer');
            var emptyState = document.getElementById('notifEmptyState');
            var clearBtn = document.getElementById('notifClearAllBtn');
            var remaining = listContainer ? listContainer.querySelectorAll('.notif-item').length : 0;
            if (remaining === 0) {
                if (listContainer) listContainer.style.display = 'none';
                if (emptyState) emptyState.style.display = 'block';
                if (clearBtn) clearBtn.style.display = 'none';
            }
        }

        // Notification Bell Dropdown + Auto-Mark-All-Read on Open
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

                if (isOpen && document.querySelector('.notif-item.is-unread')) {
                    fetch('/api/notifications/mark-all-read', {
                        method: 'POST',
                        headers: buildCsrfHeaders()
                    })
                    .then(function (resp) { return resp.ok ? resp.json() : null; })
                    .then(function (data) {
                        if (data) {
                            clearUnreadVisualState();
                        }
                    })
                    .catch(function (err) {
                        console.warn('Auto mark-all-read failed:', err);
                    });
                }
            });

            notifDropdown.addEventListener('click', function (event) {
                event.stopPropagation();
            });

            document.addEventListener('click', function () {
                closeNotifications();
            });
        }

        // Individual Notification Delete inside Dropdown
        document.querySelectorAll('.js-notif-delete-btn').forEach(function (btn) {
            btn.addEventListener('click', function (event) {
                event.stopPropagation();
                var notifId = btn.getAttribute('data-notif-id');
                if (!notifId) return;

                fetch('/api/notifications/' + notifId + '/delete', {
                    method: 'POST',
                    headers: buildCsrfHeaders()
                })
                .then(function (resp) { return resp.ok ? resp.json() : null; })
                .then(function (data) {
                    if (!data) return;
                    var row = document.querySelector('[data-notif-row-id="' + notifId + '"]');
                    if (row) row.remove();
                    if (typeof data.unreadCount === 'number') {
                        updateUnreadBadge(data.unreadCount);
                    }
                    syncNotificationEmptyState();
                })
                .catch(function (err) {
                    console.warn('Notification delete failed:', err);
                });
            });
        });

        // Clear All Notifications inside Dropdown
        var clearAllBtn = document.getElementById('notifClearAllBtn');
        if (clearAllBtn) {
            clearAllBtn.addEventListener('click', function (event) {
                event.stopPropagation();
                fetch('/api/notifications/clear', {
                    method: 'POST',
                    headers: buildCsrfHeaders()
                })
                .then(function (resp) { return resp.ok ? resp.json() : null; })
                .then(function (data) {
                    if (!data) return;
                    document.querySelectorAll('#notifListContainer .notif-item').forEach(function (row) {
                        row.remove();
                    });
                    updateUnreadBadge(0);
                    syncNotificationEmptyState();
                })
                .catch(function (err) {
                    console.warn('Clear all notifications failed:', err);
                });
            });
        }

        // Full Notification Message Modal + Live Mark-As-Read API
        var detailModal = document.getElementById('notificationDetailModal');
        var detailTitle = document.getElementById('notifDetailTitle');
        var detailTime = document.getElementById('notifDetailTime');
        var detailMessage = document.getElementById('notifDetailMessage');
        var detailOpenLink = document.getElementById('notifDetailOpenLink');

        document.querySelectorAll('.js-notif-view-btn').forEach(function (btn) {
            btn.addEventListener('click', function () {
                var notifId = btn.getAttribute('data-notif-id');
                var title = btn.getAttribute('data-notif-title') || 'Notification';
                var message = btn.getAttribute('data-notif-message') || '';
                var time = btn.getAttribute('data-notif-time') || '';
                var openUrl = btn.getAttribute('data-notif-open-url') || '';
                var isUnread = btn.getAttribute('data-notif-unread') === 'true';

                if (detailTitle) detailTitle.textContent = title;
                if (detailTime) detailTime.textContent = time;
                if (detailMessage) detailMessage.textContent = message;
                if (detailOpenLink) {
                    if (openUrl) {
                        detailOpenLink.setAttribute('href', openUrl);
                        detailOpenLink.style.display = 'inline-flex';
                    } else {
                        detailOpenLink.style.display = 'none';
                    }
                }

                closeNotifications();
                if (detailModal) {
                    detailModal.classList.add('is-open');
                    detailModal.setAttribute('aria-hidden', 'false');
                }

                if (isUnread && notifId) {
                    fetch('/api/notifications/' + notifId + '/read', {
                        method: 'POST',
                        headers: buildCsrfHeaders()
                    })
                    .then(function (resp) { return resp.ok ? resp.json() : null; })
                    .then(function (data) {
                        if (!data) return;
                        btn.setAttribute('data-notif-unread', 'false');
                        var row = document.querySelector('[data-notif-row-id="' + notifId + '"]');
                        if (row) {
                            row.classList.remove('is-unread');
                            var dot = row.querySelector('.notif-dot');
                            if (dot) dot.remove();
                        }
                        if (typeof data.unreadCount === 'number') {
                            updateUnreadBadge(data.unreadCount);
                        }
                    })
                    .catch(function (err) {
                        console.warn('Notification read update failed:', err);
                    });
                }
            });
        });

        document.addEventListener('keydown', function (event) {
            if (event.key === 'Escape') {
                closeSidebar();
                closeAllModals();
                closeNotifications();
            }
        });
    });
})();
