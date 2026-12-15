package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.enums.SysBuildInBaseDataEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.wms.dao.WmsExpressTransMapper;
import com.huake.erp.wms.entity.WmsExpress;
import com.huake.erp.wms.entity.WmsExpressTrans;
import com.huake.erp.wms.entity.WmsSettlementBase;
import com.huake.erp.wms.entity.WmsSettlementRelateOrders;
import com.huake.erp.wms.vo.req.WmsExpressTransOptionVo;
import com.huake.erp.wms.vo.resp.WmsSettlementDetailVo;
import com.huake.erp.wms.vo.search.WmsExpressTransSearchVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 快递运输表(WmsExpressTrans)表服务实现类
 *
 * @author sunxk
 * @since 2023-05-30
 */
@Slf4j
@Service
public class WmsExpressTransService extends ServiceImpl<WmsExpressTransMapper, WmsExpressTrans> {

    @Resource
    private WmsExpressService expressService;

    @Resource
    private SysBaseDataService baseDataService;

    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    @Resource
    private ProcessOperation processOperation;

    @Resource
    private WmsOrderTraceService orderTraceService;

    @Resource
    private WmsSettlementBaseService settlementBaseService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;

    /**
     * 通过ID查询单条数据
     *
     * @param transId 主键
     * @return 实例对象
     */
    public BaseResult<WmsExpressTrans> queryDetailById(Long transId) {
        WmsExpressTrans expressTrans = this.queryTransById(transId);
        expressTrans.setExpressList(expressService.queryByTransId(transId));
        return BaseResult.ofSuccess(expressTrans);
    }


    private WmsExpressTrans queryTransById(Long transId) {
        WmsExpressTrans expressTrans = baseMapper.queryById(transId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(expressTrans) || !Objects.equals(expressTrans.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        return expressTrans;
    }

    /**
     * 分页查询
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<WmsExpressTrans>> getPage(WmsExpressTransSearchVo searchVo) {
        if (searchVo.getEndTime() != null) {
            searchVo.setEndTime(DateUtil.offsetDay(searchVo.getEndTime(), 1));
        }
        Page<WmsExpressTrans> page = new Page<>(searchVo.getPageNum(), searchVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getList(page, searchVo));
    }

    public BaseResult<Page<WmsExpressTrans>> getPageNoPermission(WmsExpressTransSearchVo searchVo) {
        if (searchVo.getEndTime() != null) {
            searchVo.setEndTime(DateUtil.offsetDay(searchVo.getEndTime(), 1));
        }
        Page<WmsExpressTrans> page = new Page<>(searchVo.getPageNum(), searchVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getListNoPermission(page, searchVo));
    }

    /**
     * 新增快递运输单
     *
     * @param expressTrans 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<WmsExpressTrans> insert(WmsExpressTrans expressTrans) {
        MBaseData baseData = baseDataService.selectOneById(expressTrans.getSettlementMethodId());
        if (Objects.isNull(baseData)) {
            BaseResult<SysBaseDataPageVo> baseDataById = baseDataService.getBaseDataById(expressTrans.getSettlementMethodId());
            if (!baseDataById.isSuccess() || Objects.isNull(baseDataById.getData())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_SETTLEMENT_METHOD_NO_EXIST);
            }
        }

        // 快递运输总费用
        Long transId = IdWorker.getId();
        SecurityUserInfo user = SecurityUtil.getUser();
        List<WmsExpress> expressList = expressTrans.getExpressList();
        if (CollUtil.isNotEmpty(expressList)) {
            expressList.forEach(express -> {
                express.setOrgId(user.getOrgId());
                express.setTransId(transId);
            });
            expressService.saveBatch(expressList);
        }
        // 保存快递运输单
        if (Objects.isNull(expressTrans.getTransStatus())) {
            expressTrans.setTransStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        if (Objects.isNull(expressTrans.getApprovalStatus())) {
            expressTrans.setApprovalStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        expressTrans.setTransId(transId);
        expressTrans.setOrgId(user.getOrgId());
        expressTrans.setCreateTime(new Date());
        expressTrans.setCreateName(user.getRealName());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.EXPRESS_TRANS, BizSourceBillTypeEnum.EXPRESS_SHIPPING,
                expressTrans.getTransId(), expressTrans.getTransCode(), user.getOrgId(), user.getTenantId());
        expressTrans.setTransCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        // 本位币计算
        BigDecimal baseCurrencyAmount =
                CurrencyRateConvertUtil.convert(expressTrans.getCurrencyName(), expressTrans.getTotalCost());
        expressTrans.setBaseCurrencyAmount(baseCurrencyAmount);
        baseMapper.insert(expressTrans);
        // 生成订单追溯信息
        orderTraceService.insert(BizSourceBillTypeEnum.EXPRESS_SHIPPING, expressTrans.getTransId(),
                expressTrans.getTransCode(), null);
        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(transId, expressTrans.getTransCode(), expressTrans.getWmsOrderRemark());
        return BaseResult.ofSuccess(expressTrans);
    }

    /**
     * 通过主键删除数据
     *
     * @param transId 主键
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> deleteByTransId(Long transId) {
        WmsExpressTrans expressTrans = getById(transId);
        List<Integer> flowStateList = Arrays.asList(BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue());
        if (flowStateList.contains(expressTrans.getTransStatus())) {
            return BaseResult.ofFail(WmsErrorCode.COMPLETED_AND_IN_EXECUTION_DOCUMENTS_CANNOT_BE_DELETED);
        }
        expressService.deleteByTransId(transId);
        return BaseResult.ofSuccess(baseMapper.deleteById(transId));
    }


    /**
     * 编辑快递运输单
     *
     * @param isSubmit       是否提交
     * @param transId        快递运输单id
     * @param expressTransVo 实体
     * @return 新增结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<WmsExpressTrans> edit(Boolean isSubmit, Long transId, WmsExpressTrans expressTransVo) {
        MBaseData baseData = baseDataService.selectOneById(expressTransVo.getSettlementMethodId());
        if (Objects.isNull(baseData)) {
            BaseResult<SysBaseDataPageVo> baseDataById = baseDataService.getBaseDataById(expressTransVo.getSettlementMethodId());
            if (!baseDataById.isSuccess() || Objects.isNull(baseDataById.getData())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_SETTLEMENT_METHOD_NO_EXIST);
            }
        }
        WmsExpressTrans expressTrans = this.queryTransById(transId);
        // 已完成的库存调拨出库单不能编辑
        if (BizOrderStatusEnum.COMPLETED.getValue().equals(expressTrans.getTransStatus())) {
            return BaseResult.ofFail(WmsErrorCode.COMPLETED_ORDERS_CANNOT_BE_EDITED_OR_SUBMITTED);
        }
        // 复制属性
        BeanUtil.copyProperties(expressTransVo, expressTrans);

        // 保存快递信息
        List<WmsExpress> expressList = expressTransVo.getExpressList();
        expressService.deleteByTransId(expressTransVo.getTransId());
        // 快递运输总费用
        if (CollUtil.isNotEmpty(expressList)) {
            SecurityUserInfo user = SecurityUtil.getUser();
            expressList.forEach(express -> {
                express.setOrgId(user.getOrgId());
                express.setTransId(transId);
            });
            expressService.saveBatch(expressList);
        }
        // 本位币计算
        BigDecimal baseCurrencyAmount =
                CurrencyRateConvertUtil.convert(expressTrans.getCurrencyName(), expressTrans.getTotalCost());
        expressTrans.setBaseCurrencyAmount(baseCurrencyAmount);
        // 审核驳回状态下 流程状态改为未提交
        updateBillStatus(isSubmit, transId, expressTrans);
        baseMapper.updateById(expressTrans);
        return BaseResult.ofSuccess(expressTrans);
    }

    private void updateBillStatus(Boolean isSubmit, Long transId, WmsExpressTrans expressTrans) {
        if (Objects.equals(expressTrans.getApprovalStatus(), PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(transId);
        }
        if (Objects.equals(isSubmit, Boolean.TRUE)) {
            // 提交时更新单据状态为执行中
            expressTrans.setTransStatus(BizOrderStatusEnum.EXECUTE.getValue());
        }
    }


    /**
     * 获取快递运输单下拉框
     *
     * @return 单条数据
     */
    public BaseResult<WmsExpressTransOptionVo> getOptionData(List<Integer> transStatus) {
        SecurityUserInfo user = SecurityUtil.getUser();
        WmsExpressTransSearchVo transSearchVo = new WmsExpressTransSearchVo();
        transSearchVo.setOrgId(user.getOrgId());
        transSearchVo.setTransStatus(transStatus);
        List<WmsExpressTrans> expressTrans = baseMapper.getFunnelData(transSearchVo);
        if (CollUtil.isEmpty(expressTrans)) {
            return BaseResult.ofSuccess(new WmsExpressTransOptionVo());
        }
        WmsExpressTransOptionVo optionVo = new WmsExpressTransOptionVo();
        Set<DownListVo> creator = new HashSet<>();
        Set<DownListVo> dept = new HashSet<>();
        for (WmsExpressTrans expressTran : expressTrans) {
            creator.add(new DownListVo(expressTran.getCreateBy(), expressTran.getCreateName(), null));
            dept.add(new DownListVo(expressTran.getDeptId(), expressTran.getDeptName(), null));
        }
        optionVo.setCreator(creator);
        optionVo.setDept(dept);
        optionVo.setCarrier(expressService.getAllCarrier(transSearchVo));
        return BaseResult.ofSuccess(optionVo);
    }


    /**
     * 提交快递运输单
     *
     * @param transId      快递运输单id
     * @param expressTrans 快递运输单编辑入参
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<WmsExpressTrans> submit(Long transId, WmsExpressTrans expressTrans) {
        // 校验系统参数 快递运输单审核流程是否开启 如未开启 则直接提交
        if (Objects.isNull(expressTrans.getInstanceId())) {
            return BaseResult.ofFail(CommonErrorCode.INSTANCE_ID_NOT_BE_NULL);
        }
        // 快递运输单提交时 修改状态为执行中
        expressTrans.setTransStatus(BizOrderStatusEnum.EXECUTE.getValue());
        expressTrans.setApprovalStatus(PcsFlowStateEnum.PENDING.getCode());
        BaseResult<WmsExpressTrans> baseResult;
        WmsExpressTrans trans = baseMapper.queryById(transId);
        if (CommonConstants.ZERO_LONG.equals(transId) && Objects.isNull(trans)) {
            // 如果不存在则先保存
            baseResult = this.insert(expressTrans);
        } else {
            // 提交时先保存
            baseResult = this.edit(true, transId, expressTrans);
        }
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        trans = baseResult.getData();
        // 提交审核流程
        processOperation.createProcess(getPcsSubmitParam(trans))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approvedAfter)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejectAfter)
                .setStateColumn(WmsExpressTrans::getApprovalStatus)
                .start();
        return BaseResult.ofSuccess();
    }


    /**
     * 快递运输单审核通过之后逻辑
     *
     * @return #{@link PcsBizEventResult}
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approvedAfter(Long transId) {
        log.info("WmsExpressTrans approved after {}", transId);
        BaseResult<WmsExpressTrans> baseResult = this.queryDetailById(transId);
        if (!baseResult.isSuccess()) {
            return PcsBizEventResult.fail(baseResult.errorCode());
        }
        WmsExpressTrans expressTrans = baseResult.getData();
        // 更新快递运输单状态 & 生成物流结算单
        dealExpressTrans(expressTrans);

        return PcsBizEventResult.success();
    }


    /**
     * 费用报销申请单审核拒绝之后逻辑
     *
     * @return #{@link PcsBizEventResult}
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult rejectAfter(Long applyId) {
        log.info("WmsExpressTrans reject after {}", applyId);
        BaseResult<WmsExpressTrans> baseResult = this.queryDetailById(applyId);
        if (!baseResult.isSuccess()) {
            return PcsBizEventResult.fail(baseResult.errorCode());
        }
        WmsExpressTrans expressTrans = baseResult.getData();
        expressTrans.setTransStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        expressTrans.setApprovalStatus(PcsFlowStateEnum.REJECTED.getCode());
        super.updateById(expressTrans);
        return PcsBizEventResult.success();
    }


    private void dealExpressTrans(WmsExpressTrans expressTrans) {
        // 更新快递运输单状态
        expressTrans.setTransStatus(BizOrderStatusEnum.COMPLETED.getValue());
        expressTrans.setApprovalStatus(PcsFlowStateEnum.AGREED.getCode());
        super.updateById(expressTrans);
        // 根据物流单号生成物流结算单
        List<WmsExpress> expressList = expressTrans.getExpressList();
        if (CollUtil.isEmpty(expressList)) {
            return;
        }
        List<WmsSettlementDetailVo> detailVos = Lists.newArrayList();
        for (WmsExpress express : expressList) {
            WmsSettlementBase base = new WmsSettlementBase();
            base.setCurrencyId(expressTrans.getCurrencyId());
            base.setCurrencyName(expressTrans.getCurrencyName());
            base.setSourceBillType(BizSourceBillTypeEnum.EXPRESS_SHIPPING.getValue());
            base.setSourceBillId(expressTrans.getTransId());
            base.setSourceBillCode(expressTrans.getTransCode());
            base.setCarrierId(express.getCarrierId());
            base.setCarrierName(express.getCarrierName());
            base.setApplySource(NumberConstants.TWO);
            base.setSourceCreateBy(expressTrans.getCreateBy());
            base.setSourceCreateName(expressTrans.getCreateName());
            base.setSettlementMethodId(expressTrans.getSettlementMethodId());
            base.setSettlementMethodName(expressTrans.getSettlementMethodName());
            base.setTrackingNumber(express.getLogisticsNo());
            base.setContactPerson(express.getContactName());
            base.setContactNumber(express.getContactNum());

            WmsSettlementRelateOrders relateOrders = new WmsSettlementRelateOrders();
            // 设置默认费用信息
            relateOrders.setCostTypeId(SysBuildInBaseDataEnum.WMS_EXPRESS_TRANS_COST.getKey());
            relateOrders.setCostTypeName(SysBuildInBaseDataEnum.WMS_EXPRESS_TRANS_COST.getValue());
            relateOrders.setAmount(express.getExpressCost());
            relateOrders.setSettlementAmount(express.getExpressCost());

            WmsSettlementDetailVo detailVo = new WmsSettlementDetailVo();
            detailVo.setBase(base);
            detailVo.setRelateOrders(Lists.newArrayList(relateOrders));
            detailVos.add(detailVo);
        }
        settlementBaseService.insert(detailVos);
    }


    /**
     * 快递运输单取消提交(只能单个取消)
     *
     * @param transId 快递运输单id
     * @return 取消提交结果
     */
    public BaseResult<Object> cancelSubmit(Long transId) {
        WmsExpressTrans expressTrans = this.queryTransById(transId);
        // 更新快递运输单状态
        expressTrans.setTransStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        expressTrans.setApprovalStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        super.updateById(expressTrans);
        // 取消提交审核流程
        return processOperation.cancel(transId);
    }

    /**
     * 获取提交审核流程参数
     *
     * @param trans 快递运输单
     * @return 提交审核流程参数
     */
    private PcsSubmitParam getPcsSubmitParam(WmsExpressTrans trans) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(trans.getInstanceId());
        p.setFormId(trans.getTransId());
        p.setFormCode(trans.getTransCode());
        p.setPreparedBy(trans.getCreateBy());
        p.setPreparedName(trans.getCreateName());
        p.setBillDate(trans.getTransDate());
        p.setBillType(BizSourceBillTypeEnum.EXPRESS_SHIPPING.getValue());
        p.setBizFormData(trans);
        return p;
    }

}
