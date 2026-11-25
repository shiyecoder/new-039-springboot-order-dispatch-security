<template>
  <div class="dk portal-shell">
    <div class="bar">
      <div class="lg">代</div>
      <b>安途代驾</b>
      <div class="rt">
        <router-link to="/portal/notices" class="link"><el-icon><Bell /></el-icon></router-link>
        <router-link to="/portal/profile" class="link"><el-icon><User /></el-icon></router-link>
      </div>
    </div>
    <div class="wrap">
      <router-view />
    </div>
    <div class="navbtm">
      <router-link to="/portal/home" :class="{ on: route.path === '/portal/home' }">
        <el-icon><Location /></el-icon><span>叫代驾</span>
      </router-link>
      <router-link to="/portal/orders" :class="{ on: route.path.startsWith('/portal/orders') || route.path.startsWith('/portal/trip') }">
        <el-icon><Tickets /></el-icon><span>我的行程</span>
      </router-link>
      <router-link to="/portal/notices" :class="{ on: route.path === '/portal/notices' }">
        <el-icon><Bell /></el-icon><span>消息</span>
      </router-link>
      <router-link to="/portal/profile" :class="{ on: route.path === '/portal/profile' }">
        <el-icon><User /></el-icon><span>我的</span>
      </router-link>
    </div>
  </div>
</template>

<script setup>
import { useRoute } from 'vue-router'
const route = useRoute()
</script>

<style scoped>
.portal-shell { min-height: 100vh; padding-bottom: 64px; }
.bar {
  height: 60px; display: flex; align-items: center; gap: 10px; padding: 0 18px;
  border-bottom: 1px solid var(--c-night-line); position: sticky; top: 0;
  background: rgba(19, 27, 46, 0.9); backdrop-filter: blur(12px); z-index: 10;
}
.lg {
  width: 26px; height: 26px; border-radius: 8px; background: linear-gradient(135deg, #2f6bff, #5b8cff);
  display: flex; align-items: center; justify-content: center; font-size: 12px; font-weight: 700;
}
.bar b { font-size: 15px; }
.bar .rt { margin-left: auto; display: flex; gap: 14px; }
.bar .link { color: rgba(255, 255, 255, 0.6); font-size: 17px; display: flex; }
.wrap { max-width: 560px; margin: 0 auto; padding: 14px 18px 90px; }
.navbtm {
  position: fixed; left: 0; right: 0; bottom: 0; height: 64px; background: rgba(19, 27, 46, 0.94);
  border-top: 1px solid var(--c-night-line); display: flex; max-width: 560px; margin: 0 auto;
  backdrop-filter: blur(14px); z-index: 30;
}
.navbtm a {
  flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center;
  gap: 3px; font-size: 11px; color: rgba(255, 255, 255, 0.45);
}
.navbtm a.on { color: var(--c-primary); }
.navbtm .el-icon { font-size: 20px; }
</style>
