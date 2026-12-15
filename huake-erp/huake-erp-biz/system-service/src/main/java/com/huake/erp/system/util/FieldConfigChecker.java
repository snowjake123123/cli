package com.huake.erp.system.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ClassUtil;
import cn.hutool.core.util.ReflectUtil;
import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


/**
 * 错误码与field.properties匹配检查工具
 */
@Slf4j
public class FieldConfigChecker {

    /**
     * 检查EditBase子类中定义的字段是否都在field.properties中有对应配置
     *
     * @throws Exception 处理过程中的异常
     */
    public static void checkFieldCoverage() throws Exception {
        // 1. 读取field.properties和field_en.properties中的所有字段
        Set<String> fieldKeys = loadMessageKeys("i18n/field.properties");
        Set<String> fieldEnKeys = loadMessageKeys("i18n/field_en.properties");
        log.info("从field.properties中加载到 {} 个字段配置", fieldKeys.size());
        // 2. 读取field_en.properties和field.properties有差异的字段
        Collection<String> missingKeys1 = CollUtil.disjunction(fieldKeys, fieldEnKeys);
        // 3. 将有差异的字段输出打印
        if (!missingKeys1.isEmpty()) {
            log.error("从field.properties中加载到 {} 个字段配置", missingKeys1.size());
            missingKeys1.forEach(code -> log.error(" - {}", code));
            throw new Exception("存在" + missingKeys1.size() + " 个定义有差异的字段：" + missingKeys1);
        }
        // 4. 扫描所有EditBase子类中定义的字段
        Map<String, String> codeValues = scanFieldSubclasses();
        log.info("从{}中加载到 {} 个字段配置", EditBase.class.getSimpleName(), codeValues.size());

        // 5. 查找未在配置文件中定义的字段
        List<String> missingKey2 = codeValues.keySet().stream()
                .filter(code -> !fieldKeys.contains(code)).sorted().toList();

        // 6. 输出结果
        if (missingKey2.isEmpty()) {
            log.info("所有字段均在{}中加载到 {} 个字段配置", EditBase.class.getSimpleName(), codeValues.size());
        } else {
            log.info("从{}中加载到 {} 个字段配置", EditBase.class.getSimpleName(), missingKey2.size());
            missingKey2.forEach(code -> log.error("  - {}={}", code, codeValues.get(code)));
            throw new Exception("存在" + missingKey2.size() + " 个未在field.properties中定义的字段：" + missingKey2);
        }
    }

    /**
     * 加载field.properties中的所有键（字段）
     */
    private static Set<String> loadMessageKeys(String path) throws IOException {
        Set<String> keys = new HashSet<>();
        try (InputStream is = new ClassPathResource(path).getInputStream();
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(is, StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                // 跳过注释和空行
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                // 提取键（等号前面的部分）
                int eqIndex = line.indexOf('=');
                if (eqIndex > 0) {
                    String key = line.substring(0, eqIndex).trim();
                    keys.add(key);
                }
            }
        }
        return keys;
    }

    private static Set<Class<?>> findImplementationsOf() {
        // 目标扫描包数组
        String[] packageNames = {
                "com.huake.erp.model.system.entity",
                "com.huake.erp.model.system.vo",
                "com.huake.erp.bo.vo",
                "com.huake.erp.bp.vo",
                "com.huake.erp.crm.vo",
                "com.huake.erp.user.vo"
        };

        // 存储最终扫描到的类
        Set<Class<?>> allClasses = new HashSet<>();

        // 遍历每个包，使用Hutool的ClassUtil扫描
        for (String pkg : packageNames) {
            // 跳过空包名（避免异常）
            try {
                // 核心：扫描指定包下的所有类（默认包含子包，可通过参数控制）
                // ClassUtil.scanPackage(pkg) → 返回包下所有类的Class对象集合
                Set<Class<?>> pkgClasses = ClassUtil.scanPackage(pkg);

                // 可选：过滤掉接口、抽象类、枚举（按需调整）
                Set<Class<?>> validClasses = new HashSet<>();
                for (Class<?> clazz : pkgClasses) {
                    // 正确判断抽象类：通过Modifier获取类的修饰符
                    boolean isAbstract = Modifier.isAbstract(clazz.getModifiers());
                    // 保留普通类（排除接口、抽象类、枚举、匿名类）
                    if (!clazz.isInterface()
                            && !isAbstract
                            && !clazz.isEnum()
                            && !clazz.isAnonymousClass()) {
                        validClasses.add(clazz);
                    }
                }

                allClasses.addAll(validClasses);
                log.info("扫描包{}, 找到有效类数量 {}", pkg, validClasses.size());
            } catch (Exception e) {
                log.error("扫描包{}失败: {}", pkg, e.getMessage());
            }
        }

        log.info("最终扫描到的总类数：{}", allClasses.size());
        return allClasses;
    }

    /**
     * 扫描指定包下所有EditBase子类中定义的字段值
     */
    private static Map<String, String> scanFieldSubclasses() {
        Map<String, String> fieldMap = new HashMap<>();
        // 获取包下所有类
        Set<Class<?>> allClasses = findImplementationsOf();
        for (Class<?> clazz : allClasses) {
            if (!clazz.isAnnotationPresent(EditModel.class)) {
                continue; // 无@EditMode注解的类直接跳过
            }

            // 获取类中所有的 ErrorCodeModel 字段
            Field[] fields = ReflectUtil.getFields(clazz, field -> field.isAnnotationPresent(FieldName.class));

            for (Field field : fields) {
                FieldName annotation = field.getAnnotation(FieldName.class);
                field.setAccessible(true);
                fieldMap.put(clazz.getSimpleName() + "." + field.getName(), annotation.value());
            }
        }
        return fieldMap;
    }

}
