<template>
  <ConsoleDialog sheet wide title="OpenAPI 来源" subtitle="只有已启用的来源会参与同步，停用来源不会撤下现有路由。" :busy="saving" @close="$emit('close')">
    <div v-if="!form" class="ak-split">
      <span class="ak-muted">共 {{items.length}} 个来源</span>
      <button class="ak-btn primary" @click="edit()"><Plus :size="15"/>添加来源</button>
    </div>
    <div v-if="form" class="ak-form">
      <h3>{{current?'编辑来源':'添加来源'}}</h3>
      <div class="ak-two">
        <label>来源名称 <em>*</em><input v-model.trim="form.displayName" maxlength="256" placeholder="订单服务" /></label>
        <label>来源编码 <em>*</em><input v-model.trim="code" maxlength="128" :readonly="!!current" placeholder="orders" /></label>
      </div>
      <label>服务名称 <em>*</em><input v-model.trim="form.serviceName" maxlength="128" placeholder="orders-service" />
        <small>授权目录会按此名称分组。</small></label>
      <label>OpenAPI 文档地址 <em>*</em><input v-model.trim="form.documentUrl" type="url" maxlength="1024"
             autocomplete="off" placeholder="https://docs.example.com/orders/openapi.json" />
        <small>仅支持已加入白名单的 HTTPS 来源，文档使用 OpenAPI 3.x JSON 或 YAML。</small>
      </label>
      <label>访问令牌引用<input v-model.trim="form.credentialSecretRef" maxlength="119" autocomplete="off"
               placeholder="RAVEL_OPENAPI_TOKEN_ORDERS" />
        <small>可留空。只填已绑定到文档域名的环境变量名称，切勿输入真实令牌。</small></label>
      <label class="ak-check"><input v-model="form.enabled" type="checkbox"/>启用此来源</label>
      <div class="ak-tools">
        <button class="ak-btn" :disabled="saving" @click="cancel">取消</button>
        <button class="ak-btn primary" :disabled="saving" @click="save">{{saving?'正在保存…':'保存来源'}}</button>
      </div>
    </div>
    <div v-else-if="loading" class="ak-empty">正在加载…</div>
    <div v-else-if="!items.length && !error" class="ak-empty"><BookOpen :size="32"/>请先添加一个 OpenAPI 来源</div>
    <template v-else>
      <div v-for="source in items" :key="source.sourceCode" class="ak-tile">
        <div class="ak-split"><strong>{{source.displayName}}</strong>
          <span class="ak-badge" :class="source.enabled?'ok':'neutral'">{{source.enabled?'已启用':'已停用'}}</span>
        </div>
        <p>{{source.serviceName}} · {{source.sourceCode}} · {{source.activeRoutes}} 条生效路由</p>
        <code>{{source.documentUrl}}</code>
        <p v-if="source.lastSyncError" class="ak-danger-text">{{explain(source.lastSyncError)}}</p>
        <div class="ak-split">
          <small>{{source.lastSyncedAt?'上次校准 '+timeLabel(source.lastSyncedAt):'尚未同步'}}</small>
          <div class="ak-tools">
            <button class="ak-link" :disabled="!source.enabled" @click="$emit('sync',source.sourceCode)">预览同步</button>
            <button class="ak-link secondary" @click="edit(source)">编辑</button>
            <button class="ak-link danger" :disabled="source.activeRoutes>0" :title="source.activeRoutes?'请先禁用所有生效路由':'删除来源'"
                    @click="removing=source">删除</button>
          </div>
        </div>
      </div>
    </template>
    <p v-if="error" class="ak-alert error" role="alert">{{error}}</p>
  </ConsoleDialog>
  <ConfirmDialog v-if="removing" title="删除 OpenAPI 来源？" :description="'将移除 '+removing.displayName+'，来源编码不会被复用。'"
      :busy="saving" :error="removeError" danger label="确认删除" @cancel="removing=undefined;removeError=''" @confirm="remove"/>
</template>
<script setup lang="ts">
import {onMounted, ref} from 'vue'
import {Plus,BookOpen} from 'lucide-vue-next'
import {apiKeyApi,type OpenApiSource,type SourceSettings} from '@/api/apiKey'
import {explain,failure,timeLabel} from '../presentation'
import ConsoleDialog from './ConsoleDialog.vue'
import ConfirmDialog from './ConfirmDialog.vue'

const emit = defineEmits<{close:[];sync:[code:string];changed:[]}>()
const error = ref('')
const removeError = ref('')
const loading = ref(false)
const saving = ref(false)
const items = ref<OpenApiSource[]>([])
const code = ref('')
const current = ref<OpenApiSource>()
const removing = ref<OpenApiSource>()
const form = ref<SourceSettings>()
async function load() {
  loading.value = true
  try {items.value = await apiKeyApi.sources()}
  catch(e) {error.value = failure(e)}
  finally {loading.value=false}
}
function edit(source?:OpenApiSource) {
  current.value = source
  code.value = source?.sourceCode ?? ''
  error.value = ''
  form.value = {displayName:source?.displayName ?? '',serviceName:source?.serviceName ?? '',
    documentUrl:source?.documentUrl ?? '',credentialSecretRef:source?.credentialSecretRef ?? '',enabled:source?.enabled ?? true}
}
function cancel() {current.value=undefined;form.value=undefined;error.value=''}
async function save() {
  if (!form.value || saving.value) return
  const settings = form.value
  if (!/^[A-Za-z0-9_-]{1,128}$/.test(code.value)) {error.value='来源编码仅允许英文字母、数字、下划线和连字符。';return}
  if (!settings.displayName || !settings.serviceName || !settings.documentUrl.startsWith('https://')) {
    error.value='请填写来源名称、服务名称和 HTTPS 文档地址。'
    return
  }
  if (settings.credentialSecretRef && !/^RAVEL_OPENAPI_TOKEN_[A-Z0-9_]{1,100}$/.test(settings.credentialSecretRef)) {
    error.value='请填写符合要求的令牌引用，或留空。'
    return
  }
  saving.value = true
  try {
    if (current.value) await apiKeyApi.updateSource(code.value,current.value.version,settings)
    else await apiKeyApi.createSource(code.value,settings)
    cancel()
    await load()
    emit('changed')
  } catch(e) {error.value=failure(e)}
  finally {saving.value=false}
}
async function remove() {
  if (!removing.value || saving.value) return
  saving.value = true
  try {
    await apiKeyApi.deleteSource(removing.value.sourceCode,removing.value.version)
    removing.value=undefined
    await load()
    emit('changed')
  } catch(e) {removeError.value=failure(e)}
  finally {saving.value=false}
}
onMounted(load)
</script>
