package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringPool;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizAfterSalesOrderProductSpu;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizGiveawayOrderBase;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.pd.BizProductPackSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.enums.BizOrderRelateTypeEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPackingStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.enums.BizSchemeNameEnum;
import com.huake.erp.business.enums.WmsOrderTraceDirectionEnum;
import com.huake.erp.business.service.BizAfterSalesOrderProductSpuService;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.service.BizGiveawayOrderBaseService;
import com.huake.erp.business.service.BizOrderLockService;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.service.BizSaleOrderService;
import com.huake.erp.business.service.pd.BizProductPackSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.business.service.supply.BizSupplyPlanProcessService;
import com.huake.erp.business.util.BizSourceOrderLockUtil;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.OrderQuantityTransmissionVo;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.service.CrmCustomerDetailService;
import com.huake.erp.crm.vo.resp.CrmCustomerDetailRespVo;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.follower.service.FollowerAllocationService;
import com.huake.erp.follower.service.FollowerOrderService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.service.PdPackageService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.system.util.NumberCompareUtil;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.api.dto.AllocationDemandItemDto;
import com.huake.erp.wms.api.dto.AllocationRecommendItemDto;
import com.huake.erp.wms.api.dto.AllocationRecommendItemRespDto;
import com.huake.erp.wms.api.dto.AllocationRecommendReqDto;
import com.huake.erp.wms.api.dto.AllocationRecommendRespDto;
import com.huake.erp.wms.api.dto.AllocationSaveReqDto;
import com.huake.erp.wms.api.dto.AllocationSourceItemDto;
import com.huake.erp.wms.api.dto.CostContextDto;
import com.huake.erp.wms.api.dto.DirectAllocatePickAndOutboundReqDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillProductInfoDto;
import com.huake.erp.wms.api.dto.InventoryCommitmentSummaryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InventoryCommitmentSummaryQueryItemDto;
import com.huake.erp.wms.api.dto.InventoryCommitmentSummaryRespDto;
import com.huake.erp.wms.api.dto.RelatedOrderInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillProductInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.dao.WmsInvoiceBaseMapper;
import com.huake.erp.wms.dao.WmsInvoiceProductMapper;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import com.huake.erp.wms.entity.WmsOrderRemark;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProductSku;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.entity.WmsPackingProductSkuInfo;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import com.huake.erp.wms.internal.model.InvoiceApprovalDownstreamResult;
import com.huake.erp.wms.internal.model.InvoiceOutboundSagaContext;
import com.huake.erp.wms.internal.model.InvoiceOutboundQuantityLine;
import com.huake.erp.wms.internal.model.InvoiceStockUpBucket;
import com.huake.erp.wms.internal.model.WmsInvoiceShipmentSummary;
import com.huake.erp.wms.internal.model.WmsInvoiceSpuAssignedTotal;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.util.WmsInvoiceConvert;
import com.huake.erp.wms.vo.req.WmsInvoiceBaseVo;
import com.huake.erp.wms.vo.req.WmsInvoiceProductVo;
import com.huake.erp.wms.vo.req.WmsInvoiceSaveReq;
import com.huake.erp.wms.vo.req.WmsInvoiceViewSaveReq;
import com.huake.erp.wms.vo.req.WmsInvoiceVo;
import com.huake.erp.wms.vo.resp.BizSaleOrderCollectionPlanSelRespVo;
import com.huake.erp.wms.vo.resp.WmsPackingAllocationCheckRespVo;
import com.huake.erp.wms.vo.resp.inv.WmsInvoiceDetailBaseResp;
import com.huake.erp.wms.vo.resp.inv.WmsInvoiceDetailResp;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 出运计划单 服务实现类
 *
 * @author wangkai
 * @since 2023-04-26
 */
@Service("wmsInvoiceService")
@Slf4j
@PrintTemplateData(billType = SysRuleBillCodeEnum.LOGISTICS_INVOICES, dataCode = "invoice")
@FileObjTypeData(objType = {FileObjTypeEnum.WMS_INVOICE})
public class WmsInvoiceService extends ServiceImpl<WmsInvoiceBaseMapper, WmsInvoiceBase> implements IBizPrintService, IFileObjService {
    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private WmsInvoiceProductService wmsInvoiceProductService;
    @Resource
    private WmsInvoiceProductSkuService wmsInvoiceProductSkuService;
    @Resource
    private WmsTakeStockBillService takeStockBillService;
    @Resource
    private WmsPackingBaseService wmsPackingBaseService;
    @Resource
    private WmsPackingProductService wmsPackingProductService;
    @Resource
    private WmsPackingProductSkuService wmsPackingProductSkuService;
    @Resource
    private WmsOutboundDeliveryBaseService wmsOutboundDeliveryBaseService;
    @Resource
    private WmsOutboundDeliveryProductService wmsOutboundDeliveryProductService;
    @Resource
    private WmsOutboundDeliveryProductSkuService wmsOutboundDeliveryProductSkuService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private BizOrderTransPlanService bizOrderTransPlanService;
    @Resource
    private BizExportOrderBaseService bizExportOrderBaseService;
    @Resource
    private BizDomesticOrderBaseService bizDomesticOrderBaseService;
    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;
    @Resource
    private BizGiveawayOrderBaseService giveawayOrderBaseService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private BizAfterSalesOrderService bizAfterSalesOrderService;
    @Resource
    private BizAfterSalesOrderProductSpuService bizAfterSalesOrderProductSpuService;
    @Resource
    private BizDomesticOrderProductService bizDomesticOrderProductService;
    @Resource
    private BizExportOrderProductService bizExportOrderProductService;
    @Resource
    private WmsInvoiceApproveService wmsInvoiceApproveService;
    @Resource
    private BizProductSkuSnapshotService bizProductSkuSnapshotService;
    @Resource
    private SysBaseDataService baseDataService;
    @Resource
    private BizProductPackSnapshotService bizProductPackSnapshotService;
    @Resource
    private PdPackageService pdPackageService;
    @Resource
    private BizSaleOrderService bizSaleOrderService;
    @Resource
    private WmsInvoiceService wmsInvoiceService;
    @Resource
    private WmsInvoiceQueryService wmsInvoiceQueryService;
    @Resource
    private BizSupplyPlanProcessService bizSupplyPlanProcessService;
    @Resource
    private FollowerOrderService followerOrderService;
    @Resource
    private FollowerAllocationService followerAllocationService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private WmsInvoiceAllocationSupport allocationSupport;
    @Resource
    private InvoiceRevokePlanService invoiceRevokePlanService;
    @Resource
    private InvoiceRevokeSagaService invoiceRevokeSagaService;
    @Resource
    private InvoiceAllocationSagaService invoiceAllocationSagaService;
    @Resource
    private InvoiceOutboundSagaService invoiceOutboundSagaService;
    @Resource
    private WmsInvoiceProductMapper wmsInvoiceProductMapper;
    @Resource
    private WmsInvoiceSourceLockService wmsInvoiceSourceLockService;

    /**
     * 出运计划单打印模板数据获取
     *
     * @param orderId 业务数据ID
     * @return 打印模板数据
     */
    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<WmsInvoiceDetailResp> result = queryDetail(orderId);
        if (!result.isSuccess()) {
            return null;
        }
        WmsInvoiceDetailResp data = result.getData();
        data.setPdList(wmsInvoiceProductService.queryByOrderId(orderId));

        PageVO pageVO = new PageVO();
        pageVO.setPageNum(1);
        pageVO.setPageSize(999999);
        BaseResult<Page<WmsInvoiceProduct>> pageBaseResult = this.queryProducts(orderId, pageVO);
        if (pageBaseResult.isSuccess()) {
            data.setPdList(pageBaseResult.getData().getRecords());
            for (WmsInvoiceProduct wmsInvoiceProduct : data.getPdList()) {
                List<WmsInvoiceProductSku> skuList = wmsInvoiceProduct.getSkuList();
                if (CollUtil.isEmpty(skuList)) {
                    continue;
                }
                BigDecimal shouldBeCount = skuList.stream().map(WmsInvoiceProductSku::getSkuShouldBeCount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal plannedShipmentCount = skuList.stream().map(WmsInvoiceProductSku::getSkuPlannedShipmentCount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
                wmsInvoiceProduct.setPlannedShipmentCount(plannedShipmentCount);
                wmsInvoiceProduct.setShouldBeCount(shouldBeCount);
            }
        }

        // 单据日期特殊处理
        WmsInvoiceDetailBaseResp base = data.getBase();
        if (Objects.nonNull(base) && Objects.nonNull(base.getBillDate())) {
            base.setDocumentData(new Date(base.getBillDate()));
        }
        data.setPrintUserId(data.getBase().getCreateBy());
        data.setPrintOrgId(data.getBase().getOrgId());
        data.setOrderFlowStatus(data.getBase().getFlowState());
        data.setIsEnableApproval(BizCommonCheckUtils.isEnableApproval(data.getBase().getInstanceId()));
        return data;
    }
    /**
     * 打印模板名称数据调整
     *
     * @param orderId 单据id
     * @return 打印模板名称
     */
    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        WmsInvoiceBase invoiceBase = getById(orderId);
        if (Objects.isNull(invoiceBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NOT_EXIST);
        }
        BizExcelPrintCodeAccountVo result = new BizExcelPrintCodeAccountVo();
        result.setOrderCode(invoiceBase.getBillCode());
        result.setOrderId(orderId);
        return result;
    }

    /**
     * 销售订单|供货计划单生成出运计划单
     *
     * @param invoiceVo 入参
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertInvoice(WmsInvoiceVo invoiceVo) {
        insertInvoice(invoiceVo, false);
    }

    /**
     * 销售订单|供货计划单生成出运计划单
     *
     * @param invoiceVo        入参
     * @param skipDuplicateCheck 是否跳过"源单已存在非作废出运单则忽略"的防重校验
     *                           （按销售订单聚合重建时，源单下可能只剩已完成出运单，仍需新建未完成单承载剩余量）
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertInvoice(WmsInvoiceVo invoiceVo, boolean skipDuplicateCheck) {
        log.info("----> [生成出运计划单] - 入参: " + invoiceVo.toString());
        // 参数校验 校验是否存在没有sku的产品
        validateSkuList(invoiceVo);
        // 生成基础信息
        WmsInvoiceBaseVo invoiceBaseVo = invoiceVo.getBase();
        Long sourceOrderId = invoiceBaseVo.getSourceOrderId();
        Integer sourceOrderType = invoiceBaseVo.getSourceOrderType();
        if (!skipDuplicateCheck) {
            Long exists = this.baseMapper.selectCount(new LambdaQueryWrapper<WmsInvoiceBase>()
                    .eq(WmsInvoiceBase::getSourceOrderId, sourceOrderId)
                    .eq(WmsInvoiceBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                    .ne(WmsInvoiceBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue()));
            if (exists > 0) {
                log.info("----> [上游已生成生成出运计划单，本次忽略]: sourceOrderId = {} sourceOrderType = {}", sourceOrderId, sourceOrderType);
                return;
            }
        }
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        invoiceBaseVo.setInvoiceId(IdWorker.getId());
        WmsInvoiceBase base = WmsInvoiceConvert.convertBase(invoiceBaseVo, getCode(invoiceBaseVo.getInvoiceId(), StringUtils.EMPTY, user.getOrgId(), user.getTenantId()));
        log.info("----> [生成出运计划单] - 转换后基本信息: " + base);
        // 设置默认国家
        setDefaultCountry(base);
        // 币别为空时按源销售订单回填(售后服务单流转生成的单据可能无币别);生成场景单头必带saleId,无需产品行兜底
        fillCurrencyIfAbsent(base, null);
        // 销售分配规则：使用销售订单最后一次出运计划/报关单证的制单人
        Long allocatedUserId = null;
        if (base.getSaleId() != null) {
            allocatedUserId = followerAllocationService.allocateSalesOrderMaker(
                    BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(),
                    base.getSaleId(), base.getOrgId(), user.getTenantId());
            if (allocatedUserId != null) {
                base.setCreateBy(allocatedUserId);
                SysUser createUser = sysUserQueryService.getById(allocatedUserId);
                base.setCreateName(createUser.getRealName());
                log.info("----> [生成出运计划单] - 销售分配规则分配制单人: userId={}, saleId={}", allocatedUserId, base.getSaleId());
            }
        }
        this.baseMapper.insert(base);

        // 发送待出运订单消息给分配到的制单人
        if (allocatedUserId != null) {
            MessagePushParam messagePushParam = new MessagePushParam();
            messagePushParam.setToIds(Collections.singleton(allocatedUserId));
            messagePushParam.setOrgId(base.getOrgId());
            messagePushParam.setTenantId(user.getTenantId());
            MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{base.getBillCode()});
            messagePushParam.setBodyParam(bodyParam);
            messagePushParam.setMessageJumpParamVos(
                    messagePushParam.addMessageJump(base.getInvoiceId(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET, base.getBillCode(), allocatedUserId));
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.PENDING_INVOICE_MSG, messagePushParam);
        }

        // 生成订单溯源记录 需要查询绑定数量
        orderTraceService.insert(BizSourceBillTypeEnum.WMS_INVOICE_SHEET, base.getInvoiceId(),
                base.getBillCode(), base.getSourceOrderId());
        // 生成产品信息
        if (CollUtil.isNotEmpty(invoiceVo.getPdList())) {
            // 从skuList收集sku快照信息
            List<Long> skuSnapshotIdList = invoiceVo.getPdList().stream()
                    .filter(vo -> CollUtil.isNotEmpty(vo.getSkuList()))
                    .flatMap(vo -> vo.getSkuList().stream())
                    .map(WmsInvoiceProductSku::getSkuSnapshotId)
                    .filter(Objects::nonNull)
                    .toList();
            List<BizProductSkuSnapshot> productSkuSnapshotList = bizProductSkuSnapshotService.querySkuSnapshotByIds(skuSnapshotIdList);
            // 将sku快照信息填充到skuList中
            if (CollUtil.isNotEmpty(productSkuSnapshotList)) {
                Map<Long, BizProductSkuSnapshot> skuSnapshotMap = productSkuSnapshotList.stream()
                        .collect(Collectors.toMap(BizProductSkuSnapshot::getSkuSnapshotId, Function.identity()));
                for (WmsInvoiceProductVo vo : invoiceVo.getPdList()) {
                    for (WmsInvoiceProductSku sku : vo.getSkuList()) {
                        if (Objects.nonNull(sku.getSkuSnapshotId()) && skuSnapshotMap.containsKey(sku.getSkuSnapshotId())) {
                            BizProductSkuSnapshot snapshot = skuSnapshotMap.get(sku.getSkuSnapshotId());
                            BeanUtil.copyProperties(snapshot, sku);
                        }
                    }
                }
            }

            List<WmsInvoiceProduct> pdList = WmsInvoiceConvert.convertProducts(base, invoiceVo.getPdList());
            // 如果是售后服务单生成的出运计划单，则不能获取base里面的sourceCreateBy，需要根据saleId去查询
            for (WmsInvoiceProduct wmsInvoiceProduct : pdList) {
                if (BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(base.getSourceOrderType())) {
                    DownListVo saleInfo = bizSaleOrderService.getSalePreparedInfo(wmsInvoiceProduct.getSaleId(), wmsInvoiceProduct.getSaleType());
                    wmsInvoiceProduct.setSalePreparedBy(saleInfo.getId());
                    wmsInvoiceProduct.setSalePreparedName(saleInfo.getValue());
                }
            }

            wmsInvoiceProductService.saveBatch(pdList);

            // 保存产品SKU信息
            List<WmsInvoiceProductSku> allSkuList = invoiceVo.getPdList().stream().flatMap(vo -> vo.getSkuList().stream()).toList();
            if (CollUtil.isNotEmpty(allSkuList)) {
                wmsInvoiceProductSkuService.saveBatch(allSkuList);
            }
        }
        // 保存运输方案
        saveTransPlan(sourceOrderType, sourceOrderId, base);
        //增加备注传递信息保存
        List<WmsOrderRemark> remarks = new ArrayList<>();
        wmsOrderRemarkService.orderSaveAddRemark(base.getInvoiceId(), base.getBillCode(), remarks);
    }

    private void validateSkuList(WmsInvoiceVo invoiceVo) {
        if (invoiceVo == null || CollUtil.isEmpty(invoiceVo.getPdList())) {
            throw new ServiceException(BusinessCenterErrorCode.PRODUCT_INFORMATION_CANNOT_BE_EMPTY);
        }
    }

    /**
     * 设置默认国家 - 内销订单
     *
     * @param base 发货单基本信息
     */
    private void setDefaultCountry(WmsInvoiceBase base) {
        if (Objects.nonNull(base.getCustomerId()) && StringUtils.isBlank(base.getCountryName())) {
            CrmCustomerDetailRespVo customer = crmCustomerDetailService.getCustomerDetailByCustomerId(base.getCustomerId());
            if (Objects.nonNull(customer) && Objects.nonNull(customer.getCountryId())) {
                base.setCountryId(customer.getCountryId().longValue());
                base.setCountryName(customer.getCountryName());
            }
    }
}
    /**
     * 保存合并发货
     *
     * @param saveReq 保存参数
     * @return result
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsInvoiceBase.class, ids = "#saveReq.base.childIdList", statusColumn = "bill_status")
    public BaseResult<Object> saveMerge(WmsInvoiceSaveReq saveReq) {
        RecordTimeUtil.start("合并数据保存开始");
        SysUser user = SecurityUtil.getUser().getOriginalUser();
        WmsInvoiceBase base = saveReq.getBase();
        List<WmsInvoiceBase> children = this.listByIds(base.getChildIdList());
        RecordTimeUtil.stop();
        // 合并校验
        RecordTimeUtil.start("合并数据校验开始");
        mergeValid2(children);
        RecordTimeUtil.stop();

        RecordTimeUtil.start("合并主单开始");
        // 保存合并主单
        base.setInvoiceType(BizOrderRelateTypeEnum.MERGE.getValue());
        WmsInvoiceConvert.initBase(base, null, false);

        // 币别为空时按源销售订单回填,避免售后流转单汇率换算报"请输入币别"
        fillCurrencyIfAbsent(base, saveReq.getPdList());
        // 设置货值总金额
        setPdAmount(saveReq.getPdList(), base);
        base.setInvoiceId(IdWorker.getId());
        base.setBillCode(getCode(base.getInvoiceId(), base.getBillCode(), user.getOrgId(), user.getTenantId()));
        baseMapper.insert(base);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("合并产品开始");
        // 产品信息
        for (WmsInvoiceProduct pd : saveReq.getPdList()) {
            pd.setInvoiceProductId(IdWorker.getId());
            pd.setInvoiceId(base.getInvoiceId());
            for (WmsInvoiceProductSku sku : pd.getSkuList()) {
                sku.setInvoiceProductSkuId(IdWorker.getId());
                sku.setInvoiceProductId(pd.getInvoiceProductId());
                sku.setSkuFreezeCount(BigDecimal.ZERO);
                sku.setSkuFreezeDirectDeliveryNum(BigDecimal.ZERO);
                sku.setSkuFreezeNonDirectDeliveryNum(BigDecimal.ZERO);
                sku.setSkuSentCount(BigDecimal.ZERO);
            }
        }
        wmsInvoiceProductService.saveBatch(saveReq.getPdList());
        // sku合并数据增加
        List<WmsInvoiceProductSku> skuList = saveReq.getPdList().stream().flatMap(pd -> pd.getSkuList().stream()).toList();
        wmsInvoiceProductSkuService.saveBatch(skuList);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("合并运输方案开始");
        // 运输方案
        BizOrderTransPlanCard transPlanCard = saveReq.getTransPlanCard();
        if (Objects.nonNull(transPlanCard)) {
            transPlanCard.setCardId(null);
            transPlanCard.setBillId(base.getInvoiceId());
            transPlanCard.setBillType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
            transPlanCard.setBillCode(base.getBillCode());
            for (BizOrderTransPlan tp : transPlanCard.getTransPlans()) {
                tp.setId(null);
                tp.setCardId(null);
                tp.setCreateBy(user.getUserId());
                tp.setCreateName(user.getRealName());
            }
            bizOrderTransPlanService.transPlanManage(transPlanCard);
        }
        RecordTimeUtil.stop();

        RecordTimeUtil.start("合并子单处理");
        // 设置子单
        List<WmsOrderTrace> traceList = new ArrayList<>();

        long time = System.currentTimeMillis();
        for (WmsInvoiceBase child : children) {
            child.setIsMerged(true);
            child.setParentId(base.getInvoiceId());
            if (CommonConstants.SYSTEM_BY.equals(child.getCreateBy())) {
                child.setCreateBy(user.getUserId());
                child.setCreateName(user.getRealName());
            }
            child.setUpdateBy(user.getUserId());
            child.setUpdateTime(time);

            WmsOrderTrace trace = new WmsOrderTrace();
            trace.setOrderType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
            trace.setOrderId(base.getInvoiceId());
            trace.setOrderCode(base.getBillCode());
            trace.setPreOrderId(child.getInvoiceId());
            traceList.add(trace);
        }
        wmsInvoiceService.updateBatchById(children);
        RecordTimeUtil.stop();

        RecordTimeUtil.start("合并订单溯源开始");

        // 生成订单溯源记录
        orderTraceService.insertBatch(traceList);
        RecordTimeUtil.stop();
        return BaseResult.ofSuccess();
    }

    /**
     * 已有出运单按数据库保存的来源销售加锁；新单先按传入销售加锁，再执行原有来源和权限校验。
     */
    private void holdSaleQuantitySource(WmsInvoiceSaveReq saveReq) {
        if (JHLongUtil.isNotNullOrZero(saveReq.getBase().getInvoiceId())) {
            saleQuantityGate.holdInvoices(List.of(saveReq.getBase().getInvoiceId()));
        } else if (Objects.equals(saveReq.getBase().getSourceOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())
                || Objects.equals(saveReq.getBase().getSourceOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            // 新单还没有出运ID，先对待校验的销售订单加锁；已有单从数据库中的出运明细查询关联销售订单。
            if (!JHLongUtil.isNotNullOrZero(saveReq.getBase().getSourceOrderId())) {
                throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, saveReq.getBase().getSourceOrderId());
            }
            saleQuantityGate.holdFulfillment(List.of(saveReq.getBase().getSourceOrderId()));
        }

    }

    /**
     * 保存
     *
     * @param saveReq 保存参数
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsInvoiceBase.class, ids = "#saveReq.base.invoiceId", statusColumn = "bill_status")
    public BaseResult<Object> save(WmsInvoiceSaveReq saveReq) {
        holdSaleQuantitySource(saveReq);

        RecordTimeUtil.task("出运计划单保存任务");
        RecordTimeUtil.start("保存数据开始");
        WmsInvoiceBase saveReqBase = saveReq.getBase();
        Long invoiceId = saveReqBase.getInvoiceId();
        if (Objects.nonNull(saveReqBase.getFollowerId())) {
            SysUser user = sysUserQueryService.getById(saveReqBase.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }
        if (Objects.nonNull(invoiceId)) {
            WmsInvoiceBase base = baseMapper.selectById(invoiceId);
            // 单据可能已被并发操作（供货计划撤回重建等）删除，返回业务提示而非NPE
            if (Objects.isNull(base)) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
            }
            if (Objects.equals(base.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                throw new ServiceException(WmsErrorCode.E44332);
            }
            if (Objects.equals(base.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                    && !Objects.equals(base.getFlowState(), PcsFlowStateEnum.REJECTED.getCode())) {
                throw new ServiceException(WmsErrorCode.E44333);
            }
            // 保存和提交共用产品来源校验，并合并数据库中的全部产品行，避免分页请求漏算其他产品金额。
            List<WmsInvoiceProduct> databaseProducts = wmsInvoiceProductService.queryByOrderId(invoiceId);
            mergeSubmitShipmentData(databaseProducts, saveReq.getPdList(), base, ownedProductIds(invoiceId));
            saveReq.setPdList(databaseProducts);
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.start("运输方案校验开始");
        List<BizOrderTransPlan> transPlans = Optional.ofNullable(saveReq.getTransPlanCard())
                .map(item -> item.getTransPlans())
                .orElse(null);
        if (CollUtil.isNotEmpty(transPlans)) {
            long customerAddressCount = transPlans.stream().filter(plan -> Objects.equals(BizSchemeNameEnum.CUSTOMER_SHIPPING_ADDRESS.getValue(), plan.getTransportationModeId())).count();
            if (!NumberUtil.equals(customerAddressCount, NumberConstants.LONG_ONE.longValue())) {
                throw new ServiceException(WmsErrorCode.E44334);
            }
        }

        RecordTimeUtil.stop();
        // 与提交保持一致：没有正发货量时直接返回业务提示，避免纯 SPU 触发空库存查询。
        requirePlannedShipmentProducts(saveReq.getPdList());
        if (Objects.equals(saveReq.getBase().getInvoiceType(), BizOrderRelateTypeEnum.MERGE.getValue())
                && Objects.isNull(invoiceId)) {
            // 保存类型为合并单,且ID为Null时,表示该合并单第一次保存
            return wmsInvoiceService.saveMerge(saveReq);
        }
        RecordTimeUtil.start("组装数据开始");
        WmsInvoiceBase base = saveReqBase;
        if (Boolean.TRUE.equals(base.getIsMerged())) {
            throw new ServiceException(WmsErrorCode.E44335);
        }

        RecordTimeUtil.stop();

        RecordTimeUtil.start("校验锁信息开始");
        // 校验订单锁状态,仅当当前单据有锁且锁是自己所有,则不进if,正常保存；
        BizOrderLockService.verifyLock(invoiceId, base.getCreateBy(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET);
        RecordTimeUtil.stop();

        RecordTimeUtil.start("设置产品信息开始1");
        SysUser user = SecurityUtil.getUser().getOriginalUser();
        // 保存基本信息
        BeanUtil.copyProperties(saveReqBase, base);
        if (Objects.equals(base.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            base.setCreateBy(user.getUserId());
            base.setCreateName(user.getRealName());
        } else if (Objects.isNull(base.getCreateBy())) {
            base.setCreateBy(user.getUserId());
            base.setCreateName(user.getRealName());
        }
        base.setUpdateBy(user.getUserId());
        base.setUpdateTime(System.currentTimeMillis());
        // 保存产品信息
        List<WmsInvoiceProduct> pdList = saveReq.getPdList();
        RecordTimeUtil.stop();

        RecordTimeUtil.start("设置当前产品的冻结数量");
        // 设置当前冻结数量
        setPdCount(pdList, base);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("设置产品信息开始2");
        // 币别为空时按源销售订单回填(售后服务单流转生成的存量单币别可能为空),回填后随主单落库
        fillCurrencyIfAbsent(base, pdList);
        if (CollUtil.isNotEmpty(pdList)) {
            // 设置货值总金额
            setPdAmount(pdList, base);
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.start("更新产品信息开始");
        updatePdAmounts(pdList);

        List<WmsInvoiceProductSku> productSkuList = pdList.stream()
                .flatMap(pd -> CollUtil.emptyIfNull(pd.getSkuList()).stream()).toList();
        wmsInvoiceProductSkuService.updatePartBatch(productSkuList);

        RecordTimeUtil.stop();

        if (Objects.equals(base.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                && Objects.equals(base.getFlowState(), PcsFlowStateEnum.REJECTED.getCode())) {

            RecordTimeUtil.start("弃用流程开始");
            processOperation.disable(base.getInvoiceId());
            RecordTimeUtil.stop();
            // 执行中&审核驳回的单据,改为未完成&未提交
            base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
            base.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        RecordTimeUtil.start("保存主单数据");
        this.baseMapper.updateById(base);
        RecordTimeUtil.stop();

        RecordTimeUtil.start("保存运输方案开始");
        // 更新运输方案
        wmsInvoiceService.updateTransPlan(saveReq, base);
        RecordTimeUtil.stop();
        RecordTimeUtil.printAndClear();
        return BaseResult.ofSuccess();
    }

    /**
     * 更新运输方案
     *
     * @param saveReq 出运计划单保存参数
     * @param base    出运计划单基础信息
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsInvoiceBase.class, ids = "#saveReq.base.invoiceId", statusColumn = "bill_status")
    public void updateTransPlan(WmsInvoiceSaveReq saveReq, WmsInvoiceBase base) {
        BizOrderTransPlanCard transPlanCard = saveReq.getTransPlanCard();
        if (Objects.isNull(transPlanCard)) {
            return;
        }
        transPlanCard.setBillId(base.getInvoiceId());
        transPlanCard.setBillType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        transPlanCard.setBillCode(base.getBillCode());
        bizOrderTransPlanService.transPlanManage(transPlanCard);
    }

    /**
     * 提交（源单维度锁在事务外获取、doSubmit事务提交后才释放，
     * 与供货计划单提交/撤回、出库回写互斥；锁序固定：源单锁 -> 单据锁）
     *
     * @param saveReq 提交参数
     * @return 结果
     */
    public BaseResult<Object> submit(WmsInvoiceSaveReq saveReq) {
        WmsInvoiceBase invoiceBase = saveReq.getBase();
        WmsInvoiceBase currentBase = Objects.isNull(invoiceBase.getInvoiceId())
                ? invoiceBase : getById(invoiceBase.getInvoiceId());
        Long sourceOrderId = Objects.nonNull(currentBase) ? currentBase.getSourceOrderId() : invoiceBase.getSourceOrderId();
        if (Objects.isNull(sourceOrderId)) {
            return wmsInvoiceService.doSubmit(saveReq);
        }
        String sourceLockKey = String.format(BizSourceOrderLockUtil.SOURCE_OPERATE_LOCK_KEY, sourceOrderId);
        if (!RedissonUtil.tryLock(sourceLockKey, 1, 60, TimeUnit.SECONDS)) {
            log.warn("出运计划单提交获取源单锁失败, invoiceId = {}, sourceOrderId = {}", invoiceBase.getInvoiceId(), sourceOrderId);
            throw new ServiceException(OrderCancelErrorCode.ORDER_CHANGE_DOING);
        }
        try {
            return wmsInvoiceService.doSubmit(saveReq);
        } finally {
            RedissonUtil.unlock(sourceLockKey);
        }
    }

    /**
     * 提交事务逻辑（必须通过 wmsInvoiceService 代理调用，勿直接内部调用）
     *
     * @param saveReq 提交参数
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsInvoiceBase.class, ids = "#saveReq.base.invoiceId", statusColumn = "bill_status")
    public BaseResult<Object> doSubmit(WmsInvoiceSaveReq saveReq) {
        holdSaleQuantitySource(saveReq);

        log.info("invoice submit params = {}", JSONObject.toJSONString(saveReq));
        // 自动生成单可能尚未保存运输方案（viewSubmit从DB取卡可为null）
        if (Objects.nonNull(saveReq.getTransPlanCard())) {
            saveReq.getTransPlanCard().setIsSaleOrderModifiable(Boolean.FALSE);
        }
        //保存
        WmsInvoiceBase invoiceBase = saveReq.getBase();
        // 合并单未保存直接提交时,先走合并保存落库主单并关联子单(与save入口的合并首存路由保持一致),再继续提交流程
        if (Objects.equals(invoiceBase.getInvoiceType(), BizOrderRelateTypeEnum.MERGE.getValue())
                && Objects.isNull(invoiceBase.getInvoiceId())) {
            wmsInvoiceService.saveMerge(saveReq);
        }
        WmsInvoiceBase persistedBase = baseMapper.queryDetail(invoiceBase.getInvoiceId());
        if (persistedBase == null) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        restoreSubmitIdentity(invoiceBase, persistedBase);
        // 尝试获取分布式锁
        wmsInvoiceSourceLockService.acquire(sourceInvoices(persistedBase));
        String lockKey = RedisDataKeyEnum.WMS_INVOICE_OPERATING.getRealKey(persistedBase.getTenantId(),
                persistedBase.getOrgId(), persistedBase.getInvoiceId());
        if (!RedisUtil.strSetIfAbsent(lockKey, "1", RedisDataKeyEnum.WMS_INVOICE_OPERATING.getExpire())) {
            throw new ServiceException(WmsErrorCode.E44476);
        }
        try {
            BaseResult<Object> saveResult = this.save(saveReq);
            if (!saveResult.isSuccess()) {
                throw new ServiceException(saveResult.errorCode());
            }
            WmsInvoiceBase base = baseMapper.queryDetail(invoiceBase.getInvoiceId());
            if (Objects.isNull(base)) {
                throw new ServiceException(WmsErrorCode.E44352);
            }
            if (Boolean.TRUE.equals(base.getIsMerged())) {
                throw new ServiceException(WmsErrorCode.MERGED_SUB_ORDER_CANNOT_BE_SUBMITTED);
            }
            if (Objects.equals(base.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                throw new ServiceException(WmsErrorCode.COMPLETED_DOCUMENTS_CANNOT_BE_SUBMITTED);
            }
            if (Objects.equals(base.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
                throw new ServiceException(WmsErrorCode.NOT_SUBMITTED);
            }
            if (Objects.equals(base.getFlowState(), PcsFlowStateEnum.AGREED.getCode())
                    || Objects.equals(base.getFlowState(), PcsFlowStateEnum.EMPTY.getCode())
                    || Objects.equals(base.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
                throw new ServiceException(WmsErrorCode.NOT_SUBMITTED);
            }
            if (Objects.isNull(base.getInstanceId())) {
                throw new ServiceException(WmsErrorCode.E44336);
            }
            List<WmsInvoiceProduct> pdList = wmsInvoiceProductService.queryByOrderId(base.getInvoiceId());
            setPdCount(pdList, base);
            validatePlannedShipment(pdList, base);
            // 校验通过后按口径定格：备货数量=计划发货数量（直发/非直发拆分同源复制），
            // 执行中/已完成的备货数量读本次定格快照，实时承诺统计仅用于未完成单据
            finalizePlannedFreeze(pdList);
            wmsInvoiceProductSkuService.updatePartBatch(pdList.stream()
                    .flatMap(product -> product.getSkuList().stream()).toList());
            // 更新子单产品信息
            wmsInvoiceProductService.updateChildPd(pdList);
            // 获取本次发货数量 > 0 的产品，与保存共用校验口径。
            pdList = requirePlannedShipmentProducts(pdList);
            // 提交前校验应发 SKU 在被盘点仓库是否仍有库存（全盘与按商品盘点同口径整仓锁定）：
            // 出运计划提交时尚无分配事实，有货即可能被自动分配命中，直接拦截避免审批后分配被 51014 拒绝
            takeStockBillService.checkInvoiceStocktakeGuard(pdList.stream()
                    .flatMap(product -> product.getSkuList().stream())
                    .map(WmsInvoiceProductSku::getSkuPdId).filter(Objects::nonNull)
                    .collect(Collectors.toSet()));
            //更新单据状态 母单和子单同时更新
            WmsInvoiceBase req = new WmsInvoiceBase();
            req.setInvoiceId(base.getInvoiceId());
            req.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
            req.setFlowState(PcsFlowStateEnum.PENDING.getCode());
            req.setUpdateTime(System.currentTimeMillis());
            baseMapper.updateStatus(req);
            // 提交审核
            processOperation
                    .createProcess(getPcsSubmitParam(base, invoiceBase.getInvoiceId()))
                    .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                    .addTrigger(PcsHiTriggerEnum.REJECT, this::reject)
                    .setStateColumn(WmsInvoiceBase::getFlowState)
                    .start();
        } catch (ServiceException e) {
            log.error("invoice submit error:{}", e.getMessage(), e);
            throw e;
        } finally {
            // 释放单据维度分布式锁（源单锁由 submit 外层在事务提交后释放）
            RedisUtil.delete(lockKey);
        }
        return BaseResult.ofSuccess();
    }

    private void restoreSubmitIdentity(WmsInvoiceBase request, WmsInvoiceBase persisted) {
        request.setInvoiceId(persisted.getInvoiceId());
        request.setTenantId(persisted.getTenantId());
        request.setOrgId(persisted.getOrgId());
        request.setInvoiceType(persisted.getInvoiceType());
        request.setIsMerged(persisted.getIsMerged());
        request.setParentId(persisted.getParentId());
        request.setSourceOrderType(persisted.getSourceOrderType());
        request.setSourceOrderId(persisted.getSourceOrderId());
        request.setSourceOrderCode(persisted.getSourceOrderCode());
        request.setSaleType(persisted.getSaleType());
        request.setSaleId(persisted.getSaleId());
    }

    /**
     * 本单名下的产品行id全集（含无sku明细的纯spu行）。
     * queryByOrderId 按发货口径会剔掉纯spu行，只用它建身份表会把这类行误判成"关联数据已变化"。
     *
     * @param invoiceId 出运计划单id
     * @return 产品行id集合
     */
    private Set<Long> ownedProductIds(Long invoiceId) {
        return wmsInvoiceProductService.queryByOrderIdForAllocation(invoiceId).stream()
                .map(WmsInvoiceProduct::getInvoiceProductId)
                .collect(Collectors.toSet());
    }

    private void mergeSubmitShipmentData(List<WmsInvoiceProduct> databaseProducts,
                                         List<WmsInvoiceProduct> requestProducts, WmsInvoiceBase base,
                                         Set<Long> ownedProductIds) {
        Map<Long, WmsInvoiceProduct> databaseProductMap = databaseProducts.stream()
                .collect(Collectors.toMap(WmsInvoiceProduct::getInvoiceProductId, Function.identity()));
        Map<Long, WmsInvoiceProductSku> databaseSkuMap = databaseProducts.stream()
                .flatMap(product -> product.getSkuList().stream())
                .collect(Collectors.toMap(WmsInvoiceProductSku::getInvoiceProductSkuId, Function.identity()));
        Set<Long> requestProductIds = new HashSet<>();
        Set<Long> requestSkuIds = new HashSet<>();
        for (WmsInvoiceProduct requestProduct : Optional.ofNullable(requestProducts)
                .orElseGet(Collections::emptyList)) {
            WmsInvoiceProduct databaseProduct = databaseProductMap.get(requestProduct.getInvoiceProductId());
            if (databaseProduct == null) {
                // 纯spu行（货未到齐的产品）在展示链可见、发货链排除，回传时必然不在身份表里：
                // 本单名下的这种行直接跳过，不参与合并也不落库；库里不存在的行仍按数据已变化拦截
                if (ownedProductIds.contains(requestProduct.getInvoiceProductId())) {
                    continue;
                }
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN,
                        base.getBillCode(), requestProduct.getInvoiceProductId());
            }
            if (!requestProductIds.add(requestProduct.getInvoiceProductId())) {
                throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_DUPLICATED,
                        base.getBillCode(), requestProduct.getInvoiceProductId());
            }
            if (requestProduct.getPrice() != null) {
                databaseProduct.setPrice(requestProduct.getPrice());
            }
            for (WmsInvoiceProductSku requestSku : Optional.ofNullable(requestProduct.getSkuList())
                    .orElseGet(Collections::emptyList)) {
                WmsInvoiceProductSku databaseSku = databaseSkuMap.get(requestSku.getInvoiceProductSkuId());
                if (databaseSku == null
                        || !Objects.equals(databaseSku.getInvoiceProductId(), databaseProduct.getInvoiceProductId())) {
                    throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN,
                            base.getBillCode(), requestSku.getInvoiceProductSkuId());
                }
                if (!requestSkuIds.add(requestSku.getInvoiceProductSkuId())) {
                    throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_DUPLICATED,
                            base.getBillCode(), requestSku.getInvoiceProductSkuId());
                }
                databaseSku.setSkuPlannedShipmentCount(requestSku.getSkuPlannedShipmentCount());
                databaseSku.setDirectDeliveryNum(requestSku.getDirectDeliveryNum());
                databaseSku.setNonDirectDeliveryNum(requestSku.getNonDirectDeliveryNum());
            }
        }
    }

    private List<WmsInvoiceBase> sourceInvoices(WmsInvoiceBase base) {
        if (!Objects.equals(base.getInvoiceType(), BizOrderRelateTypeEnum.MERGE.getValue())) {
            return List.of(base);
        }
        if (CollUtil.isEmpty(base.getChildren())) {
            throw new ServiceException(WmsErrorCode.WMS_MERGE_CHILDREN_MISSING, base.getBillCode());
        }
        return base.getChildren();
    }

    /**
     * 查看页面提交，因产品数据是分页数据，获取不到全量数据，所以有后端进行查询产品数据的处理
     *
     * @param viewSaveReq 提交参数
     * @return 结果
     */
    public BaseResult<Object> viewSubmit(WmsInvoiceViewSaveReq viewSaveReq) {
        if (Objects.isNull(viewSaveReq.getInvoiceId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        WmsInvoiceBase invoiceBase = getById(viewSaveReq.getInvoiceId());
        if (Objects.isNull(invoiceBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        if (Objects.nonNull(invoiceBase.getFollowerId())) {
            SysUser user = sysUserQueryService.getById(invoiceBase.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }
        WmsInvoiceSaveReq invoiceSaveReq = new WmsInvoiceSaveReq();
        // 查询产品数据以及设置产品数据
        invoiceSaveReq.setPdList(wmsInvoiceProductService.queryByOrderId(viewSaveReq.getInvoiceId()));
        invoiceBase.setInstanceId(viewSaveReq.getInstanceId());
        invoiceSaveReq.setBase(invoiceBase);
        invoiceSaveReq.setTransPlanCard(bizOrderTransPlanService.getTransPlanByBillId(viewSaveReq.getInvoiceId()));
        return wmsInvoiceService.submit(invoiceSaveReq);
    }

    /**
     * 取消提交
     * `
     *
     * @param invoiceId 出运计划单ID
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsInvoiceBase.class, ids = "#invoiceId", statusColumn = "bill_status")
    public BaseResult<Object> cancelSubmit(Long invoiceId) {
        WmsInvoiceBase base = baseMapper.selectById(invoiceId);
        if (Objects.isNull(base)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        BaseResult<Object> cancelResult = processOperation.cancel(invoiceId);
        if (!cancelResult.isSuccess()) {
            return cancelResult;
        }

        //更新单据状态
        WmsInvoiceBase req = new WmsInvoiceBase();
        req.setInvoiceId(base.getInvoiceId());
        req.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        req.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        req.setUpdateTime(System.currentTimeMillis());
        baseMapper.updateStatus(req);
        BizOrderTransPlanCard plan = bizOrderTransPlanService.getTransPlanByBillId(invoiceId);
        plan.setIsSaleOrderModifiable(Boolean.TRUE);
        bizOrderTransPlanService.transPlanManage(plan);
        return BaseResult.ofSuccess();
    }

    /**
     * 审核驳回
     *
     * @param formId 出运计划单ID
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsInvoiceBase.class, ids = "#formId", statusColumn = "bill_status")
    public PcsBizEventResult reject(Long formId) {
        WmsInvoiceBase base = baseMapper.selectById(formId);
        if (Objects.isNull(base)) {
            return PcsBizEventResult.fail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        //更新单据状态
        WmsInvoiceBase req = new WmsInvoiceBase();
        req.setInvoiceId(base.getInvoiceId());
        req.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        req.setFlowState(PcsFlowStateEnum.REJECTED.getCode());
        req.setUpdateTime(System.currentTimeMillis());
        baseMapper.updateStatus(req);

        return PcsBizEventResult.success();
    }

    /**
     * 审核通过
     *
     * @param formId 出运计划单ID
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsInvoiceBase.class, ids = "#formId", statusColumn = "bill_status")
    public PcsBizEventResult approved(Long formId) {
        log.info("invoice submit approved..., id:{}", formId);

        RecordTimeUtil.task("审批通过后的改变当前状态");
        RecordTimeUtil.start("审批通过后的改变当前状态开始");

        BaseResult<WmsInvoiceBase> approvalResult = wmsInvoiceApproveService.prepareApproval(formId);
        if (!approvalResult.isSuccess()) {
            return new PcsBizEventResult(false, approvalResult.getMsg(), approvalResult.getCode(),
                    approvalResult.getArgs());
        }
        WmsInvoiceBase base = approvalResult.getData();
        if (base == null) {
            return PcsBizEventResult.success();
        }

        RecordTimeUtil.stop();

        RecordTimeUtil.start("拆单开始");
        // 拆单
        if (Objects.equals(BizOrderRelateTypeEnum.MERGE.getValue(), base.getInvoiceType())) {
            // 如果是合并发货单, 对子单拆单
            // 遍历子单
            for (WmsInvoiceBase child : base.getChildren()) {
                // 判断是否需要拆单逻辑
                splitOrderBySaleIds(child);
            }
        } else {
            // 判断是否需要拆单逻辑
            splitOrderBySaleIds(base);
        }
        RecordTimeUtil.stop();

        // 生成下游单据并在审核通过时自动完成库存分配
        InvoiceApprovalDownstreamResult downstream =
                wmsInvoiceApproveService.downstreamDocumentGeneration(base);
        autoAllocateAfterApproval(base, downstream);
        RecordTimeUtil.printAndClear();
        return PcsBizEventResult.success();
    }

    /**
     * 判断是否需要拆单
     *
     * @param wmsInvoiceBase 出运计划单
     */
    public void splitOrderBySaleIds(WmsInvoiceBase wmsInvoiceBase) {
        // 新发货单的产品信息
        List<WmsInvoiceProduct> childPdList = wmsInvoiceProductService.queryNewPdList(wmsInvoiceBase.getSaleId(),
                wmsInvoiceBase.getInvoiceId(), wmsInvoiceBase.getSourceOrderType(), wmsInvoiceBase.getSourceOrderId());
        // 特殊商品处理
        List<WmsInvoiceProduct> productList = Lists.newArrayList();
        Map<String, WmsInvoiceShipmentSummary> shipmentMap = queryAllEffectiveShipmentSummary(wmsInvoiceBase);
        // 同源有效出运计划单已分派到SKU行的订单量（按SKU+备货桶去重），用于判断是否还有供货计划单未提交过的SKU
        Map<Long, BigDecimal> assignedSkuTotalMap = querySourceAssignedSkuTotal(wmsInvoiceBase);
        // 源单行映射只查一次并向下传递，避免产品循环内重复查询源单产品并触发库存远程调用
        Map<Long, Long> sourceLines = sourceProductByPd(wmsInvoiceBase);

        for (WmsInvoiceProduct wmsInvoiceProduct : childPdList) {
            // 存在备货数量的需要进行拆分 - 按SKU维度查询
            Map<String, InventoryCommitmentSummaryRespDto> commitmentMap =
                    queryCommitmentSummary(wmsInvoiceBase, List.of(wmsInvoiceProduct), sourceLines);
            List<WmsInvoiceProductSku> insertInvoiceProductSku = Lists.newArrayList();
            for (WmsInvoiceProductSku wmsInvoiceProductSku : wmsInvoiceProduct.getSkuList()) {
                WmsInvoiceShipmentSummary shipment = shipmentMap.get(shipmentKey(wmsInvoiceProduct,
                        wmsInvoiceProductSku));
                wmsInvoiceProductSku.setSkuSentCount(shipmentCarriedQuantity(shipment));
                BigDecimal shouldBeCount = AmountUtil.subtractSevenPlaces(wmsInvoiceProductSku.getSkuOrderNum(), wmsInvoiceProductSku.getSkuSentCount());
                // 应发为0时, 仅当承诺量超出全部生效出运计划已计划发货量(超量入库/超量占用)才拆兜底单
                boolean hasSurplus = hasSurplusCommitment(wmsInvoiceProduct, wmsInvoiceProductSku, sourceLines,
                        commitmentMap, wmsInvoiceProductSku.getSkuSentCount());

                // 应发数量大于0时取应发数量
                if (shouldBeCount.compareTo(BigDecimal.ZERO) > NumberConstants.ZERO) {
                    wmsInvoiceProductSku.setSkuShouldBeCount(shouldBeCount);
                    setNumber(shouldBeCount, wmsInvoiceProductSku);
                    insertInvoiceProductSku.add(wmsInvoiceProductSku);
                    continue;
                }

                // 超量入库/超量占用时应发数量为0
                if (hasSurplus) {
                    setNumber(BigDecimal.ZERO, wmsInvoiceProductSku);
                    insertInvoiceProductSku.add(wmsInvoiceProductSku);
                }
            }
            if (CollUtil.isNotEmpty(insertInvoiceProductSku)) {
                WmsInvoiceProduct insertProduct = new WmsInvoiceProduct();
                BeanUtil.copyProperties(wmsInvoiceProduct, insertProduct);
                insertProduct.setSkuList(insertInvoiceProductSku);
                productList.add(insertProduct);
                continue;
            }
            // 拆单模型：spu订单量仍大于同源已分派到sku行的订单量之和（存在供货计划单还没提交过的sku），
            // 新拆出的出运计划单必须带该spu行（sku可以为空），后续提交合并补sku。
            // 已分派合计按SKU+备货桶去重：拆单时SKU行被原单保留、新单复制，直接按本单行求和会把
            // 前序单已承载的量重复累计，误拆出无SKU的空出运计划单
            BigDecimal skuAssignedTotal = assignedSkuTotalMap.getOrDefault(wmsInvoiceProduct.getPdId(),
                    BigDecimal.ZERO);
            if (AmountUtil.subtractSevenPlaces(AmountUtil.add(wmsInvoiceProduct.getOrderNum()), skuAssignedTotal)
                    .compareTo(BigDecimal.ZERO) > NumberConstants.ZERO) {
                WmsInvoiceProduct insertProduct = new WmsInvoiceProduct();
                BeanUtil.copyProperties(wmsInvoiceProduct, insertProduct);
                insertProduct.setSkuList(Lists.newArrayList());
                productList.add(insertProduct);
            }
        }
        // 无sku的产品仍可能有未分派订单量，必须先补齐再判断是否拆单，避免仅剩这些产品时漏拆新单
        appendSpuOnlyProducts(wmsInvoiceBase, productList, assignedSkuTotalMap);

        if (CollUtil.isEmpty(productList)) {
            return;
        }
        // 存在未发数量>0的产品, 拆单
        wmsInvoiceService.splitOrder(wmsInvoiceBase, productList);
    }

    /**
     * 拆单候选行补上"无sku明细的纯spu行"。
     *
     * <p>queryNewPdList 以 INNER JOIN sku 取候选行，货未到的产品（整单有货可发时才占的行）根本查不出来，
     * 拆出的新单就少这些产品。这类行的剩余应发仍是全部订单量，原样带下等入库链补sku。</p>
     *
     * <p>这类产品本身有未分派订单量时即可触发拆单，不要求其他有SKU的产品先触发拆单。</p>
     *
     * <p>订单量已被同源有效出运计划单全额分派（发完）的纯spu行不带到新单，与候选行分支同口径，
     * 避免把其他生效单已发完的产品重复挂到新拆出的单上。</p>
     *
     * @param base                被拆的出运计划单
     * @param productList         本轮要落到新单的产品行
     * @param assignedSkuTotalMap 同源有效出运计划单已分派到SKU行的订单量（pdId维度）
     */
    private void appendSpuOnlyProducts(WmsInvoiceBase base, List<WmsInvoiceProduct> productList,
                                       Map<Long, BigDecimal> assignedSkuTotalMap) {
        // 必须用不裁剪的查询：queryByOrderId 会把无sku的产品行直接过滤掉；
        // 它带出的left-join空壳sku以invoiceProductSkuId判空，有真实sku明细的行不重复附加
        for (WmsInvoiceProduct product : wmsInvoiceProductService.queryByOrderIdForAllocation(base.getInvoiceId())) {
            boolean hasSkuRow = CollUtil.emptyIfNull(product.getSkuList()).stream()
                    .anyMatch(sku -> Objects.nonNull(sku.getInvoiceProductSkuId()));
            if (hasSkuRow) {
                continue;
            }
            BigDecimal skuAssignedTotal = assignedSkuTotalMap.getOrDefault(product.getPdId(), BigDecimal.ZERO);
            if (AmountUtil.subtractSevenPlaces(AmountUtil.add(product.getOrderNum()), skuAssignedTotal)
                    .compareTo(BigDecimal.ZERO) <= NumberConstants.ZERO) {
                continue;
            }
            WmsInvoiceProduct insertProduct = BeanUtil.copyProperties(product, WmsInvoiceProduct.class);
            insertProduct.setSkuList(Lists.newArrayList());
            productList.add(insertProduct);
        }
    }

    /**
     * 拆单
     *
     * @param base   原出运计划单
     * @param pdList 新产品信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void splitOrder(WmsInvoiceBase base, List<WmsInvoiceProduct> pdList) {
        // 存在应发数量>0的产品, 拆单
        Long time = System.currentTimeMillis();
        // 新出运计划单
        WmsInvoiceBase newBase = BeanUtil.copyProperties(base, WmsInvoiceBase.class);
        newBase.setInvoiceId(IdWorker.getId());
        newBase.setInvoiceType(BizOrderRelateTypeEnum.NORMAL.getValue());
        newBase.setIsMerged(false);
        newBase.setParentId(NumberConstants.LONG_ZERO);
        newBase.setInstanceId(NumberConstants.LONG_ZERO);
        newBase.setBillCode(getCode(newBase.getInvoiceId(), StringUtils.EMPTY, base.getOrgId(), base.getTenantId()));
        newBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        newBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        newBase.setPackingStatus(BizPackingStatusEnum.UN_COMPLETED.getValue());
        newBase.setShipmentStatus(WmsShipmentStatusEnum.NO_OUTBOUND.getStatus());
        // 拆单 -根据系统设置获取创建人
        newBase.setCreateBy(CommonConstants.SYSTEM_BY);
        newBase.setCreateName(StringUtils.EMPTY);
        // 销售分配规则：使用销售订单最后一次出运计划/报关单证的制单人
        Long splitSaleId = pdList.stream().map(WmsInvoiceProduct::getSaleId).filter(Objects::nonNull).findFirst().orElse(null);
        Long splitAllocatedUserId = null;
        if (splitSaleId != null) {
            splitAllocatedUserId = followerAllocationService.allocateSalesOrderMaker(
                    BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(),
                    splitSaleId, base.getOrgId(), base.getTenantId());
            if (splitAllocatedUserId != null) {
                newBase.setCreateBy(splitAllocatedUserId);
                SysUser user = sysUserQueryService.getById(splitAllocatedUserId);
                newBase.setCreateName(user.getRealName());
                log.info("拆单-销售分配规则分配制单人: userId={}, saleId={}", splitAllocatedUserId, splitSaleId);
            }
        }

        Long saleFollowerId = null;
        if (pdList.stream().map(WmsInvoiceProduct::getSaleId).distinct().toList().size() == 1) {
            saleFollowerId = followerOrderService.getSaleFollowerId(pdList.get(0).getSaleId(),
                    pdList.get(0).getSaleType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        }
        newBase.setFollowerId(saleFollowerId);
        newBase.setCreateTime(time);
        newBase.setIsFirst(false);
        newBase.setUpdateBy(CommonConstants.SYSTEM_BY);
        newBase.setUpdateTime(time);
        baseMapper.insert(newBase);

        // 发送待出运订单消息给分配到的制单人
        if (splitAllocatedUserId != null) {
            MessagePushParam messagePushParam = new MessagePushParam();
            messagePushParam.setToIds(Collections.singleton(splitAllocatedUserId));
            messagePushParam.setOrgId(base.getOrgId());
            messagePushParam.setTenantId(base.getTenantId());
            MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{newBase.getBillCode()});
            messagePushParam.setBodyParam(bodyParam);
            messagePushParam.setMessageJumpParamVos(
                    messagePushParam.addMessageJump(newBase.getInvoiceId(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET, newBase.getBillCode(), splitAllocatedUserId));
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.PENDING_INVOICE_MSG, messagePushParam);
        }
        // 运输方案
        updateOrderTransPlan(base.getInvoiceId(), newBase);
        // 产品信息
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<WmsInvoiceProductSku> insertInvoiceProductSkuList = Lists.newArrayList();
        for (WmsInvoiceProduct pd : pdList) {
            pd.setInvoiceProductId(IdWorker.getId());
            pd.setInvoiceId(newBase.getInvoiceId());
            pd.setSourceInvoiceId(newBase.getInvoiceId());
            BigDecimal amount = BigDecimal.ZERO;
            pd.setAmount(settingAmountFormat(amount));
            totalAmount = totalAmount.add(pd.getAmount());

            for (WmsInvoiceProductSku wmsInvoiceProductSku : pd.getSkuList()) {
                wmsInvoiceProductSku.setInvoiceProductSkuId(IdWorker.getId());
                wmsInvoiceProductSku.setInvoiceProductId(pd.getInvoiceProductId());
            }
            insertInvoiceProductSkuList.addAll(pd.getSkuList());
        }
        // 设置货值总金额
        newBase.setAmount(totalAmount);
        baseMapper.updateById(newBase);
        wmsInvoiceProductService.saveBatch(pdList);

        // 新增产品sku信息（拆单模型允许spu行暂无sku）
        if (CollUtil.isNotEmpty(insertInvoiceProductSkuList)) {
            wmsInvoiceProductSkuService.saveBatch(insertInvoiceProductSkuList);
        }

        // 生成订单溯源记录(此处溯源影响到库存发货出库溯源,请勿随意改动)
        Long sourceOrderId = base.getSourceOrderId();
        if (Objects.isNull(sourceOrderId)) {
            sourceOrderId = base.getSaleId();
        }
        orderTraceService.insert(BizSourceBillTypeEnum.WMS_INVOICE_SHEET, newBase.getInvoiceId(),
                newBase.getBillCode(), sourceOrderId);
        wmsOrderRemarkService.orderSaveAddRemark(newBase.getInvoiceId(), newBase.getBillCode(), null);
    }

    /**
     * 查询列表的产品信息
     *
     * @param invoiceId 出运计划单ID
     * @return 产品列表
     */
    public BaseResult<Page<WmsInvoiceProduct>> queryProducts(Long invoiceId, PageVO pageVO) {
        WmsInvoiceBase invoiceBase = baseMapper.selectById(invoiceId);
        if (invoiceBase == null) {
            return BaseResult.ofSuccess(new Page<>());
        }

        // 是否过滤掉无发货数量的产品
        boolean filterSendEmptyNum = true;
        List<Integer> statusList = Arrays.asList(BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.CANCELLED.getValue());
        if (statusList.contains(invoiceBase.getBillStatus())) {
            filterSendEmptyNum = false;
        }
        Page<WmsInvoiceProduct> pageResult = wmsInvoiceProductService.pageByOrderId(invoiceId, pageVO, filterSendEmptyNum);
        List<WmsInvoiceProduct> pdList = pageResult.getRecords();
        if (CollUtil.isEmpty(pdList)) {
            return BaseResult.ofSuccess(pageResult);
        }
        List<WmsInvoiceProduct> productList = wmsInvoiceProductService.queryByOrderIdForView(invoiceId);
        // 设置sku信息
        wmsInvoiceProductService.handlerSkuInfo(productList, filterSendEmptyNum);
        // 备货数量口径：提交时落库计划发货数量快照；仅未完成单据实时统计，
        // 执行中/已完成等后续状态直接读持久化字段，不再重复远程计算
        if (BizOrderStatusEnum.UN_COMPLETED.getValue().equals(invoiceBase.getBillStatus())) {
            setPdCount(filterProductsWithSku(productList), invoiceBase);
        }

        List<Long> invoiceProductIdList = pdList.stream().map(WmsInvoiceProduct::getInvoiceProductId).toList();
        List<WmsInvoiceProduct> result = productList.stream().filter(product -> invoiceProductIdList.contains(product.getInvoiceProductId())).toList();
        pageResult.setRecords(convertPdList(invoiceBase, result));
        return BaseResult.ofSuccess(pageResult);
    }

    /**
     * 获取出运计划单所有产品信息
     *
     * @param invoiceId 出运计划单id
     * @return 产品列表
     */
    public BaseResult<List<WmsInvoiceProduct>> queryProductsAll(Long invoiceId) {
        return queryProductsAll(invoiceId, true);
    }

    /**
     * 获取出运计划单所有产品信息（打印专用，不调用 WMS 实时承诺校验）
     *
     * @param invoiceId 出运计划单id
     * @return 产品列表
     */
    public BaseResult<List<WmsInvoiceProduct>> queryProductsAllForPrint(Long invoiceId) {
        return queryProductsAll(invoiceId, false);
    }

    /**
     * 获取出运计划单所有产品信息内部实现
     *
     * @param invoiceId              出运计划单id
     * @param withRealtimeCommitment 未完成单据是否实时调用 WMS 承诺汇总校验
     * @return 产品列表
     */
    private BaseResult<List<WmsInvoiceProduct>> queryProductsAll(Long invoiceId, boolean withRealtimeCommitment) {
        WmsInvoiceBase base = this.baseMapper.selectById(invoiceId);
        if (base == null) {
            return BaseResult.ofSuccess(Lists.newArrayList());
        }
        // 是否过滤掉无发货数量的产品
        boolean filterSendEmptyNum = true;
        List<Integer> statusList = Arrays.asList(BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.CANCELLED.getValue());
        if (statusList.contains(base.getBillStatus())) {
            filterSendEmptyNum = false;
        }
        List<WmsInvoiceProduct> pdList = wmsInvoiceProductService.listByOrderId(invoiceId, filterSendEmptyNum);
        if (CollUtil.isEmpty(pdList)) {
            return BaseResult.ofSuccess(Lists.newArrayList());
        }
        List<WmsInvoiceProduct> productList = wmsInvoiceProductService.queryByOrderIdForView(invoiceId);
        // 备货数量口径：提交时落库计划发货数量快照；仅未完成单据实时统计，
        // 执行中/已完成等后续状态直接读持久化字段，不再重复远程计算
        if (withRealtimeCommitment && BizOrderStatusEnum.UN_COMPLETED.getValue().equals(base.getBillStatus())) {
            setPdCount(filterProductsWithSku(productList), base);
        }

        // 设置备货数量
        List<Long> invoiceProductIdList = pdList.stream().map(WmsInvoiceProduct::getInvoiceProductId).toList();
        List<WmsInvoiceProduct> result = productList.stream().filter(product -> invoiceProductIdList.contains(product.getInvoiceProductId())).toList();
        return BaseResult.ofSuccess(convertPdList(base, result));
    }

    /**
     * 只保留有SKU明细的产品行。拆单产生的纯产品行尚无SKU数量，跳过库存占用查询，避免发送空查询条件。
     */
    private List<WmsInvoiceProduct> filterProductsWithSku(List<WmsInvoiceProduct> pdList) {
        return pdList.stream().filter(pd -> CollUtil.isNotEmpty(pd.getSkuList())).toList();
    }

    /**
     * h
     * 给产品设置备货数量
     * 在发货单提交时,会将上游单据的冻结库存绑定至当前发货单,审核驳回时会解绑冻结库存
     * 此时存在2种情况：
     * 发货单未提交或被驳回,此时查询的备货数量应为上游单据的冻结库存 withNoUsed=true
     * 发货单已提交或审核通过,查询的备货数量应为发货单已绑定的冻结库存 withNoUsed=false
     *
     * @param pdList  产品信息
     */
    public void setPdCount(List<WmsInvoiceProduct> pdList, WmsInvoiceBase base) {
        Map<Long, List<WmsInvoiceProduct>> pdMap = filterProductsWithSku(pdList).stream()
                .collect(Collectors.groupingBy(WmsInvoiceProduct::getSourceInvoiceId));
        Map<Long, WmsInvoiceBase> sourceBaseMap = loadInvoiceBases(pdMap.keySet(), base);
        for (Map.Entry<Long, List<WmsInvoiceProduct>> entry : pdMap.entrySet()) {
            List<WmsInvoiceProduct> pds = entry.getValue();

            WmsInvoiceBase sourceBase = sourceBaseMap.get(entry.getKey());
            if (sourceBase == null) {
                throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, entry.getKey());
            }
            // 源单行映射每组只查一次并向下传递，避免 SKU 循环内重复查询源单产品并触发库存远程调用
            Map<Long, Long> sourceLines = sourceProductByPd(sourceBase);
            Map<String, InventoryCommitmentSummaryRespDto> commitmentMap = queryCommitmentSummary(sourceBase, pds, sourceLines);
            Map<String, WmsInvoiceShipmentSummary> shipmentMap = queryShipmentSummary(sourceBase);
            for (WmsInvoiceProduct pd : pds) {
                for (WmsInvoiceProductSku sku : pd.getSkuList()) {
                    applyCommitmentToSku(pd, sku, sourceLines, commitmentMap, shipmentMap);
                }
            }
        }
    }

    private Map<Long, WmsInvoiceBase> loadInvoiceBases(Collection<Long> sourceInvoiceIds, WmsInvoiceBase fallback) {
        List<Long> ids = sourceInvoiceIds.stream().filter(Objects::nonNull).distinct().toList();
        Map<Long, WmsInvoiceBase> result = new HashMap<>();
        if (CollUtil.isNotEmpty(ids)) {
            result.putAll(baseMapper.selectBatchIds(ids).stream()
                    .collect(Collectors.toMap(WmsInvoiceBase::getInvoiceId, Function.identity())));
        }
        if (fallback != null && fallback.getInvoiceId() != null) {
            result.putIfAbsent(fallback.getInvoiceId(), fallback);
        }
        // 仅要求每个源出运计划单ID都能命中（库中查到或由fallback兜底）；fallback自身ID可能不在ids内
        // （如合并发货mergeProduct逐单设置备货数量时，fallback固定取第一张子单），不能按数量相等校验
        List<Long> missingIds = ids.stream().filter(id -> !result.containsKey(id)).toList();
        if (CollUtil.isNotEmpty(missingIds)) {
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, missingIds);
        }
        return result;
    }

    /**
     * 将 WMS 精确备货桶汇总到 ERP SKU，并保留历史数量分配规则。
     *
     * @param product        出运计划单产品信息
     * @param sku            出运计划单产品SKU信息
     * @param sourceLines    源单 SPU 产品 ID 到源单产品行 ID 的映射（调用方查询一次后传入，避免循环内重复查询）
     * @param commitmentMap  精确备货桶承诺汇总
     * @param shipmentMap    生效出运计划发货汇总
     */
    private void applyCommitmentToSku(WmsInvoiceProduct product,
                                      WmsInvoiceProductSku sku,
                                      Map<Long, Long> sourceLines,
                                      Map<String, InventoryCommitmentSummaryRespDto> commitmentMap,
                                      Map<String, WmsInvoiceShipmentSummary> shipmentMap) {
        sku.setSkuFreezeCount(BigDecimal.ZERO);
        sku.setSkuFreezeNonDirectDeliveryNum(BigDecimal.ZERO);
        sku.setSkuFreezeDirectDeliveryNum(BigDecimal.ZERO);
        String keyPrefix = sourceLineKey(sourceLines, product, sku);
        BigDecimal direct = BigDecimal.ZERO;
        BigDecimal nonDirect = BigDecimal.ZERO;
        for (Integer stockUpType : exactStockUpTypes(sku.getStockUp())) {
            for (Integer warehouseType : warehouseTypes(stockUpType)) {
                InventoryCommitmentSummaryRespDto summary = commitmentMap.get(
                        keyPrefix + ":" + stockUpType + ":" + warehouseType);
                if (summary == null) {
                    continue;
                }
                if (warehouseType.equals(WarehouseTypeEnum.FACTORY_DIRECT.getValue())) {
                    direct = direct.add(nullToZero(summary.getCurrentOccupiedQty()));
                } else {
                    nonDirect = nonDirect.add(nullToZero(summary.getCurrentOccupiedQty()));
                }
            }
        }
        String stockUpKey = product.getPdId() + ":" + sku.getSkuPdId() + ":"
                + (sku.getStockUp() == null ? BizPdStockUpEnum.REPERTORY.getStockUp() : sku.getStockUp());
        WmsInvoiceShipmentSummary shipment = shipmentMap.get(stockUpKey);
        BigDecimal sentDirect = shipment == null ? BigDecimal.ZERO : nullToZero(shipment.getDirectQty());
        BigDecimal sentNonDirect = shipment == null ? BigDecimal.ZERO : nullToZero(shipment.getNonDirectQty());
        if (sentDirect.signum() == 0 && sentNonDirect.signum() == 0 && shipment != null) {
            sentNonDirect = nullToZero(shipment.getPlannedQty());
        }
        sku.setSkuSentCount(sentDirect.add(sentNonDirect));
        sku.setSkuFreezeDirectDeliveryNum(direct.subtract(sentDirect).max(BigDecimal.ZERO));
        sku.setSkuFreezeNonDirectDeliveryNum(nonDirect.subtract(sentNonDirect).max(BigDecimal.ZERO));
        sku.setSkuFreezeCount(sku.getSkuFreezeDirectDeliveryNum().add(sku.getSkuFreezeNonDirectDeliveryNum()));
    }

    /**
     * 对历史未拆分直发/非直发数量的 SKU 做兼容分配。
     */
    private void applyHistoricalShipmentSplit(WmsInvoiceProductSku sku) {
        if (Objects.isNull(sku.getSkuPlannedShipmentCount())
                || !NumberUtil.equals(sku.getDirectDeliveryNum(), BigDecimal.ZERO)
                || !NumberUtil.equals(sku.getNonDirectDeliveryNum(), BigDecimal.ZERO)) {
            return;
        }
        BigDecimal planned = sku.getSkuPlannedShipmentCount();
        BigDecimal direct = sku.getSkuFreezeDirectDeliveryNum();
        if (NumberUtil.isLess(planned, direct)) {
            BigDecimal nonDirect = min(planned, sku.getSkuFreezeNonDirectDeliveryNum());
            sku.setNonDirectDeliveryNum(nonDirect);
            sku.setDirectDeliveryNum(planned.subtract(nonDirect));
            return;
        }
        direct = min(planned, direct);
        sku.setDirectDeliveryNum(direct);
        sku.setNonDirectDeliveryNum(planned.subtract(direct));
    }

    private BigDecimal min(BigDecimal first, BigDecimal second) {
        return first.compareTo(second) < 0 ? first : second;
    }

    /**
     * 查询未完成出运计划当前精确备货桶的实时数量。
     *
     * @param base         源单所在的出运计划单基本信息
     * @param products     出运计划单产品信息
     * @param sourceLines  源单 SPU 产品 ID 到源单产品行 ID 的映射（调用方查询一次后传入，避免循环内重复查询）
     * @return 按请求键组织的承诺汇总
     */
    private Map<String, InventoryCommitmentSummaryRespDto> queryCommitmentSummary(
            WmsInvoiceBase base, List<WmsInvoiceProduct> products, Map<Long, Long> sourceLines) {
        List<InventoryCommitmentSummaryQueryItemDto> items = new ArrayList<>();
        ReservationBillInfoDto bill = reservationBill(base);
        for (WmsInvoiceProduct product : products) {
            Long sourceLineId = sourceLines.get(product.getPdId());
            if (sourceLineId == null) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN,
                        base.getBillCode(), product.getPdId());
            }
            for (WmsInvoiceProductSku sku : product.getSkuList()) {
                addCommitmentItems(base, bill, product, sku, sourceLineId, items);
            }
        }
        InventoryCommitmentSummaryBatchQueryReqDto request = new InventoryCommitmentSummaryBatchQueryReqDto();
        request.setOrgId(base.getOrgId());
        request.setItems(items);
        List<InventoryCommitmentSummaryRespDto> responses = wmsInvRemoteQueryService
                .inventoryCommitmentSummaryBatchQuery(request);
        if (responses.size() != items.size() || responses.stream().anyMatch(response -> response == null
                || response.getRequestKey() == null || !Objects.equals(response.getDataStatus(), "NORMAL"))) {
            // 44602 诊断：打印请求键与远端返回的状态明细，定位 items/responses 不匹配或 INCONSISTENT 的桶
            String detail = responses.stream()
                    .map(response -> "承诺桶[" + response.getRequestKey() + "]状态=" + response.getDataStatus()
                            + " 占用=" + nullToZero(response.getReservationQty())
                            + " 归属=" + nullToZero(response.getOwnershipQty())
                            + " 净出库=" + nullToZero(response.getNetOutboundQty())
                            + (Objects.equals(response.getDataStatus(), "INCONSISTENT")
                            ? " 差值=" + nullToZero(response.getOwnershipQty())
                            .subtract(nullToZero(response.getNetOutboundQty()))
                            .subtract(nullToZero(response.getReservationQty()))
                            : ""))
                    .collect(Collectors.joining("; "));
            log.warn("出运计划承诺汇总校验失败，invoiceId={}，items={}，responses={}，detail={}",
                    base.getInvoiceId(), items.size(), responses.size(), detail);
            // 将数量不一致的明细放入响应args，便于定位具体销售产品、SKU及备货方式。
            throw new ServiceException(WmsErrorCode.WMS_COMMITMENT_SUMMARY_INVALID, detail);
        }
        return responses.stream().collect(Collectors.toMap(InventoryCommitmentSummaryRespDto::getRequestKey,
                Function.identity(), (left, right) -> {
                    throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, left.getRequestKey());
                }));
    }

    /**
     * 判断同一SKU是否还有未被有效出运计划安排的库存数量。
     * 采购、生产、委外库存的未出库数量＝本销售归属数量－净出库数量；库存备货的未出库数量取当前占用量。
     * 再扣除已计划发货但尚未出库的数量（已计划发货量减净出库量，最低为0），仍有剩余才按超量入库或超量占用拆出新单。不能再扣全部已计划量，否则已出库数量会被重复扣减。
     * 例如DO-261008-012，归属60、净出库45、已计划51，尚未安排数量为（60－45）－（51－45）＝9（TX-194）。
     * 净出库为0时，仍扣除全部已计划量，避免把本单发货需要的库存误判为多余库存，生成应发、计划及备货量均为0的空单。
     *
     * @param product         出运计划单产品信息
     * @param sku             出运计划单产品SKU信息
     * @param sourceLines     源单 SPU 产品 ID 到源单产品行 ID 的映射（调用方查询一次后传入，避免循环内重复查询）
     * @param commitmentMap   按销售产品、SKU、品级及备货方式汇总的库存占用及归属数量
     * @param plannedQuantity 全部生效出运计划单已计划发货数量(含当前审批单据)
     * @return 尚有未被有效出运计划安排的库存数量时返回true
     */
    private boolean hasSurplusCommitment(WmsInvoiceProduct product,
                                         WmsInvoiceProductSku sku,
                                         Map<Long, Long> sourceLines,
                                         Map<String, InventoryCommitmentSummaryRespDto> commitmentMap,
                                         BigDecimal plannedQuantity) {
        String keyPrefix = sourceLineKey(sourceLines, product, sku);
        // 按销售产品、SKU、品级及备货方式汇总尚未出库的库存占用或归属数量，以及净出库数量。
        BigDecimal unfulfilled = BigDecimal.ZERO;
        BigDecimal netOutbound = BigDecimal.ZERO;
        for (Integer stockUpType : exactStockUpTypes(sku.getStockUp())) {
            for (Integer warehouseType : warehouseTypes(stockUpType)) {
                InventoryCommitmentSummaryRespDto summary = commitmentMap.get(
                        keyPrefix + ":" + stockUpType + ":" + warehouseType);
                if (summary != null) {
                    unfulfilled = unfulfilled.add(unfulfilledCommitment(summary, stockUpType));
                    netOutbound = netOutbound.add(nullToZero(summary.getNetOutboundQty()));
                }
            }
        }
        // 尚未出库数量已扣除净出库量，因此只再扣已计划但未出库的数量，避免重复扣除。
        BigDecimal pendingPlanned = nullToZero(plannedQuantity).subtract(netOutbound).max(BigDecimal.ZERO);
        return unfulfilled.subtract(pendingPlanned).signum() > 0;
    }

    private BigDecimal unfulfilledCommitment(InventoryCommitmentSummaryRespDto summary, Integer stockUpType) {
        if (Objects.equals(stockUpType, BizPdStockUpEnum.REPERTORY.getStockUp())) {
            return nullToZero(summary.getReservationQty());
        }
        return nullToZero(summary.getOwnershipQty())
                .subtract(nullToZero(summary.getNetOutboundQty()))
                .max(BigDecimal.ZERO);
    }

    private Map<String, WmsInvoiceShipmentSummary> queryShipmentSummary(WmsInvoiceBase base) {
        return shipmentSummaryMap(wmsInvoiceProductMapper.queryOtherEffectiveSourceShipmentSummary(
                        base.getSourceOrderType(),
                        base.getSourceOrderId(), base.getInvoiceId()).stream()
                .toList());
    }

    private Map<String, WmsInvoiceShipmentSummary> queryAllEffectiveShipmentSummary(WmsInvoiceBase base) {
        return shipmentSummaryMap(wmsInvoiceProductMapper.queryAllEffectiveSourceShipmentSummary(
                base.getSourceOrderType(), base.getSourceOrderId()));
    }

    /**
     * 同源有效出运计划单已分派到SKU行的订单量合计（按SPU）。
     * <p>
     * SKU行按 SKU+精确备货桶 去重后取单桶订单量再求和：拆单时SKU行被原单保留、新单复制，
     * 直接对行求和会把同一份分派重复累计，导致审批拆单误判"还有未提交的SKU"而拆出无SKU的空出运计划单。
     */
    private Map<Long, BigDecimal> querySourceAssignedSkuTotal(WmsInvoiceBase base) {
        return wmsInvoiceProductMapper.queryAllSourceAssignedSkuTotal(
                base.getSourceOrderType(), base.getSourceOrderId()).stream()
                .collect(Collectors.toMap(WmsInvoiceSpuAssignedTotal::getPdId,
                        summary -> nullToZero(summary.getAssignedQty()), (left, right) -> left));
    }

    private Map<String, WmsInvoiceShipmentSummary> shipmentSummaryMap(
            List<WmsInvoiceShipmentSummary> summaries) {
        return summaries.stream()
                .collect(Collectors.toMap(summary -> summary.getPdId() + ":" + summary.getSkuPdId() + ":"
                        + summary.getStockUpType(), Function.identity(), (left, right) -> {
                    left.setDirectQty(nullToZero(left.getDirectQty()).add(nullToZero(right.getDirectQty())));
                    left.setNonDirectQty(nullToZero(left.getNonDirectQty()).add(nullToZero(right.getNonDirectQty())));
                    left.setPlannedQty(nullToZero(left.getPlannedQty()).add(nullToZero(right.getPlannedQty())));
                    left.setCarriedQty(nullToZero(left.getCarriedQty()).add(nullToZero(right.getCarriedQty())));
                    left.setCarriedNormalQty(nullToZero(left.getCarriedNormalQty()).add(nullToZero(right.getCarriedNormalQty())));
                    left.setCarriedGiveawayQty(nullToZero(left.getCarriedGiveawayQty()).add(nullToZero(right.getCarriedGiveawayQty())));
                    return left;
                }));
    }

    private String shipmentKey(WmsInvoiceProduct product, WmsInvoiceProductSku sku) {
        return product.getPdId() + ":" + sku.getSkuPdId() + ":"
                + (sku.getStockUp() == null ? BizPdStockUpEnum.REPERTORY.getStockUp() : sku.getStockUp());
    }

    /**
     * 已承载数量：执行中已审批单按本单已发（标品+赠品）承载，已完成单按实际出库承载，历史空出库回退计划口径。
     */
    private BigDecimal shipmentCarriedQuantity(WmsInvoiceShipmentSummary shipment) {
        if (shipment == null) {
            return BigDecimal.ZERO;
        }
        return nullToZero(shipment.getCarriedQty());
    }

    /** 校验至少一条 SKU 的本次发货数量大于 0，返回实际发货产品，原产品列表保留纯 SPU 行。 */
    private List<WmsInvoiceProduct> requirePlannedShipmentProducts(List<WmsInvoiceProduct> products) {
        List<WmsInvoiceProduct> shipmentProducts = CollUtil.emptyIfNull(products).stream()
                .filter(product -> CollUtil.emptyIfNull(product.getSkuList()).stream()
                        .anyMatch(sku -> Objects.nonNull(sku.getSkuPlannedShipmentCount())
                                && sku.getSkuPlannedShipmentCount().signum() > 0))
                .toList();
        if (CollUtil.isEmpty(shipmentProducts)) {
            throw new ServiceException(WmsErrorCode.E44337);
        }
        return shipmentProducts;
    }

    private void validatePlannedShipment(List<WmsInvoiceProduct> products, WmsInvoiceBase base) {
        for (WmsInvoiceProduct product : products) {
            for (WmsInvoiceProductSku sku : product.getSkuList()) {
                BigDecimal planned = nullToZero(sku.getSkuPlannedShipmentCount());
                BigDecimal direct = nullToZero(sku.getDirectDeliveryNum());
                BigDecimal nonDirect = nullToZero(sku.getNonDirectDeliveryNum());
                if (planned.compareTo(direct.add(nonDirect)) != 0
                        || direct.compareTo(nullToZero(sku.getSkuFreezeDirectDeliveryNum())) > 0
                        || nonDirect.compareTo(nullToZero(sku.getSkuFreezeNonDirectDeliveryNum())) > 0
                        || planned.compareTo(nullToZero(sku.getSkuFreezeCount())) > 0) {
                    throw new ServiceException(WmsErrorCode.WMS_LINE_QUANTITY_MISMATCH,
                            base.getBillCode(), sku.getSkuPdId(), planned, direct.add(nonDirect));
                }
            }
        }
    }

    /**
     * 提交定格备货数量：冻结数=计划发货数量，冻结直发/非直发数=计划发货的直发/非直发拆分。
     *
     * <p>校验使用 setPdCount 的实时承诺统计，落库使用本方法复制的定格值——执行中/已完成
     * 出运计划单的备货数量直接读本次落库快照，不再实时重算；未完成单据（新单、驳回单、
     * 拆出单）的产品查询仍实时统计剩余占用。</p>
     *
     * @param products 提交的产品信息
     */
    private void finalizePlannedFreeze(List<WmsInvoiceProduct> products) {
        for (WmsInvoiceProduct product : products) {
            for (WmsInvoiceProductSku sku : product.getSkuList()) {
                sku.setSkuFreezeCount(nullToZero(sku.getSkuPlannedShipmentCount()));
                sku.setSkuFreezeDirectDeliveryNum(nullToZero(sku.getDirectDeliveryNum()));
                sku.setSkuFreezeNonDirectDeliveryNum(nullToZero(sku.getNonDirectDeliveryNum()));
            }
        }
    }

    private void addCommitmentItems(WmsInvoiceBase base, ReservationBillInfoDto bill,
                                    WmsInvoiceProduct product, WmsInvoiceProductSku sku,
                                    Long sourceLineId,
                                    List<InventoryCommitmentSummaryQueryItemDto> items) {
        for (Integer stockUpType : exactStockUpTypes(sku.getStockUp())) {
            ReservationBillProductInfoDto billProduct = reservationBillProduct(sourceLineId, sku, stockUpType);
            for (Integer warehouseType : warehouseTypes(stockUpType)) {
                InventoryCommitmentSummaryQueryItemDto item = new InventoryCommitmentSummaryQueryItemDto();
                item.setRequestKey(sourceLineId + ":" + sku.getSkuPdId() + ":" + stockUpType + ":" + warehouseType);
                item.setReservationBill(bill);
                item.setReservationBillProduct(billProduct);
                item.setPdId(product.getPdId());
                item.setSkuPdId(sku.getSkuPdId());
                item.setStockUpType(stockUpType);
                item.setWarehouseType(warehouseType);
                items.add(item);
            }
        }
    }

    /**
     * 拼接源单行承诺汇总的请求键前缀。
     *
     * @param sourceLines 源单 SPU 产品 ID 到源单产品行 ID 的映射
     * @param product     出运计划单产品信息
     * @param sku         出运计划单产品SKU信息
     * @return 源单行 ID 与 SKU 产品 ID 组成的键前缀
     */
    private String sourceLineKey(Map<Long, Long> sourceLines, WmsInvoiceProduct product, WmsInvoiceProductSku sku) {
        return sourceLines.get(product.getPdId()) + ":" + sku.getSkuPdId();
    }

    private ReservationBillInfoDto reservationBill(WmsInvoiceBase base) {
        // 委托支撑类构建：占用四元组外随带源头单据（售后链路穿透源销售订单），供 WMS 流水源头落库
        return allocationSupport.reservationBill(base);
    }

    private ReservationBillProductInfoDto reservationBillProduct(Long sourceLineId,
                                                                 WmsInvoiceProductSku sku,
                                                                 Integer stockUpType) {
        ReservationBillProductInfoDto product = new ReservationBillProductInfoDto();
        product.setReservationBillPdId(sourceLineId);
        product.setLineKey(sourceLineId + ":" + sku.getSkuPdId() + ":" + stockUpType);
        return product;
    }

    private List<Integer> exactStockUpTypes(Integer stockUp) {
        if (Objects.equals(stockUp, 3)) {
            return List.of(0, 1);
        }
        if (Objects.equals(stockUp, 4)) {
            return List.of(0, 2);
        }
        if (Objects.equals(stockUp, 6)) {
            return List.of(0, 5);
        }
        return List.of(stockUp == null ? 0 : stockUp);
    }

    private List<Integer> warehouseTypes(Integer stockUpType) {
        return stockUpType == 0 ? List.of(WarehouseTypeEnum.STANDARD.getValue())
                : List.of(WarehouseTypeEnum.STANDARD.getValue(), WarehouseTypeEnum.FACTORY_DIRECT.getValue());
    }

    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /**
     * 查询详情
     *
     * @param invoiceId 出运计划单ID
     * @return 详情
     */
    public BaseResult<WmsInvoiceDetailResp> queryDetail(Long invoiceId) {
        // 基本信息
        WmsInvoiceBase base = baseMapper.queryDetail(invoiceId);
        if (Objects.isNull(base) || !Objects.equals(base.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        if (Objects.equals(base.getInvoiceType(), BizOrderRelateTypeEnum.NORMAL.getValue())) {
            setDeliveryDate(base);
        }
        WmsInvoiceDetailResp detail = packageDetail(base, null);

        // 唛头信息
        List<BizExportMarkVo> markList = getMarkList(base);
        detail.setMarkList(markList);

        // 运输方案
        detail.setTransPlanCard(getTransPlan(base));
        return BaseResult.ofSuccess(detail);
    }

    /**
     * 查询唛头信息
     *
     * @param base 基本信息
     * @return 唛头信息
     */
    private List<BizExportMarkVo> getMarkList(WmsInvoiceBase base) {
        List<BizExportMarkVo> markList = new ArrayList<>();
        if (Objects.equals(BizOrderRelateTypeEnum.NORMAL.getValue(), base.getInvoiceType())) {
            BizExportMarkVo mark;
            if (ObjectUtil.equals(base.getSaleType(), BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue())) {
                BizGiveawayOrderBase orderBase = giveawayOrderBaseService.getById(base.getSaleId());
                List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjId(base.getSaleId());
                mark = giveawayOrderBaseService.
                        getGiveawayMarks(orderBase.getOrderId(), files, orderBase.getSaleOrderId());
            } else {
                mark = bizExportOrderBaseService.getMarkById(base.getSaleId());
            }
            if (Objects.nonNull(mark)) {
                markList.add(mark);
            }
        } else {
            for (WmsInvoiceBase b : base.getChildren()) {
                BizExportMarkVo mark;
                if (ObjectUtil.equals(b.getSaleType(), BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue())) {
                    BizGiveawayOrderBase orderBase = giveawayOrderBaseService.getById(b.getSaleId());
                    List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjId(b.getSaleId());
                    mark = giveawayOrderBaseService.
                            getGiveawayMarks(orderBase.getOrderId(), files, orderBase.getSaleOrderId());
                } else {
                    mark = bizExportOrderBaseService.getMarkById(b.getSaleId());
                }
                if (Objects.nonNull(mark)) {
                    markList.add(mark);
                }
            }
        }
        markList = markList.stream().filter(m ->
                CharSequenceUtil.isNotBlank(m.getSideMarkDescription())
                        || CharSequenceUtil.isNotBlank(m.getFrontMarkDescription())
        ).toList();
        return markList;
    }

    /**
     * 打包详情对象
     *
     * @param base   基本信息
     * @param pdList 产品信息
     * @return 详情对象
     */
    private WmsInvoiceDetailResp packageDetail(WmsInvoiceBase base, List<WmsInvoiceProduct> pdList) {
        Locale locale = UserLocaleContextHolder.getLocale();
        WmsInvoiceDetailResp detail = new WmsInvoiceDetailResp();
        WmsInvoiceDetailBaseResp baseResp = BeanUtil.copyProperties(base, WmsInvoiceDetailBaseResp.class);
        baseResp.setFollowerId(base.getFollowerId());
        baseResp.setFollowerName(base.getFollowerName());
        baseResp.setSaleTypeName(i18nConverter.convertConstant(baseResp.getSaleType(), locale));
        if (Objects.nonNull(base.getCurrencyId())) {
            MBaseData data = baseDataService.selectOneById(base.getCurrencyId());
            baseResp.setCurrencySymbol(Objects.nonNull(data) ? data.getCurrencySymbol() : "");
        }
        Long deliveryDate = base.getDeliveryDate();
        Date saleDeliveryDate = null;
        List<Long> childIdList = new ArrayList<>();
        if (CollUtil.isNotEmpty(base.getChildren())) {
            Set<String> saleCodeList = new HashSet<>();
            Set<String> sourceOrderCodeList = new HashSet<>();
            Set<Long> sourceCreateIdList = new HashSet<>();
            Set<String> sourceCreateNameList = new HashSet<>();
            for (WmsInvoiceBase c : base.getChildren()) {
                saleCodeList.add(c.getSaleCode());
                sourceOrderCodeList.add(c.getSourceOrderCode());
                if (!sourceCreateIdList.contains(c.getSourceCreateBy())) {
                    sourceCreateNameList.add(c.getSourceCreateName());
                }
                sourceCreateIdList.add(c.getSourceCreateBy());
                setDeliveryDate(c);
                if (deliveryDate == null || (c.getDeliveryDate() != null && deliveryDate > c.getDeliveryDate())) {
                    deliveryDate = c.getDeliveryDate();
                }
                if (saleDeliveryDate == null
                        || (c.getSaleDeliveryDate() != null
                        && DateUtil.compare(saleDeliveryDate, c.getSaleDeliveryDate()) > 0)) {
                    saleDeliveryDate = c.getSaleDeliveryDate();
                }
                childIdList.add(c.getInvoiceId());
            }
            // 源单编号
            baseResp.setSaleCode(String.join(StringPool.COMMA, saleCodeList));
            // 源制单人
            baseResp.setSourceCreateName(String.join(StringPool.COMMA, sourceCreateNameList));
            // 源单单号
            baseResp.setSourceOrderCode(String.join(StringPool.COMMA, sourceOrderCodeList));
        }
        baseResp.setChildIdList(childIdList);
        baseResp.setDeliveryDate(deliveryDate);
        baseResp.setSaleDeliveryDate(saleDeliveryDate);
        detail.setBase(baseResp);
        if (CollUtil.isNotEmpty(pdList)) {
            detail.setPdList(convertPdList(base, pdList));
        }
        return detail;
    }

    /**
     * 设置运输方案
     *
     * @param base 出运计划单基本信息
     * @return #{@link BizOrderTransPlan}
     */
    private BizOrderTransPlanCard getTransPlan(WmsInvoiceBase base) {
        // 发货单自己有方案,取发货单的,合并单一定是自己的运输方案
        BizOrderTransPlanCard card = bizOrderTransPlanService.getTransPlanByBillId(base.getInvoiceId());
        if (Objects.nonNull(card)) {
            return card;
        }
        // 发货单没有的，已出运的取出库单的
        if (Objects.equals(base.getShipmentStatus(), WmsShipmentStatusEnum.IS_OUTBOUND.getStatus())) {
            List<WmsOrderTrace> orderTraces = orderTraceService.queryTrace(WmsOrderTraceDirectionEnum.BACKWARD.getValue(),
                    CollUtil.toList(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue()), base.getInvoiceId());
            if (CollUtil.isNotEmpty(orderTraces)) {
                BizOrderTransPlanCard outboundPlan = bizOrderTransPlanService.getTransPlanByBillId(orderTraces.get(0).getOrderId());
                if (Objects.nonNull(outboundPlan)) {
                    return outboundPlan;
                }
            }
            // 没有出库单的，取工厂发货单
        }
        //都没有，取销售订单
        return bizOrderTransPlanService.getTransPlanByBillId(base.getSaleId());
    }

    /**
     * 合并发货校验
     *
     * @param billIdList 多个需要合并的出运计划单
     * @return 是否可以合并
     */
    @CancelOrderOperateCheck(objClass = WmsInvoiceBase.class, ids = "#billIdList", statusColumn = "bill_status")
    public List<WmsInvoiceBase> mergeCheck(List<Long> billIdList) {
        // 查询发货单
        List<WmsInvoiceBase> childList = mergeValid(billIdList);
        // 类型校验
        Integer sourceOrderType = orderTypeValid(childList);
        //付款方式校验
        payTypeValid(childList, sourceOrderType);
        return childList;
    }

    /**
     * 合并发货
     *
     * @param billIdList 发货单ID集合
     * @return 合并结果
     */
    @CancelOrderOperateCheck(objClass = WmsInvoiceBase.class, ids = "#billIdList", statusColumn = "bill_status")
    public WmsInvoiceDetailResp merge(List<Long> billIdList) {
        List<WmsInvoiceBase> childList = mergeCheck(billIdList);
        // 类型校验
        Integer sourceOrderType = orderTypeValid(childList);
        // 交货日期
        Long deliveryDate = childList.get(0).getDeliveryDate();
        // 交货日期
        Date saleDeliveryDate = null;
        // 货值总金额
        BigDecimal amount = BigDecimal.ZERO;
        // 运输方案
        List<BizOrderTransPlanCard> transPlanCardSelections = new ArrayList<>();
        List<Long> childIdList = new ArrayList<>();
        for (WmsInvoiceBase base : childList) {
            // 合并出运计划单取交货日期最近的日期
            if (deliveryDate != null && base.getDeliveryDate() != null && base.getDeliveryDate() < deliveryDate) {
                deliveryDate = base.getDeliveryDate();
            }
            // 合并出运计划单销售订单交货日期取最大的日期
            if (saleDeliveryDate == null || (base.getSaleDeliveryDate() != null
                    && DateUtil.compare(saleDeliveryDate, base.getSaleDeliveryDate()) > 0)) {
                saleDeliveryDate = base.getSaleDeliveryDate();
            }
            amount = amount.add(Optional.ofNullable(base.getAmount()).orElse(BigDecimal.ZERO));
            BizOrderTransPlanCard card = getTransPlan(base);
            if (Objects.nonNull(card)) {
                card.getTransPlans().forEach(tp -> tp.setId(IdWorker.getId()));
                transPlanCardSelections.add(card);
            }
            childIdList.add(base.getInvoiceId());
        }
        // 合并发货单
        WmsInvoiceBase base = BeanUtil.copyProperties(childList.get(0), WmsInvoiceBase.class);
        base.setInvoiceId(null);
        base.setBillCode(StringUtils.EMPTY);
        base.setInvoiceType(BizOrderRelateTypeEnum.MERGE.getValue());
        base.setSaleId(null);
        base.setDeliveryDate(deliveryDate);
        base.setSaleDeliveryDate(saleDeliveryDate);
        base.setAmount(amount);
        base.setSaleType(sourceOrderType);
        // 合并发货单清空跟单员（需求4.2.6）
        base.setFollowerId(null);
        base.setChildren(childList);
        setDeliveryDate(base);
        WmsInvoiceConvert.initBase(base, getCode(IdWorker.getId(), StringUtils.EMPTY, base.getOrgId(), base.getTenantId()), false);
        // 合并产品信息
        List<WmsInvoiceProduct> pdList = new ArrayList<>();
        // 组装详情
        WmsInvoiceDetailResp detail = packageDetail(base, pdList);
        detail.getBase().setChildIdList(childIdList);
        // 唛头信息
        List<BizExportMarkVo> markList = getMarkList(base);
        detail.setMarkList(markList);
        // 运输方案
        if (transPlanCardSelections.size() == 1) {
            BizOrderTransPlanCard card = transPlanCardSelections.get(0);
            detail.setTransPlanCard(card);
        } else if (transPlanCardSelections.size() > 1) {
            detail.setTransPlanCardSelections(transPlanCardSelections);
        }
        return detail;
    }

    /**
     * 合并发货获取产品信息
     *
     * @param billIdList 发货单ID集合
     * @return 合并结果
     */
    @CancelOrderOperateCheck(objClass = WmsInvoiceBase.class, ids = "#billIdList", statusColumn = "bill_status")
    public List<WmsInvoiceProduct> mergeProduct(List<Long> billIdList) {
        List<WmsInvoiceBase> childList = mergeCheck(billIdList);
        // 合并发货单
        WmsInvoiceBase base = BeanUtil.copyProperties(childList.get(0), WmsInvoiceBase.class);
        WmsInvoiceConvert.initBase(base, getCode(IdWorker.getId(), StringUtils.EMPTY, base.getOrgId(), base.getTenantId()), false);
        // 合并产品信息
        List<WmsInvoiceProduct> allPdList = wmsInvoiceProductService.queryByOrderIds(billIdList);
        // 对产品信息按发货单id分组
        Map<Long, List<WmsInvoiceProduct>> billPdMap = allPdList.stream().collect(Collectors.groupingBy(WmsInvoiceProduct::getInvoiceId));

        List<WmsInvoiceProduct> pdList = new ArrayList<>();

        for (Map.Entry<Long, List<WmsInvoiceProduct>> entry : billPdMap.entrySet()) {
            Long ivId = entry.getKey();
            List<WmsInvoiceProduct> pds = entry.getValue();
            // 设置备货数量
            Long afterSalesOrderId = BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(base.getSourceOrderType()) ? base.getSourceOrderId() : null;
            setPdCount(pds, base);
            for (WmsInvoiceProduct pd : pds) {
                pd.setInvoiceProductId(null);
                pd.setInvoiceId(null);
                pd.setSourceInvoiceId(ivId);
                pdList.add(pd);
            }
        }
        return pdList;
    }

    private void payTypeValid(List<WmsInvoiceBase> baseList,
                              Integer sourceOrderType) {
        //  查询发货单源单的付款方式
        Set<Long> sourceIds = new HashSet<>();
        // 查询发货单的销售订单ID
        List<Long> saleIds = new ArrayList<>(baseList.stream().filter(b -> Objects.equals(b.getSaleType(),
                sourceOrderType)).map(WmsInvoiceBase::getSaleId).toList());
        if (CollUtil.isNotEmpty(saleIds)) {
            sourceIds.addAll(saleIds);
        }
        // 查询发货单的赠品单主单ID
        List<Long> giveIds = baseList.stream().filter(b -> Objects.equals(b.getSaleType(),
                BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue())).map(WmsInvoiceBase::getSaleId).toList();
        if (CollUtil.isNotEmpty(giveIds)) {
            List<BizGiveawayOrderBase> giveawayOrderBases = giveawayOrderBaseService.listByIds(giveIds);
            Set<Long> giveawaySaleIds = giveawayOrderBases.stream().map(BizGiveawayOrderBase::getSaleOrderId).collect(Collectors.toSet());
            sourceIds.addAll(giveawaySaleIds);
        }
        // 源单为空或者源单数量小于等于1，则无需校验
        if (CollUtil.isEmpty(sourceIds) || sourceIds.size() <= NumberConstants.ONE) {
            return;
        }
        // 内销订单
        if (Objects.equals(sourceOrderType, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            List<BizSaleOrderCollectionPlanSelRespVo> respVos = bizDomesticOrderBaseService.selectPayTypeBySaleIds(sourceIds);
            mergeValidPayType(respVos);
        }
        // 出口订单
        if (Objects.equals(sourceOrderType, BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            List<BizSaleOrderCollectionPlanSelRespVo> respVos = bizExportOrderBaseService.selectPayTypeBySaleIds(sourceIds);
            mergeValidPayType(respVos);
        }
    }

    private void mergeValidPayType(List<BizSaleOrderCollectionPlanSelRespVo> respVos) {
        //为空不校验
        if (CollUtil.isEmpty(respVos)) {
            return;
        }
        Map<Long, List<BizSaleOrderCollectionPlanSelRespVo>> respVoMap = respVos.stream()
                .collect(Collectors.groupingBy(BizSaleOrderCollectionPlanSelRespVo::getOrderId));
        Long lastId = null;
        // 循环校验
        for (Map.Entry<Long, List<BizSaleOrderCollectionPlanSelRespVo>> entry : respVoMap.entrySet()) {
            lastId = validPayTyper(respVoMap.get(lastId), entry.getValue(), entry.getKey());
        }
    }

    private Long validPayTyper(List<BizSaleOrderCollectionPlanSelRespVo> lastPlanSelRespVos,
                               List<BizSaleOrderCollectionPlanSelRespVo> currentPlanSelRespVos, Long key) {
        // 1.上单为空，直接返回当前单；
        if (CollUtil.isEmpty(lastPlanSelRespVos)) {
            return key;
        }
        // 2.上单不为空，当前单为空抛出异常；
        if (CollUtil.isEmpty(currentPlanSelRespVos)) {
            log.error("上单不为空，当前单为空，不能合并发货！");
            throw new ServiceException(WmsErrorCode.E44343);
        }
        if (lastPlanSelRespVos.size() != currentPlanSelRespVos.size()) {
            log.error("上单数量与当前单付款方式数量不一致,不能合并发货！");
            throw new ServiceException(WmsErrorCode.E44343);
        }
        // 循环校验上单与当前单的每一条付款方式
        for (BizSaleOrderCollectionPlanSelRespVo last : lastPlanSelRespVos) {
            BizSaleOrderCollectionPlanSelRespVo one = CollUtil.findOne(currentPlanSelRespVos, c -> BeanUtil.isCommonFieldsEqual(c, last, "orderId"));
            // 上单有的当前单中没有,不一致,抛出异常；
            if (Objects.isNull(one)) {
                log.error("上单有的当前单中没有,不一致,不能合并发货！");
                throw new ServiceException(WmsErrorCode.E44343);
            }
            // 上单有的当前单中也有,且一致,删除当前单中本条付款方式；
            currentPlanSelRespVos.remove(one);
        }
        // 遍历完之后当前单不为空,抛出异常；
        if (CollUtil.isNotEmpty(currentPlanSelRespVos)) {
            log.error("遍历完之后当前单不为空,说明当前单中含有上单没有的付款方式,不能合并发货！");
            throw new ServiceException(WmsErrorCode.E44343);
        }
        return key;
    }

    private Integer orderTypeValid(List<WmsInvoiceBase> baseList) {
        //订单类型判断：
        // 1.单据仅为内销或出口,则源单类型需一致；
        // 2.主单和赠品单可以合并发货,（前提赠品单没有修改客户信息,币别与主单相同）；
        // 3.其余单据可以和赠品单合并发货,前提是客户信息,币别相同（即可以不是赠品单的主单）；
        // 4.不同主单下的赠品单可f以合并发货,但是主单类型必须一致。
        // 5.如果包含源单为 售后服务单,则不允许合并
        long sourceAfterSalesOrderNum = baseList.stream()
                .filter(item -> BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(item.getSourceOrderType()))
                .count();
        if (sourceAfterSalesOrderNum > 0) {
            throw new ServiceException(WmsErrorCode.E44344);
        }

        List<Integer> saleTypeList = baseList.stream().map(WmsInvoiceBase::getSaleType).distinct().toList();
        if (!saleTypeList.contains(BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue())) {
            if (saleTypeList.size() > NumberConstants.ONE) {
                throw new ServiceException(WmsErrorCode.E44345);
            }
            return saleTypeList.get(0);
        } else {
            if (saleTypeList.size() == NumberConstants.ONE) {
                List<Long> giveawayOrderIds = baseList.stream().map(WmsInvoiceBase::getSaleId).toList();
                return validGiveawaySaleOrderType(giveawayOrderIds);
            } else if (saleTypeList.size() == NumberConstants.TWO) {
                List<Long> giveawayOrderIds = baseList.stream()
                        .filter(item -> item.getSaleType().equals(BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue()))
                        .map(WmsInvoiceBase::getSaleId).toList();
                Integer saleOrderType = validGiveawaySaleOrderType(giveawayOrderIds);
                if (!saleTypeList.contains(saleOrderType)) {
                    throw new ServiceException(WmsErrorCode.E44346);
                }
                return saleOrderType;
            } else {
                throw new ServiceException(WmsErrorCode.E44347);
            }
        }
    }

    /**
     * 设置交货日期
     *
     * @param base 基本信息
     */
    private void setDeliveryDate(WmsInvoiceBase base) {
        if (Objects.nonNull(base.getSaleDeliveryDate())) {
            base.setDeliveryDate(base.getSaleDeliveryDate().getTime());
        }
    }

    /**
     * 只批量更新单价和货值，不使用请求中的数据覆盖来源单据ID及原数量。
     *
     * @param pdList 已计算货值的产品列表
     */
    private void updatePdAmounts(List<WmsInvoiceProduct> pdList) {
        List<WmsInvoiceProduct> amountUpdates = pdList.stream().map(product -> {
            WmsInvoiceProduct update = new WmsInvoiceProduct();
            update.setInvoiceProductId(product.getInvoiceProductId());
            update.setPrice(product.getPrice());
            update.setAmount(product.getAmount());
            update.setBcAmount(product.getBcAmount());
            return update;
        }).toList();
        wmsInvoiceProductService.updateBatchById(amountUpdates);
    }

    /**
     * 按产品本批合计量计算货值，将舍入尾差分配到 SKU 后汇总单头金额。
     *
     * @param pdList 产品列表
     * @param base 出运计划单，提供币别并接收汇总金额
     */
    private void setPdAmount(List<WmsInvoiceProduct> pdList, WmsInvoiceBase base) {
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (WmsInvoiceProduct pd : pdList) {
            BigDecimal amount = BigDecimal.ZERO;
            BigDecimal plannedCount = BigDecimal.ZERO;
            for (WmsInvoiceProductSku sku : CollUtil.emptyIfNull(pd.getSkuList())) {
                if (Objects.isNull(sku.getSkuShouldBeCount())) {
                    throw new ServiceException(WmsErrorCode.E44348, pd.getPdCnName(), pd.getPdCode());
                }
                // 按累计数量计算金额并舍入，当前SKU取相邻两次结果的差额，保持与页面产品金额一致，也避免尾行出现负金额。
                plannedCount = plannedCount.add(AmountUtil.add(sku.getSkuPlannedShipmentCount()));
                BigDecimal accumulatedAmount = settingAmountFormat(plannedCount.multiply(AmountUtil.add(pd.getPrice())));
                sku.setAmount(accumulatedAmount.subtract(amount));
                sku.setBcAmount(convertCurrencySafely(base.getCurrencyName(), sku.getAmount()));
                amount = accumulatedAmount;
            }
            pd.setAmount(amount);
            pd.setBcAmount(convertCurrencySafely(base.getCurrencyName(), amount));
            totalAmount = totalAmount.add(amount);
        }
        base.setAmount(totalAmount);
        base.setBcAmount(convertCurrencySafely(base.getCurrencyName(), totalAmount));
    }

    /**
     * 币别为空时按源销售订单回填币别
     * 售后服务单流转生成的出运计划单可能无币别(售后单创建时未带出),保存/提交时汇率换算会报"请输入币别",
     * 此时按销售订单类型查源单币别兜底;查不到源单或类型不支持时保持原状,由安全换算兜底
     *
     * @param base   出运计划单基础信息
     * @param pdList 产品列表,单头缺失源单锚点时兜底取产品行上的源销售订单(编辑页详情链路不回传base.saleId)
     */
    private void fillCurrencyIfAbsent(WmsInvoiceBase base, List<WmsInvoiceProduct> pdList) {
        // 1. 币别已有时不处理
        if (StringUtils.isNotBlank(base.getCurrencyName())) {
            return;
        }
        // 2. 单头源单锚点缺失时兜底取产品行上的源销售订单
        Long saleId = base.getSaleId();
        Integer saleType = base.getSaleType();
        if (JHLongUtil.isNullOrZero(saleId) && CollUtil.isNotEmpty(pdList)) {
            saleId = pdList.get(0).getSaleId();
            saleType = pdList.get(0).getSaleType();
        }
        if (JHLongUtil.isNullOrZero(saleId) || Objects.isNull(saleType)) {
            return;
        }
        // 3. 按销售订单类型查源单币别回填,其它销售类型不兜底
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(saleType)) {
            BizDomesticOrderBase domesticOrderBase = bizDomesticOrderBaseService.getById(saleId);
            if (Objects.nonNull(domesticOrderBase)) {
                base.setCurrencyId(domesticOrderBase.getCurrencyTypeId());
                base.setCurrencyName(domesticOrderBase.getCurrencyType());
            }
        } else if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(saleType)) {
            BizExportOrderBase exportOrderBase = bizExportOrderBaseService.getById(saleId);
            if (Objects.nonNull(exportOrderBase)) {
                base.setCurrencyId(exportOrderBase.getCurrencyId());
                base.setCurrencyName(exportOrderBase.getCurrencyName());
            }
        }
    }

    /**
     * 币别为空时跳过汇率换算,直接返回原金额
     * 售后补发等0金额场景无币别,本位币金额按原金额处理(金额为0时换算结果同为0)
     *
     * @param currencyName 币别名称
     * @param amount       原币金额
     * @return 本位币金额,币别为空时返回原金额
     */
    private BigDecimal convertCurrencySafely(String currencyName, BigDecimal amount) {
        if (StringUtils.isBlank(currencyName)) {
            return amount;
        }
        return CurrencyRateConvertUtil.convert(currencyName, amount);
    }

    /**
     * 按已完成出库单的数量更新出运计划单状态；直发和普通出库不论先后，都不能重复累计整单数量。
     *
     * @param invoiceId 原始出运计划单ID
     * @param quantities 尚未冲销的逐张出库数量记录，含当前事务写入的数据
     */
    public void refreshOutboundProgress(Long invoiceId, List<InvoiceOutboundQuantityLine> quantities) {
        // 1. 逐个出运SKU核对本批计划量与已出库量，尚未完成的普通或直发出库不能提前标记完成。
        WmsInvoiceBase base = baseMapper.queryDetail(invoiceId);
        List<WmsInvoiceProduct> products = wmsInvoiceProductService.queryByOrderId(invoiceId);
        Map<String, List<InvoiceOutboundQuantityLine>> bySku = quantities.stream().collect(Collectors.groupingBy(
                line -> line.invoiceProductId() + ":" + line.skuPdId() + ":" + line.stockUp()));
        Map<OrderQuantityTransmissionVo.PdNum, WmsInvoiceProductSku> completedSkus = new LinkedHashMap<>();
        boolean allCompleted = !products.isEmpty();
        for (WmsInvoiceProduct product : products) {
            for (WmsInvoiceProductSku sku : product.getSkuList()) {
                List<InvoiceOutboundQuantityLine> lines = bySku.remove(
                        product.getInvoiceProductId() + ":" + sku.getSkuPdId() + ":" + sku.getStockUp());
                if (lines == null) {
                    lines = List.of();
                }
                BigDecimal normal = lines.stream().map(InvoiceOutboundQuantityLine::normal).reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal gift = lines.stream().map(InvoiceOutboundQuantityLine::giveaway).reduce(BigDecimal.ZERO, BigDecimal::add);
                int compared = normal.add(gift).compareTo(AmountUtil.add(sku.getSkuPlannedShipmentCount()));
                if (compared > 0) {
                    throw new ServiceException(BusinessCenterErrorCode.E39593);
                }
                allCompleted &= compared == 0;
                if (compared == 0) {
                    OrderQuantityTransmissionVo.PdNum quantity = new OrderQuantityTransmissionVo.PdNum();
                    quantity.setNormalQuantity(normal);
                    quantity.setGiveawayQuantity(gift);
                    completedSkus.put(quantity, sku);
                }
            }
        }
        if (!bySku.isEmpty()) {
            throw new ServiceException(BusinessCenterErrorCode.E39593);
        }
        syncShippingCategories(completedSkus);
        completedSkus.forEach((quantity, sku) -> {
            sku.setNormalQuantity(quantity.getNormalQuantity());
            sku.setGiveawayQuantity(quantity.getGiveawayQuantity());
        });
        // 2. 这里只更新状态，销售及供货计划的累计数量已在本张出库完成事务中保存。
        base.setShipmentStatus(allCompleted ? WmsShipmentStatusEnum.IS_OUTBOUND.getStatus()
                : WmsShipmentStatusEnum.PART_OUTBOUND.getStatus());
        if (allCompleted && (Objects.equals(base.getPackingStatus(), BizPackingStatusEnum.COMPLETED.getValue())
                || Objects.equals(base.getPackingStatus(), BizPackingStatusEnum.NEED_NOT.getValue()))) {
            base.setBillStatus(BizOrderStatusEnum.COMPLETED.getValue());
        }
        baseMapper.updateById(base);
        List<WmsInvoiceBase> sources = List.of(base);
        if (Objects.equals(BizOrderRelateTypeEnum.MERGE.getValue(), base.getInvoiceType())) {
            updateChildStatus(base);
            sources = base.getChildren();
            if (allCompleted) {
                syncMergedShippingCategories(products, sources);
            }
        }
        sources.forEach(bizSupplyPlanProcessService::refreshShippingOrderStatus);
        log.info("已按各张完成出库单数量更新出运计划单状态，invoiceId={}，allCompleted={}", invoiceId, allCompleted);
    }

    /**
     * 合并出运单完成后，子单保存同一份实际标品、赠品数量，避免详情继续展示合并前的预填分类。
     */
    private void syncMergedShippingCategories(List<WmsInvoiceProduct> merged, List<WmsInvoiceBase> children) {
        Map<String, WmsInvoiceProductSku> actual = new HashMap<>();
        for (WmsInvoiceProduct product : merged) {
            for (WmsInvoiceProductSku sku : product.getSkuList()) {
                actual.put(product.getSourceInvoiceId() + ":" + product.getSpuSnapshotId() + ":"
                        + sku.getSkuSnapshotId() + ":" + sku.getStockUp(), sku);
            }
        }
        List<WmsInvoiceProduct> products = wmsInvoiceProductService.queryByOrderIds(children.stream()
                .map(WmsInvoiceBase::getInvoiceId).toList());
        Map<OrderQuantityTransmissionVo.PdNum, WmsInvoiceProductSku> updates = new LinkedHashMap<>();
        for (WmsInvoiceProduct product : products) {
            for (WmsInvoiceProductSku sku : product.getSkuList()) {
                WmsInvoiceProductSku source = actual.get(product.getInvoiceId() + ":" + product.getSpuSnapshotId() + ":"
                        + sku.getSkuSnapshotId() + ":" + sku.getStockUp());
                if (source == null || AmountUtil.add(source.getNormalQuantity(), source.getGiveawayQuantity())
                        .compareTo(AmountUtil.add(sku.getSkuPlannedShipmentCount())) != 0) {
                    throw new ServiceException(BusinessCenterErrorCode.E39593);
                }
                OrderQuantityTransmissionVo.PdNum quantity = new OrderQuantityTransmissionVo.PdNum();
                quantity.setNormalQuantity(source.getNormalQuantity());
                quantity.setGiveawayQuantity(source.getGiveawayQuantity());
                updates.put(quantity, sku);
            }
        }
        syncShippingCategories(updates);
    }

    /**
     * 按出运计划更新出运状态和出库数量。
     *
     * @param invoiceId 出运计划单 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateShipmentStatus(Long invoiceId) {
        updateShipmentStatus(invoiceId, null);
    }

    /**
     * 更新出运状态和出库数量，合并销售出运按本次出库单追溯供货计划。
     *
     * @param invoiceId 出运计划单 ID
     * @param outboundId 本次出库单 ID，可为空
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateShipmentStatus(Long invoiceId, Long outboundId) {
        log.debug("开始更新出运完成状态及销售、供货计划出库数量，invoiceId={}", invoiceId);
        // 1. 根据出库、拣配状态更新出运计划单及合并子单的完成状态。
        WmsInvoiceBase base = baseMapper.queryDetail(invoiceId);
        if (Objects.isNull(base)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        Long sourceOutboundId = Objects.equals(BizOrderRelateTypeEnum.MERGE.getValue(), base.getInvoiceType())
                ? outboundId : null;
        base.setShipmentStatus(WmsShipmentStatusEnum.IS_OUTBOUND.getStatus());
        if (Objects.equals(base.getPackingStatus(), BizPackingStatusEnum.COMPLETED.getValue())
                || Objects.equals(base.getPackingStatus(), BizPackingStatusEnum.NEED_NOT.getValue())) {
            // 已拣配
            base.setBillStatus(BizOrderStatusEnum.COMPLETED.getValue());
        }
        base.setUpdateTime(System.currentTimeMillis());
        baseMapper.updateById(base);

        List<WmsInvoiceBase> invoiceList = new ArrayList<>();
        if (Objects.equals(BizOrderRelateTypeEnum.MERGE.getValue(), base.getInvoiceType())) {
            // 合并单
            invoiceList.addAll(base.getChildren());

            // 更新字段的出运状态
            updateChildStatus(base);
        } else {
            // 非合并单
            invoiceList.add(base);
        }

        // 2. 按实际供货计划分摊标品、赠品已出库数量，再批量保存出运SKU的实际分类。
        Map<OrderQuantityTransmissionVo.PdNum, WmsInvoiceProductSku> sourceSkus = new LinkedHashMap<>();
        for (WmsInvoiceBase ib : invoiceList) {
            // 回填销售订单更新出运状态
            List<WmsInvoiceProduct> pdList = wmsInvoiceProductService.queryByOrderId(ib.getInvoiceId());
            List<OrderQuantityTransmissionVo.PdNum> pdNums = new ArrayList<>();
            for (WmsInvoiceProduct pd : pdList) {
                if (CollUtil.isNotEmpty(pd.getSkuList())) {
                    for (WmsInvoiceProductSku sku : pd.getSkuList()) {
                        if (!NumberCompareUtil.isGreaterThanZero(sku.getSkuPlannedShipmentCount())) {
                            continue;
                        }
                        OrderQuantityTransmissionVo.PdNum pdNum = new OrderQuantityTransmissionVo.PdNum();
                        pdNum.setPdId(pd.getPdId());
                        pdNum.setSkuPdId(sku.getSkuPdId());
                        pdNum.setStockUp(sku.getStockUp());
                        pdNum.setNormalQuantity(sku.getNormalQuantity());
                        pdNum.setGiveawayQuantity(sku.getGiveawayQuantity());
                        pdNums.add(pdNum);
                        sourceSkus.put(pdNum, sku);
                    }
                }
            }

            OrderQuantityTransmissionVo vo = new OrderQuantityTransmissionVo();
            vo.setId(ib.getSaleId());
            vo.setPdNums(pdNums);
            // 调用售后服务单更新
            if (BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(base.getSourceOrderType())) {
                // 供货计划单数量调整（与前端提交/撤回共用源单锁，避免并发时序问题）
                BizSourceOrderLockUtil.executeWithSourceLocks(Collections.singletonList(ib.getSourceOrderId()),
                        () -> bizSupplyPlanProcessService.updateBizSupplyProductSkuShippingQuantify(
                                ib, vo, base.getInvoiceId(), null));

                Integer shipmentStatus = wmsInvoiceQueryService.fullShipmentByAfterOrderId(base.getSourceOrderId(), base.getOrgId());
                log.info("出运计划单触发售后服务单出运,单据id：{}， 状态：{}", base.getSourceOrderId(), shipmentStatus);
                bizAfterSalesOrderService.updateAfterOrderShippingStatus(base.getSourceOrderId(), shipmentStatus);
            } else {
                bizSupplyPlanProcessService.sourceLogisticsShippingOrder(
                        ib, vo, base.getInvoiceId(), sourceOutboundId);
            }
        }
        syncShippingCategories(sourceSkus);
        log.info("出运状态及销售、供货计划出库数量已更新，invoiceId={}，skuCount={}", invoiceId, sourceSkus.size());
    }

    /**
     * 完成事务中保存供货计划分摊出的标品、赠品数量；后续销售减量使用该结果，不再使用出库单的预填分类。
     */
    private void syncShippingCategories(Map<OrderQuantityTransmissionVo.PdNum, WmsInvoiceProductSku> sourceSkus) {
        List<WmsInvoiceProductSku> updates = new ArrayList<>();
        sourceSkus.forEach((quantity, original) -> {
            if (AmountUtil.add(original.getNormalQuantity()).compareTo(AmountUtil.add(quantity.getNormalQuantity())) != 0
                    || AmountUtil.add(original.getGiveawayQuantity()).compareTo(AmountUtil.add(quantity.getGiveawayQuantity())) != 0) {
                WmsInvoiceProductSku row = new WmsInvoiceProductSku();
                row.setInvoiceProductSkuId(original.getInvoiceProductSkuId());
                row.setNormalQuantity(quantity.getNormalQuantity());
                row.setGiveawayQuantity(quantity.getGiveawayQuantity());
                updates.add(row);
            }
        });
        if (!updates.isEmpty()) {
            wmsInvoiceProductSkuService.updateBatchById(updates);
        }
    }

    /**
     * 直发部分出库完成后的部分出运传播(仅混合出运计划：直发+拣配)。
     *
     * <p>混合出运计划的直发出库只完成其中直发部分：出运计划出运状态最多提升到部分出运，
     * 销售订单出运状态按出运计划聚合重算；不回写销售订单产品出库数量与供货计划发货数量，
     * 这些仍由后续拣配链出库完成时的全量回写统一累计，避免重复累计。</p>
     *
     * @param invoiceId 出运计划单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void updatePartialShipmentStatus(Long invoiceId) {
        WmsInvoiceBase base = baseMapper.selectById(invoiceId);
        if (Objects.isNull(base)) {
            log.warn("混合出运计划直发部分出库传播：出运计划单不存在，跳过，invoiceId={}", invoiceId);
            return;
        }
        // 1. 出运状态只升不降：仅未出运(0)提升为部分出运(1)。混合单审批时通常已置部分出运，
        // 此处为条件 CAS 更新，防并发下把拣配链完成路径刚写入的已出运(2)覆盖回部分出运
        boolean upgraded = update(new LambdaUpdateWrapper<WmsInvoiceBase>()
                .set(WmsInvoiceBase::getShipmentStatus, WmsShipmentStatusEnum.PART_OUTBOUND.getStatus())
                .set(WmsInvoiceBase::getUpdateTime, System.currentTimeMillis())
                .eq(WmsInvoiceBase::getInvoiceId, invoiceId)
                .eq(WmsInvoiceBase::getShipmentStatus, WmsShipmentStatusEnum.NO_OUTBOUND.getStatus()));
        // 2. 按出运计划聚合重算销售订单出运状态(只改状态，不调整任何数量)
        bizSupplyPlanProcessService.refreshShippingOrderStatus(base);
        log.info("混合出运计划直发部分出库传播完成，invoiceId={}，原出运状态={}，未出运提升={}，销售订单id={}",
                invoiceId, base.getShipmentStatus(), upgraded, base.getSaleId());
    }

    /**
     * 更新字段的 出运状态 以及 拣配状态
     *
     * @param base 父单的状态信息
     */
    private void updateChildStatus(WmsInvoiceBase base) {
        LambdaUpdateWrapper<WmsInvoiceBase> wrapper = new LambdaUpdateWrapper<WmsInvoiceBase>()
                .set(WmsInvoiceBase::getShipmentStatus, base.getShipmentStatus())
                .set(WmsInvoiceBase::getPackingStatus, base.getPackingStatus())
                .set(WmsInvoiceBase::getBillStatus, base.getBillStatus())
                .set(WmsInvoiceBase::getUpdateTime, System.currentTimeMillis())
                .eq(WmsInvoiceBase::getParentId, base.getInvoiceId());
        update(wrapper);
    }

    /**
     * 更新拣配状态
     *
     * @param invoiceId 出运计划单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void updatePackingStatus(Long invoiceId) {
        WmsInvoiceBase base = baseMapper.selectById(invoiceId);
        if (Objects.isNull(base)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        base.setPackingStatus(BizPackingStatusEnum.COMPLETED.getValue());
        if (Objects.equals(base.getShipmentStatus(), WmsShipmentStatusEnum.IS_OUTBOUND.getStatus())) {
            // 已出运
            base.setBillStatus(BizOrderStatusEnum.COMPLETED.getValue());
        }
        base.setUpdateTime(System.currentTimeMillis());
        baseMapper.updateById(base);

        // 更新子单的状态
        if (Objects.equals(BizOrderRelateTypeEnum.MERGE.getValue(), base.getInvoiceType())) {
            // 更新字段的出运状态
            updateChildStatus(base);
        }
    }

    /**
     * 回滚拣配状态
     *
     * @param invoiceId
     */
    public void rollBackPackingStatus(Long invoiceId) {
        WmsInvoiceBase base = baseMapper.selectById(invoiceId);
        if (Objects.isNull(base)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        base.setPackingStatus(BizPackingStatusEnum.UN_COMPLETED.getValue());
        base.setBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
        base.setUpdateTime(System.currentTimeMillis());
        baseMapper.updateById(base);

        // 更新子单的状态
        if (Objects.equals(BizOrderRelateTypeEnum.MERGE.getValue(), base.getInvoiceType())) {
            // 更新字段的出运状态
            updateChildStatus(base);
        }
    }

    /**
     * 合并校验
     *
     * @param billIdList id list
     * @return list
     */
    private List<WmsInvoiceBase> mergeValid(List<Long> billIdList) {
        if (CollUtil.isEmpty(billIdList)) {
            throw new ServiceException(WmsErrorCode.E44349);
        }
        if (billIdList.size() == NumberConstants.ONE) {
            throw new ServiceException(WmsErrorCode.E44350);
        }
        if (billIdList.size() > NumberConstants.TWENTY) {
            throw new ServiceException(WmsErrorCode.E44351);
        }
        // 查询发货单
        List<WmsInvoiceBase> baseList = baseMapper.queryList(billIdList);
        if (CollUtil.isEmpty(baseList) || baseList.size() < billIdList.size()) {
            throw new ServiceException(WmsErrorCode.E44352);
        }
        mergeValid2(baseList);
        return baseList;
    }

    /**
     * 合并校验
     *
     * @param baseList entity list
     */
    private void mergeValid2(List<WmsInvoiceBase> baseList) {
        if (baseList.stream().anyMatch(b ->
                Objects.equals(b.getInvoiceType(), BizOrderRelateTypeEnum.MERGE.getValue()))) {
            throw new ServiceException(WmsErrorCode.E44353);
        }
        Long customerId = null;
        String currencyName = null;
        Boolean isDeclareCustoms = null;
        for (WmsInvoiceBase b : baseList) {
            customerId = validCustomer(customerId, b);
            validBillStatus(b);
            currencyName = validCurrency(currencyName, b);
            isDeclareCustoms = validIsDeclareCustoms(isDeclareCustoms, b);
        }
    }

    private Integer validGiveawaySaleOrderType(List<Long> giveawayOrderIds) {
        if (CollUtil.isNotEmpty(giveawayOrderIds)) {
            List<BizGiveawayOrderBase> orderBases = giveawayOrderBaseService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<BizGiveawayOrderBase>()
                            .in(BizGiveawayOrderBase::getOrderId, giveawayOrderIds));
            List<Integer> saleOrderTypes = orderBases.stream().map(BizGiveawayOrderBase::getSaleOrderType)
                    .distinct().toList();
            if (saleOrderTypes.size() > NumberConstants.ONE) {
                throw new ServiceException(WmsErrorCode.E44354);
            }
            return saleOrderTypes.get(0);
        }
        return null;
    }

    private Long validCustomer(Long customerId, WmsInvoiceBase b) {
        if (customerId == null) {
            return b.getCustomerId();
        } else if (!Objects.equals(b.getCustomerId(), customerId)) {
            throw new ServiceException(WmsErrorCode.E44355);
        }
        return customerId;
    }

    private void validBillStatus(WmsInvoiceBase b) {
        if (!Objects.equals(BizOrderStatusEnum.UN_COMPLETED.getValue(), b.getBillStatus())) {
            throw new ServiceException(WmsErrorCode.E44356);
        }
    }

    private String validCurrency(String currencyName, WmsInvoiceBase b) {
        if (currencyName == null) {
            return b.getCurrencyName();
        } else if (!CharSequenceUtil.equals(b.getCurrencyName(), currencyName)) {
            throw new ServiceException(WmsErrorCode.E44357);
        }
        return currencyName;
    }

    private Boolean validIsDeclareCustoms(Boolean isDeclareCustoms, WmsInvoiceBase b) {
        if (isDeclareCustoms == null) {
            isDeclareCustoms = b.getIsDeclareCustoms();
        } else if (!Objects.equals(b.getIsDeclareCustoms(), isDeclareCustoms)) {
            throw new ServiceException(WmsErrorCode.E44358);
        }
        return isDeclareCustoms;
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
        List<WmsInvoiceBase> manages = this.list(new LambdaQueryWrapper<WmsInvoiceBase>()
                .in(WmsInvoiceBase::getInvoiceId, ids));
        for (WmsInvoiceBase info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getBillCode());
            model.setObjId(info.getInvoiceId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 产品分组数据处理
     *
     * @param base   出运计划单
     * @param pdList 产品列表
     * @return 处理的产品数据
     */
    private List<WmsInvoiceProduct> convertPdList(WmsInvoiceBase base, List<WmsInvoiceProduct> pdList) {
        if (CollUtil.isEmpty(pdList)) {
            return pdList;
        }
        wmsInvoiceApproveService.fillPdPackageSnapshotId(pdList);
        List<BizProductPackSnapshot> packSnapshots = Lists.newArrayList();

        List<Long> packageSnapshotIdList = pdList.stream().map(WmsInvoiceProduct::getPackageSnapshotId).filter(Objects::nonNull).toList();
        if (CollUtil.isNotEmpty(packageSnapshotIdList)) {
            packSnapshots = bizProductPackSnapshotService.listByIds(pdList.stream().map(WmsInvoiceProduct::getPackageSnapshotId).filter(Objects::nonNull).toList());
        }
        Map<Long, BizProductPackSnapshot> collect = packSnapshots.stream()
                .collect(Collectors.toMap(BizProductPackSnapshot::getPdPackageSnapshotId, Function.identity(), (k1, k2) -> k1));
        List<PdPackage> packages = pdPackageService.getPackageBYPdPackageIds(packSnapshots.stream().map(BizProductPackSnapshot::getPdPackageId).toList());
        Map<Long, PdPackage> packageMap = packages.stream().collect(Collectors.toMap(PdPackage::getPackageId, Function.identity(), (k1, k2) -> k1));
        // 校验单据，如果单据是未完成的，需要进行备货状态的处理  以及备货状态的排序
        if (BizOrderStatusEnum.UN_COMPLETED.getValue().equals(base.getBillStatus())) {
            for (WmsInvoiceProduct invoiceProduct : pdList) {
                List<WmsInvoiceProductSku> productSkuList = invoiceProduct.getSkuList();
                BigDecimal freezeCount = productSkuList.stream().map(WmsInvoiceProductSku::getSkuFreezeCount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal skuShouldBeCount = productSkuList.stream().map(WmsInvoiceProductSku::getSkuShouldBeCount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
                if (CollUtil.isEmpty(productSkuList)) {
                    // 拆单产生的纯spu行尚无sku，两个数量都按0算会误判成备货完成
                    invoiceProduct.setStockStatus(0);
                } else if (freezeCount.compareTo(skuShouldBeCount) >= 0) {
                    // 备货数量  >= 应发数量  备货完成
                    invoiceProduct.setStockStatus(2);
                } else if (freezeCount.compareTo(BigDecimal.ZERO) == 0) {
                    // 备货数量 = 0 未备货
                    invoiceProduct.setStockStatus(0);
                } else {
                    // 其他的为部分备货
                    invoiceProduct.setStockStatus(1);
                }
            }
            pdList = pdList.stream().sorted(Comparator.comparing(WmsInvoiceProduct::getStockStatus).reversed()).toList();
        }

        // 单据状态 非未完成或者作废的单据  需要过滤掉产品数量为0或者为空的数据
        // 计划发货数量允许为空（无量的备货方式占位行），空值按 0 参与过滤
        List<Integer> statusList = Arrays.asList(BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.CANCELLED.getValue());
        if (!statusList.contains(base.getBillStatus())) {
            pdList = pdList.stream()
                    .filter(wmsInvoiceProduct -> CollUtil.isNotEmpty(wmsInvoiceProduct.getSkuList())
                            && wmsInvoiceProduct.getSkuList().stream().anyMatch(sku -> sku.getSkuPlannedShipmentCount() != null
                            && sku.getSkuPlannedShipmentCount().compareTo(BigDecimal.ZERO) > 0))
                    .toList();
        }
        pdList.forEach(i -> {
            if (collect.containsKey(i.getPackageSnapshotId())) {
                BizProductPackSnapshot bizProductPackSnapshot = collect.get(i.getPackageSnapshotId());
                if (Objects.isNull(bizProductPackSnapshot)) {
                    return;
                }
                BeanUtils.copyProperties(bizProductPackSnapshot, i);
                if (packageMap.containsKey(bizProductPackSnapshot.getPdPackageId())) {
                    PdPackage pdPackage = packageMap.get(bizProductPackSnapshot.getPdPackageId());
                    i.setPackageEnModes(pdPackage.getPackageEnModes());
                }
            }
        });
        return pdList;
    }

    /**
     * 获取提交流程参数
     *
     * @param invoiceBase 出运计划单
     * @param invoiceId   出运计划单ID
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(WmsInvoiceBase invoiceBase, Long invoiceId) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(invoiceBase.getInstanceId());
        p.setFormId(invoiceId);
        p.setFormCode(invoiceBase.getBillCode());
        p.setPreparedBy(invoiceBase.getCreateBy());
        p.setPreparedName(invoiceBase.getCreateName());
        p.setBillDate(Objects.isNull(invoiceBase.getBillDate()) ? null : new Date(invoiceBase.getBillDate()));
        p.setBillType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        p.setBizFormData(invoiceBase);
        return p;
    }

    /**
     * 出运计划单运输方案新增调整
     *
     * @param sourceOrderType 单据类型
     * @param sourceOrderId   源单id
     * @param base            出运计划单信息
     */
    private void saveTransPlan(Integer sourceOrderType, Long sourceOrderId, WmsInvoiceBase base) {
        // 物流运输方案
        if (BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(sourceOrderType)) {
            // 物流方案从 售后服务单获取
            BizOrderTransPlanCard transPlanCard = bizOrderTransPlanService.getTransPlanByBillId(sourceOrderId);
            if (ObjectUtil.isNull(transPlanCard) || CollUtil.isEmpty(transPlanCard.getTransPlans())) {
                // 售后服务单未维护运输方案（卡片不存在或方案为空）：兜底继承同一销售订单下最近一张已维护方案的出运计划单（GGXM-4364）
                transPlanCard = bizOrderTransPlanService.getLatestInvoiceTransPlanCardBySaleId(base.getSaleId());
            }
            if (ObjectUtil.isNull(transPlanCard)) {
                return;
            }
            BizOrderTransPlanCard card = BeanUtil.copyProperties(transPlanCard, BizOrderTransPlanCard.class);
            card.setBillId(base.getInvoiceId());
            card.setCardId(null);
            card.setBillType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
            card.setBillCode(base.getBillCode());
            // 兜底继承时确保新出运计划单独立持有方案副本，可自行修改且不回写来源
            card.setIsFromSaleOrder(Boolean.FALSE);
            card.setIsSaleOrderModifiable(Boolean.TRUE);
            if (CollUtil.isNotEmpty(card.getTransPlans())) {
                card.getTransPlans().forEach(t -> {
                    t.setCardId(null);
                    t.setId(null);
                    t.setParcelIdStr(null);
                });
            }
            bizOrderTransPlanService.transPlanManage(card);
            return;
        }
        // 销售订单对应的运输方案信息
        saveSaleOrderTransPlan(null, base);
    }

    /**
     * 拆单后更新运输方案
     *
     * @param invoiceId 出运计划单id
     * @param newBase   新的出运计划单
     */
    public void updateOrderTransPlan(Long invoiceId, WmsInvoiceBase newBase) {
        // 售后服务单的运输方案处理
        if (BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(newBase.getSourceOrderType())) {
            // 运输方案
            List<BizOrderTransPlanCard> transPlanCards = bizOrderTransPlanService.getTransPlanBySaleId(newBase.getSaleId(), false);
            if (CollUtil.isEmpty(transPlanCards)) {
                return;
            }
            transPlanCards = transPlanCards.stream().filter(p -> Objects.nonNull(p.getCardId())).toList();
            if (CollUtil.isEmpty(transPlanCards)) {
                return;
            }
            BizOrderTransPlanCard transPlanCard = transPlanCards.get(0);
            if (Objects.nonNull(transPlanCard)) {
                transPlanCard.setCardId(null);
                transPlanCard.setBillId(newBase.getInvoiceId());
                transPlanCard.setBillCode(newBase.getBillCode());
                transPlanCard.setIsSaleOrderModifiable(Boolean.TRUE);
                transPlanCard.setIsFromSaleOrder(Boolean.FALSE);
                transPlanCard.setUpdateTime(new Date());
                if (CollUtil.isNotEmpty(transPlanCard.getTransPlans())) {
                    transPlanCard.getTransPlans().forEach(tp -> {
                        tp.setCardId(null);
                        tp.setId(null);
                        tp.setParcelIdStr(null);
                    });
                }
                bizOrderTransPlanService.transPlanManage(transPlanCard);
            }
            return;
        }
        // 销售订单的运输方案处理
        saveSaleOrderTransPlan(invoiceId, newBase);
    }

    /**
     * 销售订单对应的运输方案信息处理
     *
     * @param invoiceId 原出运计划单id信息
     * @param base      物流返货单
     */
    private void saveSaleOrderTransPlan(Long invoiceId, WmsInvoiceBase base) {
        // 销售订单生成的出运计划单数据处理特殊精处理
        List<BizOrderTransPlanCard> transPlanCardList = bizOrderTransPlanService.getCompletedTransPlanBySaleId(base.getSaleId(), base.getOrgId());
        List<Long> billIdList = transPlanCardList.stream().map(BizOrderTransPlanCard::getBillId).collect(Collectors.toList());
        List<Integer> saleOrderType = Arrays.asList(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        boolean fromSaleOrder = false;
        if (transPlanCardList.stream().noneMatch(transPlan -> saleOrderType.contains(transPlan.getBillType()))) {
            if (Objects.nonNull(invoiceId)) {
                billIdList.add(invoiceId);
            }
            fromSaleOrder = true;
        }
        // 无卡片信息不处理
        if (CollUtil.isEmpty(billIdList)) {
            return;
        }

        // 获取所有的卡片以及内容信息
        List<BizOrderTransPlanCard> orderTransPlanCardList = bizOrderTransPlanService.getTransPlanByBillIds(billIdList);
        if (CollUtil.isEmpty(orderTransPlanCardList)) {
            return;
        }

        // 运输方案的内容去重处理
        List<BizOrderTransPlan> addTransPlanCardList = Lists.newArrayList();
        List<String> addTransPlanCardToStrList = Lists.newArrayList();
        for (BizOrderTransPlanCard card : orderTransPlanCardList) {
            for (BizOrderTransPlan transPlan : card.getTransPlans()) {
                if (addTransPlanCardToStrList.contains(transPlan.toString())) {
                    continue;
                }
                addTransPlanCardToStrList.add(transPlan.toString());
                BizOrderTransPlan bizOrderTransPlan = new BizOrderTransPlan();
                BeanUtil.copyProperties(transPlan, bizOrderTransPlan);
                bizOrderTransPlan.setCardId(null);
                bizOrderTransPlan.setId(null);
                addTransPlanCardList.add(bizOrderTransPlan);
            }
        }

        BizOrderTransPlanCard transPlanCard = new BizOrderTransPlanCard();
        transPlanCard.setBillId(base.getInvoiceId());
        transPlanCard.setBillType(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        transPlanCard.setBillCode(base.getBillCode());
        transPlanCard.setUpdateTime(new Date());
        transPlanCard.setOrgId(base.getOrgId());
        transPlanCard.setTenantId(base.getUpdateTime());
        transPlanCard.setTransPlans(addTransPlanCardList);
        transPlanCard.setIsFromSaleOrder(fromSaleOrder);
        transPlanCard.setIsSaleOrderModifiable(true);
        transPlanCard.setCardId(IdWorker.getId(transPlanCard));
        bizOrderTransPlanService.transPlanManage(transPlanCard);
    }

    /**
     * 设置直发、库存数量信息
     *
     * @param shouldBeCount        应发数量
     * @param wmsInvoiceProductSku 产品sku信息
     */
    public void setNumber(BigDecimal shouldBeCount, WmsInvoiceProductSku wmsInvoiceProductSku) {
        wmsInvoiceProductSku.setSkuShouldBeCount(shouldBeCount);
        wmsInvoiceProductSku.setSkuPlannedShipmentCount(BigDecimal.ZERO);
        wmsInvoiceProductSku.setSkuFreezeCount(BigDecimal.ZERO);
        wmsInvoiceProductSku.setSkuFreezeDirectDeliveryNum(BigDecimal.ZERO);
        wmsInvoiceProductSku.setSkuFreezeNonDirectDeliveryNum(BigDecimal.ZERO);
        wmsInvoiceProductSku.setSkuSentCount(BigDecimal.ZERO);
        wmsInvoiceProductSku.setDirectDeliveryNum(BigDecimal.ZERO);
        wmsInvoiceProductSku.setNonDirectDeliveryNum(BigDecimal.ZERO);
    }

    /**
     * 获取出运单编码
     *
     * @param invoiceId 出运单id
     * @param billCode  出运单编码
     * @param orgId     组织id
     * @param tenantId  租户id
     * @return 出运单编码
     */
    public String getCode(Long invoiceId, String billCode, Long orgId, Long tenantId) {
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.LOGISTICS_INVOICES,
                BizSourceBillTypeEnum.WMS_INVOICE_SHEET,
                invoiceId, billCode, orgId, tenantId);
        return sysCodeRuleBillService.getCodeAndValidRepeat(paramVo);
    }

    private void autoAllocateAfterApproval(WmsInvoiceBase base,
                                           InvoiceApprovalDownstreamResult downstream) {
        List<WmsInvoiceProduct> invoiceProducts = wmsInvoiceProductService.queryByOrderId(base.getInvoiceId());
        Map<Long, OrderAllocationIdentity> identitiesByOrder = orderAllocationIdentities(base, invoiceProducts);
        Map<String, List<InvoiceStockUpBucket>> stockUpBuckets =
                allocationSupport.stockUpBucketsByProduct(base, invoiceProducts);
        if (downstream.packingId() != null) {
            autoAllocatePacking(base, downstream.packingId(), identitiesByOrder, stockUpBuckets);
        }
        if (downstream.outboundId() != null) {
            autoAllocateDirect(base, downstream.outboundId(), identitiesByOrder, stockUpBuckets);
        }
    }

    private void autoAllocatePacking(WmsInvoiceBase base, Long packingId,
                                     Map<Long, OrderAllocationIdentity> identitiesByOrder,
                                     Map<String, List<InvoiceStockUpBucket>> stockUpBuckets) {
        WmsPackingBase execution = wmsPackingBaseService.getById(packingId);
        if (execution == null) {
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, packingId);
        }
        List<WmsPackingProduct> products = wmsPackingProductService.getPackingProductInfos(packingId);
        List<Long> productIds = products.stream().map(WmsPackingProduct::getPackingProductId).toList();
        List<WmsPackingProductSkuInfo> skus = wmsPackingProductSkuService.getSukInfosByPackingProductIds(productIds);
        Map<Long, WmsPackingProduct> productMap = products.stream()
                .collect(Collectors.toMap(WmsPackingProduct::getPackingProductId, Function.identity()));
        Map<Long, List<AllocationLine>> linesByOrder = new LinkedHashMap<>();
        for (WmsPackingProductSkuInfo sku : skus) {
            WmsPackingProduct product = productMap.get(sku.getPackingProductId());
            // 行身份按产品行所属销售订单解析：合并单各组独立映射，同 pdId 跨订单不再串行；
            // 身份键统一销售订单域，售后补发链路产品行携带的即原销售订单号
            OrderAllocationIdentity identity = product == null || sku.getSkuPdId() == null ? null
                    : identitiesByOrder.get(product.getSaleOrderId());
            Long sourceProductId = identity == null ? null
                    : identity.sourceProductByPd().get(product.getPdId());
            Long executionProductId = identity == null ? null
                    : identity.executionProductByPd().get(product.getPdId());
            if (sourceProductId == null || executionProductId == null) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN,
                        packingId, sku.getPackingProductId());
            }
            BigDecimal quantity = ObjectUtil.defaultIfNull(sku.getSendNum(), BigDecimal.ZERO);
            if (quantity.signum() <= 0) {
                continue;
            }
            String productKey = allocationSupport.productSkuKey(product.getPdId(), sku.getSkuPdId(),
                    product.getSaleOrderId(), product.getSaleOrderType());
            for (InvoiceStockUpBucket bucket : allocationSupport.matchStockUpBuckets(stockUpBuckets, productKey,
                    quantity, InvoiceStockUpBucket::nonDirectQty)) {
                if (bucket.nonDirectQty().signum() <= 0) {
                    continue;
                }
                linesByOrder.computeIfAbsent(product.getSaleOrderId(), key -> new ArrayList<>())
                        .add(new AllocationLine(sourceProductId, product.getPdId(),
                                sku.getSkuPdId(), bucket.stockUpType(), bucket.nonDirectQty(),
                                executionProductId, null, "NORMAL"));
            }
        }
        if (linesByOrder.isEmpty()) {
            return;
        }
        // 分配执行单据=出运计划单：拣配包装单只是分配的操作载体，业务节点归属出运计划，
        // 拣货/撤销拣货流水的执行节点仍为拣配包装单（经 allocationExecutionBill 分离锚点）。
        ExecutionBillInfoDto executionBill = executionBill(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(),
                base.getInvoiceId(), base.getBillCode(), base.getCreateBy());
        // 合并单全部行一次推荐：各行携带所属销售订单的占用身份，WMS 在同一货源快照内
        // 跨行扣减——专采互不冲突，公共池按订单共享消耗，任一不足在提交事务内同步失败。
        AllocationRecommendRespDto recommendation = wmsInvRemoteQueryService
                .recommendAllocation(recommendRequest(base, linesByOrder, identitiesByOrder));
        List<AllocationLine> allLines = linesByOrder.values().stream()
                .flatMap(List::stream).collect(Collectors.toList());
        allocationSupport.validateRecommendation(recommendation, allLines);
        // 按销售订单拆分构造保存请求：有几张销售订单就有几条分配流水与幂等操作号；
        // 全部构造完成后并入同一 Saga 登记（活动业务键按拣配单维度互斥）
        List<WarehouseOperationReqDto<AllocationSaveReqDto>> saveRequests = new ArrayList<>();
        for (Map.Entry<Long, List<AllocationLine>> group : linesByOrder.entrySet()) {
            OrderAllocationIdentity identity = identitiesByOrder.get(group.getKey());
            AllocationSaveReqDto save = saveRequest(reservationBill(identity.sourceBase()), executionBill,
                    group.getValue(), recommendation);
            String operationId = "ERP-WMS-INVOICE-NORMAL-" + execution.getPackingId() + "-" + group.getKey();
            saveRequests.add(operation(operationId, base.getOrgId(),
                    effectiveAt(execution.getUpdateTime(), execution.getBillCode()), save));
            log.info("出运计划普通库存自动分配请求已冻结，invoiceId={}, packingId={}, saleOrderId={}, operationId={}",
                    base.getInvoiceId(), execution.getPackingId(), group.getKey(), operationId);
        }
        invoiceAllocationSagaService.registerPackingAllocation(base.getInvoiceId(), execution.getPackingId(),
                execution.getBillCode(), saveRequests);
    }

    private void autoAllocateDirect(WmsInvoiceBase base, Long outboundId,
                                    Map<Long, OrderAllocationIdentity> identitiesByOrder,
                                    Map<String, List<InvoiceStockUpBucket>> stockUpBuckets) {
        WmsOutboundDeliveryBase execution = wmsOutboundDeliveryBaseService.getById(outboundId);
        if (execution == null) {
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, outboundId);
        }
        if (CharSequenceUtil.isBlank(base.getCurrencyName())) {
            throw new ServiceException(WmsErrorCode.E44408, base.getBillCode());
        }
        List<WmsOutboundDeliveryProduct> products = wmsOutboundDeliveryProductService.listByBillId(outboundId);
        List<Long> productIds = products.stream().map(WmsOutboundDeliveryProduct::getOutboundDeliveryProductId).toList();
        List<WmsOutboundDeliveryProductSku> skus = wmsOutboundDeliveryProductSkuService.selectSkuByProductIds(productIds);
        Map<Long, WmsOutboundDeliveryProduct> productMap = products.stream()
                .collect(Collectors.toMap(WmsOutboundDeliveryProduct::getOutboundDeliveryProductId, Function.identity()));
        Map<Long, List<AllocationLine>> linesByOrder = new LinkedHashMap<>();
        for (WmsOutboundDeliveryProductSku sku : skus) {
            WmsOutboundDeliveryProduct product = productMap.get(sku.getOutboundDeliveryProductId());
            // 直发行同样按所属销售订单解析身份，行锚定出运计划单产品行；
            // 身份键统一销售订单域，售后补发链路产品行携带的即原销售订单号
            OrderAllocationIdentity identity = product == null || sku.getSkuPdId() == null ? null
                    : identitiesByOrder.get(product.getSaleOrderId());
            Long sourceProductId = identity == null ? null
                    : identity.sourceProductByPd().get(product.getPdId());
            Long executionProductId = identity == null ? null
                    : identity.executionProductByPd().get(product.getPdId());
            if (sourceProductId == null || executionProductId == null) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN,
                        outboundId, sku.getOutboundDeliveryProductId());
            }
            BigDecimal quantity = ObjectUtil.defaultIfNull(sku.getSendNum(), BigDecimal.ZERO);
            if (quantity.signum() <= 0) {
                continue;
            }
            String productKey = allocationSupport.productSkuKey(product.getPdId(), sku.getSkuPdId(),
                    product.getSaleOrderId(), product.getSaleOrderType());
            for (InvoiceStockUpBucket bucket : allocationSupport.matchStockUpBuckets(stockUpBuckets, productKey,
                    quantity, InvoiceStockUpBucket::directQty)) {
                if (bucket.directQty().signum() <= 0
                        || Objects.equals(bucket.stockUpType(), BizPdStockUpEnum.REPERTORY.getStockUp())) {
                    throw new ServiceException(WmsErrorCode.WMS_COMMITMENT_SUMMARY_INVALID, sku.getSkuPdId());
                }
                linesByOrder.computeIfAbsent(product.getSaleOrderId(), key -> new ArrayList<>())
                        .add(new AllocationLine(sourceProductId, product.getPdId(),
                                sku.getSkuPdId(), bucket.stockUpType(), bucket.directQty(),
                                executionProductId, product.getOutboundDeliveryProductId(), "DIRECT"));
            }
        }
        if (linesByOrder.isEmpty()) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, base.getBillCode());
        }
        CostContextDto costContext = new CostContextDto();
        costContext.setCostMethod(allocationSupport.costMethod(base.getOrgId()));
        costContext.setCurrency(base.getCurrencyName());
        // 按销售订单拆分构造组合动作请求：占用身份与关联合同锚定各自子单，操作号按订单派生；
        // 全部构造完成后并入同一 Saga 登记（活动业务键按出库单维度互斥），成本上下文合并全部行
        List<WarehouseOperationReqDto<DirectAllocatePickAndOutboundReqDto>> requests = new ArrayList<>();
        List<AllocationLine> allLines = new ArrayList<>();
        for (Map.Entry<Long, List<AllocationLine>> group : linesByOrder.entrySet()) {
            OrderAllocationIdentity identity = identitiesByOrder.get(group.getKey());
            DirectAllocatePickAndOutboundReqDto data = new DirectAllocatePickAndOutboundReqDto();
            data.setReservationBill(reservationBill(identity.sourceBase()));
            data.setExecutionBill(executionBill(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue(), execution.getBillId(),
                    execution.getBillCode(), execution.getPreparedBy()));
            // 分配节点为出运计划，拣货及出库节点为出库单；两种身份独立冻结，重试复用原报文。
            data.setAllocationExecutionBill(allocationSupport.invoiceExecutionBill(base));
            data.setBatchId(allocationSupport.operationId("DIRECT-PICK-BATCH", execution.getBillId())
                    + "-" + group.getKey());
            data.setItems(group.getValue().stream()
                    .map(line -> allocationSupport.directCompositeItem(identity.sourceBase(), line)).toList());
            data.setCostContext(costContext);
            String operationId = "ERP-WMS-INVOICE-DIRECT-" + execution.getBillId() + "-" + group.getKey();
            requests.add(operation(operationId, base.getOrgId(),
                    effectiveAt(execution.getUpdateTime(), execution.getBillCode()), data));
            allLines.addAll(group.getValue());
            log.info("出运计划直发库存自动分配、拣货和出库请求已冻结，invoiceId={}, outboundId={}, saleOrderId={}, operationId={}",
                    base.getInvoiceId(), execution.getBillId(), group.getKey(), operationId);
        }
        InvoiceOutboundSagaContext context = allocationSupport.buildDirectOutboundSagaContext(base, execution,
                allLines);
        invoiceOutboundSagaService.register(execution.getBillId(), execution.getBillCode(),
                WmsActionTypeEnum.DIRECT_ALLOCATE_PICK_AND_OUTBOUND, requests, context);
    }

    private AllocationRecommendReqDto recommendRequest(WmsInvoiceBase base,
                                                       Map<Long, List<AllocationLine>> linesByOrder,
                                                       Map<Long, OrderAllocationIdentity> identitiesByOrder) {
        AllocationRecommendReqDto request = new AllocationRecommendReqDto();
        request.setOrgId(base.getOrgId());
        // 请求级占用身份仅满足必填校验，合并单每行携带各自销售订单身份覆盖（见下方 item）
        request.setReservationBill(reservationBill(base));
        List<AllocationRecommendItemDto> items = new ArrayList<>();
        for (Map.Entry<Long, List<AllocationLine>> group : linesByOrder.entrySet()) {
            ReservationBillInfoDto orderReservationBill =
                    reservationBill(identitiesByOrder.get(group.getKey()).sourceBase());
            for (AllocationLine line : group.getValue()) {
                AllocationRecommendItemDto item = new AllocationRecommendItemDto();
                item.setReservationBill(orderReservationBill);
                item.setReservationBillProduct(reservationProduct(line));
                item.setPdId(line.pdId());
                item.setSkuPdId(line.skuPdId());
                item.setWarehouseType(WarehouseTypeEnum.STANDARD.getValue());
                item.setStockUpType(line.stockUpType());
                item.setDemandQuantity(line.quantity());
                items.add(item);
            }
        }
        request.setAllocationItems(items);
        return request;
    }

    private AllocationSaveReqDto saveRequest(ReservationBillInfoDto bill,
                                             ExecutionBillInfoDto executionBill,
                                             List<AllocationLine> lines,
                                             AllocationRecommendRespDto recommendation) {
        AllocationSaveReqDto request = new AllocationSaveReqDto();
        request.setReservationBill(bill);
        request.setExecutionBill(executionBill);
        List<AllocationDemandItemDto> demands = new ArrayList<>();
        for (AllocationLine line : lines) {
            AllocationDemandItemDto demand = new AllocationDemandItemDto();
            demand.setReservationBillProduct(reservationProduct(line));
            demand.setExecutionBillProduct(executionProduct(line));
            demand.setPdId(line.pdId());
            demand.setSkuPdId(line.skuPdId());
            demand.setStockUpType(line.stockUpType());
            demand.setDemandQuantity(line.quantity());
            demands.add(demand);
        }
        request.setDemandItems(demands);
        // 推荐结果覆盖合并单全部销售订单行；本方法按订单分组调用，货源明细只取本组行，
        // 其它订单的推荐 item 不属于本次保存请求（组内行缺推荐视为数据不一致直接失败）
        Map<String, AllocationRecommendItemRespDto> recommendByLine = new HashMap<>();
        for (AllocationRecommendItemRespDto item : recommendation.getItems()) {
            if (recommendByLine.put(item.getLineKey(), item) != null) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, item.getLineKey());
            }
        }
        List<AllocationSourceItemDto> sources = new ArrayList<>();
        for (AllocationLine line : lines) {
            AllocationRecommendItemRespDto item = recommendByLine.get(line.lineKey());
            if (item == null || CollUtil.isEmpty(item.getAllocationItems())) {
                throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, line.lineKey());
            }
            for (var source : item.getAllocationItems()) {
                AllocationSourceItemDto target = new AllocationSourceItemDto();
                target.setReservationBillProduct(reservationProduct(line));
                target.setExecutionBillProduct(executionProduct(line));
                target.setPdId(line.pdId());
                target.setSkuPdId(line.skuPdId());
                target.setWarehouseType(source.getWarehouseType());
                target.setWarehouseId(source.getWarehouseId());
                target.setPositionId(source.getPositionId());
                target.setSystemBatchNo(source.getSystemBatchNo());
                target.setExternalBatchNo(source.getExternalBatchNo());
                target.setAllocationQuantity(source.getAllocationQuantity());
                sources.add(target);
            }
        }
        request.setAllocationItems(sources);
        return request;
    }

    private <T> T requireRemoteData(BaseResult<T> result) {
        if (result == null || !result.isSuccess()) {
            if (result != null) {
                throw new ServiceException(result.errorCode(), result.getArgs());
            }
            throw new ServiceException(WmsErrorCode.WMS_REMOTE_EMPTY_RESPONSE);
        }
        if (result.getData() == null) {
            throw new ServiceException(WmsErrorCode.WMS_REMOTE_EMPTY_RESPONSE);
        }
        return result.getData();
    }

    private <T> WarehouseOperationReqDto<T> operation(String operationId, Long orgId,
                                                     LocalDateTime effectiveAt, T data) {
        WarehouseOperationReqDto<T> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId);
        request.setOrgId(orgId);
        request.setEffectiveAt(effectiveAt);
        request.setData(data);
        return request;
    }

    private LocalDateTime effectiveAt(Long epochMillis, Object billRef) {
        if (epochMillis == null) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, billRef);
        }
        return LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(epochMillis),
                java.time.ZoneId.of("Asia/Shanghai"));
    }

    private LocalDateTime effectiveAt(Date time, Object billRef) {
        if (time == null) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, billRef);
        }
        return LocalDateTime.ofInstant(time.toInstant(), java.time.ZoneId.of("Asia/Shanghai"));
    }

    private ExecutionBillInfoDto executionBill(Integer billType, Long billId, String billCode, Long creatorId) {
        ExecutionBillInfoDto bill = new ExecutionBillInfoDto();
        bill.setExecutionBillType(billType);
        bill.setExecutionBillId(billId);
        bill.setExecutionBillCode(billCode);
        bill.setExecutionBillCreatorId(creatorId);
        return bill;
    }

    private ReservationBillProductInfoDto reservationProduct(AllocationLine line) {
        ReservationBillProductInfoDto product = new ReservationBillProductInfoDto();
        product.setReservationBillPdId(line.sourceProductId());
        product.setLineKey(line.lineKey());
        return product;
    }

    private ExecutionBillProductInfoDto executionProduct(AllocationLine line) {
        ExecutionBillProductInfoDto product = new ExecutionBillProductInfoDto();
        product.setExecutionBillPdId(line.executionProductId());
        product.setLineKey(line.lineKey());
        return product;
    }

    private RelatedOrderInfoDto relatedOrder(WmsInvoiceBase base, AllocationLine line) {
        RelatedOrderInfoDto order = new RelatedOrderInfoDto();
        order.setRelatedOrderType(base.getSourceOrderType());
        order.setRelatedOrderId(base.getSourceOrderId());
        order.setRelatedOrderLineId(line.sourceProductId());
        order.setRelatedOrderCode(base.getSourceOrderCode());
        order.setRelatedOrderCreatorId(base.getSourceCreateBy());
        return order;
    }

    private Map<Long, Long> sourceProductByPd(WmsInvoiceBase base) {
        Map<Long, List<Long>> sourceLines = loadSourceProductLines(base);
        Map<Long, Long> result = new HashMap<>();
        for (Map.Entry<Long, List<Long>> entry : sourceLines.entrySet()) {
            if (entry.getValue().size() != 1) {
                throw new ServiceException(WmsErrorCode.WMS_SOURCE_PRODUCT_AMBIGUOUS,
                        base.getBillCode(), entry.getKey());
            }
            result.put(entry.getKey(), entry.getValue().get(0));
        }
        return result;
    }

    /**
     * 加载源单 SPU 产品 ID 到源单产品行 ID 集合的映射。
     *
     * <p>本方法在 SKU 循环等场景会被多次调用，仅查询行主键与 pdId 的轻量数据；
     * 禁止改回 getProductDetailListByOrderId 等详情查询，其内部会触发可用库存的 WMS 远程调用。</p>
     *
     * <p>合并单的产品来自多张销售或售后源单，主单 {@code sourceOrderId} 只记录其中一张，
     * 必须汇总全部子单的源单产品行，否则非首张源单的产品行缺失会导致分配失败。</p>
     *
     * @param base 出运计划单基本信息
     * @return key 为源单 SPU 产品 ID，value 为源单产品行 ID 集合
     */
    private Map<Long, List<Long>> loadSourceProductLines(WmsInvoiceBase base) {
        Map<Long, List<Long>> result = new HashMap<>();
        for (WmsInvoiceBase sourceBase : mergeSourceBases(base)) {
            loadOneSourceProductLines(sourceBase, result);
        }
        return result;
    }

    /**
     * 加载单张源单的 SPU 产品行映射。
     *
     * @param base   单张出运计划单（合并场景为子单）
     * @param result 汇总结果
     */
    private void loadOneSourceProductLines(WmsInvoiceBase base, Map<Long, List<Long>> result) {
        if (Objects.equals(base.getSourceOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            // 轻量查询：仅回填 pdId，不查产品详情、主图和可用库存
            bizDomesticOrderProductService.listPdLightweightByOrderId(base.getSourceOrderId())
                    .forEach(product -> result.computeIfAbsent(product.getPdId(), key -> new ArrayList<>()).add(product.getId()));
        } else if (Objects.equals(base.getSourceOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            // 轻量查询：仅回填 pdId，不查产品详情、主图和可用库存
            bizExportOrderProductService.listPdLightweightByOrderId(base.getSourceOrderId())
                    .forEach(product -> result.computeIfAbsent(product.getPdId(), key -> new ArrayList<>()).add(product.getId()));
        } else if (Objects.equals(base.getSourceOrderType(), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            bizAfterSalesOrderProductSpuService.list(new LambdaQueryWrapper<BizAfterSalesOrderProductSpu>()
                            .eq(BizAfterSalesOrderProductSpu::getBillId, base.getSourceOrderId()))
                    .forEach(product -> result.computeIfAbsent(product.getPdId(), key -> new ArrayList<>()).add(product.getId()));
        }
    }

    /**
     * 按销售订单拆分的分配身份上下文：合并单每个子单各自持有占用四元组、
     * 源单行映射与出运产品行映射；普通单等价于单个子单。
     *
     * @param sourceBase            子单源单（销售/售后订单）
     * @param sourceProductByPd     源单 SPU 产品行映射（pdId → 源单产品行 ID）
     * @param executionProductByPd  出运计划执行行映射（pdId → 出运产品行 ID）
     */
    private record OrderAllocationIdentity(WmsInvoiceBase sourceBase,
                                           Map<Long, Long> sourceProductByPd,
                                           Map<Long, Long> executionProductByPd) {
    }

    /**
     * 构建按销售订单隔离的分配身份：占用四元组取各子单的源单身份（合并单子单源单类型一致），
     * 执行行锚定出运计划单产品行；同订单同产品出现多个出运行视为脏数据直接拒绝。
     *
     * @param base            出运计划单（合并场景为母单）
     * @param invoiceProducts 出运计划单产品行
     * @return key 为销售订单 ID
     */
    private Map<Long, OrderAllocationIdentity> orderAllocationIdentities(WmsInvoiceBase base,
                                                                         List<WmsInvoiceProduct> invoiceProducts) {
        Map<Long, OrderAllocationIdentity> identitiesByOrder = new LinkedHashMap<>();
        for (WmsInvoiceBase sourceBase : mergeSourceBases(base)) {
            // 身份键取销售订单域：售后补发链路产品行携带原销售订单号，键随产品行口径
            Long identityKey = allocationSupport.orderIdentityKey(sourceBase);
            // 同键多源单（如同一销售订单的销售单与售后补发单合并发货）无法按订单拆分占用身份，直接拒绝
            if (identitiesByOrder.putIfAbsent(identityKey, new OrderAllocationIdentity(sourceBase,
                    allocationSupport.sourceProducts(sourceBase), new HashMap<>())) != null) {
                throw new ServiceException(WmsErrorCode.WMS_ORDER_IDENTITY_CONFLICT, identityKey);
            }
        }
        for (WmsInvoiceProduct product : invoiceProducts) {
            // 行身份按产品行关联销售订单解析：身份键统一销售订单域，售后补发链路携带原销售订单号
            OrderAllocationIdentity identity = identitiesByOrder.get(product.getSaleId());
            if (identity == null) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN,
                        base.getBillCode(), product.getSaleId());
            }
            Long previous = identity.executionProductByPd()
                    .putIfAbsent(product.getPdId(), product.getInvoiceProductId());
            if (previous != null && !previous.equals(product.getInvoiceProductId())) {
                throw new ServiceException(WmsErrorCode.WMS_SOURCE_PRODUCT_AMBIGUOUS,
                        base.getBillCode(), product.getPdId());
            }
        }
        return identitiesByOrder;
    }

    /**
     * 获取源单产品行的加载范围：合并单返回全部子单，普通单返回自身。
     *
     * @param base 出运计划单
     * @return 参与加载源单产品行的单据集合
     */
    private List<WmsInvoiceBase> mergeSourceBases(WmsInvoiceBase base) {
        if (!Objects.equals(base.getInvoiceType(), BizOrderRelateTypeEnum.MERGE.getValue())) {
            return List.of(base);
        }
        List<WmsInvoiceBase> children = Optional.ofNullable(base.getChildren()).orElseGet(List::of);
        if (CollUtil.isEmpty(children)) {
            children = this.list(new LambdaQueryWrapper<WmsInvoiceBase>()
                    .eq(WmsInvoiceBase::getParentId, base.getInvoiceId()));
        }
        if (CollUtil.isEmpty(children)) {
            throw new ServiceException(WmsErrorCode.WMS_MERGE_CHILDREN_MISSING, base.getInvoiceId());
        }
        return children;
    }

    record AllocationLine(Long sourceProductId, Long pdId, Long skuPdId, Integer stockUpType,
                                 BigDecimal quantity, Long executionProductId, Long outboundProductId,
                                 String branch) {
        String lineKey() {
            return sourceProductId + ":" + skuPdId + ":" + stockUpType + ":" + executionProductId + ":" + branch;
        }
    }

    /**
     * 出运计划作废时，登记普通仓库存的整单冲销任务：冲销出库→撤销拣货→取消分配。
     * 出库记录对应出库单（类型9），按拣配单（类型19）查询会漏掉实际出库记录，导致货未退回库存，后续入库冲销无法继续（TX-132）。
     * 复用撤回的动作40，由WMS按实际出库、拣货和分配记录计算各步数量；成功后通知等待中的入库冲销任务尽快重试。
     *
     * @param invoiceIds 出运计划单 ID 集合
     * @return 本事务登记的冲销任务ID集合，供清理拣配单时排除自身
     */
    public List<Long> cancelRemoteAllocations(List<Long> invoiceIds) {
        // 单批次入口无前置登记，走空映射的幂等复用版，行为与历史口径一致
        return this.cancelRemoteAllocations(invoiceIds, new HashMap<>());
    }

    /**
     * 出运计划作废时登记普通仓库存冲销，同一事务已登记过的单据复用原任务。
     * 销售变更可能先在供货计划处理时登记冲销，之后更新出运单时再次调用本方法。使用调用方保存的单据与任务对应表避免重复登记，防止把本事务自己的任务误判为其他未结束任务。
     * 返回全部涉及的任务ID，包括复用的任务，供后续清理拣配单时排除本事务任务。
     *
     * @param invoiceIds           出运计划单 ID 集合
     * @param registeredByInvoice 本事务已登记冲销 Saga 的单据映射（invoiceId -&gt; sagaId），调用方初始化空映射并跨多次调用复用
     * @return 本次涉及的全部冲销 Saga 实例 ID 集合
     */
    public List<Long> cancelRemoteAllocations(List<Long> invoiceIds, Map<Long, Long> registeredByInvoice) {
        if (CollUtil.isNotEmpty(invoiceIds)) {
            for (Long invoiceId : invoiceIds.stream().filter(Objects::nonNull).distinct().toList()) {
                // 本事务已登记冲销的单据复用原任务，避免将自己的任务误判为其他未结束操作。
                if (registeredByInvoice.containsKey(invoiceId)) {
                    continue;
                }
                WmsInvoiceBase invoice = baseMapper.queryDetail(invoiceId);
                if (invoice == null) {
                    continue;
                }
                // 与撤回共用 REVOKE 事件和 businessId 的互斥口径，活动 Saga 未收敛前禁止再次登记
                if (invoiceRevokeSagaService.isRevokeActive(invoiceId)) {
                    throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
                }
                registeredByInvoice.put(invoiceId, invoiceRevokeSagaService.registerCancel(
                        invoiceRevokePlanService.build(invoice, List.of(invoice))));
            }
        }
        return List.copyOf(registeredByInvoice.values());
    }

    /**
     * 出运计划关闭时，登记普通仓撤拣及取消分配任务。
     * 保留已出库数量，只撤销已拣未出库数量并取消未拣分配。复用动作40，由WMS按实际记录计算各拣配单应撤销的数量，避免旧处理按拣配单查询出库记录而漏处理（TX-132）。
     *
     * @param invoiceIds 出运计划单 ID 集合
     * @return 本事务登记的任务ID集合，供清理拣配单时排除自身
     */
    public List<Long> closeRemoteAllocations(List<Long> invoiceIds) {
        if (CollUtil.isEmpty(invoiceIds)) {
            return List.of();
        }
        List<Long> registeredSagaIds = new ArrayList<>();
        for (Long invoiceId : invoiceIds.stream().filter(Objects::nonNull).distinct().toList()) {
            WmsInvoiceBase invoice = baseMapper.queryDetail(invoiceId);
            if (invoice == null) {
                continue;
            }
            // 与撤回/作废冲销共用 REVOKE 事件和 businessId 的互斥口径，活动 Saga 未收敛前禁止再次登记
            if (invoiceRevokeSagaService.isRevokeActive(invoiceId)) {
                throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
            }
            registeredSagaIds.add(invoiceRevokeSagaService.registerClose(
                    invoiceRevokePlanService.buildClose(invoice, List.of(invoice))));
        }
        return registeredSagaIds;
    }

    public WmsPackingAllocationCheckRespVo checkPackingAllocation(Long packingId) {
        return allocationSupport.checkPackingAllocation(packingId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void physicalDelete(List<Long> invoiceIds) {
        if (CollUtil.isEmpty(invoiceIds)) {
            return;
        }
        wmsInvoiceProductSkuService.deleteByInvoiceIdList(invoiceIds);
        wmsInvoiceProductService.deleteByInvoiceIdList(invoiceIds);
        bizOrderTransPlanService.deleteByBillIds(invoiceIds);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(invoiceIds, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        orderTraceService.delete(invoiceIds);
        baseMapper.physicalDelete(invoiceIds);
    }
}
