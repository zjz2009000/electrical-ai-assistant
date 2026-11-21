# v0.5.2 第二阶段：OpenAI-compatible Provider 与自动回退

新增：

- JDK HttpClient 实现的 OpenAI-compatible `/v1/chat/completions` Provider
- API Key、Base URL、模型和超时均由配置/环境变量注入
- `response_format=json_object`
- 严格 Jackson 反序列化，拒绝未知字段和未知枚举
- RequirementSpec 范围校验
- AUTO 模式：AI 不可用或失败时回退规则解析器
- AI 模式：失败时明确报错，不静默回退
- Provider、模型、fallbackUsed 和 warnings 元数据
- 基于 JDK `HttpServer` 的离线测试，不访问真实模型

安全约束：不记录 API Key，不在错误消息中返回响应正文，不允许 AI 直接生成 DXF 或绕过 Java 规则校核。
