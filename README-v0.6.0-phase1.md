# v0.6.0 Phase 1：本地项目持久化

使用 H2 文件数据库和 Spring Data JPA，不需要安装 PostgreSQL、Docker 或 Flyway。

- 默认数据库：`${user.home}/.electrical-ai/electrical-ai.mv.db`
- 测试数据库：H2 内存数据库
- Project CRUD、分页、归档、代码唯一约束和乐观锁
- 分页默认 20，最大 100
- 删除为逻辑归档，不物理删除
- 时间使用 `OffsetDateTime`，应用默认时区为 `Asia/Hong_Kong`

后续迁移 PostgreSQL 时保留实体、Repository、Service 和 API，届时再引入 Flyway 并将 `ddl-auto` 改为 `validate`。
