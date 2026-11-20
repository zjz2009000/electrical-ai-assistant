# v0.4.4 浏览器 SVG 企业块预览

## 接口
- `GET /api/v1/cad-templates/block-assets/{symbolId}/preview.svg`
- `GET /api/v1/cad-templates/block-assets/{symbolId}/diagnostics`

支持浏览器预览：LINE、ARC、CIRCLE、LWPOLYLINE、TEXT、MTEXT、ATTDEF、SOLID、TRACE。自动计算边界、缩放并将DXF的Y轴转换到SVG坐标。

## 打开预览
```powershell
Start-Process "http://localhost:8090/api/v1/cad-templates/block-assets/IEC_QF_3P/preview.svg"
```

## 查看诊断
```powershell
Invoke-RestMethod "http://localhost:8090/api/v1/cad-templates/block-assets/IEC_QF_3P/diagnostics" | ConvertTo-Json -Depth 10
```

示例块只有一条LINE和三个ATTDEF，因此浏览器中会显示一条横线以及TAG、RATING、ICU文本。真实企业DXF导入后才会显示完整企业符号。
