<template>
  <section class="dashboard-page">
    <div class="page-heading dashboard-heading">
      <div>
        <p class="eyebrow page-eyebrow">CONTROL CENTER</p>
        <h1>早上好，{{ auth.username }}</h1>
        <p>这里是 {{ auth.tenantId }} 工作空间的运营概览，所有关键变化都在一个视图内。</p>
      </div>
      <div class="dashboard-heading-actions">
        <span class="live-state"><i />系统运行正常</span>
        <button class="btn" @click="loadDashboard"><RefreshCw :size="14" :class="{ spin: loading }" />刷新数据</button>
      </div>
    </div>

    <div class="dashboard-hero card">
      <div class="hero-content">
        <div class="hero-kicker"><Sparkles :size="13" /> RAVEL CONTROL PLANE</div>
        <h2>让每一个组织，<br /><em>运行得更清晰。</em></h2>
        <p>从身份、权限到企业运营，用一套清晰的控制面管理 SaaS 复杂度。</p>
        <div class="hero-actions">
          <RouterLink class="btn btn-primary" to="/users">管理成员 <ArrowUpRight :size="14" /></RouterLink>
          <RouterLink class="btn hero-secondary" to="/assignments">配置授权 <ShieldCheck :size="14" /></RouterLink>
        </div>
      </div>
      <div class="hero-visual" aria-hidden="true">
        <div class="hero-glow glow-one" /><div class="hero-glow glow-two" />
        <div class="hero-orbit orbit-one" /><div class="hero-orbit orbit-two" />
        <div class="hero-core"><span>R</span><small>CONTROL</small></div>
        <div class="hero-float float-users"><UsersRound :size="14" /><span><b>2,846</b><small>活跃成员</small></span></div>
        <div class="hero-float float-health"><ShieldCheck :size="14" /><span><b>99.98%</b><small>平台健康度</small></span></div>
      </div>
    </div>

    <div class="metric-grid">
      <div v-for="metric in metrics" :key="metric.label" class="metric-card card">
        <div class="metric-card-top"><span class="metric-icon" :class="metric.tone"><component :is="metric.icon" :size="17" /></span><span class="metric-live"><TrendingUp :size="11" />实时</span></div>
        <strong>{{ metric.value }}</strong><span>{{ metric.label }}</span><small>{{ metric.foot }}</small>
      </div>
    </div>

    <div class="dashboard-grid">
      <div class="card activity-card">
        <div class="section-card-head"><div><p class="eyebrow">WORKSPACE ACTIVITY</p><h2>近期活动</h2><span>企业空间的最新变化</span></div><button class="link-button">查看全部 <ArrowUpRight :size="13" /></button></div>
        <div class="activity-list">
          <div v-for="event in events" :key="event.title" class="activity-item"><span class="activity-icon" :class="event.tone"><component :is="event.icon" :size="15" /></span><div><b>{{ event.title }}</b><small>{{ event.meta }}</small></div><time>{{ event.time }}</time></div>
        </div>
      </div>
      <div class="card health-card">
        <div class="section-card-head"><div><p class="eyebrow">PLATFORM HEALTH</p><h2>平台健康度</h2><span>过去 24 小时</span></div><span class="health-state"><i />稳定</span></div>
        <div class="health-score"><strong>99.98</strong><span>%</span></div>
        <div class="health-track"><span /></div>
        <div class="health-details"><span><small>API 响应</small><b>128ms</b></span><span><small>错误率</small><b>0.02%</b></span><span><small>可用性</small><b>99.99%</b></span></div>
      </div>
      <div class="card quick-card">
        <div class="section-card-head"><div><p class="eyebrow">QUICK ACTIONS</p><h2>常用操作</h2><span>减少重复路径</span></div><Sparkles :size="17" class="quick-spark" /></div>
        <div class="quick-actions"><RouterLink to="/tenants"><Building2 :size="15" /><span>新建企业空间</span><ArrowUpRight :size="13" /></RouterLink><RouterLink to="/files"><Files :size="15" /><span>上传企业文件</span><ArrowUpRight :size="13" /></RouterLink><RouterLink to="/code-generation"><Code2 :size="15" /><span>创建生成项目</span><ArrowUpRight :size="13" /></RouterLink></div>
      </div>
    </div>
  </section>
</template>

<script lang="ts" setup>
import { computed, onMounted, ref } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { systemApi } from '@/api/system'
import { Activity, ArrowUpRight, Building2, Code2, Files, RefreshCw, ShieldCheck, Sparkles, TrendingUp, UserPlus, UsersRound } from 'lucide-vue-next'

const auth = useAuthStore()
const loading = ref(false)
const stats = ref({ tenants: 0, users: 0, organizations: 0, permissions: 0 })
const metrics = computed(() => [
  { label: '活跃企业', value: stats.value.tenants.toLocaleString('zh-CN'), foot: '来自企业空间目录', icon: Building2, tone: 'violet' },
  { label: '平台成员', value: stats.value.users.toLocaleString('zh-CN'), foot: '当前空间的成员总数', icon: UsersRound, tone: 'mint' },
  { label: '组织单元', value: stats.value.organizations.toLocaleString('zh-CN'), foot: '组织架构节点', icon: Activity, tone: 'orange' },
  { label: '权限策略', value: stats.value.permissions.toLocaleString('zh-CN'), foot: '菜单、接口与数据策略', icon: ShieldCheck, tone: 'blue' },
])
const events = [
  { title: '新成员加入了 Acme 企业', meta: '由管理员 Chen Wang 邀请', time: '12 分钟前', icon: UserPlus, tone: 'mint' },
  { title: 'Growth 产品包已启用', meta: '企业空间 · Nova Labs', time: '43 分钟前', icon: ShieldCheck, tone: 'violet' },
  { title: '角色权限策略已更新', meta: '角色 · 内容运营', time: '2 小时前', icon: ShieldCheck, tone: 'orange' },
  { title: '新企业空间已创建', meta: '企业 · 杭州云迹科技', time: '昨天 18:24', icon: Building2, tone: 'blue' },
]

async function loadDashboard() {
  loading.value = true
  try {
    const [tenants, users, organizations, permissions] = await Promise.all([systemApi.listTenants(), systemApi.listUsers(), systemApi.listOrganizations(), systemApi.listPermissions()])
    stats.value = { tenants: tenants.length, users: users.length, organizations: organizations.length, permissions: permissions.length }
  } catch {
    // The dashboard keeps the last known visual state when an optional query is unavailable.
  } finally { loading.value = false }
}

onMounted(loadDashboard)
</script>

<style scoped>
.dashboard-heading { align-items: flex-end; }
.dashboard-heading-actions { display: flex; align-items: center; gap: 13px; }
.live-state { display: inline-flex; align-items: center; gap: 7px; color: #329b7d; font-size: 10px; font-weight: 700; }
.live-state i, .health-state i { width: 6px; height: 6px; border-radius: 50%; background: #39c09b; box-shadow: 0 0 0 4px #e8f9f4; }
.dashboard-hero { position: relative; min-height: 292px; overflow: hidden; display: flex; justify-content: space-between; border: 0; background: linear-gradient(116deg, #182546 0%, #26376b 58%, #2b5270 100%); box-shadow: 0 20px 40px rgba(32, 51, 101, .18); }
.dashboard-hero::after { content: ''; position: absolute; inset: 0; opacity: .10; background-image: linear-gradient(rgba(255,255,255,.25) 1px, transparent 1px), linear-gradient(90deg, rgba(255,255,255,.25) 1px, transparent 1px); background-size: 36px 36px; mask-image: linear-gradient(90deg, #000, transparent 78%); }
.hero-content { position: relative; z-index: 2; max-width: 530px; padding: 36px 40px; }
.hero-kicker { display: flex; align-items: center; gap: 7px; color: #9faeff; font-size: 9px; font-weight: 800; letter-spacing: .16em; }
.hero-content h2 { margin: 17px 0 10px; color: #fff; font-size: 31px; line-height: 1.16; letter-spacing: -.06em; }
.hero-content h2 em { color: #a6b4ff; font-style: normal; }
.hero-content p { max-width: 360px; margin: 0; color: #afbddb; font-size: 12px; line-height: 1.7; }
.hero-actions { margin-top: 24px; display: flex; gap: 9px; }
.hero-secondary { color: #d8e1ff; border-color: rgba(255,255,255,.19); background: rgba(255,255,255,.08); }
.hero-secondary:hover { color: #fff; border-color: rgba(255,255,255,.32); background: rgba(255,255,255,.13); }
.hero-visual { position: relative; z-index: 1; width: 44%; min-width: 350px; }
.hero-glow { position: absolute; border-radius: 50%; filter: blur(2px); }
.glow-one { width: 420px; height: 420px; top: -80px; right: -80px; background: radial-gradient(circle at 40% 35%, rgba(126,139,255,.72), rgba(72,194,187,.14) 57%, transparent 72%); }
.glow-two { width: 230px; height: 230px; right: 210px; bottom: -140px; background: radial-gradient(circle, rgba(81,205,183,.28), transparent 68%); }
.hero-orbit { position: absolute; border: 1px solid rgba(180,205,255,.23); border-radius: 50%; }
.orbit-one { width: 310px; height: 310px; right: 18px; top: -10px; transform: rotate(-28deg); }
.orbit-two { width: 220px; height: 220px; right: 64px; top: 34px; border-color: rgba(86,225,197,.26); }
.hero-core { position: absolute; top: 91px; right: 163px; width: 82px; height: 82px; display: flex; flex-direction: column; align-items: center; justify-content: center; color: #fff; border: 1px solid rgba(255,255,255,.22); border-radius: 25px; background: linear-gradient(145deg, #7e8cff, #4ec6b7); box-shadow: 0 16px 35px rgba(36,200,198,.28); }
.hero-core span { font-size: 31px; font-weight: 800; letter-spacing: -.1em; }
.hero-core small { margin-top: -2px; opacity: .75; font-size: 6px; letter-spacing: .16em; }
.hero-float { position: absolute; z-index: 2; display: flex; align-items: center; gap: 8px; padding: 9px 11px; color: #d8e4ff; border: 1px solid rgba(186,213,255,.17); border-radius: 10px; background: rgba(15,30,62,.57); box-shadow: 0 11px 25px rgba(10,20,46,.16); backdrop-filter: blur(9px); }
.hero-float > svg { color: #aeb8ff; }
.hero-float span { display: flex; flex-direction: column; gap: 3px; }
.hero-float b { color: #f4f7ff; font-size: 11px; }
.hero-float small { color: #98a9c9; font-size: 8px; }
.float-users { top: 36px; right: 28px; }.float-health { right: 72px; bottom: 33px; }
.metric-grid { margin-top: 18px; display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; }
.metric-card { min-height: 151px; padding: 18px 19px; }
.metric-card-top { display: flex; align-items: center; justify-content: space-between; }
.metric-icon { width: 34px; height: 34px; display: grid; place-items: center; border-radius: 10px; }
.metric-icon.violet { color: #6a5fe2; background: #f0eeff; }.metric-icon.mint { color: #2f9d82; background: #e8f9f4; }.metric-icon.orange { color: #d38d3d; background: #fff4e6; }.metric-icon.blue { color: #4b86cf; background: #eaf3ff; }
.metric-live { display: flex; align-items: center; gap: 4px; color: #38a98a; font-size: 9px; font-weight: 700; }
.metric-card > strong { display: block; margin-top: 18px; color: #1e2d4a; font-size: 25px; letter-spacing: -.055em; }.metric-card > span:not(.metric-live) { display: block; margin-top: 4px; color: #61708a; font-size: 11px; }.metric-card > small { display: block; margin-top: 9px; color: #a2acb9; font-size: 9px; }
.dashboard-grid { margin-top: 18px; display: grid; grid-template-columns: 1.4fr .9fr .9fr; gap: 14px; }
.activity-card, .health-card, .quick-card { min-height: 294px; padding: 21px 22px; }
.section-card-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 10px; }.section-card-head h2 { margin: 2px 0 5px; color: #24334f; font-size: 15px; letter-spacing: -.035em; }.section-card-head span { color: #9aa5b4; font-size: 10px; }.section-card-head .eyebrow { margin-bottom: 7px; color: #9b8ff0; font-size: 8px; }
.link-button { display: inline-flex; align-items: center; gap: 4px; padding: 4px 0; border: 0; color: #6c60db; background: transparent; font-size: 10px; }
.activity-list { margin-top: 17px; }.activity-item { min-height: 52px; padding: 9px 0; display: flex; align-items: center; gap: 10px; border-top: 1px solid #f0f2f6; }.activity-icon { width: 29px; height: 29px; display: grid; place-items: center; flex: 0 0 29px; border-radius: 9px; }.activity-icon.mint { color: #2f9c80; background: #eaf9f4; }.activity-icon.violet { color: #6b5fe0; background: #f1efff; }.activity-icon.orange { color: #ce8b3f; background: #fff4e6; }.activity-icon.blue { color: #4d87d0; background: #eaf3ff; }.activity-item > div { display: flex; flex: 1; flex-direction: column; gap: 4px; min-width: 0; }.activity-item b { overflow: hidden; color: #4a5870; text-overflow: ellipsis; white-space: nowrap; font-size: 10px; }.activity-item small, .activity-item time { color: #a0aab8; font-size: 9px; }.activity-item time { white-space: nowrap; }
.health-state { display: inline-flex; align-items: center; gap: 7px; color: #36a383 !important; font-weight: 700; }.health-score { margin-top: 28px; display: flex; align-items: baseline; color: #1c2d4c; }.health-score strong { font-size: 43px; letter-spacing: -.08em; }.health-score span { margin-left: 3px; color: #8190a5; font-size: 17px; }.health-track { height: 7px; margin-top: 16px; overflow: hidden; border-radius: 99px; background: #edf0f5; }.health-track span { display: block; width: 99.98%; height: 100%; border-radius: inherit; background: linear-gradient(90deg, #7566eb, #45c3a9); }.health-details { margin-top: 22px; display: flex; justify-content: space-between; gap: 8px; }.health-details span { display: flex; flex-direction: column; gap: 5px; }.health-details small { color: #a0aab8; font-size: 9px; }.health-details b { color: #52617a; font-size: 11px; }
.quick-spark { color: #8174ed; }.quick-actions { margin-top: 16px; display: flex; flex-direction: column; gap: 7px; }.quick-actions a { min-height: 48px; padding: 0 10px; display: flex; align-items: center; gap: 9px; color: #56647c; border: 1px solid #edf0f5; border-radius: 10px; text-decoration: none; font-size: 10px; transition: border .18s ease, background .18s ease, transform .18s ease; }.quick-actions a:hover { border-color: #d7d0ff; background: #faf9ff; transform: translateX(2px); }.quick-actions a svg:first-child { color: #6d61df; }.quick-actions a span { flex: 1; }.quick-actions a svg:last-child { color: #a5adba; }
.spin { animation: spin 1s linear infinite; } @keyframes spin { to { transform: rotate(360deg); } }
@media (max-width: 1180px) { .hero-visual { opacity: .72; }.dashboard-grid { grid-template-columns: 1.35fr 1fr; }.quick-card { grid-column: 1 / -1; min-height: auto; }.quick-actions { display: grid; grid-template-columns: repeat(3, 1fr); } }
@media (max-width: 760px) { .dashboard-heading-actions { align-self: flex-start; }.dashboard-hero { min-height: 340px; }.hero-content { padding: 29px 25px; }.hero-content h2 { font-size: 27px; }.hero-visual { position: absolute; inset: auto 0 0; width: 100%; min-width: 0; height: 150px; opacity: .65; }.hero-core { top: 40px; right: 45%; transform: scale(.75); }.orbit-one { right: 15%; top: -30px; transform: scale(.7); }.orbit-two { right: 22%; top: -10px; transform: scale(.7); }.float-users { top: 5px; right: 12px; }.float-health { right: 20px; bottom: 7px; }.metric-grid { grid-template-columns: 1fr 1fr; }.dashboard-grid { grid-template-columns: 1fr; }.quick-card { grid-column: auto; }.quick-actions { display: flex; } }
</style>
