# v0.4 ASCII DXF 企业模板导入

## 功能
- 上传最大25MB的ASCII DXF
- 提取AutoCAD版本、图层、文字样式、块、ATTDEF属性、INSERT实例
- 识别候选标题栏块
- 校验语义符号到企业块的映射
- 拒绝Binary DXF，不执行DXF中的代码或外部引用

## 测试上传

```powershell
$form = @{ file = Get-Item '.\\examples\\sample-enterprise-template.dxf' }
$result = Invoke-RestMethod -Method Post -Uri 'http://localhost:8090/api/v1/cad-templates/import-dxf' -Form $form
$result | ConvertTo-Json -Depth 20
```

Windows PowerShell 5.1 如果不支持 `-Form`，使用 curl.exe：

```powershell
curl.exe -X POST -F "file=@examples/sample-enterprise-template.dxf" http://localhost:8090/api/v1/cad-templates/import-dxf
```

## 真实图纸准备
在AutoCAD使用 `SAVEAS`，格式选择“AutoCAD 2013 DXF”或更新的ASCII DXF。上传前移除XREF并脱敏项目、客户和人员信息。
