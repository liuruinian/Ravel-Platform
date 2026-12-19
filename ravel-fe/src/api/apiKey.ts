import { http, requestData } from './http'

export type SyncStatus = 'PENDING' | 'RUNNING' | 'SUCCEEDED' | 'FAILED' | 'DEAD'
export type Group = 'ALL' | 'BOUND' | 'PENDING' | 'FAILED'
export type KeyState = 'ALL' | 'ENABLED' | 'DISABLED'
export type RouteState = 'ACTIVE' | 'STALE' | 'DISABLED'
export type Page<T> = { items: T[]; total: number; page: number; size: number }

export interface CustomerProfile {
  customerCode: string
  customerName: string
  customerType?: string
  contactPerson?: string
  contactPhone?: string
  contactEmail?: string
  region?: string
  remark?: string
}

export interface ApiKeyView extends CustomerProfile {
  id: number
  tenantId: string
  appKey: string
  userId?: number | null
  username?: string | null
  status: Exclude<KeyState, 'ALL'>
  version: number
  grantVersion: number
  authorizedRouteCount: number
  syncStatus: SyncStatus
  effectiveAccessReason: string
  retryCount?: number
  lastError?: string
  bindBy?: string
  bindTime?: string
  unbindTime?: string
}
export interface ApiKeyCreatedView { apiKey: ApiKeyView; plainSecret: string; secretVisibleOnce: true }
export interface ApiKeySummary { total: number; bound: number; pending: number; failed: number; gatewayConfigured: boolean }
export interface Version { tenantId: string; expectedVersion: number }
export interface Authorization { apiKeyId: number; tenantId: string; routeIds: number[]; version: number; quota: number }

export interface ApiRouteView {
  id: number
  routeCode: string
  sourceCode: string
  operationId?: string
  method: string
  path: string
  serviceName: string
  version: number
  status: RouteState
  authRequired: true
  aclEnabled: true
  syncStatus: SyncStatus
  lastError?: string
  lastSyncedAt?: string
}
export interface SourceSettings {
  displayName: string
  serviceName: string
  documentUrl: string
  credentialSecretRef?: string
  enabled: boolean
}
export interface OpenApiSource extends SourceSettings {
  sourceCode: string
  version: number
  lastSyncStatus: 'NEVER' | SyncStatus
  lastSyncError?: string
  lastSyncedAt?: string
  activeRoutes: number
}
interface Counts { discovered: number; created: number; calibrated: number; skipped: number; stale: number; failed: number }
export interface SourceSyncResult extends Counts { sourceCode: string; errorCode?: string }
export interface ApiRouteSyncSummaryView extends Counts { sources: SourceSyncResult[] }
export interface Preview {
  sourceCode: string
  checksum: string
  discovered: number
  skipped: number
  changes: {routeCode: string; method: string; path: string; operationId?: string; action: 'CREATE'|'WITHDRAW'|'CALIBRATE'}[]
}
export interface GatewayTarget {
  targetCode: string
  attemptCount: number
  status: SyncStatus
  lastError?: string
  updatedAt?: string
}
export interface GatewaySyncFailureView extends GatewayTarget {
  id: string
  tenantId?: string
  resourceType: string
  resourceId: string
  desiredVersion: number
  nextRetryAt?: string
}

const keys = '/system/api-keys'
const routes = '/system/api-routes'
const sources = '/system/openapi-sources'
const failures = '/system/api-gateway-sync/failures'
const slow = {timeout: 90000}
export const apiKeyApi = {
  summary: (tenantId: string) => requestData<ApiKeySummary>(http.get(keys+'/summary',{params:{tenantId}})),
  page: (params: {tenantId: string; group: Group; keyword: string; status: KeyState; page: number; size: number}) =>
    requestData<Page<ApiKeyView>>(http.get(keys,{params})),
  detail: (id: number, tenantId: string) => requestData<ApiKeyView>(http.get(keys+'/'+id,{params:{tenantId}})),
  create: (payload: {tenantId: string; profile: CustomerProfile; appKey: string}) =>
    requestData<ApiKeyCreatedView>(http.post(keys,payload)),
  update: (id: number, payload: Version & {profile: CustomerProfile}) => requestData<ApiKeyView>(http.put(keys+'/'+id,payload)),
  bind: (id: number, payload: Version & {userId: number}) => requestData<ApiKeyView>(http.post(keys+'/'+id+'/bind',payload)),
  unbind: (id: number, payload: Version) => requestData<ApiKeyView>(http.post(keys+'/'+id+'/unbind',payload)),
  enable: (id: number, payload: Version) => requestData<ApiKeyView>(http.post(keys+'/'+id+'/enable',payload)),
  disable: (id: number, payload: Version) => requestData<ApiKeyView>(http.post(keys+'/'+id+'/disable',payload)),
  rotate: (id: number, payload: Version) => requestData<ApiKeyCreatedView>(http.post(keys+'/'+id+'/rotate-secret',payload)),
  remove: (id: number, params: Version) => requestData<void>(http.delete(keys+'/'+id,{params})),
  selection: (id: number, tenantId: string) => requestData<Authorization>(http.get(keys+'/'+id+'/routes',{params:{tenantId}})),
  replace: (id: number, payload: Version & {routeIds: number[]}) =>
    requestData<Authorization>(http.put(keys+'/'+id+'/routes',payload)),
  routes: (params: {page: number; size: number; status: RouteState|'ALL'; keyword?: string; serviceName?: string}) =>
    requestData<Page<ApiRouteView>>(http.get(routes,{params})),
  routeStatus: (id: number) => requestData<{route:ApiRouteView; targets:GatewayTarget[]}>(http.get(routes+'/'+id+'/sync-status')),
  disableRoute: (id:number, expectedVersion:number) =>
    requestData<ApiRouteView>(http.post(routes+'/'+id+'/disable',{expectedVersion})),
  register: (sourceCode:string, routeCode:string) =>
    requestData<SourceSyncResult>(http.post(routes,{sourceCode,routeCode,confirmed:true},slow)),
  sources: () => requestData<OpenApiSource[]>(http.get(sources)),
  createSource: (sourceCode:string, settings:SourceSettings) => requestData<void>(http.post(sources,{sourceCode,settings})),
  updateSource: (code:string, expectedVersion:number, settings:SourceSettings) =>
    requestData<void>(http.put(sources+'/'+encodeURIComponent(code),{expectedVersion,settings})),
  deleteSource: (code:string, expectedVersion:number) =>
    requestData<void>(http.delete(sources+'/'+encodeURIComponent(code),{params:{expectedVersion}})),
  preview: (code:string) => requestData<Preview>(http.post(sources+'/'+encodeURIComponent(code)+'/preview',null,slow)),
  sync: (payload:{sourceCode?:string; confirmed:true; expectedChecksum?:string}) =>
    requestData<ApiRouteSyncSummaryView>(http.post(routes+'/sync',payload,slow)),
  failures: (page:number, size:number) => requestData<Page<GatewaySyncFailureView>>(http.get(failures,{params:{page,size}})),
  retry: (id:string) => requestData<void>(http.post(failures+'/'+encodeURIComponent(id)+'/retry')),
  replay: (id:string) => requestData<void>(http.post(failures+'/'+encodeURIComponent(id)+'/replay')),
}
