<template>
  <div class="dk driver-shell">
    <div class="bar">
      <b>{{ route.meta.title }}</b>
      <div class="rt">
        <span class="pill" :class="online ? 'p-ok' : 'p-warn'">
          <i class="dotp"></i>{{ online ? '听单中' : '已暂停' }}
        </span>
        <router-link to="/driver/profile" class="link">个人</router-link>
      </div>
    </div>
    <div class="wrap">
      <router-view />
    </div>
    <div class="navbtm">
      <router-link to="/driver/work" :class="{ on: route.path.startsWith('/driver/work') }">
        <el-icon><Aim /></el-icon><span>听单</span>
      </router-link>
      <router-link to="/driver/orders" :class="{ on: route.path.startsWith('/driver/orders') }">
        <el-icon><Tickets /></el-icon><span>我的订单</span>
      </router-link>
      <router-link to="/driver/income" :class="{ on: route.path.startsWith('/driver/income') }">
        <el-icon><Money /></el-icon><span>收入</span>
      </router-link>
      <router-link to="/driver/qualify" :class="{ on: route.path.startsWith('/driver/qualify') }">
        <el-icon><CircleCheck /></el-icon><span>资质</span>
      </router-link>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { driverApi } from '@/api'

const route = useRoute()
const online = ref(false)

async function load() {
  try {
    const d = await driverApi.me()
    online.value = d.driver?.online === 1
  } catch (e) {
    online.value = false
  }
}

onMounted(load)
watch(() => route.path, load)
</script>

<style scoped>
.driver-shell { min-height: 100vh; padding-bottom: 64px; }
.bar {
  height: 60px; display: flex; align-items: center; gap: 10px; padding: 0 18px;
  background: rgba(255, 255, 255, 0.03); border-bottom: 1px solid var(--c-night-line);
  position: sticky; top: 0; backdrop-filter: blur(12px); z-index: 10;
}
.bar b { font-size: 15px; }
.bar .rt { margin-left: auto; display: flex; align-items: center; gap: 12px; }
.bar .link { font-size: 12.5px; color: rgba(255, 255, 255, 0.55); }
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
