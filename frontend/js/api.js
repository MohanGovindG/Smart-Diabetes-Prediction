/**
 * Shared API helper, auth storage, and navbar rendering.
 * Default backend URL: http://localhost:8080
 * Override in browser console if needed: localStorage.setItem('apiBaseUrl', 'https://your-api')
 */
const API_BASE = localStorage.getItem('apiBaseUrl') || 'http://localhost:8080';
const TOKEN_KEY = 'sd_jwt_token';
const USER_KEY = 'sd_user_info';

function getToken() {
    return localStorage.getItem(TOKEN_KEY);
}

function getCurrentUser() {
    try {
        const raw = localStorage.getItem(USER_KEY);
        return raw ? JSON.parse(raw) : null;
    } catch {
        return null;
    }
}

function setSession(token, user) {
    localStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem(USER_KEY, JSON.stringify(user));
}

function clearSession() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
}

function isLoggedIn() {
    return Boolean(getToken() && getCurrentUser());
}

function requireAuth() {
    if (!isLoggedIn()) {
        const next = encodeURIComponent(window.location.pathname.split('/').pop() || 'dashboard.html');
        window.location.href = `login.html?next=${next}`;
        return false;
    }
    return true;
}

function requireAdmin() {
    if (!requireAuth()) return false;
    const user = getCurrentUser();
    if (!user || (user.role || '').toUpperCase() !== 'ADMIN') {
        alert('Admin access is required to view this page.');
        window.location.href = 'dashboard.html';
        return false;
    }
    return true;
}

async function apiRequest(path, options = {}) {
    const headers = Object.assign({ 'Content-Type': 'application/json' }, options.headers || {});
    const token = getToken();
    if (token) {
        headers['Authorization'] = `Bearer ${token}`;
    }

    const res = await fetch(`${API_BASE}${path}`, {
        ...options,
        headers,
    });

    if (res.status === 204) {
        return null;
    }

    let data = null;
    const contentType = res.headers.get('content-type') || '';
    if (contentType.includes('application/json')) {
        data = await res.json();
    } else {
        const text = await res.text();
        data = text ? { message: text } : null;
    }

    if (!res.ok) {
        if (res.status === 401 && token && !path.includes('/api/auth/login')) {
            clearSession();
        }
        const msg = (data && data.message) ? data.message : `Request failed (HTTP ${res.status})`;
        const err = new Error(msg);
        err.status = res.status;
        err.data = data;
        throw err;
    }

    return data;
}

function showAlert(containerId, message, type = 'info') {
    const el = document.getElementById(containerId);
    if (!el) return;
    const icon = type === 'danger' ? 'bi-exclamation-triangle-fill'
        : type === 'success' ? 'bi-check-circle-fill'
        : type === 'warning' ? 'bi-info-circle-fill'
        : 'bi-info-circle-fill';
    el.innerHTML = `
        <div class="alert alert-${type} alert-dismissible fade show d-flex align-items-center gap-2" role="alert">
            <i class="bi ${icon}"></i>
            <div>${escapeHtml(message)}</div>
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
        </div>`;
}

function escapeHtml(str) {
    if (str === null || str === undefined) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

function formatDateTime(iso) {
    if (!iso) return '—';
    const d = new Date(iso);
    if (Number.isNaN(d.getTime())) return iso;
    return d.toLocaleString(undefined, {
        year: 'numeric',
        month: 'short',
        day: 'numeric',
        hour: '2-digit',
        minute: '2-digit',
    });
}

function renderNavbar(activePage) {
    const navRoot = document.getElementById('appNavbar');
    if (!navRoot) return;

    const user = getCurrentUser();
    const loggedIn = isLoggedIn();
    const isAdmin = loggedIn && user && (user.role || '').toUpperCase() === 'ADMIN';

    const link = (href, label, key, icon) => `
        <li class="nav-item">
            <a class="nav-link ${activePage === key ? 'active' : ''}" href="${href}">
                <i class="bi ${icon} me-1"></i>${label}
            </a>
        </li>`;

    navRoot.innerHTML = `
    <nav class="navbar navbar-expand-lg navbar-medical sticky-top">
        <div class="container">
            <a class="navbar-brand d-flex align-items-center gap-2 fw-bold text-dark" href="index.html">
                <span class="brand-mark"><i class="bi bi-heart-pulse-fill"></i></span>
                <span>Smart<span style="color:var(--brand-primary)">Diabetes</span></span>
            </a>
            <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#mainNav">
                <span class="navbar-toggler-icon"></span>
            </button>
            <div class="collapse navbar-collapse" id="mainNav">
                <ul class="navbar-nav me-auto mb-2 mb-lg-0 gap-lg-1">
                    ${loggedIn ? link('dashboard.html', 'Dashboard', 'dashboard', 'bi-grid') : link('index.html', 'Home', 'home', 'bi-house')}
                    ${link('bmi.html', 'BMI', 'bmi', 'bi-calculator')}
                    ${loggedIn ? link('prediction.html', 'Risk Estimate', 'prediction', 'bi-activity') : ''}
                    ${link('hospitals.html', 'Hospitals', 'hospitals', 'bi-geo-alt')}
                    ${loggedIn ? link('history.html', 'History', 'history', 'bi-clock-history') : ''}
                    ${loggedIn ? link('profile.html', 'Profile', 'profile', 'bi-person-lines-fill') : ''}
                    ${isAdmin ? link('admin.html', 'Admin', 'admin', 'bi-shield-check') : ''}
                </ul>
                <div class="d-flex align-items-center gap-2">
                    ${loggedIn ? `
                        <span class="small text-muted d-none d-xl-inline">
                            <i class="bi bi-person-circle me-1"></i>${escapeHtml(user.fullName)}
                        </span>
                        <button class="btn btn-sm btn-outline-secondary" id="logoutBtn">
                            <i class="bi bi-box-arrow-right me-1"></i>Logout
                        </button>
                    ` : `
                        <a href="login.html" class="btn btn-sm btn-outline-brand">Login</a>
                        <a href="register.html" class="btn btn-sm btn-brand">Register</a>
                    `}
                </div>
            </div>
        </div>
    </nav>`;

    const logoutBtn = document.getElementById('logoutBtn');
    if (logoutBtn) {
        logoutBtn.addEventListener('click', () => {
            clearSession();
            window.location.href = 'index.html';
        });
    }
}

function renderFooter() {
    const root = document.getElementById('appFooter');
    if (!root) return;
    root.innerHTML = `
    <footer class="footer-medical py-4 mt-5">
        <div class="container d-flex flex-column flex-md-row justify-content-between align-items-center gap-2">
            <div>
                <strong>Smart Diabetes Risk Prediction System</strong> &middot; Educational Healthcare Assistance Prototype
            </div>
            <div class="text-center text-md-end">
                Not a medical diagnosis tool. Always consult a qualified healthcare professional.
            </div>
        </div>
    </footer>`;
}
