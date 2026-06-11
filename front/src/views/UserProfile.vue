<template>
  <div class="profile-container">
    <el-card class="profile-card">
      <template #header>
        <div class="card-header">
          <h2 class="profile-title">个人信息</h2>
          <div class="header-actions">
            <el-button type="success" @click="$router.push('/map')">
              <el-icon><Back /></el-icon>
              返回地图
            </el-button>
            <el-button type="primary" size="small"  @click="handleEdit">
              <el-icon><Edit /></el-icon>
              编辑
            </el-button>
          </div>
        </div>
      </template>

      <!-- 加载状态 -->
      <div v-if="loading" class="loading-container">
        <el-skeleton :rows="8" animated />
      </div>

      <!-- 用户信息 -->
      <div v-else-if="userInfo" class="profile-content">
        <!-- 基本信息 -->
        <el-descriptions title="基本信息" :column="1" border>
          <el-descriptions-item label="姓名">
            {{ userInfo.name }}
          </el-descriptions-item>
          <el-descriptions-item label="身份证号">
            {{ maskIdCard(userInfo.idCard) }}
          </el-descriptions-item>
          <el-descriptions-item label="手机号">
            {{ maskPhone(userInfo.phone) }}
          </el-descriptions-item>
          <el-descriptions-item v-if="userInfo.accountType" label="账户类型">
            <el-tag :type="userInfo.accountType === 'permanent' ? 'success' : 'warning'">
              {{ userInfo.accountType === 'permanent' ? '永久账户' : '临时账户' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item v-if="userInfo.expiryDate" label="失效时间">
            {{ userInfo.expiryDate }}
          </el-descriptions-item>
          <el-descriptions-item label="注册时间">
            {{ userInfo.createTime || '未知' }}
          </el-descriptions-item>
        </el-descriptions>

        <!-- 绑定车辆 -->
        <div class="vehicles-section">
          <div class="section-header">
            <h3>绑定车辆</h3>
            <el-button type="primary" size="small" @click="showAddVehicleDialog">
              <el-icon><Plus /></el-icon>
              添加车辆
            </el-button>
          </div>

          <div v-if="vehicles.length > 0" class="vehicle-list">
            <el-card
              v-for="vehicle in vehicles"
              :key="vehicle.id"
              class="vehicle-card"
              shadow="hover"
            >
              <div class="vehicle-info">
                <div class="vehicle-plate">
                  <el-icon :size="24" color="#409eff"><Van /></el-icon>
                  <span class="plate-number">{{ vehicle.licensePlate }}</span>
                  <el-tag v-if="vehicle.isPrimary" type="success" size="small" class="primary-tag">
                    主车
                  </el-tag>
                </div>
                <div class="vehicle-actions">
                  <el-button
                    v-if="!vehicle.isPrimary"
                    type="primary"
                    link
                    size="small"
                    @click="setPrimaryVehicle(vehicle.id)"
                  >
                    设为主车
                  </el-button>
                  <el-button
                    type="danger"
                    link
                    size="small"
                    @click="unbindVehicle(vehicle.id)"
                  >
                    解绑
                  </el-button>
                </div>
              </div>
            </el-card>
          </div>

          <el-empty v-else description="暂无绑定车辆" :image-size="100" />
        </div>

        <!-- 操作按钮 -->
        <div class="action-buttons">
          <el-button type="danger" @click="handleLogout">退出登录</el-button>
        </div>
      </div>

      <!-- 错误提示 -->
      <el-empty v-else description="未找到用户信息">
        <el-button type="primary" @click="goToLogin">去登录</el-button>
      </el-empty>
    </el-card>

    <!-- 添加车辆对话框 -->
    <el-dialog
      v-model="addVehicleDialogVisible"
      title="添加车辆"
      width="500px"
    >
      <el-form
        ref="vehicleFormRef"
        :model="vehicleForm"
        :rules="vehicleRules"
        label-width="100px"
      >
        <el-form-item label="车牌号" prop="licensePlate">
          <el-input
            v-model.trim="vehicleForm.licensePlate"
            placeholder="请输入车牌号，例如：豫A12345"
            maxlength="8"
            clearable
          />
        </el-form-item>

        <el-form-item label="是否主车" prop="isPrimary">
          <el-radio-group v-model="vehicleForm.isPrimary">
            <el-radio :value="1">是</el-radio>
            <el-radio :value="0">否</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="addVehicleDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="addingVehicle" @click="handleAddVehicle">
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Edit, Plus, Van, Back } from '@element-plus/icons-vue'
import { userAPI, vehicleAPI } from '../api'

const router = useRouter()
const loading = ref(false)
const userInfo = ref(null)
const vehicles = ref([])

// 添加车辆对话框
const addVehicleDialogVisible = ref(false)
const addingVehicle = ref(false)
const vehicleFormRef = ref(null)

const vehicleForm = reactive({
  licensePlate: '',
  isPrimary: 0
})

// 车牌号验证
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
  vehicleForm.licensePlate = normalizedValue
  callback()
}

const vehicleRules = {
  licensePlate: [
    { required: true, validator: validateLicensePlate, trigger: 'blur' }
  ],
  isPrimary: [
    { required: true, message: '请选择是否为主车', trigger: 'change' }
  ]
}

// 获取用户信息
const fetchUserInfo = async () => {
  const userId = localStorage.getItem('userId')
  const userType = localStorage.getItem('userType')

  if (!userId) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }

  loading.value = true
  try {
    // 根据用户类型调用不同的API
    const result = userType === 'admin'
      ? await userAPI.getAdminInfo(userId)
      : await userAPI.getInfo(userId)

    userInfo.value = result.data
  } catch (error) {
    console.error('获取用户信息错误:', error)
    ElMessage.error(error.message || '获取用户信息失败')
  } finally {
    loading.value = false
  }
}

// 获取绑定车辆列表
const fetchVehicles = async () => {
  const userId = localStorage.getItem('userId')
  if (!userId) return

  try {
    const result = await vehicleAPI.getList(userId)
    vehicles.value = result.data || []
  } catch (error) {
    console.error('获取车辆列表错误:', error)
  }
}

// 身份证号脱敏
const maskIdCard = (idCard) => {
  if (!idCard) return ''
  return idCard.replace(/^(.{6})(.*)(.{4})$/, '$1********$3')
}

// 手机号脱敏
const maskPhone = (phone) => {
  if (!phone) return ''
  return phone.replace(/^(.{3})(.*)(.{4})$/, '$1****$3')
}

// 编辑信息
const handleEdit = () => {
  ElMessage.info('编辑功能开发中...')
}

// 显示添加车辆对话框
const showAddVehicleDialog = () => {
  vehicleForm.licensePlate = ''
  vehicleForm.isPrimary = vehicles.value.length === 0 ? 1 : 0
  addVehicleDialogVisible.value = true
}

// 添加车辆
const handleAddVehicle = async () => {
  if (!vehicleFormRef.value) return

  await vehicleFormRef.value.validate(async (valid) => {
    if (!valid) return

    const userId = localStorage.getItem('userId')
    if (!userId) {
      ElMessage.warning('请先登录')
      return
    }

    addingVehicle.value = true
    try {
      await vehicleAPI.bind({
        userId: Number(userId),
        licensePlate: vehicleForm.licensePlate.trim().toUpperCase(),
        isPrimary: vehicleForm.isPrimary
      })

      ElMessage.success('车辆添加成功')
      addVehicleDialogVisible.value = false
      await fetchVehicles()
    } catch (error) {
      console.error('添加车辆错误:', error)
      ElMessage.error(error.message || '添加失败，请稍后重试')
    } finally {
      addingVehicle.value = false
    }
  })
}

// 设为主车
const setPrimaryVehicle = async (vehicleId) => {
  try {
    await vehicleAPI.setPrimary(vehicleId)
    ElMessage.success('设置成功')
    await fetchVehicles()
  } catch (error) {
    console.error('设置主车错误:', error)
    ElMessage.error(error.message || '设置失败，请稍后重试')
  }
}

// 解绑车辆
const unbindVehicle = async (vehicleId) => {
  try {
    await ElMessageBox.confirm('确定要解绑该车辆吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    await vehicleAPI.unbind(vehicleId)
    ElMessage.success('解绑成功')
    await fetchVehicles()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('解绑车辆错误:', error)
      ElMessage.error(error.message || '解绑失败，请稍后重试')
    }
  }
}

// 退出登录
const handleLogout = () => {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    localStorage.removeItem('userId')
    localStorage.removeItem('userType')
    sessionStorage.clear()
    ElMessage.success('已退出登录')
    router.push('/login')
  }).catch(() => {})
}

// 去登录
const goToLogin = () => {
  router.push('/login')
}

onMounted(() => {
  fetchUserInfo()
  fetchVehicles()
})
</script>

<style scoped>
.profile-container {
  min-height: 100vh;
  padding: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.profile-card {
  max-width: 800px;
  margin: 0 auto;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.profile-title {
  margin: 0;
  color: #303133;
  font-size: 20px;
}

.loading-container {
  padding: 20px;
}

.profile-content {
  padding: 10px 0;
}

.vehicles-section {
  margin-top: 30px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.section-header h3 {
  margin: 0;
  color: #303133;
  font-size: 16px;
}

.vehicle-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.vehicle-card {
  transition: all 0.3s;
}

.vehicle-card:hover {
  transform: translateY(-2px);
}

.vehicle-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.vehicle-plate {
  display: flex;
  align-items: center;
  gap: 10px;
}

.plate-number {
  font-size: 16px;
  font-weight: 500;
  color: #303133;
}

.primary-tag {
  margin-left: 5px;
}

.vehicle-actions {
  display: flex;
  gap: 10px;
}

.action-buttons {
  margin-top: 30px;
  display: flex;
  justify-content: center;
  padding-top: 20px;
  border-top: 1px solid #ebeef5;
}

:deep(.el-descriptions__label) {
  width: 120px;
}
</style>
