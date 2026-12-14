package campus.service;

import campus.common.Result;
import campus.common.Roles;
import campus.entity.CampusResource;
import campus.enums.ResourceStatus;
import campus.entity.User;
import campus.exception.BusinessException;
import campus.exception.EmptyParamException;
import campus.exception.ResourceNotFoundException;
import campus.dao.ReserveRecordDao;
import campus.dao.DaoFactory;
import campus.dao.ResourceDao;
import campus.utils.FileUtil;
import campus.utils.Validator;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 资源业务类（V3.1），位于 service 层。
 * <p>
 * 只处理业务规则与流程：权限判断、字段校验、状态切换、删除前的预约检查。
 * 文件读写在 dao 层，输入输出在 view 层，本类不出现 Scanner 与 System.out。
 * <p>
 * 跨域依赖说明：删除资源前要判断「是否还有已通过的预约」，这一判断需要预约数据，
 * 因此本类持有 ReserveRecordDao；它读的是数据本身，不调用预约业务的流程方法，
 * 分层上仍属于「服务层组合两个数据访问对象」的合法依赖。
 */
public class ResourceService {

    /** 饿汉式单例：类加载时创建唯一业务入口 */
    private static final ResourceService INSTANCE = new ResourceService();

    private final ResourceDao resourceDao;
    private final ReserveRecordDao reserveDao;

    /** 私有构造：两个 DAO 都由简单工厂发放 */
    private ResourceService() {
        this.resourceDao = DaoFactory.getResourceDao();
        this.reserveDao = DaoFactory.getReserveRecordDao();
    }

    /** 全局唯一入口 */
    public static ResourceService getInstance() {
        return INSTANCE;
    }

    /**
     * 启动加载：确保数据文件存在 → 读入内存 → 空文件时写入三条示例资源。
     * 返回的 msg 由界面层打印。
     */
    public Result<Integer> initialize() {
        StringBuilder notice = new StringBuilder();
        if (resourceDao.ensureFile()) {
            notice.append("未找到资源数据文件，已自动创建 ").append(FileUtil.RESOURCE_FILE).append("。");
        }
        resourceDao.load();
        if (resourceDao.isEmpty()) {
            resourceDao.add(new CampusResource("R001", "一号会议室", "教室",
                    ResourceStatus.AVAILABLE, "教学楼 3 层", "可容纳 30 人"));
            resourceDao.add(new CampusResource("R002", "302 实验室", "实验室",
                    ResourceStatus.AVAILABLE, "实验楼 3 层", "需提前预约"));
            resourceDao.add(new CampusResource("R003", "投影仪 A", "设备",
                    ResourceStatus.AVAILABLE, "器材室", "借用需登记"));
            resourceDao.saveAll(resourceDao.snapshot());
            notice.append("资源数据文件为空，已写入 ").append(resourceDao.size()).append(" 个示例资源。");
        } else {
            notice.append("已从 ").append(FileUtil.RESOURCE_FILE).append(" 加载 ")
                    .append(resourceDao.size()).append(" 个资源。");
        }
        return Result.success(notice.toString(), resourceDao.size());
    }

    /** 新增资源：管理员专属，编号自动生成，状态默认可预约 */
    public Result<CampusResource> create(User operator, String name, String type,
                                         String location, String description) {
        try {
            Validator.requireAdmin(operator, "新增校园资源");
            requireValidFields(name, type, location, description);

            CampusResource resource = new CampusResource(
                    resourceDao.nextId(), name.trim(), type.trim(), ResourceStatus.AVAILABLE,
                    location.trim(), description == null ? "" : description.trim());
            resourceDao.add(resource);
            resourceDao.append(resource);
            return Result.success("资源新增成功：" + resource.getId() + " " + resource.getName(), resource);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 查询资源列表：管理员看全部，学生只看可预约的。
     * <p>
     * 旧写法（V2.1）：new ArrayList 后 for 循环逐条判断状态再 add。
     * 现在筛选交给 ResourceDao，业务层只决定「用哪个条件」。
     */
    public Result<List<CampusResource>> listFor(User operator) {
        try {
            List<CampusResource> resources = isAdmin(operator)
                    ? resourceDao.findAllSortedById()
                    : resourceDao.findByStatus(ResourceStatus.AVAILABLE);
            return Result.success("查询成功，共 " + resources.size() + " 条资源。", resources);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 名称模糊查询：管理员在全部资源里搜，学生只在可预约资源里搜。
     * 组合条件交给 resourceDao.search(status, keyword)，这个方法是新增的，行为上等价于
     * 「先按状态筛，再按名称筛，最后按编号排序」。
     */
    public Result<List<CampusResource>> searchByName(User operator, String keyword) {
        try {
            ResourceStatus status = isAdmin(operator) ? null : ResourceStatus.AVAILABLE;
            List<CampusResource> resources = resourceDao.search(status, keyword);
            return Result.success("查询成功，匹配「" + (keyword == null ? "" : keyword.trim())
                    + "」的资源共 " + resources.size() + " 条。", resources);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 按编号查询。
     * <p>
     * Optional 链：findById 找不到时 orElseThrow 抛 ResourceNotFoundException，
     * 抛出的异常被下面的 catch 转成 Result.fail。整条链上没有 null 被直接使用。
     * <p>
     * 学生查非可预约资源时同样抛出「未找到可预约资源」——不透露资源是否存在。
     */
    public Result<CampusResource> findById(User operator, String id) {
        try {
            Validator.requireNonBlank(id, "资源编号");
            CampusResource resource = resourceDao.findById(id.trim())
                    .orElseThrow(() -> new ResourceNotFoundException("未找到编号为 " + id + " 的资源。"));
            if (!isAdmin(operator) && resource.getStatus() != ResourceStatus.AVAILABLE) {
                throw new ResourceNotFoundException("未找到编号为 " + id + " 的可预约资源。");
            }
            return Result.success("查询成功。", resource);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    /** 修改资源：名称、类型、位置、状态四项，管理员专属 */
    public Result<Void> update(User operator, String id, String name, String type,
                               String location, ResourceStatus status) {
        try {
            Validator.requireAdmin(operator, "修改校园资源");
            CampusResource resource = resourceDao.findById(id == null ? null : id.trim())
                    .orElseThrow(() -> new ResourceNotFoundException("未找到编号为 " + id + " 的资源。"));
            requireValidFields(name, type, location, "");
            if (status == null) {
                throw new EmptyParamException("资源状态不能为空。");
            }

            resource.setName(name.trim());
            resource.setType(type.trim());
            resource.setLocation(location.trim());
            resource.setStatus(status);
            resourceDao.saveAll(resourceDao.snapshot());
            return Result.success("资源修改成功：" + id + " 已更新为 " + status.getLabel() + "。");
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 删除资源：管理员专属。
     * 存在「已通过（PASS）」的预约时禁止删除；只有待审核 / 已驳回 / 已取消记录的资源可以删。
     */
    public Result<Void> delete(User operator, String id) {
        try {
            Validator.requireAdmin(operator, "删除校园资源");
            String trimmedId = id == null ? null : id.trim();
            CampusResource resource = resourceDao.findById(trimmedId)
                    .orElseThrow(() -> new ResourceNotFoundException("未找到编号为 " + id + " 的资源。"));
            if (reserveDao.hasPassReservation(resource.getId())) {
                throw new BusinessException("资源 " + trimmedId
                        + " 存在已通过（PASS）的预约记录，禁止删除。请先处理该预约。");
            }
            if (!resourceDao.removeById(trimmedId)) {
                throw new ResourceNotFoundException("未找到编号为 " + trimmedId + " 的资源。");
            }
            resourceDao.saveAll(resourceDao.snapshot());
            return Result.success("删除成功：" + trimmedId + " 已从资源列表中移除。");
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    private static boolean isAdmin(User operator) {
        return operator != null && Roles.ADMIN.equals(operator.getRole());
    }

    // ==================== V4.1 高阶 Stream 统计 ====================

    /**
     * 资源状态分布统计。
     * 三种状态无论是否为 0 都列出，便于视图成表；分组与计数由 Stream 完成，
     * 不再手写 for 循环累加计数器。
     */
    public Result<Map<String, Long>> statusCount(User operator) {
        try {
            Validator.requireAdmin(operator, "查看资源状态统计");
            Map<String, Long> result = new LinkedHashMap<>();
            for (ResourceStatus status : ResourceStatus.values()) {
                result.put(status.name(), 0L);
            }
            resourceDao.snapshot().stream()
                    .collect(Collectors.groupingBy(
                            resource -> resource.getStatus().name(), Collectors.counting()))
                    .forEach(result::put);
            return Result.success("资源状态统计完成。", result);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    /** 资源类型分布统计：按类型分组计数，结果按类型名排序后返回 */
    public Result<Map<String, Long>> typeCount(User operator) {
        try {
            Validator.requireAdmin(operator, "查看资源类型统计");
            Map<String, Long> grouped = resourceDao.snapshot().stream()
                    .collect(Collectors.groupingBy(CampusResource::getType, Collectors.counting()));
            Map<String, Long> result = new LinkedHashMap<>();
            grouped.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(entry -> result.put(entry.getKey(), entry.getValue()));
            return Result.success("资源类型统计完成。", result);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    private void requireValidFields(String name, String type, String location, String description) {
        Validator.requireNonBlank(name, "资源名称");
        Validator.requireNonBlank(type, "资源类型");
        Validator.requireNonBlank(location, "资源位置");
        Validator.requireTextWithoutPipe(name, "资源名称");
        Validator.requireTextWithoutPipe(type, "资源类型");
        Validator.requireTextWithoutPipe(location, "资源位置");
        Validator.requireTextWithoutPipe(description, "资源描述");
    }
}
