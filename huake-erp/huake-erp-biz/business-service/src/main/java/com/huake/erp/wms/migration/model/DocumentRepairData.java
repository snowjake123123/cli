package com.huake.erp.wms.migration.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * 已校验投影的内存数据读取与稳定比较，不访问数据库。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
public final class DocumentRepairData {
    private DocumentRepairData() {
    }

    /**
     * 将 JDBC 或远程数字规范为 Long。
     *
     * @param row 数据行
     * @param key 字段
     * @return 空值或整型值
     */
    public static Long id(Map<String, Object> row, String key) {
        Object value = row.get(key);
        return value == null ? null : Long.valueOf(value.toString());
    }

    /**
     * 规范数量，空值视为零仅用于守恒计算。
     *
     * @param row 数据行
     * @return 数量
     */
    public static BigDecimal quantity(Map<String, Object> row) {
        Object value = row.get("quantity");
        return value == null ? BigDecimal.ZERO : new BigDecimal(value.toString());
    }

    /**
     * 从完整页筛选同一对象子行；不承担分页。
     *
     * @param rows  已在数据库限定页的子行
     * @param key   父对象字段
     * @param value 父对象主键
     * @return 子行
     */
    public static List<Map<String, Object>> rows(List<Map<String, Object>> rows, String key, Long value) {
        return rows.stream().filter(row -> Objects.equals(id(row, key), value)).toList();
    }

    /**
     * 比较业务字段，decimal 仅比较数值，空文本与空值保留区别。
     *
     * @param left  原行
     * @param right 目标行
     * @param keys  待核验字段
     * @return 是否完全相同
     */
    public static boolean same(Map<String, Object> left, Map<String, Object> right, List<String> keys) {
        for (String key : keys) {
            Object a = left.get(key);
            Object b = right.get(key);
            if (a instanceof Number && b instanceof Number) {
                if (new BigDecimal(a.toString()).compareTo(new BigDecimal(b.toString())) != 0) {
                    return false;
                }
            } else if (key.endsWith("Date") && a != null && b != null) {
                if (!Objects.equals(a.toString(), b.toString())) {
                    return false;
                }
            } else if (!Objects.equals(a, b)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 构造可序列化的选定业务字段快照。
     *
     * @param source 原行
     * @param keys   业务字段
     * @return 有序快照
     */
    public static Map<String, Object> project(Map<String, Object> source, List<String> keys) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (String key : keys) {
            result.put(key, source.get(key));
        }
        return result;
    }

    /**
     * 将全部值规范为稳定文本，消除 JDBC 与 JSON 数字类型和小数位差别。
     *
     * @param rows 数据行
     * @return 有序、稳定的数据
     */
    public static List<Map<String, String>> canonical(List<Map<String, Object>> rows) {
        List<Map<String, String>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, String> values = new TreeMap<>();
            row.forEach((key, value) -> values.put(key, value instanceof Number
                    ? new BigDecimal(value.toString()).stripTrailingZeros().toPlainString()
                    : value == null ? null : value.toString()));
            result.add(values);
        }
        return result;
    }
}
