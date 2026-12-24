
import { api, canManage } from './api.js';
import {
  $, escape, mount, number, money, dateTime, button, icon, pageHeader, table, pair, cell, row, typeBadge, stockBadge
} from './ui.js';

const dayMs = 86400000;
const shortDay = new Intl.DateTimeFormat('vi-VN',{day:'2-digit',month:'2-digit',timeZone:'UTC'});
const units = new Intl.NumberFormat('vi-VN',{maximumFractionDigits:0});

function metric(label,value,detail,glyph,tone='',currency=false) {
  return `<div class="panel metric"><div class="metric-body"><p class="metric-label">${label}</p>
    <div class="metric-value ${currency?'currency':''}">${value}</div><div class="metric-detail">${detail}</div></div>
    <span class="metric-icon ${tone}">${icon(glyph)}</span></div>`;
}
const panelHead = (title,subtitle,action='') =>
  `<div class="panel-head"><div><h2>${title}</h2>${subtitle?`<p>${subtitle}</p>`:''}</div>${action}</div>`;

function movementsByPeriod(data) {
  const start=Date.parse(data.from);
  const last=Date.parse(data.to);
  const totalDays=Math.round((last-start)/dayMs)+1;
  const slot=totalDays>140?14:totalDays>40?7:totalDays>22?2:1;
  const bins=Array.from({length:Math.ceil(totalDays/slot)},(_,index)=>{
    const from=start+index*slot*dayMs;
    const to=Math.min(last,from+(slot-1)*dayMs);
    return {label:shortDay.format(from),period:slot===1?shortDay.format(from):shortDay.format(from)+' – '+shortDay.format(to),
      received:0,dispatched:0};
  });
  for(const record of data.daily){
    const index=Math.floor((Date.parse(record.date)-start)/(dayMs*slot));
    if(!bins[index]) continue;
    bins[index].received+=record.receivedQuantity;
    bins[index].dispatched+=record.dispatchedQuantity;
  }
  return {bins,slot};
}

function drawCharts(ctx,data,periods,states){
  if(!window.Chart){
    $('#movement-wrap',ctx.view).textContent='Không tải được thư viện biểu đồ.';
    $('#doughnut-wrap',ctx.view).textContent='Xem số liệu trạng thái bên dưới.';
    return;
  }
  const guide={color:'#64748b',font:{family:'Segoe UI',size:11}};
  const chart=new window.Chart($('#movements-chart',ctx.view),{
    type:'bar',
    data:{labels:periods.bins.map(bin=>bin.label),datasets:[
      {label:'Nhập kho',data:periods.bins.map(bin=>bin.received),backgroundColor:'#2563eb',borderRadius:4,maxBarThickness:22},
      {label:'Xuất kho',data:periods.bins.map(bin=>bin.dispatched),backgroundColor:'#a5c7ff',borderRadius:4,maxBarThickness:22}
    ]},
    options:{responsive:true,maintainAspectRatio:false,animation:false,interaction:{mode:'index',intersect:false},
      layout:{padding:{right:8}},
      plugins:{legend:{position:'top',align:'end',labels:{color:'#475569',boxWidth:8,boxHeight:8,usePointStyle:true,padding:17}},
        tooltip:{callbacks:{title:items=>periods.bins[items[0].dataIndex].period,label:entry=>entry.dataset.label+': '+number(entry.raw)+' đơn vị'}}},
      scales:{x:{ticks:{...guide,maxRotation:0,maxTicksLimit:12},grid:{display:false},border:{display:false}},
        y:{beginAtZero:true,ticks:{...guide,precision:0,maxTicksLimit:5,callback:value=>units.format(value)},grid:{color:'#edf2f7'},border:{display:false}}}}
  });
  const doughnut=new window.Chart($('#stock-doughnut',ctx.view),{
    type:'doughnut',
    data:{labels:states.map(state=>state[0]),datasets:[{data:states.map(state=>state[1]),backgroundColor:states.map(state=>state[2]),
      borderWidth:0,spacing:3,hoverOffset:3}]},
    options:{responsive:true,maintainAspectRatio:false,cutout:'74%',animation:false,plugins:{legend:{display:false},
      tooltip:{callbacks:{label:entry=>entry.label+': '+number(entry.raw)+' SKU'}}}},
    plugins:[{id:'stockTotal',afterDraw(instance){
      const {ctx:canvas,chartArea}=instance;
      if(!chartArea)return;
      const x=(chartArea.left+chartArea.right)/2,y=(chartArea.top+chartArea.bottom)/2;
      canvas.save();
      canvas.textAlign='center';
      canvas.textBaseline='middle';
      canvas.fillStyle='#0f172a';
      canvas.font='700 29px Segoe UI';
      canvas.fillText(number(data.kpis.totalProducts),x,y-5);
      canvas.fillStyle='#64748b';
      canvas.font='12px Segoe UI';
      canvas.fillText('SKU',x,y+17);
      canvas.restore();
    }}]
  });
  ctx.onCleanup(()=>{chart.destroy();doughnut.destroy();});
}

export async function renderDashboard(ctx) {
  const data=await api('/dashboard',{query:{from:ctx.query.from,to:ctx.query.to,limit:6},signal:ctx.signal});
  if(!ctx.current()) return;
  const k=data.kpis;
  const split=data.stockStates;
  const periods=movementsByPeriod(data);
  const states=[['Còn hàng',split.inStock,'#2563eb'],['Sắp hết',split.lowStock,'#f59e0b'],['Hết hàng',split.outOfStock,'#e05260']];
  const maxQty=Math.max(1,...data.byWarehouse.map(w=>w.quantity));
  const alerts=[...data.outOfStock.map(p=>({...p,status:'OUT_OF_STOCK'})),
    ...data.lowStock.map(p=>({...p,status:'LOW_STOCK'}))].slice(0,6);
  const incoming = canManage();
  const recent=data.recentReceipts.slice(0,5).map(receipt=>row([
    cell(receipt.type==='IMPORT'&&!incoming?escape(receipt.code):
      `<a class="receipt-link" href="#stock-${receipt.type==='IMPORT'?'in':'out'}/${receipt.id}">${escape(receipt.code)}</a>`),
    cell(typeBadge(receipt.type)),cell(escape(receipt.warehouseName)),cell(dateTime(receipt.createdAt)),cell(money(receipt.totalAmount),'number')
  ]));
  const dateForm=`<form id="dashboard-dates" class="date-form">
    <label><span class="label">Từ ngày</span><input name="from" type="date" value="${escape(data.from)}" required></label>
    <label><span class="label">Đến ngày</span><input name="to" type="date" value="${escape(data.to)}" required></label>
    ${button('Áp dụng','calendar-days',{type:'submit'})}</form>`;
  const addButtons=incoming
    ? button('Phiếu xuất','arrow-up-right',{href:'#stock-out/new'})+button('Tạo phiếu nhập','plus',{href:'#stock-in/new',tone:'primary'})
    : button('Tạo phiếu xuất','plus',{href:'#stock-out/new',tone:'primary'});
  mount(ctx.view,pageHeader('Tổng quan kho','Theo dõi hàng tồn và hoạt động nhập xuất trong toàn hệ thống.',addButtons)
    + `<div class="dashboard">
      <section class="metrics" aria-label="Chỉ số toàn hệ thống">
        ${metric('Sản phẩm',number(k.totalProducts),number(k.totalCategories)+' danh mục','package')}
        ${metric('Số lượng tồn',number(k.totalQuantity),number(k.totalWarehouses)+' kho hàng','layers-3','teal')}
        ${metric('Giá trị tồn kho',money(k.inventoryValue),'Theo giá vốn hiện hành','wallet','violet',true)}
        ${metric('Phiếu đã ghi nhận',number(k.totalStockIn+k.totalStockOut),number(k.totalStockIn)+' nhập · '+number(k.totalStockOut)+' xuất','clipboard-list','amber')}
      </section>
      <div class="dashboard-row">
        <section class="panel">${panelHead('Xu hướng nhập xuất',periods.slot===1?'Số đơn vị theo ngày':'Số đơn vị theo chu kỳ '+periods.slot+' ngày',dateForm)}
          <div class="panel-body"><div class="chart-slot" id="movement-wrap">
            <canvas id="movements-chart" role="img" aria-label="Xu hướng số lượng nhập và xuất trong kỳ"></canvas></div></div>
        </section>
        <section class="panel">${panelHead('Phân bố tồn kho','Theo tổng tồn của từng SKU')}
          <div class="panel-body"><div class="donut-slot" id="doughnut-wrap">
            <canvas id="stock-doughnut" role="img" aria-label="Phân bố SKU theo trạng thái tồn"></canvas></div>
            <ul class="legend">${states.map(([label,value,color])=>`<li><span class="swatch" style="--swatch:${color}"></span>${label}<strong>${number(value)}</strong></li>`).join('')}</ul>
          </div>
        </section>
      </div>
      <div class="dashboard-row">
        <section class="panel">${panelHead('Phiếu gần đây','Phiếu nhập và xuất mới nhất',button('Lịch sử','arrow-up-right',{href:'#transactions',tone:'text'}))}
          ${table(['Phiếu','Loại','Kho','Thời gian',['Giá trị','number']],recent,{className:'report-table',emptyTitle:'Chưa có phiếu'})}
        </section>
        <section class="panel">${panelHead('Tồn theo kho','Đơn vị lưu trữ theo địa điểm',button('Xem tồn','arrow-up-right',{href:'#inventory',tone:'text'}))}
          <div class="panel-body">${data.byWarehouse.length?data.byWarehouse.map(w=>`<div class="balance"><div class="balance-row">
            <a href="#inventory?warehouseId=${w.warehouseId}">${escape(w.name)}</a><strong>${number(w.quantity)}</strong></div>
            <div class="track" role="presentation"><span style="width:${Math.min(100,100*w.quantity/maxQty)}%"></span></div></div>`).join(''):'<p class="muted">Chưa có kho.</p>'}</div>
        </section>
      </div>
      <section class="panel">${panelHead('Sản phẩm cần chú ý','Hết hàng và dưới ngưỡng tồn đã cấu hình',
        button('Xem tồn thấp','arrow-up-right',{href:'#inventory?stockStatus=LOW_STOCK',tone:'text'}))}
        <div class="panel-body">${alerts.length?`<ul class="alert-list">${alerts.map(p=>`<li>
          <a href="#inventory?productId=${p.productId}">${pair(p.name,p.sku+' · Tồn '+number(p.quantity)+' / Ngưỡng '+number(p.minStockLevel))}</a>
          ${stockBadge(p.status)}</li>`).join('')}</ul>`:'<p class="muted">Không có sản phẩm cần bổ sung.</p>'}</div>
      </section>
    </div>`);
  $('#dashboard-dates',ctx.view).onsubmit=event=>{
    event.preventDefault();
    const values=Object.fromEntries(new FormData(event.currentTarget));
    const days=(Date.parse(values.to)-Date.parse(values.from))/dayMs;
    if(days<0 || days>365){event.currentTarget.elements.to.setCustomValidity('Chọn khoảng thời gian từ 1 đến 366 ngày.');event.currentTarget.reportValidity();return;}
    ctx.go('dashboard',values);
  };
  $('#dashboard-dates',ctx.view).oninput=event=>event.currentTarget.elements.to.setCustomValidity('');
  drawCharts(ctx,data,periods,states);
}
