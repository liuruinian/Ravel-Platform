<template>
  <dialog ref="element" :aria-labelledby="id" class="ak-dialog" :class="{ 'ak-sheet':sheet, 'ak-wide':wide }"
          @cancel.prevent="dismiss" @click.self="onBackdrop">
    <div class="ak-dialog-body">
      <header class="ak-dialog-head">
        <div><h2 :id="id">{{ title }}</h2><p v-if="subtitle">{{ subtitle }}</p></div>
        <button v-if="!locked" class="ak-icon" :disabled="busy" type="button" aria-label="关闭" @click="dismiss"><X :size="19"/></button>
      </header>
      <div class="ak-dialog-scroll"><slot /></div>
      <footer v-if="$slots.footer" class="ak-dialog-foot"><slot name="footer" /></footer>
    </div>
  </dialog>
</template>

<script setup lang="ts">
import {onBeforeUnmount,onMounted,ref,useId} from 'vue'
import {X} from 'lucide-vue-next'

const props = defineProps<{title:string;subtitle?:string;sheet?:boolean;wide?:boolean;busy?:boolean;locked?:boolean}>()
const emit = defineEmits<{close:[]}>()
const element = ref<HTMLDialogElement>()
const id = useId()
function dismiss() { if (!props.busy && !props.locked) emit('close') }
function onBackdrop(event:MouseEvent) {
  const rect = element.value?.getBoundingClientRect()
  if (rect && (event.clientX < rect.left || event.clientX > rect.right || event.clientY < rect.top || event.clientY > rect.bottom)) dismiss()
}
onMounted(() => element.value?.showModal())
onBeforeUnmount(() => element.value?.close())
</script>
