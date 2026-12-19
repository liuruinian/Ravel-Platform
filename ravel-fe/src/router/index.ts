import {createRouter, createWebHistory} from 'vue-router'
import {useAuthStore} from '@/stores/auth'

const router = createRouter({
    history: createWebHistory(),
    routes: [
        {path: '/login', name: 'login', component: () => import('@/views/LoginView.vue'), meta: {public: true}},
        {
            path: '/', component: () => import('@/layouts/AppShell.vue'), children: [
                {path: '', redirect: '/dashboard'},
                {path: 'dashboard', name: 'dashboard', component: () => import('@/views/DashboardView.vue')},
                {path: 'tenants', name: 'tenants', component: () => import('@/views/TenantsView.vue')},
                {path: 'users', name: 'users', component: () => import('@/views/UsersView.vue')},
                {
                    path: 'organizations',
                    name: 'organizations',
                    component: () => import('@/views/OrganizationsView.vue')
                },
                {path: 'roles', name: 'roles', component: () => import('@/views/RolesView.vue')},
                {path: 'menus', name: 'menus', component: () => import('@/views/MenusView.vue')},
                {path: 'permissions', name: 'permissions', component: () => import('@/views/PermissionsView.vue')},
                {path: 'assignments', name: 'assignments', component: () => import('@/views/AccessAssignmentsView.vue')},
                {path: 'packages', name: 'packages', component: () => import('@/views/PackagesView.vue')},
                {path: 'files', name: 'files', component: () => import('@/views/FileManagementView.vue')},
                {path: 'code-generation', name: 'code-generation', component: () => import('@/views/CodeGenerationView.vue')},
                {path: 'scheduler', name: 'scheduler', component: () => import('@/views/SchedulerView.vue')},
                {path: 'api-usage', name: 'api-usage', component: () => import('@/views/ApiUsageView.vue')},
                {
                    path: 'api-keys', name: 'api-keys', component: () => import('@/views/api-key/ApiKeyPage.vue'),
                    meta: {title: 'API-Key 管理', permission: 'api-key:read'},
                },
                {
                    path: 'api-routes', name: 'api-routes', component: () => import('@/views/api-key/ApiRoutePage.vue'),
                    meta: {title: 'API 路由', permission: 'api-route:read'},
                },
            ],
        },
    ],
})

router.beforeEach((to) => {
    const auth = useAuthStore()
    if (!to.meta.public && !auth.isAuthenticated) return {name: 'login', query: {redirect: to.fullPath}}
    if (typeof to.meta.permission === 'string' && !auth.can(to.meta.permission)) return {name: 'dashboard'}
    if (to.name === 'login' && auth.isAuthenticated) return {name: 'dashboard'}
})

export default router
