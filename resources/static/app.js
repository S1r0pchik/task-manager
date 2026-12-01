const $ = id => document.getElementById(id);
let tasks = [], editing = null, deleting = null, loadVersion = 0;
async function api(path = '', method = 'GET', body) {
    const response = await fetch('/api/tasks' + path, {method, headers: body === undefined ? {} : {'Content-Type':'application/json'}, body: body === undefined ? undefined : JSON.stringify(body)});
    if (!response.ok) {
        const error = await response.json().catch(() => ({}));
        throw new Error(error.message || 'Не удалось выполнить операцию.');
    }
    return response.status === 204 ? null : response.json();
}
function displayDate(value) {
    return value ? value.split('-').reverse().join('/') : '';
}
function parseDate(value) {
    value = value.trim();
    if (!value) return null;
    const match = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(value);
    if (!match) throw new Error('Введите дату в формате ДД/ММ/ГГГГ.');
    const [, day, month, year] = match;
    const d = Number(day), m = Number(month), y = Number(year);
    const leap = y % 4 === 0 && (y % 100 !== 0 || y % 400 === 0);
    const days = [31, leap ? 29 : 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31];
    if (y < 1 || m < 1 || m > 12 || d < 1 || d > days[m - 1]) {
        throw new Error('Введите существующую календарную дату.');
    }
    return `${year}-${month}-${day}`;
}
function cell(row, value) { const td = row.insertCell(); td.textContent = value ?? '—'; return td; }
function button(text, cls, action) { const b = document.createElement('button'); b.textContent = text; b.className = cls; b.onclick = action; return b; }
function render() {
    $('rows').replaceChildren();
    for (const t of tasks) {
        const row = $('rows').insertRow();
        const first = row.insertCell();
        const title = document.createElement('strong'); title.textContent = t.title; first.append(title);
        if (t.description) { const desc = document.createElement('small'); desc.textContent = t.description; first.append(desc); }
        cell(row,t.category); cell(row,displayDate(t.dueDate) || null);
        const status = document.createElement('span'); status.textContent = t.status; status.className = 'badge' + (t.statusId === 2 ? ' done' : ''); row.insertCell().append(status);
        const actions = document.createElement('div'); actions.className = 'row-actions';
        actions.append(button('Изменить','secondary',() => openEditor(t)),button('Удалить','danger',() => openDelete(t))); row.insertCell().append(actions);
    }
    if (!tasks.length) { const td = $('rows').insertRow().insertCell(); td.colSpan = 5; td.textContent = 'Задач нет.'; }
    $('count').textContent = tasks.length;
    $('summary').textContent = `Всего задач: ${tasks.length}     Активных: ${tasks.filter(t=>t.statusId===1).length}     Выполненных: ${tasks.filter(t=>t.statusId===2).length}`;
}
async function load() {
    const version = ++loadVersion;
    const params = new URLSearchParams();
    if ($('statusFilter').value) params.set('statusId',$('statusFilter').value);
    if ($('categoryFilter').value) params.set('categoryId',$('categoryFilter').value);
    try { const result = await api('?' + params); if (version === loadVersion) { tasks = result; render(); } }
    catch(e) { if(version === loadVersion) $('message').textContent = e.message; }
}
function openEditor(t) {
    editing = t?.id ?? null; $('list').hidden = true; $('editor').hidden = false; $('message').textContent = '';
    $('formTitle').textContent = t ? 'Редактирование задачи' : 'Новая задача';
    $('formHint').textContent = t ? 'Измените данные задачи и сохраните их.' : 'Заполните поля ниже, чтобы добавить задачу.';
    $('title').value = t?.title ?? ''; $('description').value = t?.description ?? ''; $('category').value = t?.categoryId ?? ''; $('due').value = displayDate(t?.dueDate); $('status').value = t?.statusId ?? 1;
    $('status').disabled = !t; $('save').textContent = t ? 'Сохранить изменения' : 'Добавить задачу'; $('formError').hidden = true; $('title').focus();
}
function closeEditor() { $('editor').hidden = true; $('list').hidden = false; }
function formError(message) { $('formError').textContent = message; $('formError').hidden = false; }
$('taskForm').onsubmit = async e => {
    e.preventDefault(); $('formError').hidden = true;
    const title = $('title').value, description = $('description').value;
    if (!title.trim() || [...title].length > 120) { formError('Введите название задачи (от 1 до 120 символов).'); return; }
    if ([...description].length > 1000) { formError('Описание должно содержать не более 1000 символов.'); return; }
    let dueDate;
    try { dueDate = parseDate($('due').value); }
    catch(e) { formError(e.message); return; }
    const body = {title, description: description || null, categoryId: Number($('category').value) || null, dueDate, statusId: Number($('status').value)};
    $('save').disabled = true; $('cancel').disabled = true; $('back').disabled = true;
    try { await api(editing === null ? '' : '/' + editing, editing === null ? 'POST' : 'PUT', body); closeEditor(); $('message').textContent = 'Задача сохранена.'; await load(); }
    catch(e) { formError(e.message); }
    finally { $('save').disabled = false; $('cancel').disabled = false; $('back').disabled = false; }
};
function openDelete(t) { deleting = t.id; $('deleteText').textContent = `Задача «${t.title}» будет удалена.`; $('confirm').showModal(); }
$('delete').onclick = async () => {
    $('delete').disabled = true; $('cancelDelete').disabled = true;
    try { await api('/' + deleting,'DELETE'); $('confirm').close(); $('message').textContent = 'Задача удалена.'; await load(); }
    catch(e) { $('confirm').close(); $('message').textContent = e.message; }
    finally { $('delete').disabled = false; $('cancelDelete').disabled = false; }
};
$('confirm').addEventListener('cancel',e => { if ($('delete').disabled) e.preventDefault(); });
$('cancelDelete').onclick = () => $('confirm').close();
$('add').onclick = () => openEditor(null); $('back').onclick = $('cancel').onclick = closeEditor;
for (const id of ['statusFilter','categoryFilter','sort']) $(id).onchange = load;
load();
