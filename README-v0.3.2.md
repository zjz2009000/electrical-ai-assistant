# v0.3.2 自动化测试与拓扑稳定化

新增 `CircuitTopologyService`，把 `NetSpec` 转成图结构，并使用 BFS 检查控制回路路径。

测试覆盖：
- 仅就地控制
- 仅DCS远程控制
- 就地加远程控制
- KM1自保持并联网络
- FR1 97-98故障反馈
- 完整控制路径
- 无功率阻断问题
- 重复网络 E201
- 不存在设备 E205
- 不存在端子 E206
- 完整回路无悬空必需端子

执行：

```powershell
mvn clean verify
```
