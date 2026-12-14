package campus.service;

import campus.common.Result;
import campus.dao.DaoFactory;
import campus.dao.ReserveRecordDao;
import campus.dao.ResourceDao;
import campus.dao.UserDao;
import campus.entity.CampusResource;
import campus.entity.ReserveRecord;
import campus.entity.User;
import campus.exception.BusinessException;
import campus.storage.EntityCodec;
import campus.storage.Storage;
import campus.storage.StorageFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * 备份与恢复业务（V5.2）。
 * <p>
 * 把三份内存快照编码成文本行交给 Storage 写走，恢复时解码并整体替换回 DAO。
 * 存储方式由 StorageFactory 按 storage.mode 决定，业务代码不区分文件还是内存。
 * <p>
 * 恢复是破坏性操作：只有三份快照都存在且用户快照非空时才执行，
 * 避免「备份没做成却被恢复成空库」。
 */
public final class BackupService {

    private static final BackupService INSTANCE = new BackupService();

    private static final String KEY_USERS = "users";
    private static final String KEY_RESOURCES = "resources";
    private static final String KEY_RESERVES = "reserves";

    private final UserDao userDao = DaoFactory.getUserDao();
    private final ResourceDao resourceDao = DaoFactory.getResourceDao();
    private final ReserveRecordDao reserveDao = DaoFactory.getReserveRecordDao();

    private BackupService() {
    }

    public static BackupService getInstance() {
        return INSTANCE;
    }

    /** 备份三份快照，返回写入的记录总数 */
    public Result<Integer> backup() {
        try {
            Storage storage = StorageFactory.getStorage();

            List<String> users = new ArrayList<>();
            for (User user : userDao.snapshot()) {
                users.add(EntityCodec.formatUser(user));
            }
            List<String> resources = new ArrayList<>();
            for (CampusResource resource : resourceDao.snapshot()) {
                resources.add(EntityCodec.formatResource(resource));
            }
            List<String> reserves = new ArrayList<>();
            for (ReserveRecord record : reserveDao.snapshot()) {
                reserves.add(EntityCodec.formatReserve(record));
            }

            storage.save(KEY_USERS, users);
            storage.save(KEY_RESOURCES, resources);
            storage.save(KEY_RESERVES, reserves);

            int total = users.size() + resources.size() + reserves.size();
            return Result.success("备份完成：" + storage.name() + "，用户 " + users.size()
                    + " 条、资源 " + resources.size() + " 条、预约 " + reserves.size() + " 条。", total);
        } catch (RuntimeException e) {
            return Result.fail("备份失败：" + e.getMessage());
        }
    }

    /** 从当前存储模式恢复三份快照，返回恢复的记录总数 */
    public Result<Integer> restore() {
        try {
            Storage storage = StorageFactory.getStorage();
            requireSnapshot(storage, KEY_USERS);
            requireSnapshot(storage, KEY_RESOURCES);
            requireSnapshot(storage, KEY_RESERVES);

            List<User> users = decodeUsers(storage.load(KEY_USERS));
            if (users.isEmpty()) {
                throw new BusinessException("备份中的用户数据为空，已取消恢复。");
            }
            List<CampusResource> resources = decodeResources(storage.load(KEY_RESOURCES));
            List<ReserveRecord> reserves = decodeReserves(storage.load(KEY_RESERVES));

            userDao.replaceAll(users);
            userDao.saveAll(users);
            resourceDao.replaceAll(resources);
            resourceDao.saveAll(resources);
            reserveDao.replaceAll(reserves);
            reserveDao.saveAll(reserves);

            int total = users.size() + resources.size() + reserves.size();
            return Result.success("恢复完成：" + storage.name() + "，用户 " + users.size()
                    + " 条、资源 " + resources.size() + " 条、预约 " + reserves.size() + " 条。", total);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        } catch (RuntimeException e) {
            return Result.fail("恢复失败：" + e.getMessage());
        }
    }

    private static void requireSnapshot(Storage storage, String key) {
        if (!storage.exists(key)) {
            throw new BusinessException("未找到备份快照「" + key + "」，当前存储模式为「"
                    + StorageFactory.currentMode() + "」，请先执行备份。");
        }
    }

    private static List<User> decodeUsers(List<String> lines) {
        List<User> users = new ArrayList<>();
        for (String line : lines) {
            User user = EntityCodec.parseUser(line);
            if (user != null) {
                users.add(user);
            }
        }
        return users;
    }

    private static List<CampusResource> decodeResources(List<String> lines) {
        List<CampusResource> resources = new ArrayList<>();
        for (String line : lines) {
            CampusResource resource = EntityCodec.parseResource(line);
            if (resource != null) {
                resources.add(resource);
            }
        }
        return resources;
    }

    private static List<ReserveRecord> decodeReserves(List<String> lines) {
        List<ReserveRecord> reserves = new ArrayList<>();
        for (String line : lines) {
            ReserveRecord record = EntityCodec.parseReserve(line);
            if (record != null) {
                reserves.add(record);
            }
        }
        return reserves;
    }
}
