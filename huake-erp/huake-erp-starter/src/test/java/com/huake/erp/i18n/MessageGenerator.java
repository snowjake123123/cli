package com.huake.erp.i18n;

import com.huake.erp.model.base.msg.BaseErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.response.ResultCode;
import lombok.Getter;
import lombok.Setter;
import org.reflections.Reflections;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * 国际化 properties 文件生成器
 *
 * @author xiaokang
 * @since 2025-09-19
 */
public class MessageGenerator {
    public static void main(String[] args) throws Exception {
        throw new UnsupportedOperationException("旧生成器不能处理拆分后的资源和英文翻译，请按错误码定义维护对应资源文件");
    }


    /**
     * 生成 ErrorCode 枚举的国际化 properties 文件
     */
    public static void generateByErrorCode(String fileName, String lang) throws IOException, IllegalAccessException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileName))) {
            for (ResultCode rc : ResultCode.values()) {
                String value = rc.getMessage();
                writer.write(rc.getCode() + "=" + value);
                writer.newLine();
            }

            // 扫描指定包下所有实现 BaseErrorCode 的接口
            Reflections reflections = new Reflections("com.huake.erp");
            Set<Class<? extends BaseErrorCode>> subInterfaces = reflections.getSubTypesOf(BaseErrorCode.class);
            // 用一个临时列表存储所有 key-value 对
            List<ErrorEntry> entries = new ArrayList<>();
            for (Class<? extends BaseErrorCode> clazz : subInterfaces) {
                // 只处理接口
                if (!clazz.isInterface()) {
                    continue;
                }

                Field[] fields = clazz.getDeclaredFields();
                for (Field field : fields) {
                    // 静态常量
                    if (!java.lang.reflect.Modifier.isStatic(field.getModifiers())) continue;

                    field.setAccessible(true);
                    Object value = field.get(null);
                    if (value instanceof ErrorCodeModel model) {
                        entries.add(new ErrorEntry(model.getCode(), model.getMessage()));
                    }
                }
            }

            // 按错误码升序排序
            entries.sort(Comparator.comparingInt(e -> e.code));

            // 写入文件
            for (ErrorEntry entry : entries) {
                String message = entry.getMessage();
                writer.write(entry.getCode() + "=" + message);
                writer.newLine();
            }
        }
    }

    // 临时类
    @Getter
    @Setter
    static class ErrorEntry {
        Integer code;
        String message;

        public ErrorEntry(Integer code, String message) {
            this.code = code;
            this.message = message;
        }
    }
}

