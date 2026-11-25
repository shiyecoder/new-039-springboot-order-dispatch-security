import http from './request'

export const authApi = {
  login: (data) => http.post('/auth/login', data),
  logout: () => http.post('/auth/logout'),
  profile: () => http.get('/auth/profile'),
  updateProfile: (data) => http.put('/auth/profile', data),
  changePassword: (data) => http.put('/auth/password', data)
}

export const orderApi = {
  create: (data) => http.post('/order', data),
  page: (params) => http.get('/order/page', { params }),
  detail: (id) => http.get(`/order/${id}`),
  accept: (id) => http.post(`/order/${id}/accept`),
  start: (id, data) => http.post(`/order/${id}/start`, data),
  finish: (id, data) => http.post(`/order/${id}/finish`, data),
  cancel: (id, data) => http.post(`/order/${id}/cancel`, data),
  dispatch: (id, data) => http.post(`/order/${id}/dispatch`, data),
  driverActive: () => http.get('/order/driver/active'),
  pending: (limit = 8) => http.get('/order/pending', { params: { limit } })
}

export const driverApi = {
  page: (params) => http.get('/driver/page', { params }),
  options: () => http.get('/driver/options'),
  expiring: () => http.get('/driver/expiring'),
  me: () => http.get('/driver/me'),
  detail: (id) => http.get(`/driver/${id}`),
  audit: (id, data) => http.put(`/driver/${id}/audit`, data),
  setOnline: (id, data) => http.put(`/driver/${id}/online`, data),
  create: (data) => http.post('/driver', data),
  update: (id, data) => http.put(`/driver/${id}`, data)
}

export const safetyApi = {
  track: (data) => http.post('/track', data),
  tracks: (orderId) => http.get(`/track/${orderId}`),
  page: (params) => http.get('/safety-event/page', { params }),
  detail: (id) => http.get(`/safety-event/${id}`),
  create: (data) => http.post('/safety-event', data),
  handle: (id, data) => http.put(`/safety-event/${id}/handle`, data)
}

export const shareApi = {
  create: (data) => http.post('/share', data),
  view: (token) => http.get(`/public/share/${token}`)
}

export const trainingApi = {
  page: (params) => http.get('/training/page', { params }),
  summary: () => http.get('/training/summary'),
  create: (data) => http.post('/training', data)
}

export const reviewApi = {
  page: (params) => http.get('/review/page', { params }),
  summary: () => http.get('/review/summary'),
  create: (data) => http.post('/review', data),
  reply: (id, data) => http.put(`/review/${id}/reply`, data)
}

export const statApi = {
  dashboard: () => http.get('/stat/dashboard'),
  driverIncome: (days) => http.get('/stat/driver/income', { params: { days } })
}

export const noticeApi = {
  list: (params) => http.get('/notice/list', { params }),
  detail: (id) => http.get(`/notice/${id}`),
  create: (data) => http.post('/notice', data),
  update: (id, data) => http.put(`/notice/${id}`, data),
  remove: (id) => http.delete(`/notice/${id}`)
}

export const userApi = {
  page: (params) => http.get('/user/page', { params }),
  create: (data) => http.post('/user', data),
  update: (id, data) => http.put(`/user/${id}`, data),
  reset: (id) => http.put(`/user/${id}/reset-password`),
  remove: (id) => http.delete(`/user/${id}`)
}

export const roleApi = {
  list: () => http.get('/role/list'),
  create: (data) => http.post('/role', data),
  update: (id, data) => http.put(`/role/${id}`, data),
  menus: (id) => http.get(`/role/${id}/menus`),
  menuTree: () => http.get('/role/menu-tree'),
  assign: (id, data) => http.put(`/role/${id}/menus`, data)
}

export const menuApi = {
  list: () => http.get('/menu/list'),
  create: (data) => http.post('/menu', data),
  update: (id, data) => http.put(`/menu/${id}`, data),
  remove: (id) => http.delete(`/menu/${id}`)
}

export const logApi = {
  page: (params) => http.get('/log/page', { params })
}

export const dictApi = {
  get: (type) => http.get(`/dict/${type}`)
}
