# v0.5.2 Phase 3：Provider 接入设计 API 与页面

新增 `/api/v1/drawings/design-with-provider`，请求包含 `requirement` 与 `parserMode`。响应包含 parserMetadata、RequirementSpec、DrawingSpec、校核问题和 renderable。

页面新增 AUTO、RULE、AI 模式，显示 Provider、模型、回退状态和解析警告。AI 只提取 RequirementSpec，随后仍由 Java 规则解析器生成确定性的 DrawingSpec、拓扑和校核结果。
