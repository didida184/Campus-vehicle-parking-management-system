# ngrok 内网穿透配置指南

## 配置说明

项目已简化配置，**移除了HTTP重定向服务器**。现在ngrok直接转发到HTTPS端口，更加简单可靠。

## 使用方法（唯一推荐）⭐

```bash
ngrok http https://10.77.192.125:5173
```

**优点**:
- ✅ 最简单直接
- ✅ 无额外重定向层
- ✅ 性能最好
- ✅ 不会有重定向问题

## 完整步骤

### 1. 启动开发服务器

```bash
npm run dev
```

确保看到类似输出：
```
VITE v4.x.x  ready in xxx ms

➜  Local:   https://localhost:5173/
➜  Network: https://10.77.192.125:5173/
```

### 2. 启动 ngrok

**推荐方式**（直接HTTPS）:
```bash
ngrok http https://10.77.192.125:5173
```

**或使用亚太区域服务器**（国内更快）:
```bash
ngrok http https://10.77.192.125:5173 --region ap
```

### 3. 获取公网URL

ngrok 会显示类似：
```
Forwarding  https://alongside-observer-snap.ngrok-free.dev -> https://10.77.192.125:5173
```

### 4. 分享给他人

将 ngrok 提供的URL分享给任何人：
```
https://alongside-observer-snap.ngrok-free.dev
```

**注意**: 
- ngrok-free.dev 域名首次访问会显示警告页面
- 点击 "Visit Site" 即可访问
- 这不是证书问题，是ngrok的安全提示

## 常见问题

### Q1: 为什么移除了HTTP重定向？

**A**: 
- ngrok可以直接转发HTTPS端口
- 不需要额外的HTTP→HTTPS转换
- 简化配置，减少出错可能
- 性能更好

### Q2: ngrok 显示的地址和实际访问不一致？

**A**: 
这通常是因为：
1. 本地服务器未运行
2. IP地址变化了
3. 防火墙阻止

**解决方法**:
```bash
# 重新生成证书（如果IP变了）
.\generate-cert.bat

# 重启开发服务器
npm run dev

# 重启 ngrok
ngrok http https://10.77.192.125:5173
```

### Q3: 如何让 ngrok URL 固定不变？

**A**: 
需要升级到 ngrok 付费计划，使用自定义域名功能。

免费版的URL每次重启都会变化。

### Q4: 其他人访问 ngrok URL 很慢？

**A**: 
ngrok 免费版的服务器在海外，国内访问较慢。

**解决方法**:
- 使用亚太区域服务器: `--region ap`
- 使用国内的穿透服务（如花生壳、natapp等）
- 或者部署到云服务器

### Q5: ngrok 连接断开怎么办？

**A**: 
免费版 ngrok 有连接时长限制。

**解决方法**:
- 定期重启 ngrok
- 考虑升级到付费版
- 或使用其他穿透工具

## 高级配置

### 指定区域服务器

```bash
# 使用亚洲服务器（更快）
ngrok http https://10.77.192.125:5173 --region ap
```

可用区域:
- `us` - 美国（默认）
- `eu` - 欧洲
- `ap` - 亚太（推荐国内使用）
- `au` - 澳洲
- `sa` - 南美
- `jp` - 日本

### 添加基本认证

```bash
ngrok http https://10.77.192.125:5173 --basic-auth="username:password"
```

### 查看请求日志

访问 ngrok 的 Web 界面：
```
http://127.0.0.1:4040
```

可以看到所有经过的请求详情。

## 故障排查

### 问题1: ngrok 无法连接

**检查**:
```bash
# 确认本地服务器在运行
curl -k https://10.77.192.125:5173/

# 确认防火墙允许
netstat -ano | findstr :5173
```

### 问题2: 访问 ngrok URL 显示错误

**可能原因**:
1. 本地服务器未运行
2. IP地址变化了
3. 防火墙阻止

**解决**:
```bash
# 重新生成证书（如果IP变了）
.\generate-cert.bat

# 重启开发服务器
npm run dev

# 重启 ngrok
ngrok http https://10.77.192.125:5173
```

### 问题3: SSL证书警告

这是正常的，因为使用的是自签名证书。

**对于 ngrok**:
- ngrok 自己提供HTTPS证书
- 你的自签名证书只在ngrok和你的服务器之间使用
- 最终用户看到的是ngrok的证书，不会有问题

## 最佳实践

1. **始终使用推荐的直接HTTPS方式**
   ```bash
   ngrok http https://10.77.192.125:5173
   ```

2. **使用前确认IP地址**
   ```bash
   ipconfig | findstr "IPv4"
   ```

3. **保持 ngrok 窗口打开**
   - 关闭 ngrok 窗口会停止穿透
   - 可以使用后台运行或 tmux/screen

4. **测试后再分享**
   - 先在另一个设备上测试URL
   - 确认能正常访问再分享给更多人

5. **注意安全**
   - ngrok URL是公开的
   - 不要暴露敏感信息
   - 考虑添加基本认证

---

**当前配置**:
- 本地HTTPS: `https://10.77.192.125:5173/`
- 推荐命令: `ngrok http https://10.77.192.125:5173`
- HTTP重定向: 已移除
