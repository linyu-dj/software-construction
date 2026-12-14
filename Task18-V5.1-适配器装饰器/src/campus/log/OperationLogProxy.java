package campus.log;

import campus.annotation.OperationLog;
import campus.common.Result;
import campus.entity.User;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * 操作日志代理（V4.2）。
 * <p>
 * 用 JDK 动态代理给控制器套一层壳：调用进来先看方法上有没有 {@link OperationLog}，
 * 有就记一笔再原样转发，没有就直接转发。业务类一行不改，日志能力就挂上去了。
 * <p>
 * 三件必须写对的事：
 * 一是代理只认注解，不认方法名，所以加不加日志完全由注解决定；
 * 二是被代理方法抛出的异常会被反射包成 InvocationTargetException，必须拆包再抛，
 * 否则上层看到的异常类型全变成 InvocationTargetException；
 * 三是日志写入失败不能影响业务返回，这条由 OperationLogger 内部兜住。
 */
public class OperationLogProxy implements InvocationHandler {

    /** 被代理的真实对象，例如 UserController 单例 */
    private final Object target;

    private OperationLogProxy(Object target) {
        this.target = target;
    }

    /**
     * 生成代理对象。
     * <p>
     * Proxy.newProxyInstance 需要三样东西：类加载器、接口列表、调用处理器。
     * 这里要求 target 必须实现 type 这个接口，代理类才会在调用时转到 invoke。
     *
     * @param type   接口类型，调用方拿到的就是这个类型
     * @param target 真正干活的实现对象
     */
    public static <T> T wrap(Class<T> type, T target) {
        Object proxy = Proxy.newProxyInstance(
                type.getClassLoader(), new Class<?>[]{type}, new OperationLogProxy(target));
        return type.cast(proxy);
    }

    /**
     * 所有代理方法调用都会走到这里。
     * proxy 是生成的代理对象本身，method 是接口上声明的方法，args 是实参（可能为 null）。
     */
    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        OperationLog annotation = method.getAnnotation(OperationLog.class);
        if (annotation == null) {
            return invokeTarget(method, args);
        }

        long start = System.currentTimeMillis();
        try {
            Object result = invokeTarget(method, args);
            record(annotation, args, result, null, System.currentTimeMillis() - start);
            return result;
        } catch (Throwable error) {
            record(annotation, args, null, error, System.currentTimeMillis() - start);
            throw error;
        }
    }

    /**
     * 转发给真实对象，并把反射包出来的异常还原成原始异常。
     * 少了这一步，业务层抛的 BusinessException 到上层就变成了 InvocationTargetException。
     */
    private Object invokeTarget(Method method, Object[] args) throws Throwable {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw e.getTargetException();
        }
    }

    /** 按注解声明的口径决定成功与否，再交给 Logger 落盘 */
    private void record(OperationLog annotation, Object[] args, Object result,
                        Throwable error, long cost) {
        boolean success = error == null && isBusinessSuccess(result);
        String detail = error != null ? describe(error) : describe(result);
        long costToWrite = annotation.recordCost() ? cost : -1;
        OperationLogger.getInstance().log(annotation.value(), findOperator(annotation, args),
                success, costToWrite, detail);
    }

    /**
     * 业务是否成功：返回 Result 时看 isSuccess，返回其它类型时只要没抛异常就算成功。
     * 视图层拿到的 Result 是失败时，日志也必须记成失败，否则日志会和界面提示对不上。
     */
    private static boolean isBusinessSuccess(Object result) {
        if (result instanceof Result) {
            return ((Result<?>) result).isSuccess();
        }
        return true;
    }

    /**
     * 操作人解析，两步：
     * 注解指定了 operatorArg（>=0）时按参数下标取，字符串就是账号，User 就取用户名；
     * 没指定时在参数里找第一个 User 对象，找不到记为「游客」。
     */
    private static String findOperator(OperationLog annotation, Object[] args) {
        if (args == null || args.length == 0) {
            return "游客";
        }
        int index = annotation.operatorArg();
        if (index >= 0 && index < args.length) {
            return operatorOf(args[index]);
        }
        for (Object arg : args) {
            if (arg instanceof User) {
                return ((User) arg).getUsername();
            }
        }
        return "游客";
    }

    private static String operatorOf(Object arg) {
        if (arg instanceof User) {
            return ((User) arg).getUsername();
        }
        if (arg instanceof String) {
            return (String) arg;
        }
        return "游客";
    }

    /** 结果说明：Result 取业务提示，其它对象取类型名，避免把长列表写进日志 */
    private static String describe(Object result) {
        if (result == null) {
            return "-";
        }
        if (result instanceof Result) {
            return ((Result<?>) result).getMsg();
        }
        if (result instanceof String || result instanceof Number || result instanceof Boolean) {
            return String.valueOf(result);
        }
        return result.getClass().getSimpleName();
    }

    /** 异常说明：只记类型与消息，不把整段堆栈写进日志 */
    private static String describe(Throwable error) {
        return error.getClass().getSimpleName() + "：" + error.getMessage();
    }
}
