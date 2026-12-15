package com.huake.erp.log.helper;

import cn.hutool.core.util.ReflectUtil;
import com.huake.erp.log.model.FieldChangeInfo;
import com.huake.erp.model.base.annotation.FieldConfig;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 字段变更日志辅助类
 * 负责比较字段变更、值翻译等核心逻辑
 *
 * @author xiaokang
 * @since 2026-01-13
 */
@Slf4j
@Component
public class FieldChangeLogHelper {

    private final ExpressionParser parser = new SpelExpressionParser();

    /**
     * 比较两个对象的字段变更（从实体类注解读取配置）
     * 不进行翻译，保存原始值，翻译工作推迟到查询时进行
     *
     * @param oldEntity 旧实体对象
     * @param newEntity 新实体对象
     * @return 变更信息列表
     */
    public List<FieldChangeInfo> compareFieldsByAnnotation(Object oldEntity, Object newEntity) {
        List<FieldChangeInfo> changes = new ArrayList<>();

        if (newEntity == null) {
            return changes;
        }

        // 从实体类读取字段配置
        List<EntityFieldConfigReader.EntityFieldConfig> fieldConfigs =
                EntityFieldConfigReader.readFieldConfigs(newEntity.getClass());

        for (EntityFieldConfigReader.EntityFieldConfig config : fieldConfigs) {
            try {
                // 获取旧值和新值
                Object oldValue = getFieldValueFromEntity(oldEntity, config.getField());
                Object newValue = getFieldValueFromEntity(newEntity, config.getField());

                // 比较值是否变更
                if (isValueChanged(oldValue, newValue)) {
                    FieldChangeInfo changeInfo = createChangeInfoWithoutTranslation(
                            config.getFieldName(),
                            config.getAnnotation(),
                            oldValue,
                            newValue
                    );
                    changeInfo.setChanged(true);
                    changes.add(changeInfo);
                }
            } catch (Exception e) {
                log.warn("比较字段变更失败: fieldName={}", config.getFieldName(), e);
            }
        }

        return changes;
    }

    /**
     * 从实体对象中获取字段值
     */
    private Object getFieldValueFromEntity(Object entity, Field field) {
        if (entity == null || field == null) {
            return null;
        }

        try {
            field.setAccessible(true);
            return field.get(entity);
        } catch (Exception e) {
            log.warn("获取字段值失败: fieldName={}", field.getName(), e);
            return null;
        }
    }

    /**
     * 从方法参数中提取实体对象（支持单条和批量操作）
     *
     * @param args         方法参数数组
     * @param idParamName  ID参数名称
     * @param idExpression ID的SpEL表达式
     * @return 实体ID集合（单条操作时返回单元素列表）
     */
    public List<Long> extractEntityIds(Object[] args, String idParamName, String idExpression) {
        if (args == null || args.length == 0) {
            return null;
        }

        try {
            // 优先使用SpEL表达式
            if (StringUtils.isNotBlank(idExpression)) {
                return evaluateExpressionForIds(idExpression, args);
            }

            // 遍历参数查找ID
            for (Object arg : args) {
                if (arg == null) {
                    continue;
                }

                // 如果参数是Long类型且参数名是id相关，直接返回单元素列表
                if (arg instanceof Long && "id".equalsIgnoreCase(idParamName)) {
                    return java.util.Collections.singletonList((Long) arg);
                }

                // 如果参数是集合类型，尝试检查集合元素是否为Long
                if (arg instanceof java.util.Collection) {
                    java.util.Collection<?> collection = (java.util.Collection<?>) arg;
                    if (!collection.isEmpty()) {
                        Object first = collection.iterator().next();
                        if (first instanceof Long) {
                            List<Long> ids = new ArrayList<>();
                            for (Object item : collection) {
                                if (item instanceof Long) {
                                    ids.add((Long) item);
                                }
                            }
                            return ids;
                        }
                    }
                }

                // 尝试从对象中获取ID字段
                try {
                    Field field = ReflectUtil.getField(arg.getClass(), idParamName);
                    if (field != null) {
                        Object value = ReflectUtil.getFieldValue(arg, field);
                        if (value instanceof Long) {
                            return java.util.Collections.singletonList((Long) value);
                        } else if (value instanceof java.util.Collection) {
                            // 处理集合类型
                            List<Long> ids = new ArrayList<>();
                            for (Object item : (java.util.Collection<?>) value) {
                                if (item instanceof Long) {
                                    ids.add((Long) item);
                                }
                            }
                            return ids.isEmpty() ? null : ids;
                        }
                    }
                } catch (Exception ignored) {
                }
            }
        } catch (Exception e) {
            log.warn("提取实体ID失败", e);
        }

        return null;
    }

    /**
     * 使用SpEL表达式提取ID列表（支持批量操作）
     *
     * @param expression SpEL表达式
     * @param args       方法参数数组
     * @return 提取的ID列表
     */
    private List<Long> evaluateExpressionForIds(String expression, Object[] args) {
        try {
            StandardEvaluationContext context = new StandardEvaluationContext();

            // 将方法参数放入上下文
            if (args != null && args.length > 0) {
                // 第一个参数设为根对象
                context.setRootObject(args[0]);

                // 为每个参数设置变量名
                // 支持 #arg0, #arg1 等格式
                for (int i = 0; i < args.length; i++) {
                    context.setVariable("arg" + i, args[i]);
                }

                // 尝试从第一个参数对象中提取常用的参数名
                // 例如：如果表达式是 #partialVo.id，则设置 #partialVo 为 args[0]
                // 这样可以支持更自然的 SpEL 表达式
                if (args[0] != null) {
                    // 提取表达式中的变量名（#后面的第一个单词）
                    // 例如：#partialVo.id -> partialVo
                    String varName = extractVariableName(expression);
                    if (varName != null) {
                        context.setVariable(varName, args[0]);
                    }
                }
            }

            Expression exp = parser.parseExpression(expression);
            Object value = exp.getValue(context);

            // 处理不同类型的返回值
            if (value instanceof Long) {
                return java.util.Collections.singletonList((Long) value);
            } else if (value instanceof Number) {
                return java.util.Collections.singletonList(((Number) value).longValue());
            } else if (value instanceof java.util.Collection) {
                // 处理集合类型
                List<Long> ids = new ArrayList<>();
                for (Object item : (java.util.Collection<?>) value) {
                    if (item instanceof Long) {
                        ids.add((Long) item);
                    } else if (item instanceof Number) {
                        ids.add(((Number) item).longValue());
                    }
                }
                return ids.isEmpty() ? null : ids;
            }
        } catch (Exception e) {
            log.warn("SpEL表达式解析失败: expression={}", expression, e);
        }

        return null;
    }

    /**
     * 使用SpEL表达式提取值（向后兼容）
     *
     * @param expression SpEL表达式
     * @param args       方法参数数组
     * @return 提取的值
     */
    private Long evaluateExpression(String expression, Object[] args) {
        try {
            StandardEvaluationContext context = new StandardEvaluationContext();

            // 将方法参数放入上下文
            if (args != null && args.length > 0) {
                // 第一个参数设为根对象
                context.setRootObject(args[0]);

                // 为每个参数设置变量名
                // 支持 #arg0, #arg1 等格式
                for (int i = 0; i < args.length; i++) {
                    context.setVariable("arg" + i, args[i]);
                }

                // 尝试从第一个参数对象中提取常用的参数名
                // 例如：如果表达式是 #partialVo.id，则设置 #partialVo 为 args[0]
                // 这样可以支持更自然的 SpEL 表达式
                if (args[0] != null) {
                    // 提取表达式中的变量名（#后面的第一个单词）
                    // 例如：#partialVo.id -> partialVo
                    String varName = extractVariableName(expression);
                    if (varName != null) {
                        context.setVariable(varName, args[0]);
                    }
                }
            }

            Expression exp = parser.parseExpression(expression);
            Object value = exp.getValue(context);

            if (value instanceof Long) {
                return (Long) value;
            } else if (value instanceof Number) {
                return ((Number) value).longValue();
            }
        } catch (Exception e) {
            log.warn("SpEL表达式解析失败: expression={}", expression, e);
        }

        return null;
    }

    /**
     * 从 SpEL 表达式中提取变量名
     * 例如：#partialVo.id -> partialVo
     * #dto.userId -> dto
     *
     * @param expression SpEL表达式
     * @return 变量名，如果无法提取则返回 null
     */
    private String extractVariableName(String expression) {
        if (StringUtils.isBlank(expression)) {
            return null;
        }

        // 去除空格
        expression = expression.trim();

        // 检查是否以 # 开头
        if (!expression.startsWith("#")) {
            return null;
        }

        // 提取 # 后面、. 之前的部分
        int dotIndex = expression.indexOf('.');
        if (dotIndex > 1) {
            return expression.substring(1, dotIndex);
        }

        // 如果没有点，则提取整个变量名
        return expression.substring(1);
    }

    /**
     * 判断值是否变更
     */
    private boolean isValueChanged(Object oldValue, Object newValue) {
        if (oldValue == null && newValue == null) {
            return false;
        }
        if (oldValue == null || newValue == null) {
            return true;
        }
        return !Objects.equals(oldValue, newValue);
    }

    /**
     * 创建变更信息对象（不进行翻译）
     * 保存原始值和配置信息，翻译工作推迟到查询时进行
     */
    private FieldChangeInfo createChangeInfoWithoutTranslation(String fieldName, FieldConfig config,
                                                               Object oldValue, Object newValue) {
        FieldChangeInfo info = new FieldChangeInfo();
        info.setFieldKey(fieldName);
        info.setFieldLabel(config.fieldLabel());  // 保存默认标签
        info.setFieldLabelI18n(config.fieldLabelI18n());  // 保存国际化key
        info.setFieldType(config.fieldType());
        info.setEnumType(config.enumType());
        info.setOldValue(oldValue);
        info.setNewValue(newValue);

        // 不进行翻译，oldValueDisplay 和 newValueDisplay 设为 null
        // 查询时会根据当前用户的语言环境进行翻译
        info.setOldValueDisplay(null);
        info.setNewValueDisplay(null);

        return info;
    }

}
