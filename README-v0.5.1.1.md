# v0.5.1.1 VFD 消防与 PE 拓扑修复

- PE 网络移除错误的 `QF1.OUT`。
- 新增 `FIRE_SIGNAL -> KF1_COIL.A1` 与 `KF1_COIL.A2 -> FIRE_COMMON`。
- 消防接口类型未确认前仍保持阻断问题，不可签发。
- SVG 增加消防外部节点。
- 新增消防继电器与 PE 网络回归测试。
