package com.huake.erp.hr.service.attendance;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttGroupMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.enums.attendance.HrAttPunchMethodEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttDayRuleVo;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchPageContext;
import com.huake.erp.hr.vo.resp.attendance.HrAttActiveUserVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeOwnerVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * APP 打卡实时上下文装配：内核（归属+组+日期规则）与页面（地点/Wi-Fi/方式）分层加载。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Service
@Slf4j
public class HrAttAttendanceContextService {

    /**
     * 外勤打卡方式编码（页面 availableMethods 使用，与提交 method 语义对齐）。
     */
    public static final int METHOD_FIELD = 5;

    @Resource
    private HrAttGroupMapper hrAttGroupMapper;

    @Resource
    private HrAttDayConfigService hrAttDayConfigService;

    @Resource
    private HrAttGroupPlaceService hrAttGroupPlaceService;

    @Resource
    private HrAttGroupWifiService hrAttGroupWifiService;

    /**
     * 按人员业务日目标装载配置，不用调用方当前groupId替代历史依据。
     *
     * @param owner        仅提供目标人员ID
     * @param orgId        可信组织ID
     * @param businessDate 业务日期
     * @return 冻结规则；缺少日记录或快照时明确失败
     */
    public HrAttPunchDayContext loadCore(HrAttScopeOwnerVo owner, Long orgId, Date businessDate) {
        if (owner == null || owner.getUserId() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        return hrAttDayConfigService.load(orgId, owner.getUserId(), businessDate, false);
    }

    /**
     * 装配 APP 打卡页上下文：内核 + 地点、Wi-Fi、可用打卡方式。
     *
     * @param owner        人员归属
     * @param orgId        组织ID
     * @param businessDate 业务日期
     * @return 页面上下文
     */
    public HrAttPunchPageContext loadPage(HrAttScopeOwnerVo owner, Long orgId, Date businessDate) {
        return loadPage(loadCore(owner, orgId, businessDate), orgId, false);
    }

    /**
     * 复用首页请求已装载的配置，只读取已开启方式的地点和 Wi-Fi。
     *
     * @param core  本次请求的权威业务日配置
     * @param orgId 可信组织ID
     * @return 页面上下文，不重新查询或解析同日快照
     */
    public HrAttPunchPageContext loadPage(HrAttPunchDayContext core, Long orgId) {
        return loadPage(core, orgId, true);
    }

    private HrAttPunchPageContext loadPage(HrAttPunchDayContext core, Long orgId, boolean onlyEnabledMethods) {
        log.debug("复用打卡页面内核，orgId={}", orgId);
        // 1. 复用本请求的业务日配置和人员日，不重新查询归属或解析快照。
        HrAttPunchPageContext page = new HrAttPunchPageContext();
        page.setDayResult(core.getDayResult());
        page.setBusinessDate(core.getBusinessDate());
        page.setOwner(core.getOwner());
        page.setGroup(core.getGroup());
        page.setDayRule(core.getDayRule());
        page.setGroupVersionId(core.getGroupVersionId());
        page.setGroupVersionNo(core.getGroupVersionNo());
        page.setShiftSnapshot(core.getShiftSnapshot());
        page.setWorkdays(core.getWorkdays());
        page.setShifts(core.getShifts());
        // 无组时页面三元组置空，地点/Wi-Fi/方式均不查库
        if (core.getGroup() == null) {
            page.setPlaces(Collections.emptyList());
            page.setWifis(Collections.emptyList());
            page.setAvailableMethods(Collections.emptyList());
            return page;
        }
        Long groupId = core.getGroupVersionId();
        // 2. 实时定位配置不进入历史快照或本地配置缓存。
        // GPS/Wi-Fi 不进历史快照，页面及新打卡读取当前独立即时设置。
        HrAttGroup group = loadPunchGroup(core.getGroup(), orgId);
        page.setGroup(group);
        page.setPlaces(!onlyEnabledMethods || Integer.valueOf(1).equals(group.getGpsPunchFlag())
                ? hrAttGroupPlaceService.selectPlaceRespVo(groupId, orgId) : List.of());
        page.setWifis(!onlyEnabledMethods || Integer.valueOf(1).equals(group.getWifiPunchFlag())
                ? hrAttGroupWifiService.selectWifiRespVo(groupId, orgId) : List.of());
        page.setAvailableMethods(availableMethods(group));
        log.debug("打卡页面配置装配完成，orgId={}, groupId={}", orgId, groupId);
        return page;
    }

    /**
     * 将实时定位开关与冻结的其他计算规则组合，仅用于页面和新打卡资格校验。
     *
     * @param calculationGroup 已装载的计算规则
     * @param orgId            可信组织ID
     * @return 独立组对象，不回写运行快照
     */
    public HrAttGroup loadPunchGroup(HrAttGroup calculationGroup, Long orgId) {
        if (calculationGroup != null && !Objects.equals(calculationGroup.getOrgId(), orgId)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        return calculationGroup;
    }

    /**
     * 由归属映射员工快照（与旧 context.employee 口径一致：无员工档案时返回 null）。
     *
     * @param owner 人员归属
     * @return 员工快照或 null
     */
    public static HrAttActiveUserVo toEmployee(HrAttScopeOwnerVo owner) {
        if (owner == null || owner.getEmployeeId() == null) {
            return null;
        }
        HrAttActiveUserVo employee = new HrAttActiveUserVo();
        employee.setUserId(owner.getUserId());
        employee.setEmployeeId(owner.getEmployeeId());
        employee.setEmployeeName(owner.getEmployeeName());
        employee.setEmployeeNo(owner.getEmployeeNo());
        employee.setDeptId(owner.getDeptId());
        employee.setDeptName(owner.getDeptName());
        return employee;
    }

    /**
     * 当前考勤组开启的可用打卡方式。
     *
     * @param group 考勤组
     * @return 方式编码列表：1定位 2Wi-Fi 5外勤
     */
    public static List<Integer> availableMethods(HrAttGroup group) {
        List<Integer> methods = new ArrayList<>();
        if (group == null) {
            return methods;
        }
        // 定位方式：组开关 gpsPunchFlag=1 时开放
        if (Integer.valueOf(1).equals(group.getGpsPunchFlag())) {
            methods.add(HrAttPunchMethodEnum.LOCATION.getCode());
        }
        // Wi-Fi 方式：组开关 wifiPunchFlag=1 时开放
        if (Integer.valueOf(1).equals(group.getWifiPunchFlag())) {
            methods.add(HrAttPunchMethodEnum.WIFI.getCode());
        }
        // 外勤方式：组开关 fieldPunchFlag=1 时开放（页面编码 5，与提交 method 对齐）
        if (Integer.valueOf(1).equals(group.getFieldPunchFlag())) {
            methods.add(METHOD_FIELD);
        }
        return methods;
    }

    /**
     * 内核上下文中的日期规则快捷读取。
     *
     * @param context 内核上下文
     * @return 日期规则，可能为空
     */
    public static HrAttDayRuleVo dayRule(HrAttPunchDayContext context) {
        return context == null ? null : context.getDayRule();
    }
}
