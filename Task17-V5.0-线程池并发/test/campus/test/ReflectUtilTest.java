package campus.test;

import campus.entity.CampusResource;
import campus.entity.User;
import campus.enums.ResourceStatus;
import campus.utils.ReflectUtil;

import java.util.List;
import java.util.Map;

/** 反射通用对象工具测试（V4.3）：字段读取、文本描述、同名字段复制、无参调用 */
public class ReflectUtilTest {

    private static User admin() {
        return new User("admin", "123456", "ADMIN", "2026-11-13 00:00:00");
    }

    public static void runAll(TestRunner runner) {
        runner.run("读取全部实例字段且保持声明顺序", () -> {
            Map<String, Object> fields = ReflectUtil.fieldMap(admin());
            Assert.equals(4, fields.size(), "User 应有 4 个实例字段");
            List<String> names = new java.util.ArrayList<>(fields.keySet());
            Assert.equals("username", names.get(0), "第一个字段应为 username");
            Assert.equals("password", names.get(1), "第二个字段应为 password");
            Assert.equals("role", names.get(2), "第三个字段应为 role");
            Assert.equals("registerTime", names.get(3), "第四个字段应为 registerTime");
        });

        runner.run("私有字段可直接读到值", () -> {
            Map<String, Object> fields = ReflectUtil.fieldMap(admin());
            Assert.equals("admin", fields.get("username"), "用户名应可读");
            Assert.equals("123456", fields.get("password"), "私有密码字段应可读");
        });

        runner.run("describe 输出类型与字段值", () -> {
            String text = ReflectUtil.describe(admin());
            Assert.contains("campus.entity.User", text, "应包含完整类型名");
            Assert.contains("4 个字段", text, "应包含字段数量");
            Assert.contains("username = admin", text, "应包含字段与值");
            Assert.contains("(String)", text, "应包含值的运行时类型");
        });

        runner.run("同名字段复制到目标对象", () -> {
            CampusResource source = new CampusResource("R001", "一号会议室", "教室",
                    ResourceStatus.AVAILABLE, "教学楼 3 层", "主会场");
            CampusResource target = new CampusResource();
            int copied = ReflectUtil.copySameFields(source, target);

            Assert.equals(6, copied, "CampusResource 六个同名字段都应复制");
            Assert.equals("R001", target.getId(), "编号应复制");
            Assert.equals(ResourceStatus.AVAILABLE, target.getStatus(), "枚举状态应复制");
            Assert.equals("主会场", target.getDescription(), "描述应复制");
        });

        runner.run("按方法名调用无参方法", () -> {
            Object value = ReflectUtil.invokeZeroArg(admin(), "getUsername");
            Assert.equals("admin", value, "getUsername 应返回 admin");
        });

        runner.run("字段描述只列名字与简单类型", () -> {
            List<String> descriptors = ReflectUtil.fieldDescriptors(CampusResource.class);
            Assert.equals(6, descriptors.size(), "应有 6 条字段描述");
            Assert.equals("status : ResourceStatus", descriptors.get(3), "第四个字段描述应含枚举类型");
        });
    }
}
