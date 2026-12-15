package com.huake.erp.fms.service;

import cn.hutool.core.bean.BeanUtil;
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
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.dao.FmsRepaymentBillMapper;
import com.huake.erp.fms.entity.FmsLoanRepaymentRecord;
import com.huake.erp.fms.entity.FmsRepaymentBillBase;
import com.huake.erp.fms.vo.req.FmsRepaymentBillBaseReqVo;
import com.huake.erp.fms.vo.req.FmsRepaymentBillBaseVo;
import com.huake.erp.fms.vo.resp.FmsRepaymentBillBaseDetailVo;
import com.huake.erp.fms.vo.resp.FmsRepaymentBillBasePageVo;
import com.huake.erp.fms.vo.resp.FmsRepaymentInfoRespVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 还款单业务服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-13
 */
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.REPAYMENT_BILL})
public class FmsRepaymentBillService extends ServiceImpl<FmsRepaymentBillMapper, FmsRepaymentBillBase> implements IFileObjService, IBizPrintService {

    @Resource
    private FmsRepaymentBillService repaymentBillService;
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
     * 还款单审核触发业务
     */
    @Resource
    private FmsRepaymentBillApproveService repaymentBillApproveService;
    /**
     * 文件上传接口
     */
    @Resource
    private SysFileService sysFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;

    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<FmsRepaymentBillBaseDetailVo> baseResult = this.getRepaymentBill(orderId);
        if (baseResult.isSuccess()) {
            FmsRepaymentBillBaseDetailVo detailData = baseResult.getData();
            return detailData;
        }
        return null;
    }

    @Override
    public String specialProcessingFields(JSONObject obj, String printKey) {
        BigDecimal tradeObj = obj.getBigDecimal("本单数据源-借款金额");
        if (tradeObj != null) {
            obj.put("本单数据源-大写借款金额", HtmlToPdfUtils.convertToChineseCurrency(tradeObj));
        }
        if (StringUtils.equals(printKey, "本单数据源-借款金额")) {
            BigDecimal price = obj.getBigDecimal("本单数据源-借款金额");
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
     * 新增
     *
     * @param repaymentBillBaseVo 还款单信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<FmsRepaymentBillBase> insert(FmsRepaymentBillBaseVo repaymentBillBaseVo) {
        long id = IdWorker.getId();
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        FmsRepaymentBillBase repaymentBillBase = new FmsRepaymentBillBase();
        BeanUtil.copyProperties(repaymentBillBaseVo, repaymentBillBase);
        repaymentBillBase.setBillId(id);
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.REPAYMENT_BILL,
                BizSourceBillTypeEnum.REPAYMENT_BILL, id, repaymentBillBaseVo.getBillCode(), user.getOrgId(), user.getTenantId());
        repaymentBillBase.setBillCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        repaymentBillBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        repaymentBillBase.setCreateName(user.getRealName());
        repaymentBillBase.setOrgId(user.getOrgId());
        save(repaymentBillBase);
        // 还款信息处理
        if (CollUtil.isNotEmpty(repaymentBillBaseVo.getRepaymentRecords())) {
            repaymentInfoHandle(repaymentBillBase, repaymentBillBaseVo.getRepaymentRecords(), user);
        }
        // 附件处理
        sysFileService.updateFileRelated(repaymentBillBaseVo.getFileReq(), repaymentBillBase.getBillId());
        if (CollUtil.isNotEmpty(repaymentBillBaseVo.getRepaymentRecords())) {
            wmsOrderTraceService.insertBatch(repaymentBillBaseVo.getRepaymentRecords().stream().map(r -> {
                WmsOrderTrace trace = new WmsOrderTrace();
                trace.setOrderId(id);
                trace.setOrderCode(repaymentBillBase.getBillCode());
                trace.setPreOrderId(r.getLoanId());
                trace.setOrderType(BizSourceBillTypeEnum.REPAYMENT_BILL.getValue());
                return trace;
            }).toList());
        }
        return BaseResult.ofSuccess(repaymentBillBase);
    }

    /**
     * 删除
     *
     * @param id 还款单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> delete(Long id) {
        FmsRepaymentBillBase repaymentBillBase = getById(id);
        if (ObjectUtil.isNull(repaymentBillBase)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(repaymentBillBase.getBillStatus())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_DELETE);
        }

        removeById(id);
        // 删除关联借款单信息
        loanRepaymentRecordService.getBaseMapper().deleteByObjId(id);
        sysFileService.deleteFileByObjIds(Collections.singleton(id));
        wmsOrderTraceService.delete(id);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改
     *
     * @param id                  还款单id
     * @param repaymentBillBaseVo 还款单信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(Long id, FmsRepaymentBillBaseVo repaymentBillBaseVo) {
        FmsRepaymentBillBase repaymentBillBase = getById(id);
        if (ObjectUtil.isNull(repaymentBillBase) || CollUtil.isEmpty(repaymentBillBaseVo.getRepaymentRecords())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        if (PcsFlowStateEnum.PENDING.getCode().equals(repaymentBillBase.getFlowState())
                || PcsFlowStateEnum.AGREED.getCode().equals(repaymentBillBase.getFlowState())
                || PcsFlowStateEnum.EMPTY.getCode().equals(repaymentBillBase.getFlowState())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_UPDATE_OR_SUBMIT);
        }

        // 更新基础信息
        BeanUtil.copyProperties(repaymentBillBaseVo, repaymentBillBase);
        if (PcsFlowStateEnum.REJECTED.getCode().equals(repaymentBillBase.getFlowState())) {
            processOperation.disable(id);
            repaymentBillBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        // 更新还款信息
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        if (CollUtil.isNotEmpty(repaymentBillBaseVo.getRepaymentRecords())) {
            loanRepaymentRecordService.remove(new LambdaQueryWrapper<FmsLoanRepaymentRecord>()
                    .eq(FmsLoanRepaymentRecord::getObjId, id)
                    .eq(FmsLoanRepaymentRecord::getOrgId, user.getOrgId()));
            repaymentInfoHandle(repaymentBillBase, repaymentBillBaseVo.getRepaymentRecords(), user);
        }
        updateById(repaymentBillBase);
        // 附件处理
        sysFileService.updateFileRelated(repaymentBillBaseVo.getFileReq(), repaymentBillBase.getBillId());
        wmsOrderTraceService.delete(id);
        if (CollUtil.isNotEmpty(repaymentBillBaseVo.getRepaymentRecords())) {
            wmsOrderTraceService.insertBatch(repaymentBillBaseVo.getRepaymentRecords().stream().map(r -> {
                WmsOrderTrace trace = new WmsOrderTrace();
                trace.setOrderId(id);
                trace.setOrderCode(repaymentBillBase.getBillCode());
                trace.setPreOrderId(r.getLoanId());
                trace.setOrderType(BizSourceBillTypeEnum.REPAYMENT_BILL.getValue());
                return trace;
            }).toList());
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 处理还款信息
     *
     * @param repaymentBillBase 还款单信息
     * @param repaymentRecords  还款记录
     * @param user              当前登录人信息
     */
    private void repaymentInfoHandle(FmsRepaymentBillBase repaymentBillBase, List<FmsLoanRepaymentRecord> repaymentRecords, SecurityUserInfo user) {
        Long billId = repaymentBillBase.getBillId();
        String billCode = repaymentBillBase.getBillCode();
        for (FmsLoanRepaymentRecord e : repaymentRecords) {
            e.setObjId(billId);
            e.setObjCode(billCode);
            e.setObjType(BizSourceBillTypeEnum.REPAYMENT_BILL.getValue());
            e.setOrgId(user.getOrgId());
            e.setCreateName(user.getRealName());
        }
        loanRepaymentRecordService.saveBatch(repaymentRecords);
    }

    /**
     * 列表查询
     *
     * @param reqVo 查询参数
     * @return 还款单列表
     */
    public BaseResult<Page<FmsRepaymentBillBasePageVo>> listRepaymentBill(FmsRepaymentBillBaseReqVo reqVo) {
        Page<FmsRepaymentBillBasePageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        Page<FmsRepaymentBillBasePageVo> iPage =
                baseMapper.listRepaymentBill(page, reqVo, SecurityUtil.getUser().getOrgId());

        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 查询详情
     *
     * @param id 还款单id
     * @return 还款单详情
     */
    public BaseResult<FmsRepaymentBillBaseDetailVo> getRepaymentBill(Long id) {
        FmsRepaymentBillBase repaymentBillBase = getById(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (ObjectUtil.isNull(repaymentBillBase) || !Objects.equals(repaymentBillBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        FmsRepaymentBillBaseDetailVo repaymentBillBaseDetailVo = new FmsRepaymentBillBaseDetailVo();
        BeanUtil.copyProperties(repaymentBillBase, repaymentBillBaseDetailVo);

        // 获取还款信息
        List<FmsRepaymentInfoRespVo> repaymentRecords =
                loanRepaymentRecordService.getBaseMapper().listRepaymentInfoByObjId(id);
        repaymentBillBaseDetailVo.setRepaymentRecords(repaymentRecords);
        // 获取附件信息
        List<BizFileResp> fullFiles = fileRelatedSearchService.getFullFileByObjId(id);
        repaymentBillBaseDetailVo.setFileResps(fullFiles);
        return BaseResult.ofSuccess(repaymentBillBaseDetailVo);
    }

    /**
     * 提交
     *
     * @param id                  还款单id
     * @param repaymentBillBaseVo 还款单信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(Long id, FmsRepaymentBillBaseVo repaymentBillBaseVo) {
        FmsRepaymentBillBase repaymentBillBase = getById(id);
        BaseResult<Object> result = BaseResult.ofSuccess();
        // 保存提交时的单据信息
        if (ObjectUtil.isNull(repaymentBillBase)) {
            BaseResult<FmsRepaymentBillBase> insert = repaymentBillService.insert(repaymentBillBaseVo);
            if (!insert.isSuccess()) {
                return BaseResult.ofFail(FmsErrorCode.REPAYMENT_BILL_SAVE_FAILURE);
            }
            repaymentBillBase = insert.getData();
            id = repaymentBillBase.getBillId();
        } else {
            if (!PcsFlowStateEnum.NONE_COMMIT.getCode().equals(repaymentBillBase.getFlowState())
                    && !PcsFlowStateEnum.REJECTED.getCode().equals(repaymentBillBase.getFlowState())) {
                return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_SUBMIT);
            }
            result = repaymentBillService.edit(id, repaymentBillBaseVo);
        }
        // 提交审核并修改单据状态
        if (result.isSuccess()) {
            update(new LambdaUpdateWrapper<FmsRepaymentBillBase>()
                    .set(FmsRepaymentBillBase::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue())
                    .set(FmsRepaymentBillBase::getFlowState, PcsFlowStateEnum.PENDING.getCode())
                    .eq(FmsRepaymentBillBase::getBillId, id));
            processOperation.createProcess(getPcsSubmitParam(repaymentBillBase))
                    .addTrigger(PcsHiTriggerEnum.AGREE, repaymentBillApproveService::approvePass)
                    .addTrigger(PcsHiTriggerEnum.REJECT, repaymentBillApproveService::reject)
                    .setStateColumn(FmsRepaymentBillBase::getFlowState)
                    .start();
        }
        return result;
    }

    /**
     * 取消提交
     *
     * @param id 还款单id
     * @return 是否成功
     */
    public BaseResult<Object> cancel(Long id) {
        FmsRepaymentBillBase repaymentBillBase = getById(id);
        if (!PcsFlowStateEnum.PENDING.getCode().equals(repaymentBillBase.getFlowState())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_CANCEL_SUBMIT);
        }

        BaseResult<Object> result = processOperation.cancel(id);
        if (result.isSuccess()) {
            update(new LambdaUpdateWrapper<FmsRepaymentBillBase>()
                    .set(FmsRepaymentBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .set(FmsRepaymentBillBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .eq(FmsRepaymentBillBase::getBillId, id));
        }
        return result;
    }

    /**
     * 删除还款信息
     *
     * @param id 还款信息id
     * @return 是否成功
     */
    public BaseResult<String> delRepaymentInfo(Long id) {
        loanRepaymentRecordService.removeById(id);
        return BaseResult.ofSuccess();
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
        List<FmsRepaymentBillBase> manages = this.list(new LambdaQueryWrapper<FmsRepaymentBillBase>()
                .in(FmsRepaymentBillBase::getBillId, ids));
        for (FmsRepaymentBillBase info : manages) {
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
     * @param repaymentBillBase 还款单信息
     * @return 提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(FmsRepaymentBillBase repaymentBillBase) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(repaymentBillBase.getInstanceId());
        p.setFormId(repaymentBillBase.getBillId());
        p.setFormCode(repaymentBillBase.getBillCode());
        p.setPreparedBy(repaymentBillBase.getCreateBy());
        p.setPreparedName(repaymentBillBase.getCreateName());
        p.setDeptId(repaymentBillBase.getDeptId());
        p.setDeptName(repaymentBillBase.getDeptName());
        p.setBillDate(repaymentBillBase.getBillDate());
        p.setBillType(BizSourceBillTypeEnum.REPAYMENT_BILL.getValue());
        p.setBizFormData(repaymentBillBase);
        return p;
    }
}
