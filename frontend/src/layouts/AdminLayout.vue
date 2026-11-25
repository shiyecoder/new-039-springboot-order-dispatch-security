<template>
  <div class="shell">
    <aside class="side">
      <div class="brand">
        <div class="logo">代</div>
        <div>
          <b>安途代驾</b>
          <span>DRIVE SAFE</span>
        </div>
      </div>
      <nav class="nav">
        <template v-for="g in navGroups" :key="g.name">
          <div class="grp">{{ g.name }}</div>
          <router-link v-for="m in g.items" :key="m.path" :to="m.path" :class="{ on: isActive(m.path) }">
            <el-icon><component :is="m.icon" /></el-icon>
            <span>{{ m.name }}</span>
            <span v-if="m.path === '/safety' && pendingEvents > 0" class="dot">{{ pendingEvents }}</span>
          </router-link>
        </template>
        <div class="grp">个人</div>
        <router-link to="/profile" :class="{ on: route.path === '/profile' }">
          <el-icon><Setting /></el-icon><span>个人中心</span>
        </router-link>
      </nav>
    </aside>

    <div class="main">
      <header class="top">
        <div>
          <div class="crumb">{{ groupName }} / {{ route.meta.title }}</div>
          <h1>{{ route.meta.title }}</h1>
        </div>
        <div class="right">
          <span v-if="isDispatcher" class="badge-live"><i></i>调度值班中</span>
          <el-dropdown @command="onCommand">
            <span class="who-wrap">
              <img v-if="user.avatar" class="avatar-img" :src="user.avatar" alt="" />
              <span v-else class="avatar">{{ (user.realName || 'U').slice(0, 1) }}</span>
              <span class="who">{{ user.realName }}<small>{{ roleName }}</small></span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>
      <div class="content">
        <router-view />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { userState, roleName, clearSession } from '@/store/user'
import { authApi, statApi } from '@/api'

const route = useRoute()
const router = useRouter()
const user = computed(() => userState.user || {})
const isDispatcher = computed(() => userState.user?.roleCode === 'dispatcher')
const groupName = computed(() => route.meta.group || '')
const pendingEvents = ref(0)

// 菜单由后端按角色下发（sys_role_menu），前端只负责渲染与图标映射
const ICONS = {
  '/dashboard': 'DataBoard', '/orders': 'Tickets', '/dispatch': 'Aim', '/safety': 'Warning',
  '/drivers': 'User', '/driver-audit': 'CircleCheck', '/trainings': 'Medal',
  '/reviews': 'ChatDotRound', '/notices': 'Bell', '/users': 'UserFilled',
  '/roles': 'Avatar', '/menus': 'Menu', '/logs': 'Document'
}

const navGroups = computed(() => {
  const menus = userState.menus || []
  if (!menus.length) {
    return [
      { name: '工作台', items: [{ name: '数据看板', path: '/dashboard', icon: 'DataBoard' }] },
      { name: '订单调度', items: [{ name: '订单管理', path: '/orders', icon: 'Tickets' }] }
    ]
  }
  return menus.map((g) => ({
    name: g.name,
    items: (g.children || []).map((m) => ({
      name: m.name,
      path: m.path || '/dashboard',
      icon: ICONS[m.path] || 'Menu'
    }))
  }))
})

const isActive = (p) => route.path === p

function onCommand(cmd) {
  if (cmd === 'profile') router.push('/profile')
  if (cmd === 'logout') {
    authApi.logout().catch(() => {})
    clearSession()
    router.push('/login')
  }
}

onMounted(async () => {
  try {
    const d = await statApi.dashboard()
    pendingEvents.value = Number(d.overview?.pendingEvents || 0)
  } catch (e) {
    pendingEvents.value = 0
  }
})
</script>

<style scoped>
.shell { display: flex; min-height: 100vh; }
.side {
  width: 224px; flex: 0 0 224px; background: var(--c-night); color: #fff;
  display: flex; flex-direction: column; position: sticky; top: 0; height: 100vh;
}
.brand { height: 56px; display: flex; align-items: center; gap: 10px; padding: 0 18px; border-bottom: 1px solid var(--c-night-line); }
.logo {
  width: 28px; height: 28px; border-radius: 8px; background: linear-gradient(135deg, #2f6bff, #5b8cff);
  display: flex; align-items: center; justify-content: center; font-weight: 700; font-size: 13px;
}
.brand b { font-size: 15px; letter-spacing: 0.5px; }
.brand span { font-size: 11px; color: rgba(255, 255, 255, 0.45); display: block; font-weight: 400; letter-spacing: 1px; }
.nav { padding: 14px 10px; flex: 1; overflow: auto; }
.nav .grp { font-size: 11px; letter-spacing: 1.2px; color: rgba(255, 255, 255, 0.34); padding: 14px 10px 6px; }
.nav a {
  display: flex; align-items: center; gap: 10px; height: 40px; padding: 0 10px;
  border-radius: 8px; font-size: 13.5px; color: rgba(255, 255, 255, 0.72); position: relative; margin-bottom: 2px;
}
.nav a:hover { background: rgba(255, 255, 255, 0.06); color: #fff; }
.nav a.on { background: rgba(47, 107, 255, 0.2); color: #fff; font-weight: 500; }
.nav a.on::before {
  content: ""; position: absolute; left: -10px; top: 10px; bottom: 10px;
  width: 3px; border-radius: 0 3px 3px 0; background: var(--c-primary);
}
.nav .dot { margin-left: auto; background: var(--c-danger); color: #fff; font-size: 10px; padding: 1px 5px; border-radius: 9px; }
.main { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.top {
  height: 56px; background: #fff; border-bottom: 1px solid var(--c-border);
  display: flex; align-items: center; padding: 0 20px; gap: 14px; position: sticky; top: 0; z-index: 20;
}
.top h1 { font-size: 16px; font-weight: 600; margin: 0; }
.crumb { font-size: 12px; color: var(--c-text-3); }
.top .right { margin-left: auto; display: flex; align-items: center; gap: 14px; }
.badge-live {
  display: inline-flex; align-items: center; gap: 6px; height: 26px; padding: 0 10px;
  border-radius: 13px; background: #e7f4ff; color: #1b76c4; font-size: 12px;
}
.badge-live i { width: 6px; height: 6px; border-radius: 50%; background: var(--c-info); display: block; }
.who-wrap { display: flex; align-items: center; gap: 8px; cursor: pointer; outline: none; }
.avatar, .avatar-img {
  width: 30px; height: 30px; border-radius: 50%; background: linear-gradient(135deg, #2f6bff, #7ba5ff);
  color: #fff; display: flex; align-items: center; justify-content: center; font-size: 12px; font-weight: 600;
  object-fit: cover;
}
.who { font-size: 13px; line-height: 1.2; color: var(--c-text-1); }
.who small { display: block; font-size: 11px; color: var(--c-text-3); }
.content { padding: 20px; flex: 1; }
</style>
