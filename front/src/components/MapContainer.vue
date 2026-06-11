<script setup>
import { onMounted, onUnmounted, ref } from "vue";
import { useRouter } from "vue-router";
import AMapLoader from "@amap/amap-jsapi-loader";
import { LoadPosition } from "./LoadPosition";
import { IconFollow } from "./IconFollow";
import { drawCampus } from "./drawCampus";
import { LoadPointMark } from "./LoadPointMark";
import { ArrowDown, Coin, Document, User, Upload } from '@element-plus/icons-vue'

const router = useRouter();
const map = ref(null);

const { getPosition, watchPosition, clearWatch } = LoadPosition();
const { initPositionMarker, handlePositionUpdate, getCurrentPosition, deleteMarker } = IconFollow();      
const { initCampusBoundary } = drawCampus();
const { fetchParkingSpots } = LoadPointMark();

const goToProfile = () => {
  router.push('/profile');
};

const amapKey = import.meta.env.VITE_AMAP_KEY

onMounted(() => {
   window._AMapSecurityConfig = {
    securityJsCode: amapKey,
  };
  AMapLoader.load({
    key:"bbaf93e7c3f585fb1a3f421db6cef50f",
    version: "2.0",
    plugins: ['AMap.MassMarks','AMap.MouseTool'],
  })
    .then((AMap) => {
      map.value = new AMap.Map("container", {
        viewMode: "3D",
        zoom: 16,// 地图缩放级别
        center: [113.794015,34.7829],
      });
      initPositionMarker(map);// 初始化位置标记
      getCurrentPosition();// 获取当前位置
      initCampusBoundary(map);// 初始化校园边界
      fetchParkingSpots(map, AMap);// 获取停车位置,还有路径规划

        watchPosition(handlePositionUpdate);// 监听位置更新
    })
    .catch((e) => {
      console.log(e);
    });


});

onUnmounted(() => {
  clearWatch();
  deleteMarker();
  if (map.value) {
    map.value.destroy();
  }
});
</script>

<template>
  <div id="container"></div>
  <div id="route-panel" class="route-panel"></div>
  <div class="user-control">
    <el-dropdown trigger="click">
      <el-button type="primary">
        用户菜单
        <el-icon class="el-icon--right"><ArrowDown /></el-icon>
      </el-button>
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item @click="$router.push('/parking-billing')">
            <el-icon><Coin /></el-icon>
            停车计费
          </el-dropdown-item>
          <el-dropdown-item @click="$router.push('/parking-history')">
            <el-icon><Document /></el-icon>
            停车历史
          </el-dropdown-item>
          <el-dropdown-item @click="$router.push('/profile')">
            <el-icon><User /></el-icon>
            个人信息
          </el-dropdown-item>
          <el-dropdown-item divided @click="$router.push('/upload')">
            <el-icon><Upload /></el-icon>
            车牌识别
          </el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>
  </div>
</template>

<style scoped>
#container {
  width: 100%;
  height: 800px;
}
.route-panel {
  position: absolute;
  top: 10px;
  right: 10px;
  width: 300px;
  max-height: 500px;
  overflow-y: auto;
  background: white;
  border-radius: 4px;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.3);
  z-index: 999;
  padding: 10px;
  display: none;
}
.route-panel:empty { display: none; }
.route-panel:not(:empty) { display: block; }
.user-control {
  position: absolute;
  top: 10px;
  right: 10px;
  z-index: 1000;
}
</style>
<style>
.custom-content-marker .close-btn {
  position: absolute;
  top: -6px;
  right: -8px;
  width: 15px;
  height: 15px;
  font-size: 12px;
  background: #ccc;
  border-radius: 50%;
  color: #fff;
  text-align: center;
  line-height: 15px;
  box-shadow: -1px 1px 1px rgba(10, 10, 10, .2);
}
.custom-content-marker .close-btn:hover{ background: #666; }
.icon {
  width: 15px;
  height: 15px;
  vertical-align: -0.15em;
  fill: currentColor;
  overflow: hidden;
}
</style>