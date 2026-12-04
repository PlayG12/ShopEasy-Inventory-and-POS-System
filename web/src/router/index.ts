import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const ADMIN_ROLES = ['SUPER_ADMIN', 'SYSTEM_ADMIN']

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
      meta: { title: '登录' },
    },
    {
      path: '/change-password',
      name: 'change-password',
      component: () => import('../views/ChangePasswordView.vue'),
      meta: { title: '修改初始密码' },
    },
    {
      path: '/',
      component: () => import('../layout/MainLayout.vue'),
      redirect: '/dashboard',
      children: [
        {
          path: 'dashboard',
          name: 'dashboard',
          component: () => import('../views/DashboardView.vue'),
          meta: { title: '经营概览' },
        },
        {
          path: 'pos',
          name: 'pos',
          component: () => import('../views/PosView.vue'),
          meta: { title: '收银台', roles: ['STORE_MANAGER', 'CASHIER'] },
        },
        {
          path: 'products',
          name: 'products',
          component: () => import('../views/ProductView.vue'),
          meta: { title: '商品管理' },
        },
        {
          path: 'purchases',
          name: 'purchases',
          component: () => import('../views/PurchaseView.vue'),
          meta: { title: '采购入库' },
        },
        {
          path: 'inventory',
          name: 'inventory',
          component: () => import('../views/InventoryView.vue'),
          meta: { title: '库存流水' },
        },
        {
          path: 'members',
          name: 'members',
          component: () => import('../views/MemberView.vue'),
          meta: { title: '会员管理' },
        },
        {
          path: 'reports',
          name: 'reports',
          component: () => import('../views/ReportsView.vue'),
          meta: { title: '经营报表' },
        },
        {
          path: 'users',
          name: 'users',
          component: () => import('../views/UserView.vue'),
          meta: { title: '用户与角色', roles: ADMIN_ROLES },
        },
        {
          path: 'stores',
          name: 'stores',
          component: () => import('../views/StoreView.vue'),
          meta: { title: '门店管理', roles: [...ADMIN_ROLES, 'STORE_MANAGER'] },
        },
        {
          path: 'employees',
          name: 'employees',
          component: () => import('../views/EmployeeView.vue'),
          meta: { title: '员工管理', roles: ADMIN_ROLES },
        },
      ],
    },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()

  if (to.path === '/login') {
    if (!auth.isLoggedIn) {
      return true
    }
    try {
      await auth.ensureSession()
      return auth.mustChangePassword ? '/change-password' : '/dashboard'
    } catch {
      auth.logout()
      return true
    }
  }

  if (!auth.isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  try {
    await auth.ensureSession()
  } catch {
    auth.logout()
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  if (auth.mustChangePassword && to.path !== '/change-password') {
    return '/change-password'
  }
  if (!auth.mustChangePassword && to.path === '/change-password') {
    return '/dashboard'
  }

  const roles = to.meta.roles as string[] | undefined
  if (roles && auth.user && !roles.includes(auth.user.roleCode)) {
    return '/dashboard'
  }

  return true
})

export default router
