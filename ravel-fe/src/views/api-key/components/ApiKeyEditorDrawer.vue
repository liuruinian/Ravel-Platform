<template>
  <ConsoleDialog sheet :title="credential ? '编辑客户信息' : '创建 API-Key'" :subtitle="'企业空间 · ' + tenant"
                 :busy="saving" @close="$emit('close')">
    <ol class="ak-steps">
      <li :class="{current:step===1}"><i>1</i>客户资料</li>
      <li :class="{current:step===2}"><i>2</i>凭证设置</li>
    </ol>
    <form id="key-editor" class="ak-form" novalidate @submit.prevent="submit">
      <template v-if="step===1">
        <label>客户名称 <em>*</em><input v-model.trim="profile.customerName" name="customerName" maxlength="128"
                         required autofocus placeholder="输入客户或应用的名称" /></label>
        <label>客户编码 <em>*</em><input v-model.trim="profile.customerCode" name="customerCode" maxlength="64"
                 required placeholder="企业内唯一，例如 ACME-001" /></label>
        <div class="ak-two">
          <label>客户类型<input v-model.trim="profile.customerType" maxlength="32" placeholder="例如 合作伙伴" /></label>
          <label>所在地区<input v-model.trim="profile.region" maxlength="64" placeholder="地区或城市" /></label>
        </div>
        <div class="ak-two">
          <label>联系人<input v-model.trim="profile.contactPerson" maxlength="64" /></label>
          <label>联系电话<input v-model.trim="profile.contactPhone" type="tel" maxlength="32" /></label>
        </div>
        <label>联系邮箱<input v-model.trim="profile.contactEmail" type="email" maxlength="128" placeholder="name@example.com" /></label>
        <label>备注<textarea v-model.trim="profile.remark" rows="3" maxlength="500" placeholder="记录用途和对接负责人" /></label>
      </template>
      <template v-else>
        <div class="ak-tile"><strong>{{profile.customerName}}</strong><p>{{profile.customerCode}}</p></div>
        <label>AppKey <em>*</em>
          <div class="ak-stack-input">
            <input ref="keyInput" v-model="appKey" name="appKey" maxlength="128" autocomplete="off" spellcheck="false"
                   :readonly="!!credential" placeholder="输入全局唯一的 AppKey" />
            <button v-if="!credential" type="button" class="ak-link" @click="generate"><Shuffle :size="14" />生成</button>
          </div>
          <small v-if="credential">AppKey 创建后不可修改。可在凭证详情中轮换 Secret。</small>
          <small v-else>限 1–128 位英文字母、数字、下划线和连字符。删除后不可复用。</small>
        </label>
        <div v-if="!credential" class="ak-note"><ShieldCheck :size="17"/>创建后仅展示一次 Secret。完成用户绑定和 API 授权后，客户才能调用已同步的接口。</div>
      </template>
      <p v-if="error" class="ak-alert error" role="alert">{{error}}</p>
    </form>
    <template #footer>
      <button class="ak-btn" :disabled="saving" @click="back">{{step===1?'取消':'上一步'}}</button>
      <button class="ak-btn primary" type="submit" form="key-editor" :data-action="step===1?'next':'save-key'" :disabled="saving">
        {{saving?'正在保存…':step===1?'下一步':credential?'保存修改':'创建凭证'}}<ArrowRight v-if="step===1" :size="15" />
      </button>
    </template>
  </ConsoleDialog>
</template>

<script setup lang="ts">
import {nextTick,reactive, ref} from 'vue'
import {ArrowRight,ShieldCheck,Shuffle} from 'lucide-vue-next'
import {apiKeyApi, type ApiKeyView, type ApiKeyCreatedView, type CustomerProfile} from '@/api/apiKey'
import {failure, versionOf} from '../presentation'
import ConsoleDialog from './ConsoleDialog.vue'

const props = defineProps<{tenant:string;credential?:ApiKeyView;issued:(value:ApiKeyCreatedView)=>void}>()
const emit = defineEmits<{close:[];saved:[];issuing:[value:boolean]}>()
const current = props.credential
const profile = reactive<CustomerProfile>({
  customerName:current?.customerName ?? '', customerCode:current?.customerCode ?? '', customerType:current?.customerType ?? '',
  contactPerson:current?.contactPerson ?? '', contactPhone:current?.contactPhone ?? '', contactEmail:current?.contactEmail ?? '',
  region:current?.region ?? '', remark:current?.remark ?? '',
})
const appKey = ref(current?.appKey ?? '')
const keyInput = ref<HTMLInputElement>()
const error = ref('')
const saving = ref(false)
const step = ref(1)
function generate() {
  const bytes = crypto.getRandomValues(new Uint8Array(16))
  appKey.value = 'rv_' + Array.from(bytes,n => n.toString(16).padStart(2,'0')).join('')
  error.value = ''
}
function back() {
  error.value = ''
  if (step.value === 1) emit('close')
  else step.value = 1
}
async function submit() {
  if (saving.value) return
  error.value = ''
  if (step.value === 1) {
    if (!profile.customerName || !profile.customerCode) {error.value = '请填写客户名称和客户编码。'; return}
    if (profile.contactEmail && !/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(profile.contactEmail)) {
      error.value = '请输入有效的联系邮箱。'
      return
    }
    step.value = 2
    await nextTick()
    keyInput.value?.focus()
    return
  }
  if (!/^[A-Za-z0-9_-]{1,128}$/.test(appKey.value)) {
    error.value = '请输入合法 AppKey，仅允许英文字母、数字、下划线和连字符。'
    return
  }
  saving.value = true
  try {
    if (current) {
      await apiKeyApi.update(current.id,{...versionOf(current),profile:{...profile}})
      emit('saved')
    } else {
      emit('issuing',true)
      props.issued(await apiKeyApi.create({tenantId:props.tenant,profile:{...profile},appKey:appKey.value}))
    }
  } catch (e) {error.value = failure(e)}
  finally {saving.value = false; if (!current) emit('issuing',false)}
}
</script>
