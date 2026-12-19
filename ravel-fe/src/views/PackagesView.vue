<template>
  <section>
    <div class="page-heading">
      <div><p class="eyebrow page-eyebrow">PRODUCT CATALOG</p>
        <h1>产品包</h1>
        <p>为不同成长阶段的企业，定义清晰可扩展的产品能力。</p></div>
      <button class="btn btn-primary" @click="showCreate=true">
        <Plus :size="15"/>
        新建产品包
      </button>
    </div>
    <div class="package-grid">
      <div v-for="(pkg,index) in packages" :key="pkg.id" :class="{featured:index===1}" class="package-card card">
        <div v-if="index===1" class="featured-label">推荐方案</div>
        <div class="package-top">
          <div :class="`tone-${index%3}`" class="package-symbol">
            <PackageOpen :size="20"/>
          </div>
          <span class="status-pill">{{ pkg.status === 'ACTIVE' ? '已上架' : pkg.status }}</span></div>
        <h2>{{ pkg.name }}</h2>
        <p>{{ pkg.description || '灵活的企业级产品能力组合' }}</p>
        <div class="package-price"><span>{{ pkg.price === 0 ? '免费' : `¥ ${pkg.price}` }}</span><small
            v-if="pkg.price !== 0">/ 月起</small></div>
        <div class="package-rule"></div>
        <div class="quota-row"><span><UsersRound :size="14"/> 用户数</span><b>{{ quota(pkg, 'users') }}</b></div>
        <div class="quota-row"><span><HardDrive :size="14"/> 存储空间</span><b>{{ quota(pkg, 'storageGb') }} GB</b>
        </div>
        <div class="quota-row"><span><Layers3 :size="14"/> 项目数</span><b>{{ quota(pkg, 'projects') }}</b></div>
        <button :class="{primary:index===1}" class="package-button" @click="selectPackage(pkg)">
          {{ index === 1 ? '查看方案' : '管理产品包' }}
          <ArrowRight :size="14"/>
        </button>
      </div>
      <div v-if="!packages.length" class="empty-state card">
        <PackageOpen :size="28"/>
        <h3>还没有产品包</h3>
        <p>创建产品包，为企业空间定义订阅能力。</p></div>
    </div>
    <div class="card package-note">
      <div class="note-icon">
        <Sparkles :size="18"/>
      </div>
      <div><strong>让套餐成为业务的增长杠杆</strong>
        <p>产品包可以关联用户数、存储、项目等配额。后续可继续扩展计费周期、试用期和功能开关。</p></div>
      <ArrowUpRight :size="18"/>
    </div>
    <div v-if="showCreate" class="modal-backdrop" @click.self="showCreate=false">
      <div class="modal">
        <div class="modal-head"><h2>新建产品包</h2>
          <button class="icon-button" @click="showCreate=false">
            <X :size="18"/>
          </button>
        </div>
        <form class="modal-body" @submit.prevent="submit">
          <div class="form-grid">
            <div class="form-field"><label>产品编码</label><input v-model="form.code" placeholder="例如 enterprise"
                                                                  required/></div>
            <div class="form-field"><label>产品名称</label><input v-model="form.name" placeholder="例如 Enterprise"
                                                                  required/></div>
            <div class="form-field"><label>月度价格</label><input v-model.number="form.price" min="0" required
                                                                  type="number"/></div>
            <div class="form-field"><label>货币</label><select v-model="form.currency">
              <option>CNY</option>
              <option>USD</option>
            </select></div>
            <div class="form-field full"><label>描述</label><textarea v-model="form.description"
                                                                      placeholder="描述产品包适合的客户与能力"></textarea>
            </div>
            <div class="form-field full"><label>配额 JSON</label><input v-model="form.quotaJson"
                                                                        placeholder='{"users":500,"storageGb":500,"projects":100}'/>
            </div>
          </div>
          <div class="modal-actions">
            <button class="btn" type="button" @click="showCreate=false">取消</button>
            <button class="btn btn-primary">创建产品包</button>
          </div>
        </form>
      </div>
    </div>
    <div v-if="toast" class="toast">{{ toast }}</div>
  </section>
</template>
<script lang="ts" setup>
import {onMounted, reactive, ref} from 'vue'
import {ArrowRight, ArrowUpRight, HardDrive, Layers3, PackageOpen, Plus, Sparkles, UsersRound, X} from 'lucide-vue-next'
import {type ProductPackage, systemApi} from '@/api/system'

const packages = ref<ProductPackage[]>([]), showCreate = ref(false), toast = ref(''), form = reactive({
  code: '',
  name: '',
  price: 0,
  currency: 'CNY',
  description: '',
  quotaJson: '{"users":50,"storageGb":50,"projects":10}'
})

function quota(pkg: ProductPackage, key: string) {
  try {
    return JSON.parse(pkg.quotaJson || '{}')[key] ?? '—'
  } catch {
    return '—'
  }
}

async function load() {
  try {
    packages.value = await systemApi.listPackages()
  } catch {
    notify('暂时无法连接系统服务')
  }
}

async function selectPackage(pkg: ProductPackage) {
  try {
    await systemApi.assignPackage(pkg.id);
    notify(`${pkg.name} 已分配到当前企业空间`)
  } catch {
    notify('分配失败，请检查企业权限')
  }
}

async function submit() {
  try {
    await systemApi.createPackage(form);
    showCreate.value = false;
    Object.assign(form, {
      code: '',
      name: '',
      price: 0,
      currency: 'CNY',
      description: '',
      quotaJson: '{"users":50,"storageGb":50,"projects":10}'
    });
    await load();
    notify('产品包已创建')
  } catch {
    notify('创建失败，请检查产品编码是否重复')
  }
}

function notify(v: string) {
  toast.value = v;
  setTimeout(() => toast.value = '', 2600)
}

onMounted(load)
</script>
<style scoped>
.package-grid {
  display: grid;
  grid-template-columns:repeat(3, 1fr);
  gap: 16px
}

.package-card {
  position: relative;
  padding: 23px 22px;
  overflow: hidden
}

.package-card.featured {
  border-color: #8995ff;
  box-shadow: 0 13px 28px rgba(92, 106, 222, .12)
}

.featured-label {
  position: absolute;
  top: 0;
  right: 0;
  padding: 6px 12px;
  color: #fff;
  border-radius: 0 14px 0 10px;
  background: #6877e7;
  font-size: 10px
}

.package-top {
  display: flex;
  align-items: center;
  justify-content: space-between
}

.package-symbol {
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  border-radius: 12px
}

.tone-0 {
  color: #6978e8;
  background: #eff0ff
}

.tone-1 {
  color: #35a98f;
  background: #e8f9f4
}

.tone-2 {
  color: #d59748;
  background: #fff4e6
}

.package-card h2 {
  margin: 19px 0 6px;
  color: #1b2a48;
  font-size: 19px;
  letter-spacing: -.04em
}

.package-card > p {
  min-height: 34px;
  margin: 0;
  color: #909cad;
  font-size: 11px;
  line-height: 1.55
}

.package-price {
  margin-top: 21px;
  color: #1c2b49
}

.package-price span {
  font-size: 26px;
  font-weight: 700;
  letter-spacing: -.05em
}

.package-price small {
  margin-left: 4px;
  color: #97a2b0;
  font-size: 10px
}

.package-rule {
  height: 1px;
  margin: 20px 0 13px;
  background: #eef1f5
}

.quota-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 0;
  color: #8996a8;
  font-size: 11px
}

.quota-row span {
  display: flex;
  align-items: center;
  gap: 7px
}

.quota-row b {
  color: #455570;
  font-size: 11px
}

.package-button {
  width: 100%;
  height: 37px;
  margin-top: 18px;
  border: 1px solid #e3e8f0;
  border-radius: 8px;
  color: #6776df;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 11px
}

.package-button.primary {
  border-color: #6978eb;
  color: #fff;
  background: #6978eb;
  box-shadow: 0 7px 14px rgba(96, 111, 231, .19)
}

.package-note {
  margin-top: 17px;
  padding: 17px 20px;
  display: flex;
  align-items: center;
  gap: 13px
}

.note-icon {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  color: #c7914c;
  border-radius: 10px;
  background: #fff4e5
}

.package-note div:nth-child(2) {
  flex: 1
}

.package-note strong {
  color: #40506d;
  font-size: 12px
}

.package-note p {
  margin: 5px 0 0;
  color: #98a3b2;
  font-size: 10px
}

@media (max-width: 1050px) {
  .package-grid {
    grid-template-columns:1fr 1fr
  }
}

@media (max-width: 780px) {
  .package-grid {
    grid-template-columns:1fr
  }
}
</style>
