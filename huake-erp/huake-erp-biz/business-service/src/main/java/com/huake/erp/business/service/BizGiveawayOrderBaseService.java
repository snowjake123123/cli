package com.huake.erp.business.service;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizGiveawayOrderBaseMapper;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizExportMark;
import com.huake.erp.business.entity.BizGiveawayOrderBase;
import com.huake.erp.business.entity.BizGiveawayOrderProduct;
import com.huake.erp.business.entity.BizGiveawayOrderTrade;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.enums.BizOrderCollectionStatusEnum;
import com.huake.erp.business.enums.BizReceiptStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.BizGiveawayOrderAddReqVo;
import com.huake.erp.business.vo.req.BizGiveawayOrderApprovalReqVo;
import com.huake.erp.business.vo.req.BizGiveawayOrderBaseAdd;
import com.huake.erp.business.vo.req.BizGiveawayOrderBaseReqVo;
import com.huake.erp.business.vo.req.BizGiveawaySourceOrderReqVo;
import com.huake.erp.business.vo.req.BizMarkEditVo;
import com.huake.erp.business.vo.req.BizOrderProductSubmitCheckVo;
import com.huake.erp.business.vo.req.BizOrderTransPlanEditVo;
import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.business.vo.resp.BizGiveawayOrderBasePageVo;
import com.huake.erp.business.vo.resp.BizGiveawayOrderDetailVo;
import com.huake.erp.business.vo.resp.BizGiveawaySourceOrderPageVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.service.CrmCustomerDetailService;
import com.huake.erp.crm.vo.resp.CrmCustomerDetailRespVo;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileBizTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.vo.req.WmsInvFrzAutoReq;
import com.huake.erp.wms.vo.req.WmsInvPdCount;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;


/**
 * 赠品订单基础信息表(BizGiveawayOrderBase)表服务实现类
 *
 * @author jiangzc
 * @since 2023-09-18
 */

@Service
@Slf4j
public class BizGiveawayOrderBaseService extends ServiceImpl<BizGiveawayOrderBaseMapper, BizGiveawayOrderBase> {

    @Resource
    private BizGiveawayOrderBaseService giveawayOrderBaseService;
    @Resource
    private BizGiveawayOrderProductService giveawayOrderProductService;
    @Resource
    private BizGiveawayOrderTradeService giveawayOrderTradeService;
    @Resource
    private BizExportMarkService bizExportMarkService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private BizOrderTransPlanService bizOrderTransPlanService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private BizAutoGenerationOrderService bizAutoGenerationOrderService;
    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private BizCommonCheckUtils commonEditCheckUtils;


    private static boolean giveawayCountValid(BizGiveawayOrderAddReqVo orderAddReqVo) {
        boolean flag = Boolean.TRUE;
        for (BizGiveawayOrderProduct orderProduct : orderAddReqVo.getOrderProducts()) {
            if (ObjectUtil.isNull(orderProduct.getGiveawayCount())
                    || NumberUtil.isGreaterOrEqual(BigDecimal.ZERO, orderProduct.getOrderAmount())) {
                flag = Boolean.FALSE;
            }
        }
        return flag;
    }


    /**
     * 根据数据权限查询赠品单列表
     *
     * @param reqVo  查询入参
     * @param status 分页
     * @return 列表数据
     */
    public BaseResult<Page<BizGiveawayOrderBasePageVo>> findList(BizGiveawayOrderBaseReqVo reqVo, Integer status) {
        if (ObjectUtil.isNotNull(reqVo.getOrderTimeEnd())) {
            reqVo.setOrderTimeEnd(DateUtil.endOfDay(reqVo.getOrderTimeEnd()));
        }
        reqVo.setTab(status);
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<BizGiveawayOrderBasePageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.findList(reqVo, page));
    }

    /**
     * 获取满足筛选条件的销售订单
     *
     * @param reqVo 查询入参
     * @param value 单据类型
     * @return 列表数据
     */
    public BaseResult<Page<BizGiveawaySourceOrderPageVo>> sales(BizGiveawaySourceOrderReqVo reqVo, Integer value) {
        if (ObjectUtil.equals(value, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            Page<BizGiveawaySourceOrderPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
            return BaseResult.ofSuccess(baseMapper.getDomesticOrders(reqVo, page));
        } else {
            Page<BizGiveawaySourceOrderPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
            return BaseResult.ofSuccess(baseMapper.getExportOrders(reqVo, page));
        }
    }

    /**
     * 新增数据
     *
     * @param addReqVo 实例对象
     * @return 订单主键id
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> add(BizGiveawayOrderAddReqVo addReqVo, Long instanceId) {
        BizGiveawayOrderBaseAdd orderBase = addReqVo.getOrderBase();
        long orderId = IdWorker.getId();
        SecurityUserInfo user = SecurityUtil.getUser();
        BizGiveawayOrderBase bizGiveawayOrderBase = new BizGiveawayOrderBase();
        BeanUtil.copyProperties(orderBase, bizGiveawayOrderBase);
        bizGiveawayOrderBase.setOrderId(orderId);
        bizGiveawayOrderBase.setSaleType(4);
        if (Objects.isNull(bizGiveawayOrderBase.getOrderStatus())) {
            bizGiveawayOrderBase.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        if (Objects.isNull(bizGiveawayOrderBase.getFlowStatus())) {
            bizGiveawayOrderBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        bizGiveawayOrderBase.setCreateName(user.getRealName());
        bizGiveawayOrderBase.setOrgId(user.getOrgId());
        //修改客户国家信息
        CrmCustomerDetailRespVo customer = crmCustomerDetailService.getCustomerDetailByCustomerId(
                orderBase.getCustomerId());
        if (Objects.nonNull(customer) && Objects.nonNull(customer.getCountryId())) {
            bizGiveawayOrderBase.setCountryId(customer.getCountryId().longValue());
            bizGiveawayOrderBase.setCountryName(customer.getCountryName());
        }
        if (ObjectUtil.isNotNull(instanceId)) {
            bizGiveawayOrderBase.setInstanceId(instanceId);
        }
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(orderBase.getSaleOrderType())) {
            bizGiveawayOrderBase.setIsTax(null);
        }

        //产品信息
        giveawayOrderProductService.addProductsWithOrder(addReqVo.getOrderProducts(), orderId);

        //交易信息
        if (ObjectUtil.isNotNull(addReqVo.getOrderTrade())) {
            giveawayOrderTradeService.addTradeWithOrder(addReqVo.getOrderTrade(), orderId);
        }
        syncDeliveryDate(bizGiveawayOrderBase, addReqVo.getOrderTrade());


        //唛头信息
        BizExportMark mark = addReqVo.getMark();
        mark.setId(IdWorker.getId());
        bizExportMarkService.insert(orderId, mark);

        //运输方案
        transPlanManage(addReqVo.getTransPlanCard(), orderId, bizGiveawayOrderBase);

        baseMapper.insert(bizGiveawayOrderBase);

        //附件信息
        sysFileService.updateFileRelated(addReqVo.getFileReq(), orderId);
        //溯源信息
        orderTraceService.insert(BizSourceBillTypeEnum.GIVEAWAY_ORDER, orderId,
                orderBase.getOrderCode(), null);

        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(orderId, bizGiveawayOrderBase.getOrderCode(), addReqVo.getWmsOrderRemark());
        return BaseResult.ofSuccess(orderId);
    }

    private void transPlanManage(BizOrderTransPlanCard transPlanCard, long orderId,
                                 BizGiveawayOrderBase bizGiveawayOrderBase) {
        if (ObjectUtil.isNotEmpty(transPlanCard)) {
            transPlanCard.setBillId(orderId);
            transPlanCard.setBillType(BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue());
            transPlanCard.setBillCode(bizGiveawayOrderBase.getOrderCode());
            domesticOrderBaseService.transPlanAddCurrencyInfo(transPlanCard,
                    bizGiveawayOrderBase.getCurrencyTypeId(), bizGiveawayOrderBase.getCurrencyType());
            bizOrderTransPlanService.transPlanManage(transPlanCard);
        }
    }

    private void syncDeliveryDate(BizGiveawayOrderBase bizGiveawayOrderBase, BizGiveawayOrderTrade orderTrade) {
        if (ObjectUtil.isNotNull(orderTrade)) {
            if (ObjectUtil.equals(NumberConstants.ZERO, orderTrade.getDeliveryDateType())) {
                bizGiveawayOrderBase.setDeliveryDate(orderTrade.getDeliveryDate());
            } else {
                bizGiveawayOrderBase.setDeliveryDate(null);
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> update(BizGiveawayOrderAddReqVo orderAddReqVo, Long instanceId) {
        Long orderId = orderAddReqVo.getOrderBase().getOrderId();
        BizGiveawayOrderBase orderBase = baseMapper.selectById(orderId);
        if (ObjectUtil.isNull(orderBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        // 通用校验
        commonEditCheckUtils.editCheck(orderBase.getOrderId(),
                orderBase.getOrderStatus(),
                orderBase.getInstanceId(),
                orderBase.getFlowStatus());
        //赠品数量判断
        if (CollUtil.isNotEmpty(orderAddReqVo.getOrderProducts())) {
            boolean flag = giveawayCountValid(orderAddReqVo);
            if (Boolean.TRUE.equals(flag)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_GIVEAWAY_WITHOUT_GIVEAWAY_PRODUCT);
            }
        }
        buildBaseInfo(orderAddReqVo.getOrderBase(), orderBase);
        syncDeliveryDate(orderBase, orderAddReqVo.getOrderTrade());
        if (ObjectUtil.isNotNull(instanceId)) {
            orderBase.setInstanceId(instanceId);
        }
        updateOtherInfos(orderAddReqVo, orderBase);
        // 将审核驳回的单子改为未提交
        if (ObjectUtil.equals(orderBase.getFlowStatus(), PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(orderAddReqVo.getOrderBase().getOrderId());
            orderBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        baseMapper.updateById(orderBase);

        //产品信息
        productManage(orderAddReqVo, orderId);

        //交易信息
        if (ObjectUtil.isNotNull(orderAddReqVo.getOrderTrade())) {
            giveawayOrderTradeService.updateTrade(orderAddReqVo.getOrderTrade(), orderId);
        }

        //唛头信息
        if (ObjectUtil.isNotNull(orderAddReqVo.getMark().getId())) {
            bizExportMarkService.edit(orderId, orderAddReqVo.getMark());
        } else {
            bizExportMarkService.getBaseMapper().delete(new LambdaQueryWrapper<BizExportMark>()
                    .eq(BizExportMark::getExportOdId, orderId));
            BizExportMark mark = orderAddReqVo.getMark();
            mark.setId(IdWorker.getId());
            bizExportMarkService.insert(orderId, mark);
        }

        //运输方案
        transPlanManage(orderAddReqVo.getTransPlanCard(), orderId, orderBase);

        //修改订附件信息
        sysFileService.updateFileRelated(orderAddReqVo.getFileReq(), orderId);

        return BaseResult.ofSuccess();
    }


    private void updateOtherInfos(BizGiveawayOrderAddReqVo orderAddReqVo, BizGiveawayOrderBase orderBase) {
        // 将审批驳回的单子改为未提交
        if (ObjectUtil.equals(orderBase.getFlowStatus(), PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(orderAddReqVo.getOrderBase().getOrderId());
            orderBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        //修改客户国家信息
        CrmCustomerDetailRespVo customer = crmCustomerDetailService.getCustomerDetailByCustomerId(
                orderBase.getCustomerId());
        if (Objects.nonNull(customer) && Objects.nonNull(customer.getCountryId())) {
            orderBase.setCountryId(customer.getCountryId().longValue());
            orderBase.setCountryName(customer.getCountryName());
        }
    }

    private void productManage(BizGiveawayOrderAddReqVo orderAddReqVo, Long orderId) {
        List<BizGiveawayOrderProduct> orderProducts = orderAddReqVo.getOrderProducts();
        if (CollUtil.isNotEmpty(orderProducts)) {
            List<Long> usefulPds = orderProducts.stream().map(BizGiveawayOrderProduct::getId).filter(ObjectUtil::isNotNull).toList();
            //和现有数据做比对，取差集做删除操作
            List<BizGiveawayOrderProduct> existedProduct = giveawayOrderProductService.getProductsByOrderId(orderId);
            List<Long> bygonePds = existedProduct.stream().map(BizGiveawayOrderProduct::getId)
                    .filter(item -> !usefulPds.contains(item)).toList();
            if (CollUtil.isNotEmpty(bygonePds)) {
                giveawayOrderProductService.getBaseMapper().delete(new LambdaQueryWrapper<BizGiveawayOrderProduct>()
                        .in(BizGiveawayOrderProduct::getId, bygonePds));
            }

            //修改或新增产品信息
            for (BizGiveawayOrderProduct orderProduct : orderProducts) {
                orderProduct.setOrderId(orderId);
            }
            giveawayOrderProductService.saveOrUpdateBatch(orderProducts);
        } else {
            giveawayOrderProductService.getBaseMapper().delete(new LambdaQueryWrapper<BizGiveawayOrderProduct>()
                    .eq(BizGiveawayOrderProduct::getOrderId, orderId));
        }
    }

    private void buildBaseInfo(BizGiveawayOrderBaseAdd orderBase, BizGiveawayOrderBase targetOrderBase) {
        if (Objects.nonNull(orderBase.getOrderStatus())) {
            targetOrderBase.setOrderStatus(orderBase.getOrderStatus());
        }
        if (Objects.nonNull(orderBase.getFlowStatus())) {
            targetOrderBase.setFlowStatus(orderBase.getFlowStatus());
        }
        targetOrderBase.setSaleOrderId(orderBase.getSaleOrderId());
        targetOrderBase.setSaleOrderCode(orderBase.getSaleOrderCode());
        targetOrderBase.setSaleOrderReceiptStatus(orderBase.getSaleOrderReceiptStatus());
        targetOrderBase.setCustomerId(orderBase.getCustomerId());
        targetOrderBase.setCustomerCode(orderBase.getCustomerCode());
        targetOrderBase.setCustomerName(orderBase.getCustomerName());
        targetOrderBase.setCustomerUserId(orderBase.getCustomerUserId());
        targetOrderBase.setCustomerUser(orderBase.getCustomerUser());
        targetOrderBase.setCustomerNumber(orderBase.getCustomerNumber());
        targetOrderBase.setCurrencyTypeId(orderBase.getCurrencyTypeId());
        targetOrderBase.setCurrencyType(orderBase.getCurrencyType());
        targetOrderBase.setRemark(orderBase.getRemark());
    }

    /**
     * 根据赠品订单查看产品信息
     *
     * @param orderId 赠品订单id
     * @param pageVO  分页
     * @return 产品信息列表
     */
    public BaseResult<Page<BizGiveawayOrderProduct>> findProducts(Long orderId, PageVO pageVO) {
        Page<BizDomesticOrderProduct> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        return BaseResult.ofSuccess(giveawayOrderProductService.findProducts(orderId, page));
    }

    /**
     * 根据赠品单id查询详情
     *
     * @param orderId 赠品单id
     * @return 详情信息
     */
    public BaseResult<BizGiveawayOrderDetailVo> detail(Long orderId) {
        BizGiveawayOrderDetailVo detailVo = new BizGiveawayOrderDetailVo();

        BizGiveawayOrderBase orderBase = baseMapper.selectById(orderId);
        // 单据属于其它组织时按不存在处理，避免用其它组织的单号探出存在性
        if (ObjectUtil.isNull(orderBase)
                || !Objects.equals(orderBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        detailVo.setBase(orderBase);
        //查询产品信息
        detailVo.setProducts(giveawayOrderProductService.getProductsByOrderId(orderId));
        //查询交易信息
        detailVo.setTrade(giveawayOrderTradeService.getTradeByOrderId(orderId));

        List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjId(orderId);
        //查询唛头信息
        BizExportMarkVo mark = getGiveawayMarks(orderId, files, orderBase.getSaleOrderId());
        detailVo.setMark(mark);
        //查询运输方案
        detailVo.setTransPlans(bizOrderTransPlanService.getTransPlanBySaleId(orderId,
                Objects.equals(orderBase.getOrderStatus(), BizOrderStatusEnum.CANCELLED.getValue())));
        //查询附件信息
        detailVo.setFiles(files);
        return BaseResult.ofSuccess(detailVo);
    }

    @NotNull
    public BizExportMarkVo getGiveawayMarks(Long orderId, List<BizFileResp> files, Long saleOrderId) {
        BizExportMarkVo mark = exportOrderBaseService.getMarkByOrderId(orderId, files);
        //本单不存在唛头图片，则获取源单唛头图片
        if (ObjectUtil.isNull(mark.getFrontMarkFilePath()) || ObjectUtil.isNull(mark.getSideMarkFilePath())) {
            List<BizFileResp> saleFiles = fileRelatedSearchService.getFullFileByObjId(saleOrderId);
            Iterator<BizFileResp> iterator = saleFiles.iterator();
            while (iterator.hasNext()) {
                BizFileResp fileResp = iterator.next();
                if (Objects.equals(fileResp.getBizType(), FileBizTypeEnum.GENUINE_MARK.getBizType())
                        && ObjectUtil.isNull(mark.getFrontMarkFilePath())) {
                    mark.setFrontMarkFilePath(fileResp);
                } else if (Objects.equals(fileResp.getBizType(), FileBizTypeEnum.SIDE_MARK.getBizType())
                        && ObjectUtil.isNull(mark.getSideMarkFilePath())) {
                    mark.setSideMarkFilePath(fileResp);
                }
            }
        }
        return mark;
    }


    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> approve(@NotNull BizGiveawayOrderApprovalReqVo approvalReqVo) {
        BizGiveawayOrderAddReqVo orderInfo = approvalReqVo.getOrderInfo();
        if (ObjectUtil.isNull(orderInfo) || ObjectUtil.isNull(orderInfo.getOrderBase())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        // 未开启审批，不能发起
        if (Objects.isNull(approvalReqVo.getInstanceId())
                || NumberConstants.LONG_ZERO.equals(approvalReqVo.getInstanceId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_APPROVE_DISABLE);
        }

        //产品信息不能为空
        if (CollUtil.isEmpty(orderInfo.getOrderProducts())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_GIVEAWAY_WITHOUT_PRODUCT);
        }
        Long orderId = orderInfo.getOrderBase().getOrderId();
        if (ObjectUtil.isNotNull(orderId)) {
            BizGiveawayOrderBase bizGiveawayOrderBase = baseMapper.selectById(orderId);
            if (ObjectUtil.isNull(bizGiveawayOrderBase)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
            }
            BizCommonCheckUtils.validateExistingRecordForApproval(bizGiveawayOrderBase.getFlowStatus());
            update(approvalReqVo.getOrderInfo(), approvalReqVo.getInstanceId());
        } else {
            orderId = add(approvalReqVo.getOrderInfo(), approvalReqVo.getInstanceId()).getData();
        }

        //修改订单状态为执行中
        BizGiveawayOrderBase orderBase = baseMapper.selectById(orderId);
        //修改客户的国家信息
        CrmCustomerDetailRespVo customer = crmCustomerDetailService.getCustomerDetailByCustomerId(
                orderBase.getCustomerId());
        if (Objects.nonNull(customer) && Objects.nonNull(customer.getCountryId())) {
            orderBase.setCountryId(customer.getCountryId().longValue());
            orderBase.setCountryName(customer.getCountryName());
        }
        updateById(orderBase);

        //冻结商品
        List<WmsInvPdCount> list = new ArrayList<>();
        for (BizGiveawayOrderProduct orderProduct : orderInfo.getOrderProducts()) {
            if (orderProduct.getStockUp() == 0) {
                WmsInvPdCount autoFreezePdReq = new WmsInvPdCount();
                autoFreezePdReq.setSkuPdId(orderProduct.getPdId());
                autoFreezePdReq.setCount(orderProduct.getGiveawayCount());
                list.add(autoFreezePdReq);
            }
        }
        if (CollUtil.isNotEmpty(list)) {
            WmsInvFrzAutoReq req = new WmsInvFrzAutoReq(BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue(),
                    orderBase.getOrderId(), approvalReqVo.getOrderInfo().getOrderBase().getOrderCode(),
                    orderBase.getCreateBy(),
                    approvalReqVo.getOrderInfo().getOrderBase().getRemark());
            req.setPdList(list);
            // 如果有冻结需要，请对接wms新库存
        }

        processOperation.createProcess(getPcsSubmitParam(approvalReqVo.getInstanceId(), orderId, orderInfo.getOrderBase().getOrderCode(), orderBase))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .setStateColumn(BizGiveawayOrderBase::getFlowStatus)
                .start();

        return BaseResult.ofSuccess();
    }

    /**
     * 提交
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> submit(BizGiveawayOrderApprovalReqVo approvalReqVo) {
        BizGiveawayOrderAddReqVo orderInfo = approvalReqVo.getOrderInfo();
        //产品信息不能为空
        if (CollUtil.isEmpty(orderInfo.getOrderProducts())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_GIVEAWAY_WITHOUT_PRODUCT);
        }
        BizGiveawayOrderBaseAdd orderBase = orderInfo.getOrderBase();
        orderBase.setOrderStatus(BizOrderStatusEnum.EXECUTE.getValue());
        orderBase.setFlowStatus(PcsFlowStateEnum.EMPTY.getCode());
        Long createBy = SecurityUtil.getUser().getUserId();
        if (Objects.isNull(orderBase.getOrderId()) || NumberConstants.LONG_ZERO.equals(orderBase.getOrderId())) {
            if (Objects.nonNull(approvalReqVo.getInstanceId())
                    && !NumberConstants.LONG_ZERO.equals(approvalReqVo.getInstanceId())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_NOT_APPROVED_PASS_CANNOT_SUBMIT);
            }
            // 未开启审批且新增并提交
            BaseResult<Long> add = giveawayOrderBaseService.add(orderInfo, approvalReqVo.getInstanceId());
            if (!add.isSuccess()) {
                throw new ServiceException(add.errorCode());
            }
            orderBase.setOrderId(add.getData());
        } else {
            BizGiveawayOrderBase bizGiveawayOrderBase = baseMapper.selectById(orderBase.getOrderId());
            createBy = bizGiveawayOrderBase.getCreateBy();
            if (ObjectUtil.isNull(bizGiveawayOrderBase)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
            }
            // 单据状态不为未完成不允许提交
            if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(bizGiveawayOrderBase.getOrderStatus())
                    || PcsFlowStateEnum.PENDING.getCode().equals(orderBase.getFlowStatus())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_INCOMPLETE_CANNOT_SUBMIT);
            }
            // 开启审批且未审批通过的不允许提交
            if (Objects.nonNull(approvalReqVo.getInstanceId())
                    && !NumberConstants.LONG_ZERO.equals(approvalReqVo.getInstanceId())) {
                if (!PcsFlowStateEnum.AGREED.getCode().equals(bizGiveawayOrderBase.getFlowStatus())) {
                    throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_APPROVED_PASS_CANNOT_SUBMIT);
                }
                // 更改订单状态
                boolean update = giveawayOrderBaseService.update(new LambdaUpdateWrapper<BizGiveawayOrderBase>()
                        .eq(BizGiveawayOrderBase::getOrderId, bizGiveawayOrderBase.getOrderId())
                        .set(BizGiveawayOrderBase::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue()));
                if (!update) {
                    throw new ServiceException(BusinessCenterErrorCode.BIZ_SUBMIT_AND_EDIT_FAILED);
                }
            } else {
                update(approvalReqVo.getOrderInfo(), approvalReqVo.getInstanceId());
            }
        }

        //修改订单状态为执行中
        BizGiveawayOrderBase giveawayOrderBase = baseMapper.selectById(orderBase.getOrderId());
        //修改客户的国家信息
        CrmCustomerDetailRespVo customer = crmCustomerDetailService.getCustomerDetailByCustomerId(
                giveawayOrderBase.getCustomerId());
        if (Objects.nonNull(customer) && Objects.nonNull(customer.getCountryId())) {
            giveawayOrderBase.setCountryId(customer.getCountryId().longValue());
            giveawayOrderBase.setCountryName(customer.getCountryName());
        }
        //修改订单的入库状态
        List<BizGiveawayOrderProduct> orderProducts = approvalReqVo.getOrderInfo().getOrderProducts();
        List<Integer> stockUpList = orderProducts.stream().map(BizGiveawayOrderProduct::getStockUp).toList();
        if (!BizCommonCheckUtils.isEnableApproval(orderBase.getInstanceId())) {
            // 未开启审批流的情况下，校验库存数量
            List<BizGiveawayOrderProduct> stockUpProducts = orderProducts.stream().filter(p ->
                    Objects.equals(p.getStockUp(), BizPdStockUpEnum.REPERTORY.getStockUp())).toList();
            if (CollUtil.isNotEmpty(stockUpProducts)) {
                bizAutoGenerationOrderService.checkPds(CollUtil.trans(stockUpProducts, p ->
                        new BizOrderProductSubmitCheckVo(p.getPdId(), p.getPdCode(), p.getGiveawayCount())).stream().toList());
            }
        }

        if (stockUpList.contains(BizPdStockUpEnum.REPERTORY.getStockUp())) {
            if (stockUpList.contains(BizPdStockUpEnum.PURCHASE.getStockUp())
                    ||
                    stockUpList.contains(BizPdStockUpEnum.PRODUCTION.getStockUp())) {
                giveawayOrderBase.setWarehousingStatus(WmsEntryStatusEnum.PART_ENTRY.getEntryStatus());
            }
            giveawayOrderBase.setWarehousingStatus(WmsEntryStatusEnum.IS_ENTRY.getEntryStatus());
        } else {
            giveawayOrderBase.setWarehousingStatus(WmsEntryStatusEnum.NO_ENTRY.getEntryStatus());
        }
        updateById(giveawayOrderBase);

        if (!BizCommonCheckUtils.isEnableApproval(orderBase.getInstanceId())) {
            // 未开启审批流的情况下，冻结商品
            List<WmsInvPdCount> list = new ArrayList<>();
            for (BizGiveawayOrderProduct orderProduct : orderInfo.getOrderProducts()) {
                if (orderProduct.getStockUp() == 0) {
                    WmsInvPdCount autoFreezePdReq = new WmsInvPdCount();
                    // TODO: 2024/9/5 sku
                    autoFreezePdReq.setSkuPdId(orderProduct.getPdId());
                    autoFreezePdReq.setCount(orderProduct.getGiveawayCount());
                    list.add(autoFreezePdReq);
                }
            }
            if (CollUtil.isNotEmpty(list)) {
                WmsInvFrzAutoReq req = new WmsInvFrzAutoReq(BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue(),
                        orderBase.getOrderId(), approvalReqVo.getOrderInfo().getOrderBase().getOrderCode(),
                        createBy,
                        approvalReqVo.getOrderInfo().getOrderBase().getRemark());
                req.setPdList(list);
                // 如果有冻结需要，请对接wms新库存
            }
        }
        // 提价之后业务
        bizAutoGenerationOrderService.giveawayToPurchase(orderBase.getOrderId());
//        bizAutoGenerationOrderService.giveawayToProduction(orderBase.getOrderId());
        bizAutoGenerationOrderService.giveawayToInvoice(orderBase.getOrderId());

        return BaseResult.ofSuccess();
    }

    public PcsBizEventResult approved(Long formId) {
        //修改订单审核状态为审核通过
        BizGiveawayOrderBase orderBase = new BizGiveawayOrderBase();
        orderBase.setOrderId(formId);
        orderBase.setFlowStatus(PcsFlowStateEnum.AGREED.getCode());
        updateById(orderBase);
        return PcsBizEventResult.success();
    }

    public PcsBizEventResult rejected(Long formId) {
        //解冻产品库存
        BizGiveawayOrderBase base = baseMapper.selectById(formId);
        // 如果有释放需要，请对接wms新库存

        //修改订单审核状态为审核驳回
        BizGiveawayOrderBase orderBase = new BizGiveawayOrderBase();
        orderBase.setOrderId(formId);
        orderBase.setFlowStatus(PcsFlowStateEnum.REJECTED.getCode());
        updateById(orderBase);
        return PcsBizEventResult.success();
    }

    /**
     * 取消审核
     *
     * @param id 赠品单主键id
     * @return 取消结果 true-成功 false-失败
     */
    public BaseResult<Object> cancel(Long id) {
        BizGiveawayOrderBase orderBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(orderBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        //取消提交
        BaseResult<Object> cancelResult = processOperation.cancel(id);
        if (!cancelResult.isSuccess()) {
            return cancelResult;
        }
        //修改订单状态为未完成、审核状态为未提交
        orderBase.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        orderBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        baseMapper.updateById(orderBase);

        // 如果有冻结需要，请对接wms新库存

        return BaseResult.ofSuccess();
    }

    public BaseResult<Integer> delBatch(List<Long> ids) {
        List<BizGiveawayOrderBase> orderBases = baseMapper.selectList(new LambdaQueryWrapper<BizGiveawayOrderBase>()
                .in(BizGiveawayOrderBase::getOrderId, ids));
        if (ObjectUtil.notEqual(orderBases.size(), ids.size())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        long unDelCount = orderBases.stream().filter(item ->
                ObjectUtil.equals(item.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                        || ObjectUtil.equals(item.getFlowStatus(), PcsFlowStateEnum.EMPTY.getCode())
                        || ObjectUtil.equals(item.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())).count();
        if (unDelCount > NumberConstants.LONG_ZERO) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_DELETE);
        }

        //删除基本信息
        baseMapper.deleteByIds(ids);

        //删除关联产品信息
        giveawayOrderProductService.delProductsWithOrderIds(ids);

        //删除关联交易信息
        giveawayOrderTradeService.delTradeWithOrderIds(ids);

        // 删除订单正唛/测试图片信息
        bizExportMarkService.deleteFiles(ids);

        //删除运输方案
        bizOrderTransPlanService.deleteByBillIds(ids);

        //删除附件
        sysFileService.deleteFileByObjIds(ids);
        //删除溯源记录
        orderTraceService.delete(ids);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(ids, BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue());

        return BaseResult.ofSuccess();
    }

    public BaseResult<Integer> nullify(List<Long> ids) {
        List<BizGiveawayOrderBase> orderBases = baseMapper.selectList(new LambdaQueryWrapper<BizGiveawayOrderBase>()
                .in(BizGiveawayOrderBase::getOrderId, ids));
        if (ObjectUtil.notEqual(orderBases.size(), ids.size())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        //1.单据状态不能是已作废、已完成状态
        List<Integer> statusList = orderBases.stream().map(BizGiveawayOrderBase::getOrderStatus)
                .toList();
        if (statusList.contains(BizOrderStatusEnum.COMPLETED.getValue())
                || statusList.contains(BizOrderStatusEnum.CANCELLED.getValue())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_GIVEAWAY_CANNOT_NULLIFY);
        }
        //2.审核状态：未提交、审核驳回
        long meetCount = orderBases.stream().filter(item ->
                ObjectUtil.equals(item.getFlowStatus(), PcsFlowStateEnum.NONE_COMMIT.getCode())
                        || ObjectUtil.equals(item.getFlowStatus(), PcsFlowStateEnum.REJECTED.getCode())).count();
        if (ObjectUtil.notEqual(meetCount, (long) ids.size())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_GIVEAWAY_CANNOT_NULLIFY);
        }

        //批量修改状态
        update(new LambdaUpdateWrapper<BizGiveawayOrderBase>()
                .set(BizGiveawayOrderBase::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(BizGiveawayOrderBase::getOrderId, ids));
        return BaseResult.ofSuccess(ids.size());
    }

    public BaseResult<Integer> removeNullify(List<Long> ids) {
        List<BizGiveawayOrderBase> orderBases = baseMapper.selectList(new LambdaQueryWrapper<BizGiveawayOrderBase>()
                .in(BizGiveawayOrderBase::getOrderId, ids));
        if (ObjectUtil.notEqual(orderBases.size(), ids.size())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        //校验1.单据状态：已作废
        long cancelCount = orderBases.stream()
                .filter(item -> item.getOrderStatus().equals(BizOrderStatusEnum.CANCELLED.getValue())).count();
        if (ObjectUtil.notEqual(cancelCount, (long) ids.size())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_GIVEAWAY_MUST_INVALIDATED);
        }

        //恢复单据为未完成
        update(new LambdaUpdateWrapper<BizGiveawayOrderBase>()
                .set(BizGiveawayOrderBase::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(BizGiveawayOrderBase::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .in(BizGiveawayOrderBase::getOrderId, ids));
        return BaseResult.ofSuccess(ids.size());
    }

    /**
     * 唛头信息调整
     *
     * @param bizMarkEditVo 唛头信息修改
     * @return 是否更新成功
     */
    public BaseResult<Object> editMark(BizMarkEditVo bizMarkEditVo) {
        BizGiveawayOrderBase orderBase = getById(bizMarkEditVo.getId());
        if (ObjectUtil.isNull(orderBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        if (Boolean.FALSE.equals(orderBase.getMarkModify())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_MARK_NOT_MODIFY);
        }
        // 唛头信息调整
        BizExportMark mark = bizMarkEditVo.getMark();
        bizExportMarkService.edit(bizMarkEditVo.getId(), mark);

        // 图片调整
        BizFileReq fileReq = bizMarkEditVo.getFileReq();
        if (Objects.nonNull(fileReq)) {
            fileReq.setObjId(bizMarkEditVo.getId());
            sysFileService.updateFileRelated(fileReq);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 运输信息更新
     *
     * @param transPlanEditVo 运输方案
     * @return 是否更新成功
     */
    public BaseResult<Object> editTransPlan(BizOrderTransPlanEditVo transPlanEditVo) {
        BizGiveawayOrderBase orderBase = getById(transPlanEditVo.getId());
        if (ObjectUtil.isNull(orderBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        List<BizOrderTransPlanCard> cards = transPlanEditVo.getCards();
        for (BizOrderTransPlanCard card : cards) {
            card.setIsSaleOrderBatchEdit(Boolean.TRUE);
            bizOrderTransPlanService.transPlanManage(card);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 修改订单状态
     *
     * @param id 订单id
     */
    public void updateStatus(Long id) {
        BizGiveawayOrderBase orderBase = getById(id);
        if (Objects.equals(orderBase.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())
                || Objects.equals(orderBase.getOrderStatus(), BizOrderStatusEnum.CLOSED.getValue())) {
            return;
        }
        // 收款状态（已收款或无需收款） 入库状态 出运状态 全部都是已完成
        if (CollUtil.newArrayList(BizOrderCollectionStatusEnum.ALL_COLLECTION.getValue(), BizReceiptStatusEnum.NEED_NOT_RECEIPT.getValue())
                .contains(orderBase.getSaleOrderReceiptStatus())
                && Objects.equals(orderBase.getWarehousingStatus(), WmsEntryStatusEnum.IS_ENTRY.getEntryStatus())
                && Objects.equals(orderBase.getShipmentStatus(), WmsShipmentStatusEnum.IS_OUTBOUND.getStatus())) {

            orderBase.setOrderStatus(BizOrderStatusEnum.COMPLETED.getValue());
            updateById(orderBase);
        }
    }

    public BaseResult<List<SysUser>> creators(Integer tab) {
        return BaseResult.ofSuccess(baseMapper.creators(new PermissionParamVo(),
                tab, SecurityUtil.getUser().getOrgId()));
    }

    /**
     * 查询销售订单关联的赠品订单
     *
     * @param orderIds 销售订单ids
     * @return #{@link BizGiveawayOrderBasePageVo}
     */
    public List<BizGiveawayOrderBasePageVo> getGiveOrderByOrderIds(List<Long> orderIds) {
        if (CollUtil.isEmpty(orderIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.getGiveawayOrderBaseList(orderIds);
    }

    /**
     * 获取流程提交参数
     *
     * @param instanceId 流程实例id
     * @param orderId    订单id
     * @param orderCode  订单编号
     * @param orderBase  订单信息
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(Long instanceId, Long orderId, String orderCode, BizGiveawayOrderBase orderBase) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(instanceId);
        p.setFormId(orderId);
        p.setFormCode(orderCode);
        p.setPreparedBy(orderBase.getCreateBy());
        p.setPreparedName(orderBase.getCreateName());
        p.setBillDate(orderBase.getOrderDate());
        p.setBillType(BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue());
        p.setBizFormData(orderBase);
        return p;
    }

}
