package com.jfct.jf_tools.utils;

import org.junit.jupiter.api.*;
import java.io.*;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class FileUtilsTest {

    /** 可切换测试根目录，默认使用系统临时目录，也可以改为手动指定路径 */
//    private final String TEST_ROOT = System.getProperty("user.dir") + "/test-temp";
     private final String TEST_ROOT = "E:\\Now\\Desktop\\test"; // ← 如果你想手动验证，可以改用这一行

    private File baseDir;

    @BeforeEach
    void setup() throws IOException {
        baseDir = new File(TEST_ROOT);
        if (baseDir.exists()) deleteRecursively(baseDir);
        baseDir.mkdirs();
    }

//    @AfterEach
//    void cleanup() throws IOException {
//        deleteRecursively(baseDir);
//    }

    /** 工具方法：递归删除目录 */
    private void deleteRecursively(File file) throws IOException {
        if (!file.exists()) return;
        if (file.isDirectory()) {
            File[] files = file.listFiles();
            if (files != null) for (File f : files) deleteRecursively(f);
        }
        Files.delete(file.toPath());
    }

    /** 测试 walkFiles：验证是否能正确递归遍历文件并提前终止 */
    @Test
    void walkFiles() throws IOException {
        File subDir = new File(baseDir, "sub");
        subDir.mkdirs();
        File f1 = new File(baseDir, "a.txt");
        File f2 = new File(subDir, "b.txt");
        Files.writeString(f1.toPath(), "A");
        Files.writeString(f2.toPath(), "B");

        AtomicInteger counter = new AtomicInteger(0);

        FileUtils.walkFiles(baseDir, f -> {
            counter.incrementAndGet();
            // 提前终止
            return !f.getName().equals("b.txt");
        });

        assertTrue(counter.get() >= 2, "至少遍历到主目录与一个文件");
    }

    /** 测试 copyWithConflictHandling：验证自动重命名避免覆盖 */
    @Test
    void copyWithConflictHandling() throws IOException {
        File src = new File(baseDir, "test.txt");
        Files.writeString(src.toPath(), "Hello");

        File dest1 = new File(baseDir, "copy.txt");
        File dest2 = new File(baseDir, "copy.txt");

        // 第一次复制
        FileUtils.copyWithConflictHandling(src, dest1);
        assertTrue(dest1.exists(), "第一次复制应成功");

        // 第二次复制（应生成 copy(1).txt）
        FileUtils.copyWithConflictHandling(src, dest2);
        File expected2 = new File(baseDir, "copy(1).txt");
        assertTrue(expected2.exists(), "应自动生成 copy(1).txt");
    }

    /** 测试 mergeDirectory：验证递归合并目录结构 */
    @Test
    void mergeDirectory() throws IOException {
        File srcDir = new File(baseDir, "src");
        File destDir = new File(baseDir, "dest");
        File subSrc = new File(srcDir, "sub");
        subSrc.mkdirs();
        Files.writeString(new File(srcDir, "a.txt").toPath(), "A");
        Files.writeString(new File(subSrc, "b.txt").toPath(), "B");

        // 第一次合并
        FileUtils.mergeDirectory(srcDir, destDir);
        assertTrue(new File(destDir, "a.txt").exists(), "a.txt 应该被复制");
        assertTrue(new File(destDir, "sub/b.txt").exists(), "子目录 b.txt 应该被复制");

        // 第二次合并（不应删除原有文件）
        Files.writeString(new File(srcDir, "c.txt").toPath(), "C");
        FileUtils.mergeDirectory(srcDir, destDir);
        assertTrue(new File(destDir, "a.txt").exists(), "旧文件应仍保留");
        assertTrue(new File(destDir, "c.txt").exists(), "新文件应被复制");
    }

    /** 测试 copyResource：验证能正确从 resources 复制文件 */
    @Test
    void copyResource() throws IOException {
        // 准备目标文件路径
        File target = new File(baseDir, "copied.json");

        // 假定 resources 里有 package-name.json（否则可换成任意存在的资源）
        FileUtils.copyResource("package-name.json", target);

        assertTrue(target.exists(), "应复制资源文件到目标路径");
        assertTrue(target.length() > 0, "文件内容应非空");
    }
}
