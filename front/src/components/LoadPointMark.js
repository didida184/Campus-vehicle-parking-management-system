//1.从后端获取到数据

//创建一个变量来存储从后端获取到的数组，包含lng，lat，status信息
//var和let的区别：var声明的变量具有函数作用域，而let声明的变量具有块级作用域。var声明的变量会被提升到函数或全局作用域的顶部，而let声明的变量不会被提升。var允许重复声明同一个变量，而let不允许重复声明同一个变量。var声明的变量在使用前会被初始化为undefined，而let声明的变量在使用前不会被初始化，访问会导致ReferenceError错误。
import { parkingAPI } from '../api'

import { LoadPosition } from "./LoadPosition";
const { getPosition } = LoadPosition();

let parkingSpots = [];
//处理后的停车位数据
let processedParkingSpots = [];
//用于存储驾车实例，方便后续操作
let drivingInstance = null;


const fetchParkingSpots = async (map, AMap) => {

//从后端获取数据的函数

  try {
    const result = await parkingAPI.getAllSpots();
    parkingSpots = result.data;
    console.log('从后端获取到的停车位数据:', parkingSpots);
    
    // 处理数据格式

    processedParkingSpots = parkingSpots
    .filter(spot => parseInt(spot.status) !== 2) // 抛弃状态为 2 的数据
    .map(spot => ({
      lnglat: spot.position,
      name:spot.statusNum, // 根据 status 字段设置名称
      style: parseInt(spot.status), // 确保 style 是数字
      
    }));
    console.log('处理后的停车位数据:', processedParkingSpots);
  } catch (error) {
    console.error('获取停车位数据失败:', error);
  }

//2.将数据传递给组件

//创建样式对象,JS API 2.0支持显示设置 zIndex, zIndex 越大约靠前，默认按顺序排列
var style = [
  {
    url: "https://a.amap.com/jsapi_demos/static/demo-center/icons/poi-marker-default.png", 
    
    anchor: new AMap.Pixel(10, 10), //图标显示位置偏移量，基准点为图标左上角
    size: new AMap.Size(20, 20), //图标的尺寸
    zIndex: 3, //每种样式图标的叠加顺序，数字越大越靠前
   
  },
  {
    url: "https://a.amap.com/jsapi_demos/static/demo-center/icons/poi-marker-red.png",
    anchor: new AMap.Pixel(10, 10),//图标显示位置偏移量，基准点为图标左上角
    size: new AMap.Size(20, 20),
    zIndex: 2,
   
  },

];
//3.组件根据数据渲染标记

var massMarks = new AMap.MassMarks(processedParkingSpots,{
  zIndex: 120, //海量点图层叠加的顺序
  zooms: [3, 20], //在指定地图缩放级别范围内展示海量点图层
  style: style, //设置样式对象
});
// parkingSpots.forEach(spot => {
//   const marker = new AMap.Marker({
//     position: [spot.lng, spot.lat],
//     content: `<div style="background:#fff; padding:5px;">${spot.status === 0 ? '空车位' : '已占用'}</div>`,
//     offset: new AMap.Pixel(-10, -10)
//   });
//   marker.setMap(map);
// });
    var marker = new AMap.Marker({content: ' ', map: map.value});//创建一个隐形标记

    massMarks.on('mouseover', function (e) {//移入

        marker.setPosition(e.data.lnglat);//设置标记位置
        marker.setLabel({content: e.data.name});//设置标记标签(内容)
    });
console.log('MassMarks created with', processedParkingSpots.length, 'points');

  massMarks.on('mouseout', function () {//移出
    marker.setLabel({content: ''});//清空标记标签（内容）
  });

    // 点击事件开启驾车路径规划
  massMarks.on('click', async function (e) {
    // 只允许点击空车位（style为0表示空车位）
    if (e.data.style !== 0) {
      console.log('该车位已被占用，请选择空车位');
      return;
    }

    const endPos = e.data.lnglat; // [lng, lat]
    console.log('点击空车位，准备规划路线至:', endPos);
    
    try {
      // 获取用户当前位置
      const userPos = await getPosition();
      const startPos = [userPos.lng, userPos.lat];
      console.log('用户当前位置:', startPos);

      // 初始化或复用驾车规划实例
      if (!drivingInstance) {
        AMap.plugin('AMap.Driving', function () {
          drivingInstance = new AMap.Driving({
            policy: 0, // 0表示速度优先
            map: map.value,
            panel: 'route-panel' // 路线详情面板DOM ID
          });
          drivingInstance.search(startPos, endPos);
        });
      } else {
        drivingInstance.clear(); // 清除上一次规划的路线和面板内容
        drivingInstance.search(startPos, endPos);
      }
    } catch (error) {
      console.error('路径规划失败:', error);
      alert('无法获取当前位置，请检查定位权限或重试');
    }
  });
//在地图上添加海量点图层
massMarks.setMap(map.value); 

//添加了 mouseout 事件，在鼠标移出时关闭信息窗口
massMarks.on('mouseout', function () {
    marker.setLabel({content: ''}); // 清空信息窗口内容 
});


};

export function LoadPointMark() {
  return {
    fetchParkingSpots//获取并展示停车位，还有路径规划
  }
}
