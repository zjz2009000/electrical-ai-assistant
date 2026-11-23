# v0.6.1 Phase 1：设计审核状态机

新增 READY_FOR_REVIEW → IN_REVIEW → APPROVED 状态流转，以及 IN_REVIEW → READY_FOR_REVIEW 驳回路径。审核操作要求当前修订、正确 designVersion、SHA-256 完整性通过且无 BLOCKING 校核项。所有动作保存不可变 DesignApprovalEvent。
