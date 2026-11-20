# v0.5 电气设计助手页面

访问：`http://localhost:8090/design-assistant/`

功能：自然语言需求输入、DrawingSpec 摘要、校核与待确认项、设备清单、NetSpec 网络、SVG 回路预览、下载 JSON、下载 DXF、跳转企业块管理。

当前仍使用规则解析器，不是大模型。AI 接入将在 v0.5.1 以可配置 Provider 和结构化输出方式加入。

同时修复企业块 SVG 预览滚动条：预览页面改为响应容器尺寸，外层 iframe 使用 `scrolling=no`，SVG 使用 `preserveAspectRatio=xMidYMid meet`。
