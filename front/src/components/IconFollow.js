

import { LoadPosition } from "./LoadPosition";

const { getPosition } = LoadPosition();

let positionMarker = null; 
// --- 初始化函数 ---
// 这个函数在地图加载完成后调用，创建一个 Marker 用于显示当前位置
const initPositionMarker = (map) => {
  if (!map.value) return;
// 声明 Marker 变量供生命周期函数共享
  // 1. 创建 SVG HTML 字符串
  const svgHtml =`
  <svg class="icon" aria-hidden="true">
    <use xlink:href="#icon-yuandian-copy"></use>
  </svg>`;

   // 2. 创建 Marker，使用 content 选项
  positionMarker = new AMap.Marker({
    content: svgHtml,          // 使用 HTML 字符串作为内容
    offset: new AMap.Pixel(0, 0),  // 偏移量需重新调整
    zIndex: 100,// 设置 zIndex 确保在其他覆盖物之上
    anchor: 'center'  // 可选，设置锚点
  });

  map.value.add(positionMarker);// 将 Marker 添加到地图上
};

// --- 位置更新回调 ---
// 这个函数在获取到新位置时调用，更新 Marker 的位置
const handlePositionUpdate = (position) => {
  if (positionMarker) {
    // 1. 更新 Marker 位置
    positionMarker.setPosition(new AMap.LngLat(position.lng, position.lat));
    
    // 2. (可选) 让地图中心跟随 Marker 移动
     //map.value.setCenter([position.lng, position.lat]);
  }
};

// --- 获取当前位置并更新 Marker ---
const getCurrentPosition = async () => {
  try {
    const pos = await getPosition();
    handlePositionUpdate(pos);
    return pos;
  } catch (error) {
    console.log('获取位置失败:', error);
    return null;
  }
};



  // ---停止监听（避免内存泄漏）---
  const deleteMarker = () => {

    if (positionMarker) {
    positionMarker.setMap(null); // 从地图移除
    positionMarker = null;       // 释放引用
  }
  };

export function IconFollow() {
  
    
    return {
      initPositionMarker, // 初始化 Marker  
      handlePositionUpdate,
      getCurrentPosition, // 获取当前位置
      deleteMarker // 删除 Marker
    }
}