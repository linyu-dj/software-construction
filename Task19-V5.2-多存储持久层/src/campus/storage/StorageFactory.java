package campus.storage;

/**
 * 存储工厂（V5.2）。
 * <p>
 * 按系统属性 storage.mode 选择实现：text、properties、memory，缺省 text。
 * 一个模式只创建一个实例并缓存，等价于「按配置选单例」。
 * <p>
 * 用法：java -Dstorage.mode=properties -cp out campus.SystemMain
 */
public final class StorageFactory {

    public static final String MODE_PROPERTY = "storage.mode";
    public static final String MODE_TEXT = "text";
    public static final String MODE_PROPERTIES = "properties";
    public static final String MODE_MEMORY = "memory";

    private static final String DEFAULT_MODE = MODE_TEXT;

    private static Storage current;

    private StorageFactory() {
    }

    /** 取当前模式对应的存储；首次调用时创建并缓存 */
    public static synchronized Storage getStorage() {
        String mode = resolveMode();
        if (current == null || !nameOf(mode).equals(current.name())) {
            current = create(mode);
        }
        return current;
    }

    /** 当前生效的模式名，供界面展示 */
    public static String currentMode() {
        return resolveMode();
    }

    /** 支持的模式名，非法值退化为默认模式 */
    public static boolean isValidMode(String mode) {
        return MODE_TEXT.equals(mode) || MODE_PROPERTIES.equals(mode) || MODE_MEMORY.equals(mode);
    }

    private static String resolveMode() {
        String mode = System.getProperty(MODE_PROPERTY);
        if (mode == null) {
            return DEFAULT_MODE;
        }
        String trimmed = mode.trim().toLowerCase();
        return isValidMode(trimmed) ? trimmed : DEFAULT_MODE;
    }

    private static Storage create(String mode) {
        if (MODE_PROPERTIES.equals(mode)) {
            return new PropertiesStorage();
        }
        if (MODE_MEMORY.equals(mode)) {
            return new MemoryStorage();
        }
        return new TextFileStorage();
    }

    private static String nameOf(String mode) {
        return create(mode).name();
    }
}
