package campus.controller.impl;

import campus.common.Result;
import campus.controller.ResourceController;
import campus.entity.CampusResource;
import campus.entity.User;
import campus.enums.ResourceStatus;
import campus.service.ResourceService;

import java.util.List;
import java.util.Map;

/**
 * 资源控制器实现（V4.2）。
 * 转发逻辑与 V4.0 一致，注解写在接口上，这里只负责把参数交给 ResourceService。
 */
public class ResourceControllerImpl implements ResourceController {

    private static final ResourceControllerImpl INSTANCE = new ResourceControllerImpl();

    private final ResourceService resourceService;

    private ResourceControllerImpl() {
        this.resourceService = ResourceService.getInstance();
    }

    public static ResourceControllerImpl getInstance() {
        return INSTANCE;
    }

    @Override
    public Result<Integer> initialize() {
        return resourceService.initialize();
    }

    @Override
    public Result<CampusResource> create(User operator, String name, String type,
                                         String location, String description) {
        return resourceService.create(operator, name, type, location, description);
    }

    @Override
    public Result<List<CampusResource>> listFor(User operator) {
        return resourceService.listFor(operator);
    }

    @Override
    public Result<List<CampusResource>> searchByName(User operator, String keyword) {
        return resourceService.searchByName(operator, keyword);
    }

    @Override
    public Result<CampusResource> findById(User operator, String id) {
        return resourceService.findById(operator, id);
    }

    @Override
    public Result<Void> update(User operator, String id, String name, String type,
                               String location, ResourceStatus status) {
        return resourceService.update(operator, id, name, type, location, status);
    }

    @Override
    public Result<Void> delete(User operator, String id) {
        return resourceService.delete(operator, id);
    }

    @Override
    public Result<Map<String, Long>> statusCount(User operator) {
        return resourceService.statusCount(operator);
    }

    @Override
    public Result<Map<String, Long>> typeCount(User operator) {
        return resourceService.typeCount(operator);
    }
}
