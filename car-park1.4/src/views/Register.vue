<template>
  <div class="register-container">
    <el-card class="register-card">
      <template #header>
        <h2 class="register-title">用户注册</h2>
      </template>

      <!-- 角色选择 -->
      <el-radio-group v-model="userType" class="role-selector" @change="handleRoleChange">
        <el-radio-button label="user">普通用户</el-radio-button>
        <el-radio-button label="admin">管理员</el-radio-button>
      </el-radio-group>

      <!-- 管理员注册表单 -->
      <el-form
        v-if="userType === 'admin'"
        ref="adminFormRef"
        :model="adminForm"
        :rules="adminRules"
        label-width="100px"
        class="register-form"
      >
        <el-form-item label="职工号" prop="employeeId">
          <el-input
            v-model="adminForm.employeeId"
            placeholder="请输入职工号（不超过20个字符）"
            maxlength="20"
            clearable
          />
        </el-form-item>

        <el-form-item label="身份证号" prop="idCard">
          <el-input
            v-model="adminForm.idCard"
            placeholder="请输入18位身份证号码"
            maxlength="18"
            clearable
          />
        </el-form-item>

        <el-form-item label="手机号" prop="phone">
          <el-input
            v-model="adminForm.phone"
            placeholder="请输入11位手机号码"
            maxlength="11"
            clearable
          />
        </el-form-item>

        <el-form-item label="姓名" prop="name">
          <el-input
            v-model="adminForm.name"
            placeholder="请输入中文或英文姓名"
            clearable
          />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="adminForm.password"
            type="password"
            placeholder="请输入密码"
            show-password
          />
        </el-form-item>

        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="adminForm.confirmPassword"
            type="password"
            placeholder="请再次输入密码"
            show-password
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleAdminRegister" :loading="loading">
            注册
          </el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <!-- 普通用户注册表单 -->
      <el-form
        v-else
        ref="userFormRef"
        :model="userForm"
        :rules="userRules"
        label-width="120px"
        class="register-form"
      >
        <el-form-item label="账户类型" prop="accountType">
          <el-radio-group v-model="userForm.accountType">
            <el-radio label="temporary">临时账户</el-radio>
            <el-radio label="permanent">永久账户</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="身份证号" prop="idCard">
          <el-input
            v-model="userForm.idCard"
            placeholder="请输入18位身份证号码"
            maxlength="18"
            clearable
          />
        </el-form-item>

        <el-form-item label="手机号" prop="phone">
          <el-input
            v-model="userForm.phone"
            placeholder="请输入11位手机号码"
            maxlength="11"
            clearable
          />
        </el-form-item>

        <el-form-item label="姓名" prop="name">
          <el-input
            v-model="userForm.name"
            placeholder="请输入中文或英文姓名"
            clearable
          />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="userForm.password"
            type="password"
            placeholder="请输入密码"
            show-password
          />
        </el-form-item>

        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="userForm.confirmPassword"
            type="password"
            placeholder="请再次输入密码"
            show-password
          />
        </el-form-item>

        <el-form-item
          v-if="userForm.accountType === 'temporary'"
          label="失效时间"
          prop="expiryDate"
        >
          <el-date-picker
            v-model="userForm.expiryDate"
            type="date"
            placeholder="选择账户失效日期"
            :disabled-date="disabledDate"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleUserRegister" :loading="loading">
            注册
          </el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <div class="login-link">
        已有账号？<el-link type="primary" @click="goToLogin">立即登录</el-link>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authAPI } from '../api'

const router = useRouter()
const userType = ref('user') // 'user' 或 'admin'
const loading = ref(false)

// 管理员表单引用
const adminFormRef = ref(null)
// 用户表单引用
const userFormRef = ref(null)

// 管理员表单数据
const adminForm = reactive({
  employeeId: '',
  idCard: '',
  phone: '',
  name: '',
  password: '',
  confirmPassword: ''
})

// 用户表单数据
const userForm = reactive({
  accountType: 'temporary',
  idCard: '',
  phone: '',
  name: '',
  password: '',
  confirmPassword: '',
  expiryDate: ''
})

// 验证规则 - 管理员
const validateEmployeeId = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入职工号'))
  } else if (value.length > 20) {
    callback(new Error('职工号不能超过20个字符'))
  } else {
    callback()
  }
}

const validateIdCard = (rule, value, callback) => {
  const idCardRegex = /^[1-9]\d{5}(18|19|20)\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])\d{3}[\dXx]$/
  if (!value) {
    callback(new Error('请输入身份证号'))
  } else if (!idCardRegex.test(value)) {
    callback(new Error('请输入正确的18位身份证号码'))
  } else {
    callback()
  }
}

const validatePhone = (rule, value, callback) => {
  const phoneRegex = /^1[3-9]\d{9}$/
  if (!value) {
    callback(new Error('请输入手机号'))
  } else if (!phoneRegex.test(value)) {
    callback(new Error('请输入正确的11位手机号码'))
  } else {
    callback()
  }
}

const validateName = (rule, value, callback) => {
  // 支持中文或英文名（只包含字母、空格和点）
  const chineseNameRegex = /^[\u4e00-\u9fa5]{2,10}$/
  const englishNameRegex = /^[a-zA-Z\s\.]{2,30}$/
  
  if (!value) {
    callback(new Error('请输入姓名'))
  } else if (!chineseNameRegex.test(value) && !englishNameRegex.test(value)) {
    callback(new Error('请输入正确的中文或英文姓名'))
  } else {
    callback()
  }
}

const validateConfirmPassword = (rule, value, callback) => {
  const form = userType.value === 'admin' ? adminForm : userForm
  if (!value) {
    callback(new Error('请再次输入密码'))
  } else if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const adminRules = {
  employeeId: [
    { required: true, validator: validateEmployeeId, trigger: 'blur' }
  ],
  idCard: [
    { required: true, validator: validateIdCard, trigger: 'blur' }
  ],
  phone: [
    { required: true, validator: validatePhone, trigger: 'blur' }
  ],
  name: [
    { required: true, validator: validateName, trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

// 验证规则 - 普通用户
const userRules = {
  accountType: [
    { required: true, message: '请选择账户类型', trigger: 'change' }
  ],
  idCard: [
    { required: true, validator: validateIdCard, trigger: 'blur' }
  ],
  phone: [
    { required: true, validator: validatePhone, trigger: 'blur' }
  ],
  name: [
    { required: true, validator: validateName, trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, validator: validateConfirmPassword, trigger: 'blur' }
  ],
  expiryDate: [
    {
      required: true,
      message: '请选择账户失效时间',
      trigger: 'change',
      validator: (rule, value, callback) => {
        if (userForm.accountType === 'temporary' && !value) {
          callback(new Error('请选择账户失效时间'))
        } else {
          callback()
        }
      }
    }
  ]
}

// 角色切换处理
const handleRoleChange = () => {
  // 清空表单
  handleReset()
}

// 禁用今天之前的日期
const disabledDate = (time) => {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return time.getTime() < today.getTime()
}

// 管理员注册
const handleAdminRegister = async () => {
  if (!adminFormRef.value) return
  
  await adminFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        await authAPI.adminRegister({
          employeeId: adminForm.employeeId,
          idCard: adminForm.idCard,
          phone: adminForm.phone,
          name: adminForm.name,
          password: adminForm.password
        })

        ElMessage.success('管理员注册成功！')
        handleReset() // 重置表单
        router.push('/login')
      } catch (error) {
        console.error('注册错误:', error)
        ElMessage.error(error.message || '注册失败，请稍后重试')
      } finally {
        loading.value = false
      }
    }
  })
}

// 普通用户注册
const handleUserRegister = async () => {
  if (!userFormRef.value) return
  
  await userFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const registerData = {
          accountType: userForm.accountType,
          idCard: userForm.idCard,
          phone: userForm.phone,
          name: userForm.name,
          password: userForm.password
        }

        // 如果是临时账户，添加失效时间
        if (userForm.accountType === 'temporary' && userForm.expiryDate) {
          registerData.expiryDate = formatDate(userForm.expiryDate)
        }

        const result = await authAPI.userRegister(registerData)
        
        ElMessage.success(`${userForm.accountType === 'temporary' ? '临时' : '永久'}账户注册成功！`)
        handleReset()
        // 保存用户ID到本地存储
        if (result.data && result.data.userId) {
          localStorage.setItem('userId', result.data.userId)
        }
        // 跳转到车辆绑定页面
        router.push('/vehicle-binding')
      } catch (error) {
        console.error('注册错误:', error)
        ElMessage.error(error.message || '注册失败，请稍后重试')
      } finally {
        loading.value = false
      }
    }
  })
}

// 格式化日期
const formatDate = (date) => {
  const d = new Date(date)
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

// 重置表单
const handleReset = () => {
  if (userType.value === 'admin' && adminFormRef.value) {
    adminFormRef.value.resetFields()
  } else if (userFormRef.value) {
    userFormRef.value.resetFields()
    // 重置时设置默认失效时间为今天
    if (userForm.accountType === 'temporary') {
      userForm.expiryDate = new Date()
    }
  }
}

// 跳转到登录页
const goToLogin = () => {
  router.push('/login')
}
</script>

<style scoped>
.register-container {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 20px;
}

.register-card {
  width: 100%;
  max-width: 600px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
}

.register-title {
  text-align: center;
  margin: 0;
  color: #303133;
  font-size: 24px;
}

.role-selector {
  display: flex;
  justify-content: center;
  margin-bottom: 30px;
}

.register-form {
  margin-top: 20px;
}

.login-link {
  text-align: center;
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid #ebeef5;
}
</style>
