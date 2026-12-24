
import { api, getSession, setSession, params, roles, hasRole, canManage, canOperate } from './api.js';
import { $, escape, icon, mount, icons, button, pageLoading, errorState, submit, toast } from './ui.js';
import { renderDashboard } from './dashboard.js';
import { collections, renderList, renderWarehouses, inventory, renderTransactions, receiptList } from './lists.js';
import { renderNewReceipt, renderReceipt } from './receipts.js';

const view=$('#view');
const shell=$('#shell');
const auth=$('#auth');
const nav=$('#navigation');
const menu=$('#menu');
const scrim=$('#scrim');
const collapse=$('#collapse');
let controller;
let dispose=[];
let drawerOpen=false;
let collapsed=localStorage.getItem('stockflow.sidebar')==='compact';

const groups=[
  ['Không gian kho',[
    ['dashboard','Tổng quan','layout-dashboard',canOperate],
    ['products','Sản phẩm','package',()=>true],
    ['categories','Danh mục','tags',()=>true],
    ['suppliers','Nhà cung cấp','truck',canManage],
    ['warehouses','Kho hàng','warehouse',canOperate]
  ]],
  ['Vận hành',[
    ['stock-in','Phiếu nhập kho','arrow-down-to-line',canManage],
    ['stock-out','Phiếu xuất kho','arrow-up-from-line',canOperate],
    ['inventory','Tồn kho','layers-3',canOperate],
    ['transactions','Lịch sử giao dịch','history',canOperate]
  ]],
  ['Quản trị',[
    ['users','Người dùng','users',()=>hasRole('ADMIN')]
  ]]
];

function cleanView() {
  controller?.abort();
  controller=null;
  dispose.forEach(fn=>fn());
  dispose=[];
  view.onclick=null;
  if($('#dialog').open) $('#dialog').close();
}

function go(route,query={}) {
  const suffix=params(query).toString();
  const target='#'+route+(suffix?'?'+suffix:'');
  if(location.hash===target) render();
  else location.hash=target;
}

function readRoute() {
  const [route,search]=location.hash.slice(1).split('?',2);
  const chosen=route || (canOperate()?'dashboard':'products');
  const [base,sub,...extra]=chosen.split('/');
  const entry=groups.flatMap(group=>group[1]).find(item=>item[0]===base);
  if(!entry || !entry[3]() || extra.length ||
    (sub && (!['stock-in','stock-out'].includes(base) || !/^(new|[1-9][0-9]*)$/.test(sub)))) {
    return {route:canOperate()?'dashboard':'products',base:canOperate()?'dashboard':'products',query:{},invalid:true};
  }
  return {route:chosen,base,sub,query:Object.fromEntries(new URLSearchParams(search)),title:entry[1]};
}

function updateNav(active) {
  mount(nav,groups.map(([heading,links])=>{
    const visible=links.filter(link=>link[3]());
    if(!visible.length)return '';
    return `<div class="nav-group"><p class="nav-heading">${heading}</p>${visible.map(([route,label,glyph])=>
      `<a class="nav-link" href="#${route}" aria-label="${label}" title="${label}"
        ${route===active?'aria-current="page"':''}>${icon(glyph)}<span>${label}</span></a>`).join('')}</div>`;
  }).join(''));
}

function setDrawer(open) {
  drawerOpen=open;
  shell.classList.toggle('drawer-open',open);
  scrim.hidden=!open;
  menu.setAttribute('aria-expanded',String(open));
}

function updateCollapse() {
  shell.classList.toggle('collapsed',collapsed);
  collapse.setAttribute('aria-pressed',String(collapsed));
  collapse.setAttribute('aria-label',collapsed?'Mở rộng menu':'Thu gọn menu');
  collapse.title=collapsed?'Mở rộng menu':'Thu gọn menu';
  mount(collapse,icon(collapsed?'panel-left-open':'panel-left-close')+
    '<span>'+(collapsed?'Mở rộng menu':'Thu gọn menu')+'</span>');
}

function showAuth(mode='login', username='') {
  cleanView();
  shell.hidden=true;
  auth.hidden=false;
  setDrawer(false);
  document.title='Đăng nhập — StockFlow';
  const registration=mode==='register';
  const title=registration?'Tạo tài khoản':'Đăng nhập';
  const root=$('#auth-form');
  mount(root,`<h2>${title}</h2><p class="intro muted">${registration?'Tạo tài khoản để tra cứu sản phẩm và danh mục.':'Truy cập không gian quản lý kho StockFlow.'}</p>
    <form><div class="form-alert" role="alert"></div>
      <label class="field"><span class="label">Tên đăng nhập</span>
        <input id="auth-user" name="username" autocomplete="username" maxlength="50" value="${escape(username)}" required
          aria-describedby="auth-error-user"><span id="auth-error-user" data-error="username" class="field-error"></span></label>
      ${registration?`<label class="field"><span class="label">Email</span>
        <input name="email" type="email" autocomplete="email" maxlength="100" required aria-describedby="auth-error-email">
        <span id="auth-error-email" data-error="email" class="field-error"></span></label>
        <label class="field"><span class="label">Họ và tên</span>
        <input name="fullName" autocomplete="name" maxlength="100"></label>`:''}
      <div class="field"><label class="label" for="auth-password">Mật khẩu</label><div class="password-wrap">
        <input id="auth-password" name="password" type="password" autocomplete="${registration?'new-password':'current-password'}"
          maxlength="72" ${registration?'minlength="6"':''} required aria-describedby="auth-error-password">
        <button class="icon-button" id="show-password" type="button" aria-label="Hiện mật khẩu" aria-pressed="false">${icon('eye')}</button>
      </div><span id="auth-error-password" data-error="password" class="field-error"></span></div>
      ${button(title,registration?'user-plus':'arrow-right',{type:'submit',tone:'primary'})}
    </form><p class="auth-switch">${registration?'Đã có tài khoản?':'Chưa có tài khoản?'}
      <button type="button" id="auth-switch">${registration?'Đăng nhập':'Đăng ký'}</button></p>`);
  $('#auth-switch',root).onclick=()=>showAuth(registration?'login':'register',$('#auth-user',root).value);
  $('#show-password',root).onclick=event=>{
    const input=$('#auth-password',root);
    const show=input.type==='password';
    input.type=show?'text':'password';
    event.currentTarget.setAttribute('aria-pressed',String(show));
    event.currentTarget.setAttribute('aria-label',show?'Ẩn mật khẩu':'Hiện mật khẩu');
    mount(event.currentTarget,icon(show?'eye-off':'eye'));
  };
  const form=$('form',root);
  form.onsubmit=event=>{
    event.preventDefault();
    submit(form,async()=>{
      const fields=new FormData(form);
      const body={username:fields.get('username').trim(),password:fields.get('password')};
      if(!body.username){const error=new Error('Vui lòng nhập tên đăng nhập.');error.fields={username:error.message};throw error;}
      if(registration){body.email=fields.get('email').trim();body.fullName=fields.get('fullName').trim();}
      const data=await api(registration?'/auth/register':'/auth/login',{method:'POST',body,auth:false});
      if(registration){
        toast('Tài khoản đã được tạo. Bạn có thể đăng nhập.');
        showAuth('login',body.username);
        $('#auth-password').focus();
        return;
      }
      setSession(data);
      go(canOperate()?'dashboard':'products');
    });
  };
}

async function render() {
  const session=getSession();
  if(!session) { showAuth(); return; }
  cleanView();
  auth.hidden=true;
  shell.hidden=false;
  setDrawer(false);
  const page=readRoute();
  if(page.invalid) {
    history.replaceState(null,'','#'+page.route);
    toast('Tài khoản của bạn không thể mở trang này.',true);
    return render();
  }
  controller=new AbortController();
  const signal=controller.signal;
  const ctx={...page,view,signal,go,refresh:render,current:()=>!signal.aborted,
    onCleanup:fn=>dispose.push(fn)};
  $('.sidebar-brand').href=canOperate()?'#dashboard':'#products';
  $('#crumb-current').textContent=page.title;
  $('#account-name').textContent=session.username;
  $('#account-avatar').textContent=session.username.slice(0,1).toLocaleUpperCase('vi');
  $('#account-role').textContent=session.roles.map(role=>roles[role]||role).join(' · ');
  document.title=page.title+' — StockFlow';
  updateNav(page.base);
  mount(view,pageLoading());
  window.scrollTo(0,0);
  try {
    if(page.base==='dashboard') await renderDashboard(ctx);
    else if(page.base==='warehouses') await renderWarehouses(ctx);
    else if(page.base==='inventory') await renderList(ctx,inventory);
    else if(page.base==='transactions') await renderTransactions(ctx);
    else if(page.base==='stock-in' || page.base==='stock-out'){
      if(page.sub==='new') await renderNewReceipt(ctx,page.base);
      else if(page.sub) await renderReceipt(ctx,page.base,page.sub);
      else await renderList(ctx,receiptList(page.base));
    } else await renderList(ctx,collections[page.base]);
  } catch(error) {
    if(!signal.aborted && error.name!=='AbortError'){
      mount(view,errorState(error));
      $('[data-action="retry"]',view).onclick=render;
    }
  }
}

collapse.onclick=()=>{collapsed=!collapsed;localStorage.setItem('stockflow.sidebar',collapsed?'compact':'full');updateCollapse();};
menu.onclick=()=>setDrawer(!drawerOpen);
scrim.onclick=()=>{setDrawer(false);menu.focus();};
nav.onclick=event=>{if(event.target.closest('a'))setDrawer(false);};
document.addEventListener('keydown',event=>{if(event.key==='Escape'&&drawerOpen){setDrawer(false);menu.focus();}});
$('#logout').onclick=()=>{
  setSession(null);
  history.replaceState(null,'',location.pathname);
  showAuth();
  toast('Đã đăng xuất.');
};
window.addEventListener('hashchange',()=>{if(getSession())render();});
window.addEventListener('stockflow:expired',()=>{
  history.replaceState(null,'',location.pathname);
  showAuth();
  toast('Phiên đã hết hạn. Vui lòng đăng nhập lại.',true);
});
updateCollapse();
render();
