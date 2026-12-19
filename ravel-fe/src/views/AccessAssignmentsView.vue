<template>
  <section>
    <div class="page-heading">
      <div><p class="eyebrow page-eyebrow">ACCESS ASSIGNMENTS</p><h1>授权中心</h1><p>把菜单树和角色策略分配给正确的业务成员，授权变更会按租户隔离保存。</p></div>
      <span class="scope-chip"><ShieldCheck :size="14"/>当前空间 {{ auth.tenantId }}</span>
    </div>
    <div class="assignment-tabs">
      <button :class="{active: tab === 'role-menu'}" @click="tab = 'role-menu'"><ShieldCheck :size="15"/>角色菜单授权</button>
      <button :class="{active: tab === 'user-role'}" @click="tab = 'user-role'"><UsersRound :size="15"/>用户角色分配</button>
    </div>

    <div v-if="tab === 'role-menu'" class="assignment-layout">
      <div class="card assignment-list">
        <div class="assignment-list-head"><div><strong>角色策略</strong><small>{{ roles.length }} 个可授权角色</small></div><RefreshCw :size="15" class="muted-icon" @click="loadRoleMenu"/></div>
        <button v-for="role in roles" :key="role.id" class="assignment-row" :class="{selected: selectedRole?.id === role.id}" @click="selectRole(role)"><span class="assignment-icon purple"><ShieldCheck :size="15"/></span><span><b>{{ role.name }}</b><small>{{ role.code }}</small></span><ChevronRight :size="15"/></button>
        <div v-if="!roles.length" class="empty-state"><ShieldCheck :size="26"/><h3>暂无角色</h3><p>先在角色管理中创建角色策略。</p></div>
      </div>
      <div class="card assignment-detail">
        <div v-if="selectedRole" class="assignment-detail-inner">
          <div class="assignment-detail-head"><div><p class="eyebrow">MENU POLICY</p><h2>{{ selectedRole.name }}</h2><span>{{ selectedRole.code }} · {{ selectedMenuIds.length }} 个节点已授权</span></div><button class="btn btn-primary" :disabled="saving" @click="saveRoleMenus">{{ saving ? '保存中…' : '保存菜单授权' }}</button></div>
          <div class="authorization-toolbar"><div class="search-wrap"><Search :size="15"/><input v-model="menuKeyword" class="search-input" placeholder="筛选菜单名称或路径"/></div><button class="btn" @click="toggleAllMenus">{{ allVisibleSelected ? '取消全选' : '选择当前结果' }}</button></div>
          <div class="menu-tree-grid">
            <label v-for="menu in filteredMenus" :key="menu.id" class="menu-tree-item" :class="{checked: selectedMenuIds.includes(menu.id)}" :style="{paddingLeft: `${14 + depth(menu.id) * 20}px`}"><input v-model="selectedMenuIds" type="checkbox" :value="menu.id"/><span class="tree-check"><Check :size="12"/></span><span><b>{{ menu.name }}</b><small>{{ menu.path || '操作权限' }} · {{ menu.menuType }}</small></span></label>
          </div>
          <div v-if="!filteredMenus.length" class="empty-inline">当前租户还没有匹配的菜单节点。</div>
        </div>
        <div v-else class="empty-detail"><ShieldCheck :size="30"/><h3>选择角色开始授权</h3><p>左侧选择角色后配置它可以访问的菜单节点。</p></div>
      </div>
    </div>

    <div v-else class="assignment-layout">
      <div class="card assignment-list">
        <div class="assignment-list-head"><div><strong>租户成员</strong><small>{{ users.length }} 个用户</small></div><RefreshCw :size="15" class="muted-icon" @click="loadUserRole"/></div>
        <button v-for="user in users" :key="user.id" class="assignment-row" :class="{selected: selectedUser?.id === user.id}" @click="selectUser(user)"><span class="assignment-icon mint"><UsersRound :size="15"/></span><span><b>{{ user.displayName }}</b><small>{{ user.username }}</small></span><ChevronRight :size="15"/></button>
        <div v-if="!users.length" class="empty-state"><UsersRound :size="26"/><h3>暂无成员</h3><p>创建用户后可以为成员分配角色。</p></div>
      </div>
      <div class="card assignment-detail">
        <div v-if="selectedUser" class="assignment-detail-inner">
          <div class="assignment-detail-head"><div><p class="eyebrow">MEMBER ROLES</p><h2>{{ selectedUser.displayName }}</h2><span>{{ selectedUser.username }} · {{ selectedRoleIds.length }} 个角色已分配</span></div><button class="btn btn-primary" :disabled="saving" @click="saveUserRoles">{{ saving ? '保存中…' : '保存角色分配' }}</button></div>
          <div class="role-assignment-grid"><label v-for="role in roles" :key="role.id" class="role-assignment-item" :class="{checked: selectedRoleIds.includes(role.id)}"><input v-model="selectedRoleIds" type="checkbox" :value="role.id"/><span class="tree-check"><Check :size="12"/></span><span><b>{{ role.name }}</b><small>{{ role.code }} · {{ role.description || '暂无描述' }}</small></span></label></div>
          <div v-if="!roles.length" class="empty-inline">当前租户还没有角色策略。</div>
        </div>
        <div v-else class="empty-detail"><UsersRound :size="30"/><h3>选择成员开始分配</h3><p>左侧选择成员后可以配置其角色范围。</p></div>
      </div>
    </div>
    <div v-if="toast" class="toast">{{ toast }}</div>
  </section>
</template>

<script lang="ts" setup>
import {computed, onMounted, ref} from 'vue'
import {Check, ChevronRight, RefreshCw, Search, ShieldCheck, UsersRound} from 'lucide-vue-next'
import {useAuthStore} from '@/stores/auth'
import {systemApi, type Menu, type Role, type User} from '@/api/system'

const auth = useAuthStore()
const tab = ref<'role-menu' | 'user-role'>('role-menu')
const roles = ref<Role[]>([]), menus = ref<Menu[]>([]), users = ref<User[]>([])
const selectedRole = ref<Role | null>(null), selectedUser = ref<User | null>(null)
const selectedMenuIds = ref<number[]>([]), selectedRoleIds = ref<number[]>([])
const menuKeyword = ref(''), saving = ref(false), toast = ref('')
const filteredMenus = computed(() => menus.value.filter(menu => `${menu.name}${menu.path || ''}${menu.permission || ''}`.toLowerCase().includes(menuKeyword.value.toLowerCase())))
const allVisibleSelected = computed(() => filteredMenus.value.length > 0 && filteredMenus.value.every(menu => selectedMenuIds.value.includes(menu.id)))

function notify(value: string) { toast.value = value; setTimeout(() => toast.value = '', 2600) }
function depth(id: number, seen = new Set<number>()): number { const menu = menus.value.find(item => item.id === id); if (!menu?.parentId || seen.has(id)) return 0; seen.add(id); return 1 + depth(menu.parentId, seen) }

async function loadBase() {
  try { roles.value = await systemApi.listRoles(); menus.value = await systemApi.listMenus(); users.value = await systemApi.listUsers() } catch { notify('授权数据加载失败，请检查系统服务') }
}
async function loadUserRole() { await loadBase(); if (selectedUser.value) await selectUser(selectedUser.value) }
async function loadRoleMenu() { if (!selectedRole.value) return; try { selectedMenuIds.value = await systemApi.roleMenuIds(selectedRole.value.id) } catch { selectedMenuIds.value = []; notify('角色菜单授权读取失败') } }
async function selectRole(role: Role) { selectedRole.value = role; await loadRoleMenu() }
async function selectUser(user: User) { selectedUser.value = user; try { selectedRoleIds.value = await systemApi.userRoleIds(user.id) } catch { selectedRoleIds.value = []; notify('用户角色关系读取失败') } }
function toggleAllMenus() { const ids = filteredMenus.value.map(menu => menu.id); selectedMenuIds.value = allVisibleSelected.value ? selectedMenuIds.value.filter(id => !ids.includes(id)) : Array.from(new Set([...selectedMenuIds.value, ...ids])) }
async function saveRoleMenus() { if (!selectedRole.value) return; saving.value = true; try { await systemApi.assignRoleMenus(selectedRole.value.id, selectedMenuIds.value); notify('角色菜单授权已保存') } catch { notify('角色菜单授权保存失败') } finally { saving.value = false } }
async function saveUserRoles() { if (!selectedUser.value) return; saving.value = true; try { await systemApi.assignUserRoles(selectedUser.value.id, selectedRoleIds.value); notify('用户角色分配已保存') } catch { notify('用户角色分配保存失败') } finally { saving.value = false } }

onMounted(async () => { await loadBase(); selectedRole.value = roles.value[0] || null; selectedUser.value = users.value[0] || null; await loadRoleMenu(); if (selectedUser.value) await selectUser(selectedUser.value) })
</script>

<style scoped>
.scope-chip,.assignment-tabs button,.assignment-list-head,.assignment-row,.assignment-detail-head,.authorization-toolbar,.role-assignment-item,.menu-tree-item { display:flex; align-items:center; }
.scope-chip { gap:7px; padding:8px 11px; color:#6877e7; border:1px solid #e2e6ff; border-radius:9px; background:#f6f7ff; font-size:11px; }
.assignment-tabs { display:flex; gap:7px; margin-bottom:17px; }.assignment-tabs button { gap:7px; padding:10px 14px; border:1px solid #e4e8f2; border-radius:9px; color:#7d8aa2; background:#fff; font-size:12px; }.assignment-tabs button.active { color:#5969e7; border-color:#b8c0ff; background:#f2f3ff; box-shadow:0 5px 12px rgba(91,105,226,.08); }
.assignment-layout { display:grid; grid-template-columns:340px 1fr; gap:15px; }.assignment-list { overflow:hidden; min-height:520px; }.assignment-list-head { justify-content:space-between; padding:18px; border-bottom:1px solid #edf0f5; }.assignment-list-head strong,.assignment-list-head small { display:block; }.assignment-list-head strong { color:#2d3c58; font-size:13px; }.assignment-list-head small { margin-top:5px; color:#9aa5b5; font-size:10px; }.muted-icon { color:#9aa6b7; cursor:pointer; }.assignment-row { width:100%; gap:10px; padding:14px 18px; border:0; border-bottom:1px solid #f0f2f6; color:#9aa5b5; background:#fff; text-align:left; }.assignment-row:hover,.assignment-row.selected { background:#fafbff; }.assignment-row.selected { box-shadow:inset 3px 0 #7180ee; }.assignment-row > span:nth-child(2) { flex:1; display:flex; flex-direction:column; gap:4px; }.assignment-row b { color:#40506d; font-size:12px; }.assignment-row small { color:#9ca7b6; font-size:10px; }.assignment-icon { width:33px; height:33px; display:grid; place-items:center; border-radius:10px; }.assignment-icon.purple { color:#6877e7; background:#eff0ff; }.assignment-icon.mint { color:#36a98d; background:#e8f9f4; }.assignment-detail { min-height:520px; }.assignment-detail-inner { padding:27px 30px; }.assignment-detail-head { gap:20px; justify-content:space-between; padding-bottom:22px; border-bottom:1px solid #edf0f5; }.assignment-detail-head h2 { margin:3px 0 5px; color:#1d2d4b; font-size:20px; letter-spacing:-.04em; }.assignment-detail-head span { color:#98a3b2; font-size:11px; }.assignment-detail-head .btn { margin-left:auto; }.authorization-toolbar { justify-content:space-between; gap:10px; padding:17px 0 12px; }.authorization-toolbar .search-input { width:270px; }.menu-tree-grid,.role-assignment-grid { display:grid; grid-template-columns:1fr 1fr; gap:9px; }.menu-tree-item,.role-assignment-item { position:relative; gap:9px; min-height:58px; padding:10px 12px; border:1px solid #edf0f5; border-radius:10px; background:#fff; }.menu-tree-item.checked,.role-assignment-item.checked { border-color:#adb7ff; background:#f7f8ff; }.menu-tree-item input,.role-assignment-item input { position:absolute; opacity:0; pointer-events:none; }.tree-check { width:22px; height:22px; display:grid; place-items:center; color:#9aa6b5; border-radius:7px; background:#edf0f4; }.checked .tree-check { color:#fff; background:#6978ec; }.menu-tree-item > span:last-child,.role-assignment-item > span:last-child { display:flex; flex-direction:column; gap:4px; min-width:0; }.menu-tree-item b,.role-assignment-item b { color:#45536d; font-size:11px; }.menu-tree-item small,.role-assignment-item small { color:#9ba6b5; overflow:hidden; text-overflow:ellipsis; white-space:nowrap; font-size:10px; }.empty-inline { padding:30px 0; color:#9aa5b4; font-size:12px; }.empty-detail { min-height:520px; display:flex; flex-direction:column; align-items:center; justify-content:center; color:#a1adbc; }.empty-detail h3 { margin:14px 0 6px; color:#475670; }.empty-detail p { margin:0; font-size:12px; }
@media (max-width: 980px) { .assignment-layout { grid-template-columns:1fr; }.menu-tree-grid,.role-assignment-grid { grid-template-columns:1fr; } }
</style>
