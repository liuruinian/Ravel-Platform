<template>
  <ConsoleDialog sheet title="凭证详情" :subtitle="credential.customerName" @close="$emit('close')">
    <section class="ak-tile">
      <div class="ak-split"><span>AppKey</span><SyncBadge :status="credential.syncStatus" :error="credential.lastError"/></div>
      <code>{{credential.appKey}}</code>
      <p>{{credential.tenantId}} · {{credential.status==='ENABLED'?'已启用':'已禁用'}} · {{accessLabel(credential)}}</p>
    </section>
    <p v-if="credential.lastError" class="ak-alert error">{{explain(credential.lastError)}} · 已重试 {{credential.retryCount}} 次</p>
    <div class="ak-split"><h3>访问控制</h3>
      <button v-if="auth.can('api-key:authorize') && auth.can('api-route:read')" class="ak-link"
              @click="emit('action','authorize')">API 授权<ChevronRight :size="14" /></button></div>
    <dl class="ak-facts">
      <dt>绑定用户</dt><dd class="ak-split"><span>{{credential.username || '未绑定'}}</span>
        <button v-if="auth.can('api-key:bind')" class="ak-link" :disabled="!credential.userId && disabled"
              @click="emit('action',credential.userId?'unbind':'bind')">{{credential.userId?'解除绑定':'绑定用户'}}</button></dd>
      <dt>授权配置</dt><dd>{{credential.authorizedRouteCount}} 个</dd>
      <dt>最近绑定</dt><dd>{{timeLabel(credential.bindTime)}}</dd>
      <dt>最近解绑</dt><dd>{{timeLabel(credential.unbindTime)}}</dd>
      <dt>操作人</dt><dd>{{credential.bindBy || '—'}}</dd>
    </dl>
    <div class="ak-split"><h3>客户资料</h3>
      <button v-if="auth.can('api-key:update')" class="ak-link" @click="emit('action','edit')"><Pencil :size="14"/>编辑资料</button></div>
    <dl class="ak-facts">
      <dt>客户编码</dt><dd>{{credential.customerCode}}</dd>
      <dt>客户类型</dt><dd>{{credential.customerType || '—'}}</dd>
      <dt>地区</dt><dd>{{credential.region || '—'}}</dd>
      <dt>联系人</dt><dd>{{credential.contactPerson || '—'}}</dd>
      <dt>联系电话</dt><dd>{{credential.contactPhone || '—'}}</dd>
      <dt>联系邮箱</dt><dd>{{credential.contactEmail || '—'}}</dd>
      <dt>备注</dt><dd>{{credential.remark || '—'}}</dd>
    </dl>
    <template #footer>
      <button v-if="auth.can('api-key:delete')" class="ak-link danger ak-push" :disabled="!!credential.userId"
              :title="credential.userId?'请先解除用户绑定':'删除凭证'" @click="emit('action','remove')"><Trash2 :size="15"/>删除</button>
      <button v-if="auth.can('api-key:update')" class="ak-btn" @click="emit('action',disabled?'enable':'disable')">{{disabled?'启用客户':'禁用客户'}}</button>
      <button v-if="auth.can('api-key:rotate')" class="ak-btn primary" data-action="rotate" @click="emit('action','rotate')"><RefreshCw :size="14"/>轮换 Secret</button>
    </template>
  </ConsoleDialog>
</template>
<script setup lang="ts">
import {computed} from 'vue'
import {ChevronRight,Pencil,RefreshCw,Trash2} from 'lucide-vue-next'
import type {ApiKeyView} from '@/api/apiKey'
import {useAuthStore} from '@/stores/auth'
import {accessLabel,explain,timeLabel} from '../presentation'
import ConsoleDialog from './ConsoleDialog.vue'
import SyncBadge from './SyncBadge.vue'
const props = defineProps<{credential:ApiKeyView}>()
const emit = defineEmits<{close:[];action:[key:'edit'|'authorize'|'bind'|'unbind'|'enable'|'disable'|'rotate'|'remove']}>()
const auth = useAuthStore()
const disabled = computed(() => props.credential.status==='DISABLED')
</script>
