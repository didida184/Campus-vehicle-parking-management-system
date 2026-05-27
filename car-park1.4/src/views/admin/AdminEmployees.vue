<template>
  <section class="employee-page">
    <el-card shadow="never" class="employee-card">
      <template #header>
        <div class="section-header">
          <div>
            <strong>管理员工</strong>
            <p>维护后台管理员账号，支持员工新增、编辑、删除和快速检索。</p>
          </div>
          <div class="actions">
            <el-button :loading="loading" @click="loadEmployees">刷新</el-button>
            <el-button type="primary" @click="openCreateDialog">新增员工</el-button>
          </div>
        </div>
      </template>

      <div class="summary-row">
        <el-statistic title="员工总数" :value="employees.length" />
        <el-statistic title="今日新增" :value="todayCreatedCount" />
        <el-statistic title="NCWU 工号" :value="ncwuCount" />
      </div>

      <div class="filter-bar">
        <el-input
          v-model="keyword"
          clearable
          placeholder="搜索姓名、工号、手机号、身份证号"
          style="max-width: 360px"
        />
      </div>

      <el-table v-loading="loading" :data="filteredEmployees" stripe>
        <el-table-column prop="employeeNo" label="工号" width="140" />
        <el-table-column prop="name" label="姓名" width="120" />
        <el-table-column prop="phone" label="手机号" width="150" />
        <el-table-column prop="idCard" label="身份证号" min-width="220" show-overflow-tooltip />
        <el-table-column label="状态" width="100">
          <template #default>
            <el-tag type="success">在职</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="190">
          <template #default="{ row }">{{ formatDate(row.createdAt || row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" @click="openEditDialog(row)">编辑</el-button>
            <el-button
              text
              type="danger"
              :disabled="String(row.id) === currentAdminId"
              @click="confirmRemove(row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="工号" prop="employeeNo">
          <el-input v-model.trim="form.employeeNo" placeholder="例如 NCWU000001" />
        </el-form-item>
        <el-form-item label="姓名" prop="name">
          <el-input v-model.trim="form.name" placeholder="请输入员工姓名" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model.trim="form.phone" maxlength="11" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="身份证号" prop="idCard">
          <el-input v-model.trim="form.idCard" placeholder="请输入身份证号" />
        </el-form-item>
        <el-form-item label="登录密码" prop="password">
          <el-input
            v-model="form.password"
            show-password
            :placeholder="editingId ? '不修改请留空' : '请输入登录密码'"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminEmployeeAPI } from '../../api'

const employees = ref([])
const loading = ref(false)
const saving = ref(false)
const keyword = ref('')
const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref(null)
const currentAdminId = localStorage.getItem('userId')

const form = reactive({
  employeeNo: '',
  name: '',
  phone: '',
  idCard: '',
  password: '',
})

const idCardRegex = /^[1-9]\d{5}(18|19|20)\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])\d{3}[\dXx]$/

const rules = {
  employeeNo: [
    { required: true, message: '请输入工号', trigger: 'blur' },
    { pattern: /^NCWU\d{6}$/, message: '工号格式应为 NCWU 加 6 位数字', trigger: 'blur' },
  ],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式错误', trigger: 'blur' },
  ],
  idCard: [
    { required: true, message: '请输入身份证号', trigger: 'blur' },
    { pattern: idCardRegex, message: '身份证号格式错误', trigger: 'blur' },
  ],
  password: [
    {
      validator: (rule, value, callback) => {
        if (!editingId.value && !value) {
          callback(new Error('请输入登录密码'))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
}

const dialogTitle = computed(() => (editingId.value ? '编辑员工' : '新增员工'))

const filteredEmployees = computed(() => {
  const key = keyword.value.trim().toLowerCase()
  if (!key) {
    return employees.value
  }

  return employees.value.filter((item) =>
    [item.employeeNo, item.name, item.phone, item.phoneNumber, item.idCard]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(key)),
  )
})

const todayCreatedCount = computed(() => {
  const today = new Date().toISOString().slice(0, 10)
  return employees.value.filter((item) => String(item.createdAt || item.createTime || '').startsWith(today)).length
})

const ncwuCount = computed(() => employees.value.filter((item) => /^NCWU\d{6}$/.test(item.employeeNo || '')).length)

async function loadEmployees() {
  loading.value = true
  try {
    const result = await adminEmployeeAPI.getList()
    employees.value = result.data || []
  } catch (error) {
    ElMessage.error(error.message || '获取员工列表失败')
  } finally {
    loading.value = false
  }
}

function openCreateDialog() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEditDialog(row) {
  editingId.value = row.id
  Object.assign(form, {
    employeeNo: row.employeeNo || '',
    name: row.name || '',
    phone: row.phone || row.phoneNumber || '',
    idCard: row.idCard || '',
    password: '',
  })
  dialogVisible.value = true
}

async function submitForm() {
  await formRef.value?.validate()
  saving.value = true
  try {
    const payload = {
      employeeNo: form.employeeNo,
      name: form.name,
      phone: form.phone,
      idCard: form.idCard,
      password: form.password,
    }

    if (!payload.password) {
      delete payload.password
    }

    if (editingId.value) {
      await adminEmployeeAPI.update(editingId.value, payload)
      ElMessage.success('员工信息已更新')
    } else {
      await adminEmployeeAPI.create(payload)
      ElMessage.success('员工已新增')
    }

    dialogVisible.value = false
    await loadEmployees()
  } catch (error) {
    ElMessage.error(error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function confirmRemove(row) {
  await ElMessageBox.confirm(`确认删除员工「${row.name}」吗？删除后该账号将无法登录。`, '删除确认', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消',
  })

  try {
    await adminEmployeeAPI.remove(row.id)
    ElMessage.success('员工已删除')
    await loadEmployees()
  } catch (error) {
    ElMessage.error(error.message || '删除失败')
  }
}

function resetForm() {
  Object.assign(form, {
    employeeNo: '',
    name: '',
    phone: '',
    idCard: '',
    password: '',
  })
  formRef.value?.clearValidate()
}

function formatDate(value) {
  if (!value) {
    return '-'
  }
  return String(value).replace('T', ' ').slice(0, 19)
}

onMounted(loadEmployees)
</script>

<style scoped>
.employee-page {
  display: grid;
}

.employee-card {
  border-radius: 20px;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.section-header strong {
  font-size: 18px;
  color: #0f172a;
}

.section-header p {
  margin-top: 6px;
  color: #64748b;
}

.actions {
  display: flex;
  gap: 10px;
}

.summary-row {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 16px;
  margin-bottom: 18px;
  padding: 18px;
  border-radius: 18px;
  background: linear-gradient(135deg, #f8fafc 0%, #eff6ff 100%);
}

.filter-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 18px;
}

@media (max-width: 720px) {
  .section-header {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
