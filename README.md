# Electrical AI Assistant MVP

这是一个可运行的电气工程 AI 辅助制图后端 MVP。当前实现聚焦于 380 V 电机控制回路，支持直接启动 DOL 和变频 VFD 两类模板。

## 已实现

- 中文自然语言需求解析，不依赖外部模型也可运行
- 结构化 `DrawingSpec`
- 阻断问题和规则校核
- SVG 工程预览
- ASCII DXF 导出，可用 AutoCAD 打开
- DOL/VFD 模板
- 就地/远程、急停、运行/故障/远方反馈、消防联锁等需求识别

## 重要边界

此版本是工程原型，不执行断路器额定值、分断能力、电缆截面、短路计算、保护配合或 SIL 安全设计。存在阻断问题时只能生成预览，不得签发施工图。

## 启动

要求 Java 21 和 Maven 3.9+：

```bash
mvn spring-boot:run
```

或 Docker：

```bash
docker build -t electrical-ai-assistant:0.1.0 .
docker run --rm -p 8080:8080 electrical-ai-assistant:0.1.0
```

## 1. 生成结构化设计

```bash
curl -s -X POST http://localhost:8080/api/v1/drawings/design \
  -H 'Content-Type: application/json' \
  --data-binary @examples/design-request.json > design-response.json
```

返回内容中的 `spec` 是后续唯一可信的绘图输入。

## 2. 生成 SVG 预览

先从 `design-response.json` 取出 `spec` 保存为 `spec.json`，然后：

```bash
curl -s -X POST http://localhost:8080/api/v1/drawings/preview.svg \
  -H 'Content-Type: application/json' \
  --data-binary @spec.json > preview.svg
```

## 3. 导出 DXF

```bash
curl -s -X POST http://localhost:8080/api/v1/drawings/export.dxf \
  -H 'Content-Type: application/json' \
  --data-binary @spec.json > drawing.dxf
```

## 下一阶段建议

1. 把 `RequirementParserService` 替换为受 JSON Schema 约束的 Azure OpenAI/Spring AI 解析器。
2. 将企业标准符号做成版本化块库。
3. 增加 C# AutoCAD 插件，读取 `DrawingSpec` 后插入 DWG 模板、块和属性。
4. 增加 PostgreSQL 保存规范、模板、符号、设计版本和审批记录。
5. 对正式制图增加人工审批状态机：DRAFT -> REVIEWED -> APPROVED -> RELEASED。
