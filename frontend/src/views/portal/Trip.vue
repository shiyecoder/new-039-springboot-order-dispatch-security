<template>
  <div v-if="o.id">
    <!-- 状态头 -->
    <div class="panel head">
      <div class="st-row">
        <div>
          <div class="muted">行程状态</div>
          <div class="st">{{ orderStatusLabel(o.status) }}</div>
        </div>
        <span class="pill" :class="pill">{{ o.orderNo }}</span>
      </div>
      <el-steps :active="step" finish-status="success" simple class="steps">
        <el-step title="下单" />
        <el-step title="司机接单" />
        <el-step title="行程中" />
        <el-step title="完成" />
      </el-steps>
    </div>

    <!-- 身份码 -->
    <div class="panel codebox" v-if="Number(o.status) === 0 || Number(o.status) === 1">
      <div class="muted">请向司机出示上车身份码</div>
      <div class="code tnum">{{ o.verifyCode }}</div>
      <div class="muted">司机核对无误后即可开始行程</div>
    </div>

    <!-- 司机 -->
    <div class="panel" v-if="o.driverName">
      <h3><el-icon><User /></el-icon>本次司机</h3>
      <div class="drv">
        <img :src="o.driverAvatar || '/uploads/seed/driver/01.jpg'" alt="" />
        <div class="di">
          <b>{{ o.driverName }}</b>
          <span class="muted">评分 {{ o.driverRating || '5.00' }} · 执业证 {{ o.driverLicense || '—' }}</span>
        </div>
        <span class="phone tnum">{{ maskPhone(o.driverPhone) }}</span>
      </div>
    </div>

    <!-- 路线 -->
    <div class="panel">
      <h3><el-icon><Guide /></el-icon>行程信息</h3>
      <div class="route">
        <div class="ln"><span class="pt s"></span>{{ o.startAddress }}</div>
        <div class="bar"></div>
        <div class="ln"><span class="pt e"></span>{{ o.endAddress }}</div>
      </div>
      <div class="kv"><span>车型</span><span>{{ o.carType }}</span></div>
      <div class="kv"><span>预估里程 / 时长</span><span class="tnum">{{ o.distance }} km · {{ o.duration }} 分钟</span></div>
      <div class="kv"><span>下单时间</span><span>{{ fmtTime(o.createTime, 'full') }}</span></div>
      <div class="kv" v-if="o.startTime"><span>上车时间</span><span>{{ fmtTime(o.startTime, 'full') }}</span></div>
      <div class="kv" v-if="o.finishTime"><span>结束时间</span><span>{{ fmtTime(o.finishTime, 'full') }}</span></div>
      <div class="kv total"><span>订单金额</span><b class="tnum">{{ money(o.amount) }}</b></div>
    </div>

    <!-- 安全 -->
    <div class="panel">
      <h3><el-icon><Lock /></el-icon>安全守护</h3>
      <div v-if="o.shareToken" class="share-on">
        <span class="pill p-ok"><i class="dotp"></i>已分享给 {{ o.contactName || '紧急联系人' }}</span>
        <span class="muted">链接有效期至 {{ fmtTime(o.shareExpire) }}</span>
        <span class="muted" v-if="o.lastLocation">最后位置 {{ o.lastLocation }}</span>
      </div>
      <div class="two">
        <button class="cta ghost" @click="openShare">
          <el-icon><Share /></el-icon>{{ o.shareToken ? '更新分享' : '分享给家人' }}
        </button>
        <button class="cta ghost danger" @click="sos">
          <el-icon><Bell /></el-icon>一键求助
        </button>
      </div>
      <p class="muted tip">分享后紧急联系人无需登录即可查看实时进度与位置，行程结束后链接自动失效。</p>
    </div>

    <!-- 操作 -->
    <div class="panel" v-if="Number(o.status) === 0 || Number(o.status) === 1">
      <button class="cta ghost" @click="cancel">取消本次行程</button>
    </div>

    <!-- 评价 -->
    <div class="panel" v-if="Number(o.status) === 3">
      <h3><el-icon><Star /></el-icon>评价本次服务</h3>
      <div v-if="o.reviewRating" class="reviewed">
        <el-rate :model-value="Number(o.reviewRating)" disabled />
        <p class="muted">{{ o.reviewContent || '感谢你的评价' }}</p>
      </div>
      <template v-else>
        <el-rate v-model="review.rating" :texts="['很差', '较差', '一般', '满意', '非常满意']" show-text />
        <el-input
          v-model="review.content"
          type="textarea"
          :rows="3"
          maxlength="120"
          show-word-limit
          placeholder="说说这次代驾体验，帮助其他乘客选择"
          class="rvinput"
        />
        <button class="cta" :disabled="submitting" @click="submitReview">提交评价</button>
      </template>
    </div>

    <!-- 分享弹窗 -->
    <el-dialog v-model="share.show" title="分享行程给紧急联系人" width="420px" align-center>
      <div class="sf">
        <label>
          <span class="muted">联系人称呼</span>
          <el-input v-model="share.contactName" placeholder="如：妈妈" />
        </label>
        <label>
          <span class="muted">手机号</span>
          <el-input v-model="share.contactPhone" maxlength="11" placeholder="11 位手机号" />
        </label>
      </div>
      <div v-if="share.link" class="linkbox">
        <div class="lk">{{ share.link }}</div>
        <el-button size="small" type="primary" plain @click="copy">复制链接</el-button>
      </div>
      <el-button type="primary" class="fullbtn" :loading="share.loading" @click="doShare">
        {{ share.link ? '重新生成' : '生成分享链接' }}
      </el-button>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { User, Guide, Lock, Share, Bell, Star } from '@element-plus/icons-vue'
import { orderApi, shareApi, safetyApi, reviewApi } from '@/api'
import { fmtTime, money, orderStatusLabel, maskPhone } from '@/utils/format'

const route = useRoute()
const o = ref({})
const submitting = ref(false)
const review = ref({ rating: 5, content: '' })
const share = ref({ show: false, contactName: '家人', contactPhone: '', link: '', loading: false })

const pill = computed(() => ({ 0: 'p-warn', 1: 'p-info', 2: 'p-info', 3: 'p-ok', 4: 'p-bad' }[Number(o.value.status)] || 'p-info'))
const step = computed(() => {
  const s = Number(o.value.status)
  return s === 0 ? 1 : s === 1 ? 2 : s === 2 ? 3 : s === 3 ? 4 : 1
})

async function load() {
  o.value = await orderApi.detail(route.params.id)
}

function openShare() {
  share.value.show = true
  share.value.contactName = o.value.contactName || '家人'
  share.value.contactPhone = o.value.contactPhone || ''
  share.value.link = o.value.shareToken ? `${location.origin}/share/${o.value.shareToken}` : ''
}

async function doShare() {
  share.value.loading = true
  try {
    const r = await shareApi.create({
      orderId: o.value.id,
      contactName: share.value.contactName,
      contactPhone: share.value.contactPhone
    })
    share.value.link = `${location.origin}${r.link}`
    ElMessage.success('分享链接已生成，可发给紧急联系人')
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    share.value.loading = false
  }
}

async function copy() {
  try {
    await navigator.clipboard.writeText(share.value.link)
    ElMessage.success('链接已复制')
  } catch (e) {
    ElMessage.warning('复制失败，请手动选择链接复制')
  }
}

async function sos() {
  try {
    const { value } = await ElMessageBox.prompt('请说明当前情况，安全专员会立即联系你', '一键求助', {
      inputType: 'textarea',
      inputPlaceholder: '如：司机行驶路线异常，我有些担心',
      inputValidator: (v) => (v && v.trim() ? true : '请填写求助说明')
    })
    await safetyApi.create({ orderId: o.value.id, type: 4, description: value })
    ElMessage.success('求助已发出，请保持电话畅通')
  } catch (e) {
    /* 用户放弃 */
  }
}

async function cancel() {
  try {
    const { value } = await ElMessageBox.prompt('请填写取消原因', '取消行程', {
      inputPlaceholder: '如：临时改变行程',
      inputValidator: (v) => (v && v.trim() ? true : '取消原因不能为空')
    })
    await orderApi.cancel(o.value.id, { reason: value })
    ElMessage.success('行程已取消')
    await load()
  } catch (e) {
    /* 用户放弃 */
  }
}

async function submitReview() {
  if (!review.value.rating) {
    ElMessage.warning('请先打分')
    return
  }
  submitting.value = true
  try {
    await reviewApi.create({ orderId: o.value.id, rating: review.value.rating, content: review.value.content })
    ElMessage.success('感谢你的评价')
    await load()
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.head .st-row { display: flex; align-items: flex-start; margin-bottom: 10px; }
.head .st { font-size: 20px; font-weight: 700; margin-top: 4px; }
.head .pill { margin-left: auto; }
.steps { background: transparent; }
.steps :deep(.el-step__title) { font-size: 11px; white-space: nowrap; }
.steps :deep(.el-step__title.is-process),
.steps :deep(.el-step__title.is-success) { color: #7cc4ff; }
.codebox { text-align: center; background: linear-gradient(150deg, rgba(47, 107, 255, 0.2), rgba(28, 39, 64, 0.9)); }
.codebox .muted { font-size: 12px; }
.code {
  font-size: 40px; font-weight: 700; letter-spacing: 12px; margin: 8px 0 6px;
  color: #fff; text-shadow: 0 0 22px rgba(47, 107, 255, 0.7);
}
.drv { display: flex; align-items: center; gap: 12px; }
.drv img { width: 48px; height: 48px; border-radius: 16px; object-fit: cover; }
.di { display: flex; flex-direction: column; gap: 3px; }
.di b { font-size: 14.5px; }
.di .muted { font-size: 11.5px; }
.phone { margin-left: auto; font-size: 13px; color: rgba(255, 255, 255, 0.6); }
.route { margin-bottom: 8px; }
.ln { font-size: 13.5px; line-height: 1.8; }
.pt { display: inline-block; width: 8px; height: 8px; border-radius: 50%; margin-right: 8px; vertical-align: 1px; }
.pt.s { background: #4ade9e; }
.pt.e { background: #f5a524; }
.bar { width: 1px; height: 16px; margin: 2px 0 2px 3.5px; border-left: 1px dashed rgba(255, 255, 255, 0.2); }
.total { border-top: 1px solid var(--c-night-line); margin-top: 6px; padding-top: 12px; }
.total b { font-size: 22px; color: #4ade9e; font-weight: 700; }
.share-on {
  display: flex; flex-wrap: wrap; align-items: center; gap: 8px;
  padding: 10px 12px; border-radius: 12px; background: rgba(23, 178, 106, 0.1); margin-bottom: 12px;
}
.share-on .muted { font-size: 11.5px; }
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.two .cta { margin-top: 0; }
.cta.danger { color: #ff8a8d; }
.tip { font-size: 11.5px; line-height: 1.7; margin: 10px 0 0; }
.cta { width: 100%; margin-top: 10px; }
.cta:disabled { opacity: 0.5; }
.rvinput { margin: 12px 0 4px; }
.reviewed { display: flex; flex-direction: column; gap: 6px; }
.reviewed .muted { font-size: 12.5px; margin: 0; }
.sf { display: flex; flex-direction: column; gap: 12px; }
.sf label { display: flex; flex-direction: column; gap: 6px; }
.sf .muted { font-size: 12px; }
.linkbox {
  margin-top: 14px; padding: 10px 12px; border-radius: 10px; background: var(--c-fill);
  display: flex; align-items: center; gap: 10px;
}
.lk { flex: 1; font-size: 12px; color: var(--c-primary); word-break: break-all; }
.fullbtn { width: 100%; margin-top: 16px; }
</style>
