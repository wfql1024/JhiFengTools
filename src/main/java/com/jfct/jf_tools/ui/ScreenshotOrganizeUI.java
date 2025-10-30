package com.jfct.jf_tools.ui;

import com.jfct.jf_tools.MainFrame; // ✅ 引入主窗口类
import com.jfct.jf_tools.config.ResourcesContainer;
import com.jfct.jf_tools.config.UserConfig;
import com.jfct.jf_tools.functions.PackageNameResolver;
import com.jfct.jf_tools.functions.ScreenshotOrganizeFunc;
import com.jfct.jf_tools.utils.FileUtils;

import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 截图整理工具界面
 * 作者: wfql1024
 */
public class ScreenshotOrganizeUI extends BaseToolUI {
    private int totalCount = 0;
    private int processedCount = 0;
    private javax.swing.Timer refreshTimer;
    private final JTextField dirField = new JTextField();
    private final JTextField ruleField = new JTextField();
    private JButton startButton;
    private JButton queryNameButton;

    private volatile boolean running = false;
    private volatile boolean querying = false;
    private final ScreenshotOrganizeFunc organizer;

    private String currentRulePath = null;
    private final JTree ruleTree;
    private final DefaultTreeModel treeModel;
    private final DefaultMutableTreeNode rootNode;


    public ScreenshotOrganizeUI(String id) {
        super(id);
        userConfig.set("used", true);
        setLayout(new BorderLayout(10, 10));

        // ====== 顶部区域 ======
        JPanel topPanel = new JPanel(new GridLayout(2, 1, 5, 5));

        // 第一行：截图目录 + 选择目录 + 整理按钮
        JPanel row1 = new JPanel(new BorderLayout(5, 5));
        row1.add(new JLabel("截图目录:"), BorderLayout.WEST);
        // 文本框显示当前路径
        String lastDir = (String) userConfig.get("lastDir");
        if (lastDir != null && !lastDir.isEmpty()) {
            dirField.setText(lastDir);
        }
        row1.add(dirField, BorderLayout.CENTER);
        // 右侧按钮区域
        JPanel buttonPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(0, 5, 0, 0); // 按钮间距
        gbc.fill = GridBagConstraints.HORIZONTAL;
        JButton chooseButton = new JButton("选择目录");
        buttonPanel.add(chooseButton, gbc);
        startButton = new JButton("整理");
        buttonPanel.add(startButton, gbc);
        row1.add(buttonPanel, BorderLayout.EAST);

        // 第二行：整理规则 + 按钮组
        JPanel row2 = new JPanel(new BorderLayout(5, 5));
        JPanel rightBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        JButton defaultButton = new JButton("默认");
        rightBtns.add(defaultButton);
        JButton importButton = new JButton("导入");
        rightBtns.add(importButton);
        row2.add(new JLabel("整理规则:"), BorderLayout.WEST);
        String lastRulePath = (String) userConfig.get("lastRulePath");
        if (lastRulePath != null && !lastRulePath.isEmpty()) {
            currentRulePath = lastRulePath;
        } else {
            setRuleFieldDefault();
        }
        ruleField.setText(currentRulePath);

        row2.add(ruleField, BorderLayout.CENTER);
        row2.add(rightBtns, BorderLayout.EAST);

        // ====== 规则树区域 ======
        JPanel ruleListPanel = new JPanel(new BorderLayout());

        JPanel ruleHeader = new JPanel(new BorderLayout());
        ruleHeader.add(new JLabel("规则列表"), BorderLayout.WEST);
        JPanel ruleButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        JButton scanPkgButton = new JButton("扫描");
        queryNameButton = new JButton("查询");
        JButton addRuleButton = new JButton("+");
        JButton removeRuleButton = new JButton("-");
        JButton editRuleButton = new JButton("修改");
        JButton saveRuleButton = new JButton("保存");
        JButton exportButton = new JButton("导出");
        ruleButtons.add(scanPkgButton);
        ruleButtons.add(queryNameButton);
        ruleButtons.add(addRuleButton);
        ruleButtons.add(removeRuleButton);
        ruleButtons.add(editRuleButton);
        ruleButtons.add(saveRuleButton);
        ruleButtons.add(exportButton);
        ruleHeader.add(ruleButtons, BorderLayout.EAST);
        ruleListPanel.add(ruleHeader, BorderLayout.NORTH);

        rootNode = new DefaultMutableTreeNode("根规则");
        treeModel = new DefaultTreeModel(rootNode);
        ruleTree = new JTree(treeModel);
        ruleTree.setRootVisible(false);
        JScrollPane treeScroll = new JScrollPane(ruleTree);
        ruleListPanel.add(treeScroll, BorderLayout.CENTER);

        topPanel.add(row1);
        topPanel.add(row2);
        add(topPanel, BorderLayout.NORTH);
        add(ruleListPanel, BorderLayout.CENTER);

        // ====== 初始化整理功能类 ======
        PackageNameResolver resolver = new PackageNameResolver();
        organizer = new ScreenshotOrganizeFunc(resolver, this::log);
        loadRulesFromJson(currentRulePath);

        // ====== 按钮事件 ======
        // “选择目录”按钮逻辑
        chooseButton.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);

            String currentDir = dirField.getText().trim();
            if (!currentDir.isEmpty()) {
                File startDir = new File(currentDir);
                if (startDir.exists()) chooser.setCurrentDirectory(startDir);
            }

            int result = chooser.showOpenDialog(row1);
            if (result == JFileChooser.APPROVE_OPTION) {
                File selectedDir = chooser.getSelectedFile();
                dirField.setText(selectedDir.getAbsolutePath());
                userConfig.set("lastDir", selectedDir.getAbsolutePath());
            }
        });
        startButton.addActionListener(e -> {
            if (!running) startOrganizing();
            else stopOrganizing();
        });

        defaultButton.addActionListener(e -> {
            setRuleFieldDefault();
            ruleField.setText(currentRulePath);
            log("已切换到默认规则路径");
            loadRulesFromJson(currentRulePath);
        });

        importButton.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                currentRulePath = chooser.getSelectedFile().getAbsolutePath();
                ruleField.setText(currentRulePath);
                log("已导入规则: " + currentRulePath);
                loadRulesFromJson(currentRulePath);
            }
        });

        scanPkgButton.addActionListener(e -> {
            File rootDir = new File(dirField.getText());
            organizer.initNode(rootDir);
            rebuildTree();
        });

        queryNameButton.addActionListener(e -> {
            if (!querying) {
                startQuerying();
            } else {
                stopQuerying();
            }
        });



        addRuleButton.addActionListener(e -> {
            showRuleDialog("", "");

//            JTextField pkgField = new JTextField();
//            JTextField appField = new JTextField();
//            Object[] fields = {"包名:", pkgField, "应用名:", appField};
//            int res = JOptionPane.showConfirmDialog(this, fields, "添加规则", JOptionPane.OK_CANCEL_OPTION);
//            if (res == JOptionPane.OK_OPTION) {
//                String pkg = pkgField.getText().trim();
//                String app = appField.getText().trim();
//                if (!pkg.isEmpty() && !app.isEmpty()) {
//                    addRuleToMap(organizer.getRules(), pkg, app);
//                    rebuildTree();
//                    log("已添加规则: " + pkg + " -> " + app);
//                }
//            }
        });

        removeRuleButton.addActionListener(e -> {
            var node = (DefaultMutableTreeNode) ruleTree.getLastSelectedPathComponent();
            if (node == null || node.isRoot()) return;

            String label = node.getUserObject().toString();
            String pkg = label.split(" -> ")[0];

            String[] options = {"删除当前包名", "删除当前及下属包名"};
            int res = JOptionPane.showOptionDialog(
                    this,
                    "请选择删除方式：",
                    "删除规则",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.WARNING_MESSAGE,
                    null,
                    options,
                    options[0]
            );

            if (res == 0) { // 删除当前包名
                organizer.addRuleToMap(pkg, null);
                log("已删除当前包名规则: " + pkg);
            } else if (res == 1) { // 删除当前及下属包名
                organizer.removeSubRules(pkg);
                log("已删除包及所有下属规则: " + pkg);
            } else {
                return; // 用户取消
            }

            rebuildTree();
        });


        editRuleButton.addActionListener(e -> {
            TreePath selectedPath = ruleTree.getSelectionPath();
            if (selectedPath == null) {
                JOptionPane.showMessageDialog(this, "请先选择一个规则节点！", "提示", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) selectedPath.getLastPathComponent();
            String label = selectedNode.getUserObject().toString();

            // 提取包名与应用名（如果没有 “->”，则应用名留空）
            String pkg = label.contains("->") ? label.split("->", 2)[0].trim() : label.trim();
            String app = label.contains("->") ? label.split("->", 2)[1].trim() : "";
            showRuleDialog(pkg, app);


//            JTextField pkgField = new JTextField(pkg);
//            JTextField appField = new JTextField(app);
//            Object[] fields = {"包名:", pkgField, "应用名:", appField};
//
//            int res = JOptionPane.showConfirmDialog(this, fields, "编辑规则", JOptionPane.OK_CANCEL_OPTION);
//            if (res == JOptionPane.OK_OPTION) {
//                String newPkg = pkgField.getText().trim();
//                String newApp = appField.getText().trim();
//                if (!newPkg.isEmpty() && !newApp.isEmpty()) {
//                    addRuleToMap(organizer.getRules(), newPkg, newApp); // ✅ 直接覆盖
//                    rebuildTree();
//                    log("已编辑规则: " + newPkg + " -> " + newApp);
//                }
//            }
        });


        saveRuleButton.addActionListener(e -> {
            try {
                String path = ruleField.getText().trim();

                // === 规范化路径 ===
                File file = new File(path);
                // 判断是否是合法路径（能被 File 表示即可）
                if (!file.exists() && file.getParentFile() != null && !file.getParentFile().exists()) {
                    // 父目录不存在，自动创建
                    file.getParentFile().mkdirs();
                }
                // 如果没有 .json 后缀，则补上
                if (!path.toLowerCase().endsWith(".json")) {
                    path += ".json";
                }
                ruleField.setText(path);
                FileUtils.saveJson(organizer.getRules(), path);
                log("规则已保存到: " + path);

            } catch (Exception ex) {
                log("保存失败: " + ex.getMessage());
                ex.printStackTrace();
            }
        });

        exportButton.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    File file = chooser.getSelectedFile();
                    String path = file.getAbsolutePath();
                    // === 规范化路径 ===
                    // 判断是否是合法路径（能被 File 表示即可）
                    if (!file.exists() && file.getParentFile() != null && !file.getParentFile().exists()) {
                        // 父目录不存在，自动创建
                        file.getParentFile().mkdirs();
                    }
                    // 如果没有 .json 后缀，则补上
                    if (!path.toLowerCase().endsWith(".json")) {
                        path += ".json";
                    }
                    ruleField.setText(path);
                    FileUtils.saveJson(organizer.getRules(), path);
                    log("已导出规则到: " + path);
                } catch (Exception ex) {
                    log("保存失败: " + ex.getMessage());
                    ex.printStackTrace();
                }
            }
        });

        ruleTree.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() != 2) return; // 只处理双击

                TreePath path = ruleTree.getPathForLocation(e.getX(), e.getY());
                if (path == null) return;

                DefaultMutableTreeNode node = (DefaultMutableTreeNode) path.getLastPathComponent();
                if (node == null) return;

                // 只允许叶子节点编辑
                if (!node.isLeaf()) return;

                String label = node.getUserObject().toString();

                // 从 label 中提取包名与应用名（如果没有 "->"，app 置为 ""）
                String pkg;
                String app;
                if (label.contains("->")) {
                    String[] parts = label.split("->", 2);
                    pkg = parts[0].trim();
                    app = parts[1].trim();
                } else {
                    pkg = label.trim();
                    app = "";
                }

                JTextField pkgField = new JTextField(pkg);
                JTextField appField = new JTextField(app);
                Object[] fields = {"包名:", pkgField, "应用名:", appField};

                int res = JOptionPane.showConfirmDialog(ruleTree, fields, "编辑规则", JOptionPane.OK_CANCEL_OPTION);
                if (res != JOptionPane.OK_OPTION) return;

                String newPkg = pkgField.getText().trim();
                String newApp = appField.getText().trim();

                if (newPkg.isEmpty()) {
                    JOptionPane.showMessageDialog(ruleTree, "包名不能为空。", "错误", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                // 空字符串表示删除当前包名的 "/" 值，统一传 null
                String effectiveApp = newApp.isEmpty() ? null : newApp;

                organizer.addRuleToMap(newPkg, effectiveApp);
                rebuildTree();
                log("已编辑规则: " + newPkg + " -> " + (effectiveApp == null ? "（空）" : effectiveApp));
            }
        });



    }

    private void startQuerying() {
        querying = true;
        processedCount = 0;
        totalCount = countTotalNodes(organizer.getRules()); // 统计节点总数
        queryNameButton.setText("停止查询");
        log("开始补全应用名称，总节点数: " + totalCount);

        // 启动定时刷新树
        refreshTimer = new javax.swing.Timer(1000, evt -> rebuildTree());
        refreshTimer.start();

        Thread queryThread = new Thread(() -> {
            try {
                organizer.fillRules(() -> querying, this::onNodeProcessed);
                SwingUtilities.invokeLater(() -> log("补全完成!"));
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> log("查询出错: " + ex.getMessage()));
                ex.printStackTrace();
            } finally {
                SwingUtilities.invokeLater(() -> {
                    querying = false;
                    queryNameButton.setText("查询名称");
                    if (refreshTimer != null) refreshTimer.stop();
                    rebuildTree(); // 最后刷新一次
                });
            }
        });
        queryThread.start();
    }

    private void stopQuerying() {
        querying = false;
        log("已请求停止查询...");
    }

    private void onNodeProcessed() {
        processedCount++;
        if (processedCount % 5 == 0 || processedCount == totalCount) {
            int percent = (int) ((processedCount * 100.0) / totalCount);
            SwingUtilities.invokeLater(() -> log("进度: " + processedCount + "/" + totalCount + " (" + percent + "%)"));
        }
    }

    @SuppressWarnings("unchecked")
    private int countTotalNodes(Map<String, Object> node) {
        if (node == null) return 0;
        int count = 0;
        for (Map.Entry<String, Object> e : node.entrySet()) {
            if ("/".equals(e.getKey())) continue;
            if (e.getValue() instanceof Map<?, ?> sub) {
                count += 1 + countTotalNodes((Map<String, Object>) sub);
            }
        }
        return count;
    }


    private void setRuleFieldDefault() {
        ResourcesContainer resourcesContainer = new ResourcesContainer();
        File ruleFile = resourcesContainer.getResourceFile("package-name.json");

        if (!ruleFile.exists()) {
            try (InputStream is = getClass().getClassLoader().getResourceAsStream("package-name.json")) {
                if (is != null) {
                    // 读取 InputStream 内容
                    String content = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                    // 保存到 resources 区
                    resourcesContainer.saveResource("package-name.json", content);
                } else {
                    System.err.println("未找到 package-name.json 资源文件");
                }
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
        currentRulePath = ruleFile.getAbsolutePath();
    }

    private void showRuleDialog(String pkg, String app) {
        JTextField pkgField = new JTextField(pkg);
        JTextField appField = new JTextField(app);
        Object[] fields = {"包名:", pkgField, "应用名:", appField};

        int res = JOptionPane.showConfirmDialog(this, fields, "编辑规则", JOptionPane.OK_CANCEL_OPTION);
        if (res == JOptionPane.OK_OPTION) {
            String newPkg = pkgField.getText().trim();
            String newApp = appField.getText().trim();

            if (!newPkg.isEmpty()) {
                organizer.addRuleToMap(newPkg, newApp.isEmpty() ? null : newApp);
                rebuildTree();
                log("已更新规则: " + newPkg + " -> " + (newApp.isEmpty() ? "（空）" : newApp));
            }
        }
    }


    // ====== 开始整理 ======
    private void startOrganizing() {
        String dirPath = dirField.getText().trim();
        if (dirPath.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入截图目录！");
            return;
        }

        File dir = new File(dirPath);
        if (!dir.exists() || !dir.isDirectory()) {
            JOptionPane.showMessageDialog(this, "无效的目录路径！");
            return;
        }

        running = true;
        startButton.setText("停止");
        log("开始整理目录: " + dirPath);

        Thread workerThread = new Thread(() -> {
            try {
                organizer.organize(dir, () -> running);
                log("整理完成!");
            } catch (Exception e) {
                log("整理出错: " + e.getMessage());
                e.printStackTrace();
            } finally {
                SwingUtilities.invokeLater(() -> {
                    running = false;
                    startButton.setText("整理");
                });
            }
        });
        workerThread.start();
    }

    private void stopOrganizing() {
        // ====== 停止整理 ======
        running = false;
        log("已请求停止整理...");
    }

    private void loadRulesFromJson(String jsonPath) {
        try {
            organizer.loadRules(jsonPath);
            rebuildTree();
            log("已加载规则，共 " + organizer.getRules().size() + " 条");
        } catch (Exception e) {
            log("加载规则失败: " + e.getMessage());
        }
    }

    private void rebuildTree() {
        rootNode.removeAllChildren();

        Map<String, Object> rootMap = organizer.getRules(); // 树形 Map
        normalizeLeafNodes(rootMap); // 先规范叶子节点
        buildNode(rootNode, "", rootMap);

        treeModel.reload();

        // 自动展开树的所有节点
        for (int i = 0; i < ruleTree.getRowCount(); i++) {
            ruleTree.expandRow(i);
        }
    }

    /**
     * 递归规范叶子节点，把 "key": "value" -> "key": {"/": "value"}
     */
    private void normalizeLeafNodes(Map<String, Object> nodeMap) {
        for (var entry : nodeMap.entrySet()) {
            String key = entry.getKey();
            Object val = entry.getValue();

            if (val instanceof String strVal) {
                // 只有 key 不是 "/" 才包装
                if (!key.equals("/")) {
                    Map<String, Object> mapVal = new HashMap<>();
                    mapVal.put("/", strVal);
                    entry.setValue(mapVal);
                }
            } else if (val instanceof Map<?, ?> mapVal) {
                // 递归处理 Map
                normalizeLeafNodes((Map<String, Object>) mapVal);
            }
        }
    }


    /**
     * 递归构建树节点
     */
    private void buildNode(DefaultMutableTreeNode parentNode, String prefix, Map<String, Object> nodeMap) {
        for (var entry : nodeMap.entrySet()) {
            String key = entry.getKey();
            Object val = entry.getValue();
            if (key.equals("/")) continue; // "/" 键是中间节点的应用名，单独处理

            String fullPath = prefix.isEmpty() ? key : prefix + "." + key;
            String label = fullPath;

            if (val instanceof Map<?, ?> mapVal && mapVal.containsKey("/")) {
                if (mapVal.get("/") != null) label += " -> " + mapVal.get("/");
            }

            DefaultMutableTreeNode node = new DefaultMutableTreeNode(label);
            parentNode.add(node);

            if (val instanceof Map<?, ?> mapVal2) {
                buildNode(node, fullPath, (Map<String, Object>) mapVal2);
            }
        }
    }


    /** ✅ 改为调用 MainFrame.log() */
    private void log(String msg) {
        MainFrame.log("[截图整理] " + msg);
    }
}
