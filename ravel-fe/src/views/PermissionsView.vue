<template>
  <section class="permission-page">
    <div class="page-heading">
      <div>
        <p class="eyebrow page-eyebrow">ACCESS POLICY STUDIO</p>
        <h1>权限策略</h1>
        <p>统一维护菜单、按钮、接口、数据行和字段脱敏策略。</p>
      </div>
      <n-button type="primary" @click="showCreate = true">新建策略</n-button>
    </div>

    <n-card :bordered="false" class="permission-card">
      <div class="table-toolbar">
        <n-input v-model:value="keyword" clearable placeholder="搜索权限编码、资源或动作" style="max-width: 340px">
          <template #prefix>⌕</template>
        </n-input>
        <n-button quaternary @click="load">刷新</n-button>
      </div>
      <n-data-table :bordered="false" :columns="columns" :data="filtered" :pagination="{ pageSize: 10 }"/>
      <n-empty v-if="!loading && filtered.length === 0" class="empty" description="还没有权限策略"/>
    </n-card>

    <n-modal v-model:show="showCreate" preset="card" style="width: 620px" title="创建权限策略">
      <n-form :model="form" label-placement="top" @submit.prevent="submit">
        <div class="form-grid">
          <n-form-item label="权限编码" path="permissionCode">
            <n-input v-model:value="form.permissionCode" placeholder="例如 customer:read"/>
          </n-form-item>
          <n-form-item label="权限维度" path="permissionType">
            <n-select v-model:value="form.permissionType" :options="typeOptions"/>
          </n-form-item>
          <n-form-item label="资源编码" path="resourceCode">
            <n-input v-model:value="form.resourceCode" placeholder="例如 customer"/>
          </n-form-item>
          <n-form-item label="动作" path="actionCode">
            <n-input v-model:value="form.actionCode" placeholder="read / export / update"/>
          </n-form-item>
        </div>
        <template v-if="form.permissionType === 'ROW'">
          <n-form-item label="行策略模式">
            <n-select v-model:value="form.rowPolicyMode" :options="rowModeOptions"/>
          </n-form-item>
          <n-form-item label="行策略表达式">
            <n-input v-model:value="form.rowPolicyExpression" :autosize="{ minRows: 3, maxRows: 6 }"
                     placeholder="固定 DSL 或只读 WHERE 条件"
                     type="textarea"/>
          </n-form-item>
        </template>
        <template v-if="form.permissionType === 'FIELD'">
          <div class="form-grid">
            <n-form-item label="字段名">
              <n-input v-model:value="form.fieldName" placeholder="例如 phone"/>
            </n-form-item>
            <n-form-item label="脱敏方式">
              <n-select v-model:value="form.fieldMaskStrategy" :options="maskOptions"/>
            </n-form-item>
          </div>
        </template>
        <div class="modal-actions">
          <n-button @click="showCreate = false">取消</n-button>
          <n-button :loading="saving" attr-type="submit" type="primary">保存策略</n-button>
        </div>
      </n-form>
    </n-modal>
  </section>
</template>

<script lang="ts" setup>
import {computed, h, onMounted, reactive, ref} from 'vue'
import {
  type DataTableColumns,
  NButton,
  NCard,
  NDataTable,
  NEmpty,
  NForm,
  NFormItem,
  NInput,
  NModal,
  NSelect,
  NTag,
  useMessage
} from 'naive-ui'
import {type Permission, systemApi} from '@/api/system'

const message = useMessage()
const permissions = ref<Permission[]>([])
const keyword = ref('')
const loading = ref(false)
const saving = ref(false)
const showCreate = ref(false)
const form = reactive({
  permissionCode: '',
  permissionType: 'API',
  resourceCode: '',
  actionCode: '',
  rowPolicyMode: 'DSL',
  rowPolicyExpression: '',
  fieldName: '',
  fieldMaskStrategy: 'MASK'
})
const typeOptions = ['MENU', 'BUTTON', 'API', 'ROW', 'FIELD'].map(value => ({label: value, value}))
const rowModeOptions = [{label: '固定 DSL', value: 'DSL'}, {label: '只读 SQL 谓词', value: 'SQL'}]
const maskOptions = [{label: '掩码', value: 'MASK'}, {label: '哈希', value: 'HASH'}, {
  label: '部分显示',
  value: 'PARTIAL'
}, {label: '完全隐藏', value: 'HIDDEN'}]
const filtered = computed(() => permissions.value.filter(item => `${item.permissionCode}${item.resourceCode}${item.actionCode ?? ''}`.toLowerCase().includes(keyword.value.toLowerCase())))
const columns: DataTableColumns<Permission> = [
  {
    title: '权限编码',
    key: 'permissionCode',
    render: row => h('strong', {class: 'permission-code'}, row.permissionCode)
  },
  {
    title: '维度',
    key: 'permissionType',
    render: row => h(NTag, {
      size: 'small',
      bordered: false,
      type: row.permissionType === 'FIELD' ? 'warning' : row.permissionType === 'ROW' ? 'info' : 'success'
    }, {default: () => row.permissionType})
  },
  {title: '资源', key: 'resourceCode'},
  {title: '动作', key: 'actionCode'},
  {
    title: '策略',
    key: 'policy',
    render: row => row.rowPolicyMode ? `${row.rowPolicyMode} 行策略` : row.fieldMaskStrategy ? `${row.fieldMaskStrategy} 字段脱敏` : '标准访问'
  },
  {
    title: '状态',
    key: 'status',
    render: row => h(NTag, {
      size: 'small',
      bordered: false,
      type: row.status === 'ACTIVE' ? 'success' : 'warning'
    }, {default: () => row.status})
  },
]

async function load() {
  loading.value = true;
  try {
    permissions.value = await systemApi.listPermissions()
  } catch {
    message.error('权限策略加载失败')
  } finally {
    loading.value = false
  }
}

async function submit() {
  saving.value = true;
  try {
    await systemApi.createPermission({...form});
    showCreate.value = false;
    message.success('权限策略已创建');
    await load()
  } catch {
    message.error('保存失败，请检查策略表达式')
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.permission-card {
  margin-top: 22px;
  border: 1px solid #e8edf5;
  border-radius: 16px;
  box-shadow: 0 10px 30px rgba(27, 46, 83, .04);
}

.table-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.permission-code {
  color: #30436d;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 12px;
}

.empty {
  padding: 50px 0;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 18px;
}

@media (max-width: 700px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
