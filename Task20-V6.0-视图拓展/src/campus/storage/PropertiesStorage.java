package campus.storage;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * 属性文件存储（V5.2）。
 * <p>
 * 一行记录存成一个属性：line.0、line.1……，再存一个 line.count。
 * 属性文件自带转义与 UTF-8 支持，含等号、冒号的内容不会破坏结构。
 */
public class PropertiesStorage implements Storage {

    public static final String DIRECTORY = "backup";

    @Override
    public String name() {
        return "属性文件（backup/*.properties）";
    }

    @Override
    public void save(String snapshotName, List<String> lines) {
        File directory = new File(DIRECTORY);
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IllegalStateException("无法创建备份目录：" + DIRECTORY);
        }
        Properties properties = new Properties();
        for (int i = 0; i < lines.size(); i++) {
            properties.setProperty("line." + i, lines.get(i) == null ? "" : lines.get(i));
        }
        properties.setProperty("line.count", String.valueOf(lines.size()));
        try (Writer writer = new OutputStreamWriter(
                new FileOutputStream(new File(directory, snapshotName + ".properties"), false),
                StandardCharsets.UTF_8)) {
            properties.store(writer, "campus snapshot " + snapshotName);
        } catch (IOException e) {
            throw new IllegalStateException("写入属性快照失败：" + snapshotName, e);
        }
    }

    @Override
    public List<String> load(String snapshotName) {
        File file = new File(DIRECTORY, snapshotName + ".properties");
        List<String> lines = new ArrayList<>();
        if (!file.exists()) {
            return lines;
        }
        Properties properties = new Properties();
        try (Reader reader = new InputStreamReader(
                new FileInputStream(file), StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new IllegalStateException("读取属性快照失败：" + snapshotName, e);
        }
        int count = parseCount(properties.getProperty("line.count"));
        for (int i = 0; i < count; i++) {
            String line = properties.getProperty("line." + i);
            if (line != null && !line.trim().isEmpty()) {
                lines.add(line);
            }
        }
        return lines;
    }

    @Override
    public boolean exists(String snapshotName) {
        return new File(DIRECTORY, snapshotName + ".properties").exists();
    }

    private static int parseCount(String text) {
        if (text == null) {
            return 0;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
