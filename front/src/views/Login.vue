<template>
  <div class="login-container">
    <el-card class="login-card">
      <template #header>
        <h2 class="login-title">用户登录</h2>
      </template>

      <!-- 角色选择 -->
      <el-radio-group v-model="userType" class="role-selector" @change="handleRoleChange">
        <el-radio-button label="user">普通用户</el-radio-button>
        <el-radio-button label="admin">管理员</el-radio-button>
      </el-radio-group>

      <!-- 普通用户登录表单 -->
      <el-form
        v-if="userType === 'user'"
        ref="userFormRef"
        :model="userForm"
        :rules="userRules"
        label-width="100px"
        class="login-form"
      >
        <el-form-item label="身份证号" prop="idCard">
          <el-input
            v-model="userForm.idCard"
            placeholder="请输入18位身份证号码"
            maxlength="18"
            clearable
          />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="userForm.password"
            type="password"
            placeholder="请输入密码"
            show-password
            @keyup.enter="handleUserLogin"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleUserLogin" :loading="loading">
            登录
          </el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <!-- 管理员登录表单 -->
      <el-form
        v-else
        ref="adminFormRef"
        :model="adminForm"
        :rules="adminRules"
        label-width="100px"
        class="login-form"
      >
        <el-form-item label="职工号" prop="employeeId">
          <el-input
            v-model="adminForm.employeeId"
            placeholder="请输入职工号"
            maxlength="20"
            clearable
          />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="adminForm.password"
            type="password"
            placeholder="请输入密码"
            show-password
            @keyup.enter="handleAdminLogin"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleAdminLogin" :loading="loading">
            登录
          </el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <div class="register-link">
        还没有账号？<el-link type="primary" @click="goToRegister">立即注册</el-link>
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

// 用户表单引用
const userFormRef = ref(null)
// 管理员表单引用
const adminFormRef = ref(null)

// 用户表单数据
const userForm = reactive({
  idCard: '',
  password: ''
})

// 管理员表单数据
const adminForm = reactive({
  employeeId: '',
  password: ''
})

// 验证规则 - 用户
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

const userRules = {
  idCard: [
    { required: true, validator: validateIdCard, trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ]
}

// 验证规则 - 管理员
const adminRules = {
  employeeId: [
    { required: true, message: '请输入职工号', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ]
}

// 角色切换处理
const handleRoleChange = () => {
  handleReset()
}

// 普通用户登录
const handleUserLogin = async () => {
  if (!userFormRef.value) return

  await userFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const result = await authAPI.userLogin({
          idCard: userForm.idCard,
          password: userForm.password
        })

        ElMessage.success('登录成功！')
        // 保存用户ID到本地存储
        if (result.data && result.data.userId) {
          localStorage.setItem('userId', result.data.userId)
          localStorage.setItem('userType', 'user')
        }
        // 跳转到地图页面
        router.push('/map')
      } catch (error) {
        console.error('登录错误:', error)
        ElMessage.error(error.message || '登录失败，请检查身份证号和密码')
      } finally {
        loading.value = false
      }
    }
  })
}

// 管理员登录
const handleAdminLogin = async () => {
  if (!adminFormRef.value) return

  await adminFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const result = await authAPI.adminLogin({
          employeeId: adminForm.employeeId,
          password: adminForm.password
        })

        ElMessage.success('管理员登录成功！')
        // 保存管理员ID到本地存储
        if (result.data && result.data.adminId) {
          localStorage.setItem('userId', result.data.adminId)
          localStorage.setItem('userType', 'admin')
        }
        // 跳转到管理员工作台
        router.push('/admin/dashboard')
      } catch (error) {
        console.error('登录错误:', error)
        ElMessage.error(error.message || '登录失败，请检查职工号和密码')
      } finally {
        loading.value = false
      }
    }
  })
}

// 重置表单
const handleReset = () => {
  if (userType.value === 'admin' && adminFormRef.value) {
    adminFormRef.value.resetFields()
  } else if (userFormRef.value) {
    userFormRef.value.resetFields()
  }
}

// 跳转到注册页
const goToRegister = () => {
  router.push('/register')
}
</script>

<style scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background: linear-gradient(135deg, #66cdea 0%, #4b4bad 100%);
  padding: 20px;
}

.login-card {
  width: 100%;
  max-width: 500px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
}

.login-title {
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

.login-form {
  margin-top: 20px;
}

.register-link {
  text-align: center;
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid #ebeef5;
}
</style>
