(() => {
  'use strict';
  const state = { file: null, analysis: null, symbols: [], validation: null };
  const el = id => document.getElementById(id);
  const healthBadge = el('healthBadge');
  const fileInput = el('dxfFile');
  const analyzeButton = el('analyzeButton');
  const blockSelect = el('blockSelect');
  const symbolSelect = el('symbolSelect');
  const validateButton = el('validateButton');
  const saveButton = el('saveButton');
  const validationResult = el('validationResult');
  const previewFrame = el('previewFrame');
  const previewPlaceholder = el('previewPlaceholder');

  document.addEventListener('DOMContentLoaded', init);

  async function init() {
    bindEvents();
    await Promise.allSettled([checkHealth(), loadSymbols(), loadMappings()]);
  }

  function bindEvents() {
    fileInput.addEventListener('change', () => {
      state.file = fileInput.files && fileInput.files[0] ? fileInput.files[0] : null;
      el('fileSummary').textContent = state.file ? `${state.file.name} · ${formatBytes(state.file.size)}` : '尚未选择文件。';
      resetAnalysis();
    });
    analyzeButton.addEventListener('click', analyzeFile);
    blockSelect.addEventListener('change', updateBlockFacts);
    symbolSelect.addEventListener('change', updateActions);
    validateButton.addEventListener('click', validateMapping);
    saveButton.addEventListener('click', saveMapping);
    el('refreshMappingsButton').addEventListener('click', loadMappings);
    el('mappingRows').addEventListener('click', handleMappingAction);
  }

  async function checkHealth() {
    try {
      const health = await requestJson('/actuator/health');
      healthBadge.textContent = health.status === 'UP' ? '服务正常' : `服务状态 ${health.status}`;
      healthBadge.className = `badge ${health.status === 'UP' ? 'success' : 'danger'}`;
    } catch (error) {
      healthBadge.textContent = '服务不可用';
      healthBadge.className = 'badge danger';
    }
  }

  async function loadSymbols() {
    state.symbols = await requestJson('/api/v1/symbols');
    symbolSelect.innerHTML = '<option value="">请选择语义符号</option>' + state.symbols.map(symbol => `<option value="${escapeHtml(symbol.id)}">${escapeHtml(symbol.id)} · ${escapeHtml(symbol.displayName)}</option>`).join('');
  }

  async function analyzeFile() {
    if (!state.file) return toast('请先选择 DXF 文件。');
    setBusy(analyzeButton, true, '分析中...');
    try {
      const form = new FormData();
      form.append('file', state.file);
      state.analysis = await requestJson('/api/v1/cad-templates/import-dxf', { method: 'POST', body: form });
      const analysis = state.analysis;
      el('fileSummary').textContent = `${analysis.fileName} · ${analysis.dxfVersion || '未知版本'} · ${analysis.layers.length} 个图层 · ${analysis.blocks.length} 个块 · ${analysis.pairCount} 组码`;
      blockSelect.disabled = analysis.blocks.length === 0;
      blockSelect.innerHTML = '<option value="">请选择企业块</option>' + analysis.blocks.map(block => `<option value="${escapeHtml(block.name)}">${escapeHtml(block.name)} · ${block.entityCount} 个实体</option>`).join('');
      showWarnings(analysis.warnings);
      updateActions();
      toast('DXF 分析完成。');
    } catch (error) {
      toast(error.message);
    } finally {
      setBusy(analyzeButton, false, '分析文件');
    }
  }

  function updateBlockFacts() {
    const block = selectedBlock();
    if (!block) {
      el('blockFacts').textContent = '选择企业块后显示属性和图层。';
    } else {
      const attributes = block.attributes.map(value => value.tag).join(', ') || '无';
      const layers = block.layers.join(', ') || '0';
      el('blockFacts').innerHTML = `<strong>${escapeHtml(block.name)}</strong><br>实体：${escapeHtml(block.entityTypes.join(', ') || '无')}<br>属性：${escapeHtml(attributes)}<br>图层：${escapeHtml(layers)}`;
    }
    state.validation = null;
    validationResult.className = 'result muted';
    validationResult.textContent = '尚未执行兼容性检查。';
    updateActions();
  }

  function updateActions() {
    const ready = Boolean(state.file && selectedBlock() && symbolSelect.value);
    validateButton.disabled = !ready;
    saveButton.disabled = !ready || !state.validation || !state.validation.compatible;
  }

  async function validateMapping() {
    const form = mappingForm();
    if (!form) return;
    setBusy(validateButton, true, '检查中...');
    try {
      state.validation = await requestJson('/api/v1/cad-templates/validate-symbol-mapping', { method: 'POST', body: form });
      renderValidation(state.validation);
    } catch (error) {
      state.validation = null;
      renderError(validationResult, error.message);
    } finally {
      setBusy(validateButton, false, '检查兼容性');
      updateActions();
    }
  }

  async function saveMapping() {
    if (!state.validation || !state.validation.compatible) return toast('请先通过兼容性检查。');
    const form = mappingForm();
    if (!form) return;
    setBusy(saveButton, true, '保存中...');
    try {
      const mapping = await requestJson('/api/v1/cad-templates/symbol-mappings', { method: 'POST', body: form });
      toast(`已保存 ${mapping.symbolId} → ${mapping.enterpriseBlockName}`);
      await loadMappings();
      await showPreview(mapping.symbolId);
    } catch (error) {
      toast(error.message);
    } finally {
      setBusy(saveButton, false, '保存映射与块资产');
    }
  }

  async function loadMappings() {
    const rows = el('mappingRows');
    rows.innerHTML = '<tr><td colspan="5" class="muted">正在加载...</td></tr>';
    try {
      const mappings = await requestJson('/api/v1/cad-templates/symbol-mappings');
      rows.innerHTML = mappings.length ? mappings.map(mapping => `<tr>
        <td><strong>${escapeHtml(mapping.symbolId)}</strong></td>
        <td>${escapeHtml(mapping.enterpriseBlockName)}</td>
        <td>${escapeHtml(mapping.sourceFile)}</td>
        <td>${escapeHtml(formatDate(mapping.updatedAt))}</td>
        <td><button type="button" data-action="preview" data-symbol="${escapeHtml(mapping.symbolId)}">预览</button><button type="button" data-action="delete" data-symbol="${escapeHtml(mapping.symbolId)}">删除</button></td>
      </tr>`).join('') : '<tr><td colspan="5" class="muted">暂无已保存映射。</td></tr>';
    } catch (error) {
      rows.innerHTML = `<tr><td colspan="5" class="muted">${escapeHtml(error.message)}</td></tr>`;
    }
  }

  async function handleMappingAction(event) {
    const button = event.target.closest('button[data-action]');
    if (!button) return;
    const symbolId = button.dataset.symbol;
    if (button.dataset.action === 'preview') return showPreview(symbolId);
    if (button.dataset.action === 'delete') {
      if (!window.confirm(`删除 ${symbolId} 的映射与块资产？`)) return;
      try {
        await requestJson(`/api/v1/cad-templates/symbol-mappings/${encodeURIComponent(symbolId)}`, { method: 'DELETE' });
        toast(`已删除 ${symbolId}`);
        await loadMappings();
        previewFrame.classList.add('hidden');
        previewPlaceholder.classList.remove('hidden');
        el('diagnostics').textContent = '暂无诊断数据。';
      } catch (error) { toast(error.message); }
    }
  }

  async function showPreview(symbolId) {
    const encoded = encodeURIComponent(symbolId);
    previewFrame.src = `/api/v1/cad-templates/block-assets/${encoded}/preview.svg?t=${Date.now()}`;
    previewFrame.classList.remove('hidden');
    previewPlaceholder.classList.add('hidden');
    try {
      const diagnostics = await requestJson(`/api/v1/cad-templates/block-assets/${encoded}/diagnostics`);
      el('diagnostics').innerHTML = `<strong>${escapeHtml(diagnostics.blockName)}</strong> · ${diagnostics.previewableEntityCount}/${diagnostics.entityCount} 个实体可预览<br>类型：${escapeHtml(diagnostics.entityTypes.join(', '))}<br>属性：${escapeHtml(diagnostics.attributeTags.join(', ') || '无')} · 图层：${escapeHtml(diagnostics.layers.join(', ') || '无')}`;
    } catch (error) { el('diagnostics').textContent = error.message; }
  }

  function mappingForm() {
    const block = selectedBlock();
    if (!state.file || !block || !symbolSelect.value) { toast('请选择文件、企业块和语义符号。'); return null; }
    const form = new FormData();
    form.append('file', state.file);
    form.append('symbolId', symbolSelect.value);
    form.append('enterpriseBlockName', block.name);
    form.append('sourceFile', state.file.name);
    return form;
  }

  function selectedBlock() {
    if (!state.analysis || !blockSelect.value) return null;
    return state.analysis.blocks.find(block => block.name === blockSelect.value) || null;
  }

  function renderValidation(result) {
    if (result.compatible) {
      validationResult.className = 'result success';
      validationResult.textContent = `兼容：${result.symbolId} 可映射到 ${result.enterpriseBlockName}。`;
    } else {
      validationResult.className = 'result error';
      validationResult.innerHTML = `<strong>暂不兼容</strong><br>${result.issues.map(escapeHtml).join('<br>')}`;
    }
  }

  function showWarnings(warnings) {
    const target = el('warnings');
    if (!warnings || warnings.length === 0) { target.classList.add('hidden'); target.innerHTML = ''; return; }
    target.classList.remove('hidden');
    target.innerHTML = `<strong>导入警告</strong><br>${warnings.map(escapeHtml).join('<br>')}`;
  }

  function resetAnalysis() {
    state.analysis = null; state.validation = null;
    blockSelect.disabled = true; blockSelect.innerHTML = '<option value="">请先分析 DXF</option>';
    el('blockFacts').textContent = '选择企业块后显示属性和图层。';
    validationResult.className = 'result muted'; validationResult.textContent = '尚未执行兼容性检查。';
    showWarnings([]); updateActions();
  }

  async function requestJson(url, options = {}) {
    const response = await fetch(url, options);
    if (response.status === 204) return null;
    const text = await response.text();
    let body;
    try { body = text ? JSON.parse(text) : null; } catch { body = text; }
    if (!response.ok) throw new Error(body && body.message ? body.message : `请求失败：HTTP ${response.status}`);
    return body;
  }

  function setBusy(button, busy, label) { button.disabled = busy; button.textContent = label; }
  function renderError(target, message) { target.className = 'result error'; target.textContent = message; }
  function formatBytes(bytes) { if (!Number.isFinite(bytes)) return ''; if (bytes < 1024) return `${bytes} B`; if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`; return `${(bytes / 1024 / 1024).toFixed(1)} MB`; }
  function formatDate(value) { if (!value) return ''; const date = new Date(value); return Number.isNaN(date.getTime()) ? value : date.toLocaleString('zh-HK', { hour12: false }); }
  function toast(message) { const target = el('toast'); target.textContent = message; target.classList.remove('hidden'); clearTimeout(toast.timer); toast.timer = setTimeout(() => target.classList.add('hidden'), 4200); }
  function escapeHtml(value) { return String(value == null ? '' : value).replace(/[&<>'"]/g, char => ({ '&':'&amp;', '<':'&lt;', '>':'&gt;', "'":'&#39;', '"':'&quot;' }[char])); }
})();
