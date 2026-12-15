package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.util.StringUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.enums.BizOrderCollectionStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizProductionOrderGenerateService;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.PmErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.pm.dao.PmProductionRequisitionMapper;
import com.huake.erp.pm.entity.PmProductionRequisition;
import com.huake.erp.pm.vo.req.PmProductionRequisitionCoordinatorReqVo;
import com.huake.erp.pm.vo.req.PmProductionRequisitionLastVo;
import com.huake.erp.pm.vo.req.PmProductionRequisitionReqVo;
import com.huake.erp.pm.vo.req.PmProductionRequisitionUpsertReqVo;
import com.huake.erp.pm.vo.req.PmRequisitionUpsertReqVo;
import com.huake.erp.pm.vo.resp.PMProductionRequisitionDetailRespVo;
import com.huake.erp.pm.vo.resp.PMProductionRequisitionRespVo;
import com.huake.erp.pm.vo.resp.PmProductionRequisitionMaterialRespVo;
import com.huake.erp.pm.vo.resp.PmProductionRequisitionPageRespVo;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.resp.SysDeptListVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.wms.service.RequisitionAllocationQueryService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.util.WmsAllocatedPositionUtil;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventorySkuTabRespVo;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryWarehouseRespVo;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 生产领料单基础信息表 服务实现类
 *
 * @author heyangyang
 * @since 2025-07-21
 */
@Service
public class PmProductionRequisitionService extends ServiceImpl<PmProductionRequisitionMapper, PmProductionRequisition> {

    @Resource
    private SysUserService sysUserService;
    @Resource
    private BizProductionOrderGenerateService bizProductionOrderGenerateService;
    @Resource
    private PmProductionRequisitionMaterialService pmProductionRequisitionMaterialService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private RequisitionAllocationQueryService requisitionAllocationQueryService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private SagaCoordinatorService sagaService;
    /**
     * 分页查询生产领料单列表
     *
     * @param reqVo 查询参数
     * @return 分页结果
     */
    public BaseResult<Page<PmProductionRequisitionPageRespVo>> page(PmProductionRequisitionReqVo reqVo) {
        setParamDate(reqVo);
        Page<PmProductionRequisitionPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<PmProductionRequisitionPageRespVo> pageData = baseMapper.page(page, reqVo);
        setUserName(pageData.getRecords());
        return BaseResult.ofSuccess(pageData);
    }

    /**
     * 新增生产领料单信息
     *
     * @param reqVo 新增参数
     * @return 新增结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizProductionOrderBase.class, ids = "#reqVo.requisition.sourceOrderId", statusColumn = "order_status")
    public BaseResult<Integer> insert(PmRequisitionUpsertReqVo reqVo) {
        PmProductionRequisitionUpsertReqVo requisition = reqVo.getRequisition();
        ErrorCodeModel errorCode = bizProductionOrderGenerateService.checkGenerateRequisition(requisition.getSourceOrderId());
        if (Objects.nonNull(errorCode)) {
            return BaseResult.ofFail(errorCode);
        }

        // 新增生产领料单信息
        PmProductionRequisition productionRequisition = getRequisition(requisition);
        save(productionRequisition);

        // 新增物料信息
        pmProductionRequisitionMaterialService.insertBatch(productionRequisition.getRequisitionId(), reqVo.getMaterialList());

        // 增加溯源记录
        if (Objects.nonNull(productionRequisition.getSourceOrderId())) {
            wmsOrderTraceService.insert(BizSourceBillTypeEnum.PRODUCTION_MATERIAL, productionRequisition.getRequisitionId(),
                    productionRequisition.getBillCode(), productionRequisition.getSourceOrderId());
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 查询领料单详情
     *
     * @param requisitionId 领料单ID
     * @return 详情
     */
    public BaseResult<PMProductionRequisitionDetailRespVo> detail(Long requisitionId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        PMProductionRequisitionRespVo requisitionRespVo = baseMapper.getDetailByRequisitionId(requisitionId, user.getOrgId());
        if (Objects.isNull(requisitionRespVo)) {
            return BaseResult.ofFail(PmErrorCode.PM_REQUISITION_NOT_EXIST);
        }
        PMProductionRequisitionDetailRespVo result = new PMProductionRequisitionDetailRespVo();

        // 基础信息
        setRequisitionUser(requisitionRespVo);
        result.setRequisition(requisitionRespVo);

        // 领料单明细
        List<PmProductionRequisitionMaterialRespVo> materialList = pmProductionRequisitionMaterialService.listMaterialByRequisition(requisitionRespVo);
        result.setMaterialList(materialList);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 修改生产领料单信息
     *
     * @param reqVo 修改参数
     * @return 修改结果
     */
    @OperationPermissionCheck(objClass = PmProductionRequisition.class, ids = "#reqVo.requisition.requisitionId")
    @CancelOrderOperateCheck(objClass = PmProductionRequisition.class, ids = "#reqVo.requisition.requisitionId", statusColumn = "bill_status")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> edit(PmRequisitionUpsertReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        PmProductionRequisitionUpsertReqVo requisition = reqVo.getRequisition();

        // 校验是否可以修改
        ErrorCodeModel errorCodeModel = checkOrderData(requisition.getRequisitionId());
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }
        if (sagaService.existsActiveSaga(
                BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue(), requisition.getRequisitionId())) {
            return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }

        PmProductionRequisition productionRequisition = new PmProductionRequisition();
        BeanUtils.copyProperties(requisition, productionRequisition);
        productionRequisition.setUpdateBy(user.getUserId());
        productionRequisition.setUpdateTime(new Date());
        productionRequisition.setCreateBy(null);
        productionRequisition.setCreateTime(null);
        updateById(productionRequisition);

        // 更新物料信息
        pmProductionRequisitionMaterialService.editBatch(reqVo.getMaterialList());

        // 删除溯源信息
        wmsOrderTraceService.delete(requisition.getRequisitionId());
        // 增加溯源记录
        if (Objects.nonNull(requisition.getSourceOrderId())) {
            wmsOrderTraceService.insert(BizSourceBillTypeEnum.PRODUCTION_MATERIAL, requisition.getRequisitionId(),
                    requisition.getBillCode(), requisition.getSourceOrderId());
        }
        return BaseResult.ofSuccess();
    }

    private ErrorCodeModel checkOrderData(Long requisitionId) {
        PmProductionRequisition requisition = getById(requisitionId);
        if (Objects.isNull(requisition)) {
            return PmErrorCode.PM_REQUISITION_NOT_EXIST;
        }

        List<Integer> flowStateList = Arrays.asList(PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.PENDING.getCode(), PcsFlowStateEnum.EMPTY.getCode());
        if (flowStateList.contains(requisition.getFlowState())) {
            return PmErrorCode.PM_OUTSOURCING_EDIT_FLOW_ERROR;
        }
        return null;
    }

    /**
     * 删除生产领料单信息
     *
     * @param ids 生产领料单id集合
     * @return 是否成功删除
     */
    @OperationPermissionCheck(objClass = PmProductionRequisition.class, ids = "#ids")
    @CancelOrderOperateCheck(objClass = PmProductionRequisition.class, ids = "#ids", statusColumn = "bill_status")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        // 校验单据状态
        List<PmProductionRequisition> list = listByIds(ids);
        if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue(), ids)) {
            return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
        // 审批状态
        List<Integer> flowStateList = Arrays.asList(PcsFlowStateEnum.NONE_COMMIT.getCode(), PcsFlowStateEnum.REJECTED.getCode());
        if (!list.stream().allMatch(item -> Objects.equals(item.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue()) && flowStateList.contains(item.getFlowState()))) {
            return BaseResult.ofFail(PmErrorCode.PM_REQUISITION_FLOW_STATE_ERROR);
        }
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 删除生产领料单信息
        LambdaUpdateWrapper<PmProductionRequisition> updateWrapper = new LambdaUpdateWrapper<PmProductionRequisition>()
                .set(PmProductionRequisition::getDeleteFlag, true)
                .set(PmProductionRequisition::getUpdateBy, user.getUserId())
                .set(PmProductionRequisition::getUpdateTime, new Date())
                .in(PmProductionRequisition::getRequisitionId, ids);
        update(updateWrapper);

        // 删除溯源信息
        wmsOrderTraceService.delete(ids);
        return BaseResult.ofSuccess();
    }

    /**
     * 批量修改协作人接口
     *
     * @param reqVo 修改参数
     * @return 修改结果
     */
    public BaseResult<Object> updateBatchCoordinator(PmProductionRequisitionCoordinatorReqVo reqVo) {
        List<PmProductionRequisition> result = Lists.newArrayList();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(reqVo.getOrderIds())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CANCEL_VOID_NUMBER_ERROR);
            }
            // 根据订单id获取订单信息
            List<PmProductionRequisition> orderBaseList = listByIds(reqVo.getOrderIds());
            result.addAll(orderBaseList);
        } else {
            PmProductionRequisitionReqVo requisitionReqVo = reqVo.getReqVo();
            setParamDate(requisitionReqVo);
            Page<PmProductionRequisitionPageRespVo> page = new Page<>(NumberConstants.INTEGER_ONE, Integer.MAX_VALUE);
            Page<PmProductionRequisitionPageRespVo> orderPage = baseMapper.page(page, requisitionReqVo);
            result.addAll(orderPage.getRecords());
        }
        if (CollUtil.isEmpty(result)) {
            return BaseResult.ofSuccess();
        }
        List<Long> idList = result.stream().map(PmProductionRequisition::getRequisitionId).toList();
        return QuickSqlUtil.updateBatchCoordinator(baseMapper, idList, reqVo.getCooperationBy(), ColumnUtil.getFieldNameToUnderlineCase(PmProductionRequisition::getRequisitionId));
    }

    /**
     * 查看产品仓库仓位信息
     *
     * <p>按生产任务单物料行查询 WMS 行级分配事实，返参为"外层产品信息 + SKU 页签"
     * 结构（2026-08-27 对齐拣配包装 allocation/detail）。物料行为 SKU 级，页签仅含
     * 当前物料行一个 SKU。订单数量为生产任务单领料需求量，拣配数量（已拣待发合计）
     * 在页签展示，发货数量仅在本单发起审批后在页签赋值
     * （对 UAT 领料老逻辑恒空的显式偏差，为满足弹窗顶部展示发货数量）。</p>
     *
     * @param requisitionId 领料单id
     * @param materialId    物料单id
     * @return 仓库仓位信息
     */
    public BaseResult<WmsAllocatedInventoryWarehouseRespVo> queryPdInfoFromPosition(Long requisitionId, Long materialId) {
        PmProductionRequisition requisition = getById(requisitionId);
        if (Objects.isNull(requisition)) {
            return BaseResult.ofFail(PmErrorCode.PM_REQUISITION_NOT_EXIST);
        }
        // 1. 查询产品信息并定位当前物料行
        List<PmProductionRequisitionMaterialRespVo> materialList = pmProductionRequisitionMaterialService.listMaterialByRequisition(requisition);
        materialList = materialList.stream().filter(materialTmp -> materialTmp.getMaterialId().equals(materialId)).toList();
        if (CollUtil.isEmpty(materialList)) {
            return BaseResult.ofFail(PmErrorCode.PM_REQUISITION_MATERIAL_NOT_EXIST);
        }

        // 2. 溯源生产任务单，按任务物料行查询 WMS 行级分配事实
        BizProductionOrderBase productionOrder = bizProductionOrderGenerateService.getById(requisition.getSourceOrderId());
        List<Long> productionMaterialIds = materialList.stream()
                .map(PmProductionRequisitionMaterialRespVo::getProductionMaterialId).toList();
        Map<Long, List<AllocatedInventoryRespDto>> allocationsByLine =
                requisitionAllocationQueryService.queryByMaterialLines(productionOrder, productionMaterialIds);

        // 3. 获取产品档案sku信息
        List<Long> skuPdIds = materialList.stream().map(PmProductionRequisitionMaterialRespVo::getSkuPdId)
                .distinct().toList();
        List<PdSkuPageVo> skuPageVos = pdInfoSkuService.getSkuInfoBySkuIds(skuPdIds);
        if (CollUtil.isEmpty(skuPageVos)) {
            return BaseResult.ofFail(PmErrorCode.PM_REQUISITION_MATERIAL_PRODUCT_SEL_ERROR);
        }
        Map<Long, String> supplierNameMap = skuPageVos.stream()
                .collect(Collectors.toMap(PdSkuPageVo::getSkuPdId, PdSkuPageVo::getSupplierName));

        // 4. 组装"外层产品信息 + SKU 页签"结构（物料行为 SKU 级，仅含当前行一个页签）
        PmProductionRequisitionMaterialRespVo productSkuInfo = materialList.get(0);
        List<AllocatedInventoryRespDto> allocations =
                allocationsByLine.get(productSkuInfo.getProductionMaterialId());
        if (CollUtil.isEmpty(allocations)) {
            return BaseResult.ofFail(PmErrorCode.PM_REQUISITION_MATERIAL_PRODUCT_FREEZE_NOT_EXIST);
        }
        WmsAllocatedInventorySkuTabRespVo skuTab = requisitionAllocationQueryService.buildSkuTab(
                productSkuInfo.getSkuPdId(), productSkuInfo.getSkuPdCode(), allocations,
                WmsAllocatedPositionUtil.toBaseDate(productionOrder.getSubmitDate()),
                productionOrder.getSubmitDate() != null);
        // 只在本单发起审批后赋值发货数量：未提交时数量可调整，赋值会有歧义
        if (PcsFlowStateEnum.pendingAfter(requisition.getFlowState())) {
            skuTab.setSendNum(productSkuInfo.getMaterialQuantity());
        }
        WmsAllocatedInventoryWarehouseRespVo result = new WmsAllocatedInventoryWarehouseRespVo();
        result.setPdId(productSkuInfo.getPdId());
        result.setPdCode(productSkuInfo.getPdCode());
        result.setPdCnName(productSkuInfo.getPdCnName());
        result.setMeterUnitName(productSkuInfo.getMeterUnitName());
        result.setOrderNum(productSkuInfo.getOrderNum());
        result.setSupplierName(supplierNameMap.get(productSkuInfo.getSkuPdId()));
        result.setAllocatedQty(skuTab.getAllocatedQty());
        result.setSkuTabs(List.of(skuTab));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 统计未完成源单是生成任务单的数量
     *
     * @param orderId 生产任务单id
     * @return 未完成数量
     */
    public long countUnCompleteRequisition(Long orderId) {
        LambdaQueryWrapper<PmProductionRequisition> queryWrapper = new LambdaQueryWrapper<PmProductionRequisition>()
                .eq(PmProductionRequisition::getSourceOrderId, orderId)
                .eq(PmProductionRequisition::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue());
        return count(queryWrapper);
    }

    /**
     * 查询条件调整
     *
     * @param reqVo 查询参数
     */
    public void setParamDate(PmProductionRequisitionReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (ObjectUtil.isNotNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
    }

    /**
     * 设置用户名称
     *
     * @param records 数据列表
     */
    private void setUserName(List<PmProductionRequisitionPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        List<Long> userIdList = records.stream().map(PmProductionRequisitionPageRespVo::getCreateBy).collect(Collectors.toList());
        userIdList.addAll(records.stream().map(PmProductionRequisitionPageRespVo::getPickerBy).toList());
        userIdList.addAll(records.stream().map(PmProductionRequisitionPageRespVo::getCooperationBy).toList());
        userIdList = userIdList.stream().distinct().toList();

        List<SysUser> sysUsersList = sysUserService.listByIds(userIdList);
        Map<Long, String> userNameMap = sysUsersList.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));

        for (PmProductionRequisitionPageRespVo r : records) {
            r.setCreateName(userNameMap.getOrDefault(r.getCreateBy(), StringUtils.EMPTY));
            r.setPickerName(userNameMap.getOrDefault(r.getPickerBy(), StringUtils.EMPTY));
            r.setCooperationName(userNameMap.getOrDefault(r.getCooperationBy(), StringUtils.EMPTY));
        }
    }

    /**
     * 获取生产领料单信息
     *
     * @param productionRequisition 生产领料单信息
     * @return 生产领料单信息
     */
    private PmProductionRequisition getRequisition(PmProductionRequisitionUpsertReqVo productionRequisition) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        PmProductionRequisition requisition = new PmProductionRequisition();
        BeanUtils.copyProperties(productionRequisition, requisition);
        requisition.setRequisitionId(IdWorker.getId());
        productionRequisition.setRequisitionId(requisition.getRequisitionId());
        // 获取编码
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PRODUCTION_MATERIAL,
                BizSourceBillTypeEnum.PRODUCTION_MATERIAL,
                requisition.getRequisitionId(), requisition.getBillCode(), user.getOrgId(), user.getTenantId());
        requisition.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        productionRequisition.setBillCode(requisition.getBillCode());
        requisition.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        requisition.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        requisition.setOrgId(user.getOrgId());
        requisition.setTenantId(user.getTenantId());
        requisition.setRequisitionStatus(BizOrderCollectionStatusEnum.UN_COLLECTION.getValue());
        requisition.setRequisitionType(0);
        return requisition;
    }

    /**
     * 设置用户信息
     *
     * @param requisitionRespVo 生产领料单信息
     */
    private void setRequisitionUser(PMProductionRequisitionRespVo requisitionRespVo) {
        List<Long> userIdList = Arrays.asList(requisitionRespVo.getCreateBy(), requisitionRespVo.getCooperationBy(), requisitionRespVo.getPickerBy())
                .stream().filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isNotEmpty(userIdList)) {
            List<SysUser> sysUsersList = sysUserService.listByIds(userIdList);
            Map<Long, String> userNameMap = sysUsersList.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
            requisitionRespVo.setCreateName(userNameMap.getOrDefault(requisitionRespVo.getCreateBy(), StringUtils.EMPTY));
            requisitionRespVo.setCooperationName(userNameMap.getOrDefault(requisitionRespVo.getCooperationBy(), StringUtils.EMPTY));
            requisitionRespVo.setPickerName(userNameMap.getOrDefault(requisitionRespVo.getPickerBy(), StringUtils.EMPTY));
        }
    }


    /**
     * 获取最后一次领料人和领料部门
     *
     * @return 最后一次领料人和领料部门
     */
    public PmProductionRequisitionLastVo getLastRequisition(Long orderId) {
        LambdaQueryWrapper<PmProductionRequisition> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PmProductionRequisition::getOrgId, SecurityUtil.getUser().getOrgId());
        wrapper.eq(PmProductionRequisition::getSourceOrderId, orderId);
        wrapper.eq(PmProductionRequisition::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        wrapper.orderByDesc(PmProductionRequisition::getCreateTime);
        wrapper.last("LIMIT 1");
        PmProductionRequisition requisition = baseMapper.selectOne(wrapper);
        if (Objects.isNull(requisition)) {
            return null;
        }
        PmProductionRequisitionLastVo vo = new PmProductionRequisitionLastVo();
        SysUserListVo returnUser = new SysUserListVo();
        returnUser.setUserId(requisition.getPickerBy());
        if (Objects.nonNull(requisition.getPickerBy())) {
            SysUser sysUser = sysUserService.getUserInfoByUserId(requisition.getPickerBy());
            if (Objects.nonNull(sysUser)) {
                returnUser.setRealName(sysUser.getRealName());
            }
        }
        vo.setReturnUser(returnUser);
        SysDeptListVo returnDept = new SysDeptListVo();
        returnDept.setDeptId(requisition.getPickerDeptId());
        returnDept.setDeptName(requisition.getPickerDeptName());
        vo.setReturnDept(returnDept);
        return vo;
    }

}
