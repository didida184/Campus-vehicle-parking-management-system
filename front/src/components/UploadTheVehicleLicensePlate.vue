<template>
  <div id="app">
    <el-container>
      <el-header>
        <h1>🚗 车辆进出校测试系统</h1>
        <div class="header-actions">
          <el-button @click="$router.push('/admin/dashboard')">管理员工作台</el-button>
          <el-button type="primary" plain @click="$router.push('/register')">
            注册
          </el-button>
        </div>
      </el-header>
      
      <el-main>
        <el-row :gutter="20">
          <!-- 图片上传区域 -->
          <el-col :span="12">
            <el-card>
              <template #header>
                <div class="card-header">
                  <span>车牌识别</span>
                </div>
              </template>
              
              <el-upload
                class="upload-demo"
                drag
                action=""
                :auto-upload="false"
                :on-change="handleFileChange"
                :limit="1"
              >
                <el-icon class="el-icon--upload"><upload-filled /></el-icon>
                <div class="el-upload__text">
                  拖拽车牌图片到此处或<em>点击上传</em>
                </div>
              </el-upload>
              
              <div v-if="previewImage" class="image-preview">
                <img :src="previewImage" alt="预览图" />
              </div>
              
              <!-- 进出校选择 -->
              <div class="action-selector">
                <el-radio-group v-model="actionType" size="large">
                  <el-radio-button label="enter">
                    <el-icon><bottom /></el-icon>
                    进校
                  </el-radio-button>
                  <el-radio-button label="exit">
                    <el-icon><top /></el-icon>
                    出校
                  </el-radio-button>
                </el-radio-group>
              </div>
              
              <el-button 
                type="primary" 
                @click="submitRecognition" 
                :disabled="!selectedFile"
                :loading="loading"
                style="margin-top: 20px; width: 100%"
                size="large"
              >
                {{ loading ? '识别中...' : '提交识别' }}
              </el-button>
            </el-card>
          </el-col>
          
          <!-- 识别结果区域 -->
          <el-col :span="12">
            <el-card>
              <template #header>
                <div class="card-header">
                  <span>识别结果</span>
                </div>
              </template>
              
              <div v-if="result" class="result-container">
                <!-- 车牌号码 -->
                <div class="license-plate-display">
                  <div class="plate-label">识别到的车牌</div>
                  <div class="plate-number">{{ result.licensePlate || '未识别到车牌' }}</div>
                </div>
                
                <!-- 操作类型 -->
                <el-descriptions :column="1" border>
                  <el-descriptions-item label="操作类型">
                    <el-tag :type="actionType === 'enter' ? 'success' : 'warning'">
                      {{ actionType === 'enter' ? '进校' : '出校' }}
                    </el-tag>
                  </el-descriptions-item>
                  
                  <!-- 状态信息 -->
                  <el-descriptions-item label="车辆状态">
                    <div class="status-list">
                      <el-tag 
                        v-for="status in result.statuses" 
                        :key="status.code"
                        :type="getStatusTagType(status.code)"
                        effect="dark"
                        class="status-tag"
                      >
                        {{ status.message }}
                      </el-tag>
                      <el-empty 
                        v-if="!result.statuses || result.statuses.length === 0" 
                        description="车辆状态正常" 
                        :image-size="80"
                      />
                    </div>
                  </el-descriptions-item>
                  
                  <el-descriptions-item label="识别时间">
                    {{ result.recognizedAt }}
                  </el-descriptions-item>
                </el-descriptions>
                
                <!-- 操作建议 -->
                <el-alert
                  v-if="result.statuses && result.statuses.length > 0"
                  title="需要处理"
                  type="warning"
                  :closable="false"
                  show-icon
                  style="margin-top: 15px"
                >
                  <template #default>
                    <div v-for="status in result.statuses" :key="status.code">
                      {{ getActionSuggestion(status.code) }}
                    </div>
                  </template>
                </el-alert>
                
                <el-alert
                  v-else
                  title="车辆状态正常，可以放行"
                  type="success"
                  :closable="false"
                  show-icon
                  style="margin-top: 15px"
                />
              </div>
              
              <el-empty v-else description="请上传图片进行识别" />
            </el-card>
          </el-col>
        </el-row>
        
        <!-- 最近记录 -->
        <el-card style="margin-top: 20px">
          <template #header>
            <div class="card-header">
              <span>最近识别记录</span>
              <el-button type="primary" @click="loadHistory">刷新</el-button>
            </div>
          </template>
          
          <el-table :data="history" stripe style="width: 100%">
            <el-table-column prop="time" label="时间" width="180" />
            <el-table-column prop="licensePlate" label="车牌号" width="150" />
            <el-table-column prop="action" label="操作" width="100">
              <template #default="scope">
                <el-tag :type="scope.row.action === 'enter' ? 'success' : 'warning'">
                  {{ scope.row.action === 'enter' ? '进校' : '出校' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="statuses" label="状态">
              <template #default="scope">
                <el-tag 
                  v-for="status in scope.row.statuses" 
                  :key="status.code"
                  :type="getStatusTagType(status.code)"
                  size="small"
                  style="margin-right: 5px"
                >
                  {{ status.message }}
                </el-tag>
                <span v-if="!scope.row.statuses || scope.row.statuses.length === 0" style="color: #67c23a">
                  ✓ 正常
                </span>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-main>
    </el-container>
  </div>
</template>

<script>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { UploadFilled, Bottom, Top } from '@element-plus/icons-vue'
import { uploadAPI } from '../api'

export default {
  name: 'UploadTheVehicleLicensePlate',
  components: {
    UploadFilled,
    Bottom,
    Top
  },
  setup() {
    const selectedFile = ref(null)
    const previewImage = ref(null)
    const loading = ref(false)
    const result = ref(null)
    const actionType = ref('enter') // 'enter' 进校, 'exit' 出校
    const history = ref([])

    const handleFileChange = (file) => {
      selectedFile.value = file.raw
      previewImage.value = URL.createObjectURL(file.raw)
      // 清空之前的结果
      result.value = null
    }

    const submitRecognition = async () => {
      if (!selectedFile.value) {
        ElMessage.warning('请先选择图片文件')
        return
      }

      loading.value = true
      try {
        const formData = new FormData()
        formData.append('file', selectedFile.value)
        formData.append('action', actionType.value) // 添加操作类型

        const response = await uploadAPI.uploadLicensePlate(formData)

        // 解析后端返回的状态
        const statuses = parseVehicleStatus(response)

        result.value = {
          licensePlate: response.licensePlate || '未识别到车牌',
          action: actionType.value,
          statuses: statuses,
          recognizedAt: new Date().toLocaleString('zh-CN')
        }

        // 添加到历史记录
        addToHistory(result.value)

        // 根据 validationCode 显示不同的消息
        const validationCode = Number(response.validationCode) ?? 0
        if (validationCode === 0) {
          ElMessage.success('识别成功，车辆状态正常，允许通行')
        } else if (validationCode === 1) {
          ElMessage.error('识别成功，但车牌不在数据库中，需要登记')
        } else if (validationCode === 2) {
          ElMessage.warning('识别成功，但存在未结算账单，请先缴费')
        } else if (validationCode === 3) {
          ElMessage.error('识别成功，但车辆状态异常，请联系管理员')
        } else {
          ElMessage.warning('识别成功，但存在未知状态')
        }
      } catch (error) {
        console.error('识别失败:', error)
        ElMessage.error('识别失败: ' + (error.message || '未知错误'))
      } finally {
        loading.value = false
      }
    }

    // 解析车辆状态 - 根据 validationCode 判断
    const parseVehicleStatus = (response) => {
      const statuses = []
      
      // 获取 validationCode，默认为 0（通过），并转换为数字
      const validationCode = Number(response.validationCode) ?? 0
      
      // 根据 validationCode 映射状态
      const statusMap = {
        0: {
          code: 'normal',
          message: '车辆状态正常',
          severity: 'success'
        },
        1: {
          code: 'not_in_database',
          message: '车牌不在数据库中',
          severity: 'error'
        },
        2: {
          code: 'unpaid_bill',
          message: '账单未结算',
          severity: 'warning'
        },
        3: {
          code: 'abnormal_status',
          message: '车辆状态异常',
          severity: 'error'
        }
      }
      
      // 如果 validationCode 不为 0，添加对应的状态
      if (validationCode !== 0 && statusMap[validationCode]) {
        statuses.push(statusMap[validationCode])
      }
      
      return statuses
    }

    // 添加到历史记录
    const addToHistory = (record) => {
      history.value.unshift({
        time: record.recognizedAt,
        licensePlate: record.licensePlate,
        action: record.action,
        statuses: record.statuses
      })
      
      // 只保留最近10条
      if (history.value.length > 10) {
        history.value = history.value.slice(0, 10)
      }
    }

    // 加载历史记录
    const loadHistory = async () => {
      // 实际项目中可以从后端获取
      ElMessage.info('历史记录已刷新')
    }

    // 获取状态标签类型
    const getStatusTagType = (code) => {
      const typeMap = {
        'not_in_database': 'danger',
        'unpaid_bill': 'warning',
        'abnormal_status': 'danger'
      }
      return typeMap[code] || 'info'
    }

    // 获取操作建议
    const getActionSuggestion = (code) => {
      const suggestionMap = {
        'not_in_database': '⚠️ 该车牌未在系统中注册，需要手动登记或拒绝进入',
        'unpaid_bill': '💰 存在未结算账单，请先完成缴费',
        'abnormal_status': '🚫 车辆状态异常，请联系管理员处理'
      }
      return suggestionMap[code] || '请检查车辆状态'
    }

    return {
      selectedFile,
      previewImage,
      loading,
      result,
      actionType,
      history,
      handleFileChange,
      submitRecognition,
      loadHistory,
      getStatusTagType,
      getActionSuggestion
    }
  }
}
</script>

<style>
#app {
  font-family: 'Microsoft YaHei', Arial, sans-serif;
  min-height: 100vh;
  background-color: #f5f7fa;
}

.el-header {
  background-color: #409eff;
  color: white;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  padding: 0 20px;
}

.el-header h1 {
  margin: 0;
  font-size: 24px;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.el-main {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: bold;
  font-size: 16px;
}

.upload-demo {
  margin-bottom: 20px;
}

.image-preview {
  margin-top: 20px;
  text-align: center;
}

.image-preview img {
  max-width: 100%;
  max-height: 300px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.action-selector {
  margin-top: 20px;
  text-align: center;
}

.result-container {
  padding: 10px 0;
}

.license-plate-display {
  text-align: center;
  padding: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 8px;
  margin-bottom: 20px;
  color: white;
}

.plate-label {
  font-size: 14px;
  opacity: 0.9;
  margin-bottom: 10px;
}

.plate-number {
  font-size: 32px;
  font-weight: bold;
  letter-spacing: 2px;
  text-shadow: 2px 2px 4px rgba(0, 0, 0, 0.3);
}

.status-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.status-tag {
  margin: 0;
}
</style>
