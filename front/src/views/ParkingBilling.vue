<template>
  <div class="parking-billing-container">
    <el-card class="billing-card">
      <template #header>
        <div class="card-header">
          <h2 class="billing-title">
            <el-icon><Coin /></el-icon>
            停车计费
          </h2>
          <el-button type="success" @click="$router.push('/map')">
            <el-icon><Back /></el-icon>
            返回地图
          </el-button>
        </div>
      </template>

      <!-- 加载状态 -->
      <div v-if="loading" class="loading-container">
        <el-skeleton :rows="5" animated />
      </div>

      <div v-else>
        <!-- 当前停车状态 -->
        <el-alert
          v-if="currentOrder"
          :title="currentOrder.status === 'PARKING' ? '停车中' : '待支付'"
          :type="currentOrder.status === 'PARKING' ? 'warning' : 'error'"
          :closable="false"
          class="current-order-alert"
        >
          <template #default>
            <div class="order-details">
              <div class="order-row">
                <span class="label">车牌号：</span>
                <span class="value">{{ currentOrder.licensePlate }}</span>
              </div>
              <div class="order-row">
                <span class="label">开始时间：</span>
                <span class="value">{{ formatDateTime(currentOrder.startTime) }}</span>
              </div>
              <div v-if="currentOrder.endTime" class="order-row">
                <span class="label">结束时间：</span>
                <span class="value">{{ formatDateTime(currentOrder.endTime) }}</span>
              </div>
              <div class="order-row">
                <span class="label">停车时长：</span>
                <span class="value">{{ formatDuration(currentOrder.durationMinutes || calcDurationMinutes) }}</span>
              </div>
              <div v-if="currentOrder.amount !== null && currentOrder.status !== 'PARKING'" class="order-row amount-row">
                <span class="label">应付金额：</span>
                <span class="value amount">¥{{ currentOrder.amount }}</span>
              </div>
              <div v-if="currentOrder.status === 'PARKING'" class="order-row">
                <span class="label">实时费用：</span>
                <span class="value realtime-amount">¥{{ realTimeAmount }}</span>
              </div>
            </div>
            <div class="order-actions">
              <el-button
                v-if="currentOrder.status === 'UNPAID'"
                type="success"
                size="large"
                @click="payOrder"
              >
                <el-icon><Money /></el-icon>
                支付订单
              </el-button>
            </div>
          </template>
        </el-alert>

        <!-- 无当前订单 -->
        <el-empty v-else description="暂无停车订单" :image-size="150" />

        <!-- 收费规则说明 -->
        <el-card class="fee-rule-card" shadow="never">
          <template #header>
            <div class="rule-header">
              <el-icon><Document /></el-icon>
              <span>当前收费规则</span>
            </div>
          </template>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="规则名称">
              {{ feeRule.ruleName || '默认规则' }}
            </el-descriptions-item>
            <el-descriptions-item label="免费时长">
              {{ feeRule.freeMinutes }} 分钟
            </el-descriptions-item>
            <el-descriptions-item label="计费单位">
              {{ feeRule.billingUnitMinutes }} 分钟
            </el-descriptions-item>
            <el-descriptions-item label="每小时单价">
              ¥{{ feeRule.hourlyRate }}
            </el-descriptions-item>
            <el-descriptions-item label="每日封顶" :span="2">
              ¥{{ feeRule.dailyCap }}
            </el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 费用计算器 -->
        <el-card class="calculator-card" shadow="never">
          <template #header>
            <div class="calc-header">
              <el-icon><Wallet /></el-icon>
              <span>费用试算</span>
            </div>
          </template>
          <el-form :model="calcForm" label-width="100px" size="default">
            <el-form-item label="停车时长 (分钟)">
              <el-input-number
                v-model="calcForm.durationMinutes"
                :min="1"
                :max="14400"
                :step="15"
                @change="calculateFee"
              />
            </el-form-item>
            <el-divider />
            <el-form-item label="免费时长">
              <span>{{ calcResult.freeMinutes || 0 }} 分钟</span>
            </el-form-item>
            <el-form-item label="计费时长">
              <span>{{ calcResult.billableMinutes || 0 }} 分钟</span>
            </el-form-item>
            <el-form-item label="预估费用">
              <span class="calc-amount">¥{{ calcResult.amount || '0.00' }}</span>
            </el-form-item>
          </el-form>
        </el-card>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Coin,
  Document,
  Wallet,
  Money,
  Back
} from '@element-plus/icons-vue'
import { orderAPI, feeRuleAPI } from '@/api'

const userId = localStorage.getItem('userId')

// 加载状态
const loading = ref(true)

// 当前订单
const currentOrder = ref(null)
const calcDurationMinutes = ref(0)

// 收费规则
const feeRule = reactive({
  ruleName: '默认规则',
  freeMinutes: 15,
  billingUnitMinutes: 30,
  hourlyRate: '4.00',
  dailyCap: '40.00'
})

// 费用计算
const calcForm = reactive({
  durationMinutes: 60
})

const calcResult = reactive({
  freeMinutes: 0,
  billableMinutes: 0,
  amount: '0.00'
})

// 实时费用计算
const realTimeAmount = computed(() => {
  if (!currentOrder.value || currentOrder.value.status !== 'PARKING') return '0.00'
  
  const minutes = calcDurationMinutes.value
  const freeMinutes = feeRule.freeMinutes || 0
  const billableMinutes = Math.max(0, minutes - freeMinutes)
  
  if (billableMinutes === 0) return '0.00'
  
  const units = Math.ceil(billableMinutes / (feeRule.billingUnitMinutes || 30))
  const unitPrice = (parseFloat(feeRule.hourlyRate) || 4) * (feeRule.billingUnitMinutes || 30) / 60
  let amount = units * unitPrice
  
  // 每日封顶
  const capDays = Math.max(1, Math.ceil(minutes / 1440))
  const cap = (parseFloat(feeRule.dailyCap) || 40) * capDays
  if (amount > cap) amount = cap
  
  return amount.toFixed(2)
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

// 加载当前订单
const loadCurrentOrder = async () => {
  try {
    const res = await orderAPI.getCurrent(userId)
    currentOrder.value = res.data
    if (currentOrder.value && currentOrder.value.status === 'PARKING') {
      // 开始实时更新已停车时长
      startDurationTimer()
    }
  } catch (error) {
    console.error('加载当前订单失败:', error)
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

// 计算费用
const calculateFee = async () => {
  try {
    const res = await orderAPI.calculate({ durationMinutes: calcForm.durationMinutes })
    if (res.data) {
      calcResult.freeMinutes = res.data.freeMinutes
      calcResult.billableMinutes = res.data.billableMinutes
      calcResult.amount = res.data.amount
    }
  } catch (error) {
    console.error('费用计算失败:', error)
  }
}

// 开始停车定时器
let durationTimer = null
const startDurationTimer = () => {
  if (durationTimer) clearInterval(durationTimer)
  
  const startTime = new Date(currentOrder.value.startTime).getTime()
  
  durationTimer = setInterval(() => {
    const now = new Date().getTime()
    const minutes = Math.floor((now - startTime) / 60000)
    calcDurationMinutes.value = Math.max(1, minutes)
  }, 1000)
}

// 支付订单
const payOrder = async () => {
  try {
    await ElMessageBox.confirm(`确认支付 ¥${currentOrder.value.amount}？`, '支付确认', {
      confirmButtonText: '确定支付',
      cancelButtonText: '取消',
      type: 'success'
    })
    
    await orderAPI.pay({
      orderId: currentOrder.value.id,
      userId: parseInt(userId)
    })
    
    ElMessage.success('支付成功')
    loadCurrentOrder()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '支付失败')
    }
  }
}

// 初始化
onMounted(async () => {
  await Promise.all([
    loadCurrentOrder(),
    loadFeeRule(),
    calculateFee()
  ])
  loading.value = false
})
</script>

<style scoped>
.parking-billing-container {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px;
}

.billing-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.billing-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
  font-size: 18px;
}

.loading-container {
  padding: 20px;
}

.current-order-alert {
  margin-bottom: 20px;
}

.order-details {
  margin-top: 15px;
}

.order-row {
  margin-bottom: 10px;
  display: flex;
  align-items: center;
}

.order-row .label {
  font-weight: 500;
  color: #606266;
  min-width: 80px;
}

.order-row .value {
  color: #303133;
}

.order-row.amount-row .value {
  font-size: 24px;
  font-weight: bold;
  color: #f56c6c;
}

.order-row .realtime-amount {
  font-size: 20px;
  font-weight: bold;
  color: #e6a23c;
}

.order-actions {
  margin-top: 20px;
  text-align: center;
}

.fee-rule-card,
.calculator-card {
  margin-top: 20px;
}

.rule-header,
.calc-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 500;
}

.calc-amount {
  font-size: 20px;
  font-weight: bold;
  color: #67c23a;
}

.vehicle-card {
  margin-bottom: 10px;
}

.vehicle-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.vehicle-plate {
  display: flex;
  align-items: center;
  gap: 8px;
}

.plate-number {
  font-weight: bold;
  font-size: 16px;
}

.primary-tag {
  margin-left: 8px;
}
</style>
