package com.huake.erp.business.service;

import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.resp.GeneratedDownstreamOrderRespVo;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
import com.huake.erp.pm.vo.req.PmOutsourcingOrderUpsertVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOrderBaseRespVo;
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
 * 静默生成委外订单。
 *
 * @author sunxk
 * @since 2026-08-25
 */
@Service
@Slf4j
public class BizOutsourcingDownstreamGenerateService {

    @Resource
    private BizOutsourcingDownstreamGenerateService selfService;
    @Resource
    private BizDownstreamGenerateSupportService supportService;
    @Resource
    private PmOutsourcingOrderService outsourcingOrderService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 校验生产订单是否允许生成委外订单。
     */
    public ErrorCodeModel validateProduction(Long sourceId) {
        return supportService.validateForTarget(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(), sourceId,
                BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
    }

    /**
     * 校验委外订单是否允许生成委外订单。
     */
    public ErrorCodeModel validateOutsourcing(Long sourceId) {
        return supportService.validateForTarget(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), sourceId,
                BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
    }

    /**
     * 返回委外订单生成委外订单的前置校验结果。
     */
    public BaseResult<Boolean> checkFromOutsourcing(Long sourceId) {
        return toCheckResult(validateOutsourcing(sourceId));
    }

    /**
     * 返回生产订单生成委外订单的前置校验结果。
     */
    public BaseResult<Boolean> checkFromProduction(Long sourceId) {
        return toCheckResult(validateProduction(sourceId));
    }

    /**
     * 静默生成生产订单对应的委外订单。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<Long>> generateFromProduction(Long sourceId) {
        return selfService.generateWithLock(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(), sourceId);
    }

    /**
     * 静默生成委外订单对应的委外订单。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<Long>> generateFromOutsourcing(Long sourceId) {
        return selfService.generateWithLock(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), sourceId);
    }

    public BaseResult<List<Long>> generateWithLock(Integer sourceType, Long sourceId) {
        String redisLockKey = RedisLockKeyEnum.BIZ_DOWNSTREAM_GENERATE.getRealKey(sourceType, sourceId,
                BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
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
        log.info("[委外下游生成] 开始，源单类型={}, 源单ID={}", sourceType, sourceId);
        BaseResult<BizDownstreamGenerateContext> contextResult = supportService.prepareOutsourcing(sourceType, sourceId);
        if (!contextResult.isSuccess()) {
            log.warn("[委外下游生成] 源单校验失败，源单类型={}, 源单ID={}, 错误码={}",
                    sourceType, sourceId, contextResult.getCode());
            return BaseResult.ofFail(contextResult.errorCode());
        }
        BizDownstreamGenerateContext context = contextResult.getData();
        if (context.getMaterialGroups().isEmpty()) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_DOWNSTREAM_MATERIAL_NOT_EXISTS);
        }
        List<Long> result = new ArrayList<>();
        for (Map.Entry<Long, List<BizDownstreamMaterialData>> entry
                : context.getMaterialGroups().entrySet()) {
            result.add(selfService.createOne(context.getSource(), entry.getKey(), entry.getValue()).getBillId());
        }
        log.info("[委外下游生成] 完成，源单ID={}，生成单据数={}", sourceId, result.size());
        return BaseResult.ofSuccess(result);
    }

    private BaseResult<Boolean> toCheckResult(ErrorCodeModel error) {
        return error == null ? BaseResult.ofSuccess(Boolean.TRUE) : BaseResult.ofFail(error);
    }

    public GeneratedDownstreamOrderRespVo createOne(BizDownstreamSourceData source, Long supplierId,
                                                    List<BizDownstreamMaterialData> materials) {
        PdSkuPageVo supplier = supportService.supplier(supplierId, source, materials);
        PmOutsourcingOrder order = new PmOutsourcingOrder();
        order.setBillDate(new Date());
        order.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        order.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        order.setOrderFreezeStatus(Boolean.FALSE);
        order.setSource(BizOrderSourceEnum.CREATE.getValue());
        order.setPreparedBy(CommonConstants.SYSTEM_BY);
        order.setPreparedName(null);
        order.setSourceOrderId(source.getId());
        order.setSourceOrderType(source.getType());
        order.setSourceOrderCode(source.getCode());
        order.setSupplierId(supplierId);
        order.setSupplierName(supplier.getSupplierName());
        order.setOutsourcingDeptId(source.getDeptId());
        order.setOutsourcingDeptName(source.getDeptName());
        order.setEstimatedDeliveryDate(source.getDeliveryDate() == null ? new Date() : source.getDeliveryDate());
        PmOutsourcingOrderUpsertVo request = new PmOutsourcingOrderUpsertVo();
        request.setOrder(order);
        request.setOrderProductList(materials.stream().map(supportService::toOutsourcingProduct).toList());
        request.setOrderMaterialList(List.of());
        BaseResult<Object> insertResult = outsourcingOrderService.insert(request);
        if (!insertResult.isSuccess()) {
            throw new ServiceException(insertResult.errorCode());
        }
        Long id = (Long) insertResult.getData();
        if (!JHLongUtil.isNotNullOrZero(id)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_PARAM_EXCEPTION);
        }
        BaseResult<PmOutsourcingOrderBaseRespVo> detailResult = outsourcingOrderService.detail(id);
        if (!detailResult.isSuccess() || detailResult.getData() == null) {
            throw new ServiceException(detailResult.errorCode());
        }
        PmOutsourcingOrderBaseRespVo detail = detailResult.getData();
        GeneratedDownstreamOrderRespVo result = new GeneratedDownstreamOrderRespVo();
        result.setBillType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        result.setBillId(id);
        result.setBillCode(detail.getOrder().getBillCode());
        result.setOutsourcingOrder(detail);
        log.info("[委外下游生成] 生成成功，源单ID={}, 下游单ID={}, 供应商ID={}", source.getId(), id, supplierId);
        return result;
    }

}
