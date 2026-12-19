<template>
  <section class="ak-page">
    <header class="ak-header">
      <div><h1>API-Key 管理</h1><p>管理客户凭证、用户绑定与接口授权，跟踪网关同步。</p></div>
      <div class="ak-tools">
        <RouterLink v-if="auth.can('api-route:read')" class="ak-btn" to="/api-routes"><Waypoints :size="16"/>API 路由</RouterLink>
        <button v-if="auth.can('api-key:create')" class="ak-btn primary" data-action="create" @click="panel='create'"><Plus :size="17"/>创建 API-Key</button>
      </div>
    </header>
    <div v-if="summary && !summary.gatewayConfigured" class="ak-note warm">
      <CirclePause :size="17"/>APISIX 同步已暂停。启用网关目标后，将继续处理 {{summary.pending}} 个待同步凭证。
    </div>
    <div class="ak-metrics" aria-label="按凭证状态筛选">
      <button v-for="metric in metrics" :key="metric.group" :data-group="metric.group" :class="metric.tone"
              :aria-pressed="group===metric.group" @click="selectGroup(metric.group)">
        <span class="ak-metric-icon"><component :is="metric.icon" :size="20" :stroke-width="1.85" /></span>
        <span><small>{{metric.label}}</small><b>{{metric.count?.toLocaleString() ?? '—'}}</b></span>
      </button>
    </div>
    <section class="ak-card" :aria-busy="loading">
      <div class="ak-bar">
        <div class="ak-tools grow">
          <label class="ak-search"><Search :size="16"/>
            <input v-model="keyword" type="search" placeholder="搜索客户、AppKey 或用户" aria-label="搜索凭证" @keyup.enter="searchNow"/>
          </label>
          <label class="ak-select"><SlidersHorizontal :size="15"/>
            <select v-model="status" aria-label="客户状态" @change="searchNow">
              <option value="ALL">全部状态</option><option value="ENABLED">已启用</option><option value="DISABLED">已禁用</option>
            </select><ChevronDown :size="14"/>
          </label>
        </div>
        <div class="ak-tools">
          <button v-if="canRecover" class="ak-link" @click="panel='failures'"><ListRestart :size="15"/>失败任务</button>
          <button class="ak-icon bordered" title="刷新凭证" aria-label="刷新凭证" :disabled="loading" @click="load()">
            <RefreshCw :size="15" :class="{'ak-spin':loading}"/>
          </button>
        </div>
      </div>
      <div v-if="error" class="ak-alert error ak-inline" role="alert">{{error}}<button class="ak-link" @click="load()">重试</button></div>
      <div v-if="loading && !items.length" class="ak-empty" role="status"><LoaderCircle class="ak-spin"/>正在加载凭证…</div>
      <div v-else-if="!items.length && !error" class="ak-empty">
        <div class="ak-empty-icon"><KeyRound :size="30" :stroke-width="1.6"/></div>
        <h3>{{filtered ? '未找到匹配的凭证' : '暂无 API-Key'}}</h3>
        <p>{{filtered?'调整搜索内容或筛选条件后重试。':'创建客户凭证，绑定用户后按需分配接口访问权限。'}}</p>
        <button v-if="filtered" class="ak-btn" @click="reset">清空筛选</button>
        <button v-else-if="auth.can('api-key:create')" class="ak-link" @click="panel='create'"><Plus :size="15"/>创建首个凭证</button>
      </div>
      <div v-else-if="items.length" class="ak-table-wrap">
        <table class="ak-table ak-key-table">
          <thead><tr><th>客户 / AppKey</th><th>绑定用户</th><th>授权接口</th><th>访问状态</th><th>网关同步</th><th>操作</th></tr></thead>
          <tbody><tr v-for="key in items" :key="key.id">
            <td data-label="客户" class="ak-identity-cell">
              <div class="ak-identity">
                <span class="ak-avatar" :data-tone="key.id%4">{{key.customerName.slice(0,1).toUpperCase()}}</span>
                <div class="ak-min"><button class="ak-customer" :title="key.customerName" @click="details(key)">{{key.customerName}}</button>
                  <div class="ak-code-line"><code :title="key.appKey">{{key.appKey}}</code>
                    <button class="ak-icon tiny" title="复制 AppKey" :aria-label="'复制 '+key.appKey" @click="copyKey(key.appKey)"><Copy :size="13"/></button>
                  </div>
                </div>
              </div>
            </td>
            <td data-label="绑定用户">
              <span v-if="key.userId" class="ak-username" :title="key.username || undefined">{{key.username || '用户不可用'}}</span>
              <button v-else-if="auth.can('api-key:bind') && key.status==='ENABLED'" class="ak-link" @click="open('bind',key)"><UserRoundPlus :size="14"/>绑定用户</button>
              <span v-else class="ak-muted">未绑定</span>
            </td>
            <td data-label="授权接口"><strong class="ak-number">{{key.authorizedRouteCount}}</strong> <span class="ak-muted">个</span></td>
            <td data-label="访问状态"><span class="ak-status" :class="accessTone(key)">
              {{accessLabel(key)}}
            </span></td>
            <td data-label="网关同步"><SyncBadge :status="key.syncStatus" :error="key.lastError"/></td>
            <td data-label="操作">
              <div class="ak-actions">
                <button v-if="canAuthorize" class="ak-link" @click="open('authorize',key)">API 授权</button>
                <button class="ak-link secondary" data-action="details" :disabled="opening" @click="details(key)">详情<ChevronRight :size="14"/></button>
              </div>
            </td>
          </tr></tbody>
        </table>
      </div>
      <ConsolePager v-if="items.length" :total="total" :size="size" :page="page" :busy="loading" @page="jump"/>
    </section>
    <p class="ak-footnote"><ShieldCheck :size="15"/>授权数量来自本地配置。变更需同步到所有网关，实际生效时间受网关刷新影响。</p>
    <p v-if="message" class="ak-toast" role="status">{{message}}</p>

    <ApiKeyEditorDrawer v-if="panel==='create' || panel==='edit'" :credential="panel==='edit'?selected:undefined"
            :tenant="auth.tenantId" :issued="onIssued" @issuing="issuing=$event" @saved="saved" @close="close" />
    <KeyDetailsDrawer v-if="panel==='details' && selected" :credential="selected" @close="close" @action="action"/>
    <ApiKeyAuthorizationDrawer v-if="panel==='authorize' && selected" :credential="selected" @saved="saved" @close="close"/>
    <UserBindingDialog v-if="panel==='bind' && selected" :credential="selected" @saved="saved" @close="close"/>
    <ConfirmDialog v-if="confirmation" v-bind="confirmation" :error="operationError" :busy="saving"
            @cancel="cancelAction" @confirm="confirmAction"/>
    <SecretDialog v-if="issued" :value="issued" :rotated="rotated" @close="forget"/>
    <GatewaySyncFailuresPanel v-if="panel==='failures' && canRecover" @close="close" @changed="load()"/>
  </section>
</template>

<script setup lang="ts">
import {computed,onMounted,onBeforeUnmount,ref,shallowRef,watch} from 'vue'
import {onBeforeRouteLeave} from 'vue-router'
import {
  ChevronDown,ChevronRight,CircleAlert,CirclePause,Clock3,Copy,KeyRound,ListRestart,LoaderCircle,Plus,
  RefreshCw,Search,ShieldCheck,SlidersHorizontal,UserRoundCheck,UserRoundPlus,Waypoints,
} from 'lucide-vue-next'
import {useAuthStore} from '@/stores/auth'
import {apiKeyApi, type ApiKeySummary, type ApiKeyCreatedView, type ApiKeyView, type Group, type KeyState} from '@/api/apiKey'
import {accessLabel,failure,useFeedback,versionOf} from './presentation'
import ApiKeyEditorDrawer from './components/ApiKeyEditorDrawer.vue'
import ApiKeyAuthorizationDrawer from './components/ApiKeyAuthorizationDrawer.vue'
import KeyDetailsDrawer from './components/KeyDetailsDrawer.vue'
import UserBindingDialog from './components/UserBindingDialog.vue'
import SecretDialog from './components/SecretDialog.vue'
import SyncBadge from './components/SyncBadge.vue'
import ConsolePager from './components/ConsolePager.vue'
import ConfirmDialog from './components/ConfirmDialog.vue'
import GatewaySyncFailuresPanel from './components/GatewaySyncFailuresPanel.vue'
import './console.css'

const auth = useAuthStore()
const {message,notify} = useFeedback()
const canRecover = computed(() => auth.isPlatformAdmin && auth.can('api-gateway-sync:manage'))
const canAuthorize = computed(() => auth.can('api-key:authorize') && auth.can('api-route:read'))
const summary = ref<ApiKeySummary>()
const keyword = ref('')
const status = ref<KeyState>('ALL')
const group = ref<Group>('ALL')
const filtered = computed(() => status.value!=='ALL' || group.value!=='ALL' || !!keyword.value.trim())
const page = ref(1)
const size = 20
const total = ref(0)
const items = ref<ApiKeyView[]>([])
const selected = ref<ApiKeyView>()
const loading = ref(true)
const opening = ref(false)
const error = ref('')
const metrics = computed(() => [
  {group:'ALL' as const,label:'全部凭证',count:summary.value?.total,icon:KeyRound,tone:'info'},
  {group:'BOUND' as const,label:'已绑定用户',count:summary.value?.bound,icon:UserRoundCheck,tone:'ok'},
  {group:'PENDING' as const,label:'待同步',count:summary.value?.pending,icon:Clock3,tone:'pending'},
  {group:'FAILED' as const,label:'同步异常',count:summary.value?.failed,icon:CircleAlert,tone:'error'},
])
function accessTone(key:ApiKeyView) {
  if (key.effectiveAccessReason==='AUTHORIZED') return key.syncStatus==='SUCCEEDED' ? 'ok' : 'neutral'
  return ['UNBOUND','NO_GRANTS'].includes(key.effectiveAccessReason) ? 'neutral' : 'error'
}
let sequence = 0
let disposed = false
let debounce:ReturnType<typeof setTimeout>
let refresh:ReturnType<typeof setInterval>
async function load(silent=false) {
  const request = ++sequence
  const tenantId = auth.tenantId
  if (!silent) loading.value = true
  try {
    const [result,metrics] = await Promise.all([
      apiKeyApi.page({tenantId,group:group.value,keyword:keyword.value.trim(),status:status.value,page:page.value,size}),
      apiKeyApi.summary(tenantId),
    ])
    if (request!==sequence || tenantId!==auth.tenantId || disposed) return
    if (!result.items.length && page.value>1) {page.value = 1; return load()}
    items.value = result.items
    total.value = result.total
    summary.value = metrics
    error.value = ''
  } catch(e) {
    if (request===sequence) {error.value = failure(e); items.value = []; summary.value = undefined}
  } finally {if (request===sequence) loading.value = false}
}
function jump(value:number) { page.value = value; void load() }
function searchNow() { clearTimeout(debounce); jump(1) }
function selectGroup(value:Group) {group.value=value;searchNow()}
function reset() {keyword.value='';status.value='ALL';selectGroup('ALL')}
watch(keyword,() => {clearTimeout(debounce);debounce=setTimeout(searchNow,280)}, {flush:'sync'})
async function copyKey(value:string) {
  try {await navigator.clipboard.writeText(value);notify('已复制 AppKey')}
  catch {notify('剪贴板不可用，请手动复制 AppKey')}
}

type Panel = 'create'|'edit'|'bind'|'authorize'|'details'|'failures'
type Operation = 'unbind'|'rotate'|'enable'|'disable'|'remove'
const panel = ref<Panel>()
const operation = ref<Operation>()
const saving = ref(false)
const operationError = ref('')
const issued = shallowRef<ApiKeyCreatedView>()
const rotated = ref(false)
const issuing = ref(false)
const protectSecret = computed(() => issuing.value || (saving.value && operation.value==='rotate') || !!issued.value)
// Keep a one-time response visible until the operator acknowledges it. Session expiry always wins.
onBeforeRouteLeave(to => to.name==='login' || !protectSecret.value)
function beforeUnload(event:BeforeUnloadEvent) {
  event.preventDefault()
  event.returnValue = true
}
watch(protectSecret,active => {
  if (active) window.addEventListener('beforeunload',beforeUnload)
  else window.removeEventListener('beforeunload',beforeUnload)
}, {flush:'sync'})
onBeforeUnmount(() => window.removeEventListener('beforeunload',beforeUnload))
function forget() {issued.value = undefined; rotated.value = false}
function cancelAction() {operation.value = undefined; operationError.value = ''}
function close() {panel.value = undefined; selected.value = undefined; cancelAction()}
function open(type:Panel,key:ApiKeyView) {selected.value = key; panel.value = type}
async function details(key:ApiKeyView) {
  if (opening.value) return
  opening.value = true
  try {
    const current = await apiKeyApi.detail(key.id,key.tenantId)
    if (!disposed && current.tenantId===auth.tenantId && !panel.value) open('details', current)
  } catch(e) {notify(failure(e))}
  finally {opening.value = false}
}
function saved() {close();notify('已保存，等待网关同步');void load()}
function onIssued(value:ApiKeyCreatedView) {
  if (disposed || value.apiKey.tenantId!==auth.tenantId) return
  rotated.value = operation.value==='rotate'
  close()
  issued.value = value
  void load()
}
function action(type:'edit'|'authorize'|'bind'|Operation) {
  if (type==='edit'||type==='authorize'||type==='bind') panel.value = type
  else operation.value = type
}
const confirmation = computed(() => {
  const key = selected.value?.appKey
  if (!operation.value) return undefined
  return {
    rotate:{title:'轮换 Secret？',description:key+' 的所有网关凭证将同步更新。请准备好切换调用方的密钥，旧 Secret 会失效。',label:'确认轮换'},
    disable:{title:'禁用客户？',description:'将撤销 '+key+' 的网关凭证，保留绑定关系和授权记录。',label:'确认禁用',danger:true},
    enable:{title:'启用客户？',description:'启用后将按当前用户、订阅和接口授权重新同步 '+key+'。',label:'确认启用'},
    unbind:{title:'解除用户绑定？',description:'解除绑定后将撤销 '+key+' 的网关凭证，接口授权配置会保留。',label:'确认解绑',danger:true},
    remove:{title:'删除 API-Key？',description:'将撤销全部授权并删除 '+key+'。此 AppKey 不可再次使用。',label:'确认删除',danger:true},
  }[operation.value]
})
async function confirmAction() {
  const key = selected.value
  const type = operation.value
  if (!key || !type || saving.value) return
  saving.value = true
  try {
    if (type==='rotate') onIssued(await apiKeyApi.rotate(key.id,versionOf(key)))
    else {await apiKeyApi[type](key.id,versionOf(key));saved()}
  } catch(e) {operationError.value = failure(e)}
  finally {saving.value = false}
}
onMounted(() => {
  void load()
  refresh = setInterval(() => {
    if (!document.hidden && !panel.value && !issued.value && !loading.value && summary.value?.gatewayConfigured && (summary.value.pending || items.value.some(k=>k.syncStatus==='FAILED'))) void load(true)
  },6000)
})
watch(() => auth.tenantId, () => {
  sequence++
  close()
  forget()
  items.value = []
  summary.value = undefined
  reset()
})
onBeforeUnmount(() => {disposed = true;sequence++;clearTimeout(debounce);clearInterval(refresh);forget()})
</script>
