<template>
  <div class="admin-layout">
    <aside class="admin-sidebar">
      <div class="brand">
        <p class="brand-badge">CAR PARK</p>
        <h1>管理员工作台</h1>
        <span>龙子湖校区停车管理</span>
      </div>

      <el-menu
        :default-active="activeMenu"
        class="admin-menu"
        router
        background-color="#0f172a"
        text-color="#cbd5e1"
        active-text-color="#f8fafc"
      >
        <el-menu-item v-for="item in menuItems" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </el-menu-item>
      </el-menu>
    </aside>

    <div class="admin-main">
      <header class="admin-topbar">
        <div>
          <p class="topbar-label">管理后台</p>
          <h2>{{ pageTitle }}</h2>
        </div>

        <div class="topbar-actions">
          <el-button @click="$router.push('/upload')">返回识别页</el-button>
          <el-button type="danger" plain @click="handleLogout">退出账号</el-button>
          <el-avatar :size="40">管</el-avatar>
        </div>
      </header>

      <main class="admin-content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  DataAnalysis,
  Location,
  Management,
  OfficeBuilding,
  User,
  Plus,
  Coin,
  Document,
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()

const menuItems = [
  {
    path: '/admin/dashboard',
    label: '首页总览',
    icon: DataAnalysis,
    title: '停车场运行概览',
  },
  {
    path: '/admin/parking-spaces',
    label: '车位管理',
    icon: Management,
    title: '车位状态与信息管理',
  },
  {
    path: '/admin/map-monitor',
    label: '地图监控',
    icon: Location,
    title: '地图态势与区域监控',
  },
  {
    path: '/admin/mark-location',
    label: '标记位置',
    icon: Plus,
    title: '添加新停车位',
  },
  {
    path: '/admin/users',
    label: '用户管理',
    icon: User,
    title: '用户账户与有效期管理',
  },
  {
    path: '/admin/employees',
    label: '管理员工',
    icon: OfficeBuilding,
    title: '后台员工账号管理',
  },
  {
    path: '/admin/fee-rule',
    label: '收费规则',
    icon: Coin,
    title: '停车收费规则配置',
  },
  {
    path: '/admin/fee-stats',
    label: '收费统计',
    icon: Document,
    title: '收入统计与订单分析',
  },
]

const activeMenu = computed(() => route.path)

const pageTitle = computed(() => {
const current = menuItems.find((item) => route.path.startsWith(item.path))
return current?.title || '管理员工作台'
})

async function handleLogout() {
  try {
    await ElMessageBox.confirm('确认退出当前管理员账号吗？', '退出登录', {
      type: 'warning',
      confirmButtonText: '退出',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }

  localStorage.removeItem('userId')
  localStorage.removeItem('userType')
  localStorage.removeItem('token')
  localStorage.removeItem('adminId')
  localStorage.removeItem('adminInfo')
  ElMessage.success('已退出登录')
  router.replace('/login')
}
</script>

<style scoped>
.admin-layout {
  min-height: 100vh;
  background:
    radial-gradient(circle at top left, rgba(59, 130, 246, 0.08), transparent 28%),
    linear-gradient(180deg, #e2e8f0 0%, #f8fafc 30%, #f8fafc 100%);
}

.admin-sidebar {
  position: fixed;
  top: 0;
  left: 0;
  width: 260px;
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, #0f172a 0%, #111827 100%);
  color: #f8fafc;
  padding: 24px 16px;
  border-right: 1px solid rgba(148, 163, 184, 0.18);
  overflow-y: auto;
  z-index: 100;
}

.brand {
  padding: 8px 12px 24px;
}

.brand-badge {
  display: inline-block;
  padding: 4px 8px;
  border-radius: 999px;
  background: rgba(56, 189, 248, 0.14);
  color: #7dd3fc;
  font-size: 12px;
  letter-spacing: 0.12em;
}

.brand h1 {
  margin: 14px 0 6px;
  font-size: 24px;
  font-weight: 700;
  color: #f8fafc;
}

.brand span {
  color: #94a3b8;
  font-size: 13px;
}

.admin-menu {
  border-right: none;
  background: transparent;
}

.admin-main {
  min-width: 0;
  display: flex;
  flex-direction: column;
  margin-left: 260px; /* 为固定侧边栏留出空间 */
  width: calc(100vw - 260px); /* 确保主内容区宽度正确 */
  min-height: 100vh;
}

.admin-topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 24px 28px 18px;
  background: transparent;
}

.topbar-label {
  font-size: 13px;
  color: #64748b;
  text-transform: uppercase;
  letter-spacing: 0.12em;
}

.admin-topbar h2 {
  margin-top: 6px;
  font-size: 28px;
  font-weight: 700;
  color: #0f172a;
}

.topbar-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.admin-content {
  padding: 0 28px 28px;
  flex: 1; /* 让内容区域填充剩余空间 */
}

@media (max-width: 960px) {
  .admin-layout {
    display: flex;
    flex-direction: column;
  }

  .admin-sidebar {
    position: relative;
    width: 100%;
    height: auto;
    padding: 16px;
    border-right: none;
    border-bottom: 1px solid rgba(148, 163, 184, 0.18);
  }

  .brand {
    padding: 0 0 16px;
  }

  .brand h1 {
    font-size: 20px;
    margin: 10px 0 4px;
  }

  .admin-menu {
    display: flex;
    overflow-x: auto;
    gap: 8px;
    padding: 8px 0;
  }

  .admin-menu :deep(.el-menu-item) {
    flex-shrink: 0;
    padding: 0 12px;
  }

  .admin-main {
    margin-left: 0;
    width: 100vw;
  }

  .admin-topbar {
    padding: 16px;
    flex-wrap: wrap;
  }

  .topbar-label {
    font-size: 12px;
  }

  .admin-topbar h2 {
    font-size: 22px;
  }

  .admin-content {
    padding: 0 16px 16px;
  }
}
</style>
