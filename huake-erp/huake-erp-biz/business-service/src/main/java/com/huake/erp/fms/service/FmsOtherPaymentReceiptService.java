package com.huake.erp.fms.service;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.printutils.HtmlToPdfUtils;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.fms.dao.FmsOtherPaymentReceiptMapper;
import com.huake.erp.fms.entity.FmsOtherPaymentReceipt;
import com.huake.erp.fms.vo.req.FmsOtherPaymentReceiptSelVo;
import com.huake.erp.fms.vo.req.FmsOtherPaymentReceiptVo;
import com.huake.erp.fms.vo.resp.FmsOtherPaymentReceiptRespVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.AttachmentTypeEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 其他收付款单 服务实现类
 *
 * @author heyangyang
 * @since 2023-07-19
 */
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.OTHER_PAYMENT_DOCUMENT, dataCode = "otherPaymentReceipt")
public class FmsOtherPaymentReceiptService extends ServiceImpl<FmsOtherPaymentReceiptMapper, FmsOtherPaymentReceipt>
        implements IBizPrintService, IService<FmsOtherPaymentReceipt> {
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private ProcessOperation processOperation;

    /**
     * 其他收款单/其他付款单-分页
     *
     * @param selVo 请求数据
     * @return 开票申请数据
     */
    public BaseResult<Page<FmsOtherPaymentReceipt>> page(FmsOtherPaymentReceiptSelVo selVo) {
        selVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<FmsOtherPaymentReceipt> page = new Page<>(selVo.getPageNum(), selVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.page(page, selVo));
    }

    /**
     * 其他收款单/其他付款单-获取详情
     *
     * @param id 其他收款单/其他付款单id
     * @return 其他收款单/其他付款单详情
     */
    public BaseResult<FmsOtherPaymentReceipt> detail(Long id) {
        FmsOtherPaymentReceipt otherPaymentReceipt = getById(id);
        if (Objects.isNull(otherPaymentReceipt) || !Objects.equals(otherPaymentReceipt.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_OTHER_PAYMENT_RECEIPT_NOT_EXISTS);
        }
        return BaseResult.ofSuccess(otherPaymentReceipt);
    }

    /**
     * 其他收款单/其他付款单-新增
     *
     * @param receipt 参数
     * @return 是否新增成功
     */
    public BaseResult<Object> insert(FmsOtherPaymentReceipt receipt) {
        SecurityUserInfo user = SecurityUtil.getUser();
        receipt.setId(IdWorker.getId());
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.OTHER_PAYMENT_RECEIPT, BizSourceBillTypeEnum.OTHER_PAYMENT_RECEIPT,
                receipt.getId(), receipt.getCode(), user.getOrgId(), user.getTenantId());
        if (receipt.getBillType().equals(BizSourceBillTypeEnum.OTHER_PAYMENT_DOCUMENT.getValue())) {
            paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.OTHER_PAYMENT_DOCUMENT, BizSourceBillTypeEnum.OTHER_PAYMENT_DOCUMENT,
                    receipt.getId(), receipt.getCode(), user.getOrgId(), user.getTenantId());
        }
        receipt.setCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        receipt.setOrgId(user.getOrgId());
        save(receipt);
        return BaseResult.ofSuccess();
    }

    /**
     * 其他收款单/其他付款单-编辑
     *
     * @param receipt 编辑参数
     * @return 是否编辑成功
     */
    public BaseResult<Object> edit(FmsOtherPaymentReceipt receipt) {
        FmsOtherPaymentReceipt otherPaymentReceipt = getById(receipt.getId());
        BaseResult<Object> result = checkUpdateData(otherPaymentReceipt);
        if (Objects.nonNull(result)) {
            return result;
        }
        if (CommonConstants.SYSTEM_BY.equals(otherPaymentReceipt.getCreateBy())) {
            SecurityUserInfo user = SecurityUtil.getUser();
            SecurityUserInfo originalUser = user.getOriginalUser();
            receipt.setCreateBy(originalUser.getUserId());
            receipt.setCreateName(originalUser.getRealName());
        }
        updateById(receipt);
        return BaseResult.ofSuccess();
    }

    /**
     * 其他收款单/其他付款单-批量删除
     *
     * @param ids 其他收款单/其他付款单id集合
     * @return 是否成功
     */
    public BaseResult<Object> delete(List<Long> ids) {
        List<FmsOtherPaymentReceipt> fmsOtherPaymentReceipts = this.listByIds(ids);
        if (!Objects.equals(fmsOtherPaymentReceipts.size(), ids.size())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_OTHER_PAYMENT_RECEIPT_EXISTS_NOT_DOCUMENT);
        }

        if (fmsOtherPaymentReceipts.stream().anyMatch(fms -> Objects.equals(fms.getDocumentStatus(),
                BizOrderStatusEnum.COMPLETED.getValue()))) {
            return BaseResult.ofFail(FmsErrorCode.FMS_OTHER_PAYMENT_RECEIPT_EXISTS_COMPLETED_STATUS);
        }
        removeBatchByIds(ids);
        return BaseResult.ofSuccess();
    }

    /**
     * 其他收款单/其他付款单-提交
     *
     * @param receipt 入参
     * @return 返回的信息
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(FmsOtherPaymentReceipt receipt) {
        if (Objects.isNull(receipt.getId())) {
            insert(receipt);
        } else {
            edit(receipt);
        }

        FmsOtherPaymentReceipt update = getById(receipt.getId());
        update.setDocumentStatus(BizOrderStatusEnum.EXECUTE.getValue());

        // 设置本位币金额信息
        update.setBaseCurrencyAmount(CurrencyRateConvertUtil.convert(receipt.getCurrencyName(), receipt.getAmount()));
        updateById(update);
        //提交审核
        processOperation.createProcess(getPcsSubmitParam(update))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .setStateColumn(FmsOtherPaymentReceipt::getFlowState)
                .start();
        return BaseResult.ofSuccess();
    }

    private PcsBizEventResult rejected(Long id) {
        FmsOtherPaymentReceipt receipt = getById(id);
        receipt.setFlowState(PcsFlowStateEnum.REJECTED.getCode());
        receipt.setDocumentStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        updateById(receipt);
        return PcsBizEventResult.success();
    }

    private PcsBizEventResult approved(Long id) {
        FmsOtherPaymentReceipt receipt = getById(id);
        receipt.setFlowState(PcsFlowStateEnum.AGREED.getCode());
        receipt.setDocumentStatus(BizOrderStatusEnum.COMPLETED.getValue());
        updateById(receipt);
        return PcsBizEventResult.success();
    }

    public BaseResult<Object> countermandSubmit(Long id) {
        FmsOtherPaymentReceipt receipt = getById(id);
        if (Objects.isNull(receipt)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_OTHER_PAYMENT_RECEIPT_NOT_EXISTS);
        }
        BaseResult<Object> cancel = processOperation.cancel(id);
        if (cancel.isSuccess()) {
            receipt.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
            receipt.setDocumentStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
            updateById(receipt);
        }
        return cancel;
    }

    private PcsSubmitParam getPcsSubmitParam(FmsOtherPaymentReceipt receipt) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(receipt.getInstanceId());
        p.setFormId(receipt.getId());
        p.setFormCode(receipt.getCode());
        p.setPreparedBy(receipt.getCreateBy());
        p.setPreparedName(receipt.getCreateName());
        p.setBillType(receipt.getBillType());
        p.setBizFormData(receipt);
        return p;
    }

    /**
     * 还款单生成其他收款单
     *
     * @param fmsOtherPaymentReceiptVo 收款单数据
     */
    public void generateOtherPaymentReceipt(FmsOtherPaymentReceiptVo fmsOtherPaymentReceiptVo) {
        FmsOtherPaymentReceipt fmsOtherPaymentReceipt = new FmsOtherPaymentReceipt();
        BeanUtil.copyProperties(fmsOtherPaymentReceiptVo, fmsOtherPaymentReceipt);
        fmsOtherPaymentReceipt.setId(IdWorker.getId());
        // 设置必要的数据(类型，单据编号等信息)
        fmsOtherPaymentReceipt.setBillType(BizSourceBillTypeEnum.OTHER_PAYMENT_RECEIPT.getValue());
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.OTHER_PAYMENT_RECEIPT, BizSourceBillTypeEnum.OTHER_PAYMENT_RECEIPT,
                fmsOtherPaymentReceipt.getId(), fmsOtherPaymentReceipt.getCode(), fmsOtherPaymentReceiptVo.getOrgId(), fmsOtherPaymentReceiptVo.getTenantId());
        fmsOtherPaymentReceipt.setCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        fmsOtherPaymentReceipt.setDocumentDate(new Date());
        fmsOtherPaymentReceipt.setDocumentStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        save(fmsOtherPaymentReceipt);
    }


    /**
     * 更新数据校验
     *
     * @param otherPaymentReceipt 修改的其他收款/付款单数据
     * @return 是否有误
     */
    private BaseResult<Object> checkUpdateData(FmsOtherPaymentReceipt otherPaymentReceipt) {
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

    @Override
    public String specialProcessingFields(JSONObject obj, String printKey) {
        BigDecimal tradeObj = obj.getBigDecimal("本单数据源-付款金额");
        if (tradeObj != null) {
            obj.put("本单数据源-大写付款金额", HtmlToPdfUtils.convertToChineseCurrency(tradeObj));
        }
        if (StringUtils.equals(printKey, "本单数据源-付款金额")) {
            BigDecimal price = obj.getBigDecimal("本单数据源-付款金额");
            return String.valueOf(price);
        } else if (StringUtils.equals(printKey, "本单数据源-单据日期")) {
            String date = obj.getString("本单数据源-单据日期");
            if (StringUtils.isNotEmpty(date)) {
                date = date.split(" ")[0];
            }
            return String.valueOf(date);
        } else {
            return obj.getString(printKey);
        }
    }

    @Override
    public List<String> specialFields() {
        return Lists.newArrayList("本单数据源-付款金额", "本单数据源-单据日期");
    }

    @Override
    public List<BizFileResp> getAttachment(Long orderId, AttachmentTypeEnum attachmentTypeEnum) {
        // 订单不存在
        BaseResult<FmsOtherPaymentReceipt> baseResult = this.detail(orderId);
        List<BizFileResp> result = Lists.newArrayList();
        if (Objects.isNull(baseResult) || !baseResult.isSuccess()) {
            return result;
        }
        switch (attachmentTypeEnum) {
            case DOCUMENT_ATTACHMENT, PRODUCT_ASSOCIATION_FILE -> result.addAll(getOrderAttachment(orderId));
            case ALL -> {
                result.addAll(getOrderAttachment(orderId));
            }
            default -> log.error("数据错误");
        }
        return result;
    }

    private List<BizFileResp> getOrderAttachment(Long orderId) {
        return fileRelatedSearchService.getFullFileByObjId(orderId);
    }

    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<FmsOtherPaymentReceipt> baseResult = this.detail(orderId);
        if (baseResult.isSuccess()) {
            FmsOtherPaymentReceipt detailData = baseResult.getData();
            FmsOtherPaymentReceiptRespVo respVo = new FmsOtherPaymentReceiptRespVo();
            BeanUtils.copyProperties(detailData, respVo);
            SecurityUserInfo user = SecurityUtil.getUser();
            respVo.setFormId(orderId);
            respVo.setPrintOrgId(user.getOrgId());
            respVo.setPrintUserId(detailData.getCreateBy());
            return respVo;
        }
        return null;
    }

    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        FmsOtherPaymentReceipt orderBase = getById(orderId);
        if (Objects.isNull(orderBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NOT_EXIST);
        }
        BizExcelPrintCodeAccountVo vo = new BizExcelPrintCodeAccountVo();
        vo.setOrderCode(orderBase.getCode());
        vo.setCollectionAccountId(null);
        return vo;
    }

    public BaseResult<Object> writeOff(Long id) {
        checkWriteOff(id);
        // 生成红单
        FmsOtherPaymentReceipt otherPaymentReceipt = getById(id);
        if (Objects.isNull(otherPaymentReceipt)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        // 校验操作权限：仅制单人及其上级
        Set<Long> authUserIds = sysUserQueryService.selectUserAsLeader(otherPaymentReceipt.getCreateBy(), otherPaymentReceipt.getOrgId());
        authUserIds.add(otherPaymentReceipt.getCreateBy());
        if (!authUserIds.contains(user.getUserId())) {
            throw new ServiceException(FmsErrorCode.E70867);
        }

        // 校验单据状态
        if (!BizOrderStatusEnum.COMPLETED.getValue().equals(otherPaymentReceipt.getDocumentStatus())) {
            throw new ServiceException(FmsErrorCode.E70868);
        }

        // 校验所选单据是否本身就是红单
        if (Boolean.TRUE.equals(otherPaymentReceipt.getIsRedBill())) {
            throw new ServiceException(FmsErrorCode.E70869);
        }

        if (Boolean.TRUE.equals(otherPaymentReceipt.getIsRedReverse())) {
            throw new ServiceException(FmsErrorCode.E70878);
        }

        // 生成红单
        FmsOtherPaymentReceipt redBill = new FmsOtherPaymentReceipt();
        BeanUtil.copyProperties(otherPaymentReceipt, redBill);
        redBill.setId(IdWorker.getId());
        redBill.setIsRedBill(Boolean.TRUE);
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.OTHER_PAYMENT_DOCUMENT,
                BizSourceBillTypeEnum.OTHER_PAYMENT_DOCUMENT,
                redBill.getId(), "", redBill.getOrgId(), redBill.getTenantId());
        redBill.setCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        redBill.setAmount(otherPaymentReceipt.getAmount().negate());
        redBill.setBaseCurrencyAmount(otherPaymentReceipt.getBaseCurrencyAmount().negate());
        redBill.setRedSourceBillId(otherPaymentReceipt.getId());
        redBill.setRedSourceBillCode(otherPaymentReceipt.getCode());
        Date now = new Date();
        redBill.setCreateTime(now);
        redBill.setUpdateTime(now);

        // 订单溯源
        WmsOrderTrace wmsOrderTrace = new WmsOrderTrace();
        wmsOrderTrace.setOrderType(BizSourceBillTypeEnum.OTHER_PAYMENT_DOCUMENT.getValue());
        wmsOrderTrace.setOrderId(redBill.getId());
        wmsOrderTrace.setOrderCode(redBill.getCode());
        wmsOrderTrace.setPreOrderId(otherPaymentReceipt.getId());
        wmsOrderTrace.setTraceTime(System.currentTimeMillis());
        // 保存红单
        baseMapper.insert(redBill);
        // 新增订单溯源信息
        orderTraceService.save(wmsOrderTrace);

        // 标记已被红冲单据
        update(new LambdaUpdateWrapper<FmsOtherPaymentReceipt>()
                .set(FmsOtherPaymentReceipt::getIsRedReverse, Boolean.TRUE)
                .eq(FmsOtherPaymentReceipt::getId, id));

        return BaseResult.ofSuccess();
    }

    public void checkWriteOff(Long id) {
        FmsOtherPaymentReceipt otherPaymentReceipt = getById(id);

        if (Objects.isNull(otherPaymentReceipt)) {
            throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        // 校验操作权限：仅创建人及其上级
        // 查询从当前登录人的下级
        Set<Long> authUserIds = sysUserQueryService.selectUserAsLeader(user.getUserId(), otherPaymentReceipt.getOrgId());
        authUserIds.add(user.getUserId());
        // 判断创建人是否是当前登录人下级
        if (!authUserIds.contains(otherPaymentReceipt.getCreateBy())) {
            throw new ServiceException(FmsErrorCode.E70881);
        }

        // 校验单据状态
        if (!BizOrderStatusEnum.COMPLETED.getValue().equals(otherPaymentReceipt.getDocumentStatus())) {
            throw new ServiceException(FmsErrorCode.E70882);
        }

        // 校验所选单据是否本身就是红单
        if (Boolean.TRUE.equals(otherPaymentReceipt.getIsRedBill())) {
            throw new ServiceException(FmsErrorCode.E70883);
        }

        if (Boolean.TRUE.equals(otherPaymentReceipt.getIsRedReverse())) {
            throw new ServiceException(FmsErrorCode.E70884);
        }
    }
}
