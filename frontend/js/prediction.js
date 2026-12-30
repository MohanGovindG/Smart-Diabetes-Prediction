document.addEventListener('DOMContentLoaded', async () => {
    renderNavbar('prediction');
    renderFooter();
    if (!requireAuth()) return;

    // Pre-fill from health profile if available
    try {
        const p = await apiRequest('/api/profile');
        if (p.age) document.getElementById('age').value = p.age;
        if (p.heightCm) document.getElementById('heightCm').value = p.heightCm;
        if (p.weightKg) document.getElementById('weightKg').value = p.weightKg;
        document.getElementById('familyHistory').value = p.familyHistory ? 'true' : 'false';
        if (p.activityLevel) document.getElementById('activityLevel').value = p.activityLevel;
        updateLiveBmiPreview();
    } catch { /* ignore */ }

    document.getElementById('heightCm').addEventListener('input', updateLiveBmiPreview);
    document.getElementById('weightKg').addEventListener('input', updateLiveBmiPreview);

    document.getElementById('predictionForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        const btn = document.getElementById('predictBtn');
        btn.disabled = true;
        btn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Running Estimate...';

        const numOrNull = (id) => {
            const v = document.getElementById(id).value.trim();
            return v === '' ? null : Number(v);
        };

        const payload = {
            age: Number(document.getElementById('age').value),
            heightCm: numOrNull('heightCm'),
            weightKg: numOrNull('weightKg'),
            familyHistory: document.getElementById('familyHistory').value === 'true',
            activityLevel: document.getElementById('activityLevel').value,
            systolicBP: numOrNull('systolicBP'),
            diastolicBP: numOrNull('diastolicBP'),
            glucose: numOrNull('glucose'),
            hba1c: numOrNull('hba1c'),
        };

        try {
            const res = await apiRequest('/api/diabetes/predict', {
                method: 'POST',
                body: JSON.stringify(payload),
            });
            renderPredictionResult(res);
        } catch (err) {
            showAlert('predictionAlert', err.message, 'danger');
        } finally {
            btn.disabled = false;
            btn.innerHTML = '<i class="bi bi-activity me-1"></i>Generate Model Estimate';
        }
    });
});

function updateLiveBmiPreview() {
    const h = Number(document.getElementById('heightCm').value);
    const w = Number(document.getElementById('weightKg').value);
    const preview = document.getElementById('liveBmiPreview');
    if (h > 40 && w > 10) {
        const bmi = w / ((h / 100) * (h / 100));
        preview.textContent = `Auto-calculated BMI: ${bmi.toFixed(2)} kg/m²`;
    } else {
        preview.textContent = 'Enter height and weight to preview BMI';
    }
}

function renderPredictionResult(res) {
    document.getElementById('resultPlaceholder').classList.add('d-none');
    document.getElementById('resultContent').classList.remove('d-none');

    document.getElementById('resBmi').textContent = res.bmi !== null ? Number(res.bmi).toFixed(2) : '—';
    document.getElementById('resBmiWho').textContent = res.bmiCategory || '—';
    document.getElementById('resBmiIndian').textContent = res.asianIndianBmiCategory || '—';
    document.getElementById('resLabel').textContent = res.result || 'Model estimate';
    document.getElementById('resModelMeta').textContent = res.predictionAvailable
        ? `Model: ${res.selectedModel || res.modelVersion} (${res.modelVersion}) · Dataset: ${res.datasetSource || 'Prototype'}`
        : 'ML service is currently offline — start ml-model/predict.py to obtain a model estimate.';

    const circle = document.getElementById('probCircle');
    const probText = document.getElementById('resProbPct');
    if (res.predictionAvailable && res.riskProbability !== null && res.riskProbability !== undefined) {
        const pct = Number(res.riskProbability) * 100;
        circle.style.setProperty('--pct', `${pct}%`);
        probText.textContent = `${pct.toFixed(1)}%`;
    } else {
        circle.style.setProperty('--pct', '0%');
        probText.textContent = 'N/A';
    }

    document.getElementById('resDisclaimer').textContent = res.disclaimer || res.message;

    const factorsUl = document.getElementById('resFactors');
    const factors = res.contributingFactors || [];
    factorsUl.innerHTML = factors.length
        ? factors.map((f) => `<li class="mb-1">${escapeHtml(f)}</li>`).join('')
        : '<li class="text-muted">No factor summary returned (ML service unavailable).</li>';

    const recUl = document.getElementById('resRecommendations');
    recUl.innerHTML = (res.recommendations || []).map((r) => `<li class="mb-1">${escapeHtml(r)}</li>`).join('');

    const nextUl = document.getElementById('resNextSteps');
    nextUl.innerHTML = (res.nextSteps || []).map((s) => `<li class="mb-1">${escapeHtml(s)}</li>`).join('');

    document.getElementById('resultCard').scrollIntoView({ behavior: 'smooth', block: 'start' });
}
