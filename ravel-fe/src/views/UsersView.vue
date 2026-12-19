<template>
  <section>
    <div class="page-heading">
      <div><p class="eyebrow page-eyebrow">IDENTITY DIRECTORY</p>
        <h1>用户管理</h1>
        <p>维护成员身份、组织归属和访问状态。</p></div>
      <button class="btn btn-primary" @click="showCreate = true">
        <Plus :size="15"/>
        新建用户
      </button>
    </div>
    <div class="card table-card">
      <div class="table-toolbar">
        <div class="search-wrap">
          <Search :size="15"/>
          <input v-model="keyword" class="search-input" placeholder="搜索姓名、用户名或邮箱"/></div>
        <div class="toolbar-meta"><span class="status-pill">{{ users.length }} 位成员</span>
          <button class="btn" @click="load">
            <RefreshCw :size="14"/>
            刷新
          </button>
        </div>
      </div>
      <table class="data-table">
        <thead>
        <tr>
          <th>成员</th>
          <th>联系信息</th>
          <th>组织</th>
          <th>状态</th>
          <th>操作</th>
        </tr>
        </thead>
        <tbody>
        <tr v-for="user in filtered" :key="user.id">
          <td>
            <div class="user-cell">
              <div class="user-avatar">{{ user.displayName.slice(0, 1) }}</div>
              <div>
                <div class="table-primary">{{ user.displayName }}</div>
                <div class="table-secondary">@{{ user.username }}</div>
              </div>
            </div>
          </td>
          <td>
            <div>{{ user.email || '—' }}</div>
            <div class="table-secondary">{{ user.phone || '未设置手机号' }}</div>
          </td>
          <td>{{ organizationName(user.orgId) }}</td>
          <td><span :class="{ inactive: user.status !== 'ACTIVE' }" class="status-pill">{{
              user.status === 'ACTIVE' ? '正常' : '已停用'
            }}</span></td>
          <td>
            <button class="row-action" @click="editUser(user)">编辑</button>
            <button class="row-action danger" @click="removeUser(user)">删除</button>
          </td>
        </tr>
        </tbody>
      </table>
      <div v-if="!filtered.length" class="empty-state">
        <UsersRound :size="28"/>
        <h3>暂无成员</h3>
        <p>邀请团队成员加入当前企业空间。</p></div>
    </div>
    <div v-if="showCreate" class="modal-backdrop" @click.self="showCreate=false">
      <div class="modal">
        <div class="modal-head"><h2>{{ editing ? '编辑成员' : '新建成员' }}</h2>
          <button class="icon-button" @click="showCreate=false">
            <X :size="18"/>
          </button>
        </div>
        <form class="modal-body" @submit.prevent="submit">
          <div class="form-grid">
            <div class="form-field"><label>用户名</label><input v-model="form.username" :disabled="Boolean(editing)"
                                                                required/></div>
            <div class="form-field"><label>显示名称</label><input v-model="form.displayName" required/></div>
            <div class="form-field"><label>初始密码</label><input v-model="form.password" :required="!editing"
                                                                  placeholder="至少 8 位字符" type="password"/>
            </div>
            <div class="form-field"><label>状态</label><select v-model="form.status">
              <option value="ACTIVE">正常</option>
              <option value="DISABLED">停用</option>
            </select></div>
            <div class="form-field"><label>邮箱</label><input v-model="form.email" placeholder="name@company.com"
                                                              type="email"/></div>
            <div class="form-field"><label>手机号</label><input v-model="form.phone" placeholder="可选"/></div>
            <div class="form-field full"><label>所属组织</label><select v-model="form.orgId">
              <option value="">暂不归属组织</option>
              <option v-for="org in organizations" :key="org.id" :value="String(org.id)">{{ org.name }}</option>
            </select></div>
          </div>
          <div class="modal-actions">
            <button class="btn" type="button" @click="showCreate=false">取消</button>
            <button class="btn btn-primary">保存成员</button>
          </div>
        </form>
      </div>
    </div>
    <div v-if="toast" class="toast">{{ toast }}</div>
  </section>
</template>
<script lang="ts" setup>
import {computed, onMounted, reactive, ref} from 'vue'
import {Plus, RefreshCw, Search, UsersRound, X} from 'lucide-vue-next'
import {type Organization, systemApi, type User} from '@/api/system'

const users = ref<User[]>([]), organizations = ref<Organization[]>([]), keyword = ref(''), showCreate = ref(false),
    editing = ref<User | null>(null), toast = ref('')
const form = reactive({username: '', displayName: '', password: '', email: '', phone: '', status: 'ACTIVE', orgId: ''})
const filtered = computed(() => users.value.filter(u => `${u.username}${u.displayName}${u.email || ''}`.toLowerCase().includes(keyword.value.toLowerCase())))
const organizationName = (id?: number) => organizations.value.find(o => o.id === id)?.name || '未归属'

async function load() {
  try {
    [users.value, organizations.value] = await Promise.all([systemApi.listUsers(), systemApi.listOrganizations()])
  } catch {
    notify('暂时无法连接系统服务')
  }
}

function editUser(u: User) {
  editing.value = u;
  Object.assign(form, {
    username: u.username,
    displayName: u.displayName,
    password: '',
    email: u.email || '',
    phone: u.phone || '',
    status: u.status,
    orgId: u.orgId ? String(u.orgId) : ''
  });
  showCreate.value = true
}

function reset() {
  Object.assign(form, {username: '', displayName: '', password: '', email: '', phone: '', status: 'ACTIVE', orgId: ''});
  editing.value = null
}

async function submit() {
  try {
    const body = {...form, orgId: form.orgId ? Number(form.orgId) : null};
    if (editing.value) await systemApi.updateUser(editing.value.id, body); else await systemApi.createUser(body);
    showCreate.value = false;
    reset();
    await load();
    notify('成员信息已保存')
  } catch {
    notify('保存失败，请检查输入或权限')
  }
}

async function removeUser(u: User) {
  if (!confirm(`确认删除 ${u.displayName}？`)) return;
  try {
    await systemApi.deleteUser(u.id);
    await load();
    notify('成员已删除')
  } catch {
    notify('删除失败')
  }
}

function notify(v: string) {
  toast.value = v;
  setTimeout(() => toast.value = '', 2600)
}

onMounted(load)
</script>
<style scoped>
.toolbar-meta {
  display: flex;
  align-items: center;
  gap: 13px
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 10px
}

.user-avatar {
  width: 31px;
  height: 31px;
  display: grid;
  place-items: center;
  color: #6575e8;
  border-radius: 9px;
  background: #eef0ff;
  font-size: 12px;
  font-weight: 700
}

.row-action {
  margin-right: 12px;
  border: 0;
  color: #6877e7;
  background: transparent;
  font-size: 11px
}

.row-action.danger {
  color: #c36a77
}
</style>
