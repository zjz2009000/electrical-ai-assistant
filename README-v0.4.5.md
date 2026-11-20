# v0.4.5 企业块管理页面

启动服务后访问：

```text
http://localhost:8090/cad-manager/
```

页面能力：
- 上传并分析 ASCII DXF
- 查看块、实体、属性和图层
- 选择系统语义符号
- 兼容性检查
- 保存映射和真实块资产
- 浏览器 SVG 预览
- diagnostics 摘要
- 查询和删除已保存映射

前端为当前 Spring Boot 工程内的原生 HTML/CSS/JavaScript，无额外 Node.js 或 Angular 构建依赖。v0.5 需求趋稳后再迁移到 Angular 18。
