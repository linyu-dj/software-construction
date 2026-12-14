package campus.report;

import java.io.BufferedWriter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 文本文件导出目标（V5.1）。
 * <p>
 * 逐行写 UTF-8 文本，行尾统一换行。IO 失败包成 IllegalStateException，
 * 因为导出是用户主动操作，失败必须让界面看到，不能静默。
 */
public class TextExportTarget implements ExportTarget {

    @Override
    public int write(String fileName, List<String> lines) {
        if (fileName == null || fileName.trim().isEmpty()) {
            throw new IllegalArgumentException("导出文件名不能为空。");
        }
        if (lines == null) {
            throw new IllegalArgumentException("导出内容不能为 null。");
        }
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(fileName.trim(), false), StandardCharsets.UTF_8))) {
            for (String line : lines) {
                writer.write(line == null ? "" : line);
                writer.newLine();
            }
        } catch (IOException e) {
            throw new IllegalStateException("导出文件失败：" + fileName + "（" + e.getMessage() + "）", e);
        }
        return lines.size();
    }
}
