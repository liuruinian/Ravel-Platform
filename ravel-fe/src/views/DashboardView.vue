<template>
  <section>
    <div class="page-heading">
      <div><p class="eyebrow page-eyebrow">OPERATIONS OVERVIEW</p>
        <h1>早上好，{{ auth.username }}</h1>
        <p>这是你的企业空间今天的运营概览。</p></div>
      <div class="heading-actions">
        <button class="btn">
          <CalendarDays :size="15"/>
          {{ dateLabel }}
        </button>
      </div>
    </div>
    <div class="hero-banner card">
      <div><p class="eyebrow">RAVEL INSIGHT</p>
        <h2>把组织复杂度，变成可操作的确定性。</h2>
        <p>在一个控制台内完成租户、身份和产品能力的全局管理。</p>
        <div class="hero-actions">
          <RouterLink class="btn btn-primary" to="/users">管理用户
            <ArrowUpRight :size="15"/>
          </RouterLink>
          <RouterLink class="btn hero-light" to="/packages">查看产品包</RouterLink>
        </div>
      </div>
      <div class="hero-visual">
        <div class="visual-ring ring-one"></div>
        <div class="visual-ring ring-two"></div>
        <div class="visual-core">
          <Sparkles :size="25"/>
        </div>
        <div class="float-chip chip-one">
          <UsersRound :size="14"/>
          2,846 用户
        </div>
        <div class="float-chip chip-two">
          <ShieldCheck :size="14"/>
          99.99% 安全
        </div>
      </div>
    </div>
    <div class="metric-grid">
      <div v-for="metric in metrics" :key="metric.label" class="metric-card card">
        <div class="metric-top"><span :class="metric.tone" class="metric-icon"><component :is="metric.icon" :size="18"/></span><span
            :class="metric.up ? 'positive' : 'neutral'" class="trend"><TrendingUp v-if="metric.up"
                                                                                  :size="12"/> {{ metric.delta }}</span>
        </div>
        <div class="metric-value">{{ metric.value }}</div>
        <div class="metric-label">{{ metric.label }}</div>
        <div class="metric-foot">{{ metric.foot }}</div>
      </div>
    </div>
    <div class="dashboard-grid">
      <div class="card activity-card">
        <div class="card-title-row">
          <div><h3>近期活动</h3>
            <p>企业空间的实时动态</p></div>
          <button class="text-button">查看全部
            <ArrowRight :size="14"/>
          </button>
        </div>
        <div class="activity-list">
          <div v-for="event in events" :key="event.title" class="activity-item">
            <div :class="event.tone" class="activity-icon">
              <component :is="event.icon" :size="15"/>
            </div>
            <div class="activity-copy"><strong>{{ event.title }}</strong><span>{{ event.meta }}</span></div>
            <time>{{ event.time }}</time>
          </div>
        </div>
      </div>
      <div class="card health-card">
        <div class="card-title-row">
          <div><h3>平台健康度</h3>
            <p>过去 24 小时</p></div>
          <span class="health-label"><span></span> 稳定</span></div>
        <div class="health-score"><strong>99.98</strong><span>%</span></div>
        <div class="health-bar"><span style="width:99.98%"></span></div>
        <div class="health-breakdown"><span>API 响应 <b>128ms</b></span><span>错误率 <b>0.02%</b></span></div>
      </div>
    </div>
  </section>
</template>
<script lang="ts" setup>
import {computed, onMounted, ref} from 'vue'
import {useAuthStore} from '@/stores/auth'
import {systemApi} from '@/api/system'
import {
  ArrowRight,
  ArrowUpRight,
  Building2,
  CalendarDays,
  ShieldCheck,
  Sparkles,
  TrendingUp,
  UserPlus,
  UsersRound
} from 'lucide-vue-next'

const auth = useAuthStore()
const stats = ref({tenants: 0, users: 0, organizations: 0, permissions: 0})
const dateLabel = computed(() => `今天 · ${new Intl.DateTimeFormat('zh-CN', {month: 'long', day: 'numeric'}).format(new Date())}`)
const metrics = computed(() => [
  {
    label: '活跃企业',
    value: stats.value.tenants.toLocaleString('zh-CN'),
    delta: '实时',
    foot: '来自租户目录',
    icon: Building2,
    tone: 'violet',
    up: true
  },
  {
    label: '平台用户',
    value: stats.value.users.toLocaleString('zh-CN'),
    delta: '实时',
    foot: '当前企业成员',
    icon: UsersRound,
    tone: 'mint',
    up: true
  },
  {
    label: '组织单元',
    value: stats.value.organizations.toLocaleString('zh-CN'),
    delta: '实时',
    foot: '当前企业组织架构',
    icon: Building2,
    tone: 'orange',
    up: true
  },
  {
    label: '权限策略',
    value: stats.value.permissions.toLocaleString('zh-CN'),
    delta: '实时',
    foot: '菜单、接口、行和字段策略',
    icon: ShieldCheck,
    tone: 'blue',
    up: false
  },
])
const events = [
  {title: '新用户加入了 Acme 企业', meta: '由管理员 Chen Wang 邀请', time: '12 分钟前', icon: UserPlus, tone: 'mint'},
  {title: 'Growth 产品包已启用', meta: '企业空间 · Nova Labs', time: '43 分钟前', icon: ShieldCheck, tone: 'violet'},
  {title: '角色权限策略已更新', meta: '角色 · 内容运营', time: '2 小时前', icon: ShieldCheck, tone: 'orange'},
  {title: '新企业空间已创建', meta: '企业 · 杭州云迹科技', time: '昨天 18:24', icon: Building2, tone: 'blue'},
]

async function loadDashboard() {
  try {
    const [tenants, users, organizations, permissions] = await Promise.all([
      systemApi.listTenants(), systemApi.listUsers(), systemApi.listOrganizations(), systemApi.listPermissions()
    ])
    stats.value = {tenants: tenants.length, users: users.length, organizations: organizations.length, permissions: permissions.length}
  } catch {
    // The visual dashboard remains useful when one optional query service is unavailable.
  }
}

onMounted(loadDashboard)
</script>
<style scoped>
.page-eyebrow {
  color: #6d79e7;
}

.hero-banner {
  min-height: 258px;
  padding: 34px 42px;
  overflow: hidden;
  position: relative;
  display: flex;
  justify-content: space-between;
  color: #dce5ff;
  border: 0;
  background: linear-gradient(113deg, #18294d, #23386c 55%, #315373);
}

.hero-banner::after {
  content: '';
  position: absolute;
  inset: 0;
  opacity: .13;
  background-image: linear-gradient(rgba(255, 255, 255, .2) 1px, transparent 1px), linear-gradient(90deg, rgba(255, 255, 255, .2) 1px, transparent 1px);
  background-size: 34px 34px;
  mask-image: linear-gradient(90deg, black, transparent 80%);
}

.hero-banner > div:first-child {
  position: relative;
  z-index: 1;
}

.hero-banner h2 {
  max-width: 480px;
  margin: 0;
  color: #fff;
  font-size: 26px;
  letter-spacing: -.045em;
}

.hero-banner p:not(.eyebrow) {
  margin: 11px 0 20px;
  color: #aebedb;
  font-size: 12px;
}

.hero-actions {
  display: flex;
  gap: 9px;
}

.hero-light {
  border-color: rgba(255, 255, 255, .22);
  color: #dae4fa;
  background: rgba(255, 255, 255, .09);
}

.hero-visual {
  position: relative;
  width: 310px;
  margin-right: 25px;
}

.visual-ring {
  position: absolute;
  border: 1px solid rgba(146, 196, 255, .26);
  border-radius: 50%;
}

.ring-one {
  width: 250px;
  height: 250px;
  right: 10px;
  top: -35px;
}

.ring-two {
  width: 190px;
  height: 190px;
  right: 40px;
  top: -5px;
  border-color: rgba(92, 227, 205, .27);
}

.visual-core {
  position: absolute;
  right: 104px;
  top: 76px;
  width: 72px;
  height: 72px;
  display: grid;
  place-items: center;
  color: #fff;
  border-radius: 23px;
  background: linear-gradient(140deg, #748cff, #4fc8c0);
  box-shadow: 0 13px 32px rgba(36, 200, 198, .25);
}

.float-chip {
  position: absolute;
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 9px 11px;
  color: #cfe0f9;
  border: 1px solid rgba(180, 209, 255, .17);
  border-radius: 9px;
  background: rgba(19, 35, 66, .67);
  font-size: 10px;
  backdrop-filter: blur(8px);
}

.chip-one {
  top: 25px;
  right: -6px;
}

.chip-two {
  top: 182px;
  right: 43px;
}

.metric-grid {
  margin-top: 19px;
  display: grid;
  grid-template-columns:repeat(4, 1fr);
  gap: 15px;
}

.metric-card {
  min-height: 153px;
  padding: 18px 19px;
}

.metric-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.metric-icon {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border-radius: 10px;
}

.metric-icon.violet {
  color: #6d74e8;
  background: #eff0ff;
}

.metric-icon.mint {
  color: #33a78e;
  background: #e8f9f4;
}

.metric-icon.orange {
  color: #dc9a48;
  background: #fff4e6;
}

.metric-icon.blue {
  color: #518dd5;
  background: #eaf3ff;
}

.trend {
  display: flex;
  align-items: center;
  gap: 3px;
  font-size: 10px;
  font-weight: 700;
}

.trend.positive {
  color: #36aa8e;
}

.trend.neutral {
  color: #9a8b58;
}

.metric-value {
  margin-top: 17px;
  color: #192846;
  font-size: 25px;
  font-weight: 700;
  letter-spacing: -.04em;
}

.metric-label {
  margin-top: 3px;
  color: #697891;
  font-size: 11px;
}

.metric-foot {
  margin-top: 10px;
  color: #a2acba;
  font-size: 10px;
}

.dashboard-grid {
  margin-top: 19px;
  display: grid;
  grid-template-columns:1.6fr 1fr;
  gap: 15px;
}

.activity-card, .health-card {
  padding: 20px 22px;
}

.card-title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.card-title-row h3 {
  margin: 0;
  color: #1d2c49;
  font-size: 14px;
}

.card-title-row p {
  margin: 5px 0 0;
  color: #9aa5b5;
  font-size: 10px;
}

.text-button {
  border: 0;
  display: flex;
  align-items: center;
  gap: 5px;
  color: #6876e7;
  background: transparent;
  font-size: 11px;
}

.activity-list {
  margin-top: 18px;
}

.activity-item {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 11px 0;
  border-top: 1px solid #f0f2f6;
}

.activity-icon {
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  border-radius: 9px;
}

.activity-icon.mint {
  color: #32a68d;
  background: #eaf9f4
}

.activity-icon.violet {
  color: #6f76e8;
  background: #eff0ff
}

.activity-icon.orange {
  color: #d99846;
  background: #fff5e7
}

.activity-icon.blue {
  color: #5591d7;
  background: #eaf3ff
}

.activity-copy {
  display: flex;
  flex-direction: column;
  gap: 4px;
  flex: 1
}

.activity-copy strong {
  color: #465572;
  font-size: 11px
}

.activity-copy span, time {
  color: #a0aaba;
  font-size: 10px
}

.health-label {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #3ba889;
  font-size: 10px;
  font-weight: 700
}

.health-label span {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #3cc19c;
  box-shadow: 0 0 0 4px #e8f9f4
}

.health-score {
  margin-top: 31px;
  display: flex;
  align-items: baseline;
  color: #1d2d4b
}

.health-score strong {
  font-size: 39px;
  letter-spacing: -.07em
}

.health-score span {
  margin-left: 3px;
  color: #7b8a9e;
  font-size: 17px
}

.health-bar {
  height: 7px;
  margin-top: 17px;
  overflow: hidden;
  border-radius: 8px;
  background: #eef2f7
}

.health-bar span {
  display: block;
  height: 100%;
  border-radius: 8px;
  background: linear-gradient(90deg, #687bff, #42c5ae)
}

.health-breakdown {
  margin-top: 21px;
  display: flex;
  justify-content: space-between;
  color: #99a5b7;
  font-size: 10px
}

.health-breakdown b {
  display: block;
  margin-top: 7px;
  color: #52617c;
  font-size: 12px
}

@media (max-width: 1150px) {
  .hero-visual {
    opacity: .5;
  }

  .metric-grid {
    grid-template-columns:repeat(2, 1fr);
  }
}
</style>
