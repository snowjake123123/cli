package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.response.ResultCode;
import org.reflections.Reflections;
import org.reflections.scanners.SubTypesScanner;
import org.reflections.util.ClasspathHelper;
import org.reflections.util.ConfigurationBuilder;
import org.reflections.util.FilterBuilder;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * 错误码及国际化资源一致性检查。
 *
 * @author sunxk
 * @since 2026-10-28
 */
public class ErrorCodeChecker {

    /**
     * 返回检查和 MessageSource 共同使用的资源族。
     */
    public static List<String> messageBasenames() throws IOException {
        Set<String> names = new TreeSet<>();
        for (Resource resource : new PathMatchingResourcePatternResolver()
                .getResources("classpath*:i18n/error-code/*.properties")) {
            String filename = resource.getFilename();
            if (filename == null) {
                throw new IOException("无法识别错误码资源: " + resource);
            }
            String name = filename.substring(0, filename.length() - ".properties".length());
            if (name.endsWith("_en")) {
                name = name.substring(0, name.length() - 3);
            }
            names.add("i18n/error-code/" + name);
        }
        if (names.isEmpty()) {
            // 邮件等服务沿用扁平资源，不要求迁移到主服务的错误码目录。
            if (new ClassPathResource("i18n/messages.properties").exists()) {
                return List.of("i18n/messages");
            }
            throw new IOException("未找到错误码国际化资源");
        }
        List<String> basenames = new ArrayList<>();
        basenames.add("i18n/messages");
        basenames.add("i18n/validation");
        basenames.addAll(names);
        return basenames;
    }

    /**
     * 在应用启动或合并前检查错误码和语言资源。
     */
    public static void checkErrorCodeCoverage() throws Exception {
        Map<String, String> chineseLocations = new HashMap<>();
        Map<String, String> englishLocations = new HashMap<>();
        for (String basename : messageBasenames()) {
            Map<String, Integer> chinese = readKeys(basename + ".properties", chineseLocations);
            Map<String, Integer> english = readKeys(basename + "_en.properties", englishLocations);
            if (!chinese.keySet().equals(english.keySet())) {
                Set<String> missingEnglish = new TreeSet<>(chinese.keySet());
                missingEnglish.removeAll(english.keySet());
                Set<String> missingChinese = new TreeSet<>(english.keySet());
                missingChinese.removeAll(chinese.keySet());
                throw new IllegalStateException(basename + " 中英文 key 不一致，缺英文: "
                        + missingEnglish + "，缺中文: " + missingChinese);
            }
            List<String> zhNumbers = chinese.keySet().stream().filter(ErrorCodeChecker::isNumber).toList();
            List<String> enNumbers = english.keySet().stream().filter(ErrorCodeChecker::isNumber).toList();
            if (!zhNumbers.equals(enNumbers)) {
                throw new IllegalStateException(basename + " 中英文数字错误码顺序不一致");
            }
        }

        Map<Integer, String> definitions = new HashMap<>();
        Map<Integer, String> resourceNames = new HashMap<>();
        for (ResultCode result : ResultCode.values()) {
            addDefinition(definitions, resourceNames, result.getCode(), "ResultCode." + result.name(), "result");
        }
        Reflections reflections = new Reflections(new ConfigurationBuilder()
                .setUrls(ClasspathHelper.forPackage("com.huake.erp"))
                .filterInputsBy(new FilterBuilder().includePackage("com.huake.erp"))
                .setScanners(new SubTypesScanner(false)));
        for (Class<? extends BaseErrorCode> type : reflections.getSubTypesOf(BaseErrorCode.class)) {
            String name = type.getSimpleName().replaceFirst("ErrorCode$", "").toLowerCase(Locale.ROOT);
            for (Field field : type.getDeclaredFields()) {
                if (field.getType() == ErrorCodeModel.class) {
                    ErrorCodeModel model = (ErrorCodeModel) field.get(null);
                    addDefinition(definitions, resourceNames, model.getCode(),
                            type.getSimpleName() + "." + field.getName(), name);
                }
            }
        }
        for (Map.Entry<Integer, String> entry : definitions.entrySet()) {
            String expected = "i18n/error-code/" + resourceNames.get(entry.getKey()) + ".properties";
            String location = chineseLocations.get(String.valueOf(entry.getKey()));
            if (location == null || !location.startsWith(expected + ":")) {
                throw new IllegalStateException(entry.getValue() + " (" + entry.getKey()
                        + ") 应位于 " + expected + "，实际: " + location);
            }
        }
    }

    /**
     * 供合并前在应用运行时 classpath 上执行。
     */
    public static void main(String[] args) throws Exception {
        checkErrorCodeCoverage();
        System.out.println("国际化错误码和资源检查通过");
    }

    /**
     * 检查定义的唯一性及所属资源。
     */
    private static void addDefinition(Map<Integer, String> definitions, Map<Integer, String> resourceNames,
                                      int code, String definition, String resourceName) {
        String previous = definitions.putIfAbsent(code, definition);
        if (previous != null) {
            throw new IllegalStateException("错误码重复 " + code + ": " + previous + " / " + definition);
        }
        resourceNames.put(code, resourceName);
    }

    /**
     * 检查文件内和资源族之间的重复 key，以及数字排序。
     */
    private static Map<String, Integer> readKeys(String path, Map<String, String> locations) throws IOException {
        Map<String, Integer> keys = new LinkedHashMap<>();
        long previousNumber = -1;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource(path).getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                line = line.replace("\uFEFF", "").trim();
                if (line.isEmpty() || line.startsWith("#") || line.startsWith("!")) {
                    continue;
                }
                int separator = line.indexOf('=');
                if (separator <= 0 || line.endsWith("\\")) {
                    throw new IOException(path + ":" + lineNumber + " 不支持的 properties 格式");
                }
                String key = line.substring(0, separator).trim();
                String location = path + ":" + lineNumber;
                String previous = locations.putIfAbsent(key, location);
                if (previous != null) {
                    throw new IllegalStateException("国际化 key 重复 " + key + ": " + previous + " / " + location);
                }
                keys.put(key, lineNumber);
                if (isNumber(key)) {
                    long number = Long.parseLong(key);
                    if (number <= previousNumber) {
                        throw new IllegalStateException(location + " 数字错误码未按升序排列: " + key);
                    }
                    previousNumber = number;
                }
            }
        }
        return Collections.unmodifiableMap(keys);
    }

    /**
     * 判断是否为数字错误码。
     */
    private static boolean isNumber(String key) {
        return !key.isEmpty() && key.chars().allMatch(c -> c >= '0' && c <= '9');
    }
}
