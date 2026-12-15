package com.huake.erp.job.jobhandler.hr;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.hr.dao.attendance.HrAttDayResultMapper;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.service.attendance.HrAttDayCalcService;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcContext;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcReasonEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

/**
 * 行政考勤缺卡补齐与日结果结算任务。
 *
 * <p>从原生人员日记录筛选已关闭窗口且结果未定的有效需卡节点，复用日计算补记缺卡并更新汇总。
 * 近31个自然日内出勤资格尚未初始化的可靠记录也参与计算，包括没有需卡节点的休息日。</p>
 *
 * <p>到期节点的历史候选不限制为昨天，不依赖当前考勤组存在；失败记录下一轮仍可选中。</p>
 *
 * @author lwk
 * @since 2026-09-29
 */
@Slf4j
@Component
public class HrAttDayResultSettleJob {

    /**
     * 单批只读取有限候选，避免全量历史记录进入内存。
     */
    private static final int BATCH_SIZE = 500;

    @Resource
    private HrAttDayResultMapper hrAttDayResultMapper;

    @Resource
    private HrAttDayCalcService hrAttDayCalcService;

    /**
     * 按用户ID分片并按日结果主键分页，逐员工业务日独立结算到期节点与出勤资格。
     */
    @XxlJob("hrAttDayResultSettleJobHandler")
    public void hrAttDayResultSettleJobHandler() {
        // 1. 固定本轮截止时间与分片，避免分页过程中不断加入刚关闭的窗口。
        int shardIndex = XxlJobHelper.getShardIndex();
        int shardTotal = Math.max(1, XxlJobHelper.getShardTotal());
        Date now = new Date();
        LocalDate today = HrAttBusinessDate.of(now);
        XxlJobHelper.log("定时任务【考勤缺卡与日结果结算】开始 {}，分片 {}/{}",
                DateUtil.format(now, DatePattern.NORM_DATETIME_MS_PATTERN), shardIndex, shardTotal);
        int settled = 0;
        int fail = 0;
        long lastId = 0;
        // 2. 游标只向前推进，失败员工不阻断后续人员；下一轮从头筛选剩余待结算项。
        while (true) {
            List<HrAttDayResult> rows = hrAttDayResultMapper.selectPendingSettlement(
                    lastId, today, now, shardIndex, shardTotal, BATCH_SIZE);
            if (rows.isEmpty()) {
                break;
            }
            lastId = rows.get(rows.size() - 1).getId();
            for (HrAttDayResult item : rows) {
                SecurityUserInfo systemUser = new SecurityUserInfo();
                systemUser.setTenantId(item.getTenantId());
                systemUser.setOrgId(item.getOrgId());
                systemUser.setUserId(-1L);
                systemUser.setRealName("系统");
                HuakeSecurityContextHolder.setContext(systemUser);
                try {
                    // 复用单员工事务与两锁，历史使用冻结依据，SETTLE不重建计划或覆盖人工槽。
                    hrAttDayCalcService.recalculate(
                            HrAttDayCalcService.buildUser(item.getTenantId(), item.getOrgId(), item.getUserId()),
                            item.getAttendanceDate(), null,
                            HrAttRecalcContext.of(HrAttRecalcReasonEnum.SETTLE, item.getAttendanceDate()));
                    settled++;
                } catch (RuntimeException exception) {
                    fail++;
                    log.warn("考勤日结果结算失败，orgId={}, userId={}, day={}",
                            item.getOrgId(), item.getUserId(), item.getAttendanceDate(), exception);
                } finally {
                    HuakeSecurityContextHolder.clearContext();
                }
            }
        }
        // 3. 汇总实际逐员工执行结果；失败保留待结算条件，后续调度继续补偿。
        String summary = "考勤缺卡与日结果结算完成，成功 " + settled + "，失败 " + fail;
        log.info(summary);
        if (fail > 0) {
            XxlJobHelper.handleFail(summary);
        } else {
            XxlJobHelper.handleSuccess(summary);
        }
    }

}
