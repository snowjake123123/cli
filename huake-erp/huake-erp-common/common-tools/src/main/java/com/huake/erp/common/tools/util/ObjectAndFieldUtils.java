package com.huake.erp.common.tools.util;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ReflectUtil;
import com.huake.erp.model.base.annotation.FieldName;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 字段相关工具类
 *
 * @author kimi
 * @since 2023-02-15
 **/
public final class ObjectAndFieldUtils {
    private ObjectAndFieldUtils() {
    }

    /**
     * 将对象转成map
     *
     * @param newObjMap 转换好的map存入容器
     * @param obj       需要转换的对象
     * @return 转换好的map
     */
    public static Map<String, Object> getObjectMap(Map<String, Object> newObjMap, Object obj) {
        HashMap<String, Object> map = (HashMap<String, Object>) BeanUtil.beanToMap(obj);
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            Object value = entry.getValue();
            if (Objects.nonNull(value) && BeanUtil.isBean(value.getClass())) {
                getObjectMap(newObjMap, value);
            } else {
                newObjMap.put(entry.getKey(), value);
            }
        }
        return newObjMap;
    }

    /**
     * 获取类中被注解cla标记的所有字段
     *
     * @param cla    注解类
     * @param fields 字段容器
     * @return 存好的字段集合
     */
    public static List<Field> getEditAllField(Class<?> cla, List<Field> fields) {
        //过滤掉没有注解的
        //判断是否有FieldName注解
        List<Field> fieldList = List.of(ReflectUtil.getFields(cla, field ->
                field.isAnnotationPresent(FieldName.class)));
        if (CollUtil.isEmpty(fieldList)) {
            return CollUtil.newArrayList();
        }
        //非封装对象直接放进待返回，封装对象进递归
        List<Field> fieldList1 = fieldList.stream().filter(field ->
                !Objects.equals(field.getAnnotation(FieldName.class).type(), "封装对象")
        ).toList();
        fields.addAll(fieldList1);
        //封装对象进递归
        List<Field> fieldList2 = fieldList
                .stream()
                .filter(field -> Objects
                        .equals(field
                                .getAnnotation(FieldName.class).type(), "封装对象"))
                .toList();
        if (CollUtil.isNotEmpty(fieldList2)) {
            fieldList2.forEach(field -> getEditAllField(field.getType(), fields));
        }
        return fields;
    }

    /**
     * 获取主键值
     *
     * @param objCla 类
     * @param obj    对象
     * @return 主键值
     */
    public static Object getAnnotationFirstField(Class<?> objCla, Object obj,
                                                 Class<? extends Annotation> annotationClass) {
        //判断是否有TableId注解,有即为主键
        Field[] fields = ReflectUtil.getFields(objCla, field -> field.isAnnotationPresent(annotationClass));
        //通过hutool工具包BeanUtil工具将实体类转换为Map
        Map<String, Object> newMap = BeanUtil.beanToMap(obj);
        if (fields.length > 0) {
            return newMap.get(fields[0].getName());
        }
        return null;
    }
}
