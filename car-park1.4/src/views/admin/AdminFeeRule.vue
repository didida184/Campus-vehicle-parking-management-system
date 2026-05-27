<template>
  <div class="fee-rule-container">
    <el-card class="rule-card">
      <template #header>
        <div class="card-header">
          <h2 class="rule-title">
            <el-icon><Setting /></el-icon>
            收费规则管理
          </h2>
        </div>
      </template>

      <!-- 加载状态 -->
      <div v-if="loading" class="loading-container">
        <el-skeleton :rows="5" animated />
      </div>

      <div v-else>
        <!-- 当前生效规则 -->
        <el-alert
          title="当前生效规则"
          type="success"
          :closable="false"
          class="current-rule-alert"
        >
          <template #default>
            <el-descriptions :column="2" border>
              <el-descriptions-item label="规则名称">
                {{ currentRule.ruleName }}
              </el-descriptions-item>
              <el-descriptions-item label="免费时长">
                {{ currentRule.freeMinutes }} 分钟
              </el-descriptions-item>
              <el-descriptions-item label="计费单位">
                {{ currentRule.billingUnitMinutes }} 分钟
              </el-descriptions-item>
              <el-descriptions-item label="每小时单价">
                ¥{{ currentRule.hourlyRate }}
              </el-descriptions-item>
              <el-descriptions-item label="每日封顶" :span="2">
                ¥{{ currentRule.dailyCap }}
              </el-descriptions-item>
            </el-descriptions>
          </template>
        </el-alert>

        <!-- 规则说明 -->
        <el-alert
          title="计费公式说明"
          type="info"
          :closable="false"
          class="formula-alert"
        >
          <template #default>
            <div class="formula-content">
              <p>
                <strong>计费逻辑：</strong>
                停车时长减去免费时长后，按计费单位向上取整，再乘以计费单价。
              </p>
              <p>
                <strong>计算公式：</strong>
                费用 = ceil((停车时长 - 免费时长) / 计费单位) × (小时单价 × 计费单位 / 60)
              </p>
              <p>
                <strong>示例：</strong>
                免费时长 15 分钟，计费单位 30 分钟，小时单价 4 元，停车 75 分钟
                <br/>
                计费时长 = 75 - 15 = 60 分钟
                <br/>
                计费单位数 = ceil(60 / 30) = 2
                <br/>
                单位价格 = 4 × 30 / 60 = 2 元
                <br/>
                总费用 = 2 × 2 = 4 元
              </p>
            </div>
          </template>
        </el-alert>

        <!-- 编辑表单 -->
        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-width="120px"
          class="rule-form"
        >
          <el-form-item label="规则名称" prop="ruleName">
            <el-input v-model="form.ruleName" placeholder="请输入规则名称" />
          </el-form-item>

          <el-form-item label="免费时长 (分钟)" prop="freeMinutes">
            <el-input-number
              v-model="form.freeMinutes"
              :min="0"
              :max="120"
              :step="5"
            />
          </el-form-item>

          <el-form-item label="计费单位 (分钟)" prop="billingUnitMinutes">
            <el-input-number
              v-model="form.billingUnitMinutes"
              :min="1"
              :max="120"
              :step="15"
            />
          </el-form-item>

          <el-form-item label="每小时单价 (元)" prop="hourlyRate">
            <el-input-number
              v-model="form.hourlyRate"
              :min="0"
              :max="100"
              :precision="2"
              :step="0.5"
            />
          </el-form-item>

          <el-form-item label="每日封顶 (元)" prop="dailyCap">
            <el-input-number
              v-model="form.dailyCap"
              :min="0"
              :max="500"
              :precision="2"
              :step="5"
            />
          </el-form-item>

          <el-form-item>
            <el-button type="primary" @click="submitForm" :loading="submitting">
              保存规则
            </el-button>
            <el-button @click="resetForm">重置</el-button>
          </el-form-item>
        </el-form>
      </div>
    </el-card>

    <!-- 费用计算器 -->
    <el-card class="calculator-card">
      <template #header>
        <div class="calc-header">
          <el-icon><Wallet /></el-icon>
          <span>费用试算工具</span>
        </div>
      </template>

      <el-form :model="calcForm" label-width="100px">
        <el-form-item label="停车时长 (分钟)">
          <el-input-number
            v-model="calcForm.durationMinutes"
            :min="1"
            :max="1440"
            :step="15"
            @change="calculateFee"
          />
        </el-form-item>

        <el-divider />

        <el-form-item label="免费时长">
          <span>{{ calcResult.freeMinutes }} 分钟</span>
        </el-form-item>

        <el-form-item label="计费时长">
          <span>{{ calcResult.billableMinutes }} 分钟</span>
        </el-form-item>

        <el-form-item label="计费单位数">
          <span>{{ calcResult.units }} 个</span>
        </el-form-item>

        <el-form-item label="单位价格">
          <span>¥{{ calcResult.unitPrice }}</span>
        </el-form-item>

        <el-divider />

        <el-form-item label="预估费用">
          <span class="calc-amount">¥{{ calcResult.amount }}</span>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Setting, Wallet } from '@element-plus/icons-vue'
import { feeRuleAPI } from '@/api'

// 加载状态
const loading = ref(true)
const submitting = ref(false)

// 表单引用
const formRef = ref(null)

// 当前规则
const currentRule = reactive({
  ruleName: '',
  freeMinutes: 0,
  billingUnitMinutes: 0,
  hourlyRate: '0.00',
  dailyCap: '0.00'
})

// 表单数据
const form = reactive({
  ruleName: '',
  freeMinutes: 15,
  billingUnitMinutes: 30,
  hourlyRate: 4.00,
  dailyCap: 40.00
})

// 表单验证规则
const rules = {
  ruleName: [
    { required: true, message: '请输入规则名称', trigger: 'blur' }
  ],
  freeMinutes: [
    { required: true, message: '请输入免费时长', trigger: 'blur' }
  ],
  billingUnitMinutes: [
    { required: true, message: '请输入计费单位', trigger: 'blur' }
  ],
  hourlyRate: [
    { required: true, message: '请输入每小时单价', trigger: 'blur' }
  ],
  dailyCap: [
    { required: true, message: '请输入每日封顶', trigger: 'blur' }
  ]
}

// 费用试算
const calcForm = reactive({
  durationMinutes: 60
})

const calcResult = reactive({
  freeMinutes: 0,
  billableMinutes: 0,
  units: 0,
  unitPrice: '0.00',
  amount: '0.00'
})

// 加载当前规则
const loadCurrentRule = async () => {
  try {
    const res = await feeRuleAPI.getActive()
    if (res.data) {
      Object.assign(currentRule, res.data)
      // 填充表单
      form.ruleName = res.data.ruleName || '收费规则'
      form.freeMinutes = res.data.freeMinutes || 15
      form.billingUnitMinutes = res.data.billingUnitMinutes || 30
      form.hourlyRate = parseFloat(res.data.hourlyRate) || 4
      form.dailyCap = parseFloat(res.data.dailyCap) || 40
    }
  } catch (error) {
    console.error('加载收费规则失败:', error)
  }
}

// 计算费用
const calculateFee = () => {
  const minutes = calcForm.durationMinutes
  const freeMinutes = form.freeMinutes || 0
  const billingUnitMinutes = form.billingUnitMinutes || 30
  const hourlyRate = form.hourlyRate || 4
  const dailyCap = form.dailyCap || 40

  const billableMinutes = Math.max(0, minutes - freeMinutes)
  const units = Math.ceil(billableMinutes / billingUnitMinutes)
  const unitPrice = (hourlyRate * billingUnitMinutes / 60).toFixed(2)
  let amount = (units * parseFloat(unitPrice)).toFixed(2)

  // 每日封顶
  const capDays = Math.max(1, Math.ceil(minutes / 1440))
  const cap = dailyCap * capDays
  if (parseFloat(amount) > cap) {
    amount = cap.toFixed(2)
  }

  calcResult.freeMinutes = freeMinutes
  calcResult.billableMinutes = billableMinutes
  calcResult.units = units
  calcResult.unitPrice = unitPrice
  calcResult.amount = amount
}

// 提交表单
const submitForm = async () => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (!valid) return

    submitting.value = true
    try {
      await feeRuleAPI.save({
        ruleName: form.ruleName,
        freeMinutes: form.freeMinutes,
        billingUnitMinutes: form.billingUnitMinutes,
        hourlyRate: form.hourlyRate,
        dailyCap: form.dailyCap
      })

      ElMessage.success('保存成功')
      loadCurrentRule()
    } catch (error) {
      console.error('保存收费规则失败:', error)
      ElMessage.error(error.message || '保存失败')
    } finally {
      submitting.value = false
    }
  })
}

// 重置表单
const resetForm = () => {
  form.ruleName = '收费规则'
  form.freeMinutes = 15
  form.billingUnitMinutes = 30
  form.hourlyRate = 4
  form.dailyCap = 40
  if (formRef.value) {
    formRef.value.clearValidate()
  }
  calculateFee()
}

// 初始化
onMounted(() => {
  loadCurrentRule()
  calculateFee()
  loading.value = false
})
</script>

<style scoped>
.fee-rule-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.rule-card,
.calculator-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  align-items: center;
  gap: 10px;
}

.rule-title,
.calc-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
  font-size: 18px;
}

.loading-container {
  padding: 20px;
}

.current-rule-alert,
.formula-alert {
  margin-bottom: 20px;
}

.formula-content {
  font-size: 14px;
  line-height: 1.8;
  color: #606266;
}

.formula-content p {
  margin: 8px 0;
}

.rule-form {
  max-width: 500px;
  margin-top: 20px;
}

.calc-amount {
  font-size: 24px;
  font-weight: bold;
  color: #67c23a;
}
</style>
