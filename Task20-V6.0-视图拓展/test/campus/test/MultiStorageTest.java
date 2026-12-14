package campus.test;

import campus.common.Result;
import campus.common.Roles;
import campus.dao.ReserveRecordDao;
import campus.dao.ResourceDao;
import campus.dao.UserDao;
import campus.entity.CampusResource;
import campus.entity.ReserveRecord;
import campus.entity.User;
import campus.enums.ReserveStatus;
import campus.enums.ResourceStatus;
import campus.service.BackupService;
import campus.storage.MemoryStorage;
import campus.storage.PropertiesStorage;
import campus.storage.Storage;
import campus.storage.StorageFactory;
import campus.storage.TextFileStorage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 多存储持久层测试（V5.2）：三种存储、工厂选型、备份恢复、无备份拒恢复 */
public class MultiStorageTest {

    private static void seedAll() {
        UserDao users = UserDao.getInstance();
        users.replaceAll(new ArrayList<>());
        users.add(new User("admin", "123456", Roles.ADMIN, "2026-11-13 00:00:00"));
        users.add(new User("student", "123456", Roles.STUDENT, "2026-11-13 00:00:00"));

        ResourceDao resources = ResourceDao.getInstance();
        resources.replaceAll(new ArrayList<>());
        resources.add(new CampusResource("R001", "一号会议室", "教室",
                ResourceStatus.AVAILABLE, "教学楼 3 层", ""));
        resources.add(new CampusResource("R002", "302 实验室", "实验室",
                ResourceStatus.OCCUPIED, "实验楼 4 层", ""));

        ReserveRecordDao reserves = ReserveRecordDao.getInstance();
        reserves.replaceAll(new ArrayList<>());
        LocalDateTime start = LocalDateTime.now().plusDays(3).withHour(9).withMinute(0)
                .withSecond(0).withNano(0);
        reserves.add(new ReserveRecord("B001", "R001", "student", LocalDateTime.now(),
                start, start.plusHours(1), ReserveStatus.PASS, "已通过"));
        reserves.add(new ReserveRecord("B002", "R001", "other", LocalDateTime.now(),
                start.plusHours(2), start.plusHours(3), ReserveStatus.PENDING, "待审"));
    }

    private static void clearAll() {
        UserDao.getInstance().replaceAll(new ArrayList<>());
        ResourceDao.getInstance().replaceAll(new ArrayList<>());
        ReserveRecordDao.getInstance().replaceAll(new ArrayList<>());
    }

    public static void runAll(TestRunner runner) {
        runner.run("文本存储读写往返", () -> {
            Storage storage = new TextFileStorage();
            List<String> lines = Arrays.asList("admin|123456|admin|2026-11-13 00:00:00",
                    "student|123456|student|2026-11-13 00:00:00");
            storage.save("storage_test", lines);

            Assert.isTrue(storage.exists("storage_test"), "快照应存在");
            Assert.equals(2, storage.load("storage_test").size(), "应读回两行");
            Assert.equals(lines.get(0), storage.load("storage_test").get(0), "首行应一致");
        });

        runner.run("属性存储保留特殊字符", () -> {
            Storage storage = new PropertiesStorage();
            List<String> lines = Arrays.asList("含等号=a:b", "含竖线|和空格 ");
            storage.save("props_test", lines);

            List<String> readBack = storage.load("props_test");
            Assert.equals(2, readBack.size(), "应读回两行");
            Assert.equals("含等号=a:b", readBack.get(0), "等号与冒号不应丢失");
            Assert.equals("含竖线|和空格 ", readBack.get(1), "竖线与尾部空格不应丢失");
        });

        runner.run("内存存储跨实例可见", () -> {
            MemoryStorage first = new MemoryStorage();
            first.save("memory_test", Arrays.asList("x"));
            MemoryStorage second = new MemoryStorage();

            Assert.isTrue(second.exists("memory_test"), "另一个实例应看到同一份快照");
            Assert.equals("x", second.load("memory_test").get(0), "内容应一致");
            second.clear();
            Assert.isFalse(second.exists("memory_test"), "清空后应不存在");
        });

        runner.run("工厂按属性选择存储实现", () -> {
            try {
                System.setProperty(StorageFactory.MODE_PROPERTY, StorageFactory.MODE_MEMORY);
                Assert.contains("内存", StorageFactory.getStorage().name(), "memory 应选内存实现");

                System.setProperty(StorageFactory.MODE_PROPERTY, StorageFactory.MODE_PROPERTIES);
                Assert.contains("属性", StorageFactory.getStorage().name(), "properties 应选属性实现");

                System.setProperty(StorageFactory.MODE_PROPERTY, StorageFactory.MODE_TEXT);
                Assert.contains("文本", StorageFactory.getStorage().name(), "text 应选文本实现");
            } finally {
                System.clearProperty(StorageFactory.MODE_PROPERTY);
            }
        });

        runner.run("备份后可完整恢复三张表", () -> {
            clearAll();
            seedAll();
            Result<Integer> backup = BackupService.getInstance().backup();

            Assert.isTrue(backup.isSuccess(), "备份应成功：" + backup.getMsg());
            Assert.equals(6, backup.getData(), "用户 2 + 资源 2 + 预约 2 共 6 条");

            clearAll();
            Result<Integer> restore = BackupService.getInstance().restore();
            Assert.isTrue(restore.isSuccess(), "恢复应成功：" + restore.getMsg());
            Assert.equals(2, UserDao.getInstance().size(), "用户应恢复为 2 条");
            Assert.equals(2, ResourceDao.getInstance().size(), "资源应恢复为 2 条");
            Assert.equals(2, ReserveRecordDao.getInstance().size(), "预约应恢复为 2 条");
            Assert.isTrue(UserDao.getInstance().exists("admin"), "内置管理员应被找回");
        });

        runner.run("没有备份时恢复被拒绝", () -> {
            for (String name : Arrays.asList("users", "resources", "reserves")) {
                try {
                    Path path = Paths.get(TextFileStorage.DIRECTORY, name + ".txt");
                    Files.deleteIfExists(path);
                } catch (IOException e) {
                    throw new IllegalStateException("清理备份文件失败", e);
                }
            }
            Result<Integer> restore = BackupService.getInstance().restore();
            Assert.isFalse(restore.isSuccess(), "无备份不应恢复成功");
            Assert.contains("未找到备份快照", restore.getMsg(), "提示应说明缺少快照");
        });
    }
}
