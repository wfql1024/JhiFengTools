package com.jfct.jf_tools.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.function.Function;

public class FileUtils {

    public static void walkFiles(File dir, Function<File, Boolean> handler) {
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (!handler.apply(f)) return;
            if (f.isDirectory()) walkFiles(f, handler);
        }
    }

    public static void copyWithConflictHandling(File src, File dest) {
        try {
            File parent = dest.getParentFile();
            if (!parent.exists()) parent.mkdirs();
            String name = dest.getName();
            String base = name.contains(".") ? name.substring(0, name.lastIndexOf('.')) : name;
            String ext = name.contains(".") ? name.substring(name.lastIndexOf('.')) : "";
            int i = 1;
            while (dest.exists()) {
                dest = new File(parent, base + "(" + i + ")" + ext);
                i++;
            }
            Files.copy(src.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void mergeDirectory(File src, File dest) {
        if (!src.exists()) return;
        dest.mkdirs();
        File[] files = src.listFiles();
        if (files == null) return;
        for (File f : files) {
            File target = new File(dest, f.getName());
            if (f.isDirectory()) mergeDirectory(f, target);
            else copyWithConflictHandling(f, target);
        }
    }

    public static void moveWithConflictHandling(File src, File dest) {
        try {
            File parent = dest.getParentFile();
            if (!parent.exists()) parent.mkdirs();

            String name = dest.getName();
            String base = name.contains(".") ? name.substring(0, name.lastIndexOf('.')) : name;
            String ext = name.contains(".") ? name.substring(name.lastIndexOf('.')) : "";

            int i = 1;
            while (dest.exists()) {
                dest = new File(parent, base + "(" + i + ")" + ext);
                i++;
            }

            Files.move(src.toPath(), dest.toPath(), StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void mergeDirectoryMove(File src, File dest) {
        if (!src.exists()) return;
        dest.mkdirs();
        File[] files = src.listFiles();
        if (files == null) return;

        for (File f : files) {
            File target = new File(dest, f.getName());
            if (f.isDirectory()) mergeDirectoryMove(f, target);
            else moveWithConflictHandling(f, target);
        }

        // 移动完成后删除空目录
        src.delete();
    }


    public static void copyResource(String resource, File target) {
        try (InputStream is = FileUtils.class.getClassLoader().getResourceAsStream(resource)) {
            Files.copy(is, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static Map<String, String> loadJsonAsMap(String path) throws IOException {
        String json = Files.readString(Path.of(path));
        return new Gson().fromJson(json, new TypeToken<Map<String, String>>(){}.getType());
    }

    public static void saveJson(Map<String, Object> map, String path) throws IOException {
        String json = new GsonBuilder().setPrettyPrinting().create().toJson(map);
        Files.writeString(Path.of(path), json);
    }

}
