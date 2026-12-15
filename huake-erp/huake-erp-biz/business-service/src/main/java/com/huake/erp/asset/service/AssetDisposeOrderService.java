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
import com.huake.erp.asset.dao.AssetDisposeDetailMapper;
import com.huake.erp.asset.dao.AssetDisposeOrderMapper;
import com.huake.erp.asset.dao.AssetInfoFinanceMapper;
import com.huake.erp.asset.dao.AssetInfoMapper;
import com.huake.erp.asset.dao.AssetInfoMgrMapper;
import com.huake.erp.asset.entity.AssetDisposeDetail;
import com.huake.erp.asset.entity.AssetDisposeOrder;
import com.huake.erp.asset.entity.AssetInfo;
import com.huake.erp.asset.entity.AssetInfoFinance;
import com.huake.erp.asset.entity.AssetInfoMgr;
import com.huake.erp.asset.enums.AssetCategoryHostTypeEnum;
import com.huake.erp.asset.enums.AssetDisposeMethodEnum;
import com.huake.erp.asset.enums.AssetDisposeReasonEnum;
import com.huake.erp.asset.enums.AssetSettleStatusEnum;
import com.huake.erp.asset.enums.AssetStatusEnum;
import com.huake.erp.asset.service.AssetSubmitValidator.Column;
import com.huake.erp.asset.vo.req.AssetDisposeDetailReqVo;
import com.huake.erp.asset.vo.req.AssetDisposeListSubmitVo;
import com.huake.erp.asset.vo.req.AssetDisposeOrderBaseVo;
import com.huake.erp.asset.vo.req.AssetDisposeOrderPageVo;
import com.huake.erp.asset.vo.req.AssetDisposeOrderReqVo;
import com.huake.erp.asset.vo.req.AssetInfoPageVo;
import com.huake.erp.asset.vo.resp.AssetDisposeDetailResp;
import com.huake.erp.asset.vo.resp.AssetDisposeOrderDetailResp;
import com.huake.erp.asset.vo.resp.AssetDisposeOrderListResp;
import com.huake.erp.asset.vo.resp.AssetInfoListResp;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.dao.FmsOtherReceiptMapper;
import com.huake.erp.fms.dao.FmsOtherReceiptParticularsMapper;
import com.huake.erp.fms.entity.FmsOtherReceiptBase;
import com.huake.erp.fms.entity.FmsOtherReceiptParticulars;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptDetailRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.AuxiliaryConstants;
import com.huake.erp.model.base.constants.BaseDataTypeConstants;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.AssetErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.enums.SupportCurrencyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysAuxiliaryReqVo;
import com.huake.erp.model.system.vo.resp.SysAuxiliaryPageVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 资产处置单 服务实现类
 * <p>
 * 一物一卡：一行明细一件资产；编码/名称/规格/地点取档案快照，原值/净值/残值取档案财务子表，
 * 头表处置总额由明细求和（服务端重算，不信前端传值）。损益额按前端传值落库，服务端不重算。
 * <p>
 * 处置审批本身只把资产改成「已处置」，不写财务。收款是另一条链路：
 * 本单的「生成其他收款单」只组装新增页预填数据（{@link #buildReceiptPageData}），单据由人在其他收款单新增页
 * 确认后走 FMS 侧的保存/提交落库，收款单审批通过后再回来按全量重算本单的已收金额与收款状态
 * （{@link #syncReceivedAmounts}）——重算而不是累加，取消提交、驳回、重复回调都不会把金额算漂。
 * <p>
 * 未提交的收款单金额还没生效，所以同一张处置单同时只允许存在一张未生效的收款单：打开新增页时先挡一次（94157），
 * 提交时再挡一次（排除本单），否则连点两次、或从收款单新增页手工补一张，会得到两张都覆盖同一剩余金额的收款单，
 * 两张都审批通过后已收金额就超了处置金额。这条约束靠 {@link com.huake.erp.asset.util.AssetDisposeReceiptLockUtil}
 * 按处置单串行：数据库的普通读用的是事务第一次读时建立的快照，光靠读挡不住并发提交。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Slf4j
@Service
@FileObjTypeData(objType = FileObjTypeEnum.ASSET_DISPOSE_FILE)
public class AssetDisposeOrderService extends ServiceImpl<AssetDisposeOrderMapper, AssetDisposeOrder>
        implements IService<AssetDisposeOrder>, IFileObjService {

    private static final String NAMES_SEPARATOR = ",";
    /**
     * 处置收款明细默认的费用项目名（辅助资料-费用项目里的内置数据）
     */
    private static final String DISPOSE_INCOME_ITEM_NAME = "资产处置收入";
    private static final Long NULL_SENTINEL_ID = 0L;
    private static final Integer DISPOSE_HOST_TYPE = AssetCategoryHostTypeEnum.DISPOSE_DETAIL.getValue();
    private static final Integer ASSET_HOST_TYPE = AssetCategoryHostTypeEnum.ASSET_INFO.getValue();
    private static final Integer DISPOSE_FILE_OBJ_TYPE = FileObjTypeEnum.ASSET_DISPOSE_FILE.getObjType();
    private static final List<Integer> DELETABLE_FLOW_STATES =
            Arrays.asList(PcsFlowStateEnum.NONE_COMMIT.getCode(), PcsFlowStateEnum.REJECTED.getCode());
    /**
     * 「占用中」的其他收款单流程状态：未提交/审批中/驳回/审批拒绝。这几类单据的钱还没收进来（没回写已收金额），
     * 但已经预定了处置单的剩余可收金额，所以既不能再生成一张，也不算收款完成
     */
    private static final List<Integer> OPEN_RECEIPT_FLOW_STATES =
            Arrays.asList(PcsFlowStateEnum.NONE_COMMIT.getCode(), PcsFlowStateEnum.PENDING.getCode(),
                    PcsFlowStateEnum.REJECTED.getCode(), PcsFlowStateEnum.RETURNED.getCode());

    @Resource
    private AssetSubmitValidator assetSubmitValidator;
    @Resource
    private AssetDisposeDetailMapper assetDisposeDetailMapper;
    @Resource
    private AssetInfoMapper assetInfoMapper;
    @Resource
    private AssetInfoMgrMapper assetInfoMgrMapper;
    @Resource
    private AssetInfoFinanceMapper assetInfoFinanceMapper;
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
    private FmsOtherReceiptMapper fmsOtherReceiptMapper;
    @Resource
    private FmsOtherReceiptParticularsMapper fmsOtherReceiptParticularsMapper;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private SysBaseDataService sysBaseDataService;
    @Resource
    private SysAuxiliaryService sysAuxiliaryService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private ProcessOperation processOperation;

    /**
     * 处置单分页
     *
     * @param pageVo 入参
     * @return 分页数据
     */
    public BaseResult<Page<AssetDisposeOrderListResp>> getOrderPage(AssetDisposeOrderPageVo pageVo) {
        Page<AssetDisposeOrderListResp> result = new Page<>(pageNum(pageVo), pageSize(pageVo));
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(result);
        }
        Page<AssetDisposeOrderListResp> data = baseMapper.findOrderPage(result, pageVo);
        fillListRecords(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 制单人漏斗
     *
     * @param pageVo 入参
     * @return 候选制单人
     */
    public BaseResult<Page<SysUser>> funnelPrepared(AssetDisposeOrderPageVo pageVo) {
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
    public BaseResult<Page<SysDept>> funnelPreparedDept(AssetDisposeOrderPageVo pageVo) {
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
     * 执行人漏斗
     *
     * @param pageVo 入参
     * @return 候选执行人
     */
    public BaseResult<Page<SysUser>> funnelExecUser(AssetDisposeOrderPageVo pageVo) {
        pageVo.setExecUserList(null);
        Page<SysUser> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        Page<SysUser> data = baseMapper.funnelExecUser(page, pageVo);
        nullNameToI18n(data.getRecords());
        return BaseResult.ofSuccess(data);
    }

    /**
     * 资产分类漏斗（命中明细任一分类即返回）
     *
     * @param pageVo 入参
     * @return 候选分类
     */
    public BaseResult<Page<DownListVo>> funnelCategory(AssetDisposeOrderPageVo pageVo) {
        pageVo.setCategoryIdList(null);
        Page<DownListVo> page = funnelPage(pageVo);
        if (!prepareQuery(pageVo)) {
            return BaseResult.ofSuccess(page);
        }
        return BaseResult.ofSuccess(baseMapper.funnelCategory(page, pageVo));
    }

    /**
     * 处置单资产放大镜：状态由服务端强制成「在库」，入参传什么都不作数，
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
     * 从档案列表勾选资产「发起处置」的预填：拼一张不落库的草稿，一行一件在库资产，
     * 编码/名称/规格/地点取档案快照，原值/净值/残值取档案财务子表
     * <p>
     * 处置金额、处置方式与原因、处置日期、执行人都不代填——处置金额是这单的核心事实，必须由人报价；
     * 其余是提交必填项，预填等于替用户答了必答题
     *
     * @param assetIds 勾选的资产id集合
     * @return 处置单草稿（无主键、无单据编号）
     */
    public BaseResult<AssetDisposeOrderDetailResp> prefillOrder(List<Long> assetIds) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> ids = requireDistinctIds(assetIds);
        requireAssetsStatus(ids, user.getOrgId(), AssetStatusEnum.IN_STOCK.getValue(),
                AssetErrorCode.ASSET_DISPOSE_ASSET_NOT_IN_STOCK);
        AssetDisposeOrderDetailResp resp = new AssetDisposeOrderDetailResp();
        resp.setBillDate(DateUtil.date());
        resp.setPreparedBy(user.getUserId());
        resp.setPreparedName(user.getRealName());
        resp.setSettleStatus(AssetSettleStatusEnum.NONE.getValue());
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
    private List<AssetDisposeDetailResp> prefillDetails(List<Long> assetIds, SecurityUserInfo user) {
        Map<Long, AssetInfo> assetMap = mapArchives(assetIds, user.getOrgId());
        Map<Long, AssetInfoMgr> mgrMap = mapArchiveMgr(assetIds, user.getOrgId());
        Map<Long, AssetInfoFinance> financeMap = mapArchiveFinance(assetIds, user.getOrgId());
        Map<Long, List<Long>> hostCategoryMap = categoryRelService.mapCategoryIdsByHost(assetIds, ASSET_HOST_TYPE,
                user.getOrgId());
        // 预填的分类即明细的默认值：档案首个末级分类，与保存时未传分类的回退同一口径
        Map<Long, Long> firstLeafMap = assetCategoryService.mapFirstLeafCategory(hostCategoryMap);
        Map<Long, String> selfNameMap = assetCategoryService.mapCategorySelfNames(firstLeafMap.values());
        return assetIds.stream().map(assetId -> {
            AssetInfo asset = assetMap.get(assetId);
            AssetInfoMgr mgr = mgrMap.get(assetId);
            AssetInfoFinance finance = financeMap.get(assetId);
            AssetDisposeDetailResp detail = new AssetDisposeDetailResp();
            detail.setAssetId(assetId);
            detail.setAssetCode(Objects.isNull(asset) ? null : asset.getBillCode());
            detail.setAssetName(Objects.isNull(asset) ? null : asset.getAssetName());
            detail.setSpecModel(Objects.isNull(asset) ? null : asset.getSpecModel());
            detail.setLocation(Objects.isNull(mgr) ? null : mgr.getLocation());
            detail.setOriginalValue(Objects.isNull(finance) ? null : finance.getOriginalValue());
            detail.setNetValue(Objects.isNull(finance) ? null : finance.getNetValue());
            detail.setResidualValue(Objects.isNull(finance) ? null : finance.getResidualValue());
            Long categoryId = firstLeafMap.get(assetId);
            detail.setCategoryId(categoryId);
            detail.setCategoryName(selfNameMap.get(categoryId));
            return detail;
        }).collect(Collectors.toList());
    }

    /**
     * 处置单详情（头 + 明细 + 明细分类快照 + 处置附件）
     *
     * @param disposeOrderId 主键
     * @return 详情
     */
    public BaseResult<AssetDisposeOrderDetailResp> getOrderDetail(Long disposeOrderId) {
        AssetDisposeOrder order = assetDataScopeService.requireDisposeOrderForRead(disposeOrderId);
        AssetDisposeOrderDetailResp resp = new AssetDisposeOrderDetailResp();
        BeanUtil.copyProperties(order, resp);
        resp.setDetails(toDetailResp(selectDetails(CollUtil.toList(disposeOrderId), order.getOrgId())));
        resp.setFileList(fileRelatedSearchService.queryFileRespByObj(CollUtil.toList(disposeOrderId),
                DISPOSE_FILE_OBJ_TYPE));
        resp.setCreateName(mapUserNames(CollUtil.toList(order.getCreateBy())).get(order.getCreateBy()));
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 暂存处置单：头表必填与方式/原因留到提交判；带了资产行就校资产真伪、在库状态与金额非负，
     * 头表总额按库里的明细重算
     *
     * @param reqVo 入参
     * @return 详情
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<AssetDisposeOrderDetailResp> addOrder(AssetDisposeOrderReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetDisposeOrderBaseVo base = reqVo.getBase();
        Long disposeOrderId = IdWorker.getId();
        AssetDisposeOrder order = buildOrder(base, user);
        order.setDisposeOrderId(disposeOrderId);
        order.setBillCode(resolveBillCode(base.getBillCode(), disposeOrderId, user, null));
        order.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        order.setTotalAmount(BigDecimal.ZERO);
        order.setReceivedAmount(BigDecimal.ZERO);
        order.setSettleStatus(AssetSettleStatusEnum.NONE.getValue());
        requireRowsForSave(reqVo.getDetails(), user.getOrgId());
        baseMapper.insert(order);
        rebuildDetails(disposeOrderId, reqVo.getDetails(), user, false);
        refreshTotalAmount(disposeOrderId, user.getOrgId());
        saveDisposeFiles(reqVo.getFileReq(), disposeOrderId);
        return getOrderDetail(disposeOrderId);
    }

    /**
     * 修改处置单：审批中不可编辑，明细覆盖式重建后重算总额，附件与单据同事务
     *
     * @param reqVo 入参
     * @return 修改条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> editOrder(AssetDisposeOrderReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetDisposeOrderBaseVo base = reqVo.getBase();
        AssetDisposeOrder order = requireEditableOrder(base.getDisposeOrderId(), user);
        Long disposeOrderId = order.getDisposeOrderId();
        AssetDisposeOrder head = buildHead(base, user, order);
        requireRowsForSave(reqVo.getDetails(), user.getOrgId());
        int rows = baseMapper.update(head, clearableWrapper(base, disposeOrderId));
        rebuildDetails(disposeOrderId, reqVo.getDetails(), user, false);
        refreshTotalAmount(disposeOrderId, user.getOrgId());
        saveDisposeFiles(reqVo.getFileReq(), disposeOrderId);
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 提交处置单：先落库（新增或修改），再按库里的行做提交校验，最后发起审批；
     * 未部署审批流直接阻断，否则框架按 autoAgreeIfNoApprove 静默通过并把资产改成已处置
     *
     * @param reqVo 入参（已由 SubmitGroup 校验明细 assetId）
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submitOrder(AssetDisposeOrderReqVo reqVo) {
        AssetDisposeOrderBaseVo base = reqVo.getBase();
        requireApprovalDeployed(base.getInstanceId());
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetDisposeOrder order = BizCommonCheckUtils.isNewOrder(base.getDisposeOrderId())
                ? saveForSubmit(reqVo, user)
                : updateForSubmit(reqVo, user);
        AssetDisposeOrder saved = baseMapper.selectById(order.getDisposeOrderId());
        validateSubmitReady(saved, selectDetails(CollUtil.toList(saved.getDisposeOrderId()), saved.getOrgId()));
        startFlow(saved);
        return BaseResult.ofSuccess();
    }

    /**
     * 列表提交处置单：入参只有主键与流程 id，必填与数据完整性按库里的行判，与详情页提交共用同一套校验
     *
     * @param submitVo 入参
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> listSubmitOrder(AssetDisposeListSubmitVo submitVo) {
        Long disposeOrderId = Objects.isNull(submitVo) ? null : submitVo.getDisposeOrderId();
        if (ObjectUtil.isEmpty(disposeOrderId)) {
            throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_ID_NOT_NULL);
        }
        requireApprovalDeployed(submitVo.getInstanceId());
        SecurityUserInfo user = SecurityUtil.getUser();
        AssetDisposeOrder order = requireEditableOrder(disposeOrderId, user);
        validateSubmitReady(order, selectDetails(CollUtil.toList(disposeOrderId), order.getOrgId()));
        // 发起参数取的是单据行的 instance_id，列表提交必须先把请求带进来的流程 id 落回这列，
        // 否则会用暂存时的空值发起，走到框架的 autoAgree 静默通过
        baseMapper.update(null, new LambdaUpdateWrapper<AssetDisposeOrder>()
                .set(AssetDisposeOrder::getInstanceId, submitVo.getInstanceId())
                .eq(AssetDisposeOrder::getDisposeOrderId, disposeOrderId));
        order.setInstanceId(submitVo.getInstanceId());
        startFlow(order);
        return BaseResult.ofSuccess();
    }

    /**
     * 取消提交：仅审批中可取消，flow_status 由业务写回未提交（框架只在发起时写状态列）
     *
     * @param disposeOrderId 主键
     * @return 取消结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancel(Long disposeOrderId) {
        assetDataScopeService.requireDisposeOrder(disposeOrderId);
        AssetDisposeOrder order = baseMapper.selectById(disposeOrderId);
        if (ObjectUtil.notEqual(order.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())) {
            throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_CANCEL_ONLY_APPROVING);
        }
        BaseResult<Object> result = processOperation.cancel(disposeOrderId);
        if (!result.isSuccess()) {
            return result;
        }
        updateFlowStatus(disposeOrderId, PcsFlowStateEnum.NONE_COMMIT.getCode());
        return result;
    }

    /**
     * 删除前置校验（前端点删除前先调，可删返回 ofSuccess，不可删返回阻断错误码）
     * <p>
     * 判定与 deleteOrder 完全同一套（共用 {@link #checkDeletable}），不会出现「校验放行、删除报错」的口径漂移；
     * 阻断文案只回 code + args，中英由 I18nResponseAdvice 按请求语言环境出，后端不拼字符串。
     *
     * @param disposeOrderIdList 主键集合
     * @return 校验结果
     */
    public BaseResult<Object> checkDelete(List<Long> disposeOrderIdList) {
        try {
            checkDeletable(disposeOrderIdList);
            return BaseResult.ofSuccess();
        } catch (ServiceException e) {
            return BaseResult.ofFailWithArgs(e.getResultCode(), e.getArgs());
        }
    }

    /**
     * 删除处置单：仅未提交、审核驳回可删，物理删头 + 明细 + 明细分类关联 + 附件关联。
     * 可删状态都在审批通过之前，档案尚未被改写；已收金额也只可能挂在审核通过的单上，无需回滚
     * <p>
     * 前置校验接口拦不住并发（校验到删除之间别人可以把这张单提交进审批），这里保留同一套判定兜底。
     *
     * @param disposeOrderIdList 主键集合
     * @return 删除条数
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteOrder(List<Long> disposeOrderIdList) {
        List<Long> ids = checkDeletable(disposeOrderIdList);
        List<AssetDisposeDetail> details = selectDetails(ids, SecurityUtil.getUser().getOrgId());
        categoryRelService.removeByHost(details.stream().map(AssetDisposeDetail::getDisposeDetailId).toList(),
                DISPOSE_HOST_TYPE);
        assetDisposeDetailMapper.delete(new LambdaQueryWrapper<AssetDisposeDetail>()
                .in(AssetDisposeDetail::getDisposeOrderId, ids));
        sysFileRelatedService.deleteFileRelatedByObjIdsAndObjType(ids, DISPOSE_FILE_OBJ_TYPE);
        return BaseResult.ofSuccess(baseMapper.physicalBatchDelete(ids));
    }

    /**
     * 删除阻断判定，命中即抛且整批一起拦（不做部分删除）：
     * 未勾选 → 记录不存在/越权 → 单据状态不是未提交或审核驳回
     *
     * @param disposeOrderIdList 入参主键集合
     * @return 去重后的处置单id集合，供物理删除复用
     */
    private List<Long> checkDeletable(List<Long> disposeOrderIdList) {
        List<Long> ids = requireDistinctIds(disposeOrderIdList);
        requireDeletable(assetDataScopeService.requireDisposeOrderAll(ids));
        return ids;
    }

    /**
     * 审核通过回调：先把档案改成已处置，最后才把单据置为审核通过。
     * <p>
     * 顺序与采购单相反是有意的：回写比「写一个状态列」重，若先置审核通过再回写而回写抛错，
     * 单据就停在「已通过的处置单 + 仍在库的资产」，重试时又被「已是审核通过」的幂等分支挡回来，永远修不上
     *
     * @param disposeOrderId 处置单id
     * @return 事件结果
     */
    public PcsBizEventResult approved(Long disposeOrderId) {
        AssetDisposeOrder order = baseMapper.selectById(disposeOrderId);
        if (ObjectUtil.isNull(order)) {
            return PcsBizEventResult.fail(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        if (ObjectUtil.equal(order.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())) {
            return PcsBizEventResult.success();
        }
        assetArchiveWriteBackService.disposeToDisposed(order,
                selectDetails(CollUtil.toList(disposeOrderId), order.getOrgId()));
        updateFlowStatus(disposeOrderId, PcsFlowStateEnum.AGREED.getCode());
        return PcsBizEventResult.success();
    }

    /**
     * 审核驳回回调：框架只在发起时回写状态列，终态由业务回调落
     *
     * @param disposeOrderId 处置单id
     * @return 事件结果
     */
    public PcsBizEventResult rejected(Long disposeOrderId) {
        return updateFlowState(disposeOrderId, PcsFlowStateEnum.REJECTED);
    }

    /**
     * 审核拒绝回调
     *
     * @param disposeOrderId 处置单id
     * @return 事件结果
     */
    public PcsBizEventResult refused(Long disposeOrderId) {
        return updateFlowState(disposeOrderId, PcsFlowStateEnum.RETURNED);
    }

    /**
     * 附件反查用：按单据id取 objId + 单号，供通用附件接口按单据定位文件（组织锚定登录人，空入参返回空集合）
     *
     * @param ids 处置单id集合
     * @return 附件对象集合
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        if (CollUtil.isEmpty(ids)) {
            return codes;
        }
        List<AssetDisposeOrder> orders = list(new LambdaQueryWrapper<AssetDisposeOrder>()
                .select(AssetDisposeOrder::getDisposeOrderId, AssetDisposeOrder::getBillCode)
                .in(AssetDisposeOrder::getDisposeOrderId, ids)
                .eq(AssetDisposeOrder::getOrgId, SecurityUtil.getUser().getOrgId()));
        for (AssetDisposeOrder order : orders) {
            FileTypeModel model = new FileTypeModel();
            model.setObjId(order.getDisposeOrderId());
            model.setCode(order.getBillCode());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 组装「生成其他收款单」的新增页预填数据（{@code generate/receipt}）：只读不写，单据由人在新增页确认后
     * 走收款单自己的保存/提交落库。能不能生成的判定与前置校验接口共用 {@link #requireGenerateReady}——
     * 一张处置单一条收款明细，明细金额默认给「处置金额 − 已收金额」的剩余可收，实际收多少由人在页面上改，
     * 提交时由 {@link #requireSingleOpenReceipt} + {@link #requireAmountWithinReceivable} 两道闸门兜底。
     * 系统能确定的字段在这里补齐：币别取启用的内置人民币（本位币金额靠它换算）、收款日期取所选处置单里
     * 最晚的处置日期、单据日期取当天、状态给未提交、收款人取当前登录人、费用项目取内置「资产处置收入」；
     * 收款部门、结算方式、基础账户留空，由人补全后自行提交
     * <p>
     * 出参复用收款单详情结构，前端新增页按详情回显同一套逻辑预填；id、编码都不给（还没落库，编码由保存时生成）。
     * 这里不落库也不上分布式锁：并发由提交那笔锁里的同一套判定兜底，两个人同时打开新增页只会有一张提交成功
     *
     * @param disposeOrderIdList 处置单id集合
     * @return 其他收款单新增页预填数据
     */
    public FmsOtherReceiptDetailRespVo buildReceiptPageData(List<Long> disposeOrderIdList) {
        List<Long> ids = requireDistinctIds(disposeOrderIdList);
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        List<AssetDisposeOrder> orders = requireGenerateReady(ids, orgId);
        Map<Long, List<AssetDisposeDetail>> detailsByOrder = mapDetailsByOrder(ids, orgId);
        SysAuxiliaryPageVo incomeItem = findDisposeIncomeItem();
        List<FmsOtherReceiptParticulars> particulars = new ArrayList<>(orders.size());
        BigDecimal total = BigDecimal.ZERO;
        Date receiptDate = null;
        for (AssetDisposeOrder order : orders) {
            BigDecimal amount = defaultAmount(order.getTotalAmount()).subtract(defaultAmount(order.getReceivedAmount()));
            FmsOtherReceiptParticulars particularsItem = new FmsOtherReceiptParticulars();
            particularsItem.setSourceBillId(order.getDisposeOrderId());
            particularsItem.setSourceBillCode(order.getBillCode());
            particularsItem.setSourceCreatorId(order.getPreparedBy());
            particularsItem.setSourceCreatorName(order.getPreparedName());
            particularsItem.setAmount(amount);
            particularsItem.setBaseCurrencyAmount(amount);
            particularsItem.setRemark(buildReceiptRemark(detailsByOrder.get(order.getDisposeOrderId())));
            particularsItem.setOrgId(order.getOrgId());
            if (Objects.nonNull(incomeItem)) {
                particularsItem.setExpenseItemId(incomeItem.getId());
                particularsItem.setExpenseItemName(incomeItem.getCnName());
            }
            particulars.add(particularsItem);
            total = total.add(amount);
            receiptDate = laterDisposeDate(receiptDate, order.getDisposeDate());
        }
        FmsOtherReceiptBase base = new FmsOtherReceiptBase();
        base.setSourceBillType(BizSourceBillTypeEnum.ASSET_DISPOSE_ORDER.getValue());
        base.setAmount(total);
        base.setBaseCurrencyAmount(total);
        base.setDocumentDate(DateUtil.date());
        base.setReceiptDate(ObjectUtil.defaultIfNull(receiptDate, DateUtil.date()));
        base.setDocumentStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        base.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        base.setReceiptorId(user.getUserId());
        base.setReceiptorName(user.getRealName());
        base.setCreateBy(user.getUserId());
        base.setCreateName(user.getRealName());
        fillDefaultCurrency(base);
        FmsOtherReceiptDetailRespVo respVo = new FmsOtherReceiptDetailRespVo();
        respVo.setBase(base);
        respVo.setParticularsList(particulars);
        return respVo;
    }

    /**
     * 收款明细的费用项目取辅助资料里的「资产处置收入」（本组织启用的那条，内置资料被组织禁用时也算查不到）。
     * 查不到就留空由人在新增页自己选，不拦生成——费用项目不是收款单提交的必填项，
     * 为一条基础资料把整条收款链路堵死不值得；但要留一条 warn，否则基础资料改名后是彻底静默的。
     * 名字比较前 trim：这条内置数据是人工维护的，前后多一个空格不该导致匹配不上。
     * 不按 use_group 过滤：内置数据的适用单据范围由基础资料维护，这里只认名字
     *
     * @return 费用项目，查不到返回 null
     */
    private SysAuxiliaryPageVo findDisposeIncomeItem() {
        SysAuxiliaryReqVo reqVo = new SysAuxiliaryReqVo();
        reqVo.setAuxiliaryType(AuxiliaryConstants.EXPENSE_ITEM);
        reqVo.setStatus(EnableDisableEnum.ENABLE.getValue());
        // keyword 会下推成 like 条件，避免把本组织全部费用项目拉进内存再筛一条
        reqVo.setKeyword(DISPOSE_INCOME_ITEM_NAME);
        SysAuxiliaryPageVo incomeItem = sysAuxiliaryService.getAuxiliaryList(reqVo).stream()
                .filter(item -> CharSequenceUtil.equals(CharSequenceUtil.trim(item.getCnName()), DISPOSE_INCOME_ITEM_NAME))
                .findFirst()
                .orElse(null);
        if (Objects.isNull(incomeItem)) {
            log.warn("辅助资料缺少启用的费用项目[{}]，处置收款明细的费用项目留空", DISPOSE_INCOME_ITEM_NAME);
        }
        return incomeItem;
    }

    /**
     * 生成其他收款单的前置校验（{@code generate/receipt/check}）：只判定、不落库、不上分布式锁，
     * 判定与 {@link #buildReceiptPageData} 共用 {@link #requireGenerateReady}，不会出现「校验放行、打开新增页报错」的口径漂移；
     * 阻断文案只回 code + args，中英由 I18nResponseAdvice 按请求语言环境出，后端不拼字符串。
     * <p>
     * 这里刻意用普通读：前置校验接口没有事务，锁定读既起不到串行化作用（autocommit 下语句结束就放行锁），
     * 又会在审批回写持有处置单行锁时把这个纯提示的接口挂到 InnoDB 锁等待超时。
     * 前置校验拦不住并发（校验到提交之间别人可以先提交一张），权威判定在收款单提交那笔锁里再跑一次兜底
     *
     * @param disposeOrderIdList 处置单主键集合
     * @return 校验结果
     */
    public BaseResult<Object> checkGenerateReceipt(List<Long> disposeOrderIdList) {
        try {
            requireGenerateReady(requireDistinctIds(disposeOrderIdList), SecurityUtil.getUser().getOrgId());
            return BaseResult.ofSuccess();
        } catch (ServiceException e) {
            return BaseResult.ofFailWithArgs(e.getResultCode(), e.getArgs());
        }
    }

    /**
     * 「这批处置单能不能生成其他收款单」的判定，生成与前置校验共用（判定抄两遍必漂移）。按层拦，
     * 前一层不过不跑后一层：数据权限（94003）→ 单据存在性与归属（并发被删则 94001）→ 仅审核通过可生成（94153）
     * → 已被未完成收款单占用（94157）→ 无剩余可收金额（94154）→ 基础资料缺启用的内置人民币（94158）。
     * 批量语义是整批拦：任意一张不满足，这批一起不能生成
     * <p>
     * 两条路径都只读不写，所以都用普通读、不加锁：拦不住并发（判定到提交之间别人可以先提交一张），
     * 权威判定在收款单提交那笔锁里再跑一次
     *
     * @param ids   去重后的处置单id集合
     * @param orgId 组织id
     * @return 校验通过的处置单
     */
    private List<AssetDisposeOrder> requireGenerateReady(List<Long> ids, Long orgId) {
        assetDataScopeService.requireDisposeOrderAll(ids);
        List<AssetDisposeOrder> orders = listDisposeOrdersForGenerate(ids, orgId);
        if (orders.stream().anyMatch(order -> ObjectUtil.notEqual(order.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode()))) {
            throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_ONLY_APPROVED_GENERATE);
        }
        requireSingleOpenReceipt(ids, null);
        for (AssetDisposeOrder order : orders) {
            if (defaultAmount(order.getTotalAmount()).subtract(defaultAmount(order.getReceivedAmount()))
                    .compareTo(BigDecimal.ZERO) <= 0) {
                throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_NO_RECEIVABLE_AMOUNT);
            }
        }
        requireDefaultCurrency();
        return orders;
    }

    /**
     * 取生成收款单要用的处置单头行（按主键升序，与提交、审批回写的取锁顺序一致）。
     * 普通读即可：这条路径只组装页面数据、不落库，加锁既拦不住并发又会在审批回写持有行锁时把接口挂到锁等待超时
     *
     * @param ids   处置单id集合
     * @param orgId 组织id
     * @return 处置单集合
     */
    private List<AssetDisposeOrder> listDisposeOrdersForGenerate(List<Long> ids, Long orgId) {
        List<AssetDisposeOrder> orders = list(new LambdaQueryWrapper<AssetDisposeOrder>()
                .in(AssetDisposeOrder::getDisposeOrderId, ids)
                .eq(AssetDisposeOrder::getOrgId, orgId)
                .orderByAsc(AssetDisposeOrder::getDisposeOrderId));
        if (orders.size() != ids.size()) {
            // 单据被删或不属于本组织：宁可整批失败，也不能按少几张的口径给收款金额
            throw new ServiceException(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        return orders;
    }

    /**
     * 从一批源单id里筛出属于本组织的资产处置单id，供收款单提交时判定「这笔收款是不是处置来源」。
     * <p>
     * 为什么不能只看收款单头上的源单类型：从处置单跳新增页直接提交时库里还没有单据，源单类型只有前端传的值，
     * 而那个字段没有必填校验，漏传或传错会让加锁与两道闸门一起静默跳过。主键是全局唯一的雪花id，
     * 其它来源（销售/采购/售后）的单据id不会命中处置单表，所以按id反查是安全的
     *
     * @param sourceBillIds 收款明细上的源单id集合
     * @return 其中属于本组织处置单的id，入参为空时返回空集合
     */
    public Set<Long> filterDisposeOrderIds(Collection<Long> sourceBillIds) {
        if (CollUtil.isEmpty(sourceBillIds)) {
            return Set.of();
        }
        return list(new LambdaQueryWrapper<AssetDisposeOrder>()
                .select(AssetDisposeOrder::getDisposeOrderId)
                .in(AssetDisposeOrder::getDisposeOrderId, sourceBillIds)
                .eq(AssetDisposeOrder::getOrgId, SecurityUtil.getUser().getOrgId()))
                .stream().map(AssetDisposeOrder::getDisposeOrderId).collect(Collectors.toSet());
    }

    /**
     * 未完成收款单唯一性闸门：同一张处置单同时只允许存在一张「未提交/审批中/驳回/审批拒绝」的其他收款单，
     * 已经有了就报 94157。已审核通过的收款单不占用——那张单的钱已经记进已收金额，剩余部分仍可继续收款。
     * <p>
     * 打开新增页与前置校验时排除参数传 null（还没有单落库，不该有在途单）；收款单提交时传自己的 id
     * （已落库的单据本来就占着这个名额，只看别人）。这道闸门是金额闸门的前提：剩余可收金额只扣了审核通过的收款单，
     * 把在途单数压到最多一张，两张各收一部分、双双通过审批把已收金额顶超过处置金额的路就断了
     * <p>
     * 这里刻意用普通读不用锁定读：提交路径的并发由 {@link com.huake.erp.asset.util.AssetDisposeReceiptLockUtil}
     * 的处置单锁串行化，拿到锁之后才做第一次读，快照里已经有前面提交的收款单；改成 {@code FOR UPDATE} 反而会和
     * 审批回写互相等行锁（回写先锁自己的收款单头行再来锁处置单，这边反着来，MySQL 只能选一个回滚）。
     * 打开新增页与前置校验走的是「无事务 + 无分布式锁」，这一层判定只是提示，权威结果以提交那笔锁里的同一套判定为准。
     * 唯一会读到的旧值方向是"审批刚通过、这边还当它在途"——只会多拦不会少拦，可以接受
     * <p>
     * 头表二次筛流程状态是必需的：收款单删除只删头表、明细会留下孤儿行
     *
     * @param disposeOrderIds  处置单id集合
     * @param excludeReceiptId 需要排除的收款单id（提交校验时排除本单自身），可为 null
     */
    public void requireSingleOpenReceipt(Collection<Long> disposeOrderIds, Long excludeReceiptId) {
        if (CollUtil.isEmpty(disposeOrderIds)) {
            return;
        }
        Long orgId = SecurityUtil.getUser().getOrgId();
        List<FmsOtherReceiptParticulars> particulars = fmsOtherReceiptParticularsMapper.selectList(
                new LambdaQueryWrapper<FmsOtherReceiptParticulars>()
                        .select(FmsOtherReceiptParticulars::getReceiptBaseId)
                        .in(FmsOtherReceiptParticulars::getSourceBillId, disposeOrderIds)
                        .eq(FmsOtherReceiptParticulars::getOrgId, orgId)
                        .ne(Objects.nonNull(excludeReceiptId), FmsOtherReceiptParticulars::getReceiptBaseId, excludeReceiptId));
        Set<Long> receiptIds = particulars.stream().map(FmsOtherReceiptParticulars::getReceiptBaseId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (CollUtil.isEmpty(receiptIds)) {
            return;
        }
        boolean openExists = CollUtil.isNotEmpty(fmsOtherReceiptMapper.selectList(new LambdaQueryWrapper<FmsOtherReceiptBase>()
                .select(FmsOtherReceiptBase::getId)
                .in(FmsOtherReceiptBase::getId, receiptIds)
                .eq(FmsOtherReceiptBase::getOrgId, orgId)
                .eq(FmsOtherReceiptBase::getSourceBillType, BizSourceBillTypeEnum.ASSET_DISPOSE_ORDER.getValue())
                .in(FmsOtherReceiptBase::getFlowState, OPEN_RECEIPT_FLOW_STATES)));
        if (openExists) {
            throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_RECEIPT_OPEN_EXISTS);
        }
    }

    /**
     * 收款单提交时的金额闸门（由 FMS 侧调用）：任一处置单本次收款金额不能大于「处置金额 - 已收金额」（94159）。
     * 已收金额只统计审核通过的收款单，草稿阶段允许超额（默认给的就是处置金额），提交才拦；
     * 在途那一张靠 {@link #requireSingleOpenReceipt} 挡，两道闸门都在同一次提交里跑
     * <p>
     * 处置单头行必须锁定读（按主键升序）：审批通过的回写不走收款单那把分布式锁，只有这里等它把行锁交出来，
     * 才能读到最新的已收金额；回写那边同样只锁处置单头行、按主键升序，两边顺序一致不会互等
     *
     * @param amountByDisposeOrderId 处置单id -> 本次收款金额
     */
    public void requireAmountWithinReceivable(Map<Long, BigDecimal> amountByDisposeOrderId) {
        assertAmountWithinReceivable(amountByDisposeOrderId, true);
    }

    /**
     * 金额闸门的只读预检（提交前置校验用）：判定口径与 {@link #requireAmountWithinReceivable} 完全一致，
     * 只是不锁处置单。
     * <p>
     * 前置校验接口没有事务，在这里写 {@code FOR UPDATE} 既起不到串行化作用（autocommit 下语句结束就放行锁），
     * 又会在审批回写持有行锁时把这个纯提示的接口挂到 InnoDB 锁等待超时；预检读到的是各语句自己的快照，
     * 结果允许与随后的提交不一致，权威判定始终在提交那笔锁里再跑一次
     *
     * @param amountByDisposeOrderId 处置单id -> 本次收款金额
     */
    public void peekAmountWithinReceivable(Map<Long, BigDecimal> amountByDisposeOrderId) {
        assertAmountWithinReceivable(amountByDisposeOrderId, false);
    }

    private void assertAmountWithinReceivable(Map<Long, BigDecimal> amountByDisposeOrderId, boolean lockSourceOrder) {
        if (MapUtil.isEmpty(amountByDisposeOrderId)) {
            return;
        }
        LambdaQueryWrapper<AssetDisposeOrder> wrapper = new LambdaQueryWrapper<AssetDisposeOrder>()
                .in(AssetDisposeOrder::getDisposeOrderId, amountByDisposeOrderId.keySet())
                .eq(AssetDisposeOrder::getOrgId, SecurityUtil.getUser().getOrgId())
                .orderByAsc(AssetDisposeOrder::getDisposeOrderId);
        if (lockSourceOrder) {
            wrapper.last("FOR UPDATE");
        }
        List<AssetDisposeOrder> orders = baseMapper.selectList(wrapper);
        if (orders.size() != amountByDisposeOrderId.size()) {
            // 源单被删或不属于当前组织时查不出记录，不能因为少了几张就默认放行
            throw new ServiceException(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        for (AssetDisposeOrder order : orders) {
            BigDecimal remaining = defaultAmount(order.getTotalAmount()).subtract(defaultAmount(order.getReceivedAmount()));
            if (amountByDisposeOrderId.get(order.getDisposeOrderId()).compareTo(remaining) > 0) {
                throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_RECEIPT_AMOUNT_OVER);
            }
        }
    }

    /**
     * 币别补内置人民币：收款单新增要用币别换算本位币金额，静默生成没有人来选，
     * 所以取基础资料里启用的内置人民币；用户后续可以在草稿上改成别的币别。
     * 币别名不取基础资料的 en_name：换算用的 {@code SupportCurrencyEnum.parseValueByEnName}
     * 对不认识的名字直接抛 IllegalArgumentException（前端拿到 500 而不是业务提示），
     * 既然已经按中文名锁定是人民币，就写死枚举里的英文名
     *
     * @param base 其他收款单基础信息
     */
    private void fillDefaultCurrency(FmsOtherReceiptBase base) {
        base.setCurrencyId(requireDefaultCurrency().getBaseDataId());
        base.setCurrencyName(SupportCurrencyEnum.CNY.getCurrencyNameEn());
    }

    /**
     * 取基础资料里启用的内置人民币，取不到报 94158；前置校验也调它，这样「币别配不出来」在点生成之前就能提示
     *
     * @return 内置人民币币别
     */
    private MBaseData requireDefaultCurrency() {
        return sysBaseDataService
                .getBuildInInformation(BaseDataTypeConstants.CURRENCY, EnableDisableEnum.ENABLE.getValue())
                .stream()
                .filter(item -> CharSequenceUtil.equals(item.getCnName(), SupportCurrencyEnum.CNY.getCurrencyNameCn()))
                .findFirst()
                .orElseThrow(() -> new ServiceException(AssetErrorCode.ASSET_DISPOSE_RECEIPT_CURRENCY_MISSING));
    }

    /**
     * 多选合并成一张收款单时收款日期取最晚的处置日期，处置日期为空的处置单不参与比较
     *
     * @param current   已选出的最晚处置日期
     * @param candidate 当前处置单的处置日期
     * @return 两者里较晚的一个，全为空时返回 null
     */
    private Date laterDisposeDate(Date current, Date candidate) {
        if (Objects.isNull(candidate)) {
            return current;
        }
        return (Objects.isNull(current) || candidate.after(current)) ? candidate : current;
    }

    /**
     * 收款单审批通过后的回写（由 FMS 侧调用）：把这几张处置单的已收金额按库里全部「审核通过」的
     * 收款单重新汇总一遍并覆盖写入，同时推导收款状态。
     * <p>
     * 刻意不做增量加减：收款单可以被取消提交、驳回、删除，也可能收到同一处置单的多张收款单，
     * 增量维护需要追踪每一种变化，漏一种就永久算错；全量重算只依赖当前事实，重复执行结果一致。
     * 只回写审核通过的处置单——未通过的单子还没有可收金额，回写它等于凭空造出收款进度
     * <p>
     * 取处置单时必须用锁定读（按主键升序）把锁放在求和之前：两笔收款单同时审批通过时，
     * 各自的快照读都可能看不到对方，后写的一方会把金额覆盖成缺自己那一张的数——重算只保证"同一份事实下结果一致"，
     * 不保证并发下的事实是最新的
     *
     * @param disposeOrderIds 本次收款单涉及的处置单id集合
     * @param orgId           收款单所属组织（回调线程里的登录人是审批人，不能按登录人取）
     */
    @Transactional(rollbackFor = Exception.class)
    public void syncReceivedAmounts(Collection<Long> disposeOrderIds, Long orgId) {
        if (CollUtil.isEmpty(disposeOrderIds)) {
            return;
        }
        List<AssetDisposeOrder> orders = baseMapper.selectList(new LambdaQueryWrapper<AssetDisposeOrder>()
                .in(AssetDisposeOrder::getDisposeOrderId, disposeOrderIds)
                .eq(AssetDisposeOrder::getOrgId, orgId)
                .eq(AssetDisposeOrder::getFlowStatus, PcsFlowStateEnum.AGREED.getCode())
                .orderByAsc(AssetDisposeOrder::getDisposeOrderId)
                .last("FOR UPDATE"));
        if (CollUtil.isEmpty(orders)) {
            return;
        }
        Map<Long, BigDecimal> receivedMap = sumReceivedByDisposeOrders(
                orders.stream().map(AssetDisposeOrder::getDisposeOrderId).toList(), orgId);
        for (AssetDisposeOrder order : orders) {
            BigDecimal received = receivedMap.getOrDefault(order.getDisposeOrderId(), BigDecimal.ZERO);
            int affected = baseMapper.update(null, new LambdaUpdateWrapper<AssetDisposeOrder>()
                    .set(AssetDisposeOrder::getReceivedAmount, received)
                    .set(AssetDisposeOrder::getSettleStatus, settleStatusOf(defaultAmount(order.getTotalAmount()), received))
                    .set(AssetDisposeOrder::getUpdateBy, SecurityUtil.getUser().getUserId())
                    .set(AssetDisposeOrder::getUpdateTime, new Date())
                    .eq(AssetDisposeOrder::getDisposeOrderId, order.getDisposeOrderId())
                    .eq(AssetDisposeOrder::getOrgId, orgId)
                    .eq(AssetDisposeOrder::getFlowStatus, PcsFlowStateEnum.AGREED.getCode()));
            if (affected == 0) {
                // 单据还在、状态却不是审核通过：说明回写途中被取消提交/重新提交，金额与状态必须一起作废
                throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_RECEIPT_WRITEBACK_FAILED);
            }
        }
    }

    /**
     * 按处置单汇总「审核通过的其他收款单」金额：先按源单捞出收款明细，再回筛流程状态，
     * 两次查询都不带聚合，避免为了 SUM 在 FMS 的 XML 里加一段只给资产侧用的 SQL
     *
     * @param disposeOrderIds 处置单id集合
     * @param orgId           组织id
     * @return 处置单id -> 已收金额合计
     */
    private Map<Long, BigDecimal> sumReceivedByDisposeOrders(Collection<Long> disposeOrderIds, Long orgId) {
        List<FmsOtherReceiptParticulars> particulars = fmsOtherReceiptParticularsMapper.selectList(
                new LambdaQueryWrapper<FmsOtherReceiptParticulars>()
                        .in(FmsOtherReceiptParticulars::getSourceBillId, disposeOrderIds)
                        .eq(FmsOtherReceiptParticulars::getOrgId, orgId));
        if (CollUtil.isEmpty(particulars)) {
            return MapUtil.newHashMap();
        }
        Set<Long> receiptIds = particulars.stream().map(FmsOtherReceiptParticulars::getReceiptBaseId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (CollUtil.isEmpty(receiptIds)) {
            return MapUtil.newHashMap();
        }
        // 无审批流的单据提交即通过后，框架会把流程状态落成 EMPTY（AGREED 只是回调期间的瞬时值），
        // 与 AGREED 同属「审核通过」，漏掉它会在下一次审批回算时把之前的已收金额抹掉
        Set<Long> agreedReceiptIds = fmsOtherReceiptMapper.selectList(new LambdaQueryWrapper<FmsOtherReceiptBase>()
                        .select(FmsOtherReceiptBase::getId)
                        .in(FmsOtherReceiptBase::getId, receiptIds)
                        .eq(FmsOtherReceiptBase::getOrgId, orgId)
                        .eq(FmsOtherReceiptBase::getSourceBillType, BizSourceBillTypeEnum.ASSET_DISPOSE_ORDER.getValue())
                        .in(FmsOtherReceiptBase::getFlowState, PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.EMPTY.getCode())
                        .eq(FmsOtherReceiptBase::getDocumentStatus, BizOrderStatusEnum.COMPLETED.getValue()))
                .stream().map(FmsOtherReceiptBase::getId).collect(Collectors.toSet());
        return particulars.stream()
                .filter(item -> agreedReceiptIds.contains(item.getReceiptBaseId()))
                .filter(item -> Objects.nonNull(item.getSourceBillId()))
                .collect(Collectors.toMap(FmsOtherReceiptParticulars::getSourceBillId,
                        item -> defaultAmount(item.getAmount()), BigDecimal::add));
    }

    /**
     * 收款状态推导：已收 0 未收款，已收小于处置金额部分收款，否则全部收款
     *
     * @param totalAmount    处置金额
     * @param receivedAmount 已收金额
     * @return 收款状态枚举值
     */
    private Integer settleStatusOf(BigDecimal totalAmount, BigDecimal receivedAmount) {
        if (receivedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return AssetSettleStatusEnum.NONE.getValue();
        }
        return receivedAmount.compareTo(totalAmount) < 0
                ? AssetSettleStatusEnum.PART.getValue()
                : AssetSettleStatusEnum.ALL.getValue();
    }

    /**
     * 收款明细摘要：「资产处置收款：资产名称（处置方式、处置方式）」，资产名与方式都按明细去重拼接
     *
     * @param details 该处置单的明细行
     * @return 摘要文本
     */
    private String buildReceiptRemark(List<AssetDisposeDetail> details) {
        Set<String> assetNames = CollUtil.emptyIfNull(details).stream()
                .map(detail -> CharSequenceUtil.emptyIfNull(detail.getAssetName()))
                .filter(CharSequenceUtil::isNotEmpty).collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> methods = CollUtil.emptyIfNull(details).stream()
                .map(detail -> AssetDisposeMethodEnum.getDesc(detail.getDisposeMethod()))
                .filter(CharSequenceUtil::isNotEmpty).collect(Collectors.toCollection(LinkedHashSet::new));
        StringBuilder remark = new StringBuilder("资产处置收款：");
        remark.append(String.join(NAMES_SEPARATOR, assetNames));
        if (CollUtil.isNotEmpty(methods)) {
            remark.append("（").append(String.join(NAMES_SEPARATOR, methods)).append("）");
        }
        return remark.toString();
    }

    /**
     * 驳回/拒绝回调的公共段：单据已不存在直接返回失败，存在则把流程状态写为目标终态
     *
     * @param disposeOrderId 处置单id
     * @param state          目标流程状态
     * @return 事件结果，单据不存在时为 94001
     */
    private PcsBizEventResult updateFlowState(Long disposeOrderId, PcsFlowStateEnum state) {
        if (ObjectUtil.isEmpty(baseMapper.selectById(disposeOrderId))) {
            return PcsBizEventResult.fail(AssetErrorCode.ASSET_RECORD_NOT_EXIST);
        }
        updateFlowStatus(disposeOrderId, state.getCode());
        return PcsBizEventResult.success();
    }

    /**
     * 审批流部署预检：未选流程（null/0）直接拒绝，否则框架会让单据「提交即通过」并立刻把资产改成已处置
     *
     * @param instanceId 前端流程选择组件回传的审批流模型 id
     */
    private void requireApprovalDeployed(Long instanceId) {
        if (!BizCommonCheckUtils.isEnableApproval(instanceId)) {
            throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_APPROVAL_NOT_DEPLOYED);
        }
    }

    /**
     * 发起审批：状态列由框架在发起时写，终态由回调写
     *
     * @param order 处置单
     */
    private void startFlow(AssetDisposeOrder order) {
        processOperation.createProcess(buildSubmitParam(order))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .addTrigger(PcsHiTriggerEnum.RETURN, this::refused)
                .setStateColumn(AssetDisposeOrder::getFlowStatus)
                .start();
    }

    /**
     * 提交侧全量校验（按库里的行判，不看请求体）：头表单据日期/制单人/执行人非空 →
     * 至少一行明细 → 逐行资产非空、处置方式与原因已选、金额已填 → 金额非负由落库前那次校验保证，这里再兜一次 →
     * 同单资产不重复 → 资产仍在库（暂存到提交之间可能已被领用或别的处置单拿走）→ 全单分类并集必须在授权可见集内
     *
     * @param order 待校验的头行
     * @param rows  该单的明细行
     */
    private void validateSubmitReady(AssetDisposeOrder order, List<AssetDisposeDetail> rows) {
        if (ObjectUtil.isNull(order.getBillDate())) {
            throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_HEAD_REQUIRED,
                    assetSubmitValidator.columnName(Column.BILL_DATE));
        }
        if (ObjectUtil.isEmpty(order.getPreparedBy())) {
            throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_HEAD_REQUIRED,
                    assetSubmitValidator.columnName(Column.PREPARED));
        }
        if (ObjectUtil.isEmpty(order.getExecUserId())) {
            throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_HEAD_REQUIRED,
                    assetSubmitValidator.columnName(Column.EXEC_USER));
        }
        if (CollUtil.isEmpty(rows)) {
            throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_DETAIL_EMPTY);
        }
        int rowNo = 0;
        Set<Long> assetIds = new LinkedHashSet<>();
        for (AssetDisposeDetail row : rows) {
            rowNo++;
            if (ObjectUtil.isEmpty(row.getAssetId())) {
                throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_ROW_REQUIRED, rowNo,
                        assetSubmitValidator.columnName(Column.ASSET_NAME));
            }
            if (ObjectUtil.isEmpty(row.getDisposeMethod())) {
                throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_METHOD_NOT_NULL);
            }
            if (ObjectUtil.isEmpty(row.getDisposeReason())) {
                throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_REASON_NOT_NULL);
            }
            if (ObjectUtil.isNull(row.getDisposeAmount())) {
                throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_ROW_REQUIRED, rowNo,
                        assetSubmitValidator.columnName(Column.DISPOSE_AMOUNT));
            }
            if (row.getDisposeAmount().compareTo(BigDecimal.ZERO) < 0) {
                throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_AMOUNT_INVALID, rowNo);
            }
            if (!assetIds.add(row.getAssetId())) {
                throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_ASSET_REPEAT);
            }
        }
        requireAssetsStatus(assetIds, order.getOrgId(), AssetStatusEnum.IN_STOCK.getValue(),
                AssetErrorCode.ASSET_DISPOSE_ASSET_NOT_IN_STOCK);
        assetSubmitValidator.requireCategoriesAuthorized(
                rows.stream().map(AssetDisposeDetail::getDisposeDetailId).toList(), DISPOSE_HOST_TYPE);
    }

    /**
     * 暂存/编辑侧的行校验：只校「带了 assetId 的行必须是本组织真实存在且当前在库的资产」与「金额不为负」。
     * 头表必填、方式与原因都留到提交判——处置单常是先按资产建单、处置方式和金额事后才定
     *
     * @param rows  明细入参
     * @param orgId 登录人组织
     */
    private void requireRowsForSave(List<AssetDisposeDetailReqVo> rows, Long orgId) {
        if (CollUtil.isEmpty(rows)) {
            return;
        }
        Set<Long> assetIds = new LinkedHashSet<>();
        int rowNo = 0;
        for (AssetDisposeDetailReqVo row : rows) {
            rowNo++;
            if (ObjectUtil.isEmpty(row.getAssetId())) {
                continue;
            }
            if (!assetIds.add(row.getAssetId())) {
                throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_ASSET_REPEAT);
            }
            if (Objects.nonNull(row.getDisposeAmount()) && row.getDisposeAmount().compareTo(BigDecimal.ZERO) < 0) {
                throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_AMOUNT_INVALID, rowNo);
            }
        }
        requireAssetsStatus(assetIds, orgId, AssetStatusEnum.IN_STOCK.getValue(),
                AssetErrorCode.ASSET_DISPOSE_ASSET_NOT_IN_STOCK);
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
     * 提交的新增分支：落明细、重算总额、挂附件，流程状态交给审批回调写
     *
     * @param reqVo 入参
     * @param user  登录人
     * @return 落库后的头实体
     */
    private AssetDisposeOrder saveForSubmit(AssetDisposeOrderReqVo reqVo, SecurityUserInfo user) {
        AssetDisposeOrderBaseVo base = reqVo.getBase();
        Long disposeOrderId = IdWorker.getId();
        AssetDisposeOrder order = buildOrder(base, user);
        order.setDisposeOrderId(disposeOrderId);
        order.setBillCode(resolveBillCode(base.getBillCode(), disposeOrderId, user, null));
        order.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        order.setTotalAmount(BigDecimal.ZERO);
        order.setReceivedAmount(BigDecimal.ZERO);
        order.setSettleStatus(AssetSettleStatusEnum.NONE.getValue());
        requireRowsForSave(reqVo.getDetails(), user.getOrgId());
        baseMapper.insert(order);
        rebuildDetails(disposeOrderId, reqVo.getDetails(), user, true);
        refreshTotalAmount(disposeOrderId, user.getOrgId());
        saveDisposeFiles(reqVo.getFileReq(), disposeOrderId);
        return order;
    }

    /**
     * 提交的修改分支：复用可编辑校验，头表按可清空列更新（不重置流程状态与收款进度），返回本次组装的头实体供审批取单号
     *
     * @param reqVo 入参
     * @param user  登录人
     * @return 头实体
     */
    private AssetDisposeOrder updateForSubmit(AssetDisposeOrderReqVo reqVo, SecurityUserInfo user) {
        AssetDisposeOrderBaseVo base = reqVo.getBase();
        AssetDisposeOrder order = requireEditableOrder(base.getDisposeOrderId(), user);
        AssetDisposeOrder head = buildHead(base, user, order);
        requireRowsForSave(reqVo.getDetails(), user.getOrgId());
        baseMapper.update(head, clearableWrapper(base, order.getDisposeOrderId()));
        rebuildDetails(order.getDisposeOrderId(), reqVo.getDetails(), user, true);
        refreshTotalAmount(order.getDisposeOrderId(), user.getOrgId());
        saveDisposeFiles(reqVo.getFileReq(), order.getDisposeOrderId());
        return head;
    }

    /**
     * 取可编辑单据并校验：主键为空抛 94140，取数走权限闸门（无权或单据不存在抛 94003），
     * 流程状态不在可重新提交集合（4 未提交、2 审批驳回、7 审批拒绝）抛 94141
     *
     * @param disposeOrderId 处置单id
     * @param user           登录人
     * @return 可编辑的单据
     */
    private AssetDisposeOrder requireEditableOrder(Long disposeOrderId, SecurityUserInfo user) {
        if (ObjectUtil.isEmpty(disposeOrderId)) {
            throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_ID_NOT_NULL);
        }
        AssetDisposeOrder order = assetDataScopeService.requireDisposeOrder(disposeOrderId);
        if (!Boolean.TRUE.equals(PcsFlowStateEnum.canResubmit(order.getFlowStatus()))) {
            throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_STATUS_CANNOT_EDIT);
        }
        return order;
    }

    /**
     * 明细覆盖式重建：先清旧行的分类关联再删旧行（rel 表无级联，留孤儿行会让分类删除校验误判被引用）。
     * assetId 为空的整行直接丢掉——空行落库只会在列表里出现「没有资产的处置明细」，
     * 提交时报的行号还会和前端界面对不上。
     * 资产快照取档案当前值，原值/净值/残值取档案财务子表，入参里的同名字段一律不作数
     *
     * @param disposeOrderId 处置单id
     * @param rows           明细入参
     * @param user           登录人
     * @param checkCategory  是否校「分类必须命中档案挂载的本级」：提交链路 true，暂存链路 false
     */
    private void rebuildDetails(Long disposeOrderId, List<AssetDisposeDetailReqVo> rows, SecurityUserInfo user,
                                boolean checkCategory) {
        List<AssetDisposeDetail> oldRows = selectDetails(CollUtil.toList(disposeOrderId), user.getOrgId());
        if (CollUtil.isNotEmpty(oldRows)) {
            categoryRelService.removeByHost(oldRows.stream().map(AssetDisposeDetail::getDisposeDetailId).toList(),
                    DISPOSE_HOST_TYPE);
            assetDisposeDetailMapper.delete(new LambdaQueryWrapper<AssetDisposeDetail>()
                    .eq(AssetDisposeDetail::getDisposeOrderId, disposeOrderId));
        }
        List<AssetDisposeDetailReqVo> validRows = CollUtil.emptyIfNull(rows).stream()
                .filter(row -> ObjectUtil.isNotEmpty(row.getAssetId())).toList();
        if (CollUtil.isEmpty(validRows)) {
            return;
        }
        Set<Long> assetIds = validRows.stream().map(AssetDisposeDetailReqVo::getAssetId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, AssetInfo> assetMap = mapArchives(assetIds, user.getOrgId());
        Map<Long, AssetInfoMgr> mgrMap = mapArchiveMgr(assetIds, user.getOrgId());
        Map<Long, AssetInfoFinance> financeMap = mapArchiveFinance(assetIds, user.getOrgId());
        // 明细分类取前端单值（未传回退档案首个末级分类）；本级归属只在提交链路拦，与「暂存只校资产真伪」既有口径一致
        Map<Long, List<Long>> assetCategoryMap = categoryRelService.mapCategoryIdsByHost(assetIds, ASSET_HOST_TYPE,
                user.getOrgId());
        Map<Long, Long> firstLeafMap = assetCategoryService.mapFirstLeafCategory(assetCategoryMap);
        List<AssetDisposeDetail> details = new ArrayList<>(validRows.size());
        Map<Long, List<Long>> categoryByDetail = new HashMap<>(validRows.size());
        // 行号按入参原始下标数，跳过的空行也占号——报出去的行号才是前端表格里的那一行
        int rowNo = 0;
        for (AssetDisposeDetailReqVo row : rows) {
            rowNo++;
            if (ObjectUtil.isEmpty(row.getAssetId())) {
                continue;
            }
            AssetDisposeDetail detail = buildDetail(disposeOrderId, row, assetMap.get(row.getAssetId()),
                    mgrMap.get(row.getAssetId()), financeMap.get(row.getAssetId()), user);
            details.add(detail);
            Long categoryId = assetSubmitValidator.resolveDetailCategoryId(row.getCategoryId(),
                    assetCategoryMap.get(row.getAssetId()), firstLeafMap.get(row.getAssetId()), rowNo, checkCategory);
            if (ObjectUtil.isNotEmpty(categoryId)) {
                categoryByDetail.put(detail.getDisposeDetailId(), CollUtil.toList(categoryId));
            }
        }
        assetDisposeDetailMapper.insertBatchSomeColumn(details);
        categoryRelService.saveRelBatch(categoryByDetail, DISPOSE_HOST_TYPE, user.getOrgId(), user.getTenantId());
    }

    /**
     * 单行明细装配：编码/名称/规格取档案主表，存放地点取档案管理子表（明细入参没有地点，前端改了档案才看得到），
     * 原值/净值/残值取档案财务子表，损益额按前端传值原样落库（服务端不重算）。
     * 主键在此赋雪花id，不能等 MP 插入时回填——调用方在 insertBatchSomeColumn 之前就要拿它建分类关联映射
     *
     * @param disposeOrderId 处置单id
     * @param row            明细入参
     * @param asset          档案主表行
     * @param mgr            档案管理信息行
     * @param finance        档案财务信息行
     * @param user           登录人
     * @return 待落库明细（已赋雪花id）
     */
    private AssetDisposeDetail buildDetail(Long disposeOrderId, AssetDisposeDetailReqVo row, AssetInfo asset,
                                           AssetInfoMgr mgr, AssetInfoFinance finance, SecurityUserInfo user) {
        AssetDisposeDetail detail = new AssetDisposeDetail();
        detail.setDisposeDetailId(IdWorker.getId());
        detail.setDisposeOrderId(disposeOrderId);
        detail.setAssetId(row.getAssetId());
        detail.setAssetCode(Objects.isNull(asset) ? null : asset.getBillCode());
        detail.setAssetName(Objects.isNull(asset) ? null : asset.getAssetName());
        detail.setSpecModel(Objects.isNull(asset) ? null : asset.getSpecModel());
        detail.setLocation(blankToEmpty(mgr == null ? null : mgr.getLocation()));
        detail.setOriginalValue(Objects.isNull(finance) ? null : finance.getOriginalValue());
        detail.setNetValue(Objects.isNull(finance) ? null : finance.getNetValue());
        detail.setResidualValue(Objects.isNull(finance) ? null : finance.getResidualValue());
        detail.setDisposeAmount(row.getDisposeAmount());
        detail.setProfitLossAmount(row.getProfitLossAmount());
        detail.setDisposeMethod(row.getDisposeMethod());
        detail.setDisposeReason(row.getDisposeReason());
        detail.setRemark(blankToEmpty(row.getRemark()));
        detail.setOrgId(user.getOrgId());
        detail.setTenantId(user.getTenantId());
        return detail;
    }

    /**
     * 头表总额重算：按库里的明细 SUM 覆盖写入。
     * 放在明细重建之后、附件保存之前，与明细同一事务，保证头金额永远等于明细合计
     *
     * @param disposeOrderId 处置单id
     * @param orgId          组织id
     */
    private void refreshTotalAmount(Long disposeOrderId, Long orgId) {
        BigDecimal total = defaultAmount(assetDisposeDetailMapper.sumDisposeAmount(disposeOrderId, orgId));
        baseMapper.update(null, new LambdaUpdateWrapper<AssetDisposeOrder>()
                .set(AssetDisposeOrder::getTotalAmount, total)
                .eq(AssetDisposeOrder::getDisposeOrderId, disposeOrderId)
                .eq(AssetDisposeOrder::getOrgId, orgId));
    }

    /**
     * 处置附件落库：objType 由服务端强制成 208，入参传什么都不作数；
     * 单个附件位一次只收一条新增文件以外的通用更新（updateFileList）整单拒绝——通用实现按 relatedId
     * 直接 updateBatchById，放过来就能改到别的单据的关联行上。
     * 不传 fileReq 即不动既有附件，清空由前端提交 deleteIdList 完成
     *
     * @param fileReq        附件入参
     * @param disposeOrderId 处置单id
     */
    private void saveDisposeFiles(BizFileReq fileReq, Long disposeOrderId) {
        if (Objects.isNull(fileReq)) {
            return;
        }
        if (CollUtil.isNotEmpty(fileReq.getUpdateFileList())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        fileReq.setObjType(DISPOSE_FILE_OBJ_TYPE);
        fileReq.setDeleteIdList(ownFileRelatedIds(disposeOrderId, fileReq.getDeleteIdList()));
        sysFileService.updateFileRelated(CollUtil.toList(fileReq), disposeOrderId);
    }

    /**
     * 通用附件的删除只按 relatedId 删、不带 objId/objType 条件，把别人单据的 relatedId 塞进来就会删掉那行，
     * 所以先按「本单 + 208」查一遍，只留这次确实属于本单的 id（越界的静默丢弃，不额外报错）
     *
     * @param disposeOrderId 处置单id
     * @param requested      前端提交的 relatedId 集合
     * @return 本次可删的 relatedId
     */
    private List<Long> ownFileRelatedIds(Long disposeOrderId, List<Long> requested) {
        if (CollUtil.isEmpty(requested)) {
            return requested;
        }
        return sysFileRelatedService.list(new LambdaQueryWrapper<SysFileRelated>()
                        .select(SysFileRelated::getRelatedId)
                        .eq(SysFileRelated::getObjId, disposeOrderId)
                        .eq(SysFileRelated::getObjType, DISPOSE_FILE_OBJ_TYPE)
                        .in(SysFileRelated::getRelatedId, requested))
                .stream().map(SysFileRelated::getRelatedId).toList();
    }

    /**
     * 头表赋值：文本按空串落库（MP 默认更新策略跳过 null，置 null 会让前端清空无效），
     * 制单人缺省取当前登录人。处置日期不兜当天——它是资产实际退出/变卖的事实日期，
     * 后端代填等于凭空造出一个没发生过的处置日期，留空由人自己补
     *
     * @param base 头表入参
     * @param user 登录人
     * @return 仅含入参字段的头实体
     */
    private AssetDisposeOrder buildOrder(AssetDisposeOrderBaseVo base, SecurityUserInfo user) {
        AssetDisposeOrder order = new AssetDisposeOrder();
        // 单据日期只在新增落库时兜当天：asset_dispose_order.bill_date 是 NOT NULL，
        // 暂存不校必填，留空会直接撞非空约束；编辑走 buildHead，会把库里的原值摆回来
        order.setBillDate(ObjectUtil.defaultIfNull(base.getBillDate(), DateUtil.date()));
        order.setPreparedBy(ObjectUtil.defaultIfNull(base.getPreparedBy(), user.getUserId()));
        order.setPreparedName(blankToEmpty(defaultText(base.getPreparedName(), user.getRealName())));
        order.setPreparedDeptId(base.getPreparedDeptId());
        order.setPreparedDeptName(blankToEmpty(base.getPreparedDeptName()));
        order.setDisposeDate(base.getDisposeDate());
        order.setExecUserId(base.getExecUserId());
        order.setExecUserName(blankToEmpty(base.getExecUserName()));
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
    private AssetDisposeOrder buildHead(AssetDisposeOrderBaseVo base, SecurityUserInfo user,
                                        AssetDisposeOrder existing) {
        AssetDisposeOrder head = buildOrder(base, user);
        head.setDisposeOrderId(existing.getDisposeOrderId());
        head.setBillDate(ObjectUtil.defaultIfNull(existing.getBillDate(), DateUtil.date()));
        String custom = CharSequenceUtil.trim(base.getBillCode());
        head.setBillCode(CharSequenceUtil.isEmpty(custom)
                ? existing.getBillCode()
                : resolveBillCode(custom, existing.getDisposeOrderId(), user, existing.getBillCode()));
        return head;
    }

    /**
     * 更新条件：MP 默认更新策略会跳过 null 字段，可清空的单选/日期列必须显式置 NULL，
     * 否则「先填后清」在前端表现为清空无效。单据日期不参与（见 {@link #buildHead}）且本列 NOT NULL。
     * 总额由 {@link #refreshTotalAmount} 重算，已收金额与收款状态由收款链路回写，编辑都不许碰
     *
     * @param base           头表入参
     * @param disposeOrderId 主键
     * @return 更新包装器
     */
    private LambdaUpdateWrapper<AssetDisposeOrder> clearableWrapper(AssetDisposeOrderBaseVo base, Long disposeOrderId) {
        return new LambdaUpdateWrapper<AssetDisposeOrder>()
                .eq(AssetDisposeOrder::getDisposeOrderId, disposeOrderId)
                .set(Objects.isNull(base.getDisposeDate()), AssetDisposeOrder::getDisposeDate, null)
                .set(Objects.isNull(base.getExecUserId()), AssetDisposeOrder::getExecUserId, null);
    }

    /**
     * 按主键回写流程状态，同时手工刷新更新人/更新时间（wrapper 的 set 不走字段自动填充）
     *
     * @param disposeOrderId 处置单id
     * @param flowStatus     目标流程状态
     */
    private void updateFlowStatus(Long disposeOrderId, Integer flowStatus) {
        update(new LambdaUpdateWrapper<AssetDisposeOrder>()
                .set(AssetDisposeOrder::getFlowStatus, flowStatus)
                .set(AssetDisposeOrder::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(AssetDisposeOrder::getUpdateTime, new Date())
                .eq(AssetDisposeOrder::getDisposeOrderId, disposeOrderId));
    }

    /**
     * 组装发起审批的入参：流程模型id、单据主键与单号、制单人/制单部门、制单日期、单据类型，整单实体作为业务表单数据
     *
     * @param order 处置单
     * @return 流程提交参数
     */
    private PcsSubmitParam buildSubmitParam(AssetDisposeOrder order) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(order.getInstanceId());
        param.setFormId(order.getDisposeOrderId());
        param.setFormCode(order.getBillCode());
        param.setPreparedBy(order.getPreparedBy());
        param.setPreparedName(order.getPreparedName());
        param.setDeptId(order.getPreparedDeptId());
        param.setDeptName(order.getPreparedDeptName());
        param.setBillDate(order.getBillDate());
        param.setBillType(BizSourceBillTypeEnum.ASSET_DISPOSE_ORDER.getValue());
        param.setBizFormData(order);
        return param;
    }

    /**
     * 删除资格校验：任一单据的流程状态不在可删集合（4 未提交、2 审批驳回）内即抛 94142，整批拒绝
     *
     * @param orders 已通过权限校验的待删单据
     */
    private void requireDeletable(List<AssetDisposeOrder> orders) {
        boolean blocked = orders.stream().anyMatch(order -> !DELETABLE_FLOW_STATES.contains(order.getFlowStatus()));
        if (blocked) {
            throw new ServiceException(AssetErrorCode.ASSET_DISPOSE_STATUS_CANNOT_DELETE);
        }
    }

    /**
     * 按单据取明细，org 由调用方给：审批回调链路里登录人是审批人，不能按登录人组织取
     *
     * @param disposeOrderIds 处置单id集合，空入参返回空列表
     * @param orgId           单据所属组织
     * @return 明细列表
     */
    private List<AssetDisposeDetail> selectDetails(Collection<Long> disposeOrderIds, Long orgId) {
        if (CollUtil.isEmpty(disposeOrderIds)) {
            return new ArrayList<>();
        }
        return assetDisposeDetailMapper.selectList(new LambdaQueryWrapper<AssetDisposeDetail>()
                .in(AssetDisposeDetail::getDisposeOrderId, disposeOrderIds)
                .eq(AssetDisposeDetail::getOrgId, orgId));
    }

    /**
     * 批量取回本页单据的明细并按单分组（生成收款单预填时要用到资产名与处置方式）
     *
     * @param disposeOrderIds 处置单id集合
     * @param orgId           组织id
     * @return 处置单id -> 明细列表
     */
    private Map<Long, List<AssetDisposeDetail>> mapDetailsByOrder(Collection<Long> disposeOrderIds, Long orgId) {
        return selectDetails(disposeOrderIds, orgId).stream()
                .collect(Collectors.groupingBy(AssetDisposeDetail::getDisposeOrderId));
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
     * 档案财务信息批量取回（原值/净值/残值快照来源，处置明细上这三个数是损益口径的基础）
     *
     * @param assetIds 档案id集合
     * @param orgId    组织id
     * @return 档案id -> 财务信息
     */
    private Map<Long, AssetInfoFinance> mapArchiveFinance(Collection<Long> assetIds, Long orgId) {
        if (CollUtil.isEmpty(assetIds)) {
            return MapUtil.newHashMap();
        }
        return assetInfoFinanceMapper.selectList(new LambdaQueryWrapper<AssetInfoFinance>()
                        .in(AssetInfoFinance::getAssetId, assetIds)
                        .eq(AssetInfoFinance::getOrgId, orgId))
                .stream().collect(Collectors.toMap(AssetInfoFinance::getAssetId, item -> item, (first, second) -> first));
    }

    /**
     * 列表/漏斗的统一前置：org 锚定登录人、日期补齐、关键字去空格、左树分类展开子集。
     * 角色数据范围由 Mapper 方法上的 @AccessControl 注入，排序由 XML 的 disposeOrderBy 片段决定，均不在此处
     *
     * @param pageVo 入参（原地写入后端注入字段）
     * @return false 表示条件已确定查不到数据，调用方直接返回空结果
     */
    private boolean prepareQuery(AssetDisposeOrderPageVo pageVo) {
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
     * 列表补显：明细资产名称保留重名，处置方式与处置原因去重后逗号拼接，并补创建人姓名，
     * 整页只查一次明细
     *
     * @param records 分页记录
     */
    private void fillListRecords(List<AssetDisposeOrderListResp> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> orderIds = records.stream().map(AssetDisposeOrderListResp::getDisposeOrderId).toList();
        Map<Long, List<AssetDisposeDetail>> detailsByOrder = mapDetailsByOrder(orderIds,
                SecurityUtil.getUser().getOrgId());
        Map<Long, String> userNameMap = mapUserNames(records.stream()
                .map(AssetDisposeOrderListResp::getCreateBy).collect(Collectors.toSet()));
        for (AssetDisposeOrderListResp record : records) {
            List<AssetDisposeDetail> details = detailsByOrder.getOrDefault(record.getDisposeOrderId(),
                    new ArrayList<>());
            record.setAssetNames(details.stream()
                    .map(detail -> CharSequenceUtil.emptyIfNull(detail.getAssetName()))
                    .collect(Collectors.joining(NAMES_SEPARATOR)));
            record.setDisposeMethod(joinDistinct(details, detail -> AssetDisposeMethodEnum.getDesc(detail.getDisposeMethod())));
            record.setDisposeReason(joinDistinct(details, detail -> AssetDisposeReasonEnum.getDesc(detail.getDisposeReason())));
            record.setCreateName(userNameMap.get(record.getCreateBy()));
        }
    }

    /**
     * 明细某列的展示值去重拼接（null 与空串不参与）
     *
     * @param details  明细行
     * @param provider 取值函数
     * @return 逗号拼接的文本
     */
    private String joinDistinct(List<AssetDisposeDetail> details, Function<AssetDisposeDetail, String> provider) {
        Set<String> values = CollUtil.emptyIfNull(details).stream().map(provider)
                .filter(CharSequenceUtil::isNotEmpty).collect(Collectors.toCollection(LinkedHashSet::new));
        return String.join(NAMES_SEPARATOR, values);
    }

    /**
     * 明细实体转响应，并批量补分类id与分类全路径名（明细分类是前端选定值，缺省取档案首个末级分类，来源见 rebuildDetails）
     *
     * @param details 明细实体
     * @return 明细响应列表
     */
    private List<AssetDisposeDetailResp> toDetailResp(List<AssetDisposeDetail> details) {
        if (CollUtil.isEmpty(details)) {
            return new ArrayList<>();
        }
        List<AssetDisposeDetailResp> records = details.stream().map(detail -> {
            AssetDisposeDetailResp resp = new AssetDisposeDetailResp();
            BeanUtil.copyProperties(detail, resp);
            return resp;
        }).collect(Collectors.toList());
        List<Long> detailIds = records.stream().map(AssetDisposeDetailResp::getDisposeDetailId).toList();
        Map<Long, List<Long>> hostCategoryMap = categoryRelService.mapCategoryIdsByHost(detailIds, DISPOSE_HOST_TYPE);
        Map<Long, String> selfNameMap = assetCategoryService.mapCategorySelfNames(hostCategoryMap.values().stream()
                .flatMap(Collection::stream).filter(Objects::nonNull).collect(Collectors.toSet()));
        for (AssetDisposeDetailResp record : records) {
            Long categoryId = firstCategoryOf(hostCategoryMap.get(record.getDisposeDetailId()));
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
    private long pageNum(AssetDisposeOrderPageVo pageVo) {
        return ObjectUtil.defaultIfNull(pageVo.getPageNum(), CommonConstants.DEFAULT_PAGE_NUM).longValue();
    }

    /**
     * 分页参数：缺省每页 10 条
     *
     * @param pageVo 入参
     * @return 每页条数
     */
    private long pageSize(AssetDisposeOrderPageVo pageVo) {
        return ObjectUtil.defaultIfNull(pageVo.getPageSize(), CommonConstants.DEFAULT_PAGE_SIZE).longValue();
    }

    /**
     * 漏斗候选值分页参数：入参与列表同一套，缺省第 1 页 10 条（条数由前端控制）
     *
     * @param pageVo 入参
     * @param <T>    候选值类型
     * @return 分页对象
     */
    private <T> Page<T> funnelPage(AssetDisposeOrderPageVo pageVo) {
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
                SysRuleBillCodeEnum.ASSET_DISPOSE_ORDER,
                BizSourceBillTypeEnum.ASSET_DISPOSE_ORDER,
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
     * 金额兜底：库里金额列为 NOT NULL DEFAULT 0，入参与汇总都可能带进 null，统一成 0 再比较
     *
     * @param amount 原值
     * @return 非 null 金额
     */
    private BigDecimal defaultAmount(BigDecimal amount) {
        return ObjectUtil.defaultIfNull(amount, BigDecimal.ZERO);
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
}
