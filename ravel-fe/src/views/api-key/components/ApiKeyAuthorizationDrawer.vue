<template>
  <ConsoleDialog sheet wide title="API 授权" :subtitle="credential.customerName + ' · ' + credential.appKey"
                 :busy="saving" @close="emit('close')">
    <template v-if="loading"><div class="ak-empty"><LoaderCircle class="ak-spin" />正在加载授权目录…</div></template>
    <template v-else-if="selection">
      <div class="ak-grant-head">
        <div class="ak-split">
          <strong>已选 <b>{{selected.size}}</b> / {{selection.quota}} 个接口</strong>
          <span class="ak-muted">套餐配额</span>
        </div>
        <progress :value="selected.size" :max="Math.max(1,selection.quota)" aria-label="已选接口占配额比例" />
        <small v-if="selected.size>=selection.quota" class="ak-warm">已达配额上限，可先取消部分授权或调整套餐。</small>
      </div>
      <div v-if="!credential.userId || credential.status!=='ENABLED'" class="ak-note">
        <Info :size="16"/>可以预先配置授权。客户启用且绑定有效用户后才能调用接口。
      </div>
      <div class="ak-tools">
        <label class="ak-search grow"><Search :size="16"/><input v-model.trim="keyword" type="search"
           aria-label="搜索接口" placeholder="搜索服务、路径、操作或方法" /></label>
        <label class="ak-check"><input v-model="onlySelected" type="checkbox"/>仅已选</label>
      </div>
      <p v-if="!grouped.size" class="ak-empty">{{catalog.length?'没有匹配的接口':'暂无生效路由，请先同步 OpenAPI 文档。'}}</p>
      <section v-for="[name,rows] of grouped" :key="name" class="ak-grant-group">
        <div class="ak-split">
          <strong>{{name}} <span class="ak-muted">{{rows.length}}</span></strong>
          <button class="ak-link" :disabled="saving || !canToggle(rows)" @click="toggleGroup(rows)">
            {{allSelected(rows)?'取消本组':'全选本组'}}
          </button>
        </div>
        <label v-for="row in rows" :key="row.id" class="ak-operation" :class="{chosen:selected.has(row.id)}">
          <input type="checkbox" :checked="selected.has(row.id)" :data-route="row.id" :aria-label="row.method + ' ' + row.path"
                 :disabled="saving || (!selected.has(row.id) && selected.size>=selection.quota)" @change="toggle(row.id)" />
          <span class="ak-method" :data-method="row.method">{{row.method}}</span>
          <div class="grow"><code>{{row.path}}</code><small>{{row.operationId || row.routeCode}}</small></div>
          <SyncBadge :status="row.syncStatus" :error="row.lastError"/>
        </label>
      </section>
    </template>
    <p v-if="error" class="ak-alert error" role="alert">{{error}}</p>
    <template #footer>
      <button v-if="error" class="ak-link ak-push" :disabled="saving" @click="load">重新加载授权</button>
      <span v-else-if="selection" class="ak-muted ak-push">新增 {{added}} · 撤销 {{removed}}</span>
      <button class="ak-btn" :disabled="saving" @click="emit('close')">取消</button>
      <button class="ak-btn primary" data-action="save-grants" :disabled="saving || loading || blocked || !changed"
              @click="selected.size ? save() : confirming = true">{{saving?'正在保存…':'保存授权'}}</button>
    </template>
  </ConsoleDialog>
  <ConfirmDialog v-if="confirming" title="撤销全部接口授权？" label="撤销全部" danger :busy="saving"
      description="同步后此 AppKey 将无法访问任何受管接口。" @cancel="confirming=false" @confirm="save" />
</template>
<script setup lang="ts">
import {computed, onMounted, onUnmounted, ref} from 'vue'
import {Info,LoaderCircle,Search} from 'lucide-vue-next'
import {apiKeyApi, type ApiKeyView, type ApiRouteView, type Authorization} from '@/api/apiKey'
import {failure} from '../presentation'
import ConfirmDialog from './ConfirmDialog.vue'
import ConsoleDialog from './ConsoleDialog.vue'
import SyncBadge from './SyncBadge.vue'

const props = defineProps<{credential:ApiKeyView}>()
const emit = defineEmits<{close:[];saved:[]}>()
const loading = ref(true)
const saving = ref(false)
const confirming = ref(false)
const blocked = ref(true)
const error = ref('')
const catalog = ref<ApiRouteView[]>([])
const selection = ref<Authorization>()
const selected = ref(new Set<number>())
const keyword = ref('')
const onlySelected = ref(false)
let closed = false
const initial = computed(() => new Set(selection.value?.routeIds))
const added = computed(() => [...selected.value].filter(id => !initial.value.has(id)).length)
const removed = computed(() => [...initial.value].filter(id => !selected.value.has(id)).length)
const changed = computed(() => added.value + removed.value > 0)
const grouped = computed(() => {
  const groups = new Map<string,ApiRouteView[]>()
  for (const row of catalog.value) {
    if (onlySelected.value && !selected.value.has(row.id)) continue
    const text = [row.serviceName,row.method,row.path,row.operationId,row.routeCode].join(' ').toLowerCase()
    if (!text.includes(keyword.value.toLowerCase())) continue
    const rows = groups.get(row.serviceName) ?? []
    rows.push(row)
    groups.set(row.serviceName, rows)
  }
  return groups
})
async function load() {
  loading.value = true
  error.value = ''
  blocked.value = true
  selection.value = undefined
  try {
    const current = await apiKeyApi.selection(props.credential.id,props.credential.tenantId)
    const byId = new Map<number,ApiRouteView>()
    let page = 1
    while (!closed) {
      const result = await apiKeyApi.routes({page,size:200,status:'ACTIVE'})
      for (const row of result.items) if (row.status==='ACTIVE') byId.set(row.id,row)
      if (page*200>=result.total || !result.items.length) break
      page++
    }
    if (closed) return
    selection.value = current
    selected.value = new Set(current.routeIds)
    catalog.value = [...byId.values()]
    blocked.value = current.routeIds.some(id => !byId.has(id))
    if (blocked.value) error.value = '授权目录已发生变化。请重新加载后再保存。'
  } catch(e) {error.value = failure(e)}
  finally {loading.value = false}
}
function toggle(id:number) {
  if (selected.value.has(id)) selected.value.delete(id)
  else if (selected.value.size < (selection.value?.quota ?? 0)) selected.value.add(id)
}
const allSelected = (rows:ApiRouteView[]) => rows.every(row => selected.value.has(row.id))
function canToggle(rows:ApiRouteView[]) {
  return allSelected(rows) || selected.value.size + rows.filter(row => !selected.value.has(row.id)).length <= (selection.value?.quota ?? 0)
}
function toggleGroup(rows:ApiRouteView[]) {
  const remove = allSelected(rows)
  for (const row of rows) remove ? selected.value.delete(row.id) : selected.value.add(row.id)
}
async function save() {
  if (!selection.value || blocked.value || saving.value) return
  saving.value = true
  error.value = ''
  try {
    await apiKeyApi.replace(props.credential.id,{tenantId:props.credential.tenantId,
      routeIds:[...selected.value].sort((a,b)=>a-b),expectedVersion:selection.value.version})
    emit('saved')
  } catch(e) {error.value = failure(e); blocked.value = true}
  finally {saving.value = false; confirming.value = false}
}
onMounted(load)
onUnmounted(() => {closed = true})
</script>
