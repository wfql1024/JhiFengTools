package com.jfct.jf_tools.config;

import com.google.gson.reflect.TypeToken;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * 用户配置类，用于存储每个工具的个性化配置
 */
public class UserConfig extends BaseConfig {

    private final File configFile;
    private final Map<String, Map<String, Object>> allConfig = new HashMap<>();

    public UserConfig(String id) {
        super(id);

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
        File configDir = new File(userDir, "config");
        if (!configDir.exists()) configDir.mkdirs();

        // userConfig.json 放进 config 文件夹
        this.configFile = new File(configDir, "userConfig.json");

        loadFromFile();
    }


    @Override
    protected File getConfigFile() {
        return configFile;
    }

    @Override
    protected void loadFromFile() {
        if (!configFile.exists()) {
            try {
                // 初始化空结构
                allConfig.clear();
                configData.clear();
                allConfig.put(id, configData);

                // 创建文件与父目录
                configFile.getParentFile().mkdirs();
                Files.writeString(Path.of(configFile.getAbsolutePath()), "{}");
            } catch (IOException e) {
                e.printStackTrace();
            }
            return;
        }

        try {
            Type type = new TypeToken<Map<String, Map<String, Object>>>() {}.getType();
            String json = Files.readString(Path.of(configFile.getAbsolutePath()));
            Map<String, Map<String, Object>> fileData = gson.fromJson(json, type);

            if (fileData == null) fileData = new HashMap<>();

            allConfig.clear();
            allConfig.putAll(fileData);

            // 若当前 id 配置不存在，则创建新 Map
            Map<String, Object> section = allConfig.computeIfAbsent(id, k -> new HashMap<>());
            configData.clear();
            configData.putAll(section);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    @Override
    protected void saveToFile() {
        allConfig.put(id, new HashMap<>(configData));
        try {
            String json = gson.toJson(allConfig);
            Files.writeString(Path.of(configFile.getAbsolutePath()), json);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
