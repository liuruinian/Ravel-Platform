<template>
  <div class="app-shell">
    <aside :class="{ collapsed }" class="sidebar">
      <div class="brand-row">
        <div class="brand-mark">R</div>
        <div v-if="!collapsed" class="brand-copy"><strong>Ravel</strong><span>Control plane</span></div>
        <button v-if="!collapsed" class="icon-button sidebar-toggle" title="收起导航" @click="collapsed = true">
          <PanelLeftClose :size="17"/>
        </button>
      </div>
      <button v-if="collapsed" class="icon-button collapsed-toggle" title="展开导航" @click="collapsed = false">
        <PanelLeftOpen :size="18"/>
      </button>
      <nav class="side-nav">
        <p v-if="!collapsed" class="nav-label">工作区</p>
        <RouterLink v-for="item in primaryNav" :key="item.to" :to="item.to" active-class="active" class="nav-item">
          <component :is="item.icon" :size="18" :stroke-width="1.8"/>
          <span v-if="!collapsed">{{ item.label }}</span>
        </RouterLink>
        <p v-if="!collapsed" class="nav-label nav-label-spaced">治理中心</p>
        <RouterLink v-for="item in governanceNav" :key="item.to" :to="item.to" active-class="active" class="nav-item">
          <component :is="item.icon" :size="18" :stroke-width="1.8"/>
          <span v-if="!collapsed">{{ item.label }}</span>
        </RouterLink>
        <p v-if="!collapsed" class="nav-label nav-label-spaced">运营工具</p>
        <RouterLink v-for="item in operationsNav" :key="item.to" :to="item.to" active-class="active" class="nav-item">
          <component :is="item.icon" :size="18" :stroke-width="1.8"/>
          <span v-if="!collapsed">{{ item.label }}</span>
        </RouterLink>
      </nav>
      <div v-if="!collapsed" class="sidebar-footer">
        <div class="status-dot"><span></span> 所有系统运行正常</div>
        <div class="version-label">Ravel v0.1 · SaaS platform</div>
      </div>
    </aside>

    <main class="main-canvas">
      <header class="topbar">
        <div class="breadcrumbs"><span>Ravel</span>
          <ChevronRight :size="15"/>
          <strong>{{ currentTitle }}</strong></div>
        <div class="topbar-actions">
          <div class="tenant-switcher-wrap">
          <button class="tenant-switcher" :class="{clickable: canSwitchTenant}" :disabled="!canSwitchTenant" @click="toggleTenantMenu">
            <Building2 :size="16"/>
            <span>{{ auth.tenantId }}</span>
            <ChevronDown :size="14"/>
          </button>
          <div v-if="tenantMenuOpen" class="tenant-menu">
            <div class="tenant-menu-title">切换企业空间</div>
            <button v-for="tenant in tenants" :key="tenant.id" class="tenant-menu-item" :class="{selected: tenant.id === auth.tenantId}" @click="selectTenant(tenant.id)"><span><strong>{{ tenant.name }}</strong><small>{{ tenant.id }}</small></span><span v-if="tenant.id === auth.tenantId" class="tenant-check">✓</span></button>
          </div>
          </div>
          <button class="icon-button" title="通知">
            <Bell :size="18"/>
            <i class="notification-dot"></i></button>
          <div class="profile-menu">
            <div class="avatar">{{ auth.username.slice(0, 1).toUpperCase() }}</div>
            <div class="profile-text"><strong>{{ auth.username }}</strong><small>平台管理员</small></div>
            <button class="icon-button" title="退出登录" @click="logout">
              <LogOut :size="17"/>
            </button>
          </div>
        </div>
      </header>
      <div class="page-content">
        <RouterView/>
      </div>
    </main>
  </div>
</template>

<script lang="ts" setup>
import {computed, ref} from 'vue'
import {useRoute, useRouter} from 'vue-router'
import {useAuthStore} from '@/stores/auth'
import {systemApi, type Tenant} from '@/api/system'
import {
  Activity,
  Bell,
  Building2,
  CalendarClock,
  Code2,
  ChevronDown,
  ChevronRight,
  FolderTree,
  Files,
  KeyRound,
  LayoutDashboard,
  LogOut,
  Menu,
  PackageOpen,
  PanelLeftClose,
  PanelLeftOpen,
  ShieldCheck,
  UsersRound,
} from 'lucide-vue-next'

const collapsed = ref(false)
const tenantMenuOpen = ref(false)
const tenants = ref<Tenant[]>([])
const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
// The token remains platform-scoped after switching the target tenant. Keep the
// switcher available so an administrator can return to the platform space or
// move to another tenant without signing in again.
const canSwitchTenant = computed(() => auth.roles.includes('PLATFORM_ADMIN'))
const currentTitle = computed(() => String(route.meta.title ?? ({
  dashboard: '工作台',
  tenants: '企业管理',
  users: '用户管理',
  organizations: '组织架构',
  roles: '角色管理',
  menus: '菜单管理',
  permissions: '权限策略',
  assignments: '授权中心',
  packages: '产品包',
  files: '文件管理',
  'code-generation': '代码生成',
  scheduler: '调度任务',
  'api-usage': 'API 调用量',
} as Record<string, string>)[String(route.name)] ?? '工作台'))
const primaryNav = [
  {to: '/dashboard', label: '工作台', icon: LayoutDashboard},
  {to: '/tenants', label: '企业管理', icon: Building2},
  {to: '/packages', label: '产品包', icon: PackageOpen},
]
const governanceNav = [
  {to: '/users', label: '用户管理', icon: UsersRound},
  {to: '/organizations', label: '组织架构', icon: FolderTree},
  {to: '/roles', label: '角色管理', icon: ShieldCheck},
  {to: '/menus', label: '菜单管理', icon: Menu},
  {to: '/permissions', label: '权限策略', icon: ShieldCheck},
  {to: '/assignments', label: '授权中心', icon: KeyRound},
]
const operationsNav = [
  {to: '/files', label: '文件管理', icon: Files},
  {to: '/code-generation', label: '代码生成', icon: Code2},
  {to: '/scheduler', label: '调度任务', icon: CalendarClock},
  {to: '/api-usage', label: 'API 调用量', icon: Activity},
]

function logout() {
  auth.logout();
  router.push({name: 'login'})
}

async function toggleTenantMenu() {
  if (!canSwitchTenant.value) return
  tenantMenuOpen.value = !tenantMenuOpen.value
  if (tenantMenuOpen.value && !tenants.value.length) {
    try { tenants.value = await systemApi.listTenants() } catch { tenantMenuOpen.value = false }
  }
}

function selectTenant(tenantId: string) {
  auth.tenantId = tenantId
  localStorage.setItem('ravel.tenantId', tenantId)
  tenantMenuOpen.value = false
  router.go(0)
}

</script>
