<template>
  <NConfigProvider :theme-overrides="themeOverrides">
    <NMessageProvider>
      <NDialogProvider>
        <RouterView/>
      </NDialogProvider>
    </NMessageProvider>
  </NConfigProvider>
</template>

<script lang="ts" setup>
import {NConfigProvider, NDialogProvider, NMessageProvider} from 'naive-ui'

const themeOverrides = {
  common: {
    primaryColor: '#6878ef',
    primaryColorHover: '#7b89f4',
    primaryColorPressed: '#5666dd',
    borderRadius: '10px',
  },
}
</script>
