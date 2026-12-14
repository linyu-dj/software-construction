package campus.dao;

/**
 * DAO 简单工厂（V3.3）。
 * <p>
 * 业务层只认识工厂，不认识具体的 DAO 实现：需要哪个数据对象就问工厂要。
 * 目前三个 DAO 都是「内存集合 + 文本文件」的实现，工厂内部统一转发到各自的饿汉单例，
 * 所以拿到的永远是同一份内存数据。
 * <p>
 * 之所以用简单工厂而不是工厂方法族：现在只有一种实现。等任务 19 接数据库时，
 * 只需要在工厂里按配置切换返回的对象，业务层一行都不用改。
 */
public final class DaoFactory {

    private DaoFactory() {
        // 工厂类不允许实例化
    }

    public static UserDao getUserDao() {
        return UserDao.getInstance();
    }

    public static ResourceDao getResourceDao() {
        return ResourceDao.getInstance();
    }

    public static ReserveRecordDao getReserveRecordDao() {
        return ReserveRecordDao.getInstance();
    }
}
