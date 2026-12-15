package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.model.base.msg.PmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.pm.dao.PmOutsourcingOrderMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.vo.req.PmOutsourcingGenerateReqVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOrderBaseRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOrderMaterialDetailRespVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 生成校验服务类
 *
 * @author heyangyang
 * @since 2025-08-20
 */

@Service
public class PmOutsourcingOrderGenerateService extends ServiceImpl<PmOutsourcingOrderMapper, PmOutsourcingOrder> {

    @Resource
    private PmOutsourcingOrderService pmOutsourcingOrderService;
    @Resource
    private PmOutsourcingOrderMaterialService pmOutsourcingOrderMaterialService;
    @Resource
    private PmOutsourcingIssueService pmOutsourcingIssueService;

    @Resource
    private PmProductionReturnEntryService pmProductionReturnEntryService;

    /**
     * 跳转生成委外发料单
     *
     * @param reqVo 校验参数
     * @return 成功发挥委外订单详情、失败返回失败信息
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingOrder.class, ids = "#reqVo.orderId", statusColumn = "bill_status")
    public BaseResult<PmOutsourcingOrderBaseRespVo> generateIssue(PmOutsourcingGenerateReqVo reqVo) {
        ErrorCodeModel errorCodeModel = checkGenerateIssue(reqVo.getOrderId(), reqVo.getTargetOrderId());
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        BaseResult<PmOutsourcingOrderBaseRespVo> detail = pmOutsourcingOrderService.detail(reqVo.getOrderId());

        if (!detail.isSuccess()) {
            return detail;
        }

        Map<Long, BigDecimal> materialIssueMaterialQuantityMap = pmOutsourcingIssueService.materialIssueMaterialQuantity(reqVo.getOrderId());
        // 重新设置已发料数量  已发料数量时审批通过的已已发料信息
        List<PmOutsourcingOrderMaterialDetailRespVo> materialList = detail.getData().getMaterialList();
        for (PmOutsourcingOrderMaterialDetailRespVo pmOutsourcingOrderMaterialDetailRespVo : materialList) {
            pmOutsourcingOrderMaterialDetailRespVo.setReceiveIssueMaterialQuantity(
                    materialIssueMaterialQuantityMap.getOrDefault(pmOutsourcingOrderMaterialDetailRespVo.getMaterialId(), BigDecimal.ZERO));
        }
        return detail;
    }

    /**
     * 校验是否可以生成委外发料单
     *
     * @param orderId 委外订单id
     * @param issueId 发料单id
     * @return 成功返回null、失败返回错误码
     */
    public ErrorCodeModel checkGenerateIssue(Long orderId, Long issueId) {
        PmOutsourcingOrder pmOutsourcingOrder = baseMapper.selectById(orderId);
        if (Objects.isNull(pmOutsourcingOrder)) {
            return PmErrorCode.PM_OUTSOURCING_NOT_EXIST;
        }

        // 校验状态 必须是审批通过且是执行中或者已完成的生产任务单
        if (!Arrays.asList(PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.EMPTY.getCode()).contains(pmOutsourcingOrder.getFlowStatus())
                || !Arrays.asList(BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue()).contains(pmOutsourcingOrder.getBillStatus())) {
            return PmErrorCode.PM_OUTSOURCING_STATUS_ERROR;
        }

        // 校验产品信息是否已全部发完料了 未全部领完料才能生成发料单
        List<PmOutsourcingOrderMaterialDetailRespVo> pmOutsourcingMaterialList = pmOutsourcingOrderMaterialService.getPmOutsourcingMaterialByOrderId(orderId);
        if (CollUtil.isEmpty(pmOutsourcingMaterialList)) {
            return PmErrorCode.PM_OUTSOURCING_MATERIAL_COUNT_ERROR;
        }

        // 校验是否存在未完成的生产领料单
        int countUnComplete = pmOutsourcingIssueService.countUnCompleteIssue(pmOutsourcingOrder.getOrderId(), issueId);
        if (countUnComplete > 0) {
            return PmErrorCode.PM_OUTSOURCING_ISSUE_EXIST_ERROR;
        }
        return null;
    }

    public BaseResult<Object> checkGenerateReturn(Long orderId) {
        // 校验状态
        PmOutsourcingOrder pmOutsourcingOrder = baseMapper.selectById(orderId);
        if (Objects.isNull(pmOutsourcingOrder)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_NOT_EXIST);
        }

        // 判断委外订单是否存在物料信息
        List<PmOutsourcingOrderMaterialDetailRespVo> materials = pmOutsourcingOrderMaterialService.getPmOutsourcingMaterialByOrderId(orderId);
        if (CollUtil.isEmpty(materials)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_MATERIAL_COUNT_ERROR_FOR_RETURN);
        }

        // 校验是否存在未完成退料单
        return pmProductionReturnEntryService.orderCheck(pmOutsourcingOrder.getOrderId());
    }

}
