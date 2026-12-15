package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;
import lombok.extern.slf4j.Slf4j;
import org.reflections.Reflections;
import org.reflections.scanners.SubTypesScanner;
import org.reflections.util.ClasspathHelper;
import org.reflections.util.ConfigurationBuilder;
import org.reflections.util.FilterBuilder;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;


/**
 * 重复错误码扫描
 *
 * @author xiaokang
 * @since 2024-07-15
 */
@Slf4j
public class DuplicateErrorCodeScanner {


    public static void main(String[] args) {
        scan();
    }

    public static Map<Integer, List<ErrorCodeModel>> scan() {
        Map<Integer, List<ErrorCodeModel>> codeToModels = new HashMap<>();
        Map<Integer, List<String>> codeToFields = new HashMap<>();

        // 假设 findImplementationsOf 是一个可以找到所有实现 BaseErrorCode 接口的类的方法
        Set<Class<? extends BaseErrorCode>> baseErrorCodeImplementations = findImplementationsOf();

        for (Class<?> clazz : baseErrorCodeImplementations) {
            // 获取类中所有的 ErrorCodeModel 字段
            Field[] fields = clazz.getDeclaredFields();

            for (Field field : fields) {
                if (field.getType() == ErrorCodeModel.class) {
                    try {
                        field.setAccessible(true);
                        // 静态字段
                        ErrorCodeModel model = (ErrorCodeModel) field.get(null);
                        Integer code = model.getCode();

                        // 将模型添加到 map 中对应 code 的列表
                        codeToModels.computeIfAbsent(code, k -> new ArrayList<>()).add(model);
                        codeToFields.computeIfAbsent(code, k -> new ArrayList<>())
                                .add(clazz.getSimpleName() + "." + field.getName());
                    } catch (IllegalAccessException e) {
                        throw new RuntimeException(e);
                    }
                }
            }
        }

        // 打印所有具有重复 code 的 ErrorCodeModel
        int i = 1;
        Map<Integer, List<ErrorCodeModel>> duplicateModels = new HashMap<>();
        for (Map.Entry<Integer, List<ErrorCodeModel>> entry : codeToModels.entrySet()) {
            if (entry.getValue().size() > 1) {
                log.error(i + " - Duplicate code found: " + entry.getKey());
                log.error(" - definitions: {}", codeToFields.get(entry.getKey()));
                for (ErrorCodeModel model : entry.getValue()) {
                    log.error(" - " + model.getMessage());
                    duplicateModels.put(entry.getKey(), entry.getValue());
                }
                i++;
            }
        }
        return duplicateModels;
    }

    // 假设这是用于寻找实现接口的类的方法
    private static Set<Class<? extends BaseErrorCode>> findImplementationsOf() {
        // 创建 Reflections 实例，用于扫描类路径
        Reflections reflections = new Reflections(new ConfigurationBuilder()
                .setUrls(ClasspathHelper.forPackage("com.huake.erp.model.base.msg"))
                .filterInputsBy(new FilterBuilder().includePackage("com.huake.erp.model.base.msg"))
                .setScanners(new SubTypesScanner(false))); // false 表示不扫描子目录

        // 通过 Reflections 查找实现了指定接口的所有类
        return reflections.getSubTypesOf(BaseErrorCode.class);
    }
}

