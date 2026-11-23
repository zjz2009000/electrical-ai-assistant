# v0.6.1 Phase 2：审核页面与签发版本

新增 DesignRelease，批准新修订时旧批准修订标记为 SUPERSEDED。项目页面增加提交审核、批准、驳回、审核历史和正式 DXF 操作。正式 DXF 先通过受控 approved snapshot 接口获取批准 DrawingSpec，再复用现有 DXF 导出端点。
