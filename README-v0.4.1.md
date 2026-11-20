# v0.4.1 Multipart 映射接口修复

`validate-symbol-mapping` 不再要求 multipart 中嵌套 JSON。Windows PowerShell 和 curl 对 JSON part 的 Content-Type、引号转义处理不一致，容易导致 Spring 在进入 Controller 前抛出转换异常。

改为普通表单字段：

```powershell
curl.exe -X POST `
  -F "file=@examples/sample-enterprise-template.dxf" `
  -F "symbolId=IEC_QF_3P" `
  -F "enterpriseBlockName=MCCB_3P" `
  -F "sourceFile=sample-enterprise-template.dxf" `
  "http://localhost:8090/api/v1/cad-templates/validate-symbol-mapping"
```

同时改进全局异常响应：参数错误返回400，媒体类型错误返回415，并在500时输出完整服务端异常栈。
