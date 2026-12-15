package com.huake.erp.hr.service.attendance.internal.model;

import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.entity.attendance.HrAttGroupPlace;
import com.huake.erp.hr.entity.attendance.HrAttGroupScope;
import com.huake.erp.hr.entity.attendance.HrAttGroupScopeItem;
import com.huake.erp.hr.entity.attendance.HrAttGroupSpecialDate;
import com.huake.erp.hr.entity.attendance.HrAttGroupWifi;
import com.huake.erp.hr.entity.attendance.HrAttGroupWorkday;
import com.huake.erp.hr.entity.attendance.HrAttHolidayDate;
import com.huake.erp.hr.entity.attendance.HrAttShiftRuleSnapshot;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 关系型不可变组版本的内存聚合，不再作为JSON持久化协议。
 *
 * @author lwk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttGroupSnapshot {

    /**
     * 自包含的组规则，id归一为稳定业务组ID。
     */
    private HrAttGroup group;

    /**
     * 工作周声明，随发布内容冻结。
     */
    private List<HrAttGroupWorkday> workdays = new ArrayList<>();

    /**
     * 全部特殊日期声明。
     */
    private List<HrAttGroupSpecialDate> specialDates = new ArrayList<>();

    /**
     * 发布时范围声明；历史实际人员归属由员工日上下文记录。
     */
    private List<HrAttGroupScope> scopes = new ArrayList<>();

    /**
     * 保存时已展开并固定的人员范围，随配置生效冻结，运行归属不反查最新编辑明细。
     */
    private List<HrAttGroupScopeItem> scopeItems = new ArrayList<>();

    /**
     * 全部引用班次的完整内容，不在回放时查询最新班次。
     */
    private List<HrAttShiftRuleSnapshot> shifts = new ArrayList<>();

    /**
     * 当前解析批次目标日期的公共日历；不保存到组版本。
     */
    private List<HrAttHolidayDate> holidays = new ArrayList<>();

    /**
     * 版本冻结的GPS地点。
     */
    private List<HrAttGroupPlace> places = new ArrayList<>();

    /**
     * 版本冻结的Wi-Fi。
     */
    private List<HrAttGroupWifi> wifis = new ArrayList<>();
}
