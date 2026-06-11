<template>
  <div class="vehicle-binding-container">
    <el-card class="binding-card">
      <template #header>
        <h2 class="binding-title">车辆绑定</h2>
      </template>

      <el-alert
        class="binding-tip"
        title="注册完成后可立即绑定车辆，也可以先跳过。"
        type="info"
        :closable="false"
        show-icon
      />

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="100px"
        class="binding-form"
      >
        <el-form-item label="车牌号" prop="licensePlate">
          <el-input
            v-model.trim="form.licensePlate"
            placeholder="请输入车牌号，例如：豫A12345"
            maxlength="8"
            clearable
          />
        </el-form-item>

        <el-form-item label="是否主车" prop="isPrimary">
          <el-radio-group v-model="form.isPrimary">
            <el-radio :value="1">是</el-radio>
            <el-radio :value="0">否</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleSubmit">
            提交绑定
          </el-button>
          <el-button @click="handleSkip">暂不绑定</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { vehicleAPI } from '../api'

const router = useRouter()
const loading = ref(false)
const formRef = ref(null)

const form = reactive({
  userId: '',
  licensePlate: '',
  isPrimary: 1
})

const plateRegex = /^[\u4e00-\u9fa5][A-HJ-NP-Z][A-HJ-NP-Z0-9]{4}[A-HJ-NP-Z0-9\u6302\u5b66\u8b66\u6e2f\u6fb3]$/

const validateLicensePlate = (rule, value, callback) => {
  const normalizedValue = (value || '').trim().toUpperCase()
  if (!normalizedValue) {
    callback(new Error('请输入车牌号'))
    return
  }
  if (!plateRegex.test(normalizedValue)) {
    callback(new Error('请输入正确的车牌号格式'))
    return
  }
  form.licensePlate = normalizedValue
  callback()
}

const rules = {
  licensePlate: [
    { required: true, validator: validateLicensePlate, trigger: 'blur' }
  ],
  isPrimary: [
    { required: true, message: '请选择是否为主车', trigger: 'change' }
  ]
}

onMounted(() => {
  const userId = localStorage.getItem('userId') || sessionStorage.getItem('userId')
  if (userId) {
    form.userId = userId
    return
  }

  ElMessage.warning('未检测到用户信息，请先完成注册')
  window.setTimeout(() => {
    router.push('/register')
  }, 1500)
})

const handleSubmit = async () => {
  if (!formRef.value) {
    return
  }

  await formRef.value.validate(async (valid) => {
    if (!valid) {
      return
    }

    loading.value = true
    try {
      await vehicleAPI.bind({
        userId: Number(form.userId),
        licensePlate: form.licensePlate.trim().toUpperCase(),
        isPrimary: form.isPrimary
      })

      ElMessage.success('车辆绑定成功')
      router.push('/map')
    } catch (error) {
      console.error('绑定错误:', error)
      ElMessage.error(error.message || '绑定失败，请稍后重试')
    } finally {
      loading.value = false
    }
  })
}

const handleSkip = () => {
  ElMessage.info('已跳过车辆绑定')
  router.push('/map')
}
</script>

<style scoped>
.vehicle-binding-container {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 20px;
}

.binding-card {
  width: 100%;
  max-width: 520px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
}

.binding-title {
  text-align: center;
  margin: 0;
  color: #303133;
  font-size: 24px;
}

.binding-tip {
  margin-bottom: 20px;
}

.binding-form {
  margin-top: 8px;
}
</style>
