package com.huake.erp.business.controller;

import com.huake.erp.business.service.BizSaleOrderService;
import com.huake.erp.crm.entity.CrmFollowupAction;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.service.CrmFollowupOrderService;
import com.huake.erp.common.tools.util.JHLongUtil;
import org.springframework.transaction.annotation.Transactional;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 销售订单服务类
 *
 * @author heyangyang
 * @since 2023-10-31
 */
@Service
@Slf4j
public class BizSaleOrderCommonService {

    @Resource
    private BizSaleOrderService bizSaleOrderService;

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;

    @Resource
    private CrmFollowupOrderService crmFollowupOrderService;

    /**
     * 订单状态失效后撤销原提交事实并重算客户期限。
     *
     * @param customerId         客户id
     * @param sourceBillTypeEnum 类型
     * @param orderId            订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateCustomerDealStatus(Long customerId, BizSourceBillTypeEnum sourceBillTypeEnum, Long orderId) {
        if (!JHLongUtil.isNotNullOrZero(customerId)) {
            return;
        }
        log.info("订单类型:{}, 触发判断客户是否需要调整客户id:{} 的成交状态,订单id：{}", sourceBillTypeEnum.getDesc(),
                customerId, orderId);

        // 先失效本次下单依据，再按剩余有效订单决定是否切换全客户的期限规则。
        CrmFollowupAction order = crmFollowupOrderService.invalidateOrderFact(customerId, orderId, sourceBillTypeEnum.getValue());
        if (order == null) {
            return;
        }
        boolean dealStatusChanged = bizSaleOrderService.countSaleOrder(customerId) == 0
                && crmCustomerBaseService.updateCustomerNotClosedStatus(customerId);
        crmFollowupOrderService.recalculateInvalidatedOrder(order, dealStatusChanged);
    }
}
