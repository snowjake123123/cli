package com.huake.erp.fms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.printutils.HtmlToPdfUtils;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.dao.FmsPaymentBillBaseMapper;
import com.huake.erp.fms.dao.FmsPaymentCancelBillMapper;
import com.huake.erp.fms.entity.FmsApplyBillRelationExpense;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsBorrowMoneyBillBase;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import com.huake.erp.fms.entity.FmsPaymentBillBase;
import com.huake.erp.fms.entity.FmsPaymentBillMergeRelation;
import com.huake.erp.fms.entity.FmsPaymentCancelBill;
import com.huake.erp.fms.entity.FmsPaymentRelationBill;
import com.huake.erp.fms.entity.FmsRefundApplyBillBase;
import com.huake.erp.fms.service.change.FmsInputInvoiceChangeService;
import com.huake.erp.fms.service.change.FmsPaymentApplyBillChangeService;
import com.huake.erp.fms.vo.req.FmsGeneratePaymentBillVo;
import com.huake.erp.fms.vo.req.FmsPaymentBillReqVo;
import com.huake.erp.fms.vo.req.FmsPaymentBillVo;
import com.huake.erp.fms.vo.resp.FmsPaymentBillDetailVo;
import com.huake.erp.fms.vo.resp.FmsPaymentBillListVo;
import com.huake.erp.fms.vo.resp.FmsPaymentBillPageVo;
import com.huake.erp.fms.vo.resp.FmsPaymentBillUserInfoVo;
import com.huake.erp.fms.vo.resp.FmsPaymentRelationBillRespVo;
import com.huake.erp.fms.vo.resp.cancel.FmsBillCheckCancelVo;
import com.huake.erp.fms.vo.resp.cancel.FmsPaymentBillCancelAmountVo;
import com.huake.erp.fms.vo.resp.cancel.FmsPaymentBillMergeVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.i18n.util.CommonI18nParamUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.enums.AttachmentTypeEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 付款单业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-29
 */
@Slf4j
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.PAYMENT_BILL_BANK_RECEIPT, FileObjTypeEnum.PAYMENT_BILL_FILE})
@PrintTemplateData(billType = SysRuleBillCodeEnum.PAYMENT_BILL, dataCode = "payment")
public class FmsPaymentBillBaseService extends ServiceImpl<FmsPaymentBillBaseMapper, FmsPaymentBillBase> implements IFileObjService, IBizPrintService {
    /**
     * 编码规则生成服务 SysRuleBillCodeEnum
     */
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private I18nConverter i18nConverter;
    /**
     * 付款单关联订单服务
     */
    @Resource
    private FmsPaymentRelationBillService relationBillService;
    /**
     * 文件上传服务
     */
    @Resource
    private SysFileService sysFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    /**
     * 审核服务
     */
    @Resource
    private ProcessOperation processOperation;
    /**
     * 合并付款单据关联信息服务
     */
    @Resource
    private FmsPaymentBillMergeRelationService mergeRelationService;
    /**
     * 付款单审核触发业务
     */
    @Resource
    private FmsPaymentBillApproveService paymentBillApproveService;
    /**
     * 订单溯源服务 BizSourceBillTypeEnum
     */
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private FmsPaymentApplyBillService paymentApplyBillService;
    @Resource
    private FmsPaymentApplyBillChangeService paymentApplyBillChangeService;
    @Resource
    private FmsExpenseApplyService expenseApplyService;
    @Resource
    private FmsExpenseApplyItemService expenseApplyItemService;
    @Resource
    private FmsPaymentCancelBillMapper paymentCancelBillMapper;
    @Resource
    private FmsApplyBillRelationOrderService applyBillRelationOrderService;
    @Resource
    private FmsRefundApplyBillService fmsRefundApplyBillService;
    @Resource
    private FmsBorrowMoneyBillService borrowMoneyBillService;
    @Resource
    private FmsApplyBillRelationExpenseService applyBillRelationExpenseService;

    @Resource
    private SysUserQueryService sysUserQueryService;

    @Resource
    private FmsInputInvoiceService inputInvoiceService;

    @Resource
    private FmsInputInvoiceChangeService fmsInputInvoiceChangeService;

    public static void setBaseCurrency(FmsPaymentBillBase paymentBillBase) {
        BigDecimal baseCurrencyPayableAmount = CurrencyRateConvertUtil
                .convert(paymentBillBase.getCurrencyName(), paymentBillBase.getPayableAmount());
        paymentBillBase.setBaseCurrencyPayableAmount(settingAmountFormat(baseCurrencyPayableAmount));
        BigDecimal baseCurrencyActuallyAmount = CurrencyRateConvertUtil
                .convert(paymentBillBase.getActuallyCurrencyName(), paymentBillBase.getActuallyAmount());
        paymentBillBase.setBaseCurrencyActuallyAmount(settingAmountFormat(baseCurrencyActuallyAmount));
    }

    /**
     * 生成付款单
     *
     * @param paymentBillVo 生成付款单参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void generate(FmsGeneratePaymentBillVo paymentBillVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        FmsPaymentBillBase paymentBillBase = new FmsPaymentBillBase();
        BeanUtils.copyProperties(paymentBillVo, paymentBillBase);
        paymentBillBase.setBillId(IdWorker.getId());
        paymentBillBase.setBillDate(new Date());
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PAYMENT_BILL, BizSourceBillTypeEnum.PAYMENT_BILL,
                paymentBillBase.getBillId(), "", user.getOrgId(), user.getTenantId());
        paymentBillBase.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        paymentBillBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        paymentBillBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        Locale locale = UserLocaleContextHolder.getLocale();
        paymentBillBase.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale));
        paymentBillBase.setCreateBy(CommonConstants.SYSTEM_BY);
        paymentBillBase.setActuallyAmount(settingAmountFormat(paymentBillVo.getPayableAmount()));
        paymentBillBase.setPayableAmount(settingAmountFormat(paymentBillVo.getPayableAmount()));
        paymentBillBase.setActuallyCurrencyId(paymentBillVo.getCurrencyId());
        paymentBillBase.setActuallyCurrencyName(paymentBillVo.getCurrencyName());
        paymentBillBase.setOrgId(user.getOrgId());
        // 设置本位币
        setBaseCurrency(paymentBillBase);
        // 生成付款单基础信息
        save(paymentBillBase);
        // 生成关联订单信息
        FmsPaymentRelationBill relationBill = paymentBillVo.getRelationBill();
        relationBill.setBillId(paymentBillBase.getBillId());
        relationBillService.save(relationBill);

        // 添加溯源信息
        orderTraceService.insert(BizSourceBillTypeEnum.PAYMENT_BILL, paymentBillBase.getBillId(),
                paymentBillBase.getBillCode(), relationBill.getRelationId());
        // 将付款申请单的附件带下来
        // 获取关联订单的附件信息
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjIdAndObjType(relationBill.getRelationId(), null);
        if (CollUtil.isNotEmpty(fileRespList)) {
            List<SysFileRelated> fileRelateds = fileRespList.stream().map(fileResp -> {
                SysFileRelated sysFileRelated = new SysFileRelated();
                BeanUtils.copyProperties(fileResp, sysFileRelated);
                sysFileRelated.setRelatedId(IdWorker.getId());
                sysFileRelated.setObjId(paymentBillBase.getBillId());
                sysFileRelated.setObjType(FileObjTypeEnum.PAYMENT_RELATION_BILL_FILE.getObjType());
                sysFileRelated.setCreateBy(user.getUserId());
                sysFileRelated.setCreateTime(new Date());
                return sysFileRelated;
            }).toList();
            BizFileReq bizFileReq = new BizFileReq();
            bizFileReq.setAddFileList(fileRelateds);
            bizFileReq.setObjType(FileObjTypeEnum.PAYMENT_RELATION_BILL_FILE.getObjType());
            bizFileReq.setObjId(paymentBillBase.getBillId());
            // 保存关联订单的附件信息
            sysFileService.updateFileRelated(bizFileReq);
        }
        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(paymentBillBase.getBillId(), paymentBillBase.getBillCode(), paymentBillVo.getWmsOrderRemark());
    }

    /**
     * 修改付款单
     *
     * @param id            付款单id
     * @param paymentBillVo 付款单参数实体类
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsPaymentBillBase.class, ids = "#id", statusColumn = "bill_status")
    public BaseResult<String> edit(Long id, FmsPaymentBillVo paymentBillVo) {
        FmsPaymentBillBase paymentBillBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(paymentBillBase)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        if (PcsFlowStateEnum.PENDING.getCode().equals(paymentBillBase.getFlowState())
            || PcsFlowStateEnum.AGREED.getCode().equals(paymentBillBase.getFlowState())
            || PcsFlowStateEnum.EMPTY.getCode().equals(paymentBillBase.getFlowState())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_UPDATE_OR_SUBMIT);
        }

        // 修改付款单基础信息
        BeanUtils.copyProperties(paymentBillVo, paymentBillBase);
        editPaymentBillBaseInfo(id, paymentBillBase);
        paymentBillBase.setSettlementMode(paymentBillVo.getSettlementMode());
        paymentBillBase.setSettlementModeId(paymentBillVo.getSettlementModeId());
        if (CharSequenceUtil.isBlank(paymentBillBase.getPaymentAccountId())) {
            paymentBillBase.setPaymentAccountId(null);
            paymentBillBase.setPaymentAccountName("");
        }
        updateById(paymentBillBase);
        //修改子单
        List<FmsPaymentBillMergeRelation> mergeRelations = mergeRelationService.list(new LambdaQueryWrapper<FmsPaymentBillMergeRelation>()
                .eq(FmsPaymentBillMergeRelation::getMergeBillId, id));
        if (CollUtil.isNotEmpty(mergeRelations)) {
            List<Long> subIds = mergeRelations.stream().map(FmsPaymentBillMergeRelation::getSourceBillId).toList();
            update(new LambdaUpdateWrapper<FmsPaymentBillBase>()
                    .set(FmsPaymentBillBase::getPaymentTime, paymentBillBase.getPaymentTime())
                    .set(FmsPaymentBillBase::getSettlementMode, paymentBillBase.getSettlementMode())
                    .set(FmsPaymentBillBase::getSettlementModeId, paymentBillBase.getSettlementModeId())
                    .set(FmsPaymentBillBase::getAbbreviation, paymentBillBase.getAbbreviation())
                    .set(FmsPaymentBillBase::getPaymentAccountId, paymentBillBase.getPaymentAccountId())
                    .set(FmsPaymentBillBase::getPaymentAccountName, paymentBillBase.getPaymentAccountName())
                    .set(FmsPaymentBillBase::getPaymentAccountNumber, paymentBillBase.getPaymentAccountNumber())
                    .set(FmsPaymentBillBase::getPaymentBank, paymentBillBase.getPaymentBank())
                    .set(FmsPaymentBillBase::getCreateBy, paymentBillBase.getCreateBy())
                    .set(FmsPaymentBillBase::getCreateName, paymentBillBase.getCreateName()).in(FmsPaymentBillBase::getBillId, subIds));
        }

        // 处理附件信息
        List<BizFileReq> fileReq = paymentBillVo.getFileReq();
        sysFileService.updateFileRelated(fileReq, id);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改付款单基础信息
     *
     * @param id              付款单id
     * @param paymentBillBase 付款单基础信息
     */
    private void editPaymentBillBaseInfo(Long id, FmsPaymentBillBase paymentBillBase) {
        if (PcsFlowStateEnum.REJECTED.getCode().equals(paymentBillBase.getFlowState())) {
            processOperation.disable(id);
            paymentBillBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        if (CommonConstants.SYSTEM_BY.equals(paymentBillBase.getCreateBy())) {
            paymentBillBase.setCreateBy(SecurityUtil.getUser().getUserId());
            paymentBillBase.setCreateName(SecurityUtil.getUser().getRealName());
        }
        setBaseCurrency(paymentBillBase);
    }

    /**
     * 付款单列表
     *
     * @param reqVo 查询参数
     * @return 付款单列表
     */
    public BaseResult<Page<FmsPaymentBillListVo>> listPaymentBill(FmsPaymentBillReqVo reqVo) {
        Page<FmsPaymentBillListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }

        Long orgId = SecurityUtil.getUser().getOrgId();
        reqVo.setOrgId(orgId);

        // 处理高级搜索中的关联单号
        // 对于关联单号的解释：关联单号需要追溯到付款单的上游的关联单据
        // 例如付款单的上游付款申请单 -> 付款申请单的关联单据采购订单，那么这个关联单号就是采购订单的单号
        if (CharSequenceUtil.isNotBlank(reqVo.getRelationCode())) {
            List<Long> paymentRelationIds = new LinkedList<>();
            // 如果关联单号不为空，根据单号查询关联的付款申请单
            List<FmsApplyBillRelationOrder> relationOrders =
                    applyBillRelationOrderService.list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                            .eq(FmsApplyBillRelationOrder::getRelationCode, reqVo.getRelationCode())
                            .eq(FmsApplyBillRelationOrder::getOrgId, orgId));
            if (CollUtil.isNotEmpty(relationOrders)) {
                // 可以从付款/退款申请单的关联单据中查询到相应数据
                List<Long> applyBillRelationOrderIds = relationOrders.stream()
                        .map(FmsApplyBillRelationOrder::getBillId).toList();
                paymentRelationIds.addAll(applyBillRelationOrderIds);
            }

            // 从费用报销单相关联单据中查询
            List<FmsExpenseApplyItem> expenseApplyList = expenseApplyItemService.list(new LambdaQueryWrapper<FmsExpenseApplyItem>()
                    .eq(FmsExpenseApplyItem::getSourceBillCode, reqVo.getRelationCode())
                    .eq(FmsExpenseApplyItem::getOrgId, orgId));
            if (CollUtil.isNotEmpty(expenseApplyList)) {
                List<Long> expenseApplyOrderIds = expenseApplyList.stream().map(FmsExpenseApplyItem::getApplyId).toList();
                paymentRelationIds.addAll(expenseApplyOrderIds);
            }

            if (CollUtil.isNotEmpty(paymentRelationIds)) {
                List<FmsPaymentRelationBill> paymentRelationOrders =
                        relationBillService.list(new LambdaQueryWrapper<FmsPaymentRelationBill>()
                                .in(FmsPaymentRelationBill::getRelationId, paymentRelationIds));
                if (CollUtil.isEmpty(paymentRelationOrders)) {
                    return BaseResult.ofSuccess(new Page<>());
                }
                List<Long> paymentBillIds = paymentRelationOrders.stream().map(FmsPaymentRelationBill::getBillId).toList();
                reqVo.setPaymentBillIds(paymentBillIds);
            } else {
                return BaseResult.ofSuccess(new Page<>());
            }
        }
        String nullI18nText = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());

        if (CollUtil.isNotEmpty(reqVo.getPaymentAccountName()) && reqVo.getPaymentAccountName().contains(nullI18nText)) {
            reqVo.getPaymentAccountName().add("");
        }
        Page<FmsPaymentBillListVo> iPage = baseMapper.listPaymentBill(page, reqVo);
        List<FmsPaymentBillListVo> records = iPage.getRecords();
        // 付款单ID集合
        List<Long> orderIds = records.stream().map(FmsPaymentBillListVo::getBillId).filter(Objects::nonNull).collect(Collectors.toList());
        // 查询付款单子单
        if (CollUtil.isNotEmpty(records) && CollUtil.isNotEmpty(orderIds)) {
            //查询子单
            queryChild(orderIds, records);
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
        iPage.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                i.setCreateName(systemCreator);
            }
            if (CollUtil.isNotEmpty(i.getSubList())) {
                for (FmsPaymentBillPageVo subOrder : i.getSubList()) {
                    if (ObjectUtil.equals(subOrder.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                        subOrder.setCreateName(systemCreator);
                    }
                }
            }
        });
        return BaseResult.ofSuccess(iPage);
    }

    private void queryChild(List<Long> orderIds,
                            List<FmsPaymentBillListVo> records) {
        // 获取子单
        List<FmsPaymentBillPageVo> subOrderList = baseMapper.querySubOrderByParentOrderIds(orderIds);
        if (CollUtil.isNotEmpty(subOrderList)) {
            orderIds.addAll(new ArrayList<>(subOrderList.stream().map(FmsPaymentBillPageVo::getBillId).toList()));
        }
        Map<Long, List<FmsPaymentBillPageVo>> map = subOrderList.stream().filter(v -> v.getBillId() != null)
                .collect(Collectors.groupingBy(FmsPaymentBillPageVo::getMasterOrderId));
        List<FmsPaymentRelationBill> relationBills = relationBillService.list(new LambdaQueryWrapper<FmsPaymentRelationBill>()
                .in(FmsPaymentRelationBill::getBillId, orderIds));
        Map<Long, List<FmsPaymentRelationBill>> relationBillMap = relationBills.stream().collect(Collectors.groupingBy(FmsPaymentRelationBill::getBillId));
        for (FmsPaymentBillListVo e : records) {
            List<FmsPaymentBillPageVo> subList = map.getOrDefault(e.getBillId(), new ArrayList<>());
            List<FmsPaymentRelationBillRespVo> relationBillRespVos = new ArrayList<>();
            List<FmsPaymentRelationBill> relations = relationBillMap.getOrDefault(e.getBillId(), new ArrayList<>());
            for (FmsPaymentRelationBill relationBill : relations) {
                FmsPaymentRelationBillRespVo respVo = new FmsPaymentRelationBillRespVo();
                respVo.setRelationCode(relationBill.getRelationCode());
                respVo.setRelationId(relationBill.getRelationId());
                relationBillRespVos.add(respVo);
            }
            e.setRelationBillRespVos(relationBillRespVos);
            for (FmsPaymentBillPageVo sub : subList) {
                List<FmsPaymentRelationBillRespVo> subRelationBillRespVos = new ArrayList<>();
                List<FmsPaymentRelationBill> subRelations = relationBillMap.getOrDefault(sub.getBillId(), new ArrayList<>());
                for (FmsPaymentRelationBill relationBill : subRelations) {
                    FmsPaymentRelationBillRespVo subRespVo = new FmsPaymentRelationBillRespVo();
                    subRespVo.setRelationCode(relationBill.getRelationCode());
                    subRespVo.setRelationId(relationBill.getRelationId());
                    subRelationBillRespVos.add(subRespVo);
                }
                sub.setRelationBillRespVos(subRelationBillRespVos);
            }
            e.setSubList(subList);
        }
    }

    /**
     * 根据id查询付款单详情
     *
     * @param id 付款单id
     * @return 付款单详情
     */
    public BaseResult<FmsPaymentBillDetailVo> getPaymentBill(Long id) {
        FmsPaymentBillBase paymentBillBase = baseMapper.selectById(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (ObjectUtil.isNull(paymentBillBase) || !Objects.equals(paymentBillBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        FmsPaymentBillDetailVo detailVo = new FmsPaymentBillDetailVo();
        BeanUtils.copyProperties(paymentBillBase, detailVo);

        // 获取关联订单信息
        List<FmsPaymentRelationBill> relationBills = relationBillService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<FmsPaymentRelationBill>().eq(FmsPaymentRelationBill::getBillId, id));
        detailVo.setRelationBillList(relationBills);
        detailVo.setIsMergeBill(mergeRelationService.count(new LambdaQueryWrapper<FmsPaymentBillMergeRelation>()
                .eq(FmsPaymentBillMergeRelation::getMergeBillId, id)) > 0);
        // 获取相关附件信息
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjId(id);
        detailVo.setBizFileRespList(fileRespList);

        // 获取子单
        List<FmsPaymentBillPageVo> subOrderList = baseMapper.querySubOrderByParentOrderIds(Collections.singletonList(id));
        detailVo.setSubList(subOrderList);
        return BaseResult.ofSuccess(detailVo);
    }

    /**
     * 合并付款
     *
     * @param ids 付款单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsPaymentBillBase.class, ids = "#ids", statusColumn = "bill_status")
    public BaseResult<String> mergePay(List<Long> ids) {
        List<FmsPaymentBillBase> paymentBillBases = baseMapper.selectByIds(ids);
        if (CollUtil.isEmpty(paymentBillBases)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        // 合并付款单据校验
        BaseResult<String> verifyResult = mergeVerify(ids, paymentBillBases);
        if (!verifyResult.isSuccess()) {
            return verifyResult;
        }
        SecurityUserInfo user = SecurityUtil.getUser();

        // 合并付款基础信息处理
        FmsPaymentBillBase paymentBillBase = new FmsPaymentBillBase();
        List<FmsPaymentBillMergeRelation> billMergeRelationList =
                mergePaymentBaseInfoHandle(paymentBillBases, paymentBillBase, user);
        // 批量新增合并单据关联信息
        mergeRelationService.saveBatch(billMergeRelationList);
        // 合并付款关联订单信息处理
        List<FmsPaymentRelationBill> relationBills = relationBillService.list(new LambdaUpdateWrapper<FmsPaymentRelationBill>()
                .in(FmsPaymentRelationBill::getBillId, ids));
        relationBills.forEach(e -> {
            e.setBillId(paymentBillBase.getBillId());
            e.setId(IdWorker.getId());
        });
        relationBillService.saveBatch(relationBills);
        //合并附件
        mergeFiles(ids, user.getUserId(), paymentBillBase);
        return BaseResult.ofSuccess();
    }

    public void mergeFiles(List<Long> ids, Long userId, FmsPaymentBillBase paymentBillBase) {
        // 获取子单的附件信息
        List<BizFileResp> subFileResps = fileRelatedSearchService.queryFileRespByObj(ids, FileObjTypeEnum.PAYMENT_BILL_FILE.getObjType());
        if (CollUtil.isNotEmpty(subFileResps)) {
            List<SysFileRelated> fileRelateds = subFileResps.stream().map(fileResp -> {
                SysFileRelated sysFileRelated = new SysFileRelated();
                BeanUtils.copyProperties(fileResp, sysFileRelated);
                sysFileRelated.setRelatedId(IdWorker.getId());
                sysFileRelated.setObjId(paymentBillBase.getBillId());
                sysFileRelated.setObjType(FileObjTypeEnum.PAYMENT_BILL_FILE.getObjType());
                sysFileRelated.setCreateBy(userId);
                sysFileRelated.setCreateTime(new Date());
                return sysFileRelated;
            }).toList();
            BizFileReq bizFileReq = new BizFileReq();
            bizFileReq.setAddFileList(fileRelateds);
            bizFileReq.setObjType(FileObjTypeEnum.PAYMENT_BILL_FILE.getObjType());
            bizFileReq.setObjId(paymentBillBase.getBillId());
            // 保存关联订单的附件信息
            sysFileService.updateFileRelated(bizFileReq);
        }
        // 获取子单关联订单的附件信息
        List<BizFileResp> subRelationFileRespList = fileRelatedSearchService.queryFileRespByObj(ids, FileObjTypeEnum.PAYMENT_RELATION_BILL_FILE.getObjType());
        if (CollUtil.isNotEmpty(subRelationFileRespList)) {
            List<SysFileRelated> fileRelateds = subRelationFileRespList.stream().map(fileResp -> {
                SysFileRelated sysFileRelated = new SysFileRelated();
                BeanUtils.copyProperties(fileResp, sysFileRelated);
                sysFileRelated.setRelatedId(IdWorker.getId());
                sysFileRelated.setObjId(paymentBillBase.getBillId());
                sysFileRelated.setObjType(FileObjTypeEnum.PAYMENT_RELATION_BILL_FILE.getObjType());
                sysFileRelated.setCreateBy(userId);
                sysFileRelated.setCreateTime(new Date());
                return sysFileRelated;
            }).toList();
            BizFileReq bizFileReq = new BizFileReq();
            bizFileReq.setAddFileList(fileRelateds);
            bizFileReq.setObjType(FileObjTypeEnum.PAYMENT_RELATION_BILL_FILE.getObjType());
            bizFileReq.setObjId(paymentBillBase.getBillId());
            // 保存关联订单的附件信息
            sysFileService.updateFileRelated(bizFileReq);
        }
        // 获取子单的水单附件
        List<BizFileResp> subBankReceiptRelationFileRespList = fileRelatedSearchService.queryFileRespByObj(ids, FileObjTypeEnum.PAYMENT_BILL_BANK_RECEIPT.getObjType());
        if (CollUtil.isNotEmpty(subBankReceiptRelationFileRespList)) {
            List<SysFileRelated> fileRelateds = subBankReceiptRelationFileRespList.stream().map(fileResp -> {
                SysFileRelated sysFileRelated = new SysFileRelated();
                BeanUtils.copyProperties(fileResp, sysFileRelated);
                sysFileRelated.setRelatedId(IdWorker.getId());
                sysFileRelated.setObjId(paymentBillBase.getBillId());
                sysFileRelated.setObjType(FileObjTypeEnum.PAYMENT_BILL_BANK_RECEIPT.getObjType());
                sysFileRelated.setCreateBy(userId);
                sysFileRelated.setCreateTime(new Date());
                return sysFileRelated;
            }).toList();
            BizFileReq bizFileReq = new BizFileReq();
            bizFileReq.setAddFileList(fileRelateds);
            bizFileReq.setObjType(FileObjTypeEnum.PAYMENT_BILL_BANK_RECEIPT.getObjType());
            bizFileReq.setObjId(paymentBillBase.getBillId());
            // 保存关联订单的附件信息
            sysFileService.updateFileRelated(bizFileReq);
        }
    }

    /**
     * 合并付款基础信息处理
     *
     * @param paymentBillBases 付款单信息集合
     * @param paymentBillBase  付款单信息
     * @return 合并单据关联信息
     */
    @NotNull
    private List<FmsPaymentBillMergeRelation> mergePaymentBaseInfoHandle(List<FmsPaymentBillBase> paymentBillBases,
                                                                         FmsPaymentBillBase paymentBillBase,
                                                                         SecurityUserInfo user) {
        BeanUtils.copyProperties(paymentBillBases.get(0), paymentBillBase);
        paymentBillBase.setBillId(IdWorker.getId());
        paymentBillBase.setBillDate(new Date());
        paymentBillBase.setSourceId(NumberConstants.LONG_ZERO);
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PAYMENT_BILL, BizSourceBillTypeEnum.PAYMENT_BILL,
                paymentBillBase.getBillId(), "", user.getOrgId(), user.getTenantId());
        paymentBillBase.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        paymentBillBase.setUpdateBy(user.getUserId());
        paymentBillBase.setCreateTime(new Date());
        paymentBillBase.setUpdateTime(new Date());

        List<FmsPaymentBillMergeRelation> billMergeRelationList = new ArrayList<>();
        Set<String> deptIdList = new HashSet<>();
        Set<String> deptNameList = new HashSet<>();
        Set<String> applicantList = new HashSet<>();
        Set<String> sourceBillIds = new HashSet<>();
        Set<String> sourceBillCodes = new HashSet<>();
        BigDecimal payableAmount = BigDecimal.ZERO;
        BigDecimal actuallyAmount = BigDecimal.ZERO;
        for (FmsPaymentBillBase e : paymentBillBases) {
            // 保存合并关联关系
            FmsPaymentBillMergeRelation billMergeRelation = new FmsPaymentBillMergeRelation();
            billMergeRelation.setMergeBillId(paymentBillBase.getBillId());
            billMergeRelation.setSourceBillId(e.getBillId());
            billMergeRelationList.add(billMergeRelation);
            deptIdList.add(e.getDeptId());
            deptNameList.add(e.getDeptName());
            applicantList.add(e.getApplicant());
            sourceBillIds.add(e.getSourceBillId());
            sourceBillCodes.add(e.getSourceBillCode());
            payableAmount = payableAmount.add(e.getPayableAmount());
            actuallyAmount = actuallyAmount.add(e.getActuallyAmount());
            // 设置合并后子单标志
            e.setIsSubBill(Boolean.TRUE);
            // 子单为系统制单时，制单人才回填为合并单制单人
            if (CommonConstants.SYSTEM_BY.equals(e.getCreateBy())) {
                e.setCreateBy(user.getUserId());
                e.setCreateName(user.getRealName());
            }
        }
        paymentBillBase.setPaymentTime(null);
        paymentBillBase.setPayableAmount(settingAmountFormat(payableAmount));
        paymentBillBase.setActuallyAmount(settingAmountFormat(actuallyAmount));
        paymentBillBase.setDeptId(String.join(",", deptIdList));
        paymentBillBase.setDeptName(String.join(",", deptNameList));
        paymentBillBase.setApplicant(String.join(",", applicantList));
        paymentBillBase.setSourceBillId(String.join(",", sourceBillIds));
        paymentBillBase.setSourceBillCode(String.join(",", sourceBillCodes));
        paymentBillBase.setCreateBy(user.getUserId());
        paymentBillBase.setCreateName(user.getRealName());
        paymentBillBase.setOrgId(user.getOrgId());
        // 设置本位币
        setBaseCurrency(paymentBillBase);
        save(paymentBillBase);
        updateBatchById(paymentBillBases);
        return billMergeRelationList;
    }


    private BaseResult<String> mergeVerify(List<Long> ids, List<FmsPaymentBillBase> paymentBillBases) {
        // 订单状态不为未完成，不允许合并付款
        List<Integer> billStatus = paymentBillBases.stream().map(FmsPaymentBillBase::getBillStatus).distinct()
                .toList();
        if (billStatus.size() > NumberConstants.ONE
            || !BizOrderStatusEnum.UN_COMPLETED.getValue().equals(billStatus.get(0))) {
            return BaseResult.ofFail(FmsErrorCode.PAYMENT_BILL_MERGE_ORDER_STATUS_ERROR);
        }
        // 审核状态不为未提交，不允许合并付款
        List<Integer> flowStatus = paymentBillBases.stream().map(FmsPaymentBillBase::getFlowState).distinct()
                .toList();
        if (flowStatus.size() != NumberConstants.ONE
            || !PcsFlowStateEnum.NONE_COMMIT.getCode().equals(flowStatus.get(0))) {
            return BaseResult.ofFail(FmsErrorCode.PAYMENT_BILL_MERGE_ORDER_FLOW_STATUS_ERROR);
        }

        // 关联单据含税状态不一致不允许合并
        List<FmsPaymentRelationBill> relationBills = relationBillService
                .list(new LambdaQueryWrapper<FmsPaymentRelationBill>()
                        .in(FmsPaymentRelationBill::getBillId, ids));
        long taxCount = relationBills.stream().map(FmsPaymentRelationBill::getTax).distinct().count();
        if (!NumberConstants.LONG_ONE.equals(taxCount)) {
            return BaseResult.ofFail(FmsErrorCode.PAYMENT_BILL_MERGE_ORDER_HAS_TAX_STATUS_ERROR);
        }
        // todo 临时逻辑 限制源单为付款申请单的，新增和生成的不允许合并
        List<Long> relationBillIds = relationBills.stream().map(FmsPaymentRelationBill::getRelationId).filter(Objects::nonNull).toList();
        if (CollUtil.isNotEmpty(relationBillIds)) {
            List<FmsPaymentApplyBillBase> fmsPaymentApplyBillBases = paymentApplyBillService.listByIds(relationBillIds);
            if (CollUtil.isNotEmpty(fmsPaymentApplyBillBases)) {
                List<Integer> sourceBillTypes = fmsPaymentApplyBillBases.stream().map(FmsPaymentApplyBillBase::getSourceBillType)
                        .distinct().toList();
                if (sourceBillTypes.size() != 1) {
                    return BaseResult.ofFail(FmsErrorCode.PAYMENT_BILL_MERGE_ORDER_NOT_SUPPORT);
                }

                if (sourceBillTypes.contains(BizSourceBillTypeEnum.NONE.getValue())) {
                    List<Long> paymentApplyIds = fmsPaymentApplyBillBases.stream().map(FmsPaymentApplyBillBase::getBillId).toList();
                    List<FmsApplyBillRelationOrder> relationOrders = applyBillRelationOrderService.list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                            .in(FmsApplyBillRelationOrder::getBillId, paymentApplyIds)
                            .eq(FmsApplyBillRelationOrder::getIsCancel, BizOrderIsCancelEnum.NORMAL.getValue())
                            .eq(FmsApplyBillRelationOrder::getOrderFreezeStatus, Boolean.FALSE)
                            .eq(FmsApplyBillRelationOrder::getDeleteFlag, 0));
                    if (CollUtil.isNotEmpty(relationOrders)) {
                        List<Integer> relationBillTypes = relationOrders.stream().map(FmsApplyBillRelationOrder::getRelationBillType)
                                .filter(Objects::nonNull).distinct().toList();
                        if (relationBillTypes.size() == 1
                            && relationBillTypes.contains(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())
                            && checkExpenseType(relationOrders)) {
                            return BaseResult.ofFail(FmsErrorCode.PAYMENT_BILL_MERGE_ORDER_EXPENSE_TYPE_ERROR);
                        }
                    }
                }
            }
        }

        // 实付币别不一致不允许合并付款
        if (paymentBillBases.stream().map(FmsPaymentBillBase::getActuallyCurrencyName).distinct().count() > NumberConstants.ONE
            || paymentBillBases.stream().map(FmsPaymentBillBase::getSourceBillType).distinct().count()
               > NumberConstants.ONE) {
            return BaseResult.ofFail(FmsErrorCode.PAYMENT_BILL_MERGE_ORDER_CURRENCY_INCONFORMITY_ERROR);
        }
        // 收款账号和源单类型不一致不允许合并付款
        if (paymentBillBases.stream().map(FmsPaymentBillBase::getBankAccount).distinct().count() > NumberConstants.ONE
            || paymentBillBases.stream().map(FmsPaymentBillBase::getSourceBillType).distinct().count()
               > NumberConstants.ONE) {
            return BaseResult.ofFail(FmsErrorCode.PAYMENT_BILL_MERGE_ORDER_ACCOUNT_AND_SOURCE_INCONFORMITY_ERROR);
        } else {
            // @Todo 此处限制为临时解决多个不同类型的付款申请单生成多个付款单合并后，无法生成进项发票时问题，后续重构进项发票后可删除
            // 如果源单类型为付款申请单
            if (BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue().equals(paymentBillBases.get(0).getSourceBillType())) {
                List<Long> paymentIds = relationBills.stream().map(FmsPaymentRelationBill::getRelationId).toList();
//                List<FmsPaymentApplyBillBase> paymentApplies = paymentApplyBillService.list(new LambdaQueryWrapper<FmsPaymentApplyBillBase>()
//                        .in(FmsPaymentApplyBillBase::getBillId, paymentIds));
                List<FmsApplyBillRelationOrder> relationOrders = applyBillRelationOrderService.list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                        .in(FmsApplyBillRelationOrder::getBillId, paymentIds));
                List<Integer> relationBillType = relationOrders.stream().map(FmsApplyBillRelationOrder::getRelationBillType)
                        .filter(Objects::nonNull).distinct().toList();
                // 付款申请单源单类型需要一致，否则无法生成进项发票时
                if (relationBillType.size() != NumberConstants.ONE) {
                    return BaseResult.ofFail(FmsErrorCode.PAYMENT_BILL_MERGE_ORDER_INPUT_INVOICE_CANNOT_GENERATED);
                }
            }
        }
        // 判断是否已经合并
        long count = mergeRelationService.count(new LambdaQueryWrapper<FmsPaymentBillMergeRelation>()
                .in(FmsPaymentBillMergeRelation::getMergeBillId, ids));
        if (count > NumberConstants.LONG_ZERO) {
            return BaseResult.ofFail(FmsErrorCode.PAYMENT_BILL_MERGE_ORDER_CANNOT_BE_MERGED_AGAIN);
        }
        return BaseResult.ofSuccess();

    }

    private boolean checkExpenseType(List<FmsApplyBillRelationOrder> relationOrders) {
        List<Long> relationOrderIds = relationOrders.stream().map(FmsApplyBillRelationOrder::getId).toList();
        List<FmsApplyBillRelationExpense> relationExpenses = applyBillRelationExpenseService.list(new LambdaQueryWrapper<FmsApplyBillRelationExpense>()
                .in(FmsApplyBillRelationExpense::getRelationBillId, relationOrderIds)
                .eq(FmsApplyBillRelationExpense::getDeleteFlag, 0));
        if (CollUtil.isNotEmpty(relationExpenses)) {
            List<String> expenseNames = relationExpenses.stream().map(FmsApplyBillRelationExpense::getExpenseTypeName)
                    .filter(CharSequenceUtil::isNotBlank).distinct().toList();
            if (CollUtil.isNotEmpty(expenseNames) && expenseNames.contains("采购费") && expenseNames.size() != 1) {
                return true;
            }
        }
        return false;
    }

    /**
     * 提交
     *
     * @param id 付款单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = FmsPaymentBillBase.class, ids = "#id", statusColumn = "bill_status")
    public BaseResult<String> submit(Long id, FmsPaymentBillVo paymentBillVo) {
        FmsPaymentBillBase paymentBillBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(paymentBillBase)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        if (!PcsFlowStateEnum.NONE_COMMIT.getCode().equals(paymentBillBase.getFlowState())
            && !PcsFlowStateEnum.REJECTED.getCode().equals(paymentBillBase.getFlowState())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_SUBMIT);
        }

        // 更新提交时单据信息
        BeanUtils.copyProperties(paymentBillVo, paymentBillBase);
        if (CommonConstants.SYSTEM_BY.equals(paymentBillBase.getCreateBy())) {
            SecurityUserInfo user = SecurityUtil.getUser();
            SecurityUserInfo originalUser = user.getOriginalUser();
            paymentBillBase.setCreateBy(originalUser.getUserId());
            paymentBillBase.setCreateName(originalUser.getRealName());
        }
        paymentBillBase.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
        paymentBillBase.setFlowState(PcsFlowStateEnum.PENDING.getCode());
        // 附件信息
        List<BizFileReq> fileReq = paymentBillVo.getFileReq();
        sysFileService.updateFileRelated(fileReq, id);
        updateById(paymentBillBase);
        //修改子单
        List<FmsPaymentBillMergeRelation> mergeRelations = mergeRelationService.list(new LambdaQueryWrapper<FmsPaymentBillMergeRelation>()
                .eq(FmsPaymentBillMergeRelation::getMergeBillId, id));
        Date now = new Date();
        if (CollUtil.isNotEmpty(mergeRelations)) {
            List<Long> subIds = mergeRelations.stream().map(FmsPaymentBillMergeRelation::getSourceBillId).toList();
            update(new LambdaUpdateWrapper<FmsPaymentBillBase>()
                    .set(FmsPaymentBillBase::getPaymentTime, paymentBillBase.getPaymentTime())
                    .set(FmsPaymentBillBase::getSettlementMode, paymentBillBase.getSettlementMode())
                    .set(FmsPaymentBillBase::getSettlementModeId, paymentBillBase.getSettlementModeId())
                    .set(FmsPaymentBillBase::getAbbreviation, paymentBillBase.getAbbreviation())
                    .set(FmsPaymentBillBase::getPaymentAccountId, paymentBillBase.getPaymentAccountId())
                    .set(FmsPaymentBillBase::getPaymentAccountName, paymentBillBase.getPaymentAccountName())
                    .set(FmsPaymentBillBase::getPaymentAccountNumber, paymentBillBase.getPaymentAccountNumber())
                    .set(FmsPaymentBillBase::getPaymentBank, paymentBillBase.getPaymentBank())
                    .set(FmsPaymentBillBase::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue())
                    .set(FmsPaymentBillBase::getFlowState, PcsFlowStateEnum.PENDING.getCode())
                    .set(FmsPaymentBillBase::getUpdateTime, now)
                    .set(FmsPaymentBillBase::getUpdateBy, SecurityUtil.getCurrentUserId())
                    .in(FmsPaymentBillBase::getBillId, subIds));
        }
        // 保存关闭/作废的采购/物流结算
        List<FmsPaymentCancelBill> cancelVoList = paymentBillVo.getCancelVoList();
        if (CollUtil.isNotEmpty(cancelVoList)) {
            cancelVoList.forEach(cancel -> {
                cancel.setId(IdWorker.getId());
                cancel.setBillId(id);
                cancel.setCreateTime(now);
                cancel.setTenantId(paymentBillBase.getTenantId());
            });
            paymentCancelBillMapper.insertBatch(cancelVoList);
        }
        // 提交审核
        processOperation.createProcess(getPcsSubmitParam(paymentBillBase))
                .addTrigger(PcsHiTriggerEnum.AGREE, paymentBillApproveService::approvePass)
                .addTrigger(PcsHiTriggerEnum.REJECT, paymentBillApproveService::reject)
                .setStateColumn(FmsPaymentBillBase::getFlowState)
                .start();
        return BaseResult.ofSuccess();
    }

    /**
     * 取消提交
     *
     * @param id 付款单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancelSubmit(Long id) {
        FmsPaymentBillBase paymentBillBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(paymentBillBase)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        if (!PcsFlowStateEnum.PENDING.getCode().equals(paymentBillBase.getFlowState())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_CANCEL_SUBMIT);
        }

        BaseResult<Object> result = processOperation.cancel(id);
        if (result.isSuccess()) {
            update(new LambdaUpdateWrapper<FmsPaymentBillBase>()
                    .set(FmsPaymentBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .set(FmsPaymentBillBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .eq(FmsPaymentBillBase::getBillId, id));
        }

        return result;
    }

    /**
     * 获取单据所有制单人信息
     *
     * @return 制单人信息集合
     */
    public BaseResult<List<FmsPaymentBillUserInfoVo>> listPrepareByType() {
        List<FmsPaymentBillUserInfoVo> userInfoVos = baseMapper.listObligationPrepareBy(SecurityUtil.getUser().getOrgId());
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, UserLocaleContextHolder.getLocale());
        userInfoVos.forEach(i -> {
            if (Objects.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setUserName(systemCreator);
            }
        });
        return BaseResult.ofSuccess(userInfoVos);
    }

    /**
     * 获取单据所有申请人信息
     *
     * @return 制单人信息集合
     */
    public BaseResult<List<FmsPaymentBillUserInfoVo>> listApplicantByType() {
        List<FmsPaymentBillUserInfoVo> userInfoVos = baseMapper.listObligationApplicant(SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(userInfoVos);
    }

    /**
     * 获取原单据获取审批通过后的所有附件信息
     *
     * @param sourceId 单据id
     * @return 附件信息集合
     */
    public List<BizFileResp> getBizFileRespList(Long sourceId) {
        // 付款单的状态为 审核通过的付款单(需要查询母单得水单/附件信息)
        ArrayList<Integer> flowStateList =
                Lists.newArrayList(PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.EMPTY.getCode());
        LambdaQueryWrapper<FmsPaymentBillBase> queryWrapper = new LambdaQueryWrapper<FmsPaymentBillBase>()
                .in(FmsPaymentBillBase::getFlowState, flowStateList)
                .eq(FmsPaymentBillBase::getIsSubBill, Boolean.FALSE)
                .like(FmsPaymentBillBase::getSourceBillId, sourceId);
        List<FmsPaymentBillBase> list = list(queryWrapper);

        // 判断数据是否满足
        if (CollUtil.isEmpty(list) || list.size() != NumberConstants.ONE) {
            return Lists.newArrayList();
        }
        return fileRelatedSearchService.getFullFileByObjId(list.get(0).getBillId());
    }

    /**
     * 获取原单据审批通过后的付款单水单信息
     *
     * @param sourceId 单据id
     * @return 水单附件信息集合
     */
    public List<BizFileResp> getBankReceiptFileRespList(Long sourceId) {
        // 付款单的状态为 审核通过的付款单(需要查询母单的水单附件信息)
        ArrayList<Integer> flowStateList =
                Lists.newArrayList(PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.EMPTY.getCode());
        LambdaQueryWrapper<FmsPaymentBillBase> queryWrapper = new LambdaQueryWrapper<FmsPaymentBillBase>()
                .in(FmsPaymentBillBase::getFlowState, flowStateList)
                .eq(FmsPaymentBillBase::getIsSubBill, Boolean.FALSE)
                .like(FmsPaymentBillBase::getSourceBillId, sourceId);
        List<FmsPaymentBillBase> list = list(queryWrapper);

        if (CollUtil.isEmpty(list) || list.size() != NumberConstants.ONE) {
            return Lists.newArrayList();
        }
        return fileRelatedSearchService.getFullFileByObjIdAndObjType(list.get(0).getBillId(),
                FileObjTypeEnum.PAYMENT_BILL_BANK_RECEIPT.getObjType());
    }

    /**
     * 根据主键查询编码信息
     *
     * @param ids 业务主键集合
     * @return 编码信息
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        List<FmsPaymentBillBase> manages = this.list(new LambdaQueryWrapper<FmsPaymentBillBase>()
                .in(FmsPaymentBillBase::getBillId, ids));
        for (FmsPaymentBillBase info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getBillCode());
            model.setObjId(info.getBillId());
            codes.add(model);
        }
        return codes;
    }

    @Override
    public List<String> specialFields() {
        return Lists.newArrayList("本单数据源-应付金额", "本单数据源-单据日期");
    }

    @Override
    public String specialProcessingFields(JSONObject obj, String printKey) {
        BigDecimal tradeObj = obj.getBigDecimal("本单数据源-应付金额");
        if (tradeObj != null) {
            obj.put("本单数据源-大写应付金额", HtmlToPdfUtils.convertToChineseCurrency(tradeObj));
        }
        if (StringUtils.equals(printKey, "本单数据源-应付金额")) {
            BigDecimal price = obj.getBigDecimal("本单数据源-应付金额");
            return String.valueOf(price);
        } else if (StringUtils.equals(printKey, "本单数据源-单据日期")) {
            String date = obj.getString("本单数据源-单据日期");
            if (StringUtils.isNotEmpty(date)) {
                date = date.split(" ")[0];
            }
            return String.valueOf(date);
        } else if (StringUtils.equals(printKey, "本单数据源-关联订单集合-源单编号")) {
            return obj.getString("本单数据源-关联订单集合-所有源单编号");
        } else {
            return obj.getString(printKey);
        }
    }

    @Override
    public List<BizFileResp> getAttachment(Long orderId, AttachmentTypeEnum attachmentTypeEnum) {
        return fileRelatedSearchService.getFullFileByObjId(orderId);
    }

    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        FmsPaymentBillBase orderBase = baseMapper.selectById(orderId);
        if (Objects.isNull(orderBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NOT_EXIST);
        }
        BizExcelPrintCodeAccountVo vo = new BizExcelPrintCodeAccountVo();
        vo.setOrderCode(orderBase.getBillCode());
        vo.setCollectionAccountId(null);
        return vo;
    }

    @Override
    public void specialDealProcessingFields(JSONObject obj, long orderId) {
        BaseResult<FmsPaymentBillDetailVo> baseResult = this.getPaymentBill(orderId);
        if (baseResult.isSuccess()) {
            FmsPaymentBillDetailVo detailData = baseResult.getData();
            StringBuffer relationStrBuffer = new StringBuffer();
            detailData.getRelationBillList().forEach(e -> relationStrBuffer.append(e.getRelationCode()).append(" "));
            if (!relationStrBuffer.toString().equals("null ")) {
                obj.put("本单数据源-关联订单集合-所有源单编号", relationStrBuffer.toString());
            }
        }
    }


    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<FmsPaymentBillDetailVo> baseResult = this.getPaymentBill(orderId);
        if (baseResult.isSuccess()) {
            FmsPaymentBillDetailVo detailData = baseResult.getData();
            detailData.setFormId(orderId);
            SecurityUserInfo user = SecurityUtil.getUser();
            detailData.setPrintOrgId(user.getOrgId());
            detailData.setPrintUserId(detailData.getCreateBy());
            detailData.setOrderFlowStatus(detailData.getFlowState());
            detailData.setIsEnableApproval(BizCommonCheckUtils.isEnableApproval(detailData.getInstanceId()));
            return detailData;
        }
        return null;
    }


    /**
     * 获取关联订单信息
     *
     * @param id 订单id
     * @return {@link BaseResult }<{@link List }<{@link FmsPaymentRelationBill }>>
     */
    public BaseResult<List<FmsPaymentRelationBill>> getRelationBillById(Long id) {
        // 获取关联订单信息
        List<FmsPaymentRelationBill> paymentRelationBills = relationBillService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<FmsPaymentRelationBill>().eq(FmsPaymentRelationBill::getBillId, id));
        return BaseResult.ofSuccess(paymentRelationBills);
    }

    public BaseResult<List<String>> funnelAccountName() {
        List<String> accountNames =
                baseMapper.funnelAccountName(SecurityUtil.getUser().getOrgId(), new PermissionParamVo());
        accountNames = accountNames.stream().filter(CharSequenceUtil::isNotBlank).toList();
        return BaseResult.ofSuccess(accountNames);
    }

    public BaseResult<List<String>> funnelPaymentAccountName() {
        List<String> paymentAccountName =
                baseMapper.funnelPaymentAccountName(SecurityUtil.getUser().getOrgId(), new PermissionParamVo());
        if (CollUtil.isNotEmpty(paymentAccountName)) {
            // 找到tagName为空的元素并交换到首位
            for (int i = 0; i < paymentAccountName.size(); i++) {
                if (CommonConstants.EMPTY_NAME.equals(paymentAccountName.get(i))
                        || CharSequenceUtil.isBlank(paymentAccountName.get(i))) {
                    String nullI18nText = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
                    paymentAccountName.set(i, nullI18nText);
                    Collections.swap(paymentAccountName, 0, i);
                    break;
                }
            }
        }
        return BaseResult.ofSuccess(paymentAccountName);
    }

    public BaseResult<FmsBillCheckCancelVo> checkCancelRelationBill(Long billId) {
        // 付款单
        FmsPaymentBillBase paymentBillBase = baseMapper.selectById(billId);
        if (Objects.isNull(paymentBillBase)) {
            throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        FmsBillCheckCancelVo cancelledParentBills = getCancelledParentBills(paymentBillBase);
        if (Objects.isNull(cancelledParentBills)) {
            return BaseResult.ofSuccess();
        }
        cancelledParentBills.setTotalAmount(paymentBillBase.getActuallyAmount().subtract(cancelledParentBills.getTotalAmount()));
        return BaseResult.ofSuccess(cancelledParentBills);
    }

    /**
     * 获取已作废/已关闭的关联单据（采购/物流）
     *
     * @param paymentBillBase 付款单
     * @return {@link FmsBillCheckCancelVo }
     */
    public FmsBillCheckCancelVo getCancelledParentBills(FmsPaymentBillBase paymentBillBase) {
        FmsBillCheckCancelVo paymentBillCheckCancelVo = new FmsBillCheckCancelVo();
        Map<Long, Date> orderDateMap = new HashMap<>();
        orderDateMap.put(paymentBillBase.getBillId(), paymentBillBase.getCreateTime());
        // 查询是否合并的母单,并且获取子单的信息
        List<FmsPaymentBillMergeVo> mergePaymentBillIdByRelation = getMergePaymentBillIdByRelation(Lists.newArrayList(paymentBillBase.getBillId()), null, null);
        if (CollUtil.isNotEmpty(mergePaymentBillIdByRelation)) {
            // 合并付款单,取子单的id
            orderDateMap = mergePaymentBillIdByRelation.stream().collect(Collectors.toMap(FmsPaymentBillMergeVo::getBillId, FmsPaymentBillMergeVo::getBillDate));
        }
        // 付款单获取关联订单信息
        List<FmsPaymentRelationBill> paymentRelationBills = relationBillService.list(
                new LambdaQueryWrapper<FmsPaymentRelationBill>().in(FmsPaymentRelationBill::getBillId, orderDateMap.keySet()));
        Map<Long, List<Long>> paymentRelationMap = paymentRelationBills.stream().collect(Collectors.groupingBy(FmsPaymentRelationBill::getBillId,
                Collectors.mapping(FmsPaymentRelationBill::getRelationId, Collectors.toList())));
        // 所有已作废的关联单据（采购/物流）
        List<FmsPaymentBillCancelAmountVo> cancelRelationBills = new ArrayList<>();
        // 所有已关闭的关联单据（采购/物流）
        List<FmsPaymentBillCancelAmountVo> closeRelationBills = new ArrayList<>();
        // 扣减的付款申请单的关联单据信息ID集合（主键，不是关联单据id）
        List<FmsApplyBillRelationOrder> deductionPayApplyRelationInfos = new ArrayList<>();
        // 扣减的费用报销单的关联单据信息ID集合（主键，不是关联单据id）
        List<FmsExpenseApplyItem> deductionExpenseItemInfos = new ArrayList<>();
        BigDecimal totalDeductionAmount = BigDecimal.ZERO;
        // 付款申请单
        for (Map.Entry<Long, Date> dateEntry : orderDateMap.entrySet()) {
            List<Long> relationBillIds = paymentRelationMap.get(dateEntry.getKey());
            Date billDate = dateEntry.getValue();
            FmsBillCheckCancelVo paymentApplyCancelVo = paymentApplyBillService.getCancelledParentBills(relationBillIds, billDate);
            if (Objects.nonNull(paymentApplyCancelVo)) {
                List<FmsPaymentBillCancelAmountVo> paymentCancelBills = paymentApplyCancelVo.getCancelRelationBills();
                if (CollUtil.isNotEmpty(paymentCancelBills)) {
                    cancelRelationBills.addAll(paymentCancelBills);
                }
                List<FmsPaymentBillCancelAmountVo> paymentCloseBills = paymentApplyCancelVo.getCloseRelationBills();
                if (CollUtil.isNotEmpty(paymentCloseBills)) {
                    closeRelationBills.addAll(paymentCloseBills);
                }
                totalDeductionAmount = totalDeductionAmount.add(paymentApplyCancelVo.getTotalAmount());
                deductionPayApplyRelationInfos.addAll(paymentApplyCancelVo.getDeductionPayApplyRelationInfos());
            }
            // 费用报销
            FmsBillCheckCancelVo expenseApplyCancelVo = expenseApplyService.getCancelledParentBills(relationBillIds, billDate);
            if (Objects.nonNull(expenseApplyCancelVo)) {
                List<FmsPaymentBillCancelAmountVo> expenseCancelBills = expenseApplyCancelVo.getCancelRelationBills();
                if (CollUtil.isNotEmpty(expenseCancelBills)) {
                    cancelRelationBills.addAll(expenseCancelBills);
                }
                List<FmsPaymentBillCancelAmountVo> expenseCloseBills = expenseApplyCancelVo.getCloseRelationBills();
                if (CollUtil.isNotEmpty(expenseCloseBills)) {
                    closeRelationBills.addAll(expenseCloseBills);
                }
                totalDeductionAmount = totalDeductionAmount.add(expenseApplyCancelVo.getTotalAmount());
                deductionExpenseItemInfos.addAll(expenseApplyCancelVo.getDeductionExpenseItemInfos());
            }
        }
        if (totalDeductionAmount.compareTo(BigDecimal.ZERO) == 0 && CollUtil.isEmpty(cancelRelationBills) && CollUtil.isEmpty(closeRelationBills)) {
            return null;
        }
        paymentBillCheckCancelVo.setTotalAmount(totalDeductionAmount);
        paymentBillCheckCancelVo.setCancelRelationBills(cancelRelationBills);
        paymentBillCheckCancelVo.setCloseRelationBills(closeRelationBills);
        paymentBillCheckCancelVo.setDeductionPayApplyRelationInfos(deductionPayApplyRelationInfos);
        paymentBillCheckCancelVo.setDeductionExpenseItemInfos(deductionExpenseItemInfos);
        return paymentBillCheckCancelVo;
    }

    /**
     * 文件上传
     *
     * @param fileReq 上传的文件集合
     * @return 上传文件数量
     */
    public BaseResult<String> uploadFile(List<BizFileReq> fileReq) {
        return sysFileService.updateFileRelated(fileReq, null)
                ? BaseResult.ofSuccess() : BaseResult.ofFail(FmsErrorCode.PAYMENT_BILL_FILE_SAVE_FAILED);
    }

    /**
     * 删除附件
     *
     * @param fileReq 附件ids
     * @return 删除成功数量
     */
    public BaseResult<String> deleteFile(List<BizFileReq> fileReq) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (CollUtil.isEmpty(fileReq)) {
            return BaseResult.ofSuccess();
        }
        BizFileReq bizFileReq = fileReq.get(0);
        List<Long> deleteIdList = bizFileReq.getDeleteIdList();
        // 附件不是当前用户上传，不能删除
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjId(bizFileReq.getObjId());
        for (BizFileResp bizFileResp : fileRespList) {
            if (deleteIdList.contains(bizFileResp.getRelatedId())) {
                if (!bizFileResp.getCreateBy().equals(user.getUserId())) {
                    return BaseResult.ofFail(FmsErrorCode.PAYMENT_BILL_ATTACHMENTS_UPLOADED_BY_OTHERS_CANNOT_DELETED);
                }
            }
        }
        sysFileService.updateFileRelated(fileReq);
        return BaseResult.ofSuccess();
    }

    /**
     * 获取pcs提交参数
     *
     * @param paymentBillBase 订单信息
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(FmsPaymentBillBase paymentBillBase) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(paymentBillBase.getInstanceId());
        p.setFormId(paymentBillBase.getBillId());
        p.setFormCode(paymentBillBase.getBillCode());
        p.setPreparedBy(paymentBillBase.getCreateBy());
        p.setPreparedName(paymentBillBase.getCreateName());
        p.setBillDate(paymentBillBase.getBillDate());
        p.setBillType(BizSourceBillTypeEnum.PAYMENT_BILL.getValue());
        p.setBizFormData(paymentBillBase);
        return p;
    }

    /**
     * 查询合并付款单
     *
     * @param orderIds 订单id集合
     * @return {@link List }<{@link Long }>
     */
    public List<FmsPaymentBillMergeVo> getMergePaymentBillIdByRelation(List<Long> orderIds,
                                                                       List<Integer> includeBillStatusList,
                                                                       List<Integer> excludeBillStatusList) {
        return baseMapper.getPaymentBillMergeVoBySourceBillId(orderIds, includeBillStatusList, excludeBillStatusList);
    }

    /**
     * 费用报销单/付款申请单 撤回校验
     *
     * @param sourceOrderId 费用报销单/付款申请单 ID
     */
    public void doCheckRevokeByApplyId(Long sourceOrderId) {
        List<FmsPaymentRelationBill> relationBills = relationBillService.list(new LambdaQueryWrapper<FmsPaymentRelationBill>()
                .eq(FmsPaymentRelationBill::getRelationId, sourceOrderId));
        if (CollUtil.isEmpty(relationBills)) {
            return;
        }

        List<Long> paymentBillIds = relationBills.stream().map(FmsPaymentRelationBill::getBillId).toList();
        List<FmsPaymentBillBase> paymentBillBases = listByIds(paymentBillIds);
        if (CollUtil.isEmpty(paymentBillBases)) {
            return;
        }
        paymentBillBases = paymentBillBases.stream()
                .filter(i -> Boolean.FALSE.equals(i.getIsRedBill()))
                .collect(Collectors.toList());

        boolean isSubBill = paymentBillBases.stream().anyMatch(i -> Boolean.TRUE.equals(i.getIsSubBill()));
        if (isSubBill) {
            throw new ServiceException(FmsErrorCode.E70872);
        }

        boolean isCompleted = paymentBillBases.stream().anyMatch(i -> !BizOrderStatusEnum.UN_COMPLETED.getValue().equals(i.getBillStatus()));
        if (isCompleted) {
            throw new ServiceException(FmsErrorCode.E70875);
        }

        boolean isSysCreator = paymentBillBases.stream().anyMatch(i -> !CommonConstants.SYSTEM_BY.equals(i.getCreateBy()));
        if (isSysCreator) {
            throw new ServiceException(FmsErrorCode.E70876);
        }
    }

    /**
     * 付款申请单 撤回校验
     *
     * @param sourceOrderId 费用报销单/付款申请单 ID
     */
    public void doCheckRevokeByPayApplyId(Long sourceOrderId) {
        List<FmsPaymentRelationBill> relationBills = relationBillService.list(new LambdaQueryWrapper<FmsPaymentRelationBill>()
                .eq(FmsPaymentRelationBill::getRelationId, sourceOrderId));
        if (CollUtil.isEmpty(relationBills)) {
            return;
        }

        List<Long> paymentBillIds = relationBills.stream().map(FmsPaymentRelationBill::getBillId).toList();
        List<FmsPaymentBillBase> paymentBillBases = listByIds(paymentBillIds);
        if (CollUtil.isEmpty(paymentBillBases)) {
            return;
        }
        paymentBillBases = paymentBillBases.stream()
                .filter(i -> Boolean.FALSE.equals(i.getIsRedBill()) && !(Boolean.TRUE.equals(i.getIsRedReverse()) && i.getActuallyAmount().compareTo(i.getRedFlushAmount()) <= 0))
                .collect(Collectors.toList());

        boolean isSubBill = paymentBillBases.stream().anyMatch(i -> Boolean.TRUE.equals(i.getIsSubBill()));
        if (isSubBill) {
            throw new ServiceException(FmsErrorCode.E70872);
        }
        // 状态不是未完成
        boolean canNotRevoke = paymentBillBases.stream().anyMatch(i -> !BizOrderStatusEnum.UN_COMPLETED.getValue().equals(i.getBillStatus()));
        if (canNotRevoke) {
            throw new ServiceException(FmsErrorCode.E70875);
        }

        boolean isSysCreator = paymentBillBases.stream().anyMatch(i -> !CommonConstants.SYSTEM_BY.equals(i.getCreateBy()));
        if (isSysCreator) {
            throw new ServiceException(FmsErrorCode.E70876);
        }
    }

    /**
     * 根据上游订单ID物理删除付款单
     *
     * @param sourceOrderId 费用报销单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void physicalDeleteByUpstreamOrderId(Long sourceOrderId, Long orgId) {
        List<FmsPaymentRelationBill> relationBills = relationBillService.list(new LambdaQueryWrapper<FmsPaymentRelationBill>()
                .eq(FmsPaymentRelationBill::getRelationId, sourceOrderId));
        List<Long> paymentBillIds = relationBills.stream().map(FmsPaymentRelationBill::getBillId).toList();
        if (CollUtil.isEmpty(paymentBillIds)) {
            return;
        }
        List<FmsPaymentBillBase> fmsPaymentBillBases = list(new LambdaQueryWrapper<FmsPaymentBillBase>()
                .eq(FmsPaymentBillBase::getIsRedReverse, Boolean.FALSE)
                .eq(FmsPaymentBillBase::getIsRedBill, Boolean.FALSE)
                .in(FmsPaymentBillBase::getBillId, paymentBillIds));
        if (CollUtil.isNotEmpty(fmsPaymentBillBases)) {
            paymentBillIds = fmsPaymentBillBases.stream().map(FmsPaymentBillBase::getBillId).toList();
            baseMapper.physicalDeleteByBillIds(paymentBillIds, orgId);
            // 撤回 删除溯源信息
            orderTraceService.delete(paymentBillIds);
            // 删除关联订单信息
            relationBillService.getBaseMapper().delete(new LambdaQueryWrapper<FmsPaymentRelationBill>()
                    .eq(FmsPaymentRelationBill::getRelationId, sourceOrderId).in(FmsPaymentRelationBill::getBillId, paymentBillIds));
        }
    }


    public BaseResult<Object> backCheck(Long id) {
        FmsPaymentBillBase paymentBillBase = getById(id);
        if (Objects.isNull(paymentBillBase)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        // 不是未完成单据不可退回
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(paymentBillBase.getBillStatus())) {
            return BaseResult.ofFail(FmsErrorCode.THE_CURRENT_DOCUMENT_IS_NON_REFUNDABLE);
        }

        // 合并单据不可退回
        if (Boolean.TRUE.equals(paymentBillBase.getIsSubBill())) {
            return BaseResult.ofFail(FmsErrorCode.CONSOLIDATED_DOCUMENTS_ARE_NON_REFUNDABLE);
        }

        // 获取对应上游订单
        List<FmsPaymentRelationBill> relationBills = relationBillService.list(new LambdaQueryWrapper<FmsPaymentRelationBill>()
                .eq(FmsPaymentRelationBill::getBillId, id));
        if (CollUtil.isEmpty(relationBills)) {
            return BaseResult.ofFail(FmsErrorCode.NOT_ASSOCIATED_WITH_UPSTREAM_ORDERS_NON_REFUNDABLE);
        }

        // 上游单据冻结不可退回
        boolean isFreeze = relationBills.stream().anyMatch(i -> Boolean.TRUE.equals(i.getOrderFreezeStatus()));
        if (isFreeze) {
            return BaseResult.ofFail(FmsErrorCode.UPSTREAM_ORDERS_HAVE_BEEN_FROZEN_NON_REFUNDABLE);
        }

        // 上游单据关联进项发票校验： 关联进项发票 部分收票or全部收票，禁止撤回，提示："该单据已存在收票记录，请先解除绑定后，再撤回"；
        relationBills.forEach(i -> fmsInputInvoiceChangeService.doCheckBackBySourceOrderIdAndType(Collections.singletonList(i.getRelationId()), paymentBillBase.getSourceBillType(), Boolean.FALSE));
        return BaseResult.ofSuccess();
    }

    /**
     * 付款单退回
     *
     * @param id 付款单ID
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> back(Long id) {
        FmsPaymentBillBase paymentBillBase = getById(id);
        if (Objects.isNull(paymentBillBase)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        // 不是未完成单据不可退回
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(paymentBillBase.getBillStatus())) {
            return BaseResult.ofFail(FmsErrorCode.THE_CURRENT_DOCUMENT_IS_NON_REFUNDABLE);
        }

        // 合并单据不可退回
        if (Boolean.TRUE.equals(paymentBillBase.getIsSubBill())) {
            return BaseResult.ofFail(FmsErrorCode.CONSOLIDATED_DOCUMENTS_ARE_NON_REFUNDABLE);
        }

        // 获取对应上游订单
        List<FmsPaymentRelationBill> relationBills = relationBillService.list(new LambdaQueryWrapper<FmsPaymentRelationBill>()
                .eq(FmsPaymentRelationBill::getBillId, id));
        if (CollUtil.isEmpty(relationBills)) {
            return BaseResult.ofFail(FmsErrorCode.NOT_ASSOCIATED_WITH_UPSTREAM_ORDERS_NON_REFUNDABLE);
        }

        // 上游单据冻结不可退回
        boolean isFreeze = relationBills.stream().anyMatch(i -> Boolean.TRUE.equals(i.getOrderFreezeStatus()));
        if (isFreeze) {
            return BaseResult.ofFail(FmsErrorCode.UPSTREAM_ORDERS_HAVE_BEEN_FROZEN_NON_REFUNDABLE);
        }

        // 上游单据关联进项发票校验： 关联进项发票 部分收票or全部收票，禁止撤回，提示："该单据已存在收票记录，请先解除绑定后，再撤回"；
        relationBills.forEach(i -> fmsInputInvoiceChangeService.doCheckBackBySourceOrderIdAndType(Collections.singletonList(i.getRelationId()), paymentBillBase.getSourceBillType(), Boolean.FALSE));

        // 退回 物理删除当前单据
        baseMapper.physicalDelete(id);
        // 删除溯源信息
        orderTraceService.delete(id);
        // 删除关联订单信息
        relationBillService.getBaseMapper().delete(new LambdaQueryWrapper<FmsPaymentRelationBill>()
                .eq(FmsPaymentRelationBill::getBillId, id));
        // 作废上游单据审批流程
        List<Long> upstreamOrderIds = relationBills.stream().map(FmsPaymentRelationBill::getRelationId).toList();
        upstreamOrderIds.forEach(i -> processOperation.disable(i));

        // 更改上游单据审批状态/单据状态
        if (BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue().equals(paymentBillBase.getSourceBillType())) {
            paymentApplyBillService.update(new LambdaUpdateWrapper<FmsPaymentApplyBillBase>()
                    .set(FmsPaymentApplyBillBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .set(FmsPaymentApplyBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .in(FmsPaymentApplyBillBase::getBillId, upstreamOrderIds));
            List<FmsPaymentApplyBillBase> fmsPaymentApplyBillBases = paymentApplyBillService.listByIds(upstreamOrderIds);
            fmsPaymentApplyBillBases.forEach(i -> pushMessage(i.getCreateBy(), i.getOrgId(),
                    i.getTenantId(), BizSourceBillTypeEnum.PAYMENT_APPLY_BILL, i.getBillCode(), i.getBillId(), MessageKeyEnum.PAYMENT_APPLY_RETURN_MSG));
            // 进项发票未开票删除
            fmsInputInvoiceChangeService.doDeleteForPaymentBack(upstreamOrderIds, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue(), paymentBillBase, SecurityUtil.getUser().getRealName());

        } else if (BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(paymentBillBase.getSourceBillType())) {
            expenseApplyService.update(new LambdaUpdateWrapper<FmsExpenseApply>()
                    .set(FmsExpenseApply::getApprovalStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .set(FmsExpenseApply::getApplyStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .in(FmsExpenseApply::getApplyId, upstreamOrderIds));
            List<FmsExpenseApply> fmsExpenseApplies = expenseApplyService.listByIds(upstreamOrderIds);
            fmsExpenseApplies.forEach(i -> {
                // 发送消息
                pushMessage(i.getCreateBy(), i.getOrgId(), i.getTenantId(),
                        BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER, i.getApplyCode(), i.getApplyId(), MessageKeyEnum.EXPENSE_APPLY_ORDER_RETURN_MSG);
                // 恢复借款余额
                expenseApplyService.restoreLoanBalance(i.getApplyId());
            });
            // 进项发票未开票删除
            fmsInputInvoiceChangeService.doDeleteForPaymentBack(upstreamOrderIds, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue(), paymentBillBase, SecurityUtil.getUser().getRealName());

        } else if (BizSourceBillTypeEnum.REFUND_APPLY_BILL.getValue().equals(paymentBillBase.getSourceBillType())) {
            fmsRefundApplyBillService.update(new LambdaUpdateWrapper<FmsRefundApplyBillBase>()
                    .set(FmsRefundApplyBillBase::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .set(FmsRefundApplyBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .in(FmsRefundApplyBillBase::getBillId, upstreamOrderIds));
            List<FmsRefundApplyBillBase> fmsRefundApplyBillBases = fmsRefundApplyBillService.listByIds(upstreamOrderIds);
            fmsRefundApplyBillBases.forEach(i -> pushMessage(i.getCreateBy(), i.getOrgId(), i.getTenantId(),
                    BizSourceBillTypeEnum.REFUND_APPLY_BILL, i.getBillCode(), i.getBillId(), MessageKeyEnum.REFUND_APPLY_BILL_RETURN_MSG));
        } else if (BizSourceBillTypeEnum.BORROW_MONEY_BILL.getValue().equals(paymentBillBase.getSourceBillType())) {
            borrowMoneyBillService.update(new LambdaUpdateWrapper<FmsBorrowMoneyBillBase>()
                    .set(FmsBorrowMoneyBillBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .set(FmsBorrowMoneyBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .in(FmsBorrowMoneyBillBase::getBillId, upstreamOrderIds));
            List<FmsBorrowMoneyBillBase> fmsBorrowMoneyBillBases = borrowMoneyBillService.listByIds(upstreamOrderIds);
            fmsBorrowMoneyBillBases.forEach(i -> pushMessage(i.getCreateBy(), i.getOrgId(), i.getTenantId(),
                    BizSourceBillTypeEnum.BORROW_MONEY_BILL, i.getBillCode(), i.getBillId(), MessageKeyEnum.BORROW_MONEY_BILL_RETURN_MSG));
        } else if (BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue().equals(paymentBillBase.getSourceBillType())) {
            expenseApplyService.update(new LambdaUpdateWrapper<FmsExpenseApply>()
                    .set(FmsExpenseApply::getApprovalStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .set(FmsExpenseApply::getApplyStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .in(FmsExpenseApply::getApplyId, upstreamOrderIds));
            List<FmsExpenseApply> travelExpenseApply = expenseApplyService.listByIds(upstreamOrderIds);
            travelExpenseApply.forEach(i -> {
                pushMessage(i.getCreateBy(), i.getOrgId(), i.getTenantId(),
                        BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER, i.getApplyCode(), i.getApplyId(), MessageKeyEnum.TRAVEL_EXPENSE_APPLY_ORDER_RETURN_MSG);
                // 恢复借款余额
                expenseApplyService.restoreLoanBalance(i.getApplyId());
            });
            // 进项发票未开票删除
            fmsInputInvoiceChangeService.doDeleteForPaymentBack(upstreamOrderIds, BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue(), paymentBillBase, SecurityUtil.getUser().getRealName());

        }
        return BaseResult.ofSuccess();
    }

    private static void pushMessage(Long createBy,
                                    Long orgId,
                                    Long tenantId,
                                    BizSourceBillTypeEnum billTypeEnum,
                                    String code,
                                    Long billId,
                                    MessageKeyEnum messageKeyEnum) {
        MessagePushParam messagePushParam = new MessagePushParam();
        messagePushParam.setToIds(Collections.singleton(createBy));
        messagePushParam.setOrgId(orgId);
        messagePushParam.setTenantId(tenantId);
        // 消息模板
        MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{CommonI18nParamUtil.getCurlyBracesParam(billTypeEnum.getValue()), code});
        messagePushParam.setBodyParam(bodyParam);
        messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(billId, billTypeEnum, code, createBy));
        MessagePushUtil.asyncPushMessage(messageKeyEnum, messagePushParam);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> writeOff(Long id) {
        FmsPaymentBillBase paymentBillBase = getById(id);
        if (ObjectUtil.isNull(paymentBillBase)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        // 校验操作权限：仅制单人及其上级
        verifyOperationAuth(paymentBillBase, user);

        // 红冲逻辑开始
        // 更新上游：付款申请单、费用报销单、退款申请单 的单据状态为未完成
        // 获取上游单据，根据类型寻找不同单据
        String sourceBillIdStr = paymentBillBase.getSourceBillId();
        // 校验：如果是合并单据则只能选子单进行红冲
        String[] sourceBillIds = sourceBillIdStr.split(",");
        if (sourceBillIds.length > 1) {
            return BaseResult.ofFail(FmsErrorCode.ONLY_SELECT_SUB_ORDERS_FOR_RED_OFFSET);
        }
        Long sourceBillId = Long.valueOf(sourceBillIdStr);
        Integer sourceBillType = paymentBillBase.getSourceBillType();
        if (BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(sourceBillType)) {
            expenseApplyService.paymentBillWriteOffProcessLogic(sourceBillId);
        }
        if (BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue().equals(sourceBillType)) {
            paymentApplyBillService.paymentBillWriteOffProcessLogic(sourceBillId);
        }
        if (BizSourceBillTypeEnum.REFUND_APPLY_BILL.getValue().equals(sourceBillType)) {
            fmsRefundApplyBillService.paymentBillWriteOffProcessLogic(sourceBillId);
        }

        // 生成红单
        FmsPaymentBillBase redBill = new FmsPaymentBillBase();
        BeanUtil.copyProperties(paymentBillBase, redBill);
        redBill.setBillId(IdWorker.getId());
        redBill.setIsRedBill(Boolean.TRUE);
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PAYMENT_BILL, BizSourceBillTypeEnum.PAYMENT_BILL,
                redBill.getBillId(), "", redBill.getOrgId(), redBill.getTenantId());
        redBill.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        redBill.setActuallyAmount(paymentBillBase.getActuallyAmount().negate());
        redBill.setPayableAmount(paymentBillBase.getPayableAmount().negate());
        redBill.setRedSourceBillId(paymentBillBase.getBillId());
        redBill.setRedSourceBillCode(paymentBillBase.getBillCode());
        redBill.setIsSubBill(Boolean.FALSE);
        redBill.setIsAbnormal(Boolean.FALSE);
        Date now = new Date();
        redBill.setCreateTime(now);
        redBill.setUpdateTime(now);

        // 红单关联订单
        List<FmsPaymentRelationBill> relationBills = relationBillService.list(new LambdaQueryWrapper<FmsPaymentRelationBill>()
                .eq(FmsPaymentRelationBill::getBillId, id));
        List<FmsPaymentRelationBill> relationBillInsertBatch = new ArrayList<>();
        for (FmsPaymentRelationBill relationBill : relationBills) {
            FmsPaymentRelationBill relationBillInsert = new FmsPaymentRelationBill();
            BeanUtil.copyProperties(relationBill, relationBillInsert);
            relationBillInsert.setBillId(redBill.getBillId());
            relationBillInsert.setId(IdWorker.getId());
            relationBillInsert.setIsCancel(BizOrderIsCancelEnum.NORMAL.getValue());
            relationBillInsertBatch.add(relationBillInsert);
        }
        // 订单溯源
        WmsOrderTrace wmsOrderTrace = new WmsOrderTrace();
        wmsOrderTrace.setOrderType(BizSourceBillTypeEnum.PAYMENT_BILL.getValue());
        wmsOrderTrace.setOrderId(redBill.getBillId());
        wmsOrderTrace.setOrderCode(redBill.getBillCode());
        wmsOrderTrace.setPreOrderId(paymentBillBase.getBillId());
        wmsOrderTrace.setTraceTime(System.currentTimeMillis());

        // 附件
        mergeFiles(Lists.newArrayList(paymentBillBase.getBillId()), paymentBillBase.getCreateBy(), redBill);
        // 保存红单
        baseMapper.insert(redBill);
        // 批量保存红单关联订单
        if (CollUtil.isNotEmpty(relationBillInsertBatch)) {
            log.info("保存红单关联数据:{}", relationBillInsertBatch);
            relationBillService.insertBatch(relationBillInsertBatch);
        }
        // 新增订单溯源信息
        orderTraceService.save(wmsOrderTrace);

        // 标记已被红冲单据
        update(new LambdaUpdateWrapper<FmsPaymentBillBase>()
                .set(FmsPaymentBillBase::getRedSourceBillId, redBill.getBillId())
                .set(FmsPaymentBillBase::getRedSourceBillCode, redBill.getBillCode())
                .set(FmsPaymentBillBase::getIsRedReverse, Boolean.TRUE)
                .set(FmsPaymentBillBase::getIsAbnormal, Boolean.FALSE)
                .eq(FmsPaymentBillBase::getBillId, id));

        // 如果是子单则查询母单并标记红虫
        if (Boolean.TRUE.equals(paymentBillBase.getIsSubBill())) {
            List<FmsPaymentBillMergeRelation> mergeRelations = mergeRelationService.list(new LambdaQueryWrapper<FmsPaymentBillMergeRelation>()
                    .eq(FmsPaymentBillMergeRelation::getSourceBillId, id));
            List<Long> mergeBillIds = mergeRelations.stream().map(FmsPaymentBillMergeRelation::getMergeBillId).distinct().toList();
            if (CollUtil.isNotEmpty(mergeBillIds)) {
                update(new LambdaUpdateWrapper<FmsPaymentBillBase>()
                        .set(FmsPaymentBillBase::getIsRedReverse, Boolean.TRUE)
                        .in(FmsPaymentBillBase::getBillId, mergeBillIds));
            }
        }


        return BaseResult.ofSuccess();
    }

    public void verifyOperationAuth(FmsPaymentBillBase paymentBillBase, SecurityUserInfo user) {
        Set<Long> authUserIds = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
        authUserIds.add(user.getUserId());
        if (!authUserIds.contains(paymentBillBase.getCreateBy())) {
            throw new ServiceException(FmsErrorCode.E70867);
        }

        // 校验单据状态
        if (!BizOrderStatusEnum.COMPLETED.getValue().equals(paymentBillBase.getBillStatus())) {
            throw new ServiceException(FmsErrorCode.E70868);
        }

        // 校验所选单据是否本身就是红单
        if (Boolean.TRUE.equals(paymentBillBase.getIsRedBill())) {
            throw new ServiceException(FmsErrorCode.E70869);
        }

        // 已被红冲的单据不能进行红冲
        if (Boolean.TRUE.equals(paymentBillBase.getIsRedReverse())) {
            throw new ServiceException(FmsErrorCode.E70878);
        }
    }

    public BaseResult<Boolean> hasInputInvoice(Long billId) {
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    public List<FmsPaymentBillBase> selectBySourceBill(List<Long> applyIds, Integer sourceOrderType) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsPaymentBillBase>()
                .in(FmsPaymentBillBase::getSourceId, applyIds)
                .eq(FmsPaymentBillBase::getSourceBillType, sourceOrderType)
                .eq(FmsPaymentBillBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(FmsPaymentBillBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));

    }

    public List<FmsPaymentBillBase> getPaymentBillsByPaymentDate(Date startTime, Date endTime, Long orgId) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsPaymentBillBase>()
                .eq(FmsPaymentBillBase::getOrgId, orgId)
                .eq(FmsPaymentBillBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(FmsPaymentBillBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .ge(FmsPaymentBillBase::getPaymentTime, startTime)
                .le(FmsPaymentBillBase::getPaymentTime, endTime));

    }

    /**
     * 根据付款申请单获取申请单的实际付款日期
     *
     * @param billIdList 付款申请单id集合
     * @return 付款申请单和付款单的实际付款日期
     */
    public Map<String, Date> getPaymentTimeByBillId(List<Long> billIdList) {
        List<FmsPaymentBillBase> paymentBillBases = baseMapper.selectBySourceOrder(billIdList);
        if (CollUtil.isEmpty(paymentBillBases)) {
            return Maps.newHashMap();
        }
        return paymentBillBases.stream()
                .collect(Collectors.toMap(FmsPaymentBillBase::getSourceBillId, FmsPaymentBillBase::getPaymentTime));

    }
}
