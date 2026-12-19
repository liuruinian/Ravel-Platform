<template>
  <ConsoleDialog sheet wide title="网关失败任务" subtitle="平台范围 · 所有租户和网关目标" @close="$emit('close')">
    <div class="ak-split">
      <span class="ak-muted">同步失败会自动重试，死信需要人工处理。</span>
      <button class="ak-btn" :disabled="loading" @click="load()"><RefreshCw :size="14" :class="{'ak-spin':loading}"/>刷新</button>
    </div>
    <p v-if="error" class="ak-alert error" role="alert">{{error}}</p>
    <div v-if="!items.length && !error" class="ak-empty"><Inbox :size="32"/>{{loading?'正在加载记录…':'暂无失败任务'}}</div>
    <div v-for="item in items" :key="item.id" class="ak-tile">
      <div class="ak-split">
        <strong>{{item.targetCode}} · {{item.resourceType==='ApiKey'?'凭证':'路由'}} #{{item.resourceId}}</strong>
        <SyncBadge :status="item.status" :error="item.lastError"/>
      </div>
      <p>{{item.tenantId || '全局路由'}} · 版本 {{item.desiredVersion}} · 已尝试 {{item.attemptCount}} 次</p>
      <p>{{explain(item.lastError)}} <code>{{item.lastError}}</code></p>
      <div class="ak-split">
        <small>{{item.nextRetryAt?'下次重试 '+timeLabel(item.nextRetryAt):'最后更新 '+timeLabel(item.updatedAt)}}</small>
        <button class="ak-link" :data-action="item.status==='DEAD'?'replay':'retry'" @click="selected=item">
          <RotateCcw :size="14"/>{{item.status==='DEAD'?'重放死信':'立即重试'}}
        </button>
      </div>
    </div>
    <ConsolePager v-if="total" :page="page" :size="size" :total="total" :busy="loading" @page="load"/>
    <p v-if="message" role="status" class="ak-note">{{message}}</p>
  </ConsoleDialog>
  <ConfirmDialog v-if="selected" :title="selected.status==='DEAD'?'重放死信？':'立即重试？'"
       :description="'请确认已处理 '+selected.targetCode+' 的故障。将使用当前数据库配置重新投递该事件的失败目标，保留已成功的结果。'"
       :label="selected.status==='DEAD'?'确认重放':'确认重试'" :busy="saving" :error="submitError"
       @cancel="selected=undefined;submitError=''" @confirm="submit"/>
</template>
<script setup lang="ts">
import {onMounted,ref} from 'vue'
import {Inbox,RefreshCw,RotateCcw} from 'lucide-vue-next'
import {apiKeyApi, type GatewaySyncFailureView} from '@/api/apiKey'
import {explain,failure,timeLabel} from '../presentation'
import ConsoleDialog from './ConsoleDialog.vue'
import ConfirmDialog from './ConfirmDialog.vue'
import ConsolePager from './ConsolePager.vue'
import SyncBadge from './SyncBadge.vue'

const emit = defineEmits<{close:[];changed:[]}>()
const loading = ref(false)
const saving = ref(false)
const selected = ref<GatewaySyncFailureView>()
const items = ref<GatewaySyncFailureView[]>([])
const page = ref(1)
const size = 10
const total = ref(0)
const error = ref('')
const submitError = ref('')
const message = ref('')
async function load(p=page.value): Promise<void> {
  loading.value = true
  error.value = ''
  try {
    const result = await apiKeyApi.failures(p,size)
    if (p>1 && !result.items.length) return load(1)
    items.value = result.items
    total.value = result.total
    page.value = p
  } catch(e) {error.value = failure(e)}
  finally {loading.value=false}
}
async function submit() {
  if (!selected.value || saving.value) return
  saving.value = true
  submitError.value = ''
  try {
    if (selected.value.status==='DEAD') await apiKeyApi.replay(selected.value.id)
    else await apiKeyApi.retry(selected.value.id)
    selected.value = undefined
    message.value = '已重新加入投递队列。请在凭证或路由详情查看最新同步结果。'
    emit('changed')
    await load()
  } catch(e) {submitError.value = failure(e)}
  finally {saving.value = false}
}
onMounted(() => load(1))
</script>
