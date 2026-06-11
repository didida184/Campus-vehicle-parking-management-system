const http = require('http');
const https = require('https');
const fs = require('fs');
const path = require('path');

// 加载环境变量
const envPath = path.join(__dirname, '.env');
const envContent = fs.readFileSync(envPath, 'utf-8');
const envVars = {};
envContent.split('\n').forEach(line => {
  line = line.trim();
  if (line && !line.startsWith('#')) {
    const [key, ...valueParts] = line.split('=');
    envVars[key.trim()] = valueParts.join('=').trim();
  }
});

const os = require('os');

// 获取本机真实IP地址(优先选择物理网卡)
function getLocalIP() {
  const interfaces = os.networkInterfaces();
  let bestIP = null;
  
  for (const name of Object.keys(interfaces)) {
    // 跳过虚拟网卡
    if (name.includes('vEthernet') || 
        name.includes('Hyper-V') || 
        name.includes('VMware') || 
        name.includes('VirtualBox')) {
      continue;
    }
    
    for (const iface of interfaces[name]) {
      // 优先选择10.x或192.168.x的物理网卡IP
      if (iface.family === 'IPv4' && !iface.internal) {
        if (iface.address.startsWith('10.') || iface.address.startsWith('192.168.')) {
          return iface.address;
        }
        if (!bestIP) {
          bestIP = iface.address;
        }
      }
    }
  }
  
  return bestIP || 'localhost';
}

const LOCAL_IP = getLocalIP();
const HTTPS_PORT = 5173;
const HTTP_PORT = 5174; // HTTP端口

// 创建HTTP服务器，重定向到HTTPS
const httpServer = http.createServer((req, res) => {
  // 根据请求的主机头决定重定向地址
  const host = req.headers.host || `localhost:${HTTP_PORT}`;
  const hostname = host.split(':')[0];
  
  let redirectHost;
  
  // 如果是外部域名(如ngrok),保持原域名并重定向到HTTPS端口
  if (hostname.includes('.ngrok') || 
      hostname.includes('.ngrok-free.dev') ||
      hostname.includes('.') && !hostname.match(/^\d+\.\d+\.\d+\.\d+$/)) {
    // 外部域名:保持域名,重定向到HTTPS端口
    redirectHost = host; // 保持完整的host(包含端口)
    // 但需要确保使用HTTPS端口
    if (host.includes(':')) {
      redirectHost = hostname + ':' + HTTPS_PORT;
    } else {
      redirectHost = hostname; // 默认HTTPS端口443
    }
    const httpsUrl = `https://${redirectHost}${req.url}`;
    res.writeHead(301, {
      'Location': httpsUrl,
      'Strict-Transport-Security': 'max-age=31536000; includeSubDomains'
    });
    res.end();
    console.log(`[Redirect External] ${req.url} -> ${httpsUrl}`);
    return;
  }
  
  // 本地访问处理
  if (hostname === 'localhost' || hostname === '127.0.0.1') {
    redirectHost = 'localhost';
  } else if (hostname === '0.0.0.0') {
    redirectHost = LOCAL_IP;
  } else {
    // IP地址访问
    redirectHost = hostname;
  }
  
  const httpsUrl = `https://${redirectHost}:${HTTPS_PORT}${req.url}`;
  res.writeHead(301, {
    'Location': httpsUrl,
    'Strict-Transport-Security': 'max-age=31536000; includeSubDomains'
  });
  res.end();
  console.log(`[Redirect] ${req.url} -> ${httpsUrl}`);
});

httpServer.listen(HTTP_PORT, '0.0.0.0', () => {
  console.log(`\n✓ HTTP to HTTPS Redirect Server is running`);
  console.log(`\n📍 Local Access:`);
  console.log(`  - HTTP:  http://localhost:${HTTP_PORT}/ (auto-redirects to HTTPS)`);
  console.log(`  - HTTPS: https://localhost:${HTTPS_PORT}/\n`);
  console.log(`🌐 Network Access (Team Collaboration):`);
  console.log(`  - HTTP:  http://${LOCAL_IP}:${HTTP_PORT}/ (auto-redirects to HTTPS)`);
  console.log(`  - HTTPS: https://${LOCAL_IP}:${HTTPS_PORT}/\n`);
  console.log(`☁️  For ngrok (Internet Access):`);
  console.log(`  Recommended: ngrok http https://${LOCAL_IP}:${HTTPS_PORT}`);
  console.log(`  Or use HTTP redirect: ngrok http ${HTTP_PORT}\n`);
  console.log(`💡 Tips:`);
  console.log(`  - Share the HTTPS URL with your team members`);
  console.log(`  - They need to accept the self-signed certificate warning`);
  console.log(`  - Make sure firewall allows port ${HTTPS_PORT} and ${HTTP_PORT}\n`);
});

// 优雅退出
process.on('SIGINT', () => {
  console.log('\nShutting down redirect server...');
  httpServer.close(() => {
    console.log('Redirect server closed.');
    process.exit(0);
  });
});
