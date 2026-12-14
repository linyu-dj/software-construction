package campus.controller;

import campus.common.Result;
import campus.entity.CampusResource;
import campus.entity.User;
import campus.enums.ResourceStatus;
import campus.service.ResourceService;
import java.util.List;
import java.util.Map;

/**
 * 资源控制器（V4.0）。
 * 只做转发：界面动作进来，业务结果出去。新增、修改、删除的权限校验与状态判断，
 * 全部由 ResourceService 判定，本类不写任何 if。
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

    public Result<CampusResource> findById(User operator, String id) {
        return resourceService.findById(operator, id);
    }

    public Result<Void> update(User operator, String id, String name, String type,
                               String location, ResourceStatus status) {
        return resourceService.update(operator, id, name, type, location, status);
    }

    public Result<Void> delete(User operator, String id) {
        return resourceService.delete(operator, id);
    }

    public Result<Map<String, Long>> statusCount(User operator) {
        return resourceService.statusCount(operator);
    }

    public Result<Map<String, Long>> typeCount(User operator) {
        return resourceService.typeCount(operator);
    }
}
