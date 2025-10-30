package com.jfct.jf_tools.registry;

import com.jfct.jf_tools.ui.ScreenshotOrganizeUI;
// import com.jfct.jf_tools.ui.RenameToolUI; // 假设你有这个类

import javax.swing.*;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 工具注册表，存储工具 id、名称和对应 UI 类
 */
public class ToolRegistry {

    public static class ToolInfo {
        public final String name;
        public final Class<? extends JPanel> uiClass;

        public ToolInfo(String name, Class<? extends JPanel> uiClass) {
            this.name = name;
            this.uiClass = uiClass;
        }
    }

    // 工具 Map：id -> ToolInfo
    public static final Map<String, ToolInfo> TOOLS = new LinkedHashMap<>();

    static {
        TOOLS.put("ScreenshotOrganize", new ToolInfo("截图整理", ScreenshotOrganizeUI.class));
        TOOLS.put("RenameTool", new ToolInfo("重命名工具", null /* RenameToolUI.class */));
        TOOLS.put("EmojiOrganize", new ToolInfo("表情包整理", null));
        TOOLS.put("ImageCompress", new ToolInfo("图片压缩", null));
    }
}
