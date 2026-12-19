<template>
  <section>
    <div class="page-heading">
      <div><p class="eyebrow page-eyebrow">TENANT DIRECTORY</p>
        <h1>企业管理</h1>
        <p>统一管理企业空间、状态与订阅关系。</p></div>
      <div class="heading-actions">
        <button class="btn btn-primary" @click="showCreate = true">
          <Plus :size="15"/>
          新建企业
        </button>
      </div>
    </div>
    <div class="tenant-summary">
      <div class="summary-chip"><span class="summary-dot violet"></span>
        <div><b>{{ tenants.length }}</b><small>企业总数</small></div>
      </div>
      <div class="summary-chip"><span class="summary-dot mint"></span>
        <div><b>{{ activeCount }}</b><small>运行中</small></div>
      </div>
      <div class="summary-chip"><span class="summary-dot orange"></span>
        <div><b>{{ tenants.length - activeCount }}</b><small>待关注</small></div>
      </div>
    </div>
    <div class="card table-card">
      <div class="table-toolbar">
        <div class="search-wrap">
          <Search :size="15"/>
          <input v-model="keyword" class="search-input" placeholder="搜索企业名称或标识"/></div>
        <button class="btn" @click="load">
          <RefreshCw :size="14"/>
          刷新
        </button>
      </div>
      <table class="data-table">
        <thead>
        <tr>
          <th>企业空间</th>
          <th>标识</th>
          <th>状态</th>
          <th>隔离模式</th>
          <th>创建时间</th>
          <th>操作</th>
        </tr>
        </thead>
        <tbody>
        <tr v-for="tenant in filtered" :key="tenant.id">
          <td>
            <div class="table-primary">{{ tenant.name }}</div>
            <div class="table-secondary">Enterprise workspace</div>
          </td>
          <td><code>{{ tenant.id }}</code></td>
          <td><span :class="{ inactive: tenant.status !== 'ACTIVE' }" class="status-pill">{{
              tenant.status === 'ACTIVE' ? '运行中' : tenant.status
            }}</span></td>
          <td>{{ tenant.isolationMode || 'SHARED_SCHEMA' }}</td>
          <td>{{ formatDate(tenant.createdAt) }}</td>
          <td>
            <button class="row-action" @click="openRename(tenant)">编辑</button>
            <button v-if="tenant.status === 'ACTIVE'" class="row-action warning" title="暂停租户" @click="changeStatus(tenant, 'suspend')"><PauseCircle :size="14"/></button>
            <button v-else-if="tenant.status === 'SUSPENDED'" class="row-action" title="恢复租户" @click="changeStatus(tenant, 'activate')"><PlayCircle :size="14"/></button>
            <button v-if="tenant.status !== 'DELETED'" class="row-action danger" title="软删除租户" @click="removeTenant(tenant)"><Trash2 :size="14"/></button>
          </td>
        </tr>
        </tbody>
      </table>
      <div v-if="!filtered.length" class="empty-state">
        <Building2 :size="28"/>
        <h3>还没有企业空间</h3>
        <p>创建第一个企业空间，开始组织你的 SaaS 业务。</p></div>
    </div>
    <div v-if="showCreate || renameTarget" class="modal-backdrop" @click.self="close">
      <div class="modal">
        <div class="modal-head"><h2>{{ renameTarget ? '编辑企业名称' : '创建企业空间' }}</h2>
          <button class="icon-button" @click="close">
            <X :size="18"/>
          </button>
        </div>
        <form class="modal-body" @submit.prevent="submit">
          <div class="form-grid">
            <div v-if="!renameTarget" class="form-field full"><label>企业标识</label><input v-model="form.tenantId"
                                                                                            maxlength="64"
                                                                                            placeholder="例如 acme"
                                                                                            required/>
            </div>
            <div v-if="!renameTarget" class="form-field"><label>隔离模式</label><select v-model="form.isolationMode"><option value="SHARED_SCHEMA">共享库共享字段</option><option value="DEDICATED_DATABASE">一租户一库</option><option value="HYBRID">混合模式</option></select></div>
            <div class="form-field" :class="{full: !!renameTarget}"><label>企业名称</label><input v-model="form.name" maxlength="128"
                                                                       placeholder="例如 Acme 科技"
                                                                       required/></div>
          </div>
          <div class="modal-actions">
            <button class="btn" type="button" @click="close">取消</button>
            <button class="btn btn-primary">保存</button>
          </div>
        </form>
      </div>
    </div>
    <div v-if="toast" class="toast">{{ toast }}</div>
  </section>
</template>
<script lang="ts" setup>
import {computed, onMounted, reactive, ref} from 'vue'
import {Building2, PauseCircle, PlayCircle, Plus, RefreshCw, Search, Trash2, X} from 'lucide-vue-next'
import {systemApi, type Tenant} from '@/api/system'

const tenants = ref<Tenant[]>([]);
const keyword = ref('');
const showCreate = ref(false);
const renameTarget = ref<Tenant | null>(null);
const toast = ref('');
const form = reactive({tenantId: '', name: '', isolationMode: 'SHARED_SCHEMA'})
const filtered = computed(() => tenants.value.filter(item => `${item.id}${item.name}`.toLowerCase().includes(keyword.value.toLowerCase())))
const activeCount = computed(() => tenants.value.filter(t => t.status === 'ACTIVE').length)

function formatDate(value: string) {
  return value ? new Date(value).toLocaleDateString('zh-CN') : '—'
}

async function load() {
  try {
    tenants.value = await systemApi.listTenants()
  } catch {
    toast.value = '暂时无法连接系统服务';
    setTimeout(() => toast.value = '', 2800)
  }
}

function openRename(item: Tenant) {
  renameTarget.value = item;
  form.name = item.name
}

function close() {
  showCreate.value = false;
  renameTarget.value = null;
  form.tenantId = '';
  form.name = '';
  form.isolationMode = 'SHARED_SCHEMA'
}

async function submit() {
  try {
    if (renameTarget.value) await systemApi.renameTenant(renameTarget.value.id, {name: form.name}); else await systemApi.createTenant({
      tenantId: form.tenantId,
      name: form.name,
      isolationMode: form.isolationMode
    });
    close();
    await load();
    toast.value = '企业信息已保存';
    setTimeout(() => toast.value = '', 2400)
  } catch {
    toast.value = '保存失败，请检查输入或权限';
    setTimeout(() => toast.value = '', 2800)
  }
}

async function changeStatus(tenant: Tenant, action: 'suspend' | 'activate') {
  try {
    if (action === 'suspend') await systemApi.suspendTenant(tenant.id); else await systemApi.activateTenant(tenant.id)
    await load()
    notify(action === 'suspend' ? '租户已暂停，登录、读取和写入均已禁止' : '租户已恢复运行')
  } catch { notify('状态变更失败，请检查租户状态') }
}

async function removeTenant(tenant: Tenant) {
  if (!confirm(`确认软删除“${tenant.name}”？数据会按保留策略清理。`)) return
  try { await systemApi.deleteTenant(tenant.id); await load(); notify('租户已进入软删除状态') } catch { notify('删除失败') }
}

function notify(value: string) { toast.value = value; setTimeout(() => toast.value = '', 2800) }

onMounted(load)
</script>
<style scoped>
.tenant-summary {
  display: flex;
  gap: 12px;
  margin-bottom: 18px
}

.summary-chip {
  min-width: 150px;
  padding: 13px 17px;
  display: flex;
  align-items: center;
  gap: 10px;
  border: 1px solid #e9edf4;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 7px 18px rgba(27, 46, 83, .03)
}

.summary-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%
}

.summary-dot.violet {
  background: #7480ff;
  box-shadow: 0 0 0 5px #eff0ff
}

.summary-dot.mint {
  background: #41bea0;
  box-shadow: 0 0 0 5px #e8f9f4
}

.summary-dot.orange {
  background: #e5a258;
  box-shadow: 0 0 0 5px #fff4e6
}

.summary-chip div {
  display: flex;
  flex-direction: column;
  gap: 3px
}

.summary-chip b {
  color: #213050;
  font-size: 16px
}

.summary-chip small {
  color: #95a0b0;
  font-size: 10px
}

.row-action {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border: 0;
  color: #6575e8;
  background: transparent;
  font-size: 11px
}

.row-action.warning { color: #bd8a3d; }
.row-action.danger { color: #c36a77; }

code {
  color: #75839a;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 11px
}
</style>
