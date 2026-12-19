<template>
  <section>
    <div class="page-heading">
      <div><p class="eyebrow page-eyebrow">ACCESS GOVERNANCE</p>
        <h1>角色管理</h1>
        <p>用可读的角色策略控制企业空间的访问边界。</p></div>
      <button class="btn btn-primary" @click="showCreate=true">
        <Plus :size="15"/>
        新建角色
      </button>
    </div>
    <div class="role-layout">
      <div class="card role-list">
        <div class="table-toolbar">
          <div><strong>角色目录</strong>
            <p class="subline">{{ roles.length }} 个角色策略</p></div>
          <Search :size="16" class="muted-icon"/>
        </div>
        <button v-for="role in roles" :key="role.id" :class="{selected: selected?.id===role.id}" class="role-row"
                @click="selectRole(role)"><span class="role-badge"><ShieldCheck :size="16"/></span><span class="role-copy"><b>{{
            role.name
          }}</b><small>{{ role.code }}</small></span>
          <ChevronRight :size="15"/>
        </button>
        <div v-if="!roles.length" class="empty-state">
          <ShieldCheck :size="26"/>
          <h3>还没有角色</h3>
          <p>创建角色以开始配置权限。</p></div>
      </div>
      <div v-if="selected" class="card role-detail">
        <div class="detail-head">
          <div class="detail-icon">
            <ShieldCheck :size="24"/>
          </div>
          <div><p class="eyebrow">ROLE POLICY</p>
            <h2>{{ selected.name }}</h2><span>{{
                selected.code
              }} · {{ selected.status === 'ACTIVE' ? '已启用' : selected.status }}</span></div>
          <button class="btn btn-danger" @click="remove">删除角色</button>
        </div>
        <div class="detail-divider"></div>
        <h3>权限范围</h3>
        <p class="detail-copy">{{ selected.description || '这个角色还没有填写描述。' }}</p>
        <div class="permission-toolbar"><span>{{ selectedPermissionIds.length }} 项已选择</span><button class="btn btn-primary" :disabled="permissionSaving" @click="savePermissions">{{ permissionSaving ? '保存中…' : '保存权限' }}</button></div>
        <div v-if="permissions.length" class="permission-grid">
          <label v-for="permission in permissions" :key="permission.id" class="permission-item" :class="{checked: selectedPermissionIds.includes(permission.id)}">
            <input v-model="selectedPermissionIds" type="checkbox" :value="permission.id"/><span class="permission-check"><Check :size="13"/></span>
            <span><b>{{ permission.permissionCode }}</b><small>{{ permission.resourceCode }} · {{ permission.permissionType }}</small></span>
          </label>
        </div>
        <div v-else class="empty-inline">当前租户还没有权限策略，请先在权限策略页面创建。</div>
      </div>
      <div v-else class="card role-detail empty-detail">
        <ShieldCheck :size="30"/>
        <h3>选择一个角色</h3>
        <p>从左侧角色目录中选择策略，查看其权限边界。</p></div>
    </div>
    <div v-if="showCreate" class="modal-backdrop" @click.self="showCreate=false">
      <div class="modal">
        <div class="modal-head"><h2>新建角色</h2>
          <button class="icon-button" @click="showCreate=false">
            <X :size="18"/>
          </button>
        </div>
        <form class="modal-body" @submit.prevent="submit">
          <div class="form-grid">
            <div class="form-field"><label>角色编码</label><input v-model="form.code" placeholder="例如 CONTENT_EDITOR"
                                                                  required/></div>
            <div class="form-field"><label>角色名称</label><input v-model="form.name" placeholder="例如 内容编辑"
                                                                  required/></div>
            <div class="form-field full"><label>描述</label><textarea v-model="form.description"
                                                                      placeholder="描述这个角色负责的工作范围"></textarea>
            </div>
          </div>
          <div class="modal-actions">
            <button class="btn" type="button" @click="showCreate=false">取消</button>
            <button class="btn btn-primary">创建角色</button>
          </div>
        </form>
      </div>
    </div>
    <div v-if="toast" class="toast">{{ toast }}</div>
  </section>
</template>
<script lang="ts" setup>
import {onMounted, ref} from 'vue'
import {Check, ChevronRight, Plus, Search, ShieldCheck, X} from 'lucide-vue-next'
import {type Permission, type Role, systemApi} from '@/api/system'

const roles = ref<Role[]>([]), selected = ref<Role | null>(null), permissions = ref<Permission[]>([]), selectedPermissionIds = ref<number[]>([]), permissionSaving = ref(false), showCreate = ref(false), toast = ref(''),
    form = ref({code: '', name: '', description: ''})

async function load() {
  try {
    roles.value = await systemApi.listRoles();
    permissions.value = await systemApi.listPermissions();
    selected.value = roles.value[0] || null
    selectedPermissionIds.value = selected.value ? await systemApi.rolePermissionIds(selected.value.id) : []
  } catch {
    notify('暂时无法连接系统服务')
  }
}

async function savePermissions() {
  if (!selected.value) return
  permissionSaving.value = true
  try { await systemApi.assignRolePermissions(selected.value.id, selectedPermissionIds.value); notify('角色权限已保存') } catch { notify('权限保存失败') } finally { permissionSaving.value = false }
}

async function submit() {
  try {
    await systemApi.createRole(form.value);
    showCreate.value = false;
    form.value = {code: '', name: '', description: ''};
    await load();
    notify('角色已创建')
  } catch {
    notify('创建失败，请检查编码是否重复')
  }
}

async function remove() {
  if (!selected.value || !confirm(`确认删除 ${selected.value.name}？`)) return;
  try {
    await systemApi.deleteRole(selected.value.id);
    await load();
    notify('角色已删除')
  } catch {
    notify('删除失败')
  }
}

function notify(v: string) {
  toast.value = v;
  setTimeout(() => toast.value = '', 2600)
}

async function selectRole(role: Role) {
  selected.value = role
  try {
    selectedPermissionIds.value = await systemApi.rolePermissionIds(role.id)
  } catch {
    selectedPermissionIds.value = []
    notify('角色权限读取失败')
  }
}

onMounted(load)
</script>
<style scoped>
.role-layout {
  display: grid;
  grid-template-columns:360px 1fr;
  gap: 15px
}

.role-list {
  padding-bottom: 10px;
  overflow: hidden
}

.subline {
  margin: 5px 0 0;
  color: #9aa5b5;
  font-size: 10px
}

.muted-icon {
  color: #9aa6b7
}

.role-row {
  width: 100%;
  padding: 14px 18px;
  border: 0;
  border-top: 1px solid #f0f2f6;
  display: flex;
  align-items: center;
  gap: 10px;
  color: #93a0b1;
  background: #fff;
  text-align: left
}

.role-row:hover, .role-row.selected {
  background: #fafbff
}

.role-row.selected {
  box-shadow: inset 3px 0 #7180ee
}

.role-badge {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  color: #6877e7;
  border-radius: 10px;
  background: #eff0ff
}

.role-copy {
  display: flex;
  flex-direction: column;
  gap: 4px;
  flex: 1
}

.role-copy b {
  color: #35435e;
  font-size: 12px
}

.role-copy small {
  color: #9ca7b6;
  font-size: 10px
}

.role-detail {
  padding: 27px 31px;
  min-height: 420px
}

.detail-head {
  display: flex;
  align-items: center;
  gap: 14px
}

.detail-icon {
  width: 52px;
  height: 52px;
  display: grid;
  place-items: center;
  color: #6877e7;
  border-radius: 15px;
  background: #eff0ff
}

.detail-head > div:nth-child(2) {
  flex: 1
}

.detail-head h2 {
  margin: 3px 0 5px;
  color: #1d2d4b;
  font-size: 20px;
  letter-spacing: -.04em
}

.detail-head span {
  color: #98a3b2;
  font-size: 11px
}

.detail-head .btn {
  margin-left: auto
}

.detail-divider {
  height: 1px;
  margin: 25px 0 23px;
  background: #edf0f5
}

.role-detail h3 {
  margin: 0;
  color: #2d3c58;
  font-size: 13px
}

.permission-toolbar {
  margin: 15px 0 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #8a97aa;
  font-size: 11px;
}

.permission-item input { position: absolute; opacity: 0; pointer-events: none; }
.permission-item.checked { border-color: #aeb8ff; background: #f6f7ff; }
.permission-item.checked .permission-check { color: #fff; background: #6878ef; }
.empty-inline { padding: 28px 0; color: #9aa5b4; font-size: 12px; }

.detail-copy {
  color: #8c98aa;
  font-size: 12px;
  line-height: 1.7
}

.permission-grid {
  display: grid;
  grid-template-columns:1fr 1fr;
  gap: 11px;
  margin-top: 22px
}

.permission-item {
  display: flex;
  gap: 10px;
  padding: 13px;
  border: 1px solid #edf0f5;
  border-radius: 10px
}

.permission-check {
  width: 23px;
  height: 23px;
  display: grid;
  place-items: center;
  color: #36aa8e;
  border-radius: 7px;
  background: #e9f9f4
}

.permission-item div:last-child {
  display: flex;
  flex-direction: column;
  gap: 5px
}

.permission-item > span:last-child { display: flex; flex-direction: column; gap: 5px; }

.permission-item b {
  color: #4b5b76;
  font-size: 11px
}

.permission-item small {
  color: #9ca7b5;
  font-size: 10px
}

.empty-detail {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #a1adbc
}

.empty-detail h3 {
  margin: 14px 0 6px;
  color: #475670
}

.empty-detail p {
  margin: 0;
  font-size: 12px
}

@media (max-width: 900px) {
  .role-layout {
    grid-template-columns:1fr
  }

  .permission-grid {
    grid-template-columns:1fr
  }
}
</style>
