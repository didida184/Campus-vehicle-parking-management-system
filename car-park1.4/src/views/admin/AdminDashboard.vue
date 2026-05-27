<template>
  <section class="dashboard">
    <div class="metrics-grid">
      <el-card
        v-for="metric in metrics"
        :key="metric.label"
        class="metric-card"
        shadow="hover"
      >
        <p class="metric-label">{{ metric.label }}</p>
        <div class="metric-body">
          <strong>{{ metric.value }}</strong>
          <span :class="['metric-trend', metric.trendType]">{{ metric.trend }}</span>
        </div>
      </el-card>
    </div>

    <div class="content-grid">
      <el-card shadow="never">
        <template #header>
          <div class="card-header">
            <span>今日待处理事项</span>
            <el-tag type="danger">4 项</el-tag>
          </div>
        </template>

        <el-timeline>
          <el-timeline-item
            v-for="item in tasks"
            :key="item.title"
            :timestamp="item.time"
            :type="item.type"
          >
            <div class="timeline-item">
              <strong>{{ item.title }}</strong>
              <p>{{ item.desc }}</p>
            </div>
          </el-timeline-item>
        </el-timeline>
      </el-card>
    </div>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { dashboardAPI, uploadAPI } from '../../api'

const parkingStats = ref({
  totalSpaces: 0,
  freeSpaces: 0,
  occupiedSpaces: 0,
  disabledSpaces: 0,
  freeRate: 0,
  occupiedRate: 0,
  dailyUploadCount: 0,
  dailyUploadRate: 0,
})

const metrics = computed(() => [
  {
    label: '总车位数',
    value: parkingStats.value.totalSpaces,
    trend: `禁用 ${parkingStats.value.disabledSpaces} 个`,
    trendType: 'neutral',
  },
  {
    label: '当前空闲车位',
    value: parkingStats.value.freeSpaces,
    trend: `空闲率 ${parkingStats.value.freeRate}%`,
    trendType: 'up',
  },
  {
    label: '当前占用车位',
    value: parkingStats.value.occupiedSpaces,
    trend: `占用率 ${parkingStats.value.occupiedRate}%`,
    trendType: parkingStats.value.occupiedRate >= 80 ? 'down' : 'neutral',
  },
  { label: '今日识别次数', 
    value: parkingStats.value.dailyUploadCount,
    trend: `成功率 ${parkingStats.value.dailyUploadRate}%`, 
    trendType: 'up' 
  },
  { label: '异常事件数', value: '4', trend: '待立即处理', trendType: 'down' },
  { label: '当前场内车辆', value: parkingStats.value.occupiedSpaces, trend: '按占用车位估算', trendType: 'neutral' },
])

async function loadParkingStats() {
  try {
    // 同时发起两个请求
    const [statsRes, uploadRes] = await Promise.all([
      dashboardAPI.getParkingStats(),
      uploadAPI.getDailyUploadCount()
    ])

    // 合并数据
    parkingStats.value = {
      ...parkingStats.value,
      ...(statsRes.data || {}),
      ...(uploadRes.data || {})
    }
  } catch (error) {
    ElMessage.error(error.message || '获取车位统计失败')
  }
}


onMounted(loadParkingStats)

const tasks = [
  { time: '08:40', title: 'A 区识别失败复核', desc: 'A-018 连续两次识别为空，需要人工校正。', type: 'danger' },
  { time: '09:10', title: 'B 区车位状态冲突', desc: '地图状态空闲，但识别记录显示有车入场。', type: 'warning' },
  { time: '10:05', title: '临时账户即将到期', desc: '7 个临时账户将在今天 24:00 后失效。', type: 'primary' },
  { time: '11:30', title: '管理员审批待处理', desc: '1 名新管理员已注册，等待权限分配。', type: 'success' },
]
</script>

<style scoped>
.dashboard {
  display: grid; /* 使用网格布局 */
  gap: 20px; /* 网格间距 */
}

.metrics-grid {
  display: grid; /* 使用网格布局 */
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); /* 自动适应列宽 */
  gap: 16px; /* 网格间距 */
}

.metric-card {
  border: none; /* 去除边框 */
  border-radius: 18px; /* 圆角边框 */
}

  .metric-label { /* 指标标签样式 */
    color: #64748b; /* 标签颜色 */
    font-size: 13px; /* 标签字体大小 */
}

  .metric-body { /* 指标主体样式 */
  display: flex; /* 使用弹性布局 */
  justify-content: space-between; /* 项目之间留白 */
  align-items: flex-end; /* 项目垂直居中 */
  gap: 12px; /* 项目间距 */
  margin-top: 12px; /* 项目上边距 */
}

  .metric-body strong { /* 指标值样式 */
  font-size: 34px; /* 字体大小 */
  line-height: 1; /* 行高 */
  font-weight: 700; /* 字体粗细 */
  color: #0f172a; /* 文字颜色 */
}

  .metric-trend { /* 指标趋势样式 */
  font-size: 12px; /* 字体大小 */
  padding: 6px 10px; /* 内边距 */
  border-radius: 999px; /* 圆角边框 */
}

  .metric-trend.up { /* 指标上升趋势样式 */
  color: #166534; /* 文字颜色 */
  background: #dcfce7; /* 背景颜色 */
}

  .metric-trend.down { /* 指标下降趋势样式 */
  color: #991b1b; /* 文字颜色 */
  background: #fee2e2; /* 背景颜色 */
}

  .metric-trend.neutral { /* 指标平稳趋势样式 */
  color: #1d4ed8; /* 文字颜色 */
  background: #dbeafe; /* 背景颜色 */
}

  .content-grid { /* 内容网格样式 */
  display: grid; /* 使用网格布局 */
  grid-template-columns: 1.2fr 1fr; /* 自动适应列宽 */
  gap: 20px; /* 网格间距 */
}

  .card-header { /* 卡片标题样式 */
  display: flex; /* 使用弹性布局 */
  align-items: center; /* 项目垂直居中 */
  justify-content: space-between; /* 项目之间留白 */
  gap: 12px; /* 项目间距 */
}

  .timeline-item p { /* 时间线内容样式 */
  margin-top: 4px; /* 上边距 */
  color: #64748b; /* 文字颜色 */
}

@media (max-width: 1100px) {
  .content-grid {
    grid-template-columns: 1fr;
  }
}
</style>
