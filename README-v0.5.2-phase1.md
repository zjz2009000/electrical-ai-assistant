# v0.5.2 第一阶段：受控需求模型与 Provider 基础架构

本阶段不调用外部 AI，也不修改现有 `/api/v1/drawings/design` 行为，保证安全回归。

新增：

- `RequirementSpec` 受控中间模型
- `RequirementProvider` 接口
- `RuleBasedRequirementProvider`
- `RequirementProviderRouter`
- Provider、模型、回退和警告元数据
- 电压、相数、频率、功率、控制电压、短路电流、DCS 接点类型和消防停机类型校验
- AUTO/RULE 模式走现有确定性规则解析器
- AI 模式在尚未配置 Provider 时 fail closed
- 离线单元测试，不访问真实外部模型

第二阶段才会增加 OpenAI-compatible HTTP Provider、严格 JSON 反序列化、超时与自动回退，并继续保持 Java 规则和拓扑引擎为最终裁决层。
