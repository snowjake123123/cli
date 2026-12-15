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
import com.huake.erp.asset.dao.AssetReturnDetailMapper;
import com.huake.erp.asset.dao.AssetReturnOrderMapper;
import com.huake.erp.asset.entity.AssetInfo;
import com.huake.erp.asset.entity.AssetInfoMgr;
import com.huake.erp.asset.entity.AssetReceiveDetail;
import com.huake.erp.asset.entity.AssetReceiveOrder;
import com.huake.erp.asset.entity.AssetReturnDetail;
import com.huake.erp.asset.entity.AssetReturnOrder;
import com.huake.erp.asset.enums.AssetCategoryHostTypeEnum;
import com.huake.erp.asset.enums.AssetCheckResultEnum;
import com.huake.erp.asset.enums.AssetStatusEnum;
import com.huake.erp.asset.service.AssetSubmitValidator.Column;
import com.huake.erp.asset.vo.req.AssetInfoPageVo;
import com.huake.erp.asset.vo.req.AssetReturnDetailReqVo;
import com.huake.erp.asset.vo.req.AssetReturnListSubmitVo;
import com.huake.erp.asset.vo.req.AssetReturnOrderBaseVo;
import com.huake.erp.asset.vo.req.AssetReturnOrderPageVo;
import com.huake.erp.asset.vo.req.AssetReturnOrderReqVo;
import com.huake.erp.asset.vo.resp.AssetInfoListResp;
import com.huake.erp.asset.vo.resp.AssetReturnDetailResp;
import com.huake.erp.asset.vo.resp.AssetReturnOrderDetailResp;
import com.huake.erp.asset.vo.resp.AssetReturnOrderListResp;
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
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 资产归还单 服务实现类
 * <p>
 * 一物一卡：一行明细恒为 1 件，编码/名称/规格取档案快照，归还数量由服务端写死，前端传什么都不入库。
 * <p>
 * 暂存不校验业务数据（产品口径）：只取号落库，资产状态、数量、重复、关联领用单口径全部留到提交再判，
 * 因为「未填完的先存下来」是本单的正常用法——行政代还时先建单、等资产回到手上才提交。
 * 代价是脏 assetId 能落库，但它只会在提交时被拦下，永远进不到审批通过后的档案回写。
 * <p>
 * 关联领用单时，明细的 receive_detail_id 由服务端按「领用单 + 资产id」回填（入参没有这一列），
 * 未关联时留空，由审核通过的回调按「最近一张未归还完的领用明细」补锚点，见
 * {@link AssetArchiveWriteBackService#returnApproved}。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Slf4j
@Service
public class AssetReturnOrderService extends ServiceImpl<AssetReturnOrderMapper, AssetReturnOrder>
        implements IService<AssetReturnOrder> {

    private static final String NAMES_SEPARATOR = ",";
    private static final Long NULL_SENTINEL_ID = 0L;
    private static final Integer RETURN_HOST_TYPE = AssetCategoryHostTypeEnum.RETURN_DETAIL.getValue();
    private static final Integer ASSET_HOST_TYPE = AssetCategoryHostTypeEnum.ASSET_INFO.getValue();
    private static final Integer RETURN_NUM_ONE = 1;
    private static final Integer WRITEBACK_NONE = 0;
    private static final List<Integer> DELETABLE_FLOW_STATES =
            Arrays.asList(PcsFlowStateEnum.NONE_COMMIT.getCode(), PcsFlowStateEnum.REJECTED.getCode());

    @Resource
    private AssetSubmitValidator assetSubmitValidator;
    @Resource
    private AssetReturnDetailMapper assetReturnDetailMapper;
    @Resource
    private AssetReceiveDetailMapper assetReceiveDetailMapper;
    @Resource
    private AssetReceiveOrderMapper assetReceiveOrderMapper;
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
     * 归还单分页
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    public BaseResult<Page<AssetReturnOrderListResp>> getOrderPage(AssetReturnOrderPageVo pageVo) {
        Page<AssetReturnOrderListResp> result = new Page<>(pageNum(pageVo), pageSize(pageVo));
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(result);
        }
        Page<AssetReturnOrderListResp> data = baseMapper.findOrderPage(result, pageVo);
        fillListRecords(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 制单人漏斗
     *
     * @param pageVo 入参
     * @return 候选制单人
     */
    public BaseResult<Page<SysUser>> funnelPrepared(AssetReturnOrderPageVo pageVo) {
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
    public BaseResult<Page<SysDept>> funnelPreparedDept(AssetReturnOrderPageVo pageVo) {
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
     * 归还人漏斗
     *
     * @param pageVo 入参
     * @return 候选归还人
     */
    public BaseResult<Page<SysUser>> funnelReturnUser(AssetReturnOrderPageVo pageVo) {
        pageVo.setReturnUserList(null);
        Page<SysUser> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        Page<SysUser> data = baseMapper.funnelReturnUser(page, pageVo);
        nullNameToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 归还部门漏斗
     *
     * @param pageVo 入参
     * @return 候选归还部门
     */
    public BaseResult<Page<SysDept>> funnelReturnDept(AssetReturnOrderPageVo pageVo) {
        pageVo.setReturnDeptList(null);
        Page<SysDept> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        Page<SysDept> data = baseMapper.funnelReturnDept(page, pageVo);
        nullDeptNameToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 接收人漏斗
     *
     * @param pageVo 入参
     * @return 候选接收人
     */
    public BaseResult<Page<SysUser>> funnelReceiver(AssetReturnOrderPageVo pageVo) {
        pageVo.setReceiverList(null);
        Page<SysUser> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        Page<SysUser> data = baseMapper.funnelReceiver(page, pageVo);
        nullNameToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 资产分类漏斗（命中明细任一分类即返回）
     *
     * @param pageVo 入参
     * @return 候选分类
     */
    public BaseResult<Page<DownListVo>> funnelCategory(AssetReturnOrderPageVo pageVo) {
        pageVo.setCategoryIdList(null);
        Page<DownListVo> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        return BaseResult.ofSuccess(baseMapper.funnelCategory(page, pageVo));
    }

    /**
     * 归还单资产放大镜（未关联领用单时用）：状态由服务端强制成「在用」，入参传什么都不作数，
     * 其余条件与档案列表同一套（数据范围与分类授权由档案侧 prepareQuery 收口）。
     * 关联了领用单的口径走 {@code selectReceiveAsset}，只出该单未归还的资产
     *
     * @param pageVo 入参
     * @return 可选资产分页
     */
    public BaseResult<Page<AssetInfoListResp>> selectAssetPage(AssetInfoPageVo pageVo) {
        pageVo.setAssetStatusList(CollUtil.toList(AssetStatusEnum.IN_USE.getValue()));
        return assetInfoService.getAssetPage(pageVo);
    }

    /**
     * 从档案列表勾选资产「发起归还」的预填：拼一张不落库的草稿，走「不关联领用单」口径
     * （一行一件在用资产，归还数量恒为 1，归还位置带出档案当前地点）。
     * <p>
     * 头表只给制单人与单据日期，归还人/接收人/归还日期一律不代填——它们是提交必填项，
     * 预填等于替用户答了必答题，未填的单子会静默通过提交校验
     *
     * @param assetIds 勾选的资产id集合
     * @return 归还单草稿（无主键、无单据编号）
     */
    public BaseResult<AssetReturnOrderDetailResp> prefillOrder(List<Long> assetIds) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> ids = requireDistinctIds(assetIds);
        requireAssetsStatus(ids, user.getOrgId(), AssetStatusEnum.IN_USE.getValue(),
                AssetErrorCode.ASSET_RETURN_ASSET_NOT_IN_USE);
        AssetReturnOrderDetailResp resp = new AssetReturnOrderDetailResp();
        resp.setBillDate(DateUtil.date());
        resp.setPreparedBy(user.getUserId());
        resp.setPreparedName(user.getRealName());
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
    private List<AssetReturnDetailResp> prefillDetails(List<Long> assetIds, SecurityUserInfo user) {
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
            AssetReturnDetailResp detail = new AssetReturnDetailResp();
            detail.setAssetId(assetId);
            detail.setAssetCode(Objects.isNull(asset) ? null : asset.getBillCode());
            detail.setAssetName(Objects.isNull(asset) ? null : asset.getAssetName());
            detail.setSpecModel(Objects.isNull(asset) ? null : asset.getSpecModel());
            detail.setReturnNum(RETURN_NUM_ONE);
            detail.setReturnPosition(Objects.isNull(mgr) ? null : mgr.getLocation());
            detail.setCheckResult(AssetCheckResultEnum.NORMAL.getValue());
            Long categoryId = firstLeafMap.get(assetId);
            detail.setCategoryId(categoryId);
            detail.setCategoryName(selfNameMap.get(categoryId));
            return detail;
        }).collect(Collectors.toList());
    }

    /**
     * 归还单详情（头 + 明细 + 明细分类快照）
     *
     * @param returnOrderId 主键
     * @return 详情
     */
    public BaseResult<AssetReturnOrderDetailResp> getOrderDetail(Long returnOrderId) {
        AssetReturnOrder order = assetDataScopeService.requireReturnOrderForRead(returnOrderId);
        AssetReturnOrderDetailResp resp = new AssetReturnOrderDetailResp();
        BeanUtil.copyProperties(order, resp);
        resp.setDetails(toDetailResp(selectDetails(CollUtil.toList(returnOrderId), order.getOrgId())));
        resp.setCreateName(mapUserNames(CollUtil.toList(order.getCreateBy())).get(order.getCreateBy()));
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 暂存归还单：取号落库，不校验业务数据（产品口径），全部校验放到提交
     *
     * @param reqVo 入参
     * @return 详情
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<AssetReturnOrderDetailResp> addOrder(AssetReturnOrderReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetReturnOrderBaseVo base = reqVo.getBase();
        Long returnOrderId = IdWorker.getId();
        AssetReturnOrder order = buildOrder(base, user);
        order.setReturnOrderId(returnOrderId);
        order.setBillCode(resolveBillCode(base.getBillCode(), returnOrderId, user, null));
        order.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        baseMapper.insert(order);
        rebuildDetails(returnOrderId, reqVo.getDetails(), order.getReceiveOrderId(), user, false);
        return getOrderDetail(returnOrderId);
    }

    /**
     * 修改归还单：审批中不可编辑，明细覆盖式重建，同样不做业务校验
     *
     * @param reqVo 入参
     * @return 修改条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> editOrder(AssetReturnOrderReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetReturnOrderBaseVo base = reqVo.getBase();
        AssetReturnOrder order = requireEditableOrder(base.getReturnOrderId(), user);
        Long returnOrderId = order.getReturnOrderId();
        AssetReturnOrder head = buildHead(base, user, order);
        int rows = baseMapper.update(head, clearableWrapper(base, returnOrderId));
        rebuildDetails(returnOrderId, reqVo.getDetails(), head.getReceiveOrderId(), user, false);
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 提交归还单：先落库（新增或修改），再按库里的行做提交校验，最后发起审批；
     * 未部署审批流直接阻断，否则框架按 autoAgreeIfNoApprove 静默通过并改写档案与领用单进度
     *
     * @param reqVo 入参（已由 SubmitGroup 校验明细 assetId）
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submitOrder(AssetReturnOrderReqVo reqVo) {
        AssetReturnOrderBaseVo base = reqVo.getBase();
        requireApprovalDeployed(base.getInstanceId());
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetReturnOrder order = BizCommonCheckUtils.isNewOrder(base.getReturnOrderId())
                ? saveForSubmit(reqVo, user)
                : updateForSubmit(reqVo, user);
        AssetReturnOrder saved = baseMapper.selectById(order.getReturnOrderId());
        validateSubmitReady(saved, selectDetails(CollUtil.toList(saved.getReturnOrderId()), saved.getOrgId()));
        startFlow(saved);
        return BaseResult.ofSuccess();
    }

    /**
     * 列表提交归还单：入参只有主键与流程 id，必填与数据完整性按库里的行判，与详情页提交共用同一套校验
     *
     * @param submitVo 入参
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> listSubmitOrder(AssetReturnListSubmitVo submitVo) {
        Long returnOrderId = Objects.isNull(submitVo) ? null : submitVo.getReturnOrderId();
        if (ObjectUtil.isEmpty(returnOrderId)) {
            throw new ServiceException(AssetErrorCode.ASSET_RETURN_ID_NOT_NULL);
        }
        requireApprovalDeployed(submitVo.getInstanceId());
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetReturnOrder order = requireEditableOrder(returnOrderId, user);
        validateSubmitReady(order, selectDetails(CollUtil.toList(returnOrderId), order.getOrgId()));
        // 发起参数取的是单据行的 instance_id，列表提交必须先把请求带进来的流程 id 落回这列，
        // 否则会用暂存时的空值发起，走到框架的 autoAgree 静默通过
        baseMapper.update(null, new LambdaUpdateWrapper<AssetReturnOrder>()
                .set(AssetReturnOrder::getInstanceId, submitVo.getInstanceId())
                .eq(AssetReturnOrder::getReturnOrderId, returnOrderId));
        order.setInstanceId(submitVo.getInstanceId());
        startFlow(order);
        return BaseResult.ofSuccess();
    }

    /**
     * 取消提交：仅审批中可取消，flow_status 由业务写回未提交（框架只在发起时写状态列）
     *
     * @param returnOrderId 主键
     * @return 取消结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancel(Long returnOrderId) {
        assetDataScopeService.requireReturnOrder(returnOrderId);
        AssetReturnOrder order = baseMapper.selectById(returnOrderId);
        if (ObjectUtil.notEqual(order.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())) {
            throw new ServiceException(AssetErrorCode.ASSET_RETURN_CANCEL_ONLY_APPROVING);
        }
        BaseResult<Object> result = processOperation.cancel(returnOrderId);
        if (!result.isSuccess()) {
            return result;
        }
        updateFlowStatus(returnOrderId, PcsFlowStateEnum.NONE_COMMIT.getCode());
        return result;
    }

    /**
     * 删除前置校验（前端点删除前先调，可删返回 ofSuccess，不可删返回阻断错误码）
     * <p>
     * 判定与 deleteOrder 完全同一套（共用 {@link #checkDeletable}），不会出现「校验放行、删除报错」的口径漂移；
     * 阻断文案只回 code + args，中英由 I18nResponseAdvice 按请求语言环境出，后端不拼字符串。
     *
     * @param returnOrderIdList 主键集合
     * @return 校验结果
     */
    public BaseResult<Object> checkDelete(List<Long> returnOrderIdList) {
        try {
            checkDeletable(returnOrderIdList);
            return BaseResult.ofSuccess();
        } catch (ServiceException e) {
            return BaseResult.ofFailWithArgs(e.getResultCode(), e.getArgs());
        }
    }

    /**
     * 删除归还单：仅未提交、审核驳回可删，物理删头 + 明细 + 明细分类关联。
     * 可删状态都在审批通过之前，writeback_flag 恒为 0，档案与领用单进度都还没被改过，故无需回滚
     * <p>
     * 前置校验接口拦不住并发（校验到删除之间别人可以把这张单提交进审批），这里保留同一套判定兜底。
     *
     * @param returnOrderIdList 主键集合
     * @return 删除条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteOrder(List<Long> returnOrderIdList) {
        List<Long> ids = checkDeletable(returnOrderIdList);
        List<AssetReturnDetail> details = selectDetails(ids, SecurityUtil.getUser().getOrgId());
        categoryRelService.removeByHost(details.stream().map(AssetReturnDetail::getReturnDetailId).toList(),
                RETURN_HOST_TYPE);
        assetReturnDetailMapper.delete(new LambdaQueryWrapper<AssetReturnDetail>()
                .in(AssetReturnDetail::getReturnOrderId, ids));
        return BaseResult.ofSuccess(baseMapper.physicalBatchDelete(ids));
    }

    /**
     * 删除阻断判定，命中即抛且整批一起拦（不做部分删除）：
     * 未勾选 → 记录不存在/越权 → 单据状态不是未提交或审核驳回
     *
     * @param returnOrderIdList 入参主键集合
     * @return 去重后的归还单id集合，供物理删除复用
     */
    private List<Long> checkDeletable(List<Long> returnOrderIdList) {
        List<Long> ids = requireDistinctIds(returnOrderIdList);
        requireDeletable(assetDataScopeService.requireReturnOrderAll(ids));
        return ids;
    }

    /**
     * 审核通过回调：先做回写，最后才把单据置为审核通过。
     * <p>
     * 顺序与采购单相反是有意的：本单的回写要改档案状态并给领用单记账，比「写一个状态列」重得多。
     * 若先置审核通过再回写，一旦回写抛错而回调链路没有外层事务，单据就停在「已通过的归还单 + 仍在用的资产」，
     * 重试时又被「已是审核通过」的幂等分支挡回来，永远修不上。回写在前，失败时单据仍是审批中，重试还能补做。
     *
     * @param returnOrderId 归还单id
     * @return 事件结果
     */
    public PcsBizEventResult approved(Long returnOrderId) {
        AssetReturnOrder order = baseMapper.selectById(returnOrderId);
        if (ObjectUtil.isNull(order)) {
            return PcsBizEventResult.fail(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        if (ObjectUtil.equal(order.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())) {
            return PcsBizEventResult.success();
        }
        assetArchiveWriteBackService.returnApproved(order,
                selectDetails(CollUtil.toList(returnOrderId), order.getOrgId()));
        updateFlowStatus(returnOrderId, PcsFlowStateEnum.AGREED.getCode());
        return PcsBizEventResult.success();
    }

    /**
     * 审核驳回回调：框架只在发起时回写状态列，终态由业务回调落
     *
     * @param returnOrderId 归还单id
     * @return 事件结果
     */
    public PcsBizEventResult rejected(Long returnOrderId) {
        return updateFlowState(returnOrderId, PcsFlowStateEnum.REJECTED);
    }

    /**
     * 审核拒绝回调
     *
     * @param returnOrderId 归还单id
     * @return 事件结果
     */
    public PcsBizEventResult refused(Long returnOrderId) {
        return updateFlowState(returnOrderId, PcsFlowStateEnum.RETURNED);
    }

    /**
     * 驳回/拒绝回调的公共段：单据已不存在直接返回失败，存在则把流程状态写为目标终态
     *
     * @param returnOrderId 归还单id
     * @param state         目标流程状态
     * @return 事件结果，单据不存在时为 94001
     */
    private PcsBizEventResult updateFlowState(Long returnOrderId, PcsFlowStateEnum state) {
        if (ObjectUtil.isEmpty(baseMapper.selectById(returnOrderId))) {
            return PcsBizEventResult.fail(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        updateFlowStatus(returnOrderId, state.getCode());
        return PcsBizEventResult.success();
    }

    /**
     * 审批流部署预检：未选流程（null/0）直接拒绝，否则框架会让单据「提交即通过」并立刻改写档案与领用单进度
     *
     * @param instanceId 前端流程选择组件回传的审批流模型 id
     */
    private void requireApprovalDeployed(Long instanceId) {
        if (!BizCommonCheckUtils.isEnableApproval(instanceId)) {
            throw new ServiceException(AssetErrorCode.ASSET_RETURN_APPROVAL_NOT_DEPLOYED);
        }
    }

    /**
     * 发起审批：状态列由框架在发起时写，终态由回调写
     *
     * @param order 归还单
     */
    private void startFlow(AssetReturnOrder order) {
        processOperation.createProcess(buildSubmitParam(order))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .addTrigger(PcsHiTriggerEnum.RETURN, this::refused)
                .setStateColumn(AssetReturnOrder::getFlowStatus)
                .start();
    }

    /**
     * 提交侧全量校验（按库里的行判，不看请求体）：头表单据日期/制单人/归还人/归还日期/接收人非空 →
     * 至少一行明细 → 逐行资产非空、归还数量恒为 1 → 同单资产不重复 → 资产仍在用（暂存到提交之间可能已被别的单归还）→
     * 关联了领用单时逐行比对「该单未归还明细」→ 全单分类并集必须在授权可见集内
     *
     * @param order 待校验的头行
     * @param rows  该单的明细行
     */
    private void validateSubmitReady(AssetReturnOrder order, List<AssetReturnDetail> rows) {
        if (ObjectUtil.isNull(order.getBillDate())) {
            throw new ServiceException(AssetErrorCode.ASSET_RETURN_HEAD_REQUIRED,
                    assetSubmitValidator.columnName(Column.BILL_DATE));
        }
        if (ObjectUtil.isEmpty(order.getPreparedBy())) {
            throw new ServiceException(AssetErrorCode.ASSET_RETURN_HEAD_REQUIRED,
                    assetSubmitValidator.columnName(Column.PREPARED));
        }
        if (ObjectUtil.isEmpty(order.getReturnUserId())) {
            throw new ServiceException(AssetErrorCode.ASSET_RETURN_HEAD_REQUIRED,
                    assetSubmitValidator.columnName(Column.RETURN_USER));
        }
        if (ObjectUtil.isNull(order.getReturnDate())) {
            throw new ServiceException(AssetErrorCode.ASSET_RETURN_HEAD_REQUIRED,
                    assetSubmitValidator.columnName(Column.RETURN_DATE));
        }
        if (ObjectUtil.isEmpty(order.getReceiverId())) {
            throw new ServiceException(AssetErrorCode.ASSET_RETURN_HEAD_REQUIRED,
                    assetSubmitValidator.columnName(Column.RECEIVER));
        }
        if (CollUtil.isEmpty(rows)) {
            throw new ServiceException(AssetErrorCode.ASSET_RETURN_DETAIL_EMPTY);
        }
        int rowNo = 0;
        Set<Long> assetIds = new LinkedHashSet<>();
        for (AssetReturnDetail row : rows) {
            rowNo++;
            if (ObjectUtil.isEmpty(row.getAssetId())) {
                throw new ServiceException(AssetErrorCode.ASSET_RETURN_ROW_REQUIRED, rowNo,
                        assetSubmitValidator.columnName(Column.ASSET_NAME));
            }
            if (ObjectUtil.notEqual(row.getReturnNum(), RETURN_NUM_ONE)) {
                throw new ServiceException(AssetErrorCode.ASSET_RETURN_ROW_NUM_INVALID, rowNo);
            }
            if (!assetIds.add(row.getAssetId())) {
                throw new ServiceException(AssetErrorCode.ASSET_RETURN_ASSET_REPEAT);
            }
        }
        requireAssetsStatus(assetIds, order.getOrgId(), AssetStatusEnum.IN_USE.getValue(),
                AssetErrorCode.ASSET_RETURN_ASSET_NOT_IN_USE);
        if (ObjectUtil.isNotEmpty(order.getReceiveOrderId())) {
            validateLinkedRows(order, rows);
        }
        assetSubmitValidator.requireCategoriesAuthorized(
                rows.stream().map(AssetReturnDetail::getReturnDetailId).toList(), RETURN_HOST_TYPE);
    }

    /**
     * 关联领用单口径的提交校验：源单必须是本组织、审核通过的领用单（94131），
     * 且每行资产都还在该单的未归还明细里（94133）、未归还数量够这次还（94132）。
     * <p>
     * 这里只做「按库里的现状能不能还」的判断，真正把 returned_num 加上是审批通过时的那条条件更新——
     * 两张归还单关联同一张领用单时，两边提交校验都能通过，最终由累加的那道守卫决定谁成功
     *
     * @param order 归还单
     * @param rows  该单的明细行
     */
    private void validateLinkedRows(AssetReturnOrder order, List<AssetReturnDetail> rows) {
        AssetReceiveOrder source = assetReceiveOrderMapper.selectOne(new LambdaQueryWrapper<AssetReceiveOrder>()
                .eq(AssetReceiveOrder::getReceiveOrderId, order.getReceiveOrderId())
                .eq(AssetReceiveOrder::getOrgId, order.getOrgId()));
        if (ObjectUtil.isNull(source)
                || ObjectUtil.notEqual(source.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())) {
            throw new ServiceException(AssetErrorCode.ASSET_RETURN_SOURCE_NOT_APPROVED);
        }
        Map<Long, AssetReceiveDetail> unreturnedMap = mapUnreturnedByAsset(order.getReceiveOrderId(), order.getOrgId());
        int rowNo = 0;
        for (AssetReturnDetail row : rows) {
            rowNo++;
            AssetReceiveDetail anchor = unreturnedMap.get(row.getAssetId());
            if (ObjectUtil.isNull(anchor)) {
                throw new ServiceException(AssetErrorCode.ASSET_RETURN_ASSET_NOT_IN_SOURCE, rowNo);
            }
            int unreturned = ObjectUtil.defaultIfNull(anchor.getReceiveNum(), NumberConstants.ZERO)
                    - ObjectUtil.defaultIfNull(anchor.getReturnedNum(), NumberConstants.ZERO);
            if (unreturned < ObjectUtil.defaultIfNull(row.getReturnNum(), RETURN_NUM_ONE)) {
                throw new ServiceException(AssetErrorCode.ASSET_RETURN_NUM_OVER);
            }
        }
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
     * 提交的新增分支：落明细再插头，流程状态交给审批回调写
     *
     * @param reqVo 入参
     * @param user  登录人
     * @return 落库后的头实体
     */
    private AssetReturnOrder saveForSubmit(AssetReturnOrderReqVo reqVo, SecurityUserInfo user) {
        AssetReturnOrderBaseVo base = reqVo.getBase();
        Long returnOrderId = IdWorker.getId();
        AssetReturnOrder order = buildOrder(base, user);
        order.setReturnOrderId(returnOrderId);
        order.setBillCode(resolveBillCode(base.getBillCode(), returnOrderId, user, null));
        order.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        baseMapper.insert(order);
        rebuildDetails(returnOrderId, reqVo.getDetails(), order.getReceiveOrderId(), user, true);
        return order;
    }

    /**
     * 提交的修改分支：复用可编辑校验，头表按可清空列更新（不重置流程状态），返回本次组装的头实体供审批取单号
     *
     * @param reqVo 入参
     * @param user  登录人
     * @return 头实体
     */
    private AssetReturnOrder updateForSubmit(AssetReturnOrderReqVo reqVo, SecurityUserInfo user) {
        AssetReturnOrderBaseVo base = reqVo.getBase();
        AssetReturnOrder order = requireEditableOrder(base.getReturnOrderId(), user);
        AssetReturnOrder head = buildHead(base, user, order);
        baseMapper.update(head, clearableWrapper(base, order.getReturnOrderId()));
        rebuildDetails(order.getReturnOrderId(), reqVo.getDetails(), head.getReceiveOrderId(), user, true);
        return head;
    }

    /**
     * 取可编辑单据并校验：主键为空抛 94120，取数走权限闸门（无权或单据不存在抛 94003），
     * 流程状态不在可重新提交集合（4 未提交、2 审批驳回、7 审批拒绝）抛 94121
     *
     * @param returnOrderId 归还单id
     * @param user          登录人
     * @return 可编辑的单据
     */
    private AssetReturnOrder requireEditableOrder(Long returnOrderId, SecurityUserInfo user) {
        if (ObjectUtil.isEmpty(returnOrderId)) {
            throw new ServiceException(AssetErrorCode.ASSET_RETURN_ID_NOT_NULL);
        }
        AssetReturnOrder order = assetDataScopeService.requireReturnOrder(returnOrderId);
        if (!Boolean.TRUE.equals(PcsFlowStateEnum.canResubmit(order.getFlowStatus()))) {
            throw new ServiceException(AssetErrorCode.ASSET_RETURN_STATUS_CANNOT_EDIT);
        }
        return order;
    }

    /**
     * 明细覆盖式重建：先清旧行的分类关联再删旧行（rel 表无级联，留孤儿行会让分类删除校验误判被引用）。
     * 不校验数据（暂存口径），所以 assetId 为空的整行直接丢掉——空行落库只会让列表出现「没有资产的归还明细」，
     * 提交时又报第 N 行资产名称为空，行号还会和前端界面对不上。
     * 关联领用单时按「领用单 + 资产id」回填 receive_detail_id，取不到就留空，由提交校验报 94133
     *
     * @param returnOrderId 归还单id
     * @param rows          明细入参
     * @param receiveOrderId 关联领用单id（可为空）
     * @param user          登录人
     * @param checkCategory 是否校「分类必须命中档案挂载的本级」：提交链路 true，暂存链路 false
     */
    private void rebuildDetails(Long returnOrderId, List<AssetReturnDetailReqVo> rows, Long receiveOrderId,
                                SecurityUserInfo user, boolean checkCategory) {
        List<AssetReturnDetail> oldRows = selectDetails(CollUtil.toList(returnOrderId), user.getOrgId());
        if (CollUtil.isNotEmpty(oldRows)) {
            categoryRelService.removeByHost(oldRows.stream().map(AssetReturnDetail::getReturnDetailId).toList(),
                    RETURN_HOST_TYPE);
            assetReturnDetailMapper.delete(new LambdaQueryWrapper<AssetReturnDetail>()
                    .eq(AssetReturnDetail::getReturnOrderId, returnOrderId));
        }
        List<AssetReturnDetailReqVo> validRows = CollUtil.emptyIfNull(rows).stream()
                .filter(row -> ObjectUtil.isNotEmpty(row.getAssetId())).toList();
        if (CollUtil.isEmpty(validRows)) {
            return;
        }
        Set<Long> assetIds = validRows.stream().map(AssetReturnDetailReqVo::getAssetId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, AssetInfo> assetMap = mapArchives(assetIds, user.getOrgId());
        Map<Long, AssetInfoMgr> mgrMap = mapArchiveMgr(assetIds, user.getOrgId());
        Map<Long, AssetReceiveDetail> unreturnedMap = ObjectUtil.isEmpty(receiveOrderId) ? MapUtil.newHashMap()
                : mapUnreturnedByAsset(receiveOrderId, user.getOrgId());
        // 明细分类取前端单值（未传回退档案首个末级分类）；本级归属只在提交链路拦，与「暂存不校验业务数据」既有口径一致
        Map<Long, List<Long>> assetCategoryMap = categoryRelService.mapCategoryIdsByHost(assetIds, ASSET_HOST_TYPE,
                user.getOrgId());
        Map<Long, Long> firstLeafMap = assetCategoryService.mapFirstLeafCategory(assetCategoryMap);
        List<AssetReturnDetail> details = new ArrayList<>(validRows.size());
        Map<Long, List<Long>> categoryByDetail = new HashMap<>(validRows.size());
        // 行号按入参原始下标数，跳过的空行也占号——报出去的行号才是前端表格里的那一行
        int rowNo = 0;
        for (AssetReturnDetailReqVo row : rows) {
            rowNo++;
            if (ObjectUtil.isEmpty(row.getAssetId())) {
                continue;
            }
            AssetReceiveDetail anchor = unreturnedMap.get(row.getAssetId());
            AssetReturnDetail detail = buildDetail(returnOrderId, row, assetMap.get(row.getAssetId()),
                    mgrMap.get(row.getAssetId()), Objects.isNull(anchor) ? null : anchor.getReceiveDetailId(), user);
            details.add(detail);
            Long categoryId = assetSubmitValidator.resolveDetailCategoryId(row.getCategoryId(),
                    assetCategoryMap.get(row.getAssetId()), firstLeafMap.get(row.getAssetId()), rowNo, checkCategory);
            if (ObjectUtil.isNotEmpty(categoryId)) {
                categoryByDetail.put(detail.getReturnDetailId(), CollUtil.toList(categoryId));
            }
        }
        assetReturnDetailMapper.insertBatchSomeColumn(details);
        categoryRelService.saveRelBatch(categoryByDetail, RETURN_HOST_TYPE, user.getOrgId(), user.getTenantId());
    }

    /**
     * 单行明细装配：编码/名称取档案快照，归还数量恒为 1，归还位置入参优先（档案当前地点带出后允许改），
     * 验收结果未填按正常。主键在此赋雪花id，不能等 MP 插入时回填——调用方在 insertBatchSomeColumn 之前就要拿它建分类关联映射
     *
     * @param returnOrderId   归还单id
     * @param row             明细入参
     * @param asset           档案主表行
     * @param mgr             档案管理信息行
     * @param receiveDetailId 关联的领用明细id（未关联口径为 null）
     * @param user            登录人
     * @return 待落库明细（已赋雪花id）
     */
    private AssetReturnDetail buildDetail(Long returnOrderId, AssetReturnDetailReqVo row, AssetInfo asset,
                                          AssetInfoMgr mgr, Long receiveDetailId, SecurityUserInfo user) {
        AssetReturnDetail detail = new AssetReturnDetail();
        detail.setReturnDetailId(IdWorker.getId());
        detail.setReturnOrderId(returnOrderId);
        detail.setReceiveDetailId(receiveDetailId);
        detail.setAssetId(row.getAssetId());
        detail.setAssetCode(Objects.isNull(asset) ? null : asset.getBillCode());
        detail.setAssetName(Objects.isNull(asset) ? null : asset.getAssetName());
        detail.setSpecModel(Objects.isNull(asset) ? null : asset.getSpecModel());
        detail.setReturnNum(RETURN_NUM_ONE);
        detail.setReturnPosition(blankToEmpty(defaultText(row.getReturnPosition(),
                Objects.isNull(mgr) ? null : mgr.getLocation())));
        detail.setCheckResult(ObjectUtil.defaultIfNull(row.getCheckResult(), AssetCheckResultEnum.NORMAL.getValue()));
        detail.setWritebackFlag(WRITEBACK_NONE);
        detail.setOrgId(user.getOrgId());
        detail.setTenantId(user.getTenantId());
        return detail;
    }

    /**
     * 头表赋值：文本按空串落库（MP 默认更新策略跳过 null，置 null 会让前端清空无效），
     * 制单人缺省取当前登录人。归还日期不兜当天——它是提交必填项，后端代填会让「未填归还日期」
     * 这种单子静默通过提交校验。关联领用单的单号在此按库里的源单快照，入参只给 id
     *
     * @param base 头表入参
     * @param user 登录人
     * @return 仅含入参字段的头实体
     */
    private AssetReturnOrder buildOrder(AssetReturnOrderBaseVo base, SecurityUserInfo user) {
        AssetReturnOrder order = new AssetReturnOrder();
        // 单据日期只在新增落库时兜当天：asset_return_order.bill_date 是 NOT NULL，
        // 暂存不校必填，留空会直接撞非空约束；编辑走 buildHead，会把库里的原值摆回来
        order.setBillDate(ObjectUtil.defaultIfNull(base.getBillDate(), DateUtil.date()));
        order.setPreparedBy(ObjectUtil.defaultIfNull(base.getPreparedBy(), user.getUserId()));
        order.setPreparedName(blankToEmpty(defaultText(base.getPreparedName(), user.getRealName())));
        order.setPreparedDeptId(base.getPreparedDeptId());
        order.setPreparedDeptName(blankToEmpty(base.getPreparedDeptName()));
        order.setReturnUserId(base.getReturnUserId());
        order.setReturnUserName(blankToEmpty(base.getReturnUserName()));
        order.setReturnDeptId(base.getReturnDeptId());
        order.setReturnDeptName(blankToEmpty(base.getReturnDeptName()));
        order.setReturnDate(base.getReturnDate());
        order.setReceiverId(base.getReceiverId());
        order.setReceiverName(blankToEmpty(base.getReceiverName()));
        order.setReceiveOrderId(base.getReceiveOrderId());
        order.setReceiveOrderCode(resolveReceiveOrderCode(base.getReceiveOrderId(), user.getOrgId()));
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
    private AssetReturnOrder buildHead(AssetReturnOrderBaseVo base, SecurityUserInfo user, AssetReturnOrder existing) {
        AssetReturnOrder head = buildOrder(base, user);
        head.setReturnOrderId(existing.getReturnOrderId());
        head.setBillDate(ObjectUtil.defaultIfNull(existing.getBillDate(), DateUtil.date()));
        String custom = CharSequenceUtil.trim(base.getBillCode());
        head.setBillCode(CharSequenceUtil.isEmpty(custom)
                ? existing.getBillCode()
                : resolveBillCode(custom, existing.getReturnOrderId(), user, existing.getBillCode()));
        return head;
    }

    /**
     * 关联领用单的单号快照：按 id + 组织查库取，入参带来的任何「单号文本」都不作数。
     * 查不到就返回空串（暂存不校验关联口径），提交时由 94131 拦下
     *
     * @param receiveOrderId 关联领用单id，可为空
     * @param orgId          登录人组织
     * @return 领用单号，未关联或查不到时为空串
     */
    private String resolveReceiveOrderCode(Long receiveOrderId, Long orgId) {
        if (ObjectUtil.isEmpty(receiveOrderId)) {
            return CharSequenceUtil.EMPTY;
        }
        AssetReceiveOrder source = assetReceiveOrderMapper.selectOne(new LambdaQueryWrapper<AssetReceiveOrder>()
                .select(AssetReceiveOrder::getBillCode)
                .eq(AssetReceiveOrder::getReceiveOrderId, receiveOrderId)
                .eq(AssetReceiveOrder::getOrgId, orgId));
        return Objects.isNull(source) ? CharSequenceUtil.EMPTY : blankToEmpty(source.getBillCode());
    }

    /**
     * 领用单下未归还明细，按资产id 建索引：一物一卡且同单资产不重复（94105），故 asset_id 可当唯一键
     *
     * @param receiveOrderId 领用单id
     * @param orgId          组织id
     * @return 资产id -> 领用明细
     */
    private Map<Long, AssetReceiveDetail> mapUnreturnedByAsset(Long receiveOrderId, Long orgId) {
        return assetReceiveDetailMapper.selectUnreturnedByReceiveOrder(receiveOrderId, orgId).stream()
                .collect(Collectors.toMap(AssetReceiveDetail::getAssetId, Function.identity(), (first, second) -> first));
    }

    /**
     * 更新条件：MP 默认更新策略会跳过 null 字段，可清空的单选/日期列必须显式置 NULL，
     * 否则「先填后清」在前端表现为清空无效。单据日期不参与（见 {@link #buildHead}）且本列 NOT NULL。
     * 关联领用单可以取消关联，所以它的 id 与单号也在一起清空
     *
     * @param base          头表入参
     * @param returnOrderId 主键
     * @return 更新包装器
     */
    private LambdaUpdateWrapper<AssetReturnOrder> clearableWrapper(AssetReturnOrderBaseVo base, Long returnOrderId) {
        LambdaUpdateWrapper<AssetReturnOrder> wrapper = new LambdaUpdateWrapper<AssetReturnOrder>()
                .eq(AssetReturnOrder::getReturnOrderId, returnOrderId)
                .set(Objects.isNull(base.getReturnUserId()), AssetReturnOrder::getReturnUserId, null)
                .set(Objects.isNull(base.getReturnDeptId()), AssetReturnOrder::getReturnDeptId, null)
                .set(Objects.isNull(base.getReturnDate()), AssetReturnOrder::getReturnDate, null)
                .set(Objects.isNull(base.getReceiverId()), AssetReturnOrder::getReceiverId, null);
        if (Objects.isNull(base.getReceiveOrderId())) {
            wrapper.set(AssetReturnOrder::getReceiveOrderId, null)
                    .set(AssetReturnOrder::getReceiveOrderCode, null);
        }
        return wrapper;
    }

    /**
     * 按主键回写流程状态，同时手工刷新更新人/更新时间（wrapper 的 set 不走字段自动填充）
     *
     * @param returnOrderId 归还单id
     * @param flowStatus    目标流程状态
     */
    private void updateFlowStatus(Long returnOrderId, Integer flowStatus) {
        update(new LambdaUpdateWrapper<AssetReturnOrder>()
                .set(AssetReturnOrder::getFlowStatus, flowStatus)
                .set(AssetReturnOrder::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(AssetReturnOrder::getUpdateTime, new Date())
                .eq(AssetReturnOrder::getReturnOrderId, returnOrderId));
    }

    /**
     * 组装发起审批的入参：流程模型id、单据主键与单号、制单人/制单部门、制单日期、单据类型，整单实体作为业务表单数据
     *
     * @param order 归还单
     * @return 流程提交参数
     */
    private PcsSubmitParam buildSubmitParam(AssetReturnOrder order) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(order.getInstanceId());
        param.setFormId(order.getReturnOrderId());
        param.setFormCode(order.getBillCode());
        param.setPreparedBy(order.getPreparedBy());
        param.setPreparedName(order.getPreparedName());
        param.setDeptId(order.getPreparedDeptId());
        param.setDeptName(order.getPreparedDeptName());
        param.setBillDate(order.getBillDate());
        param.setBillType(BizSourceBillTypeEnum.ASSET_RETURN_ORDER.getValue());
        param.setBizFormData(order);
        return param;
    }

    /**
     * 删除资格校验：任一单据的流程状态不在可删集合（4 未提交、2 审批驳回）内即抛 94122，整批拒绝
     *
     * @param orders 已通过权限校验的待删单据
     */
    private void requireDeletable(List<AssetReturnOrder> orders) {
        boolean blocked = orders.stream().anyMatch(order -> !DELETABLE_FLOW_STATES.contains(order.getFlowStatus()));
        if (blocked) {
            throw new ServiceException(AssetErrorCode.ASSET_RETURN_STATUS_CANNOT_DELETE);
        }
    }

    /**
     * 按单据取明细，org 由调用方给：审批回调链路里登录人是审批人，不能按登录人组织取
     *
     * @param returnOrderIds 归还单id集合，空入参返回空列表
     * @param orgId          单据所属组织
     * @return 明细列表
     */
    private List<AssetReturnDetail> selectDetails(Collection<Long> returnOrderIds, Long orgId) {
        if (CollUtil.isEmpty(returnOrderIds)) {
            return new ArrayList<>();
        }
        return assetReturnDetailMapper.selectList(new LambdaQueryWrapper<AssetReturnDetail>()
                .in(AssetReturnDetail::getReturnOrderId, returnOrderIds)
                .eq(AssetReturnDetail::getOrgId, orgId));
    }

    /**
     * 档案主表批量取回（编码/名称/规格快照来源）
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
     * 档案管理信息批量取回（归还位置快照与资产状态校验来源）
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
     * 角色数据范围由 Mapper 方法上的 @AccessControl 注入，排序由 XML 的 returnOrderBy 片段决定，均不在此处；
     * 放大镜专用列 selectReceiveOrderId 不参与列表筛选，这里也不清它（清了明细放大镜就取不到关联单）
     *
     * @param pageVo 入参（原地写入后端注入字段）
     * @return false 表示条件已确定查不到数据，调用方直接返回空结果
     */
    private boolean prepareQuery(AssetReturnOrderPageVo pageVo) {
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
    private void fillListRecords(List<AssetReturnOrderListResp> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> orderIds = records.stream().map(AssetReturnOrderListResp::getReturnOrderId).toList();
        Map<Long, List<String>> nameMap = mapDetailAssetNames(orderIds);
        Map<Long, String> userNameMap = mapUserNames(records.stream()
                .map(AssetReturnOrderListResp::getCreateBy).collect(Collectors.toSet()));
        for (AssetReturnOrderListResp record : records) {
            record.setAssetNames(String.join(NAMES_SEPARATOR,
                    nameMap.getOrDefault(record.getReturnOrderId(), new ArrayList<>())));
            record.setCreateName(userNameMap.get(record.getCreateBy()));
        }
    }

    /**
     * 整页明细一次取回，按归还单分组资产名称，保留查询结果顺序及重名
     *
     * @param orderIds 本页归还单id
     * @return 归还单id -> 资产名称集合
     */
    private Map<Long, List<String>> mapDetailAssetNames(List<Long> orderIds) {
        if (CollUtil.isEmpty(orderIds)) {
            return MapUtil.newHashMap();
        }
        List<AssetReturnDetail> details = assetReturnDetailMapper.selectList(new LambdaQueryWrapper<AssetReturnDetail>()
                .select(AssetReturnDetail::getReturnOrderId, AssetReturnDetail::getAssetName)
                .in(AssetReturnDetail::getReturnOrderId, orderIds)
                .eq(AssetReturnDetail::getOrgId, SecurityUtil.getUser().getOrgId()));
        return details.stream().collect(Collectors.groupingBy(AssetReturnDetail::getReturnOrderId,
                Collectors.mapping(detail -> CharSequenceUtil.emptyIfNull(detail.getAssetName()),
                        Collectors.toList())));
    }

    /**
     * 明细实体转响应，并批量补分类id与分类全路径名（明细分类是前端选定值，缺省取档案首个末级分类，来源见 rebuildDetails）
     *
     * @param details 明细实体
     * @return 明细响应列表
     */
    private List<AssetReturnDetailResp> toDetailResp(List<AssetReturnDetail> details) {
        if (CollUtil.isEmpty(details)) {
            return new ArrayList<>();
        }
        List<AssetReturnDetailResp> records = details.stream().map(detail -> {
            AssetReturnDetailResp resp = new AssetReturnDetailResp();
            BeanUtil.copyProperties(detail, resp);
            return resp;
        }).collect(Collectors.toList());
        List<Long> detailIds = records.stream().map(AssetReturnDetailResp::getReturnDetailId).toList();
        Map<Long, List<Long>> hostCategoryMap = categoryRelService.mapCategoryIdsByHost(detailIds, RETURN_HOST_TYPE);
        Map<Long, String> selfNameMap = assetCategoryService.mapCategorySelfNames(hostCategoryMap.values().stream()
                .flatMap(Collection::stream).filter(Objects::nonNull).collect(Collectors.toSet()));
        for (AssetReturnDetailResp record : records) {
            Long categoryId = firstCategoryOf(hostCategoryMap.get(record.getReturnDetailId()));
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
    private long pageNum(AssetReturnOrderPageVo pageVo) {
        return ObjectUtil.defaultIfNull(pageVo.getPageNum(), CommonConstants.DEFAULT_PAGE_NUM).longValue();
    }

    /**
     * 分页参数：缺省每页 10 条
     *
     * @param pageVo 入参
     * @return 每页条数
     */
    private long pageSize(AssetReturnOrderPageVo pageVo) {
        return ObjectUtil.defaultIfNull(pageVo.getPageSize(), CommonConstants.DEFAULT_PAGE_SIZE).longValue();
    }

    /**
     * 漏斗候选值分页参数：入参与列表同一套，缺省第 1 页 10 条（条数由前端控制）
     *
     * @param pageVo 入参
     * @param <T>    候选值类型
     * @return 分页对象
     */
    private <T> Page<T> funnelPage(AssetReturnOrderPageVo pageVo) {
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
                SysRuleBillCodeEnum.ASSET_RETURN_ORDER,
                BizSourceBillTypeEnum.ASSET_RETURN_ORDER,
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
     * 文本空白时取兜底值（制单人姓名未填则取登录人姓名、归还位置未填则取档案当前存放地点）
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
