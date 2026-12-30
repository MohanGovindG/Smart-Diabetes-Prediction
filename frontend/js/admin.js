let adminHospitals = [];

document.addEventListener('DOMContentLoaded', async () => {
    renderNavbar('admin');
    renderFooter();
    if (!requireAdmin()) return;

    await Promise.all([loadAdminStats(), loadAdminUsers(), loadAdminHospitals()]);

    document.getElementById('addHospitalForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            const payload = {
                hospitalName: document.getElementById('hName').value.trim(),
                address: document.getElementById('hAddress').value.trim() || null,
                phone: document.getElementById('hPhone').value.trim() || null,
                latitude: Number(document.getElementById('hLat').value),
                longitude: Number(document.getElementById('hLng').value),
                website: document.getElementById('hWebsite').value.trim() || null,
                source: 'ADMIN_ENTRY',
                verificationStatus: document.getElementById('hVerified').checked ? 'VERIFIED_SPECIALIST' : 'GENERAL_LISTING',
            };
            const created = await apiRequest('/api/admin/hospitals', {
                method: 'POST',
                body: JSON.stringify(payload),
            });

            if (document.getElementById('hVerified').checked) {
                await apiRequest(`/api/admin/hospitals/${created.hospitalId}/services`, {
                    method: 'POST',
                    body: JSON.stringify({ serviceName: 'Diabetes Specialist', verified: true }),
                });
            }

            e.target.reset();
            showAlert('adminAlert', `Hospital "${created.hospitalName}" added.`, 'success');
            await Promise.all([loadAdminStats(), loadAdminHospitals()]);
        } catch (err) {
            showAlert('adminAlert', err.message, 'danger');
        }
    });
});

async function loadAdminStats() {
    try {
        const s = await apiRequest('/api/admin/stats');
        document.getElementById('statUsers').textContent = s.totalUsers;
        document.getElementById('statTotalAssessments').textContent = s.totalAssessments;
        document.getElementById('statHospitals').textContent = s.totalHospitals;
        document.getElementById('statVerifiedHospitals').textContent = s.verifiedSpecialistHospitals;
        document.getElementById('statPendingReminders').textContent = s.pendingReminders;
    } catch (err) {
        showAlert('adminAlert', err.message, 'danger');
    }
}

async function loadAdminUsers() {
    const tbody = document.getElementById('adminUsersBody');
    try {
        const users = await apiRequest('/api/admin/users');
        tbody.innerHTML = users.map((u) => `
            <tr>
                <td>#${u.userId}</td>
                <td class="fw-semibold">${escapeHtml(u.fullName)}</td>
                <td>${escapeHtml(u.email)}</td>
                <td><span class="badge ${u.role === 'ADMIN' ? 'bg-dark' : 'bg-light text-dark border'}">${escapeHtml(u.role)}</span></td>
                <td>${u.assessmentCount}</td>
                <td>${formatDateTime(u.createdAt)}</td>
            </tr>`).join('');
    } catch (err) {
        tbody.innerHTML = `<tr><td colspan="6" class="text-danger">${escapeHtml(err.message)}</td></tr>`;
    }
}

async function loadAdminHospitals() {
    const tbody = document.getElementById('adminHospitalsBody');
    try {
        adminHospitals = await apiRequest('/api/admin/hospitals');
        tbody.innerHTML = adminHospitals.map((h) => {
            const services = (h.services || []).map((s) => `
                <div class="d-inline-flex align-items-center gap-1 me-2 mb-1 badge ${s.verified ? 'bg-success-subtle text-success border border-success-subtle' : 'bg-light text-secondary border'}">
                    <span>${escapeHtml(s.serviceName)}</span>
                    <button class="btn btn-link btn-sm p-0 ms-1 text-decoration-none" title="Toggle verified"
                        onclick="toggleVerify(${s.serviceId}, ${!s.verified})">
                        <i class="bi ${s.verified ? 'bi-patch-check-fill text-success' : 'bi-patch-plus text-muted'}"></i>
                    </button>
                </div>`).join('');

            return `
            <tr>
                <td>
                    <div class="fw-semibold">${escapeHtml(h.hospitalName)}</div>
                    <div class="small text-muted">${escapeHtml(h.address || '—')}</div>
                    <div class="small text-muted">${escapeHtml(h.source)} &middot; ${h.latitude}, ${h.longitude}</div>
                </td>
                <td>
                    ${h.hasVerifiedDiabetesSpecialist
                        ? '<span class="badge-verified">Verified Specialist</span>'
                        : '<span class="badge-general">General Listing</span>'}
                </td>
                <td>
                    <div class="mb-2">${services || '<span class="text-muted small">No services listed</span>'}</div>
                    <button class="btn btn-sm btn-outline-brand py-0 px-2" onclick="promptAddService(${h.hospitalId})">
                        + Add Service
                    </button>
                </td>
                <td>
                    <button class="btn btn-sm btn-outline-danger" onclick="deleteHospital(${h.hospitalId}, '${escapeHtml(h.hospitalName).replace(/'/g, "\\'")}')">
                        <i class="bi bi-trash"></i>
                    </button>
                </td>
            </tr>`;
        }).join('');
    } catch (err) {
        tbody.innerHTML = `<tr><td colspan="4" class="text-danger">${escapeHtml(err.message)}</td></tr>`;
    }
}

async function toggleVerify(serviceId, verified) {
    try {
        await apiRequest(`/api/admin/services/${serviceId}/verify`, {
            method: 'PATCH',
            body: JSON.stringify({ verified }),
        });
        await Promise.all([loadAdminStats(), loadAdminHospitals()]);
    } catch (err) {
        showAlert('adminAlert', err.message, 'danger');
    }
}

async function promptAddService(hospitalId) {
    const name = prompt('Enter service name (e.g., Diabetes Specialist, Endocrinology, HbA1c Lab):');
    if (!name || !name.trim()) return;
    const verified = confirm('Mark this service as VERIFIED?');
    try {
        await apiRequest(`/api/admin/hospitals/${hospitalId}/services`, {
            method: 'POST',
            body: JSON.stringify({ serviceName: name.trim(), verified }),
        });
        await Promise.all([loadAdminStats(), loadAdminHospitals()]);
    } catch (err) {
        showAlert('adminAlert', err.message, 'danger');
    }
}

async function deleteHospital(hospitalId, name) {
    if (!confirm(`Delete "${name}" from the directory?`)) return;
    try {
        await apiRequest(`/api/admin/hospitals/${hospitalId}`, { method: 'DELETE' });
        showAlert('adminAlert', `Removed "${name}".`, 'info');
        await Promise.all([loadAdminStats(), loadAdminHospitals()]);
    } catch (err) {
        showAlert('adminAlert', err.message, 'danger');
    }
}
