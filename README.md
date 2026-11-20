# Electrical AI Assistant v0.2

新增企业模板、符号库和 DXF BLOCK：QF、KM、FR、MOTOR、TERMINAL、DCS DI/DO、VFD。端口 8090。

## 启动
```powershell
mvn clean spring-boot:run
```

## 查看模板和符号
```powershell
Invoke-RestMethod http://localhost:8090/api/v1/templates | ConvertTo-Json -Depth 10
Invoke-RestMethod http://localhost:8090/api/v1/symbols | ConvertTo-Json -Depth 10
```

## 完整测试
```powershell
$r=Invoke-RestMethod -Method Post -Uri http://localhost:8090/api/v1/drawings/design -ContentType 'application/json; charset=utf-8' -InFile .\examples\design-request.json
$r.spec | ConvertTo-Json -Depth 20 | Set-Content .\spec.json -Encoding utf8
Invoke-WebRequest -Method Post -Uri http://localhost:8090/api/v1/drawings/preview.svg -ContentType 'application/json; charset=utf-8' -InFile .\spec.json -OutFile .\preview.svg
Invoke-WebRequest -Method Post -Uri http://localhost:8090/api/v1/drawings/export.dxf -ContentType 'application/json; charset=utf-8' -InFile .\spec.json -OutFile .\drawing.dxf
Start-Process .\preview.svg
```

## 接入真实企业图纸
将已审批的 DWG 另存为 DXF 后上传。下一步将读取其中的 BLOCK、ATTDEF、LAYER 和图框布局，生成 `SymbolDefinition` 与 `TemplateDefinition`，并保持原企业图层、字体、线宽、块属性和标题栏。当前内置块是可运行占位符，不冒充真实企业标准。
