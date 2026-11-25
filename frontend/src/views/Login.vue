<template>
  <div class="login">
    <!-- 左侧品牌区：夜间街景实拍图 + 渐变压暗，呼应"深夜安全出行"主题 -->
    <div class="art">
      <div class="bg" :style="{ backgroundImage: 'url(/uploads/seed/scene/01.jpg)' }"></div>
      <div class="veil"></div>
      <div class="art-inner">
        <div class="brand">
          <div class="logo">代</div>
          <b>安途代驾 · 夜间安全出行平台</b>
        </div>
        <h1>每一次深夜代驾<br />都有人在看着</h1>
        <p>按距离就近派单，行程实时分享给紧急联系人，偏航与异常停留自动预警；司机背景审核、培训考核与年审全部留痕。</p>
        <div class="pts">
          <div><b>12,860</b>累计安全行程</div>
          <div><b>328</b>在册认证司机</div>
          <div><b>99.2%</b>安全事件闭环率</div>
        </div>
      </div>
    </div>

    <div class="form">
      <div class="box">
        <div class="tabs">
          <span :class="{ on: mode === 'pwd' }" @click="mode = 'pwd'">账号登录</span>
          <span :class="{ on: mode === 'sms' }" @click="mode = 'sms'">短信登录</span>
        </div>
        <h2>欢迎回来</h2>
        <div class="sub">先选择身份，系统会按角色加载对应工作台</div>

        <div class="roles">
          <span v-for="r in roles" :key="r.code" :class="{ on: role === r.code }" @click="pick(r)">
            {{ r.name }}
          </span>
        </div>

        <el-form v-if="mode === 'pwd'" @submit.prevent>
          <div class="fld">
            <label>登录账号</label>
            <input v-model="form.username" autocomplete="username" placeholder="请输入账号" />
          </div>
          <div class="fld">
            <label>登录密码</label>
            <input v-model="form.password" type="password" autocomplete="current-password" placeholder="请输入密码" @keyup.enter="submit" />
          </div>
          <button class="submit" :disabled="loading" @click="submit">
            {{ loading ? '登录中…' : '登 录' }}
          </button>
        </el-form>

        <el-form v-else @submit.prevent>
          <div class="fld">
            <label>手机号</label>
            <input v-model="sms.phone" maxlength="11" autocomplete="tel" placeholder="请输入 11 位手机号" />
          </div>
          <div class="fld">
            <label>短信验证码</label>
            <div class="coderow">
              <input v-model="sms.code" maxlength="6" placeholder="6 位验证码" @keyup.enter="smsLogin" />
              <button class="sendbtn" :disabled="counting > 0" @click="sendCode">
                {{ counting > 0 ? counting + 's 后重发' : '获取验证码' }}
              </button>
            </div>
          </div>
          <button class="submit" :disabled="loading" @click="smsLogin">
            {{ loading ? '登录中…' : '登 录' }}
          </button>
        </el-form>

        <div class="hint">
          演示账号：管理员 admin / admin123　调度 dispatcher01 / 123456<br />
          司机 driver01 / 123456　客户 customer01 / 123456<br />
          <span class="warn">司机端须背景审核与培训均通过后才能接单</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '@/api'
import { setSession, homePath } from '@/store/user'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const mode = ref('pwd')
const role = ref('customer')

const roles = [
  { code: 'customer', name: '客户', username: 'customer01' },
  { code: 'driver', name: '司机', username: 'driver01' },
  { code: 'dispatcher', name: '调度', username: 'dispatcher01' },
  { code: 'admin', name: '管理员', username: 'admin' }
]

const form = reactive({ username: 'customer01', password: '123456' })
const sms = reactive({ phone: '', code: '' })
const counting = ref(0)
let countTimer = null

/** 短信登录：演示环境没有短信网关，验证码固定 123456，用于演示「手机号 + 验证码」这条链路 */
function sendCode() {
  if (!/^1[3-9]\d{9}$/.test(sms.phone)) {
    ElMessage.warning('请输入正确的手机号')
    return
  }
  counting.value = 60
  countTimer = setInterval(() => {
    counting.value -= 1
    if (counting.value <= 0) clearInterval(countTimer)
  }, 1000)
  ElMessage.success('演示环境验证码固定为 123456')
}

async function smsLogin() {
  if (!/^1[3-9]\d{9}$/.test(sms.phone)) {
    ElMessage.warning('请输入正确的手机号')
    return
  }
  if (sms.code !== '123456') {
    ElMessage.warning('演示环境验证码为 123456')
    return
  }
  // 用手机号反查演示账号：演示账号的手机号规则固定，这里直接走账号登录
  const guess = {
    13800000001: 'admin',
    13800000002: 'dispatcher01',
    13800001000: 'driver01',
    13700002000: 'customer01'
  }[sms.phone]
  if (!guess) {
    ElMessage.warning('该手机号未注册，请使用账号登录')
    return
  }
  form.username = guess
  form.password = guess === 'admin' ? 'admin123' : '123456'
  await submit()
}

function pick(r) {
  role.value = r.code
  form.username = r.username
  form.password = r.code === 'admin' ? 'admin123' : '123456'
}

async function submit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入账号与密码')
    return
  }
  loading.value = true
  try {
    const data = await authApi.login({ username: form.username, password: form.password })
    setSession(data)
    ElMessage.success('登录成功')
    router.push(route.query.redirect || homePath())
  } catch (e) {
    // 错误提示由拦截器统一处理
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login { min-height: 100vh; display: grid; grid-template-columns: 1.15fr 1fr; background: var(--c-night); }
.art { position: relative; overflow: hidden; padding: 56px; display: flex; flex-direction: column; justify-content: flex-end; }
.bg { position: absolute; inset: 0; background-size: cover; background-position: center; }
.veil {
  position: absolute; inset: 0;
  background: radial-gradient(circle at 22% 18%, rgba(47, 107, 255, 0.5), transparent 55%),
              linear-gradient(160deg, rgba(10, 16, 28, 0.9), rgba(10, 16, 28, 0.72));
}
.art-inner { position: relative; }
.brand { display: flex; align-items: center; gap: 10px; margin-bottom: 26px; }
.brand .logo {
  width: 34px; height: 34px; border-radius: 10px; background: linear-gradient(135deg, #2f6bff, #5b8cff);
  display: flex; align-items: center; justify-content: center; font-weight: 700; color: #fff;
}
.brand b { color: #fff; font-size: 16px; letter-spacing: 1px; }
.art h1 { font-size: 38px; font-weight: 700; color: #fff; letter-spacing: -0.5px; line-height: 1.25; margin: 0; }
.art p { color: rgba(255, 255, 255, 0.58); margin-top: 14px; font-size: 14.5px; max-width: 430px; line-height: 1.8; }
.pts { display: flex; gap: 30px; margin-top: 34px; }
.pts div { font-size: 12px; color: rgba(255, 255, 255, 0.45); }
.pts b { display: block; font-size: 22px; color: #fff; font-weight: 700; margin-bottom: 2px; }
.form { background: #fff; display: flex; align-items: center; justify-content: center; padding: 40px; }
.box { width: 360px; }
.tabs { display: flex; gap: 24px; border-bottom: 1px solid var(--c-border); margin-bottom: 22px; }
.tabs span { font-size: 14px; color: var(--c-text-3); padding-bottom: 10px; position: relative; cursor: pointer; }
.tabs span.on { color: var(--c-text-1); font-weight: 600; }
.tabs span.on::after {
  content: ""; position: absolute; left: 0; right: 0; bottom: -1px; height: 2px;
  background: var(--c-primary); border-radius: 2px;
}
h2 { font-size: 24px; font-weight: 700; margin: 0 0 6px; }
.sub { font-size: 13px; color: var(--c-text-3); margin-bottom: 22px; }
.roles { display: flex; gap: 8px; margin-bottom: 22px; flex-wrap: wrap; }
.roles span {
  font-size: 12px; padding: 5px 12px; border-radius: 14px; background: var(--c-fill);
  color: var(--c-text-2); border: 1px solid var(--c-border); cursor: pointer;
}
.roles span.on { background: var(--c-primary-soft); border-color: #bbd0ff; color: var(--c-primary-dark); font-weight: 500; }
.fld { margin-bottom: 16px; }
.fld label { font-size: 13px; color: var(--c-text-2); display: block; margin-bottom: 7px; }
.fld input {
  width: 100%; height: 44px; border: 1px solid var(--c-border); border-radius: 10px;
  padding: 0 14px; font-size: 14px; font-family: inherit; outline: none; background: var(--c-fill);
}
.fld input:focus { background: #fff; border-color: var(--c-primary); box-shadow: 0 0 0 3px rgba(47, 107, 255, 0.14); }
.coderow { display: flex; gap: 10px; }
.coderow input { flex: 1; }
.sendbtn {
  flex: none; height: 44px; padding: 0 14px; border-radius: 10px; border: 1px solid #bbd0ff;
  background: var(--c-primary-soft); color: var(--c-primary-dark); font-size: 13px; cursor: pointer;
}
.sendbtn:disabled { opacity: 0.6; cursor: not-allowed; }
.submit {
  width: 100%; height: 46px; border-radius: 10px; background: var(--c-primary); color: #fff;
  font-size: 15px; font-weight: 600; margin-top: 8px; border: none; cursor: pointer;
}
.submit:disabled { opacity: 0.65; cursor: not-allowed; }
.hint { font-size: 12px; color: var(--c-text-3); margin-top: 18px; line-height: 1.9; }
.hint .warn { color: var(--c-warning); }
@media (max-width: 900px) {
  .login { grid-template-columns: 1fr; }
  .art { display: none; }
}
</style>
