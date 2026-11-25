import { createRouter, createWebHistory } from 'vue-router'
import { userState, homePath } from '@/store/user'

const routes = [
  { path: '/login', component: () => import('@/views/Login.vue'), meta: { public: true } },
  // 紧急联系人免登录查看分享
  { path: '/share/:token', component: () => import('@/views/portal/ShareView.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('@/layouts/AdminLayout.vue'),
    redirect: () => homePath(),
    children: [
      { path: 'dashboard', component: () => import('@/views/admin/Dashboard.vue'), meta: { title: '数据看板', group: '工作台', roles: ['admin', 'dispatcher'] } },
      { path: 'orders', component: () => import('@/views/admin/Orders.vue'), meta: { title: '订单管理', group: '订单调度', roles: ['admin', 'dispatcher'] } },
      { path: 'dispatch', component: () => import('@/views/admin/Dispatch.vue'), meta: { title: '调度派单', group: '订单调度', roles: ['admin', 'dispatcher'] } },
      { path: 'safety', component: () => import('@/views/admin/Safety.vue'), meta: { title: '安全事件', group: '订单调度', roles: ['admin', 'dispatcher'] } },
      { path: 'drivers', component: () => import('@/views/admin/Drivers.vue'), meta: { title: '司机档案', group: '司机与合规', roles: ['admin', 'dispatcher'] } },
      { path: 'driver-audit', component: () => import('@/views/admin/DriverAudit.vue'), meta: { title: '司机审核', group: '司机与合规', roles: ['admin'] } },
      { path: 'trainings', component: () => import('@/views/admin/Trainings.vue'), meta: { title: '培训考核', group: '司机与合规', roles: ['admin'] } },
      { path: 'reviews', component: () => import('@/views/admin/Reviews.vue'), meta: { title: '评价管理', group: '运营', roles: ['admin'] } },
      { path: 'notices', component: () => import('@/views/admin/Notices.vue'), meta: { title: '公告管理', group: '运营', roles: ['admin'] } },
      { path: 'users', component: () => import('@/views/system/Users.vue'), meta: { title: '用户管理', group: '系统', roles: ['admin'] } },
      { path: 'roles', component: () => import('@/views/system/Roles.vue'), meta: { title: '角色管理', group: '系统', roles: ['admin'] } },
      { path: 'menus', component: () => import('@/views/system/Menus.vue'), meta: { title: '菜单管理', group: '系统', roles: ['admin'] } },
      { path: 'logs', component: () => import('@/views/system/Logs.vue'), meta: { title: '操作日志', group: '系统', roles: ['admin'] } },
      { path: 'profile', component: () => import('@/views/Profile.vue'), meta: { title: '个人中心', group: '个人', roles: ['admin', 'dispatcher'] } }
    ]
  },
  {
    path: '/driver',
    component: () => import('@/layouts/DriverLayout.vue'),
    redirect: '/driver/work',
    children: [
      { path: 'work', component: () => import('@/views/driver/Work.vue'), meta: { title: '听单工作台', roles: ['driver'] } },
      { path: 'orders', component: () => import('@/views/driver/Orders.vue'), meta: { title: '我的订单', roles: ['driver'] } },
      { path: 'trip/:id', component: () => import('@/views/driver/Trip.vue'), meta: { title: '行程执行', roles: ['driver'] } },
      { path: 'income', component: () => import('@/views/driver/Income.vue'), meta: { title: '收入统计', roles: ['driver'] } },
      { path: 'qualify', component: () => import('@/views/driver/Qualify.vue'), meta: { title: '我的资质', roles: ['driver'] } },
      { path: 'profile', component: () => import('@/views/Profile.vue'), meta: { title: '个人中心', roles: ['driver'] } }
    ]
  },
  {
    path: '/portal',
    component: () => import('@/layouts/PortalLayout.vue'),
    redirect: '/portal/home',
    children: [
      { path: 'home', component: () => import('@/views/portal/Home.vue'), meta: { title: '叫代驾', roles: ['customer'] } },
      { path: 'orders', component: () => import('@/views/portal/Orders.vue'), meta: { title: '我的行程', roles: ['customer'] } },
      { path: 'trip/:id', component: () => import('@/views/portal/Trip.vue'), meta: { title: '行程详情', roles: ['customer'] } },
      { path: 'notices', component: () => import('@/views/portal/Notices.vue'), meta: { title: '消息', roles: ['customer'] } },
      { path: 'profile', component: () => import('@/views/Profile.vue'), meta: { title: '个人中心', roles: ['customer'] } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: () => homePath() }
]

const router = createRouter({ history: createWebHistory(), routes, scrollBehavior: () => ({ top: 0 }) })

router.beforeEach((to) => {
  const token = localStorage.getItem('token')
  if (to.meta.public) return true
  if (!token) return { path: '/login', query: { redirect: to.fullPath } }
  const role = userState.user?.roleCode
  if (to.meta.roles && role && !to.meta.roles.includes(role)) return { path: homePath() }
  return true
})

export default router
