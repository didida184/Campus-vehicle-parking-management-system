<template>
  <div class="mark-location-page">
    <!-- 地图容器 -->
    <div id="mark-location-map" class="map-container"></div>

    <!-- 控制面板 -->
    <div class="control-panel">
      <el-card shadow="always">
        <template #header>
          <div class="card-header">
            <h3>标记新停车位</h3>
          </div>
        </template>

        <div class="control-content">
          <!-- 已选位置信息 -->
          <div v-if="selectedPosition" class="position-info">
            <h4>当前位置坐标</h4>
            <p><strong>经度：</strong>{{ selectedPosition.lng.toFixed(6) }}</p>
            <p><strong>纬度：</strong>{{ selectedPosition.lat.toFixed(6) }}</p>
          </div>

          <!-- 表单区域 -->
          <el-form
            v-if="selectedPosition"
            ref="formRef"
            :model="parkingForm"
            :rules="formRules"
            label-width="80px"
            class="mark-form"
          >
            <el-form-item label="车位状态" prop="status">
              <el-select v-model="parkingForm.status" placeholder="请选择状态" style="width: 100%">
                <el-option label="空闲" :value="0" />
                <el-option label="占用" :value="1" />
                <el-option label="维护中" :value="2" />
              </el-select>
            </el-form-item>

            <el-form-item label="车位编号" prop="number">
              <el-input v-model="parkingForm.number" placeholder="请输入车位编号" />
            </el-form-item>
            
            <el-form-item>
              <el-button type="primary" style="flex: 1" @click="submitMark" :loading="submitting">
                保存车位
              </el-button>
              <el-button type="danger" style="flex: 1" @click="resetSelection">取消</el-button>
            </el-form-item>
          </el-form>

          <!-- 操作提示 -->
          <div v-if="!selectedPosition" class="tips">
            <h4>操作说明：</h4>
            <ol>
              <li>点击"获取当前位置"按钮</li>
              <li>系统会自动获取您所在的经纬度坐标</li>
              <li>选择车位状态并保存</li>
            </ol>
          </div>
        </div>

        <!-- 底部按钮 -->
        <div class="panel-actions">
          <el-button
            v-if="!selectedPosition"
            type="success"
            @click="startMarking"
            style="width: 100%"
          >
            获取当前位置
          </el-button>
        </div>
      </el-card>
    </div>

    <!-- 图例 -->
    <div class="legend">
      <div class="legend-item">
        <span class="legend-dot current"></span>
        <span>空闲车位</span>
      </div>
      <div class="legend-item">
        <span class="legend-dot busy"></span>
        <span>占用车位</span>
      </div>
      <div class="legend-item">
        <span class="legend-dot maintenance"></span>
        <span>维护中</span>
      </div>
      <div class="legend-item">
        <span class="legend-dot free"></span>
        <span>当前位置</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, ref, reactive } from 'vue'
import AMapLoader from '@amap/amap-jsapi-loader'
import { drawCampus } from '@/components/drawCampus'
import { parkingAPI } from '@/api'
import { LoadPosition } from '@/components/LoadPosition'
import { ElMessage } from 'element-plus'

const { initCampusBoundary } = drawCampus()
const { getPosition } = LoadPosition()

// 地图相关
const map = ref(null)
let markerInstance = null
let massMarks = null
let currentPositionMarker = null
const amapKey = import.meta.env.VITE_AMAP_KEY

// 状态管理
const selectedPosition = ref(null)
const submitting = ref(false)
const formRef = ref(null)

// 表单数据
const parkingForm = reactive({
  status: 0,
  number: '',
})

// 表单验证规则
const formRules = {
  status: [
    { required: true, message: '请选择车位状态', trigger: 'change' },
  ],
  number: [{ required: true, message: '请输入车位编号', trigger: 'blur' }],
}

// 停车位数据
let parkingSpots = []
let processedParkingSpots = []
let currentAMap = null // 保存 AMap 引用

// 从后端获取停车位数据
const fetchParkingSpots = async (AMap) => {
  try {
    currentAMap = AMap // 保存 AMap 引用

    const result = await parkingAPI.getAllSpots()
    parkingSpots = result.data
    console.log('获取到的停车位数据:', parkingSpots)

    // 处理数据格式 - 显示所有状态
    processedParkingSpots = parkingSpots.map(spot => ({
      lnglat: spot.position || [spot.lng, spot.lat],
      name: spot.statusNum || (parseInt(spot.status) === 0 ? '空车位' : parseInt(spot.status) === 1 ? '已占用' : '维护中'),
      style: parseInt(spot.status),
    }))

    // 创建 SVG 图标的 Data URL
    const createSvgDataUrl = (color) => {
      const svgString = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="20" height="20">
        <path d="M511.704661 0a380.715766 380.715766 0 0 1 380.715766 380.715766c0 304.078914-367.181602 643.284234-367.607204 643.284234-2.837351 0-393.852702-339.999778-393.852701-643.284234A380.715766 380.715766 0 0 1 511.704661 0z" fill="${color}"></path>
        <path d="M513.038216 389.199446m-286.827819 0a286.827819 286.827819 0 1 0 573.655639 0 286.827819 286.827819 0 1 0-573.655639 0Z" fill="${color}"></path>
      </svg>`
      return 'data:image/svg+xml;base64,' + btoa(unescape(encodeURIComponent(svgString)))
    }
    
    // 创建样式对象 - 三种状态，使用 icon-dingweitubiao_lan 的不同颜色版本
    const style = [
      {
        url: createSvgDataUrl('#155aef'), // 蓝色 - 空车位
        anchor: new AMap.Pixel(10, 10),
        size: new AMap.Size(20, 20),
        zIndex: 3,
      },
      {
        url: createSvgDataUrl('#ff4d4f'), // 红色 - 已占用
        anchor: new AMap.Pixel(10, 10),
        size: new AMap.Size(20, 20),
        zIndex: 2,
      },
      {
        url: createSvgDataUrl('#faad14'), // 黄色 - 维护中
        anchor: new AMap.Pixel(10, 10),
        size: new AMap.Size(20, 20),
        zIndex: 1,
      },
    ]

    // 创建海量点图层
    if (processedParkingSpots.length > 0) {
      massMarks = new AMap.MassMarks(processedParkingSpots, {
        zIndex: 120,
        zooms: [3, 20],
        style: style,
      })
      massMarks.setMap(map.value)
    }
  } catch (error) {
    console.error('获取停车位数据失败:', error)
  }
}

// 开始标记 - 获取管理员当前位置（使用高德地图定位）
const startMarking = async () => {
  try {
    ElMessage.info('正在获取您的位置...')
    
    // 使用高德地图定位 API
    const pos = await getPosition()
    selectedPosition.value = { lng: pos.lng, lat: pos.lat }
    
    console.log('管理员当前位置:', pos)
    
    // 平移地图到当前位置
    if (map.value) {
      map.value.setCenter([pos.lng, pos.lat])
    }
    
    // 清除在地图上的标记
    if (markerInstance) {
      map.value.remove(markerInstance)
      markerInstance = null
    }
    
    markerInstance = new AMap.Marker({
      position: [pos.lng, pos.lat], // 位置
      content: '<div style="background:#67c23a;width:24px;height:24px;border-radius:50%;border:3px solid white;box-shadow:0 0 10px rgba(103,194,58,0.6);animation:pulse 1.5s infinite;"></div>',
      offset: new AMap.Pixel(-12, -12), // 偏移量，使标记居中
      zIndex: 150, // 标记的层级
    })
    
    markerInstance.setMap(map.value) // 将标记添加到地图
    
    // 添加动画样式
    if (!document.getElementById('pulse-style')) {
      const style = document.createElement('style')
      style.id = 'pulse-style'
      style.textContent = `
        @keyframes pulse {
          0%, 100% { transform: scale(1); opacity: 1; }
          50% { transform: scale(1.2); opacity: 0.8; }
        }
      `
      document.head.appendChild(style)
    }
    
    ElMessage.success('已获取您的位置，请填写车位信息并保存')
    
  } catch (error) {
    console.error('获取位置失败:', error)
    ElMessage.error('无法获取您的位置，请检查定位权限后重试')
  }
}

// 取消标记
const cancelMarking = () => {
  selectedPosition.value = null
  
  // 移除临时标记
  if (markerInstance) {
    map.value.remove(markerInstance)
    markerInstance = null
  }
  
  resetForm()
}

// 重置选择
const resetSelection = () => {
  selectedPosition.value = null
  if (markerInstance) {
    map.value.remove(markerInstance)
    markerInstance = null
  }
  resetForm()
}

// 重置表单
const resetForm = () => {
  parkingForm.status = 0
  if (formRef.value) {
    formRef.value.clearValidate()
  }
}

// 提交标记 - 只发送坐标到后端
const submitMark = async () => {
  if (!formRef.value) return
  
  try {
    await formRef.value.validate()
    
    submitting.value = true
    
    // 构建要发送的数据 - 只包含坐标和状态
    const newData = {
      lng: selectedPosition.value.lng,
      lat: selectedPosition.value.lat,
      status: parkingForm.status,
      number: parkingForm.number,
    }
    
    console.log('准备保存的停车位数据:', newData)
    
    // 调用后端 API 保存停车位
    const result = await parkingAPI.getById(newData)
    console.log('保存结果:', result)
   // 根据 exists 字段判断具体情况
    if (result.data.exists === true) {
      ElMessage.warning('车位已存在')
    } else {
      ElMessage.success('车位添加成功！' + (result.message || ''))
    }
    
    // 重新获取数据刷新地图
     if (currentAMap) {
      await fetchParkingSpots(currentAMap)
    }
    
    // 重置状态
    cancelMarking()
    
  } catch (error) {
    console.error('保存失败:', error)
    ElMessage.error('保存失败，请重试')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  window._AMapSecurityConfig = {
    securityJsCode: amapKey,
  }

  AMapLoader.load({
    key: 'bbaf93e7c3f585fb1a3f421db6cef50f',
    version: '2.0',
    plugins: ['AMap.Geolocation', 'AMap.MassMarks', 'AMap.MouseTool'],
  })
    .then((AMap) => {
      // 创建地图实例
      map.value = new AMap.Map('mark-location-map', {
        viewMode: '3D',
        zoom: 17,
        center: [113.794015, 34.7829],
      })

      // 初始化校园边界
      initCampusBoundary(map)

      // 加载停车位数据
      fetchParkingSpots(AMap)
    })
    .catch((e) => {
      console.error('地图加载失败:', e)
      ElMessage.error('地图加载失败，请刷新页面重试')
    })
})

onUnmounted(() => {
  if (map.value) {
    map.value.destroy()
  }
})
</script>

<style scoped>
.mark-location-page {
  position: relative;
  width: 100%;
  height: calc(100vh - 100px);
  overflow: hidden;
}

.map-container {
  width: 100%;
  height: 100%;
}

.control-panel {
  position: absolute;
  top: 20px;
  right: 20px;
  width: 380px;
  z-index: 100;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-header h3 {
  margin: 0;
  font-size: 18px;
  color: #0f172a;
}

.control-content {
  padding: 10px 0;
}

.mode-alert {
  margin-bottom: 16px;
}

.position-info {
  background: #f0f9ff;
  border: 1px solid #bae6fd;
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 16px;
}

.position-info h4 {
  margin: 0 0 8px 0;
  font-size: 14px;
  color: #0369a1;
}

.position-info p {
  margin: 4px 0;
  font-size: 13px;
  color: #0c4a6e;
}

.mark-form {
  margin-top: 16px;
}

.tips {
  background: #fef3c7;
  border: 1px solid #fcd34d;
  border-radius: 8px;
  padding: 12px;
  margin-top: 16px;
}

.tips h4 {
  margin: 0 0 8px 0;
  font-size: 14px;
  color: #92400e;
}

.tips ol {
  margin: 0;
  padding-left: 20px;
  font-size: 13px;
  color: #78350f;
}

.tips li {
  margin: 4px 0;
}

.panel-actions {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #e2e8f0;
}

.legend {
  position: absolute;
  bottom: 20px;
  left: 20px;
  background: white;
  padding: 12px 16px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
  z-index: 100;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 6px 0;
  font-size: 13px;
  color: #475569;
}

.legend-dot {
  width: 16px;
  height: 16px;
  border-radius: 50%;
  border: 2px solid white;
  box-shadow: 0 0 4px rgba(0, 0, 0, 0.2);
}

.legend-dot.free {
  background: #52c41a;
}

.legend-dot.busy {
  background: #f5222d;
}

.legend-dot.maintenance {
  background: #faad14;
}

.legend-dot.current {
  background: #409eff;
}

/* 移动端适配 */
@media (max-width: 768px) {
  .mark-location-page {
    height: calc(100vh - 60px);
  }

  .control-panel {
    top: auto;
    bottom: 0;
    right: 0;
    left: 0;
    width: 100%;
    max-height: 45vh;
    overflow-y: auto;
  }

  .control-panel :deep(.el-card) {
    border-radius: 16px 16px 0 0;
    box-shadow: 0 -2px 12px rgba(0, 0, 0, 0.1);
  }

  .card-header h3 {
    font-size: 16px;
  }

  .control-content {
    padding: 8px 0;
  }

  .position-info {
    padding: 10px;
    margin-bottom: 12px;
  }

  .position-info h4 {
    font-size: 13px;
  }

  .position-info p {
    font-size: 12px;
  }

  .tips {
    padding: 10px;
    margin-top: 12px;
  }

  .tips h4 {
    font-size: 13px;
  }

  .tips ol {
    font-size: 12px;
    padding-left: 18px;
  }

  .panel-actions {
    margin-top: 12px;
    padding-top: 12px;
  }

  .legend {
    bottom: auto;
    top: 10px;
    left: 10px;
    padding: 8px 12px;
    font-size: 12px;
  }

  .legend-item {
    gap: 6px;
    margin: 4px 0;
    font-size: 12px;
  }

  .legend-dot {
    width: 12px;
    height: 12px;
  }
}
</style>
