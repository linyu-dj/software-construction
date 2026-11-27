# Task13 - V4.0 MVC 分层

本版本把「谁负责画界面、谁负责接住界面动作、谁负责业务、谁负责存取」四件事彻底拆开，
包结构按任务书要求调整为 `view` / `controller` / `service` / `dao` / `entity` / `enums` / `common`。

## 包结构

| 包 | 职责 | 本版变化 |
| --- | --- | --- |
| `campus.view` | 只做展示与参数收集 | 由 `campus.ui.console` 迁入并改名：`MainView`、`AdminView`、`StudentView` |
| `campus.controller` | 把界面动作翻译成业务调用 | 新增 `UserController`、`ResourceController`、`ReserveController` |
| `campus.service` | 业务规则 | 与 Task12 完全一致，未改动 |
| `campus.dao` | 文件读写 | 与 Task12 完全一致，含 `DaoFactory` |
| `campus.entity` | 数据载体 | 仅 `ReserveStatus`、`ResourceStatus` 移出 |
| `campus.enums` | 状态枚举 | 新增，承接上面两个枚举 |
| `campus.common` | `Result`、`Roles` | 未改动 |

## 依赖方向

```
view → controller → service → dao → utils(FileUtil)
```

- 视图不 import `service`，只 import `controller`，因此「界面换壳」时业务层零改动。
- 控制器不写业务规则、不判断状态能否流转，只做转发与命名；同一套规则不会出现两份。
- 启动类 `SystemMain` 只做一件事：`new MainView().start()`。

## 与 Task12 的差异

1. 三级包 `ui.console` 收敛为 `view`，三个类改名为 `MainView` / `AdminView` / `StudentView`。
2. 新增三个控制器，每个控制器持有对应业务的单例（`XxxService.getInstance()`）。
3. 视图的构造参数由「三个 Service」改为无参：控制器本身就是单例入口。
4. 状态枚举迁到 `campus.enums`，实体与业务统一 import 新位置。

## 运行

```bat
run.bat      :: 编译并启动控制台版本
test.bat     :: 编译并跑单元测试
```

## 测试

`campus.test.TestRunner`：56 条用例，全部通过。
业务代码未改动，因此 Task12 的用例在 Task13 上一次通过，可作为「重构不改变行为」的依据。
