
const sessionKey = 'stockflow.session.v1';

export class ApiError extends Error {
  constructor(status, message, fields = {}) {
    super(message);
    this.status = status;
    this.fields = fields;
  }
}

export function getSession() {
  try {
    const session = JSON.parse(sessionStorage.getItem(sessionKey));
    return session?.accessToken && Array.isArray(session.roles) ? session : null;
  } catch {
    return null;
  }
}

export function setSession(session) {
  if (session) sessionStorage.setItem(sessionKey, JSON.stringify(session));
  else sessionStorage.removeItem(sessionKey);
}

export function params(values = {}) {
  const query = new URLSearchParams();
  for (const [key, value] of Object.entries(values)) {
    if (value !== '' && value !== undefined && value !== null) query.set(key, value);
  }
  return query;
}

export async function api(path, { method = 'GET', query, body, signal, auth = true } = {}) {
  const headers = { Accept: 'application/json' };
  const session = getSession();
  if (auth && session?.accessToken) headers.Authorization = `Bearer ${session.accessToken}`;
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const suffix = params(query).toString();
  let response;
  try {
    response = await fetch(`/api/v1${path}${suffix ? '?' + suffix : ''}`, {
      method, headers, signal, body: body === undefined ? undefined : JSON.stringify(body),
      cache: 'no-store'
    });
  } catch (error) {
    if (error.name === 'AbortError') throw error;
    throw new ApiError(0, 'Không kết nối được máy chủ. Hãy kiểm tra ứng dụng trên cổng 8081.');
  }
  let payload;
  try { payload = await response.json(); } catch { payload = null; }
  if (!response.ok) {
    if (auth && response.status === 401 && getSession()?.accessToken === session?.accessToken) {
      setSession(null);
      window.dispatchEvent(new Event('stockflow:expired'));
    }
    const defaults = {
      400: 'Dữ liệu gửi lên chưa hợp lệ.',
      401: auth ? 'Phiên đăng nhập đã hết hạn.' : 'Tên đăng nhập hoặc mật khẩu chưa đúng.',
      403: 'Tài khoản của bạn không có quyền thực hiện thao tác này.',
      404: 'Không tìm thấy dữ liệu yêu cầu.',
      409: 'Dữ liệu trùng hoặc đang được tham chiếu.',
      500: 'Máy chủ gặp lỗi. Vui lòng thử lại.'
    };
    const shortage = /^Insufficient stock for (.+) at (.+)$/.exec(payload?.message || '');
    const message = shortage ? 'Không đủ tồn cho '+shortage[1]+' tại kho '+shortage[2]+'.'
      : response.status === 409 && payload?.message?.includes('Deactivat')
        ? 'Bản ghi đã có lịch sử. Hãy dùng thao tác vô hiệu hóa.'
        : defaults[response.status] || 'Không thể hoàn thành yêu cầu.';
    const fields = response.status === 400 && payload?.data && typeof payload.data === 'object' ? payload.data : {};
    throw new ApiError(response.status, message, fields);
  }
  if (!payload || payload.status !== response.status) throw new ApiError(response.status, 'Phản hồi máy chủ chưa đúng định dạng.');
  return payload.data;
}

export async function optionsFrom(path, query, signal) {
  const first = await api(path, { query: { ...query, size: 100 }, signal });
  if (Array.isArray(first)) return first;
  const rows = [...first.content];
  for (let page = 1; page < first.totalPages; page++) {
    const result = await api(path, { query: { ...query, page, size: 100 }, signal });
    rows.push(...result.content);
  }
  return rows;
}

export const roles = {
  ADMIN: 'Quản trị viên',
  WAREHOUSE_STAFF: 'Nhân viên kho',
  SALES_STAFF: 'Nhân viên bán hàng',
  USER: 'Người xem'
};

export function hasRole(...allowed) {
  return getSession()?.roles.some(role => allowed.includes(role)) ?? false;
}
export const canManage = () => hasRole('ADMIN', 'WAREHOUSE_STAFF');
export const canOperate = () => hasRole('ADMIN', 'WAREHOUSE_STAFF', 'SALES_STAFF');
