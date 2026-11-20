# v0.4.5.1 管理页面入口修复

Spring Boot 对 `/cad-manager/` 的静态资源目录请求返回了目录内文件名，而不是自动返回 `index.html`。

修复后：
- `/cad-manager` 重定向到 `/cad-manager/`
- `/cad-manager/` 转发到 `/cad-manager/index.html`
- `/cad-manager/index.html` 返回真实 HTML
- 增加静态 HTML 和 JavaScript 资源测试
