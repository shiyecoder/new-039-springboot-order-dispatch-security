// 全系统统一的时间 / 金额 / 状态格式化，任何页面不得自行拼字符串

/** 时间：默认 yyyy-MM-dd HH:mm；pattern 传 'full' 输出到秒 */
export function fmtTime(v, pattern = 'minute') {
  if (!v) return '—'
  const d = new Date(String(v).replace(/-/g, '/'))
  if (isNaN(d.getTime())) return String(v)
  const p = (n) => String(n).padStart(2, '0')
  const base = `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`
  return pattern === 'full' ? `${base}:${p(d.getSeconds())}` : base
}

/** 相对时间：3 分钟前 / 2 小时前 / 昨天 21:08 */
export function fmtAgo(v) {
  if (!v) return '—'
  const d = new Date(String(v).replace(/-/g, '/'))
  const diff = (Date.now() - d.getTime()) / 1000
  if (diff < 60) return '刚刚'
  if (diff < 3600) return `${Math.floor(diff / 60)} 分钟前`
  if (diff < 86400) return `${Math.floor(diff / 3600)} 小时前`
  if (diff < 172800) return '昨天 ' + fmtTime(v).slice(11)
  return fmtTime(v)
}

/** 金额：¥ 68.50 */
export function money(v) {
  if (v === null || v === undefined || v === '') return '¥ —'
  return '¥ ' + Number(v).toFixed(2)
}

/** 订单状态：0 待接单 1 已接单 2 行程中 3 已完成 4 已取消 */
export const ORDER_STATUS = [
  { value: 0, label: '待接单', type: 'warning' },
  { value: 1, label: '已接单', type: 'primary' },
  { value: 2, label: '行程中', type: 'primary' },
  { value: 3, label: '已完成', type: 'success' },
  { value: 4, label: '已取消', type: 'info' }
]

export function orderStatusLabel(s) {
  const o = ORDER_STATUS.find((x) => x.value === Number(s))
  return o ? o.label : '未知'
}

export const EVENT_TYPES = [
  { value: 1, label: '偏航' },
  { value: 2, label: '异常停留' },
  { value: 3, label: '纠纷' },
  { value: 4, label: '事故' }
]

export function eventTypeLabel(t) {
  const o = EVENT_TYPES.find((x) => x.value === Number(t))
  return o ? o.label : '其它'
}

export const AUDIT_STATUS = ['未审核', '审核通过', '审核驳回']
export const CAR_TYPES = ['小型轿车', '中型SUV', '商务MPV', '豪华轿车']

/** 手机号脱敏 */
export function maskPhone(p) {
  if (!p) return '—'
  const s = String(p)
  return s.length === 11 ? s.slice(0, 3) + '****' + s.slice(7) : s
}
