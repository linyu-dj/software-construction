package campus.utils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 反射通用对象工具（V4.3）。
 * <p>
 * 提供四类能力，全部基于 java.lang.reflect，不引任何第三方库：
 * 一是把一个对象的全部实例字段读成「字段名 → 值」的有序表；
 * 二是把对象渲染成可打印的多行文本，用于控制台排查数据；
 * 三是按字段名与类型把源对象的同名字段复制到目标对象；
 * 四是按方法名调用无参方法，取回返回值。
 * <p>
 * 设计口径：
 * 反射失败一律包装成 IllegalStateException 并带上字段 / 方法名，
 * 不向调用方抛受检异常，也不吞掉原因；
 * 只处理实例字段，静态字段与编译器生成的合成字段跳过；
 * 字段顺序取声明顺序，输出稳定，便于比对与写测试。
 */
public final class ReflectUtil {

    private ReflectUtil() {
    }

    /**
     * 读取对象的全部实例字段（含 private），返回「字段名 → 值」的有序表。
     *
     * @param target 目标对象，不能为 null
     */
    public static Map<String, Object> fieldMap(Object target) {
        if (target == null) {
            throw new IllegalStateException("反射读取失败：目标对象为 null。");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (Field field : instanceFields(target.getClass())) {
            try {
                field.setAccessible(true);
                result.put(field.getName(), field.get(target));
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("反射读取字段失败：" + field.getName(), e);
            }
        }
        return result;
    }

    /**
     * 把对象渲染成多行文本：第一行是类型与字段数，之后每行一个字段。
     * 值后面括号里是运行时类型，null 直接写 null，便于一眼看出「空在哪」。
     */
    public static String describe(Object target) {
        if (target == null) {
            return "对象为 null，无可描述字段。";
        }
        StringBuilder text = new StringBuilder();
        List<Field> fields = instanceFields(target.getClass());
        text.append("类型：").append(target.getClass().getName())
                .append("（").append(fields.size()).append(" 个字段）");
        for (Field field : fields) {
            Object value;
            try {
                field.setAccessible(true);
                value = field.get(target);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("反射读取字段失败：" + field.getName(), e);
            }
            text.append(System.lineSeparator())
                    .append("  ").append(field.getName()).append(" = ").append(value)
                    .append(value == null ? "" : " (" + value.getClass().getSimpleName() + ")");
        }
        return text.toString();
    }

    /**
     * 把源对象的同名字段复制到目标对象：名字相同且类型兼容才复制。
     *
     * @return 实际复制的字段个数
     */
    public static int copySameFields(Object source, Object target) {
        if (source == null || target == null) {
            throw new IllegalStateException("反射复制失败：源对象或目标对象为 null。");
        }
        int copied = 0;
        for (Field from : instanceFields(source.getClass())) {
            Field to;
            try {
                to = target.getClass().getDeclaredField(from.getName());
            } catch (NoSuchFieldException e) {
                continue;
            }
            if (!to.getType().isAssignableFrom(from.getType())
                    || Modifier.isFinal(to.getModifiers())) {
                continue;
            }
            try {
                from.setAccessible(true);
                to.setAccessible(true);
                to.set(target, from.get(source));
                copied++;
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("反射复制字段失败：" + from.getName(), e);
            }
        }
        return copied;
    }

    /** 调用无参方法并返回结果；方法不存在或调用失败统一包装成 IllegalStateException */
    public static Object invokeZeroArg(Object target, String methodName) {
        if (target == null) {
            throw new IllegalStateException("反射调用失败：目标对象为 null。");
        }
        try {
            Method method = target.getClass().getDeclaredMethod(methodName);
            method.setAccessible(true);
            return method.invoke(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("反射调用方法失败：" + methodName, e);
        }
    }

    /** 列出类型的字段声明：字段名与简单类型名，供界面对照 */
    public static List<String> fieldDescriptors(Class<?> type) {
        List<String> lines = new ArrayList<>();
        for (Field field : instanceFields(type)) {
            lines.add(field.getName() + " : " + field.getType().getSimpleName());
        }
        return lines;
    }

    /** 只取实例字段，跳过静态字段与编译器生成的合成字段（如 this$0） */
    private static List<Field> instanceFields(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Field field : type.getDeclaredFields()) {
            int modifiers = field.getModifiers();
            if (Modifier.isStatic(modifiers) || field.isSynthetic()) {
                continue;
            }
            fields.add(field);
        }
        return fields;
    }
}
