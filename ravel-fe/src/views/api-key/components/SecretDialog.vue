<template>
  <ConsoleDialog :title="rotated?'Secret 已轮换':'API-Key 已创建'" :subtitle="value.apiKey.customerName" locked>
    <div class="ak-note warm"><TriangleAlert :size="18" />Secret 仅展示这一次。请立即保存到安全的密钥管理工具，关闭后无法找回。</div>
    <div class="ak-secret">
      <span>AppKey</span><code>{{value.apiKey.appKey}}</code>
      <div><span>Secret</span><button class="ak-link" data-action="copy-secret" @click="copy"><Copy :size="14" />{{copied?'已复制':'复制 Secret'}}</button></div>
      <code class="private-token" translate="no" spellcheck="false">{{value.plainSecret}}</code>
    </div>
    <p v-if="copyError" role="alert" class="ak-alert error">无法使用剪贴板，请手动选中并复制。</p>
    <p class="ak-copy">{{rotated?'请尽快更新调用方配置。各网关同步完成后，原 Secret 将失效。':'接下来请绑定有效用户，按需分配接口权限。'}}</p>
    <template #footer><button class="ak-btn primary" data-action="dismiss-secret" @click="$emit('close')">我已安全保存</button></template>
  </ConsoleDialog>
</template>
<script setup lang="ts">
import {ref} from 'vue'
import {Copy, TriangleAlert} from 'lucide-vue-next'
import type {ApiKeyCreatedView} from '@/api/apiKey'
import ConsoleDialog from './ConsoleDialog.vue'
const props = defineProps<{value:ApiKeyCreatedView;rotated:boolean}>()
defineEmits<{close:[]}>()
const copied = ref(false)
const copyError = ref(false)
async function copy() {
  try {
    await navigator.clipboard.writeText(props.value.plainSecret)
    copied.value = true
    copyError.value = false
  } catch {copyError.value = true}
}
</script>
