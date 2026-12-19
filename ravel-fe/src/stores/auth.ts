import {defineStore} from 'pinia'
import {http, requestData} from '@/api/http'

export type SessionUser = { username: string; tenantId: string; roles: string[] }

type LoginResponse = { accessToken: string; tokenType: string; expiresIn: number; tenantId: string; issuedAt: string }

function readClaims(token: string) {
    const strings = (values: unknown) => Array.isArray(values)
        ? values.filter((value): value is string => typeof value === 'string') : []
    try {
        const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
        const bytes = Uint8Array.from(atob(payload.padEnd(Math.ceil(payload.length / 4) * 4, '=')), c => c.charCodeAt(0))
        const decoded = JSON.parse(new TextDecoder().decode(bytes))
        return {tenant: String(decoded.tenant_id ?? ''), roles: strings(decoded.roles), permissions: strings(decoded.permissions)}
    } catch {
        return {tenant: '', roles: [] as string[], permissions: [] as string[]}
    }
}

export const useAuthStore = defineStore('auth', {
    state: () => ({
        accessToken: localStorage.getItem('ravel.accessToken') ?? '',
        tenantId: localStorage.getItem('ravel.tenantId') ?? 'demo',
        username: localStorage.getItem('ravel.username') ?? 'admin',
    }),
    getters: {
        isAuthenticated: state => Boolean(state.accessToken),
        claims: state => readClaims(state.accessToken),
        roles(): string[] { return this.claims.roles },
        isPlatformAdmin(): boolean {
            return this.claims.tenant === (import.meta.env.VITE_PLATFORM_TENANT_ID || 'platform')
                && this.claims.roles.includes('PLATFORM_ADMIN')
        },
        can(): (permission: string) => boolean {
            return permission => this.claims.permissions.includes(permission)
        },
    },
    actions: {
        async login(username: string, password: string, tenantId: string) {
            const response = await requestData<LoginResponse>(http.post('/auth/login', {username, password, tenantId}))
            const token = response.accessToken
            this.accessToken = token
            this.tenantId = response.tenantId
            this.username = username
            localStorage.setItem('ravel.accessToken', token)
            localStorage.setItem('ravel.tenantId', this.tenantId)
            localStorage.setItem('ravel.username', this.username)
            localStorage.removeItem('ravel.roles')
        },
        logout() {
            this.accessToken = ''
            localStorage.removeItem('ravel.accessToken')
            localStorage.removeItem('ravel.roles')
        },
    },
})
