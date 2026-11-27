package campus.controller;

import campus.common.Result;
import campus.entity.CampusResource;
import campus.entity.User;
import campus.enums.ResourceStatus;
import campus.service.ResourceService;
import java.util.List;


/**
 * {name} 控制器（V4.0）。
 * <p>
 * 视图与业务之间的一层薄壳：把界面动作翻译成业务方法调用，再把 Result 原样交回视图。
 * 这一层不写业务规则、不碰文件，只负责「哪个界面动作对应哪个业务方法」，
 * 将来换视图（Swing、网页）时，替换的是 view，这里是稳定的接缝。
 */
public class ResourceController {

    private static final ResourceController INSTANCE = new ResourceController();

    private final ResourceService resourceService;

    private ResourceController() {
        this.resourceService = ResourceService.getInstance();
    }

    public static ResourceController getInstance() {
        return INSTANCE;
    }

    /** 启动加载：建文件、读数据、空文件时写三条示例资源 */
    public Result<Integer> initialize() {
        return resourceService.initialize();
    }

    public Result<CampusResource> create(User operator, String name, String type,
                                         String location, String description) {
        return resourceService.create(operator, name, type, location, description);
    }

    public Result<List<CampusResource>> listFor(User operator) {
        return resourceService.listFor(operator);
    }

    public Result<List<CampusResource>> searchByName(User operator, String keyword) {
        return resourceService.searchByName(operator, keyword);
    }

    public Result<Void> update(User operator, String id, String name, String type,
                               String location, ResourceStatus status) {
        return resourceService.update(operator, id, name, type, location, status);
    }

    public Result<Void> delete(User operator, String id) {
        return resourceService.delete(operator, id);
    }

    public Result<CampusResource> findById(User operator, String id) {
        return resourceService.findById(operator, id);
    }

}
