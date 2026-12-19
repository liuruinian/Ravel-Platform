<template>
  <div class="login-page">
    <section class="login-story">
      <div class="story-grid" />
      <div class="story-glow glow-top" /><div class="story-glow glow-bottom" />
      <div class="story-brand"><span class="story-mark">R</span><span><b>Ravel</b><small>CONTROL PLANE</small></span></div>
      <div class="story-main">
        <span class="story-kicker">ENTERPRISE OPERATING SYSTEM</span>
        <h1>把复杂的运营，<br /><em>变成清晰的秩序。</em></h1>
        <p>统一管理企业空间、身份、权限与产品能力，让每一个组织都能稳定地向前运行。</p>
        <div class="story-points"><span><i>01</i> 多租户治理</span><span><i>02</i> 细粒度权限</span><span><i>03</i> 可观测运营</span></div>
      </div>
      <div class="story-footer"><span>Ravel Platform</span><span>Enterprise SaaS control plane</span><span>v0.1</span></div>
    </section>

    <section class="login-panel">
      <div class="login-panel-inner">
        <div class="mobile-story-brand"><span class="story-mark">R</span><b>Ravel</b></div>
        <div class="login-intro"><span class="login-kicker">WELCOME BACK</span><h2>进入控制台</h2><p>使用你的工作空间账号继续管理企业运营。</p></div>
        <form class="login-form" @submit.prevent="submit">
          <div class="login-field"><label for="tenant">企业空间</label><div class="login-control"><Building2 :size="17" /><input id="tenant" v-model.trim="form.tenantId" autocomplete="organization" placeholder="输入企业标识" /></div></div>
          <div class="login-field"><label for="username">用户名</label><div class="login-control"><UserRound :size="17" /><input id="username" v-model.trim="form.username" autocomplete="username" placeholder="输入用户名" /></div></div>
          <div class="login-field"><label for="password">密码</label><div class="login-control"><LockKeyhole :size="17" /><input id="password" v-model="form.password" autocomplete="current-password" :type="showPassword ? 'text' : 'password'" placeholder="输入密码" /><button type="button" class="password-toggle" :aria-label="showPassword ? '隐藏密码' : '显示密码'" @click="showPassword = !showPassword"><EyeOff v-if="showPassword" :size="16" /><Eye v-else :size="16" /></button></div></div>
          <div class="login-options"><label class="remember-option"><input v-model="rememberMe" type="checkbox" /><span class="custom-checkbox">✓</span><span>保持登录</span></label><button type="button" class="forgot-link">忘记密码？</button></div>
          <div v-if="error" class="login-error"><AlertCircle :size="15" /><span>{{ error }}</span></div>
          <button class="login-submit" :disabled="loading" type="submit"><span>{{ loading ? '正在验证…' : '进入控制台' }}</span><ArrowRight :size="17" /></button>
        </form>
        <div v-if="isDev" class="demo-note"><Sparkles :size="14" /><div><b>演示环境</b><span>平台空间可使用 platform / admin / change-me-now</span></div></div>
        <p class="security-note"><ShieldCheck :size="14" /> 你的会话由安全策略与租户隔离保护</p>
      </div>
      <div class="login-copyright">© 2026 Ravel Platform · Built for operational clarity</div>
    </section>
  </div>
</template>

<script lang="ts" setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { AlertCircle, ArrowRight, Building2, Eye, EyeOff, LockKeyhole, ShieldCheck, Sparkles, UserRound } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'

const form = reactive({ tenantId: 'platform', username: 'admin', password: 'change-me-now' })
const loading = ref(false)
const error = ref('')
const showPassword = ref(false)
const rememberMe = ref(true)
const isDev = import.meta.env.DEV
const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

async function submit() {
  if (!form.tenantId || !form.username || !form.password) { error.value = '请完整填写登录信息'; return }
  loading.value = true
  error.value = ''
  try { await auth.login(form.username, form.password, form.tenantId); router.push(String(route.query.redirect || '/dashboard')) }
  catch (e: any) { error.value = e?.response?.data?.error?.message || '登录失败，请检查账号或网络连接' }
  finally { loading.value = false }
}
</script>

<style scoped>
.login-page { min-height: 100vh; display: grid; grid-template-columns: 1.08fr .92fr; background: #fff; }
.login-story { position: relative; overflow: hidden; min-height: 100vh; padding: 47px clamp(38px, 7vw, 105px) 30px; display: flex; flex-direction: column; justify-content: space-between; color: #eaf0ff; background: #0c1529; }
.story-grid { position: absolute; inset: 0; opacity: .14; background-image: linear-gradient(rgba(160,180,225,.24) 1px, transparent 1px), linear-gradient(90deg, rgba(160,180,225,.24) 1px, transparent 1px); background-size: 55px 55px; mask-image: linear-gradient(to bottom, #000, transparent 82%); }
.story-glow { position: absolute; border-radius: 50%; pointer-events: none; }.glow-top { width: 550px; height: 550px; top: 7%; right: -170px; background: radial-gradient(circle at 35% 35%, rgba(113,126,255,.82), rgba(65,196,185,.15) 56%, transparent 72%); }.glow-bottom { width: 330px; height: 330px; left: -150px; bottom: -90px; background: radial-gradient(circle, rgba(50,197,174,.34), transparent 67%); }
.story-brand, .story-main, .story-footer { position: relative; z-index: 1; }.story-brand { display: flex; align-items: center; gap: 11px; }.story-brand > span:last-child { display: flex; flex-direction: column; gap: 2px; }.story-brand b { color: #fff; font-size: 18px; letter-spacing: .04em; }.story-brand small { color: #7e8db2; font-size: 8px; font-weight: 800; letter-spacing: .16em; }.story-mark { width: 37px; height: 37px; display: grid; place-items: center; color: #fff; border-radius: 12px; background: linear-gradient(140deg, #8c7bff, #43cbb4); box-shadow: 0 11px 24px rgba(83,100,230,.32); font-size: 21px; font-weight: 800; letter-spacing: -.08em; }
.story-main { max-width: 570px; transform: translateY(-10px); }.story-kicker, .login-kicker { color: #8d9fcb; font-size: 9px; font-weight: 800; letter-spacing: .19em; }.story-main h1 { margin: 18px 0 20px; color: #fff; font-size: clamp(42px, 5vw, 71px); line-height: 1.08; letter-spacing: -.075em; }.story-main h1 em { color: #91a6ff; font-style: normal; }.story-main p { max-width: 390px; margin: 0; color: #a4b4d6; font-size: 14px; line-height: 1.9; }.story-points { margin-top: 31px; display: flex; flex-wrap: wrap; gap: 10px 22px; color: #8295bd; font-size: 10px; }.story-points span { display: flex; align-items: center; gap: 7px; }.story-points i { color: #9eacff; font-style: normal; font-weight: 800; letter-spacing: .08em; }.story-footer { display: flex; align-items: center; justify-content: space-between; color: #63759e; font-size: 9px; letter-spacing: .04em; }
.login-panel { min-height: 100vh; padding: 52px clamp(30px, 7vw, 110px) 28px; display: flex; flex-direction: column; justify-content: space-between; background: #fff; }.login-panel-inner { width: min(385px, 100%); margin: auto; }.mobile-story-brand { display: none; align-items: center; gap: 8px; margin-bottom: 37px; color: #1d2b48; }.mobile-story-brand .story-mark { width: 32px; height: 32px; font-size: 18px; }.login-intro { margin-bottom: 31px; }.login-intro h2 { margin: 14px 0 9px; color: #172640; font-size: 31px; letter-spacing: -.06em; }.login-intro p { margin: 0; color: #8994a7; font-size: 12px; line-height: 1.6; }.login-form { display: flex; flex-direction: column; gap: 19px; }.login-field { display: flex; flex-direction: column; gap: 8px; }.login-field label { color: #586680; font-size: 10px; font-weight: 750; }.login-control { height: 47px; padding: 0 13px; display: flex; align-items: center; gap: 10px; color: #a2acbb; border: 1px solid #e3e7ee; border-radius: 10px; background: #fbfcfe; transition: border .18s ease, box-shadow .18s ease, background .18s ease; }.login-control:focus-within { color: #705fe3; border-color: #a49bfa; background: #fff; box-shadow: 0 0 0 4px rgba(104,87,232,.10); }.login-control input { width: 100%; border: 0; outline: 0; color: #273653; background: transparent; font-size: 12px; }.password-toggle { padding: 4px; border: 0; color: #98a3b2; background: transparent; }.login-options { margin-top: -3px; display: flex; align-items: center; justify-content: space-between; color: #8c98aa; font-size: 10px; }.remember-option { display: flex; align-items: center; gap: 7px; cursor: pointer; }.remember-option input { position: absolute; opacity: 0; }.custom-checkbox { width: 16px; height: 16px; display: grid; place-items: center; color: transparent; border: 1px solid #d9deea; border-radius: 5px; background: #fff; font-size: 10px; font-weight: 800; }.remember-option input:checked + .custom-checkbox { color: #fff; border-color: #6e5fe1; background: #6e5fe1; }.forgot-link { padding: 0; border: 0; color: #695bd6; background: transparent; font-size: 10px; }.login-error { padding: 10px 11px; display: flex; align-items: center; gap: 8px; color: #c25e6b; border: 1px solid #f4dfe3; border-radius: 8px; background: #fff5f6; font-size: 10px; }.login-submit { height: 48px; padding: 0 18px; display: flex; align-items: center; justify-content: center; gap: 9px; border: 0; border-radius: 10px; color: #fff; background: linear-gradient(110deg, #7667ef, #5848d4); box-shadow: 0 12px 23px rgba(104,87,232,.24); font-size: 12px; font-weight: 750; transition: transform .18s ease, box-shadow .18s ease; }.login-submit:hover { transform: translateY(-1px); box-shadow: 0 15px 28px rgba(104,87,232,.30); }.login-submit:disabled { opacity: .65; cursor: wait; transform: none; }.demo-note { margin-top: 21px; padding: 11px 12px; display: flex; align-items: flex-start; gap: 9px; color: #7465d7; border: 1px solid #e8e4ff; border-radius: 9px; background: #faf9ff; }.demo-note > svg { margin-top: 1px; }.demo-note div { display: flex; flex-direction: column; gap: 4px; }.demo-note b { color: #5d4fc8; font-size: 10px; }.demo-note span { color: #8f87c7; font-size: 9px; }.security-note { margin: 21px 0 0; display: flex; align-items: center; justify-content: center; gap: 6px; color: #a1aab8; font-size: 9px; }.security-note svg { color: #49ae94; }.login-copyright { color: #aab2bd; font-size: 9px; text-align: center; }
@media (max-width: 980px) { .login-page { grid-template-columns: 1fr; }.login-story { display: none; }.login-panel { padding: 36px 8%; }.mobile-story-brand { display: flex; } }
@media (max-width: 520px) { .login-panel { padding: 28px 22px; }.login-intro h2 { font-size: 28px; } }
</style>
