import { reactive, computed } from 'vue'
import { authApi } from '@/api'

export const userState = reactive({
  token: localStorage.getItem('token') || '',
  user: JSON.parse(localStorage.getItem('user') || 'null'),
  permissions: JSON.parse(localStorage.getItem('permissions') || '[]'),
  menus: JSON.parse(localStorage.getItem('menus') || '[]')
})

const ROLE_NAME = { admin: '系统管理员', dispatcher: '调度员', driver: '代驾司机', customer: '客户' }

export const roleName = computed(() => ROLE_NAME[userState.user?.roleCode] || '')
export const isAdmin = computed(() => userState.user?.roleCode === 'admin')
export const isDispatcher = computed(() => userState.user?.roleCode === 'dispatcher')

export function setSession(data) {
  userState.token = data.token
  userState.user = data.userInfo
  userState.permissions = data.permissions || []
  userState.menus = data.menus || []
  localStorage.setItem('token', data.token)
  localStorage.setItem('user', JSON.stringify(data.userInfo))
  localStorage.setItem('permissions', JSON.stringify(userState.permissions))
  localStorage.setItem('menus', JSON.stringify(userState.menus))
}

export function clearSession() {
  userState.token = ''
  userState.user = null
  userState.permissions = []
  userState.menus = []
  localStorage.removeItem('token')
  localStorage.removeItem('user')
  localStorage.removeItem('permissions')
  localStorage.removeItem('menus')
}

export async function refreshProfile() {
  const d = await authApi.profile()
  userState.user = d
  userState.permissions = d.permissions || []
  userState.menus = d.menus || []
  localStorage.setItem('user', JSON.stringify(d))
  localStorage.setItem('permissions', JSON.stringify(userState.permissions))
  localStorage.setItem('menus', JSON.stringify(userState.menus))
  return d
}

/** 各角色登录后的落地页 */
export function homePath() {
  const r = userState.user?.roleCode
  if (r === 'driver') return '/driver/work'
  if (r === 'customer') return '/portal/home'
  return '/dashboard'
}
