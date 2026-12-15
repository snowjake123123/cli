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
import com.huake.erp.asset.dao.AssetInfoMapper;
import com.huake.erp.asset.dao.AssetPurchaseDetailMapper;
import com.huake.erp.asset.dao.AssetPurchaseOrderMapper;
import com.huake.erp.asset.dao.AssetStandardItemMapper;
import com.huake.erp.asset.entity.AssetEntryOrder;
import com.huake.erp.asset.entity.AssetInfo;
import com.huake.erp.asset.entity.AssetPurchaseDetail;
import com.huake.erp.asset.entity.AssetPurchaseOrder;
import com.huake.erp.asset.entity.AssetStandardItem;
import com.huake.erp.asset.enums.AssetCategoryHostTypeEnum;
import com.huake.erp.asset.enums.AssetEntryProgressEnum;
import com.huake.erp.asset.service.AssetSubmitValidator.Column;
import com.huake.erp.asset.vo.req.AssetPurchaseDetailReqVo;
import com.huake.erp.asset.vo.req.AssetPurchaseListSubmitVo;
import com.huake.erp.asset.vo.req.AssetPurchaseOrderBaseVo;
import com.huake.erp.asset.vo.req.AssetPurchaseOrderPageVo;
import com.huake.erp.asset.vo.req.AssetPurchaseOrderReqVo;
import com.huake.erp.asset.vo.resp.AssetPurchaseDetailResp;
import com.huake.erp.asset.vo.resp.AssetPurchaseOrderDetailResp;
import com.huake.erp.asset.vo.resp.AssetPurchaseOrderListResp;
import com.huake.erp.business.service.cancel.IOrderRevokeService;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.annotation.RevokeHandler;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.AssetErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 资产采购单 服务实现类
 * <p>
 * 单据没有业务状态列（DDL 已删 status），可操作性只看 flowStatus；
 * 审批通过回调在同事务内同步反射执行，故 generateEntryOrder 必须幂等。
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Slf4j
@Service
@RevokeHandler(billType = BizSourceBillTypeEnum.ASSET_PURCHASE_ORDER)
@FileObjTypeData(objType = FileObjTypeEnum.ASSET_PURCHASE_CONTRACT)
public class AssetPurchaseOrderService extends ServiceImpl<AssetPurchaseOrderMapper, AssetPurchaseOrder>
        implements IService<AssetPurchaseOrder>, IFileObjService, IOrderRevokeService {

    private static final String NAMES_SEPARATOR = ",";
    private static final Integer ENTRY_STATUS_NONE = 0;
    private static final Long NULL_SENTINEL_ID = 0L;
    private static final Integer PURCHASE_HOST_TYPE = AssetCategoryHostTypeEnum.PURCHASE_DETAIL.getValue();
    private static final Integer PURCHASE_CONTRACT_OBJ_TYPE = FileObjTypeEnum.ASSET_PURCHASE_CONTRACT.getObjType();
    private static final List<Integer> DELETABLE_FLOW_STATES =
            Arrays.asList(PcsFlowStateEnum.NONE_COMMIT.getCode(), PcsFlowStateEnum.REJECTED.getCode());

    @Resource
    private AssetSubmitValidator assetSubmitValidator;
    @Resource
    private AssetPurchaseDetailMapper assetPurchaseDetailMapper;
    @Resource
    private AssetInfoMapper assetInfoMapper;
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
    private AssetEntryOrderService assetEntryOrderService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    /**
     * 采购单分页
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    public BaseResult<Page<AssetPurchaseOrderListResp>> getOrderPage(AssetPurchaseOrderPageVo pageVo) {
        long pageNum = ObjectUtil.defaultIfNull(pageVo.getPageNum(), CommonConstants.DEFAULT_PAGE_NUM).longValue();
        long pageSize = ObjectUtil.defaultIfNull(pageVo.getPageSize(), CommonConstants.DEFAULT_PAGE_SIZE).longValue();
        prepareQuery(pageVo);
        Page<AssetPurchaseOrderListResp> data = baseMapper.findOrderPage(new Page<>(pageNum, pageSize), pageVo);
        fillListRecords(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 制单人漏斗
     *
     * @param pageVo 入参
     * @return 候选制单人
     */
    public BaseResult<Page<SysUser>> funnelPrepared(AssetPurchaseOrderPageVo pageVo) {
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
    public BaseResult<Page<SysDept>> funnelPreparedDept(AssetPurchaseOrderPageVo pageVo) {
        pageVo.setPreparedDeptList(null);
        prepareQuery(pageVo);
        Page<SysDept> data = baseMapper.funnelPreparedDept(funnelPage(pageVo), pageVo);
        nullDeptNameToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 需求人漏斗
     *
     * @param pageVo 入参
     * @return 候选需求人
     */
    public BaseResult<Page<SysUser>> funnelRequireUser(AssetPurchaseOrderPageVo pageVo) {
        pageVo.setRequireUserList(null);
        prepareQuery(pageVo);
        Page<SysUser> data = baseMapper.funnelRequireUser(funnelPage(pageVo), pageVo);
        nullNameToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 需求人部门漏斗
     *
     * @param pageVo 入参
     * @return 候选需求人部门
     */
    public BaseResult<Page<SysDept>> funnelRequireDept(AssetPurchaseOrderPageVo pageVo) {
        pageVo.setRequireDeptList(null);
        prepareQuery(pageVo);
        Page<SysDept> data = baseMapper.funnelRequireDept(funnelPage(pageVo), pageVo);
        nullDeptNameToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 供应商漏斗（按名称去重，未填写归到「空」这一档，回传值原样作为 supplierNameList）
     *
     * @param pageVo 入参
     * @return 候选供应商名称
     */
    public BaseResult<Page<String>> funnelSupplier(AssetPurchaseOrderPageVo pageVo) {
        pageVo.setSupplierNameList(null);
        prepareQuery(pageVo);
        Page<String> data = baseMapper.funnelSupplier(funnelPage(pageVo), pageVo);
        funnelNullTextService.nullValueToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 资产分类漏斗（命中明细任一分类即返回）
     *
     * @param pageVo 入参
     * @return 候选分类
     */
    public BaseResult<Page<DownListVo>> funnelCategory(AssetPurchaseOrderPageVo pageVo) {
        pageVo.setCategoryIdList(null);
        prepareQuery(pageVo);
        return BaseResult.ofSuccess(baseMapper.funnelCategory(funnelPage(pageVo), pageVo));
    }

    /**
     * 漏斗候选值分页参数：入参与列表同一套，缺省第 1 页 10 条（条数由前端控制）
     */
    private <T> Page<T> funnelPage(AssetPurchaseOrderPageVo pageVo) {
        long pageNum = ObjectUtil.defaultIfNull(pageVo.getPageNum(), CommonConstants.DEFAULT_PAGE_NUM).longValue();
        long pageSize = ObjectUtil.defaultIfNull(pageVo.getPageSize(), CommonConstants.DEFAULT_PAGE_SIZE).longValue();
        return new Page<>(pageNum, pageSize);
    }

    /**
     * 采购单详情（头 + 明细 + 单个采购附件回显）
     *
     * @param purchaseOrderId 主键
     * @return 详情
     */
    public BaseResult<AssetPurchaseOrderDetailResp> getOrderDetail(Long purchaseOrderId) {
        AssetPurchaseOrder order = assetDataScopeService.requirePurchaseOrderForRead(purchaseOrderId);
        AssetPurchaseOrderDetailResp resp = new AssetPurchaseOrderDetailResp();
        BeanUtil.copyProperties(order, resp);
        resp.setDetails(toDetailResp(selectDetails(CollUtil.toList(purchaseOrderId))));
        resp.setCreateName(mapUserNames(CollUtil.toList(order.getCreateBy())).get(order.getCreateBy()));
        fillContractFile(resp, purchaseOrderId);
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 暂存采购单：仅取号与落库，不做必填校验
     *
     * @param reqVo 入参
     * @return 详情
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<AssetPurchaseOrderDetailResp> addOrder(AssetPurchaseOrderReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetPurchaseOrderBaseVo base = reqVo.getBase();
        Long purchaseOrderId = IdWorker.getId();
        AssetPurchaseOrder order = buildOrder(base, user);
        order.setPurchaseOrderId(purchaseOrderId);
        order.setBillCode(resolveBillCode(base.getBillCode(), purchaseOrderId, user, null));
        order.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        order.setEntryStatus(ENTRY_STATUS_NONE);
        baseMapper.insert(order);
        rebuildDetails(purchaseOrderId, reqVo.getDetails(), user);
        savePurchaseFiles(reqVo.getFileReq(), purchaseOrderId);
        return getOrderDetail(purchaseOrderId);
    }

    /**
     * 修改采购单：审批中不可编辑，明细覆盖式重建
     *
     * @param reqVo 入参
     * @return 修改条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> editOrder(AssetPurchaseOrderReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetPurchaseOrderBaseVo base = reqVo.getBase();
        AssetPurchaseOrder order = requireEditableOrder(base.getPurchaseOrderId(), user);
        Long purchaseOrderId = order.getPurchaseOrderId();
        AssetPurchaseOrder head = buildHead(base, user, order);
        int rows = baseMapper.update(head, clearableWrapper(base, purchaseOrderId));
        rebuildDetails(purchaseOrderId, reqVo.getDetails(), user);
        savePurchaseFiles(reqVo.getFileReq(), purchaseOrderId);
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 提交采购单：先落库（新增或修改），再按库里的行做提交校验，最后发起审批；
     * 未部署审批流直接阻断，否则 autoAgreeIfNoApprove 会让单据静默通过并生成入库单
     *
     * @param reqVo 入参（已由 SubmitGroup 校验表头与明细必填）
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submitOrder(AssetPurchaseOrderReqVo reqVo) {
        AssetPurchaseOrderBaseVo base = reqVo.getBase();
        requireApprovalDeployed(base.getInstanceId());
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetPurchaseOrder order = BizCommonCheckUtils.isNewOrder(base.getPurchaseOrderId())
                ? saveForSubmit(reqVo, user)
                : updateForSubmit(reqVo, user);
        // 落库后按库里的最终值校验：total_amount 这类列有 DDL 默认值，内存实体与库行并不总是一致
        validateSubmitReady(baseMapper.selectById(order.getPurchaseOrderId()));
        startFlow(order);
        return BaseResult.ofSuccess();
    }

    /**
     * 列表提交采购单：列表上没有表单，入参只有主键与流程 id，两个 id 都是硬性必传；
     * 落库跳过，头表必填（单据日期/供应商/订单总额）、明细行完整性与分类授权一律按库里的行判，
     * 与详情页提交共用 {@link #validateSubmitReady}，保证两条入口同一口径
     *
     * @param submitVo 入参（主键 + 审批流模型 id）
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> listSubmitOrder(AssetPurchaseListSubmitVo submitVo) {
        Long purchaseOrderId = Objects.isNull(submitVo) ? null : submitVo.getPurchaseOrderId();
        if (ObjectUtil.isEmpty(purchaseOrderId)) {
            throw new ServiceException(AssetErrorCode.ASSET_PURCHASE_ID_NOT_NULL);
        }
        requireApprovalDeployed(submitVo.getInstanceId());
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetPurchaseOrder order = requireEditableOrder(purchaseOrderId, user);
        validateSubmitReady(order);
        // 发起参数里的 modelId 取的是单据行的 instance_id（buildSubmitParam），列表提交必须先把
        // 请求带进来的流程 id 落回这列，否则会用暂存时的空值发起，走到框架的 autoAgree 静默通过
        baseMapper.update(null, new LambdaUpdateWrapper<AssetPurchaseOrder>()
                .set(AssetPurchaseOrder::getInstanceId, submitVo.getInstanceId())
                .eq(AssetPurchaseOrder::getPurchaseOrderId, purchaseOrderId));
        order.setInstanceId(submitVo.getInstanceId());
        startFlow(order);
        return BaseResult.ofSuccess();
    }

    /**
     * 审批流部署预检：未选流程（null/0）直接拒绝，否则框架按 autoAgreeIfNoApprove 默认值放行，
     * 单据会「提交即通过」并立刻生成下游入库单
     *
     * @param instanceId 前端流程选择组件回传的审批流模型 id
     */
    private void requireApprovalDeployed(Long instanceId) {
        if (!BizCommonCheckUtils.isEnableApproval(instanceId)) {
            throw new ServiceException(AssetErrorCode.ASSET_PURCHASE_APPROVAL_NOT_DEPLOYED);
        }
    }

    /**
     * 发起审批：状态列由框架在发起时写，终态由回调写
     *
     * @param order 单据头
     */
    private void startFlow(AssetPurchaseOrder order) {
        processOperation.createProcess(buildSubmitParam(order))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .addTrigger(PcsHiTriggerEnum.RETURN, this::refused)
                .setStateColumn(AssetPurchaseOrder::getFlowStatus)
                .start();
    }

    /**
     * 提交侧全量校验（按库里的行判，不看请求体）：头表单据日期/供应商/订单总额非空 →
     * 至少一行明细 → 逐行资产名称与资产信息非空、采购数量大于 0（列是 Integer，小数在反序列化阶段就进不来）→
     * 行指向的标准物必须存在且属该单据组织 → 全单分类并集必须在授权可见集内。
     * <p>
     * 金额不参与校验：单价与金额信任前端，后端不复算、不校「单价×数量=金额」的勾稽（TDD §6.1），
     * 只有订单总额本身缺值才拦（那是「没填」而不是「算错」）。
     * 缺项列名交给 {@link AssetSubmitValidator} 按当前语言解析，与入库单共用同一份文案。
     *
     * @param order 待校验的头行：列表提交直接复用闸门取到的行，详情页提交用落库后回查的那一行
     */
    private void validateSubmitReady(AssetPurchaseOrder order) {
        Long purchaseOrderId = order.getPurchaseOrderId();
        if (ObjectUtil.isNull(order.getBillDate())) {
            throw new ServiceException(AssetErrorCode.ASSET_PURCHASE_HEAD_REQUIRED,
                    assetSubmitValidator.columnName(Column.BILL_DATE));
        }
        if (ObjectUtil.isNull(order.getTotalAmount())) {
            throw new ServiceException(AssetErrorCode.ASSET_PURCHASE_HEAD_REQUIRED,
                    assetSubmitValidator.columnName(Column.TOTAL_AMOUNT));
        }
        List<AssetPurchaseDetail> rows = selectDetails(CollUtil.toList(purchaseOrderId));
        if (CollUtil.isEmpty(rows)) {
            throw new ServiceException(AssetErrorCode.ASSET_PURCHASE_DETAIL_EMPTY);
        }
        int rowNo = 0;
        for (AssetPurchaseDetail row : rows) {
            rowNo++;
            if (CharSequenceUtil.isBlank(row.getAssetName())) {
                throw new ServiceException(AssetErrorCode.ASSET_PURCHASE_ROW_REQUIRED, rowNo,
                        assetSubmitValidator.columnName(Column.ASSET_NAME));
            }
            if (ObjectUtil.isNull(row.getPurchaseNum()) || row.getPurchaseNum() <= NumberConstants.ZERO) {
                throw new ServiceException(AssetErrorCode.ASSET_PURCHASE_ROW_NUM_INVALID, rowNo);
            }
        }
        assetSubmitValidator.requireCategoriesAuthorized(
                rows.stream().map(AssetPurchaseDetail::getPurchaseDetailId).toList(), PURCHASE_HOST_TYPE);
    }

    /**
     * 取消提交：仅审批中可取消，flow_status 由业务写回未提交（框架只在发起时写状态列）
     *
     * @param purchaseOrderId 主键
     * @return 取消结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancel(Long purchaseOrderId) {
        AssetPurchaseOrder order = assetDataScopeService.requirePurchaseOrder(purchaseOrderId);
        if (ObjectUtil.notEqual(order.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())) {
            throw new ServiceException(AssetErrorCode.ASSET_PURCHASE_CANCEL_ONLY_APPROVING);
        }
        BaseResult<Object> result = processOperation.cancel(purchaseOrderId);
        if (!result.isSuccess()) {
            return result;
        }
        updateFlowStatus(purchaseOrderId, PcsFlowStateEnum.NONE_COMMIT.getCode());
        return result;
    }

    /**
     * 删除采购单：仅未提交、审核驳回可删，物理删头 + 明细 + 明细分类关联 + 采购附件关联行
     *
     * @param purchaseOrderIdList 主键集合
     * @return 删除条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteOrder(List<Long> purchaseOrderIdList) {
        List<Long> ids = requireDistinctIds(purchaseOrderIdList);
        List<AssetPurchaseOrder> orders = assetDataScopeService.requirePurchaseOrderAll(ids);
        requireDeletable(orders);
        List<AssetPurchaseDetail> details = selectDetails(ids);
        categoryRelService.removeByHost(details.stream().map(AssetPurchaseDetail::getPurchaseDetailId).toList(),
                PURCHASE_HOST_TYPE);
        assetPurchaseDetailMapper.delete(new LambdaQueryWrapper<AssetPurchaseDetail>()
                .in(AssetPurchaseDetail::getPurchaseOrderId, ids));
        sysFileRelatedService.deleteFileRelatedByObjIdsAndObjType(ids, PURCHASE_CONTRACT_OBJ_TYPE);
        return BaseResult.ofSuccess(baseMapper.physicalBatchDelete(ids));
    }

    /**
     * 撤回校验：审核通过的采购单，且下游入库单全部未提交、尚未生成资产档案才允许撤回
     *
     * @param sourceOrderId   采购单id
     * @param sourceOrderType 源单类型
     * @return 校验结果
     */
    @Override
    public BaseResult<Object> doCheckRevoke(Long sourceOrderId, Integer sourceOrderType) {
        return checkRevokeState(assetDataScopeService.requirePurchaseOrder(sourceOrderId));
    }

    /**
     * 采购单撤回：终止流程实例 -> 物理删下游未提交入库单 -> 采购单回到未提交且入库进度归零。
     * 撤回与入库单提交之间无共享锁，故这里复检一次校验条件；
     * 流程实例作废失败时不动任何业务数据（disable 只在审核通过/驳回/拒绝终态上生效）
     *
     * @param sourceOrderId   采购单id
     * @param sourceOrderType 源单类型
     * @return 撤回结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> doRevoke(Long sourceOrderId, Integer sourceOrderType) {
        AssetPurchaseOrder order = assetDataScopeService.requirePurchaseOrder(sourceOrderId);
        BaseResult<Object> checkResult = checkRevokeState(order);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }
        Long purchaseOrderId = order.getPurchaseOrderId();
        BaseResult<Object> disableResult = processOperation.disable(purchaseOrderId);
        if (!disableResult.isSuccess()) {
            return disableResult;
        }
        assetEntryOrderService.deleteByPurchaseOrder(purchaseOrderId, order.getOrgId());
        resetRevokedOrder(purchaseOrderId, order.getOrgId());
        return BaseResult.ofSuccess();
    }

    /**
     * 撤回前置校验：仅审核通过（flow_status=1）的采购单可撤回；下游入库单存在已提交（flow_status≠4）
     * 或已生成资产档案均判不可撤回。只返回结果不抛异常，由调用方（校验接口与撤回）各自决定中断方式
     *
     * @param order 采购单
     * @return 校验结果，依次对应 94062（非审核通过）、94058（下游已提交）、94059（已生成档案）
     */
    private BaseResult<Object> checkRevokeState(AssetPurchaseOrder order) {
        if (ObjectUtil.notEqual(order.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())) {
            return BaseResult.ofFail(AssetErrorCode.ASSET_PURCHASE_REVOKE_ONLY_APPROVED);
        }
        List<AssetEntryOrder> downstream = assetEntryOrderService.listByPurchaseOrder(order.getPurchaseOrderId(), order.getOrgId());
        boolean submitted = downstream.stream()
                .anyMatch(entry -> ObjectUtil.notEqual(entry.getFlowStatus(), PcsFlowStateEnum.NONE_COMMIT.getCode()));
        if (submitted) {
            return BaseResult.ofFail(AssetErrorCode.ASSET_PURCHASE_REVOKE_DOWNSTREAM_SUBMITTED);
        }
        if (existsEntryAsset(order.getPurchaseOrderId(), order.getOrgId())) {
            return BaseResult.ofFail(AssetErrorCode.ASSET_PURCHASE_REVOKE_ASSET_CREATED);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 采购单生成的资产档案必定带 purchase_order_id（见 AssetInfoService.entryAssetInfo），
     * 故建档与否按该列判定即可覆盖「入库单已删但档案残留」的场景
     */
    private boolean existsEntryAsset(Long purchaseOrderId, Long orgId) {
        Long count = assetInfoMapper.selectCount(new LambdaQueryWrapper<AssetInfo>()
                .eq(AssetInfo::getPurchaseOrderId, purchaseOrderId)
                .eq(AssetInfo::getOrgId, orgId));
        return ObjectUtil.isNotEmpty(count) && count > NumberConstants.ZERO;
    }

    /**
     * 撤回后的数据复位：头表回到未提交（flow_status=4）、入库进度归零并刷新更新人/更新时间，
     * 明细已入库数量清零；更新走 wrapper 手工 set，条件带 org 限定单据归属
     *
     * @param purchaseOrderId 采购单id
     * @param orgId           单据所属组织（取头表值，不用登录人）
     */
    private void resetRevokedOrder(Long purchaseOrderId, Long orgId) {
        update(new LambdaUpdateWrapper<AssetPurchaseOrder>()
                .set(AssetPurchaseOrder::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(AssetPurchaseOrder::getEntryStatus, AssetEntryProgressEnum.NONE.getValue())
                .set(AssetPurchaseOrder::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(AssetPurchaseOrder::getUpdateTime, new Date())
                .eq(AssetPurchaseOrder::getPurchaseOrderId, purchaseOrderId)
                .eq(AssetPurchaseOrder::getOrgId, orgId));
        assetPurchaseDetailMapper.update(null, new LambdaUpdateWrapper<AssetPurchaseDetail>()
                .set(AssetPurchaseDetail::getEnteredNum, NumberConstants.ZERO)
                .eq(AssetPurchaseDetail::getPurchaseOrderId, purchaseOrderId)
                .eq(AssetPurchaseDetail::getOrgId, orgId));
    }

    /**
     * 审核通过回调：置为审核通过并生成未提交的资产入库单（同步反射跑在流程引擎事务里，
     * 生成前由入库单服务锁采购单头行，与并发的入库单提交/拆单串行）
     *
     * @param purchaseOrderId 采购单id
     * @return 事件结果
     */
    public PcsBizEventResult approved(Long purchaseOrderId) {
        AssetPurchaseOrder order = baseMapper.selectById(purchaseOrderId);
        if (ObjectUtil.isNull(order)) {
            return PcsBizEventResult.fail(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        updateFlowStatus(purchaseOrderId, PcsFlowStateEnum.AGREED.getCode());
        order.setFlowStatus(PcsFlowStateEnum.AGREED.getCode());
        assetEntryOrderService.createFromPurchaseOrder(order);
        return PcsBizEventResult.success();
    }

    /**
     * 审核驳回回调：框架只在发起时回写状态列，终态由业务回调落
     *
     * @param purchaseOrderId 采购单id
     * @return 事件结果
     */
    public PcsBizEventResult rejected(Long purchaseOrderId) {
        return updateFlowState(purchaseOrderId, PcsFlowStateEnum.REJECTED);
    }

    /**
     * 审核拒绝回调
     *
     * @param purchaseOrderId 采购单id
     * @return 事件结果
     */
    public PcsBizEventResult refused(Long purchaseOrderId) {
        return updateFlowState(purchaseOrderId, PcsFlowStateEnum.RETURNED);
    }

    /**
     * 驳回/拒绝回调的公共段：单据已不存在（如已被删除）直接返回失败，存在则把流程状态写为目标终态
     *
     * @param purchaseOrderId 采购单id
     * @param state           目标流程状态
     * @return 事件结果，单据不存在时为 94001
     */
    private PcsBizEventResult updateFlowState(Long purchaseOrderId, PcsFlowStateEnum state) {
        if (ObjectUtil.isEmpty(baseMapper.selectById(purchaseOrderId))) {
            return PcsBizEventResult.fail(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        updateFlowStatus(purchaseOrderId, state.getCode());
        return PcsBizEventResult.success();
    }

    /**
     * 文件中心按业务主键反查采购单编号（objId + billCode），只取登录人组织下的单据
     *
     * @param ids 采购单id集合，空入参返回空集合
     * @return 附件框架用的编码信息集合
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        if (CollUtil.isEmpty(ids)) {
            return codes;
        }
        List<AssetPurchaseOrder> orders = list(new LambdaQueryWrapper<AssetPurchaseOrder>()
                .select(AssetPurchaseOrder::getPurchaseOrderId, AssetPurchaseOrder::getBillCode)
                .in(AssetPurchaseOrder::getPurchaseOrderId, ids)
                .eq(AssetPurchaseOrder::getOrgId, SecurityUtil.getUser().getOrgId()));
        for (AssetPurchaseOrder order : orders) {
            FileTypeModel model = new FileTypeModel();
            model.setObjId(order.getPurchaseOrderId());
            model.setCode(order.getBillCode());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 列表/漏斗的统一前置：org 锚定登录人、日期补齐、供应商空值文案归一、关键字去空格
     * （角色数据范围由 Mapper 方法上的 @AccessControl 注入，排序由 XML 的 purchaseOrderBy 片段决定，均不在此处）
     *
     * @param pageVo 入参
     */
    private void prepareQuery(AssetPurchaseOrderPageVo pageVo) {
        pageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (Objects.nonNull(pageVo.getEndDate())) {
            pageVo.setEndDate(DateUtil.endOfDay(pageVo.getEndDate()));
        }
        pageVo.setSupplierNameList(funnelNullTextService.selectedToSqlValues(pageVo.getSupplierNameList()));
        pageVo.setKeyword(CharSequenceUtil.trim(pageVo.getKeyword()));
    }

    /**
     * 人员漏斗的「未填写」项翻译：SQL 用哨兵 id=0 表示未填写，这里按当前登录人语言改写 realName
     *
     * @param users 候选人员，可为空
     * @return 入参集合本身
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
     * 部门漏斗的「未填写」项翻译：deptId 为哨兵 0 时按当前语言改写 deptName
     *
     * @param depts 候选部门，可为空
     * @return 入参集合本身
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
     * 列表补显：明细资产名称（保留重名逗号拼接）与制单人姓名，整页只查两次，空记录直接返回
     *
     * @param records 分页记录
     */
    private void fillListRecords(List<AssetPurchaseOrderListResp> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> orderIds = records.stream().map(AssetPurchaseOrderListResp::getPurchaseOrderId).toList();
        Map<Long, List<String>> nameMap = mapDetailAssetNames(orderIds);
        Map<Long, String> userNameMap = mapUserNames(records.stream()
                .map(AssetPurchaseOrderListResp::getCreateBy).collect(Collectors.toSet()));
        for (AssetPurchaseOrderListResp record : records) {
            record.setAssetNames(String.join(NAMES_SEPARATOR,
                    nameMap.getOrDefault(record.getPurchaseOrderId(), new ArrayList<>())));
            record.setCreateName(userNameMap.get(record.getCreateBy()));
        }
    }

    /**
     * 整页明细一次取回，按采购单分组资产名称，保留查询结果顺序及重名，空入参返回空 map
     *
     * @param orderIds 本页采购单id
     * @return 采购单id -> 资产名称集合
     */
    private Map<Long, List<String>> mapDetailAssetNames(List<Long> orderIds) {
        if (CollUtil.isEmpty(orderIds)) {
            return MapUtil.newHashMap();
        }
        List<AssetPurchaseDetail> details = assetPurchaseDetailMapper.selectList(new LambdaQueryWrapper<AssetPurchaseDetail>()
                .select(AssetPurchaseDetail::getPurchaseOrderId, AssetPurchaseDetail::getAssetName)
                .in(AssetPurchaseDetail::getPurchaseOrderId, orderIds)
                .eq(AssetPurchaseDetail::getOrgId, SecurityUtil.getUser().getOrgId()));
        return details.stream().collect(Collectors.groupingBy(AssetPurchaseDetail::getPurchaseOrderId,
                Collectors.mapping(detail -> CharSequenceUtil.emptyIfNull(detail.getAssetName()),
                        Collectors.toList())));
    }

    /**
     * 明细实体转响应，并批量补分类id与分类末级名（父子同挂只显示子分类，与资产档案列表同口径），
     * 逗号拼接，空入参返回空列表
     *
     * @param details 明细实体
     * @return 明细响应列表
     */
    private List<AssetPurchaseDetailResp> toDetailResp(List<AssetPurchaseDetail> details) {
        if (CollUtil.isEmpty(details)) {
            return new ArrayList<>();
        }
        List<AssetPurchaseDetailResp> records = details.stream().map(detail -> {
            AssetPurchaseDetailResp resp = new AssetPurchaseDetailResp();
            BeanUtil.copyProperties(detail, resp);
            return resp;
        }).collect(Collectors.toList());
        List<Long> detailIds = records.stream().map(AssetPurchaseDetailResp::getPurchaseDetailId).toList();
        Map<Long, List<Long>> hostCategoryMap = categoryRelService.mapCategoryIdsByHost(detailIds, PURCHASE_HOST_TYPE);
        Map<Long, List<String>> leafNameMap = assetCategoryService.mapLeafNamesByHost(hostCategoryMap);
        for (AssetPurchaseDetailResp record : records) {
            record.setCategoryIds(hostCategoryMap.getOrDefault(record.getPurchaseDetailId(), new ArrayList<>()));
            record.setCategoryNames(String.join(NAMES_SEPARATOR,
                    CollUtil.emptyIfNull(leafNameMap.get(record.getPurchaseDetailId()))));
        }
        return records;
    }

    /**
     * 取可编辑单据并校验：主键为空抛 94050，取数走权限查询服务（无权或单据不存在抛 94003），
     * 流程状态不在可重新提交集合（4 未提交、2 审批驳回、7 审批拒绝）抛 94051
     *
     * @param purchaseOrderId 采购单id
     * @param user            登录人
     * @return 可编辑的单据
     */
    private AssetPurchaseOrder requireEditableOrder(Long purchaseOrderId, SecurityUserInfo user) {
        if (ObjectUtil.isEmpty(purchaseOrderId)) {
            throw new ServiceException(AssetErrorCode.ASSET_PURCHASE_ID_NOT_NULL);
        }
        AssetPurchaseOrder order = assetDataScopeService.requirePurchaseOrder(purchaseOrderId);
        if (!Boolean.TRUE.equals(PcsFlowStateEnum.canResubmit(order.getFlowStatus()))) {
            throw new ServiceException(AssetErrorCode.ASSET_PURCHASE_STATUS_CANNOT_EDIT);
        }
        return order;
    }

    /**
     * 提交的新增分支：明细校验落库先于插头，取号后按未提交 + 未入库落库，流程状态交给审批回调写
     *
     * @param reqVo 入参
     * @param user  登录人
     * @return 落库后的头实体（含单号，供组装审批参数）
     */
    private AssetPurchaseOrder saveForSubmit(AssetPurchaseOrderReqVo reqVo, SecurityUserInfo user) {
        AssetPurchaseOrderBaseVo base = reqVo.getBase();
        Long purchaseOrderId = IdWorker.getId();
        AssetPurchaseOrder order = buildOrder(base, user);
        order.setPurchaseOrderId(purchaseOrderId);
        order.setBillCode(resolveBillCode(base.getBillCode(), purchaseOrderId, user, null));
        order.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        order.setEntryStatus(ENTRY_STATUS_NONE);
        validateAndSaveDetails(purchaseOrderId, reqVo.getDetails(), user);
        baseMapper.insert(order);
        savePurchaseFiles(reqVo.getFileReq(), purchaseOrderId);
        return order;
    }

    /**
     * 提交的修改分支：复用可编辑校验与明细校验，头表按可清空列更新（不重置流程状态），
     * 返回本次组装的头实体供审批取单号
     *
     * @param reqVo 入参
     * @param user  登录人
     * @return 头实体
     */
    private AssetPurchaseOrder updateForSubmit(AssetPurchaseOrderReqVo reqVo, SecurityUserInfo user) {
        AssetPurchaseOrderBaseVo base = reqVo.getBase();
        AssetPurchaseOrder order = requireEditableOrder(base.getPurchaseOrderId(), user);
        AssetPurchaseOrder head = buildHead(base, user, order);
        validateAndSaveDetails(order.getPurchaseOrderId(), reqVo.getDetails(), user);
        baseMapper.update(head, clearableWrapper(base, order.getPurchaseOrderId()));
        savePurchaseFiles(reqVo.getFileReq(), order.getPurchaseOrderId());
        return head;
    }

    /**
     * 采购附件与单据同事务落库：新增时还没有 purchaseOrderId，只能随请求体一起提交。
     * 采购单只有「采购合同」一类附件，objType 由后端定死成 205，前端传什么都不进关联表；
     * 单个附件位一次只收一条新增文件，多传整单拒绝（不静默丢文件）；
     * 单附件口径没有「按行改附件」这条路，updateFileList 非空同样整单拒绝——通用实现是按 relatedId
     * 直接 updateBatchById，放过来就能改到别人的关联行上。
     * 不传 fileReq 即不动既有附件，清空由前端提交 deleteIdList 完成
     *
     * @param fileReq         单个附件入参
     * @param purchaseOrderId 采购单id
     */
    private void savePurchaseFiles(BizFileReq fileReq, Long purchaseOrderId) {
        if (Objects.isNull(fileReq)) {
            return;
        }
        if (CollUtil.isNotEmpty(fileReq.getUpdateFileList())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        fileReq.setObjType(PURCHASE_CONTRACT_OBJ_TYPE);
        if (CollUtil.size(fileReq.getAddFileList()) > 1) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        fileReq.setDeleteIdList(ownContractRelatedIds(purchaseOrderId, fileReq.getDeleteIdList()));
        sysFileService.updateFileRelated(List.of(fileReq), purchaseOrderId);
    }

    /**
     * 通用附件的删除只按 relatedId 删、不带 objId/objType 条件，把别人单据的 relatedId 塞进来就会删掉那行，
     * 所以先按「本单 + 205」查一遍，只留这次确实属于本单的 id（越界的静默丢弃，不额外报错）
     *
     * @param purchaseOrderId 采购单id
     * @param requested       前端提交的 relatedId 集合
     * @return 本次可删的 relatedId
     */
    private List<Long> ownContractRelatedIds(Long purchaseOrderId, List<Long> requested) {
        if (CollUtil.isEmpty(requested)) {
            return requested;
        }
        return sysFileRelatedService.list(new LambdaQueryWrapper<SysFileRelated>()
                        .select(SysFileRelated::getRelatedId)
                        .eq(SysFileRelated::getObjId, purchaseOrderId)
                        .eq(SysFileRelated::getObjType, PURCHASE_CONTRACT_OBJ_TYPE)
                        .in(SysFileRelated::getRelatedId, requested))
                .stream().map(SysFileRelated::getRelatedId).toList();
    }

    /**
     * 详情附件回显：库里若有多行（改单附件口径之前由通用附件接口上传的历史数据）只回第一条
     *
     * @param resp            详情响应
     * @param purchaseOrderId 采购单id
     */
    private void fillContractFile(AssetPurchaseOrderDetailResp resp, Long purchaseOrderId) {
        List<BizFileResp> files = fileRelatedSearchService.queryFileRespByObj(CollUtil.toList(purchaseOrderId),
                PURCHASE_CONTRACT_OBJ_TYPE);
        resp.setContractFileResp(CollUtil.isEmpty(files) ? null : files.get(0));
    }

    /**
     * 提交时的明细校验加落库：无行抛 94053，逐行校验采购数量必须大于 0（94055 带行号，行号按入参顺序从 1 起），
     * 分类取所有行的并集做一次授权校验后覆盖式重建明细
     *
     * @param purchaseOrderId 采购单id
     * @param rows            明细入参
     * @param user            登录人
     */
    private void validateAndSaveDetails(Long purchaseOrderId, List<AssetPurchaseDetailReqVo> rows, SecurityUserInfo user) {
        if (CollUtil.isEmpty(rows)) {
            throw new ServiceException(AssetErrorCode.ASSET_PURCHASE_DETAIL_EMPTY);
        }
        int rowNo = 0;
        Set<Long> categoryIds = new HashSet<>();
        for (AssetPurchaseDetailReqVo row : rows) {
            rowNo++;
            if (ObjectUtil.isNull(row.getPurchaseNum()) || row.getPurchaseNum() <= NumberConstants.ZERO) {
                throw new ServiceException(AssetErrorCode.ASSET_PURCHASE_ROW_NUM_INVALID, rowNo);
            }
            categoryIds.addAll(cleanIds(row.getCategoryIds()));
        }
        // 分类授权按全部行的并集一次校验：逐行查会把权限取数打到明细行数
        assetCategoryService.checkCategoryAuthorized(categoryIds);
        rebuildDetails(purchaseOrderId, rows, user);
    }

    /**
     * 明细覆盖式重建：编辑资格已限定在可重新提交的状态（未提交/驳回/退回，审核通过不在内），
     * 故行主键每次换新号也不会有下游断链风险；
     * enteredNum 按原行带过来，避免重存把已入库数量清零
     *
     * @param purchaseOrderId 采购单id
     * @param rows            明细入参
     * @param user            登录人
     */
    private void rebuildDetails(Long purchaseOrderId, List<AssetPurchaseDetailReqVo> rows, SecurityUserInfo user) {
        List<AssetPurchaseDetail> oldRows = selectDetails(CollUtil.toList(purchaseOrderId));
        if (CollUtil.isNotEmpty(oldRows)) {
            categoryRelService.removeByHost(oldRows.stream().map(AssetPurchaseDetail::getPurchaseDetailId).toList(),
                    PURCHASE_HOST_TYPE);
            assetPurchaseDetailMapper.delete(new LambdaQueryWrapper<AssetPurchaseDetail>()
                    .eq(AssetPurchaseDetail::getPurchaseOrderId, purchaseOrderId));
        }
        if (CollUtil.isEmpty(rows)) {
            return;
        }
        Map<Long, Integer> enteredMap = oldRows.stream().filter(row -> ObjectUtil.isNotEmpty(row.getEnteredNum()))
                .collect(Collectors.toMap(AssetPurchaseDetail::getPurchaseDetailId, AssetPurchaseDetail::getEnteredNum,
                        (first, second) -> first));
        Map<Long, AssetStandardItem> itemMap = mapStandardItems(rows, user.getOrgId());
        List<AssetPurchaseDetail> details = new ArrayList<>(rows.size());
        Map<Long, List<Long>> categoryByDetail = new HashMap<>(rows.size());
        for (AssetPurchaseDetailReqVo row : rows) {
            AssetPurchaseDetail detail = buildDetail(purchaseOrderId, row, itemMap.get(row.getStandardItemId()), user);
            detail.setEnteredNum(enteredMap.getOrDefault(row.getPurchaseDetailId(), NumberConstants.ZERO));
            details.add(detail);
            List<Long> rowCategoryIds = cleanIds(row.getCategoryIds());
            if (CollUtil.isNotEmpty(rowCategoryIds)) {
                categoryByDetail.put(detail.getPurchaseDetailId(), rowCategoryIds);
            }
        }
        assetPurchaseDetailMapper.insertBatchSomeColumn(details);
        categoryRelService.saveRelBatch(categoryByDetail, PURCHASE_HOST_TYPE, user.getOrgId(), user.getTenantId());
    }

    /**
     * 标准物一次取完并校验存在性：逐行 selectOne 会把明细的取数量放大到行数
     *
     * @param rows  明细入参
     * @param orgId 组织id
     * @return 标准物id -> 标准物
     */
    private Map<Long, AssetStandardItem> mapStandardItems(List<AssetPurchaseDetailReqVo> rows, Long orgId) {
        Set<Long> itemIds = rows.stream().map(AssetPurchaseDetailReqVo::getStandardItemId)
                .filter(ObjectUtil::isNotEmpty).collect(Collectors.toSet());
        if (CollUtil.isEmpty(itemIds)) {
            return MapUtil.newHashMap();
        }
        Map<Long, AssetStandardItem> itemMap = assetStandardItemMapper.selectList(new LambdaQueryWrapper<AssetStandardItem>()
                        .in(AssetStandardItem::getStandardItemId, itemIds)
                        .eq(AssetStandardItem::getOrgId, orgId))
                .stream().collect(Collectors.toMap(AssetStandardItem::getStandardItemId, item -> item, (first, second) -> first));
        if (!itemMap.keySet().containsAll(itemIds)) {
            throw new ServiceException(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        return itemMap;
    }

    /**
     * 单行明细装配：标准物id 取命中项（未选标准物留空），标准品名入参优先、留空取标准物快照，
     * 名称/规格/单位 trim 后空白转 null，备注转空串，org 与租户取登录人；已入库数量由调用方 rebuildDetails 回填。
     * 主键在此赋雪花id，不能等 MP 插入时回填——调用方在 insertBatchSomeColumn 之前就要拿它建分类关联映射；
     * 入参携带的 purchaseDetailId 不作为主键，只用于回填已入库数量
     *
     * @param purchaseOrderId 采购单id
     * @param row             明细入参
     * @param standardItem    命中的标准物，可为空
     * @param user            登录人
     * @return 待落库明细（已赋雪花id）
     */
    private AssetPurchaseDetail buildDetail(Long purchaseOrderId, AssetPurchaseDetailReqVo row,
                                            AssetStandardItem standardItem, SecurityUserInfo user) {
        AssetPurchaseDetail detail = new AssetPurchaseDetail();
        detail.setPurchaseDetailId(IdWorker.getId());
        detail.setPurchaseOrderId(purchaseOrderId);
        detail.setStandardItemId(Objects.isNull(standardItem) ? null : standardItem.getStandardItemId());
        detail.setAssetName(trimToNull(row.getAssetName()));
        detail.setSpecName(defaultText(row.getSpecName(), Objects.isNull(standardItem) ? null : standardItem.getSpecName()));
        detail.setSpecModel(trimToNull(row.getSpecModel()));
        detail.setPurchaseNum(row.getPurchaseNum());
        detail.setMeterUnitName(trimToNull(row.getMeterUnitName()));
        detail.setPurchasePrice(row.getPurchasePrice());
        detail.setPurchaseAmount(row.getPurchaseAmount());
        detail.setRemark(blankToEmpty(row.getRemark()));
        detail.setOrgId(user.getOrgId());
        detail.setTenantId(user.getTenantId());
        return detail;
    }

    /**
     * 头表赋值：文本按空串落库（MP 默认更新策略跳过 null，置 null 会让前端清空无效），
     * 制单人缺省取当前登录人，制单部门/需求人由前端传入（不猜登录人部门，一人多部门时无法定值）
     *
     * @param base 头表入参
     * @param user 登录人
     * @return 仅含入参字段的头实体
     */
    private AssetPurchaseOrder buildOrder(AssetPurchaseOrderBaseVo base, SecurityUserInfo user) {
        AssetPurchaseOrder order = new AssetPurchaseOrder();
        // 单据日期只在新增落库时兜当天：asset_purchase_order.bill_date 是 NOT NULL，
        // 暂存不校必填，留空会直接撞非空约束；编辑走 buildHead，会把库里的原值摆回来
        order.setBillDate(ObjectUtil.defaultIfNull(base.getBillDate(), DateUtil.date()));
        order.setPreparedBy(ObjectUtil.defaultIfNull(base.getPreparedBy(), user.getUserId()));
        order.setPreparedName(blankToEmpty(defaultText(base.getPreparedName(), user.getRealName())));
        order.setPreparedDeptId(base.getPreparedDeptId());
        order.setPreparedDeptName(blankToEmpty(base.getPreparedDeptName()));
        order.setRequireUserId(base.getRequireUserId());
        order.setRequireUserName(blankToEmpty(base.getRequireUserName()));
        order.setRequireDeptId(base.getRequireDeptId());
        order.setRequireDeptName(blankToEmpty(base.getRequireDeptName()));
        order.setExpectArrivalDate(base.getExpectArrivalDate());
        order.setTotalAmount(base.getTotalAmount());
        order.setSupplierId(base.getSupplierId());
        order.setSupplierName(blankToEmpty(base.getSupplierName()));
        order.setContactName(blankToEmpty(base.getContactName()));
        order.setContactPhone(blankToEmpty(base.getContactPhone()));
        order.setPurchaseChannel(base.getPurchaseChannel());
        order.setPurchaseMethod(base.getPurchaseMethod());
        order.setUrgency(base.getUrgency());
        order.setRemark(blankToEmpty(base.getRemark()));
        order.setInstanceId(base.getInstanceId());
        order.setOrgId(user.getOrgId());
        return order;
    }

    /**
     * 修改/提交用的头实体：入参字段 + 主键 + 单号（未改单号时原值回写，保证审批参数里 formCode 不为空）。
     * <b>单据日期不参与编辑</b>：库里已有值就原样保留，入参传了也忽略——日期是单据成立那天的事实，
     * 后续每次改单都把日期挪到今天的话，按日期筛选与排序的历史单据会整体错位；
     * 库里为空（本列可空的历史单据）才补当天，否则这种单永远提交不出去
     *
     * @param base     头表入参
     * @param user     登录人
     * @param existing 库中现有单据
     * @return 头实体
     */
    private AssetPurchaseOrder buildHead(AssetPurchaseOrderBaseVo base, SecurityUserInfo user, AssetPurchaseOrder existing) {
        AssetPurchaseOrder head = buildOrder(base, user);
        head.setPurchaseOrderId(existing.getPurchaseOrderId());
        head.setBillDate(ObjectUtil.defaultIfNull(existing.getBillDate(), DateUtil.date()));
        String custom = CharSequenceUtil.trim(base.getBillCode());
        head.setBillCode(CharSequenceUtil.isEmpty(custom)
                ? existing.getBillCode()
                : resolveBillCode(custom, existing.getPurchaseOrderId(), user, existing.getBillCode()));
        return head;
    }

    /**
     * 更新条件：MP 默认更新策略会跳过 null 字段，可清空的单选/日期列必须显式置 NULL，
     * 否则「先填后清」在前端表现为清空无效。单据日期不参与（见 {@link #buildHead}），
     * 且本列 NOT NULL，显式置 NULL 会让编辑直接报列非空
     *
     * @param base            头表入参
     * @param purchaseOrderId 主键
     * @return 更新包装器
     */
    private LambdaUpdateWrapper<AssetPurchaseOrder> clearableWrapper(AssetPurchaseOrderBaseVo base, Long purchaseOrderId) {
        return new LambdaUpdateWrapper<AssetPurchaseOrder>()
                .eq(AssetPurchaseOrder::getPurchaseOrderId, purchaseOrderId)
                .set(Objects.isNull(base.getExpectArrivalDate()), AssetPurchaseOrder::getExpectArrivalDate, null)
                .set(Objects.isNull(base.getRequireUserId()), AssetPurchaseOrder::getRequireUserId, null)
                .set(Objects.isNull(base.getRequireDeptId()), AssetPurchaseOrder::getRequireDeptId, null)
                .set(Objects.isNull(base.getSupplierId()), AssetPurchaseOrder::getSupplierId, null)
                .set(Objects.isNull(base.getPurchaseChannel()), AssetPurchaseOrder::getPurchaseChannel, null)
                .set(Objects.isNull(base.getPurchaseMethod()), AssetPurchaseOrder::getPurchaseMethod, null)
                .set(Objects.isNull(base.getUrgency()), AssetPurchaseOrder::getUrgency, null);
    }

    /**
     * 按主键回写流程状态，同时手工刷新更新人/更新时间（wrapper 的 set 不走字段自动填充）
     *
     * @param purchaseOrderId 采购单id
     * @param flowStatus      目标流程状态
     */
    private void updateFlowStatus(Long purchaseOrderId, Integer flowStatus) {
        update(new LambdaUpdateWrapper<AssetPurchaseOrder>()
                .set(AssetPurchaseOrder::getFlowStatus, flowStatus)
                .set(AssetPurchaseOrder::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(AssetPurchaseOrder::getUpdateTime, new Date())
                .eq(AssetPurchaseOrder::getPurchaseOrderId, purchaseOrderId));
    }

    /**
     * 组装发起审批的入参：流程模型id、单据主键与单号、制单人/制单部门、制单日期、单据类型，整单实体作为业务表单数据
     *
     * @param order 采购单（提交分支返回的头实体）
     * @return 流程提交参数
     */
    private PcsSubmitParam buildSubmitParam(AssetPurchaseOrder order) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(order.getInstanceId());
        param.setFormId(order.getPurchaseOrderId());
        param.setFormCode(order.getBillCode());
        param.setPreparedBy(order.getPreparedBy());
        param.setPreparedName(order.getPreparedName());
        param.setDeptId(order.getPreparedDeptId());
        param.setDeptName(order.getPreparedDeptName());
        param.setBillDate(order.getBillDate());
        param.setBillType(BizSourceBillTypeEnum.ASSET_PURCHASE_ORDER.getValue());
        param.setBizFormData(order);
        return param;
    }

    /**
     * 删除资格校验：任一单据的流程状态不在可删集合（4 未提交、2 审批驳回）内即抛 94052，整批拒绝
     *
     * @param orders 已通过权限校验的待删单据
     */
    private void requireDeletable(List<AssetPurchaseOrder> orders) {
        boolean blocked = orders.stream().anyMatch(order -> !DELETABLE_FLOW_STATES.contains(order.getFlowStatus()));
        if (blocked) {
            throw new ServiceException(AssetErrorCode.ASSET_PURCHASE_STATUS_CANNOT_DELETE);
        }
    }

    /**
     * 按采购单id集合取明细，org 锚定登录人
     *
     * @param purchaseOrderIds 采购单id集合，空入参返回空列表
     * @return 明细列表
     */
    private List<AssetPurchaseDetail> selectDetails(Collection<Long> purchaseOrderIds) {
        if (CollUtil.isEmpty(purchaseOrderIds)) {
            return new ArrayList<>();
        }
        return assetPurchaseDetailMapper.selectList(new LambdaQueryWrapper<AssetPurchaseDetail>()
                .in(AssetPurchaseDetail::getPurchaseOrderId, purchaseOrderIds)
                .eq(AssetPurchaseDetail::getOrgId, SecurityUtil.getUser().getOrgId()));
    }

    /**
     * 单号：传值即自定义（连同空值一起交给编码规则框架，空=按规则取号），自定义号的重复由框架校验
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
     * 交给编码规则框架取号并查重：billCode 转 null 后即按规则生成，有值即校验自定义号是否重复
     *
     * @param billCode 期望单号，空白按 null 传入表示走取号
     * @param billId   单据id（取号用）
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return 落库单号
     */
    private String generateBillCode(String billCode, Long billId, Long orgId, Long tenantId) {
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(
                SysRuleBillCodeEnum.ASSET_PURCHASE_ORDER,
                BizSourceBillTypeEnum.ASSET_PURCHASE_ORDER,
                billId,
                CharSequenceUtil.emptyToNull(billCode),
                orgId,
                tenantId);
        return codeRuleBillService.getCodeAndValidRepeat(paramVo);
    }

    /**
     * 批量入参清洗：集合为空、或去掉 null 后为空，都抛 94000
     *
     * @param idList 入参id集合
     * @return 去 null、去重后的id列表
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
     * 分类id清洗：去 null、去重，入参为空返回空列表而不是 null；本方法不做授权校验
     *
     * @param idList 入参id集合
     * @return 清洗后的id列表
     */
    private List<Long> cleanIds(List<Long> idList) {
        return CollUtil.emptyIfNull(idList).stream().filter(Objects::nonNull).distinct().toList();
    }

    /**
     * 用户id -> 姓名映射：先剔除 null，无有效id 直接返回空 map 不查库
     *
     * @param userIds 用户id集合
     * @return 映射表，取不到的id 不在 map 内
     */
    private Map<Long, String> mapUserNames(Collection<Long> userIds) {
        Set<Long> notNullIds = userIds.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        return CollUtil.isEmpty(notNullIds) ? MapUtil.newHashMap() : sysUserQueryService.getUserIdNameMapByUserIds(notNullIds);
    }

    /**
     * 文本空白时取兜底值（制单人姓名未填则取登录人姓名）
     *
     * @param value    入参文本
     * @param fallback 兜底文本
     * @return 非空白返回原值，否则返回兜底值
     */
    private String defaultText(String value, String fallback) {
        return CharSequenceUtil.isBlank(value) ? fallback : value;
    }

    /**
     * 可空文本落库统一成空串：MP 默认更新策略跳过 null，直接置 null 会让前端清空无效
     *
     * @param value 原值
     * @return 去空格后的非 null 值
     */
    private String blankToEmpty(String value) {
        return CharSequenceUtil.emptyIfNull(CharSequenceUtil.trim(value));
    }

    /**
     * 明细文本列的清洗口径：trim 后空白返回 null，与头表备注的空串口径不同
     *
     * @param value 原值
     * @return 去空格后的值，空白返回 null
     */
    private String trimToNull(String value) {
        return CharSequenceUtil.trimToNull(value);
    }
}
