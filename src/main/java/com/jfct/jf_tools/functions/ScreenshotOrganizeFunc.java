package com.jfct.jf_tools.functions;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jfct.jf_tools.utils.FileUtils;

import javax.swing.*;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.jfct.jf_tools.MainFrame.log;

public class ScreenshotOrganizeFunc {
    private final PackageNameResolver resolver;
    private final java.util.function.Consumer<String> logger;
    private Map<String, Object> rules = new HashMap<>();

    private static final List<String> MEDIA_EXTS =
            List.of("jpg", "jpeg", "png", "gif", "bmp", "webp");

    public Map<String, Object> getRules(){
        return rules;
    }

    public ScreenshotOrganizeFunc(PackageNameResolver resolver, Consumer<String> logger) {
        this.resolver = resolver;
        this.logger = logger;
    }

    public void loadRules(String rulePath) {
        // ====== 读取规则文件 ======
        Map<String, Object> rootMap;
        try {
            ObjectMapper mapper = new ObjectMapper();
            if (rulePath == null) {
                System.out.println("读取文件: 默认文件");
                try (InputStream is = getClass().getClassLoader().getResourceAsStream("package-name.json")) {
                    rules = mapper.readValue(is, new TypeReference<Map<String, Object>>() {});
                }
//                System.out.println(rules.toString());
            } else {
                rules = mapper.readValue(new File(rulePath), new TypeReference<Map<String, Object>>() {});
//                System.out.println(rules.toString());
            }
        } catch (Exception e) {
            e.printStackTrace();
            rules = new HashMap<>();
        }

//        // ====== 将多级 Map 转为平铺 Map ======
//        flattenRules("", rootMap, rules);
//        System.out.println(rules);
    }

//    // ====== flattenRules 方法 ======
//    private void flattenRules(String prefix, Map<String, Object> node, Map<String, String> flatMap) {
//        // 将Map内容平铺
//        for (var entry : node.entrySet()) {
//            String key = entry.getKey();
//            Object val = entry.getValue();
//            String path = prefix.isEmpty() ? key : prefix + "." + key;
//
//            if (val instanceof Map<?, ?>) {
//                flattenRules(path, (Map<String, Object>) val, flatMap);
//            } else if (val instanceof String) {
//                flatMap.put(path, (String) val);
//            }
//        }
//    }

    @SuppressWarnings("unchecked")
    private boolean existsInRules(Map<String, Object> root, String pkg) {
        String[] parts = pkg.split("\\.");
        Map<String, Object> node = root;
        for (String part : parts) {
            Object next = node.get(part);
            if (!(next instanceof Map)) {
                return false;
            }
            node = (Map<String, Object>) next;
        }
        return true; // 到达末端说明路径存在
    }


    public void initNode(File root) {
        File[] files = root.listFiles();
        if (files == null) return;

        for (File file : files) {
            String pkg = null;

            if (file.isDirectory()) {
                pkg = extractPkgNameFromDir(file);
            } else if (file.isFile()) {
                pkg = extractPkgNameFromFile(file);
            }

            if (pkg == null || pkg.isEmpty()) continue;

            // 检查是否已经存在
            if (existsInRules(rules, pkg)) continue;

            addRuleToMap(pkg, null);
            System.out.println("新增包名规则节点: " + pkg);
        }
    }

    /**
     * 将完整包名递归存入Map
     * @param pkg 完整包名，比如 com.netease.onmyoji.mi
     * @param app 应用名
     */
    public void addRuleToMap(String pkg, String app) {
        String[] parts = pkg.split("\\.");
        Map<String, Object> node = rules;
        for (String part : parts) {
            Object next = node.get(part);
            if (!(next instanceof Map)) {
                next = new HashMap<String, Object>();
                node.put(part, next);
            }
            node = (Map<String, Object>) next;
        }
        if (app == null || app.isEmpty()) app = null;
        node.put("/", app);
    }

    @SuppressWarnings("unchecked")
    public void removeSubRules(String pkg) {
        String[] parts = pkg.split("\\.");
        Map<String, Object> node = rules;
        for (int i = 0; i < parts.length - 1; i++) {
            Object next = node.get(parts[i]);
            if (!(next instanceof Map)) {
                return; // 找不到对应节点，直接返回
            }
            node = (Map<String, Object>) next;
        }

        // 删除最后一级整个分支
        node.remove(parts[parts.length - 1]);
    }


    public void organize(File root, Supplier<Boolean> running) {
        File[] files = root.listFiles();
        if (files != null) {
            for (File file : files) {
                if (!running.get()) break;

                if (file.isDirectory()) {
                    handleFolder(file, root);  // 直接用 root 作为目标
                } else {
                    handleFile(file, root);    // 直接用 root 作为目标
                }
            }
        }
    }

    private String extractPkgNameFromFile(File file) {
        System.out.println("处理文件:" +  file.getAbsolutePath());
        String name = file.getName();
        String base = name.substring(0, name.lastIndexOf('.'));
        String[] parts = base.split("_");
        if (parts.length < 2) return null;
        String rightmost = parts[parts.length - 1];
        if (!rightmost.contains(".")) return null;
        return rightmost;
    }

    private String extractPkgNameFromDir(File dir) {
        String name = dir.getName();
        System.out.println("处理文件夹: " + dir.getAbsolutePath());

        // 跳过一级目录（不含点号）
        if (!name.contains(".")) return null;

        // 包名一般为字母、数字和点号，过滤掉明显不符合规则的
        if (!name.matches("[a-zA-Z0-9\\.]+")) return null;

        // 从右往左裁剪媒体后缀
        String[] parts = name.split("\\.");
        int end = parts.length;
        for (int i = parts.length - 1; i >= 0; i--) {
            if (MEDIA_EXTS.contains(parts[i].toLowerCase())) {
                end = i;
            } else {
                break;
            }
        }
        return String.join(".", java.util.Arrays.copyOf(parts, end));
    }


    private void handleFile(File file, File targetRoot) {
//        System.out.println("处理文件:" +  file.getAbsolutePath());
//        String name = file.getName();
//        String base = name.substring(0, name.lastIndexOf('.'));
//        String[] parts = base.split("_");
//        if (parts.length < 2) return;
//
//        // 从后提取包名
//        String pkg = parts[parts.length - 1];
        String pkg = extractPkgNameFromFile(file);
        if (pkg == null) return;
        String appName = resolveApp(rules, pkg);
        if (appName == null) return;

        // 建立目录 "应用名/包名"
        File target = new File(targetRoot, appName + "/" + pkg);
        target.mkdirs();

        File dest = new File(target, file.getName());
        FileUtils.moveWithConflictHandling(file, dest);
        logger.accept("整理文件: " + file.getName() + " → " + appName);
    }

    private void handleFolder(File dir, File targetRoot) {
        String name = dir.getName();
//        System.out.println("处理文件夹: " + dir.getAbsolutePath());
//
//        // 从右往左裁剪媒体后缀
//        String[] parts = name.split("\\.");
//        int end = parts.length;
//        for (int i = parts.length - 1; i >= 0; i--) {
//            if (MEDIA_EXTS.contains(parts[i].toLowerCase())) end = i;
//            else break;
//        }
//        String pkg = String.join(".", java.util.Arrays.copyOf(parts, end));

        String pkg = extractPkgNameFromDir(dir);
        String appName = resolveApp(rules, pkg);
        if (appName == null) return;

        // 按照规则创建目标路径：appName/pkg
        File target = new File(targetRoot, appName + "/" + pkg);
        target.mkdirs();

        // 合并内容到目标目录
        FileUtils.mergeDirectoryMove(dir, target);
        logger.accept("整理文件夹: " + name + " → " + target.getAbsolutePath());
    }


//    public String resolveFromMap(String pkg) {
//        System.out.println("传入的包名:" + pkg);
//        String[] keys = pkg.split("\\.");
//        Map<String, Object> node = rules;
//        System.out.println("当前规则:" + rules);
//        Object value = null;
//        for (String key : keys) {
//            Object next = node.get(key);
//            if (next instanceof Map) node = (Map<String, Object>) next;
//            else if (next instanceof String) return (String) next;
//            else if (node.containsKey("/")) {
//                value = node.get("/");
//                break;
//            } else break;
//        }
//        return value != null ? value.toString() : "未识别应用";
//    }

    /**
     * 按点分割路径从树状 Map 中查找应用名
     *
     * @param root 根节点 Map<String, Object>
     * @param path 完整包名路径，例如 "com.netease.onmyoji.mi"
     * @return 最近的非空精确值，找不到则返回 null
     */
    public static String resolveApp(Map<String, Object> root, String path) {
        String lastPrecise = null;
        Map<String, Object> node = root;
        String[] parts = path.split("\\.");

        for (String part : parts) {
            if (node == null) break;

            // 检查当前节点是否有 "/" 并且非空
            Object slashValue = node.get("/");
            if (slashValue instanceof String && slashValue != null) {
                lastPrecise = (String) slashValue;
            }

            // 继续向下找
            Object next = node.get(part);
            if (next instanceof Map) {
                node = (Map<String, Object>) next;
            } else if (next instanceof String) {
                // 有些叶子直接是字符串，也算精确值
                lastPrecise = (String) next;
                node = null; // 到叶子结束
            } else {
                // 当前 part 不存在，提前结束
                break;
            }
        }

        // 遍历结束后再检查最后一级的 "/"
        if (node != null) {
            Object slashValue = node.get("/");
            if (slashValue instanceof String && slashValue != null) {
                lastPrecise = (String) slashValue;
            }
        }

        return lastPrecise; // 找不到就是 null
    }

    @SuppressWarnings("unchecked")
    public void fillRules(Supplier<Boolean> running, Runnable onNodeProcessed) {
        if (rules == null || rules.isEmpty()) return;
        traverseAndFill(rules, "", running, onNodeProcessed);
    }

    private void traverseAndFill(Map<String, Object> node, String fullPath,
                                 Supplier<Boolean> running, Runnable onNodeProcessed) {
        if (node == null || !running.get()) return;

        for (Map.Entry<String, Object> entry : node.entrySet()) {
            if (!running.get()) break;

            String key = entry.getKey();
            Object value = entry.getValue();

            if ("/".equals(key)) continue;

            if (value instanceof Map<?, ?> subMap) {
                String nextPath = fullPath.isEmpty() ? key : fullPath + "." + key;
                Map<String, Object> sub = (Map<String, Object>) subMap;

                Object appName = sub.get("/");
                if (appName == null || appName.toString().trim().isEmpty()) {
                    String found = getAppName(nextPath);
                    if (found != null) {
                        sub.put("/", found);
                        SwingUtilities.invokeLater(() -> log("补全：" + nextPath + " → " + found));
                    }
                }

                // 每处理一个节点就执行回调
                if (onNodeProcessed != null) onNodeProcessed.run();

                traverseAndFill(sub, nextPath, running, onNodeProcessed);
            }
        }
    }




    public static String getAppName(String packageName) {
        String url = "https://app.mi.com/details?id=" + packageName + "&ref=search";
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                StringBuilder html = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    html.append(line);
                }
                return parseTitle(html.toString());
            }
        } catch (Exception e) {
            System.err.println("小米应用名查询失败: " + packageName + " -> " + e.getMessage());
            return null;
        }
    }

    private static String parseTitle(String html) {
        Matcher matcher = Pattern.compile("<title>(.*?)</title>").matcher(html);
        if (matcher.find()) {
            String title = matcher.group(1).trim();
            System.out.println(title);

            // 如果是小米首页默认标题（无效）
            if ("手机游戏应用商店_软件商店app下载-小米应用商店".equals(title)) {
                return null;
            }

            // 去掉固定后缀
            if (title.endsWith("-小米应用商店")) {
                title = title.substring(0, title.length() - "-小米应用商店".length()).trim();
            }

            return title.isEmpty() ? null : title;
        }
        return null;
    }


}
