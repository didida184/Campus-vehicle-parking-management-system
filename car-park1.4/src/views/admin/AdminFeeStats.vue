<template>
  <div class="fee-stats-container">
    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stats-cards">
      <el-col :span="6">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-content">
            <div class="stat-icon total">
              <el-icon><Document /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-label">总订单数</div>
              <div class="stat-value">{{ stats.totalOrders }}</div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-content">
            <div class="stat-icon paid">
              <el-icon><CircleCheck /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-label">已支付订单</div>
              <div class="stat-value">{{ stats.paidOrders }}</div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-content">
            <div class="stat-icon unpaid">
              <el-icon><Clock /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-label">待支付订单</div>
              <div class="stat-value">{{ stats.unpaidOrders }}</div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-content">
            <div class="stat-icon revenue">
              <el-icon><Coin /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-label">实际收入</div>
              <div class="stat-value amount">¥{{ stats.totalRevenue }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 预期收入卡片 -->
    <el-card class="expected-revenue-card">
      <template #header>
        <div class="card-header">
          <el-icon><Money /></el-icon>
          <span>预期收入</span>
        </div>
      </template>
      <div class="expected-content">
        <div class="expected-label">包含待支付订单的总收入</div>
        <div class="expected-value">¥{{ stats.expectedRevenue }}</div>
      </div>
    </el-card>

    <!-- 日期筛选和订单列表 -->
    <el-card class="orders-card">
      <template #header>
        <div class="card-header">
          <h3 class="card-title">订单明细</h3>
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            @change="loadStats"
          />
        </div>
      </template>

      <!-- 加载状态 -->
      <div v-if="loading" class="loading-container">
        <el-skeleton :rows="10" animated />
      </div>

      <!-- 订单列表 -->
      <el-table v-else :data="orders" style="width: 100%" stripe>
        <el-table-column prop="id" label="订单号" width="80" />
        <el-table-column prop="licensePlate" label="车牌号" width="120" />
        <el-table-column label="停车时间" min-width="200">
          <template #default="{ row }">
            <div class="time-range">
              <div>{{ formatDateTime(row.startTime) }}</div>
              <div v-if="row.endTime" class="end-time">至 {{ formatDateTime(row.endTime) }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="durationMinutes" label="时长" width="100">
          <template #default="{ row }">
            {{ formatDuration(row.durationMinutes) }}
          </template>
        </el-table-column>
        <el-table-column prop="amount" label="金额" width="100">
          <template #default="{ row }">
            <span :class="['amount', row.status === 'PAID' ? 'paid' : 'unpaid']">
              ¥{{ row.amount }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)">
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="paidAt" label="支付时间" width="180">
          <template #default="{ row }">
            {{ row.paidAt ? formatDateTime(row.paidAt) : '-' }}
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import {
  Document,
  CircleCheck,
  Clock,
  Coin,
  Money
} from '@element-plus/icons-vue'
import { feeStatsAPI, orderAPI } from '@/api'

// 加载状态
const loading = ref(true)

// 统计数据
const stats = reactive({
  totalOrders: 0,
  paidOrders: 0,
  unpaidOrders: 0,
  totalRevenue: '0.00',
  expectedRevenue: '0.00'
})

// 订单列表
const orders = ref([])

// 格式化日期
const formatDate = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

// 日期范围
const today = new Date()
const yesterday = new Date(today)
yesterday.setDate(yesterday.getDate() - 7)

const dateRange = ref([
  formatDate(yesterday),
  formatDate(today)
])

// 格式化日期时间
const formatDateTime = (dateTimeStr) => {
  if (!dateTimeStr) return '-'
  const date = new Date(dateTimeStr)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

// 格式化时长
const formatDuration = (minutes) => {
  if (!minutes) return '0 分钟'
  const hours = Math.floor(minutes / 60)
  const mins = minutes % 60
  if (hours > 0) {
    return `${hours}小时${mins}分钟`
  }
  return `${mins}分钟`
}

// 获取状态类型
const getStatusType = (status) => {
  const map = {
    PARKING: 'warning',
    UNPAID: 'danger',
    PAID: 'success'
  }
  return map[status] || 'info'
}

// 获取状态文本
const getStatusText = (status) => {
  const map = {
    PARKING: '停车中',
    UNPAID: '待支付',
    PAID: '已支付'
  }
  return map[status] || status
}

// 加载统计数据
const loadStats = async () => {
  loading.value = true
  try {
    if (!dateRange.value || dateRange.value.length !== 2) {
      return
    }

    const [startDate, endDate] = dateRange.value

    // 加载收费统计
    const statsRes = await feeStatsAPI.getStats(startDate, endDate)
    if (statsRes.data) {
      stats.totalOrders = statsRes.data.totalOrders || 0
      stats.paidOrders = statsRes.data.paidOrders || 0
      stats.unpaidOrders = statsRes.data.unpaidOrders || 0
      stats.totalRevenue = statsRes.data.totalRevenue || '0.00'
      stats.expectedRevenue = statsRes.data.expectedRevenue || '0.00'
    }

    // 加载订单列表
    const ordersRes = await orderAPI.getAllOrders()
    const allOrders = ordersRes.data || []

    // 按日期筛选
    const startDateTime = new Date(startDate).getTime()
    const endDateTime = new Date(endDate).getTime() + 24 * 60 * 60 * 1000 - 1

    orders.value = allOrders.filter(order => {
      if (!order.endTime) return false
      const orderTime = new Date(order.endTime).getTime()
      return orderTime >= startDateTime && orderTime <= endDateTime
    })
  } catch (error) {
    console.error('加载统计数据失败:', error)
  } finally {
    loading.value = false
  }
}

// 初始化
onMounted(() => {
  loadStats()
})
</script>

<style scoped>
.fee-stats-container {
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px;
}

.stats-cards {
  margin-bottom: 20px;
}

.stat-card {
  height: 100%;
}

.stat-content {
  display: flex;
  align-items: center;
  gap: 15px;
}

.stat-icon {
  width: 60px;
  height: 60px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  color: white;
}

.stat-icon.total {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.stat-icon.paid {
  background: linear-gradient(135deg, #11998e 0%, #38ef7d 100%);
}

.stat-icon.unpaid {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

.stat-icon.revenue {
  background: linear-gradient(135deg, #ffd700 0%, #ffed4e 100%);
}

.stat-info {
  flex: 1;
}

.stat-label {
  font-size: 14px;
  color: #909399;
  margin-bottom: 8px;
}

.stat-value {
  font-size: 24px;
  font-weight: bold;
  color: #303133;
}

.stat-value.amount {
  color: #f56c6c;
}

.expected-revenue-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 500;
  font-size: 16px;
}

.expected-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 0;
}

.expected-label {
  font-size: 16px;
  color: #606266;
}

.expected-value {
  font-size: 32px;
  font-weight: bold;
  color: #67c23a;
}

.orders-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  margin: 0;
  font-size: 16px;
}

.loading-container {
  padding: 20px;
}

.time-range {
  font-size: 13px;
}

.time-range .end-time {
  color: #909399;
  margin-top: 4px;
}

.amount {
  font-weight: bold;
}

.amount.paid {
  color: #67c23a;
}

.amount.unpaid {
  color: #f56c6c;
}
</style>
