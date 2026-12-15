package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.asset.service.AssetDisposeOrderService;
import com.huake.erp.asset.util.AssetDisposeReceiptLockUtil;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.dao.FmsOtherReceiptMapper;
import com.huake.erp.fms.entity.FmsOtherPaymentReceipt;
import com.huake.erp.fms.entity.FmsOtherReceiptBase;
import com.huake.erp.fms.entity.FmsOtherReceiptParticulars;
import com.huake.erp.fms.vo.req.FmsOtherReceiptChoiceBillPageVo;
import com.huake.erp.fms.vo.req.FmsOtherReceiptFunnelPageVo;
import com.huake.erp.fms.vo.req.FmsOtherReceiptPageVo;
import com.huake.erp.fms.vo.req.FmsOtherReceiptUpsertVo;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptChoiceBillRespVo;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptDetailRespVo;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptParticularsRespVo;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptSubmitRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import org.jetbrains.annotations.Nullable;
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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;


@Service
public class FmsOtherReceiptService extends ServiceImpl<FmsOtherReceiptMapper, FmsOtherReceiptBase> {
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private FmsOtherReceiptParticularsService particularsService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private BizAfterSalesOrderService afterSalesOrderService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;

    @Resource
    private BizPurchaseOrderService purchaseOrderService;

    @Resource
    private I18nConverter i18nConverter;

    @Resource
    private AssetDisposeOrderService assetDisposeOrderService;

    @Resource
    private WmsOrderTraceService orderTraceService;

    /**
     * 其他收款单-分页
     *
     * @param selVo 请求数据
     * @return 开票申请数据
     */
    public BaseResult<Page<FmsOtherPaymentReceipt>> page(FmsOtherReceiptPageVo selVo) {
        if (ObjectUtil.isNotNull(selVo.getDocumentDateEnd())) {
            selVo.setDocumentDateEnd(DateUtil.endOfDay(selVo.getDocumentDateEnd()));
        }
        selVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<FmsOtherPaymentReceipt> page = new Page<>(selVo.getPageNum(), selVo.getPageSize());
        // 处理部门为空的情况
        List<Long> receiptIdList = selVo.getReceiptorIdList();
        if (CollUtil.isNotEmpty(receiptIdList)) {
            if (selVo.getReceiptorIdList().contains(NullDefaultConstants.NULL_LONG)) {
                selVo.setIncludeNullReceiptor(Boolean.TRUE);
                receiptIdList.remove(NullDefaultConstants.NULL_LONG);
                selVo.setReceiptorIdList(receiptIdList);
            }
        }
        // 处理部门为空的情况
        List<Long> receiptDeptIdList = selVo.getReceiptDeptIdList();
        if (CollUtil.isNotEmpty(receiptDeptIdList)) {
            if (selVo.getReceiptDeptIdList().contains(NullDefaultConstants.NULL_LONG)) {
                selVo.setIncludeNullDept(Boolean.TRUE);
                receiptDeptIdList.remove(NullDefaultConstants.NULL_LONG);
                selVo.setReceiptDeptIdList(receiptDeptIdList);
            }
        }
        return BaseResult.ofSuccess(baseMapper.page(page, selVo));
    }

    public BaseResult<List<FmsOtherReceiptParticularsRespVo>> particulars(Long id) {
        return BaseResult.ofSuccess(particularsService.getParticularsForListByReceiptId(id));
    }

    /**
     * 其他收款单-获取详情
     *
     * @param id 其他收款单id
     * @return 其他收款单详情
     */
    public BaseResult<FmsOtherReceiptDetailRespVo> detail(Long id) {
        FmsOtherReceiptDetailRespVo detailRespVo = new FmsOtherReceiptDetailRespVo();
        FmsOtherReceiptBase receiptBase = getById(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(receiptBase)
                || !Objects.equals(receiptBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_OTHER_PAYMENT_RECEIPT_NOT_EXISTS);
        }
        detailRespVo.setBase(receiptBase);

        // 更新收款明细
        List<FmsOtherReceiptParticulars> particulars = particularsService.getParticularsByReceiptId(id);
        List<Long> itemIds = particulars.stream().map(FmsOtherReceiptParticulars::getId).collect(Collectors.toList());
        // 获取明细附件信息
        Map<Long, List<BizFileResp>> fullFiles = fileRelatedSearchService.getFullFileMapByObjId(itemIds, FileObjTypeEnum.OTHER_RECEIPT_ORDER.getObjType());
        particulars.forEach(item -> item.setFileResps(fullFiles.get(item.getId())));
        detailRespVo.setParticularsList(particulars);

        return BaseResult.ofSuccess(detailRespVo);
    }

    /**
     * 其他收款单-新增
     *
     * @param upsertVo 参数
     * @return 是否新增成功
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.OTHER_RECEIPT, operateType = BizOrderOperateTypeEnum.INSERT)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(FmsOtherReceiptUpsertVo upsertVo) {
        FmsOtherReceiptBase receiptBase = upsertVo.getBase();
        // 数据校验
        SecurityUserInfo user = SecurityUtil.getUser();
        receiptBase.setId(IdWorker.getId());
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.OTHER_PAYMENT_RECEIPT, BizSourceBillTypeEnum.OTHER_PAYMENT_RECEIPT,
                receiptBase.getId(), receiptBase.getCode(), user.getOrgId(), user.getTenantId());
        receiptBase.setCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        receiptBase.setOrgId(user.getOrgId());
        // 已核销金额仅由退税核销流水维护，新增单据固定为0
        receiptBase.setWrittenOffAmount(BigDecimal.ZERO);

        // 收款明细处理
        List<FmsOtherReceiptParticulars> addParticularsList = upsertVo.getAddParticularsList();
        if (CollUtil.isNotEmpty(addParticularsList)) {
            addParticularsList.forEach(particulars -> {
                particulars.setId(IdWorker.getId());
                particulars.setReceiptBaseId(receiptBase.getId());
                BigDecimal baseCurrencyAmount = CurrencyRateConvertUtil.convert(receiptBase.getCurrencyName(), particulars.getAmount());
                particulars.setBaseCurrencyAmount(baseCurrencyAmount);
                particulars.setOrgId(user.getOrgId());
                particulars.setTenantId(user.getTenantId());

            });
            BigDecimal allParticularsAmount = addParticularsList.stream().map(FmsOtherReceiptParticulars::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            receiptBase.setAmount(allParticularsAmount);
            BigDecimal baseCurrencyAmount = CurrencyRateConvertUtil.convert(receiptBase.getCurrencyName(), allParticularsAmount);
            receiptBase.setBaseCurrencyAmount(baseCurrencyAmount);

            particularsService.saveBatch(addParticularsList);
            handleRelationFile(addParticularsList);
        }

        // 基础数据保存
        save(receiptBase);
        return BaseResult.ofSuccess();
    }

    /**
     * 其他收款单-编辑
     *
     * @param upsertVo 编辑参数
     * @return 是否编辑成功
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.OTHER_RECEIPT, operateType = BizOrderOperateTypeEnum.UPDATE, ids = "#upsertVo.base.id")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(FmsOtherReceiptUpsertVo upsertVo) {
        FmsOtherReceiptBase receiptBase = upsertVo.getBase();
        FmsOtherReceiptBase otherPaymentReceipt = getById(receiptBase.getId());
        BaseResult<Object> result = checkUpdateData(otherPaymentReceipt);
        if (Objects.nonNull(result)) {
            return result;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        if (CommonConstants.SYSTEM_BY.equals(otherPaymentReceipt.getCreateBy())) {
            SecurityUserInfo originalUser = user.getOriginalUser();
            receiptBase.setCreateBy(originalUser.getUserId());
            receiptBase.setCreateName(originalUser.getRealName());
        }
        if (receiptBase.getFlowState().equals(PcsFlowStateEnum.REJECTED.getCode())) {
            receiptBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        receiptBase.setUpdateBy(user.getUserId());
        receiptBase.setUpdateTime(new Date());
        // 收款明细变更
        List<FmsOtherReceiptParticulars> addParticularsList = upsertVo.getAddParticularsList();
        if (CollUtil.isNotEmpty(addParticularsList)) {
            addParticularsList.forEach(particulars -> {
                particulars.setId(IdWorker.getId());
                particulars.setReceiptBaseId(receiptBase.getId());
                BigDecimal baseCurrencyAmount = CurrencyRateConvertUtil.convert(receiptBase.getCurrencyName(), particulars.getAmount());
                particulars.setBaseCurrencyAmount(baseCurrencyAmount);
                particulars.setOrgId(user.getOrgId());
                particulars.setTenantId(user.getTenantId());
            });
            particularsService.saveBatch(addParticularsList);
            // 附件处理
            handleRelationFile(addParticularsList);
        }

        List<FmsOtherReceiptParticulars> editParticularsList = upsertVo.getEditParticularsList();
        if (CollUtil.isNotEmpty(editParticularsList)) {
            for (FmsOtherReceiptParticulars editParticulars : editParticularsList) {
                BigDecimal baseCurrencyAmount = CurrencyRateConvertUtil.convert(receiptBase.getCurrencyName(), editParticulars.getAmount());
                editParticulars.setBaseCurrencyAmount(baseCurrencyAmount);
            }
            particularsService.updateBatchById(editParticularsList);
            handleRelationFile(editParticularsList);
        }
        List<Long> deleteParticularsIds = upsertVo.getDeleteParticularsIds();
        if (CollUtil.isNotEmpty(deleteParticularsIds)) {
            particularsService.removeByIds(deleteParticularsIds);
            sysFileService.deleteFileByObjIds(deleteParticularsIds);
        }

        // 重新计算金额
        BigDecimal newParticularsAmounts = addParticularsList.stream().map(FmsOtherReceiptParticulars::getAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal oldParticularsAmounts = editParticularsList.stream().map(FmsOtherReceiptParticulars::getAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        receiptBase.setAmount(AmountUtil.addSevenPlaces(newParticularsAmounts, oldParticularsAmounts));
        // 已核销金额以库中累计值为准，作废前端回显值
        receiptBase.setWrittenOffAmount(otherPaymentReceipt.getWrittenOffAmount());
        updateById(receiptBase);
        return BaseResult.ofSuccess();
    }

    public void handleRelationFile(List<FmsOtherReceiptParticulars> expenseApplyItems) {
        List<BizFileReq> fileReqList = new ArrayList<>();
        for (FmsOtherReceiptParticulars expenseApplyItem : expenseApplyItems) {
            List<BizFileReq> fileReq = expenseApplyItem.getFileReq();
            if (CollUtil.isEmpty(fileReq)) {
                continue;
            }
            fileReq.forEach(f -> f.setObjId(expenseApplyItem.getId()));
            fileReqList.addAll(fileReq);
        }
        sysFileService.updateFileRelated(fileReqList);
    }

    /**
     * 其他收款单-批量删除
     *
     * @param ids 其他收款单id集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        List<FmsOtherReceiptBase> fmsOtherPaymentReceipts = this.listByIds(ids);
        if (!Objects.equals(fmsOtherPaymentReceipts.size(), ids.size())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_OTHER_PAYMENT_RECEIPT_EXISTS_NOT_DOCUMENT);
        }

        if (fmsOtherPaymentReceipts.stream().anyMatch(fms -> Objects.equals(fms.getDocumentStatus(),
                BizOrderStatusEnum.COMPLETED.getValue()))) {
            return BaseResult.ofFail(FmsErrorCode.FMS_OTHER_PAYMENT_RECEIPT_EXISTS_COMPLETED_STATUS);
        }
        removeBatchByIds(ids);
        // 删除溯源记录
        orderTraceService.delete(ids);
        return BaseResult.ofSuccess();
    }

    public BaseResult<FmsOtherReceiptSubmitRespVo> submitCheck(FmsOtherReceiptUpsertVo receipt) {
        FmsOtherReceiptSubmitRespVo respVo = new FmsOtherReceiptSubmitRespVo();
        FmsOtherReceiptBase receiptBase = receipt.getBase();
        // 前置校验：关联源单作废、关闭后，提交单据需要审核
        checkUnSupportOrder(receipt, receiptBase, respVo);
        // 处置来源的硬拦截：不满足直接抛业务异常给前端提示，不走 respVo 的「可以提交、仅提示」分支。
        // 这一步只读库、不上分布式锁，且本方法没有事务，读到的快照允许与随后提交的结果不一致；权威判定在 submit 的锁里再跑一次
        checkDisposeOrderReceipt(receipt, true);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 其他收款单-提交
     *
     * @param receipt 入参
     * @return 返回的信息
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(FmsOtherReceiptUpsertVo receipt) {
        FmsOtherReceiptBase receiptBase = receipt.getBase();
        // 处置来源先按处置单上分布式锁，再动数据库（锁的时机与释放见 AssetDisposeReceiptLockUtil）
        lockDisposeSourceReceipt(receipt);
        if (Objects.isNull(receiptBase.getId())) {
            insert(receipt);
        } else {
            BaseResult<Object> edited = edit(receipt);
            if (!edited.isSuccess()) {
                // 编辑校验没过（单据已完成、审批中、不是本人创建）就到此为止，不能接着改状态、起流程
                return edited;
            }
        }
        checkDisposeOrderReceipt(receipt, false);

        // 修改提交后的状态变更
        FmsOtherReceiptBase update = getById(receiptBase.getId());
        update.setDocumentStatus(BizOrderStatusEnum.EXECUTE.getValue());
        update.setFlowState(PcsFlowStateEnum.PENDING.getCode());
        // 重新设置设置本位币金额信息
        update.setBaseCurrencyAmount(CurrencyRateConvertUtil.convert(receiptBase.getCurrencyName(), receiptBase.getAmount()));
        updateById(update);

        // 提交时单据与源单的关系最终确定，重建溯源信息
        rebuildOrderTrace(update);

        //提交审核
        processOperation.createProcess(getPcsSubmitParam(update))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .setStateColumn(FmsOtherReceiptBase::getFlowState)
                .start();
        return BaseResult.ofSuccess();
    }

    /**
     * 处置来源收款单的提交串行化：按涉及的处置单id上分布式锁，锁拿到后才开始普通的读写数据库。
     * <p>
     * 涉及的处置单id = 请求明细的 ∪ 库里明细的：前端可能只回传改动过的行，只看请求会漏掉没动的行，
     * 只看库里又挡不住新增页直接提交（还没落库）。回读库里那一步用锁定读，普通读会把事务的一致性读快照
     * 在加锁之前建立，拿到锁之后的普通读就都读不到期间别人刚提交的单据；锁定读不参与快照，读到的就是当前值
     *
     * @param receipt 提交入参
     */
    private void lockDisposeSourceReceipt(FmsOtherReceiptUpsertVo receipt) {
        FmsOtherReceiptBase receiptBase = receipt.getBase();
        FmsOtherReceiptBase stored = Objects.isNull(receiptBase.getId()) ? null
                : getOne(new LambdaQueryWrapper<FmsOtherReceiptBase>()
                        .eq(FmsOtherReceiptBase::getId, receiptBase.getId())
                        .last("FOR UPDATE"));
        if (!resolveDisposeSource(receipt, stored)) {
            return;
        }
        Set<Long> disposeOrderIds = new HashSet<>();
        List<FmsOtherReceiptParticulars> requestParticulars = new ArrayList<>(CollUtil.emptyIfNull(receipt.getAddParticularsList()));
        requestParticulars.addAll(CollUtil.emptyIfNull(receipt.getEditParticularsList()));
        requestParticulars.stream().map(FmsOtherReceiptParticulars::getSourceBillId)
                .filter(Objects::nonNull).forEach(disposeOrderIds::add);
        if (Objects.nonNull(stored)) {
            particularsService.listByReceiptIdForUpdate(stored.getId()).stream()
                    .map(FmsOtherReceiptParticulars::getSourceBillId).filter(Objects::nonNull)
                    .forEach(disposeOrderIds::add);
        }
        if (CollUtil.isEmpty(disposeOrderIds)) {
            return;
        }
        AssetDisposeReceiptLockUtil.lockAllAfterTransaction(disposeOrderIds);
    }

    /**
     * 判定本次收款是不是处置来源，加锁与两道闸门共用同一判定（口径抄两遍必漂移）。
     * <p>
     * 已落库的单据以库里的源单类型为准，不允许请求改写历史单据的来源。库里还没有单据时（从处置单跳新增页
     * 直接提交）分三种：前端报了处置来源就直接认；报了别的来源就尊重它，不查资产侧；
     * 什么都没报（null 或历史默认值 0）才按请求明细的源单id反查处置单兜底。
     * <p>
     * 为什么只在「没报」时反查：{@code sourceBillType} 没有必填校验，漏传会让加锁与唯一性、金额两道闸门
     * 一起静默跳过，同一处置单就能提交多张收款单、金额顶超处置金额，所以这种必须兜。但对已经明确报了来源的
     * 单据也去反查，等于把资产表变成所有其他收款单提交的硬依赖——没部署资产表的环境里，
     * 物流结算等无关来源的提交会直接 500。处置单侧返回的新增页数据本身就带着处置来源，正常回传即可命中第一条。
     * <p>
     * 反查命中后要把源单类型纠正回处置单，否则单据会带着空来源落库，之后每次提交和审批回写都认不出它是处置来源
     *
     * @param receipt 提交入参
     * @param stored  库里的收款单，新增页直接提交时为 null
     * @return true 表示处置来源，需要走处置单的锁与闸门
     */
    private boolean resolveDisposeSource(FmsOtherReceiptUpsertVo receipt, FmsOtherReceiptBase stored) {
        Integer disposeBillType = BizSourceBillTypeEnum.ASSET_DISPOSE_ORDER.getValue();
        if (Objects.nonNull(stored)) {
            return Objects.equals(stored.getSourceBillType(), disposeBillType);
        }
        Integer sourceBillType = receipt.getBase().getSourceBillType();
        if (Objects.equals(sourceBillType, disposeBillType)) {
            return true;
        }
        if (Objects.nonNull(sourceBillType) && !Objects.equals(sourceBillType, NumberConstants.INTEGER_ZERO)) {
            return false;
        }
        List<FmsOtherReceiptParticulars> requestParticulars = new ArrayList<>(CollUtil.emptyIfNull(receipt.getAddParticularsList()));
        requestParticulars.addAll(CollUtil.emptyIfNull(receipt.getEditParticularsList()));
        Set<Long> sourceBillIds = requestParticulars.stream().map(FmsOtherReceiptParticulars::getSourceBillId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (CollUtil.isEmpty(assetDisposeOrderService.filterDisposeOrderIds(sourceBillIds))) {
            return false;
        }
        receipt.getBase().setSourceBillType(disposeBillType);
        return true;
    }

    /**
     * 处置来源收款单提交前的两道闸门，口径与处置单侧打开新增页时的判定共用，都委托到处置单侧：
     * 同一张处置单同时只能存在一张未完成的其他收款单（94157，本单除外），本次收款金额不能大于「处置金额 - 已收金额」（94159）。
     * 唯一性先跑——金额闸门只扣审核通过的收款单，先把在途单压到一张，两张各收一部分、双双通过审批把已收金额顶超处置金额的路就断了。
     * <p>
     * 明细口径按「提交落库后才会出现」的状态算：已落库的单据以库里的明细为底，叠加上本次请求的增删改。
     * 不能只读库——页面上的修改可能还没保存（提交预检的请求里带的就是改后的值），只读库会拿旧金额误拦；
     * 也不能只看请求——前端只回传改动过的行，未动的行只在库里。同一张处置单拆多行收款时金额合并后再比
     *
     * @param receipt  提交入参
     * @param preCheck true 表示这只是提交前的提示性校验（不锁处置单），false 表示提交那笔锁里的权威判定
     */
    private void checkDisposeOrderReceipt(FmsOtherReceiptUpsertVo receipt, boolean preCheck) {
        FmsOtherReceiptBase receiptBase = receipt.getBase();
        FmsOtherReceiptBase stored = Objects.isNull(receiptBase.getId()) ? null : getById(receiptBase.getId());
        if (!resolveDisposeSource(receipt, stored)) {
            return;
        }
        Map<Long, BigDecimal> amountByDisposeOrderId = resolveDisposeAmountByOrderId(receipt, stored);
        if (amountByDisposeOrderId.isEmpty()) {
            return;
        }
        assetDisposeOrderService.requireSingleOpenReceipt(amountByDisposeOrderId.keySet(), Objects.isNull(stored) ? null : stored.getId());
        if (preCheck) {
            assetDisposeOrderService.peekAmountWithinReceivable(amountByDisposeOrderId);
        } else {
            assetDisposeOrderService.requireAmountWithinReceivable(amountByDisposeOrderId);
        }
    }

    /**
     * 预测「若此刻提交，明细落库后」各处置单的收款金额合计。
     * <p>
     * 新增页直接提交（还没落库）只有 add 列表会落库；已落库单据按 edit() 的落库顺序在库内明细上应用增删改：
     * 先删、再按 id 字段级覆盖（edit 只带改动字段，amount/sourceBillId 为空时沿用库值）、最后追加新增行。
     * submit 里 edit() 会给 add 行就地赋好 id，所以 id 命中库内必须覆盖而不是再追加，同一请求重复计算的结果才一致
     *
     * @param receipt 提交入参
     * @param stored  库里的收款单，新增页直接提交时为 null
     * @return 处置单id -> 收款金额
     */
    private Map<Long, BigDecimal> resolveDisposeAmountByOrderId(FmsOtherReceiptUpsertVo receipt, FmsOtherReceiptBase stored) {
        if (Objects.isNull(stored)) {
            return sumAmountBySourceBillId(CollUtil.emptyIfNull(receipt.getAddParticularsList()));
        }
        Set<Long> deletedIds = new HashSet<>(CollUtil.emptyIfNull(receipt.getDeleteParticularsIds()));
        Map<Long, FmsOtherReceiptParticulars> effective = new HashMap<>();
        for (FmsOtherReceiptParticulars row : particularsService.getParticularsByReceiptId(stored.getId())) {
            if (!deletedIds.contains(row.getId())) {
                effective.put(row.getId(), row);
            }
        }
        for (FmsOtherReceiptParticulars edit : CollUtil.emptyIfNull(receipt.getEditParticularsList())) {
            FmsOtherReceiptParticulars origin = Objects.isNull(edit.getId()) ? null : effective.get(edit.getId());
            if (Objects.isNull(origin)) {
                // updateBatchById 对库里不存在的行不生效，不能按新增计入
                continue;
            }
            if (Objects.nonNull(edit.getAmount())) {
                origin.setAmount(edit.getAmount());
            }
            if (Objects.nonNull(edit.getSourceBillId())) {
                origin.setSourceBillId(edit.getSourceBillId());
            }
        }
        for (FmsOtherReceiptParticulars add : CollUtil.emptyIfNull(receipt.getAddParticularsList())) {
            effective.put(Objects.isNull(add.getId()) ? IdWorker.getId() : add.getId(), add);
        }
        return sumAmountBySourceBillId(effective.values());
    }

    private Map<Long, BigDecimal> sumAmountBySourceBillId(Collection<FmsOtherReceiptParticulars> particulars) {
        Map<Long, BigDecimal> amountBySourceBillId = new HashMap<>();
        for (FmsOtherReceiptParticulars item : particulars) {
            if (Objects.isNull(item.getSourceBillId())) {
                continue;
            }
            amountBySourceBillId.merge(item.getSourceBillId(), ObjectUtil.defaultIfNull(item.getAmount(), BigDecimal.ZERO), BigDecimal::add);
        }
        return amountBySourceBillId;
    }

    /**
     * 重建其他收款单溯源信息(前置订单为明细的来源单据)
     *
     * @param receiptBase 其他收款单
     */
    private void rebuildOrderTrace(FmsOtherReceiptBase receiptBase) {
        orderTraceService.delete(receiptBase.getId());
        List<FmsOtherReceiptParticulars> particulars = particularsService.getParticularsByReceiptId(receiptBase.getId());
        List<WmsOrderTrace> traces = new ArrayList<>();
        for (FmsOtherReceiptParticulars receiptParticulars : particulars) {
            WmsOrderTrace trace = new WmsOrderTrace();
            trace.setOrderId(receiptBase.getId());
            trace.setOrderCode(receiptBase.getCode());
            trace.setOrderType(BizSourceBillTypeEnum.OTHER_PAYMENT_RECEIPT.getValue());
            trace.setPreOrderId(receiptParticulars.getSourceBillId());
            traces.add(trace);
        }
        orderTraceService.insertBatch(traces);
    }

    @Nullable
    private void checkUnSupportOrder(FmsOtherReceiptUpsertVo receipt,
                                     FmsOtherReceiptBase receiptBase,
                                     FmsOtherReceiptSubmitRespVo respVo) {
        Integer sourceBillType = receiptBase.getSourceBillType();
        List<FmsOtherReceiptParticulars> addParticularsList = receipt.getAddParticularsList();
        List<FmsOtherReceiptParticulars> editParticularsList = receipt.getEditParticularsList();

        List<Integer> status = new ArrayList<>();
        status.add(BizOrderStatusEnum.CLOSED.getValue());
        status.add(BizOrderStatusEnum.CANCELLED.getValue());

        List<Long> sourceOrderIds = new ArrayList<>();
        if (CollUtil.isNotEmpty(addParticularsList)) {
            List<Long> addSourceOrderIds = addParticularsList.stream().map(FmsOtherReceiptParticulars::getSourceBillId).toList();
            sourceOrderIds.addAll(addSourceOrderIds);
        }
        if (CollUtil.isNotEmpty(editParticularsList)) {
            List<Long> editSourceOrderIds = editParticularsList.stream().map(FmsOtherReceiptParticulars::getSourceBillId).toList();
            sourceOrderIds.addAll(editSourceOrderIds);
        }
        respVo.setIsSupportSubmit(Boolean.TRUE);
        // 售后
        if (Objects.equals(sourceBillType, BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            if (CollUtil.isNotEmpty(sourceOrderIds)) {
                List<BizAfterSalesOrder> afterSalesOrders = afterSalesOrderService.getAfterSalesOrdersByOrderIdsAndStatus(sourceOrderIds, status);
                if (CollUtil.isNotEmpty(afterSalesOrders)) {
                    respVo.setIsSupportSubmit(Boolean.FALSE);
                    String closedOrderStr = afterSalesOrders.stream()
                            .filter(item -> BizOrderStatusEnum.CLOSED.getValue().equals(item.getBillStatus()))
                            .map(BizAfterSalesOrder::getBillCode).collect(Collectors.joining(","));
                    respVo.setClosedOrderStr(closedOrderStr);
                    String cancelledOrderStr = afterSalesOrders.stream()
                            .filter(item -> BizOrderStatusEnum.CANCELLED.getValue()
                                    .equals(item.getBillStatus())).map(BizAfterSalesOrder::getBillCode)
                            .collect(Collectors.joining(","));
                    respVo.setCancelledOrderStr(cancelledOrderStr);
                }
            }
        }

        // 出口
        if (Objects.equals(sourceBillType, BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            if (CollUtil.isNotEmpty(sourceOrderIds)) {
                List<BizExportOrderBase> exportOrderBases = exportOrderBaseService.getExportOrdersByOrderIdsAndStatus(sourceOrderIds, status);
                if (CollUtil.isNotEmpty(exportOrderBases)) {
                    respVo.setIsSupportSubmit(Boolean.FALSE);
                    String closedOrderStr = exportOrderBases.stream()
                            .filter(item -> BizOrderStatusEnum.CLOSED.getValue().equals(item.getDocumentStatus()))
                            .map(BizExportOrderBase::getCode).collect(Collectors.joining(","));
                    respVo.setClosedOrderStr(closedOrderStr);
                    String cancelledOrderStr = exportOrderBases.stream()
                            .filter(item -> BizOrderStatusEnum.CANCELLED.getValue().equals(item.getDocumentStatus()))
                            .map(BizExportOrderBase::getCode)
                            .collect(Collectors.joining(","));
                    respVo.setCancelledOrderStr(cancelledOrderStr);
                }
            }
        }

        // 内销
        if (Objects.equals(sourceBillType, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            if (CollUtil.isNotEmpty(sourceOrderIds)) {
                List<BizDomesticOrderBase> domesticOrderBases = domesticOrderBaseService.getDomesticOrdersByOrderIdsAndStatus(sourceOrderIds, status);
                if (CollUtil.isNotEmpty(domesticOrderBases)) {
                    respVo.setIsSupportSubmit(Boolean.FALSE);
                    String closedOrderStr = domesticOrderBases.stream()
                            .filter(item -> BizOrderStatusEnum.CLOSED.getValue().equals(item.getOrderStatus()))
                            .map(BizDomesticOrderBase::getOrderCode).collect(Collectors.joining(","));
                    respVo.setClosedOrderStr(closedOrderStr);
                    String cancelledOrderStr = domesticOrderBases.stream()
                            .filter(item -> BizOrderStatusEnum.CANCELLED.getValue().equals(item.getOrderStatus()))
                            .map(BizDomesticOrderBase::getOrderCode).collect(Collectors.joining(","));
                    respVo.setCancelledOrderStr(cancelledOrderStr);
                }
            }
        }

        // 采购
        if (Objects.equals(sourceBillType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            if (CollUtil.isNotEmpty(sourceOrderIds)) {
                List<BizPurchaseOrderBase> purchaseOrderBases = purchaseOrderService.getPurchaseOrdersByOrderIdsAndStatus(sourceOrderIds, status);
                if (CollUtil.isNotEmpty(purchaseOrderBases)) {
                    respVo.setIsSupportSubmit(Boolean.FALSE);
                    String closedOrderStr = purchaseOrderBases.stream()
                            .filter(item -> BizOrderStatusEnum.CLOSED.getValue().equals(item.getOrderStatus()))
                            .map(BizPurchaseOrderBase::getOrderCode).collect(Collectors.joining(","));
                    respVo.setClosedOrderStr(closedOrderStr);
                    String cancelledOrderStr = purchaseOrderBases.stream()
                            .filter(item -> BizOrderStatusEnum.CANCELLED.getValue().equals(item.getOrderStatus()))
                            .map(BizPurchaseOrderBase::getOrderCode).collect(Collectors.joining(","));
                    respVo.setCancelledOrderStr(cancelledOrderStr);
                }
            }
        }
    }

    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.OTHER_RECEIPT, operateType = BizOrderOperateTypeEnum.APPROVAL_REJECT, ids = "#id")
    public PcsBizEventResult rejected(Long id) {
        FmsOtherReceiptBase receipt = getById(id);
        receipt.setFlowState(PcsFlowStateEnum.REJECTED.getCode());
        receipt.setDocumentStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        updateById(receipt);
        // 驳回后单据退回可编辑状态，溯源关系不再确定，删除溯源信息(重新提交时会重建)
        orderTraceService.delete(id);
        return PcsBizEventResult.success();
    }

    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.OTHER_RECEIPT, operateType = BizOrderOperateTypeEnum.APPROVAL_AGREE, ids = "#id")
    public PcsBizEventResult approved(Long id) {
        FmsOtherReceiptBase receipt = getById(id);
        receipt.setFlowState(PcsFlowStateEnum.AGREED.getCode());
        receipt.setDocumentStatus(BizOrderStatusEnum.COMPLETED.getValue());
        updateById(receipt);
        syncDisposeReceivedAmount(receipt);
        return PcsBizEventResult.success();
    }

    /**
     * 处置来源的收款单审批通过后，把源处置单的已收金额与收款状态重算回去。
     * 其它源单类型各有自己的核销链路，这里不代做；重算在处置单侧完成，本方法只负责把源单id交出去
     *
     * @param receipt 审批通过的收款单
     */
    private void syncDisposeReceivedAmount(FmsOtherReceiptBase receipt) {
        if (!Objects.equals(receipt.getSourceBillType(), BizSourceBillTypeEnum.ASSET_DISPOSE_ORDER.getValue())) {
            return;
        }
        List<Long> disposeOrderIds = particularsService.getParticularsByReceiptId(receipt.getId()).stream()
                .map(FmsOtherReceiptParticulars::getSourceBillId)
                .filter(Objects::nonNull).distinct().toList();
        assetDisposeOrderService.syncReceivedAmounts(disposeOrderIds, receipt.getOrgId());
    }

    public BaseResult<Object> countermandSubmit(Long id) {
        FmsOtherReceiptBase receipt = getById(id);
        if (Objects.isNull(receipt)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_OTHER_PAYMENT_RECEIPT_NOT_EXISTS);
        }
        BaseResult<Object> cancel = processOperation.cancel(id);
        if (cancel.isSuccess()) {
            receipt.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
            receipt.setDocumentStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
            updateById(receipt);
            // 撤销提交后单据退回草稿状态，溯源关系不再确定，删除溯源信息(重新提交时会重建)
            orderTraceService.delete(id);
        }
        return cancel;
    }

    private PcsSubmitParam getPcsSubmitParam(FmsOtherReceiptBase receipt) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(receipt.getInstanceId());
        p.setFormId(receipt.getId());
        p.setFormCode(receipt.getCode());
        p.setPreparedBy(receipt.getCreateBy());
        p.setPreparedName(receipt.getCreateName());
        p.setBillType(BizSourceBillTypeEnum.OTHER_PAYMENT_RECEIPT.getValue());
        p.setBizFormData(receipt);
        return p;
    }

    /**
     * 更新数据校验
     *
     * @param otherPaymentReceipt 修改的其他收款/付款单数据
     * @return 是否有误
     */
    private BaseResult<Object> checkUpdateData(FmsOtherReceiptBase otherPaymentReceipt) {
        if (Objects.isNull(otherPaymentReceipt)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_OTHER_PAYMENT_RECEIPT_NOT_EXISTS);
        }
        if (Objects.equals(otherPaymentReceipt.getDocumentStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_OTHER_PAYMENT_RECEIPT_COMPLETED_NOT_EDIT);
        }
        if (Objects.equals(otherPaymentReceipt.getDocumentStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_OTHER_PAYMENT_RECEIPT_EXECUTE_NOT_EDIT);
        }
        if (!Objects.equals(otherPaymentReceipt.getCreateBy(), SecurityUtil.getUser().getUserId())
                && !Objects.equals(otherPaymentReceipt.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_OTHER_PAYMENT_RECEIPT_NOT_MYSELF_NOT_EDIT);
        }
        return null;
    }

    public BaseResult<Page<DownListVo>> getCreatorFunnel(FmsOtherReceiptFunnelPageVo funnelPageVo) {
        if (ObjectUtil.isNotNull(funnelPageVo.getDocumentDateEnd())) {
            funnelPageVo.setDocumentDateEnd(DateUtil.endOfDay(funnelPageVo.getDocumentDateEnd()));
        }
        funnelPageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<DownListVo> page = new Page<>(funnelPageVo.getPageNum(), funnelPageVo.getPageSize());

        return BaseResult.ofSuccess(baseMapper.getCreatorFunnel(page, funnelPageVo));
    }

    public BaseResult<Page<DownListVo>> getReceiptorFunnel(FmsOtherReceiptFunnelPageVo funnelPageVo) {
        if (ObjectUtil.isNotNull(funnelPageVo.getDocumentDateEnd())) {
            funnelPageVo.setDocumentDateEnd(DateUtil.endOfDay(funnelPageVo.getDocumentDateEnd()));
        }
        funnelPageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<DownListVo> page = new Page<>(funnelPageVo.getPageNum(), funnelPageVo.getPageSize());
        Page<DownListVo> receiptorFunnel = baseMapper.getReceiptorFunnel(page, funnelPageVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (!receiptorFunnel.getRecords().isEmpty()) {
            for (DownListVo record : receiptorFunnel.getRecords()) {
                if (Objects.equals(record.getId(), NullDefaultConstants.NULL_LONG)) {
                    record.setId(NullDefaultConstants.NULL_LONG);
                    record.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            }
        }
        return BaseResult.ofSuccess(receiptorFunnel);
    }

    public BaseResult<Page<DownListVo>> getReceiptDeptFunnel(FmsOtherReceiptFunnelPageVo funnelPageVo) {
        if (ObjectUtil.isNotNull(funnelPageVo.getDocumentDateEnd())) {
            funnelPageVo.setDocumentDateEnd(DateUtil.endOfDay(funnelPageVo.getDocumentDateEnd()));
        }
        funnelPageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<DownListVo> page = new Page<>(funnelPageVo.getPageNum(), funnelPageVo.getPageSize());
        Page<DownListVo> deptFunnel = baseMapper.getReceiptDeptFunnel(page, funnelPageVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (!deptFunnel.getRecords().isEmpty()) {
            for (DownListVo record : deptFunnel.getRecords()) {
                if (Objects.equals(record.getId(), NullDefaultConstants.NULL_LONG)) {
                    record.setId(NullDefaultConstants.NULL_LONG);
                    record.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            }
        }
        return BaseResult.ofSuccess(deptFunnel);
    }

    public BaseResult<Page<DownListVo>> getCurrencyFunnel(FmsOtherReceiptFunnelPageVo funnelPageVo) {
        if (ObjectUtil.isNotNull(funnelPageVo.getDocumentDateEnd())) {
            funnelPageVo.setDocumentDateEnd(DateUtil.endOfDay(funnelPageVo.getDocumentDateEnd()));
        }
        funnelPageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<DownListVo> page = new Page<>(funnelPageVo.getPageNum(), funnelPageVo.getPageSize());

        return BaseResult.ofSuccess(baseMapper.getCurrencyFunnel(page, funnelPageVo));
    }

    public BaseResult<Page<DownListVo>> getSettlementMethodFunnel(FmsOtherReceiptFunnelPageVo funnelPageVo) {
        if (ObjectUtil.isNotNull(funnelPageVo.getDocumentDateEnd())) {
            funnelPageVo.setDocumentDateEnd(DateUtil.endOfDay(funnelPageVo.getDocumentDateEnd()));
        }
        funnelPageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<DownListVo> page = new Page<>(funnelPageVo.getPageNum(), funnelPageVo.getPageSize());

        return BaseResult.ofSuccess(baseMapper.getSettlementMethodFunnel(page, funnelPageVo));
    }

    public BaseResult<Page<FmsOtherReceiptChoiceBillRespVo>> choiceBill(FmsOtherReceiptChoiceBillPageVo pageVo) {
        Page<FmsOtherReceiptChoiceBillRespVo> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        pageVo.setOrgId(user.getOrgId());
        pageVo.setCurrentUserId(user.getUserId());
        Integer billType = pageVo.getBillType();
        pageVo.setBillStatusList(Arrays.asList(BizOrderStatusEnum.EXECUTE.getValue(),
                BizOrderStatusEnum.COMPLETED.getValue(),
                BizOrderStatusEnum.CLOSED.getValue(),
                BizOrderStatusEnum.TO_CANCEL.getValue(),
                BizOrderStatusEnum.TO_CLOSE.getValue()));

        // 售后服务单
        if (BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(billType)) {
            page = afterSalesOrderService.choiceBillForOtherReceipt(page, pageVo);
        }

        // 出口订单
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(billType)) {
            page = exportOrderBaseService.choiceBillOtherReceipt(page, pageVo);
        }
        // 内销订单
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(billType)) {
            page = domesticOrderBaseService.choiceBillOtherReceipt(page, pageVo);
        }
        // 采购订单
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(billType)) {
            page = purchaseOrderService.choiceBillOtherReceipt(page, pageVo);
        }

        return BaseResult.ofSuccess(page);
    }
}
