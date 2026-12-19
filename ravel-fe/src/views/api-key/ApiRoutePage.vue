<template>
  <section class="ak-page">
    <header class="ak-header">
      <div><h1>API 路由</h1><p>查看可授权的接口目录和每条路由的网关同步状态。</p></div>
      <div class="ak-tools">
        <button v-if="canManage" class="ak-btn" @click="panel='sources'"><BookOpen :size="16" />管理来源</button>
        <button v-if="canManage" class="ak-btn primary" @click="startSync()"><RefreshCw :size="15" />同步 API 路由</button>
        <RouterLink v-else-if="auth.can('api-key:read')" class="ak-btn" to="/api-keys"><KeyRound :size="15"/>API-Key 管理</RouterLink>
      </div>
    </header>
    <div class="ak-policy">
      <div class="ak-metric-icon"><ShieldCheck :size="22"/></div>
      <div class="grow"><strong>HMAC 验签与 ACL 授权</strong>
        <p>仅允许通过验签且已获接口授权的 AppKey 调用。未绑定或身份失效的凭证会被撤销。</p></div>
      <RouterLink v-if="auth.can('api-key:read')" class="ak-link" to="/api-keys">管理授权 <ArrowUpRight :size="15"/></RouterLink>
    </div>
    <section class="ak-card" :aria-busy="loading">
      <div class="ak-bar">
        <div class="ak-tools grow">
          <label class="ak-search"><Search :size="16"/><input v-model="keyword" type="search" aria-label="搜索路由"
                 placeholder="搜索服务、方法、路径或操作" @keyup.enter="search"/></label>
          <label class="ak-select"><SlidersHorizontal :size="15"/>
            <select v-model="status" aria-label="路由状态" @change="search">
              <option value="ALL">全部状态</option><option value="ACTIVE">生效中</option>
              <option value="DISABLED">已禁用</option><option value="STALE">已撤下</option>
            </select><ChevronDown :size="14"/>
          </label>
        </div>
        <div class="ak-tools">
          <button v-if="canRecover" class="ak-link" @click="panel='failures'"><ListRestart :size="15"/>失败任务</button>
          <button class="ak-icon bordered" aria-label="刷新路由" title="刷新路由" :disabled="loading" @click="load()">
            <RefreshCw :size="15" :class="{'ak-spin':loading}"/>
          </button>
        </div>
      </div>
      <div v-if="error" class="ak-alert error ak-inline" role="alert">{{error}} <button class="ak-link" @click="load()">重试</button></div>
      <div v-if="loading && !items.length" class="ak-empty"><LoaderCircle class="ak-spin" />加载路由目录…</div>
      <div v-else-if="!items.length && !error" class="ak-empty">
        <div class="ak-empty-icon"><Waypoints :size="30"/></div>
        <h3>{{keyword || status!=='ALL'?'未找到匹配的路由':'暂无 API 路由'}}</h3>
        <button v-if="keyword || status!=='ALL'" class="ak-link" @click="keyword='';status='ALL';search()">清空筛选</button>
        <template v-else-if="canManage">
          <p>添加 OpenAPI 文档后预览路由，确认 ACL 影响，再将路由同步到网关。</p>
          <button class="ak-link" @click="panel='sources'">管理文档来源 <ArrowRight :size="15"/></button>
        </template>
        <p v-else>平台管理员同步路由后，即可在 API-Key 管理中分配访问权限。</p>
      </div>
      <div v-else-if="items.length" class="ak-table-wrap">
        <table class="ak-table ak-route-table">
          <thead><tr><th>接口</th><th>所属服务</th><th>目录状态</th><th>网关同步</th><th v-if="canManage">操作</th></tr></thead>
          <tbody><tr v-for="row in items" :key="row.id">
            <td data-label="接口" class="ak-identity-cell">
              <div class="ak-identity"><span class="ak-method" :data-method="row.method">{{row.method}}</span>
                <div class="ak-min"><code class="ak-path" :title="row.path">{{row.path}}</code>
                  <small :title="row.routeCode">{{row.operationId || row.routeCode}}</small></div></div>
            </td>
            <td data-label="所属服务"><span class="ak-username" :title="row.serviceName">{{row.serviceName}}</span><small>{{row.sourceCode}}</small></td>
            <td data-label="目录状态"><span class="ak-status" :class="row.status==='ACTIVE'?'ok':'neutral'">{{labels[row.status]}}</span></td>
            <td data-label="网关同步"><SyncBadge :status="row.syncStatus" :error="row.lastError"/></td>
            <td v-if="canManage" data-label="操作"><div class="ak-actions">
              <button class="ak-link" @click="inspect(row)">同步详情</button>
              <button v-if="row.status==='ACTIVE'" class="ak-link danger" @click="selected=row">禁用</button>
              <button v-else-if="row.status==='DISABLED'" class="ak-link secondary" @click="selected=row">重新注册</button>
            </div></td>
          </tr></tbody>
        </table>
      </div>
      <ConsolePager v-if="items.length" :total="total" :size="size" :page="page" :busy="loading" @page="jump"/>
    </section>
    <p v-if="message" class="ak-toast" role="status">{{message}}</p>
    <SourceManager v-if="panel==='sources'" @close="close" @sync="startSync" @changed="load()"/>
    <ApiRouteSyncPanel v-if="panel==='sync'" :source-code="sourceCode" @close="close" @changed="load()"/>
    <GatewaySyncFailuresPanel v-if="panel==='failures'" @close="close" @changed="load()"/>
    <ConsoleDialog v-if="panel==='details'" sheet title="同步详情" :subtitle="inspected?.path" @close="close">
      <div v-if="inspected" class="ak-tile">
        <span>路由编码</span><code>{{inspected.routeCode}}</code>
        <p>版本 {{inspected.version}} · {{labels[inspected.status]}} · {{timeLabel(inspected.lastSyncedAt)}}</p>
      </div>
      <div class="ak-split"><h3>网关目标</h3>
        <button v-if="inspected" class="ak-link" :disabled="inspecting" @click="inspect(inspected)"><RefreshCw :size="14"/>刷新</button>
      </div>
      <p v-if="issue" role="alert" class="ak-alert error">{{issue}}</p>
      <p v-else-if="inspecting">查询投递记录…</p>
      <p v-else-if="!targets.length" class="ak-note">暂无目标记录，请检查平台的 APISIX 开关和目标配置。</p>
      <div v-for="target in targets" :key="target.targetCode" class="ak-tile">
        <div class="ak-split"><strong>{{target.targetCode}}</strong><SyncBadge :status="target.status"/></div>
        <p>尝试 {{target.attemptCount}} 次 · {{timeLabel(target.updatedAt)}}</p>
        <p v-if="target.lastError" class="ak-danger-text">{{explain(target.lastError)}}</p>
      </div>
      <button v-if="canRecover" class="ak-link" @click="panel='failures'">查看失败任务<ArrowRight :size="14" /></button>
    </ConsoleDialog>
    <ConfirmDialog v-if="selected" :title="disabling?'禁用这条路由？':'重新注册路由？'"
      :description="selected.method+' '+selected.path+(disabling?' 将从所有网关撤下，并撤销全部相关 AppKey 的授权。':' 将重新从文档校验并启用 ACL。请确认已通知调用方，旧授权不会恢复。')"
      :label="disabling?'禁用并撤销授权':'确认注册'" :danger="disabling" :error="issue" :busy="saving" @cancel="close" @confirm="change"/>
  </section>
</template>

<script setup lang="ts">
import {ref, computed, watch, onMounted, onBeforeUnmount} from 'vue'
import {
  ArrowRight,ArrowUpRight,BookOpen,ChevronDown,KeyRound,ListRestart,LoaderCircle,RefreshCw,Search,
  ShieldCheck,SlidersHorizontal,Waypoints,
} from 'lucide-vue-next'
import {useAuthStore} from '@/stores/auth'
import {apiKeyApi,type RouteState,type ApiRouteView,type GatewayTarget} from '@/api/apiKey'
import {explain,failure,timeLabel,useFeedback} from './presentation'
import ApiRouteSyncPanel from './components/ApiRouteSyncPanel.vue'
import GatewaySyncFailuresPanel from './components/GatewaySyncFailuresPanel.vue'
import SourceManager from './components/SourceManager.vue'
import ConsoleDialog from './components/ConsoleDialog.vue'
import ConsolePager from './components/ConsolePager.vue'
import ConfirmDialog from './components/ConfirmDialog.vue'
import SyncBadge from './components/SyncBadge.vue'
import './console.css'

const labels = {ACTIVE:'生效中',STALE:'已撤下',DISABLED:'已禁用'}
const auth = useAuthStore()
const canManage = computed(() => auth.isPlatformAdmin && auth.can('api-route:sync'))
const canRecover = computed(() => auth.isPlatformAdmin && auth.can('api-gateway-sync:manage'))
const {message,notify} = useFeedback()
const keyword = ref('')
const status = ref<RouteState|'ALL'>('ALL')
const panel = ref<'sources'|'sync'|'failures'|'details'>()
const sourceCode = ref<string>()
const items = ref<ApiRouteView[]>([])
const targets = ref<GatewayTarget[]>([])
const inspected = ref<ApiRouteView>()
const selected = ref<ApiRouteView>()
const disabling = computed(() => selected.value?.status==='ACTIVE')
const page = ref(1)
const size = 20
const total = ref(0)
const loading = ref(true)
const inspecting = ref(false)
const saving = ref(false)
const error = ref('')
const issue = ref('')
let sequence = 0
let detailRequest = 0
let debounce:ReturnType<typeof setTimeout>
let refresh:ReturnType<typeof setInterval>
async function load(silent=false):Promise<void> {
  const ticket=++sequence
  if (!silent) loading.value = true
  try {
    const data = await apiKeyApi.routes({keyword:keyword.value.trim(),status:status.value,page:page.value,size})
    if (ticket!==sequence) return
    if (page.value>1 && !data.items.length) {page.value=1;return load()}
    total.value=data.total
    items.value=data.items
    error.value=''
  } catch(e) {
    if (ticket===sequence) {error.value=failure(e);items.value=[]}
  } finally {if(ticket===sequence) loading.value=false}
}
function jump(value:number) {page.value=value;void load()}
function search() {clearTimeout(debounce);jump(1)}
watch(keyword,() => {clearTimeout(debounce);debounce=setTimeout(search,280)},{flush:'sync'})
function startSync(code?:string) {sourceCode.value=code;panel.value='sync'}
function close() {
  detailRequest++
  selected.value=undefined
  panel.value=undefined
  inspected.value=undefined
  targets.value=[]
  issue.value=''
}
async function inspect(row:ApiRouteView) {
  const ticket = ++detailRequest
  inspected.value=row
  targets.value=[]
  panel.value='details'
  inspecting.value=true
  issue.value=''
  try {
    const detail=await apiKeyApi.routeStatus(row.id)
    if(ticket===detailRequest) {inspected.value=detail.route;targets.value=detail.targets}
  } catch(e) {if(ticket===detailRequest) issue.value=failure(e)}
  finally {if(ticket===detailRequest) inspecting.value=false}
}
async function change() {
  const row=selected.value
  if(!row || saving.value) return
  saving.value=true
  try {
    if(disabling.value) await apiKeyApi.disableRoute(row.id,row.version)
    else await apiKeyApi.register(row.sourceCode,row.routeCode)
    close()
    notify('目录已更新，等待网关同步')
    await load()
  } catch(e) {issue.value=failure(e)}
  finally {saving.value=false}
}
onMounted(() => {
  void load()
  refresh=setInterval(() => {
    if (!document.hidden && !loading.value && !panel.value && !selected.value &&
        items.value.some(item=>['RUNNING','PENDING','FAILED'].includes(item.syncStatus))) void load(true)
  },8000)
})
onBeforeUnmount(() => {sequence++;detailRequest++;clearTimeout(debounce);clearInterval(refresh)})
</script>
