document.addEventListener('DOMContentLoaded', async () => {
    renderNavbar('profile');
    renderFooter();
    if (!requireAuth()) return;

    const params = new URLSearchParams(window.location.search);
    if (params.get('welcome') === '1') {
        showAlert('profileAlert', 'Account created! Please complete your basic health details to unlock pre-filled BMI and risk estimates.', 'success');
    }

    try {
        const p = await apiRequest('/api/profile');
        document.getElementById('fullName').value = p.fullName || '';
        document.getElementById('email').value = p.email || '';
        document.getElementById('phone').value = p.phone || '';
        document.getElementById('dateOfBirth').value = p.dateOfBirth || '';
        if (p.age) document.getElementById('age').value = p.age;
        if (p.gender) document.getElementById('gender').value = p.gender;
        if (p.heightCm) document.getElementById('heightCm').value = p.heightCm;
        if (p.weightKg) document.getElementById('weightKg').value = p.weightKg;
        document.getElementById('familyHistory').value = p.familyHistory ? 'true' : 'false';
        document.getElementById('activityLevel').value = p.activityLevel || 'MODERATE';

        if (p.calculatedBmi) {
            document.getElementById('profileBmiSummary').innerHTML = `
                <div class="p-3 rounded-3 bg-light border">
                    <div class="small text-muted">Current Saved BMI</div>
                    <div class="fs-4 fw-bold" style="color:var(--brand-primary)">${Number(p.calculatedBmi).toFixed(2)} kg/m²</div>
                    <div class="small">WHO: <strong>${escapeHtml(p.bmiCategory)}</strong></div>
                    <div class="small">Asian Indian threshold: <strong>${escapeHtml(p.asianIndianBmiCategory)}</strong></div>
                </div>`;
        }
    } catch (err) {
        showAlert('profileAlert', err.message, 'danger');
    }

    document.getElementById('profileForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        const btn = document.getElementById('saveProfileBtn');
        btn.disabled = true;
        try {
            const payload = {
                fullName: document.getElementById('fullName').value.trim(),
                phone: document.getElementById('phone').value.trim() || null,
                dateOfBirth: document.getElementById('dateOfBirth').value || null,
                age: Number(document.getElementById('age').value),
                gender: document.getElementById('gender').value || null,
                heightCm: Number(document.getElementById('heightCm').value),
                weightKg: Number(document.getElementById('weightKg').value),
                familyHistory: document.getElementById('familyHistory').value === 'true',
                activityLevel: document.getElementById('activityLevel').value,
            };
            const updated = await apiRequest('/api/profile', {
                method: 'PUT',
                body: JSON.stringify(payload),
            });
            const u = getCurrentUser();
            if (u) {
                u.fullName = updated.fullName;
                localStorage.setItem(USER_KEY, JSON.stringify(u));
            }
            document.getElementById('profileBmiSummary').innerHTML = `
                <div class="p-3 rounded-3 bg-light border">
                    <div class="small text-muted">Current Saved BMI</div>
                    <div class="fs-4 fw-bold" style="color:var(--brand-primary)">${Number(updated.calculatedBmi).toFixed(2)} kg/m²</div>
                    <div class="small">WHO: <strong>${escapeHtml(updated.bmiCategory)}</strong></div>
                    <div class="small">Asian Indian threshold: <strong>${escapeHtml(updated.asianIndianBmiCategory)}</strong></div>
                </div>`;
            showAlert('profileAlert', 'Health profile updated successfully.', 'success');
        } catch (err) {
            showAlert('profileAlert', err.message, 'danger');
        } finally {
            btn.disabled = false;
        }
    });
});
