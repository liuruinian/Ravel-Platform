<template>
  <section>
    <div class="page-heading">
      <div><p class="eyebrow page-eyebrow">NAVIGATION DESIGN</p><h1>菜单管理</h1><p>维护企业导航树、页面入口和按钮权限标识。</p></div>
      <button class="btn btn-primary" @click="openCreate"><Plus :size="15"/>新建菜单</button>
    </div>
    <div class="menu-summary">
      <div class="summary-item"><span class="summary-icon violet"><LayoutDashboard :size="16"/></span><div><strong>{{ menus.length }}</strong><small>全部节点</small></div></div>
      <div class="summary-item"><span class="summary-icon mint"><Eye :size="16"/></span><div><strong>{{ visibleCount }}</strong><small>可见菜单</small></div></div>
      <div class="summary-item"><span class="summary-icon orange"><Zap :size="16"/></span><div><strong>{{ actionCount }}</strong><small>操作权限</small></div></div>
    </div>
    <div class="card table-card">
      <div class="table-toolbar"><div class="search-wrap"><Search :size="15"/><input v-model="keyword" class="search-input" placeholder="搜索菜单名称、路径或权限标识"/></div><div class="heading-actions"><span class="type-chip"><LayoutDashboard :size="13"/>菜单树</span><button class="btn" :disabled="loading" @click="load"><RefreshCw :size="14" :class="{spin: loading}"/>刷新</button></div></div>
      <table class="data-table"><thead><tr><th>菜单名称</th><th>父级</th><th>路径</th><th>组件</th><th>权限标识</th><th>类型</th><th>状态</th><th>操作</th></tr></thead>
        <tbody><tr v-if="loading"><td colspan="8" class="table-loading">正在加载菜单数据…</td></tr><tr v-for="menu in filteredMenus" v-else :key="menu.id">
          <td><div class="menu-name"><span class="menu-square"><LayoutDashboard :size="13"/></span><span class="table-primary">{{ menu.name }}</span></div></td><td class="muted">{{ parentName(menu.parentId) }}</td><td><code>{{ menu.path || '—' }}</code></td><td>{{ menu.component || '—' }}</td><td><span class="permission-code">{{ menu.permission || '—' }}</span></td><td>{{ typeLabel(menu.menuType) }}</td><td><span :class="{inactive: menu.status !== 'ACTIVE' || menu.visible === false}" class="status-pill">{{ menu.status === 'ACTIVE' && menu.visible !== false ? '启用' : '停用' }}</span></td><td><button class="row-action" @click="openEdit(menu)">编辑</button><button class="row-action danger" @click="remove(menu)">删除</button></td>
        </tr></tbody>
      </table>
      <div v-if="!loading && !filteredMenus.length" class="empty-state"><MenuSquare :size="28"/><h3>{{ keyword ? '没有匹配的菜单' : '暂无菜单节点' }}</h3><p>{{ keyword ? '换一个关键词试试。' : '创建菜单，构建企业控制台的信息架构。' }}</p></div>
    </div>
    <div v-if="showEditor" class="modal-backdrop" @click.self="closeEditor"><div class="modal">
      <div class="modal-head"><div><h2>{{ editingId ? '编辑菜单' : '新建菜单' }}</h2><p class="modal-subtitle">页面菜单和按钮权限共用同一棵导航树。</p></div><button class="icon-button" @click="closeEditor"><X :size="18"/></button></div>
      <form class="modal-body" @submit.prevent="save"><div class="form-grid">
        <div class="form-field"><label>菜单名称</label><input v-model.trim="form.name" placeholder="例如 数据看板" required/></div><div class="form-field"><label>类型</label><select v-model="form.menuType"><option value="MENU">页面菜单</option><option value="DIRECTORY">目录</option><option value="BUTTON">操作权限</option></select></div>
        <div class="form-field"><label>父级菜单</label><select v-model="form.parentId"><option value="">顶级节点</option><option v-for="item in parentOptions" :key="item.id" :value="String(item.id)">{{ item.name }}</option></select></div><div class="form-field"><label>排序</label><input v-model.number="form.sortOrder" type="number" min="0" max="9999"/></div>
        <div class="form-field"><label>路径</label><input v-model.trim="form.path" placeholder="例如 /analytics"/></div><div class="form-field"><label>组件</label><input v-model.trim="form.component" placeholder="例如 analytics/index"/></div>
        <div class="form-field"><label>权限标识</label><input v-model.trim="form.permission" placeholder="例如 analytics:view"/></div><div class="form-field"><label>图标名称</label><input v-model.trim="form.icon" placeholder="例如 chart"/></div>
      </div><label class="switch-field"><input v-model="form.visible" type="checkbox"/><span>在导航中显示</span></label><div class="modal-actions"><button class="btn" type="button" @click="closeEditor">取消</button><button class="btn btn-primary" :disabled="saving">{{ saving ? '保存中…' : '保存菜单' }}</button></div></form>
    </div></div>
    <div v-if="toast" class="toast">{{ toast }}</div>
  </section>
</template>

<script lang="ts" setup>
import {computed, onMounted, reactive, ref} from 'vue'
import {Eye, LayoutDashboard, MenuSquare, Plus, RefreshCw, Search, X, Zap} from 'lucide-vue-next'
import {type Menu, systemApi} from '@/api/system'

const menus = ref<Menu[]>([]), keyword = ref(''), loading = ref(false), saving = ref(false), showEditor = ref(false), editingId = ref<number | null>(null), toast = ref('')
const form = reactive({parentId: '', name: '', path: '', component: '', permission: '', menuType: 'MENU', icon: '', sortOrder: 0, visible: true})
const filteredMenus = computed(() => menus.value.filter(item => `${item.name}${item.path || ''}${item.permission || ''}`.toLowerCase().includes(keyword.value.toLowerCase())))
const visibleCount = computed(() => menus.value.filter(item => item.status === 'ACTIVE' && item.visible !== false).length)
const actionCount = computed(() => menus.value.filter(item => item.menuType === 'BUTTON').length)
const parentOptions = computed(() => menus.value.filter(item => item.menuType !== 'BUTTON' && item.id !== editingId.value))
function parentName(id?: number) { return id ? menus.value.find(item => item.id === id)?.name || '未知节点' : '顶级节点' }
function typeLabel(type?: string) { return type === 'MENU' ? '页面菜单' : type === 'DIRECTORY' ? '目录' : type === 'BUTTON' ? '操作权限' : type || '—' }
function resetForm() { Object.assign(form, {parentId: '', name: '', path: '', component: '', permission: '', menuType: 'MENU', icon: '', sortOrder: 0, visible: true}) }
function openCreate() { editingId.value = null; resetForm(); showEditor.value = true }
function openEdit(menu: Menu) { editingId.value = menu.id; Object.assign(form, {parentId: menu.parentId ? String(menu.parentId) : '', name: menu.name, path: menu.path || '', component: menu.component || '', permission: menu.permission || '', menuType: menu.menuType || 'MENU', icon: menu.icon || '', sortOrder: menu.sortOrder || 0, visible: menu.visible !== false}); showEditor.value = true }
function closeEditor() { showEditor.value = false; editingId.value = null; resetForm() }
async function load() { loading.value = true; try { menus.value = await systemApi.listMenus() } catch { notify('菜单加载失败，请检查系统服务') } finally { loading.value = false } }
async function save() { const currentId = editingId.value; saving.value = true; try { const payload = {...form, parentId: form.parentId ? Number(form.parentId) : null}; if (currentId) await systemApi.updateMenu(currentId, payload); else await systemApi.createMenu(payload); closeEditor(); await load(); notify(currentId ? '菜单已更新' : '菜单已创建') } catch { notify('保存失败，请检查菜单配置') } finally { saving.value = false } }
async function remove(menu: Menu) { if (!confirm(`确认删除“${menu.name}”？删除后将进入软删除状态。`)) return; try { await systemApi.deleteMenu(menu.id); await load(); notify('菜单已删除') } catch { notify('删除失败，请先处理子菜单或关联权限') } }
function notify(value: string) { toast.value = value; setTimeout(() => toast.value = '', 2800) }
onMounted(load)
</script>

<style scoped>
.menu-summary { display: flex; gap: 12px; margin-bottom: 18px; }.summary-item { min-width: 150px; padding: 13px 16px; display: flex; align-items: center; gap: 10px; border: 1px solid #e9edf4; border-radius: 12px; background: #fff; box-shadow: 0 7px 18px rgba(27,46,83,.03); }.summary-item > div { display: flex; flex-direction: column; gap: 3px; }.summary-item strong { color: #213050; font-size: 17px; }.summary-item small { color: #95a0b0; font-size: 10px; }.summary-icon { width: 32px; height: 32px; display: grid; place-items: center; border-radius: 9px; }.summary-icon.violet { color: #6978e8; background: #eff0ff; }.summary-icon.mint { color: #35a98f; background: #e8f9f4; }.summary-icon.orange { color: #d59748; background: #fff4e6; }.type-chip { display: flex; align-items: center; gap: 5px; padding: 6px 9px; color: #6877e7; border-radius: 7px; background: #eff0ff; font-size: 10px; }.menu-name { display: flex; align-items: center; gap: 9px; }.menu-square { width: 26px; height: 26px; display: grid; place-items: center; color: #6979e9; border-radius: 7px; background: #eff0ff; }.permission-code { padding: 4px 7px; color: #6877d9; border-radius: 5px; background: #f1f2ff; font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 10px; }.muted { color: #8793a6; } code { color: #76849a; font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 11px; }.row-action { margin-right: 10px; border: 0; color: #6877e7; background: transparent; font-size: 11px; }.row-action.danger { color: #c36a77; }.table-loading { padding: 42px !important; color: #8c98aa !important; text-align: center; }.spin { animation: spin 1s linear infinite; }.modal-subtitle { margin: 5px 0 0; color: #97a2b2; font-size: 11px; }.switch-field { margin-top: 17px; display: inline-flex; align-items: center; gap: 8px; color: #60708b; font-size: 12px; }.switch-field input { accent-color: #6878ef; } @keyframes spin { to { transform: rotate(360deg); } } @media (max-width: 1100px) { .data-table { min-width: 1050px; } .table-card { overflow-x: auto; } }
</style>
