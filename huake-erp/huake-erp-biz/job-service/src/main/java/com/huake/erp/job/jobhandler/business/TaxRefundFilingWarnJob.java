package com.huake.erp.job.jobhandler.business;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.fms.service.filing.FmsTaxRefundFilingWarnService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 退税备案库预警定时任务（每日凌晨 01:00,两个 handler 在 xxl-job 调度中心分别配置）：
 * <ul>
 *   <li>{@code filingOverdueCheckJobHandler} 任务① 备案逾期检查:按组织规则(未配置兜底默认
 *       3 个月,1月=30天)圈「有到账 && 进度&lt;8/8 && 已过逾期线」的票,首逾置主表逾期标识
 *       (overdue_flag=1/overdue_time)+推送催办(仅首逾一次);已完成备案(8/8)的票消除标识;</li>
 *   <li>{@code filingWarnRemindJobHandler} 任务② 预警提醒:按规则勾选的预警点(1/2/3 个月/自定义)
 *       圈「触发日已到 && 进度&lt;8/8」的票,向触达对象(人员直用+岗位/部门/角色实时展开,
 *       均为启用状态)推送提醒——只推送不落库,留痕由消息系统自带。</li>
 * </ul>
 *
 * <p>触达口径:指定人员 ID 直用(过滤禁用账号);指定岗位/部门/角色发送时实时解析为启用用户列表
 * (岗位→sys_user_post、部门→sys_user.org_id、角色→sys_user_role)。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Slf4j
@Component
public class TaxRefundFilingWarnJob {

    @Resource
    private FmsTaxRefundFilingWarnService taxRefundFilingWarnService;

    /**
     * 任务① 备案逾期检查(建议 cron:0 0 1 * * ?)。
     */
    @XxlJob("filingOverdueCheckJobHandler")
    public void filingOverdueCheckJobHandler() {
        log.info("定时任务start【备案逾期检查job】");
        XxlJobHelper.log("定时任务begin【备案逾期检查job】============================{}", formatDate());
        try {
            int failed = taxRefundFilingWarnService.runForFilingOrganizations(taxRefundFilingWarnService::checkFilingOverdue);
            if (failed > 0) {
                XxlJobHelper.handleFail("备案预警处理失败组织数: " + failed);
            }
        } catch (Exception e) {
            log.error("filingOverdueCheckJobHandler exception", e);
            XxlJobHelper.handleFail(e.getMessage());
        } finally {
            log.info("=========== 定时任务end【备案逾期检查job】=========== {}", formatDate());
            XxlJobHelper.log("定时任务end【备案逾期检查job】============================{}", formatDate());
        }
    }

    /**
     * 任务② 预警提醒(建议 cron:0 0 1 * * ?,与任务① 同窗口先后执行)。
     */
    @XxlJob("filingWarnRemindJobHandler")
    public void filingWarnRemindJobHandler() {
        log.info("定时任务start【备案预警提醒job】");
        XxlJobHelper.log("定时任务begin【备案预警提醒job】============================{}", formatDate());
        try {
            int failed = taxRefundFilingWarnService.runForFilingOrganizations(taxRefundFilingWarnService::checkFilingWarnRemind);
            if (failed > 0) {
                XxlJobHelper.handleFail("备案预警处理失败组织数: " + failed);
            }
        } catch (Exception e) {
            log.error("filingWarnRemindJobHandler exception", e);
            XxlJobHelper.handleFail(e.getMessage());
        } finally {
            log.info("=========== 定时任务end【备案预警提醒job】=========== {}", formatDate());
            XxlJobHelper.log("定时任务end【备案预警提醒job】============================{}", formatDate());
        }
    }

    private String formatDate() {
        return DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT);
    }
}
