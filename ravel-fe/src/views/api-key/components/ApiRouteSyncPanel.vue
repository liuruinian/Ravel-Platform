<template>
  <ConsoleDialog sheet wide title="同步 API 路由" subtitle="根据 OpenAPI 文档创建或校准 APISIX 路由" :busy="saving" @close="emit('close')">
    <div class="ak-form">
      <label>文档来源
        <select v-model="chosen" :disabled="saving || !sources.length" @change="review">
          <option v-if="sources.length>1" value="">全部已启用来源（{{sources.length}}）</option>
          <option v-for="source in sources" :key="source.sourceCode" :value="source.sourceCode">
            {{source.displayName}} · {{source.sourceCode}}
          </option>
        </select>
      </label>
      <p v-if="!loading && !sources.length && !error" class="ak-note">暂无启用的来源，请先维护 OpenAPI 来源。</p>
      <div v-if="loading || saving" role="status" class="ak-note">
        <LoaderCircle class="ak-spin" :size="17"/>{{saving?'正在校准目录并提交网关任务…':'正在读取文档并计算变更…'}}
      </div>
      <template v-else-if="result">
        <div class="ak-note" :class="{warm:result.failed}" role="status">
          <CircleCheck v-if="!result.failed" :size="17"/><CircleAlert v-else :size="17"/>
          {{result.failed?'有来源同步失败，请检查下方结果。':'已提交网关同步任务，请在路由列表查看投递进度。'}}
        </div>
        <dl class="ak-facts">
          <dt>发现接口</dt><dd>{{result.discovered}}</dd><dt>新增 / 校准</dt><dd>{{result.created}} / {{result.calibrated}}</dd>
          <dt>已跳过</dt><dd>{{result.skipped}}</dd><dt>已撤下</dt><dd>{{result.stale}}</dd><dt>失败来源</dt><dd>{{result.failed}}</dd>
        </dl>
        <div v-for="item in result.sources" :key="item.sourceCode" class="ak-tile">
          <strong>{{item.sourceCode}}</strong>
          <p v-if="item.errorCode" class="ak-danger-text">{{explain(item.errorCode)}}</p>
          <p v-else>新增 {{item.created}} · 校准 {{item.calibrated}} · 撤下 {{item.stale}}</p>
        </div>
      </template>
      <template v-else-if="sources.length">
        <div v-if="preview">
          <div class="ak-split"><h3>变更预览</h3><small>发现 {{preview.discovered}} · 跳过 {{preview.skipped}}</small></div>
          <div class="ak-preview">
            <p v-if="!preview.changes.length" class="ak-muted">本次没有需要投递的路由。</p>
            <div v-for="row in preview.changes" :key="row.routeCode" class="ak-operation">
              <span class="ak-method" :data-method="row.method">{{row.method}}</span><code class="grow">{{row.path}}</code>
              <span :class="row.action==='WITHDRAW'?'ak-danger-text':'ak-muted'">{{actions[row.action]}}</span>
            </div>
          </div>
          <p v-if="withdrawals" class="ak-alert error">将撤下 {{withdrawals}} 条路由，同时撤销这些接口的全部客户授权。</p>
        </div>
        <div v-else-if="!chosen" class="ak-note">将依次同步全部已启用的来源。消失的接口会被撤下，并撤销所有关联授权。选择单个来源可先预览变更。</div>
        <div class="ak-note warm"><ShieldAlert :size="18"/>每条路由将启用 HMAC 和 ACL。启用后未授权的 AppKey 将无法调用对应接口，请确认已完成授权或已通知调用方。</div>
        <label class="ak-check"><input v-model="confirmed" data-action="acknowledge" type="checkbox" />我已确认授权范围或已通知调用方</label>
      </template>
      <p v-if="error" class="ak-alert error" role="alert">{{error}} <button class="ak-link" @click="init">重新加载</button></p>
    </div>
    <template #footer>
      <button class="ak-btn" :disabled="saving" @click="emit('close')">{{result?'完成':'取消'}}</button>
      <button v-if="!result" data-action="sync" class="ak-btn primary" :disabled="!ready" @click="sync">
        <RefreshCw :size="15" :class="{'ak-spin':saving}"/>{{saving?'正在同步…':'确认同步'}}
      </button>
      <button v-else-if="result.failed" class="ak-btn primary" @click="review">重新预览</button>
    </template>
  </ConsoleDialog>
</template>
<script setup lang="ts">
import {computed,onMounted,ref} from 'vue'
import {CircleCheck,CircleAlert,LoaderCircle,RefreshCw,ShieldAlert} from 'lucide-vue-next'
import {apiKeyApi,type OpenApiSource,type Preview,type ApiRouteSyncSummaryView} from '@/api/apiKey'
import {explain,failure} from '../presentation'
import ConsoleDialog from './ConsoleDialog.vue'

const props = defineProps<{sourceCode?:string}>()
const emit = defineEmits<{changed:[];close:[]}>()
const chosen = ref(props.sourceCode || '')
const sources = ref<OpenApiSource[]>([])
const preview = ref<Preview>()
const result = ref<ApiRouteSyncSummaryView>()
const loading = ref(true)
const saving = ref(false)
const error = ref('')
const confirmed = ref(false)
const actions = {CREATE:'新增',CALIBRATE:'校准',WITHDRAW:'撤下'}
const withdrawals = computed(() => preview.value?.changes.filter(row=>row.action==='WITHDRAW').length)
const ready = computed(() => !!sources.value.length && (!chosen.value||!!preview.value) && confirmed.value &&
    !loading.value && !saving.value && !error.value)
let sequence = 0
async function init() {
  loading.value = true
  error.value = ''
  try {
    sources.value = (await apiKeyApi.sources()).filter(s=>s.enabled)
    if (!sources.value.some(s=>s.sourceCode===chosen.value)) chosen.value = sources.value[0]?.sourceCode ?? ''
    await review()
  } catch(e) {error.value = failure(e)}
  finally {loading.value=false}
}
async function review() {
  const token = ++sequence
  confirmed.value = false
  preview.value = undefined
  result.value = undefined
  error.value = ''
  loading.value = !!chosen.value
  if (!chosen.value) return
  try {
    const data = await apiKeyApi.preview(chosen.value)
    if (token===sequence) preview.value=data
  } catch(e) {if (token===sequence) error.value=failure(e)}
  finally {if (token===sequence) loading.value=false}
}
async function sync() {
  if (!ready.value) return
  saving.value = true
  try {
    result.value = await apiKeyApi.sync({sourceCode:chosen.value||undefined,confirmed:true,expectedChecksum:preview.value?.checksum})
    emit('changed')
  } catch(e) {error.value = failure(e)}
  finally {saving.value=false;confirmed.value=false}
}
onMounted(init)
</script>
