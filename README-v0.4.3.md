# v0.4.3 真实企业块复制

保存符号映射时同时保存块内支持的DXF实体、ATTDEF、基点和图层。导出DXF时优先写入真实企业块，INSERT后生成ATTRIB。

支持复制：LINE、ARC、CIRCLE、LWPOLYLINE、POLYLINE、VERTEX、SEQEND、TEXT、MTEXT、ATTDEF、SOLID、TRACE。

运行数据：
- data/symbol-mappings.json
- data/block-assets.json

验证：保存映射后导出DXF，检查 `BLOCK/MCCB_3P` 后应出现源DXF中的 `LINE`，并在 `INSERT/MCCB_3P` 后出现 `ATTRIB` 的 TAG、RATING、ICU。

限制：复杂实体、动态块、HATCH、SPLINE、DIMENSION、代理对象及嵌套企业块暂不复制，会在导入warnings中显示。
