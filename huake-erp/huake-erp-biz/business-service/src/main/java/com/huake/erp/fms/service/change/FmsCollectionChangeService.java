package com.huake.erp.fms.service.change;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.util.OriginalCustomerIdUtil;
import com.huake.erp.business.vo.req.change.BizSaleChangeReqVo;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.fms.dao.FmsCollectionClaimMapper;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.service.FmsCollectionClaimRelateService;
import com.huake.erp.fms.service.cancel.FmsForeignExchangeToBillCancelService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.workbenches.entity.StatTimeOrderCollection;
import com.huake.erp.workbenches.service.StatTimeOrderCollectionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Slf4j
public class FmsCollectionChangeService extends ServiceImpl<FmsCollectionClaimMapper, FmsCollectionClaim> {
    @Resource
    private FmsCollectionClaimRelateService fmsCollectionClaimRelateService;
    @Resource
    private FmsForeignExchangeToBillCancelService fmsForeignExchangeToBillCancelService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private StatTimeOrderCollectionService statTimeOrderCollectionService;

    /**
     * 收款认领单冻结
     *
     * @param saleOrderId     销售单id
     * @param sourceOrderType 来源单据类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrder(Long saleOrderId, Integer sourceOrderType) {
        log.info("fmsCollectionChangeService::freezeOrderWithBackward... saleOrderId = {}, sourceOrderType = {}",
                saleOrderId, sourceOrderType);
        // 更新收款认领单冻结中
        baseMapper.updateOrderFreezeStatusBySaleId(saleOrderId, NumberConstants.ONE);
        // 更新收款认领单关联订单冻结中
        fmsCollectionClaimRelateService.getBaseMapper().updateFreezeStatusBySaleId(saleOrderId, NumberConstants.ONE);

        // 外汇到账单冻结
        fmsForeignExchangeToBillCancelService.freezeOrderWithBackward(saleOrderId, sourceOrderType);
    }

    /**
     * 收款认领单解冻
     *
     * @param saleOrderId     销售单id
     * @param sourceOrderType 来源单据类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrder(Long saleOrderId, Integer sourceOrderType) {
        log.info("fmsCollectionChangeService::unFreezeOrderWithBackward... saleOrderId = {}, sourceOrderType = {}",
                saleOrderId, sourceOrderType);
        // 更新收款认领单关联订单解冻
        fmsCollectionClaimRelateService.getBaseMapper().updateFreezeStatusBySaleId(saleOrderId, NumberConstants.ZERO);
        List<FmsCollectionClaimRelate> relates = fmsCollectionClaimRelateService.getBaseMapper().getRelateOrderBySaleId(saleOrderId);
        if (CollUtil.isNotEmpty(relates)) {
            List<Long> orderIds = relates.stream().map(FmsCollectionClaimRelate::getOrderId).collect(Collectors.toList());
            List<FmsCollectionClaimRelate> allRelateList = fmsCollectionClaimRelateService
                    .list(new LambdaQueryWrapper<FmsCollectionClaimRelate>()
                            .in(FmsCollectionClaimRelate::getOrderId, orderIds));
            Map<Long, List<FmsCollectionClaimRelate>> claimMap = allRelateList.stream()
                    .collect(Collectors.groupingBy(FmsCollectionClaimRelate::getOrderId));
            List<Long> updatedOrders = new ArrayList<>();
            claimMap.forEach((k, v) -> {
                // 判断是否解冻,关联订单全部解冻，则主单据解冻
                if (v.stream().allMatch(e -> Boolean.FALSE.equals(e.getOrderFreezeStatus()))) {
                    updatedOrders.add(k);
                }
            });
            if (CollUtil.isNotEmpty(updatedOrders)) {
                update(new LambdaUpdateWrapper<FmsCollectionClaim>()
                        .set(FmsCollectionClaim::getOrderFreezeStatus, NumberConstants.ZERO)
                        .in(FmsCollectionClaim::getOrderId, updatedOrders));
            }
        }

        // 外汇到账单解冻
        fmsForeignExchangeToBillCancelService.unFreezeOrder(saleOrderId, sourceOrderType);
    }

    /**
     * 订单变更：收款认领单、外汇到账单、】收款单变更
     *
     * @param reqVo    订单变更参数
     * @param pushList 消息推送参数
     * @param param    订单变更参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void changeOrder(BizSaleChangeReqVo reqVo,
                            List<MessagePushParamVo> pushList,
                            BizOrderChangeParamVo param) {
        List<FmsCollectionClaimRelate> relates = fmsCollectionClaimRelateService.list(new LambdaQueryWrapper<FmsCollectionClaimRelate>()
                .eq(FmsCollectionClaimRelate::getRelatedOrderId, reqVo.getSaleOrderId()));
        if (CollUtil.isEmpty(relates)) {
            return;
        }
        List<Long> ids = relates.stream().map(FmsCollectionClaimRelate::getOrderId).toList();
        BigDecimal orderAmount;
        Long currencyId;
        String currencyName;
        Long sourceOrderCreateBy;
        String sourceOrderCreateName;
        String countryName;
        Long customerId;
        String customerName;
        Date sourceOrderDate;
        Long deptId;
        String deptName;
        if (Objects.equals(reqVo.getSaleOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            countryName = null;
            BizSaleChangeReqVo.DomesticChangeReqVo domesticChangeReqVo = reqVo.getDomesticChangeReqVo();
            BizDomesticOrderBase orderBase = domesticChangeReqVo.getDomesticOrderBase();
            orderAmount = orderBase.getTotalOrderAmount();
            currencyId = orderBase.getCurrencyTypeId();
            currencyName = orderBase.getCurrencyType();
            sourceOrderCreateBy = orderBase.getPreparedBy();
            sourceOrderCreateName = orderBase.getPreparedName();
            customerId = orderBase.getCustomerId();
            customerName = orderBase.getCustomerName();
            sourceOrderDate = orderBase.getOrderDate();
            deptId = orderBase.getSaleDepartmentId();
            deptName = orderBase.getSaleDepartment();
        } else {
            BizSaleChangeReqVo.ExportChangeReqVo exportChangeReqVo = reqVo.getExportChangeReqVo();
            BizExportOrderBase orderBase = exportChangeReqVo.getExportOrderBase();
            orderAmount = orderBase.getTotalOrderAmount();
            currencyId = orderBase.getCurrencyId();
            currencyName = orderBase.getCurrencyName();
            sourceOrderCreateBy = orderBase.getPreparedBy();
            sourceOrderCreateName = orderBase.getPreparedName();
            countryName = orderBase.getCustomerCountryName();
            customerId = orderBase.getCustomerId();
            customerName = orderBase.getCustomerName();
            sourceOrderDate = orderBase.getDocumentDate();
            deptId = orderBase.getDeptId();
            deptName = orderBase.getDeptName();
        }
        relates.forEach(e -> {
            BigDecimal changeAmount = AmountUtil.subtract(orderAmount, e.getOrderAmount());
            e.setOrderAmount(orderAmount);
            e.setUnreceivedAmount(AmountUtil.addSevenPlaces(e.getUnreceivedAmount(), changeAmount));
            e.setCurrencyId(currencyId);
            e.setCurrencyName(currencyName);
            e.setSourceOrderCreateBy(sourceOrderCreateBy);
            e.setSourceOrderCreateName(sourceOrderCreateName);
            if (CharSequenceUtil.isNotBlank(countryName)) {
                e.setCountryName(countryName);
            }
            e.setCustomerId(customerId);
            OriginalCustomerIdUtil.setOriginalCustomerId(e, FmsCollectionClaimRelate::getOriginalCustomerId,
                    FmsCollectionClaimRelate::getCustomerId, FmsCollectionClaimRelate::setOriginalCustomerId);
            e.setCustomerName(customerName);
            e.setSourceOrderDate(sourceOrderDate);
        });
        boolean update = fmsCollectionClaimRelateService.updateBatchById(relates);
        if (update) {
            // 推送消息
            List<FmsCollectionClaim> claims = listByIds(ids);
            if (CollUtil.isNotEmpty(claims)) {
                Map<Integer, List<FmsCollectionClaim>> map = claims.stream().collect(Collectors.groupingBy(FmsCollectionClaim::getOrderType));
                Locale locale = UserLocaleContextHolder.getLocale();
                String changeSourceBillType = i18nConverter.convertConstant(param.getSourceOrderType(), locale);
                map.forEach((k, v) -> {
                    String billType = i18nConverter.convertConstant(k, locale);
                    buildMsgList(pushList, v, MessageKeyEnum.ORDER_CHANGE_MSG, k, billType, param, changeSourceBillType);
                });
            }
        }
        //收款认领统计表
        statTimeOrderCollectionService.update(new LambdaUpdateWrapper<StatTimeOrderCollection>()
                .set(StatTimeOrderCollection::getCurrencyName, currencyName)
                .set(StatTimeOrderCollection::getSaleOrderCreateBy, sourceOrderCreateBy)
                .set(StatTimeOrderCollection::getSaleOrderCreateName, sourceOrderCreateName)
                .set(CharSequenceUtil.isNotBlank(countryName), StatTimeOrderCollection::getCountryName, countryName)
                .set(StatTimeOrderCollection::getSaleOrderCustomerName, customerName)
                .set(StatTimeOrderCollection::getDeptName, deptName)
                .set(StatTimeOrderCollection::getDeptId, deptId)
                .eq(StatTimeOrderCollection::getSaleOrderId, reqVo.getSaleOrderId()));
    }

    private void buildMsgList(List<MessagePushParamVo> pushList,
                              List<FmsCollectionClaim> claims,
                              MessageKeyEnum messageKeyEnum,
                              Integer billTypeValue,
                              String billType,
                              BizOrderChangeParamVo param,
                              String changeSourceBillType) {
        Map<Long, List<FmsCollectionClaim>> userOrderMap = claims.stream()
                .collect(Collectors.groupingBy(FmsCollectionClaim::getCreateBy));
        userOrderMap.forEach((userId, orders) -> {
            String joined = CollUtil.join(orders.stream()
                    .map(FmsCollectionClaim::getOrderCode).toList(), StrPool.COMMA);
            Object[] contentParams = {param.getPreparedName(), changeSourceBillType, param.getSourceOrderCode(), billType,
                    joined};
            MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
            MessagePushParam pushParam = new MessagePushParam(CollUtil.toList(userId));
            pushParam.setBodyParam(bodyParam);
            List<MessageJumpParamVo> messageJumpParamVos = new ArrayList<>();
            messageJumpParamVos.add(new MessageJumpParamVo(param.getSourceOrderId(),
                    param.getSourceOrderType(), param.getSourceOrderCode(), param.getPreparedBy()));
            orders.forEach(o -> messageJumpParamVos.add(new MessageJumpParamVo(o.getOrderId(),
                    billTypeValue, o.getOrderCode(), o.getCreateBy())));
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            pushList.add(new MessagePushParamVo(messageKeyEnum, pushParam));
        });
    }
}
