<template>
  <section class="monitor-grid">
    <el-card class="monitor-map" shadow="never">
      <template #header>
        <div class="section-header">
          <div>
            <strong>地图监控面板</strong>
            <p>管理员可在此绘制校园边界和管理车位。</p>
          </div>
        </div>
      </template>

      <!-- 地图容器 -->
      <div id="admin-map-container" class="map-placeholder"></div>

      <!-- 管理员控制按钮 -->
      <div class="admin-controls">
        <el-button type="success" @click="handleStartDrawing">开始绘制校园边界</el-button>
        <el-button type="warning" @click="handleResetDrawing">重置绘制</el-button>
        <el-button v-if="campusPolygon.length > 0" type="primary" @click="copyToClipboard">复制坐标</el-button>
      </div>

      <!-- 坐标显示区域 -->
      <div v-if="campusPolygon.length > 0" class="coords-display">
        <h4>校园边界坐标：</h4>
        <pre>{{ campusPolygon }}</pre>
      </div>
    </el-card>

    <div class="monitor-side">
      <el-card shadow="never">
        <template #header>
          <strong>状态筛选</strong>
        </template>
        <div class="status-list">
          <div v-for="item in statusSummary" :key="item.label" class="status-item">
            <span>{{ item.label }}</span>
            <el-tag :type="item.type">{{ item.value }}</el-tag>
          </div>
        </div>
      </el-card>

      <el-card shadow="never">
        <template #header>
          <strong>最新地图事件</strong>
        </template>
        <div class="event-list">
          <div v-for="event in events" :key="event.title" class="event-item">
            <strong>{{ event.title }}</strong>
            <p>{{ event.desc }}</p>
            <span>{{ event.time }}</span>
          </div>
        </div>
      </el-card>
    </div>
  </section>
</template>

<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import AMapLoader from "@amap/amap-jsapi-loader"
import { drawCampus } from '@/components/drawCampus'
import { parkingAPI } from '@/api'

const { initCampusBoundary, startDrawing, resetDrawing, copyToClipboard, campusPolygon } = drawCampus()

const map = ref(null)
const amapKey = import.meta.env.VITE_AMAP_KEY

// 停车位数据
let parkingSpots = []
let processedParkingSpots = []
let massMarks = null
let infoMarker = null

const statusSummary = [
  { label: '空闲车位', value: '0', type: 'success' },
  { label: '占用车位', value: '0', type: 'danger' },
  { label: '维护中', value: '0', type: 'warning' },
  { label: '异常点位', value: '0', type: 'info' },
]

const events = [
  { title: 'A-018 状态变更为占用', desc: '识别到车牌 豫A12345，已写回车位状态。', time: '09:21' },
  { title: 'B-006 进入维护模式', desc: '管理员已标记该车位暂停使用。', time: '08:30' },
  { title: '访客区出现识别冲突', desc: '同一时间段两次识别结果不一致。', time: '08:12' },
]

// 从后端获取停车位数据并显示在地图上
const fetchParkingSpots = async (AMap) => {
  try {
    const result = await parkingAPI.getAllSpots()
    parkingSpots = result.data
    console.log('从后端获取到的停车位数据:', parkingSpots)
    
    // 处理数据格式 - 管理员可以看到所有状态（包括status=2）
    processedParkingSpots = parkingSpots.map(spot => ({
      lnglat: spot.position || [spot.lng, spot.lat],
      name: spot.statusNum || (parseInt(spot.status) === 0 ? '空车位' : parseInt(spot.status) === 1 ? '已占用' : '维护中'),
      style: parseInt(spot.status), // 0=蓝色, 1=红色, 2=黄色
    }))
    
    console.log('处理后的停车位数据:', processedParkingSpots)
    
    // 更新统计信息
    updateStatusSummary()
    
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
    massMarks = new AMap.MassMarks(processedParkingSpots, {
      zIndex: 120,
      zooms: [3, 20],
      style: style,
    })
    
    // 创建信息标记
    infoMarker = new AMap.Marker({ content: ' ', map: map.value })
    
    // 鼠标悬停显示信息
    massMarks.on('mouseover', function (e) {
      infoMarker.setPosition(e.data.lnglat)
      infoMarker.setLabel({ content: e.data.name })
    })
    
    // 鼠标移出隐藏信息
    massMarks.on('mouseout', function () {
      infoMarker.setLabel({ content: '' })
    })
    
    // 点击事件 - 管理员可以查看所有车位信息
    massMarks.on('click', function (e) {
      console.log('点击车位:', e.data)
      // 这里可以添加更多管理员操作，如编辑车位状态等
    })
    
    // 添加到地图
    massMarks.setMap(map.value)
    console.log('MassMarks created with', processedParkingSpots.length, 'points')
    
  } catch (error) {
    console.error('获取停车位数据失败:', error)
  }
}

// 更新状态统计
const updateStatusSummary = () => {
  const statusCount = { 0: 0, 1: 0, 2: 0 }
  parkingSpots.forEach(spot => {
    const status = parseInt(spot.status)
    if (statusCount[status] !== undefined) {
      statusCount[status]++
    }
  })
  
  statusSummary[0].value = statusCount[0].toString()
  statusSummary[1].value = statusCount[1].toString()
  statusSummary[2].value = statusCount[2].toString()
  statusSummary[3].value = (parkingSpots.length - statusCount[0] - statusCount[1] - statusCount[2]).toString()
}

// 处理绘制边界
const handleStartDrawing = () => {
  startDrawing(map)
}

// 处理重置绘制
const handleResetDrawing = () => {
  resetDrawing(map)
}

onMounted(() => {
  window._AMapSecurityConfig = {
    securityJsCode: amapKey,
  }
  
  AMapLoader.load({
    key: "bbaf93e7c3f585fb1a3f421db6cef50f",
    version: "2.0",
    plugins: ['AMap.MouseTool', 'AMap.MassMarks']
  })
    .then((AMap) => {
      // 创建地图实例
      map.value = new AMap.Map("admin-map-container", {
        viewMode: "3D",
        zoom: 16,
        center: [113.794015, 34.7829],
      })
      
      // 初始化校园边界
      initCampusBoundary(map)
      
      // 加载停车位数据
      fetchParkingSpots(AMap)
    })
    .catch((e) => {
      console.error('地图加载失败:', e)
    })
})

onUnmounted(() => {
  if (map.value) {
    map.value.destroy()
  }
})
</script>

<style scoped>
.monitor-grid {
  display: grid;
  grid-template-columns: 1.4fr 0.8fr;
  gap: 20px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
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

.map-placeholder {
  height: 500px;
  border-radius: 22px;
  overflow: hidden;
}

#admin-map-container {
  width: 100%;
  height: 100%;
}

.admin-controls {
  display: flex;
  gap: 12px;
  padding: 16px 0;
  flex-wrap: wrap;
}

.coords-display {
  margin-top: 16px;
  padding: 12px;
  background: #f8fafc;
  border-radius: 8px;
  max-height: 200px;
  overflow: auto;
}

.coords-display h4 {
  margin: 0 0 8px 0;
  font-size: 14px;
  color: #0f172a;
}

.coords-display pre {
  margin: 0;
  font-size: 12px;
  white-space: pre-wrap;
  word-break: break-all;
  color: #64748b;
}

.monitor-side {
  display: grid;
  gap: 20px;
}

.status-list,
.event-list {
  display: grid;
  gap: 12px;
}

.status-item,
.event-item {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  padding: 12px 14px;
  border-radius: 14px;
  background: #f8fafc;
}

.event-item {
  display: grid;
}

.event-item p,
.event-item span {
  color: #64748b;
}

@media (max-width: 1100px) {
  .monitor-grid {
    grid-template-columns: 1fr;
  }
}
</style>
