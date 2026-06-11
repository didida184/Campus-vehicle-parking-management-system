var geolocation = null; // 定位对象
//--- 获取当前位置---
const getPosition =() => new Promise(async( resolve, reject ) => {
    AMap.plugin('AMap.Geolocation', function() {
            geolocation = new AMap.Geolocation({
              enableHighAccuracy: true, // 是否使用高精度定位，默认：true
              timeout: 10000, // 设置定位超时时间，默认：无穷大
              zoomToAccuracy: false,  // 不自动调整地图视野，由调用方控制
              showMarker: false, // 不显示定位点标记
              showCircle: false, // 不显示定位精度圈
              panToLocation: false, // 不自动平移地图
              zoomToAccuracy: false // 不自动缩放
            })

            geolocation.getCurrentPosition(function(status,result){
            if(status=='complete'){
                onComplete(result) 
                resolve({ lng: result.position.getLng(), lat: result.position.getLat() })
            }else{
                onError(result)
                reject(new Error('定位失败'))
              }
            });

      function onComplete (data) {
        // data是具体的定位信息
        var str = ['定位成功'];
        str.push('精度：' + data.accuracy + ' 米');
        str.push('是否经过偏移：' + (data.isConverted ? '是' : '否'));
        console.log(str.join('\n'))
      }

      function onError (data) {
          // 定位出错
          console.log('定位失败：' + data.message)

      }
    })
})

let watchId = null; // 用于存储监听ID

 // ---持续监听位置变化---
  const watchPosition = (callback) => {
    if (watchId !== null|| !geolocation) return; // 防止重复监听
    
  watchId = geolocation.watchPosition((status, result) => {
    if (status === 'complete') {
      const { lat, lng } = result.position;
      callback({ lat, lng });
    } else {
      console.error("定位监听错误", result);
    }
  });
};

  // ---停止监听（避免内存泄漏）---
  const clearWatch = () => {
    if (geolocation && watchId !== null) {
      geolocation.clearWatch(watchId);
      watchId = null;
    }
  };
export function LoadPosition() {
  return {
    getPosition,
    watchPosition,
    clearWatch
  }

}