<template>
  <div>
    <div class="panel">
      <h3><el-icon><Bell /></el-icon>平台公告</h3>
      <div v-if="!rows.length" class="empty muted">暂无公告</div>
      <div v-for="n in rows" :key="n.id" class="nt" @click="open(n)">
        <div class="nl">
          <b>{{ n.title }}</b>
          <span class="muted">{{ fmtAgo(n.publishAt || n.createTime) }}</span>
        </div>
        <el-icon><ArrowRight /></el-icon>
      </div>
      <div class="more" v-if="hasMore">
        <el-button text :loading="loading" @click="more">加载更多</el-button>
      </div>
    </div>

    <div class="panel">
      <h3><el-icon><Service /></el-icon>需要帮助</h3>
      <div class="kv"><span>客服热线</span><span class="tnum">400-812-8899</span></div>
      <div class="kv"><span>服务时间</span><span>18:00 — 次日 06:00</span></div>
      <div class="kv"><span>紧急求助</span><span class="warn">行程页内「一键求助」直连安全专员</span></div>
    </div>

    <el-dialog v-model="show" :title="cur.title" width="440px" align-center>
      <div class="muted time">{{ fmtTime(cur.publishAt || cur.createTime, 'full') }}</div>
      <div class="body">{{ cur.content }}</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Bell, ArrowRight, Service } from '@element-plus/icons-vue'
import { noticeApi } from '@/api'
import { fmtTime, fmtAgo } from '@/utils/format'

const rows = ref([])
const page = ref(1)
const total = ref(0)
const loading = ref(false)
const hasMore = ref(false)
const show = ref(false)
const cur = ref({})

async function fetchPage(reset) {
  loading.value = true
  try {
    const p = await noticeApi.list({ page: page.value, size: 10 })
    const rec = p.records || []
    rows.value = reset ? rec : rows.value.concat(rec)
    total.value = p.total || 0
    hasMore.value = rows.value.length < total.value
  } finally {
    loading.value = false
  }
}

function more() {
  page.value += 1
  fetchPage(false)
}

function open(n) {
  cur.value = n
  show.value = true
}

onMounted(() => fetchPage(true))
</script>

<style scoped>
.nt {
  display: flex; align-items: center; gap: 12px; padding: 13px 0; cursor: pointer;
  border-bottom: 1px dashed rgba(255, 255, 255, 0.08);
}
.nt:last-of-type { border-bottom: none; }
.nl { display: flex; flex-direction: column; gap: 4px; }
.nl b { font-size: 13.5px; font-weight: 500; }
.nl .muted { font-size: 11.5px; }
.nt .el-icon { margin-left: auto; color: rgba(255, 255, 255, 0.28); font-size: 14px; }
.empty { padding: 24px 0; text-align: center; font-size: 12.5px; }
.warn { color: #fbbf5c; }
.more { text-align: center; margin-top: 8px; }
.time { font-size: 12px; margin-bottom: 12px; }
.body { font-size: 13.5px; line-height: 1.9; white-space: pre-wrap; color: var(--c-text-2); }
</style>
