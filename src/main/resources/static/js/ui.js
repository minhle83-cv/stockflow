
const moneyFormat = new Intl.NumberFormat('vi-VN', {
  style: 'currency', currency: 'VND', minimumFractionDigits: 0, maximumFractionDigits: 2
});
const numberFormat = new Intl.NumberFormat('vi-VN');
const dateFormat = new Intl.DateTimeFormat('vi-VN', { dateStyle: 'short', timeStyle: 'short' });

export const $ = (selector, root = document) => root.querySelector(selector);
export function escape(value) {
  return String(value ?? '').replace(/[&<>"']/g, char =>
    ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char]);
}
export const number = value => numberFormat.format(value ?? 0);
export const money = value => moneyFormat.format(value ?? 0);
export const dateTime = value => value && !Number.isNaN(Date.parse(value)) ? dateFormat.format(new Date(value)) : '—';
export const icon = name => `<i data-lucide="${name}" aria-hidden="true"></i>`;
export function icons() {
  window.lucide?.createIcons();
}
export function mount(root, html) {
  root.innerHTML = html;
  icons();
}
export const badge = (label, tone = '') => `<span class="badge dot ${tone}">${escape(label)}</span>`;
export function stockBadge(status) {
  return {
    IN_STOCK: badge('Còn hàng', 'good'),
    LOW_STOCK: badge('Sắp hết', 'warn'),
    OUT_OF_STOCK: badge('Hết hàng', 'bad')
  }[status] || badge('Chưa xác định');
}
export const activeBadge = value => value ? badge('Hoạt động', 'good') : badge('Đã vô hiệu');
export const typeBadge = type => type === 'IMPORT' ? badge('Nhập kho', 'good') : badge('Xuất kho', 'blue');

export function button(label, glyph, { href, action, type = 'button', tone = '', attrs = '' } = {}) {
  const inside = (glyph ? icon(glyph) : '') + escape(label);
  return href
    ? `<a class="button ${tone}" href="${escape(href)}" ${attrs}>${inside}</a>`
    : `<button class="button ${tone}" type="${type}" ${action ? `data-action="${action}"` : ''} ${attrs}>${inside}</button>`;
}
export function action(label, glyph, name, id, tone = '') {
  return `<button type="button" class="icon-button ${tone}" data-action="${name}" data-id="${escape(id)}"
    aria-label="${escape(label)}" title="${escape(label)}">${icon(glyph)}</button>`;
}
export const pageHeader = (title, subtitle, actions = '') =>
  `<div class="page-head"><div><h1>${escape(title)}</h1><p>${escape(subtitle)}</p></div><div class="actions">${actions}</div></div>`;
export const pageLoading = () =>
  ' <div class="panel state" aria-busy="true"><span class="spinner" aria-hidden="true"></span><p>Đang tải dữ liệu…</p></div>';
export const empty = (title = 'Không có kết quả', description = 'Thử đổi từ khóa hoặc bộ lọc.', glyph = 'inbox') =>
  `<div class="state"><span class="state-icon">${icon(glyph)}</span><h3>${escape(title)}</h3><p>${escape(description)}</p></div>`;
export const errorState = error =>
  `<div class="panel state" role="alert"><span class="state-icon bad">${icon('circle-alert')}</span>
    <h3>Không tải được dữ liệu</h3><p>${escape(error.message)}</p>${button('Thử lại','rotate-cw',{action:'retry'})}</div>`;

export function toast(message, bad = false) {
  const host = $('#toasts');
  const node = document.createElement('div');
  node.className = bad ? 'toast bad' : 'toast';
  node.innerHTML = `${icon(bad ? 'circle-alert' : 'circle-check')}<span>${escape(message)}</span>
    <button class="icon-button" type="button" aria-label="Đóng thông báo">${icon('x')}</button>`;
  host.append(node);
  icons();
  const timer = setTimeout(() => node.remove(), 5500);
  $('button', node).onclick = () => { clearTimeout(timer); node.remove(); };
}

export function showFormError(form, error) {
  $('.form-alert', form).textContent = error?.message || '';
  for (const marker of form.querySelectorAll('[data-error]')) {
    const name = marker.dataset.error;
    const message = error?.fields?.[name];
    marker.textContent = message || '';
    const control = form.elements.namedItem(name);
    if (message) control?.setAttribute('aria-invalid','true');
    else control?.removeAttribute('aria-invalid');
  }
  if (error?.fields) {
    const missing = Object.entries(error.fields).filter(([name]) => !form.elements.namedItem(name));
    if (missing.length) $('.form-alert', form).textContent += ' ' + missing.map(([, msg]) => msg).join(' ');
  }
}
export async function submit(form, fn) {
  if (form.dataset.saving) return;
  form.dataset.saving = '1';
  form.setAttribute('aria-busy', 'true');
  const buttons = [...form.querySelectorAll('[type="submit"], button[type="button"]')].filter(el => !el.disabled);
  buttons.forEach(el => { el.disabled = true; });
  const primary = form.querySelector('[type="submit"]');
  const label = primary?.innerHTML;
  if (primary) primary.innerHTML = '<span class="spinner" aria-hidden="true"></span> Đang xử lý…';
  showFormError(form, null);
  try {
    return await fn();
  } catch (error) {
    if (error.name !== 'AbortError') showFormError(form, error);
  } finally {
    if (primary) primary.innerHTML = label;
    buttons.forEach(el => { el.disabled = false; });
    delete form.dataset.saving;
    form.removeAttribute('aria-busy');
  }
}

export function table(headers, rows, options = {}) {
  if (!rows.length) return empty(options.emptyTitle, options.emptyDescription, options.glyph);
  return `<div class="table-scroll" tabindex="0" role="region" aria-label="${escape(options.label || 'Bảng dữ liệu')}">
    <table class="${options.className || ''}"><thead><tr>${headers.map(h => {
      const [label, className] = Array.isArray(h) ? h : [h, ''];
      return `<th scope="col" class="${className}">${escape(label)}</th>`;
    }).join('')}</tr></thead><tbody>${rows.map(cells=>`<tr>${cells.map(({html,className},index)=>{
      const header=headers[index];
      const label=Array.isArray(header)?header[0]:header;
      return `<td class="${className}" data-label="${escape(label)}">${html}</td>`;
    }).join('')}</tr>`).join('')}</tbody></table></div>`;
}
export const cell = (html, className = '') => ({html,className});
export const row = cells => cells;
export const pair = (primary, secondary = '') =>
  `<span class="cell-main">${escape(primary)}</span>${secondary ? `<span class="cell-sub">${escape(secondary)}</span>` : ''}`;

export function selectOptions(items, value) {
  return items.map(item => {
    const [key, label] = item;
    return `<option value="${escape(key)}" ${String(key) === String(value ?? '') ? 'selected' : ''}>${escape(label)}</option>`;
  }).join('');
}
export function input(field, value) {
  const { key, label, type = 'text', items, required, wide, placeholder, min, max, step, maxlength, readonly } = field;
  const extra = `${required ? 'required' : ''} ${readonly ? 'readonly' : ''} ${maxlength ? `maxlength="${maxlength}"` : ''}`;
  const base = `name="${key}" aria-describedby="error-${key}" ${extra}`;
  let control;
  if (type === 'select') control = `<select ${base}>${selectOptions(items,value)}</select>`;
  else if (type === 'textarea') control = `<textarea ${base} rows="3">${escape(value)}</textarea>`;
  else control = `<input ${base} type="${type}" value="${escape(value)}" placeholder="${escape(placeholder)}"
    ${min !== undefined ? `min="${min}"` : ''} ${max !== undefined ? `max="${max}"` : ''}
    ${step !== undefined ? `step="${step}"` : ''} ${type === 'password' ? 'autocomplete="new-password" minlength="6"' : ''}>`;
  return `<label class="field ${wide ? 'wide' : ''}"><span class="label">${escape(label)}${required ? ' *' : ''}</span>
    ${control}<span class="field-error" id="error-${key}" data-error="${key}"></span></label>`;
}

export function pagination(page) {
  const start = page.totalElements ? page.number * page.size + 1 : 0;
  const end = page.number * page.size + page.content.length;
  return `<div class="pagination">
    <span>${number(start)}–${number(end)} / ${number(page.totalElements)}</span>
    <div class="actions"><label>Hiện <select aria-label="Số dòng mỗi trang" data-page-size>
      ${selectOptions([[10,'10'],[20,'20'],[50,'50'],[100,'100']],page.size)}
    </select></label><button type="button" class="icon-button" data-page="${page.number-1}"
      aria-label="Trang trước" ${page.number <= 0 ? 'disabled' : ''}>${icon('chevron-left')}</button>
      <span>${page.number+1} / ${Math.max(1,page.totalPages)}</span>
      <button type="button" class="icon-button" data-page="${page.number+1}"
      aria-label="Trang sau" ${page.number+1 >= page.totalPages ? 'disabled' : ''}>${icon('chevron-right')}</button></div></div>`;
}
export function localPage(rows, query) {
  const size = Number(query.size || 10);
  const totalPages = Math.ceil(rows.length / size);
  const number = Math.min(Number(query.page || 0), Math.max(0, totalPages-1));
  return {content:rows.slice(number*size,(number+1)*size),number,size,totalElements:rows.length,totalPages};
}
export const definitions = entries =>
  `<dl class="detail-grid">${entries.map(([key,value]) => `<div><dt>${escape(key)}</dt><dd>${escape(value === '' || value == null ? '—' : value)}</dd></div>`).join('')}</dl>`;

export function openDialog(title, content, subtitle = '') {
  const dialog = $('#dialog');
  mount(dialog, `<div class="dialog-head"><div><h2 id="dialog-title">${escape(title)}</h2>
    ${subtitle ? `<p class="muted small">${escape(subtitle)}</p>` : ''}</div>
    <button type="button" class="icon-button" data-dialog-close aria-label="Đóng">${icon('x')}</button></div>
    <div class="dialog-content">${content}</div>`);
  for (const close of dialog.querySelectorAll('[data-dialog-close]')) close.onclick = () => dialog.close();
  dialog.oncancel = event => {
    if (dialog.querySelector('form[data-saving]')) event.preventDefault();
  };
  if (!dialog.open) dialog.showModal();
  return dialog;
}

export function confirmDialog(title, description, label, execute, tone = 'primary') {
  const dialog = openDialog(title, `<form><p>${escape(description)}</p><div class="form-alert" role="alert"></div>
    <footer class="dialog-footer">${button('Hủy',null,{attrs:'data-dialog-close'})}${button(label,null,{type:'submit',tone})}</footer></form>`);
  const form = $('form',dialog);
  form.onsubmit = event => {
    event.preventDefault();
    submit(form, async () => {
      await execute();
      if (dialog.open) dialog.close();
    });
  };
  return dialog;
}
