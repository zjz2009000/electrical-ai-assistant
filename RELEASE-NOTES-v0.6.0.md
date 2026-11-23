# Electrical AI Assistant v0.6.0 发布说明

## 概述

v0.6.0 将应用从单次制图工具升级为本地工程项目与不可变设计修订管理系统。数据保存在用户目录下的 H2 文件数据库，无需安装 PostgreSQL、Docker 或 Flyway。

## 主要能力

- Project 创建、编辑、分页、归档、唯一项目代码和乐观锁
- Design 与 P0/P1/P2 不可变修订
- 保存原始需求、RequirementSpec、DrawingSpec、校核问题和 Parser 元数据
- SHA-256 快照完整性校验，摘要不一致时拒绝返回修订快照
- `/projects/` 项目与修订管理页面
- 历史修订 SVG 预览和 DXF 下载，不重新调用 AI
- 修订对比、归档状态服务端校验和禁用 UI
- H2 数据库备份与恢复脚本

## 本地数据

数据库：`${user.home}/.electrical-ai/electrical-ai.mv.db`

备份默认输出到：`${user.home}/.electrical-ai/backups/`

恢复前必须停止应用，恢复脚本会拒绝在 `electrical-ai.lock.db` 存在时覆盖数据库。

## 构建

```powershell
mvn clean verify
```

构建产物：`target/electrical-ai-assistant-0.6.0.jar`
