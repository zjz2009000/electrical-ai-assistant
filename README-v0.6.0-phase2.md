# v0.6.0 Phase 2：Design 与不可变修订持久化

- Project 下创建设计，首次修订为 P0
- 后续生成 P1、P2，不覆盖旧快照
- 保存 RequirementSpec、DrawingSpec、校核问题与 Parser 元数据 JSON
- SHA-256 校验结构化快照
- 项目归档后禁止新增设计和修订
- H2 文件数据库继续使用，不保存 SVG/DXF 二进制
