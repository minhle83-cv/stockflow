
import { api, optionsFrom, roles, hasRole, canManage, canOperate } from './api.js';
import {
  $, escape, number, money, dateTime, action, button, activeBadge, stockBadge, typeBadge, badge, pageHeader,
  cell, row, pair, table, pagination, localPage, mount, selectOptions, definitions, input, openDialog,
  confirmDialog, submit, toast
} from './ui.js';

const statusItems = [['','Tất cả trạng thái'],['true','Đang hoạt động'],['false','Đã vô hiệu']];
const stockItems = [['','Mọi mức tồn'],['IN_STOCK','Còn hàng'],['LOW_STOCK','Sắp hết'],['OUT_OF_STOCK','Hết hàng']];
const roleItems = Object.entries(roles);
const categories = signal => optionsFrom('/categories', {}, signal);
const warehouses = signal => optionsFrom('/warehouses', {}, signal);
const optionLabels = rows => rows.map(item => [item.id, item.name]);
const text = (key,label,maxlength,required = false,extra = {}) => ({key,label,maxlength,required,...extra});
const select = (key,label,items,required = false) => ({key,label,type:'select',items,required});
const numeric = (key,label,min,step,max,required=false) => ({key,label,type:'number',min,step,max,required});

function filterControl(filter, query) {
  return `<label class="field"><span class="label">${escape(filter.label)}</span>
    <select name="${filter.key}">${selectOptions(filter.items,query[filter.key])}</select></label>`;
}

export async function renderList(ctx, configuration) {
  const cfg = configuration;
  const filters = cfg.filters ? await cfg.filters(ctx.signal) : [];
  const query = ctx.query;
  const sort = query.sort || cfg.sort?.[0]?.[0] || '';
  const sortIndex = sort.lastIndexOf(':');
  const apiQuery = { page: query.page, size: query.size, sortBy: sort.slice(0,sortIndex),
    sortDir: sort.slice(sortIndex+1), search: query.search };
  for (const key of [...filters.map(filter => filter.key), ...(cfg.extraQuery || [])]) apiQuery[key] = query[key];
  if (cfg.dateFilter) { apiQuery.from = query.from; apiQuery.to = query.to; }
  const raw = await api(cfg.path, {query: apiQuery, signal: ctx.signal});
  const data = Array.isArray(raw) ? localPage(cfg.filterLocal ? cfg.filterLocal(raw, query, sort) : raw, query) : raw;
  if (!ctx.current()) return;
  if (!data.content.length && data.totalPages && Number(apiQuery.page) >= data.totalPages) {
    ctx.go(ctx.route,{...query,page:data.totalPages-1});
    return;
  }
  const create = typeof cfg.createLink === 'function' ? cfg.createLink() : cfg.createLink;
  const canEdit = cfg.edit && canManage();
  const headingActions = create ? button(cfg.addLabel,'plus',{href:create,tone:'primary'})
    : canEdit ? button(cfg.addLabel,'plus',{action:'new',tone:'primary'}) : '';
  const rows = data.content.map(item => cfg.row(item));
  mount(ctx.view, pageHeader(cfg.title,cfg.description,headingActions) + `<section class="panel">
    <form class="toolbar" id="filters">
      ${cfg.search ? `<label class="field search-field"><span class="label">Tìm kiếm</span><span class="search-wrap">
        ${iconSearch()}<input name="search" type="search" placeholder="${escape(cfg.search)}" maxlength="100" value="${escape(query.search)}"></span></label>` : ''}
      ${filters.map(filter => filterControl(filter,query)).join('')}
      ${cfg.dateFilter ? `<label class="field"><span class="label">Từ ngày</span><input type="date" name="from" value="${escape(query.from)}"></label>
        <label class="field"><span class="label">Đến ngày</span><input type="date" name="to" value="${escape(query.to)}"></label>` : ''}
      ${cfg.sort ? filterControl({key:'sort',label:'Sắp xếp',items:cfg.sort},{...query,sort}) : ''}
      ${button('Áp dụng','filter',{type:'submit'})}
      ${Object.keys(query).some(key => !['sort','page','size'].includes(key))
        ? button('Xóa lọc',null,{action:'clear',tone:'text'}) : ''}
    </form>
    ${table(cfg.headers,rows,{label: cfg.title,emptyTitle:cfg.emptyTitle})}${pagination(data)}</section>`);
  const form = $('#filters',ctx.view);
  const apply = () => {
    const values = Object.fromEntries([...new FormData(form)].map(([key,value]) => [key,value.trim()]));
    if (values.from && values.to && values.from > values.to) {
      toast('Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.',true);
      return;
    }
    const extra = Object.fromEntries((cfg.extraQuery || []).map(key => [key,query[key]]));
    ctx.go(ctx.route,{...extra,...values,size:query.size});
  };
  form.onsubmit = event => { event.preventDefault(); apply(); };
  form.onchange = event => { if (event.target.matches('select')) apply(); };
  for (const control of ctx.view.querySelectorAll('[data-page]')) {
    control.onclick = () => ctx.go(ctx.route,{...query,page:control.dataset.page});
  }
  $('[data-page-size]',ctx.view).onchange = event => ctx.go(ctx.route,{...query,page:0,size:event.target.value});
  ctx.view.onclick = async event => {
    const control = event.target.closest('[data-action]');
    if (!control) return;
    const { action: key, id } = control.dataset;
    if (key === 'clear') { ctx.go(ctx.route,{}); return; }
    if (key === 'retry') { ctx.refresh(); return; }
    if (key === 'delete' && hasRole('ADMIN') && cfg.remove) {
      const item = data.content.find(item => String(item.id) === id);
      confirmDialog('Xóa ' + cfg.noun, `Xóa “${item.name}”? Nếu đang có tham chiếu, hệ thống sẽ giữ bản ghi.`,
        'Xác nhận xóa', async () => {
          await api(cfg.path+'/'+id,{method:'DELETE'});
          toast('Đã xóa '+cfg.noun+'.');
          ctx.refresh();
        },'danger');
      return;
    }
    if (key === 'edit' || key === 'view' || key === 'new') {
      if (key !== 'view' && !canEdit) return;
      control.disabled = true;
      try {
        await showEntity(ctx,cfg,key,id);
      } catch(error) {
        if (error.name !== 'AbortError') toast(error.message,true);
      } finally {
        control.disabled = false;
      }
    }
  };
}

function iconSearch() {
  return '<i data-lucide="search" aria-hidden="true"></i>';
}

async function showEntity(ctx,cfg,mode,id) {
  const entity = mode === 'new' ? {} : await api(cfg.path+'/'+id,{signal:ctx.signal});
  if (mode === 'view') {
    const extra = cfg.extra ? await cfg.extra(entity,ctx.signal) : '';
    if (ctx.current()) openDialog(cfg.detailTitle(entity), definitions(cfg.detail(entity)) + extra);
    return;
  }
  const fields = await cfg.edit(entity,ctx.signal);
  if (!ctx.current()) return;
  const dialog = openDialog((id ? 'Chỉnh sửa ' : 'Thêm ')+cfg.noun,`<form>
    <div class="form-alert" role="alert"></div><div class="form-grid">
    ${fields.map(field => input(field,field.value ?? entity[field.key])).join('')}</div>
    <footer class="dialog-footer">${button('Hủy',null,{attrs:'data-dialog-close'})}
      ${button(id ? 'Lưu thay đổi' : 'Tạo '+cfg.noun,'check',{type:'submit',tone:'primary'})}</footer></form>`);
  const form = $('form',dialog);
  form.onsubmit = event => {
    event.preventDefault();
    submit(form,async () => {
      const values = {};
      const payload = new FormData(form);
      for (const field of fields) {
        if (field.readonly) continue;
        const value = payload.get(field.key);
        if (field.boolean) values[field.key] = value === 'true';
        else if (field.numeric || field.type === 'number') values[field.key] = value === '' ? null : Number(value);
        else values[field.key] = value === '' ? null : field.type === 'password' ? value : value.trim();
      }
      await api(cfg.path+(id ? '/' + id : ''),{method:id?'PUT':'POST',body:values});
      dialog.close();
      toast(id ? 'Đã lưu thay đổi.' : 'Đã tạo '+cfg.noun+'.');
      ctx.refresh();
    });
  };
}

const entityActions = (item, remove = true) => cell(
  action('Xem chi tiết','eye','view',item.id)
  + (canManage() ? action('Chỉnh sửa','pencil','edit',item.id) : '')
  + (remove && hasRole('ADMIN') ? action('Xóa','trash-2','delete',item.id,'destructive') : ''),
  'row-actions');
const activeField = value => ({...select('active','Trạng thái',statusItems.slice(1),true),boolean:true,value:value ?? true});
const getStatus = value => value ? 'Đang hoạt động' : 'Đã vô hiệu';
const baseSort = [['name:asc','Tên A–Z'],['name:desc','Tên Z–A'],['id:desc','Mới nhất']];
const contactFields = [
  text('contactName','Người liên hệ',100), text('email','Email',100,false,{type:'email'}),
  text('phone','Điện thoại',20,false,{type:'tel'}), text('address','Địa chỉ',255,false,{wide:true})
];
const inventoryLink = (label, key, id) => button(label,'layers-3',{href:`#inventory?${key}=${id}`});

export const collections = {
  products: {
    path:'/products', title:'Sản phẩm', description:'Quản lý danh mục hàng hóa, giá và tổng tồn theo SKU.',
    noun:'sản phẩm', addLabel:'Thêm sản phẩm', search:'Tìm theo tên hoặc SKU', remove:true,
    headers:['Sản phẩm','Danh mục',['Giá bán','number'],['Tổng tồn','number'],'Mức tồn','Trạng thái','Thao tác'],
    sort:[...baseSort,['sku:asc','SKU A–Z'],['price:desc','Giá cao nhất'],['quantity:asc','Tồn thấp nhất'],['quantity:desc','Tồn cao nhất']],
    filters:async signal=>[
      {key:'categoryId',label:'Danh mục',items:[['','Tất cả danh mục'],...optionLabels(await categories(signal))]},
      {key:'active',label:'Trạng thái',items:statusItems}
    ],
    row:p=>row([
      cell(pair(p.name,p.sku)),cell(escape(p.categoryName)),cell(money(p.sellingPrice),'number'),
      cell(number(p.quantity)+' '+escape(p.unit),'number'),
      cell(stockBadge(p.quantity===0?'OUT_OF_STOCK':p.quantity<=p.minStockLevel?'LOW_STOCK':'IN_STOCK')),
      cell(activeBadge(p.active)),entityActions(p)
    ]),
    edit:async(p,signal)=>[
      text('sku','SKU',50,true),text('name','Tên sản phẩm',100,true),
      {...select('categoryId','Danh mục',[['','Chọn danh mục'],...optionLabels(await categories(signal))],true),numeric:true},
      {...text('unit','Đơn vị tính',30,true),value:p.unit || 'cái'},
      {...numeric('costPrice','Giá vốn (VNĐ)',0,.01,99999999.99),value:p.costPrice ?? 0},
      numeric('sellingPrice','Giá bán (VNĐ)',.01,.01,99999999.99,true),
      {...numeric('minStockLevel','Ngưỡng tồn thấp',0,1,2147483647,true),value:p.minStockLevel ?? 10},
      activeField(p.active),text('description','Mô tả',16000,false,{type:'textarea',wide:true})
    ],
    detailTitle:p=>p.name,
    detail:p=>[['SKU',p.sku],['Danh mục',p.categoryName],['Giá vốn',money(p.costPrice)],['Giá bán',money(p.sellingPrice)],
      ['Tổng tồn',number(p.quantity)+' '+p.unit],['Ngưỡng tồn thấp',number(p.minStockLevel)],['Trạng thái',getStatus(p.active)],['Mô tả',p.description]],
    extra:async(p,signal)=>{
      if (!canOperate()) return '';
      const stock = await api('/inventory/products/'+p.id,{signal});
      return `<div class="detail-line"><h3>Tồn theo kho</h3>${table(['Kho',['Tồn','number'],'Mức tồn'],stock.warehouses.map(s=>row([
        cell(escape(s.warehouseName)),cell(number(s.quantity),'number'),cell(stockBadge(s.stockStatus))
      ])))}<div class="actions">${inventoryLink('Xem tồn chi tiết','productId',p.id)}
      ${button('Lịch sử','history',{href:`#transactions?productId=${p.id}`})}</div></div>`;
    }
  },
  categories: {
    path:'/categories',title:'Danh mục',description:'Phân nhóm sản phẩm để tìm kiếm và quản lý nhanh.',
    noun:'danh mục',addLabel:'Thêm danh mục',search:'Tìm tên danh mục',remove:true,
    headers:['Danh mục','Mô tả','Thao tác'],
    row:c=>row([cell(pair(c.name)),cell(escape(c.description || '—')),entityActions(c)]),
    edit:()=>[text('name','Tên danh mục',100,true,{wide:true}),text('description','Mô tả',255,false,{type:'textarea',wide:true})],
    detailTitle:c=>c.name,detail:c=>[['Tên danh mục',c.name],['Mô tả',c.description]],
    extra:c=>`<div class="detail-line">${button('Xem sản phẩm','package',{href:`#products?categoryId=${c.id}`})}</div>`
  },
  suppliers: {
    path:'/suppliers',title:'Nhà cung cấp',description:'Tra cứu đối tác và quản lý thông tin liên hệ khi nhập kho.',
    noun:'nhà cung cấp',addLabel:'Thêm nhà cung cấp',search:'Tên, email hoặc người liên hệ',remove:true,
    headers:['Nhà cung cấp','Liên hệ','Điện thoại','Trạng thái','Thao tác'],sort:baseSort,
    filters:()=>[{key:'active',label:'Trạng thái',items:statusItems}],
    row:s=>row([cell(pair(s.name,s.address)),cell(pair(s.contactName || '—',s.email)),cell(escape(s.phone || '—')),
      cell(activeBadge(s.active)),entityActions(s)]),
    edit:s=>[text('name','Tên nhà cung cấp',150,true,{wide:true}),...contactFields,activeField(s.active)],
    detailTitle:s=>s.name,detail:s=>[['Tên',s.name],['Người liên hệ',s.contactName],['Email',s.email],
      ['Điện thoại',s.phone],['Địa chỉ',s.address],['Trạng thái',getStatus(s.active)]],
    extra:s=>`<div class="detail-line">${button('Xem phiếu nhập','arrow-down-to-line',{href:`#stock-in?supplierId=${s.id}`})}</div>`
  },
  warehouses: {
    path:'/warehouses',title:'Kho hàng',description:'Theo dõi địa điểm lưu kho và số lượng hàng tại từng kho.',
    noun:'kho hàng',addLabel:'Thêm kho',search:'Tên, mã kho hoặc vị trí',remove:true,
    headers:['Kho hàng','Vị trí','Mô tả',['Số lượng tồn','number'],'Thao tác'],
    sort:[['name:asc','Tên A–Z'],['code:asc','Mã kho A–Z'],['quantity:desc','Tồn cao nhất']],
    filterLocal(rows,query,sort) {
      const term=(query.search || '').toLocaleLowerCase('vi');
      const key=sort.split(':')[0];
      return rows.filter(w=>[w.code,w.name,w.location].some(s=>(s||'').toLocaleLowerCase('vi').includes(term)))
        .sort((a,b)=>key==='quantity'?b.quantity-a.quantity:String(a[key]).localeCompare(String(b[key]),'vi'));
    },
    row:w=>row([cell(pair(w.name,w.code)),cell(escape(w.location || '—')),cell(escape(w.description || '—')),
      cell(number(w.quantity),'number'),entityActions(w)]),
    edit:()=>[text('code','Mã kho',255,true),text('name','Tên kho',255,true),
      text('location','Vị trí',255,false,{wide:true}),text('description','Mô tả',255,false,{wide:true,type:'textarea'})],
    detailTitle:w=>w.name,detail:w=>[['Mã kho',w.code],['Tên kho',w.name],['Vị trí',w.location],['Mô tả',w.description]],
    extra:w=>`<div class="detail-line">${inventoryLink('Xem tồn của kho','warehouseId',w.id)}</div>`
  },
  users: {
    path:'/users',title:'Người dùng',description:'Quản lý tài khoản và phân quyền truy cập StockFlow.',
    noun:'tài khoản',addLabel:'Tạo tài khoản',search:'Tên đăng nhập, tên hoặc email',
    headers:['Tài khoản','Thông tin liên hệ','Vai trò','Trạng thái','Thao tác'],
    sort:[['id:desc','Mới nhất'],['username:asc','Tên đăng nhập A–Z'],['fullName:asc','Họ tên A–Z'],['email:asc','Email A–Z']],
    filters:()=>[{key:'role',label:'Vai trò',items:[['','Tất cả vai trò'],...roleItems]},{key:'active',label:'Trạng thái',items:statusItems}],
    row:u=>row([cell(pair(u.username,u.fullName)),cell(pair(u.email,u.phone)),
      cell(u.roles.map(r=>badge(roles[r]||r,'blue')).join(' ')),cell(activeBadge(u.active)),entityActions(u,false)]),
    edit:u=>[
      text('username','Tên đăng nhập',50,true,{readonly:Boolean(u.id)}),text('email','Email',100,true,{type:'email'}),
      ...(!u.id?[text('password','Mật khẩu',72,true,{type:'password'})]:[]),
      text('fullName','Họ và tên',100),text('phone','Điện thoại',20,false,{type:'tel'}),
      {...select('role','Vai trò',roleItems,true),value:u.roles?.[0] || 'USER'},activeField(u.active)
    ],
    detailTitle:u=>u.username,detail:u=>[['Tên đăng nhập',u.username],['Họ và tên',u.fullName],['Email',u.email],
      ['Điện thoại',u.phone],['Vai trò',u.roles.map(r=>roles[r]||r).join(', ')],['Trạng thái',getStatus(u.active)]]
  }
};

export async function renderWarehouses(ctx) {
  const overview = await api('/dashboard',{query:{limit:1},signal:ctx.signal});
  const quantities = new Map(overview.byWarehouse.map(item=>[item.warehouseId,item.quantity]));
  await renderList(ctx,{...collections.warehouses,filterLocal:(rows,query,sort)=>collections.warehouses.filterLocal(
    rows.map(w=>({...w,quantity:quantities.get(w.id) ?? 0})),query,sort)});
}

export const inventory = {
  path:'/inventory',title:'Tồn kho',description:'Số dư theo SKU, kho và ngưỡng cảnh báo.',
  search:'Tìm theo tên hoặc SKU',headers:['Sản phẩm','Kho',['Tồn khả dụng','number'],['Ngưỡng','number'],'Mức tồn','Lịch sử'],
  sort:[['sku:asc','SKU A–Z'],['name:asc','Tên A–Z'],['quantity:asc','Tồn thấp nhất'],['quantity:desc','Tồn cao nhất']],
  extraQuery:['productId'],
  filters:async signal=>{
    const [w,c]=await Promise.all([warehouses(signal),categories(signal)]);
    return [{key:'warehouseId',label:'Kho',items:[['','Tất cả kho'],...optionLabels(w)]},
      {key:'categoryId',label:'Danh mục',items:[['','Tất cả danh mục'],...optionLabels(c)]},
      {key:'stockStatus',label:'Mức tồn',items:stockItems}];
  },
  row:i=>row([cell(pair(i.productName,i.sku)),cell(escape(i.warehouseName)),cell(number(i.quantity),'number'),cell(number(i.minStockLevel),'number'),
    cell(stockBadge(i.stockStatus)),cell(button('Xem lịch sử','history',{href:`#transactions?productId=${i.productId}&warehouseId=${i.warehouseId}`,tone:'text'}))])
};

export async function renderTransactions(ctx) {
  const lookup = new Map((await warehouses(ctx.signal)).map(w=>[w.id,w.name]));
  await renderList(ctx,{
    path:'/transactions',title:'Lịch sử giao dịch',description:'Truy vết từng biến động hàng tồn theo phiếu và kho.',
    headers:['Phiếu','Loại','Sản phẩm','Kho',['Số lượng','number'],'Thời gian','Ghi chú'],extraQuery:['productId'],
    sort:[['createdAt:desc','Mới nhất'],['createdAt:asc','Cũ nhất'],['quantity:desc','Số lượng lớn nhất']],
    filters:()=>[{key:'warehouseId',label:'Kho',items:[['','Tất cả kho'],...[...lookup].map(([id,name])=>[id,name])]},
      {key:'type',label:'Biến động',items:[['','Nhập và xuất'],['IMPORT','Nhập kho'],['EXPORT','Xuất kho']]}],
    row:t=>row([
      cell(t.type==='EXPORT' || canManage() ? `<a class="receipt-link" href="#stock-${t.type==='IMPORT'?'in':'out'}/${t.receiptId}">${escape(t.code)}</a>` : escape(t.code)),
      cell(typeBadge(t.type)),cell(escape(t.productName)),cell(escape(lookup.get(t.warehouseId) || '—')),
      cell((t.type==='IMPORT'?'+':'−')+number(t.quantity),'number'),cell(dateTime(t.createdAt)),cell(escape(t.note || '—'))
    ])
  });
}

export function receiptList(direction) {
  const receiving = direction === 'stock-in';
  return {
    path:'/'+direction,title:receiving?'Phiếu nhập kho':'Phiếu xuất kho',
    description:receiving?'Tiếp nhận hàng từ nhà cung cấp và truy vết phiếu nhập.':'Xuất hàng từ kho và theo dõi các phiếu đã hoàn tất.',
    addLabel:receiving?'Tạo phiếu nhập':'Tạo phiếu xuất',createLink:'#'+direction+'/new',
    search:'Tìm theo mã phiếu',dateFilter:true,
    headers:['Mã phiếu','Kho',receiving?'Nhà cung cấp':'Người nhận','Người lập','Ngày tạo',['Tổng tiền','number'],'Trạng thái'],
    sort:[['createdAt:desc','Mới nhất'],['createdAt:asc','Cũ nhất'],['code:asc','Mã phiếu A–Z'],['totalAmount:desc','Tổng tiền cao nhất']],
    filters:async signal=>{
      const [w,s]=await Promise.all([warehouses(signal),
        receiving ? optionsFrom('/suppliers',{},signal) : Promise.resolve([])]);
      return [{key:'warehouseId',label:'Kho',items:[['','Tất cả kho'],...optionLabels(w)]},
        ...(receiving?[{key:'supplierId',label:'Nhà cung cấp',items:[['','Tất cả nhà cung cấp'],...optionLabels(s)]}]:[])];
    },
    row:r=>row([
      cell(`<a class="receipt-link" href="#${direction}/${r.id}">${escape(r.code)}</a>`),cell(escape(r.warehouseName)),
      cell(escape((receiving?r.supplierName:r.recipientName)||'—')),cell(escape(r.createdBy)),cell(dateTime(r.createdAt)),
      cell(money(r.totalAmount),'number'),cell(badge(r.status==='COMPLETED'?'Hoàn tất':r.status,'good'))
    ])
  };
}
