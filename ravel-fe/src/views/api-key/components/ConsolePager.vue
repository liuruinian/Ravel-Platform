<template>
  <footer class="ak-pager">
    <span>共 <b>{{ total }}</b> 条<span v-if="total"> · 第 {{ (page-1)*size+1 }}–{{ Math.min(page*size,total) }} 条</span></span>
    <div>
      <button class="ak-icon" aria-label="上一页" :disabled="page<=1 || busy" @click="$emit('page',page-1)"><ChevronLeft :size="16"/></button>
      <span>{{page}} / {{ Math.max(1,Math.ceil(total/size)) }}</span>
      <button class="ak-icon" aria-label="下一页" :disabled="page*size>=total || busy" @click="$emit('page',page+1)"><ChevronRight :size="16"/></button>
    </div>
  </footer>
</template>
<script setup lang="ts">
import {ChevronLeft, ChevronRight} from 'lucide-vue-next'
defineProps<{page:number;size:number;total:number;busy?:boolean}>()
defineEmits<{page:[value:number]}>()
</script>
