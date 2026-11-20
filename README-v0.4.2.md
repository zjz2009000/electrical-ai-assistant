# v0.4.2 企业符号映射持久化

## 新增
- 校验并保存：`POST /api/v1/cad-templates/symbol-mappings`
- 查询全部：`GET /api/v1/cad-templates/symbol-mappings`
- 查询单个：`GET /api/v1/cad-templates/symbol-mappings/{symbolId}`
- 删除：`DELETE /api/v1/cad-templates/symbol-mappings/{symbolId}`
- 默认保存到 `data/symbol-mappings.json`
- 使用临时文件加替换方式原子写入
- 时间使用 Asia/Hong_Kong
- DXF导出器会使用保存后的企业块名

## 重要限制
v0.4.2 只持久化块名映射。导出时会以企业块名生成占位BLOCK，并不会复制上传DXF中的真实块几何。真实块实体复制将在v0.4.3完成。

## 保存映射
```powershell
curl.exe -X POST `
  -F "file=@examples/sample-enterprise-template.dxf" `
  -F "symbolId=IEC_QF_3P" `
  -F "enterpriseBlockName=MCCB_3P" `
  -F "sourceFile=sample-enterprise-template.dxf" `
  "http://localhost:8090/api/v1/cad-templates/symbol-mappings"
```
