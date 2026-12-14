package campus.storage;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * 文本文件存储（V5.2）。
 * <p>
 * 每份快照一个 UTF-8 文本文件，放在 backup 目录下，一行一条记录。
 * 与主数据文件同一种格式思路，区别是这里只做快照，不参与日常读写。
 */
public class TextFileStorage implements Storage {

    public static final String DIRECTORY = "backup";

    @Override
    public String name() {
        return "文本文件（backup/*.txt）";
    }

    @Override
    public void save(String snapshotName, List<String> lines) {
        File directory = new File(DIRECTORY);
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IllegalStateException("无法创建备份目录：" + DIRECTORY);
        }
        File file = new File(directory, snapshotName + ".txt");
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(file, false), StandardCharsets.UTF_8))) {
            for (String line : lines) {
                writer.write(line == null ? "" : line);
                writer.newLine();
            }
        } catch (IOException e) {
            throw new IllegalStateException("写入快照失败：" + snapshotName, e);
        }
    }

    @Override
    public List<String> load(String snapshotName) {
        File file = new File(DIRECTORY, snapshotName + ".txt");
        List<String> lines = new ArrayList<>();
        if (!file.exists()) {
            return lines;
        }
        try (BufferedReader reader = new BufferedReader(
                new java.io.InputStreamReader(Files.newInputStream(file.toPath()), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    lines.add(line);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("读取快照失败：" + snapshotName, e);
        }
        return lines;
    }

    @Override
    public boolean exists(String snapshotName) {
        return new File(DIRECTORY, snapshotName + ".txt").exists();
    }
}
