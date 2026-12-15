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
import com.huake.erp.asset.dao.AssetInfoMgrMapper;
import com.huake.erp.asset.dao.AssetReceiveDetailMapper;
import com.huake.erp.asset.dao.AssetReceiveOrderMapper;
import com.huake.erp.asset.entity.AssetInfo;
import com.huake.erp.asset.entity.AssetInfoMgr;
import com.huake.erp.asset.entity.AssetReceiveDetail;
import com.huake.erp.asset.entity.AssetReceiveOrder;
import com.huake.erp.asset.enums.AssetCategoryHostTypeEnum;
import com.huake.erp.asset.enums.AssetReturnStatusEnum;
import com.huake.erp.asset.enums.AssetStatusEnum;
import com.huake.erp.asset.service.AssetSubmitValidator.Column;
import com.huake.erp.asset.vo.req.AssetInfoPageVo;
import com.huake.erp.asset.vo.req.AssetReceiveDetailReqVo;
import com.huake.erp.asset.vo.req.AssetReceiveListSubmitVo;
import com.huake.erp.asset.vo.req.AssetReceiveOrderBaseVo;
import com.huake.erp.asset.vo.req.AssetReceiveOrderPageVo;
import com.huake.erp.asset.vo.req.AssetReceiveOrderReqVo;
import com.huake.erp.asset.vo.req.AssetReturnOrderPageVo;
import com.huake.erp.asset.vo.resp.AssetInfoListResp;
import com.huake.erp.asset.vo.resp.AssetReceiveDetailResp;
import com.huake.erp.asset.vo.resp.AssetReceiveOrderDetailResp;
import com.huake.erp.asset.vo.resp.AssetReceiveOrderListResp;
import com.huake.erp.asset.vo.resp.AssetReceiveSelectResp;
import com.huake.erp.asset.vo.resp.AssetReturnableDetailResp;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.AssetErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.DownListVo;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 资产领用单 服务实现类
 * <p>
 * 一物一卡：一行明细恒为 1 件，明细的编码/名称/规格/库存数量一律取档案快照，前端传什么都不入库，
 * 否则列表与档案记录页签会显示一张不存在的资产。
 * <p>
 * 校验分两级：暂存只校「带了资产就得是真的」（脏 assetId 落库后，审批通过会改写错档案），
 * 头表必填、数量、重复、状态与分类授权全在提交时按库里的行判——与归还单同一口径，
 * 避免列表提交（只传主键）与详情页提交走出两套结果。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Slf4j
@Service
public class AssetReceiveOrderService extends ServiceImpl<AssetReceiveOrderMapper, AssetReceiveOrder>
        implements IService<AssetReceiveOrder> {

    private static final String NAMES_SEPARATOR = ",";
    private static final Long NULL_SENTINEL_ID = 0L;
    private static final Integer RECEIVE_HOST_TYPE = AssetCategoryHostTypeEnum.RECEIVE_DETAIL.getValue();
    private static final Integer ASSET_HOST_TYPE = AssetCategoryHostTypeEnum.ASSET_INFO.getValue();
    private static final Integer RECEIVE_NUM_ONE = 1;
    private static final List<Integer> DELETABLE_FLOW_STATES =
            Arrays.asList(PcsFlowStateEnum.NONE_COMMIT.getCode(), PcsFlowStateEnum.REJECTED.getCode());

    @Resource
    private AssetSubmitValidator assetSubmitValidator;
    @Resource
    private AssetReceiveDetailMapper assetReceiveDetailMapper;
    @Resource
    private AssetInfoMapper assetInfoMapper;
    @Resource
    private AssetInfoMgrMapper assetInfoMgrMapper;
    @Resource
    private AssetCategoryRelService categoryRelService;
    @Resource
    private AssetCategoryService assetCategoryService;
    @Resource
    private AssetDataScopeService assetDataScopeService;
    @Resource
    private AssetArchiveWriteBackService assetArchiveWriteBackService;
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
     * 领用单分页
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    public BaseResult<Page<AssetReceiveOrderListResp>> getOrderPage(AssetReceiveOrderPageVo pageVo) {
        Page<AssetReceiveOrderListResp> result = new Page<>(pageNum(pageVo), pageSize(pageVo));
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(result);
        }
        Page<AssetReceiveOrderListResp> data = baseMapper.findOrderPage(result, pageVo);
        fillListRecords(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 制单人漏斗
     *
     * @param pageVo 入参
     * @return 候选制单人
     */
    public BaseResult<Page<SysUser>> funnelPrepared(AssetReceiveOrderPageVo pageVo) {
        pageVo.setPreparedByList(null);
        Page<SysUser> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        Page<SysUser> data = baseMapper.funnelPrepared(page, pageVo);
        nullNameToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 制单部门漏斗
     *
     * @param pageVo 入参
     * @return 候选制单部门
     */
    public BaseResult<Page<SysDept>> funnelPreparedDept(AssetReceiveOrderPageVo pageVo) {
        pageVo.setPreparedDeptList(null);
        Page<SysDept> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        Page<SysDept> data = baseMapper.funnelPreparedDept(page, pageVo);
        nullDeptNameToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 领用人漏斗
     *
     * @param pageVo 入参
     * @return 候选领用人
     */
    public BaseResult<Page<SysUser>> funnelReceiveUser(AssetReceiveOrderPageVo pageVo) {
        pageVo.setReceiveUserList(null);
        Page<SysUser> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        Page<SysUser> data = baseMapper.funnelReceiveUser(page, pageVo);
        nullNameToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 领用部门漏斗
     *
     * @param pageVo 入参
     * @return 候选领用部门
     */
    public BaseResult<Page<SysDept>> funnelReceiveDept(AssetReceiveOrderPageVo pageVo) {
        pageVo.setReceiveDeptList(null);
        Page<SysDept> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        Page<SysDept> data = baseMapper.funnelReceiveDept(page, pageVo);
        nullDeptNameToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 使用人漏斗
     *
     * @param pageVo 入参
     * @return 候选使用人
     */
    public BaseResult<Page<SysUser>> funnelUseUser(AssetReceiveOrderPageVo pageVo) {
        pageVo.setUseUserList(null);
        Page<SysUser> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        Page<SysUser> data = baseMapper.funnelUseUser(page, pageVo);
        nullNameToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 使用部门漏斗
     *
     * @param pageVo 入参
     * @return 候选使用部门
     */
    public BaseResult<Page<SysDept>> funnelUseDept(AssetReceiveOrderPageVo pageVo) {
        pageVo.setUseDeptList(null);
        Page<SysDept> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        Page<SysDept> data = baseMapper.funnelUseDept(page, pageVo);
        nullDeptNameToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 资产分类漏斗（命中明细任一分类即返回）
     *
     * @param pageVo 入参
     * @return 候选分类
     */
    public BaseResult<Page<DownListVo>> funnelCategory(AssetReceiveOrderPageVo pageVo) {
        pageVo.setCategoryIdList(null);
        Page<DownListVo> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        return BaseResult.ofSuccess(baseMapper.funnelCategory(page, pageVo));
    }

    /**
     * 领用单资产放大镜：状态由服务端强制成「在库」，入参传什么都不作数，
     * 其余条件与档案列表同一套（数据范围与分类授权由档案侧 prepareQuery 收口）
     *
     * @param pageVo 入参
     * @return 可选资产分页
     */
    public BaseResult<Page<AssetInfoListResp>> selectAssetPage(AssetInfoPageVo pageVo) {
        pageVo.setAssetStatusList(CollUtil.toList(AssetStatusEnum.IN_STOCK.getValue()));
        return assetInfoService.getAssetPage(pageVo);
    }

    /**
     * 从档案列表勾选资产「发起领用」的预填：拼一张不落库的草稿，头默认制单人=登录人、单据日期=当天，
     * 一行一件资产，编码/名称/规格/地点取档案快照，分类取档案首个末级分类
     * <p>
     * 状态闸门与暂存、提交同源（都要求资产在库）：勾选中有一件不在库就整单拒绝，
     * 前端不会拿到一张必然提交失败的草稿
     *
     * @param assetIds 勾选的资产id集合
     * @return 领用单草稿（无主键、无单据编号）
     */
    public BaseResult<AssetReceiveOrderDetailResp> prefillOrder(List<Long> assetIds) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> ids = requireDistinctIds(assetIds);
        requireAssetsStatus(ids, user.getOrgId(), AssetStatusEnum.IN_STOCK.getValue(),
                AssetErrorCode.ASSET_RECEIVE_ASSET_NOT_IN_STOCK);
        AssetReceiveOrderDetailResp resp = new AssetReceiveOrderDetailResp();
        resp.setBillDate(DateUtil.date());
        resp.setPreparedBy(user.getUserId());
        resp.setPreparedName(user.getRealName());
        resp.setReturnStatus(AssetReturnStatusEnum.NONE.getValue());
        resp.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        resp.setDetails(prefillDetails(ids, user));
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 预填明细行：与 {@link #toDetailResp} 同构，只是数据来源是档案而非库里已落盘的明细行
     *
     * @param assetIds 资产id集合（已去重）
     * @param user     登录人
     * @return 草稿明细行
     */
    private List<AssetReceiveDetailResp> prefillDetails(List<Long> assetIds, SecurityUserInfo user) {
        Map<Long, AssetInfo> assetMap = mapArchives(assetIds, user.getOrgId());
        Map<Long, AssetInfoMgr> mgrMap = mapArchiveMgr(assetIds, user.getOrgId());
        Map<Long, List<Long>> hostCategoryMap = categoryRelService.mapCategoryIdsByHost(assetIds, ASSET_HOST_TYPE,
                user.getOrgId());
        // 预填的分类即明细的默认值：档案首个末级分类，与保存时未传分类的回退同一口径
        Map<Long, Long> firstLeafMap = assetCategoryService.mapFirstLeafCategory(hostCategoryMap);
        Map<Long, String> selfNameMap = assetCategoryService.mapCategorySelfNames(firstLeafMap.values());
        return assetIds.stream().map(assetId -> {
            AssetInfo asset = assetMap.get(assetId);
            AssetInfoMgr mgr = mgrMap.get(assetId);
            AssetReceiveDetailResp detail = new AssetReceiveDetailResp();
            detail.setAssetId(assetId);
            detail.setAssetCode(Objects.isNull(asset) ? null : asset.getBillCode());
            detail.setAssetName(Objects.isNull(asset) ? null : asset.getAssetName());
            detail.setSpecModel(Objects.isNull(asset) ? null : asset.getSpecModel());
            detail.setStockQty(Objects.isNull(asset) ? null : asset.getStockQty());
            detail.setReceiveNum(RECEIVE_NUM_ONE);
            detail.setReturnedNum(NumberConstants.ZERO);
            detail.setLocation(Objects.isNull(mgr) ? null : mgr.getLocation());
            Long categoryId = firstLeafMap.get(assetId);
            detail.setCategoryId(categoryId);
            detail.setCategoryName(selfNameMap.get(categoryId));
            return detail;
        }).collect(Collectors.toList());
    }

    /**
     * 归还单「关联领用单」放大镜：状态由服务端强制成「审核通过 + 未归还完」，入参传什么都不作数；
     * 数据范围与领用单列表同源（创建人 ∪ 制单人 + 角色范围），保证「能选到这张单 ↔ 能在这张单里选资产」
     *
     * @param pageVo 入参
     * @return 候选领用单分页
     */
    public BaseResult<Page<AssetReceiveSelectResp>> findReturnableOrderPage(AssetReceiveOrderPageVo pageVo) {
        Page<AssetReceiveSelectResp> result = new Page<>(pageNum(pageVo), pageSize(pageVo));
        pageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        pageVo.setKeyword(CharSequenceUtil.trim(pageVo.getKeyword()));
        pageVo.setFlowStatusList(CollUtil.toList(PcsFlowStateEnum.AGREED.getCode()));
        pageVo.setReturnStatusList(CollUtil.toList(AssetReturnStatusEnum.NONE.getValue(),
                AssetReturnStatusEnum.PART.getValue()));
        return BaseResult.ofSuccess(baseMapper.findReturnablePage(result, pageVo));
    }

    /**
     * 归还单明细放大镜：指定领用单下未归还的资产行。领用单id 缺失时返回空页——
     * 没有关联单就没有「未归还明细」这个集合，不做全库兜底（那会把归档口径变成在用资产列表）
     *
     * @param pageVo 入参
     * @return 未归还明细分页
     */
    public BaseResult<Page<AssetReturnableDetailResp>> findReturnableDetailPage(AssetReturnOrderPageVo pageVo) {
        Page<AssetReturnableDetailResp> result = new Page<>(
                ObjectUtil.defaultIfNull(pageVo.getPageNum(), CommonConstants.DEFAULT_PAGE_NUM).longValue(),
                ObjectUtil.defaultIfNull(pageVo.getPageSize(), CommonConstants.DEFAULT_PAGE_SIZE).longValue());
        Long receiveOrderId = pageVo.getSelectReceiveOrderId();
        if (ObjectUtil.isEmpty(receiveOrderId)) {
            return BaseResult.ofSuccess(result);
        }
        Long orgId = SecurityUtil.getUser().getOrgId();
        pageVo.setOrgId(orgId);
        pageVo.setKeyword(CharSequenceUtil.trim(pageVo.getKeyword()));
        Page<AssetReturnableDetailResp> page = assetReceiveDetailMapper.findReturnableAssetPage(result, pageVo);
        fillFirstLeafCategory(page.getRecords(), orgId);
        return BaseResult.ofSuccess(page);
    }

    /**
     * 放大镜行的分类：档案首个末级分类 + 其全路径名，与 {@link #prefillDetails} 预填、
     * 保存时未传分类的回退同一口径，前端选行后直接作为归还明细的分类默认值
     *
     * @param records 放大镜行（为空直接返回）
     * @param orgId   单据组织
     */
    private void fillFirstLeafCategory(List<AssetReturnableDetailResp> records, Long orgId) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> assetIds = records.stream().map(AssetReturnableDetailResp::getAssetId)
                .filter(ObjectUtil::isNotEmpty).distinct().toList();
        Map<Long, Long> firstLeafMap = assetCategoryService.mapFirstLeafCategory(
                categoryRelService.mapCategoryIdsByHost(assetIds, ASSET_HOST_TYPE, orgId));
        Map<Long, String> selfNameMap = assetCategoryService.mapCategorySelfNames(firstLeafMap.values());
        for (AssetReturnableDetailResp record : records) {
            Long categoryId = firstLeafMap.get(record.getAssetId());
            record.setFirstCategoryId(categoryId);
            record.setFirstCategoryName(selfNameMap.get(categoryId));
        }
    }

    /**
     * 领用单详情（头 + 明细 + 明细分类快照）
     *
     * @param receiveOrderId 主键
     * @return 详情
     */
    public BaseResult<AssetReceiveOrderDetailResp> getOrderDetail(Long receiveOrderId) {
        AssetReceiveOrder order = assetDataScopeService.requireReceiveOrderForRead(receiveOrderId);
        AssetReceiveOrderDetailResp resp = new AssetReceiveOrderDetailResp();
        BeanUtil.copyProperties(order, resp);
        resp.setDetails(toDetailResp(selectDetails(CollUtil.toList(receiveOrderId), order.getOrgId())));
        resp.setCreateName(mapUserNames(CollUtil.toList(order.getCreateBy())).get(order.getCreateBy()));
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 暂存领用单：只取号与落库，头表必填留到提交再判；带了资产行才校资产真伪
     *
     * @param reqVo 入参
     * @return 详情
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<AssetReceiveOrderDetailResp> addOrder(AssetReceiveOrderReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetReceiveOrderBaseVo base = reqVo.getBase();
        Long receiveOrderId = IdWorker.getId();
        AssetReceiveOrder order = buildOrder(base, user);
        order.setReceiveOrderId(receiveOrderId);
        order.setBillCode(resolveBillCode(base.getBillCode(), receiveOrderId, user, null));
        order.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        order.setReturnStatus(AssetReturnStatusEnum.NONE.getValue());
        requireAssetsInStock(reqVo.getDetails(), user.getOrgId());
        baseMapper.insert(order);
        rebuildDetails(receiveOrderId, reqVo.getDetails(), user, false);
        return getOrderDetail(receiveOrderId);
    }

    /**
     * 修改领用单：审批中不可编辑，明细覆盖式重建
     *
     * @param reqVo 入参
     * @return 修改条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> editOrder(AssetReceiveOrderReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetReceiveOrderBaseVo base = reqVo.getBase();
        AssetReceiveOrder order = requireEditableOrder(base.getReceiveOrderId(), user);
        Long receiveOrderId = order.getReceiveOrderId();
        AssetReceiveOrder head = buildHead(base, user, order);
        requireAssetsInStock(reqVo.getDetails(), user.getOrgId());
        int rows = baseMapper.update(head, clearableWrapper(base, receiveOrderId));
        rebuildDetails(receiveOrderId, reqVo.getDetails(), user, false);
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 提交领用单：先落库（新增或修改），再按库里的行做提交校验，最后发起审批；
     * 未部署审批流直接阻断，否则框架按 autoAgreeIfNoApprove 静默通过并回写档案
     *
     * @param reqVo 入参（已由 SubmitGroup 校验明细 assetId）
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submitOrder(AssetReceiveOrderReqVo reqVo) {
        AssetReceiveOrderBaseVo base = reqVo.getBase();
        requireApprovalDeployed(base.getInstanceId());
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetReceiveOrder order = BizCommonCheckUtils.isNewOrder(base.getReceiveOrderId())
                ? saveForSubmit(reqVo, user)
                : updateForSubmit(reqVo, user);
        AssetReceiveOrder saved = baseMapper.selectById(order.getReceiveOrderId());
        validateSubmitReady(saved, selectDetails(CollUtil.toList(saved.getReceiveOrderId()), saved.getOrgId()));
        startFlow(saved);
        return BaseResult.ofSuccess();
    }

    /**
     * 列表提交领用单：入参只有主键与流程 id，必填与数据完整性按库里的行判，与详情页提交共用同一套校验
     *
     * @param submitVo 入参
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> listSubmitOrder(AssetReceiveListSubmitVo submitVo) {
        Long receiveOrderId = Objects.isNull(submitVo) ? null : submitVo.getReceiveOrderId();
        if (ObjectUtil.isEmpty(receiveOrderId)) {
            throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_ID_NOT_NULL);
        }
        requireApprovalDeployed(submitVo.getInstanceId());
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetReceiveOrder order = requireEditableOrder(receiveOrderId, user);
        validateSubmitReady(order, selectDetails(CollUtil.toList(receiveOrderId), order.getOrgId()));
        // 发起参数取的是单据行的 instance_id，列表提交必须先把请求带进来的流程 id 落回这列，
        // 否则会用暂存时的空值发起，走到框架的 autoAgree 静默通过
        baseMapper.update(null, new LambdaUpdateWrapper<AssetReceiveOrder>()
                .set(AssetReceiveOrder::getInstanceId, submitVo.getInstanceId())
                .eq(AssetReceiveOrder::getReceiveOrderId, receiveOrderId));
        order.setInstanceId(submitVo.getInstanceId());
        startFlow(order);
        return BaseResult.ofSuccess();
    }

    /**
     * 取消提交：仅审批中可取消，flow_status 由业务写回未提交（框架只在发起时写状态列）
     *
     * @param receiveOrderId 主键
     * @return 取消结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancel(Long receiveOrderId) {
        assetDataScopeService.requireReceiveOrder(receiveOrderId);
        AssetReceiveOrder order = baseMapper.selectById(receiveOrderId);
        if (ObjectUtil.notEqual(order.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())) {
            throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_CANCEL_ONLY_APPROVING);
        }
        BaseResult<Object> result = processOperation.cancel(receiveOrderId);
        if (!result.isSuccess()) {
            return result;
        }
        updateFlowStatus(receiveOrderId, PcsFlowStateEnum.NONE_COMMIT.getCode());
        return result;
    }

    /**
     * 删除前置校验（前端点删除前先调，可删返回 ofSuccess，不可删返回阻断错误码）
     * <p>
     * 判定与 deleteOrder 完全同一套（共用 {@link #checkDeletable}），不会出现「校验放行、删除报错」的口径漂移；
     * 阻断文案只回 code + args，中英由 I18nResponseAdvice 按请求语言环境出，后端不拼字符串。
     *
     * @param receiveOrderIdList 主键集合
     * @return 校验结果
     */
    public BaseResult<Object> checkDelete(List<Long> receiveOrderIdList) {
        try {
            checkDeletable(receiveOrderIdList);
            return BaseResult.ofSuccess();
        } catch (ServiceException e) {
            return BaseResult.ofFailWithArgs(e.getResultCode(), e.getArgs());
        }
    }

    /**
     * 删除领用单：仅未提交、审核驳回可删，物理删头 + 明细 + 明细分类关联。
     * 可删状态都在审批通过之前，档案尚未被改写，故无需回滚资产状态
     * <p>
     * 前置校验接口拦不住并发（校验到删除之间别人可以把这张单提交进审批），这里保留同一套判定兜底。
     *
     * @param receiveOrderIdList 主键集合
     * @return 删除条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteOrder(List<Long> receiveOrderIdList) {
        List<Long> ids = checkDeletable(receiveOrderIdList);
        List<AssetReceiveDetail> details = selectDetails(ids, SecurityUtil.getUser().getOrgId());
        categoryRelService.removeByHost(details.stream().map(AssetReceiveDetail::getReceiveDetailId).toList(),
                RECEIVE_HOST_TYPE);
        assetReceiveDetailMapper.delete(new LambdaQueryWrapper<AssetReceiveDetail>()
                .in(AssetReceiveDetail::getReceiveOrderId, ids));
        return BaseResult.ofSuccess(baseMapper.physicalBatchDelete(ids));
    }

    /**
     * 删除阻断判定，命中即抛且整批一起拦（不做部分删除）：
     * 未勾选 → 记录不存在/越权 → 单据状态不是未提交或审核驳回
     *
     * @param receiveOrderIdList 入参主键集合
     * @return 去重后的领用单id集合，供物理删除复用
     */
    private List<Long> checkDeletable(List<Long> receiveOrderIdList) {
        List<Long> ids = requireDistinctIds(receiveOrderIdList);
        requireDeletable(assetDataScopeService.requireReceiveOrderAll(ids));
        return ids;
    }

    /**
     * 审核通过回调：先把档案由在库改为在用，最后才把单据写成审核通过。
     * 顺序刻意为此——单据上任何按「审核通过」取数的入口（归还单选源单、收款单生成预填）都建立在
     * 「档案已经同步」之上，反过来写会短暂出现「单子已通过、资产还在库」的空档。
     * 已是审核通过直接返回成功——框架重试回调时不能把同一件资产再改一次状态
     *
     * @param receiveOrderId 领用单id
     * @return 事件结果
     */
    public PcsBizEventResult approved(Long receiveOrderId) {
        AssetReceiveOrder order = baseMapper.selectById(receiveOrderId);
        if (ObjectUtil.isNull(order)) {
            return PcsBizEventResult.fail(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        if (ObjectUtil.equal(order.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())) {
            return PcsBizEventResult.success();
        }
        assetArchiveWriteBackService.receiveToInUse(order, selectDetails(CollUtil.toList(receiveOrderId), order.getOrgId()));
        updateFlowStatus(receiveOrderId, PcsFlowStateEnum.AGREED.getCode());
        return PcsBizEventResult.success();
    }

    /**
     * 审核驳回回调：框架只在发起时回写状态列，终态由业务回调落
     *
     * @param receiveOrderId 领用单id
     * @return 事件结果
     */
    public PcsBizEventResult rejected(Long receiveOrderId) {
        return updateFlowState(receiveOrderId, PcsFlowStateEnum.REJECTED);
    }

    /**
     * 审核拒绝回调
     *
     * @param receiveOrderId 领用单id
     * @return 事件结果
     */
    public PcsBizEventResult refused(Long receiveOrderId) {
        return updateFlowState(receiveOrderId, PcsFlowStateEnum.RETURNED);
    }

    /**
     * 驳回/拒绝回调的公共段：单据已不存在直接返回失败，存在则把流程状态写为目标终态
     *
     * @param receiveOrderId 领用单id
     * @param state          目标流程状态
     * @return 事件结果，单据不存在时为 94001
     */
    private PcsBizEventResult updateFlowState(Long receiveOrderId, PcsFlowStateEnum state) {
        if (ObjectUtil.isEmpty(baseMapper.selectById(receiveOrderId))) {
            return PcsBizEventResult.fail(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        updateFlowStatus(receiveOrderId, state.getCode());
        return PcsBizEventResult.success();
    }

    /**
     * 审批流部署预检：未选流程（null/0）直接拒绝，否则框架会让单据「提交即通过」并立刻改写档案状态
     *
     * @param instanceId 前端流程选择组件回传的审批流模型 id
     */
    private void requireApprovalDeployed(Long instanceId) {
        if (!BizCommonCheckUtils.isEnableApproval(instanceId)) {
            throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_APPROVAL_NOT_DEPLOYED);
        }
    }

    /**
     * 发起审批：状态列由框架在发起时写，终态由回调写
     *
     * @param order 单据头
     */
    private void startFlow(AssetReceiveOrder order) {
        processOperation.createProcess(buildSubmitParam(order))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .addTrigger(PcsHiTriggerEnum.RETURN, this::refused)
                .setStateColumn(AssetReceiveOrder::getFlowStatus)
                .start();
    }

    /**
     * 提交侧全量校验（按库里的行判，不看请求体）：头表单据日期/制单人/领用人/领用日期非空 →
     * 至少一行明细 → 逐行资产非空、领用数量恒为 1 → 同单资产不重复 → 预计归还日期不早于领用日期 →
     * 资产仍在库（暂存到提交之间可能被别的单据领走）→ 全单分类并集必须在授权可见集内
     *
     * @param order 待校验的头行
     * @param rows  该单的明细行
     */
    private void validateSubmitReady(AssetReceiveOrder order, List<AssetReceiveDetail> rows) {
        if (ObjectUtil.isNull(order.getBillDate())) {
            throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_HEAD_REQUIRED,
                    assetSubmitValidator.columnName(Column.BILL_DATE));
        }
        if (ObjectUtil.isEmpty(order.getPreparedBy())) {
            throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_HEAD_REQUIRED,
                    assetSubmitValidator.columnName(Column.PREPARED));
        }
        if (ObjectUtil.isEmpty(order.getReceiveUserId())) {
            throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_HEAD_REQUIRED,
                    assetSubmitValidator.columnName(Column.RECEIVE_USER));
        }
        if (ObjectUtil.isNull(order.getReceiveDate())) {
            throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_HEAD_REQUIRED,
                    assetSubmitValidator.columnName(Column.RECEIVE_DATE));
        }
        if (CollUtil.isEmpty(rows)) {
            throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_DETAIL_EMPTY);
        }
        if (ObjectUtil.isNotNull(order.getExpectReturnDate())
                && DateUtil.compare(order.getExpectReturnDate(), order.getReceiveDate()) < 0) {
            throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_EXPECT_DATE_INVALID);
        }
        int rowNo = 0;
        Set<Long> assetIds = new LinkedHashSet<>();
        for (AssetReceiveDetail row : rows) {
            rowNo++;
            if (ObjectUtil.isEmpty(row.getAssetId())) {
                throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_ROW_REQUIRED, rowNo,
                        assetSubmitValidator.columnName(Column.ASSET_NAME));
            }
            if (ObjectUtil.notEqual(row.getReceiveNum(), RECEIVE_NUM_ONE)) {
                throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_ROW_NUM_INVALID, rowNo);
            }
            if (!assetIds.add(row.getAssetId())) {
                throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_ASSET_REPEAT);
            }
        }
        requireAssetsStatus(assetIds, order.getOrgId(), AssetStatusEnum.IN_STOCK.getValue(),
                AssetErrorCode.ASSET_RECEIVE_ASSET_NOT_IN_STOCK);
        assetSubmitValidator.requireCategoriesAuthorized(
                rows.stream().map(AssetReceiveDetail::getReceiveDetailId).toList(), RECEIVE_HOST_TYPE);
    }

    /**
     * 暂存/编辑侧的资产校验：只校「带了 assetId 的行必须是本组织真实存在、且当前在库的资产」。
     * 不做头表必填校验——暂存的意义就是把没填完的单子先存下来，必填由提交拦（94107 带列名）
     *
     * @param rows  明细入参
     * @param orgId 登录人组织
     */
    private void requireAssetsInStock(List<AssetReceiveDetailReqVo> rows, Long orgId) {
        if (CollUtil.isEmpty(rows)) {
            return;
        }
        Set<Long> assetIds = new LinkedHashSet<>();
        int rowNo = 0;
        for (AssetReceiveDetailReqVo row : rows) {
            rowNo++;
            if (ObjectUtil.isEmpty(row.getAssetId())) {
                throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_ROW_REQUIRED, rowNo,
                        assetSubmitValidator.columnName(Column.ASSET_NAME));
            }
            if (!assetIds.add(row.getAssetId())) {
                throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_ASSET_REPEAT);
            }
        }
        requireAssetsStatus(assetIds, orgId, AssetStatusEnum.IN_STOCK.getValue(),
                AssetErrorCode.ASSET_RECEIVE_ASSET_NOT_IN_STOCK);
    }

    /**
     * 资产存在性 + 状态校验：一次 in 查完档案与管理信息，条数不齐说明有行指向不存在/别的组织/已删除的档案；
     * 状态不符时整单拒绝（错误码带状态名，不报具体资产编号——批量勾选时逐个报会刷屏）
     *
     * @param assetIds     资产id集合
     * @param orgId        单据所属组织（审批回调链路里是单据的 org，不能是登录人）
     * @param expectStatus 期望的资产状态
     * @param errorCode    状态不符时报的错误码
     */
    private void requireAssetsStatus(Collection<Long> assetIds, Long orgId, Integer expectStatus,
                                     ErrorCodeModel errorCode) {
        if (CollUtil.isEmpty(assetIds)) {
            return;
        }
        Map<Long, AssetInfoMgr> mgrMap = mapArchiveMgr(assetIds, orgId);
        long existing = assetInfoMapper.selectCount(new LambdaQueryWrapper<AssetInfo>()
                .in(AssetInfo::getAssetId, assetIds)
                .eq(AssetInfo::getOrgId, orgId));
        if (existing != assetIds.size() || mgrMap.size() != assetIds.size()) {
            throw new ServiceException(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        boolean blocked = mgrMap.values().stream()
                .anyMatch(mgr -> ObjectUtil.notEqual(mgr.getAssetStatus(), expectStatus));
        if (blocked) {
            throw new ServiceException(errorCode);
        }
    }

    /**
     * 提交的新增分支：校验并落明细后插头，归还状态初始为未归还，流程状态交给审批回调写
     *
     * @param reqVo 入参
     * @param user  登录人
     * @return 落库后的头实体
     */
    private AssetReceiveOrder saveForSubmit(AssetReceiveOrderReqVo reqVo, SecurityUserInfo user) {
        AssetReceiveOrderBaseVo base = reqVo.getBase();
        Long receiveOrderId = IdWorker.getId();
        AssetReceiveOrder order = buildOrder(base, user);
        order.setReceiveOrderId(receiveOrderId);
        order.setBillCode(resolveBillCode(base.getBillCode(), receiveOrderId, user, null));
        order.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        order.setReturnStatus(AssetReturnStatusEnum.NONE.getValue());
        requireAssetsInStock(reqVo.getDetails(), user.getOrgId());
        baseMapper.insert(order);
        rebuildDetails(receiveOrderId, reqVo.getDetails(), user, true);
        return order;
    }

    /**
     * 提交的修改分支：复用可编辑校验，头表按可清空列更新（不重置流程状态），返回本次组装的头实体供审批取单号
     *
     * @param reqVo 入参
     * @param user  登录人
     * @return 头实体
     */
    private AssetReceiveOrder updateForSubmit(AssetReceiveOrderReqVo reqVo, SecurityUserInfo user) {
        AssetReceiveOrderBaseVo base = reqVo.getBase();
        AssetReceiveOrder order = requireEditableOrder(base.getReceiveOrderId(), user);
        AssetReceiveOrder head = buildHead(base, user, order);
        requireAssetsInStock(reqVo.getDetails(), user.getOrgId());
        baseMapper.update(head, clearableWrapper(base, order.getReceiveOrderId()));
        rebuildDetails(order.getReceiveOrderId(), reqVo.getDetails(), user, true);
        return head;
    }

    /**
     * 取可编辑单据并校验：主键为空抛 94100，取数走权限闸门（无权或单据不存在抛 94003），
     * 流程状态不在可重新提交集合（4 未提交、2 审批驳回、7 审批拒绝）抛 94101
     *
     * @param receiveOrderId 领用单id
     * @param user           登录人
     * @return 可编辑的单据
     */
    private AssetReceiveOrder requireEditableOrder(Long receiveOrderId, SecurityUserInfo user) {
        if (ObjectUtil.isEmpty(receiveOrderId)) {
            throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_ID_NOT_NULL);
        }
        AssetReceiveOrder order = assetDataScopeService.requireReceiveOrder(receiveOrderId);
        if (!Boolean.TRUE.equals(PcsFlowStateEnum.canResubmit(order.getFlowStatus()))) {
            throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_STATUS_CANNOT_EDIT);
        }
        return order;
    }

    /**
     * 明细覆盖式重建：先清旧行的分类关联再删旧行（rel 表无级联，留孤儿行会让分类删除校验误判被引用）。
     * 行主键每次换新号，编辑资格已限定在可重新提交状态，不会有下游断链；
     * 资产快照取档案当前值，入参的 receiveDetailId 不作为主键、只用于回填已归还数量
     *
     * @param receiveOrderId 领用单id
     * @param rows           明细入参
     * @param user           登录人
     * @param checkCategory  是否校「分类必须命中档案挂载的本级」：提交链路 true，暂存链路 false
     */
    private void rebuildDetails(Long receiveOrderId, List<AssetReceiveDetailReqVo> rows, SecurityUserInfo user,
                                boolean checkCategory) {
        List<AssetReceiveDetail> oldRows = selectDetails(CollUtil.toList(receiveOrderId), user.getOrgId());
        if (CollUtil.isNotEmpty(oldRows)) {
            categoryRelService.removeByHost(oldRows.stream().map(AssetReceiveDetail::getReceiveDetailId).toList(),
                    RECEIVE_HOST_TYPE);
            assetReceiveDetailMapper.delete(new LambdaQueryWrapper<AssetReceiveDetail>()
                    .eq(AssetReceiveDetail::getReceiveOrderId, receiveOrderId));
        }
        if (CollUtil.isEmpty(rows)) {
            return;
        }
        Set<Long> assetIds = rows.stream().map(AssetReceiveDetailReqVo::getAssetId)
                .filter(ObjectUtil::isNotEmpty).collect(Collectors.toSet());
        Map<Long, AssetInfo> assetMap = mapArchives(assetIds, user.getOrgId());
        Map<Long, AssetInfoMgr> mgrMap = mapArchiveMgr(assetIds, user.getOrgId());
        Map<Long, Integer> returnedMap = oldRows.stream().filter(row -> ObjectUtil.isNotEmpty(row.getReturnedNum()))
                .collect(Collectors.toMap(AssetReceiveDetail::getReceiveDetailId, AssetReceiveDetail::getReturnedNum,
                        (first, second) -> first));
        // 明细分类取前端单值（未传回退档案首个末级分类）；本级归属只在提交链路拦，与「暂存只校资产真伪」既有口径一致
        Map<Long, List<Long>> assetCategoryMap = categoryRelService.mapCategoryIdsByHost(assetIds, ASSET_HOST_TYPE,
                user.getOrgId());
        Map<Long, Long> firstLeafMap = assetCategoryService.mapFirstLeafCategory(assetCategoryMap);
        List<AssetReceiveDetail> details = new ArrayList<>(rows.size());
        Map<Long, List<Long>> categoryByDetail = new HashMap<>(rows.size());
        int rowNo = 0;
        for (AssetReceiveDetailReqVo row : rows) {
            rowNo++;
            AssetReceiveDetail detail = buildDetail(receiveOrderId, row,
                    assetMap.get(row.getAssetId()), mgrMap.get(row.getAssetId()), user);
            detail.setReturnedNum(returnedMap.getOrDefault(row.getReceiveDetailId(), NumberConstants.ZERO));
            details.add(detail);
            Long categoryId = assetSubmitValidator.resolveDetailCategoryId(row.getCategoryId(),
                    assetCategoryMap.get(row.getAssetId()), firstLeafMap.get(row.getAssetId()), rowNo, checkCategory);
            if (ObjectUtil.isNotEmpty(categoryId)) {
                categoryByDetail.put(detail.getReceiveDetailId(), CollUtil.toList(categoryId));
            }
        }
        assetReceiveDetailMapper.insertBatchSomeColumn(details);
        categoryRelService.saveRelBatch(categoryByDetail, RECEIVE_HOST_TYPE, user.getOrgId(), user.getTenantId());
    }

    /**
     * 单行明细装配：编码/名称/规格/库存数量全部取档案快照，存放地点入参优先（档案带出后允许改），
     * 领用数量恒为 1。主键在此赋雪花id，不能等 MP 插入时回填——调用方在 insertBatchSomeColumn 之前就要拿它建分类关联映射
     *
     * @param receiveOrderId 领用单id
     * @param row            明细入参
     * @param asset          档案主表行
     * @param mgr            档案管理信息行
     * @param user           登录人
     * @return 待落库明细（已赋雪花id）
     */
    private AssetReceiveDetail buildDetail(Long receiveOrderId, AssetReceiveDetailReqVo row,
                                           AssetInfo asset, AssetInfoMgr mgr, SecurityUserInfo user) {
        AssetReceiveDetail detail = new AssetReceiveDetail();
        detail.setReceiveDetailId(IdWorker.getId());
        detail.setReceiveOrderId(receiveOrderId);
        detail.setAssetId(row.getAssetId());
        detail.setAssetCode(Objects.isNull(asset) ? null : asset.getBillCode());
        detail.setAssetName(Objects.isNull(asset) ? null : asset.getAssetName());
        detail.setSpecModel(Objects.isNull(asset) ? null : asset.getSpecModel());
        detail.setStockQty(Objects.isNull(asset) ? null : asset.getStockQty());
        detail.setReceiveNum(RECEIVE_NUM_ONE);
        detail.setReturnedNum(NumberConstants.ZERO);
        detail.setLocation(blankToEmpty(defaultText(row.getLocation(),
                Objects.isNull(mgr) ? null : mgr.getLocation())));
        detail.setOrgId(user.getOrgId());
        detail.setTenantId(user.getTenantId());
        return detail;
    }

    /**
     * 头表赋值：文本按空串落库（MP 默认更新策略跳过 null，置 null 会让前端清空无效），
     * 制单人缺省取当前登录人。领用日期不兜当天——它是提交必填项，后端代填会让「未填领用日期」
     * 这种单子静默通过提交校验，并把空日期写进档案
     *
     * @param base 头表入参
     * @param user 登录人
     * @return 仅含入参字段的头实体
     */
    private AssetReceiveOrder buildOrder(AssetReceiveOrderBaseVo base, SecurityUserInfo user) {
        AssetReceiveOrder order = new AssetReceiveOrder();
        // 单据日期只在新增落库时兜当天：asset_receive_order.bill_date 是 NOT NULL，
        // 暂存不校必填，留空会直接撞非空约束；编辑走 buildHead，会把库里的原值摆回来
        order.setBillDate(ObjectUtil.defaultIfNull(base.getBillDate(), DateUtil.date()));
        order.setPreparedBy(ObjectUtil.defaultIfNull(base.getPreparedBy(), user.getUserId()));
        order.setPreparedName(blankToEmpty(defaultText(base.getPreparedName(), user.getRealName())));
        order.setPreparedDeptId(base.getPreparedDeptId());
        order.setPreparedDeptName(blankToEmpty(base.getPreparedDeptName()));
        order.setReceiveUserId(base.getReceiveUserId());
        order.setReceiveUserName(blankToEmpty(base.getReceiveUserName()));
        order.setReceiveDeptId(base.getReceiveDeptId());
        order.setReceiveDeptName(blankToEmpty(base.getReceiveDeptName()));
        order.setReceiveDate(base.getReceiveDate());
        order.setUseUserId(base.getUseUserId());
        order.setUseUserName(blankToEmpty(base.getUseUserName()));
        order.setUseDeptId(base.getUseDeptId());
        order.setUseDeptName(blankToEmpty(base.getUseDeptName()));
        order.setExpectReturnDate(base.getExpectReturnDate());
        order.setReceiveReason(blankToEmpty(base.getReceiveReason()));
        order.setRemark(blankToEmpty(base.getRemark()));
        order.setInstanceId(base.getInstanceId());
        order.setOrgId(user.getOrgId());
        return order;
    }

    /**
     * 修改/提交用的头实体：入参字段 + 主键 + 单号（未改单号时原值回写，保证审批参数里 formCode 不为空）。
     * <b>单据日期不参与编辑</b>：库里已有值就原样保留，入参传了也忽略——日期是单据成立那天的事实，
     * 每次改单都挪到今天会让按日期筛选与排序的历史单据整体错位；库里为空才补当天
     *
     * @param base     头表入参
     * @param user     登录人
     * @param existing 库中现有单据
     * @return 头实体
     */
    private AssetReceiveOrder buildHead(AssetReceiveOrderBaseVo base, SecurityUserInfo user, AssetReceiveOrder existing) {
        AssetReceiveOrder head = buildOrder(base, user);
        head.setReceiveOrderId(existing.getReceiveOrderId());
        head.setBillDate(ObjectUtil.defaultIfNull(existing.getBillDate(), DateUtil.date()));
        String custom = CharSequenceUtil.trim(base.getBillCode());
        head.setBillCode(CharSequenceUtil.isEmpty(custom)
                ? existing.getBillCode()
                : resolveBillCode(custom, existing.getReceiveOrderId(), user, existing.getBillCode()));
        return head;
    }

    /**
     * 更新条件：MP 默认更新策略会跳过 null 字段，可清空的单选/日期列必须显式置 NULL，
     * 否则「先填后清」在前端表现为清空无效。单据日期不参与（见 {@link #buildHead}）且本列 NOT NULL。
     * 归还状态由归还单回写，编辑不许碰
     *
     * @param base           头表入参
     * @param receiveOrderId 主键
     * @return 更新包装器
     */
    private LambdaUpdateWrapper<AssetReceiveOrder> clearableWrapper(AssetReceiveOrderBaseVo base, Long receiveOrderId) {
        return new LambdaUpdateWrapper<AssetReceiveOrder>()
                .eq(AssetReceiveOrder::getReceiveOrderId, receiveOrderId)
                .set(Objects.isNull(base.getReceiveUserId()), AssetReceiveOrder::getReceiveUserId, null)
                .set(Objects.isNull(base.getReceiveDeptId()), AssetReceiveOrder::getReceiveDeptId, null)
                .set(Objects.isNull(base.getReceiveDate()), AssetReceiveOrder::getReceiveDate, null)
                .set(Objects.isNull(base.getUseUserId()), AssetReceiveOrder::getUseUserId, null)
                .set(Objects.isNull(base.getUseDeptId()), AssetReceiveOrder::getUseDeptId, null)
                .set(Objects.isNull(base.getExpectReturnDate()), AssetReceiveOrder::getExpectReturnDate, null);
    }

    /**
     * 按主键回写流程状态，同时手工刷新更新人/更新时间（wrapper 的 set 不走字段自动填充）
     *
     * @param receiveOrderId 领用单id
     * @param flowStatus     目标流程状态
     */
    private void updateFlowStatus(Long receiveOrderId, Integer flowStatus) {
        update(new LambdaUpdateWrapper<AssetReceiveOrder>()
                .set(AssetReceiveOrder::getFlowStatus, flowStatus)
                .set(AssetReceiveOrder::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(AssetReceiveOrder::getUpdateTime, new Date())
                .eq(AssetReceiveOrder::getReceiveOrderId, receiveOrderId));
    }

    /**
     * 组装发起审批的入参：流程模型id、单据主键与单号、制单人/制单部门、制单日期、单据类型，整单实体作为业务表单数据
     *
     * @param order 领用单
     * @return 流程提交参数
     */
    private PcsSubmitParam buildSubmitParam(AssetReceiveOrder order) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(order.getInstanceId());
        param.setFormId(order.getReceiveOrderId());
        param.setFormCode(order.getBillCode());
        param.setPreparedBy(order.getPreparedBy());
        param.setPreparedName(order.getPreparedName());
        param.setDeptId(order.getPreparedDeptId());
        param.setDeptName(order.getPreparedDeptName());
        param.setBillDate(order.getBillDate());
        param.setBillType(BizSourceBillTypeEnum.ASSET_RECEIVE_ORDER.getValue());
        param.setBizFormData(order);
        return param;
    }

    /**
     * 删除资格校验：任一单据的流程状态不在可删集合（4 未提交、2 审批驳回）内即抛 94102，整批拒绝
     *
     * @param orders 已通过权限校验的待删单据
     */
    private void requireDeletable(List<AssetReceiveOrder> orders) {
        boolean blocked = orders.stream().anyMatch(order -> !DELETABLE_FLOW_STATES.contains(order.getFlowStatus()));
        if (blocked) {
            throw new ServiceException(AssetErrorCode.ASSET_RECEIVE_STATUS_CANNOT_DELETE);
        }
    }

    /**
     * 按单据取明细，org 由调用方给：审批回调链路里登录人是审批人，不能按登录人组织取
     *
     * @param receiveOrderIds 领用单id集合，空入参返回空列表
     * @param orgId           单据所属组织
     * @return 明细列表
     */
    private List<AssetReceiveDetail> selectDetails(Collection<Long> receiveOrderIds, Long orgId) {
        if (CollUtil.isEmpty(receiveOrderIds)) {
            return new ArrayList<>();
        }
        return assetReceiveDetailMapper.selectList(new LambdaQueryWrapper<AssetReceiveDetail>()
                .in(AssetReceiveDetail::getReceiveOrderId, receiveOrderIds)
                .eq(AssetReceiveDetail::getOrgId, orgId));
    }

    /**
     * 档案主表批量取回（编码/名称/规格/库存数量快照来源）
     *
     * @param assetIds 档案id集合
     * @param orgId    组织id
     * @return 档案id -> 档案
     */
    private Map<Long, AssetInfo> mapArchives(Collection<Long> assetIds, Long orgId) {
        if (CollUtil.isEmpty(assetIds)) {
            return MapUtil.newHashMap();
        }
        return assetInfoMapper.selectList(new LambdaQueryWrapper<AssetInfo>()
                        .in(AssetInfo::getAssetId, assetIds)
                        .eq(AssetInfo::getOrgId, orgId))
                .stream().collect(Collectors.toMap(AssetInfo::getAssetId, item -> item, (first, second) -> first));
    }

    /**
     * 档案管理信息批量取回（存放地点快照与资产状态校验来源）
     *
     * @param assetIds 档案id集合
     * @param orgId    组织id
     * @return 档案id -> 管理信息
     */
    private Map<Long, AssetInfoMgr> mapArchiveMgr(Collection<Long> assetIds, Long orgId) {
        if (CollUtil.isEmpty(assetIds)) {
            return MapUtil.newHashMap();
        }
        return assetInfoMgrMapper.selectList(new LambdaQueryWrapper<AssetInfoMgr>()
                        .in(AssetInfoMgr::getAssetId, assetIds)
                        .eq(AssetInfoMgr::getOrgId, orgId))
                .stream().collect(Collectors.toMap(AssetInfoMgr::getAssetId, item -> item, (first, second) -> first));
    }

    /**
     * 列表/漏斗的统一前置：org 锚定登录人、日期补齐、关键字去空格、左树分类展开子集。
     * 角色数据范围由 Mapper 方法上的 @AccessControl 注入，排序由 XML 的 receiveOrderBy 片段决定，均不在此处
     *
     * @param pageVo 入参（原地写入后端注入字段）
     * @return false 表示条件已确定查不到数据，调用方直接返回空结果
     */
    private boolean prepareQuery(AssetReceiveOrderPageVo pageVo) {
        pageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (Objects.nonNull(pageVo.getEndDate())) {
            pageVo.setEndDate(DateUtil.endOfDay(pageVo.getEndDate()));
        }
        pageVo.setKeyword(CharSequenceUtil.trim(pageVo.getKeyword()));
        pageVo.setTreeCategoryIds(null);
        // 与档案列表同口径：categoryId 传 0 表示左树选中「全部」，不做子树过滤
        Long categoryId = pageVo.getCategoryId();
        if (Objects.nonNull(categoryId) && !NumberConstants.LONG_ZERO.equals(categoryId)) {
            List<Long> treeIds = assetCategoryService.listSelfAndDescendantIds(categoryId);
            if (CollUtil.isEmpty(treeIds)) {
                return false;
            }
            pageVo.setTreeCategoryIds(treeIds);
        }
        return true;
    }

    /**
     * 列表补显：明细资产名称（保留重名逗号拼接）与创建人姓名，整页只查两次，空记录直接返回
     *
     * @param records 分页记录
     */
    private void fillListRecords(List<AssetReceiveOrderListResp> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> orderIds = records.stream().map(AssetReceiveOrderListResp::getReceiveOrderId).toList();
        Map<Long, List<String>> nameMap = mapDetailAssetNames(orderIds);
        Map<Long, String> userNameMap = mapUserNames(records.stream()
                .map(AssetReceiveOrderListResp::getCreateBy).collect(Collectors.toSet()));
        for (AssetReceiveOrderListResp record : records) {
            record.setAssetNames(String.join(NAMES_SEPARATOR,
                    nameMap.getOrDefault(record.getReceiveOrderId(), new ArrayList<>())));
            record.setCreateName(userNameMap.get(record.getCreateBy()));
        }
    }

    /**
     * 整页明细一次取回，按领用单分组资产名称，保留查询结果顺序及重名
     *
     * @param orderIds 本页领用单id
     * @return 领用单id -> 资产名称集合
     */
    private Map<Long, List<String>> mapDetailAssetNames(List<Long> orderIds) {
        if (CollUtil.isEmpty(orderIds)) {
            return MapUtil.newHashMap();
        }
        List<AssetReceiveDetail> details = assetReceiveDetailMapper.selectList(new LambdaQueryWrapper<AssetReceiveDetail>()
                .select(AssetReceiveDetail::getReceiveOrderId, AssetReceiveDetail::getAssetName)
                .in(AssetReceiveDetail::getReceiveOrderId, orderIds)
                .eq(AssetReceiveDetail::getOrgId, SecurityUtil.getUser().getOrgId()));
        return details.stream().collect(Collectors.groupingBy(AssetReceiveDetail::getReceiveOrderId,
                Collectors.mapping(detail -> CharSequenceUtil.emptyIfNull(detail.getAssetName()),
                        Collectors.toList())));
    }

    /**
     * 明细实体转响应，并批量补分类id与分类全路径名（明细分类是前端选定值，缺省取档案首个末级分类，来源见 rebuildDetails；
     * rel 一行一条，取第一条即本轮保存的值）
     *
     * @param details 明细实体
     * @return 明细响应列表
     */
    private List<AssetReceiveDetailResp> toDetailResp(List<AssetReceiveDetail> details) {
        if (CollUtil.isEmpty(details)) {
            return new ArrayList<>();
        }
        List<AssetReceiveDetailResp> records = details.stream().map(detail -> {
            AssetReceiveDetailResp resp = new AssetReceiveDetailResp();
            BeanUtil.copyProperties(detail, resp);
            return resp;
        }).collect(Collectors.toList());
        List<Long> detailIds = records.stream().map(AssetReceiveDetailResp::getReceiveDetailId).toList();
        Map<Long, List<Long>> hostCategoryMap = categoryRelService.mapCategoryIdsByHost(detailIds, RECEIVE_HOST_TYPE);
        Map<Long, String> selfNameMap = assetCategoryService.mapCategorySelfNames(hostCategoryMap.values().stream()
                .flatMap(Collection::stream).filter(Objects::nonNull).collect(Collectors.toSet()));
        for (AssetReceiveDetailResp record : records) {
            Long categoryId = firstCategoryOf(hostCategoryMap.get(record.getReceiveDetailId()));
            record.setCategoryId(categoryId);
            record.setCategoryName(selfNameMap.get(categoryId));
        }
        return records;
    }

    /**
     * rel 集合取第一条（明细分类改单值后集合里只有一条；脏数据多出一条也按落库顺序取首个，不整单报错）
     *
     * @param categoryIds 该明细的分类id集合，可为空
     * @return 首个分类id，集合为空返回 null
     */
    private Long firstCategoryOf(List<Long> categoryIds) {
        return CollUtil.isEmpty(categoryIds) ? null : categoryIds.get(0);
    }

    /**
     * 人员漏斗的「未填写」项翻译：SQL 用哨兵 id=0 表示未填写，这里按当前登录人语言改写 realName
     *
     * @param users 候选人员，可为空
     */
    private void nullNameToI18n(List<SysUser> users) {
        Locale locale = UserLocaleContextHolder.getLocale();
        CollUtil.emptyIfNull(users).forEach(item -> {
            if (NULL_SENTINEL_ID.equals(item.getUserId())) {
                item.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
    }

    /**
     * 部门漏斗的「未填写」项翻译：deptId 为哨兵 0 时按当前语言改写 deptName
     *
     * @param depts 候选部门，可为空
     */
    private void nullDeptNameToI18n(List<SysDept> depts) {
        Locale locale = UserLocaleContextHolder.getLocale();
        CollUtil.emptyIfNull(depts).forEach(item -> {
            if (NULL_SENTINEL_ID.equals(item.getDeptId())) {
                item.setDeptName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
    }

    /**
     * 分页参数：缺省第 1 页 10 条
     *
     * @param pageVo 入参
     * @return 页码
     */
    private long pageNum(AssetReceiveOrderPageVo pageVo) {
        return ObjectUtil.defaultIfNull(pageVo.getPageNum(), CommonConstants.DEFAULT_PAGE_NUM).longValue();
    }

    /**
     * 分页参数：缺省每页 10 条
     *
     * @param pageVo 入参
     * @return 每页条数
     */
    private long pageSize(AssetReceiveOrderPageVo pageVo) {
        return ObjectUtil.defaultIfNull(pageVo.getPageSize(), CommonConstants.DEFAULT_PAGE_SIZE).longValue();
    }

    /**
     * 漏斗候选值分页参数：入参与列表同一套，缺省第 1 页 10 条（条数由前端控制）
     *
     * @param pageVo 入参
     * @param <T>    候选值类型
     * @return 分页对象
     */
    private <T> Page<T> funnelPage(AssetReceiveOrderPageVo pageVo) {
        return new Page<>(pageNum(pageVo), pageSize(pageVo));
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
                SysRuleBillCodeEnum.ASSET_RECEIVE_ORDER,
                BizSourceBillTypeEnum.ASSET_RECEIVE_ORDER,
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
     * 文本空白时取兜底值（制单人姓名未填则取登录人姓名、存放地点未填则取档案当前地点）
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
}
