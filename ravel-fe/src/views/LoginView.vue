<template>
  <div class="login-page">
    <div class="login-art">
      <div class="art-orb orb-one"></div>
      <div class="art-orb orb-two"></div>
      <div class="art-grid"></div>
      <div class="login-brand">
        <div class="brand-mark">R</div>
        <span>Ravel</span></div>
      <div class="art-content">
        <p class="eyebrow">ENTERPRISE CONTROL PLANE</p>
        <h1>让每一个组织<br/><em>运行得更清晰</em></h1>
        <p>统一管理企业、用户与权限，让复杂的 SaaS 运营回到一张清晰的地图。</p>
      </div>
      <div class="art-footer">
        <span>多租户架构</span><span>·</span><span>细粒度权限</span><span>·</span><span>可观测运营</span></div>
    </div>
    <div class="login-panel">
      <div class="login-form-wrap">
        <div class="mobile-mark">
          <div class="brand-mark">R</div>
          <strong>Ravel</strong></div>
        <p class="eyebrow">WELCOME BACK</p>
        <h2>登录控制台</h2>
        <p class="login-subtitle">输入账号信息，继续管理你的企业空间。</p>
        <form @submit.prevent="submit">
          <label class="login-label">企业空间</label>
          <div class="login-input">
            <Building2 :size="17"/>
            <input v-model="form.tenantId" autocomplete="organization" placeholder="请输入企业标识"/></div>
          <label class="login-label">用户名</label>
          <div class="login-input">
            <UserRound :size="17"/>
            <input v-model="form.username" autocomplete="username" placeholder="请输入用户名"/></div>
          <label class="login-label">密码</label>
          <div class="login-input">
            <LockKeyhole :size="17"/>
            <input v-model="form.password" autocomplete="current-password" placeholder="请输入密码" type="password"/>
          </div>
          <div class="login-options"><label>
            <NCheckbox :checked="true">保持登录</NCheckbox>
          </label><a href="#" @click.prevent>忘记密码？</a></div>
          <p v-if="error" class="login-error">{{ error }}</p>
          <NButton :loading="loading" attr-type="submit" block class="login-submit" type="primary">
            {{ loading ? '正在验证…' : '进入控制台' }}
            <ArrowRight :size="17"/>
          </NButton>
        </form>
        <p class="login-hint">平台控制台可使用 <strong>platform / admin / change-me-now</strong><br/>企业管理员可使用 <strong>demo / admin / change-me-now</strong></p>
      </div>
      <div class="login-copyright">© 2026 Ravel Platform · Secure by design</div>
    </div>
  </div>
</template>

<script lang="ts" setup>
import {reactive, ref} from 'vue'
import {useRoute, useRouter} from 'vue-router'
import {ArrowRight, Building2, LockKeyhole, UserRound} from 'lucide-vue-next'
import {NButton, NCheckbox} from 'naive-ui'
import {useAuthStore} from '@/stores/auth'

const form = reactive({tenantId: 'platform', username: 'admin', password: 'change-me-now'})
const loading = ref(false)
const error = ref('')
const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

async function submit() {
  if (!form.tenantId || !form.username || !form.password) {
    error.value = '请完整填写登录信息';
    return
  }
  loading.value = true;
  error.value = ''
  try {
    await auth.login(form.username, form.password, form.tenantId);
    router.push(String(route.query.redirect || '/dashboard'))
  } catch (e: any) {
    error.value = e?.response?.data?.error?.message || '登录失败，请检查账号或网络连接'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  background: #fff;
}

.login-art {
  position: relative;
  overflow: hidden;
  width: 54%;
  padding: 46px 8%;
  color: #e7edff;
  background: #0c1528;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.art-grid {
  position: absolute;
  inset: 0;
  opacity: .18;
  background-image: linear-gradient(rgba(142, 160, 205, .18) 1px, transparent 1px), linear-gradient(90deg, rgba(142, 160, 205, .18) 1px, transparent 1px);
  background-size: 54px 54px;
  mask-image: linear-gradient(to bottom, black, transparent 80%);
}

.art-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(1px);
  opacity: .78;
}

.orb-one {
  width: 440px;
  height: 440px;
  top: 18%;
  right: -120px;
  background: radial-gradient(circle at 35% 35%, rgba(107, 124, 255, .85), rgba(57, 190, 191, .14) 58%, transparent 72%);
}

.orb-two {
  width: 290px;
  height: 290px;
  left: -120px;
  bottom: 6%;
  background: radial-gradient(circle, rgba(52, 198, 175, .38), transparent 68%);
}

.login-brand, .art-content, .art-footer {
  position: relative;
  z-index: 1;
}

.login-brand {
  display: flex;
  align-items: center;
  gap: 11px;
  color: #fff;
  font-size: 18px;
  font-weight: 800;
  letter-spacing: .04em;
}

.art-content {
  max-width: 530px;
  margin-top: -50px;
}

.eyebrow {
  margin: 0 0 14px;
  color: #7889b5;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: .17em;
}

.art-content h1 {
  margin: 0;
  color: #fff;
  font-size: clamp(42px, 4.4vw, 68px);
  line-height: 1.14;
  letter-spacing: -.065em;
}

.art-content h1 em {
  color: #86a3ff;
  font-style: normal;
}

.art-content > p:last-child {
  max-width: 350px;
  margin: 25px 0 0;
  color: #93a4c8;
  font-size: 14px;
  line-height: 1.8;
}

.art-footer {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #617297;
  font-size: 11px;
}

.login-panel {
  width: 46%;
  padding: 50px 8%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.login-form-wrap {
  width: min(380px, 100%);
  margin: auto;
}

.login-form-wrap h2 {
  margin: 0;
  color: #16243f;
  font-size: 30px;
  letter-spacing: -.05em;
}

.login-subtitle {
  margin: 10px 0 30px;
  color: #8793a7;
  font-size: 13px;
}

.login-label {
  display: block;
  margin: 18px 0 8px;
  color: #566680;
  font-size: 11px;
  font-weight: 700;
}

.login-input {
  height: 46px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 13px;
  color: #9ca8b8;
  border: 1px solid #e2e7ef;
  border-radius: 9px;
  background: #fbfcfe;
  transition: .18s ease;
}

.login-input:focus-within {
  color: #6475ee;
  border-color: #8f9dff;
  box-shadow: 0 0 0 4px rgba(104, 120, 255, .1);
}

.login-input input {
  width: 100%;
  border: 0;
  outline: 0;
  color: #263653;
  background: transparent;
  font-size: 13px;
}

.login-options {
  margin: 16px 0 23px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: #8995a7;
  font-size: 11px;
}

.login-options label {
  display: flex;
  align-items: center;
  gap: 5px;
}

.login-options input {
  accent-color: #6878ef;
}

.login-options a {
  color: #6978ed;
  text-decoration: none;
}

.login-submit {
  width: 100%;
  height: 46px;
  border: 0;
  border-radius: 9px;
  color: #fff;
  background: linear-gradient(110deg, #6c7cff, #5666dd);
  box-shadow: 0 11px 20px rgba(94, 109, 228, .23);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  font-size: 13px;
  font-weight: 700;
}

.login-submit:disabled {
  opacity: .65;
  cursor: wait;
}

.login-error {
  margin: 0 0 13px;
  padding: 10px 12px;
  color: #c05867;
  border-radius: 7px;
  background: #fff0f2;
  font-size: 11px;
}

.login-hint {
  margin: 20px 0 0;
  color: #9aa5b5;
  font-size: 10px;
  text-align: center;
}

.login-hint strong {
  color: #6675ee;
  font-weight: 600;
}

.login-copyright {
  color: #abb4c1;
  font-size: 10px;
  text-align: center;
}

.mobile-mark {
  display: none;
  align-items: center;
  gap: 8px;
  margin-bottom: 28px;
  color: #1b2a46;
}

@media (max-width: 900px) {
  .login-art {
    display: none;
  }

  .login-panel {
    width: 100%;
    padding: 34px 8%;
  }

  .mobile-mark {
    display: flex;
  }
}
</style>
