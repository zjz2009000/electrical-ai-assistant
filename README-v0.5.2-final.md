# v0.5.2 Final

最终收尾：

- AI Provider 未配置返回 HTTP 503 / `AI_PROVIDER_UNAVAILABLE`
- AI Provider 调用或响应错误返回 HTTP 502 / `AI_PROVIDER_ERROR`
- 错误响应不暴露 API Key、Provider 原始正文或用户完整需求
- Maven 版本对齐到 0.5.2
- 保留 AUTO 自动回退、RULE 确定性模式和 AI 强制模式
- 所有测试离线运行，不访问真实 AI 服务

完成后，在功能分支运行 `mvn clean verify`，提交、合并到本地 master，并创建本地 annotated tag `v0.5.2`。
