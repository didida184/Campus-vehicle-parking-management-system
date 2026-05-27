const { spawn } = require('child_process');
const path = require('path');

console.log('Starting development servers...\n');

// 启动HTTP重定向服务器
const redirectServer = spawn(process.execPath, [path.join(__dirname, 'redirect-server.js')], {
  stdio: 'inherit'
});

redirectServer.on('error', (err) => {
  console.error('Failed to start redirect server:', err);
  process.exit(1);
});

// 等待一下再启动Vite
setTimeout(() => {
  console.log('\nStarting Vite dev server...\n');
  
  const vite = spawn('npm.cmd', ['run', 'dev:https'], {
    stdio: 'inherit',
    shell: true
  });

  vite.on('error', (err) => {
    console.error('Failed to start Vite:', err);
    redirectServer.kill();
    process.exit(1);
  });

  // 当Vite退出时,也关闭重定向服务器
  vite.on('exit', (code) => {
    console.log('\nVite server stopped.');
    redirectServer.kill();
    process.exit(code);
  });
}, 1000);

// 处理进程退出
process.on('SIGINT', () => {
  console.log('\nStopping all servers...');
  redirectServer.kill();
  process.exit(0);
});

process.on('SIGTERM', () => {
  redirectServer.kill();
  process.exit(0);
});
