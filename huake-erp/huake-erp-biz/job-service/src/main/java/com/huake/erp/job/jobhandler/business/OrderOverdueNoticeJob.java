package com.huake.erp.job.jobhandler.business;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizSaleQuotationSheetBase;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizSaleQuotationSheetService;
import com.huake.erp.message.service.DelayedMessagePushService;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.AuthXXLJobMsg;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 订单逾期通知
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-04
 */
@Slf4j
@Component
public class OrderOverdueNoticeJob {

    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private BizSaleQuotationSheetService quotationSheetService;
    @Resource
    private DelayedMessagePushService delayedMessagePushService;

    /**
     * 报价单过期提醒定时任务
     */
    @XxlJob("quotationExpirationReminderJob")
    public void quotationExpirationReminder() {
        XxlJobHelper.log("报价单过期提醒定时任务开始：", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("报价单过期提醒定时任务开始：{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        // 获取订单还剩三天过期的订单id
        List<BizSaleQuotationSheetBase> sheetList = quotationSheetService.getBaseMapper().expirationReminder();
        for (BizSaleQuotationSheetBase i : sheetList) {
            MessagePushParam messagePushParam = new MessagePushParam();
            Set<Long> toIds = new HashSet<>();
            if (Objects.nonNull(i.getPreparedBy()) && !CommonConstants.SYSTEM_BY.equals(i.getPreparedBy())) {
                toIds.add(i.getPreparedBy());
            }
            if (CollUtil.isEmpty(toIds)) {
                continue;
            }
            messagePushParam.setToIds(toIds);
            messagePushParam.setOrgId(i.getOrgId());
            messagePushParam.setTenantId(i.getTenantId());
            // 消息模板
            String validityDate = null;
            if (ObjectUtil.isNotNull(i.getQuotationValidity())) {
                validityDate = DateUtil.format(i.getQuotationValidity(), DatePattern.CHINESE_DATE_PATTERN);
            }
            MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{i.getSheetCode(), validityDate});
            messagePushParam.setBodyParam(bodyParam);
            messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(i.getQuotationId(), BizSourceBillTypeEnum.SALES_QUOTATION_SHEET, i.getSheetCode(), i.getCreateBy()));

            // 存入缓存表
            messageHanding(MessageKeyEnum.QUOTATION_BILL_MSG, messagePushParam);
        }
        XxlJobHelper.log("报价单过期提醒定时任务结束：", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("报价单过期提醒定时任务结束：{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
    }

    private void messageHanding(MessageKeyEnum quotationBillMsg, MessagePushParam messagePushParam) {
        Date now = new Date();
        if (isInSilentPeriod(now)) {
            // 夜间 → 存入缓存表，延迟发送
            Date scheduledPushTime = calculateMorningPushTime(now);
            delayedMessagePushService.saveDelayedMessage(quotationBillMsg, messagePushParam, scheduledPushTime);
        } else {
            // 白天 → 立即推送
            MessagePushUtil.asyncPushMessage(quotationBillMsg, messagePushParam);
        }
    }


    /**
     * 判断给定时间是否在夜间静默时段：22:00（含） ~ 次日 06:00（不含）
     */
    public boolean isInSilentPeriod(Date time) {
        LocalDateTime ldt = DateUtil.date(time).toLocalDateTime();
        int hour = ldt.getHour();
        // 22:00 到 23:59 或 00:00 到 05:59
        return hour >= 22 || hour < 6;
    }

    /**
     * 计算合理的早晨推送时间（避开静默期）
     */
    private Date calculateMorningPushTime(Date now) {
        LocalDateTime nowLdt = DateUtil.date(now).toLocalDateTime();
        LocalDateTime target;

        if (nowLdt.getHour() >= 22) {
            // 22:00 ~ 23:59 → 推送到明天 08:00
            target = nowLdt.toLocalDate().plusDays(1).atTime(8, 0);
        } else {
            // 00:00 ~ 06:59 → 推送到今天 08:00
            target = nowLdt.toLocalDate().atTime(8, 0);
        }

        return Date.from(target.atZone(ZoneId.systemDefault()).toInstant());
    }

    /**
     * 内销订单过期提醒定时任务
     */
    @XxlJob("domesticExpirationReminderJob")
    public void domesticExpirationReminder() {
        XxlJobHelper.log("内销订单过期提醒定时任务开始：", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("内销订单过期提醒定时任务开始：{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        String xxlSuccessResponse = AuthXXLJobMsg.XXL_SUCCESS_RESPONSE;
        List<BizDomesticOrderBase> orderList = domesticOrderBaseService.getBaseMapper().expirationReminder();
        //记录成功任务个数
        Integer totalTasks = orderList.size();
        AtomicReference<Integer> successTasks = new AtomicReference<>(0);
        for (BizDomesticOrderBase i : orderList) {
            Set<Long> toIds = new HashSet<>();
            if (Objects.nonNull(i.getPreparedBy()) && !CommonConstants.SYSTEM_BY.equals(i.getPreparedBy())) {
                toIds.add(i.getPreparedBy());
            }
            if (CollUtil.isEmpty(toIds)) {
                continue;
            }
            MessagePushParam messagePushParam = new MessagePushParam();
            messagePushParam.setToIds(toIds);
            messagePushParam.setOrgId(i.getOrgId());
            messagePushParam.setTenantId(i.getTenantId());
            // 消息模板
            String validityDate = null;
            if (ObjectUtil.isNotNull(i.getValidityPeriod())) {
                validityDate = DateUtil.format(i.getValidityPeriod(), DatePattern.CHINESE_DATE_PATTERN);
            }
            MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{i.getOrderCode(), validityDate});
            messagePushParam.setBodyParam(bodyParam);
            messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(i.getOrderId(), BizSourceBillTypeEnum.DOMESTIC_ORDER, i.getOrderCode(), i.getCreateBy()));
            // 存入缓存表
            messageHanding(MessageKeyEnum.DOMESTIC_BILL_MSG, messagePushParam);
            successTasks.getAndSet(successTasks.get() + 1);
        }
        XxlJobHelper.log("内销订单过期提醒定时任务结束：", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("内销订单过期提醒定时任务结束：{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        //返回XXL-JOB执行备注
        String successMsg = CharSequenceUtil.format(xxlSuccessResponse, totalTasks, successTasks);
        XxlJobHelper.handleSuccess(successMsg);
    }

    /**
     * 出口订单过期提醒定时任务
     */
    @XxlJob("exportExpirationReminderJob")
    public void exportExpirationReminder() {
        XxlJobHelper.log("出口订单过期提醒定时任务开始：", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("出口订单过期提醒定时任务开始：{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        String xxlSuccessResponse = AuthXXLJobMsg.XXL_SUCCESS_RESPONSE;
        List<BizExportOrderBase> orderList = exportOrderBaseService.getBaseMapper().expirationReminder();
        //记录成功任务个数
        Integer totalTasks = orderList.size();
        AtomicReference<Integer> successTasks = new AtomicReference<>(0);
        for (BizExportOrderBase i : orderList) {
            Set<Long> toIds = new HashSet<>();
            if (Objects.nonNull(i.getPreparedBy()) && !CommonConstants.SYSTEM_BY.equals(i.getPreparedBy())) {
                toIds.add(i.getPreparedBy());
            }
            if (CollUtil.isEmpty(toIds)) {
                continue;
            }
            MessagePushParam messagePushParam = new MessagePushParam();
            messagePushParam.setToIds(toIds);
            messagePushParam.setOrgId(i.getOrgId());
            messagePushParam.setTenantId(i.getTenantId());
            // 消息模板
            String validityDate = null;
            if (ObjectUtil.isNotNull(i.getOrderValidityPeriod())) {
                validityDate = DateUtil.format(i.getOrderValidityPeriod(), DatePattern.CHINESE_DATE_PATTERN);
            }
            MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{i.getCode(), validityDate});
            messagePushParam.setBodyParam(bodyParam);
            messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(i.getId(), BizSourceBillTypeEnum.EXPORT_ORDER, i.getCode(), i.getCreateBy()));
            messageHanding(MessageKeyEnum.EXPORT_BILL_MSG, messagePushParam);
            successTasks.getAndSet(successTasks.get() + 1);
        }
        XxlJobHelper.log("出口订单过期提醒定时任务结束：", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("出口订单过期提醒定时任务结束：{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        //返回XXL-JOB执行备注
        String successMsg = CharSequenceUtil.format(xxlSuccessResponse, totalTasks, successTasks);
        XxlJobHelper.handleSuccess(successMsg);
    }


}
