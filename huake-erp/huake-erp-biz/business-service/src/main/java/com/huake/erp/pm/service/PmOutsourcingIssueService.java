package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.WmsOrderTraceDirectionEnum;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.PmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.pm.dao.PmOutsourcingIssueMapper;
import com.huake.erp.pm.dao.PmOutsourcingOutboundMapper;
import com.huake.erp.pm.dao.PmOutsourcingOutboundMaterialMapper;
import com.huake.erp.pm.dao.PmOutsourcingPackingBaseMapper;
import com.huake.erp.pm.dao.PmOutsourcingPackingMaterialMapper;
import com.huake.erp.pm.entity.PmOutsourcingIssue;
import com.huake.erp.pm.entity.PmOutsourcingIssueMaterial;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingOrderMaterial;
import com.huake.erp.pm.entity.PmOutsourcingOutbound;
import com.huake.erp.pm.entity.PmOutsourcingPackingBase;
import com.huake.erp.pm.service.wms.OutsourcingAllocationQueryService;
import com.huake.erp.pm.vo.req.PmOutsourcingIssueCoordinatorReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingIssueReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingIssueUpsertVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingIssueDetailRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingIssueMaterialRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingIssuePageRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingIssueRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingWarehouseRespVo;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.util.WmsAllocatedPositionUtil;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventorySkuTabRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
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
@Slf4j
public class PmOutsourcingIssueService extends ServiceImpl<PmOutsourcingIssueMapper, PmOutsourcingIssue> {
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private PmOutsourcingOrderGenerateService pmOutsourcingOrderGenerateService;
    @Resource
    private PmOutsourcingIssueMaterialService pmOutsourcingIssueMaterialService;
    @Resource
    private PmOutsourcingOrderMaterialService pmOutsourcingOrderMaterialService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private OutsourcingAllocationQueryService outsourcingAllocationQueryService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private PmOutsourcingPackingBaseMapper outsourcingPackingBaseMapper;
    @Resource
    private PmOutsourcingOutboundMapper outsourcingOutboundMapper;
    @Resource
    private PmOutsourcingPackingMaterialMapper outsourcingPackingMaterialMapper;
    @Resource
    private PmOutsourcingOutboundMaterialMapper outsourcingOutboundMaterialMapper;
    /**
     * 统计未完成的委外发料单数量
     *
     * @param orderId 委外订单id
     * @param issueId
     * @return 未完成的委外发料单数量
     */
    public int countUnCompleteIssue(Long orderId, Long issueId) {
        return baseMapper.countUnCompleteIssue(orderId, issueId);
    }

    /**
     * 分页查询
     *
     * @param reqVo 查询条件
     * @return 结果
     */
    public BaseResult<Page<PmOutsourcingIssuePageRespVo>> page(PmOutsourcingIssueReqVo reqVo) {
        Page<PmOutsourcingIssuePageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        setParam(reqVo, user);
        Page<PmOutsourcingIssuePageRespVo> result = baseMapper.page(page, reqVo);
        setUserName(result.getRecords(), user);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 新增委外发料单
     *
     * @param reqVo 请求参数
     * @return 结果
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingOrder.class, ids = "#reqVo.issue.sourceOrderId", statusColumn = "bill_status")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> insert(PmOutsourcingIssueUpsertVo reqVo) {
        PmOutsourcingIssue issue = reqVo.getIssue();
        ErrorCodeModel errorCode = pmOutsourcingOrderGenerateService.checkGenerateIssue(issue.getSourceOrderId(), NumberConstants.LONG_ZERO);
        if (Objects.nonNull(errorCode)) {
            return BaseResult.ofFail(errorCode);
        }

        PmOutsourcingIssue insertIssue = getIssue(issue);
        save(insertIssue);

        List<PmOutsourcingIssueMaterial> issueProductList = reqVo.getIssueMaterialList();
        pmOutsourcingIssueMaterialService.insertBatch(issue.getIssueId(), issueProductList);

        // 增加溯源记录
        wmsOrderTraceService.insert(BizSourceBillTypeEnum.OUTSOURCING_ISSUE, issue.getIssueId(),
                issue.getBillCode(), issue.getSourceOrderId());

        // 增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(insertIssue.getIssueId(), insertIssue.getBillCode(), reqVo.getWmsOrderRemark());
        return BaseResult.ofSuccess();
    }

    /**
     * 修改委外发料单
     *
     * @param reqVo 委外发料单参数
     * @return 结果
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingIssue.class, ids = "#reqVo.issue.issueId", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmOutsourcingIssue.class, ids = "#reqVo.issue.issueId")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> edit(PmOutsourcingIssueUpsertVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        PmOutsourcingIssue issue = reqVo.getIssue();

        // 校验是否可以修改
        ErrorCodeModel errorCodeModel = checkOrderData(issue.getIssueId());
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        PmOutsourcingIssue updateIssue = new PmOutsourcingIssue();
        BeanUtils.copyProperties(issue, updateIssue);
        updateIssue.setSourceOrderType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        if (Objects.isNull(updateIssue.getCooperationBy())) {
            updateIssue.setCooperationBy(NumberConstants.LONG_ZERO);
        }
        updateIssue.setUpdateBy(user.getUserId());
        updateIssue.setUpdateTime(new Date());
        if (Objects.isNull(updateIssue.getCooperationBy())) {
            updateIssue.setCooperationBy(user.getUserId());
        }
        updateById(updateIssue);

        // 物料信息更新
        pmOutsourcingIssueMaterialService.updateBatch(issue.getIssueId(), reqVo.getIssueMaterialList());

        // 删除溯源信息
        wmsOrderTraceService.delete(issue.getIssueId());
        // 增加溯源记录
        wmsOrderTraceService.insert(BizSourceBillTypeEnum.OUTSOURCING_ISSUE, issue.getIssueId(),
                issue.getBillCode(), issue.getSourceOrderId());
        return BaseResult.ofSuccess();
    }

    /**
     * 删除
     *
     * @param issueIdList 委外发料单ID
     * @return 返回数据
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingIssue.class, ids = "#issueIdList", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmOutsourcingIssue.class, ids = "#issueIdList")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> issueIdList) {
        if (CollUtil.isEmpty(issueIdList)) {
            return BaseResult.ofSuccess();
        }

        List<PmOutsourcingIssue> pmOutsourcingIssues = listByIds(issueIdList);

        // 状态判断
        if (!pmOutsourcingIssues.stream()
                .allMatch(item -> Objects.equals(item.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                        && PcsFlowStateEnum.NONE_COMMIT.getCode().equals(item.getFlowStatus()))) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_ISSUE_FLOW_STATE_ERROR);
        }

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 删除生产领料单信息
        QuickSqlUtil.deleteBatch(ColumnUtil.getFieldNameToUnderlineCase(PmOutsourcingIssue::getBillCode),
                ColumnUtil.getFieldNameToUnderlineCase(PmOutsourcingIssue::getIssueId), issueIdList, user.getUserId(), baseMapper);

        // 删除溯源信息
        wmsOrderTraceService.delete(issueIdList);

        //删除该订单相关的所有备注
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(issueIdList, BizSourceBillTypeEnum.OUTSOURCING_ISSUE.getValue());
        return BaseResult.ofSuccess();
    }

    /**
     * 获取详情
     *
     * @param issueId 委外发料单id
     * @return 委外发料单详情
     */
    public BaseResult<PmOutsourcingIssueDetailRespVo> getDetail(Long issueId) {
        PmOutsourcingIssue issue = getById(issueId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(issue)
                || !Objects.equals(issue.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_ISSUE_NOT_EXIST);
        }

        PmOutsourcingIssueDetailRespVo result = new PmOutsourcingIssueDetailRespVo();
        result.setIssue(getIssueResp(issue));
        result.setMaterialList(pmOutsourcingIssueMaterialService.listMaterialByIssueId(issueId));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 变更协作人信息
     *
     * @param reqVo 查询参数
     * @return 结果
     */
    public BaseResult<Object> updateBatchCoordinator(PmOutsourcingIssueCoordinatorReqVo reqVo) {
        List<PmOutsourcingIssue> result = Lists.newArrayList();
        SecurityUserInfo user = SecurityUtil.getUser();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(reqVo.getOrderIds())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CANCEL_VOID_NUMBER_ERROR);
            }
            // 根据订单id获取订单信息
            List<PmOutsourcingIssue> pmOutsourcingIssueList = listByIds(reqVo.getOrderIds());
            result.addAll(pmOutsourcingIssueList);
        } else {
            PmOutsourcingIssueReqVo issueReqVo = reqVo.getReqVo();
            setParam(issueReqVo, user);
            Page<PmOutsourcingIssuePageRespVo> page = new Page<>(NumberConstants.INTEGER_ONE, Integer.MAX_VALUE);
            Page<PmOutsourcingIssuePageRespVo> orderPage = baseMapper.page(page, issueReqVo);
            result.addAll(orderPage.getRecords());
        }
        if (CollUtil.isEmpty(result)) {
            return BaseResult.ofSuccess();
        }
        List<Long> idList = result.stream().map(PmOutsourcingIssue::getIssueId).toList();
        return QuickSqlUtil.updateBatchCoordinator(baseMapper, idList, reqVo.getCooperationBy(),
                ColumnUtil.getFieldNameToUnderlineCase(PmOutsourcingIssue::getIssueId));
    }

    /**
     * 查询仓库信息
     *
     * <p>按委外发料单溯源上游委外订单，以委外订单物料行为占用行查询 WMS
     * 行级分配事实，返参为"外层产品信息 + SKU 页签"结构（2026-08-27 对齐
     * 拣配包装 allocation/detail）。订单数量为委外订单物料行应发料数量，
     * 拣配数量取已完成拣配单确认量合计，发货数量仅在下游委外出库单全部
     * 完成后赋值（未完成时保持空由前端展示为"-"）。</p>
     *
     * @param issueId    委外发料单id
     * @param materialId 物料id
     * @return 仓库信息
     */
    public BaseResult<PmOutsourcingWarehouseRespVo> queryPdInfoFromPosition(
            Long issueId, Long materialId) {
        PmOutsourcingIssue pmOutsourcingIssue = getById(issueId);
        if (Objects.isNull(pmOutsourcingIssue)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_ISSUE_NOT_EXIST);
        }
        // 查询产品信息
        List<PmOutsourcingIssueMaterialRespVo> materialList = pmOutsourcingIssueMaterialService.listMaterialByIssueId(issueId);
        materialList = materialList.stream()
                .filter(materialTmp -> Objects.equals(materialTmp.getMaterialId(), materialId)).toList();
        if (CollUtil.isEmpty(materialList)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_ISSUE_MATERIAL_NOT_EXIST);
        }
        // 溯源上游委外订单，按委外订单物料行查询 WMS 行级分配事实
        PmOutsourcingOrder order = pmOutsourcingOrderGenerateService.getById(pmOutsourcingIssue.getSourceOrderId());
        if (order == null) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_POSITION_ERROR);
        }
        Map<Long, List<AllocatedInventoryRespDto>> allocationsByLine = outsourcingAllocationQueryService
                .queryByMaterialLines(order, materialList.stream()
                        .map(PmOutsourcingIssueMaterial::getOutsourcingMaterialId).toList());
        // 发料单自身页面：效期冻结基准按发料单提交状态计算
        return getBasePosition(allocationsByLine, materialList, pmOutsourcingIssue,
                WmsAllocatedPositionUtil.toBaseDate(pmOutsourcingIssue.getUpdateTime()),
                PcsFlowStateEnum.pendingAfter(pmOutsourcingIssue.getFlowStatus()));
    }

    /**
     * 查询仓库信息
     *
     * <p>返参为"外层产品信息 + SKU 页签"结构（对齐拣配包装 allocation/detail），
     * 同一 SKU 多条物料行的分配明细合并为一个页签。效期冻结基准按当前查看的
     * 下游单据自身提交状态计算：下游单据未提交时时效期实时展示。拣配数量取
     * 已完成拣配单确认量合计，发货数量仅在下游委外出库单全部完成后赋值
     * （未完成时保持空由前端展示为"-"）。</p>
     *
     * @param billId  下游单据订单id
     * @param skuPdId 产品id
     * @return 仓库信息
     */
    public BaseResult<PmOutsourcingWarehouseRespVo> queryPdInfoPosition(Long billId, Long skuPdId) {
        // 通过订单朔源 查询委外订单信息
        List<WmsOrderTrace> wmsOrderTraces = wmsOrderTraceService.queryTrace(WmsOrderTraceDirectionEnum.FORWARD.getValue(),
                Lists.newArrayList(BizSourceBillTypeEnum.OUTSOURCING_ISSUE.getValue()), billId);

        if (CollUtil.isEmpty(wmsOrderTraces)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_POSITION_ERROR);
        }
        Long orderId = wmsOrderTraces.get(0).getOrderId();
        PmOutsourcingIssue pmOutsourcingIssue = getById(orderId);
        if (Objects.isNull(pmOutsourcingIssue)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_POSITION_ERROR);
        }

        // 查询产品信息
        List<PmOutsourcingIssueMaterialRespVo> materialList = pmOutsourcingIssueMaterialService.listMaterialByIssueId(pmOutsourcingIssue.getIssueId());
        List<PmOutsourcingIssueMaterialRespVo> matchedMaterials = materialList.stream()
                .filter(materialTmp -> Objects.equals(materialTmp.getSkuPdId(), skuPdId)).toList();
        if (CollUtil.isEmpty(matchedMaterials)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_ISSUE_MATERIAL_NOT_EXIST);
        }
        PmOutsourcingOrder order = pmOutsourcingOrderGenerateService.getById(pmOutsourcingIssue.getSourceOrderId());
        if (order == null) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_POSITION_ERROR);
        }
        Map<Long, List<AllocatedInventoryRespDto>> allocationsByLine = outsourcingAllocationQueryService
                .queryByMaterialLines(order, matchedMaterials.stream()
                        .map(PmOutsourcingIssueMaterial::getOutsourcingMaterialId).toList());
        // 下游单据视角的效期冻结基准取“当前查看的单据”自身状态，而不是上游发料单：
        // 发料单在下游单据存在时必然已审批通过，若按发料单冻结，未提交的下游单据会一直展示冻结效期而非实时值。
        // 雪花 ID 全局唯一，按表探测不会误判；两个表都未命中说明是新增态（前端传的是发料单 ID），按未提交实时展示
        PmOutsourcingPackingBase packing = outsourcingPackingBaseMapper.selectById(billId);
        PmOutsourcingOutbound outbound = packing == null ? outsourcingOutboundMapper.selectById(billId) : null;
        LocalDate submittedDate;
        boolean submitted;
        if (packing != null) {
            submittedDate = WmsAllocatedPositionUtil.toBaseDate(packing.getUpdateTime());
            submitted = PcsFlowStateEnum.pendingAfter(packing.getFlowStatus());
        } else if (outbound != null) {
            submittedDate = WmsAllocatedPositionUtil.toBaseDate(outbound.getUpdateTime());
            submitted = PcsFlowStateEnum.pendingAfter(outbound.getFlowStatus());
        } else {
            // 新增态单据尚未落库：时效期按实时口径展示
            submittedDate = null;
            submitted = false;
        }
        return getBasePosition(allocationsByLine, matchedMaterials, pmOutsourcingIssue, submittedDate, submitted);

    }

    /**
     * 获取仓库信息
     *
     * <p>组装"外层产品信息 + SKU 页签"结构：物料行按去重 SKU 合并分配明细，
     * 同一 SKU 多条物料行只生成一个页签（明细按仓库、仓位、批次聚合）；
     * 外层订单数量为各物料行合计，待分配数量按发料需求合计计算。
     * 剩余有效天数的冻结基准由调用方传入：发料单自身页面按发料单提交状态冻结，
     * 下游单据视角按当前查看的下游单据提交状态冻结，未提交单据保持实时口径。
     * 拣配数量、发货数量按查询派生的执行事实取值：拣配数量=已完成拣配单物料行
     * send_num 合计（真实累计拣配量，出库后不归零，尚无完成拣配时保持空由前端
     * 展示为"-"）；发货数量
     * 仅在下游委外出库单全部完成后取已完成出库单物料行 send_num 合计，未完成或
     * 尚无出库单时保持空，由前端展示为"-"，避免把订单数量误读成已发货数量。</p>
     *
     * @param allocationsByLine  WMS 分配数据
     * @param materialList       仓库仓位信息
     * @param pmOutsourcingIssue 委外发料单信息
     * @param submittedDate      剩余有效天数冻结基准日（已提交单据的更新时间）
     * @param submitted          冻结开关，当前查看单据是否已提交
     * @return 仓库信息
     */
    private BaseResult<PmOutsourcingWarehouseRespVo> getBasePosition(
            Map<Long, List<AllocatedInventoryRespDto>> allocationsByLine,
                                                                        List<PmOutsourcingIssueMaterialRespVo> materialList,
                                                                        PmOutsourcingIssue pmOutsourcingIssue,
                                                                        LocalDate submittedDate, boolean submitted) {
        if (allocationsByLine.isEmpty()) {
            return BaseResult.ofFail(PmErrorCode.PM_REQUISITION_MATERIAL_PRODUCT_FREEZE_NOT_EXIST);
        }
        // 发货数量门禁锚定发料单：弹窗数量是发料单维度汇总，出库完成状态按发料单
        // 下游全部委外出库单判定（作废、作废中不参与）
        boolean outboundCompleted = outsourcingOutboundAllCompleted(pmOutsourcingIssue.getIssueId());

        //获取产品档案sku信息
        List<Long> skuPdIds = materialList.stream().map(PmOutsourcingIssueMaterial::getSkuPdId).distinct().toList();
        List<PdSkuPageVo> skuPageVos = pdInfoSkuService.getSkuInfoBySkuIds(skuPdIds);
        if (CollUtil.isEmpty(skuPageVos)) {
            return BaseResult.ofFail(PmErrorCode.PM_REQUISITION_MATERIAL_PRODUCT_SEL_ERROR);
        }
        Map<Long, String> supplierNameMap = skuPageVos.stream()
                .collect(Collectors.toMap(PdSkuPageVo::getSkuPdId, PdSkuPageVo::getSupplierName));
        // 获取委外订单的发料信息
        List<Long> outsourcingOrderMaterialIdList = materialList.stream().map(PmOutsourcingIssueMaterial::getOutsourcingMaterialId).toList();
        List<PmOutsourcingOrderMaterial> pmOutsourcingOrderMaterialList = pmOutsourcingOrderMaterialService.listByIds(outsourcingOrderMaterialIdList);
        Map<Long, BigDecimal> outsourcingOrderMaterialMap = pmOutsourcingOrderMaterialList.stream()
                .collect(Collectors.toMap(PmOutsourcingOrderMaterial::getMaterialId, PmOutsourcingOrderMaterial::getIssueMaterialQuantity));

        // 逐行校验分配事实并按去重 SKU 合并分配明细，页签以 SKU 为键不能重复
        Map<Long, List<AllocatedInventoryRespDto>> allocationsBySku = new LinkedHashMap<>();
        for (PmOutsourcingIssueMaterial productSkuInfo : materialList) {
            List<AllocatedInventoryRespDto> list = allocationsByLine.get(productSkuInfo.getOutsourcingMaterialId());
            if (CollUtil.isEmpty(list)) {
                return BaseResult.ofFail(PmErrorCode.PM_REQUISITION_MATERIAL_PRODUCT_FREEZE_NOT_EXIST);
            }
            allocationsBySku.computeIfAbsent(productSkuInfo.getSkuPdId(), key -> new ArrayList<>()).addAll(list);
        }
        PmOutsourcingIssueMaterial firstMaterial = materialList.get(0);
        PmOutsourcingWarehouseRespVo result = new PmOutsourcingWarehouseRespVo();
        result.setPdId(firstMaterial.getPdId());
        result.setPdCode(firstMaterial.getPdCode());
        result.setPdCnName(firstMaterial.getPdCnName());
        result.setMeterUnitName(firstMaterial.getMeterUnitName());
        result.setOrderNum(materialList.stream().map(row -> outsourcingOrderMaterialMap.get(row.getOutsourcingMaterialId()))
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
        // 发货数量仅在下游委外出库单全部完成后才赋值（此时发料单必然已审批通过）：
        // 取已完成出库单物料行 send_num 合计（真实出库事实），
        // 未完成或尚无出库单时保持空由前端展示为"-"，避免把订单数量误读成已发货数量
        if (outboundCompleted) {
            result.setShipmentNum(outsourcingOutboundMaterialMapper.sumCompletedSendNum(
                    pmOutsourcingIssue.getIssueId(), firstMaterial.getSkuPdId()));
        }
        result.setSupplierName(supplierNameMap.get(firstMaterial.getSkuPdId()));
        List<WmsAllocatedInventorySkuTabRespVo> skuTabs = new ArrayList<>();
        boolean batchManagementEnabled = outsourcingAllocationQueryService.batchManagementEnabled();
        for (Map.Entry<Long, List<AllocatedInventoryRespDto>> entry : allocationsBySku.entrySet()) {
            // 页签 SKU 编码取首行物料行快照，同 SKU 行编码一致
            String skuPdCode = materialList.stream()
                    .filter(row -> Objects.equals(row.getSkuPdId(), entry.getKey())).findFirst()
                    .map(PmOutsourcingIssueMaterial::getSkuPdCode).orElse(null);
            skuTabs.add(outsourcingAllocationQueryService.buildSkuTab(
                    entry.getKey(), skuPdCode, entry.getValue(), batchManagementEnabled,
                    submittedDate, submitted));
        }
        result.setSkuTabs(skuTabs);
        // 待分配数量按本发料单物料行的发料需求合计计算
        List<AllocatedInventoryRespDto> mergedAllocations = allocationsBySku.values().stream()
                .flatMap(List::stream).toList();
        BigDecimal demandQuantity = materialList.stream().map(PmOutsourcingIssueMaterial::getIssueMaterialQuantity)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        outsourcingAllocationQueryService.applyPosition(result, mergedAllocations, demandQuantity);
        // 拣配数量覆盖实时"已拣待发"口径（该口径在出库完成后归零）：取已完成拣配单
        // 物料行 send_num 合计（真实累计拣配量，出库后不归零），尚无完成拣配时
        // 置空由前端展示为"-"
        BigDecimal pickedQuantity = outsourcingPackingMaterialMapper.sumCompletedSendNum(
                pmOutsourcingIssue.getIssueId(), firstMaterial.getSkuPdId());
        result.setPickedQuantity(pickedQuantity != null && pickedQuantity.compareTo(BigDecimal.ZERO) > 0
                ? pickedQuantity : null);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 判断发料单下游的委外出库单是否全部完成
     *
     * <p>沿订单链从委外发料单向后追溯委外出库单；已作废、作废中的出库单不参与
     * 判断。尚无出库单或存在未完成出库单时视为未完成，此时仓位弹窗的发货数量
     * 展示为"-"。</p>
     *
     * @param issueId 委外发料单id
     * @return 下游委外出库单是否全部已完成
     */
    private boolean outsourcingOutboundAllCompleted(Long issueId) {
        List<WmsOrderTrace> traces = wmsOrderTraceService.queryTrace(WmsOrderTraceDirectionEnum.BACKWARD.getValue(),
                Lists.newArrayList(BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue()), issueId);
        if (CollUtil.isEmpty(traces)) {
            return false;
        }
        List<Long> outboundIds = traces.stream().map(WmsOrderTrace::getOrderId).distinct().toList();
        // 已作废、作废中的出库单不参与完成判断
        List<PmOutsourcingOutbound> effectiveOutbounds = outsourcingOutboundMapper.selectBatchIds(outboundIds).stream()
                .filter(item -> !BizOrderStatusEnum.CANCEL_AND_TO_CANCEL_STATUS.contains(item.getBillStatus()))
                .toList();
        return CollUtil.isNotEmpty(effectiveOutbounds) && effectiveOutbounds.stream()
                .allMatch(item -> Objects.equals(item.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()));
    }

    /**
     * 根据委外订单获取已发料信息
     *
     * @param orderId 委外订单id
     * @return 已发料信息
     */
    public Map<Long, BigDecimal> materialIssueMaterialQuantity(Long orderId) {
        return pmOutsourcingIssueMaterialService.materialIssueMaterialQuantity(orderId);
    }

    /**
     * 设置查询参数
     *
     * @param reqVo 查询参数
     * @param user
     */
    public void setParam(PmOutsourcingIssueReqVo reqVo, SecurityUserInfo user) {
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (Objects.nonNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
    }

    /**
     * 获取委外发料单
     *
     * @param issue 委外发料单
     * @return 委外发料单
     */
    private PmOutsourcingIssue getIssue(PmOutsourcingIssue issue) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        PmOutsourcingIssue pmOutsourcingIssue = new PmOutsourcingIssue();
        BeanUtils.copyProperties(issue, pmOutsourcingIssue);
        pmOutsourcingIssue.setSourceOrderType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        pmOutsourcingIssue.setIssueId(IdWorker.getId());
        issue.setIssueId(pmOutsourcingIssue.getIssueId());
        // 获取编码
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.OUTSOURCING_ISSUE,
                BizSourceBillTypeEnum.OUTSOURCING_ISSUE,
                pmOutsourcingIssue.getIssueId(), pmOutsourcingIssue.getBillCode(), user.getOrgId(), user.getTenantId());
        pmOutsourcingIssue.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        issue.setBillCode(pmOutsourcingIssue.getBillCode());
        pmOutsourcingIssue.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        pmOutsourcingIssue.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        pmOutsourcingIssue.setOrgId(user.getOrgId());
        pmOutsourcingIssue.setTenantId(user.getTenantId());
        pmOutsourcingIssue.setCreateBy(user.getUserId());
        pmOutsourcingIssue.setCreateTime(new Date());
        pmOutsourcingIssue.setUpdateBy(user.getUserId());
        pmOutsourcingIssue.setUpdateTime(new Date());
        pmOutsourcingIssue.setShipmentStatus(WmsShipmentStatusEnum.NO_OUTBOUND.getStatus());
        pmOutsourcingIssue.setIssueType(0);
        return pmOutsourcingIssue;
    }

    /**
     * 设置用户名
     *
     * @param records 委外发料单列表
     * @param user
     */
    private void setUserName(List<PmOutsourcingIssuePageRespVo> records, SecurityUserInfo user) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> userIdList = records.stream().map(PmOutsourcingIssuePageRespVo::getCreateBy).filter(Objects::nonNull).collect(Collectors.toList());
        userIdList.addAll(records.stream().map(PmOutsourcingIssuePageRespVo::getCooperationBy).filter(Objects::nonNull).toList());

        List<SysUser> sysUsersList = sysUserService.listByIds(userIdList);
        Map<Long, String> userNameMap = sysUsersList.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
        Locale locale = UserLocaleContextHolder.getLocale();
        userNameMap.put(CommonConstants.SYSTEM_BY, i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));

        for (PmOutsourcingIssuePageRespVo r : records) {
            r.setCreateName(userNameMap.get(r.getCreateBy()));
            r.setCooperationName(userNameMap.get(r.getCooperationBy()));
        }
    }

    /**
     * 获取委外发料单基础信息
     *
     * @param issue 委外发料单
     * @return 委外发料单基础信息
     */
    private PmOutsourcingIssueRespVo getIssueResp(PmOutsourcingIssue issue) {
        PmOutsourcingIssueRespVo issueResp = new PmOutsourcingIssueRespVo();
        BeanUtils.copyProperties(issue, issueResp);
        List<Long> userIdList = Arrays.asList(issue.getCooperationBy(), issue.getCreateBy());

        // 实时获取用户名信息
        List<SysUser> sysUsersList = sysUserService.listByIds(userIdList);
        Map<Long, String> userNameMap = sysUsersList.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
        userNameMap.put(CommonConstants.SYSTEM_BY, i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
        issueResp.setCreateName(userNameMap.get(issue.getCreateBy()));
        issueResp.setCooperationName(userNameMap.get(issue.getCooperationBy()));
        return issueResp;
    }


    private ErrorCodeModel checkOrderData(Long issueId) {
        PmOutsourcingIssue issue = getById(issueId);
        if (Objects.isNull(issue)) {
            return PmErrorCode.PM_OUTSOURCING_ISSUE_NOT_EXIST;
        }

        List<Integer> flowStateList = Arrays.asList(PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.PENDING.getCode(), PcsFlowStateEnum.EMPTY.getCode());
        if (flowStateList.contains(issue.getFlowStatus())) {
            return PmErrorCode.PM_OUTSOURCING_ISSUE_FLOW_ERROR;
        }

        List<Integer> billStatusList = Arrays.asList(BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue());
        if (!billStatusList.contains(issue.getBillStatus())) {
            return PmErrorCode.PM_OUTSOURCING_ISSUE_FLOW_ERROR;
        }
        return null;
    }

    /**
     * 查询可用于生成委外拣配单的委外发料单分页（拣配选单）。
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 可用发料单分页
     */
    public Page<PmOutsourcingIssue> packingSelectUsefulList(Page<PmOutsourcingIssuePageRespVo> page, PageVO reqVo) {
        return baseMapper.packingSelectUsefulList(page, reqVo);
    }
}
