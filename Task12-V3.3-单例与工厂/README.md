# Task12 · V3.3 单例模式与简单工厂

## 本任务目标

V3.1 把装配上移到了启动类，问题是「只要有人愿意，仍然可以 new 第二个 DAO」：两个 Service 各持一份内存集合，数据就会分裂。本轮用饿汉式单例把六个核心对象收成唯一实例，再用简单工厂统一发放 DAO，让「重复实例化」这件事在代码里根本无法发生。

功能、实体字段、`Result` 格式、枚举、异常、持久化读写规则全部保持不变，只调整对象的获取方式。

## 改造范围

| 类 | 模式 | 说明 |
| --- | --- | --- |
| UserDao | 饿汉单例 | `private static final UserDao INSTANCE` + 私有构造 + `getInstance()` |
| ResourceDao | 饿汉单例 | 同上 |
| ReserveRecordDao | 饿汉单例 | 同上 |
| UserService | 饿汉单例 | 私有构造内部通过 `DaoFactory.getUserDao()` 取 DAO |
| ResourceService | 饿汉单例 | 同上，取资源与预约两个 DAO |
| ReserveRecordService | 饿汉单例 | 同上 |
| DaoFactory | 简单工厂 | 三个静态方法转发到各 DAO 的 `getInstance()` |

饿汉式而非懒汉式的原因：实例在类加载时创建，由 JVM 保证只创建一次，不需要 `synchronized` 与双重检查；三个 DAO 的构造只是建一个空 `ArrayList`，提前创建没有代价。

## 依赖关系

```
SystemMain
   ├── UserService.getInstance()        ─┐
   ├── ResourceService.getInstance()    ─┼──► DaoFactory ──► UserDao / ResourceDao
   └── ReserveRecordService.getInstance()─┘                └► ReserveRecordDao
```

启动类不再 `new` 任何 DAO 或 Service；业务层也不再自己 `new` DAO。想拿数据对象，只能问工厂；想拿业务对象，只能问 `getInstance()`。

## 验收标准与验证

| 验收项 | 验证方式 |
| --- | --- |
| 多次 `getInstance()` 为同一对象 | `SingletonFactoryTest` 用 `==` 断言六个入口 |
| 工厂发出的就是单例本身 | 断言 `DaoFactory.getUserDao() == UserDao.getInstance()` |
| 多份引用共享同一份内存 | 写入一条后，从工厂与业务层分别读取，均能看到 |

`reserve.txt` 只被加载一次：单例保证同一 DAO 实例，`initialize()` 在启动时调用一次，之后的读写都作用在这份内存集合上，不会出现两个 DAO 各读一遍文件、互相覆盖写回的情况。

## 运行与测试

```
run.bat        编译并运行
test.bat       编译并跑全部用例（56 条）
```

56 条用例由 4 个测试类组成：用户 8、资源 13、预约 22、状态机 9、单例与工厂 4。
