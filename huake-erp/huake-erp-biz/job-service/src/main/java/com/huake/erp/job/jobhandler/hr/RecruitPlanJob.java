package com.huake.erp.job.jobhandler.hr;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.hr.entity.recruit.RecruitPlanBase;
import com.huake.erp.hr.service.recruit.RecruitPlanService;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-10-07
 */
@Slf4j
@Component
public class RecruitPlanJob {

    @Resource
    private RecruitPlanService recruitPlanService;

    @XxlJob("recruitPlanOverdue")
    public void recruitPlanOverdueJobHandle() {
        XxlJobHelper.log("定时任务【招聘计划逾期提醒】 >>> {}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));

        log.info("定时任务【招聘计划逾期提醒】 >>> {}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));

        // 逾期推送消息
        // 获取系统中即将逾期的所有
        List<RecruitPlanBase> baseList = recruitPlanService.listBySoonOverdue();
        if (CollUtil.isNotEmpty(baseList)) {
            baseList.forEach(this::pushMessage);
        }
    }

    private void pushMessage(RecruitPlanBase i) {
        MessagePushParam messagePushParam = new MessagePushParam();
        messagePushParam.setToIds(List.of(i.getPrincipalId()));
        MessageBodyParam bodyParam = new MessageBodyParam();
        bodyParam.setContentParams(new Object[]{i.getCode(),
                DateUtil.format(i.getPlanEndTime(), DatePattern.CHINESE_DATE_PATTERN)});
        messagePushParam.setBodyParam(bodyParam);
        messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(i.getId(), BizSourceBillTypeEnum.RECRUIT_PLAN, i.getCode(), i.getCreateBy()));
        if (Objects.nonNull(i.getTenantId())) {
            messagePushParam.setTenantId(i.getTenantId());
        }
        if (Objects.nonNull(i.getOrgId())) {
            messagePushParam.setOrgId(i.getOrgId());
        }
        MessagePushUtil.asyncPushMessage(MessageKeyEnum.RECRUIT_PLAN_OVERDUE_MSG, messagePushParam);
    }

}
