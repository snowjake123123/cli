package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.dao.BizEcommerceOrderBaseMapper;
import com.huake.erp.business.dao.BizEcommerceOutboundBaseMapper;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.entity.BizEcommerceOutboundBase;
import com.huake.erp.business.enums.BizEcommerceOrderTypeEnum;
import com.huake.erp.business.enums.BizOrderOutboundStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizReceiptStatusEnum;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.enums.WmsOutboundStatusEnum;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 电商订单状态刷新服务
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Service
public class BizEcommerceOrderStatusRefreshService {

    @Resource
    private BizEcommerceOrderBaseMapper bizEcommerceOrderBaseMapper;
    @Resource
    private BizEcommerceOutboundBaseMapper bizEcommerceOutboundBaseMapper;

    /**
     * 按订单刷新电商订单状态
     *
     * @param orderId 订单id
     */
    public void refreshByOrderId(Long orderId) {
        if (!JHLongUtil.isNotNullOrZero(orderId)) {
            return;
        }
        BizEcommerceOrderBase orderBase = bizEcommerceOrderBaseMapper.selectById(orderId);
        if (Objects.isNull(orderBase)) {
            return;
        }
        refreshOrderStatus(orderBase);
    }

    /**
     * 按电商出库单回写订单状态
     *
     * @param outboundBase 电商出库单
     */
    public void refreshByOutbound(BizEcommerceOutboundBase outboundBase) {
        if (Objects.isNull(outboundBase) || !isEcommerceOrderSource(outboundBase.getSourceBillType())) {
            return;
        }
        refreshByOrderId(outboundBase.getSourceBillId());
    }

    /**
     * 兼容旧WMS出库单回写电商订单状态
     *
     * @param outboundBase WMS出库单
     */
    public void refreshByOutbound(WmsOutboundDeliveryBase outboundBase) {
        if (Objects.isNull(outboundBase) || !isEcommerceOrderSource(outboundBase.getSourceBillType())) {
            return;
        }
        refreshByOrderId(outboundBase.getSourceBillId());
    }

    /**
     * 统一刷新订单出库状态、完结状态
     *
     * @param orderBase 订单主表
     */
    private void refreshOrderStatus(BizEcommerceOrderBase orderBase) {
        BizSourceBillTypeEnum orderBillType = getOrderBillType(orderBase.getOrderType());
        if (Objects.isNull(orderBillType)) {
            return;
        }
        List<BizEcommerceOutboundBase> outboundList = bizEcommerceOutboundBaseMapper.selectList(new LambdaQueryWrapper<BizEcommerceOutboundBase>()
                .eq(BizEcommerceOutboundBase::getSourceBillId, orderBase.getOrderId())
                .eq(BizEcommerceOutboundBase::getSourceBillType, orderBillType.getValue())
                .eq(BizEcommerceOutboundBase::getDeleteFlag, 0)
                .orderByDesc(BizEcommerceOutboundBase::getCreateTime, BizEcommerceOutboundBase::getBillId));
        BizEcommerceOutboundBase latestOutbound = CollUtil.isEmpty(outboundList) ? null : outboundList.get(0);
        Integer outboundStatus = getOutboundStatus(outboundList);
        Integer orderStatus = getOrderStatus(orderBase, latestOutbound, outboundStatus);

        bizEcommerceOrderBaseMapper.update(null, new LambdaUpdateWrapper<BizEcommerceOrderBase>()
                .set(BizEcommerceOrderBase::getOutboundStatus, outboundStatus)
                .set(BizEcommerceOrderBase::getOrderStatus, orderStatus)
                .set(BizEcommerceOrderBase::getOutboundBillId, Objects.nonNull(latestOutbound) ? latestOutbound.getBillId() : null)
                .set(BizEcommerceOrderBase::getOutboundBillCode, Objects.nonNull(latestOutbound) ? latestOutbound.getBillCode() : null)
                .eq(BizEcommerceOrderBase::getOrderId, orderBase.getOrderId()));
    }

    /**
     * 计算订单出库状态
     *
     * @param outboundList 电商出库单列表
     * @return 出库状态
     */
    private Integer getOutboundStatus(List<BizEcommerceOutboundBase> outboundList) {
        if (CollUtil.isEmpty(outboundList)) {
            return BizOrderOutboundStatusEnum.UN_OUTBOUND.getValue();
        }
        // 电商订单当前只会生成未出库/已出库两种订单级状态，保留部分出库值域兼容后续扩展。
        boolean hasAllOutbound = outboundList.stream()
                .anyMatch(item -> Objects.equals(item.getBillStatus(), WmsOutboundStatusEnum.ALL_OUTBOUND.getValue()));
        if (hasAllOutbound) {
            return BizOrderOutboundStatusEnum.ALL_OUTBOUND.getValue();
        }
        return BizOrderOutboundStatusEnum.UN_OUTBOUND.getValue();
    }

    /**
     * 计算订单单据状态
     *
     * @param orderBase      订单主表
     * @param latestOutbound 最新电商出库单
     * @param outboundStatus 出库状态
     * @return 单据状态
     */
    private Integer getOrderStatus(BizEcommerceOrderBase orderBase,
                                   BizEcommerceOutboundBase latestOutbound,
                                   Integer outboundStatus) {
        if (Objects.equals(outboundStatus, BizOrderOutboundStatusEnum.ALL_OUTBOUND.getValue())
                && Objects.equals(orderBase.getReceiptStatus(), BizReceiptStatusEnum.RECEIPTED.getValue())) {
            return BizOrderStatusEnum.COMPLETED.getValue();
        }
        if (Objects.nonNull(latestOutbound) || Objects.nonNull(orderBase.getSubmitDate())) {
            return BizOrderStatusEnum.EXECUTE.getValue();
        }
        return BizOrderStatusEnum.UN_COMPLETED.getValue();
    }

    /**
     * 是否电商订单来源
     *
     * @param sourceBillType 源单类型
     * @return 是否电商订单
     */
    private boolean isEcommerceOrderSource(Integer sourceBillType) {
        return Objects.equals(sourceBillType, BizSourceBillTypeEnum.ONLINE_ORDER.getValue())
                || Objects.equals(sourceBillType, BizSourceBillTypeEnum.CROSS_BORDER_ORDER.getValue());
    }

    /**
     * 电商订单类型映射
     *
     * @param orderType 订单类型
     * @return 源单类型
     */
    private BizSourceBillTypeEnum getOrderBillType(Integer orderType) {
        BizEcommerceOrderTypeEnum orderTypeEnum = BizEcommerceOrderTypeEnum.getByValue(orderType);
        if (Objects.isNull(orderTypeEnum)) {
            return null;
        }
        return orderTypeEnum.getBillTypeEnum();
    }
}
