package com.jfct.jf_tools.config;

import com.google.gson.*;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * 全局配置基类，定义基础结构和通用操作
 */
public abstract class BaseConfig {

    protected final String id;                         // 工具 ID
    protected final Map<String, Object> configData;    // 当前工具的配置
    protected final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    protected BaseConfig(String id) {
        this.id = id;
        this.configData = new HashMap<>();
    }

    /** 子类必须定义配置文件路径 */
    protected abstract File getConfigFile();

    /** 读取配置文件并加载到内存 */
    protected abstract void loadFromFile();

    /** 保存配置文件 */
    protected abstract void saveToFile();

    // ===== 公共访问方法 =====

    /** 获取配置项（自动刷新最新文件） */
    public Object get(String key) {
        loadFromFile();
        return configData.get(key);
    }

    /** 设置配置项（自动保存到文件） */
    public void set(String key, Object value) {
        configData.put(key, value);
        saveToFile();
    }

    /** 获取当前配置对应的工具 ID */
    public String getId() {
        return id;
    }
}
