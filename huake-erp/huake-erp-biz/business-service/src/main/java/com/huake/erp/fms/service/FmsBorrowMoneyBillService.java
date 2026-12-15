package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.printutils.HtmlToPdfUtils;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.dao.FmsBorrowMoneyBillMapper;
import com.huake.erp.fms.entity.FmsBorrowMoneyBillBase;
import com.huake.erp.fms.entity.FmsLoanRepaymentRecord;
import com.huake.erp.fms.enums.FmsBorrowDeductionTypeEnum;
import com.huake.erp.fms.vo.req.FmsBorrowMoneyBillBaseReqVo;
import com.huake.erp.fms.vo.req.FmsBorrowMoneyBillBaseVo;
import com.huake.erp.fms.vo.resp.FmsBorrowMoneyBillBaseDetailVo;
import com.huake.erp.fms.vo.resp.FmsBorrowMoneyBillBasePageVo;
import com.huake.erp.fms.vo.resp.FmsRepaymentRecordRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 借款单服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-12
 */
@Slf4j
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.BORROW_MONEY_BILL})
public class FmsBorrowMoneyBillService extends ServiceImpl<FmsBorrowMoneyBillMapper, FmsBorrowMoneyBillBase> implements IFileObjService, IBizPrintService {

    @Resource
    private FmsBorrowMoneyBillService borrowMoneyBillService;
    /**
     * 还款记录服务
     */
    @Resource
    private FmsLoanRepaymentRecordService loanRepaymentRecordService;
    /**
     * 审核服务
     */
    @Resource
    private ProcessOperation processOperation;
    /**
     * 借款单审核触发业务
     */
    @Resource
    private FmsBorrowMoneyBillApproveService borrowMoneyBillApproveService;
    /**
     * 订单溯源服务 BizSourceBillTypeEnum
     */
    @Resource
    private WmsOrderTraceService orderTraceService;
    /**
     * 文件上传接口
     */
    @Resource
    private SysFileService sysFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<FmsBorrowMoneyBillBaseDetailVo> baseResult = this.getBorrowMoneyBill(orderId);
        if (baseResult.isSuccess()) {
            FmsBorrowMoneyBillBaseDetailVo detailData = baseResult.getData();
            return detailData;
        }
        return null;
    }

    @Override
    public String specialProcessingFields(JSONObject obj, String printKey) {
        BigDecimal tradeObj = obj.getBigDecimal("本单数据源-还款金额");
        if (tradeObj != null) {
            obj.put("本单数据源-大写还款金额", HtmlToPdfUtils.convertToChineseCurrency(tradeObj));
        }
        if (StringUtils.equals(printKey, "本单数据源-还款金额")) {
            BigDecimal price = obj.getBigDecimal("本单数据源-还款金额");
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

    /**
     * 新增借款单
     *
     * @param borrowMoneyBillBaseVo 借款单信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> insert(FmsBorrowMoneyBillBaseVo borrowMoneyBillBaseVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        FmsBorrowMoneyBillBase borrowMoneyBillBase = new FmsBorrowMoneyBillBase();
        BeanUtils.copyProperties(borrowMoneyBillBaseVo, borrowMoneyBillBase);
        long id = IdWorker.getId();
        borrowMoneyBillBase.setBillId(id);
        borrowMoneyBillBase.setBorrowBalance(borrowMoneyBillBaseVo.getBorrowAmount());
        borrowMoneyBillBase.setCreateName(user.getRealName());
        borrowMoneyBillBase.setOrgId(user.getOrgId());
        borrowMoneyBillBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.BORROW_MONEY_BILL,
                BizSourceBillTypeEnum.BORROW_MONEY_BILL, id, borrowMoneyBillBaseVo.getBillCode(), user.getOrgId(), user.getTenantId());
        borrowMoneyBillBase.setBillCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        // 设置本位币
        BigDecimal baseCurrency = CurrencyRateConvertUtil
                .convert(borrowMoneyBillBase.getCurrencyName(), borrowMoneyBillBase.getBorrowAmount());
        borrowMoneyBillBase.setBaseCurrencyAmount(baseCurrency);
        save(borrowMoneyBillBase);
        // 附件处理
        sysFileService.updateFileRelated(borrowMoneyBillBaseVo.getFileReq(), borrowMoneyBillBase.getBillId());
        // 添加溯源信息
        orderTraceService.insert(BizSourceBillTypeEnum.BORROW_MONEY_BILL, borrowMoneyBillBase.getBillId(),
                borrowMoneyBillBase.getBillCode(), NumberConstants.LONG_ZERO);
        return BaseResult.ofSuccess(borrowMoneyBillBase.getBillId());
    }

    /**
     * 删除借款单
     *
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> delete(Long id) {
        FmsBorrowMoneyBillBase borrowMoneyBillBase = getById(id);
        if (ObjectUtil.isNull(borrowMoneyBillBase)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        // 只能删除未完成的单据
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(borrowMoneyBillBase.getBillStatus())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_DELETE);
        }

        removeById(id);
        // 删除附件
        sysFileService.deleteFileByObjIds(CollUtil.newArrayList(id));
        //删除溯源记录
        orderTraceService.delete(id);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改借款单
     *
     * @param borrowMoneyBillBaseVo 借款单信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(Long id, FmsBorrowMoneyBillBaseVo borrowMoneyBillBaseVo) {
        FmsBorrowMoneyBillBase borrowMoneyBillBase = getById(id);
        if (ObjectUtil.isNull(borrowMoneyBillBase)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        // 只能修改未提交或审核驳回单的单据
        if (PcsFlowStateEnum.PENDING.getCode().equals(borrowMoneyBillBase.getFlowState())
                || PcsFlowStateEnum.AGREED.getCode().equals(borrowMoneyBillBase.getFlowState())
                || PcsFlowStateEnum.EMPTY.getCode().equals(borrowMoneyBillBase.getFlowState())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_UPDATE_OR_SUBMIT);
        }

        BeanUtils.copyProperties(borrowMoneyBillBaseVo, borrowMoneyBillBase);
        // 审核驳回的单据修改后变更审核状态和单据状态
        if (PcsFlowStateEnum.REJECTED.getCode().equals(borrowMoneyBillBase.getFlowState())) {
            borrowMoneyBillBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
            processOperation.disable(id);
        }
        // 设置本位币
        BigDecimal baseCurrency = CurrencyRateConvertUtil
                .convert(borrowMoneyBillBase.getCurrencyName(), borrowMoneyBillBase.getBorrowAmount());
        borrowMoneyBillBase.setBaseCurrencyAmount(baseCurrency);
        updateById(borrowMoneyBillBase);
        // 附件处理
        sysFileService.updateFileRelated(borrowMoneyBillBaseVo.getFileReq(), borrowMoneyBillBase.getBillId());

        return BaseResult.ofSuccess();
    }

    /**
     * 查询借款单列表
     *
     * @param reqVo 查询参数
     * @return 借款单列表
     */
    public BaseResult<Page<FmsBorrowMoneyBillBasePageVo>> listBorrowMoneyBill(FmsBorrowMoneyBillBaseReqVo reqVo) {
        Page<FmsBorrowMoneyBillBasePageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<FmsBorrowMoneyBillBasePageVo> iPage = baseMapper.listBorrowMoneyBill(page, reqVo);

        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 查询详情
     *
     * @param id 借款单id
     * @return 借款单详情
     */
    public BaseResult<FmsBorrowMoneyBillBaseDetailVo> getBorrowMoneyBill(Long id) {
        FmsBorrowMoneyBillBase borrowMoneyBillBase = getById(id);
        if (ObjectUtil.isNull(borrowMoneyBillBase)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        FmsBorrowMoneyBillBaseDetailVo borrowMoneyBillBaseDetailVo = new FmsBorrowMoneyBillBaseDetailVo();
        BeanUtils.copyProperties(borrowMoneyBillBase, borrowMoneyBillBaseDetailVo);
        // 获取还款记录信息

        List<FmsRepaymentRecordRespVo> repaymentRecords =
                loanRepaymentRecordService.getBaseMapper()
                        .listRepaymentRecordByLoanId(id, SecurityUtil.getUser().getOrgId());
        BigDecimal totalRepayment = repaymentRecords.stream()
                .map(FmsRepaymentRecordRespVo::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal borrowBalance = borrowMoneyBillBaseDetailVo.getBorrowAmount().subtract(totalRepayment);
        if (BigDecimal.ZERO.compareTo(borrowBalance) > NumberConstants.INTEGER_ZERO) {
            return BaseResult.ofFail(FmsErrorCode.BORROW_MONEY_BILL_REPAYMENT_AMOUNT_ERROR);
        }

        borrowMoneyBillBaseDetailVo.setBorrowBalance(borrowBalance);
        borrowMoneyBillBaseDetailVo.setRepaymentRecords(repaymentRecords);
        List<BizFileResp> fullFiles = fileRelatedSearchService.getFullFileByObjId(id);
        borrowMoneyBillBaseDetailVo.setFileResps(fullFiles);
        return BaseResult.ofSuccess(borrowMoneyBillBaseDetailVo);
    }

    /**
     * 提交
     *
     * @param id                    借款单id
     * @param borrowMoneyBillBaseVo 借款单信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(Long id, FmsBorrowMoneyBillBaseVo borrowMoneyBillBaseVo) {
        FmsBorrowMoneyBillBase fmsBorrowMoneyBillBase = getById(id);
        if (ObjectUtil.isNull(id) || NumberConstants.LONG_ZERO.equals(id)) {
            BaseResult<Long> result = borrowMoneyBillService.insert(borrowMoneyBillBaseVo);
            if (!result.isSuccess()) {
                return BaseResult.ofFail(FmsErrorCode.BORROW_MONEY_BILL_INFO_SAVE_FAILURE);
            }
            id = result.getData();
        } else {
            if (!PcsFlowStateEnum.NONE_COMMIT.getCode().equals(fmsBorrowMoneyBillBase.getFlowState())
                    && !PcsFlowStateEnum.REJECTED.getCode().equals(fmsBorrowMoneyBillBase.getFlowState())) {
                return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_SUBMIT);
            }

            BaseResult<Object> result = borrowMoneyBillService.edit(id, borrowMoneyBillBaseVo);
            if (!result.isSuccess()) {
                return BaseResult.ofFail(FmsErrorCode.BORROW_MONEY_BILL_INFO_SAVE_FAILURE);
            }
        }
        update(new LambdaUpdateWrapper<FmsBorrowMoneyBillBase>()
                .set(FmsBorrowMoneyBillBase::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .set(FmsBorrowMoneyBillBase::getFlowState, PcsFlowStateEnum.PENDING.getCode())
                .eq(FmsBorrowMoneyBillBase::getBillId, id));
        processOperation.createProcess(getPcsSubmitParam(id))
                .addTrigger(PcsHiTriggerEnum.AGREE, borrowMoneyBillApproveService::approvePass)
                .addTrigger(PcsHiTriggerEnum.REJECT, borrowMoneyBillApproveService::reject)
                .setStateColumn(FmsBorrowMoneyBillBase::getFlowState)
                .start();
        return BaseResult.ofSuccess();
    }

    /**
     * 取消提交
     *
     * @param id 借款单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancel(Long id) {
        FmsBorrowMoneyBillBase borrowMoneyBillBase = getById(id);
        if (ObjectUtil.isNull(borrowMoneyBillBase)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        if (!PcsFlowStateEnum.PENDING.getCode().equals(borrowMoneyBillBase.getFlowState())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_CANCEL_SUBMIT);
        }

        BaseResult<Object> result = processOperation.cancel(id);
        if (result.isSuccess()) {
            update(new LambdaUpdateWrapper<FmsBorrowMoneyBillBase>()
                    .set(FmsBorrowMoneyBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .set(FmsBorrowMoneyBillBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .eq(FmsBorrowMoneyBillBase::getBillId, id));
        }
        return result;
    }

    /**
     * 查询当前登陆人且借款余额大于零的借款单
     *
     * @return 借款单列表
     */
    public BaseResult<Page<FmsBorrowMoneyBillBasePageVo>> listBorrowMoneyBillByApprove(PageVO pageVO) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Page<FmsBorrowMoneyBillBasePageVo> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        List<Long> billIds = baseMapper.listBillIds();
        Page<FmsBorrowMoneyBillBasePageVo> iPage =
                baseMapper.listBorrowMoneyBillByApprove(page, user.getUserId(), billIds, pageVO.getKeyword());
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 借款余额计算
     *
     * @param objId             还款关联单据id
     * @param deductionTypeEnum 扣除类型:1扣除，2冲回
     */
    @Transactional(rollbackFor = Exception.class)
    public void loanBalanceCompute(Long objId, FmsBorrowDeductionTypeEnum deductionTypeEnum) {
        // 获取审核通过单据关联借款单信息
        LambdaQueryWrapper<FmsLoanRepaymentRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FmsLoanRepaymentRecord::getObjId, objId);
        List<FmsLoanRepaymentRecord> loanRepaymentRecords = loanRepaymentRecordService.list(queryWrapper);
        // 获取关联借款单集合
        List<Long> billIds = loanRepaymentRecords.stream().map(FmsLoanRepaymentRecord::getLoanId)
                .toList();
        List<FmsBorrowMoneyBillBase> borrowMoneyBillBaseList = baseMapper.selectByIds(billIds);
        // 计算借款单借款余额
        for (FmsBorrowMoneyBillBase e : borrowMoneyBillBaseList) {
            BigDecimal deductionAmount = loanRepaymentRecords.stream().filter(i -> e.getBillId().equals(i.getLoanId()) && i.getIsDeduction())
                    .map(FmsLoanRepaymentRecord::getDeductionAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal balance = calBalance(deductionTypeEnum, e, deductionAmount);
            e.setBorrowBalance(balance);
        }
        // 更新借款余额
        borrowMoneyBillService.updateBatchById(borrowMoneyBillBaseList);
    }

    /**
     * 计算借款余额
     *
     * @param deductionTypeEnum 扣除类型枚举
     * @param e                 借款单基础信息对象
     * @param deductionAmount   扣除金额
     * @return 计算后的借款余额
     */
    private BigDecimal calBalance(FmsBorrowDeductionTypeEnum deductionTypeEnum, FmsBorrowMoneyBillBase e, BigDecimal deductionAmount) {
        BigDecimal result;
        if (FmsBorrowDeductionTypeEnum.DEDUCTION.equals(deductionTypeEnum)) {
            // 正常扣除操作
            result = e.getBorrowBalance().subtract(deductionAmount);
            // 本次抵扣金额不能大于借款单借款余额
            if (result.compareTo(BigDecimal.ZERO) < 0) {
                throw new ServiceException(FmsErrorCode.BORROW_DEDUCTION_MONEY_FAILURE);
            }
        } else {
            // 费用报销单撤回操作或者付款单退回操作
            result = e.getBorrowBalance().add(deductionAmount);
        }
        return result;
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
        List<FmsBorrowMoneyBillBase> manages = this.list(new LambdaQueryWrapper<FmsBorrowMoneyBillBase>()
                .in(FmsBorrowMoneyBillBase::getBillId, ids));
        for (FmsBorrowMoneyBillBase info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getBillCode());
            model.setObjId(info.getBillId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 获取提交参数
     *
     * @param id 主键id
     * @return 提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(Long id) {
        FmsBorrowMoneyBillBase fmsBorrowMoneyBillBase = getById(id);
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(fmsBorrowMoneyBillBase.getInstanceId());
        p.setFormId(id);
        p.setFormCode(fmsBorrowMoneyBillBase.getBillCode());
        p.setPreparedBy(fmsBorrowMoneyBillBase.getCreateBy());
        p.setPreparedName(fmsBorrowMoneyBillBase.getCreateName());
        p.setDeptId(fmsBorrowMoneyBillBase.getDeptId());
        p.setBillDate(fmsBorrowMoneyBillBase.getBillDate());
        p.setDeptName(fmsBorrowMoneyBillBase.getDeptName());
        p.setBillType(BizSourceBillTypeEnum.BORROW_MONEY_BILL.getValue());
        p.setBizFormData(fmsBorrowMoneyBillBase);
        return p;
    }
}
