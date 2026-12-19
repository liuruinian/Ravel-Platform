import {defineStore} from 'pinia'
import {http, requestData} from '@/api/http'

export type SessionUser = { username: string; tenantId: string; roles: string[] }

type LoginResponse = { accessToken: string; tokenType: string; expiresIn: number; tenantId: string; issuedAt: string }

function readTokenRoles(token: string): string[] {
    try {
        const payload = token.split('.')[1]
        const decoded = JSON.parse(decodeURIComponent(atob(payload.replace(/-/g, '+').replace(/_/g, '/')
            .padEnd(Math.ceil(payload.length / 4) * 4, '='))
            .split('').map(character => `%${(`00${character.charCodeAt(0).toString(16)}`).slice(-2)}`).join('')))
        return Array.isArray(decoded.roles) ? decoded.roles.filter((role: unknown): role is string => typeof role === 'string') : []
    } catch {
        return []
    }
}

export const useAuthStore = defineStore('auth', {
    state: () => ({
        accessToken: localStorage.getItem('ravel.accessToken') ?? '',
        tenantId: localStorage.getItem('ravel.tenantId') ?? 'demo',
        username: localStorage.getItem('ravel.username') ?? 'admin',
        roles: JSON.parse(localStorage.getItem('ravel.roles') ?? '["PLATFORM_ADMIN"]') as string[],
    }),
    getters: {isAuthenticated: (state) => Boolean(state.accessToken)},
    actions: {
        async login(username: string, password: string, tenantId: string) {
            const response = await requestData<LoginResponse>(http.post('/auth/login', {username, password, tenantId}))
            const token = response.accessToken
            this.accessToken = token
            this.tenantId = response.tenantId
            this.username = username
            this.roles = readTokenRoles(token)
            localStorage.setItem('ravel.accessToken', token)
            localStorage.setItem('ravel.tenantId', this.tenantId)
            localStorage.setItem('ravel.username', this.username)
            localStorage.setItem('ravel.roles', JSON.stringify(this.roles))
        },
        logout() {
            this.accessToken = ''
            localStorage.removeItem('ravel.accessToken')
            localStorage.removeItem('ravel.roles')
        },
    },
})
