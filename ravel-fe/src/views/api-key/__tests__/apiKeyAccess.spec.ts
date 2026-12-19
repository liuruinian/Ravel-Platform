// @vitest-environment jsdom
import {beforeEach,describe,expect,it,vi} from 'vitest'
import {createPinia,setActivePinia} from 'pinia'
import {useAuthStore} from '@/stores/auth'
import router from '@/router'

vi.mock('@/api/http', () => ({http:{},requestData:vi.fn()}))
const token = (tenant:string, roles:string[], permissions:string[]) =>
  'test.' + btoa(JSON.stringify({tenant_id:tenant,roles,permissions})).replace(/=+$/, '') + '.test'

beforeEach(() => {
  localStorage.clear()
  setActivePinia(createPinia())
})

describe('open platform navigation', () => {
  it('does not elevate cached legacy roles, a malformed token or a role in a different tenant', () => {
    localStorage.setItem('ravel.roles','["PLATFORM_ADMIN"]')
    const auth = useAuthStore()
    expect(auth.isPlatformAdmin).toBe(false)
    auth.accessToken = 'not-a-jwt'
    expect(auth.can('api-key:read')).toBe(false)
    auth.tenantId = 'platform'
    auth.accessToken = token('demo',['PLATFORM_ADMIN'],[])
    expect(auth.isPlatformAdmin).toBe(false)
  })

  it('allows platform administration while working in another tenant and removes permissions at logout', () => {
    const auth = useAuthStore()
    auth.accessToken = token('platform',['PLATFORM_ADMIN'],['api-key:read','api-route:sync'])
    auth.tenantId = 'demo'
    expect(auth.isPlatformAdmin).toBe(true)
    expect(auth.can('api-route:sync')).toBe(true)
    expect(auth.can('api-key:bind')).toBe(false)
    expect(router.resolve('/api-keys').meta.permission).toBe('api-key:read')
    expect(router.resolve('/api-routes').meta.permission).toBe('api-route:read')
    auth.logout()
    expect(auth.can('api-route:sync')).toBe(false)
    expect(auth.isPlatformAdmin).toBe(false)
  })
})
