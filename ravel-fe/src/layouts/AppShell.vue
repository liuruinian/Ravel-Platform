<template>
  <div class="app-shell" :class="{ 'sidebar-collapsed': collapsed, 'mobile-nav-open': mobileNavOpen }">
    <button v-if="mobileNavOpen" class="nav-scrim" aria-label="关闭导航" @click="mobileNavOpen = false" />

    <aside class="sidebar" :class="{ collapsed }">
      <div class="sidebar-brand">
        <div class="brand-mark" aria-hidden="true"><span>R</span></div>
        <div v-if="sidebarExpanded" class="brand-copy">
          <strong>Ravel</strong>
          <span>Control plane</span>
        </div>
        <button v-if="sidebarExpanded && !mobileNavOpen" class="icon-button sidebar-toggle" title="收起导航" @click="toggleSidebar">
          <PanelLeftClose :size="17" />
        </button>
      </div>
      <button v-if="collapsed && !mobileNavOpen" class="icon-button collapsed-toggle" title="展开导航" @click="toggleSidebar">
        <PanelLeftOpen :size="18" />
      </button>

      <div v-if="sidebarExpanded" class="workspace-card">
        <div class="workspace-avatar"><Building2 :size="15" /></div>
        <div class="workspace-copy"><span>当前工作空间</span><strong>{{ auth.tenantId }}</strong></div>
        <span class="workspace-live" title="当前选择的空间" />
      </div>

      <nav ref="sideNav" class="side-nav" aria-label="主导航">
        <div v-for="group in navGroups" :key="group.label" class="nav-group">
          <p v-if="sidebarExpanded" class="nav-label">{{ group.label }}</p>
          <RouterLink
            v-for="item in group.items"
            :key="item.to"
            :to="item.to"
            active-class="active"
            class="nav-item"
            :title="sidebarExpanded ? undefined : item.label"
            @click="mobileNavOpen = false"
          >
            <span class="nav-icon"><component :is="item.icon" :size="17" :stroke-width="1.9" /></span>
            <span v-if="sidebarExpanded" class="nav-text">{{ item.label }}</span>
            <span v-if="sidebarExpanded && item.badge" class="nav-badge">{{ item.badge }}</span>
          </RouterLink>
        </div>
      </nav>

      <div v-if="sidebarExpanded" class="sidebar-footer">
        <div class="system-status"><ShieldCheck :size="17"/><span><b>{{ isPlatformAdmin ? '平台管理' : '企业空间' }}</b><small>{{ auth.tenantId }} · {{ auth.username }}</small></span></div>
        <div class="sidebar-version"><span>Ravel Platform</span><span>v0.1</span></div>
      </div>
    </aside>

    <main class="main-canvas">
      <header class="topbar">
        <div class="topbar-left">
          <button class="mobile-menu-button icon-button" aria-label="打开导航" @click="mobileNavOpen = true"><Menu :size="20" /></button>
          <div class="breadcrumbs">
            <span class="breadcrumb-root">Ravel</span>
            <ChevronRight :size="14" />
            <span class="breadcrumb-section">{{ currentSection }}</span>
            <ChevronRight :size="14" />
            <strong>{{ currentTitle }}</strong>
          </div>
        </div>
        <div class="topbar-actions">
          <button class="command-trigger" @click="commandOpen = true">
            <Search :size="15" /><span>搜索功能、页面或成员</span><kbd>⌘ K</kbd>
          </button>
          <button class="topbar-icon icon-button" title="帮助中心"><CircleHelp :size="18" /></button>
          <button class="topbar-icon icon-button" title="通知">
            <Bell :size="18" /><i class="notification-dot" />
          </button>
          <div class="tenant-switcher-wrap">
            <button class="tenant-switcher" :class="{ clickable: canSwitchTenant }" :disabled="!canSwitchTenant" @click="toggleTenantMenu">
              <Building2 :size="15" /><span>{{ auth.tenantId }}</span><ChevronDown :size="14" />
            </button>
            <div v-if="tenantMenuOpen" class="tenant-menu">
              <div class="tenant-menu-title">切换工作空间</div>
              <button v-for="tenant in tenants" :key="tenant.id" class="tenant-menu-item" :class="{ selected: tenant.id === auth.tenantId }" @click="selectTenant(tenant.id)">
                <span><strong>{{ tenant.name }}</strong><small>{{ tenant.id }}</small></span>
                <span v-if="tenant.id === auth.tenantId" class="tenant-check">✓</span>
              </button>
            </div>
          </div>
          <div class="profile-menu">
            <div class="avatar">{{ auth.username.slice(0, 1).toUpperCase() }}</div>
            <div class="profile-text"><strong>{{ auth.username }}</strong><small>{{ isPlatformAdmin ? '平台管理员' : '企业管理员' }}</small></div>
            <button class="icon-button logout-button" title="退出登录" @click="logout"><LogOut :size="16" /></button>
          </div>
        </div>
      </header>

      <div class="page-content"><RouterView :key="auth.tenantId" /></div>
    </main>

    <div v-if="commandOpen" class="command-backdrop" @click.self="closeCommand">
      <div class="command-dialog" role="dialog" aria-modal="true" aria-label="快速导航">
        <div class="command-input-wrap"><Search :size="18" /><input ref="commandInput" v-model="commandKeyword" autofocus placeholder="跳转到页面或搜索功能…" @keydown.esc="closeCommand" /></div>
        <div class="command-caption">快速导航 <span>使用搜索快速打开工作区页面</span></div>
        <div class="command-results">
          <button v-for="item in commandResults" :key="item.to" class="command-item" @click="runCommand(item.to)">
            <span class="command-item-icon"><component :is="item.icon" :size="16" /></span><span>{{ item.label }}</span><ArrowUpRight :size="14" />
          </button>
          <div v-if="!commandResults.length" class="command-empty">没有找到匹配的页面</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script lang="ts" setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { systemApi, type Tenant } from '@/api/system'
import {
  Activity, ArrowUpRight, Bell, Building2, CalendarClock, ChevronDown, ChevronRight, CircleHelp, Code2,
  Files, FolderTree, KeyRound, LayoutDashboard, LogOut, Menu, PackageOpen, PanelLeftClose, PanelLeftOpen,
  Search, ShieldCheck, UsersRound, Waypoints,
} from 'lucide-vue-next'

type NavItem = { to: string; label: string; icon: typeof LayoutDashboard; badge?: string }

const collapsed = ref(localStorage.getItem('ravel.sidebar.collapsed') === 'true')
const mobileNavOpen = ref(false)
const sidebarExpanded = computed(() => !collapsed.value || mobileNavOpen.value)
const tenantMenuOpen = ref(false)
const commandOpen = ref(false)
const commandKeyword = ref('')
const commandInput = ref<HTMLInputElement | null>(null)
const tenants = ref<Tenant[]>([])
const sideNav = ref<HTMLElement>()
const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const primaryNav: NavItem[] = [
  { to: '/dashboard', label: '工作台', icon: LayoutDashboard },
  { to: '/tenants', label: '企业空间', icon: Building2 },
  { to: '/packages', label: '产品与订阅', icon: PackageOpen },
]
const governanceNav: NavItem[] = [
  { to: '/users', label: '用户管理', icon: UsersRound },
  { to: '/organizations', label: '组织架构', icon: FolderTree },
  { to: '/roles', label: '角色管理', icon: ShieldCheck },
  { to: '/menus', label: '菜单管理', icon: Menu },
  { to: '/permissions', label: '权限策略', icon: ShieldCheck },
  { to: '/assignments', label: '授权中心', icon: KeyRound, badge: 'NEW' },
]
const operationsNav: NavItem[] = [
  { to: '/files', label: '文件管理', icon: Files },
  { to: '/code-generation', label: '代码生成', icon: Code2 },
  { to: '/scheduler', label: '调度任务', icon: CalendarClock },
  { to: '/api-usage', label: 'API 调用量', icon: Activity },
]
const gatewayNav = computed<NavItem[]>(() => [
  ...(auth.can('api-key:read') ? [{to: '/api-keys', label: 'API-Key 管理', icon: KeyRound}] : []),
  ...(auth.can('api-route:read') ? [{to: '/api-routes', label: 'API 路由', icon: Waypoints}] : []),
])
const navGroups = computed(() => [
  { label: '工作区', items: primaryNav },
  { label: '治理中心', items: governanceNav },
  ...(gatewayNav.value.length ? [{label: '开放平台', items: gatewayNav.value}] : []),
  { label: '运营工具', items: operationsNav },
])
const allNavItems = computed(() => navGroups.value.flatMap(group => group.items))
const isPlatformAdmin = computed(() => auth.isPlatformAdmin)
const canSwitchTenant = computed(() => isPlatformAdmin.value)
const currentTitle = computed(() => String(route.meta.title ?? ({ dashboard: '工作台', tenants: '企业空间', users: '用户管理', organizations: '组织架构', roles: '角色管理', menus: '菜单管理', permissions: '权限策略', assignments: '授权中心', packages: '产品与订阅', files: '文件管理', 'code-generation': '代码生成', scheduler: '调度任务', 'api-usage': 'API 调用量', 'api-keys': 'API-Key 管理' } as Record<string, string>)[String(route.name)] ?? '工作台'))
const currentSection = computed(() => navGroups.value.find(group => group.items.some(item => item.to === route.path))?.label ?? '工作区')
const commandResults = computed(() => allNavItems.value.filter(item => item.label.toLowerCase().includes(commandKeyword.value.trim().toLowerCase())))

function toggleSidebar() {
  collapsed.value = !collapsed.value
  localStorage.setItem('ravel.sidebar.collapsed', String(collapsed.value))
}
function logout() { auth.logout(); router.push({ name: 'login' }) }
async function toggleTenantMenu() {
  if (!canSwitchTenant.value) return
  tenantMenuOpen.value = !tenantMenuOpen.value
  if (tenantMenuOpen.value && !tenants.value.length) {
    try { tenants.value = await systemApi.listTenants() } catch { tenantMenuOpen.value = false }
  }
}
function selectTenant(tenantId: string) { auth.tenantId = tenantId; localStorage.setItem('ravel.tenantId', tenantId); tenantMenuOpen.value = false; router.go(0) }
function closeCommand() { commandOpen.value = false; commandKeyword.value = '' }
function runCommand(to: string) { closeCommand(); router.push(to) }
function handleShortcut(event: KeyboardEvent) { if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') { event.preventDefault(); commandOpen.value = true; nextTick(() => commandInput.value?.focus()) } }
function revealCurrentPage() {
  const nav = sideNav.value
  const item = nav?.querySelector<HTMLElement>('[aria-current="page"]')
  if (!nav || !item) return
  const box = nav.getBoundingClientRect()
  const row = item.getBoundingClientRect()
  if (row.bottom > box.bottom || row.top < box.top) {
    nav.scrollTop += row.top - box.top - box.height / 2 + row.height / 2
  }
}
watch([() => route.path, mobileNavOpen, collapsed], revealCurrentPage, {flush: 'post'})
onMounted(() => {
  revealCurrentPage()
  window.addEventListener('keydown', handleShortcut)
})
onBeforeUnmount(() => window.removeEventListener('keydown', handleShortcut))
</script>
