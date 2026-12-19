<template>
  <section>
    <div class="page-heading">
      <div>
        <p class="eyebrow page-eyebrow">OBJECT STORAGE</p>
        <h1>文件管理</h1>
        <p>统一管理企业文件、对象路径和存储配额，文件元数据始终绑定当前租户。</p>
      </div>
      <button class="btn btn-primary" :disabled="uploading" @click="fileInput?.click()">
        <UploadCloud :size="15" />{{ uploading ? '扫描与上传中…' : '上传文件' }}
      </button>
    </div>

    <input ref="fileInput" hidden type="file" multiple accept=".pdf,.doc,.docx,.xls,.xlsx,.csv,.png,.jpg,.jpeg,.zip" @change="uploadFiles" />

    <div
      class="upload-dropzone"
      :class="{ active: dragActive, uploading }"
      @dragenter.prevent="dragActive = true"
      @dragover.prevent="dragActive = true"
      @dragleave.prevent="dragActive = false"
      @drop.prevent="handleDrop"
    >
      <div class="dropzone-icon"><UploadCloud :size="20" /></div>
      <div class="dropzone-copy">
        <strong>{{ uploading ? '正在完成病毒扫描与上传' : dragActive ? '松开鼠标开始上传' : '拖拽文件到这里，或从本地选择' }}</strong>
        <span>{{ uploading ? '文件通过安全检查后才会写入对象存储' : '支持 PDF、Office、图片、CSV 和 ZIP，单文件不超过 50 MB' }}</span>
      </div>
      <button class="btn btn-soft" :disabled="uploading" @click="fileInput?.click()">选择文件</button>
    </div>
    <div class="upload-policy"><span><ShieldCheck :size="13" />病毒扫描</span><span><LockKeyhole :size="13" />租户隔离</span><span><FileCheck2 :size="13" />预签名下载</span></div>

    <div class="storage-overview">
      <div class="storage-card storage-card-featured">
        <div class="storage-card-head"><span class="storage-icon blue"><HardDrive :size="17" /></span><span><small>当前空间</small><b>{{ auth.tenantId }}</b></span></div>
        <strong>{{ formatBytes(totalSize) }}</strong>
        <div class="storage-progress"><span :style="{ width: `${usagePercent}%` }"></span></div>
        <small>{{ formatBytes(usedSize) }} 已使用 / {{ formatBytes(totalSize) }} 配额</small>
      </div>
      <div class="storage-card"><div class="storage-card-head"><span class="storage-icon mint"><Files :size="17" /></span><span><small>文件数量</small><b>对象索引</b></span></div><strong>{{ files.length }}</strong><div class="storage-stat">最近上传 <b>{{ latestUpload }}</b></div></div>
      <div class="storage-card"><div class="storage-card-head"><span class="storage-icon orange"><ShieldCheck :size="17" /></span><span><small>存储状态</small><b>MinIO</b></span></div><strong class="healthy">在线</strong><div class="storage-stat">区域 <b>{{ minioRegion }}</b></div></div>
    </div>

    <div class="card table-card">
      <div class="table-toolbar">
        <div class="search-wrap"><Search :size="15" /><input v-model="keyword" class="search-input" placeholder="搜索文件名或对象路径" /></div>
        <div class="heading-actions"><span class="type-chip"><Cloud :size="13" />对象存储</span><button class="btn" :disabled="loading" @click="load"><RefreshCw :size="14" :class="{ spin: loading }" />刷新</button></div>
      </div>
      <table class="data-table"><thead><tr><th>文件</th><th>对象路径</th><th>类型</th><th>大小</th><th>上传时间</th><th>状态</th><th>操作</th></tr></thead><tbody>
        <tr v-for="file in filteredFiles" :key="file.id">
          <td><div class="file-name"><span class="file-icon"><FileText :size="14" /></span><span><b>{{ file.name }}</b><small>{{ file.uploadedBy || '系统' }}</small></span></div></td>
          <td><code>{{ file.objectKey }}</code></td><td>{{ file.contentType || '未知' }}</td><td>{{ formatBytes(file.size) }}</td><td>{{ formatDate(file.uploadedAt) }}</td>
          <td><span class="status-pill">{{ file.status === 'ACTIVE' ? '可用' : file.status }}</span></td><td><button class="row-action danger" @click="remove(file)">删除</button></td>
        </tr>
      </tbody></table>
      <div v-if="!loading && !filteredFiles.length" class="empty-state"><CloudOff :size="28" /><h3>{{ error ? '文件服务暂不可用' : keyword ? '没有匹配文件' : '暂无文件' }}</h3><p>{{ error || (keyword ? '尝试更换关键词，或清空搜索条件。' : '上传第一个文件，开始构建企业资料库。') }}</p><button v-if="keyword" class="btn btn-soft" @click="keyword = ''">清空搜索</button></div>
    </div>
    <div v-if="toast" class="toast">{{ toast }}</div>
  </section>
</template>

<script lang="ts" setup>
import { computed, onMounted, ref } from 'vue'
import { Cloud, CloudOff, FileCheck2, FileText, Files, HardDrive, LockKeyhole, RefreshCw, Search, ShieldCheck, UploadCloud } from 'lucide-vue-next'
import { systemApi, type FileAsset } from '@/api/system'
import { useAuthStore } from '@/stores/auth'

const MAX_FILE_SIZE = 50 * 1024 * 1024
const ALLOWED_EXTENSIONS = ['pdf', 'doc', 'docx', 'xls', 'xlsx', 'csv', 'png', 'jpg', 'jpeg', 'zip']
const auth = useAuthStore()
const fileInput = ref<HTMLInputElement | null>(null)
const files = ref<FileAsset[]>([])
const keyword = ref('')
const loading = ref(false)
const uploading = ref(false)
const dragActive = ref(false)
const error = ref('')
const toast = ref('')
const minioRegion = import.meta.env.VITE_MINIO_REGION || 'cn-dev-1'
const totalSize = 5 * 1024 * 1024 * 1024
const usedSize = computed(() => files.value.reduce((sum, file) => sum + (file.size || 0), 0))
const usagePercent = computed(() => Math.min(100, Math.round(usedSize.value / totalSize * 100)))
const filteredFiles = computed(() => files.value.filter(file => `${file.name}${file.objectKey}`.toLowerCase().includes(keyword.value.toLowerCase())))
const latestUpload = computed(() => files.value[0] ? formatDate(files.value[0].uploadedAt) : '暂无')

function formatBytes(size: number) { if (!size) return '0 B'; const units = ['B', 'KB', 'MB', 'GB']; const index = Math.min(Math.floor(Math.log(size) / Math.log(1024)), units.length - 1); return `${(size / 1024 ** index).toFixed(index ? 1 : 0)} ${units[index]}` }
function formatDate(value?: string) { return value ? new Date(value).toLocaleString('zh-CN', { hour12: false }) : '—' }
function notify(value: string) { toast.value = value; setTimeout(() => toast.value = '', 2600) }
async function load() { loading.value = true; error.value = ''; try { files.value = await systemApi.listFiles() } catch { error.value = '文件服务接口尚未连接，请确认 ravel-file 和 MinIO 配置'; files.value = [] } finally { loading.value = false } }
function handleDrop(event: DragEvent) { dragActive.value = false; const dropped = event.dataTransfer?.files; if (dropped?.length) processFiles(Array.from(dropped)) }
async function uploadFiles(event: Event) { const input = event.target as HTMLInputElement; if (input.files?.length) await processFiles(Array.from(input.files)); input.value = '' }
async function processFiles(selectedFiles: File[]) {
  const invalid = selectedFiles.find(file => file.size > MAX_FILE_SIZE || !ALLOWED_EXTENSIONS.includes(file.name.split('.').pop()?.toLowerCase() || ''))
  if (invalid) { notify(`“${invalid.name}”不符合大小或格式限制`); return }
  uploading.value = true
  try { for (const file of selectedFiles) { const form = new FormData(); form.append('file', file); await systemApi.uploadFile(form) }; await load(); notify('文件已通过扫描并上传') }
  catch { notify('文件上传失败，请检查文件服务或扫描结果') }
  finally { uploading.value = false }
}
async function remove(file: FileAsset) { if (!confirm(`确认删除“${file.name}”？`)) return; try { await systemApi.deleteFile(file.id); await load(); notify('文件已删除') } catch { notify('文件删除失败') } }
onMounted(load)
</script>

<style scoped>
.upload-dropzone { min-height: 78px; margin-bottom: 8px; padding: 14px 17px; display: flex; align-items: center; gap: 13px; border: 1px dashed #cfd5ec; border-radius: 14px; background: linear-gradient(110deg, rgba(246,247,255,.88), rgba(242,251,248,.88)); transition: border-color .18s ease, background .18s ease, transform .18s ease; }
.upload-dropzone.active { border-color: #6a78e8; background: #f2f3ff; transform: translateY(-1px); }.upload-dropzone.uploading { border-color: #75bbaa; background: #effaf7; }
.dropzone-icon { width: 38px; height: 38px; display: grid; place-items: center; flex: 0 0 auto; color: #6676e9; border-radius: 11px; background: #fff; box-shadow: 0 7px 17px rgba(86,103,215,.11); }.uploading .dropzone-icon { color: #3da48a; }
.dropzone-copy { min-width: 0; flex: 1; display: flex; flex-direction: column; gap: 4px; }.dropzone-copy strong { color: #34425e; font-size: 11px; }.dropzone-copy span { color: #8b97a9; font-size: 10px; }.upload-policy { margin: 0 0 17px; display: flex; align-items: center; gap: 15px; color: #8f9bad; font-size: 10px; }.upload-policy span { display: flex; align-items: center; gap: 5px; }.upload-policy svg { color: #6d7ce8; }.storage-overview { display:grid; grid-template-columns:1.4fr 1fr 1fr; gap:13px; margin-bottom:18px; }.storage-card { padding:18px 19px; border:1px solid #e9edf4; border-radius:14px; background:#fff; box-shadow:0 8px 22px rgba(27,46,83,.035); }.storage-card-featured { background: linear-gradient(145deg, #fff, #fbfcff); }.storage-card-head { display:flex; align-items:center; gap:10px; }.storage-card-head span:last-child { display:flex; flex-direction:column; gap:4px; }.storage-card-head small,.storage-stat { color:#98a4b4; font-size:10px; }.storage-card-head b { color:#465570; font-size:11px; }.storage-card > strong { display:block; margin:13px 0 9px; color:#1f2f4e; font-size:22px; letter-spacing:-.04em; }.storage-card > strong.healthy { color:#2f9c7f; font-size:19px; }.storage-icon { width:33px; height:33px; display:grid; place-items:center; border-radius:10px; }.storage-icon.blue { color:#6274e9; background:#eef0ff; }.storage-icon.mint { color:#35a98f; background:#e8f9f4; }.storage-icon.orange { color:#d7974b; background:#fff4e6; }.storage-progress { height:6px; overflow:hidden; border-radius:99px; background:#edf0f5; }.storage-progress span { display:block; height:100%; border-radius:inherit; background:linear-gradient(90deg,#6b7afa,#43c4aa); }.storage-stat b { color:#62708a; font-weight:600; }.file-name { display:flex; align-items:center; gap:9px; }.file-name > span:last-child { display:flex; flex-direction:column; gap:4px; }.file-name b { color:#35445f; font-size:11px; }.file-name small { color:#99a5b5; font-size:10px; }.file-icon { width:27px; height:27px; display:grid; place-items:center; color:#6576e8; border-radius:8px; background:#eff0ff; } code { color:#76849a; font-family:ui-monospace,SFMono-Regular,Menlo,monospace; font-size:10px; }.type-chip { display:flex; align-items:center; gap:5px; padding:6px 9px; color:#6877e7; border-radius:7px; background:#eff0ff; font-size:10px; }.row-action { border:0; color:#c36a77; background:transparent; font-size:11px; }.spin { animation:spin 1s linear infinite; } @keyframes spin {to{transform:rotate(360deg)}}
@media(max-width:1000px){.upload-dropzone{align-items:flex-start;flex-wrap:wrap}.upload-dropzone .btn{margin-left:51px}.storage-overview{grid-template-columns:1fr}.data-table{min-width:950px}.table-card{overflow:auto}} @media(max-width:560px){.upload-policy{flex-wrap:wrap;gap:8px 13px}.dropzone-copy span{line-height:1.5}}
</style>
