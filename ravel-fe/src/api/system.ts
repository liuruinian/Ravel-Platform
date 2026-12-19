import {http, requestData} from './http'

export type Tenant = { id: string; name: string; status: string; createdAt: string; isolationMode?: string }
export type User = {
    id: number;
    username: string;
    displayName: string;
    email?: string;
    phone?: string;
    status: string;
    orgId?: number
}
export type Organization = { id: number; name: string; parentId?: number; status: string; sortOrder: number }
export type Role = { id: number; code: string; name: string; description?: string; status: string }
export type Menu = {
    id: number;
    parentId?: number;
    name: string;
    path?: string;
    component?: string;
    permission?: string;
    menuType: string;
    icon?: string;
    sortOrder: number;
    visible: boolean;
    status: string
}
export type ProductPackage = {
    id: number;
    code: string;
    name: string;
    description?: string;
    price: number;
    currency: string;
    quotaJson: string;
    status: string
}
export type Permission = {
    id: number; permissionCode: string; permissionType: 'MENU' | 'BUTTON' | 'API' | 'ROW' | 'FIELD'
    resourceCode: string; actionCode?: string; rowPolicyMode?: 'DSL' | 'SQL'; rowPolicyExpression?: string
    fieldName?: string; fieldMaskStrategy?: 'MASK' | 'HASH' | 'PARTIAL' | 'HIDDEN'; status: string
}

export const systemApi = {
    listTenants: () => requestData<Tenant[]>(http.get('/system/tenants')),
    createTenant: (payload: {
        tenantId: string;
        name: string;
        isolationMode?: string
    }) => requestData<Tenant>(http.post('/system/tenants', payload)),
    renameTenant: (id: string, payload: {
        name: string
    }) => requestData<Tenant>(http.put(`/system/tenants/${id}`, payload)),
    suspendTenant: (id: string) => requestData<Tenant>(http.post(`/system/tenants/${id}/suspend`)),
    activateTenant: (id: string) => requestData<Tenant>(http.post(`/system/tenants/${id}/activate`)),
    deleteTenant: (id: string) => requestData<Tenant>(http.delete(`/system/tenants/${id}`)),
    listUsers: () => requestData<User[]>(http.get('/system/users')),
    createUser: (payload: Record<string, unknown>) => requestData<User>(http.post('/system/users', payload)),
    updateUser: (id: number, payload: Record<string, unknown>) => requestData<User>(http.put(`/system/users/${id}`, payload)),
    deleteUser: (id: number) => requestData<void>(http.delete(`/system/users/${id}`)),
    listOrganizations: () => requestData<Organization[]>(http.get('/system/organizations')),
    createOrganization: (payload: Record<string, unknown>) => requestData<Organization>(http.post('/system/organizations', payload)),
    deleteOrganization: (id: number) => requestData<void>(http.delete(`/system/organizations/${id}`)),
    listRoles: () => requestData<Role[]>(http.get('/system/roles')),
    createRole: (payload: Record<string, unknown>) => requestData<Role>(http.post('/system/roles', payload)),
    deleteRole: (id: number) => requestData<void>(http.delete(`/system/roles/${id}`)),
    listMenus: () => requestData<Menu[]>(http.get('/system/menus')),
    createMenu: (payload: Record<string, unknown>) => requestData<Menu>(http.post('/system/menus', payload)),
    updateMenu: (id: number, payload: Record<string, unknown>) => requestData<Menu>(http.put(`/system/menus/${id}`, payload)),
    deleteMenu: (id: number) => requestData<void>(http.delete(`/system/menus/${id}`)),
    listPackages: () => requestData<ProductPackage[]>(http.get('/system/packages')),
    createPackage: (payload: Record<string, unknown>) => requestData<ProductPackage>(http.post('/system/packages', payload)),
    assignPackage: (id: number) => requestData<unknown>(http.put(`/system/tenant/package/${id}`)),
    currentPackage: () => requestData<unknown>(http.get('/system/tenant/package')),
    listPermissions: () => requestData<Permission[]>(http.get('/system/permissions')),
    createPermission: (payload: Record<string, unknown>) => requestData<Permission>(http.post('/system/permissions', payload)),
    assignRolePermissions: (id: number, ids: number[]) => requestData<void>(http.put(`/system/roles/${id}/permissions`, {ids})),
    rolePermissionIds: (id: number) => requestData<number[]>(http.get(`/system/roles/${id}/permissions`)),
    assignRoleMenus: (id: number, ids: number[]) => requestData<void>(http.put(`/system/roles/${id}/menus`, {ids})),
    assignUserRoles: (id: number, ids: number[]) => requestData<void>(http.put(`/system/users/${id}/roles`, {ids})),
}
