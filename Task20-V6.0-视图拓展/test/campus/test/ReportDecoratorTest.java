package campus.test;

import campus.concurrent.ReportBundle;
import campus.entity.User;
import campus.common.Roles;
import campus.concurrent.AsyncReportService;
import campus.dao.ReserveRecordDao;
import campus.dao.ResourceDao;
import campus.entity.CampusResource;
import campus.entity.ReserveRecord;
import campus.enums.ReserveStatus;
import campus.enums.ResourceStatus;
import campus.report.BorderDecorator;
import campus.report.CountMapReportAdapter;
import campus.report.ExportTarget;
import campus.report.PlainReport;
import campus.report.Report;
import campus.report.StatisticsReportBuilder;
import campus.report.TextExportTarget;
import campus.report.TimestampDecorator;
import campus.report.TitleDecorator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 适配器与装饰器测试（V5.1）：Map 适配、三种装饰、叠加顺序、导出到文件 */
public class ReportDecoratorTest {

    private static User admin() {
        return new User("admin", "123456", Roles.ADMIN, "2026-11-13 00:00:00");
    }

    private static void seedData() {
        ResourceDao resources = ResourceDao.getInstance();
        resources.replaceAll(new ArrayList<>());
        resources.add(new CampusResource("R001", "一号会议室", "教室",
                ResourceStatus.AVAILABLE, "教学楼 3 层", ""));
        resources.add(new CampusResource("R002", "302 实验室", "实验室",
                ResourceStatus.OCCUPIED, "实验楼 4 层", ""));

        ReserveRecordDao reserves = ReserveRecordDao.getInstance();
        reserves.replaceAll(new ArrayList<>());
        LocalDateTime start = LocalDateTime.now().plusDays(4).withHour(9).withMinute(0)
                .withSecond(0).withNano(0);
        reserves.add(new ReserveRecord("B001", "R001", "student",
                LocalDateTime.now(), start, start.plusHours(1), ReserveStatus.PASS, ""));
        reserves.add(new ReserveRecord("B002", "R001", "student",
                LocalDateTime.now(), start.plusHours(2), start.plusHours(3), ReserveStatus.PASS, ""));
    }

    public static void runAll(TestRunner runner) {
        runner.run("适配器把计数表翻译成标签与条数", () -> {
            Map<String, Long> counts = new LinkedHashMap<>();
            counts.put("AVAILABLE", 2L);
            counts.put("OCCUPIED", 1L);
            Report adapter = new CountMapReportAdapter(
                    new PlainReport("资源状态分布", new ArrayList<>()), counts,
                    key -> ResourceStatus.parse(key).getLabel());

            Assert.equals("资源状态分布", adapter.title(), "标题应来自被适配对象");
            Assert.equals(2, adapter.lines().size(), "两条计数应翻译成两行");
            Assert.equals("可预约,2", adapter.lines().get(0), "首行应为标签与条数");
            Assert.equals("占用,1", adapter.lines().get(1), "次行应为占用与条数");
        });

        runner.run("标题装饰器只在头部加两行", () -> {
            List<String> rows = new ArrayList<>();
            rows.add("正文一");
            rows.add("正文二");
            Report report = new TitleDecorator(new PlainReport("原题", rows), "统计报表");

            Assert.equals(4, report.lines().size(), "两行正文加标题与分隔线共四行");
            Assert.equals("统计报表", report.lines().get(0), "首行应为新标题");
            Assert.equals("正文一", report.lines().get(2), "正文位置整体下移两行");
        });

        runner.run("边框装饰器首尾同线", () -> {
            Report inner = new PlainReport("报表", new ArrayList<>(Arrays.asList("a,b")));
            Report report = new BorderDecorator(inner, '-');

            List<String> lines = report.lines();
            Assert.equals(3, lines.size(), "一行正文加上下边框共三行");
            Assert.equals(lines.get(0), lines.get(2), "上下边框应等长同字符");
            Assert.equals("a,b", lines.get(1), "正文应保持原样");
        });

        runner.run("时间戳装饰器追加生成时间", () -> {
            Report report = new TimestampDecorator(new PlainReport("报表", new ArrayList<>()));
            List<String> lines = report.lines();

            Assert.equals(1, lines.size(), "空正文应只剩一行时间戳");
            Assert.contains("生成时间：", lines.get(0), "应带固定前缀");
        });

        runner.run("三层装饰叠加顺序正确", () -> {
            Report base = new PlainReport("报表", new ArrayList<>(Arrays.asList("x,1")));
            Report report = new BorderDecorator(new TitleDecorator(new TimestampDecorator(base), "总报表"));

            List<String> lines = report.lines();
            Assert.equals(6, lines.size(), "一行正文加标题两行、时间一行、边框两行");
            Assert.equals("总报表", lines.get(1), "标题应在首条边框之后");
            Assert.contains("生成时间：", lines.get(4), "时间戳应在正文之后");
        });

        runner.run("装饰后的报表可导出到文件", () -> {
            seedData();
            ReportBundle bundle = AsyncReportService.getInstance().generate(admin());
            Assert.isTrue(bundle.isSuccess(), "统计应成功：" + bundle.getMsg());

            Report report = new BorderDecorator(
                    new TitleDecorator(new TimestampDecorator(StatisticsReportBuilder.build(bundle)),
                            "校园资源预约系统 · 数据统计报表"));
            Path file = Paths.get("report_test.csv");
            ExportTarget target = new TextExportTarget();
            int wrote = target.write(file.toString(), report.lines());

            Assert.equals(report.lines().size(), wrote, "写入行数应与报表行数一致");
            try {
                List<String> readBack = Files.readAllLines(file, StandardCharsets.UTF_8);
                Assert.equals(wrote, readBack.size(), "读回行数应一致");
                Assert.contains("资源状态分布", String.join("", readBack), "应包含段落名");
            } catch (IOException e) {
                throw new IllegalStateException("读回导出文件失败", e);
            }
        });
    }
}
