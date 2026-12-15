package com.huake.erp.job.jobhandler.hr;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.hr.entity.HrEmployeeLeaveApply;
import com.huake.erp.hr.entity.HrEmployeeTransferApply;
import com.huake.erp.hr.service.HrEmployeeLeaveService;
import com.huake.erp.hr.service.HrEmployeeRegularApplyService;
import com.huake.erp.hr.service.HrEmployeeTransferService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 员工关系生效任务
 *
 * @author lwk
 * @since 2026-05-18
 */
@Slf4j
@Component
public class EmployeeRelationEffectJob {

    @Resource
    private HrEmployeeTransferService hrEmployeeTransferService;
    @Resource
    private HrEmployeeLeaveService hrEmployeeLeaveService;

    @Resource
    private HrEmployeeRegularApplyService hrEmployeeRegularApplyService;

    @XxlJob("employeeRelationEffectJob")
    public void employeeRelationEffectJobHandle() {
        Date now = new Date();
        XxlJobHelper.log("定时任务开始【员工关系生效处理】 >>> {}", DateUtil.format(now, DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("定时任务开始【员工关系生效处理】 >>> {}", DateUtil.format(now, DatePattern.NORM_DATETIME_MS_FORMAT));

        List<HrEmployeeTransferApply> transferApplies = hrEmployeeTransferService.listNeedEffect(now);
        for (HrEmployeeTransferApply apply : transferApplies) {
            hrEmployeeTransferService.effectTransfer(apply.getId(), true);
        }

        List<HrEmployeeLeaveApply> leaveApplies = hrEmployeeLeaveService.listNeedEffect(now);
        for (HrEmployeeLeaveApply apply : leaveApplies) {
            hrEmployeeLeaveService.effectLeave(apply.getId());
        }

        // 转正申请单
        hrEmployeeRegularApplyService.effectRegular(now);

        XxlJobHelper.log("定时任务结束【员工关系生效处理】 >>> {}", DateUtil.format(now, DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("定时任务结束【员工关系生效处理】 >>> {}", DateUtil.format(now, DatePattern.NORM_DATETIME_MS_FORMAT));
    }
}
