<template>
  <section>
    <div class="page-heading">
      <div><p class="eyebrow page-eyebrow">ORGANIZATION MAP</p>
        <h1>组织架构</h1>
        <p>以组织结构承载成员归属和企业协作边界。</p></div>
      <button class="btn btn-primary" @click="showCreate=true">
        <Plus :size="15"/>
        新建组织
      </button>
    </div>
    <div class="org-layout">
      <div class="card org-tree">
        <div class="card-title-row">
          <div><h3>组织结构</h3>
            <p>当前企业空间</p></div>
          <button class="icon-button light" @click="load">
            <RefreshCw :size="15"/>
          </button>
        </div>
        <div class="tree-root">
          <div class="tree-node root-node">
            <Building2 :size="16"/>
            <strong>{{ tenantName }}</strong><span>{{ organizations.length }} 个组织</span></div>
          <div v-for="org in organizations" :key="org.id" class="tree-node child-node"><span class="tree-line"></span>
            <div class="org-dot">
              <FolderTree :size="14"/>
            </div>
            <div><strong>{{ org.name }}</strong><small>{{ org.status === 'ACTIVE' ? '运行中' : '已停用' }} · 顺序
              {{ org.sortOrder }}</small></div>
            <button class="more-button" title="删除组织" @click="remove(org.id)">•••</button>
          </div>
        </div>
      </div>
      <div class="card org-insight">
        <div class="card-title-row">
          <div><h3>组织洞察</h3>
            <p>成员分布</p></div>
          <BarChart3 :size="18" class="insight-icon"/>
        </div>
        <div class="insight-number">{{ organizations.length }}<small> 个组织单元</small></div>
        <div class="insight-row"><span class="insight-bar"><i style="width:72%"></i></span><span>总部</span><b>72%</b>
        </div>
        <div class="insight-row"><span class="insight-bar mint"><i
            style="width:46%"></i></span><span>产品与研发</span><b>46%</b></div>
        <div class="insight-row"><span class="insight-bar orange"><i
            style="width:31%"></i></span><span>市场与销售</span><b>31%</b></div>
      </div>
    </div>
    <div class="card table-card org-table">
      <div class="table-toolbar"><strong>组织列表</strong>
        <button class="btn" @click="load">
          <RefreshCw :size="14"/>
          刷新
        </button>
      </div>
      <table class="data-table">
        <thead>
        <tr>
          <th>组织名称</th>
          <th>上级组织</th>
          <th>状态</th>
          <th>排序</th>
          <th>操作</th>
        </tr>
        </thead>
        <tbody>
        <tr v-for="org in organizations" :key="org.id">
          <td class="table-primary">{{ org.name }}</td>
          <td>{{ organizations.find(p => p.id === org.parentId)?.name || '根组织' }}</td>
          <td><span class="status-pill">运行中</span></td>
          <td>{{ org.sortOrder }}</td>
          <td>
            <button class="row-action danger" @click="remove(org.id)">删除</button>
          </td>
        </tr>
        </tbody>
      </table>
    </div>
    <div v-if="showCreate" class="modal-backdrop" @click.self="showCreate=false">
      <div class="modal">
        <div class="modal-head"><h2>新建组织</h2>
          <button class="icon-button" @click="showCreate=false">
            <X :size="18"/>
          </button>
        </div>
        <form class="modal-body" @submit.prevent="submit">
          <div class="form-grid">
            <div class="form-field full"><label>组织名称</label><input v-model="form.name" placeholder="例如 产品与研发"
                                                                       required/></div>
            <div class="form-field"><label>上级组织</label><select v-model="form.parentId">
              <option value="">根组织</option>
              <option v-for="org in organizations" :key="org.id" :value="String(org.id)">{{ org.name }}</option>
            </select></div>
            <div class="form-field"><label>排序</label><input v-model.number="form.sortOrder" min="0" type="number"/>
            </div>
          </div>
          <div class="modal-actions">
            <button class="btn" type="button" @click="showCreate=false">取消</button>
            <button class="btn btn-primary">保存组织</button>
          </div>
        </form>
      </div>
    </div>
    <div v-if="toast" class="toast">{{ toast }}</div>
  </section>
</template>
<script lang="ts" setup>
import {onMounted, reactive, ref} from 'vue'
import {BarChart3, Building2, FolderTree, Plus, RefreshCw, X} from 'lucide-vue-next'
import {type Organization, systemApi} from '@/api/system'
import {useAuthStore} from '@/stores/auth'

const auth = useAuthStore(), tenantName = auth.tenantId, organizations = ref<Organization[]>([]),
    showCreate = ref(false), toast = ref(''), form = reactive({name: '', parentId: '', sortOrder: 0})

async function load() {
  try {
    organizations.value = await systemApi.listOrganizations()
  } catch {
    notify('暂时无法连接系统服务')
  }
}

async function submit() {
  try {
    await systemApi.createOrganization({
      name: form.name,
      parentId: form.parentId ? Number(form.parentId) : null,
      sortOrder: form.sortOrder
    });
    showCreate.value = false;
    Object.assign(form, {name: '', parentId: '', sortOrder: 0});
    await load();
    notify('组织已创建')
  } catch {
    notify('创建失败')
  }
}

async function remove(id: number) {
  if (!confirm('确认删除这个组织？')) return;
  try {
    await systemApi.deleteOrganization(id)
    await load()
    notify('组织已删除')
  } catch {
    notify('删除失败，请先迁移组织成员')
  }
}

function notify(v: string) {
  toast.value = v;
  setTimeout(() => toast.value = '', 2600)
}

onMounted(load)
</script>
<style scoped>
.org-layout {
  display: grid;
  grid-template-columns:1.45fr 1fr;
  gap: 15px;
  margin-bottom: 18px
}

.org-tree, .org-insight {
  padding: 20px 22px;
  min-height: 318px
}

.light {
  color: #8b98ad
}

.tree-root {
  margin-top: 20px
}

.tree-node {
  display: flex;
  align-items: center;
  gap: 10px;
  position: relative
}

.root-node {
  padding: 12px;
  color: #fff;
  border-radius: 10px;
  background: linear-gradient(110deg, #5265d9, #6c7bf2)
}

.root-node span {
  margin-left: auto;
  color: #c7d2f6;
  font-size: 10px
}

.child-node {
  min-height: 62px;
  padding-left: 28px;
  border-bottom: 1px solid #f0f2f6
}

.child-node .tree-line {
  position: absolute;
  left: 13px;
  top: -10px;
  width: 1px;
  height: 72px;
  background: #d9deeb
}

.org-dot {
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  color: #6d7ae6;
  border-radius: 9px;
  background: #eef0ff
}

.child-node div:not(.org-dot) {
  display: flex;
  flex-direction: column;
  gap: 4px
}

.child-node small {
  color: #9da8b7;
  font-size: 10px
}

.more-button {
  margin-left: auto;
  border: 0;
  color: #9da8b7;
  background: transparent;
  letter-spacing: 2px
}

.insight-icon {
  color: #6d7ae7
}

.insight-number {
  margin-top: 26px;
  color: #1f2e4c;
  font-size: 34px;
  font-weight: 700;
  letter-spacing: -.06em
}

.insight-number small {
  color: #929eaf;
  font-size: 11px;
  font-weight: 400;
  letter-spacing: 0
}

.insight-row {
  display: flex;
  align-items: center;
  gap: 9px;
  margin-top: 21px;
  color: #7b899f;
  font-size: 10px
}

.insight-row b {
  margin-left: auto;
  color: #4e5f7a
}

.insight-bar {
  width: 82px;
  height: 5px;
  overflow: hidden;
  border-radius: 5px;
  background: #edf0f6
}

.insight-bar i {
  display: block;
  height: 100%;
  border-radius: 5px;
  background: #7280f2
}

.insight-bar.mint i {
  background: #4ac2a3
}

.insight-bar.orange i {
  background: #e8ac5f
}

.org-table {
  overflow: hidden
}

.row-action {
  border: 0;
  background: transparent;
  font-size: 11px
}

.danger {
  color: #c56e7b
}

@media (max-width: 900px) {
  .org-layout {
    grid-template-columns:1fr
  }
}
</style>
