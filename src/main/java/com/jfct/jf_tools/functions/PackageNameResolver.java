package com.jfct.jf_tools.functions;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.Map;

@SuppressWarnings("unchecked")
public class PackageNameResolver {

    private Map<String, Object> root = new HashMap<>(); // JSON 树或内存规则
    private Map<String, String> rules = new HashMap<>(); // 叶子节点映射: 包名 -> 应用名

    private final ObjectMapper mapper = new ObjectMapper();

//    // ====== 直接从内存 Map 加载 ======
//    public void load(Map<String, String> rulesMap) {
//        root = buildTreeFromFlatMap(rulesMap);
//        rules = new HashMap<>(rulesMap);
//    }
//
//    // ====== 构造树结构（方便 JTree 或其他使用）=====
//    private Map<String, Object> buildTreeFromFlatMap(Map<String, String> flatMap) {
//        Map<String, Object> tree = new HashMap<>();
//        for (var entry : flatMap.entrySet()) {
//            String pkg = entry.getKey();
//            String[] parts = pkg.split("\\.");
//            Map<String, Object> node = tree;
//            for (String part : parts) {
//                node = (Map<String, Object>) node.computeIfAbsent(part, k -> new HashMap<>());
//            }
//        }
//        return tree;
//    }

//    // ====== 提取叶子规则: 包名 -> 应用名 ======
//    private void extractRulesFromRoot() {
//        rules = new HashMap<>();
//        traverse("", root);
//    }

//    private void traverse(String prefix, Map<String, Object> node) {
//        for (var entry : node.entrySet()) {
//            String key = entry.getKey();
//            Object val = entry.getValue();
//            String path = prefix.isEmpty() ? key : prefix + "." + key;
//            if (val instanceof Map<?, ?>) {
//                traverse(path, (Map<String, Object>) val);
//            } else if (val instanceof String) {
//                rules.put(path, (String) val);
//            }
//        }
//    }
//
//    public String resolveByMap(String pkg) {
//        String[] keys = pkg.split("\\.");
//        Map<String, Object> node = root;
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
}
