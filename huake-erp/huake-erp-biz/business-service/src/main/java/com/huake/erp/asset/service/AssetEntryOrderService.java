package com.huake.erp.asset.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.asset.dao.AssetEntryDetailMapper;
import com.huake.erp.asset.dao.AssetEntryOrderMapper;
import com.huake.erp.asset.dao.AssetEntrySnMapper;
import com.huake.erp.asset.dao.AssetPurchaseDetailMapper;
import com.huake.erp.asset.dao.AssetPurchaseOrderMapper;
import com.huake.erp.asset.dao.AssetStandardItemMapper;
import com.huake.erp.asset.entity.AssetEntryDetail;
import com.huake.erp.asset.entity.AssetEntryOrder;
import com.huake.erp.asset.entity.AssetEntrySn;
import com.huake.erp.asset.entity.AssetPurchaseDetail;
import com.huake.erp.asset.entity.AssetPurchaseOrder;
import com.huake.erp.asset.entity.AssetStandardItem;
import com.huake.erp.asset.enums.AssetCategoryHostTypeEnum;
import com.huake.erp.asset.enums.AssetEntryProgressEnum;
import com.huake.erp.asset.enums.AssetEntryTypeEnum;
import com.huake.erp.asset.service.AssetSubmitValidator.Column;
import com.huake.erp.asset.vo.req.AssetEntryDetailReqVo;
import com.huake.erp.asset.vo.req.AssetEntryListSubmitVo;
import com.huake.erp.asset.vo.req.AssetEntryOrderBaseVo;
import com.huake.erp.asset.vo.req.AssetEntryOrderPageVo;
import com.huake.erp.asset.vo.req.AssetEntryOrderReqVo;
import com.huake.erp.asset.vo.req.AssetPurchaseOrderPageVo;
import com.huake.erp.asset.vo.resp.AssetEntryDetailResp;
import com.huake.erp.asset.vo.resp.AssetEntryOrderDetailResp;
import com.huake.erp.asset.vo.resp.AssetEntryOrderListResp;
import com.huake.erp.asset.vo.resp.AssetPurchaseSelectResp;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.AssetErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 资产入库单 服务实现类
 * <p>
 * 两条生成链路：采购单审核通过自动生成（createFromPurchaseOrder）、入库单审核通过后按采购剩余量自动拆单
 * （approved 回调里的 splitRemainder），加上用户手工新增；
 * 前两条的明细数量都取「采购数量 − 已入库数量」，SN 不往下带。
 * 审核通过回调里逐件建档并按已审核入库单重算 entered_num（重算而非累加，重复回调不会翻倍）。
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Slf4j
@Service
@FileObjTypeData(objType = FileObjTypeEnum.ASSET_ENTRY_FILE)
public class AssetEntryOrderService extends ServiceImpl<AssetEntryOrderMapper, AssetEntryOrder>
        implements IService<AssetEntryOrder>, IFileObjService {

    private static final String NAMES_SEPARATOR = ",";
    private static final Long NULL_SENTINEL_ID = 0L;
    private static final Integer ENTRY_HOST_TYPE = AssetCategoryHostTypeEnum.ENTRY_DETAIL.getValue();
    private static final Integer PURCHASE_HOST_TYPE = AssetCategoryHostTypeEnum.PURCHASE_DETAIL.getValue();
    private static final Integer PURCHASE_SOURCE_BILL_TYPE = BizSourceBillTypeEnum.ASSET_PURCHASE_ORDER.getValue();
    private static final Integer PURCHASE_ENTRY_TYPE = AssetEntryTypeEnum.PURCHASE.getValue();
    private static final List<Integer> DELETABLE_FLOW_STATES =
            Arrays.asList(PcsFlowStateEnum.NONE_COMMIT.getCode(), PcsFlowStateEnum.REJECTED.getCode());
    /**
     * 「占用中」的入库单：未提交/审批中/驳回/退回。采购单审核通过回调只在没有占用中单据时补生成入库单，
     * 并发窗口由采购单头行锁 + 在途单据的 FOR UPDATE 读串行化（见 {@link #lockPurchaseOrder}）
     */
    private static final List<Integer> OPEN_FLOW_STATES = Arrays.asList(PcsFlowStateEnum.PENDING.getCode(),
            PcsFlowStateEnum.NONE_COMMIT.getCode(), PcsFlowStateEnum.REJECTED.getCode(),
            PcsFlowStateEnum.RETURNED.getCode());
    /**
     * 「占用数量」的入库单：审核通过（已入库）+ 未提交/审批中（在途）。提交时本单拆单链上同一采购明细的
     * 这几类单据入库数量要一并计入，否则本单与拆出的子单各自按剩余量校验、审核通过后合计就会超过采购数量；
     * 链外的其它入库单不参与（见 {@link #sumQtyWithinLineage}）；驳回/退回不占用，否则被驳回后无法另起一单
     */
    private static final List<Integer> QUOTA_FLOW_STATES = Arrays.asList(PcsFlowStateEnum.AGREED.getCode(),
            PcsFlowStateEnum.PENDING.getCode(), PcsFlowStateEnum.NONE_COMMIT.getCode());
    private static final List<Integer> APPROVED_FLOW_STATES = List.of(PcsFlowStateEnum.AGREED.getCode());

    @Resource
    private AssetSubmitValidator assetSubmitValidator;
    @Resource
    private AssetEntryDetailMapper assetEntryDetailMapper;
    @Resource
    private AssetEntrySnMapper assetEntrySnMapper;
    @Resource
    private AssetPurchaseDetailMapper assetPurchaseDetailMapper;
    @Resource
    private AssetPurchaseOrderMapper assetPurchaseOrderMapper;
    @Resource
    private AssetStandardItemMapper assetStandardItemMapper;
    @Resource
    private AssetCategoryRelService categoryRelService;
    @Resource
    private AssetCategoryService assetCategoryService;
    @Resource
    private AssetDataScopeService assetDataScopeService;
    @Resource
    private AssetFunnelNullTextService funnelNullTextService;
    @Resource
    private AssetInfoService assetInfoService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private ProcessOperation processOperation;

    /**
     * 入库单分页
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    public BaseResult<Page<AssetEntryOrderListResp>> getEntryOrderPage(AssetEntryOrderPageVo pageVo) {
        long pageNum = ObjectUtil.defaultIfNull(pageVo.getPageNum(), CommonConstants.DEFAULT_PAGE_NUM).longValue();
        long pageSize = ObjectUtil.defaultIfNull(pageVo.getPageSize(), CommonConstants.DEFAULT_PAGE_SIZE).longValue();
        prepareQuery(pageVo);
        Page<AssetEntryOrderListResp> data = baseMapper.findOrderPage(new Page<>(pageNum, pageSize), pageVo);
        fillListRecords(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 制单人漏斗
     *
     * @param pageVo 入参
     * @return 候选制单人
     */
    public BaseResult<Page<SysUser>> funnelPrepared(AssetEntryOrderPageVo pageVo) {
        pageVo.setPreparedByList(null);
        prepareQuery(pageVo);
        Page<SysUser> data = baseMapper.funnelPrepared(funnelPage(pageVo), pageVo);
        nullNameToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 制单部门漏斗
     *
     * @param pageVo 入参
     * @return 候选制单部门
     */
    public BaseResult<Page<SysDept>> funnelPreparedDept(AssetEntryOrderPageVo pageVo) {
        pageVo.setPreparedDeptList(null);
        prepareQuery(pageVo);
        Page<SysDept> data = baseMapper.funnelPreparedDept(funnelPage(pageVo), pageVo);
        nullDeptNameToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 验收人漏斗
     *
     * @param pageVo 入参
     * @return 候选验收人
     */
    public BaseResult<Page<SysUser>> funnelAcceptUser(AssetEntryOrderPageVo pageVo) {
        pageVo.setAcceptUserList(null);
        prepareQuery(pageVo);
        Page<SysUser> data = baseMapper.funnelAcceptUser(funnelPage(pageVo), pageVo);
        nullNameToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 验收部门漏斗
     *
     * @param pageVo 入参
     * @return 候选验收部门
     */
    public BaseResult<Page<SysDept>> funnelAcceptDept(AssetEntryOrderPageVo pageVo) {
        pageVo.setAcceptDeptList(null);
        prepareQuery(pageVo);
        Page<SysDept> data = baseMapper.funnelAcceptDept(funnelPage(pageVo), pageVo);
        nullDeptNameToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 漏斗候选值分页参数：入参与列表同一套，缺省第 1 页 10 条（条数由前端控制）
     */
    private <T> Page<T> funnelPage(AssetEntryOrderPageVo pageVo) {
        long pageNum = ObjectUtil.defaultIfNull(pageVo.getPageNum(), CommonConstants.DEFAULT_PAGE_NUM).longValue();
        long pageSize = ObjectUtil.defaultIfNull(pageVo.getPageSize(), CommonConstants.DEFAULT_PAGE_SIZE).longValue();
        return new Page<>(pageNum, pageSize);
    }

    /**
     * 入库单详情（头 + 明细 + 件级 SN；附件由附件接口按 objId 单独回显）
     *
     * @param entryId 主键
     * @return 详情
     */
    public BaseResult<AssetEntryOrderDetailResp> getEntryOrderDetail(Long entryId) {
        AssetEntryOrder order = assetDataScopeService.requireEntryOrderForRead(entryId);
        AssetEntryOrderDetailResp resp = new AssetEntryOrderDetailResp();
        BeanUtil.copyProperties(order, resp);
        resp.setEntryTypeName(AssetEntryTypeEnum.getDesc(order.getEntryType()));
        resp.setDetails(toDetailResp(selectDetails(CollUtil.toList(entryId))));
        resp.setCreateName(mapUserNames(CollUtil.toList(order.getCreateBy())).get(order.getCreateBy()));
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 暂存入库单：仅取号与落库，不做必填校验；SN 行数按入参原样落库（允许与入库数量不等）
     *
     * @param reqVo 入参
     * @return 详情
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<AssetEntryOrderDetailResp> addEntryOrder(AssetEntryOrderReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetEntryOrderBaseVo base = reqVo.getBase();
        Long entryId = IdWorker.getId();
        AssetEntryOrder order = buildOrder(base, user);
        order.setEntryId(entryId);
        order.setBillCode(resolveBillCode(base.getBillCode(), entryId, user, null));
        order.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        Map<Long, AssetPurchaseDetail> purchaseDetails = requirePurchaseDetails(order, reqVo.getDetails());
        baseMapper.insert(order);
        rebuildDetails(order, reqVo.getDetails(), user, false, purchaseDetails);
        return getEntryOrderDetail(entryId);
    }

    /**
     * 修改入库单：审批中不可编辑，明细与件级 SN 覆盖式重建
     *
     * @param reqVo 入参
     * @return 修改条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> editEntryOrder(AssetEntryOrderReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetEntryOrderBaseVo base = reqVo.getBase();
        AssetEntryOrder order = requireEditableOrder(base.getEntryId(), user);
        Long entryId = order.getEntryId();
        AssetEntryOrder head = buildHead(base, user, order);
        Map<Long, AssetPurchaseDetail> purchaseDetails = requirePurchaseDetails(head, reqVo.getDetails());
        int rows = baseMapper.update(head, clearableWrapper(base, entryId));
        rebuildDetails(head, reqVo.getDetails(), user, false, purchaseDetails);
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 提交入库单：先落库（新增或修改）再按库里的行做提交校验，最后发起审批；未部署审批流直接阻断，
     * 否则 modelId 为空会走 autoAgree 回调静默通过并直接建档
     *
     * @param reqVo 入参（已由 SubmitGroup 校验表头与明细必填）
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submitEntryOrder(AssetEntryOrderReqVo reqVo) {
        AssetEntryOrderBaseVo base = reqVo.getBase();
        requireApprovalDeployed(base.getInstanceId());
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetEntryOrder order = BizCommonCheckUtils.isNewOrder(base.getEntryId())
                ? saveForSubmit(reqVo, user)
                : updateForSubmit(reqVo, user);
        // 落库后按库里的最终值校验，再用同一份行补齐件级 SN（校验本身不写库）
        AssetEntryOrder stored = baseMapper.selectById(order.getEntryId());
        padSnRowsToQty(stored, validateSubmitReady(stored));
        startFlow(order);
        return BaseResult.ofSuccess();
    }

    /**
     * 列表提交入库单：列表上没有表单，入参只有主键与流程 id，两个 id 都是硬性必传；
     * 跳过落库，头表必填（单据日期、采购入库还要供应商）、明细行完整性、采购明细归属与超量、
     * 分类授权一律按库里的行判，与详情页提交共用 {@link #validateSubmitReady}；
     * 件级 SN 行也在这条链路上补齐到入库数量（暂存按 snList 长度落行，不补齐的话逐件建档会少建件）
     *
     * @param submitVo 入参（主键 + 审批流模型 id）
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> listSubmitEntryOrder(AssetEntryListSubmitVo submitVo) {
        Long entryId = Objects.isNull(submitVo) ? null : submitVo.getEntryId();
        if (ObjectUtil.isEmpty(entryId)) {
            throw new ServiceException(AssetErrorCode.ASSET_ENTRY_ID_NOT_NULL);
        }
        requireApprovalDeployed(submitVo.getInstanceId());
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetEntryOrder order = requireEditableOrder(entryId, user);
        padSnRowsToQty(order, validateSubmitReady(order));
        // 同采购单：发起参数的 modelId 取行上的 instance_id，列表提交必须先把请求带进来的流程 id 落回这列
        baseMapper.update(null, new LambdaUpdateWrapper<AssetEntryOrder>()
                .set(AssetEntryOrder::getInstanceId, submitVo.getInstanceId())
                .eq(AssetEntryOrder::getEntryId, entryId));
        order.setInstanceId(submitVo.getInstanceId());
        startFlow(order);
        return BaseResult.ofSuccess();
    }

    /**
     * 审批流部署预检：未选流程（null/0）直接拒绝，否则框架按 autoAgreeIfNoApprove 默认值放行，
     * 单据会「提交即通过」并立刻逐件建档
     *
     * @param instanceId 前端流程选择组件回传的审批流模型 id
     */
    private void requireApprovalDeployed(Long instanceId) {
        if (!BizCommonCheckUtils.isEnableApproval(instanceId)) {
            throw new ServiceException(AssetErrorCode.ASSET_ENTRY_APPROVAL_NOT_DEPLOYED);
        }
    }

    /**
     * 发起审批：状态列由框架在发起时写，终态由回调写
     *
     * @param order 单据头
     */
    private void startFlow(AssetEntryOrder order) {
        processOperation.createProcess(buildSubmitParam(order))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .addTrigger(PcsHiTriggerEnum.RETURN, this::refused)
                .setStateColumn(AssetEntryOrder::getFlowStatus)
                .start();
    }

    /**
     * 提交侧全量校验（按库里的行判，不看请求体）：单据日期非空 → 采购入库必须带源单且供应商非空 →
     * 至少一行明细 → 逐行资产名称/资产信息非空、数量不得为负且全单至少一行数量大于 0、采购入库每行必须挂采购明细 →
     * 标准物存在且属本组织 → 全单分类并在授权可见集内 → 采购明细归属与超量（含在途）→ 件级 SN 补齐到 qty。
     * <p>
     * 金额（单价、行金额）不参与校验，与采购单同一口径：信任前端，不复算也不校勾稽（TDD §6.2「不校」行）。
     * 详情页提交已按入参跑过一遍 {@link #requireSubmittable}，这里再按库跑一遍是刻意让两条入口口径一致，
     * 在途数量统计本就排除本单，重复比对不会改变结论。
     *
     * @param order 待校验的头行：列表提交直接复用闸门取到的行，详情页提交传落库后回查的那一行
     * @return 校验通过的明细行（供调用方做件级 SN 补齐，校验本身不写库）
     */
    private List<AssetEntryDetail> validateSubmitReady(AssetEntryOrder order) {
        Long entryId = order.getEntryId();
        if (ObjectUtil.isNull(order.getBillDate())) {
            throw new ServiceException(AssetErrorCode.ASSET_ENTRY_HEAD_REQUIRED,
                    assetSubmitValidator.columnName(Column.BILL_DATE));
        }
        if (ObjectUtil.equals(order.getEntryType(), PURCHASE_ENTRY_TYPE)) {
            if (ObjectUtil.isEmpty(order.getSourceBillId())) {
                throw new ServiceException(AssetErrorCode.ASSET_ENTRY_SOURCE_NOT_SELECTED);
            }
            // 源单校验原先只在建单写库时跑（applySourceBill），列表提交不写头表，必须在这里补跑：
            // 先过采购单数据权限（看不见→94001），再要求审核通过（→94083），
            // 否则可以凭一张已被驳回/撤回的采购单把入库单提上去
            requirePurchaseOrder(order.getSourceBillId());
        }
        List<AssetEntryDetail> rows = selectDetails(CollUtil.toList(entryId));
        if (CollUtil.isEmpty(rows)) {
            throw new ServiceException(AssetErrorCode.ASSET_ENTRY_DETAIL_EMPTY);
        }
        boolean purchaseEntry = isPurchaseSourced(order);
        if (purchaseEntry) {
            // 与入参分支同样先锁采购单头行：两张单各自按剩余量校验会双双通过
            lockPurchaseOrder(order.getSourceBillId(), order.getOrgId());
        }
        int rowNo = NumberConstants.ZERO;
        boolean hasPositiveQty = false;
        Map<Long, Integer> qtyByPurchaseDetail = new HashMap<>(rows.size());
        Map<Long, Integer> firstRowByPurchaseDetail = new HashMap<>(rows.size());
        for (AssetEntryDetail row : rows) {
            rowNo++;
            if (CharSequenceUtil.isBlank(row.getAssetName())) {
                throw new ServiceException(AssetErrorCode.ASSET_ENTRY_ROW_REQUIRED, rowNo,
                        assetSubmitValidator.columnName(Column.ASSET_NAME));
            }
            int qty = ObjectUtil.defaultIfNull(row.getQty(), NumberConstants.ZERO);
            if (qty < NumberConstants.ZERO) {
                throw new ServiceException(AssetErrorCode.ASSET_ENTRY_ROW_QTY_INVALID, rowNo);
            }
            hasPositiveQty |= qty > NumberConstants.ZERO;
            if (purchaseEntry) {
                if (ObjectUtil.isEmpty(row.getPurchaseDetailId())) {
                    throw new ServiceException(AssetErrorCode.ASSET_ENTRY_ROW_PURCHASE_DETAIL_REQUIRED, rowNo);
                }
                qtyByPurchaseDetail.merge(row.getPurchaseDetailId(), qty, Integer::sum);
                firstRowByPurchaseDetail.putIfAbsent(row.getPurchaseDetailId(), rowNo);
            }
        }
        if (!hasPositiveQty) {
            throw new ServiceException(AssetErrorCode.ASSET_ENTRY_ALL_QTY_ZERO);
        }
        assetSubmitValidator.requireCategoriesAuthorized(
                rows.stream().map(AssetEntryDetail::getEntryDetailId).toList(), ENTRY_HOST_TYPE);
        if (purchaseEntry) {
            Map<Long, AssetPurchaseDetail> purchaseDetails = loadPurchaseDetails(order,
                    rows.stream().map(AssetEntryDetail::getPurchaseDetailId).distinct().toList());
            requireQtyWithinPurchase(order, qtyByPurchaseDetail, purchaseDetails, firstRowByPurchaseDetail);
        }
        return rows;
    }

    /**
     * 件级 SN 补齐到入库数量：暂存按 snList 长度落行，列表提交没有 snList，缺的件在这里补空 sn 行。
     * 逐件建档只处理 {@code asset_id IS NULL} 的行，已建档的行不动；seq 按现有行数续号，
     * 与 {@code (entry_detail_id, seq)} 唯一键不冲突。
     * <p>
     * 归属按单据行取而不是按登录人取：列表提交的登录人就是提交人，但这条链路将来放开跨组织范围时，
     * 用登录人组织会把补齐的件级行落到另一个组织上，逐件建档反而读不到
     *
     * @param order 入库单
     * @param rows  本次校验通过的明细行
     */
    private void padSnRowsToQty(AssetEntryOrder order, List<AssetEntryDetail> rows) {
        Map<Long, Integer> snCountByDetail = assetEntrySnMapper.selectList(new LambdaQueryWrapper<AssetEntrySn>()
                        .select(AssetEntrySn::getEntryDetailId)
                        .eq(AssetEntrySn::getEntryId, order.getEntryId()))
                .stream().collect(Collectors.toMap(AssetEntrySn::getEntryDetailId, row -> NumberConstants.ONE,
                        Integer::sum));
        Date now = new Date();
        List<AssetEntrySn> padRows = new ArrayList<>();
        for (AssetEntryDetail row : rows) {
            int qty = ObjectUtil.defaultIfNull(row.getQty(), NumberConstants.ZERO);
            int exists = snCountByDetail.getOrDefault(row.getEntryDetailId(), NumberConstants.ZERO);
            for (int seq = exists + 1; seq <= qty; seq++) {
                AssetEntrySn snRow = new AssetEntrySn();
                snRow.setId(IdWorker.getId());
                snRow.setEntryId(order.getEntryId());
                snRow.setEntryDetailId(row.getEntryDetailId());
                snRow.setSeq(seq);
                snRow.setSn(CharSequenceUtil.EMPTY);
                snRow.setOrgId(order.getOrgId());
                snRow.setTenantId(order.getTenantId());
                snRow.setCreateTime(now);
                padRows.add(snRow);
            }
        }
        if (CollUtil.isNotEmpty(padRows)) {
            assetEntrySnMapper.insertBatchSomeColumn(padRows);
        }
    }

    /**
     * 取消提交：仅审批中可取消，flow_status 由业务写回未提交（框架只在发起时写状态列）
     *
     * @param entryId 主键
     * @return 取消结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancel(Long entryId) {
        AssetEntryOrder order = assetDataScopeService.requireEntryOrder(entryId);
        if (ObjectUtil.notEqual(order.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())) {
            throw new ServiceException(AssetErrorCode.ASSET_ENTRY_CANCEL_ONLY_APPROVING);
        }
        BaseResult<Object> result = processOperation.cancel(entryId);
        if (!result.isSuccess()) {
            return result;
        }
        updateFlowStatus(entryId, PcsFlowStateEnum.NONE_COMMIT.getCode());
        return result;
    }

    /**
     * 删除入库单：仅未提交、审核驳回可删（审核通过的档案已由本单生成，删单会断溯源链），
     * 物理删头 + 明细 + 件级 SN + 明细分类关联
     *
     * @param entryIdList 主键集合
     * @return 删除条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteEntryOrder(List<Long> entryIdList) {
        List<Long> ids = requireDistinctIds(entryIdList);
        List<AssetEntryOrder> orders = assetDataScopeService.requireEntryOrderAll(ids);
        requireDeletable(orders);
        List<AssetEntryDetail> details = selectDetails(ids);
        categoryRelService.removeByHost(details.stream().map(AssetEntryDetail::getEntryDetailId).toList(), ENTRY_HOST_TYPE);
        assetEntrySnMapper.delete(new LambdaQueryWrapper<AssetEntrySn>().in(AssetEntrySn::getEntryId, ids));
        assetEntryDetailMapper.delete(new LambdaQueryWrapper<AssetEntryDetail>().in(AssetEntryDetail::getEntryId, ids));
        return BaseResult.ofSuccess(baseMapper.physicalBatchDelete(ids));
    }

    /**
     * 采购单放大镜：只列「审核通过且未全部入库」的采购单头表，
     * 明细由前端二次调 GET asset/purchase/{id}（入库单 Service 不依赖采购单 Service，避免循环依赖）
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    public BaseResult<Page<AssetPurchaseSelectResp>> selectPurchaseOrder(AssetPurchaseOrderPageVo pageVo) {
        long pageNum = ObjectUtil.defaultIfNull(pageVo.getPageNum(), CommonConstants.DEFAULT_PAGE_NUM).longValue();
        long pageSize = ObjectUtil.defaultIfNull(pageVo.getPageSize(), CommonConstants.DEFAULT_PAGE_SIZE).longValue();
        SecurityUserInfo user = SecurityUtil.getUser();
        pageVo.setOrgId(user.getOrgId());
        // 放大镜自带一套前置（不走采购单的 prepareQuery，避免两个 Service 互相依赖），供应商空值文案同样要归一
        pageVo.setSupplierNameList(funnelNullTextService.selectedToSqlValues(pageVo.getSupplierNameList()));
        pageVo.setKeyword(CharSequenceUtil.trim(pageVo.getKeyword()));
        pageVo.setFlowStatusList(CollUtil.toList(PcsFlowStateEnum.AGREED.getCode()));
        pageVo.setEntryStatusList(AssetEntryProgressEnum.selectableCodes());
        Page<AssetPurchaseSelectResp> data = assetPurchaseOrderMapper.findSelectablePage(new Page<>(pageNum, pageSize), pageVo);
        return BaseResult.ofSuccess(data);
    }

    /**
     * 采购单审核通过：按未入库数量自动生成一张未提交入库单，制单人为系统。
     * 已存在占用中（未提交/审批中/驳回/退回）的入库单时直接跳过
     *
     * @param purchase 审核通过的采购单
     */
    @Transactional(rollbackFor = Exception.class)
    public void createFromPurchaseOrder(AssetPurchaseOrder purchase) {
        Long purchaseOrderId = purchase.getPurchaseOrderId();
        Long orgId = purchase.getOrgId();
        lockPurchaseOrder(purchaseOrderId, orgId);
        if (ObjectUtil.isNotEmpty(selectOpenOrderIds(purchaseOrderId, orgId))) {
            log.info("资产采购单[{}]已存在占用中的入库单，跳过自动生成", purchaseOrderId);
            return;
        }
        List<AssetPurchaseDetail> remainRows = selectRemainingDetails(purchaseOrderId, orgId);
        if (CollUtil.isEmpty(remainRows)) {
            log.info("资产采购单[{}]无未入库明细，跳过自动生成", purchaseOrderId);
            return;
        }
        insertSourcedOrder(purchase, null, remainRows);
    }

    /**
     * 采购单下游的入库单（撤回校验用）：按源单三列反查，组织由调用方锚定
     *
     * @param purchaseOrderId 采购单id
     * @param orgId           单据归属组织
     * @return 入库单头集合
     */
    public List<AssetEntryOrder> listByPurchaseOrder(Long purchaseOrderId, Long orgId) {
        return list(new LambdaQueryWrapper<AssetEntryOrder>()
                .eq(AssetEntryOrder::getSourceBillId, purchaseOrderId)
                .eq(AssetEntryOrder::getSourceBillType, PURCHASE_SOURCE_BILL_TYPE)
                .eq(AssetEntryOrder::getOrgId, orgId));
    }

    /**
     * 采购单撤回：物理删除该采购单下全部下游入库单（头 + 明细 + 件级 SN + 明细分类关联）。
     * 调用方（撤回校验）已保证这些入库单都是未提交状态，故不必再判状态
     *
     * @param purchaseOrderId 采购单id
     * @param orgId           单据归属组织
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteByPurchaseOrder(Long purchaseOrderId, Long orgId) {
        List<Long> entryIds = listByPurchaseOrder(purchaseOrderId, orgId).stream()
                .map(AssetEntryOrder::getEntryId).toList();
        if (CollUtil.isEmpty(entryIds)) {
            return;
        }
        List<AssetEntryDetail> details = assetEntryDetailMapper.selectList(new LambdaQueryWrapper<AssetEntryDetail>()
                .select(AssetEntryDetail::getEntryDetailId)
                .in(AssetEntryDetail::getEntryId, entryIds)
                .eq(AssetEntryDetail::getOrgId, orgId));
        categoryRelService.removeByHost(details.stream().map(AssetEntryDetail::getEntryDetailId).toList(),
                ENTRY_HOST_TYPE, orgId);
        assetEntrySnMapper.delete(new LambdaQueryWrapper<AssetEntrySn>().in(AssetEntrySn::getEntryId, entryIds));
        assetEntryDetailMapper.delete(new LambdaQueryWrapper<AssetEntryDetail>().in(AssetEntryDetail::getEntryId, entryIds));
        baseMapper.physicalBatchDelete(entryIds);
    }

    /**
     * 审核通过回调：置审核通过 -> 逐件建档 -> 按已审核入库单重算采购明细已入库数量与采购单入库状态 -> 剩余未入库量自动拆单。
     * 后两步都读同一采购单的在途/已审核单据，必须整段串行，见 {@link #lockPurchaseOrder}
     *
     * @param entryId 入库单id
     * @return 事件结果
     */
    public PcsBizEventResult approved(Long entryId) {
        AssetEntryOrder order = baseMapper.selectById(entryId);
        if (ObjectUtil.isNull(order)) {
            return PcsBizEventResult.fail(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        updateFlowStatus(entryId, PcsFlowStateEnum.AGREED.getCode());
        order.setFlowStatus(PcsFlowStateEnum.AGREED.getCode());
        assetInfoService.createFromEntryOrder(order);
        if (isPurchaseSourced(order)) {
            lockPurchaseOrder(order.getSourceBillId(), order.getOrgId());
            writeBackPurchase(order);
            splitRemainder(order);
        }
        return PcsBizEventResult.success();
    }

    /**
     * 同一采购单的并发生成串行化：锁采购单头行。
     * 采购单审核通过自动生成入库单、入库单审核通过后的回写与拆单都是「先查在途单据/剩余量、再插新单」，
     * 两个线程同时进来会各造一张重复入库单。
     * 不用 Redis 锁——审批回调整体跑在流程引擎的事务里（PcsProcessService.approve 起、审批请求返回才提交），
     * 锁在提交前释放的话后一个线程照样读不到前一个刚插入的行；行锁由 InnoDB 持有到事务结束，
     * 后一个线程阻塞到前一个提交后才继续，配合本类在途/明细读都是 FOR UPDATE，取到的就是最新已提交值
     *
     * @param purchaseOrderId 采购单id
     * @param orgId           单据组织（回调里登录人是审批人，组织必须按单据取）
     */
    private void lockPurchaseOrder(Long purchaseOrderId, Long orgId) {
        assetPurchaseOrderMapper.selectOne(new LambdaQueryWrapper<AssetPurchaseOrder>()
                .select(AssetPurchaseOrder::getPurchaseOrderId)
                .eq(AssetPurchaseOrder::getPurchaseOrderId, purchaseOrderId)
                .eq(AssetPurchaseOrder::getOrgId, orgId)
                .last("FOR UPDATE"));
    }

    /**
     * 审批通过后判定拆单：入库单来自采购单且采购单仍有未入库数量时，按剩余量自动生成一张未提交入库单（split_from_entry_id 记来源）。
     * 已全部入库、或采购单下已存在占用中（未提交/审批中/驳回/退回）的入库单时跳过；
     * 并发窗口由 {@link #approved} 里先取的采购单头行锁兜住，本方法只在持锁内执行
     *
     * @param order 审核通过的入库单
     */
    private void splitRemainder(AssetEntryOrder order) {
        if (!isPurchaseSourced(order)) {
            return;
        }
        Long purchaseOrderId = order.getSourceBillId();
        Long orgId = order.getOrgId();
        if (ObjectUtil.isNotEmpty(selectOpenOrderIds(purchaseOrderId, orgId))) {
            log.info("资产采购单[{}]已存在占用中的入库单，跳过审批后自动拆单", purchaseOrderId);
            return;
        }
        List<AssetPurchaseDetail> remainRows = selectRemainingDetails(purchaseOrderId, orgId);
        if (CollUtil.isEmpty(remainRows)) {
            return;
        }
        AssetPurchaseOrder purchase = assetPurchaseOrderMapper.selectOne(new LambdaQueryWrapper<AssetPurchaseOrder>()
                .eq(AssetPurchaseOrder::getPurchaseOrderId, purchaseOrderId)
                .eq(AssetPurchaseOrder::getOrgId, orgId));
        if (ObjectUtil.isNull(purchase)) {
            log.warn("资产入库单[{}]关联的采购单[{}]不存在或组织不一致，跳过审批后自动拆单", order.getEntryId(), purchaseOrderId);
            return;
        }
        insertSourcedOrder(purchase, order, remainRows);
    }

    /**
     * 审核驳回回调：框架只在发起时回写状态列，终态由业务回调落
     *
     * @param entryId 入库单id
     * @return 事件结果
     */
    public PcsBizEventResult rejected(Long entryId) {
        return updateFlowState(entryId, PcsFlowStateEnum.REJECTED);
    }

    /**
     * 审核拒绝回调
     *
     * @param entryId 入库单id
     * @return 事件结果
     */
    public PcsBizEventResult refused(Long entryId) {
        return updateFlowState(entryId, PcsFlowStateEnum.RETURNED);
    }

    /**
     * 附件回显用：按单据id取 objId + 单号，供附件接口反查文件（组织锚定登录人，入参为空返回空集合而非 null）
     *
     * @param ids 入库单id集合
     * @return 附件对象集合
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        if (CollUtil.isEmpty(ids)) {
            return codes;
        }
        List<AssetEntryOrder> orders = list(new LambdaQueryWrapper<AssetEntryOrder>()
                .select(AssetEntryOrder::getEntryId, AssetEntryOrder::getBillCode)
                .in(AssetEntryOrder::getEntryId, ids)
                .eq(AssetEntryOrder::getOrgId, SecurityUtil.getUser().getOrgId()));
        for (AssetEntryOrder order : orders) {
            FileTypeModel model = new FileTypeModel();
            model.setObjId(order.getEntryId());
            model.setCode(order.getBillCode());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 审批回调写状态共用：单据不存在直接返回 94001 失败结果，存在则把 flow_status 改成目标状态
     *
     * @param entryId 入库单id
     * @param state   目标流程状态
     * @return 事件结果
     */
    private PcsBizEventResult updateFlowState(Long entryId, PcsFlowStateEnum state) {
        if (ObjectUtil.isEmpty(baseMapper.selectById(entryId))) {
            return PcsBizEventResult.fail(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        updateFlowStatus(entryId, state.getCode());
        return PcsBizEventResult.success();
    }

    /**
     * 列表/漏斗的统一前置：org 锚定登录人、日期补齐、分类单选 0 归一为不过滤、供应商空值文案归一、关键字去空格
     * （角色数据范围由 Mapper 方法上的 @AccessControl 注入，排序由 XML 的 entryOrderBy 片段决定，均不在此处）
     *
     * @param pageVo 入参
     */
    private void prepareQuery(AssetEntryOrderPageVo pageVo) {
        pageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (Objects.nonNull(pageVo.getEndDate())) {
            pageVo.setEndDate(DateUtil.endOfDay(pageVo.getEndDate()));
        }
        // 分类单选与档案左树同口径：0 是前端的「全部」，不参与过滤（分类漏斗只产真实分类，永远不会产 0）
        if (NumberConstants.LONG_ZERO.equals(pageVo.getCategoryId())) {
            pageVo.setCategoryId(null);
        }
        pageVo.setSupplierNameList(funnelNullTextService.selectedToSqlValues(pageVo.getSupplierNameList()));
        pageVo.setKeyword(CharSequenceUtil.trim(pageVo.getKeyword()));
    }

    /**
     * 制单人漏斗里的「未填写」哨兵行（userId=0）改按当前语言显示空值文案，集合原样返回
     *
     * @param users 候选制单人
     * @return 同一集合
     */
    private List<SysUser> nullNameToI18n(List<SysUser> users) {
        Locale locale = UserLocaleContextHolder.getLocale();
        CollUtil.emptyIfNull(users).forEach(item -> {
            if (NULL_SENTINEL_ID.equals(item.getUserId())) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return users;
    }

    /**
     * 验收部门漏斗里的「未填写」哨兵行（deptId=0）改按当前语言显示空值文案，集合原样返回
     *
     * @param depts 候选验收部门
     * @return 同一集合
     */
    private List<SysDept> nullDeptNameToI18n(List<SysDept> depts) {
        Locale locale = UserLocaleContextHolder.getLocale();
        CollUtil.emptyIfNull(depts).forEach(item -> {
            if (NULL_SENTINEL_ID.equals(item.getDeptId())) {
                item.setDeptName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return depts;
    }

    /**
     * 列表页批量补显示列：明细资产名保留重名逗号拼接、入库类型名、制单人姓名，空集合直接返回
     *
     * @param records 分页记录
     */
    private void fillListRecords(List<AssetEntryOrderListResp> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> orderIds = records.stream().map(AssetEntryOrderListResp::getEntryId).toList();
        Map<Long, List<String>> nameMap = mapDetailAssetNames(orderIds);
        Map<Long, String> userNameMap = mapUserNames(records.stream()
                .map(AssetEntryOrderListResp::getCreateBy).collect(Collectors.toSet()));
        for (AssetEntryOrderListResp record : records) {
            record.setAssetNames(String.join(NAMES_SEPARATOR,
                    nameMap.getOrDefault(record.getEntryId(), new ArrayList<>())));
            record.setEntryTypeName(AssetEntryTypeEnum.getDesc(record.getEntryType()));
            record.setCreateName(userNameMap.get(record.getCreateBy()));
        }
    }

    /**
     * 按入库单批量取明细资产名（组织锚定登录人），保留查询结果顺序及重名
     *
     * @param entryIds 入库单id集合
     * @return 入库单id -> 资产名集合，入参为空返回空Map
     */
    private Map<Long, List<String>> mapDetailAssetNames(List<Long> entryIds) {
        if (CollUtil.isEmpty(entryIds)) {
            return MapUtil.newHashMap();
        }
        List<AssetEntryDetail> details = assetEntryDetailMapper.selectList(new LambdaQueryWrapper<AssetEntryDetail>()
                .select(AssetEntryDetail::getEntryId, AssetEntryDetail::getAssetName)
                .in(AssetEntryDetail::getEntryId, entryIds)
                .eq(AssetEntryDetail::getOrgId, SecurityUtil.getUser().getOrgId()));
        return details.stream().collect(Collectors.groupingBy(AssetEntryDetail::getEntryId,
                Collectors.mapping(detail -> CharSequenceUtil.emptyIfNull(detail.getAssetName()),
                        Collectors.toList())));
    }

    /**
     * 明细实体转响应并装配件级 SN、档案id与分类
     *
     * @param details 明细实体集合
     * @return 明细响应集合，入参为空返回空集合而非 null
     */
    private List<AssetEntryDetailResp> toDetailResp(List<AssetEntryDetail> details) {
        if (CollUtil.isEmpty(details)) {
            return new ArrayList<>();
        }
        List<AssetEntryDetailResp> records = details.stream().map(detail -> {
            AssetEntryDetailResp resp = new AssetEntryDetailResp();
            BeanUtil.copyProperties(detail, resp);
            return resp;
        }).collect(Collectors.toList());
        fillDetailRelations(records);
        return records;
    }

    /**
     * 明细行回显装配：件级 SN（按 seq 升序，未建档的档案列为空）、已建档档案id、分类末级名
     *
     * @param records 明细响应集合
     */
    private void fillDetailRelations(List<AssetEntryDetailResp> records) {
        List<Long> detailIds = records.stream().map(AssetEntryDetailResp::getEntryDetailId).toList();
        List<AssetEntrySn> snRows = assetEntrySnMapper.selectList(new LambdaQueryWrapper<AssetEntrySn>()
                .in(AssetEntrySn::getEntryDetailId, detailIds)
                .eq(AssetEntrySn::getOrgId, SecurityUtil.getUser().getOrgId())
                .orderByAsc(AssetEntrySn::getEntryDetailId, AssetEntrySn::getSeq));
        Map<Long, List<AssetEntrySn>> snMap = snRows.stream().collect(Collectors.groupingBy(AssetEntrySn::getEntryDetailId));
        Map<Long, List<Long>> hostCategoryMap = categoryRelService.mapCategoryIdsByHost(detailIds, ENTRY_HOST_TYPE);
        Map<Long, List<String>> leafNameMap = assetCategoryService.mapLeafNamesByHost(hostCategoryMap);
        for (AssetEntryDetailResp record : records) {
            List<AssetEntrySn> rows = snMap.getOrDefault(record.getEntryDetailId(), new ArrayList<>());
            record.setSnList(displaySnList(rows));
            record.setAssetIds(rows.stream().map(AssetEntrySn::getAssetId).filter(Objects::nonNull).collect(Collectors.toList()));
            record.setCategoryIds(hostCategoryMap.getOrDefault(record.getEntryDetailId(), new ArrayList<>()));
            record.setCategoryNames(String.join(NAMES_SEPARATOR,
                    CollUtil.emptyIfNull(leafNameMap.get(record.getEntryDetailId()))));
        }
    }

    /**
     * 件级 SN 回显：末尾未填的件不返回。前端把 snList 按逗号拼成一个输入框展示，
     * 库里按件数补的空 sn 行照样返回的话，采购单自动生成、提交时未填 SN 的单据会显示成「,,,,」。
     * 中间未填的件仍返回空串占位，已填的件下标不变（SN 按下标对位建档）
     *
     * @param rows 按 seq 升序的件级 SN 行
     * @return 回显用的 sn 集合
     */
    private List<String> displaySnList(List<AssetEntrySn> rows) {
        List<String> values = rows.stream().map(row -> CharSequenceUtil.emptyIfNull(row.getSn()))
                .collect(Collectors.toList());
        int end = values.size();
        while (end > NumberConstants.ZERO && CharSequenceUtil.isEmpty(values.get(end - 1))) {
            end--;
        }
        return new ArrayList<>(values.subList(0, end));
    }

    /**
     * 编辑/重提交资格校验：主键为空抛 94070，先过单据数据权限，状态不属于「未提交/审批驳回/审批拒绝」抛 94071
     *
     * @param entryId 入库单id
     * @param user    登录人（权限与状态判定在 requireEntryOrder 内部按登录人取，本方法未直接使用）
     * @return 可编辑的单据头
     */
    private AssetEntryOrder requireEditableOrder(Long entryId, SecurityUserInfo user) {
        if (ObjectUtil.isEmpty(entryId)) {
            throw new ServiceException(AssetErrorCode.ASSET_ENTRY_ID_NOT_NULL);
        }
        AssetEntryOrder order = assetDataScopeService.requireEntryOrder(entryId);
        if (!Boolean.TRUE.equals(PcsFlowStateEnum.canResubmit(order.getFlowStatus()))) {
            throw new ServiceException(AssetErrorCode.ASSET_ENTRY_STATUS_CANNOT_EDIT);
        }
        return order;
    }

    /**
     * 提交的「新增」分支：与暂存同样先取号落库（状态置未提交），但走提交级校验，件级 SN 补齐到入库数量
     *
     * @param reqVo 入参
     * @param user  登录人
     * @return 已落库的头表，供发起审批取 instanceId/单号/制单人
     */
    private AssetEntryOrder saveForSubmit(AssetEntryOrderReqVo reqVo, SecurityUserInfo user) {
        AssetEntryOrderBaseVo base = reqVo.getBase();
        Long entryId = IdWorker.getId();
        AssetEntryOrder order = buildOrder(base, user);
        order.setEntryId(entryId);
        order.setBillCode(resolveBillCode(base.getBillCode(), entryId, user, null));
        order.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        Map<Long, AssetPurchaseDetail> purchaseDetails = requireSubmittable(order, reqVo.getDetails());
        baseMapper.insert(order);
        rebuildDetails(order, reqVo.getDetails(), user, true, purchaseDetails);
        return order;
    }

    /**
     * 提交的「修改」分支：先校验编辑资格，头表按 clearableWrapper 覆盖（可清空列显式置 NULL），
     * 明细覆盖式重建且件级 SN 补齐到入库数量
     *
     * @param reqVo 入参
     * @param user  登录人
     * @return 待发起审批的头表（含单号与制单人）
     */
    private AssetEntryOrder updateForSubmit(AssetEntryOrderReqVo reqVo, SecurityUserInfo user) {
        AssetEntryOrderBaseVo base = reqVo.getBase();
        AssetEntryOrder order = requireEditableOrder(base.getEntryId(), user);
        AssetEntryOrder head = buildHead(base, user, order);
        Map<Long, AssetPurchaseDetail> purchaseDetails = requireSubmittable(head, reqVo.getDetails());
        baseMapper.update(head, clearableWrapper(base, head.getEntryId()));
        rebuildDetails(head, reqVo.getDetails(), user, true, purchaseDetails);
        return head;
    }

    /**
     * 提交前置校验：采购入库必须有源单、明细至少一行、数量不得为负且全单至少一行数量大于 0、采购入库每行必须挂采购明细、
     * 同一采购明细的入库数量合计（含已审核与在途单据）不得大于采购数量、分类必须全部在授权可见集内
     *
     * @param order 待提交头表
     * @param rows  明细入参
     * @return 采购明细id -> 采购明细（非采购入库返回空表）
     */
    private Map<Long, AssetPurchaseDetail> requireSubmittable(AssetEntryOrder order, List<AssetEntryDetailReqVo> rows) {
        if (CollUtil.isEmpty(rows)) {
            throw new ServiceException(AssetErrorCode.ASSET_ENTRY_DETAIL_EMPTY);
        }
        if (ObjectUtil.equals(order.getEntryType(), PURCHASE_ENTRY_TYPE) && ObjectUtil.isEmpty(order.getSourceBillId())) {
            throw new ServiceException(AssetErrorCode.ASSET_ENTRY_SOURCE_NOT_SELECTED);
        }
        boolean purchaseEntry = isPurchaseSourced(order);
        if (purchaseEntry) {
            // 本单与拆单链上其它单据同时提交、各自按剩余量校验会双双通过：先锁采购单头行，先到者持锁到事务提交，
            // 后到者的在途数量（FOR UPDATE 读）才看得见前者刚落库的行；采购单审核通过补生成与审批后拆单也持同一把锁
            lockPurchaseOrder(order.getSourceBillId(), order.getOrgId());
        }
        Set<Long> categoryIds = new HashSet<>();
        Map<Long, Integer> qtyByPurchaseDetail = new HashMap<>(rows.size());
        Map<Long, Integer> firstRowByPurchaseDetail = new HashMap<>(rows.size());
        int rowNo = NumberConstants.ZERO;
        boolean hasPositiveQty = false;
        for (AssetEntryDetailReqVo row : rows) {
            rowNo++;
            int qty = ObjectUtil.defaultIfNull(row.getQty(), NumberConstants.ZERO);
            if (qty < NumberConstants.ZERO) {
                throw new ServiceException(AssetErrorCode.ASSET_ENTRY_ROW_QTY_INVALID, rowNo);
            }
            hasPositiveQty |= qty > NumberConstants.ZERO;
            if (purchaseEntry) {
                if (ObjectUtil.isEmpty(row.getPurchaseDetailId())) {
                    throw new ServiceException(AssetErrorCode.ASSET_ENTRY_ROW_PURCHASE_DETAIL_REQUIRED, rowNo);
                }
                qtyByPurchaseDetail.merge(row.getPurchaseDetailId(), qty, Integer::sum);
                firstRowByPurchaseDetail.putIfAbsent(row.getPurchaseDetailId(), rowNo);
            }
            categoryIds.addAll(CollUtil.emptyIfNull(row.getCategoryIds()));
        }
        if (!hasPositiveQty) {
            throw new ServiceException(AssetErrorCode.ASSET_ENTRY_ALL_QTY_ZERO);
        }
        // 分类授权按整单一次取可见集再内存比对，避免逐行查授权
        assetCategoryService.checkCategoryAuthorized(categoryIds);
        Map<Long, AssetPurchaseDetail> purchaseDetails = requirePurchaseDetails(order, rows);
        requireQtyWithinPurchase(order, qtyByPurchaseDetail, purchaseDetails, firstRowByPurchaseDetail);
        return purchaseDetails;
    }

    /**
     * 载入入参引用的采购明细并校验归属：必须挂在本次关联的采购单下、同组织，
     * 否则前端可以传任意采购明细id套别人的剩余入库量
     *
     * @param order 待落库头表
     * @param rows  明细入参
     * @return 采购明细id -> 采购明细
     */
    private Map<Long, AssetPurchaseDetail> requirePurchaseDetails(AssetEntryOrder order, List<AssetEntryDetailReqVo> rows) {
        if (!isPurchaseSourced(order) || CollUtil.isEmpty(rows)) {
            return MapUtil.newHashMap();
        }
        return loadPurchaseDetails(order, rows.stream().map(AssetEntryDetailReqVo::getPurchaseDetailId)
                .filter(ObjectUtil::isNotEmpty).distinct().toList());
    }

    /**
     * 按 id 集合载入本次引用的采购明细并校验归属（入参分支与按库分支共用）
     *
     * @param order              待提交头表
     * @param purchaseDetailIds  已去重、已去空的采购明细id
     * @return 采购明细id -> 采购明细
     */
    private Map<Long, AssetPurchaseDetail> loadPurchaseDetails(AssetEntryOrder order, List<Long> purchaseDetailIds) {
        if (!isPurchaseSourced(order) || CollUtil.isEmpty(purchaseDetailIds)) {
            return MapUtil.newHashMap();
        }
        List<AssetPurchaseDetail> purchaseDetails = assetPurchaseDetailMapper.selectList(
                new LambdaQueryWrapper<AssetPurchaseDetail>()
                        .in(AssetPurchaseDetail::getPurchaseDetailId, purchaseDetailIds)
                        .eq(AssetPurchaseDetail::getPurchaseOrderId, order.getSourceBillId())
                        .eq(AssetPurchaseDetail::getOrgId, order.getOrgId()));
        Map<Long, AssetPurchaseDetail> detailMap = purchaseDetails.stream().collect(Collectors.toMap(
                AssetPurchaseDetail::getPurchaseDetailId, detail -> detail, (first, second) -> first));
        if (detailMap.size() != purchaseDetailIds.size()) {
            throw new ServiceException(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        return detailMap;
    }

    /**
     * 入库数量不得超过采购数量：按采购明细汇总后与「本单拆单链上的已审核 + 在途 + 本次提交」比对，
     * 同一采购明细被拆成多行时合并计算；同一采购单下与本单无拆单关系的其它入库单不占用本单额度
     *
     * @param order                   待提交头表
     * @param qtyByPurchaseDetail     本次入参按采购明细汇总的入库数量
     * @param purchaseDetails         入参引用的采购明细
     * @param firstRowByPurchaseDetail 采购明细 -> 首次出现的行号（报错回显用真实行号，不是雪花id）
     */
    private void requireQtyWithinPurchase(AssetEntryOrder order, Map<Long, Integer> qtyByPurchaseDetail,
                                         Map<Long, AssetPurchaseDetail> purchaseDetails,
                                         Map<Long, Integer> firstRowByPurchaseDetail) {
        if (MapUtil.isEmpty(qtyByPurchaseDetail)) {
            return;
        }
        Map<Long, Integer> usedMap = sumQtyWithinLineage(order, QUOTA_FLOW_STATES);
        for (Map.Entry<Long, Integer> entry : qtyByPurchaseDetail.entrySet()) {
            AssetPurchaseDetail purchaseDetail = purchaseDetails.get(entry.getKey());
            int purchaseNum = ObjectUtil.defaultIfNull(purchaseDetail.getPurchaseNum(), NumberConstants.ZERO);
            int used = usedMap.getOrDefault(entry.getKey(), NumberConstants.ZERO);
            if (entry.getValue() + used > purchaseNum) {
                throw new ServiceException(AssetErrorCode.ASSET_ENTRY_ROW_QTY_OVER,
                        firstRowByPurchaseDetail.get(entry.getKey()));
            }
        }
    }

    /**
     * 明细覆盖式重建：编辑资格已限定在可重新提交的状态，不会有已建档行被删掉的风险；
     * padToQty=true（提交）时件级 SN 补齐到入库数量，缺失件 sn 留空。
     * 明细、分类关联、件级 SN 各一次批量落库
     *
     * @param order           已落库头表
     * @param rows            明细入参
     * @param user            登录人
     * @param padToQty        是否补齐 SN 行到入库数量
     * @param purchaseDetails 入参引用的采购明细（采购数量由后端带出，不认前端传值）
     */
    private void rebuildDetails(AssetEntryOrder order, List<AssetEntryDetailReqVo> rows, SecurityUserInfo user,
                               boolean padToQty, Map<Long, AssetPurchaseDetail> purchaseDetails) {
        Long entryId = order.getEntryId();
        List<AssetEntryDetail> oldRows = selectDetails(CollUtil.toList(entryId));
        if (CollUtil.isNotEmpty(oldRows)) {
            categoryRelService.removeByHost(oldRows.stream().map(AssetEntryDetail::getEntryDetailId).toList(), ENTRY_HOST_TYPE);
        }
        assetEntrySnMapper.delete(new LambdaQueryWrapper<AssetEntrySn>().eq(AssetEntrySn::getEntryId, entryId));
        assetEntryDetailMapper.delete(new LambdaQueryWrapper<AssetEntryDetail>().eq(AssetEntryDetail::getEntryId, entryId));
        if (CollUtil.isEmpty(rows)) {
            return;
        }
        Map<Long, String> specNameMap = mapStandardSpecNames(rows.stream().map(AssetEntryDetailReqVo::getStandardItemId).toList());
        List<AssetEntryDetail> details = new ArrayList<>(rows.size());
        List<AssetEntrySn> snRows = new ArrayList<>();
        Map<Long, List<Long>> categoryByEntryDetail = new HashMap<>(rows.size());
        for (AssetEntryDetailReqVo row : rows) {
            AssetEntryDetail detail = buildDetail(order, row, specNameMap, purchaseDetails, user);
            details.add(detail);
            List<Long> categoryIds = cleanIds(row.getCategoryIds());
            if (CollUtil.isNotEmpty(categoryIds)) {
                categoryByEntryDetail.put(detail.getEntryDetailId(), categoryIds);
            }
            snRows.addAll(buildSnRows(detail, trimList(row.getSnList()), padToQty, user.getOrgId(), user.getTenantId()));
        }
        assetEntryDetailMapper.insertBatchSomeColumn(details);
        categoryRelService.saveRelBatch(categoryByEntryDetail, ENTRY_HOST_TYPE, user.getOrgId(), user.getTenantId());
        if (CollUtil.isNotEmpty(snRows)) {
            assetEntrySnMapper.insertBatchSomeColumn(snRows);
        }
    }

    /**
     * 手工录入的明细行赋值：标准品名入参优先、留空取标准物快照，文本 trim 后按 null 落库；
     * 采购明细id与采购数量只认后端载入的采购明细（非采购入库两列为空），不取前端传值
     *
     * @param order           已落库头表
     * @param row             明细入参
     * @param specNameMap     标准物id -> 标准品名
     * @param purchaseDetails 入参引用的采购明细
     * @param user            登录人（组织与租户取其归属）
     * @return 待批量落库的明细行（已赋雪花id）
     */
    private AssetEntryDetail buildDetail(AssetEntryOrder order, AssetEntryDetailReqVo row, Map<Long, String> specNameMap,
                                         Map<Long, AssetPurchaseDetail> purchaseDetails, SecurityUserInfo user) {
        AssetEntryDetail detail = new AssetEntryDetail();
        detail.setEntryDetailId(IdWorker.getId());
        detail.setEntryId(order.getEntryId());
        detail.setStandardItemId(row.getStandardItemId());
        detail.setSpecName(defaultText(row.getSpecName(),
                Objects.isNull(row.getStandardItemId()) ? null : specNameMap.get(row.getStandardItemId())));
        detail.setAssetName(trimToNull(row.getAssetName()));
        detail.setSpecModel(trimToNull(row.getSpecModel()));
        detail.setQty(row.getQty());
        detail.setMeterUnitName(trimToNull(row.getMeterUnitName()));
        detail.setPrice(row.getPrice());
        detail.setTotalAmount(row.getTotalAmount());
        detail.setLocation(trimToNull(row.getLocation()));
        // 采购数量与采购明细关联只有采购入库才有，且一律由后端按采购明细写入
        AssetPurchaseDetail purchaseDetail = isPurchaseSourced(order)
                ? purchaseDetails.get(row.getPurchaseDetailId()) : null;
        detail.setPurchaseDetailId(Objects.isNull(purchaseDetail) ? null : purchaseDetail.getPurchaseDetailId());
        detail.setPurchaseNum(Objects.isNull(purchaseDetail) ? null : purchaseDetail.getPurchaseNum());
        detail.setOrgId(user.getOrgId());
        detail.setTenantId(user.getTenantId());
        return detail;
    }

    /**
     * 件级 SN 行构造：一行一件，未建档的 asset_id 留空，sn 不足补齐到入库数量（多出的入参 sn 忽略）
     *
     * @param detail   已赋id的明细行
     * @param snList   已 trim 的件级 sn
     * @param padToQty 是否补齐到入库数量
     * @param orgId    单据组织
     * @param tenantId 单据租户
     * @return 待批量落库的 SN 行
     */
    private List<AssetEntrySn> buildSnRows(AssetEntryDetail detail, List<String> snList, boolean padToQty,
                                           Long orgId, Long tenantId) {
        int rows = padToQty ? ObjectUtil.defaultIfNull(detail.getQty(), NumberConstants.ZERO) : snList.size();
        if (rows <= NumberConstants.ZERO) {
            return new ArrayList<>();
        }
        Date now = new Date();
        List<AssetEntrySn> snRows = new ArrayList<>(rows);
        for (int seq = 1; seq <= rows; seq++) {
            AssetEntrySn snRow = new AssetEntrySn();
            snRow.setId(IdWorker.getId());
            snRow.setEntryId(detail.getEntryId());
            snRow.setEntryDetailId(detail.getEntryDetailId());
            snRow.setSeq(seq);
            snRow.setSn(seq <= snList.size() ? snList.get(seq - 1) : CharSequenceUtil.EMPTY);
            snRow.setOrgId(orgId);
            snRow.setTenantId(tenantId);
            snRow.setCreateTime(now);
            snRows.add(snRow);
        }
        return snRows;
    }

    /**
     * 头表赋值：文本按空串落库（MP 默认更新策略跳过 null，置 null 会让前端清空无效），
     * 制单人缺省取当前登录人，制单部门/验收人由前端传入（不猜登录人部门，一人多部门时无法定值）
     *
     * @param base 头表入参
     * @param user 登录人
     * @return 仅含入参字段的头实体
     */
    private AssetEntryOrder buildOrder(AssetEntryOrderBaseVo base, SecurityUserInfo user) {
        AssetEntryOrder order = new AssetEntryOrder();
        // 单据日期只在新增落库时兜当天，编辑走 buildHead 会把库里的原值摆回来（与采购单同口径）
        order.setBillDate(ObjectUtil.defaultIfNull(base.getBillDate(), DateUtil.date()));
        order.setPreparedBy(ObjectUtil.defaultIfNull(base.getPreparedBy(), user.getUserId()));
        order.setPreparedName(blankToEmpty(defaultText(base.getPreparedName(), user.getRealName())));
        order.setPreparedDeptId(base.getPreparedDeptId());
        order.setPreparedDeptName(blankToEmpty(base.getPreparedDeptName()));
        order.setEntryType(base.getEntryType());
        order.setEntryDate(base.getEntryDate());
        order.setPurchaseDate(base.getPurchaseDate());
        order.setAcceptUserId(base.getAcceptUserId());
        order.setAcceptUserName(blankToEmpty(base.getAcceptUserName()));
        order.setAcceptDeptId(base.getAcceptDeptId());
        order.setAcceptDeptName(blankToEmpty(base.getAcceptDeptName()));
        order.setSupplierId(base.getSupplierId());
        order.setSupplierName(blankToEmpty(base.getSupplierName()));
        order.setContactName(blankToEmpty(base.getContactName()));
        order.setContactPhone(blankToEmpty(base.getContactPhone()));
        order.setRemark(blankToEmpty(base.getRemark()));
        order.setInstanceId(base.getInstanceId());
        order.setOrgId(user.getOrgId());
        applySourceBill(order, base.getSourceBillId());
        return order;
    }

    /**
     * 源单三列由后端写入：只认本组织、审核通过的采购单；关联上源单即视为采购入库
     *
     * @param order        待落库头表
     * @param sourceBillId 入参源单id
     */
    private void applySourceBill(AssetEntryOrder order, Long sourceBillId) {
        if (ObjectUtil.isEmpty(sourceBillId)) {
            return;
        }
        AssetPurchaseOrder purchase = requirePurchaseOrder(sourceBillId);
        order.setSourceBillId(purchase.getPurchaseOrderId());
        order.setSourceBillCode(purchase.getBillCode());
        order.setSourceBillType(PURCHASE_SOURCE_BILL_TYPE);
        order.setEntryType(PURCHASE_ENTRY_TYPE);
    }

    /**
     * 更新条件：MP 默认更新策略会跳过 null 字段，可清空的单选/日期/源单列必须显式置 NULL，
     * 否则「先填后清」在前端表现为清空无效。单据日期不参与（见 {@link #buildHead}）
     *
     * @param base    头表入参
     * @param entryId 主键
     * @return 更新包装器
     */
    private LambdaUpdateWrapper<AssetEntryOrder> clearableWrapper(AssetEntryOrderBaseVo base, Long entryId) {
        boolean clearSource = ObjectUtil.isEmpty(base.getSourceBillId());
        return new LambdaUpdateWrapper<AssetEntryOrder>()
                .eq(AssetEntryOrder::getEntryId, entryId)
                .set(Objects.isNull(base.getEntryDate()), AssetEntryOrder::getEntryDate, null)
                .set(Objects.isNull(base.getPurchaseDate()), AssetEntryOrder::getPurchaseDate, null)
                .set(Objects.isNull(base.getPreparedDeptId()), AssetEntryOrder::getPreparedDeptId, null)
                .set(Objects.isNull(base.getAcceptUserId()), AssetEntryOrder::getAcceptUserId, null)
                .set(Objects.isNull(base.getAcceptDeptId()), AssetEntryOrder::getAcceptDeptId, null)
                .set(Objects.isNull(base.getSupplierId()), AssetEntryOrder::getSupplierId, null)
                .set(clearSource, AssetEntryOrder::getSourceBillId, null)
                .set(clearSource, AssetEntryOrder::getSourceBillCode, null)
                .set(clearSource, AssetEntryOrder::getSourceBillType, null);
    }

    /**
     * 修改/提交用的头实体：入参字段 + 主键 + 单号（未改单号时原值回写，保证审批参数里 formCode 不为空）。
     * <b>单据日期不参与编辑</b>：库里已有值就原样保留，入参传了也忽略；库里为空（本列可空的历史单）才补当天，
     * 否则这种单一提交就永远过不了「单据日期必填」这一关
     *
     * @param base    头表入参
     * @param user    登录人
     * @param existing 库中现有单据
     * @return 头实体
     */
    private AssetEntryOrder buildHead(AssetEntryOrderBaseVo base, SecurityUserInfo user, AssetEntryOrder existing) {
        AssetEntryOrder head = buildOrder(base, user);
        head.setEntryId(existing.getEntryId());
        head.setBillDate(ObjectUtil.defaultIfNull(existing.getBillDate(), DateUtil.date()));
        String custom = CharSequenceUtil.trim(base.getBillCode());
        head.setBillCode(CharSequenceUtil.isEmpty(custom)
                ? existing.getBillCode()
                : resolveBillCode(custom, existing.getEntryId(), user, existing.getBillCode()));
        return head;
    }

    /**
     * 由采购单生成入库单（审核通过自动生成与拆单共用）：头表、明细、件级 SN、明细分类各一次落库。
     * 组织与租户一律取单据自身——回调里的登录人是审批人，用它落归属会把单据做到审批人的组织下；
     * 制单人自动生成记为系统、拆单沿用被拆单据，创建人沿用来源单据的创建人，否则「本人」数据范围的制单人查不到这张自动生成的单
     *
     * @param purchase   来源采购单
     * @param splitFrom  被拆的入库单，自动生成时为空
     * @param remainRows 未入库的采购明细
     * @return 新入库单id
     */
    private Long insertSourcedOrder(AssetPurchaseOrder purchase, AssetEntryOrder splitFrom,
                                    List<AssetPurchaseDetail> remainRows) {
        Long orgId = purchase.getOrgId();
        Long tenantId = ObjectUtil.isNull(splitFrom) ? purchase.getTenantId() : splitFrom.getTenantId();
        AssetEntryOrder order = new AssetEntryOrder();
        order.setEntryId(IdWorker.getId());
        order.setBillCode(generateBillCode(order.getEntryId(), orgId, tenantId));
        order.setBillDate(DateUtil.date());
        applySourcedPreparedBy(order, splitFrom);
        order.setEntryType(PURCHASE_ENTRY_TYPE);
        order.setSourceBillId(purchase.getPurchaseOrderId());
        order.setSourceBillCode(purchase.getBillCode());
        order.setSourceBillType(PURCHASE_SOURCE_BILL_TYPE);
        order.setSupplierId(purchase.getSupplierId());
        order.setSupplierName(blankToEmpty(purchase.getSupplierName()));
        order.setContactName(blankToEmpty(purchase.getContactName()));
        order.setContactPhone(blankToEmpty(purchase.getContactPhone()));
        order.setSplitFromEntryId(ObjectUtil.isNull(splitFrom) ? null : splitFrom.getEntryId());
        order.setRemark("");
        order.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        order.setOrgId(orgId);
        order.setTenantId(tenantId);
        order.setCreateBy(ObjectUtil.isNull(splitFrom) ? purchase.getCreateBy() : splitFrom.getCreateBy());
        order.setUpdateBy(order.getCreateBy());
        baseMapper.insert(order);
        Map<Long, String> specNameMap = mapStandardSpecNames(remainRows.stream()
                .map(AssetPurchaseDetail::getStandardItemId).toList(), orgId);
        Map<Long, List<Long>> categoryByPurchaseDetail = categoryRelService.mapCategoryIdsByHost(
                remainRows.stream().map(AssetPurchaseDetail::getPurchaseDetailId).toList(), PURCHASE_HOST_TYPE, orgId);
        List<AssetEntryDetail> details = new ArrayList<>(remainRows.size());
        List<AssetEntrySn> snRows = new ArrayList<>();
        Map<Long, List<Long>> categoryByEntryDetail = new HashMap<>(remainRows.size());
        for (AssetPurchaseDetail purchaseDetail : remainRows) {
            AssetEntryDetail detail = buildSourcedDetail(order.getEntryId(), purchaseDetail, specNameMap, orgId, tenantId);
            details.add(detail);
            List<Long> categoryIds = categoryByPurchaseDetail.get(purchaseDetail.getPurchaseDetailId());
            if (CollUtil.isNotEmpty(categoryIds)) {
                categoryByEntryDetail.put(detail.getEntryDetailId(), categoryIds);
            }
            snRows.addAll(buildSourcedSnRows(detail, tenantId));
        }
        assetEntryDetailMapper.insertBatchSomeColumn(details);
        categoryRelService.saveRelBatch(categoryByEntryDetail, ENTRY_HOST_TYPE, orgId, tenantId);
        if (CollUtil.isNotEmpty(snRows)) {
            assetEntrySnMapper.insertBatchSomeColumn(snRows);
        }
        return order.getEntryId();
    }

    /**
     * 制单人：采购单审核通过自动生成记为系统，拆单沿用被拆那张单据的制单人及其部门
     *
     * @param order     待落库的入库单头表
     * @param splitFrom 被拆的入库单，自动生成时为空
     */
    private void applySourcedPreparedBy(AssetEntryOrder order, AssetEntryOrder splitFrom) {
        if (ObjectUtil.isNull(splitFrom)) {
            order.setPreparedBy(CommonConstants.SYSTEM_BY);
            order.setPreparedName(StringUtils.EMPTY);
            return;
        }
        order.setPreparedBy(splitFrom.getPreparedBy());
        order.setPreparedName(blankToEmpty(splitFrom.getPreparedName()));
        order.setPreparedDeptId(splitFrom.getPreparedDeptId());
        order.setPreparedDeptName(blankToEmpty(splitFrom.getPreparedDeptName()));
    }

    /**
     * 由采购明细生成入库明细：入库数量取「采购数量 − 已入库数量」的剩余量，单价取采购单价，总金额由本次入库数量×单价算出
     * （不能用采购金额，拆单后剩余量小于采购数量），标准品名取采购明细快照（该列为空时回退标准物当前品名）；
     * SN 不往下带，由 buildSourcedSnRows 补空行
     *
     * @param entryId        新入库单id
     * @param purchaseDetail 未入库的采购明细
     * @param specNameMap    标准物id -> 标准品名
     * @param orgId          单据组织（取来源单据，不取登录人）
     * @param tenantId       单据租户
     * @return 待批量落库的明细行（已赋雪花id）
     */
    private AssetEntryDetail buildSourcedDetail(Long entryId, AssetPurchaseDetail purchaseDetail,
                                                Map<Long, String> specNameMap, Long orgId, Long tenantId) {
        AssetEntryDetail detail = new AssetEntryDetail();
        detail.setEntryDetailId(IdWorker.getId());
        detail.setEntryId(entryId);
        detail.setStandardItemId(purchaseDetail.getStandardItemId());
        detail.setSpecName(defaultText(purchaseDetail.getSpecName(), Objects.isNull(purchaseDetail.getStandardItemId())
                ? null : specNameMap.get(purchaseDetail.getStandardItemId())));
        detail.setAssetName(purchaseDetail.getAssetName());
        detail.setSpecModel(purchaseDetail.getSpecModel());
        detail.setPurchaseNum(purchaseDetail.getPurchaseNum());
        detail.setQty(remainQty(purchaseDetail));
        detail.setMeterUnitName(purchaseDetail.getMeterUnitName());
        detail.setPrice(purchaseDetail.getPurchasePrice());
        detail.setTotalAmount(sourcedTotalAmount(detail.getQty(), purchaseDetail.getPurchasePrice()));
        detail.setPurchaseDetailId(purchaseDetail.getPurchaseDetailId());
        detail.setOrgId(orgId);
        detail.setTenantId(tenantId);
        return detail;
    }

    /**
     * 生成明细的入库总金额。单价未填时留空而不是落 0：该列可空，0 会让「采购单没填价」显示成「价格为 0 的入库」
     *
     * @param qty   本次入库数量
     * @param price 采购单价
     * @return 总金额，数量或单价为空时为空
     */
    private BigDecimal sourcedTotalAmount(Integer qty, BigDecimal price) {
        return ObjectUtil.hasNull(qty, price) ? null : price.multiply(BigDecimal.valueOf(qty));
    }

    /**
     * 拆单/自动生成的件级 SN：一行 qty 件，sn 留空由入库时补录
     *
     * @param detail   已落库id的明细行
     * @param tenantId 单据租户id
     * @return 待批量落库的 SN 行
     */
    private List<AssetEntrySn> buildSourcedSnRows(AssetEntryDetail detail, Long tenantId) {
        return buildSnRows(detail, new ArrayList<>(), true, detail.getOrgId(), tenantId);
    }

    /**
     * 审核通过后回写采购单：已入库数量按「该采购单下所有审核通过入库单」的明细汇总重算（非累加，重复回调不翻倍），
     * 入库状态由总量推导
     *
     * @param order 审核通过的入库单
     */
    private void writeBackPurchase(AssetEntryOrder order) {
        if (!isPurchaseSourced(order)) {
            return;
        }
        Long purchaseOrderId = order.getSourceBillId();
        List<AssetPurchaseDetail> purchaseDetails = assetPurchaseDetailMapper.selectList(
                new LambdaQueryWrapper<AssetPurchaseDetail>()
                        .eq(AssetPurchaseDetail::getPurchaseOrderId, purchaseOrderId)
                        .eq(AssetPurchaseDetail::getOrgId, order.getOrgId()));
        if (CollUtil.isEmpty(purchaseDetails)) {
            return;
        }
        Map<Long, Integer> enteredMap = sumQtyByPurchaseDetail(purchaseOrderId, order.getOrgId(), APPROVED_FLOW_STATES, null);
        int totalPurchase = NumberConstants.ZERO;
        int totalEntered = NumberConstants.ZERO;
        for (AssetPurchaseDetail purchaseDetail : purchaseDetails) {
            int purchaseNum = ObjectUtil.defaultIfNull(purchaseDetail.getPurchaseNum(), NumberConstants.ZERO);
            int entered = Math.min(enteredMap.getOrDefault(purchaseDetail.getPurchaseDetailId(), NumberConstants.ZERO), purchaseNum);
            updateEnteredNum(purchaseDetail.getPurchaseDetailId(), entered);
            totalPurchase += purchaseNum;
            totalEntered += entered;
        }
        updateEntryStatus(purchaseOrderId, AssetEntryProgressEnum.of(totalEntered, totalPurchase).getValue(), order.getOrgId());
    }

    /**
     * 按采购明细汇总某几种状态入库单的入库数量（组织按单据取，回调里登录人是审批人）
     * <p>
     * 这里是全采购单口径、不区分拆单链：维护的是采购单账面上的「已入库数量」，
     * 链外手工单入的货同样要扣进这个账面，否则采购单的入库进度与剩余量都会算少。
     * 提交时的额度校验走 {@link #sumQtyWithinLineage}，两边口径不同是刻意的。
     *
     * @param purchaseOrderId 采购单id
     * @param orgId           单据组织
     * @param flowStates      参与汇总的入库单状态
     * @param excludeEntryId  排除的入库单id（编辑重提交时排除自身，可空）
     * @return 采购明细id -> 数量合计
     */
    private Map<Long, Integer> sumQtyByPurchaseDetail(Long purchaseOrderId, Long orgId, Collection<Integer> flowStates,
                                                     Long excludeEntryId) {
        List<Long> entryIds = list(new LambdaQueryWrapper<AssetEntryOrder>()
                .select(AssetEntryOrder::getEntryId)
                .eq(AssetEntryOrder::getSourceBillId, purchaseOrderId)
                .eq(AssetEntryOrder::getSourceBillType, PURCHASE_SOURCE_BILL_TYPE)
                .in(AssetEntryOrder::getFlowStatus, flowStates)
                .ne(ObjectUtil.isNotEmpty(excludeEntryId), AssetEntryOrder::getEntryId, excludeEntryId)
                .eq(AssetEntryOrder::getOrgId, orgId)
                .orderByAsc(AssetEntryOrder::getEntryId)
                .last("FOR UPDATE"))
                .stream().map(AssetEntryOrder::getEntryId).toList();
        return sumQtyByEntryIds(entryIds, orgId);
    }

    /**
     * 提交校验用的占用量：只算本单所在拆单链（沿 split_from_entry_id 连成的上下游一条线）上、
     * 指定状态的其它入库单。同一采购单下另起一张手工单与本单没有拆单关系，不互相占用额度
     *
     * @param order      待提交头表
     * @param flowStates 参与汇总的入库单状态
     * @return 采购明细id -> 数量合计
     */
    private Map<Long, Integer> sumQtyWithinLineage(AssetEntryOrder order, Collection<Integer> flowStates) {
        List<AssetEntryOrder> heads = list(new LambdaQueryWrapper<AssetEntryOrder>()
                .select(AssetEntryOrder::getEntryId, AssetEntryOrder::getSplitFromEntryId, AssetEntryOrder::getFlowStatus)
                .eq(AssetEntryOrder::getSourceBillId, order.getSourceBillId())
                .eq(AssetEntryOrder::getSourceBillType, PURCHASE_SOURCE_BILL_TYPE)
                .eq(AssetEntryOrder::getOrgId, order.getOrgId())
                .orderByAsc(AssetEntryOrder::getEntryId)
                .last("FOR UPDATE"));
        Set<Long> lineageIds = collectLineageIds(heads, order.getEntryId());
        List<Long> entryIds = heads.stream()
                .filter(head -> !Objects.equals(head.getEntryId(), order.getEntryId()))
                .filter(head -> flowStates.contains(head.getFlowStatus()))
                .map(AssetEntryOrder::getEntryId)
                .filter(lineageIds::contains)
                .toList();
        return sumQtyByEntryIds(entryIds, order.getOrgId());
    }

    /**
     * 取本单的拆单链：先沿 split_from_entry_id 上溯到根，再从链上每个节点向下收集子孙
     *
     * @param heads   同一采购单下的入库单头（含拆单来源列）
     * @param entryId 本单id
     * @return 链上全部入库单id，含本单自己
     */
    private Set<Long> collectLineageIds(List<AssetEntryOrder> heads, Long entryId) {
        Map<Long, Long> parentById = new HashMap<>(heads.size());
        Map<Long, List<Long>> childrenByParent = new HashMap<>(heads.size());
        for (AssetEntryOrder head : heads) {
            parentById.put(head.getEntryId(), head.getSplitFromEntryId());
            if (ObjectUtil.isNotEmpty(head.getSplitFromEntryId())) {
                childrenByParent.computeIfAbsent(head.getSplitFromEntryId(), key -> new ArrayList<>()).add(head.getEntryId());
            }
        }
        Set<Long> lineageIds = new HashSet<>(heads.size());
        Deque<Long> pending = new ArrayDeque<>();
        Long cursor = entryId;
        while (ObjectUtil.isNotEmpty(cursor) && lineageIds.add(cursor)) {
            pending.add(cursor);
            cursor = parentById.get(cursor);
        }
        while (!pending.isEmpty()) {
            for (Long child : childrenByParent.getOrDefault(pending.poll(), List.of())) {
                if (lineageIds.add(child)) {
                    pending.add(child);
                }
            }
        }
        return lineageIds;
    }

    /**
     * 按入库单id集合汇总明细的采购明细维度数量
     *
     * @param entryIds 参与汇总的入库单id
     * @param orgId    单据组织
     * @return 采购明细id -> 数量合计
     */
    private Map<Long, Integer> sumQtyByEntryIds(Collection<Long> entryIds, Long orgId) {
        if (CollUtil.isEmpty(entryIds)) {
            return MapUtil.newHashMap();
        }
        return assetEntryDetailMapper.selectList(new LambdaQueryWrapper<AssetEntryDetail>()
                        .select(AssetEntryDetail::getPurchaseDetailId, AssetEntryDetail::getQty)
                        .in(AssetEntryDetail::getEntryId, entryIds)
                        .eq(AssetEntryDetail::getOrgId, orgId)
                        .orderByAsc(AssetEntryDetail::getEntryDetailId)
                        .last("FOR UPDATE"))
                .stream().filter(detail -> ObjectUtil.isNotEmpty(detail.getPurchaseDetailId()))
                .collect(Collectors.groupingBy(AssetEntryDetail::getPurchaseDetailId,
                        Collectors.summingInt(detail -> ObjectUtil.defaultIfNull(detail.getQty(), NumberConstants.ZERO))));
    }

    /**
     * 回写采购明细的已入库数量：按明细主键只更新 entered_num 一列，值由调用方重算后传入
     *
     * @param purchaseDetailId 采购明细id
     * @param enteredNum       重算后的已入库数量
     */
    private void updateEnteredNum(Long purchaseDetailId, Integer enteredNum) {
        assetPurchaseDetailMapper.update(null, new LambdaUpdateWrapper<AssetPurchaseDetail>()
                .set(AssetPurchaseDetail::getEnteredNum, enteredNum)
                .eq(AssetPurchaseDetail::getPurchaseDetailId, purchaseDetailId));
    }

    /**
     * 回写采购单入库状态：按采购单id + 组织更新 entry_status，并带上更新人与更新时间
     *
     * @param purchaseOrderId 采购单id
     * @param entryStatus     入库进度枚举值
     * @param orgId           单据组织
     */
    private void updateEntryStatus(Long purchaseOrderId, Integer entryStatus, Long orgId) {
        assetPurchaseOrderMapper.update(null, new LambdaUpdateWrapper<AssetPurchaseOrder>()
                .set(AssetPurchaseOrder::getEntryStatus, entryStatus)
                .set(AssetPurchaseOrder::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(AssetPurchaseOrder::getUpdateTime, new Date())
                .eq(AssetPurchaseOrder::getPurchaseOrderId, purchaseOrderId)
                .eq(AssetPurchaseOrder::getOrgId, orgId));
    }

    /**
     * 是否采购入库：源单id非空且源单类型为资产采购单，决定是否要回写采购单并拆单
     *
     * @param order 入库单头表
     * @return 是否来自采购单
     */
    private boolean isPurchaseSourced(AssetEntryOrder order) {
        return ObjectUtil.isNotEmpty(order.getSourceBillId())
                && ObjectUtil.equals(order.getSourceBillType(), PURCHASE_SOURCE_BILL_TYPE);
    }

    /**
     * 采购单下「占用中」（{@link #OPEN_FLOW_STATES}：未提交/审批中/审批驳回/审批拒绝）的入库单id，
     * 读带 FOR UPDATE，与采购单头行锁配合把并发生成/拆单串行化
     *
     * @param purchaseOrderId 采购单id
     * @param orgId           单据组织
     * @return 入库单id集合，无占用单据时为空集合
     */
    private List<Long> selectOpenOrderIds(Long purchaseOrderId, Long orgId) {
        return list(new LambdaQueryWrapper<AssetEntryOrder>()
                .select(AssetEntryOrder::getEntryId)
                .eq(AssetEntryOrder::getSourceBillId, purchaseOrderId)
                .eq(AssetEntryOrder::getSourceBillType, PURCHASE_SOURCE_BILL_TYPE)
                .in(AssetEntryOrder::getFlowStatus, OPEN_FLOW_STATES)
                .eq(AssetEntryOrder::getOrgId, orgId)
                .orderByAsc(AssetEntryOrder::getEntryId)
                .last("FOR UPDATE"))
                .stream().map(AssetEntryOrder::getEntryId).toList();
    }

    /**
     * 采购单下仍有未入库数量的明细。
     * entered_num 由入库单审核通过回写，本方法在采购单头行锁内执行，
     * 读必须带 FOR UPDATE：否则并发事务已回写、本事务的可重复读快照还是旧值，会按已入库的量再拆一单
     *
     * @param purchaseOrderId 采购单id
     * @param orgId           单据组织
     * @return 未入库明细
     */
    private List<AssetPurchaseDetail> selectRemainingDetails(Long purchaseOrderId, Long orgId) {
        return assetPurchaseDetailMapper.selectList(new LambdaQueryWrapper<AssetPurchaseDetail>()
                        .eq(AssetPurchaseDetail::getPurchaseOrderId, purchaseOrderId)
                        .eq(AssetPurchaseDetail::getOrgId, orgId)
                        .orderByAsc(AssetPurchaseDetail::getPurchaseDetailId)
                        .last("FOR UPDATE"))
                .stream().filter(detail -> remainQty(detail) > NumberConstants.ZERO).collect(Collectors.toList());
    }

    /**
     * 采购明细剩余未入库量：采购数量 − 已入库数量，两列空值都按 0 计
     * <p>
     * 「已入库数量」是全采购单的账面值（含链外手工单），所以自动带出的数量只会偏少不会偏多；
     * 提交校验不再看这个账面，改按本单拆单链计额度（见 {@link #sumQtyWithinLineage}）。
     *
     * @param detail 采购明细
     * @return 剩余数量，超量入库时为负数
     */
    private int remainQty(AssetPurchaseDetail detail) {
        int purchaseNum = ObjectUtil.defaultIfNull(detail.getPurchaseNum(), NumberConstants.ZERO);
        int entered = ObjectUtil.defaultIfNull(detail.getEnteredNum(), NumberConstants.ZERO);
        return purchaseNum - entered;
    }

    /**
     * 源单校验：先过采购单数据权限（组织 + 角色数据范围），再要求审核通过，
     * 否则可以凭一个自己看不见的采购单id建入库单
     *
     * @param purchaseOrderId 采购单id
     * @return 采购单
     */
    private AssetPurchaseOrder requirePurchaseOrder(Long purchaseOrderId) {
        AssetPurchaseOrder purchase = assetDataScopeService.requirePurchaseOrder(purchaseOrderId);
        if (ObjectUtil.notEqual(purchase.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())) {
            throw new ServiceException(AssetErrorCode.ASSET_ENTRY_SOURCE_NOT_APPROVED);
        }
        return purchase;
    }

    /**
     * 单参重载：组织取当前登录人，只用于用户手工新增/提交的链路
     *
     * @param standardItemIds 标准物id集合
     * @return 标准物id -> 标准品名
     */
    private Map<Long, String> mapStandardSpecNames(List<Long> standardItemIds) {
        return mapStandardSpecNames(standardItemIds, SecurityUtil.getUser().getOrgId());
    }

    /**
     * 标准规格物品名快照：审核回调里登录人是审批人，组织必须按单据取
     *
     * @param standardItemIds 标准物id集合
     * @param orgId           单据组织
     * @return 标准物id -> 标准品名
     */
    private Map<Long, String> mapStandardSpecNames(List<Long> standardItemIds, Long orgId) {
        List<Long> ids = cleanIds(standardItemIds);
        if (CollUtil.isEmpty(ids)) {
            return MapUtil.newHashMap();
        }
        return assetStandardItemMapper.selectList(new LambdaQueryWrapper<AssetStandardItem>()
                        .select(AssetStandardItem::getStandardItemId, AssetStandardItem::getSpecName)
                        .in(AssetStandardItem::getStandardItemId, ids)
                        .eq(AssetStandardItem::getOrgId, orgId))
                .stream().filter(item -> CharSequenceUtil.isNotEmpty(item.getSpecName()))
                .collect(Collectors.toMap(AssetStandardItem::getStandardItemId, AssetStandardItem::getSpecName,
                        (first, second) -> first));
    }

    /**
     * 写回单据审批状态：只更新 flow_status 与更新人、更新时间，按主键直接改，不再判当前状态
     *
     * @param entryId    入库单id
     * @param flowStatus 目标状态
     */
    private void updateFlowStatus(Long entryId, Integer flowStatus) {
        update(new LambdaUpdateWrapper<AssetEntryOrder>()
                .set(AssetEntryOrder::getFlowStatus, flowStatus)
                .set(AssetEntryOrder::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(AssetEntryOrder::getUpdateTime, new Date())
                .eq(AssetEntryOrder::getEntryId, entryId));
    }

    /**
     * 组装流程发起参数：modelId 取单据 instanceId，formId/formCode 取 entryId/billCode，
     * 制单人与部门取单据落库值（审批页要显示制单人而非登录人），单据类型固定为资产入库单
     *
     * @param order 已落库头表
     * @return 提交参数
     */
    private PcsSubmitParam buildSubmitParam(AssetEntryOrder order) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(order.getInstanceId());
        param.setFormId(order.getEntryId());
        param.setFormCode(order.getBillCode());
        param.setPreparedBy(order.getPreparedBy());
        param.setPreparedName(order.getPreparedName());
        param.setDeptId(order.getPreparedDeptId());
        param.setDeptName(order.getPreparedDeptName());
        param.setBillDate(order.getBillDate());
        param.setBillType(BizSourceBillTypeEnum.ASSET_ENTRY_ORDER.getValue());
        param.setBizFormData(order);
        return param;
    }

    /**
     * 删除资格校验：只要有任一单据状态不在 {@link #DELETABLE_FLOW_STATES}（未提交、审批驳回）就整批拒绝，抛 94072
     *
     * @param orders 待删单据集合
     */
    private void requireDeletable(List<AssetEntryOrder> orders) {
        boolean blocked = orders.stream().anyMatch(order -> !DELETABLE_FLOW_STATES.contains(order.getFlowStatus()));
        if (blocked) {
            throw new ServiceException(AssetErrorCode.ASSET_ENTRY_STATUS_CANNOT_DELETE);
        }
    }

    /**
     * 按入库单集合取明细：组织锚定登录人，明细id升序返回
     *
     * @param entryIds 入库单id集合
     * @return 明细集合，入参为空返回空集合而非 null
     */
    private List<AssetEntryDetail> selectDetails(Collection<Long> entryIds) {
        if (CollUtil.isEmpty(entryIds)) {
            return new ArrayList<>();
        }
        return assetEntryDetailMapper.selectList(new LambdaQueryWrapper<AssetEntryDetail>()
                .in(AssetEntryDetail::getEntryId, entryIds)
                .eq(AssetEntryDetail::getOrgId, SecurityUtil.getUser().getOrgId())
                .orderByAsc(AssetEntryDetail::getEntryDetailId));
    }

    /**
     * 单号：传值即自定义（走编码规则框架查重），留空走编码规则取号，与采购单/资产档案同一处理方式
     *
     * @param billCode     入参单号
     * @param billId       单据id（取号用）
     * @param user         登录人
     * @param originalCode 原单号（修改时与其相同则免查重）
     * @return 落库单号
     */
    private String resolveBillCode(String billCode, Long billId, SecurityUserInfo user, String originalCode) {
        String custom = CharSequenceUtil.trim(billCode);
        // 编码规则框架的查重按单号+组织+租户统计，排不掉当前行，编辑未改号时先短路
        if (CharSequenceUtil.isNotEmpty(custom) && CharSequenceUtil.equals(custom, originalCode)) {
            return custom;
        }
        return generateBillCode(custom, billId, user.getOrgId(), user.getTenantId());
    }

    /**
     * 单号取值：自定义走编码规则框架查重，留空走规则生成，与其它单据同一入口
     *
     * @param billCode 自定义单号（可空）
     * @param billId   单据id
     * @param orgId    单据组织
     * @param tenantId 单据租户
     * @return 单号
     */
    private String generateBillCode(String billCode, Long billId, Long orgId, Long tenantId) {
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(
                SysRuleBillCodeEnum.ASSET_ENTRY_ORDER,
                BizSourceBillTypeEnum.ASSET_ENTRY_ORDER,
                billId,
                CharSequenceUtil.emptyToNull(billCode),
                orgId,
                tenantId);
        return codeRuleBillService.getCodeAndValidRepeat(paramVo);
    }

    /**
     * 三参重载：不带自定义单号，纯按编码规则取号（自动生单与审批后拆单用）
     *
     * @param billId   单据id
     * @param orgId    单据组织
     * @param tenantId 单据租户
     * @return 单号
     */
    private String generateBillCode(Long billId, Long orgId, Long tenantId) {
        return generateBillCode(null, billId, orgId, tenantId);
    }

    /**
     * 批量入参校验：集合为空或全是 null 都抛 94000，通过则去 null 去重
     *
     * @param idList 入参id集合
     * @return 有效id集合
     */
    private List<Long> requireDistinctIds(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            throw new ServiceException(AssetErrorCode.ASSET_SELECT_RECORD);
        }
        List<Long> ids = idList.stream().filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException(AssetErrorCode.ASSET_SELECT_RECORD);
        }
        return ids;
    }

    /**
     * id 集合清洗：去 null 去重，null 入参返回空集合，不校验是否为空
     *
     * @param idList 入参id集合
     * @return 清洗后的id集合
     */
    private List<Long> cleanIds(List<Long> idList) {
        return CollUtil.emptyIfNull(idList).stream().filter(Objects::nonNull).distinct().toList();
    }

    /**
     * 批量取用户姓名映射：先过滤集合内的 null id，没有有效id时返回空Map而不是 null
     *
     * @param userIds 用户id集合
     * @return 用户id -> 姓名
     */
    private Map<Long, String> mapUserNames(Collection<Long> userIds) {
        Set<Long> notNullIds = userIds.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        return CollUtil.isEmpty(notNullIds) ? MapUtil.newHashMap() : sysUserQueryService.getUserIdNameMapByUserIds(notNullIds);
    }

    /**
     * 取值兜底：入参空白时用 fallback，否则 trim 后返回
     *
     * @param value    入参值
     * @param fallback 兜底值（原样返回，不再 trim）
     * @return 生效值
     */
    private String defaultText(String value, String fallback) {
        return CharSequenceUtil.isBlank(value) ? fallback : CharSequenceUtil.trim(value);
    }

    /**
     * 头表文本列取值：trim 后 null 转空串，保证「先填后清」能真正把库里的值覆盖成空
     *
     * @param value 入参值
     * @return trim 后的文本，null 返回空串
     */
    private String blankToEmpty(String value) {
        return CharSequenceUtil.emptyIfNull(CharSequenceUtil.trim(value));
    }

    /**
     * 明细文本列取值：trim，空白转 null（与头表「按空串落库」的约定不同）
     *
     * @param value 入参值
     * @return trim 后的文本，空白返回 null
     */
    private String trimToNull(String value) {
        return CharSequenceUtil.trimToNull(value);
    }

    /**
     * 件级 SN 入参逐项 trim：空白项按空串保留位置，元素个数不变（SN 按行序对位建档）
     *
     * @param values 入参sn集合
     * @return 处理后的集合，null 入参返回空集合
     */
    private List<String> trimList(List<String> values) {
        return CollUtil.emptyIfNull(values).stream().map(this::blankToEmpty).collect(Collectors.toList());
    }
}
