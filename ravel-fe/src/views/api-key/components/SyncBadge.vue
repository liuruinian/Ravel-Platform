<template>
  <span :class="['ak-badge', tone]" :title="explain(error)">
    <component :is="icon" :size="13" :class="{'ak-spin':status==='RUNNING'}" />
    {{ syncLabels[status] ?? '状态未知' }}
  </span>
</template>
<script setup lang="ts">
import {computed} from 'vue'
import {CircleCheck,Clock3,CircleAlert,RotateCw} from 'lucide-vue-next'
import type {SyncStatus} from '@/api/apiKey'
import {syncLabels, explain} from '../presentation'
const props = defineProps<{status:SyncStatus;error?:string}>()
const tone = computed(() => ({SUCCEEDED:'ok',PENDING:'pending',RUNNING:'info',FAILED:'error',DEAD:'error'})[props.status])
const icon = computed(() => ({SUCCEEDED:CircleCheck,PENDING:Clock3,RUNNING:RotateCw,FAILED:CircleAlert,DEAD:CircleAlert})[props.status])
</script>
