# v0.5.3.1 HTTP 与运行环境加固

- `NoResourceFoundException` 返回 HTTP 404 / `NOT_FOUND`，不再被通用异常处理器记录为内部错误。
- `/favicon.ico` 返回 HTTP 204，避免浏览器自动请求产生 ERROR 堆栈。
- 所有 Map 形式的统一错误响应自动加入 `correlationId`。
- 增加 AI Health Indicator 三种状态测试。
- 增加 Micrometer 指标标签白名单测试。
- 增加错误响应与 Correlation ID 集成测试。
- 增加 `application-local.yml.example`，只含环境变量占位符。
- 增加 `scripts/verify-java21.ps1`，检查 Maven 是否运行在 Java 21 或更高版本。
