/**
 * 统一 API 请求封装
 * 基于原生 fetch API，提供统一的请求方法、错误处理和响应拦截
 */

// 基础配置
const BASE_URL = '/api'

// 通用请求方法
async function request(url, options = {}) {
  const { method = 'GET', data, params, headers = {}, ...rest } = options

  // 构建完整 URL
  let fullUrl = `${BASE_URL}${url}`

  // 处理查询参数
  if (params) {
    const queryString = new URLSearchParams(params).toString()
    fullUrl += `?${queryString}`
  }

  // 构建请求配置
  const config = {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...headers
    },
    ...rest
  }

  // 处理请求体（GET/HEAD 请求不包含 body）
  if (data && method !== 'GET' && method !== 'HEAD') {
    // 如果 data 是 FormData，不设置 Content-Type（让浏览器自动设置 boundary）
    if (data instanceof FormData) {
      config.body = data
      delete config.headers['Content-Type']
    } else {
      config.body = JSON.stringify(data)
    }
  }

  try {
    const response = await fetch(fullUrl, config)

    // 检查 HTTP 状态
    if (!response.ok) {
      // 尝试解析错误响应体，获取后端返回的具体错误信息
      let errorMessage = `HTTP error! status: ${response.status}`
      try {
        const errorData = await response.json()
        errorMessage = errorData.message || errorData.error || errorMessage
      } catch (e) {
        // 如果无法解析 JSON，使用默认错误消息
        console.warn('无法解析错误响应:', e)
      }
      throw new Error(errorMessage)
    }

    const result = await response.json()

    // 统一处理业务错误
    if (result.code !== 200 && result.success !== true) {
      throw new Error(result.message || '请求失败')
    }

    return result
  } catch (error) {
    console.error('API Request Error:', error)
    throw error
  }
}

// GET 请求
export function get(url, params = {}) {
  return request(url, { method: 'GET', params })
}

// POST 请求
export function post(url, data = {}) {
  return request(url, { method: 'POST', data })
}

// PUT 请求
export function put(url, data = {}) {
  return request(url, { method: 'PUT', data })
}

// DELETE 请求
export function del(url, params = {}) {
  return request(url, { method: 'DELETE', params })
}

// 文件上传（使用 FormData）
export function upload(url, formData) {
  return request(url, {
    method: 'POST',
    data: formData
  })
}

// ==================== 用户认证 API ====================

export const authAPI = {
  // 普通用户登录
  userLogin(data) {
    return post('/login/user', data)
  },

  // 管理员登录
  adminLogin(data) {
    return post('/login/admin', data)
  },

  // 普通用户注册
  userRegister(data) {
    return post('/register/user', data)
  },

  // 管理员注册
  adminRegister(data) {
    return post('/register/admin', data)
  }
}

// ==================== 用户信息 API ====================

export const userAPI = {
  // 获取用户信息
  getInfo(userId) {
    return get('/user/info', { id: userId })
  },

  // 获取管理员信息
  getAdminInfo(adminId) {
    return get('/admin/info', { id: adminId })
  }
}

// ==================== 管理员员工 API ====================

export const adminEmployeeAPI = {
  getList() {
    return get('/admin/employees')
  },

  create(data) {
    return post('/admin/employees', data)
  },

  update(id, data) {
    return put(`/admin/employees/${id}`, data)
  },

  remove(id) {
    return request(`/admin/employees/${id}`, { method: 'DELETE' })
  }
}

// ==================== 管理员用户 API ====================

export const adminUserAPI = {
  getList() {
    return get('/admin/users')
  },

  create(data) {
    return post('/admin/users', data)
  },

  update(id, data) {
    return put(`/admin/users/${id}`, data)
  },

  updateExpiry(id, data) {
    return put(`/admin/users/${id}/expiry`, data)
  },

  disable(id) {
    return put(`/admin/users/${id}/disable`)
  }
}

// ==================== 车辆管理 API ====================

export const vehicleAPI = {
  // 获取车辆列表
  getList(userId) {
    return get('/vehicle/list', { userId })
  },

  // 绑定车辆
  bind(data) {
    return post('/vehicle/bind', data)
  },

  // 设置主车
  setPrimary(vehicleId) {
    return post('/vehicle/set-primary', { vehicleId })
  },

  // 解绑车辆
  unbind(vehicleId) {
    return request(`/vehicle/unbind/${vehicleId}`, { method: 'DELETE' })
  }
}

// ==================== 停车位 API ====================

export const parkingAPI = {
  // 获取所有停车位
  getAllSpots() {
    return get('/getAllParkingSpots')
  },

  // 获取停车位详情
  getSpotDetail(id) {
    return get(`/parking-spots/${id}`)
  },

  // 新增停车位（保留旧名字，兼容标记位置页面）
  getById(data) {
    return post('/getParkingSpotsById', data)
  },

  createSpot(data) {
    return post('/getParkingSpotsById', data)
  },

  // 更新停车位基础信息
  updateSpot(id, data) {
    return put(`/parking-spots/${id}`, data)
  },

  // 纠正停车位状态
  correctSpotStatus(id, data) {
    return put(`/parking-spots/${id}/status`, data)
  },
}

// ==================== 管理端看板 API ====================

export const dashboardAPI = {
  getParkingStats() {
    return get('/admin/dashboard/parking-stats')
  }
}

// ==================== 文件上传 API ====================

export const uploadAPI = {
  // 上传车牌图片进行识别
  uploadLicensePlate(formData) {
    return upload('/upload', formData)
  },
  getDailyUploadCount() {
    return get('/upload/daily-count')
  }
}

// ==================== 停车订单 API ====================

export const orderAPI = {
  // 获取当前订单
  getCurrent(userId) {
    return get('/order/current', { userId })
  },
  // 获取用户订单列表
  getUserOrders(userId) {
    return get('/order/user', { userId })
  },
  // 获取全部订单（管理员）
  getAllOrders() {
    return get('/order/all')
  },
  // 开始停车
  start(data) {
    return post('/order/start', data)
  },
  // 结束停车
  finish(data) {
    return post('/order/finish', data)
  },
  // 支付订单
  pay(data) {
    return post('/order/pay', data)
  },
  // 计算费用
  calculate(data) {
    return post('/order/calculate', data)
  }
}

// ==================== 收费规则 API ====================

export const feeRuleAPI = {
  // 获取当前生效规则
  getActive() {
    return get('/fee-rule')
  },
  // 保存规则
  save(data) {
    return post('/fee-rule', data)
  }
}

// ==================== 收费统计 API ====================

export const feeStatsAPI = {
  // 获取收费统计
  getStats(startDate, endDate) {
    return get('/admin/fee-stats', { startDate, endDate })
  }
}

// 默认导出所有 API
export default {
  authAPI,
  userAPI,
  adminEmployeeAPI,
  adminUserAPI,
  vehicleAPI,
  parkingAPI,
  dashboardAPI,
  uploadAPI,
  orderAPI,
  feeRuleAPI,
  feeStatsAPI
}
