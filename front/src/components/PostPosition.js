import { LoadPosition } from "./LoadPosition";
import { parkingAPI } from '../api'

const { getPosition } = LoadPosition();

//  标记位置函数
const markPosition = async () => {//async函数用于处理异步操作，允许使用await关键字等待Promise的结果
  try {
    const pos = await getPosition();//await是异步
    console.log('标记位置:', pos);
    
    // 发送经纬坐标到后端
    const data = await parkingAPI.getById(pos);
    console.log('标记成功，后端响应:', data);
    
    // 可选：显示成功提示
    alert('位置标记成功！');
  } catch (error) {
    console.error('标记失败:', error);
    alert('标记失败，请重试。');
  }
};

export function PostPosition() {
  return {
     markPosition//
  }
}