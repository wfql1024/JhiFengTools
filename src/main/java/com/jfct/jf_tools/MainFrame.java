package com.jfct.jf_tools;

import com.jfct.jf_tools.registry.ToolRegistry;

import javax.swing.*;
import java.awt.*;
import java.util.Map;

/**
 * JhiFengTools 主窗口
 * 作者: JhiFeng
 */
public class MainFrame extends JFrame {

    private static MainFrame instance; // ✅ 单例引用
    private JTextArea logArea;
    private JLabel statusLabel;
    private JPanel toolPanel;

    public MainFrame() {
        instance = this; // ✅ 初始化时保存当前实例
        setTitle("JhiFengTools - 个人工具箱");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);

        initMenuBar();
        initLayout();

        setVisible(true);
    }

    public static MainFrame getInstance() {
        return instance;
    }

    /**
     * ✅ 全局日志输出方法（供所有类调用）
     */
    public static void log(String msg) {
        if (instance != null && instance.logArea != null) {
            SwingUtilities.invokeLater(() -> {
                instance.logArea.append(msg + "\n");
            });
        } else {
            System.out.println(msg); // 备用输出
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(MainFrame::new);
    }

    private void initMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu fileMenu = new JMenu("文件");
        JMenuItem exitItem = new JMenuItem("退出");
        exitItem.addActionListener(e -> System.exit(0));
        fileMenu.add(exitItem);

        JMenu toolsMenu = new JMenu("工具");
        JMenuItem refreshItem = new JMenuItem("刷新列表");
        toolsMenu.add(refreshItem);

        JMenu helpMenu = new JMenu("帮助");
        JMenuItem aboutItem = new JMenuItem("关于");
        aboutItem.addActionListener(e ->
                JOptionPane.showMessageDialog(this, "JhiFengTools\n由 JhiFeng 开发的个人工具箱。", "关于", JOptionPane.INFORMATION_MESSAGE)
        );
        helpMenu.add(aboutItem);

        menuBar.add(fileMenu);
        menuBar.add(toolsMenu);
        menuBar.add(helpMenu);
        setJMenuBar(menuBar);
    }

    private void initLayout() {
        setLayout(new BorderLayout());

        // 左侧工具列表区
        DefaultListModel<Map.Entry<String, ToolRegistry.ToolInfo>> listModel = new DefaultListModel<>();
        for (Map.Entry<String, ToolRegistry.ToolInfo> entry : ToolRegistry.TOOLS.entrySet()) {
            listModel.addElement(entry);
        }

        JScrollPane listScroll = getJScrollPane(listModel);
        add(listScroll, BorderLayout.WEST);

        // 中间工具内容区
        toolPanel = new JPanel(new BorderLayout());
        toolPanel.add(new JLabel("请选择左侧的工具。", SwingConstants.CENTER), BorderLayout.CENTER);
        add(toolPanel, BorderLayout.CENTER);

        // 底部日志与状态区
        JPanel bottomPanel = new JPanel(new BorderLayout());
        logArea = new JTextArea(5, 20);
        logArea.setEditable(false);
        bottomPanel.add(new JScrollPane(logArea), BorderLayout.CENTER);
        statusLabel = new JLabel("就绪");
        bottomPanel.add(statusLabel, BorderLayout.SOUTH);

        add(bottomPanel, BorderLayout.SOUTH);
    }

    private JScrollPane getJScrollPane(DefaultListModel<Map.Entry<String, ToolRegistry.ToolInfo>> listModel) {
        JList<Map.Entry<String, ToolRegistry.ToolInfo>> toolList = new JList<>(listModel);
        toolList.setCellRenderer((list, value, index, isSelected, cellHasFocus) -> {
            JLabel label = new JLabel(value.getValue().name);
            if (isSelected) {
                label.setBackground(list.getSelectionBackground());
                label.setForeground(list.getSelectionForeground());
                label.setOpaque(true);
            }
            return label;
        });

        toolList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                var entry = toolList.getSelectedValue();
                if (entry != null) {
                    loadTool(entry.getKey()); // ✅ 直接拿 id，无需反查
                }
            }
        });

        JScrollPane listScroll = new JScrollPane(toolList);
        listScroll.setPreferredSize(new Dimension(200, 0));
        return listScroll;
    }

    private void loadTool(String toolId) {
        toolPanel.removeAll();

        ToolRegistry.ToolInfo info = ToolRegistry.TOOLS.get(toolId);
        if (info != null) {
            try {
                if (info.uiClass != null) {
                    JPanel ui = info.uiClass
                            .getDeclaredConstructor(String.class)
                            .newInstance(toolId);
                    toolPanel.add(ui, BorderLayout.CENTER);
                } else {
                    toolPanel.add(new JLabel("该工具尚未实现 UI：" + info.name), BorderLayout.CENTER);
                }
                statusLabel.setText("已加载工具：" + info.name);
                log("切换到工具：" + info.name);
            } catch (Exception e) {
                e.printStackTrace();
                toolPanel.add(new JLabel("加载工具时出错：" + info.name), BorderLayout.CENTER);
            }
        } else {
            toolPanel.add(new JLabel("未知工具 ID：" + toolId), BorderLayout.CENTER);
            statusLabel.setText("未知工具：" + toolId);
            log("未知工具：" + toolId);
        }

        toolPanel.revalidate();
        toolPanel.repaint();
    }

}
