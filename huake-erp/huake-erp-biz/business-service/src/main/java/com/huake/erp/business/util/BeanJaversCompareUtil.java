package com.huake.erp.business.util;

import cn.hutool.core.collection.CollUtil;
import org.javers.core.diff.Diff;
import org.javers.core.diff.changetype.ValueChange;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * JaVers 对象版本差异对比
 *
 * @author xiaokang
 * @since 2026-03-25
 */
public final class BeanJaversCompareUtil {


    /**
     * 使用 JaVers 比较两个对象的差异，返回变更的字段名Map
     *
     * @param baseObj       基准对象
     * @param targetObj     目标对象
     * @param ignoredFields 忽略字段集合字段集合
     * @return {fieldName: true} 的Map
     */
    public static Map<String, Boolean> compareObject(Object baseObj, Object targetObj, Set<String> ignoredFields) {
        Map<String, Boolean> result = new LinkedHashMap<>();
        if (baseObj == null && targetObj == null) {
            return result;
        }
        if (baseObj == null || targetObj == null) {
            return result;
        }

        Diff diff = JaversUtils.compare(baseObj, targetObj);
        for (ValueChange change : diff.getChangesByType(ValueChange.class)) {
            String fieldName = change.getPropertyName();
            if (!ignoredFields.contains(fieldName)) {
                result.put(fieldName, true);
            }
        }

        return result;
    }

    /**
     * 通用列表差异对比方法
     * <p>
     * 按索引一一对比列表元素，返回差异字段Map。
     * 当 emptyFactory 不为 null 时，列表长度不同的条目使用空实例进行逐字段对比；
     * 当 emptyFactory 为 null 时，多出的条目整体标记为 _rowDiff。
     * </p>
     *
     * @param baseList      基准版本列表
     * @param targetList    目标版本列表
     * @param emptyFactory  空实例工厂（可为 null，为 null 时多出条目标记 _rowDiff）
     * @param <T>           列表元素类型
     * @param ignoredFields 忽略字段集合
     * @return 差异Map
     */
    public static <T> Map<String, Object> compareList(List<T> baseList,
                                                      List<T> targetList,
                                                      Supplier<T> emptyFactory, Set<String> ignoredFields) {
        Map<String, Object> result = new LinkedHashMap<>();
        int baseSize = CollUtil.isEmpty(baseList) ? 0 : baseList.size();
        int targetSize = CollUtil.isEmpty(targetList) ? 0 : targetList.size();
        int maxSize = Math.max(baseSize, targetSize);

        for (int i = 0; i < maxSize; i++) {
            if (i < baseSize && i < targetSize) {
                Map<String, Boolean> itemDiff = compareObject(baseList.get(i), targetList.get(i), ignoredFields);
                if (!itemDiff.isEmpty()) {
                    result.put(String.valueOf(i), itemDiff);
                }
            } else if (emptyFactory != null) {
                // 使用空实例进行逐字段对比
                T baseItem = i < baseSize ? baseList.get(i) : emptyFactory.get();
                T targetItem = i < targetSize ? targetList.get(i) : emptyFactory.get();
                Map<String, Boolean> itemDiff = compareObject(baseItem, targetItem, ignoredFields);
                if (!itemDiff.isEmpty()) {
                    result.put(String.valueOf(i), itemDiff);
                }
            } else {
                // 无法创建空实例，整体标记为差异行
                Map<String, Boolean> itemDiff = new HashMap<>();
                itemDiff.put("_rowDiff", true);
                result.put(String.valueOf(i), itemDiff);
            }
        }

        return result;
    }
}
