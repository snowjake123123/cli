package com.huake.erp.hr.service.attendance.internal;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.entity.attendance.HrAttGroupPlace;
import com.huake.erp.hr.entity.attendance.HrAttGroupScope;
import com.huake.erp.hr.entity.attendance.HrAttGroupScopeItem;
import com.huake.erp.hr.entity.attendance.HrAttGroupSpecialDate;
import com.huake.erp.hr.entity.attendance.HrAttGroupWifi;
import com.huake.erp.hr.entity.attendance.HrAttGroupWorkday;
import com.huake.erp.hr.entity.attendance.HrAttHolidayDate;
import com.huake.erp.hr.entity.attendance.HrAttShift;
import com.huake.erp.hr.entity.attendance.HrAttShiftLateArrival;
import com.huake.erp.hr.entity.attendance.HrAttShiftRest;
import com.huake.erp.hr.entity.attendance.HrAttShiftRuleSnapshot;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;
import com.huake.erp.hr.service.attendance.internal.model.HrAttGroupSnapshot;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 考勤组版本聚合的显式深拷贝。
 *
 * <p>这里不能再用 fastjson2 的 JSON 往返做深拷贝：{@code HrAttGroup.restDayStartTime} 上的
 * {@code @JsonFormat(pattern = "HH:mm")} 会被 fastjson2 采纳，Date 被写成 "04:00"，
 * 回读时缺少日期基准，会解析成 08:46 这类脏值（fastjson2 2.0.63 已复现），
 * 系统自动生成组版本时把错误的休息日业务日起点落库。改为逐字段复制后，
 * 时间字段按原值传递，不经过任何序列化协议。</p>
 *
 * @author sunxk
 * @since 2026-11-16
 */
public final class HrAttGroupSnapshotCopier {

    // Date 可变，复制毫秒值的同时保留实际类型，避免副本修改时间时污染来源。
    private static final CopyOptions COPY_OPTIONS = CopyOptions.create()
            .setFieldValueEditor((fieldName, value) -> value instanceof Date date ? date.clone() : value);

    private HrAttGroupSnapshotCopier() {
    }

    /**
     * 复制一份与来源完全隔离的聚合，元素级也不共享，调用方可安全就地改写。
     *
     * @param source 来源聚合
     * @return 独立副本；来源为空时返回空
     */
    public static HrAttGroupSnapshot copy(HrAttGroupSnapshot source) {
        if (source == null) {
            return null;
        }
        HrAttGroupSnapshot copy = new HrAttGroupSnapshot();
        copy.setGroup(BeanUtil.toBean(source.getGroup(), HrAttGroup.class, COPY_OPTIONS));
        copy.setWorkdays(copyList(source.getWorkdays(), HrAttGroupWorkday.class));
        copy.setSpecialDates(copyList(source.getSpecialDates(), HrAttGroupSpecialDate.class));
        copy.setScopes(copyList(source.getScopes(), HrAttGroupScope.class));
        copy.setScopeItems(copyList(source.getScopeItems(), HrAttGroupScopeItem.class));
        copy.setPlaces(copyList(source.getPlaces(), HrAttGroupPlace.class));
        copy.setWifis(copyList(source.getWifis(), HrAttGroupWifi.class));
        copy.setHolidays(copyList(source.getHolidays(), HrAttHolidayDate.class));
        copy.setShifts(copyShifts(source.getShifts()));
        return copy;
    }

    /**
     * 逐元素复制明细，避免副本增删元素时改动来源集合。
     */
    private static <T> List<T> copyList(List<T> source, Class<T> type) {
        if (source == null || source.isEmpty()) {
            return new ArrayList<>();
        }
        List<T> result = new ArrayList<>(source.size());
        source.forEach(row -> result.add(BeanUtil.toBean(row, type, COPY_OPTIONS)));
        return result;
    }

    /**
     * 班次快照含班次主档和三类子表，需要连嵌套集合一起隔离。
     */
    private static List<HrAttShiftRuleSnapshot> copyShifts(List<HrAttShiftRuleSnapshot> source) {
        if (source == null || source.isEmpty()) {
            return new ArrayList<>();
        }
        List<HrAttShiftRuleSnapshot> result = new ArrayList<>(source.size());
        source.forEach(row -> result.add(copyShift(row)));
        return result;
    }

    /**
     * 复制单个班次快照，子表按各自类型重建。
     */
    private static HrAttShiftRuleSnapshot copyShift(HrAttShiftRuleSnapshot source) {
        HrAttShiftRuleSnapshot copy = new HrAttShiftRuleSnapshot();
        copy.setShift(BeanUtil.toBean(source.getShift(), HrAttShift.class, COPY_OPTIONS));
        copy.setSegments(copyList(source.getSegments(), HrAttShiftSegment.class));
        copy.setRests(copyList(source.getRests(), HrAttShiftRest.class));
        copy.setLateArrivals(copyList(source.getLateArrivals(), HrAttShiftLateArrival.class));
        return copy;
    }
}
