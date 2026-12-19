// @vitest-environment jsdom
import {afterEach, beforeEach, describe, expect, it, vi} from 'vitest'
import {flushPromises, mount, type VueWrapper} from '@vue/test-utils'
import ApiKeyPage from '../ApiKeyPage.vue'
import ApiKeyAuthorizationDrawer from '../components/ApiKeyAuthorizationDrawer.vue'
import ApiRouteSyncPanel from '../components/ApiRouteSyncPanel.vue'
import GatewaySyncFailuresPanel from '../components/GatewaySyncFailuresPanel.vue'

const api = vi.hoisted(() => ({
  page: vi.fn(), summary: vi.fn(), create: vi.fn(), rotate: vi.fn(), detail: vi.fn(), routes: vi.fn(),
  selection: vi.fn(), replace: vi.fn(), sources: vi.fn(), preview: vi.fn(), sync: vi.fn(),
  failures: vi.fn(), replay: vi.fn(),
}))
const leave = vi.hoisted(() => vi.fn())
const can = vi.hoisted(() => vi.fn(() => true))
vi.mock('@/api/apiKey', () => ({apiKeyApi: api}))
vi.mock('@/stores/auth', () => ({useAuthStore: () => ({tenantId: 'demo', isPlatformAdmin: true, can})}))
vi.mock('@/api/system', () => ({systemApi: {listUsers: vi.fn(async () => [])}}))
vi.mock('vue-router', () => ({onBeforeRouteLeave: leave, useRouter: () => ({push: vi.fn()}), useRoute: () => ({query:{}})}))

const item: import('@/api/apiKey').ApiKeyView = {
  id: 7, tenantId: 'demo', customerCode: 'acme', customerName: '北方物流', appKey: 'acme-01',
  status: 'ENABLED', syncStatus: 'DEAD', lastError: 'APISIX_HTTP_401', version: 4,
  authorizedRouteCount: 0, effectiveAccessReason: 'UNBOUND', grantVersion: 0,
}
const routes = [1, 2].map(id => ({id, method: 'GET', path: '/order/'+id, serviceName:'orders',
  status: 'ACTIVE', syncStatus:'SUCCEEDED', routeCode:'order-'+id}))
const options = {global: {stubs: {RouterLink: {props:['to'], template:'<a :href="to"><slot /></a>'}}}, attachTo: document.body}
let wrapper: VueWrapper
const click = async (selector: string) => {
  const node = document.querySelector<HTMLButtonElement>(selector)
  expect(node,selector).not.toBeNull()
  node!.click()
  await flushPromises()
}

beforeEach(() => {
  HTMLDialogElement.prototype.showModal = function () { this.open = true }
  HTMLDialogElement.prototype.close = function () { this.open = false }
  localStorage.clear()
  vi.clearAllMocks()
  can.mockReturnValue(true)
  Object.defineProperty(navigator,'clipboard',{configurable:true,value:{writeText:vi.fn(async () => {})}})
  api.page.mockResolvedValue({items:[item], total:1, page:1, size:20})
  api.summary.mockResolvedValue({total:1,bound:0,pending:0,failed:1,gatewayConfigured:true})
  api.detail.mockResolvedValue(item)
  api.failures.mockResolvedValue({items:[],total:0})
  api.sources.mockResolvedValue([{sourceCode:'shop',displayName:'商城',enabled:true}])
  api.preview.mockResolvedValue({checksum:'hash',discovered:2,changes:[]})
})
afterEach(() => { wrapper?.unmount(); document.body.innerHTML = '' })

describe('API-Key console', () => {
  it('loads the selected tenant, shows delivery failure, and links to the catalog', async () => {
    wrapper = mount(ApiKeyPage, options)
    await flushPromises()
    expect(api.page).toHaveBeenCalledWith(expect.objectContaining({tenantId:'demo'}))
    expect(wrapper.text()).toContain('北方物流')
    expect(wrapper.text()).toContain('死信')
    expect(wrapper.find('[href="/api-routes"]').exists()).toBe(true)
    await click('[data-group="FAILED"]')
    expect(api.page).toHaveBeenLastCalledWith(expect.objectContaining({group:'FAILED'}))
  })

  it('shows confirmed access only after delivery, both in the list and the details', async () => {
    const desired = {...item, userId:1, authorizedRouteCount:1, effectiveAccessReason:'AUTHORIZED'}
    api.page.mockResolvedValue({items:[desired],total:1})
    api.detail.mockResolvedValue(desired)
    wrapper = mount(ApiKeyPage, options)
    await flushPromises()
    expect(wrapper.get('tbody .ak-status').text()).toBe('待确认')
    await click('[data-action="details"]')
    expect(wrapper.get('dialog .ak-tile').text()).toContain('待确认')
    await click('dialog [aria-label="关闭"]')
    api.page.mockResolvedValue({items:[{...desired,syncStatus:'SUCCEEDED'}],total:1})
    await click('[aria-label="刷新凭证"]')
    expect(wrapper.get('tbody .ak-status').text()).toBe('已授权')
  })

  it('distinguishes an empty tenant and hides unauthorized actions', async () => {
    can.mockReturnValue(false)
    api.page.mockResolvedValue({items:[], total:0})
    wrapper = mount(ApiKeyPage, options)
    await flushPromises()
    expect(wrapper.text()).toContain('暂无 API-Key')
    expect(wrapper.find('[data-action="create"]').exists()).toBe(false)
  })

  it('validates portable AppKeys before creating, copies once and clears all secret markup', async () => {
    api.create.mockResolvedValue({apiKey:item,plainSecret:'temporary-value',secretVisibleOnce:true})
    wrapper = mount(ApiKeyPage, options)
    await flushPromises()
    await click('[data-action="create"]')
    await wrapper.get('[name="customerName"]').setValue('北方物流')
    await wrapper.get('[name="customerCode"]').setValue('acme')
    await click('[data-action="next"]')
    await wrapper.get('[name="appKey"]').setValue('acme.01')
    await click('[data-action="save-key"]')
    expect(api.create).not.toHaveBeenCalled()
    await wrapper.get('[name="appKey"]').setValue('acme-01')
    await click('[data-action="save-key"]')
    expect(api.create).toHaveBeenCalledOnce()
    expect(document.body.textContent).toContain('temporary-value')
    await click('[data-action="copy-secret"]')
    expect(navigator.clipboard.writeText).toHaveBeenCalledWith('temporary-value')
    const canLeave = leave.mock.calls.at(-1)?.[0]
    expect(canLeave).toBeTypeOf('function')
    expect(canLeave({name:'dashboard'})).toBe(false)
    await click('[data-action="dismiss-secret"]')
    expect(canLeave({name:'dashboard'})).toBe(true)
    expect(document.body.textContent).not.toContain('temporary-value')
    expect(JSON.stringify(localStorage)).not.toContain('temporary-value')
    expect(JSON.stringify(sessionStorage)).not.toContain('temporary-value')
  })

  it('requires confirmation and current version for rotation', async () => {
    api.rotate.mockResolvedValue({apiKey:item,plainSecret:'next-key'})
    wrapper = mount(ApiKeyPage, options)
    await flushPromises()
    await click('[data-action="details"]')
    await click('[data-action="rotate"]')
    expect(api.rotate).not.toHaveBeenCalled()
    await click('[data-action="confirm"]')
    expect(api.rotate).toHaveBeenCalledWith(item.id,{tenantId:'demo',expectedVersion:4})
    expect(document.body.textContent).toContain('next-key')
  })

  it('keeps selected routes across filters, enforces quota and sends the grant revision', async () => {
    api.routes.mockResolvedValue({items:routes,total:2})
    api.selection.mockResolvedValue({routeIds:[1],quota:1,version:6})
    wrapper = mount(ApiKeyAuthorizationDrawer, {...options, props:{credential:item}})
    await flushPromises()
    expect(wrapper.text()).toContain('orders')
    expect(wrapper.get('[data-route="2"]').attributes('disabled')).toBeDefined()
    await click('[data-route="1"]')
    await click('[data-route="2"]')
    await click('[data-action="save-grants"]')
    expect(api.replace).toHaveBeenCalledWith(7,{tenantId:'demo',routeIds:[2],expectedVersion:6})
  })

  it('blocks an outdated selection instead of dropping missing grants', async () => {
    api.routes.mockResolvedValue({items:routes,total:2})
    api.selection.mockResolvedValue({routeIds:[3],quota:5,version:2})
    wrapper = mount(ApiKeyAuthorizationDrawer, {...options, props:{credential:item}})
    await flushPromises()
    await click('[data-route="1"]')
    expect(wrapper.get('[data-action="save-grants"]').attributes('disabled')).toBeDefined()
    expect(wrapper.text()).toContain('授权目录已发生变化')
    expect(api.replace).not.toHaveBeenCalled()
  })

  it('never synchronizes the catalog until ACL impact is acknowledged', async () => {
    api.sync.mockResolvedValue({discovered:2,created:1,calibrated:1,skipped:0,failed:0,stale:0,sources:[]})
    wrapper = mount(ApiRouteSyncPanel, {...options,props:{sourceCode:'shop'}})
    await flushPromises()
    expect(wrapper.text()).toContain('未授权的 AppKey')
    expect(wrapper.get('[data-action="sync"]').attributes('disabled')).toBeDefined()
    await click('[data-action="acknowledge"]')
    await click('[data-action="sync"]')
    expect(api.sync).toHaveBeenCalledWith({sourceCode:'shop',confirmed:true,expectedChecksum:'hash'})
    expect(wrapper.text()).toContain('已提交')
  })

  it('requires a confirmation before replaying an individual dead letter', async () => {
    api.failures.mockResolvedValue({items:[{id:'id',status:'DEAD',targetCode:'east',resourceType:'ApiKey',resourceId:'7'}],total:1})
    wrapper = mount(GatewaySyncFailuresPanel, options)
    await flushPromises()
    await click('[data-action="replay"]')
    expect(api.replay).not.toHaveBeenCalled()
    await click('[data-action="confirm"]')
    expect(api.replay).toHaveBeenCalledWith('id')
  })
})
