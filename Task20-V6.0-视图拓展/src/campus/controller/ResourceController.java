package campus.controller;

import campus.annotation.OperationLog;
import campus.common.Result;
import campus.entity.CampusResource;
import campus.entity.User;
import campus.enums.ResourceStatus;
import java.util.List;
import java.util.Map;

/**
 * 资源控制器接口（V4.2）。
 * <p>
 * 只有「会改数据」的动作才标注 {@link OperationLog}；
 * 查询类方法不标注，因为一次菜单刷新就会写好几行日志，价值低且会把文件撑大。
 * 这就是「注解只声明、代理只认注解」带来的选择性：记哪些、不记哪些，全在这里一行写清。
 */
public interface ResourceController {

    Result<Integer> initialize();

    @OperationLog(value = "新增资源")
    Result<CampusResource> create(User operator, String name, String type,
                                  String location, String description);

    Result<List<CampusResource>> listFor(User operator);

    Result<List<CampusResource>> searchByName(User operator, String keyword);

    Result<CampusResource> findById(User operator, String id);

    @OperationLog(value = "修改资源")
    Result<Void> update(User operator, String id, String name, String type,
                        String location, ResourceStatus status);

    @OperationLog(value = "删除资源")
    Result<Void> delete(User operator, String id);

    Result<Map<String, Long>> statusCount(User operator);

    Result<Map<String, Long>> typeCount(User operator);
}
