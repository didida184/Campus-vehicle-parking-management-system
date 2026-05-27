<template>
  <section class="page-grid">
    <el-card shadow="never" class="spot-card">
      <template #header>
        <div class="section-header">
          <div>
            <strong>车位状态总表</strong>
            <p>支持按区域、状态和编号快速筛选，并可直接查看、编辑和纠正状态。</p>
          </div>
          <div class="actions">
            <el-button :loading="loading" @click="fetchParkingSpaces">刷新</el-button>
          </div>
        </div>
      </template>

      <div class="summary-row">
        <el-statistic title="车位总数" :value="parkingSpaces.length" />
        <el-statistic title="空闲" :value="summary.free" />
        <el-statistic title="占用" :value="summary.occupied" />
        <el-statistic title="维护" :value="summary.maintenance" />
      </div>

      <div class="filter-bar">
        <el-select v-model="filters.zone" placeholder="选择区域" style="width: 160px">
          <el-option label="全部区域" value="all" />
          <el-option label="A 区" value="A" />
          <el-option label="B 区" value="B" />
          <el-option label="C 区" value="C" />
        </el-select>

        <el-select v-model="filters.status" placeholder="选择状态" style="width: 160px">
          <el-option label="全部状态" value="all" />
          <el-option label="空闲" value="空闲" />
          <el-option label="占用" value="占用" />
          <el-option label="维护" value="维护" />
        </el-select>

        <el-input
          v-model="filters.keyword"
          placeholder="搜索车位编号、ID、区域或车牌"
          clearable
          style="max-width: 320px"
        />
      </div>

      <el-table :data="filteredSpaces" stripe v-loading="loading" row-key="id">
        <el-table-column prop="number" label="车位编号" width="140" show-overflow-tooltip />
        <el-table-column prop="id" label="ID" width="90" />
        <el-table-column prop="zone" label="区域" width="100">
          <template #default="{ row }">
            <el-tag type="info">{{ row.zone }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="tagTypeMap[row.status] || 'info'">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="licensePlate" label="当前车牌" width="160">
          <template #default="{ row }">{{ row.licensePlate || '-' }}</template>
        </el-table-column>
        <el-table-column prop="updatedAt" label="最后更新时间" width="180">
          <template #default="{ row }">{{ formatDate(row.updatedAt) }}</template>
        </el-table-column>
        <el-table-column prop="position" label="坐标" min-width="220">
          <template #default="{ row }">{{ row.positionText }}</template>
        </el-table-column>
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" @click="openViewDialog(row)">查看</el-button>
            <el-button text @click="openEditDialog(row)">编辑</el-button>
            <el-button text type="warning" @click="openCorrectionDialog(row)">纠正状态</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="viewDialogVisible" title="查看车位详情" width="640px" v-loading="viewLoading">
      <el-descriptions v-if="viewSpot" :column="2" border>
        <el-descriptions-item label="车位 ID">{{ viewSpot.id }}</el-descriptions-item>
        <el-descriptions-item label="车位编号">{{ viewSpot.number }}</el-descriptions-item>
        <el-descriptions-item label="区域">{{ viewSpot.zone }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="tagTypeMap[viewSpot.status] || 'info'">{{ viewSpot.status }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="当前车牌">{{ viewSpot.licensePlate || '-' }}</el-descriptions-item>
        <el-descriptions-item label="最后更新时间">{{ formatDate(viewSpot.updatedAt) }}</el-descriptions-item>
        <el-descriptions-item label="经度">{{ viewSpot.lng ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="纬度">{{ viewSpot.lat ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="坐标" :span="2">{{ viewSpot.positionText }}</el-descriptions-item>
      </el-descriptions>

      <template #footer>
        <el-button @click="viewDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editDialogVisible" title="编辑车位" width="560px">
      <el-form ref="editFormRef" :model="editForm" :rules="editRules" label-width="96px">
        <el-form-item label="车位编号" prop="number">
          <el-input v-model.trim="editForm.number" placeholder="请输入车位编号" />
        </el-form-item>
        <el-form-item label="区域">
          <el-input :model-value="editZone" disabled />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="editForm.status" style="width: 100%">
            <el-option label="空闲" :value="0" />
            <el-option label="占用" :value="1" />
            <el-option label="维护" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="经度" prop="lng">
          <el-input v-model.trim="editForm.lng" placeholder="请输入经度" />
        </el-form-item>
        <el-form-item label="纬度" prop="lat">
          <el-input v-model.trim="editForm.lat" placeholder="请输入纬度" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitEditForm">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="correctionDialogVisible" title="纠正状态" width="460px">
      <el-alert
        type="warning"
        show-icon
        :closable="false"
        title="仅修改车位状态，不会变更编号或坐标。"
        class="dialog-alert"
      />
      <el-form :model="correctionForm" label-width="96px">
        <el-form-item label="当前车位">
          <span>{{ correctionSpot?.number || '-' }}</span>
        </el-form-item>
        <el-form-item label="当前状态">
          <el-tag :type="tagTypeMap[correctionSpot?.status] || 'info'">
            {{ correctionSpot?.status || '-' }}
          </el-tag>
        </el-form-item>
        <el-form-item label="纠正为">
          <el-select v-model="correctionForm.status" style="width: 100%">
            <el-option label="空闲" :value="0" />
            <el-option label="占用" :value="1" />
            <el-option label="维护" :value="2" />
          </el-select>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="correctionDialogVisible = false">取消</el-button>
        <el-button type="warning" :loading="saving" @click="submitCorrectionForm">确认纠正</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { parkingAPI } from '@/api'

const filters = reactive({
  zone: 'all',
  status: 'all',
  keyword: '',
})

const tagTypeMap = {
  空闲: 'success',
  占用: 'danger',
  维护: 'warning',
  未知: 'info',
}

const statusTextMap = {
  0: '空闲',
  1: '占用',
  2: '维护',
}

const parkingSpaces = ref([])
const loading = ref(false)
const viewLoading = ref(false)
const saving = ref(false)
const viewDialogVisible = ref(false)
const editDialogVisible = ref(false)
const correctionDialogVisible = ref(false)
const viewSpot = ref(null)
const correctionSpot = ref(null)
const editingId = ref(null)
const correctionId = ref(null)
const editFormRef = ref(null)

const editForm = reactive({
  number: '',
  status: 0,
  lng: '',
  lat: '',
})

const correctionForm = reactive({
  status: 0,
})

const editRules = {
  number: [{ required: true, message: '请输入车位编号', trigger: 'blur' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
  lng: [
    { required: true, message: '请输入经度', trigger: 'blur' },
    {
      validator: (_, value, callback) => {
        if (value === '' || value === null || value === undefined || Number.isNaN(Number(value))) {
          callback(new Error('经度必须是数字'))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
  lat: [
    { required: true, message: '请输入纬度', trigger: 'blur' },
    {
      validator: (_, value, callback) => {
        if (value === '' || value === null || value === undefined || Number.isNaN(Number(value))) {
          callback(new Error('纬度必须是数字'))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
}

const summary = computed(() => ({
  free: parkingSpaces.value.filter((item) => item.status === '空闲').length,
  occupied: parkingSpaces.value.filter((item) => item.status === '占用').length,
  maintenance: parkingSpaces.value.filter((item) => item.status === '维护').length,
}))

const editZone = computed(() => deriveZone(editForm.number))

const filteredSpaces = computed(() => {
  const keyword = filters.keyword.trim().toLowerCase()

  return parkingSpaces.value.filter((item) => {
    const matchesZone = filters.zone === 'all' || item.zone === filters.zone
    const matchesStatus = filters.status === 'all' || item.status === filters.status
    const matchesKeyword =
      !keyword ||
      [item.number, item.id, item.zone, item.licensePlate]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(keyword))

    return matchesZone && matchesStatus && matchesKeyword
  })
})

async function fetchParkingSpaces() {
  loading.value = true
  try {
    const result = await parkingAPI.getAllSpots()
    parkingSpaces.value = (result.data || []).map(normalizeSpot)
  } catch (error) {
    parkingSpaces.value = []
    ElMessage.error(error.message || '获取停车位数据失败')
  } finally {
    loading.value = false
  }
}

function normalizeSpot(item) {
  const lng = extractCoordinate(item, 0)
  const lat = extractCoordinate(item, 1)
  const statusCode = normalizeStatusCode(item.status ?? item.statusNum)
  return {
    id: item.id,
    number: item.number || `#${item.id}`,
    zone: deriveZone(item.number),
    statusCode,
    status: statusTextMap[statusCode] || item.statusNum || '未知',
    licensePlate: item.licensePlate || item.plateNumber || '-',
    updatedAt: item.updatedAt,
    lng,
    lat,
    positionText: lng !== null && lat !== null ? `${lng}, ${lat}` : '-',
  }
}

function extractCoordinate(item, index) {
  if (Array.isArray(item.position) && item.position[index] !== undefined && item.position[index] !== null) {
    return Number(item.position[index])
  }

  const fallback = index === 0 ? item.lng : item.lat
  if (fallback === undefined || fallback === null || fallback === '') {
    return null
  }

  const value = Number(fallback)
  return Number.isNaN(value) ? null : value
}

function normalizeStatusCode(value) {
  const numeric = Number(value)
  if (numeric === 0 || numeric === 1 || numeric === 2) {
    return numeric
  }
  return 0
}

function deriveZone(number) {
  if (!number) {
    return '-'
  }

  const match = String(number).trim().match(/^([A-Za-z])/)
  if (match) {
    return match[1].toUpperCase()
  }

  const prefix = String(number).trim().split(/[-_]/)[0]
  return prefix ? prefix.slice(0, 1).toUpperCase() : '-'
}

async function openViewDialog(row) {
  viewDialogVisible.value = true
  viewLoading.value = true
  try {
    const result = await parkingAPI.getSpotDetail(row.id)
    viewSpot.value = normalizeSpot(result.data || row)
  } catch (error) {
    viewSpot.value = row
    ElMessage.error(error.message || '获取车位详情失败')
  } finally {
    viewLoading.value = false
  }
}

function openEditDialog(row) {
  editingId.value = row.id
  Object.assign(editForm, {
    number: row.number || '',
    status: row.statusCode ?? 0,
    lng: row.lng ?? '',
    lat: row.lat ?? '',
  })
  editDialogVisible.value = true
}

function openCorrectionDialog(row) {
  correctionId.value = row.id
  correctionSpot.value = row
  correctionForm.status = row.statusCode ?? 0
  correctionDialogVisible.value = true
}

async function submitEditForm() {
  await editFormRef.value?.validate()
  saving.value = true
  try {
    await parkingAPI.updateSpot(editingId.value, {
      number: editForm.number.trim(),
      status: Number(editForm.status),
      lng: Number(editForm.lng),
      lat: Number(editForm.lat),
    })
    ElMessage.success('车位信息已更新')
    editDialogVisible.value = false
    await fetchParkingSpaces()
  } catch (error) {
    ElMessage.error(error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function submitCorrectionForm() {
  if (correctionForm.status === correctionSpot.value?.statusCode) {
    ElMessage.info('状态未变化，无需纠正')
    return
  }

  try {
    await ElMessageBox.confirm(
      `确认将车位「${correctionSpot.value?.number || correctionId.value}」状态纠正为「${statusTextMap[correctionForm.status]}」吗？`,
      '状态纠正确认',
      {
        type: 'warning',
        confirmButtonText: '确认',
        cancelButtonText: '取消',
      },
    )
  } catch {
    return
  }

  saving.value = true
  try {
    await parkingAPI.correctSpotStatus(correctionId.value, {
      status: Number(correctionForm.status),
    })
    ElMessage.success('车位状态已纠正')
    correctionDialogVisible.value = false
    await fetchParkingSpaces()
  } catch (error) {
    ElMessage.error(error.message || '纠正状态失败')
  } finally {
    saving.value = false
  }
}

function formatDate(value) {
  if (!value) {
    return '-'
  }
  const text = String(value).replace('T', ' ')
  return text.slice(0, 19)
}

onMounted(fetchParkingSpaces)
</script>

<style scoped>
.page-grid {
  display: grid;
}

.spot-card {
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

.actions,
.filter-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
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
  background: linear-gradient(135deg, #f8fafc 0%, #eff6ff 100%);
}

.dialog-alert {
  margin-bottom: 16px;
}

@media (max-width: 720px) {
  .section-header {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
