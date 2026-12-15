package com.huake.erp.workflow.util;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReflectUtil;
import com.huake.erp.model.workflow.entity.PcsHiFormData;
import org.apache.commons.lang3.StringUtils;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.Map;
import java.util.List;
import java.util.Objects;

/**
 * @author wangkai
 * @since 2023-03-06
 */
public final class FormDataUtil {

    /**
     * 支持的数据类型
     */
    private static final Class<?>[] FIELD_TYPES = new Class[]{
            String.class,
            Integer.class,
            Long.class,
            Boolean.class,
            BigDecimal.class,
            Date.class,
            Timestamp.class
    };

    /**
     * 排除的字段
     */
    private static final String[] EXCLUTION_FIELDS = new String[]{
            "serialVersionUID",
            "id",
            "createTime",
            "updateBy",
            "updateTime"
    };

    /**
     * 字段最大长度
     */
    private static final int COLUMN_VALUE_LENGTH = 255;

    private FormDataUtil() {
    }

    /**
     * 业务表单数据转化
     *
     * @param instId      流程实例ID
     * @param executionId 流程运行实例ID
     * @param bizFormData 业务表单对象（主表单）
     * @param <T>         业务实体类Class
     * @param variables   路由变量集合
     * @return 集合
     */
    public static <T> List<PcsHiFormData> convert(Long instId, Long executionId, T bizFormData, List<String> variables) {
        if (bizFormData instanceof Map<?, ?> dataMap) {
            return convertMap(instId, executionId, dataMap, variables);
        }
        List<PcsHiFormData> formDataList = new ArrayList<>();
        Field[] fields = ReflectUtil.getFields(bizFormData.getClass());
        for (Field f : fields) {
            // variables.contains(f.getName()) : 在转化表单数据时，过滤不在路由变量中的数据，仅保存被路由变量使用的表单数据
            if (!Arrays.asList(EXCLUTION_FIELDS).contains(f.getName())
                    && variables.contains(f.getName())
                    && (f.getType().isPrimitive()
                    || Arrays.stream(FIELD_TYPES).anyMatch(cls -> cls == f.getType()))) {
                Object fieldValue = ReflectUtil.getFieldValue(bizFormData, f);
                String fVal = Objects.isNull(fieldValue) ? StringUtils.EMPTY : ObjectUtil.toString(fieldValue);
                if (fVal.length() >= COLUMN_VALUE_LENGTH) {
                    continue;
                }
                //基本类型:boolean、char、byte、short、int、long、float、double
                //支持的数据类型FIELD_TYPES
                PcsHiFormData formData = new PcsHiFormData();
                formData.setInstId(instId);
                formData.setExecutionId(executionId);
                formData.setFCol(f.getName());
                formData.setFType(f.getType().getName());
                formData.setFVal(fVal);
                formDataList.add(formData);
            }
        }
        return formDataList;
    }

    private static List<PcsHiFormData> convertMap(Long instId,
                                                  Long executionId,
                                                  Map<?, ?> bizFormData,
                                                  List<String> variables) {
        List<PcsHiFormData> formDataList = new ArrayList<>();
        for (Map.Entry<?, ?> entry : bizFormData.entrySet()) {
            if (entry.getKey() == null) {
                continue;
            }
            String key = ObjectUtil.toString(entry.getKey());
            if (Arrays.asList(EXCLUTION_FIELDS).contains(key) || !variables.contains(key)) {
                continue;
            }
            Object value = entry.getValue();
            if (Objects.isNull(value)) {
                continue;
            }
            String fVal = ObjectUtil.toString(value);
            if (fVal.length() >= COLUMN_VALUE_LENGTH) {
                continue;
            }
            PcsHiFormData formData = new PcsHiFormData();
            formData.setInstId(instId);
            formData.setExecutionId(executionId);
            formData.setFCol(key);
            formData.setFType(value.getClass().getName());
            formData.setFVal(fVal);
            formDataList.add(formData);
        }
        return formDataList;
    }
}
