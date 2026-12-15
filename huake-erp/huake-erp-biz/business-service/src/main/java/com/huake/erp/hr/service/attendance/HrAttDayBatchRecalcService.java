package com.huake.erp.hr.service.attendance;

import com.huake.erp.hr.dao.attendance.HrAttDayResultMapper;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 复用批量快照模板，逐员工取得两锁后独立读取动态输入并提交。
 *
 * @author lwk
 * @since 2026-10-12
 */
@Slf4j
@Service
public class HrAttDayBatchRecalcService {

    @Resource
    private HrAttDayConfigService dayConfigService;
    @Resource
    private HrAttDayCalcService dayCalcService;
    @Resource
    private HrAttDayResultMapper resultMapper;

    /**
     * 批量计算指定人员日，不使用当前管理范围替代历史归属。
     *
     * @param tenantId 租户ID
     * @param orgId 组织ID
     * @param date 业务日期
     * @param userIds 用户集合
     * @return 失败的去重人员数量；空集合返回0
     */
    public int recalculateUsers(Long tenantId, Long orgId, Date date, Collection<Long> userIds) {
        return recalculateUsers(tenantId, orgId, date, userIds, null);
    }

    /**
     * 共享配置预载，动态事实在每个员工自己的事务/锁内读取。
     *
     * @param tenantId 租户ID
     * @param orgId 组织ID
     * @param date 业务日期
     * @param userIds 用户集合
     * @param reason 服务端来源
     * @return 失败的去重人员数量；预载异常仍向调用方传播
     */
    public int recalculateUsers(Long tenantId, Long orgId, Date date, Collection<Long> userIds, HrAttRecalcContext reason) {
        if (userIds == null || userIds.isEmpty()) {
            return 0;
        }
        // 1. 按去重人员预载，组织级预载异常保留原始原因交由调用方处理。
        List<Long> users = userIds.stream().distinct().sorted().toList();
        log.info("员工日批量计算开始，orgId={}, day={}, users={}", orgId, date, users.size());
        Map<Long, HrAttPunchDayContext> templates = dayConfigService.loadBatch(orgId, users, date);
        dayCalcService.preloadLateArrivalAllowances(orgId, date, templates);
        if (!HrAttBusinessDate.of(date).isBefore(HrAttBusinessDate.of(new Date()))) {
            dayCalcService.preloadPersonnelDates(tenantId, orgId, date, templates.values());
        }
        int failed = 0;
        // 2. 各员工独立提交，单人失败不撤销其他员工的成功结果。
        for (Long userId : users) {
            HrAttPunchDayContext template = templates.get(userId);
            // 免打卡人员没有人员日时无需计算，也不计失败；已有人员日由员工锁内清理。
            if (template != null && template.getDayResult() == null
                    && HrAttPunchNeedResolver.isNoAttendance(template)) {
                continue;
            }
            try {
                // 模板可缺失，员工锁内重新装载；今天可初始化，历史或冲突由该员工独立失败。
                dayCalcService.recalculate(HrAttDayCalcService.buildUser(tenantId, orgId, userId), date,
                        template, reason);
            } catch (RuntimeException exception) {
                failed++;
                log.warn("员工日批量计算失败，orgId={}, userId={}, day={}", orgId, userId, date, exception);
            }
        }
        log.info("员工日批量计算完成，orgId={}, day={}, users={}, failed={}", orgId, date, users.size(), failed);
        return failed;
    }

    /**
     * 仅计算目标日实际属于指定组的人员。
     *
     * @param tenantId 租户ID
     * @param orgId 组织ID
     * @param groupId 稳定组ID
     * @param date 业务日期
     * @return 该组失败的去重人员数量
     */
    public int recalculateGroup(Long tenantId, Long orgId, Long groupId, Date date) {
        List<Long> users = resultMapper.selectTargetMembers(orgId, HrAttBusinessDate.of(date), List.of(groupId))
                .stream().map(HrAttDayResult::getUserId).toList();
        return recalculateUsers(tenantId, orgId, date, users);
    }

}
