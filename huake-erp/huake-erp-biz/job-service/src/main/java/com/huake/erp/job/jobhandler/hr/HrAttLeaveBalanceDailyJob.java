package com.huake.erp.job.jobhandler.hr;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.hr.entity.attendance.HrAttLeaveBalance;
import com.huake.erp.hr.service.attendance.HrAttLeaveBalanceService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 行政考勤假期余额日终任务（合并原「周期发放」与「到期失效」两个 Job）。
 *
 * <p>单轮编排（逐组织）：先执行到期失效（G6），再执行周期发放/结转（G1/G2/G3/G7）。
 * 先失效的保证 G7 结转基数不含已作废额度；expireForOrg 判 expire_date &lt; 今天（严格小于），
 * 当天新发批次不会被同轮误杀。</p>
 *
 * <p>组织圈定：启用限额假期的组织与既有余额组织取并集，SQL按租户和组织去重。
 * 首次没有余额批次的组织同样参与发放，不依赖历史余额启动任务。</p>
 *
 * <p>失败隔离：单组织失败不阻断其他组织；失败组织本轮整体跳过（发放不执行），
 * 下轮重试，幂等由发放防重（G3）保证。原对账任务（reconcile）已按需求移除。</p>
 *
 * @author lwk
 * @since 2026-09-28
 */
@Slf4j
@Component
public class HrAttLeaveBalanceDailyJob {

    @Resource
    private HrAttLeaveBalanceService hrAttLeaveBalanceService;

    /**
     * 假期余额日终任务（先到期失效、后周期发放），无参数。
     *
     * 每日扫描：按组织粒度取 (tenantId, orgId) 组合，逐组织伪造系统上下文后顺序执行失效与发放。
     */
    @XxlJob("hrAttLeaveBalanceDailyJobHandler")
    public void hrAttLeaveBalanceDailyJobHandler() {
        XxlJobHelper.log("定时任务【假期余额日终（到期失效+周期发放）】开始 {}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_PATTERN));
        // 跨租户入口仅查询租户/组织组合，Mapper显式忽略租户，业务操作仍逐组织安装上下文。
        List<HrAttLeaveBalance> orgRows = hrAttLeaveBalanceService.getBaseMapper().selectBalanceJobOrgs();
        if (CollUtil.isEmpty(orgRows)) {
            XxlJobHelper.handleSuccess("无待处理假期或余额组织，任务结束");
            return;
        }
        int success = 0;
        int fail = 0;
        for (HrAttLeaveBalance row : orgRows) {
            Long tenantId = row.getTenantId();
            Long orgId = row.getOrgId();
            // 伪造系统租户上下文（租户拦截与操作日志「系统」落库）
            SecurityUserInfo sysUser = new SecurityUserInfo();
            sysUser.setTenantId(tenantId);
            sysUser.setOrgId(orgId);
            sysUser.setUserId(-1L);
            sysUser.setRealName("系统");
            HuakeSecurityContextHolder.setContext(sysUser);
            try {
                // ① 到期失效（G6）：先清过期批次，保证后续结转基数正确
                hrAttLeaveBalanceService.expireForOrg(orgId);
                // ② 周期发放/结转（G1/G2/G3/G7）：失效失败则该组织整体跳过，下轮重试
                hrAttLeaveBalanceService.grantForOrg(orgId);
                success++;
            } catch (Exception e) {
                fail++;
                log.warn("假期余额日终任务失败 tenantId={} orgId={}", tenantId, orgId, e);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }
        String summary = "假期余额日终任务（到期失效+周期发放）完成，成功 " + success + "，失败 " + fail;
        log.info(summary);
        if (fail > 0) {
            XxlJobHelper.handleFail(summary);
        } else {
            XxlJobHelper.handleSuccess(summary);
        }
    }
}
