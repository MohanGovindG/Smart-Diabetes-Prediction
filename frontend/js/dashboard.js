document.addEventListener('DOMContentLoaded', async () => {
    renderNavbar('dashboard');
    renderFooter();
    if (!requireAuth()) return;

    const user = getCurrentUser();
    document.getElementById('welcomeName').textContent = user.fullName || 'User';

    await Promise.all([loadProfileSummary(), loadHistorySummary(), loadReminders(), checkSystemHealth()]);

    const remForm = document.getElementById('reminderForm');
    remForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            const payload = {
                reminderType: document.getElementById('reminderType').value,
                notes: document.getElementById('reminderNotes').value.trim() || null,
                reminderDate: document.getElementById('reminderDate').value,
            };
            await apiRequest('/api/reminders', { method: 'POST', body: JSON.stringify(payload) });
            remForm.reset();
            showAlert('dashboardAlert', 'Health reminder added.', 'success');
            await loadReminders();
        } catch (err) {
            showAlert('dashboardAlert', err.message, 'danger');
        }
    });
});

async function loadProfileSummary() {
    try {
        const p = await apiRequest('/api/profile');
        if (p.calculatedBmi !== null && p.calculatedBmi !== undefined) {
            document.getElementById('statBmi').textContent = Number(p.calculatedBmi).toFixed(2);
            document.getElementById('statBmiCat').textContent = p.asianIndianBmiCategory || p.bmiCategory || 'Calculated';
        } else {
            document.getElementById('statBmi').textContent = '—';
            document.getElementById('statBmiCat').innerHTML = '<a href="profile.html">Complete health profile</a>';
        }
    } catch (err) {
        console.error(err);
    }
}

async function loadHistorySummary() {
    try {
        const items = await apiRequest('/api/assessments/history');
        document.getElementById('statAssessments').textContent = items.length;
        const latestPred = items.find((i) => i.riskProbability !== null && i.riskProbability !== undefined);
        if (latestPred) {
            document.getElementById('statLatestEstimate').textContent = `${(Number(latestPred.riskProbability) * 100).toFixed(1)}%`;
            document.getElementById('statLatestResult').textContent = latestPred.result || 'Model estimate';
        } else {
            document.getElementById('statLatestEstimate').textContent = '—';
            document.getElementById('statLatestResult').textContent = 'No ML estimate yet';
        }

        const tbody = document.getElementById('recentAssessmentsBody');
        if (!items.length) {
            tbody.innerHTML = '<tr><td colspan="5" class="text-center text-muted py-4">No assessments recorded yet. Try the BMI Calculator or Diabetes Risk Estimate.</td></tr>';
            return;
        }
        tbody.innerHTML = items.slice(0, 5).map((a) => `
            <tr>
                <td>${formatDateTime(a.assessmentDate)}</td>
                <td><strong>${Number(a.bmi).toFixed(2)}</strong></td>
                <td>${escapeHtml(a.asianIndianBmiCategory || a.bmiCategory || '—')}</td>
                <td>${a.riskProbability !== null && a.riskProbability !== undefined ? `${(Number(a.riskProbability) * 100).toFixed(1)}%` : '—'}</td>
                <td><span class="badge bg-light text-dark border">${escapeHtml(a.result || 'Recorded')}</span></td>
            </tr>`).join('');
    } catch (err) {
        console.error(err);
    }
}

async function loadReminders() {
    const listEl = document.getElementById('remindersList');
    try {
        const reminders = await apiRequest('/api/reminders');
        document.getElementById('statReminders').textContent = reminders.filter((r) => r.status === 'PENDING').length;
        if (!reminders.length) {
            listEl.innerHTML = '<div class="text-muted small py-2">No reminders yet. Add a screening or walk reminder above.</div>';
            return;
        }
        listEl.innerHTML = reminders.map((r) => `
            <div class="d-flex justify-content-between align-items-center border rounded-3 p-2 mb-2 bg-white">
                <div>
                    <div class="fw-semibold small ${r.status === 'DONE' ? 'text-decoration-line-through text-muted' : ''}">${escapeHtml(r.reminderType)}</div>
                    <div class="text-muted" style="font-size:0.78rem">${formatDateTime(r.reminderDate)}${r.notes ? ' &middot; ' + escapeHtml(r.notes) : ''}</div>
                </div>
                <div class="d-flex gap-1">
                    ${r.status === 'PENDING'
                        ? `<button class="btn btn-sm btn-outline-success py-0 px-2" title="Mark Done" onclick="updateReminder(${r.reminderId}, 'DONE')"><i class="bi bi-check2"></i></button>`
                        : `<span class="badge bg-success-subtle text-success">${escapeHtml(r.status)}</span>`}
                    <button class="btn btn-sm btn-outline-danger py-0 px-2" title="Delete" onclick="deleteReminder(${r.reminderId})"><i class="bi bi-trash"></i></button>
                </div>
            </div>`).join('');
    } catch (err) {
        listEl.innerHTML = `<div class="text-danger small">${escapeHtml(err.message)}</div>`;
    }
}

async function updateReminder(id, status) {
    try {
        await apiRequest(`/api/reminders/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) });
        await loadReminders();
    } catch (err) {
        showAlert('dashboardAlert', err.message, 'danger');
    }
}

async function deleteReminder(id) {
    try {
        await apiRequest(`/api/reminders/${id}`, { method: 'DELETE' });
        await loadReminders();
    } catch (err) {
        showAlert('dashboardAlert', err.message, 'danger');
    }
}

async function checkSystemHealth() {
    const el = document.getElementById('mlStatusBadge');
    if (!el) return;
    try {
        const h = await apiRequest('/api/health');
        const up = h.mlService && h.mlService.reachable && h.mlService.modelLoaded;
        el.className = `badge ${up ? 'bg-success-subtle text-success border border-success-subtle' : 'bg-warning-subtle text-warning-emphasis border border-warning-subtle'}`;
        el.innerHTML = up
            ? `<i class="bi bi-circle-fill me-1" style="font-size:0.55rem"></i>ML Service Ready (${escapeHtml(h.mlService.selectedModel || 'loaded')})`
            : `<i class="bi bi-exclamation-circle me-1"></i>ML Service Offline (start ml-model/predict.py)`;
    } catch {
        el.className = 'badge bg-danger-subtle text-danger';
        el.textContent = 'Backend Unreachable';
    }
}
