package campus.controller;

import campus.common.Result;
import campus.service.BackupService;

/**
 * 备份控制器（V5.2）。
 * <p>
 * 与三个业务控制器不同，这个控制器不经过日志代理：备份与恢复属于运维操作，
 * 结果直接由界面打印，不进入业务日志。它只做一层转发，保持「视图只认控制器」。
 */
public final class BackupController {

    private static final BackupController INSTANCE = new BackupController();

    private BackupController() {
    }

    public static BackupController getInstance() {
        return INSTANCE;
    }

    public Result<Integer> backup() {
        return BackupService.getInstance().backup();
    }

    public Result<Integer> restore() {
        return BackupService.getInstance().restore();
    }
}
