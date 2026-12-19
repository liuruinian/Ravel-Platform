import {ref, onUnmounted} from 'vue'
import type {ApiKeyView, SyncStatus} from '@/api/apiKey'

export const syncLabels: Record<SyncStatus, string> = {
  PENDING:'待同步', RUNNING:'同步中', SUCCEEDED:'已同步', FAILED:'同步失败', DEAD:'已入死信',
}
const accessLabels: Record<string,string> = {
  AUTHORIZED:'已授权', NO_GRANTS:'未授权', UNBOUND:'未绑定', DISABLED:'已禁用',
  USER_INACTIVE:'用户不可用', TENANT_INACTIVE:'租户不可用', SUBSCRIPTION_INACTIVE:'订阅失效', DELETED:'已删除',
}
export function accessLabel(key:ApiKeyView) {
  if (key.effectiveAccessReason === 'AUTHORIZED' && key.syncStatus !== 'SUCCEEDED') return '待确认'
  return accessLabels[key.effectiveAccessReason] ?? '状态未知'
}
const errors: Record<string,string> = {
  VALIDATION_ERROR:'请检查必填信息和输入格式。',
  API_KEY_DUPLICATE:'客户编码已存在或 AppKey 已被使用，请更换后重试。',
  API_KEY_TENANT_INACTIVE:'当前企业或订阅不可用，暂时无法增加授权。',
  API_KEY_INVALID_NAME:'AppKey 只允许英文字母、数字、下划线和连字符。',
  API_KEY_USER_INVALID:'用户不属于当前企业或已失效，请刷新后重新选择。',
  API_KEY_ROUTE_QUOTA_EXCEEDED:'授权已超过套餐上限，请减少选择或升级套餐。',
  API_KEY_ROUTE_INVALID:'部分接口已变更，请刷新授权目录后重试。',
  API_KEY_BOUND:'请先解除用户绑定，再删除此凭证。',
  API_KEY_SECRET_NOT_CONFIGURED:'尚未配置 API-Key 主密钥，请联系平台管理员设置 RAVEL_API_KEY_KEK。',
  API_KEY_KEK_UNAVAILABLE:'密钥保护服务不可用，请联系平台管理员检查主密钥配置。',
  API_KEY_KEK_VERSION_UNAVAILABLE:'原主密钥版本不可用，无法轮换。请联系平台管理员。',
  API_KEY_VERSION_CONFLICT:'凭证已被其他人修改，请关闭后重新打开。',
  API_KEY_GRANT_VERSION_CONFLICT:'授权已发生变化，请重新加载最新授权再保存。',
  GATEWAY_SYNC_CONFLICT:'任务状态已改变，请刷新列表。',
  OPENAPI_DOCUMENT_INVALID:'文档格式或接口定义不受支持，请检查 OpenAPI 3.x 文件。',
  OPENAPI_PREVIEW_CHANGED:'文档已变化，请重新预览后再同步。',
  OPENAPI_ADDRESS_DENIED:'文档或上游地址不在允许范围内，请检查 HTTPS 域名和端口。',
  OPENAPI_REFERENCE_INVALID:'凭证引用未绑定到当前文档域名，请检查平台配置。',
  OPENAPI_SOURCE_DUPLICATE:'此来源编码已被占用，请更换编码。',
  OPENAPI_ACTIVE_ROUTES:'请先禁用该来源下的所有生效路由。',
  OPENAPI_TOKEN_MISSING:'未配置文档访问令牌，请检查 Secret 引用。',
  OPENAPI_DNS_FAILED:'无法解析文档或上游域名，请检查 DNS。',
  OPENAPI_FETCH_FAILED:'无法下载文档，请检查地址、TLS 证书及访问凭证。',
  API_ROUTE_CONFLICT:'配置版本已变化，请刷新后重试。',
  API_ROUTE_DUPLICATE:'相同方法和路径已被其他路由占用。',
  APISIX_RESOURCE_NOT_OWNED:'网关已有其他来源或租户的同名资源，已停止覆盖。',
  APISIX_HTTP_401:'网关管理凭证无效，请检查目标配置。',
  APISIX_HTTP_403:'网关管理接口拒绝访问，请检查权限和网络白名单。',
  APISIX_TARGET_UNAVAILABLE:'投递目标已移除或停用，请核对目标配置。',
  APISIX_PROJECTION_FAILED:'暂时无法读取网关所需数据，请检查数据库与迁移状态后重试。',
  APISIX_DELIVERY_FAILED:'网关投递出现异常，请检查目标配置后重试。',
  APISIX_CONNECTION_FAILED:'网关连接超时或不可用。',
}
export function explain(code?:string) { return code ? errors[code] ?? code : '' }
export function failure(error:unknown) {
  const response = (error as {response?:{status?:number;data?:{error?:{code?:string}}}})?.response
  const code = response?.data?.error?.code
  if (code && errors[code]) return errors[code]
  if (response?.status === 403) return '当前账号无操作权限，或该工作空间不可用。'
  if (response?.status === 404) return '记录已不存在，请刷新后重试。'
  if (response?.status === 409) return '记录已被修改，请重新加载后重试。'
  if (response?.status === 400) return '提交的信息未通过校验，请检查输入。'
  return '暂时无法完成请求，请检查网络和服务状态后重试。'
}
export function versionOf(key:ApiKeyView) { return {tenantId:key.tenantId, expectedVersion:key.version} }
export function timeLabel(value?:string) {
  if (!value) return '—'
  const date = new Date(value.replace(' ', 'T').replace(/([+-]\d\d)$/, '$1:00'))
  if (Number.isNaN(date.getTime())) return value.slice(0,16)
  return date.toLocaleString('zh-CN',{month:'2-digit',day:'2-digit',hour:'2-digit',minute:'2-digit',hour12:false})
}
export function useFeedback() {
  const message = ref('')
  let timer: ReturnType<typeof setTimeout>
  function notify(text:string) {
    message.value = text
    clearTimeout(timer)
    timer = setTimeout(() => {message.value = ''}, 3500)
  }
  onUnmounted(() => clearTimeout(timer))
  return {message, notify}
}
