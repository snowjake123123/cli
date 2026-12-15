package com.huake.erp.business.service;

import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.PurchaseTypeEnum;
import com.huake.erp.business.vo.req.BizPurchaseOrderBaseVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderRespVo;
import com.huake.erp.business.vo.resp.GeneratedDownstreamOrderRespVo;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 静默生成采购订单。
 *
 * @author sunxk
 * @since 2026-08-25
 */
@Service
@Slf4j
public class BizPurchaseDownstreamGenerateService {

    @Resource
    private BizPurchaseDownstreamGenerateService selfService;
    @Resource
    private BizDownstreamGenerateSupportService supportService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizPurchaseQueryService purchaseQueryService;

    /**
     * 校验生产订单是否允许生成采购订单。
     */
    public ErrorCodeModel validateProduction(Long sourceId) {
        return supportService.validateForTarget(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(), sourceId,
                BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
    }

    /**
     * 校验委外订单是否允许生成采购订单。
     */
    public ErrorCodeModel validateOutsourcing(Long sourceId) {
        return supportService.validateForTarget(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), sourceId,
                BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
    }

    /**
     * 返回委外订单生成采购订单的前置校验结果。
     */
    public BaseResult<Boolean> checkFromOutsourcing(Long sourceId) {
        return toCheckResult(validateOutsourcing(sourceId));
    }

    /**
     * 返回生产订单生成采购订单的前置校验结果。
     */
    public BaseResult<Boolean> checkFromProduction(Long sourceId) {
        return toCheckResult(validateProduction(sourceId));
    }

    /**
     * 静默生成生产订单对应的采购订单。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<Long>> generateFromProduction(Long sourceId) {
        return selfService.generateWithLock(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(), sourceId);
    }

    /**
     * 静默生成委外订单对应的采购订单。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<Long>> generateFromOutsourcing(Long sourceId) {
        return selfService.generateWithLock(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), sourceId);
    }

    public BaseResult<List<Long>> generateWithLock(Integer sourceType, Long sourceId) {
        String redisLockKey = RedisLockKeyEnum.BIZ_DOWNSTREAM_GENERATE.getRealKey(sourceType, sourceId,
                BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        if (!RedissonUtil.tryLock(redisLockKey, RedisLockKeyEnum.BIZ_DOWNSTREAM_GENERATE.getWaitTime(),
                RedisLockKeyEnum.BIZ_DOWNSTREAM_GENERATE.getLeaseTime())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_ORDER_LOCK);
        }
        try {
            return selfService.generate(sourceType, sourceId);
        } finally {
            RedissonUtil.unlock(redisLockKey);
        }
    }

    public BaseResult<List<Long>> generate(Integer sourceType, Long sourceId) {
        log.info("[采购下游生成] 开始，源单类型={}, 源单ID={}", sourceType, sourceId);
        BaseResult<BizDownstreamGenerateContext> contextResult = BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET
                .getValue().equals(sourceType)
                ? supportService.prepareProductionPurchase(sourceId)
                : supportService.prepareOutsourcingPurchase(sourceId);
        if (!contextResult.isSuccess()) {
            log.warn("[采购下游生成] 源单校验失败，源单类型={}, 源单ID={}, 错误码={}",
                    sourceType, sourceId, contextResult.getCode());
            return BaseResult.ofFail(contextResult.errorCode());
        }
        BizDownstreamGenerateContext context = contextResult.getData();
        if (context.getMaterialGroups().isEmpty()) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_DOWNSTREAM_MATERIAL_NOT_EXISTS);
        }
        List<Long> result = new ArrayList<>();
        for (Map.Entry<Long, List<BizDownstreamMaterialData>> entry : context.getMaterialGroups().entrySet()) {
            result.add(selfService.createMaterialOne(context.getSource(), entry.getKey(), entry.getValue()).getBillId());
        }
        log.info("[采购下游生成] 完成，源单ID={}，生成单据数={}", sourceId, result.size());
        return BaseResult.ofSuccess(result);
    }

    private BaseResult<Boolean> toCheckResult(ErrorCodeModel error) {
        return error == null ? BaseResult.ofSuccess(Boolean.TRUE) : BaseResult.ofFail(error);
    }

    public GeneratedDownstreamOrderRespVo createMaterialOne(BizDownstreamSourceData source, Long supplierId,
                                                            List<BizDownstreamMaterialData> materials) {
        PdSkuPageVo supplier = supportService.supplier(supplierId, source, materials);
        List<BizPurchaseOrderProduct> products = materials.stream().map(supportService::toPurchaseProduct).toList();
        return createPurchaseOne(source, supplierId, supplier, products);
    }

    public GeneratedDownstreamOrderRespVo createPurchaseOne(BizDownstreamSourceData source, Long supplierId,
                                                            PdSkuPageVo supplier,
                                                            List<BizPurchaseOrderProduct> products) {
        BizPurchaseOrderBaseVo base = new BizPurchaseOrderBaseVo();
        base.setSupplierId(supplierId);
        base.setSupplierCode(supplier.getSupplierCode());
        base.setSupplierName(supplier.getSupplierName());
        base.setOrderDate(new Date());
        base.setPurchaseType(PurchaseTypeEnum.INVENTORY.getVal());
        base.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        base.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        base.setPreparedBy(CommonConstants.SYSTEM_BY);
        base.setPreparedName(null);
        base.setSourceOrderId(source.getId());
        base.setSourceOrderCode(source.getCode());
        base.setSourceOrderType(source.getType());
        BizPurchaseOrderVo request = new BizPurchaseOrderVo();
        request.setIsTemp(Boolean.TRUE);
        request.setPurchaseBaseVo(base);
        request.setPurchaseProductList(products);
        BaseResult<Long> saveResult = purchaseOrderService.save(request);
        if (!saveResult.isSuccess()) {
            throw new ServiceException(saveResult.errorCode());
        }
        Long id = saveResult.getData();
        if (!JHLongUtil.isNotNullOrZero(id)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_PARAM_EXCEPTION);
        }
        BaseResult<BizPurchaseOrderRespVo> detailResult = purchaseQueryService.findById(id);
        if (!detailResult.isSuccess() || detailResult.getData() == null) {
            throw new ServiceException(detailResult.errorCode());
        }
        BizPurchaseOrderRespVo detail = detailResult.getData();
        GeneratedDownstreamOrderRespVo result = new GeneratedDownstreamOrderRespVo();
        result.setBillType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        result.setBillId(id);
        result.setBillCode(detail.getOrderBase().getOrderCode());
        result.setPurchaseOrder(detail);
        log.info("[采购下游生成] 生成成功，源单ID={}, 下游单ID={}, 供应商ID={}", source.getId(), id, supplierId);
        return result;
    }
}
