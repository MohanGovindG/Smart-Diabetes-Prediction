document.addEventListener('DOMContentLoaded', async () => {
    renderNavbar('bmi');
    renderFooter();

    const saveGroup = document.getElementById('saveBmiWrapper');
    const historyCard = document.getElementById('previousBmiCard');

    if (isLoggedIn()) {
        saveGroup.classList.remove('d-none');
        historyCard.classList.remove('d-none');
        try {
            const p = await apiRequest('/api/profile');
            if (p.heightCm) document.getElementById('heightCm').value = p.heightCm;
            if (p.weightKg) document.getElementById('weightKg').value = p.weightKg;
        } catch { /* ignore */ }
        await loadPreviousBmi();
    }

    document.getElementById('bmiForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        const heightCm = Number(document.getElementById('heightCm').value);
        const weightKg = Number(document.getElementById('weightKg').value);
        const saveToHistory = isLoggedIn() && document.getElementById('saveToHistory').checked;

        try {
            const res = await apiRequest('/api/bmi/calculate', {
                method: 'POST',
                body: JSON.stringify({ heightCm, weightKg, saveToHistory }),
            });
            displayBmiResult(res);
            if (res.saved) {
                showAlert('bmiAlert', 'BMI calculated and saved to your assessment history.', 'success');
                await loadPreviousBmi();
            }
        } catch (err) {
            showAlert('bmiAlert', err.message, 'danger');
        }
    });
});

function displayBmiResult(res) {
    document.getElementById('bmiResultPlaceholder').classList.add('d-none');
    document.getElementById('bmiResultContent').classList.remove('d-none');

    const bmiVal = Number(res.bmi);
    document.getElementById('bmiValue').textContent = bmiVal.toFixed(2);
    document.getElementById('whoCategory').textContent = res.category;
    document.getElementById('whoInterpretation').textContent = res.interpretation;
    document.getElementById('indianCategory').textContent = res.asianIndianCategory;
    document.getElementById('indianInterpretation').textContent = res.asianIndianInterpretation;
    document.getElementById('bmiScreeningNote').textContent = res.screeningNote;

    // Position marker on 15..35 scale
    const pct = Math.max(0, Math.min(100, ((bmiVal - 15) / (35 - 15)) * 100));
    document.getElementById('bmiMarker').style.left = `${pct}%`;
}

async function loadPreviousBmi() {
    const tbody = document.getElementById('previousBmiBody');
    try {
        const items = await apiRequest('/api/assessments/history');
        if (!items.length) {
            tbody.innerHTML = '<tr><td colspan="4" class="text-center text-muted py-3">No saved BMI records yet.</td></tr>';
            return;
        }
        tbody.innerHTML = items.slice(0, 8).map((a) => `
            <tr>
                <td>${formatDateTime(a.assessmentDate)}</td>
                <td>${a.heightCm ? `${a.heightCm} cm` : '—'} / ${a.weightKg ? `${a.weightKg} kg` : '—'}</td>
                <td><strong>${Number(a.bmi).toFixed(2)}</strong></td>
                <td>${escapeHtml(a.asianIndianBmiCategory || a.bmiCategory || '—')}</td>
            </tr>`).join('');
    } catch (err) {
        tbody.innerHTML = `<tr><td colspan="4" class="text-danger">${escapeHtml(err.message)}</td></tr>`;
    }
}
