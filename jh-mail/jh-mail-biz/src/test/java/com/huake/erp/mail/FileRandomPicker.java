package com.huake.erp.mail;


import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * 随机获取文件
 *
 * @author xiaokang
 * @since 2025-08-23
 */
public class FileRandomPicker {
    private static final Random RANDOM = new Random();

    /**
     * 从文件夹中随机取一个文件
     */
    public static File pickOne(String folderPath) {
        File dir = new File(folderPath);
        if (!dir.exists() || !dir.isDirectory()) {
            return null;
        }
        File[] files = dir.listFiles(File::isFile);
        if (files == null || files.length == 0) {
            return null;
        }
        return files[RANDOM.nextInt(files.length)];
    }

    /**
     * 从文件夹中随机取多个文件
     */
    public static List<File> pickMultiple(String folderPath, int count) {
        File dir = new File(folderPath);
        if (!dir.exists() || !dir.isDirectory()) {
            return Collections.emptyList();
        }
        List<File> files = Arrays.asList(Optional.ofNullable(dir.listFiles(File::isFile)).orElse(new File[0]));
        Collections.shuffle(files);
        return files.stream().limit(count).toList();
    }
}

