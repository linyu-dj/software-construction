package campus.test;

import campus.common.Roles;
import campus.dao.DaoFactory;
import campus.dao.ReserveRecordDao;
import campus.dao.ResourceDao;
import campus.dao.UserDao;
import campus.entity.User;
import campus.service.ReserveRecordService;
import campus.service.ResourceService;
import campus.service.UserService;

import java.util.ArrayList;

/**
 * 单例与简单工厂验收测试（V3.3）。
 * <p>
 * 验收标准只有两条：反复取到的必须是同一个对象，多份引用必须看到同一份内存数据。
 * 用 == 判断对象身份，比 equals 更严格——这里要的确实就是「同一个实例」。
 */
public class SingletonFactoryTest {

    public static void runAll(TestRunner runner) {
        runner.run("DAO 反复取用为同一对象", () -> {
            Assert.isTrue(UserDao.getInstance() == UserDao.getInstance(), "UserDao 应为同一实例");
            Assert.isTrue(ResourceDao.getInstance() == ResourceDao.getInstance(), "ResourceDao 应为同一实例");
            Assert.isTrue(ReserveRecordDao.getInstance() == ReserveRecordDao.getInstance(),
                    "ReserveRecordDao 应为同一实例");
        });

        runner.run("工厂发出的就是单例本身", () -> {
            Assert.isTrue(DaoFactory.getUserDao() == UserDao.getInstance(), "工厂应返回 UserDao 单例");
            Assert.isTrue(DaoFactory.getResourceDao() == ResourceDao.getInstance(),
                    "工厂应返回 ResourceDao 单例");
            Assert.isTrue(DaoFactory.getReserveRecordDao() == ReserveRecordDao.getInstance(),
                    "工厂应返回 ReserveRecordDao 单例");
        });

        runner.run("业务入口为同一对象", () -> {
            Assert.isTrue(UserService.getInstance() == UserService.getInstance(), "UserService 应为同一实例");
            Assert.isTrue(ResourceService.getInstance() == ResourceService.getInstance(),
                    "ResourceService 应为同一实例");
            Assert.isTrue(ReserveRecordService.getInstance() == ReserveRecordService.getInstance(),
                    "ReserveRecordService 应为同一实例");
        });

        runner.run("多份引用看到同一份内存数据", () -> {
            UserDao dao = UserDao.getInstance();
            dao.replaceAll(new ArrayList<>());
            dao.add(new User("singleton", "123456", Roles.STUDENT, "2026-11-13 00:00:00"));

            Assert.equals(1, UserDao.getInstance().size(), "再取一次应看到同一条数据");
            Assert.equals(1, DaoFactory.getUserDao().size(), "工厂取到的也应是同一份数据");
            Assert.isTrue(UserService.getInstance().findByUsername("singleton").isSuccess(),
                    "业务层应能查到刚写入的数据");
        });
    }
}
