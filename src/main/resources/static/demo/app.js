const $ = id => document.getElementById(id);
let cases = [], files = [], selected, running = false, browseFiles = false, selectionVersion = 0;
let currentLesson, codeSize = 15, panel = 'entities', lastScenarioPanel = 'entities';
const outputs = new Map(), comparisons = new Map();
async function request(url, options) {
  const response = await fetch(url, options);
  if (!response.ok) throw new Error(`HTTP ${response.status}: ${await response.text()}`);
  return response;
}
function status(text, error = false) { $('status').textContent = text; $('status').classList.toggle('error', error); }
function highlight(element, text, language = 'java', gutter, firstLine = 1) {
  if (window.hljs?.getLanguage(language)) element.innerHTML = hljs.highlight(text, { language }).value;
  else element.textContent = text;
  element.classList.add('hljs');
  if (gutter) gutter.textContent = text.split('\n').map((_, i) => i + firstLine).join('\n');
}
// Split highlighted DOM into lines while retaining multi-line string/comment syntax colors.
function syntaxLines(text) {
  const root = document.createElement('div');
  if (window.hljs?.getLanguage('java')) root.innerHTML = hljs.highlight(text, { language: 'java' }).value;
  else root.textContent = text;
  const lines = [document.createDocumentFragment()];
  function walk(node, parents = []) {
    if (node.nodeType === Node.TEXT_NODE) {
      node.textContent.split('\n').forEach((part, index) => {
        if (index) lines.push(document.createDocumentFragment());
        let container = lines[lines.length - 1];
        for (const parent of parents) { const clone = parent.cloneNode(false); container.append(clone); container = clone; }
        container.append(document.createTextNode(part));
      });
    } else for (const child of node.childNodes) walk(child, node === root ? parents : [...parents, node]);
  }
  walk(root); return lines;
}
function paintCode(element, snippet, gutter, defaultKind, focusLine) {
  const marks = new Map((snippet.highlights || []).map(mark => [mark.line, { ...mark, kind: mark.kind || defaultKind }]));
  element.replaceChildren(); gutter.replaceChildren(); element.classList.add('hljs');
  syntaxLines(snippet.code).forEach((fragment, index) => {
    if (index) { element.append(document.createTextNode('\n')); gutter.append(document.createTextNode('\n')); }
    const line = snippet.line + index, mark = marks.get(line);
    const row = document.createElement('span'); row.className = 'code-line'; row.dataset.line = line; row.append(fragment);
    const number = document.createElement('span'); number.className = 'gutter-line'; number.dataset.line = line;
    number.textContent = `${mark ? { bad: '✕', good: '✓', shared: '•' }[mark.kind] : ' '} ${line}`;
    if (mark) {
      row.classList.add(`marked-${mark.kind}`); number.classList.add(`marked-${mark.kind}`);
      row.title = number.title = mark.reason; row.tabIndex = 0;
    }
    element.append(row); gutter.append(number);
  });
  requestAnimationFrame(() => {
    const wrapper = element.closest('.code-wrap');
    if (!wrapper?.getClientRects().length) return;
    const target = element.querySelector(`[data-line="${focusLine || snippet.highlights?.[0]?.line || snippet.line}"]`);
    if (target) wrapper.scrollTop = Math.max(0, wrapper.scrollTop + target.getBoundingClientRect().top - wrapper.getBoundingClientRect().top - 65);
  });
}
function sourceMarks(file) {
  const marks = new Map();
  function add(snippet, kind) {
    if (snippet.file !== file) return;
    for (const mark of snippet.highlights || []) {
      const previous = marks.get(mark.line);
      marks.set(mark.line, { ...mark, kind: previous && previous.kind !== kind ? 'shared' : kind });
    }
  }
  if (currentLesson) for (const side of ['bad', 'good']) {
    add(currentLesson[side], side);
    for (const design of currentLesson.entities[side]) add(design.source, entityKind(side, design));
    for (const repository of currentLesson.repositories?.[side] || []) add(repository.source, repository.kind);
    for (const code of currentLesson.details?.transactions?.[side] || []) add(code.source, code.kind);
  }
  for (const code of currentLesson?.details?.definitions || []) add(code.source, code.kind);
  return [...marks.values()];
}
function entityKind(side, design) {
  const other = currentLesson.entities[side === 'bad' ? 'good' : 'bad'];
  return other.some(item => item.source.file === design.source.file && item.title === design.title) ? 'shared' : side;
}
function tab(name) {
  panel = name;
  if (['entities', 'lesson', 'results'].includes(name)) lastScenarioPanel = name;
  const step = ['sql', 'data', 'fetch'].includes(name) ? 'results' : name;
  $('highlight-legend').hidden = ['results', 'sql', 'data', 'fetch'].includes(name);
  if (['results', 'sql', 'data', 'fetch'].includes(name)) setCodeOnly(false);
  document.querySelectorAll('[data-panel]').forEach(button => {
    button.setAttribute('aria-selected', String(button.dataset.panel === step));
  });
  for (const view of ['entities', 'lesson', 'results', 'code', 'sql', 'data', 'fetch']) $(`${view}-panel`).hidden = view !== name;
  $('flow-steps').hidden = name === 'code'; $('source-back').hidden = name !== 'code';
  $('single-tabs').hidden = !['sql', 'data'].includes(name);
  for (const button of document.querySelectorAll('[data-single-panel]')) button.setAttribute('aria-selected', String(button.dataset.singlePanel === name));
  $('metrics').hidden = !['sql', 'data'].includes(name) || !outputs.has(selected?.id);
  $('related-code').hidden = name !== 'lesson' || !currentLesson?.relatedFiles?.length;
}
function setCodeOnly(active) {
  document.body.classList.toggle('code-only', active);
  $('code-only').setAttribute('aria-pressed', String(active));
  $('code-only').textContent = active ? 'Açıklamaları göster' : 'Açıklamaları gizle';
}
function renderNavigation() {
  const search = $('search').value.toLocaleLowerCase('tr');
  $('cases').hidden = browseFiles; $('files').hidden = !browseFiles;
  $('topics-nav').setAttribute('aria-pressed', String(!browseFiles)); $('files-nav').setAttribute('aria-pressed', String(browseFiles));
  const filtered = cases.filter(c => `${c.title} ${c.id} ${c.slides}`.toLocaleLowerCase('tr').includes(search));
  $('cases').replaceChildren(...filtered.map(c => {
    const button = document.createElement('button'); button.textContent = c.title; button.disabled = running;
    button.dataset.caseId = c.id;
    button.setAttribute('aria-current', String(selected?.id === c.id));
    const slide = document.createElement('small'); slide.textContent = `Slayt ${c.slides}`; button.append(slide);
    button.onclick = () => select(c); return button;
  }));
  const matchingFiles = files.filter(f => `${f.name} ${f.group}`.toLocaleLowerCase('tr').includes(search));
  const entries = [];
  for (const group of [...new Set(matchingFiles.map(f => f.group))]) {
    const heading = document.createElement('div'); heading.className = 'tree-group'; heading.textContent = group; entries.push(heading);
    for (const file of matchingFiles.filter(f => f.group === group)) {
      const button = document.createElement('button'); button.className = 'tree-file'; button.disabled = running;
      const icon = document.createElement('span'); icon.className = 'java-icon'; icon.textContent = 'J';
      button.append(icon, document.createTextNode(file.name)); button.onclick = () => openSource(file.name); entries.push(button);
    }
  }
  $('files').replaceChildren(...entries);
  $('case-count').textContent = browseFiles ? `${matchingFiles.length} kaynak dosyası` : `${filtered.length} canlı senaryo`;
  $('case-position').textContent = selected ? `${cases.indexOf(selected) + 1} / ${cases.length}` : '';
  document.querySelector('.scenario-navigation').hidden = browseFiles;
}
function renderResult(result) {
  $('metrics').hidden = !result || !['sql', 'data'].includes(panel); $('metrics').replaceChildren();
  if (!result) { $('sql').textContent = 'Tek örneği çalıştırdığında sorgular burada görünecek.'; $('data').textContent = 'Henüz sonuç yok.'; return; }
  for (const [value, label] of [[result.sqlStatementCount, 'SQL ifadesi'], [result.selectCount, 'SELECT'], [result.jdbcBatchExecutions, 'JDBC batch'], [result.elapsedMs, 'Süre (ms)']]) {
    const card = document.createElement('div'); card.className = 'metric';
    const strong = document.createElement('strong'); strong.textContent = value;
    const span = document.createElement('span'); span.textContent = label; card.append(strong, span); $('metrics').append(card);
  }
  highlight($('sql'), (result.formattedSql || result.sql).map((sql, i) => `-- ${i + 1}\n${sql}`).join('\n\n') || '-- Bu örnek SQL çalıştırmadı.', 'sql');
  highlight($('data'), JSON.stringify(result.data, null, 2), 'json');
}
function renderExecution(element, execution) {
  element.hidden = !execution; element.replaceChildren(); if (!execution) return;
  const result = execution.result;
  const metrics = document.createElement('p'); metrics.className = 'execution-metrics';
  metrics.textContent = `${execution.outcome === 'expected-error' ? 'Beklenen hata gözlendi' : 'Çalıştırıldı'} · ${result.selectCount} SELECT · ${result.jdbcBatchExecutions} JDBC batch · ${result.elapsedMs} ms`;
  const data = document.createElement('pre'); highlight(data, JSON.stringify(result.data, null, 2), 'json');
  const details = document.createElement('details');
  details.open = true;
  const summary = document.createElement('summary'); summary.textContent = `Üretilen SQL (${result.sqlStatementCount})`;
  const sql = document.createElement('pre'); highlight(sql, (result.formattedSql || result.sql).join('\n\n') || '-- SQL çalışmadı.', 'sql');
  details.append(summary, sql); element.append(metrics, data, details);
}
function renderEntity(side) {
  const designs = currentLesson.entities[side];
  const design = designs[Number($(`${side}-entity-select`).value) || 0];
  $(`${side}-entity-file`).hidden = !design;
  if (!design) {
    $(`${side}-entity-effect`).textContent = 'Bu kullanım entity okumaz/yazmaz; transaction davranışı sonraki adımda gösterilir.';
    highlight($(`${side}-entity-code`), '// Bu kullanımda entity operasyonu yok.', 'java');
    $(`${side}-entity-lines`).textContent = ''; return;
  }
  $(`${side}-entity-effect`).textContent = design.effect;
  $(`${side}-entity-file`).textContent = `Dosyayı aç → ${design.source.file}:${design.source.line}`;
  $(`${side}-entity-file`).onclick = () => openSource(design.source.file, design.source.highlights?.[0]?.line || design.source.line);
  paintCode($(`${side}-entity-code`), design.source, $(`${side}-entity-lines`), entityKind(side, design));
}
function renderEntities() {
  const entities = currentLesson.entities;
  $('entity-note').textContent = entities.explanation;
  $('mapping-note').textContent = entities.sameMapping ? 'Aynı entity mapping’i · Farkı sonraki adımda sorgu veya transaction kullanımı oluşturur.' : 'İki kullanımın ilgili model ve annotation’larını karşılaştır.';
  for (const side of ['bad', 'good']) {
    const select = $(`${side}-entity-select`);
    select.replaceChildren(...entities[side].map((design, index) => { const option = document.createElement('option'); option.value = index; option.textContent = design.title; return option; }));
    select.hidden = entities[side].length === 0;
    document.querySelector(`label[for="${side}-entity-select"]`).hidden = select.hidden;
    renderEntity(side);
  }
  renderTableDesign();
}
function codeDetailCard(detail) {
  const card = document.createElement('article'); card.className = `lesson-card repository-card ${detail.kind}`;
  card.dataset.method = detail.source.method;
  const label = document.createElement('div'); label.className = 'lesson-label';
  label.textContent = `${{ bad: '✕', good: '✓', shared: '•' }[detail.kind]} ${detail.title}`;
  const note = document.createElement('p'); note.textContent = detail.explanation;
  const link = document.createElement('button'); link.className = 'file-link';
  link.textContent = `Dosyayı aç → ${detail.source.file}:${detail.source.line}`;
  link.onclick = () => openSource(detail.source.file, detail.source.highlights?.[0]?.line || detail.source.line);
  const wrapper = document.createElement('div'); wrapper.className = 'code-wrap';
  const gutter = document.createElement('pre'); gutter.className = 'gutter'; gutter.setAttribute('aria-hidden', 'true');
  const code = document.createElement('pre'); code.className = 'detail-code';
  wrapper.append(gutter, code); card.append(label, note, link, wrapper);
  paintCode(code, detail.source, gutter, detail.kind);
  return card;
}
function renderCodeDetails() {
  const details = currentLesson.details;
  const transactions = details.transactions;
  const hasTransactions = transactions.bad.length + transactions.good.length > 0;
  $('transaction-layer').hidden = !hasTransactions;
  $('transaction-note').textContent = transactions.explanation;
  for (const side of ['bad', 'good']) $(`${side}-transactions`).replaceChildren(...transactions[side].map(codeDetailCard));
  $('service-layer-title').textContent = hasTransactions ? 'Çağrı senaryosu' : 'Servis katmanı';
  $('service-layer-subtitle').textContent = hasTransactions ? 'Annotation’lı bean’i çağır ve sonucu ölç' : 'Transaction sınırı ve iş akışı';
  $('definition-layer').hidden = !details.definitions.length;
  $('definition-heading').textContent = details.definitionTitle;
  $('definition-cards').replaceChildren(...details.definitions.map(codeDetailCard));
}
function renderTableDesign() {
  const design = currentLesson.tables;
  $('table-design-layer').hidden = !design;
  $('table-design-cards').replaceChildren(); $('table-relations').replaceChildren();
  if (!design) return;
  $('table-design-heading').textContent = `Tablo tasarımı · ${design.strategy}`;
  $('table-design-note').textContent = design.explanation;
  $('table-design-consequence').textContent = design.consequence;
  for (const relation of design.relations) {
    const link = document.createElement('p'); link.className = 'schema-relation';
    link.textContent = `FK bağlantısı: ${relation.table}.${relation.column} → ${relation.targetTable}.${relation.targetColumn}`;
    $('table-relations').append(link);
  }
  for (const table of design.tables) {
    const card = document.createElement('article'); card.className = 'schema-card'; card.dataset.table = table.name;
    const title = document.createElement('h4'); title.textContent = table.name;
    const entity = document.createElement('p'); entity.className = 'hint'; entity.textContent = table.entity;
    const columns = document.createElement('table'); columns.className = 'schema-table';
    const head = document.createElement('thead'); const header = document.createElement('tr');
    for (const label of ['Kolon', 'Tip', 'Anahtar', 'NULL']) { const th = document.createElement('th'); th.textContent = label; header.append(th); }
    head.append(header); columns.append(head);
    const body = document.createElement('tbody');
    for (const column of table.columns) {
      const row = document.createElement('tr'); row.dataset.column = column.name;
      if (column.focus) row.className = 'schema-focus';
      for (const value of [column.name, column.type, [column.primaryKey ? 'PK' : '', column.foreignKey ? 'FK' : ''].filter(Boolean).join(' + ') || '—', column.nullable ? 'Olabilir' : 'Olamaz']) {
        const cell = document.createElement('td'); cell.textContent = value; row.append(cell);
      }
      body.append(row);
    }
    columns.append(body); const scroll = document.createElement('div'); scroll.className = 'table-scroll'; scroll.append(columns);
    const samples = document.createElement('details'); samples.className = 'schema-samples'; samples.open = true;
    const summary = document.createElement('summary'); summary.textContent = `Örnek kayıtlar (${table.rows.length})`; samples.append(summary);
    if (table.rows.length) {
      const data = document.createElement('table'); data.className = 'schema-table sample-table';
      const row = document.createElement('tr');
      for (const column of table.columns) { const cell = document.createElement('th'); cell.textContent = column.name; row.append(cell); }
      const heading = document.createElement('thead'); heading.append(row); data.append(heading);
      const rows = document.createElement('tbody');
      for (const values of table.rows) { const row = document.createElement('tr'); for (const value of values) { const cell = document.createElement('td'); cell.textContent = value; row.append(cell); } rows.append(row); }
      data.append(rows); const scroll = document.createElement('div'); scroll.className = 'table-scroll'; scroll.append(data); samples.append(scroll);
    } else { const note = document.createElement('p'); note.className = 'hint'; note.textContent = 'Bu tabloda örnek kayıt yok.'; samples.append(note); }
    card.append(title, entity, scroll, samples); $('table-design-cards').append(card);
  }
}
function renderRunSummary(comparison) {
  $('run-summary').hidden = !comparison;
  if (!comparison) { $('results-intro').textContent = 'Senaryoyu çalıştırınca iki kullanımın sonucu ve SQL’leri burada görünecek.'; return; }
  const bad = comparison.bad.result, good = comparison.good.result;
  $('run-summary').textContent = `H2 üzerinde çalıştırıldı · Hatalı: ${bad.selectCount} SELECT / ${bad.jdbcBatchExecutions} JDBC batch · Doğru: ${good.selectCount} SELECT / ${good.jdbcBatchExecutions} JDBC batch`;
  $('results-intro').textContent = 'İki kullanım ayrı ölçümlerle çalıştırıldı. Beklenen hata, dönen veri ve üretilen SQL aşağıda; hazır veri korunur.';
}
function renderRepositories() {
  const layer = currentLesson.repositories;
  $('repository-note').textContent = layer.explanation;
  $('repository-columns').hidden = !layer.bad.length && !layer.good.length;
  $('repository-layer').classList.toggle('has-repositories', !$('repository-columns').hidden);
  for (const side of ['bad', 'good']) {
    const cards = layer[side].map(repository => {
      const card = document.createElement('article');
      card.className = `lesson-card repository-card ${repository.kind}`;
      card.dataset.method = repository.calledMethod;
      const label = document.createElement('div'); label.className = 'lesson-label';
      label.textContent = `${{ bad: '✕', good: '✓', shared: '•' }[repository.kind]} ${repository.repository}.${repository.calledMethod}()`;
      const note = document.createElement('p'); note.textContent = repository.explanation;
      const link = document.createElement('button'); link.className = 'file-link';
      link.textContent = `Dosyayı aç → ${repository.source.file}:${repository.source.line}${repository.inherited ? ' · Spring Data’dan miras alınır' : ''}`;
      link.onclick = () => openSource(repository.source.file, repository.source.highlights?.[0]?.line || repository.source.line);
      const wrapper = document.createElement('div'); wrapper.className = 'code-wrap';
      const gutter = document.createElement('pre'); gutter.className = 'gutter'; gutter.setAttribute('aria-hidden', 'true');
      const code = document.createElement('pre'); code.className = 'repository-code';
      wrapper.append(gutter, code); card.append(label, note, link, wrapper);
      paintCode(code, repository.source, gutter, repository.kind);
      return card;
    });
    if (!cards.length && !$('repository-columns').hidden) {
      const note = document.createElement('p'); note.className = 'repository-empty';
      note.textContent = 'Bu kullanım Spring Data repository çağırmıyor. Persistence veya transaction işlemini yukarıdaki kodda inceleyebilirsin.';
      cards.push(note);
    }
    if (!$('repository-columns').hidden) {
      const heading = document.createElement('h4'); heading.className = 'repository-side-heading';
      heading.textContent = side === 'bad' ? 'Hatalı senaryoda çağrılan' : 'Doğru senaryoda çağrılan';
      cards.unshift(heading);
    }
    $(`${side}-repositories`).replaceChildren(...cards);
  }
}
function renderLesson(lesson, comparison) {
  currentLesson = lesson; $('lesson-context').textContent = lesson.context;
  $('related-code-list').replaceChildren(...(lesson.relatedFiles || []).map(file => { const link = document.createElement('button'); link.className = 'link-button'; link.textContent = file; link.onclick = () => openSource(file); return link; }));
  $('related-code').hidden = panel !== 'lesson' || !lesson.relatedFiles?.length;
  renderEntities(); renderCodeDetails(); renderRepositories(); renderRunSummary(comparison);
  $('bad-explanation').textContent = lesson.pitfall; $('good-explanation').textContent = lesson.recommendation;
  for (const side of ['bad', 'good']) {
    const snippet = lesson[side]; paintCode($(`${side}-code`), snippet, $(`${side}-lines`), side);
    $(`${side}-file`).textContent = `Dosyayı aç → ${snippet.file}:${snippet.line} · ${snippet.method}`;
    $(`${side}-file`).onclick = () => openSource(snippet.file, snippet.highlights?.[0]?.line || snippet.line);
    renderExecution($(`${side}-output`), comparison?.[side]);
  }
}
async function loadSource(focusLine) {
  const name = $('source').value; $('code').textContent = 'Kaynak yükleniyor…'; $('source-lines').textContent = '';
  const file = files.find(f => f.name === name);
  $('source-path').textContent = `src/main/java/com/trendyol/trainingapi/presentation/${file?.path || name}`;
  try { const text = await (await request(`/api/demo/sources/${encodeURIComponent(name)}`)).text(); if ($('source').value === name) paintCode($('code'), { file: name, line: 1, code: text, highlights: sourceMarks(name) }, $('source-lines'), 'shared', focusLine); }
  catch (error) { if ($('source').value === name) $('code').textContent = error.message; }
}
function openSource(name, focusLine) { $('source').value = name; tab('code'); loadSource(focusLine); }
async function select(c) {
  const version = ++selectionVersion; selected = c; currentLesson = null;
  $('title').textContent = c.title; $('slides').textContent = `SLAYT ${c.slides}`; $('explanation').textContent = c.explanation;
  $('source').value = c.source; renderNavigation(); renderResult(outputs.get(c.id)); $('comparison').hidden = true;
  for (const id of ['run-pair', 'run-scenario', 'show-scenario']) $(id).disabled = true;
  tab('entities'); $('entity-note').textContent = 'Entity tasarımları yükleniyor…'; $('mapping-note').textContent = '';
  renderRunSummary(null);
  $('lesson-context').textContent = 'Çalışan kaynak kodu yükleniyor…';
  $('repository-note').textContent = ''; $('repository-columns').hidden = true;
  $('bad-repositories').replaceChildren(); $('good-repositories').replaceChildren();
  for (const id of ['transaction-layer', 'definition-layer', 'table-design-layer']) $(id).hidden = true;
  for (const side of ['bad', 'good']) { $(`${side}-code`).textContent = ''; $(`${side}-lines`).textContent = ''; $(`${side}-output`).hidden = true; $(`${side}-explanation`).textContent = ''; $(`${side}-file`).textContent = ''; $(`${side}-entity-select`).replaceChildren(); $(`${side}-entity-code`).textContent = ''; $(`${side}-entity-lines`).textContent = ''; $(`${side}-entity-effect`).textContent = ''; $(`${side}-entity-file`).textContent = ''; }
  try {
    const saved = comparisons.get(c.id);
    const lesson = saved?.lesson || await (await request(`/api/demo/lessons/${encodeURIComponent(c.id)}`)).json();
    if (selectionVersion !== version) return;
    renderLesson(lesson, saved); setRunning(running);
    status(saved ? 'Önceki çalıştırma sonucu hazır; 3. adımda inceleyebilirsin.' : 'Entity ve annotation’ları inceleyerek başlayabilirsin.');
  } catch (error) { if (selectionVersion === version) status(error.message, true); }
}
function setRunning(value) {
  running = value; for (const id of ['run', 'compare', 'fetch-repeat']) $(id).disabled = value || !selected;
  $('previous').disabled = value || !selected || cases.indexOf(selected) === 0;
  $('next').disabled = value || !selected || cases.indexOf(selected) === cases.length - 1;
  for (const id of ['run-pair', 'run-scenario', 'show-scenario']) $(id).disabled = value || !currentLesson;
  $('run-pair').textContent = value ? 'Çalıştırılıyor…' : 'Karşılaştırmayı tekrar çalıştır';
  $('run-scenario').textContent = value ? 'Çalıştırılıyor…' : 'Karşılaştırmayı çalıştır →'; renderNavigation();
}
async function runCase(id) { return (await request(`/api/demo/cases/${encodeURIComponent(id)}`, { method: 'POST' })).json(); }
$('run-pair').onclick = async () => {
  tab('results'); setRunning(true); renderRunSummary(null);
  renderExecution($('bad-output'), null); renderExecution($('good-output'), null);
  $('results-intro').textContent = 'Hatalı ve doğru kullanım H2 üzerinde çalıştırılıyor…';
  status('Hatalı ve doğru kullanım ayrı transaction ölçümleriyle çalıştırılıyor…');
  try {
    const result = await (await request(`/api/demo/cases/${encodeURIComponent(selected.id)}/comparison`, { method: 'POST' })).json();
    comparisons.set(selected.id, result); renderLesson(result.lesson, result); tab('results');
    status('Karşılaştırma hazır. Dönen veri ve SQL aşağıda.');
    $('run-summary').scrollIntoView({ behavior: 'smooth', block: 'nearest' });
  } catch (error) { $('results-intro').textContent = 'Çalıştırma tamamlanamadı. Yeniden deneyebilirsin.'; status(error.message, true); }
  finally { setRunning(false); }
};
$('run').onclick = async () => {
  $('tools-menu').open = false;
  setCodeOnly(false); setRunning(true); status('SQL ve transaction sonucu ölçülüyor…');
  try { const result = await runCase(selected.id); outputs.set(selected.id, result); renderResult(result); tab('sql'); status('Tek örnek tamamlandı.'); }
  catch (error) { status(error.message, true); }
  finally { setRunning(false); }
};
$('compare').onclick = async () => {
  $('tools-menu').open = false;
  setCodeOnly(false); setRunning(true); status('Beş fetch stratejisi aynı veriyle çalıştırılıyor…');
  try {
    const results = [];
    for (const id of ['fetch-select', 'fetch-batch', 'fetch-subselect', 'fetch-join', 'entity-graph']) { const result = await runCase(id); outputs.set(id, result); results.push(result); }
    $('comparison').replaceChildren(); const title = document.createElement('strong'); title.textContent = '6 sipariş + 18 kalem · SELECT karşılaştırması'; $('comparison').append(title);
    const maximum = Math.max(...results.map(r => r.selectCount), 1);
    for (const result of results) {
      const row = document.createElement('div'); row.className = 'bar-row'; const label = document.createElement('span'); label.textContent = { 'fetch-select': 'SELECT / N+1', 'fetch-batch': 'BatchSize (3)', 'fetch-subselect': 'SUBSELECT', 'fetch-join': 'JOIN FETCH', 'entity-graph': 'EntityGraph' }[result.demo.id];
      const bar = document.createElement('div'); bar.className = 'bar'; bar.style.width = `${100 * result.selectCount / maximum}%`;
      const value = document.createElement('strong'); value.textContent = result.selectCount; row.append(label, bar, value); $('comparison').append(row);
    }
    $('comparison').hidden = false; tab('fetch'); status('Beş yükleme yöntemi aynı veriyle karşılaştırıldı.');
  } catch (error) { status(error.message, true); }
  finally { setRunning(false); }
};
$('search').oninput = renderNavigation; $('source').onchange = () => loadSource();
$('topics-nav').onclick = () => { browseFiles = false; renderNavigation(); };
$('files-nav').onclick = () => { browseFiles = true; renderNavigation(); };
$('previous').onclick = () => select(cases[cases.indexOf(selected) - 1]);
$('next').onclick = () => select(cases[cases.indexOf(selected) + 1]);
$('code-only').onclick = () => { const active = !document.body.classList.contains('code-only'); setCodeOnly(active); $('display-menu').open = false; if (active && !['entities', 'lesson', 'code'].includes(panel)) tab(browseFiles ? 'code' : 'entities'); };
$('show-scenario').onclick = () => tab('lesson');
$('run-scenario').onclick = () => $('run-pair').click();
$('back-to-entities').onclick = () => tab('entities');
$('back-to-scenario').onclick = () => tab('lesson');
$('source-back').onclick = () => tab(lastScenarioPanel);
$('fetch-back').onclick = () => tab('entities');
$('fetch-repeat').onclick = () => $('compare').click();
for (const side of ['bad', 'good']) $(`${side}-entity-select`).onchange = () => renderEntity(side);
function font(delta) { codeSize = Math.max(12, Math.min(24, codeSize + delta)); document.documentElement.style.setProperty('--code-size', `${codeSize}px`); $('font-size-value').textContent = `${codeSize} px`; }
$('font-smaller').onclick = () => font(-1); $('font-larger').onclick = () => font(1);
document.querySelectorAll('[data-panel]').forEach(button => button.onclick = () => tab(button.dataset.panel));
document.querySelectorAll('[data-single-panel]').forEach(button => button.onclick = () => tab(button.dataset.singlePanel));
document.addEventListener('click', event => { for (const menu of document.querySelectorAll('.utility-menu')) if (!menu.contains(event.target)) menu.open = false; });
document.addEventListener('keydown', event => { if (event.key === 'Escape') for (const menu of document.querySelectorAll('.utility-menu')) menu.open = false; });
for (const menu of document.querySelectorAll('.utility-menu')) menu.addEventListener('toggle', () => { if (menu.open) for (const other of document.querySelectorAll('.utility-menu')) if (other !== menu) other.open = false; });
(async () => {
  try {
    [cases, files] = await Promise.all([request('/api/demo/cases').then(r => r.json()), request('/api/demo/sources').then(r => r.json())]);
    $('source').replaceChildren(...files.map(file => { const option = document.createElement('option'); option.value = file.name; option.textContent = file.path; return option; }));
    const params = new URLSearchParams(window.location.search);
    await select(cases.find(c => c.id === params.get('case')) || cases[0]); setRunning(false);
    if (params.get('view') === 'code') { setCodeOnly(true); tab('lesson'); }
    const source = params.get('source');
    if (files.some(file => file.name === source)) { browseFiles = true; renderNavigation(); openSource(source); }
  } catch (error) { $('title').textContent = 'Demo yüklenemedi'; status(`Uygulamayı demo profiliyle başlat: ./mvnw spring-boot:run — ${error.message}`, true); setRunning(false); }
})();
