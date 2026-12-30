document.addEventListener('DOMContentLoaded', () => {
    const loginForm = document.getElementById('loginForm');
    if (loginForm) {
        loginForm.addEventListener('submit', async (e) => {
            e.preventDefault();
            const btn = document.getElementById('loginSubmitBtn');
            btn.disabled = true;
            try {
                const email = document.getElementById('email').value.trim();
                const password = document.getElementById('password').value;
                const data = await apiRequest('/api/auth/login', {
                    method: 'POST',
                    body: JSON.stringify({ email, password }),
                });
                setSession(data.token, data.user);
                const params = new URLSearchParams(window.location.search);
                const next = params.get('next');
                if (next && /^[a-zA-Z0-9._-]+\.html$/.test(next)) {
                    window.location.href = next;
                } else {
                    window.location.href = data.user.role === 'ADMIN' ? 'admin.html' : 'dashboard.html';
                }
            } catch (err) {
                showAlert('authAlert', err.message, 'danger');
            } finally {
                btn.disabled = false;
            }
        });
    }

    const registerForm = document.getElementById('registerForm');
    if (registerForm) {
        registerForm.addEventListener('submit', async (e) => {
            e.preventDefault();
            const btn = document.getElementById('registerSubmitBtn');
            const password = document.getElementById('password').value;
            const confirmPassword = document.getElementById('confirmPassword').value;
            if (password !== confirmPassword) {
                showAlert('authAlert', 'Passwords do not match.', 'warning');
                return;
            }
            btn.disabled = true;
            try {
                const payload = {
                    fullName: document.getElementById('fullName').value.trim(),
                    email: document.getElementById('email').value.trim(),
                    password,
                    phone: document.getElementById('phone').value.trim() || null,
                    dateOfBirth: document.getElementById('dateOfBirth').value || null,
                };
                const data = await apiRequest('/api/auth/register', {
                    method: 'POST',
                    body: JSON.stringify(payload),
                });
                setSession(data.token, data.user);
                window.location.href = 'profile.html?welcome=1';
            } catch (err) {
                showAlert('authAlert', err.message, 'danger');
            } finally {
                btn.disabled = false;
            }
        });
    }
});
