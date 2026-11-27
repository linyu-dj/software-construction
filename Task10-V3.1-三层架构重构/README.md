# Task10 · V3.1 三层架构重构

## 本任务目标

V3.0 的代码能用，但职责混在一起：控制台菜单、业务判断、文件读写都挤在主类与业务类里，改一处要读五处。本轮按 `ui → service → dao` 强制分层重排整个项目，功能与交互保持原样，只改变代码的组织方式与依赖方向。

分层的判定标准很直接：**每一层只认识下一层的接口，不认识上一层的存在。** 视图层读输入、打菜单、展示 `Result`；业务层做校验与流程；数据访问层维护内存集合并读写文件。

## 包结构

```
Task10-V3.1-三层架构重构/
├── src/campus/
│   ├── SystemMain.java                    启动类：装配 DAO → Service → View，然后启动
│   ├── ui/console/                        视图层
│   │   ├── ConsoleView.java               游客菜单、登录注册、角色分发、表格打印
│   │   ├── AdminMenuView.java             管理员 8 项菜单
│   │   └── StudentMenuView.java           学生 5 项菜单
│   ├── service/                           业务层
│   │   ├── UserService.java               注册、登录、查询；启动加载与默认账号
│   │   ├── ResourceService.java           资源增删改查、权限过滤、删除前预约检查
│   │   └── ReserveRecordService.java      提交、取消、审核、条件查询
│   ├── dao/                               数据访问层
│   │   ├── UserDao.java                   内存集合 + user.txt 读写
│   │   ├── ResourceDao.java               内存集合 + resource.txt 读写
│   │   └── ReserveRecordDao.java          内存集合 + reserve.txt 读写
│   ├── entity/                            User、CampusResource、ReserveRecord 及两个状态枚举
│   ├── exception/                         11 个自定义异常
│   ├── common/                            Result<T>、Roles
│   └── utils/                             FileUtil、TimeUtil、Validator
├── test/campus/test/                      43 条用例（User 8 / Resource 13 / Reserve 22）
├── run.bat                                编译并运行
└── test.bat                               编译并跑全部用例
```

## 依赖方向

```
ui.console  →  service  →  dao  →  utils.FileUtil  →  文本文件
```

- 视图层不 import `campus.dao`，也不 import `java.io`；
- 业务层不 import `java.util.Scanner`，不出现 `System.out`；
- 数据访问层不 import `campus.service`，不抛业务异常，只负责"存进去、取出来"；
- 三个 DAO 由 `SystemMain` 一次创建、注入给 Service，三个 Service 因此共享同一份内存数据。V3.0 里"处处 new 一个 Store"的隐患，本轮先以装配根的方式按住，任务 12 再用单例与工厂正式解决。

## 与 V3.0 的对应关系

| V3.0 | V3.1 | 变化原因 |
| --- | --- | --- |
| `campus.SystemMain`（556 行） | `ui.console.*` + `SystemMain`（装配） | 界面逻辑归位，主类只剩装配 |
| `biz.UserManager` | `service.UserService` | 业务层统一命名 |
| `biz.ResourceManager` | `service.ResourceService` | 同上 |
| `biz.ReserveManager` | `service.ReserveRecordService` | 同上 |
| `store.UserStore` 等 | `dao.UserDao` 等 | 数据访问层统一命名，并接管 `FileUtil` 读写入口 |
| 业务类直接调 `FileUtil` | 业务类调 `dao.append / saveAll / load` | 业务层不再关心文件格式 |
| 启动初始化写在主类 | 三个 Service 的 `initialize()` | 加载与默认数据属于流程，不属于界面 |

## 运行

```
run.bat
```

内置账号：`admin / 123456`、`student / 123456`。首次运行自动生成 `user.txt`、`resource.txt`、`reserve.txt` 并写入默认数据。

## 测试

```
test.bat
```

43 条用例全部通过，覆盖注册登录、权限过滤、资源增删改查、预约冲突、审核联动、取消回滚，运行在独立的 `testtmp` 目录，不写坏正式数据文件。
