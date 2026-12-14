package campus.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解（V4.2）。
 * <p>
 * 只负责「声明」：这个方法是需要记日志的业务动作，日志里该写什么名字。
 * 真正写文件的是 log 包里的代理，注解本身不执行任何逻辑。
 * <p>
 * 三个元注解决定它能在哪用、能活多久：
 * RUNTIME 表示编译进 class 文件后仍能被反射读取，这是自动日志能成立的前提；
 * METHOD 表示只能标在方法上；Documented 表示它会出现在生成的 API 文档里。
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface OperationLog {

    /**
     * 操作名称，写进日志的「动作」一列，例如「用户登录」「新增资源」。
     * 注解里这种没有默认值的元素，使用时必须显式赋值。
     */
    String value();

    /**
     * 操作人取自第几个参数，默认 -1 表示「自动去参数里找 User 对象」。
     * <p>
     * 登录、注册这类方法的参数里没有 User（只有账号密码字符串），
     * 此时把它设成 0，让代理直接取第 1 个参数当操作人账号。
     */
    int operatorArg() default -1;

    /**
     * 是否在日志里记录调用耗时，默认记录。
     * 个别高频只读方法（如每次刷新列表）可以关掉，避免日志文件膨胀过快。
     */
    boolean recordCost() default true;
}
