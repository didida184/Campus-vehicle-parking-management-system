# SSL证书配置完成总结

## ✅ 已完成的工作

### 1. 使用 mkcert 生成受信任的SSL证书

**生成的文件**:
- `172.30.48.1+3.pem` - SSL证书文件 (1.6 KB)
- `172.30.48.1+3-key.pem` - SSL私钥文件 (1.7 KB)

**证书详情**:
- **颁发者**: mkcert development CA
- **有效期**: 2026年5月9日 - 2028年8月9日 (约2年)
- **密钥长度**: RSA 2048位
- **支持的域名/IP**:
  - ✅ localhost
  - ✅ 172.30.48.1 (当前局域网IP)
  - ✅ 127.0.0.1 (IPv4回环)
  - ✅ ::1 (IPv6回环)

### 2. 自动化脚本

**创建的文件**:
- `generate-cert.ps1` - PowerShell证书生成脚本(使用mkcert)
- `generate-cert.bat` - 批处理包装器
- `start-dev.bat` - 智能启动脚本(自动检查证书)

**功能**:
- ✅ 自动检测本机IPv4地址
- ✅ 自动删除旧证书文件
- ✅ 使用mkcert生成新证书
- ✅ 自动更新 `.env` 配置文件
- ✅ 集成到启动流程中

### 3. 配置文件更新

**.env 文件已更新**:
```env
VITE_HTTPS_KEY_PATH=./172.30.48.1+3-key.pem
VITE_HTTPS_CERT_PATH=./172.30.48.1+3.pem
```

### 4. HTTP到HTTPS重定向

**创建的文件**:
- `redirect-server.js` - HTTP重定向服务器
- 监听端口: 5174 (HTTP) → 5173 (HTTPS)
- 支持智能重定向(根据访问来源自动选择正确的地址)

### 5. 文档

**创建的文档**:
- `证书自动生成说明.md` - 详细使用指南
- `快速开始.md` - 快速参考卡片
- `HTTP-HTTPS-重定向说明.md` - 重定向配置说明

## 🚀 使用方法

### 日常开发

```bash
npm run dev
```

或双击 `start-dev.bat`

这会自动:
1. 检查证书是否存在
2. 如果没有证书,自动调用生成脚本
3. 启动HTTP重定向服务器 (端口5174)
4. 启动Vite HTTPS服务器 (端口5173,支持局域网访问)

### 重新生成证书

如果IP地址变化或需要重新生成:

```bash
.\generate-cert.bat
```

## 🌐 访问地址

### 本机访问
- HTTP: http://localhost:5174/ (自动重定向到HTTPS)
- HTTPS: https://localhost:5173/
- **无安全警告** ✅ (因为使用了mkcert)

### 局域网访问
- HTTP: http://172.30.48.1:5174/ (自动重定向到HTTPS)
- HTTPS: https://172.30.48.1:5173/
- **本机无警告,团队成员需安装CA根证书**

## 👥 团队协作

### 你(主机)
1. 运行 `npm run dev`
2. 分享URL: `https://172.30.48.1:5173/`

### 团队成员
1. 安装mkcert: https://github.com/FiloSottile/mkcert/releases
2. 运行 `mkcert -install` 安装CA根证书
3. 在浏览器中访问你分享的URL
4. **无安全警告** ✅

## ⚙️ 技术栈

- **证书工具**: mkcert (受信任的本地CA)
- **前端框架**: Vue 3 + Vite
- **开发服务器**: Vite dev server (HTTPS + --host)
- **重定向**: Node.js HTTP服务器
- **自动化**: PowerShell + Batch脚本

## 📋 注意事项

1. **首次使用**: 确保已运行 `mkcert -install` 安装CA根证书
2. **防火墙**: 确保允许端口 5173 和 5174 的入站连接
3. **网络**: 你和团队成员必须在同一局域网
4. **IP变化**: 如果IP地址变了,运行 `.\generate-cert.bat` 重新生成证书

## ✨ 优势

相比自签名证书,使用mkcert的优势:

| 特性 | mkcert | 自签名 |
|------|--------|--------|
| 浏览器警告 | ❌ 无 | ⚠️ 有 |
| 安装复杂度 | 简单 | 复杂 |
| 用户体验 | 优秀 | 需手动信任 |
| 专业性 | 高 | 低 |
| 有效期 | ~2年 | 可自定义 |

## 🔍 验证

可以通过以下命令验证证书:

```bash
# 查看证书详情
openssl x509 -in "172.30.48.1+3.pem" -text -noout

# 测试HTTPS连接
curl -I https://localhost:5173/

# 测试HTTP重定向
curl -I http://localhost:5174/
```

---

**配置完成!** 现在可以运行 `npm run dev` 开始开发了。🎉
