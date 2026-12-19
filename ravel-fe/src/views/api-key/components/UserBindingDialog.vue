<template>
  <ConsoleDialog title="绑定用户" :subtitle="credential.appKey+' · '+credential.tenantId" :busy="saving" @close="$emit('close')">
    <p class="ak-copy">请选择当前企业内的有效用户。用户被停用或删除时，网关会撤销此凭证。</p>
    <label class="ak-search"><Search :size="16"/><input v-model.trim="keyword" type="search" aria-label="搜索用户"
             autofocus placeholder="搜索用户名或姓名" /></label>
    <div class="ak-user-list" role="radiogroup" aria-label="可绑定用户">
      <div v-if="loading" class="ak-empty">正在加载用户…</div>
      <label v-for="user in candidates" :key="user.id">
        <span class="ak-avatar">{{(user.displayName || user.username).slice(0,1)}}</span>
        <span class="grow">{{user.displayName || user.username}}<small>{{user.username}}</small></span>
        <input v-model="selected" type="radio" name="binding" :value="user.id"/>
      </label>
      <div v-if="!loading && !candidates.length && !error" class="ak-empty">没有可选的有效用户</div>
    </div>
    <p v-if="error" role="alert" class="ak-alert error">{{error}}</p>
    <template #footer>
      <button class="ak-btn" :disabled="saving" @click="$emit('close')">取消</button>
      <button class="ak-btn primary" :disabled="!selected || saving" @click="save">{{saving?'正在绑定…':'确认绑定'}}</button>
    </template>
  </ConsoleDialog>
</template>
<script setup lang="ts">
import {ref,computed,onMounted} from 'vue'
import {Search} from 'lucide-vue-next'
import {systemApi, type User} from '@/api/system'
import {apiKeyApi, type ApiKeyView} from '@/api/apiKey'
import {versionOf, failure} from '../presentation'
import ConsoleDialog from './ConsoleDialog.vue'
const props = defineProps<{credential:ApiKeyView}>()
const emit = defineEmits<{saved:[];close:[]}>()
const users = ref<User[]>([])
const keyword = ref('')
const selected = ref<number>()
const saving = ref(false)
const loading = ref(true)
const error = ref('')
const candidates = computed(() => users.value.filter(u => u.status === 'ACTIVE' &&
    [u.displayName,u.username].join(' ').toLowerCase().includes(keyword.value.toLowerCase())))
onMounted(async () => {
  try {users.value = await systemApi.listUsers()}
  catch(e) {error.value = failure(e)}
  finally {loading.value = false}
})
async function save() {
  if (!selected.value || saving.value) return
  saving.value = true
  try {
    await apiKeyApi.bind(props.credential.id,{...versionOf(props.credential),userId:selected.value})
    emit('saved')
  } catch(e) {error.value = failure(e)}
  finally {saving.value = false}
}
</script>
