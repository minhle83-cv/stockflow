
import { api, optionsFrom } from './api.js';
import {
  $, escape, number, money, dateTime, mount, table, cell, row, pair, badge, button, action, pageHeader,
  selectOptions, definitions, confirmDialog, showFormError, toast
} from './ui.js';

export async function renderReceipt(ctx, direction, id) {
  const receiving = direction === 'stock-in';
  const {receipt, lines} = await api('/'+direction+'/'+id,{signal:ctx.signal});
  if (!ctx.current()) return;
  const notes = receipt.note ? `<div class="detail-line">${definitions([['Ghi chú',receipt.note]])}</div>` : '';
  mount(ctx.view, pageHeader(receiving?'Chi tiết phiếu nhập':'Chi tiết phiếu xuất',
    'Chứng từ ghi nhận biến động tồn kho đã hoàn tất.',
    button('Về danh sách','arrow-left',{href:'#'+direction})) + `<div class="receipt-grid">
    <div class="receipt-block">
      <section class="panel"><div class="panel-head"><div><h2 class="receipt-number">${escape(receipt.code)}</h2>
      <p>${dateTime(receipt.createdAt)}</p></div>${badge(receipt.status==='COMPLETED'?'Hoàn tất':receipt.status,'good')}</div>
      <div class="panel-body">${definitions([
        ['Kho',receipt.warehouseName], [receiving?'Nhà cung cấp':'Người nhận',receiving?receipt.supplierName:receipt.recipientName],
        ['Người lập',receipt.createdBy],['Thời gian',dateTime(receipt.createdAt)]])}${notes}</div></section>
      <section class="panel"><div class="panel-head"><h2>Mặt hàng trong phiếu</h2></div>
        ${table(['Sản phẩm',['Số lượng','number'],['Đơn giá','number'],['Thành tiền','number']],lines.map(line=>row([
          cell(pair(line.productName,line.sku)),cell(number(line.quantity),'number'),
          cell(money(line.unitPrice),'number'),cell(money(line.subtotal),'number')
        ])))}</section>
    </div>
    <aside class="panel receipt-summary"><div class="panel-head"><h2>Tổng kết phiếu</h2></div>
      <div class="panel-body"><ul class="totals"><li>Mặt hàng<strong>${number(lines.length)}</strong></li>
        <li>Số đơn vị<strong>${number(lines.reduce((sum,line)=>sum+line.quantity,0))}</strong></li>
        <li class="total">Tổng tiền<strong>${money(receipt.totalAmount)}</strong></li></ul>
        ${button('Lịch sử tại kho','history',{href:`#transactions?warehouseId=${receipt.warehouseId}`})}
      </div></aside>
  </div>`);
}

export async function renderNewReceipt(ctx, direction) {
  const receiving = direction === 'stock-in';
  const [warehouses, suppliers] = await Promise.all([
    optionsFrom('/warehouses',{},ctx.signal), receiving ? optionsFrom('/suppliers',{active:true},ctx.signal) : Promise.resolve([])
  ]);
  if (!ctx.current()) return;
  const rows = new Map();
  const candidates = new Map();
  let searchController;
  let searchTimer;
  let loadingBalances = false;
  let balanceRun = 0;
  let searchRun = 0;
  ctx.onCleanup(() => { clearTimeout(searchTimer); searchController?.abort(); });
  const title = receiving ? 'Tạo phiếu nhập' : 'Tạo phiếu xuất';
  mount(ctx.view,pageHeader(title,receiving?'Chọn nhà cung cấp, kho nhận và các mặt hàng cần nhập.':
    'Chọn kho xuất và kiểm tra tồn khả dụng cho từng dòng.',button('Về danh sách','arrow-left',{href:'#'+direction}))
    + `<form id="receipt-form" class="receipt-grid">
      <div class="receipt-block">
        <section class="panel"><div class="panel-head"><h2>Thông tin phiếu</h2></div><div class="panel-body form-grid">
          <label class="field"><span class="label">Kho ${receiving?'nhận':'xuất'} *</span>
            <select name="warehouseId" required aria-describedby="error-warehouseId">${selectOptions(
              [['','Chọn kho'],...warehouses.map(w=>[w.id,w.name+' · '+w.code])],'')}</select>
            <span class="field-error" id="error-warehouseId" data-error="warehouseId"></span>
          </label>
          ${receiving ? `<label class="field"><span class="label">Nhà cung cấp *</span>
              <select name="supplierId" required aria-describedby="error-supplierId">${selectOptions(
                [['','Chọn nhà cung cấp'],...suppliers.map(s=>[s.id,s.name])],'')}</select>
              <span class="field-error" id="error-supplierId" data-error="supplierId"></span></label>`
            : '<label class="field"><span class="label">Người nhận</span><input name="recipientName" maxlength="150"><span class="field-error" data-error="recipientName"></span></label>'}
          <label class="field wide"><span class="label">Ghi chú</span><textarea name="note" rows="2" maxlength="255"></textarea>
            <span class="field-error" data-error="note"></span></label></div>
        </section>
        <section class="panel"><div class="panel-head"><div><h2>Mặt hàng</h2><p>Tìm SKU hoặc tên để thêm vào cùng một phiếu.</p></div></div>
          <div class="panel-body">
            <div class="picker">
              <label class="field"><span class="label">Tìm sản phẩm</span><input id="item-search" type="search"
                placeholder="Ví dụ: TECH-001" maxlength="100" autocomplete="off"></label>
              <ul id="item-results" class="picker-results" aria-label="Sản phẩm tìm thấy" aria-live="polite" hidden></ul>
            </div>
            <div id="receipt-lines"></div><span class="field-error" data-error="lines"></span>
          </div>
        </section>
      </div>
      <aside class="panel receipt-summary"><div class="panel-head"><h2>Tổng kết phiếu</h2></div><div class="panel-body">
        <ul class="totals"><li>Mặt hàng<strong id="line-count">0</strong></li><li>Số đơn vị<strong id="quantity-total">0</strong></li>
          <li class="total">Tổng tiền<strong id="amount-total">0 ₫</strong></li></ul>
        <div class="form-alert" role="alert"></div><br>
        ${button(receiving?'Xác nhận nhập kho':'Xác nhận xuất kho','check',{type:'submit',tone:'primary summary-submit'})}
      </div></aside>
    </form>`);
  const form = $('#receipt-form',ctx.view);
  const itemSearch = $('#item-search',form);
  const picker = $('#item-results',form);
  const linesHost = $('#receipt-lines',form);
  const warehouse = form.elements.warehouseId;
  const primary = $('button[type=submit]',form);

  function totals() {
    const items = [...rows.values()];
    $('#line-count',form).textContent = number(items.length);
    $('#quantity-total',form).textContent = number(items.reduce((sum,item)=>sum+(Number(item.quantity)||0),0));
    const cents = items.reduce((sum,item)=>sum+Math.round((Number(item.price)||0)*100)*(Number(item.quantity)||0),0);
    $('#amount-total',form).textContent = money(cents/100);
    primary.disabled = loadingBalances;
  }

  function renderLines() {
    const items = [...rows.values()];
    mount(linesHost,table([
      'Sản phẩm',...(!receiving?[['Khả dụng','number']]:[]),['Số lượng','number'],['Đơn giá','number'],
      ['Thành tiền','number'],''
    ],items.map(item=>row([
      cell(pair(item.product.name,item.product.sku),'line-label'),
      ...(!receiving?[cell(item.available==null?'—':number(item.available),'number')]:[]),
      cell(`<input type="number" aria-label="Số lượng ${escape(item.product.sku)}" data-line="${item.product.id}" data-field="quantity"
        min="1" max="1000000" step="1" value="${escape(item.quantity)}" required>`,'number'),
      cell(receiving?`<input type="number" aria-label="Đơn giá ${escape(item.product.sku)}" data-line="${item.product.id}" data-field="price"
        min="0" max="99999999.99" step="0.01" value="${escape(item.price)}" required>`:money(item.price),'number'),
      cell(`<span id="subtotal-${item.product.id}">${money(item.quantity*item.price)}</span>`,'number'),
      cell(action('Bỏ '+item.product.sku,'trash-2','remove-line',item.product.id,'destructive'),'row-actions')
    ])),{emptyTitle:'Phiếu chưa có mặt hàng',emptyDescription:'Tìm sản phẩm bằng SKU hoặc tên ở ô phía trên.',glyph:'package-open',className:'line-table'}));
    totals();
  }

  async function checkBalances() {
    if (receiving) return;
    const run = ++balanceRun;
    const location = warehouse.value;
    const items = [...rows.values()];
    items.forEach(item=>{ item.available=null; });
    loadingBalances = Boolean(location && items.length);
    totals();
    if (!loadingBalances) { renderLines(); return; }
    try {
      const results = await Promise.all(items.map(item=>api('/inventory',{
        query:{productId:item.product.id,warehouseId:location,size:1},signal:ctx.signal
      })));
      if (run!==balanceRun || !ctx.current()) return;
      items.forEach((item,index)=>{ item.available=results[index].content[0]?.quantity ?? 0; });
    } catch(error) {
      if (error.name!=='AbortError' && run===balanceRun) toast(error.message,true);
    } finally {
      if (run===balanceRun && ctx.current()) {
        loadingBalances=false;
        renderLines();
      }
    }
  }
  warehouse.onchange = checkBalances;

  async function search() {
    const run = ++searchRun;
    searchController?.abort();
    searchController = new AbortController();
    const keyword = itemSearch.value.trim();
    if (!keyword) { picker.hidden=true; return; }
    picker.hidden=false;
    mount(picker,'<li class="picker-message">Đang tìm…</li>');
    try {
      const result = await api('/products',{query:{search:keyword,active:true,size:15,sortBy:'sku'},signal:searchController.signal});
      if (run!==searchRun || !ctx.current()) return;
      candidates.clear();
      mount(picker,result.content.length ? result.content.map(product=>{
        candidates.set(product.id,product);
        const selected = rows.has(product.id);
        return `<li><button type="button" data-add-item="${product.id}" ${selected?'disabled':''}>
          <span>${pair(product.name,product.sku)}</span><span class="muted small">${selected?'Đã thêm':'Thêm'}</span></button></li>`;
      }).join(''):'<li class="picker-message">Không tìm thấy sản phẩm đang hoạt động.</li>');
    } catch(error) {
      if(error.name!=='AbortError' && run===searchRun && ctx.current()) {
        mount(picker,`<li class="picker-message" role="alert">${escape(error.message)}</li>`);
      }
    }
  }
  itemSearch.oninput = () => { clearTimeout(searchTimer); searchTimer=setTimeout(search,200); };
  itemSearch.onkeydown = event => {
    if (event.key==='Enter') { event.preventDefault(); clearTimeout(searchTimer); search(); }
    if (event.key==='Escape') { searchRun++; searchController?.abort(); picker.hidden=true; }
  };
  picker.onclick = event => {
    const control=event.target.closest('[data-add-item]');
    if (!control) return;
    if (rows.size>=100) { toast('Mỗi phiếu tối đa 100 dòng.',true); return; }
    const product=candidates.get(Number(control.dataset.addItem));
    if (!product || rows.has(product.id)) return;
    rows.set(product.id,{product,quantity:1,price:receiving?product.costPrice:product.sellingPrice,available:null});
    itemSearch.value='';
    picker.hidden=true;
    renderLines();
    if (!receiving) checkBalances();
    itemSearch.focus();
  };
  linesHost.oninput = event => {
    const {line,field}=event.target.dataset;
    const item=rows.get(Number(line));
    if (!item) return;
    item[field]=event.target.value;
    $('#subtotal-'+line,form).textContent=money(item.quantity*item.price);
    totals();
  };
  linesHost.onclick = event => {
    const control=event.target.closest('[data-action="remove-line"]');
    if (!control) return;
    rows.delete(Number(control.dataset.id));
    renderLines();
    if (!receiving) checkBalances();
  };
  renderLines();

  form.onsubmit = event => {
    event.preventDefault();
    showFormError(form,null);
    if (!rows.size) { showFormError(form,{message:'Hãy thêm ít nhất một sản phẩm.'}); itemSearch.focus(); return; }
    if (loadingBalances) return;
    const items=[...rows.values()];
    if (!receiving) {
      const invalid=items.find(item=>item.available==null || Number(item.quantity)>item.available);
      if (invalid) {
        showFormError(form,{message:invalid.available==null
          ? 'Chưa đọc được tồn khả dụng. Hãy chọn lại kho.'
          : `${invalid.product.sku}: tồn khả dụng tại kho này là ${number(invalid.available)}.${Number(invalid.quantity)>invalid.available?' Số lượng xuất vượt tồn.':''}`});
        return;
      }
    }
    const values=new FormData(form);
    const body={
      warehouseId:Number(values.get('warehouseId')), note:values.get('note')?.trim() || null,
      lines:items.map(item=>({productId:item.product.id,quantity:Number(item.quantity),
        ...(receiving?{unitPrice:Number(item.price)}:{})}))
    };
    if (receiving) body.supplierId=Number(values.get('supplierId'));
    else body.recipientName=values.get('recipientName')?.trim()||null;
    confirmDialog(title,`Ghi nhận ${items.length} mặt hàng tại kho đã chọn. Số dư được cập nhật khi phiếu hoàn tất.`,
      receiving?'Ghi nhận nhập kho':'Ghi nhận xuất kho',async()=>{
        const saved=await api('/'+direction,{method:'POST',body});
        toast(receiving?'Đã lập phiếu nhập kho.':'Đã lập phiếu xuất kho.');
        ctx.go(direction+'/'+saved.receipt.id);
      });
  };
}
