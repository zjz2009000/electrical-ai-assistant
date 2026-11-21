# v0.5.3 AI 可观测性与诊断

新增：
- `X-Correlation-ID` 请求关联 ID，非法或缺失值自动替换为 UUID
- `/api/v1/ai/status` 安全诊断接口，不返回 API Key
- `aiProvider` Actuator HealthIndicator
- Micrometer 指标 `electrical.ai.design.requests` 与 `electrical.ai.design.duration`
- 结构化脱敏审计日志，仅记录 mode、provider、model、fallback、耗时和异常类型
- 不记录用户完整需求、Authorization Header、API Key 或 Provider 原始正文

默认 Actuator 只暴露 health 与 info。若本地需要查看 metrics，可临时通过配置显式暴露 metrics，生产环境应由认证、网络策略和监控采集器保护。
