package com.huake.erp.pm.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.OrderQuantityTransmissionVo;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.PmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.pm.dao.PmOutsourcingIssueMapper;
import com.huake.erp.pm.entity.PmOutsourcingIssue;
import com.huake.erp.pm.entity.PmOutsourcingIssueMaterial;
import com.huake.erp.pm.vo.req.PmOutsourcingIssueUpsertVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingIssueMaterialRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import com.huake.erp.workflow.util.process.ProcessOperation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 委外发料单-基础信息 服务实现类
 *
 * @author heyangyang
 * @since 2025-08-20
 */
@Service
public class PmOutsourcingIssueProcessService extends ServiceImpl<PmOutsourcingIssueMapper, PmOutsourcingIssue> {

    @Resource
    private PmOutsourcingIssueService pmOutsourcingIssueService;
    @Resource
    private PmOutsourcingIssueMaterialService pmOutsourcingIssueMaterialService;
    @Resource
    private PmOutsourcingOrderMaterialService pmOutsourcingOrderMaterialService;
    @Resource
    private ProcessOperation processOperation;

    /**
     * 提交
     *
     * @param reqVo 请求参数
     * @return 提交结果
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingIssue.class, ids = "#reqVo.issue.issueId", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmOutsourcingIssue.class, ids = "#reqVo.issue.issueId")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> submit(PmOutsourcingIssueUpsertVo reqVo) {
        PmOutsourcingIssue issue = reqVo.getIssue();
        BaseResult<Integer> result = checkSubmitParam(reqVo);
        if (Objects.nonNull(result)) {
            // 强制回滚事务
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return result;
        }

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 修改当前单据状态
        LambdaUpdateWrapper<PmOutsourcingIssue> updateWrapper = new LambdaUpdateWrapper<PmOutsourcingIssue>()
                .set(PmOutsourcingIssue::getFlowStatus, PcsFlowStateEnum.PENDING.getCode())
                .set(PmOutsourcingIssue::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .set(PmOutsourcingIssue::getSourceOrderType, BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue())
                .set(PmOutsourcingIssue::getUpdateBy, user.getUserId())
                .set(PmOutsourcingIssue::getUpdateTime, new Date())
                .eq(PmOutsourcingIssue::getIssueId, issue.getIssueId());
        update(updateWrapper);

        // 提交审核
        processOperation
                // 创建流程参数 流程ID, 单据ID, 单据编码, 单据类型, 单据数据
                .createProcess(getPcsSubmitParam(issue))
                // 内置触发器 - 通过, 多个触发器add多次
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::reject)
                .setStateColumn(PmOutsourcingIssue::getFlowStatus)
                // 启动流程
                .start();
        return BaseResult.ofSuccess();
    }

    /**
     * 审核拒绝
     *
     * @param issueId 参数
     * @return 拒绝结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmOutsourcingIssue.class, ids = "#issueId", statusColumn = "bill_status")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.OUTSOURCING_ISSUE, operateType = BizOrderOperateTypeEnum.APPROVAL_REJECT, ids = "#issueId")
    public PcsBizEventResult reject(Long issueId) {
        PmOutsourcingIssue pmOutsourcingIssue = getById(issueId);
        if (Objects.isNull(pmOutsourcingIssue)) {
            return PcsBizEventResult.fail(PmErrorCode.PM_OUTSOURCING_ISSUE_NOT_EXIST);
        }

        // 修改单据状态以及审核状态
        LambdaUpdateWrapper<PmOutsourcingIssue> updateWrapper = new LambdaUpdateWrapper<PmOutsourcingIssue>()
                .set(PmOutsourcingIssue::getFlowStatus, PcsFlowStateEnum.REJECTED.getCode())
                .set(PmOutsourcingIssue::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(PmOutsourcingIssue::getUpdateTime, new Date())
                .set(PmOutsourcingIssue::getUpdateBy, SecurityUtil.getUser().getOriginalUser().getUserId())
                .eq(PmOutsourcingIssue::getIssueId, issueId);
        update(updateWrapper);

        return PcsBizEventResult.success();
    }

    /**
     * 审核通过
     *
     * @param issueId 领料单ID
     * @return 审核结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmOutsourcingIssue.class, ids = "#issueId", statusColumn = "bill_status")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.OUTSOURCING_ISSUE, operateType = BizOrderOperateTypeEnum.APPROVAL_AGREE, ids = "#issueId")
    public PcsBizEventResult approved(Long issueId) {
        PmOutsourcingIssue pmOutsourcingIssue = getById(issueId);
        if (Objects.isNull(pmOutsourcingIssue)) {
            return PcsBizEventResult.fail(PmErrorCode.PM_OUTSOURCING_ISSUE_NOT_EXIST);
        }

        // 修改单据状态以及审核状态
        LambdaUpdateWrapper<PmOutsourcingIssue> updateWrapper = new LambdaUpdateWrapper<PmOutsourcingIssue>()
                .set(PmOutsourcingIssue::getFlowStatus, PcsFlowStateEnum.AGREED.getCode())
                .set(PmOutsourcingIssue::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .set(PmOutsourcingIssue::getUpdateBy, SecurityUtil.getUser().getOriginalUser().getUserId())
                .set(PmOutsourcingIssue::getUpdateTime, new Date())
                .eq(PmOutsourcingIssue::getIssueId, issueId);
        update(updateWrapper);

        // 更新物料单出库单价等信息
        return PcsBizEventResult.success();
    }

    /**
     * 取消提交
     *
     * @param issueId 领料单ID
     * @return 取消提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmOutsourcingIssue.class, ids = "#issueId", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmOutsourcingIssue.class, ids = "#issueId")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.OUTSOURCING_ISSUE, operateType = BizOrderOperateTypeEnum.REVOKE, ids = "#issueId")
    public BaseResult<Object> cancelSubmit(Long issueId) {
        PmOutsourcingIssue pmOutsourcingIssue = getById(issueId);
        if (Objects.isNull(pmOutsourcingIssue)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_ISSUE_NOT_EXIST);
        }

        if (!Objects.equals(pmOutsourcingIssue.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
        }

        BaseResult<Object> cancel = processOperation.cancel(issueId);
        if (!cancel.isSuccess()) {
            return cancel;
        }

        LambdaUpdateWrapper<PmOutsourcingIssue> updateWrapper = new LambdaUpdateWrapper<PmOutsourcingIssue>()
                .set(PmOutsourcingIssue::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(PmOutsourcingIssue::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(PmOutsourcingIssue::getUpdateBy, SecurityUtil.getUser().getOriginalUser().getUserId())
                .set(PmOutsourcingIssue::getUpdateTime, new Date())
                .eq(PmOutsourcingIssue::getIssueId, issueId);
        update(updateWrapper);

        return BaseResult.ofSuccess();
    }

    /**
     * 更新发料单发料状态
     *
     * @param issueId 领料单ID
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingIssue.class, ids = "#issueId", statusColumn = "bill_status")
    @Transactional(rollbackFor = Exception.class)
    public void updateShipmentStatus(Long issueId) {
        PmOutsourcingIssue pmOutsourcingIssue = getById(issueId);
        if (Objects.isNull(pmOutsourcingIssue)) {
            throw new ServiceException(PmErrorCode.PM_OUTSOURCING_ISSUE_NOT_EXIST);
        }

        LambdaUpdateWrapper<PmOutsourcingIssue> updateWrapper = new LambdaUpdateWrapper<PmOutsourcingIssue>()
                .set(PmOutsourcingIssue::getShipmentStatus, WmsShipmentStatusEnum.IS_OUTBOUND.getStatus())
                .set(PmOutsourcingIssue::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(PmOutsourcingIssue::getUpdateTime, new Date())
                .eq(PmOutsourcingIssue::getIssueId, issueId);
        update(updateWrapper);

        // 更新委外订单的发料数量
        updateOutsourcingOrderMaterial(pmOutsourcingIssue);
    }

    /**
     * 更新更新委外订单发料数量
     *
     * @param pmOutsourcingIssue 发料单
     */
    private void updateOutsourcingOrderMaterial(PmOutsourcingIssue pmOutsourcingIssue) {
        List<PmOutsourcingIssueMaterialRespVo> materialList = pmOutsourcingIssueMaterialService.listMaterialByIssueId(pmOutsourcingIssue.getIssueId());
        Map<Long, BigDecimal> materialMap = materialList.stream().filter(material -> material.getIssueMaterialQuantity().compareTo(BigDecimal.ZERO) > 0)
                .collect(Collectors.toMap(PmOutsourcingIssueMaterial::getOutsourcingMaterialId, PmOutsourcingIssueMaterial::getIssueMaterialQuantity));

        // 组装生产领料单的数据
        OrderQuantityTransmissionVo transmission = new OrderQuantityTransmissionVo();
        transmission.setId(pmOutsourcingIssue.getSourceOrderId());

        List<OrderQuantityTransmissionVo.PdNum> pdNums = Lists.newArrayList();
        for (Map.Entry<Long, BigDecimal> entry : materialMap.entrySet()) {
            OrderQuantityTransmissionVo.PdNum pdNum = new OrderQuantityTransmissionVo.PdNum();
            pdNum.setSkuPdId(entry.getKey());
            pdNum.setNormalQuantity(entry.getValue());
            pdNums.add(pdNum);
        }
        transmission.setPdNums(pdNums);
        pmOutsourcingOrderMaterialService.updateMaterialReceiveMaterialQuantity(transmission);

    }

    /**
     * 构建提交参数
     *
     * @param issue 领料单
     * @return 参数
     */
    private PcsSubmitParam getPcsSubmitParam(PmOutsourcingIssue issue) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(issue.getInstanceId());
        p.setFormId(issue.getIssueId());
        p.setFormCode(issue.getBillCode());
        p.setPreparedBy(issue.getPreparedBy());
        p.setPreparedName(issue.getPreparedName());
        p.setBillDate(issue.getBillDate());
        p.setBillType(BizSourceBillTypeEnum.OUTSOURCING_ISSUE.getValue());
        p.setBizFormData(issue);
        return p;
    }

    /**
     * 校验提交数据
     *
     * @param reqVo 领料单
     * @return 校验结果
     */
    private BaseResult<Integer> checkSubmitParam(PmOutsourcingIssueUpsertVo reqVo) {
        // 领料数量必须存在值
        List<PmOutsourcingIssueMaterial> issueMaterialList = reqVo.getIssueMaterialList();
        if (issueMaterialList.stream().allMatch(material -> material.getIssueMaterialQuantity().compareTo(BigDecimal.ZERO) == 0)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_ISSUE_MATERIAL_QUANTITY_NOT_EXIST);
        }

        // 校验新增、修改是否有误
        if (BizCommonCheckUtils.isNewOrder(reqVo.getIssue().getIssueId())) {
            BaseResult<Integer> insertResult = pmOutsourcingIssueService.insert(reqVo);
            if (!insertResult.isSuccess()) {
                return insertResult;
            }
        } else {
            BaseResult<Integer> editResult = pmOutsourcingIssueService.edit(reqVo);
            if (!editResult.isSuccess()) {
                return editResult;
            }
        }

        // 校验发料数量 是否符合范围
        List<PmOutsourcingIssueMaterialRespVo> materialList = pmOutsourcingIssueMaterialService.listMaterialByIssueId(reqVo.getIssue().getIssueId());
        Map<Long, BigDecimal> materialStockMap = materialList.stream()
                .collect(Collectors.toMap(PmOutsourcingIssueMaterialRespVo::getMaterialId, PmOutsourcingIssueMaterialRespVo::getAvailableStock));
        Map<Long, BigDecimal> skuStockMap = materialList.stream()
                .collect(Collectors.toMap(PmOutsourcingIssueMaterialRespVo::getSkuPdId, PmOutsourcingIssueMaterialRespVo::getAvailableStock, (n, o) -> n));
        // 领料数量必须小于等于(剩余领料数量 + 库存数量)
        if (issueMaterialList.stream().anyMatch(material ->
                material.getIssueMaterialQuantity().compareTo(material.getResidueIssueMaterialQuantity().add(materialStockMap.get(material.getMaterialId()))) > 0)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_ISSUE_MATERIAL_QUANTITY_ERROR);
        }

        // 以sku为维度总发料数量 不能 大于 (剩余发料数量 + 库存 数量)
        // 发料数量
        Map<Long, BigDecimal> skuIssueMaterialQuantityMap = materialList.stream().collect(Collectors.groupingBy(PmOutsourcingIssueMaterialRespVo::getSkuPdId,
                Collectors.mapping(PmOutsourcingIssueMaterialRespVo::getIssueMaterialQuantity, Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));
        // 剩余发料数量
        Map<Long, BigDecimal> skuResidueIssueMaterialQuantityMap = materialList.stream().collect(Collectors.groupingBy(PmOutsourcingIssueMaterialRespVo::getSkuPdId,
                Collectors.mapping(PmOutsourcingIssueMaterialRespVo::getResidueIssueMaterialQuantity, Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));
        for (Map.Entry<Long, BigDecimal> entry : skuIssueMaterialQuantityMap.entrySet()) {
            if (entry.getValue().compareTo(skuResidueIssueMaterialQuantityMap.get(entry.getKey()).add(skuStockMap.get(entry.getKey()))) > 0) {
                return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_ISSUE_MATERIAL_QUANTITY_ERROR);
            }
        }
        return null;
    }
}
