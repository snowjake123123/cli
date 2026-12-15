package com.huake.erp.job.jobhandler.crm;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizSaleQuotationSheetBase;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizSaleQuotationSheetService;
import com.huake.erp.business.service.currency.BaseCurrencyFreezeService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 订单过期自动作废定时任务
 *
 * @author jiangzc
 * @since 2023-03-13
 */
@Slf4j
@Component
public class OrderExpireJob {

    @Resource
    private BizDomesticOrderBaseService baseService;
    @Resource
    private BizSaleQuotationSheetService quotationSheetService;

    @Resource
    private BizExportOrderBaseService exportOrderBaseService;

    @Resource
    private BaseCurrencyFreezeService baseCurrencyFreezeService;

    /**
     * 销售订单过期自动作废定时任务
     */
    @XxlJob("orderExpireJobHandler")
    public void orderExpire() {
        XxlJobHelper.log("订单过期自动作废定时任务",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("内销订单过期自动作废定时任务{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        // 获取过期的订单数
        List<BizDomesticOrderBase> expireOrders = baseService.getBaseMapper().expirationOrders();
        if (CollUtil.isNotEmpty(expireOrders)) {
            // GGXM-2285：跳过本位币切换冻结组织的单据（作废写订单状态与重算表，
            // 与切换重算并发交叉；单据仍过期，冻结解除后下轮自然处理）
            List<Long> ids = expireOrders.stream()
                    .filter(o -> !baseCurrencyFreezeService.isFrozen(o.getOrgId()))
                    .map(BizDomesticOrderBase::getOrderId).toList();
            if (CollUtil.isNotEmpty(ids)) {
                baseService.getBaseMapper().expirationCancel(ids);
            }
        }

        log.info("出口订单过期自动作废定时任务{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        List<BizExportOrderBase> orderList = exportOrderBaseService.getBaseMapper().expirationOrders();
        if (CollUtil.isNotEmpty(orderList)) {
            List<Long> exportIds = orderList.stream()
                    .filter(o -> !baseCurrencyFreezeService.isFrozen(o.getOrgId()))
                    .map(BizExportOrderBase::getId).toList();
            if (CollUtil.isNotEmpty(exportIds)) {
                exportOrderBaseService.getBaseMapper().expirationCancel(exportIds);
            }
        }

        log.info("销售报价单过期自动作废定时任务{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        // 获取过期的销售报价单
        List<BizSaleQuotationSheetBase> quotationSheets = quotationSheetService.getBaseMapper().expirationOrders();
        if (CollUtil.isNotEmpty(quotationSheets)) {
            List<Long> quotationSheetIds = quotationSheets.stream()
                    .filter(o -> !baseCurrencyFreezeService.isFrozen(o.getOrgId()))
                    .map(BizSaleQuotationSheetBase::getQuotationId).toList();
            if (CollUtil.isNotEmpty(quotationSheetIds)) {
                quotationSheetService.getBaseMapper().expirationCancel(quotationSheetIds);
            }
        }
    }

}
