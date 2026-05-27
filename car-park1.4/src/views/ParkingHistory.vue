<template>
  <div class="parking-history-container">
    <el-card class="history-card">
      <template #header>
        <div class="card-header">
          <h2 class="history-title">
            <el-icon><Document /></el-icon>
            停车历史
          </h2>
          <div class="header-actions">
            <el-button type="success" @click="$router.push('/map')">
              <el-icon><Back /></el-icon>
              返回地图
            </el-button>
            <el-radio-group v-model="filterStatus" size="default" @change="loadOrders">
              <el-radio-button label="all">全部</el-radio-button>
              <el-radio-button label="PAID">已支付</el-radio-button>
              <el-radio-button label="UNPAID">待支付</el-radio-button>
            </el-radio-group>
          </div>
        </div>
      </template>

      <!-- 加载状态 -->
      <div v-if="loading" class="loading-container">
        <el-skeleton :rows="10" animated />
      </div>

      <!-- 订单列表 -->
      <div v-else-if="orders.length > 0" class="order-list">
        <el-table :data="orders" style="width: 100%" stripe>
          <el-table-column prop="id" label="订单号" width="80" />
          <el-table-column prop="licensePlate" label="车牌号" width="120" />
          <el-table-column label="停车时间" min-width="180">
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
          <el-table-column label="操作" width="120" fixed="right">
            <template #default="{ row }">
              <div class="action-buttons">
                <el-button
                  v-if="row.status === 'UNPAID'"
                  type="success"
                  size="small"
                  class="action-btn"
                  @click="payOrder(row)"
                >
                  支付
                </el-button>
                
                <el-button
                  type="primary"
                  size="small"
                  class="action-btn"
                  @click="showOrderDetail(row)"
                >详情
                </el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <!-- 空状态 -->
      <el-empty v-else description="暂无停车记录" :image-size="150" />
    </el-card>

    <!-- 订单详情对话框 -->
    <el-dialog
      v-model="detailDialogVisible"
      title="订单详情"
      width="500px"
    >
      <el-descriptions v-if="currentOrder" :column="1" border>
        <el-descriptions-item label="订单号">
          {{ currentOrder.id }}
        </el-descriptions-item>
        <el-descriptions-item label="车牌号">
          {{ currentOrder.licensePlate }}
        </el-descriptions-item>
        <el-descriptions-item label="开始时间">
          {{ formatDateTime(currentOrder.startTime) }}
        </el-descriptions-item>
        <el-descriptions-item v-if="currentOrder.endTime" label="结束时间">
          {{ formatDateTime(currentOrder.endTime) }}
        </el-descriptions-item>
        <el-descriptions-item label="停车时长">
          {{ formatDuration(currentOrder.durationMinutes) }}
        </el-descriptions-item>
        <el-descriptions-item label="费用明细">
          <div class="fee-detail">
            <div>计费规则：{{ feeRule.ruleName }}</div>
            <div>免费时长：{{ feeRule.freeMinutes }} 分钟</div>
            <div>计费单价：¥{{ feeRule.hourlyRate }}/小时</div>
            <div>每日封顶：¥{{ feeRule.dailyCap }}</div>
          </div>
        </el-descriptions-item>
        <el-descriptions-item label="应付金额">
          <span class="total-amount">¥{{ currentOrder.amount }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="订单状态">
          <el-tag :type="getStatusType(currentOrder.status)">
            {{ getStatusText(currentOrder.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item v-if="currentOrder.paidAt" label="支付时间">
          {{ formatDateTime(currentOrder.paidAt) }}
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailDialogVisible = false">关闭</el-button>
        <el-button
          v-if="currentOrder?.status === 'UNPAID'"
          type="success"
          @click="payOrder(currentOrder)"
        >
          立即支付
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Document, Back } from '@element-plus/icons-vue'
import { orderAPI, feeRuleAPI } from '@/api'

const userId = localStorage.getItem('userId')

// 加载状态
const loading = ref(true)

// 订单列表
const orders = ref([])

// 筛选状态
const filterStatus = ref('all')

// 详情对话框
const detailDialogVisible = ref(false)
const currentOrder = ref(null)

// 收费规则
const feeRule = reactive({
  ruleName: '默认规则',
  freeMinutes: 15,
  billingUnitMinutes: 30,
  hourlyRate: '4.00',
  dailyCap: '40.00'
})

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

// 加载订单列表
const loadOrders = async () => {
  loading.value = true
  try {
    const res = await orderAPI.getUserOrders(userId)
    let allOrders = res.data || []
    
    // 筛选
    if (filterStatus.value !== 'all') {
      allOrders = allOrders.filter(order => order.status === filterStatus.value)
    }
    
    orders.value = allOrders
  } catch (error) {
    console.error('加载订单列表失败:', error)
    ElMessage.error('加载订单列表失败')
  } finally {
    loading.value = false
  }
}

// 加载收费规则
const loadFeeRule = async () => {
  try {
    const res = await feeRuleAPI.getActive()
    if (res.data) {
      Object.assign(feeRule, res.data)
    }
  } catch (error) {
    console.error('加载收费规则失败:', error)
  }
}

// 显示订单详情
const showOrderDetail = (order) => {
  currentOrder.value = order
  detailDialogVisible.value = true
}

// 支付订单
const payOrder = async (order) => {
  try {
    const { ElMessageBox } = await import('element-plus')
    await ElMessageBox.confirm(`确认支付 ¥${order.amount}？`, '支付确认', {
      confirmButtonText: '确定支付',
      cancelButtonText: '取消',
      type: 'success'
    })
    
    await orderAPI.pay({
      orderId: order.id,
      userId: parseInt(userId)
    })
    
    ElMessage.success('支付成功')
    loadOrders()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '支付失败')
    }
  }
}

// 初始化
onMounted(() => {
  Promise.all([loadOrders(), loadFeeRule()])
})
</script>

<style scoped>
.parking-history-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.history-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.history-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
  font-size: 18px;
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

.fee-detail {
  font-size: 13px;
  color: #606266;
  line-height: 1.8;
}

.total-amount {
  font-size: 20px;
  font-weight: bold;
  color: #f56c6c;
}

.action-buttons {
  display: flex; /* 使用 flexbox 布局 */
  flex-direction: column; /* 垂直排列按钮 */
  gap: 8px;
}

.action-buttons .el-button + .el-button {
  margin-left: 0;
}

.action-btn {
  width: 100%;
  min-width: 80px;
}

</style>
