package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.dao.BizEcommerceOutboundBaseMapper;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.entity.BizEcommerceOrderProduct;
import com.huake.erp.business.entity.BizEcommerceOrderProductSku;
import com.huake.erp.business.entity.BizEcommerceOutboundBase;
import com.huake.erp.business.entity.BizEcommerceOutboundProduct;
import com.huake.erp.business.entity.BizEcommerceOutboundProductSku;
import com.huake.erp.business.entity.BizEcommerceOutboundTransport;
import com.huake.erp.business.enums.BizEcommerceOrderTypeEnum;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.wms.enums.WmsOutboundStatusEnum;
import com.huake.erp.wms.service.WmsOrderTraceService;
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

/**
 * 电商出库单生成服务
 *
 * @author 杨海生
 * @since 2026-04-22
 */
@Service
public class BizEcommerceOutboundGenerateService {

    @Resource
    private BizEcommerceOutboundBaseMapper bizEcommerceOutboundBaseMapper;
    @Resource
    private BizEcommerceOutboundProductService bizEcommerceOutboundProductService;
    @Resource
    private BizEcommerceOutboundProductSkuService bizEcommerceOutboundProductSkuService;
    @Resource
    private BizEcommerceOutboundTransportService bizEcommerceOutboundTransportService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 根据电商订单生成电商出库单
     *
     * @param orderBase 订单主表
     * @param products  订单产品
     * @param skuList   订单SKU
     * @return 电商出库单主表
     */
    @Transactional(rollbackFor = Exception.class)
    public BizEcommerceOutboundBase generate(BizEcommerceOrderBase orderBase,
                                             List<BizEcommerceOrderProduct> products,
                                             List<BizEcommerceOrderProductSku> skuList) {
        if (Objects.isNull(orderBase) || !JHLongUtil.isNotNullOrZero(orderBase.getOrderId())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (CollUtil.isEmpty(products) || CollUtil.isEmpty(skuList)) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
        }

        BizSourceBillTypeEnum sourceBillType = getOrderBillType(orderBase.getOrderType());
        BizEcommerceOutboundBase dbOutboundBase = bizEcommerceOutboundBaseMapper.selectOne(new LambdaQueryWrapper<BizEcommerceOutboundBase>()
                .eq(BizEcommerceOutboundBase::getSourceBillId, orderBase.getOrderId())
                .eq(BizEcommerceOutboundBase::getSourceBillType, sourceBillType.getValue())
                .eq(BizEcommerceOutboundBase::getDeleteFlag, 0)
                .orderByDesc(BizEcommerceOutboundBase::getCreateTime, BizEcommerceOutboundBase::getBillId)
                .last("limit 1"));
        if (Objects.nonNull(dbOutboundBase)) {
            return dbOutboundBase;
        }

        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Locale locale = UserLocaleContextHolder.getLocale();

        BizEcommerceOutboundBase outboundBase = new BizEcommerceOutboundBase();
        outboundBase.setBillId(IdWorker.getId());
        outboundBase.setBillCode(generateBillCode(outboundBase.getBillId(), simpleUser));
        outboundBase.setBillDate(new Date());
        outboundBase.setBillStatus(WmsOutboundStatusEnum.UN_OUTBOUND.getValue());
        outboundBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        outboundBase.setPreparedBy(CommonConstants.SYSTEM_BY);
        outboundBase.setPreparedName(i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale));
        outboundBase.setSourcePreparedBy(orderBase.getPreparedBy());
        outboundBase.setSourcePreparedName(orderBase.getPreparedName());
        outboundBase.setSourceBillType(sourceBillType.getValue());
        outboundBase.setSourceBillTypeName(sourceBillType.getDesc());
        outboundBase.setSourceBillId(orderBase.getOrderId());
        outboundBase.setSourceBillCode(orderBase.getOrderCode());
        outboundBase.setCustomerId(orderBase.getCustomerId());
        outboundBase.setCustomerName(orderBase.getCustomerName());
        outboundBase.setCustomerUserId(orderBase.getCustomerUserId());
        outboundBase.setCustomerUser(orderBase.getCustomerUser());
        outboundBase.setCustomerNumber(orderBase.getCustomerNumber());
        outboundBase.setReceiptStatus(orderBase.getReceiptStatus());
        outboundBase.setRemark(orderBase.getRemark());
        outboundBase.setAddressLabelId(orderBase.getAddressLabelId());
        outboundBase.setAddressLabel(orderBase.getAddressLabel());
        outboundBase.setCountryId(orderBase.getCountryId());
        outboundBase.setCountryName(orderBase.getCountryName());
        outboundBase.setProvinceId(orderBase.getProvinceId());
        outboundBase.setProvinceName(orderBase.getProvinceName());
        outboundBase.setCityId(orderBase.getCityId());
        outboundBase.setCityName(orderBase.getCityName());
        outboundBase.setDetailAddress(orderBase.getDetailAddress());
        outboundBase.setOrgId(orderBase.getOrgId());
        bizEcommerceOutboundBaseMapper.insert(outboundBase);

        List<BizEcommerceOutboundProduct> outboundProducts = new ArrayList<>(products.size());
        Map<Long, List<BizEcommerceOrderProductSku>> skuMap = skuList.stream()
                .collect(Collectors.groupingBy(BizEcommerceOrderProductSku::getSpuSnapshotId));
        List<BizEcommerceOutboundProductSku> outboundSkuList = new ArrayList<>(skuList.size());
        int productSort = 1;
        for (BizEcommerceOrderProduct product : products) {
            BizEcommerceOutboundProduct outboundProduct = new BizEcommerceOutboundProduct();
            outboundProduct.setId(IdWorker.getId());
            outboundProduct.setOutboundId(outboundBase.getBillId());
            outboundProduct.setSpuSnapshotId(product.getSpuSnapshotId());
            outboundProduct.setOrderQuantity(defaultBigDecimal(product.getCount()));
            outboundProduct.setRemark(product.getRemark());
            outboundProduct.setSort(productSort++);
            outboundProducts.add(outboundProduct);

            List<BizEcommerceOrderProductSku> productSkuList = skuMap.getOrDefault(product.getSpuSnapshotId(), new ArrayList<>());
            int skuSort = 1;
            for (BizEcommerceOrderProductSku sku : productSkuList) {
                BizEcommerceOutboundProductSku outboundSku = new BizEcommerceOutboundProductSku();
                outboundSku.setId(IdWorker.getId());
                outboundSku.setOutboundId(outboundBase.getBillId());
                outboundSku.setOutboundProductId(outboundProduct.getId());
                outboundSku.setSpuSnapshotId(sku.getSpuSnapshotId());
                outboundSku.setSkuSnapshotId(sku.getSkuSnapshotId());
                outboundSku.setStockType(sku.getStockType());
                outboundSku.setSkuQuantity(defaultBigDecimal(sku.getSkuQuantity()));
                outboundSku.setSort(skuSort++);
                outboundSkuList.add(outboundSku);
            }
        }
        bizEcommerceOutboundProductService.saveBatchIfPresent(outboundProducts);
        bizEcommerceOutboundProductSkuService.saveBatchIfPresent(outboundSkuList);
        bizEcommerceOutboundTransportService.saveBatchIfPresent(buildTransportList(outboundBase.getBillId(), orderBase));

        orderTraceService.insert(BizSourceBillTypeEnum.ECOMMERCE_OUTBOUND_SHEET,
                outboundBase.getBillId(), outboundBase.getBillCode(), orderBase.getOrderId());
        return outboundBase;
    }

    private List<BizEcommerceOutboundTransport> buildTransportList(Long outboundId, BizEcommerceOrderBase orderBase) {
        if (Objects.isNull(orderBase)) {
            return new ArrayList<>();
        }
        boolean hasTransport = CharSequenceUtil.isNotBlank(orderBase.getLogisticsTrackingNo())
                || CharSequenceUtil.isNotBlank(orderBase.getLogisticsCarrier())
                || Objects.nonNull(orderBase.getParcelCount())
                || Objects.nonNull(orderBase.getFreight())
                || CharSequenceUtil.isNotBlank(orderBase.getLogisticsRemark());
        if (!hasTransport) {
            return new ArrayList<>();
        }
        BizEcommerceOutboundTransport transport = new BizEcommerceOutboundTransport();
        transport.setId(IdWorker.getId());
        transport.setOutboundId(outboundId);
        transport.setTrackingNumber(orderBase.getLogisticsTrackingNo());
        transport.setCarrierName(orderBase.getLogisticsCarrier());
        transport.setParcelCount(orderBase.getParcelCount());
        transport.setCurrencyId(orderBase.getCurrencyId());
        transport.setCurrencyName(orderBase.getCurrencyName());
        transport.setFreight(orderBase.getFreight());
        transport.setRemark(orderBase.getLogisticsRemark());
        transport.setSort(1);
        return List.of(transport);
    }

    private String generateBillCode(Long billId, SimpleUserInfo simpleUser) {
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.ECOMMERCE_OUTBOUND_SHEET,
                BizSourceBillTypeEnum.ECOMMERCE_OUTBOUND_SHEET, billId, null, simpleUser.getOrgId(), simpleUser.getTenantId());
        return codeRuleBillService.getCodeAndValidRepeat(paramVo);
    }

    private BizSourceBillTypeEnum getOrderBillType(Integer orderType) {
        BizEcommerceOrderTypeEnum orderTypeEnum = BizEcommerceOrderTypeEnum.getByValue(orderType);
        if (Objects.isNull(orderTypeEnum)) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
        }
        return orderTypeEnum.getBillTypeEnum();
    }

    private BigDecimal defaultBigDecimal(BigDecimal value) {
        return Objects.nonNull(value) ? value : BigDecimal.ZERO;
    }
}
