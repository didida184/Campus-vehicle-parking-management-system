<template>
  <section class="page-grid">
    <el-card shadow="never">
      <template #header>
        <div class="section-header">
          <div>
            <strong>用户账户管理</strong>
            <p>管理普通用户、临时账户和到期状态。</p>
          </div>
          <div class="actions">
            <el-button :loading="loading" @click="loadUsers">刷新</el-button>
            <el-button type="primary" @click="openCreateDialog">新增用户</el-button>
          </div>
        </div>
      </template>

      <div class="summary-row">
        <el-statistic title="普通用户" :value="permanentCount" />
        <el-statistic title="临时账户" :value="temporaryCount" />
        <el-statistic title="今日到期" :value="todayExpireCount" />
        <el-statistic title="禁用账户" :value="disabledCount" />
      </div>

      <div class="filter-bar">
        <el-input
          v-model="keyword"
          clearable
          placeholder="搜索姓名、手机号、身份证号"
          style="max-width: 320px"
        />
      </div>

      <el-table v-loading="loading" :data="filteredUsers" stripe>
        <el-table-column prop="name" label="姓名" width="120" />
        <el-table-column prop="phone" label="手机号" width="140" />
        <el-table-column prop="accountType" label="账户类型" width="120">
          <template #default="{ row }">
            <el-tag :type="row.accountType === '临时' ? 'warning' : 'success'">
              {{ row.accountType }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === '正常' ? 'success' : 'danger'">
              {{ row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="expiryDate" label="到期时间" width="180">
          <template #default="{ row }">{{ row.expiryDate || '-' }}</template>
        </el-table-column>
        <el-table-column prop="plateCount" label="绑定车辆数" width="120" />
        <el-table-column prop="remark" label="备注" min-width="180">
          <template #default="{ row }">{{ row.remark || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" @click="openEditDialog(row)">查看/编辑</el-button>
            <el-button text @click="openExpiryDialog(row)">修改有效期</el-button>
            <el-button text type="danger" :disabled="row.status === '禁用'" @click="confirmDisable(row)">
              禁用
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="userDialogVisible" :title="userDialogTitle" width="560px">
      <el-form ref="userFormRef" :model="userForm" :rules="userRules" label-width="96px">
        <el-form-item label="姓名" prop="name">
          <el-input v-model.trim="userForm.name" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model.trim="userForm.phone" maxlength="11" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="身份证号" prop="idCard">
          <el-input v-model.trim="userForm.idCard" placeholder="请输入身份证号" />
        </el-form-item>
        <el-form-item label="账户类型" prop="accountType">
          <el-radio-group v-model="userForm.accountType">
            <el-radio label="永久">永久</el-radio>
            <el-radio label="临时">临时</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="userForm.accountType === '临时'" label="到期时间" prop="expiryDate">
          <el-date-picker
            v-model="userForm.expiryDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择到期日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="登录密码" prop="password">
          <el-input
            v-model="userForm.password"
            show-password
            :placeholder="editingId ? '不修改请留空' : '请输入登录密码'"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="userDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitUserForm">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="expiryDialogVisible" title="修改有效期" width="420px">
      <el-form :model="expiryForm" label-width="96px">
        <el-form-item label="账户类型">
          <el-radio-group v-model="expiryForm.accountType">
            <el-radio label="永久">永久</el-radio>
            <el-radio label="临时">临时</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="expiryForm.accountType === '临时'" label="到期时间">
          <el-date-picker
            v-model="expiryForm.expiryDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择到期日期"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="expiryDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitExpiryForm">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminUserAPI } from '../../api'

const users = ref([])
const loading = ref(false)
const saving = ref(false)
const keyword = ref('')
const userDialogVisible = ref(false)
const expiryDialogVisible = ref(false)
const editingId = ref(null)
const expiryEditingId = ref(null)
const userFormRef = ref(null)

const userForm = reactive({
  name: '',
  phone: '',
  idCard: '',
  accountType: '永久',
  expiryDate: '',
  password: '',
})

const expiryForm = reactive({
  accountType: '永久',
  expiryDate: '',
})

const idCardRegex = /^[1-9]\d{5}(18|19|20)\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])\d{3}[\dXx]$/

const userRules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式错误', trigger: 'blur' },
  ],
  idCard: [
    { required: true, message: '请输入身份证号', trigger: 'blur' },
    { pattern: idCardRegex, message: '身份证号格式错误', trigger: 'blur' },
  ],
  expiryDate: [
    {
      validator: (rule, value, callback) => {
        if (userForm.accountType === '临时' && !value) {
          callback(new Error('请选择到期日期'))
          return
        }
        callback()
      },
      trigger: 'change',
    },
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

const userDialogTitle = computed(() => (editingId.value ? '查看/编辑用户' : '新增用户'))

const filteredUsers = computed(() => {
  const key = keyword.value.trim().toLowerCase()
  if (!key) {
    return users.value
  }

  return users.value.filter((item) =>
    [item.name, item.phone, item.idCard]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(key)),
  )
})

const permanentCount = computed(() => users.value.filter((item) => item.accountType === '永久').length)
const temporaryCount = computed(() => users.value.filter((item) => item.accountType === '临时').length)
const disabledCount = computed(() => users.value.filter((item) => item.status === '禁用').length)
const todayExpireCount = computed(() => {
  const today = new Date().toISOString().slice(0, 10)
  return users.value.filter((item) => item.expiryDate === today).length
})

async function loadUsers() {
  loading.value = true
  try {
    const result = await adminUserAPI.getList()
    users.value = result.data || []
  } catch (error) {
    ElMessage.error(error.message || '获取用户列表失败')
  } finally {
    loading.value = false
  }
}

function openCreateDialog() {
  editingId.value = null
  resetUserForm()
  userDialogVisible.value = true
}

function openEditDialog(row) {
  editingId.value = row.id
  Object.assign(userForm, {
    name: row.name || '',
    phone: row.phone || '',
    idCard: row.idCard || '',
    accountType: row.accountType || '永久',
    expiryDate: row.expiryDate || '',
    password: '',
  })
  userDialogVisible.value = true
}

function openExpiryDialog(row) {
  expiryEditingId.value = row.id
  Object.assign(expiryForm, {
    accountType: row.accountType || '永久',
    expiryDate: row.expiryDate || '',
  })
  expiryDialogVisible.value = true
}

async function submitUserForm() {
  await userFormRef.value?.validate()
  saving.value = true
  try {
    const payload = buildUserPayload(userForm)
    if (editingId.value) {
      await adminUserAPI.update(editingId.value, payload)
      ElMessage.success('用户信息已更新')
    } else {
      await adminUserAPI.create(payload)
      ElMessage.success('用户已新增')
    }

    userDialogVisible.value = false
    await loadUsers()
  } catch (error) {
    ElMessage.error(error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function submitExpiryForm() {
  if (expiryForm.accountType === '临时' && !expiryForm.expiryDate) {
    ElMessage.warning('请选择到期日期')
    return
  }

  saving.value = true
  try {
    await adminUserAPI.updateExpiry(expiryEditingId.value, {
      accountType: expiryForm.accountType,
      expiryDate: expiryForm.accountType === '临时' ? expiryForm.expiryDate : null,
    })
    ElMessage.success('有效期已更新')
    expiryDialogVisible.value = false
    await loadUsers()
  } catch (error) {
    ElMessage.error(error.message || '修改有效期失败')
  } finally {
    saving.value = false
  }
}

async function confirmDisable(row) {
  await ElMessageBox.confirm(`确认禁用用户「${row.name}」吗？`, '禁用确认', {
    type: 'warning',
    confirmButtonText: '禁用',
    cancelButtonText: '取消',
  })

  try {
    await adminUserAPI.disable(row.id)
    ElMessage.success('用户已禁用')
    await loadUsers()
  } catch (error) {
    ElMessage.error(error.message || '禁用失败')
  }
}

function buildUserPayload(source) {
  const payload = {
    name: source.name,
    phone: source.phone,
    idCard: source.idCard,
    accountType: source.accountType,
    expiryDate: source.accountType === '临时' ? source.expiryDate : null,
    password: source.password,
  }
  if (!payload.password) {
    delete payload.password
  }
  return payload
}

function resetUserForm() {
  Object.assign(userForm, {
    name: '',
    phone: '',
    idCard: '',
    accountType: '永久',
    expiryDate: '',
    password: '',
  })
  userFormRef.value?.clearValidate()
}

onMounted(loadUsers)
</script>

<style scoped>
.page-grid {
  display: grid;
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

.actions,
.filter-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.filter-bar {
  margin-bottom: 18px;
}

.summary-row {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 16px;
  margin-bottom: 18px;
  padding: 18px;
  border-radius: 18px;
  background: #f8fafc;
}

@media (max-width: 720px) {
  .section-header {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
