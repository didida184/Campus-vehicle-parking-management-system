import { createRouter, createWebHistory } from 'vue-router'
import UploadTheVehicleLicensePlate from '../components/UploadTheVehicleLicensePlate.vue'
import Register from '../views/Register.vue'
import Login from '../views/Login.vue'
import UserProfile from '../views/UserProfile.vue'
import VehicleBinding from '../views/VehicleBinding.vue'
import MapContainer from '../components/MapContainer.vue'
import ParkingBilling from '../views/ParkingBilling.vue'
import ParkingHistory from '../views/ParkingHistory.vue'
import AdminLayout from '../layouts/AdminLayout.vue'
import AdminDashboard from '../views/admin/AdminDashboard.vue'
import AdminParkingSpaces from '../views/admin/AdminParkingSpaces.vue'
import AdminMapMonitor from '../views/admin/AdminMapMonitor.vue'
import AdminUsers from '../views/admin/AdminUsers.vue'
import AdminEmployees from '../views/admin/AdminEmployees.vue'
import AdminMarkLocation from '../views/admin/AdminMarkLocation.vue'
import AdminFeeRule from '../views/admin/AdminFeeRule.vue'
import AdminFeeStats from '../views/admin/AdminFeeStats.vue'

const routes = [
  {
    path: '/',
    name: 'Root',
    component: Login,
    meta: { requiresAuth: false },
  },
  {
    path: '/login',
    name: 'Login',
    component: Login,
    meta: { requiresAuth: false },
  },
  {
    path: '/register',
    name: 'Register',
    component: Register,
    meta: { requiresAuth: false },
  },
  {
    path: '/upload',
    name: 'UploadTheVehicleLicensePlate',
    component: UploadTheVehicleLicensePlate,
    meta: { requiresAuth: false },
  },
  {
    path: '/vehicle-binding',
    name: 'VehicleBinding',
    component: VehicleBinding,
    meta: { requiresAuth: true },
  },
  {
    path: '/map',
    name: 'Map',
    component: MapContainer,
    meta: { requiresAuth: true, userType: 'user' },
  },
  {
    path: '/profile',
    name: 'UserProfile',
    component: UserProfile,
    meta: { requiresAuth: true },
  },
  {
    path: '/parking-billing',
    name: 'ParkingBilling',
    component: ParkingBilling,
    meta: { requiresAuth: true, userType: 'user' },
  },
  {
    path: '/parking-history',
    name: 'ParkingHistory',
    component: ParkingHistory,
    meta: { requiresAuth: true, userType: 'user' },
  },
  {
    path: '/admin',
    component: AdminLayout,
    redirect: '/admin/dashboard',
    meta: { requiresAuth: true, userType: 'admin' },
    children: [
      {
        path: 'dashboard',
        name: 'AdminDashboard',
        component: AdminDashboard,
      },
      {
        path: 'parking-spaces',
        name: 'AdminParkingSpaces',
        component: AdminParkingSpaces,
      },
      {
        path: 'map-monitor',
        name: 'AdminMapMonitor',
        component: AdminMapMonitor,
      },
      {
        path: 'users',
        name: 'AdminUsers',
        component: AdminUsers,
      },
      {
        path: 'employees',
        name: 'AdminEmployees',
        component: AdminEmployees,
      },
      {
        path: 'mark-location',
        name: 'AdminMarkLocation',
        component: AdminMarkLocation,
      },
      {
        path: 'fee-rule',
        name: 'AdminFeeRule',
        component: AdminFeeRule,
      },
      {
        path: 'fee-stats',
        name: 'AdminFeeStats',
        component: AdminFeeStats,
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to, from, next) => {
  const userId = localStorage.getItem('userId')
  const userType = localStorage.getItem('userType')

  if (to.path === '/') {
    next()
    return
  }

  // 注册页面始终允许访问，不判断登录状态
  if (to.path === '/register') {
    next()
    return
  }

  if (to.meta.requiresAuth !== false) {
    if (!userId) {
      next({
        path: '/login',
        query: { redirect: to.fullPath },
      })
      return
    }

    if (to.meta.userType && userType !== to.meta.userType) {
      if (userType === 'user') {
        next('/map')
        return
      }
      if (userType === 'admin') {
        next('/admin/dashboard')
        return
      }
    }
  } else if (userId && to.path === '/login') {
    // 已登录用户访问登录页面时重定向
    next(userType === 'admin' ? '/admin/dashboard' : '/map')
    return
  }

  next()
})

export default router
