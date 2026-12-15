package com.huake.erp.hr.service.attendance;

import cn.hutool.core.util.ReflectUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.hr.enums.attendance.HrAttLogModuleEnum;
import com.huake.erp.hr.vo.resp.attendance.HrAttAntiCheatRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttHolidayDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttLeaveTypeDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOperationLogRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOvertimeRuleDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttShiftDetailRespVo;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.vo.DownListVo;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.math.BigDecimal;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 考勤日志展示：共用字段元数据翻译值，历史JSON只读展开，不反查当前配置。
 *
 * @author sunxk
 * @since 2026-11-04
 */
public final class HrAttLogValueFormatter {

    private HrAttLogValueFormatter() {
    }

    /**
     * 写入和读取共用枚举、数量格式；已翻译的文本不重复追加单位。
     */
    public static String scalar(Object value, Field field, Object owner, Object root) {
        if (value == null) {
            return "—";
        }
        String text = value instanceof BigDecimal decimal ? decimal.stripTrailingZeros().toPlainString() : value.toString();
        if (text.isBlank() || "—".equals(text) || "已删除".equals(text)) {
            return text.isBlank() ? "—" : text;
        }
        HrAttLogValue metadata = field.getAnnotation(HrAttLogValue.class);
        if (metadata == null) {
            return text;
        }
        if (metadata.masked()) {
            return "已脱敏";
        }
        if (metadata.collection()) {
            Object parsed = parse(text);
            Collection<?> values = parsed instanceof Collection<?> list ? list : Arrays.asList(text.split(","));
            return values.stream().map(code -> option(String.valueOf(code).trim(), metadata, owner))
                    .collect(Collectors.joining("、"));
        }
        String translated = option(text, metadata, owner);
        if (!translated.equals(text) || !text.matches("[+-]?\\d+(\\.\\d+)?")) {
            return translated;
        }
        String unit = metadata.unit();
        if (!metadata.unitField().isEmpty()) {
            Object code = fieldValue(owner, metadata.unitField());
            if (code == null) {
                code = fieldValue(root, metadata.unitField());
            }
            unit = switch (String.valueOf(code)) {
                case "1", "2", "天", "半天" -> "天";
                case "3", "小时" -> "小时";
                default -> "（原记录未保存单位）";
            };
        }
        return text + unit;
    }

    /**
     * 数字编码才做翻译；历史未知编码明确保留，不猜测其含义。
     */
    private static String option(String code, HrAttLogValue metadata, Object owner) {
        for (String option : metadata.options()) {
            int split = option.indexOf('=');
            if (split > 0 && option.substring(0, split).equals(code)) {
                Object[] args = Arrays.stream(metadata.relatedFields()).map(name -> fieldValue(owner, name)).toArray();
                return MessageFormat.format(option.substring(split + 1), args);
            }
        }
        return metadata.options().length > 0 && code.matches("[+-]?\\d+") ? "未知（" + code + "）" : code;
    }

    /**
     * 历史根快照用中文字段名保存；动态单位只用日志自身内容，不查询当前假期设置。
     */
    private static Object fieldValue(Object owner, String name) {
        if (owner == null) {
            return null;
        }
        if (owner instanceof Map<?, ?> map) {
            Object value = map.get(name);
            if (value == null && "durationUnit".equals(name)) {
                value = map.containsKey("请假时长单位") ? map.get("请假时长单位") : map.get("加班时长单位");
            }
            return value;
        }
        Field field = ReflectUtil.getField(owner.getClass(), name);
        return field == null ? null : ReflectUtil.getFieldValue(owner, field);
    }

    /**
     * 沿用三列响应，把嵌套对象按白名单字段路径展开，旧日志原文保持不变。
     */
    public static List<HrAttOperationLogRespVo.ChangeItemVo> display(Integer module,
            List<HrAttOperationLogRespVo.ChangeItemVo> items) {
        Class<?> type = snapshotType(HrAttLogModuleEnum.fromValue(module));
        if (type == null) {
            return items;
        }
        Map<String, Object> beforeRoot = new LinkedHashMap<>();
        Map<String, Object> afterRoot = new LinkedHashMap<>();
        for (HrAttOperationLogRespVo.ChangeItemVo item : items) {
            Field field = namedField(type, item.getItem());
            String name = field == null ? item.getItem() : field.getAnnotation(FieldName.class).value();
            beforeRoot.put(name, item.getBefore());
            afterRoot.put(name, item.getAfter());
        }
        List<HrAttOperationLogRespVo.ChangeItemVo> result = new ArrayList<>();
        for (HrAttOperationLogRespVo.ChangeItemVo item : items) {
            Field field = namedField(type, item.getItem());
            if (field == null) {
                result.add(item);
                continue;
            }
            String name = field.getAnnotation(FieldName.class).value();
            Map<String, String> before = new LinkedHashMap<>();
            Map<String, String> after = new LinkedHashMap<>();
            expand(item.getBefore(), field, name, beforeRoot, beforeRoot, before);
            expand(item.getAfter(), field, name, afterRoot, afterRoot, after);
            Set<String> paths = new LinkedHashSet<>(before.keySet());
            paths.addAll(after.keySet());
            // 新增/删除的一侧只有占位符，不额外展示一行空的父对象。
            if (paths.size() > 1) {
                paths.remove(name);
            }
            for (String path : paths) {
                HrAttOperationLogRespVo.ChangeItemVo row = new HrAttOperationLogRespVo.ChangeItemVo();
                row.setItem(path);
                row.setBefore(before.getOrDefault(path, before.getOrDefault(name, "—")));
                row.setAfter(after.getOrDefault(path, after.getOrDefault(name, "—")));
                result.add(row);
            }
        }
        return result;
    }

    /**
     * 仅结构字段尝试解析JSON，自由文本即使形似JSON也按原文展示。
     */
    private static void expand(Object value, Field field, String path, Object owner,
                               Object root, Map<String, String> result) {
        boolean structured = Collection.class.isAssignableFrom(field.getType())
                || field.getType().getPackageName().startsWith("com.huake.erp.hr.vo");
        if (structured && value instanceof String text) {
            String changed = "（配置已变更）";
            if (text.endsWith(changed)) {
                result.put(path + " / 变更提示", "配置已变更");
                text = text.substring(0, text.length() - changed.length());
            }
            value = parse(text);
        }
        if (value instanceof Map<?, ?> map) {
            expandObject(map, field.getType(), path, root, result);
        } else if (value instanceof Collection<?> values && !values.isEmpty()) {
            Class<?> element = field.getGenericType() instanceof ParameterizedType generic
                    && generic.getActualTypeArguments()[0] instanceof Class<?> clazz ? clazz : Object.class;
            if (values.stream().noneMatch(Map.class::isInstance)) {
                result.put(path, values.stream().limit(20).map(String::valueOf).collect(Collectors.joining("、"))
                        + (values.size() > 20 ? " " + collectionSummary(values) : ""));
                return;
            }
            int index = 0;
            for (Object entry : values) {
                if (++index > 20) {
                    result.put(path + " / 其余项", collectionSummary(values));
                    break;
                }
                String childPath = path + " / 第" + index + "项";
                if (entry instanceof Map<?, ?> map) {
                    expandObject(map, element, childPath, root, result);
                } else {
                    result.put(childPath, String.valueOf(entry));
                }
            }
        } else {
            result.put(path, value instanceof Collection<?> ? "—" : scalar(value, field, owner, root));
        }
    }

    /**
     * 写入时已有的20项摘要保存了原始总数，读取时不能误写为21项。
     */
    private static String collectionSummary(Collection<?> values) {
        Object last = values.stream().reduce((left, right) -> right).orElse(null);
        return last instanceof String text && text.matches("等 \\d+ 项") ? text : "等 " + values.size() + " 项";
    }

    /**
     * 嵌套字段继续按各自元数据翻译；不展示未列入白名单的ID和敏感原值。
     */
    private static void expandObject(Map<?, ?> value, Class<?> type, String path, Object root,
                                     Map<String, String> result) {
        if (type == DownListVo.class) {
            result.put(path, String.valueOf(value.get("value")));
            return;
        }
        for (Field field : ReflectUtil.getFields(type)) {
            FieldName label = field.getAnnotation(FieldName.class);
            if (label == null || (!value.containsKey(label.value()) && !value.containsKey(field.getName()))) {
                continue;
            }
            Object raw = value.containsKey(label.value()) ? value.get(label.value()) : value.get(field.getName());
            expand(raw, field, path + " / " + label.value(), value, root, result);
        }
    }

    /**
     * 历史JSON格式不合法时保留原值，不影响整条日志读取。
     */
    private static Object parse(String text) {
        if (text != null && (text.trim().startsWith("[") || text.trim().startsWith("{"))) {
            try {
                return JSON.parse(text);
            } catch (RuntimeException ignored) {
                // 历史脏数据按原文回显。
            }
        }
        return text;
    }

    /**
     * 中文标签和旧版Java字段名都使用同一份白名单定位。
     */
    private static Field namedField(Class<?> type, String name) {
        for (Field field : ReflectUtil.getFields(type)) {
            FieldName label = field.getAnnotation(FieldName.class);
            if (label != null && (label.value().equals(name) || field.getName().equals(name))) {
                return field;
            }
        }
        return null;
    }

    /**
     * 与配置日志的管理详情快照类型保持一致，手工日志未知字段保持原样。
     */
    private static Class<?> snapshotType(HrAttLogModuleEnum module) {
        if (module == null) {
            return null;
        }
        return switch (module) {
            case GROUP -> HrAttGroupDetailRespVo.class;
            case SHIFT -> HrAttShiftDetailRespVo.class;
            case LEAVE_TYPE -> HrAttLeaveTypeDetailRespVo.class;
            case OVERTIME_RULE -> HrAttOvertimeRuleDetailRespVo.class;
            case HOLIDAY -> HrAttHolidayDetailRespVo.class;
            case ANTI_CHEAT -> HrAttAntiCheatRespVo.class;
            default -> null;
        };
    }
}
