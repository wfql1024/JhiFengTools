package com.jfct.jf_tools.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * 根配置类，可存储用户目录配置
 */
public class RootConfig {

    private final File configFile;
    private Map<String, Object> rootConfig;
    protected final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public RootConfig() {
        String userHome = System.getProperty("user.home");
        File dir = new File(userHome, "JhiFengTools");
        if (!dir.exists()) dir.mkdirs();
        this.configFile = new File(dir, "rootConfig.json");

        loadFromFile();
    }

    protected File getConfigFile() {
        return configFile;
    }

    protected void loadFromFile() {
        if (!configFile.exists()) {
            try {
                // 创建文件与父目录
                configFile.getParentFile().mkdirs();
                Files.writeString(Path.of(configFile.getAbsolutePath()), "{}");
            } catch (IOException e) {
                e.printStackTrace();
            }
            return;
        }

        try {
            Type type = new TypeToken<Map<String, Object>>() {}.getType();
            String json = Files.readString(Path.of(configFile.getAbsolutePath()));
            rootConfig = gson.fromJson(json, type);

            if (rootConfig == null) rootConfig = new HashMap<>();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    protected void saveToFile() {
        try {
            String json = gson.toJson(rootConfig);
            Files.writeString(Path.of(configFile.getAbsolutePath()), json);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** 获取配置项（自动刷新最新文件） */
    public Object get(String key) {
        loadFromFile();
        return rootConfig.get(key);
    }

    /** 设置配置项（自动保存到文件） */
    public void set(String key, Object value) {
        rootConfig.put(key, value);
        saveToFile();
    }
}
