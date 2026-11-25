<template>
  <div class="grid g21">
    <div class="card">
      <div class="card-title">基本资料</div>
      <div class="form-grid">
        <div class="fld"><label>姓名</label><el-input v-model="form.realName" /></div>
        <div class="fld"><label>手机号</label><el-input v-model="form.phone" maxlength="11" /></div>
        <div class="fld"><label>登录账号</label><el-input :model-value="user.username" disabled /></div>
        <div class="fld"><label>角色</label><el-input :model-value="roleName" disabled /></div>
      </div>
      <el-button type="primary" style="margin-top: 16px" @click="saveProfile">保存资料</el-button>

      <div class="card-title" style="margin-top: 28px">修改密码</div>
      <div class="form-grid three">
        <div class="fld"><label>原密码</label><el-input v-model="pwd.oldPassword" type="password" show-password /></div>
        <div class="fld"><label>新密码</label><el-input v-model="pwd.newPassword" type="password" show-password /></div>
        <div class="fld"><label>确认新密码</label><el-input v-model="pwd.confirm" type="password" show-password /></div>
      </div>
      <el-button style="margin-top: 16px" @click="savePwd">修改密码</el-button>
    </div>

    <div class="card">
      <div class="card-title">头像</div>
      <div class="avatar-box">
        <img v-if="form.avatar" class="ava" :src="form.avatar" alt="" />
        <div v-else class="ava placeholder">{{ (form.realName || 'U').slice(0, 1) }}</div>
        <div class="muted">支持 JPG / PNG，建议 400×400 以上</div>
        <el-upload :show-file-list="false" :http-request="uploadAvatar" accept="image/*">
          <el-button style="margin-top: 14px">上传新头像</el-button>
        </el-upload>
      </div>
      <div class="meta">
        上次登录：{{ user.lastLoginAt ? fmtTime(user.lastLoginAt, 'full') : '—' }}<br />
        账号 ID：{{ user.id }}
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { authApi } from '@/api'
import { userState, roleName as roleNameRef, refreshProfile } from '@/store/user'
import { fmtTime } from '@/utils/format'

const user = computed(() => userState.user || {})
const roleName = computed(() => roleNameRef.value)
const form = reactive({ realName: '', phone: '', avatar: '' })
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })

function fill() {
  form.realName = user.value.realName || ''
  form.phone = user.value.phone || ''
  form.avatar = user.value.avatar || ''
}

async function saveProfile() {
  await authApi.updateProfile({ ...form })
  await refreshProfile()
  ElMessage.success('资料已更新')
}

async function savePwd() {
  if (!pwd.oldPassword || !pwd.newPassword) {
    ElMessage.warning('请填写原密码与新密码')
    return
  }
  if (pwd.newPassword !== pwd.confirm) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  await authApi.changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
  ElMessage.success('密码已修改')
  pwd.oldPassword = ''
  pwd.newPassword = ''
  pwd.confirm = ''
}

/** 头像上传：走后端 /api/file/upload，落盘 uploads/avatar/yyyy-MM/ */
async function uploadAvatar({ file }) {
  const fd = new FormData()
  fd.append('file', file)
  fd.append('bizType', 'avatar')
  const res = await fetch('/api/file/upload', {
    method: 'POST',
    headers: { Authorization: 'Bearer ' + localStorage.getItem('token') },
    body: fd
  }).then((r) => r.json())
  if (res.code !== 200) {
    ElMessage.error(res.message || '上传失败')
    return
  }
  form.avatar = res.data.url
  await authApi.updateProfile({ avatar: form.avatar })
  await refreshProfile()
  ElMessage.success('头像已更新')
}

onMounted(fill)
</script>

<style scoped>
.form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.form-grid.three { grid-template-columns: repeat(3, 1fr); }
.fld label { display: block; font-size: 12px; color: var(--c-text-3); margin-bottom: 6px; }
.avatar-box { text-align: center; padding: 10px 0; }
.ava { width: 96px; height: 96px; border-radius: 50%; object-fit: cover; margin: 0 auto; display: block; }
.ava.placeholder {
  background: linear-gradient(135deg, #2f6bff, #7ba5ff); color: #fff;
  display: flex; align-items: center; justify-content: center; font-size: 32px; font-weight: 600;
}
.muted { font-size: 12.5px; color: var(--c-text-3); margin-top: 12px; }
.meta { margin-top: 10px; padding-top: 14px; border-top: 1px solid var(--c-border); font-size: 12.5px; color: var(--c-text-3); line-height: 1.9; }
</style>
