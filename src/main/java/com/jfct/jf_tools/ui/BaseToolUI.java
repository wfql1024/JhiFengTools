package com.jfct.jf_tools.ui;

import com.jfct.jf_tools.config.BaseConfig;
import com.jfct.jf_tools.config.UserConfig;

import javax.swing.*;

/**
 * 所有工具 UI 的基础类
 * 提供配置读写方法、日志等通用支持
 */
public abstract class BaseToolUI extends JPanel {

    protected final String toolId;
    protected final UserConfig userConfig;

    public BaseToolUI(String toolId) {
        this.toolId = toolId;
        userConfig = new UserConfig(toolId);
    }

    /** 获取当前工具 id */
    public String getToolId() {
        return toolId;
    }
}
