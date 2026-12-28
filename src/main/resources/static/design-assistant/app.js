(() => {
  'use strict';
  const state = { response: null, previewUrl: null };
  const el = id => document.getElementById(id);
  document.addEventListener('DOMContentLoaded', init);
  async function init() { bindEvents(); await checkHealth(); }
  function bindEvents() {
    el('generateButton').addEventListener('click', generateDesign);
    el('loadExampleButton').addEventListener('click', () => { el('requirement').value = '设备编号 F-201，设计一个380V、22kW排烟风机变频控制回路，现场和DCS都能启停，带急停、运行反馈、故障反馈、远方状态和消防联锁停机，不要旁路，控制电源AC220V，频率给定采用4-20mA。'; });
    el('resetButton').addEventListener('click', reset);
    el('refreshPreviewButton').addEventListener('click', renderPreview);
    el('downloadSpecButton').addEventListener('click', downloadSpec);
    el('downloadDxfButton').addEventListener('click', downloadDxf);
    el('downloadPdfButton').addEventListener('click', downloadPdf);
  }
  async function checkHealth() { try { const health=await requestJson('/actuator/health'); setBadge(el('healthBadge'),health.status==='UP'?'服务正常':health.status,health.status==='UP'?'success':'danger'); } catch { setBadge(el('healthBadge'),'服务不可用','danger'); } }
  async function generateDesign() {
    const requirement=el('requirement').value.trim(); if(!requirement)return toast('请输入设计需求。'); setBusy(el('generateButton'),true,'生成中...');
    try { state.response=await requestJson('/api/v1/drawings/design-with-provider',{method:'POST',headers:{'Content-Type':'application/json; charset=utf-8'},body:JSON.stringify({requirement,parserMode:el('parserMode').value})}); renderResult(); await renderPreview(); el('resultArea').classList.remove('hidden'); el('resultArea').scrollIntoView({behavior:'smooth',block:'start'}); }
    catch(error){toast(error.message);} finally{setBusy(el('generateButton'),false,'生成设计');}
  }
  function renderResult() {
    const {spec,validationIssues,renderable}=state.response;
    const effectiveIssues=validationIssues.filter(issue=>issue.code!=='E007');
    const blockingQuestions=(spec.openQuestions||[]).filter(question=>question.severity==='BLOCKING');
    const blocked=effectiveIssues.some(issue=>issue.severity==='BLOCKING')||blockingQuestions.length>0;
    setBadge(el('renderableBadge'),renderable?(blocked?'工程预览可用 · 不可签发':'预览与发布校核通过'):'不可生成',renderable?(blocked?'warning':'success'):'danger');
    const modes=[spec.localControl?'就地':null,spec.remoteControl?'DCS远程':null].filter(Boolean).join(' + ')||'未指定';
    el('designSummary').innerHTML=definitionRows([['模板',spec.templateId],['图号',spec.drawingNumber],['设备',`${spec.loadTag} · ${spec.description}`],['主回路',`${spec.voltageV} V / ${spec.phases}相 / ${spec.frequencyHz} Hz`],['额定功率',`${spec.ratedPowerKw??'待确认'} kW`],['启动方式',spec.startingMethod],['控制电源',`${spec.controlVoltageV} V`],['控制方式',modes],['版本',spec.revision]]);
    renderParserMetadata(state.response.parserMetadata);
    renderIssues(effectiveIssues,spec.openQuestions||[]); renderDevices(spec.devices||[]); renderNets(spec.nets||[]);
  }
  function renderParserMetadata(metadata) {
    if (!metadata) return;
    const warnings=(metadata.warnings||[]).map(escapeHtml).join('；');
    el('parserMetadata').innerHTML=`Provider：<strong>${escapeHtml(metadata.provider)}</strong> · 模型：${escapeHtml(metadata.model||'无')} · 回退：${metadata.fallbackUsed?'是':'否'}${warnings?`<br>警告：${warnings}`:''}`;
  }
  function renderIssues(validationIssues,questions) {
    const items=[...validationIssues.map(issue=>({severity:issue.severity,code:issue.code,title:issue.message,detail:issue.field})),...questions.map(question=>({severity:question.severity,code:'QUESTION',title:question.question,detail:question.field}))];
    const blocking=items.filter(item=>item.severity==='BLOCKING').length; const warning=items.filter(item=>item.severity==='WARNING').length;
    el('issueSummary').textContent=items.length?`${blocking} 个待确认阻断问题，${warning} 个警告，共 ${items.length} 项。`:'未发现校核问题。';
    el('issues').innerHTML=items.length?items.map(item=>`<div class="issue ${item.severity.toLowerCase()}"><strong>${escapeHtml(item.code)} · ${escapeHtml(item.severity)}</strong>${escapeHtml(item.title)}<div class="hint">字段：${escapeHtml(item.detail)}</div></div>`).join(''):'<div class="issue info">未发现问题。</div>';
  }
  function renderDevices(devices){el('deviceCount').textContent=`${devices.length} 项`;el('deviceRows').innerHTML=devices.map(device=>`<tr><td>${escapeHtml(device.tag)}</td><td>${escapeHtml(device.attributes?.DEVICE_TAG||device.tag)}</td><td>${escapeHtml(device.symbolId)}</td><td>${escapeHtml(device.function)}</td></tr>`).join('');}
  function renderNets(nets){el('netCount').textContent=`${nets.length} 个网络`;el('netRows').innerHTML=nets.map(net=>`<tr><td>${escapeHtml(net.netNumber)}</td><td>${escapeHtml(net.circuitType)}</td><td>${escapeHtml((net.terminals||[]).join(' | '))}</td></tr>`).join('');}
  async function renderPreview(){if(!state.response?.spec)return;const response=await fetch('/api/v1/drawings/preview.svg',{method:'POST',headers:{'Content-Type':'application/json; charset=utf-8'},body:JSON.stringify(state.response.spec)});if(!response.ok)throw new Error(await errorMessage(response));const blob=await response.blob();revokePreview();state.previewUrl=URL.createObjectURL(blob);el('drawingPreview').data=state.previewUrl;}
  function downloadSpec(){if(state.response?.spec)downloadBlob(new Blob([JSON.stringify(state.response.spec,null,2)],{type:'application/json;charset=utf-8'}),`${state.response.spec.drawingNumber}.json`);}
  async function downloadPdf(){
    if(!state.response?.spec)return;
    const button=el('downloadPdfButton');
    setBusy(button,true,'Generating...');
    try{
      const response=await fetch('/api/v1/drawings/export.pdf',{method:'POST',headers:{'Content-Type':'application/json; charset=utf-8','Accept':'application/pdf'},body:JSON.stringify(state.response.spec)});
      if(!response.ok)throw new Error(await errorMessage(response));
      const disposition=response.headers.get('Content-Disposition')||'';
      const utf8Match=disposition.match(/filename\*=UTF-8''([^;]+)/i);
      const plainMatch=disposition.match(/filename="?([^";]+)"?/i);
      const fallback=`${state.response.spec.drawingNumber}-${state.response.spec.revision||'P0'}.pdf`;
      const fileName=utf8Match?decodeURIComponent(utf8Match[1]):plainMatch?plainMatch[1]:fallback;
      downloadBlob(await response.blob(),fileName);
    }catch(error){toast(error.message);}finally{setBusy(button,false,'Download PDF');}
  }
  async function downloadDxf(){if(!state.response?.spec)return;const button=el('downloadDxfButton');setBusy(button,true,'生成中...');try{const response=await fetch('/api/v1/drawings/export.dxf',{method:'POST',headers:{'Content-Type':'application/json; charset=utf-8'},body:JSON.stringify(state.response.spec)});if(!response.ok)throw new Error(await errorMessage(response));downloadBlob(await response.blob(),`${state.response.spec.drawingNumber}.dxf`);}catch(error){toast(error.message);}finally{setBusy(button,false,'下载 DXF');}}
  function reset(){el('requirement').value='';el('resultArea').classList.add('hidden');state.response=null;revokePreview();}
  function definitionRows(rows){return rows.map(([key,value])=>`<dt>${escapeHtml(key)}</dt><dd>${escapeHtml(value)}</dd>`).join('');}
  async function requestJson(url,options={}){const response=await fetch(url,options);const text=await response.text();let body;try{body=text?JSON.parse(text):null}catch{body=text}if(!response.ok)throw new Error(body?.message||`请求失败：HTTP ${response.status}`);return body;}
  async function errorMessage(response){const text=await response.text();try{return JSON.parse(text).message||text}catch{return text||`HTTP ${response.status}`}}
  function downloadBlob(blob,fileName){const url=URL.createObjectURL(blob);const anchor=document.createElement('a');anchor.href=url;anchor.download=fileName;document.body.appendChild(anchor);anchor.click();anchor.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);}
  function revokePreview(){if(state.previewUrl){URL.revokeObjectURL(state.previewUrl);state.previewUrl=null;}}
  function setBadge(node,text,type){node.textContent=text;node.className=`badge ${type}`;} function setBusy(button,busy,label){button.disabled=busy;button.textContent=label;}
  function toast(message){const target=el('toast');target.textContent=message;target.classList.remove('hidden');clearTimeout(toast.timer);toast.timer=setTimeout(()=>target.classList.add('hidden'),4200);}
  function escapeHtml(value){return String(value==null?'':value).replace(/[&<>'"]/g,char=>({'&':'&amp;','<':'&lt;','>':'&gt;',"'":'&#39;','"':'&quot;'}[char]));}
})();
