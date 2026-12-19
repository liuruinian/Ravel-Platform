import axios from 'axios'
import router from '@/router'
import {useAuthStore} from '@/stores/auth'

export const http = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL ?? '/api',
    timeout: 12000,
})

http.interceptors.request.use((config) => {
    const auth = useAuthStore()
    const isLoginRequest = config.url?.endsWith('/auth/login') ?? false
    if (auth.accessToken && !isLoginRequest) config.headers.Authorization = `Bearer ${auth.accessToken}`
    // The login command carries the tenant selected in its request body. A
    // stale tenant from a previous session must not be added to that request,
    // otherwise switching from demo to platform is rejected as a mismatch.
    if (auth.tenantId && !isLoginRequest) config.headers['X-Tenant-Id'] = auth.tenantId
    return config
})

http.interceptors.response.use(
    (response) => response.data,
    (error) => {
        if (error.response?.status === 401) {
            useAuthStore().logout()
            router.push({name: 'login', query: {redirect: router.currentRoute.value.fullPath}})
        }
        return Promise.reject(error)
    },
)

export type ApiResponse<T> = { success: boolean; data: T; error?: { code: string; message: string }; traceId?: string }

export async function requestData<T>(promise: Promise<unknown>): Promise<T> {
    const body: any = await promise
    return body?.data !== undefined && (body?.success !== undefined || body?.error !== undefined)
        ? body.data as T
        : body as T
}
