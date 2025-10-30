package com.jfct.jf_tools.config;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

public class ResourcesContainer {
    private final File resourcesDir;

    public ResourcesContainer() {

        RootConfig rootConfig = new RootConfig();
        String userDir = (String) rootConfig.get("userDir");
        if (userDir == null || userDir.isEmpty()) {
            // 根配置文件所在目录作为用户目录
            File rootFile = rootConfig.getConfigFile();
            File parentDir = rootFile.getParentFile();
            // 保存父目录路径到 rootConfig
            rootConfig.set("userDir", parentDir.getAbsolutePath());
            userDir = parentDir.getAbsolutePath();
        }

        // 在用户目录下创建 config 文件夹
        File configDir = new File(userDir, "resources");
        if (!configDir.exists()) configDir.mkdirs();

        this.resourcesDir = configDir;
    }

    public File getResourcesDir() {
        return resourcesDir;
    }

    public File getResourceFile(String resourceName) {
        return new File(resourcesDir, resourceName);
    }

    public void saveResource(String resourceName, Object value) {
        File targetFile = new File(resourcesDir, resourceName);
        try {
            // 如果父目录不存在，先创建
            File parent = targetFile.getParentFile();
            if (!parent.exists()) parent.mkdirs();

            // 将对象内容转成字符串写入文件
            String content = (value instanceof String str) ? str : value.toString();
            Files.writeString(targetFile.toPath(), content);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

}
