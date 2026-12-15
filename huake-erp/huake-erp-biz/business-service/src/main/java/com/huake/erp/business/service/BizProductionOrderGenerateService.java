package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.req.BizProductionOrderPageReqVo;
import com.huake.erp.business.vo.resp.BizProductionMaterialRespVo;
import com.huake.erp.business.vo.resp.BizProductionOrderDetailRespVo;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.pm.service.PmProductionRequisitionService;
import com.huake.erp.pm.service.PmProductionReturnEntryService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * 生产任务单生成调整
 *
 * @author heyangyang
 * @since 2025-07-21
 */

@Service
public class BizProductionOrderGenerateService extends ServiceImpl<BizProductionOrderBaseMapper, BizProductionOrderBase> {

    @Resource
    private BizProductionMaterialService bizProductionMaterialService;
    @Resource
    private BizProductionOrderBaseService bizProductionOrderBaseService;
    @Resource
    private PmProductionRequisitionService pmProductionRequisitionService;
    @Resource
    private PmProductionReturnEntryService pmProductionReturnEntryService;
    @Resource
    private BizPurchaseDownstreamGenerateService purchaseDownstreamGenerateService;
    @Resource
    private BizOutsourcingDownstreamGenerateService outsourcingDownstreamGenerateService;


    /**
     * 选择生产任务单
     *
     * @param reqVo 查询参数
     * @return 生产任务单
     */
    public BaseResult<List<BizProductionOrderBase>> selectOrder(BizProductionOrderPageReqVo reqVo) {
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        reqVo.setOrderStatus(Arrays.asList(BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue()));
        return BaseResult.ofSuccess(baseMapper.selectOrder(reqVo));
    }


    /**
     * 生产任务单生成生产领料单
     *
     * @param id 生产任务单主键信息
     * @return 生成结果
     */
    @CancelOrderOperateCheck(objClass = BizProductionOrderBase.class, ids = "#id", statusColumn = "order_status")
    public BaseResult<BizProductionOrderDetailRespVo> generateRequisition(Long id) {
        ErrorCodeModel errorCodeModel = checkGenerateRequisition(id);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        BaseResult<BizProductionOrderDetailRespVo> result = bizProductionOrderBaseService.getBizProductionOrderBaseById(id);
        return BaseResult.ofSuccess(result.getData());
    }


    /**
     * 校验是否可以生成生产领料单
     *
     * @param id 生产任务单id
     * @return 错误码
     */
    @CancelOrderOperateCheck(objClass = BizProductionOrderBase.class, ids = "#id", statusColumn = "order_status")
    public ErrorCodeModel checkGenerateRequisition(Long id) {
        BizProductionOrderBase bizProductionOrderBase = baseMapper.selectById(id);
        if (Objects.isNull(bizProductionOrderBase)) {
            return BusinessCenterErrorCode.BIZ_PRODUCTION_NOT_EXIST_ERROR;
        }

        // 校验状态 必须是审批通过且是执行中或者已完成的生产任务单
        if (!Arrays.asList(PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.EMPTY.getCode()).contains(bizProductionOrderBase.getFlowStatus())
                || !Arrays.asList(BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue()).contains(bizProductionOrderBase.getOrderStatus())) {
            return BusinessCenterErrorCode.BIZ_PRODUCTION_STATUS_ERROR;
        }

        // 校验产品信息是否已全部领完料了 未全部领完料才能生成领料单
        List<BizProductionMaterialRespVo> productionMaterialList = bizProductionMaterialService.getBizProductionMaterialByOrderId(id);
        if (CollUtil.isEmpty(productionMaterialList)) {
            return BusinessCenterErrorCode.BIZ_PRODUCTION_MATERIAL_COUNT_ERROR;
        }
        if (productionMaterialList.stream()
                .allMatch(material -> Objects.nonNull(material.getReceiveMaterialQuantity()) && material.getMaterialQuantity().compareTo(material.getReceiveMaterialQuantity()) == 0)) {
            return BusinessCenterErrorCode.BIZ_PRODUCTION_MATERIAL_ALL_RECEIVE_ERROR;
        }

        // 校验是否存在未完成的生产领料单
        long countUnComplete = pmProductionRequisitionService.countUnCompleteRequisition(bizProductionOrderBase.getId());
        if (countUnComplete > 0) {
            return BusinessCenterErrorCode.BIZ_PRODUCTION_REQUISITION_EXIST_ERROR;
        }
        return null;
    }


    /**
     * 校验是否可以生成退料入库单
     *
     * @param id 生产任务单id
     * @return 错误码
     */
    @CancelOrderOperateCheck(objClass = BizProductionOrderBase.class, ids = "#id", statusColumn = "order_status")
    public BaseResult<Object> checkGenerateReturn(Long id) {
        BizProductionOrderBase bizProductionOrderBase = baseMapper.selectById(id);
        if (Objects.isNull(bizProductionOrderBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_PRODUCTION_NOT_EXIST_ERROR);
        }
        // 判断生产任务单是否存在领料信息
        List<BizProductionMaterialRespVo> productionMaterialList = bizProductionMaterialService.getBizProductionMaterialByOrderId(id);
        if (CollUtil.isEmpty(productionMaterialList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_PRODUCTION_RETURN_COUNT_ERROR);
        }

        // 校验是否存在未完成的生产退料入库单
        return pmProductionReturnEntryService.orderCheck(bizProductionOrderBase.getId());
    }

    /**
     * 校验是否可以生成下游单据
     *
     * @param id 生产任务单id
     * @return 错误码
     */
    public BaseResult<Boolean> checkGeneratePurchase(Long id) {
        BizProductionOrderBase orderBase = baseMapper.selectById(id);
        if (Objects.isNull(orderBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_PRODUCTION_NOT_EXIST_ERROR);
        }
        return purchaseDownstreamGenerateService.checkFromProduction(id);
    }

    public BaseResult<Boolean> checkGenerateOutsourcing(Long id) {
        BizProductionOrderBase orderBase = baseMapper.selectById(id);
        if (Objects.isNull(orderBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_PRODUCTION_NOT_EXIST_ERROR);
        }
        return outsourcingDownstreamGenerateService.checkFromProduction(id);
    }

}
