package com.huake.erp.i18n;


import org.reflections.Reflections;
import org.reflections.scanners.SubTypesScanner;
import org.reflections.util.ClasspathHelper;
import org.reflections.util.ConfigurationBuilder;
import org.reflections.util.FilterBuilder;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 校验器国际化 properties 文件生成器
 *
 * @author xiaokang
 * @since 2025-09-20
 */
public class ValidatorI18nGenerator {

    // 支持的注解映射（可扩展）
    private static final Map<Class<? extends Annotation>, String> DEFAULT_MESSAGES = new HashMap<>() {{
        // "NotNull", "NotBlank", "NotEmpty", "Size", "Email", "Pattern", "Min", "Max", "Length"
        put(jakarta.validation.constraints.NotBlank.class, "不能为空");
        put(jakarta.validation.constraints.NotNull.class, "不能为空");
        put(jakarta.validation.constraints.NotEmpty.class, "不能为空");
        put(jakarta.validation.constraints.Size.class, "长度不合法");
        put(jakarta.validation.constraints.Email.class, "邮箱格式不正确");
        put(jakarta.validation.constraints.Pattern.class, "格式不正确");
        put(jakarta.validation.constraints.Min.class, "值不能小于最小值");
        put(jakarta.validation.constraints.Max.class, "值不能大于最大值");

        put(javax.validation.constraints.NotBlank.class, "不能为空");
        put(javax.validation.constraints.NotNull.class, "不能为空");
        put(javax.validation.constraints.NotEmpty.class, "不能为空");
        put(javax.validation.constraints.Size.class, "长度不合法");
        put(javax.validation.constraints.Email.class, "邮箱格式不正确");
        put(javax.validation.constraints.Pattern.class, "格式不正确");
        put(javax.validation.constraints.Min.class, "值不能小于最小值");
        put(javax.validation.constraints.Max.class, "值不能大于最大值");

        put(org.hibernate.validator.constraints.Length.class, "长度不合法");
        put(org.hibernate.validator.constraints.Range.class, "范围不合法");
    }};

    public static void main(String[] args) throws IOException {
        // 草稿仅供人工整理，不能覆盖现有翻译。
        generateMessages("validation.draft.properties", "com.huake.erp");
    }

    /**
     * 扫描指定包路径下所有类，查找包含校验注解的字段，并生成对应的国际化 properties 文件
     *
     * @param fileName    生成的 properties 文件名称
     * @param basePackage 要扫描的包路径
     * @throws IOException 如果文件写入失败
     */
    public static void generateMessages(String fileName, String basePackage) throws IOException {
        Set<Class<?>> classes = findClass(basePackage);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileName))) {
            writer.write("#Generated validation messages");
            writer.newLine();
            writer.write("#" + new Date());
            writer.newLine();
            for (Class<?> clazz : classes) {
                for (Field field : clazz.getDeclaredFields()) {
                    for (Annotation annotation : field.getAnnotations()) {
                        Class<? extends Annotation> annotationType = annotation.annotationType();
                        if (DEFAULT_MESSAGES.containsKey(annotationType)) {
                            try {
                                Method messageMethod = annotationType.getMethod("message");
                                Object messageVal = messageMethod.invoke(annotation);

                                String message = String.valueOf(messageVal);

                                // 如果用户没写自定义 message，就用默认消息池
                                if (message.isEmpty() || message.startsWith("{javax.validation")) {
                                    message = DEFAULT_MESSAGES.getOrDefault(annotationType, "默认提示");
                                }
                                // key: 注解类型.类名.字段名
                                String key = annotationType.getSimpleName() + "." + clazz.getSimpleName() + "." + field.getName();
                                writer.write(key + "=" + message);
                                writer.newLine();
                            } catch (NoSuchMethodException e) {
                                // 不是校验注解，跳过
                            } catch (Exception e) {
                                System.out.println("处理字段 " + field.getName() + " 时出错: " + e.getMessage());
                            }
                        }
                    }
                }
            }
        }
    }


    // 假设这是用于寻找实现接口的类的方法
    private static Set<Class<?>> findClass(String basePackage) {
        // 创建 Reflections 实例，用于扫描类路径
        Reflections reflections = new Reflections(new ConfigurationBuilder()
                .setUrls(ClasspathHelper.forPackage(basePackage))
                .filterInputsBy(new FilterBuilder().includePackage(basePackage))
                .setScanners(new SubTypesScanner(false))); // false 表示不扫描子目录

        // 通过 Reflections 查找实现了指定接口的所有类
//        return reflections.getSubTypesOf(Object.class);
        // 添加包名过滤
        return reflections.getSubTypesOf(Object.class).stream()
                .filter(clazz -> clazz.getPackageName().startsWith(basePackage))
                .collect(Collectors.toSet());
    }

}
