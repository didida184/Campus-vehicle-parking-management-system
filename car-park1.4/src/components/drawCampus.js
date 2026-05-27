import { ref } from 'vue';
import AMapLoader from "@amap/amap-jsapi-loader";


// 开发模式开关（生产环境设为false）
const isDevelopment = ref(true);
// 是否正在绘制中
const isDrawing = ref(false);
const campusPolygon = ref([
  [
    113.795554,
    34.775475
  ],
  [
    113.8,
    34.77605
  ],
  [
    113.800194,
    34.776191
  ],
  [
    113.800199,
    34.776194
  ],
  [
    113.800212,
    34.776205
  ],
  [
    113.800349,
    34.776333
  ],
  [
    113.80049,
    34.784648
  ],
  [
    113.800191,
    34.784647
  ],
  [
    113.799457,
    34.78465
  ],
  [
    113.797678,
    34.784655
  ],
  [
    113.797403,
    34.784677
  ],
  [
    113.796931,
    34.784755
  ],
  [
    113.796734,
    34.784796
  ],
  [
    113.796445,
    34.784883
  ],
  [
    113.796182,
    34.784982
  ],
  [
    113.795928,
    34.785094
  ],
  [
    113.795622,
    34.785256
  ],
  [
    113.795242,
    34.785516
  ],
  [
    113.795006,
    34.785693
  ],
  [
    113.794774,
    34.785933
  ],
  [
    113.794587,
    34.786159
  ],
  [
    113.794335,
    34.786535
  ],
  [
    113.794085,
    34.787077
  ],
  [
    113.794057,
    34.787149
  ],
  [
    113.784502,
    34.782826
  ],
  [
    113.785051,
    34.782348
  ],
  [
    113.786213,
    34.781577
  ]
]); // 存储多边形坐标
//鼠标工具实例
let mouseTool = null;
// 当前绘制的多边形对象引用
let currentPolygon = null;
// 绘制事件处理器引用，用于移除监听器
let drawEventHandler = null;

//---添加校园边界可视化 ---
const initCampusBoundary =  (map) => {
    // 添加校园边界可视化（开发时显示）
    if (campusPolygon.value.length > 0) {
      const boundary = new AMap.Polygon({
        path: campusPolygon.value,// 多边形路径坐标
        strokeColor: "#33c2ff",// 边界线颜色
        strokeWeight: 3,// 边界线宽度
        strokeOpacity: 0.8,// 边界线透明度
        fillColor: "#17fcfc",// 填充颜色
        fillOpacity: 0.3,// 填充透明度
        zIndex: 100// 层级，确保在其他元素之上显示
      });
      map.value.add(boundary);// 将多边形添加到地图上显示
    }

    // 添加鼠标工具
    mouseTool = new AMap.MouseTool(map.value);// 创建鼠标工具实例，传入地图对象作为参数，允许在地图上进行绘制操作

};

// ---开始绘制边界---
const startDrawing = (map) => {
  if (!map.value) return;// 确保地图已初始化,如果map为null或undefined，直接返回，不执行后续代码

  // ✅ 先关闭可能存在的绘制（避免重叠）
  stopDrawing();
  
  // 清除之前的临时多边形
  if (currentPolygon) {
    map.value.remove(currentPolygon);
    currentPolygon = null;
  }

  // 设置绘制样式
  mouseTool.polygon({
    strokeColor: "#33cfff",// 边界线颜色
    strokeWeight: 4,// 边界线宽度
    strokeOpacity: 0.8,// 边界线透明度
    fillOpacity: 0.4,// 填充透明度
    fillColor: "#17fc99",// 填充颜色
    zIndex: 1,// 层级，确保在其他元素之下显示,数字越大越靠前
    // 性能优化：启用简化模式
    simplifyTolerance: 0.00001 // 简化容差，减少冗余点
  });
  
  // 标记为绘制中
  isDrawing.value = true;
  
  // 移除旧的事件监听器（防止累积）
  if (drawEventHandler) {
    mouseTool.off('draw', drawEventHandler);
  }
  
  // 创建新的事件处理器
  drawEventHandler = (e) => {// 监听鼠标工具的 'draw' 事件，当用户完成绘制一个多边形时触发，e 参数包含了绘制完成的对象信息
    try {
      //将AMap.LngLat对象安全转换为 [lng, lat] 数组，兼容.lng/.lat和 getLng()/getLat()。
      const rawPath  = e.obj.getPath().map(point => {
        const lng = (typeof point.lng === 'number') ? point.lng 
          : (typeof point.getLng === 'function') ? point.getLng() 
          : NaN;
        const lat = (typeof point.lat === 'number') ? point.lat
          : (typeof point.getLat === 'function') ? point.getLat() 
          : NaN;
        return [lng, lat];
      });
      
       // 过滤掉无效点
       const validPath = rawPath.filter(p => Array.isArray(p) && p.length >= 2 && !isNaN(p[0]) && !isNaN(p[1]));
      
       // 优化：简化路径，移除距离过近的相邻点
       const simplifiedPath = simplifyPath(validPath, 0.000005);

       campusPolygon.value = simplifiedPath; // 更新响应式数据，触发界面更新

       // 计算边界框（用于正式限制）
        const bounds = calculateBounds(simplifiedPath);
        map.value.setLimitBounds(bounds);// 设置地图的拖拽范围为计算出的边界框，限制用户只能在校园范围内浏览地图
        console.log("校园边界已获取:", simplifiedPath);
        console.log("边界框:", bounds);
        console.log(`原始点数: ${validPath.length}, 简化后点数: ${simplifiedPath.length}`);
        
        // 绘制完成，更新状态
        isDrawing.value = false;
        alert('边界绘制完成！');
    } catch (error) {
      console.error("处理绘制结果时发生错误:", error);
      isDrawing.value = false;
    }  finally{
      // 确保关闭绘制工具，避免因异常导致无法结束绘制
      mouseTool.close(false);
      // 清除临时多边形引用
      currentPolygon = null;
    }
  };
  
  // 注册事件监听器
  mouseTool.on('draw', drawEventHandler);
  
  // 提示用户如何结束绘制
  setTimeout(() => {
    alert('绘制提示：\n1. 点击地图添加边界点\n2. 双击最后一个点或按 ESC 键结束绘制');
  }, 100);

};

// ---停止绘制---
const stopDrawing = () => {
  if (mouseTool) {
    mouseTool.close(false);
  }
  isDrawing.value = false;
  currentPolygon = null;
  console.log('绘制已停止');
};

// 重置绘制 
// 问题：初始化地图、绘制边界和重新绘制都使用同一个变量campusPolygon存储坐标，当重置时会清空campusPolygon，导致地图上没有边界显示。
// 解决方法：
const resetDrawing = (map) => {
  // 先停止绘制
  stopDrawing();
  
  if (map.value) {
    campusPolygon.value = [];
    map.value.clearMap();// 清除地图上的所有覆盖物（包括边界和标记）
    initCampusBoundary(map); // 重新初始化校园边界
  }
};

// ---计算多边形边界框---
const calculateBounds = (path) => {
// 1. 验证 path 是否有效
  if (!path || path.length < 3) {
    console.warn("Invalid polygon path (less than 3 points)");
    return new AMap.Bounds([113.78, 34.77], [113.80, 34.80]);
  }

  // 2. 过滤无效坐标点
  const validPoints = path.filter(point => {
    return Array.isArray(point) && 
           point.length >= 2 &&
           !isNaN(point[0]) && 
           !isNaN(point[1]);
  });

  // 3. 如果没有有效点，返回默认边界
  if (validPoints.length < 3) {
    console.warn("No valid coordinates found");
    return new AMap.Bounds([113.78, 34.77], [113.80, 34.80]);
  }

  const lats = path.map(p => p[1]);// 提取纬度
  const lngs = path.map(p => p[0]);// 提取经度
  
  const minLat = Math.min(...lats);// 计算最小纬度
  const maxLat = Math.max(...lats);// 计算最大纬度
  const minLng = Math.min(...lngs);// 计算最小经度
  const maxLng = Math.max(...lngs);// 计算最大经度
  
  return new AMap.Bounds([minLng, minLat], [maxLng, maxLat]);// 返回边界框对象，包含西南角和东北角坐标，供地图限制使用
};

// 复制坐标到剪贴板
const copyToClipboard = () => {
  navigator.clipboard.writeText(JSON.stringify(campusPolygon.value, null, 2))// 将 campusPolygon 的坐标数据转换为格式化的 JSON 字符串，并写入系统剪贴板
    .then(() => alert('坐标已复制到剪贴板!'))
    .catch(err => console.error('复制失败:', err));
};

/**
 * 简化路径算法 - 移除距离过近的相邻点
 * @param {Array} path - 原始路径点数组
 * @param {Number} tolerance - 简化容差（度数），默认 0.000005（约0.5米）
 * @returns {Array} 简化后的路径
 */
const simplifyPath = (path, tolerance = 0.000005) => {
  if (path.length <= 3) return path; // 点数太少不需要简化
  
  const simplified = [path[0]]; // 保留起点
  
  for (let i = 1; i < path.length - 1; i++) {
    const prev = simplified[simplified.length - 1];
    const curr = path[i];
    
    // 计算与前一个保留点的距离
    const distance = Math.sqrt(
      Math.pow(curr[0] - prev[0], 2) + 
      Math.pow(curr[1] - prev[1], 2)
    );
    
    // 如果距离大于容差，则保留该点
    if (distance > tolerance) {
      simplified.push(curr);
    }
  }
  
  simplified.push(path[path.length - 1]); // 保留终点
  return simplified;
};



// 导出 composable
export function drawCampus() {
  return {
    initCampusBoundary, //返回 initCampusBoundary 函数，允许外部组件调用以初始化校园边界
    isDevelopment,// 是否处于开发模式
    isDrawing, // 是否正在绘制中
    campusPolygon,// 存储校园边界坐标的响应式数据
    startDrawing,// 开始绘制边界的方法
    stopDrawing, // 停止绘制的方法
    resetDrawing,// 重置绘制的方法
    copyToClipboard,// 复制坐标到剪贴板的方法
   
  };
}