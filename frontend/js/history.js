let loadedHistory = [];
let bmiChartInstance = null;

document.addEventListener('DOMContentLoaded', async () => {
    renderNavbar('history');
    renderFooter();
    if (!requireAuth()) return;

    document.getElementById('downloadPdfBtn').addEventListener('click', exportPdfReport);
    await loadHistory();
});

async function loadHistory() {
    try {
        loadedHistory = await apiRequest('/api/assessments/history');
        renderHistoryTable(loadedHistory);
        renderChart(loadedHistory);
    } catch (err) {
        showAlert('historyAlert', err.message, 'danger');
    }
}

function renderHistoryTable(items) {
    const tbody = document.getElementById('historyTableBody');
    if (!items.length) {
        tbody.innerHTML = '<tr><td colspan="8" class="text-center text-muted py-4">No health assessments recorded yet.</td></tr>';
        document.getElementById('downloadPdfBtn').disabled = true;
        return;
    }
    document.getElementById('downloadPdfBtn').disabled = false;

    tbody.innerHTML = items.map((a) => `
        <tr>
            <td class="text-nowrap">${formatDateTime(a.assessmentDate)}</td>
            <td><strong>${Number(a.bmi).toFixed(2)}</strong></td>
            <td>${escapeHtml(a.bmiCategory || '—')}</td>
            <td>${escapeHtml(a.asianIndianBmiCategory || '—')}</td>
            <td>${a.systolicBP && a.diastolicBP ? `${a.systolicBP}/${a.diastolicBP}` : '—'}</td>
            <td>${a.glucose ?? '—'} / ${a.hba1c ?? '—'}</td>
            <td>${a.riskProbability !== null && a.riskProbability !== undefined ? `<strong>${(Number(a.riskProbability) * 100).toFixed(1)}%</strong>` : '—'}</td>
            <td>
                <span class="badge bg-light text-dark border">${escapeHtml(a.result || 'Recorded')}</span>
                <div class="text-muted" style="font-size:0.7rem">${escapeHtml(a.modelVersion || '')}</div>
            </td>
        </tr>`).join('');
}

function renderChart(items) {
    const chronological = [...items].reverse();
    const labels = chronological.map((a) => new Date(a.assessmentDate).toLocaleDateString());
    const bmiSeries = chronological.map((a) => Number(a.bmi));
    const probSeries = chronological.map((a) =>
        a.riskProbability !== null && a.riskProbability !== undefined
            ? Number((Number(a.riskProbability) * 100).toFixed(1))
            : null
    );

    const ctx = document.getElementById('progressChart').getContext('2d');
    if (bmiChartInstance) bmiChartInstance.destroy();

    bmiChartInstance = new Chart(ctx, {
        type: 'line',
        data: {
            labels,
            datasets: [
                {
                    label: 'BMI (kg/m²)',
                    data: bmiSeries,
                    borderColor: '#0f766e',
                    backgroundColor: 'rgba(15, 118, 110, 0.12)',
                    tension: 0.3,
                    fill: true,
                    yAxisID: 'y',
                },
                {
                    label: 'Model Estimate (%)',
                    data: probSeries,
                    borderColor: '#2563eb',
                    backgroundColor: 'rgba(37, 99, 235, 0.1)',
                    borderDash: [5, 5],
                    tension: 0.3,
                    spanGaps: true,
                    yAxisID: 'y1',
                },
            ],
        },
        options: {
            responsive: true,
            interaction: { mode: 'index', intersect: false },
            scales: {
                y: { type: 'linear', position: 'left', title: { display: true, text: 'BMI (kg/m²)' } },
                y1: {
                    type: 'linear',
                    position: 'right',
                    min: 0,
                    max: 100,
                    grid: { drawOnChartArea: false },
                    title: { display: true, text: 'Estimate (%)' },
                },
            },
        },
    });
}

function exportPdfReport() {
    if (!loadedHistory.length) return;
    const { jsPDF } = window.jspdf;
    const doc = new jsPDF();
    const user = getCurrentUser() || {};

    doc.setFontSize(16);
    doc.setTextColor(15, 118, 110);
    doc.text('Smart Diabetes Risk Prediction System - Assessment Report', 14, 18);

    doc.setFontSize(10);
    doc.setTextColor(60, 60, 60);
    doc.text(`User: ${user.fullName || '—'} (${user.email || '—'})`, 14, 26);
    doc.text(`Generated: ${new Date().toLocaleString()}`, 14, 32);

    doc.setFontSize(9);
    doc.setTextColor(140, 60, 20);
    doc.text(
        'Disclaimer: Educational model estimates from a prototype ML system — NOT a medical diagnosis or clinical risk category.',
        14,
        39
    );

    const rows = loadedHistory.map((a) => [
        formatDateTime(a.assessmentDate),
        Number(a.bmi).toFixed(2),
        a.asianIndianBmiCategory || a.bmiCategory || '—',
        a.systolicBP && a.diastolicBP ? `${a.systolicBP}/${a.diastolicBP}` : '—',
        a.glucose ?? '—',
        a.hba1c ?? '—',
        a.riskProbability !== null && a.riskProbability !== undefined ? `${(Number(a.riskProbability) * 100).toFixed(1)}%` : '—',
        a.result || '—',
    ]);

    doc.autoTable({
        startY: 45,
        head: [['Date', 'BMI', 'Asian Indian Cat.', 'BP', 'Glucose', 'HbA1c', 'Estimate', 'Status']],
        body: rows,
        styles: { fontSize: 8 },
        headStyles: { fillColor: [15, 118, 110] },
    });

    doc.save('smart-diabetes-assessment-history.pdf');
}
