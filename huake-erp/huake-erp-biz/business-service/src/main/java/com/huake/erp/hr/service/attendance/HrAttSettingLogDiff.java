package com.huake.erp.hr.service.attendance;

import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.alibaba.fastjson2.JSON;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.hr.entity.attendance.HrAttLeaveType;
import com.huake.erp.hr.entity.attendance.HrAttShift;
import com.huake.erp.hr.enums.attendance.HrAttLogActionEnum;
import com.huake.erp.hr.vo.resp.attendance.HrAttOperationLogRespVo;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 考勤完整配置快照的白名单差异，包含子规则但不序列化实体原文。
 *
 * @author sunxk
 * @since 2026-10-26
 */
public final class HrAttSettingLogDiff {

    private HrAttSettingLogDiff() {
    }

    /**
     * 完整值比较后再生成展示摘要，集合第21项以后的变化同样记账。
     */
    public static List<HrAttOperationLogRespVo.ChangeItemVo> diff(
            HrAttLogActionEnum action, Object before, Object after) {
        Object source = after == null ? before : after;
        List<HrAttOperationLogRespVo.ChangeItemVo> items = new ArrayList<>();
        if (source == null) {
            return items;
        }
        for (Field field : ReflectUtil.getFields(source.getClass())) {
            FieldName label = field.getAnnotation(FieldName.class);
            if (label == null) {
                continue;
            }
            Object oldValue = read(before, field);
            Object newValue = read(after, field);
            if (action == HrAttLogActionEnum.UPDATE
                    && Objects.equals(project(oldValue, field, before, before, false), project(newValue, field, after, after, false))) {
                continue;
            }
            HrAttOperationLogRespVo.ChangeItemVo item = new HrAttOperationLogRespVo.ChangeItemVo();
            item.setItem(label.value());
            item.setBefore(before == null ? "—" : text(project(oldValue, field, before, before, true)));
            item.setAfter(after == null ? "已删除" : text(project(newValue, field, after, after, true)));
            // 脱敏后相同不代表未修改，避免隐藏位置、BSSID或超出摘要范围的实际变化。
            if (Objects.equals(item.getBefore(), item.getAfter())) {
                item.setAfter(item.getAfter() + "（配置已变更）");
            }
            items.add(item);
        }
        return items;
    }

    /**
     * 递归投影只读取 @FieldName；比较不截断，落库展示最多20个集合元素。
     */
    private static Object project(Object value, Field field, Object owner, Object root, boolean display) {
        if (value == null) {
            return field != null && Collection.class.isAssignableFrom(field.getType()) ? List.of() : null;
        }
        HrAttLogValue metadata = field == null ? null : field.getAnnotation(HrAttLogValue.class);
        if (display && metadata != null && metadata.masked()) {
            return "已脱敏";
        }
        if (value instanceof Collection<?> values) {
            List<Object> result = values.stream().map(item -> project(item, field, owner, root, display))
                    .sorted((left, right) -> JSON.toJSONString(left).compareTo(JSON.toJSONString(right)))
                    .collect(Collectors.toCollection(ArrayList::new));
            if (display && result.size() > 20) {
                List<Object> summary = new ArrayList<>(result.subList(0, 20));
                summary.add("等 " + result.size() + " 项");
                return summary;
            }
            return result;
        }
        if (value instanceof DownListVo option) {
            return display ? option.getValue() : option.getId();
        }
        if (value instanceof Date date) {
            JsonFormat format = field == null ? null : field.getAnnotation(JsonFormat.class);
            String pattern = format == null || format.pattern().isEmpty() ? "yyyy-MM-dd" : format.pattern();
            return DateTimeFormatter.ofPattern(pattern).withZone(ZoneId.of("Asia/Shanghai"))
                    .format(Instant.ofEpochMilli(date.getTime()));
        }
        if (value instanceof BigDecimal decimal) {
            return display ? HrAttLogValueFormatter.scalar(value, field, owner, root) : decimal.stripTrailingZeros().toPlainString();
        }
        if (value instanceof TemporalAccessor) {
            return value.toString();
        }
        if (value instanceof Long id && display && field != null) {
            return referenceName(id, field.getName(), owner);
        }
        if (value instanceof CharSequence || value instanceof Number || value instanceof Boolean) {
            return display ? HrAttLogValueFormatter.scalar(value, field, owner, root) : String.valueOf(value);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (Field child : ReflectUtil.getFields(value.getClass())) {
            FieldName label = child.getAnnotation(FieldName.class);
            if (label != null) {
                result.put(label.value(), project(read(value, child), child, value, root, display));
            }
        }
        return result;
    }

    /**
     * 关联选择仅固化名称，内部主键不进入日志明细。
     */
    private static String referenceName(Long id, String name, Object owner) {
        if ("leaderUserId".equals(name)) {
            return text(ReflectUtil.getFieldValue(owner, "leaderName"));
        }
        if ("objectId".equals(name)) {
            return text(ReflectUtil.getFieldValue(owner, "objectName"));
        }
        if ("ownerUserId".equals(name)) {
            SysUser user = SpringUtil.getBean(SysUserQueryService.class).getById(id);
            return user == null ? "已失效人员" : user.getRealName();
        }
        if ("shiftId".equals(name)) {
            HrAttShift shift = SpringUtil.getBean(HrAttShiftService.class).getById(id);
            return shift == null ? "已失效班次" : shift.getShiftName();
        }
        if ("compLeaveTypeId".equals(name)) {
            HrAttLeaveType leave = SpringUtil.getBean(HrAttLeaveTypeService.class).getById(id);
            return leave == null ? "已失效假期" : leave.getLeaveName();
        }
        return "已选择";
    }

    /**
     * 读取已声明的配置字段。
     */
    private static Object read(Object value, Field field) {
        return value == null ? null : ReflectUtil.getFieldValue(value, field);
    }

    /**
     * 三列表格的展示值，复杂规则使用已脱敏的白名单JSON。
     */
    private static String text(Object value) {
        return value == null ? "—" : value instanceof String text ? text : JSON.toJSONString(value);
    }
}
