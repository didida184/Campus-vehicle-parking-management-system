from flask import Flask, request, jsonify
import numpy as np
import cv2
import hyperlpr3 as lpr3
#启动前先使用控制台指令下载hyperlpr3：python -m pip install hyperlpr3
# Flask 初始化必须使用 __name__
app = Flask(__name__)

# 参考官方示例：实例化识别器
catcher = lpr3.LicensePlateCatcher(detect_level=lpr3.DETECT_LEVEL_HIGH)

@app.route('/analyze', methods=['POST'])
def analyze():
    if 'file' not in request.files:
        return jsonify({"error": "No file part"}), 400
        
    file = request.files['file']
    img = cv2.imdecode(np.frombuffer(file.read(), np.uint8), cv2.IMREAD_COLOR)
    
    if img is None:
        return jsonify({"error": "Invalid image"}), 400

    # 执行识别，返回格式: [(车牌号, 置信度, 车牌类型, 坐标框), ...]
    results = catcher(img)
    
    if results:
        occupied = True
        # results[0] 为元组，索引 0 即为车牌字符串
        license_plate = str(results[0][0])
    else:
        occupied = False
        license_plate = ""

    return jsonify({
        "occupied": occupied,
        "license_plate": license_plate
    })

# 修复：主程序入口必须使用 __name__ 和 __main__
if __name__ == '__main__':
    app.run(host="0.0.0.0", port=5000)