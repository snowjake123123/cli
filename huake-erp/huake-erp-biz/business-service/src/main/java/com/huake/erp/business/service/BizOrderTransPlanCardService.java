package com.huake.erp.business.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizOrderTransPlanCardMapper;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 订单运输方案 服务实现类
 *
 * @author heyangyang
 * @since 2023-05-23
 */
@Service
public class BizOrderTransPlanCardService extends ServiceImpl<BizOrderTransPlanCardMapper, BizOrderTransPlanCard> {


    /**
     * 禁用运输方案修改信息
     *
     * @param orderIdList 订单id集合
     * @param billType    订单类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void disableTransEditInfo(List<Long> orderIdList, Integer billType) {
        LambdaUpdateWrapper<BizOrderTransPlanCard> updateWrapper = new LambdaUpdateWrapper<BizOrderTransPlanCard>()
                .in(BizOrderTransPlanCard::getBillId, orderIdList)
                .eq(BizOrderTransPlanCard::getBillType, billType)
                .set(BizOrderTransPlanCard::getIsSaleOrderModifiable, false);
        update(updateWrapper);
    }

    /**
     * 启用运输方案修改信息
     *
     * @param orderIdList 订单id集合
     * @param billType    订单类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void enableTransEditInfo(List<Long> orderIdList, Integer billType) {
        LambdaUpdateWrapper<BizOrderTransPlanCard> updateWrapper = new LambdaUpdateWrapper<BizOrderTransPlanCard>()
                .in(BizOrderTransPlanCard::getBillId, orderIdList)
                .eq(BizOrderTransPlanCard::getBillType, billType)
                .set(BizOrderTransPlanCard::getIsSaleOrderModifiable, true);
        update(updateWrapper);
    }

}
