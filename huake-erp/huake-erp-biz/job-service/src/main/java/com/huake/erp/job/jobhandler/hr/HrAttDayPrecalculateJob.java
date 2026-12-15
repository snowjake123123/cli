package com.huake.erp.job.jobhandler.hr;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.hr.entity.attendance.HrAttGroupScopeItem;
import com.huake.erp.hr.service.attendance.HrAttDayBatchRecalcService;
import com.huake.erp.hr.service.attendance.HrAttGroupScopeItemService;
import com.huake.erp.hr.service.attendance.HrAttPersonnelChangeService;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcContext;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcReasonEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 行政考勤今日及次日节点分片预计算任务，覆盖提前跨日开放的打卡窗口。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Slf4j
@Component
public class HrAttDayPrecalculateJob {

    @Resource
    private HrAttGroupScopeItemService hrAttGroupScopeItemService;

    @Resource
    private HrAttDayBatchRecalcService hrAttDayBatchRecalcService;
    @Resource
    private HrAttPersonnelChangeService attendancePersonnel;

    /**
     * 按用户ID分片预计算今日及次日；跨租户发现后，分组织建立可信系统身份。
     */
    @XxlJob("hrAttDayPrecalculateJobHandler")
    public void hrAttDayPrecalculateJobHandler() {
        // 1. 按目标业务日独立选版和初始化，次日配置不改变今日归属。
        int shardIndex = XxlJobHelper.getShardIndex();
        int shardTotal = Math.max(1, XxlJobHelper.getShardTotal());
        Date today = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(new Date()));
        XxlJobHelper.log("定时任务【考勤今日及次日节点预计算】开始 {}，分片 {}/{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_PATTERN), shardIndex, shardTotal);
        log.info("考勤今日及次日节点预计算开始，day={}，分片={}/{}", today, shardIndex, shardTotal);
        int success = 0;
        int fail = 0;
        Map<String, List<HrAttGroupScopeItem>> expiredByOrg = hrAttGroupScopeItemService
                .listPersonnelChanges(shardIndex, shardTotal).stream().collect(Collectors.groupingBy(
                        item -> item.getTenantId() + ":" + item.getOrgId()));
        for (List<HrAttGroupScopeItem> expired : expiredByOrg.values()) {
            HrAttGroupScopeItem owner = expired.get(0);
            try {
                attendancePersonnel.cleanup(owner.getTenantId(), owner.getOrgId(), expired.stream()
                        .map(HrAttGroupScopeItem::getEmployeeId).distinct().toList());
            } catch (RuntimeException exception) {
                fail += expired.size();
                log.warn("入离职人员考勤归属协调失败，orgId={}，employees={}", owner.getOrgId(), expired.size(), exception);
            }
        }
        for (Date day : List.of(today, HrAttBusinessDate.offsetDays(today, 1))) {
            List<HrAttGroupScopeItem> users = hrAttGroupScopeItemService.listEffectiveUsers(shardIndex, shardTotal, day);
            // 同一人员可能命中多条范围明细，计算和成功/失败计数都只计一次。
            Map<String, HrAttGroupScopeItem> uniqueUsers = new LinkedHashMap<>();
            for (HrAttGroupScopeItem user : users) {
                uniqueUsers.putIfAbsent(user.getTenantId() + ":" + user.getOrgId() + ":" + user.getUserId(), user);
            }
            // 2. 复用员工两锁内的初始化及计算，不让各调度分片重复初始化整个组织。
            int failures = precalculate(List.copyOf(uniqueUsers.values()), day);
            fail += failures;
            success += uniqueUsers.size() - failures;
        }
        String summary = "考勤今日及次日节点预计算完成，成功 " + success + "，失败 " + fail;
        log.info("考勤今日及次日节点预计算完成，成功={}，失败={}", success, fail);
        if (fail > 0) {
            XxlJobHelper.handleFail(summary);
        } else {
            XxlJobHelper.handleSuccess(summary);
        }
    }

    /**
     * 按租户和组织执行同一目标日期的预计算，异常不影响其他组织。
     *
     * @param users 已按目标日期选取的分片成员
     * @param day 目标业务日期
     * @return 失败成员数量
     */
    private int precalculate(List<HrAttGroupScopeItem> users, Date day) {
        int fail = 0;
        Map<String, List<HrAttGroupScopeItem>> byOrg = users.stream().collect(Collectors.groupingBy(
                item -> item.getTenantId() + ":" + item.getOrgId()));
        // 2. 按组织预计算，服务端明确标记来源，不授予人工覆盖权限。
        for (List<HrAttGroupScopeItem> members : byOrg.values()) {
            HrAttGroupScopeItem item = members.get(0);
            SecurityUserInfo systemUser = new SecurityUserInfo();
            systemUser.setTenantId(item.getTenantId());
            systemUser.setOrgId(item.getOrgId());
            systemUser.setUserId(-1L);
            systemUser.setRealName("系统");
            SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
            HuakeSecurityContextHolder.setContext(systemUser);
            try {
                fail += hrAttDayBatchRecalcService.recalculateUsers(item.getTenantId(), item.getOrgId(), day,
                        members.stream().map(HrAttGroupScopeItem::getUserId).distinct().toList(),
                        HrAttRecalcContext.of(HrAttRecalcReasonEnum.PRECALCULATE, day));
            } catch (RuntimeException exception) {
                fail += members.size();
                log.warn("考勤节点预计算失败，orgId={}，day={}", item.getOrgId(), day, exception);
            } finally {
                if (previous == null) {
                    HuakeSecurityContextHolder.clearContext();
                } else {
                    HuakeSecurityContextHolder.setContext(previous);
                }
            }
        }
        return fail;
    }

}
