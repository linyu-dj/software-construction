# Task11 · V3.2 预约审核流程与状态机

## 本任务目标

V3.1 把代码分成了三层，但预约状态还是「想改就改」：只要调用方愿意，已驳回的记录可以被再次审核，已取消的记录可以被再次取消。本轮把状态收成一台状态机，只留四条合法边，并把审核过程需要的两条新事实落进数据文件。

## 状态机

`ReserveStatus` 固定四个状态，合法流转只有以下四条：

| 当前状态 | 允许流转到 | 含义 |
| --- | --- | --- |
| PENDING | PASS | 管理员审核通过，资源置为占用 |
| PENDING | REJECT | 管理员驳回，必须填写驳回原因 |
| PENDING | CANCEL | 学生主动撤回申请 |
| PASS | CANCEL | 学生取消已通过的预约，资源恢复可预约 |

REJECT 与 CANCEL 是终态，不接受任何流转。规则写在 `ReserveStatus.canTransferTo(target)` 里，业务层每次改状态前调用一次，不合法即抛 `InvalidReserveStateException`。这样「已驳回不能再审」「已取消不能二次取消」「已通过不能驳回」三种拦截共用同一段判断，不需要三处各写一个 if。

## 新增字段

`ReserveRecord` 增加两个字段，`reserve.txt` 同步扩到 10 个字段：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| rejectReason | String | 驳回原因，仅 REJECT 有值，其余为空串 |
| auditTime | LocalDateTime | 审核时间，审核通过或驳回时回填，未审核为 null |

读取时兼容旧的 8 字段行：缺少的两个字段按「无驳回原因、未审核」处理，历史数据不必清洗。

## 资源联动

| 动作 | 状态变化 | 资源变化 |
| --- | --- | --- |
| 审核通过 | PENDING → PASS | AVAILABLE → OCCUPIED |
| 审核驳回 | PENDING → REJECT | 不变 |
| 取消待审核 | PENDING → CANCEL | 不变 |
| 取消已通过 | PASS → CANCEL | OCCUPIED → AVAILABLE |
| 提交申请 | — | 资源非 AVAILABLE 时直接拒绝 |

冲突判定只把 PENDING 与 PASS 视为占用时段：已驳回、已取消的记录不占资源，同一时段可以重新预约。

## 菜单变化

管理员菜单扩到 9 项，新增待审核队列：

```
[1] 新增资源    [2] 查询全部资源    [3] 按名称查询
[4] 修改资源    [5] 删除资源
[6] 查询全部预约    [7] 待审核预约
[8] 审核预约    [9] 条件查询预约
```

审核入口先展示待审核队列，再按记录编号给结论；选择驳回时必须输入原因。学生端「我的预约」表格新增「驳回原因」列，一眼能看出被驳回的原因。

## 异常

新增 `ResourceOccupiedException`（资源被占用），与既有的 `InvalidReserveStateException`（状态非法变更）、`PermissionDeniedException`（无权审核 / 无权取消）、`ReserveNotFoundException`（记录不存在）配合使用。

## 运行与测试

```
run.bat        编译并运行
test.bat       编译并跑全部用例（52 条）
```

新增 9 条状态机用例，覆盖合法边矩阵、审核时间回填、驳回原因回填、空原因拒绝、已通过不能再驳回、已取消不能二次取消、资源占用拦截、已驳回复用时段、待审核队列过滤。
