<template>
  <ConsoleDialog :title="title" :busy="busy" @close="$emit('cancel')">
    <p class="ak-copy">{{ description }}</p>
    <p v-if="error" class="ak-alert error" role="alert">{{ error }}</p>
    <template #footer>
      <button class="ak-btn" :disabled="busy" autofocus @click="$emit('cancel')">取消</button>
      <button class="ak-btn" :class="danger?'danger':'primary'" data-action="confirm" :disabled="busy"
              @click="$emit('confirm')">{{ busy ? '正在提交…' : label }}</button>
    </template>
  </ConsoleDialog>
</template>
<script setup lang="ts">
import ConsoleDialog from './ConsoleDialog.vue'
defineProps<{title:string;description:string;label:string;busy?:boolean;danger?:boolean;error?:string}>()
defineEmits<{cancel:[];confirm:[]}>()
</script>
