package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.controller.BizSaleOrderCommonService;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.dao.BizExportOrderBaseMapper;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizExportMark;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderCollectionPlan;
import com.huake.erp.business.entity.BizExportOrderFinance;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizExportOrderProductDetailRespVo;
import com.huake.erp.business.entity.BizExportOrderTrade;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.BizSaleQuotationExpense;
import com.huake.erp.business.entity.BizSaleQuotationFinance;
import com.huake.erp.business.entity.BizSaleQuotationProduct;
import com.huake.erp.business.entity.BizSaleQuotationSheetBase;
import com.huake.erp.business.entity.sale.BizSaleOrderChange;
import com.huake.erp.business.enums.BizOrderDeliveryDateTypeEnum;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizSchemeNameEnum;
import com.huake.erp.business.enums.BizTradeTermNameEnum;
import com.huake.erp.business.enums.SalesOrderProductTypeEnum;
import com.huake.erp.business.service.inq.InqSaleInquiryRelationService;
import com.huake.erp.business.service.inq.annotation.InqAggregateWrite;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.service.print.ExcelFileCheckService;
import com.huake.erp.business.service.printutils.HtmlToPdfUtils;
import com.huake.erp.business.service.sale.BizExportOrderBaseVersionService;
import com.huake.erp.business.service.sale.BizSaleOrderChangeService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.JhStringUtil;
import com.huake.erp.business.util.PackageCalcUtil;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.util.serializer.BizSaleOrderCommonUtil;
import com.huake.erp.business.vo.req.AdvancedVo;
import com.huake.erp.business.vo.req.BizCostManageVo;
import com.huake.erp.business.vo.req.BizExportOrderCoordinatorReqVo;
import com.huake.erp.business.vo.req.BizExportOrderHistoryPriceReqVo;
import com.huake.erp.business.vo.req.BizExportOrderSelVo;
import com.huake.erp.business.vo.req.BizExportOrderUpsertVo;
import com.huake.erp.business.vo.req.BizMarkEditVo;
import com.huake.erp.business.vo.req.BizOrderTransPlanEditVo;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.business.vo.resp.BizExportGiveawayPageVo;
import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.business.vo.resp.BizExportOrderDetailOtherPrintVo;
import com.huake.erp.business.vo.resp.BizExportOrderDetailPrintVo;
import com.huake.erp.business.vo.resp.BizExportOrderDetailVo;
import com.huake.erp.business.vo.resp.BizExportOrderHistoryPriceRespVo;
import com.huake.erp.business.vo.resp.BizExportOrderVo;
import com.huake.erp.business.vo.resp.BizGenerateInquiryQuotationVo;
import com.huake.erp.business.vo.resp.BizGiveawayOrderBasePageVo;
import com.huake.erp.business.vo.resp.BizSaleFollowerRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductAndCostRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductCountResp;
import com.huake.erp.business.vo.resp.BizSaleOrderProductCountVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.PrintContext;
import com.huake.erp.common.tools.util.PrintContextHolder;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.service.BizCommonService;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.service.CrmCustomerDetailService;
import com.huake.erp.crm.service.CrmValueCommonService;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.req.FmsOtherReceiptChoiceBillPageVo;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptChoiceBillRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.BaseDataTypeConstants;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileBizTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.CheckPrintDataAttachmentVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysAuxiliary;
import com.huake.erp.model.system.entity.SysBaseData;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.enums.AttachmentTypeEnum;
import com.huake.erp.model.system.enums.PrintExtEnum;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysGeographicalCountryService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysDeptVo;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.service.WmsDeclarationDocumentsService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.vo.resp.BizSaleOrderCollectionPlanSelRespVo;
import com.huake.erp.workflow.service.PcsHiAssigneeService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.apache.commons.math3.util.Pair;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.model.base.constants.FileConstants.PRODUCT_SPECIFICATION_BOOK;
import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 出口订单基础信息 服务实现类
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Service("bizExportOrderBaseService")
@Slf4j
@PrintTemplateData(billType = SysRuleBillCodeEnum.EXPORT_ORDERS, dataCode = "export")
@FileObjTypeData(objType = {FileObjTypeEnum.EXPORT_ORDER})
public class BizExportOrderBaseService extends ServiceImpl<BizExportOrderBaseMapper, BizExportOrderBase>
        implements IBizPrintService, IFileObjService {
    @Resource
    private BizSaleOrderCommonService bizSaleOrderCommonService;

    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private com.huake.erp.fms.service.filing.FmsTaxRefundFilingMaterialTriggerService filingMaterialTriggerService;
    @Resource
    private BizExportOrderBaseService selfService;
    @Resource
    private BizSaleOrderCompleteJudgeService saleOrderCompleteJudgeService;
    @Resource
    private BizExportOrderProcessService exportOrderProcessService;
    @Resource
    private CrmCustomerDetailService customerDetailService;
    @Resource
    private CrmValueCommonService crmValueCommonService;
    @Resource
    private SysContactService sysContactService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SysBaseDataService baseDataService;
    @Resource
    private SysAuxiliaryService baseAuxiliaryService;
    @Resource
    private BizExportOrderProductService bizExportOrderProductService;
    @Resource
    private BizCostService bizCostService;
    @Resource
    private BizExportOrderTradeService bizExportOrderTradeService;
    @Resource
    private BizExportOrderFinanceService bizExportOrderFinanceService;
    @Resource
    private BizExportOrderCollectionPlanService bizExportOrderCollectionPlanService;
    @Resource
    private BizExportMarkService bizExportMarkService;
    @Resource
    private BizOrderTransPlanService bizOrderTransPlanService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private BizSaleQuotationSheetService bizSaleQuotationSheetService;
    @Resource
    private BizSaleQuotationProductService bizSaleQuotationProductService;
    @Resource
    private BizSaleQuotationExpenseService bizSaleQuotationExpenseService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private BizOrderLetterCreditService bizOrderLetterCreditService;
    @Resource
    private BizOrderDefinitionService bizOrderDefinitionService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private BizGiveawayOrderBaseService giveawayOrderBaseService;
    @Resource
    private BizValidService validService;
    @Resource
    private PcsHiAssigneeService pcsHiAssigneeService;
    @Resource
    private ExcelFileCheckService fileCheckService;
    @Resource
    private BizSaleQuotationSheetService quotationSheetService;
    @Resource
    private SysGeographicalCountryService countryService;
    @Resource
    private BizSaleQuotationFinanceService financeService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizSaleOrderService saleOrderService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;
    @Resource
    private WmsDeclarationDocumentsService declarationDocumentsService;
    @Resource
    private InqSaleInquiryRelationService saleInquiryRelationService;
    @Resource
    private BizCommonService bizCommonService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private BizSaleOrderChangeService saleOrderChangeService;
    @Resource
    private BizExportOrderBaseVersionService exportOrderBaseVersionService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;


    /**
     * 根据客户ID、起始时间、单据类型获取本位币总额累加值
     *
     * @param customerIds
     * @param beginDate
     * @param endDate
     * @param documentStatus
     * @return
     */
    public BigDecimal sumBaseCurrencyOrderAmount(List<Long> customerIds, Date beginDate, Date endDate, List<Integer> documentStatus) {
        if (CollectionUtils.isEmpty(customerIds)) {
            return BigDecimal.ZERO;
        }

        AtomicReference<BigDecimal> baseCurrencyOrderAmountTotal = new AtomicReference<>(BigDecimal.ZERO);
        List<List<Long>> customerIdPartition = Lists.partition(customerIds, NumberConstants.TWO_THOUSAND);
        customerIdPartition.forEach(customerIdPartitionTmp -> {
            BigDecimal baseCurrencyOrderAmount = baseMapper.sumBaseCurrencyOrderAmount(customerIdPartitionTmp, beginDate, endDate, documentStatus);
            if (ObjectUtils.isEmpty(baseCurrencyOrderAmount)) {
                baseCurrencyOrderAmount = BigDecimal.ZERO;
            }
            baseCurrencyOrderAmountTotal.set(baseCurrencyOrderAmountTotal.get().add(baseCurrencyOrderAmount));
        });

        return baseCurrencyOrderAmountTotal.get();
    }

    /**
     * 出口订单中文模板打印参数封装
     *
     * @param orderId 业务数据ID
     * @return 打印需要的数据
     */
    @Override
    public PrintModel getPrintData(Long orderId) {
        PrintContext printContext = PrintContextHolder.getContext();
        String versionStr = printContext != null ? printContext.getVersionStr() : null;
        BaseResult<BizExportOrderDetailVo> orderBase;
        if (versionStr != null && !"v1".equalsIgnoreCase(versionStr)) {
            orderBase = getOrderById(orderId, versionStr);
        } else {
            orderBase = getOrderById(orderId);
        }
        if (!orderBase.isSuccess()) {
            return null;
        }

        BizExportOrderDetailVo data = orderBase.getData();
        BizExportOrderDetailPrintVo result = new BizExportOrderDetailPrintVo();
        BeanUtil.copyProperties(data, result);
        BizExportOrderVo exportOrderVo = data.getBase();
        result.setInvoiceId(orderId);
        result.setPrintOrgId(exportOrderVo.getOrgId());
        result.setPrintUserId(exportOrderVo.getPreparedBy());

        result.setPrintSaleUserId(exportOrderVo.getPreparedBy());
        result.setPrintCustomerId(exportOrderVo.getCustomerId());
        result.setPrintCustomerContactId(exportOrderVo.getContactId());
        result.setOrderFlowStatus(exportOrderVo.getFlowState());
        result.setIsEnableApproval(BizCommonCheckUtils.isEnableApproval(exportOrderVo.getInstanceId()));

        // 产品信息处理
        handlerProducts(result.getProducts());

        BizExportOrderDetailOtherPrintVo otherPrintVo = new BizExportOrderDetailOtherPrintVo();
        List<BizOrderTransPlanCard> transPlanCards = data.getTransPlanCards();
        if (CollUtil.isNotEmpty(transPlanCards)) {
            // TODO: 2024/11/1 待确认
            BizOrderTransPlanCard first = CollUtil.getFirst(transPlanCards);
            if (CollUtil.isNotEmpty(first.getTransPlans())) {
                BizOrderTransPlan orderTransPlan = first.getTransPlans().stream().filter(tran ->
                                Objects.equals(tran.getTransportationModeId(),
                                        BizSchemeNameEnum.CUSTOMER_SHIPPING_ADDRESS.getValue()))
                        .findFirst().orElse(null);
                BeanUtil.copyProperties(orderTransPlan, otherPrintVo);
            }
        }

        // 交易信息 - 贸易术语名称
        Integer tradeTerm = Optional.of(result).map(BizExportOrderDetailPrintVo::getTrade)
                .map(BizExportOrderTrade::getTradeTerm)
                .orElse(NumberConstants.ZERO);
        otherPrintVo.setTradeTermName(BizTradeTermNameEnum.getDescByValue(tradeTerm));

        // 条款内容
        BizExportOrderTrade trade = result.getTrade();
        if (Objects.nonNull(trade)) {
            String content = StringUtils.isNotBlank(trade.getClauseContent()) ? trade.getClauseContent() : StringUtils.EMPTY;
            String replenishContent = StringUtils.isNotBlank(trade.getReplenishClauseContent())
                    ? trade.getReplenishClauseContent() : StringUtils.EMPTY;
            String clauseContent = String.join(StringUtils.EMPTY, content, replenishContent);
            otherPrintVo.setClauseContent(clauseContent);

            // 补充条款为空时设置为/
            if (StringUtils.isBlank(replenishContent)) {
                trade.setReplenishClauseContent(StrUtil.SLASH);
            }
        }

        // 金额大写处理
        BigDecimal orderAmount = Optional.of(result)
                .map(BizExportOrderDetailPrintVo::getBase)
                .map(BizExportOrderBase::getTotalOrderAmount).orElse(null);
        if (Objects.nonNull(orderAmount)) {
            result.getBase().setTotalOrderAmountInWords(HtmlToPdfUtils.convertToChinese((orderAmount)));
        }

        // 体积优先取【包装方式(产品包装快照)】中已维护的体积值；
        // 仅当包装方式体积为空时，才按 长×宽×高 兜底计算，避免覆盖包装方式维护的体积
        // 打印展示总体积 = 单件体积 × 包装件数，包装件数已在 handlerProducts 中按同数量口径填充
        result.getProducts().forEach(product -> {
            if (Objects.isNull(product.getVolume())
                    && Objects.nonNull(product.getHeight())
                    && Objects.nonNull(product.getWidth())
                    && Objects.nonNull(product.getLength())) {
                product.setVolume(product.getHeight().multiply(product.getWidth()).multiply(product.getLength()));
            }
            product.setVolume(PackageCalcUtil.calcTotalVolume(product.getQuantity(), product.getPackageCount(), product.getVolume()));
        });
        result.setOtherInfo(otherPrintVo);
        handlerCurrencySymbol(result);
        return result;
    }

    @Override
    public List<String> specialFields() {
        return Lists.newArrayList("本单数据源-交易信息-交货日期中文", "本单数据源-交易信息-交货日期英文");
    }

    @Override
    public String specialProcessingFields(JSONObject obj, String printKey) {
        //如果是交易日期 交货日期类型： 0:指定日期 1:预付款到帐 2:尾款到账
        if (StringUtils.equals(printKey, "本单数据源-交易信息-交货日期中文")) {

            JSONObject tradeObj = obj.getJSONObject("本单数据源-交易信息");
            Integer deliveryDateType = tradeObj.getInteger("deliveryDateType");
            if (Objects.nonNull(deliveryDateType)) {
                if (deliveryDateType == 0) {
                    //0:指定日期
                    Date date = tradeObj.getDate("deliveryDate");
                    return DateUtil.format(date, "yyyy-MM-dd");
                } else if (deliveryDateType == 1) {
                    //1:预付款到帐
                    Integer day = tradeObj.getInteger("day");
                    return "预付款到账后" + day + "个自然日内";
                } else {
                    //2:尾款到账
                    Integer day = tradeObj.getInteger("day");
                    return "全款到账后" + day + "个自然日内";
                }
            } else {
                return StringUtils.EMPTY;
            }
        } else if (StringUtils.equals(printKey, "本单数据源-交易信息-交货日期英文")) {

            JSONObject tradeObj = obj.getJSONObject("本单数据源-交易信息");
            Integer deliveryDateType = tradeObj.getInteger("deliveryDateType");
            if (Objects.nonNull(deliveryDateType)) {
                if (deliveryDateType == 0) {
                    //0:指定日期
                    Date date = tradeObj.getDate("deliveryDate");
                    return DateUtil.format(date, "yyyy-MM-dd");
                } else if (deliveryDateType == 1) {
                    //1:预付款到帐
                    Integer day = tradeObj.getInteger("day");
                    return "within " + day + " days after receive the initial payment";
                } else {
                    //2:尾款到账
                    Integer day = tradeObj.getInteger("day");
                    return "within " + day + " days after receive the full payment";
                }
            } else {
                return StringUtils.EMPTY;
            }
        } else {
            return obj.getString(printKey);
        }
    }

    /**
     * 获取打印/下载模板附件信息
     *
     * @param orderId            订单id
     * @param attachmentTypeEnum 附件类型
     * @return 附件信息
     */
    @Override
    public List<BizFileResp> getAttachment(Long orderId, AttachmentTypeEnum attachmentTypeEnum) {
        // 订单不存在
        BizExportOrderBase orderBase = checkAndGetOrder(orderId);
        List<BizFileResp> result = Lists.newArrayList();
        if (Objects.isNull(orderBase)) {
            return result;
        }
        switch (attachmentTypeEnum) {
            case DOCUMENT_ATTACHMENT -> result.addAll(getOrderAttachment(orderId));
            case PRODUCT_ASSOCIATION_FILE -> result.addAll(getOrderProductAttachment(orderId));
            case ALL -> {
                result.addAll(getOrderAttachment(orderId));
                result.addAll(getOrderProductAttachment(orderId));
            }
            default -> log.info("出口订单打印模板数据错误");
        }
        return result;
    }

    /**
     * 处理打印订单中的单据编号和产品编码
     *
     * @param obj             json数据
     * @param orderCodeList   订单编号
     * @param productCodeList 产品编号
     */
    @Override
    public void dealPrintData(JSONObject obj, List<String> orderCodeList, List<String> productCodeList) {
        if (obj.containsKey("本单数据源-基础信息")) {
            String orderCode = obj.getJSONObject("本单数据源-基础信息").getString("本单数据源-基础信息-单据编号");
            orderCodeList.add(orderCode);
        }

        if (obj.containsKey("本单数据源-产品信息")) {
            JSONArray products = obj.getJSONArray("本单数据源-产品信息");
            List<String> codeList = Lists.newArrayList();
            for (int i = 0; i < products.size(); i++) {
                JSONObject product = products.getJSONObject(i);
                codeList.add(product.getString("本单数据源-产品信息-产品编码"));
            }
            if (CollUtil.isNotEmpty(codeList)) {
                String productNo = String.join("|", codeList);

                productCodeList.add(productNo);
            }
        }
    }

    /**
     * 检查打印单据是否包含附件
     *
     * @param orderId 单据id
     * @return true：包含 ，false：不包含
     */
    @Override
    public CheckPrintDataAttachmentVo checkPrintDataAttachment(Long orderId) {
        CheckPrintDataAttachmentVo attachmentVo = new CheckPrintDataAttachmentVo();
        List<String> corruptFileNames = Lists.newArrayList();
        BaseResult<BizExportOrderDetailVo> orderBase = getOrderById(orderId);
        BizExportOrderDetailVo vo = orderBase.getData();
        List<BizFileResp> bizFileRespList = vo.getBase().getFiles();

        //主单关联产品附件添加
        List<BizExportOrderProduct> products = bizExportOrderProductService.getProductDetailListByOrderId(orderId);
        List<Long> pdIds = products.stream().map(BizExportOrderProduct::getPdId).toList();
        List<BizFileResp> prodFiles = fileRelatedSearchService.queryFileRespByObj(pdIds, FileObjTypeEnum.RELEVANT_FILE.getObjType());
        if (CollUtil.isNotEmpty(prodFiles)) {
            bizFileRespList.addAll(prodFiles);
        }

        List<Boolean> isHasAttachmentList = Lists.newArrayList();
        for (BizFileResp fileResp : bizFileRespList) {
            //损坏的文件集合
            if (StringUtils.equalsAnyIgnoreCase("0.0KB", fileResp.getFileSize())) {
                corruptFileNames.add(fileResp.getFileRealName());
            } else {
                //预估打印后文件大小
                String fileRealName = fileCheckService.checkFileAndPdfPageNumber(fileResp);
                if (StringUtils.isNotEmpty(fileRealName)) {
                    corruptFileNames.add(fileRealName);
                    continue;
                }

                //判断是否有打印附件
                if (StringUtils.isNotEmpty(fileResp.getFileExt())) {
                    String ext = fileResp.getFileExt().toLowerCase();
                    if (!PrintExtEnum.checkValue(ext)) {
                        isHasAttachmentList.add(Boolean.FALSE);
                    } else {
                        isHasAttachmentList.add(Boolean.TRUE);
                    }
                } else {
                    String fileStoragePath = fileResp.getFileStoragePath();
                    String ext = JhStringUtil.getLastPartAfterDot(fileStoragePath);
                    if (!PrintExtEnum.checkValue(ext)) {
                        isHasAttachmentList.add(Boolean.FALSE);
                    } else {
                        isHasAttachmentList.add(Boolean.TRUE);
                    }
                }
            }
        }
        attachmentVo.setHasAttachment(isHasAttachmentList.contains(Boolean.TRUE));
        attachmentVo.setCorruptFileNames(corruptFileNames);
        return attachmentVo;
    }

    /**
     * 获得单据编号
     *
     * @param orderId 单据id
     * @return 单据编号
     */
    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        BizExportOrderBase orderBase = checkAndGetOrder(orderId);
        String orderCode = orderBase.getCode();
        BizExportOrderFinance finance = bizExportOrderFinanceService.getFinanceByExportOrdId(orderId);
        Long collectionAccountId = finance.getCollectionAccountId();

        BizExcelPrintCodeAccountVo vo = new BizExcelPrintCodeAccountVo();
        vo.setOrderCode(orderCode);
        vo.setCollectionAccountId(collectionAccountId);
        return vo;
    }


    /**
     * 获取列表分页数据数据
     *
     * @param orderSelVo 查询条件
     * @return 页面所需数据
     */
    public BaseResult<Page<BizExportOrderVo>> pageExportOrderBase(BizExportOrderSelVo orderSelVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(orderSelVo, user);
        Page<BizExportOrderVo> page = new Page<>(orderSelVo.getPageNum(),
                orderSelVo.getPageSize());
        orderSelVo.setNullChargeUser(CollUtil.isNotEmpty(orderSelVo.getChargeUserIdList()) && orderSelVo.getChargeUserIdList().contains(NullDefaultConstants.NULL_LONG));
        Page<BizExportOrderVo> crmCustomerListVoPage = baseMapper.pageExportOrder(page, orderSelVo);
        List<BizExportOrderVo> records = crmCustomerListVoPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            // 查询出口订单关联的赠品订单
            setGiveaway(records);
            // 设置协作人、制单人、跟单员名称信息
            setUserName(records);
            // 设置客户分管人信息
            crmValueCommonService.setChargeUserName(records.stream().filter(r -> Objects.nonNull(r.getCustomerId())).toList(),
                    BizExportOrderVo::getCustomerId, BizExportOrderVo::setChargeUsers);
        }
        return BaseResult.ofSuccess(crmCustomerListVoPage);
    }


    public BaseResult<BizSaleOrderProductCountResp> findListCorrelationQuantity(BizExportOrderSelVo reqVo) {
        AdvancedVo advanced = reqVo.getAdvanced();
        BizSaleOrderProductCountResp resp = new BizSaleOrderProductCountResp();
        if (StringUtils.isBlank(reqVo.getKeyword()) && (StringUtils.isBlank(advanced.getProductCode())
                && StringUtils.isBlank(advanced.getProductCnName())
                && StringUtils.isBlank(advanced.getProductCnMode()))) {
            return BaseResult.ofSuccess(resp);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<BizSaleOrderProductCountVo> allListNum = baseMapper.findAllListNum(reqVo, SecurityUtil.getUser().getUserId());
        if (CollUtil.isEmpty(allListNum)) {
            return BaseResult.ofSuccess(resp);
        }
        BigDecimal totalOrderCurrencyAmount = allListNum.stream()
                .map(vo -> Optional.ofNullable(vo.getOrderCurrencyAmount()).orElse(BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        resp.setOrderCurrencyAmount(totalOrderCurrencyAmount);
        List<Long> list = allListNum.stream().map(BizSaleOrderProductCountVo::getOrderId).distinct().toList();
        List<BizSaleOrderProductCountVo> productNumsByOrderIds = baseMapper.findProductNumsByOrderIds(list);
        BigDecimal totalProductNum = productNumsByOrderIds.stream()
                .map(vo -> Optional.ofNullable(vo.getProductCount()).orElse(BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        resp.setOrderAllProductCount(totalProductNum);
        if (ObjectUtil.isNull(advanced)) {
            return BaseResult.ofSuccess(resp);
        }
        if (ObjectUtil.isNotNull(advanced) && (StringUtils.isBlank(advanced.getProductCode())
                && StringUtils.isBlank(advanced.getProductCnName())
                && StringUtils.isBlank(advanced.getProductCnMode()))) {
            return BaseResult.ofSuccess(resp);
        }
        List<Long> orderIds = allListNum.stream().map(BizSaleOrderProductCountVo::getOrderId).toList();
        if (CollUtil.isEmpty(orderIds)) {
            return BaseResult.ofSuccess(resp);
        }
        List<BizSaleOrderProductCountVo> productNum = bizExportOrderProductService.findProductNum(orderIds, advanced);
        List<BizSaleOrderProductCountResp.HitProductInfo> hitProductInfos = new ArrayList<>();
        for (BizSaleOrderProductCountVo vo : productNum) {
            BizSaleOrderProductCountResp.HitProductInfo hitProductInfo = new BizSaleOrderProductCountResp.HitProductInfo();
            hitProductInfo.setOrderId(vo.getOrderId());
            hitProductInfo.setHitProductCurrencyAmount(vo.getOrderCurrencyAmount());
            hitProductInfo.setHitProductCount(vo.getProductCount());
            hitProductInfos.add(hitProductInfo);
        }
        resp.setHitProduct(hitProductInfos);
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 公共方法封装
     *
     * @param orderSelVo 查询条件
     * @param user
     */
    public void setData(BizExportOrderSelVo orderSelVo, SecurityUserInfo user) {
        orderSelVo.setOrgId(user.getOrgId());
        orderSelVo.setUserId(user.getUserId());
        if (Objects.nonNull(orderSelVo.getCreateTimeEnd())) {
            orderSelVo.setCreateTimeEnd(DateUtils.addDays(orderSelVo.getCreateTimeEnd(), NumberConstants.ONE));
        }
    }

    /**
     * 新增出口订单-数据清洗(防止复制单据时携带部分脏数据)
     *
     * @param orderUpsertVo 新增订单数据
     * @param quotationIds  前单id集合
     * @return 返回数据
     */
    public BaseResult<String> prepareInsert(BizExportOrderUpsertVo orderUpsertVo, List<Long> quotationIds) {
        orderUpsertVo.getBase().setSubmitDate(null);
        orderUpsertVo.getBase().setSubmitDateRate(null);
        return selfService.insert(orderUpsertVo, quotationIds);
    }

    /**
     * 新增出口订单数据
     *
     * @param orderUpsertVo 新增订单数据
     * @param quotationIds  前单id集合
     * @return 返回数据
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.EXPORT_ORDER, operateType = BizOrderOperateTypeEnum.INSERT)
    @InqAggregateWrite(adoptions = "#p0.inquiryQuotationVos", billType = BizSourceBillTypeEnum.EXPORT_ORDER)
    public BaseResult<String> insert(BizExportOrderUpsertVo orderUpsertVo, List<Long> quotationIds) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        BizExportOrderBase base = orderUpsertVo.getBase();
        boolean isGenerate = BizOrderSourceEnum.GENERATE.getValue().equals(base.getSource());
        BizSaleQuotationSheetBase quotationSheetBase = quotationSheetService.getById(base.getSourceOrderId());
        if (Objects.isNull(quotationSheetBase)) {
            base.setSource(BizOrderSourceEnum.CREATE.getValue());
            base.setSourceOrderId(null);
            base.setSourceOrderCode(null);
            isGenerate = false;
        } else {
            quotationIds = CollUtil.toList(quotationSheetBase.getQuotationId());
        }
        boolean quotationCompleted = Objects.nonNull(quotationSheetBase)
                && Objects.equals(BizOrderStatusEnum.COMPLETED.getValue(), quotationSheetBase.getSheetStatus());
        if (Objects.nonNull(quotationSheetBase)) {
            quotationSheetService.checkCanGenerateSaleOrderForSave(quotationSheetBase.getQuotationId());
        }
        // 设置订单价格
        setAmount(orderUpsertVo);
        if (Boolean.FALSE.equals(orderUpsertVo.getIsTemp()) && !user.isBaseVersion()) {
            validService.validWithAnno(orderUpsertVo, UpdateGroup.class);
            ErrorCodeModel errorCodeModel = checkOtherInfo(orderUpsertVo);
            if (Objects.nonNull(errorCodeModel)) {
                return BaseResult.ofFail(errorCodeModel);
            }

            BaseResult<String> result = checkData(orderUpsertVo, CollUtil.isNotEmpty(quotationIds));
            if (Objects.nonNull(result)) {
                return result;
            }
        }

        // 基本信息保存
        base.setOrgId(user.getOrgId());
        base.setDeliveryDate(getDeliveryDate(orderUpsertVo.getTrade()));
        base.setIsTemp(orderUpsertVo.getIsTemp());
        base.setId(IdWorker.getId());
        // 应收金额为0置无需收款
        exportOrderProcessService.applyNeedNotReceiptStatus(base, null);

        // 非暂存设置订单的新签/复购以及订单产品的新续类型
        updateContinuationType(base, orderUpsertVo.getProducts());

        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.EXPORT_ORDERS, BizSourceBillTypeEnum.EXPORT_ORDER, base.getId(),
                base.getCode(), user.getOrgId(), user.getTenantId());
        base.setCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));

        // 获取客户国家信息
        handlerCustomerInfo(base);
        save(base);
        if (isGenerate) {
            // 销售订单是否从销售报价单生成
            LambdaUpdateWrapper<BizSaleQuotationSheetBase> eq = new LambdaUpdateWrapper<BizSaleQuotationSheetBase>()
                    .eq(BizSaleQuotationSheetBase::getQuotationId, base.getSourceOrderId())
                    .set(BizSaleQuotationSheetBase::getSheetStatus, BizOrderStatusEnum.COMPLETED.getValue());
            if (!quotationCompleted && (Objects.isNull(quotationSheetBase.getInstanceId())
                    || quotationSheetBase.getInstanceId().equals(NumberConstants.LONG_ZERO)
                    || !Objects.equals(quotationSheetBase.getFlowState(), PcsFlowStateEnum.AGREED.getCode()))) {
                eq.set(BizSaleQuotationSheetBase::getFlowState, PcsFlowStateEnum.EMPTY.getCode());

            }
            bizSaleQuotationSheetService.update(eq);
        }
        // 产品信息保存
        bizExportOrderProductService.insertBatch(base.getId(), orderUpsertVo.getProducts(), isGenerate);

        // 费用信息保存
        handleCost(base.getId(), orderUpsertVo.getCost());

        // 交易信息
        bizExportOrderTradeService.insert(base.getId(), orderUpsertVo.getTrade());

        // 财务信息
        bizExportOrderFinanceService.insert(base.getId(), orderUpsertVo.getFinance());

        // 收款计划
        bizExportOrderCollectionPlanService.insertBatch(base.getId(), orderUpsertVo.getCollectionPlans());

        // 付款方式
        bizOrderDefinitionService.upsert(base.getId(), BizSourceBillTypeEnum.EXPORT_ORDER, orderUpsertVo.getDefinition());

        // 物流信息
        bizExportMarkService.insert(base.getId(), orderUpsertVo.getMark());

        // 信用证
        bizOrderLetterCreditService.upsert(base.getId(), orderUpsertVo.getLetterCredit());

        // 运输方案
        handleTransPlan(base.getId(), base.getCode(), orderUpsertVo.getTransPlanCard(), base.getCurrencyId(), base.getCurrencyName());

        // 附件信息
        sysFileService.updateFileRelated(orderUpsertVo.getFileReq(), base.getId());

        // 溯源信息增加
        generateTraceability(quotationIds, base.getId(), base.getCode(), orderUpsertVo.getInquiryQuotationVos());
        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(base.getId(), base.getCode(), orderUpsertVo.getWmsOrderRemark());
        // 回调销售询价单
        callbackInqSaleInquiry(orderUpsertVo, base);
        return BaseResult.ofSuccess(String.valueOf(base.getId()));
    }

    private void callbackInqSaleInquiry(BizExportOrderUpsertVo orderUpsertVo, BizExportOrderBase base) {
        List<BizGenerateInquiryQuotationVo> inquiryQuotationVos = orderUpsertVo.getInquiryQuotationVos();
        if (CollUtil.isEmpty(inquiryQuotationVos)) {
            log.warn("销售询价单生成销售出口订单回调，报价单产品信息为空 id {}", base.getId());
            return;
        }
        // 全批引用一次验证和落库，不能只取第一张询价单的归属。
        saleInquiryRelationService.addFromQuotations(inquiryQuotationVos, BizSourceBillTypeEnum.EXPORT_ORDER, base.getId());
    }


    /**
     * 修改
     *
     * @param orderUpsertVo 修改的数据
     * @return 返回数据
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizExportOrderBase.class, ids = "#orderUpsertVo.base.id")
    @InqAggregateWrite(bills = "#p0.base.id", billType = BizSourceBillTypeEnum.EXPORT_ORDER)
    public BaseResult<String> edit(BizExportOrderUpsertVo orderUpsertVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        boolean baseVersion = user.isBaseVersion();
        BizExportOrderBase base = orderUpsertVo.getBase();
        BaseResult<String> checkResult = checkBaseUpdate(base);
        if (Objects.nonNull(checkResult)) {
            return checkResult;
        }

        if (Boolean.FALSE.equals(orderUpsertVo.getIsTemp()) && !baseVersion) {
            validService.validWithAnno(orderUpsertVo, UpdateGroup.class);
            // 常规数据校验
            BaseResult<String> checkDataResult = checkData(orderUpsertVo, Boolean.FALSE);
            if (Objects.nonNull(checkDataResult)) {
                return checkDataResult;
            }
            ErrorCodeModel checkOtherResult = checkOtherInfo(orderUpsertVo);
            if (Objects.nonNull(checkOtherResult)) {
                return BaseResult.ofFail(checkOtherResult);
            }
        }

        // 将审核驳回的单子改为未提交
        if (PcsFlowStateEnum.REJECTED.getCode().equals(base.getFlowState())) {
            processOperation.disable(orderUpsertVo.getBase().getId());
        }

        Long orderId = base.getId();
        setDefaultNull(base);
        // 设置订单价格
        setAmount(orderUpsertVo);

        // 非暂存设置订单的新签/复购以及订单产品的新续类型
        this.updateContinuationType(base, orderUpsertVo.getProducts());

        Date deliveryDate = getDeliveryDate(orderUpsertVo.getTrade());
        // 更新交货日期
        updateDeliveryDate(base, deliveryDate);
        if (Objects.isNull(base.getDocumentStatus())) {
            base.setDocumentStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        base.setDeliveryDate(deliveryDate);
        base.setIsTemp(orderUpsertVo.getIsTemp());
        // 获取客户国家信息
        handlerCustomerInfo(base);
        // 金额变化时刷新无需收款状态（金额回到正数时回退未收款）
        BizExportOrderBase currentOrder = getById(orderId);
        exportOrderProcessService.applyNeedNotReceiptStatus(base,
                Objects.isNull(currentOrder) ? null : currentOrder.getReceiptStatus());
        updateById(base);

        List<BizExportOrderProduct> products = orderUpsertVo.getProducts();
        bizExportOrderProductService.edit(orderId, products);

        // 费用信息处理
        handleCost(orderId, orderUpsertVo.getCost());

        BizExportOrderTrade trade = orderUpsertVo.getTrade();
        bizExportOrderTradeService.edit(orderId, trade);

        BizExportOrderFinance finance = orderUpsertVo.getFinance();
        bizExportOrderFinanceService.edit(orderId, finance);

        List<BizExportOrderCollectionPlan> collectionPlans = orderUpsertVo.getCollectionPlans();
        bizExportOrderCollectionPlanService.edit(orderId, collectionPlans);

        // 付款方式
        bizOrderDefinitionService.upsert(orderId, BizSourceBillTypeEnum.EXPORT_ORDER, orderUpsertVo.getDefinition());

        BizExportMark mark = orderUpsertVo.getMark();
        bizExportMarkService.edit(orderId, mark);

        // 信用证更新
        bizOrderLetterCreditService.upsert(orderId, orderUpsertVo.getLetterCredit());

        // 运输方案调整
        handleTransPlan(orderId, base.getCode(), orderUpsertVo.getTransPlanCard(), base.getCurrencyId(), base.getCurrencyName());

        //修改内销订单附件信息
        sysFileService.updateFileRelated(orderUpsertVo.getFileReq(), orderId);

        return BaseResult.ofSuccess();
    }

    @Nullable
    public ErrorCodeModel checkOtherInfo(BizExportOrderUpsertVo orderUpsertVo) {
        BizExportOrderBase base = orderUpsertVo.getBase();

        BigDecimal totalProductCount = BigDecimal.ZERO;
        BigDecimal giftProductCount = BigDecimal.ZERO;
        // 遍历orderUpsertVo的产品信息，判断当所有产品的产品数量等于赠品数量时，跳过合计金额不能为0的校验
        for (BizExportOrderProduct productInfo : orderUpsertVo.getProducts()) {
            totalProductCount = totalProductCount.add(new BigDecimal(productInfo.getQuantity().toString()));
            if (productInfo.getGiveawayCount() != null) {
                giftProductCount = giftProductCount.add(new BigDecimal(productInfo.getGiveawayCount().toString()));
            }
        }
        boolean allGifts = totalProductCount.compareTo(BigDecimal.ZERO) == 0 && giftProductCount.compareTo(BigDecimal.ZERO) > 0;

        // 如果所有产品都是赠品，则不进行订单金额大于等于0的校验
        if (Boolean.FALSE.equals(orderUpsertVo.getIsTemp())) {
            if (!allGifts) {
                // 订单金额需 >= 0
                if (NumberUtil.isLess(base.getTotalOrderAmount(), BigDecimal.ZERO)) {
                    throw new ServiceException(BusinessCenterErrorCode.BIZ_ORDER_AMOUNT_CANNOT_BE_NEGATIVE);
                }
            }
        }
        // 订单有效期判断
        if (base.getOrderValidityPeriod()
                .before(DateUtils.addDays(new Date(), NumberConstants.MINUS_ONE))) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_VALIDITY_ERROR);
        }

        // 校验付款比例是否为100%
        List<BizExportOrderCollectionPlan> collectionPlans = orderUpsertVo.getCollectionPlans();
        if (CollUtil.isNotEmpty(collectionPlans)) {
            BigDecimal proportion = collectionPlans.stream()
                    .map(BizExportOrderCollectionPlan::getProportion)
                    .map(p -> p == null ? BigDecimal.ZERO : p)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (proportion.compareTo(new BigDecimal(100)) != 0) {
                return BusinessCenterErrorCode.E39568;
            }
        }
        return null;
    }

    /**
     * 查询当前客户下的订单所有的产品信息
     *
     * @param customerId 客户id
     * @param id         当前单据id
     * @return 产品id集合
     */
    public List<Long> queryProductByCustomer(Long customerId, Long id) {
        return baseMapper.queryProductByCustomer(customerId, id);
    }

    public BaseResult<BizExportOrderDetailVo> getOrderById(Long orderId, String version) {
        if (CharSequenceUtil.isBlank(version)) {
            return getOrderById(orderId);
        }
        // 解析版本号，去掉 "V" 前缀
        String versionNum = version.toUpperCase().startsWith("V") ? version.substring(1) : version;
        // 通过 sourceOrderId 和 version 查找对应的变更单
        BizSaleOrderChange changeOrder = saleOrderChangeService.getOne(
                new LambdaQueryWrapper<BizSaleOrderChange>()
                        .eq(BizSaleOrderChange::getSourceOrderId, orderId)
                        .eq(BizSaleOrderChange::getVersion, Integer.valueOf(versionNum))
                        .eq(BizSaleOrderChange::getOrgId, SecurityUtil.getUser().getOrgId())
                        .last("LIMIT 1"));
        if (changeOrder == null) {
            throw new ServiceException(BusinessCenterErrorCode.E39541);
        }
        return BaseResult.ofSuccess(exportOrderBaseVersionService.getExportDetailByVersionIdWithDecorations(changeOrder.getId(), true));
    }

    /**
     * 出口订单-根据id获取详细信息
     *
     * @param id 主键id
     * @return 订单详细信息
     */
    public BaseResult<BizExportOrderDetailVo> getOrderById(Long id) {
        BizExportOrderBase orderBase = checkAndGetOrder(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (!Objects.equals(orderBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_EXPORT_ORDER_NO_FOUND);
        }
        List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjId(id);
        orderBase.setFiles(files);
        BizExportOrderDetailVo result = new BizExportOrderDetailVo();
        BizExportOrderVo orderVo = new BizExportOrderVo();
        BeanUtil.copyProperties(orderBase, orderVo);
        // 查询上游单据的结算方式
        if (Objects.nonNull(orderBase.getSourceOrderId())) {
            DownListVo clearingFormById =
                    quotationSheetService.getClearingFormById(orderBase.getSourceOrderId());
            orderVo.setClearingFormId(clearingFormById.getId());
            orderVo.setClearingFormName(clearingFormById.getValue());
        }
        if (!BizCommonCheckUtils.isNewOrder(orderVo.getCooperationBy())) {
            orderVo.setCooperationName(userQueryService.getUserName(orderVo.getCooperationBy()));
        }
        if (Objects.equals(orderVo.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            orderVo.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
        }
        if (Objects.nonNull(orderBase.getCurrencyId())) {
            MBaseData data = baseDataService.selectOneById(orderBase.getCurrencyId());
            orderVo.setCurrencySymbol(Objects.nonNull(data) ? data.getCurrencySymbol() : "");
        }
        // 设置跟单员
        orderVo.setFollowerName(userQueryService.getUserName(orderVo.getFollowerId()));

        result.setBase(orderVo);
        result.setProducts(bizExportOrderProductService.getProductByExportOrdIdWithPdImg(id));
        result.setCosts(bizCostService.getCostListByBillId(id));
        result.setTrade(bizExportOrderTradeService.getTradeByExportOrdId(id));
        result.setFinance(bizExportOrderFinanceService.getFinanceByExportOrdId(id));
        result.setCollectionPlans(bizExportOrderCollectionPlanService.getCollectionPlanByExportOrdId(id));
        result.setLetterCredit(bizOrderLetterCreditService.getLetterCreditOrDefault(id));
        result.setDefinition(bizOrderDefinitionService.getDefinitionOrDefault(id));
        result.setTransPlanCards(bizOrderTransPlanService.getTransPlanBySaleId(id, Objects.equals(BizOrderStatusEnum.CANCELLED.getValue(), orderBase.getDocumentStatus())));
        result.setMark(getMarkByOrderId(id, files));
        result.setFiles(files);

        return BaseResult.ofSuccess(result);
    }

    /**
     * 出口订单-删除操作
     *
     * @param idList 主键id集合
     * @return 删除的数量
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizExportOrderBase.class, ids = "#idList")
    @InqAggregateWrite(bills = "#p0", billType = BizSourceBillTypeEnum.EXPORT_ORDER)
    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_DEL_NUMBER_ERROR);
        }

        List<BizExportOrderBase> bizExportOrderBasesList = listByIds(idList);
        if (bizExportOrderBasesList.stream().anyMatch(item -> BizOrderSourceEnum.GENERATE.getValue().equals(item.getSource()) || ObjectUtil.isNotNull(item.getSourceOrderId()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.GENERATED_DOCUMENTS_DO_NOT_ALLOW_DELETION);
        }
        // 判断是否存在关联的报关单证
        List<WmsDeclarationDocumentsBase> documentsByExportOrderIds = declarationDocumentsService.getDocumentsByExportOrderIds(idList,
                Arrays.asList(BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.COMPLETED.getValue()));
        if (CollUtil.isNotEmpty(documentsByExportOrderIds)) {
            long completedCount = documentsByExportOrderIds.stream().filter(item -> item.getDocumentStatus().equals(BizOrderStatusEnum.COMPLETED.getValue())).count();
            long unCompletedCount = documentsByExportOrderIds.stream().filter(item -> item.getDocumentStatus().equals(BizOrderStatusEnum.UN_COMPLETED.getValue())).count();
            if (completedCount > 0) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_EXPORT_ORDER_DEL_EXISTS_DECLARATION_DOCUMENTS_ERROR);
            }
            if (unCompletedCount > 0) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_EXPORT_ORDER_DEL_EXISTS_UN_COMPLETED_DECLARATION_DOCUMENTS_ERROR);
            }
        }

        List<Integer> flowStatusList = Arrays.asList(PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.PENDING.getCode(), PcsFlowStateEnum.EMPTY.getCode());
        if (bizExportOrderBasesList.stream().anyMatch(exportOrder -> flowStatusList.contains(exportOrder.getFlowState()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_DEL_STATUS_ERROR);
        }

        ArrayList<Integer> documentStatusList = CollUtil.toList(BizOrderStatusEnum.COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue());
        if (bizExportOrderBasesList.stream().anyMatch(exportOrder -> documentStatusList.contains(exportOrder.getDocumentStatus()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_DEL_EXISTS_DOWNSTREAM_ERROR);
        }

        // 删除订单
        removeBatchByIds(idList);

        // 根据订单查询原报价单id 所有报价单 包含删除的商品信息中的报价单
        List<Long> quotationIds = bizExportOrderProductService.selectQuotationIdsByExportOdIds(idList);
        if (CollUtil.isNotEmpty(quotationIds)) {
            bizSaleQuotationSheetService.update(new LambdaUpdateWrapper<BizSaleQuotationSheetBase>()
                    .set(BizSaleQuotationSheetBase::getSheetStatus, BizOrderStatusEnum.EXECUTE.getValue())
                    .in(BizSaleQuotationSheetBase::getQuotationId, quotationIds));
        }

        // 删除订单正唛/测试图片信息
        bizExportMarkService.deleteFiles(idList);
        //删除溯源记录
        orderTraceService.delete(idList);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(idList, BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        // 删除订单产品快照
        List<BizExportOrderBase> createList = bizExportOrderBasesList.stream().filter(item -> BizOrderSourceEnum.CREATE.getValue().equals(item.getSource())).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(createList)) {
            productSpuSnapshotService.deleteByOrderIds(createList.stream().map(BizExportOrderBase::getId).collect(Collectors.toList()));
        }
        // 删除销售询价单关联
        saleInquiryRelationService.deleteByBillIdAndBillType(idList, BizSourceBillTypeEnum.EXPORT_ORDER);
        filingMaterialTriggerService.syncOnExportOrderLinksChanged(idList, SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess();
    }

    /**
     * 出口订单-作废
     *
     * @param idList 出口订单-作废
     * @return 返回作废的数量
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizExportOrderBase.class, ids = "#idList")
    public BaseResult<Integer> toVoid(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_VOID_NUMBER_ERROR);
        }
        // 1. 锁定订单并校验本批状态。
        List<BizExportOrderBase> orders = list(new LambdaQueryWrapper<BizExportOrderBase>()
                .select(BizExportOrderBase::getId, BizExportOrderBase::getCustomerId,
                        BizExportOrderBase::getDocumentStatus, BizExportOrderBase::getFlowState, BizExportOrderBase::getSubmitDate)
                .in(BizExportOrderBase::getId, idList)
                .orderByAsc(BizExportOrderBase::getId)
                .last("for update"));
        if (orders.stream().anyMatch(order -> !BizOrderStatusEnum.UN_COMPLETED.getValue().equals(order.getDocumentStatus()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_VOID_STATUS_ERROR);
        }
        // 2. 逐笔作废并撤销对应的下单依据，供 CRM 识别最后一笔有效订单。
        log.debug("开始批量作废出口订单，orderCount={}", orders.size());
        orders.forEach(order -> {
            updateBaseStatus(order.getId(), BizOrderStatusEnum.CANCELLED.getValue());
            if (order.getSubmitDate() != null && (PcsFlowStateEnum.PENDING.getCode().equals(order.getFlowState())
                    || PcsFlowStateEnum.AGREED.getCode().equals(order.getFlowState()))) {
                bizSaleOrderCommonService.updateCustomerDealStatus(order.getCustomerId(),
                        BizSourceBillTypeEnum.EXPORT_ORDER, order.getId());
            }
        });
        log.info("批量作废出口订单完成，orderCount={}", orders.size());
        return BaseResult.ofSuccess();
    }

    /**
     * 出口订单-取消作废
     *
     * @param idList 出口订单-取消作废
     * @return 返回取消作废的数量
     */

    @OperationPermissionCheck(objClass = BizExportOrderBase.class, ids = "#idList")
    public BaseResult<Integer> cancelVoid(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CANCEL_VOID_NUMBER_ERROR);
        }
        // 判断订单状态是否满足取消作废的标准
        LambdaQueryWrapper<BizExportOrderBase> queryWrapper =
                new LambdaQueryWrapper<BizExportOrderBase>()
                        .ne(BizExportOrderBase::getDocumentStatus, BizOrderStatusEnum.CANCELLED.getValue())
                        .in(BizExportOrderBase::getId, idList);
        List<BizExportOrderBase> orderBases = list(queryWrapper);
        if (CollUtil.isNotEmpty(orderBases)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CANCEL_STATUS_ERROR);
        }

        // 判断订单有效期 超出有效期的不允许取消作废
        Date currentDate = DateUtils.addDays(new Date(), NumberConstants.MINUS_ONE);
        long count = orderBases.stream()
                .filter(o -> Objects.nonNull(o.getOrderValidityPeriod())
                        && o.getOrderValidityPeriod().before(currentDate))
                .count();
        if (count > NumberConstants.LONG_ZERO) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_VALIDITY_ERROR);
        }

        // 取消作废
        updateBatchDocumentStatus(idList, BizOrderStatusEnum.UN_COMPLETED.getValue());
        return BaseResult.ofSuccess();
    }

    /**
     * 出口订单-产品历史价查询 单子需要审核通过的 范围针对当前组织下的所有
     *
     * @param historyPriceReqVo 产品历史价查询条件
     * @return 产品历史价
     */
    public BaseResult<Page<BizExportOrderHistoryPriceRespVo>> getHistoryProductPrice(
            BizExportOrderHistoryPriceReqVo historyPriceReqVo) {
        historyPriceReqVo.setOrgId(SecurityUtil.getUser().getOrgId());

        // 查询所有包含此产品的订单id
        List<Long> exportOdIds = baseMapper.getHistoryExportIds(historyPriceReqVo);
        if (CollUtil.isEmpty(exportOdIds)) {
            return BaseResult.ofSuccess(new Page<>(historyPriceReqVo.getPageNum(), historyPriceReqVo.getPageSize()));
        }

        // 查询出口订单的审核状态 审核通过的可以进行报价查询
        historyPriceReqVo.setExportOdIds(exportOdIds);
        Page<BizExportOrderHistoryPriceRespVo> page = new Page<>(historyPriceReqVo.getPageNum(),
                historyPriceReqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getHistoryProductPrice(page, historyPriceReqVo));
    }

    /**
     * 一个/多个报价单生成出口订单
     *
     * @param quotationIds 报价单id集合
     * @return 是否有错
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> generateSalesOrderFromQuotation(List<Long> quotationIds) {
        if (CollUtil.isNotEmpty(quotationIds)) {
            quotationIds.forEach(quotationSheetService::checkCanGenerateSaleOrder);
        }
        // 获取报单价数据
        BaseResult<List<BizSaleQuotationSheetBase>> sheetBasesResult =
                bizSaleQuotationSheetService.findByIds(quotationIds);
        BaseResult<List<BizSaleQuotationProduct>> products =
                bizSaleQuotationProductService.findByQuotationIds(quotationIds);
        BaseResult<List<BizSaleQuotationExpense>> expenses =
                bizSaleQuotationExpenseService.findByQuotationIds(quotationIds);
        // 获取报价单附件信息
        List<BizFileResp> fullFileByObjId = fileRelatedSearchService.queryFileRespByObj(quotationIds, FileObjTypeEnum.QUOTATION_ORDER.getObjType());
        Long unused = bizSaleQuotationSheetService.getUnusedCount(products.getData());
        List<BizSaleQuotationFinance> financeList = financeService.getFinanceByExportOrdIdList(quotationIds);
        if (NumberConstants.LONG_ZERO < unused) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_CONTAINS_UNUSED_PRODUCT);
        }

        BaseResult<String> result = checkGenerateData(quotationIds, sheetBasesResult, products, expenses);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 转换为新增时需要用到的数据
        BizExportOrderUpsertVo orderUpsertVo = transGenerateData(sheetBasesResult.getData(),
                products.getData(), expenses.getData(), financeList, fullFileByObjId);

        // 新增销售订单
        orderUpsertVo.setIsTemp(Boolean.TRUE);
        BaseResult<String> insertResult = selfService.insert(orderUpsertVo, quotationIds);
        if (!insertResult.isSuccess()) {
            return insertResult;
        }
        bizSaleQuotationSheetService.update(new LambdaUpdateWrapper<BizSaleQuotationSheetBase>()
                .set(BizSaleQuotationSheetBase::getSheetStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .in(BizSaleQuotationSheetBase::getQuotationId, quotationIds));
        return BaseResult.ofSuccess(insertResult.getData());
    }

    /**
     * 更新出口订单状态 未完成到已完成
     *
     * <p>完成判定统一收口到判定服务：全赠品已出运即完成，其余按组织完成条件参数逐项判断；
     * 入库状态仅用于诊断，不参与完成判定。</p>
     *
     * @param orderId 订单id
     */
    public void updateStatus(Long orderId) {
        saleOrderCompleteJudgeService.judgeExport(orderId);
    }


    /**
     * 更新订单状态
     *
     * @param orderId        订单ID
     * @param documentStatus 订单状态
     */
    public void updateBaseStatus(Long orderId, Integer documentStatus) {
        update(new LambdaUpdateWrapper<BizExportOrderBase>()
                .set(BizExportOrderBase::getDocumentStatus, documentStatus)
                .set(BizExportOrderBase::getUpdateBy, SecurityUtil.getUser().getUserId())
                .set(BizExportOrderBase::getUpdateTime, new Date())
                .eq(BizExportOrderBase::getId, orderId));
    }

    /**
     * 出口订单 根据订单id获取唛头信息
     *
     * @param id 主键id
     * @return 唛头信息
     */
    public BizExportMarkVo getMarkById(Long id) {
        List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjId(id);
        return getMarkByOrderId(id, files);
    }

    /**
     * 更新唛头信息
     *
     * @param bizMarkEditVo 需要更新的唛头信息
     * @return 是否正确
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizExportOrderBase.class, ids = "#bizMarkEditVo.id")
    public BaseResult<Object> editMark(BizMarkEditVo bizMarkEditVo) {
        BizExportOrderBase orderBase = checkAndGetOrder(bizMarkEditVo.getId());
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
     * 将唛头信息调整为不能修改
     *
     * @param ids 出口订单主键ids
     */
    public void updateMarkNotModify(List<Long> ids) {
        log.info("出口订单==》出口订单不能修改唛头信息接口：{}", ids);
        update(new LambdaUpdateWrapper<BizExportOrderBase>()
                .set(BizExportOrderBase::getMarkModify, Boolean.FALSE)
                .in(BizExportOrderBase::getId, ids));
    }

    /**
     * 根据出口订单id获取运输方案
     *
     * @param id 主键id
     * @return 运输方案
     */
    public BaseResult<List<BizOrderTransPlanCard>> getTransPlanById(Long id) {
        BizExportOrderBase orderBase = checkAndGetOrder(id);
        List<BizOrderTransPlanCard> transPlans = bizOrderTransPlanService.getTransPlanBySaleId(id,
                Objects.equals(orderBase.getDocumentStatus(), BizOrderStatusEnum.CANCELLED.getValue()));
        transPlans.sort(Comparator.comparing(BizOrderTransPlanCard::getBillType, (o1, o2) -> {
            if (Objects.equals(o1, BizSourceBillTypeEnum.EXPORT_ORDER.getValue()) && !Objects.equals(o2, BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
                return -1;
            } else if (!Objects.equals(o1, BizSourceBillTypeEnum.EXPORT_ORDER.getValue()) && Objects.equals(o2, BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
                return 1;
            } else if (Objects.equals(o1, BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue()) && Objects.equals(o2, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())) {
                return -1;
            } else if (Objects.equals(o1, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue()) && Objects.equals(o2, BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue())) {
                return 1;
            }
            return 0;
        }).thenComparing(BizOrderTransPlanCard::getBillId));
        // 运输方案一致性判断赋值
        saleOrderService.differentTransPlan(transPlans, BizSourceBillTypeEnum.EXPORT_ORDER);
        return BaseResult.ofSuccess(transPlans);
    }

    /**
     * 更新运输方案
     *
     * @param transPlanEditVo 运输方案
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizExportOrderBase.class, ids = "#transPlanEditVo.id")
    public BaseResult<Object> editTransPlan(BizOrderTransPlanEditVo transPlanEditVo) {
        checkAndGetOrder(transPlanEditVo.getId());
        List<BizOrderTransPlanCard> cards = transPlanEditVo.getCards();
        for (BizOrderTransPlanCard card : cards) {
            card.setIsSaleOrderBatchEdit(Boolean.TRUE);
            bizOrderTransPlanService.transPlanManage(card);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 获取唛头信息
     *
     * @param id    出口订单主键id
     * @param files 出口订单附件信息
     * @return 唛头信息
     */
    public BizExportMarkVo getMarkByOrderId(Long id, List<BizFileResp> files) {
        BizExportMarkVo information =
                bizExportMarkService.getLogisticsInformationByExportOrdId(id);

        if (Objects.isNull(information)) {
            return new BizExportMarkVo();
        }

        Iterator<BizFileResp> iterator = files.iterator();
        while (iterator.hasNext()) {
            BizFileResp fileResp = iterator.next();
            if (Objects.equals(fileResp.getBizType(), FileBizTypeEnum.GENUINE_MARK.getBizType())) {
                information.setFrontMarkFilePath(fileResp);
            } else if (Objects.equals(fileResp.getBizType(), FileBizTypeEnum.SIDE_MARK.getBizType())) {
                information.setSideMarkFilePath(fileResp);
            }
        }
        return information;
    }


    public List<BizSaleOrderCollectionPlanSelRespVo> selectPayTypeBySaleIds(Set<Long> sourceIds) {
        List<BizExportOrderCollectionPlan> collectionPlans = bizExportOrderCollectionPlanService
                .list(new LambdaQueryWrapper<BizExportOrderCollectionPlan>()
                        .in(BizExportOrderCollectionPlan::getExportOdId, sourceIds));
        return CollUtil.trans(collectionPlans, p -> {
            BizSaleOrderCollectionPlanSelRespVo respVo = new BizSaleOrderCollectionPlanSelRespVo();
            BeanUtil.copyProperties(p, respVo);
            respVo.setOrderId(p.getExportOdId());
            return respVo;
        }).stream().toList();
    }

    public void updateReceiptInfos(List<BizExportOrderBase> updateEntityList) {
        baseMapper.updateReceiptInfos(updateEntityList);
    }


    /**
     * 销售报价单数据转换为出口订单
     *
     * @param sheetBases      报价单基本信息
     * @param products        报价单产品信息
     * @param expenses        报价单费用信息
     * @param financeList     财务信息
     * @param fullFileByObjId
     * @return 销售订单
     */
    public BizExportOrderUpsertVo transGenerateData(List<BizSaleQuotationSheetBase> sheetBases,
                                                    List<BizSaleQuotationProduct> products,
                                                    List<BizSaleQuotationExpense> expenses,
                                                    List<BizSaleQuotationFinance> financeList,
                                                    List<BizFileResp> fullFileByObjId) {
        BizExportOrderUpsertVo result = new BizExportOrderUpsertVo();
        BigDecimal giveawayNum = products.stream()
                .map(BizSaleQuotationProduct::getGiveawayCount)
                .filter(ObjectUtil::isNotNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        result.setBase(tranGenerateBaseData(sheetBases.get(0), giveawayNum));
        result.setProducts(tranGenerateProductData(sheetBases, products));
        result.setCost(tranGenerateExpensesData(expenses));
        result.setTrade(transGenerateTradeData(sheetBases));
        result.setFinance(tranGenerateFinanceData(financeList));
        if (CollUtil.isNotEmpty(fullFileByObjId)) {
            List<BizFileResp> specificationBooks = fullFileByObjId.stream().filter(p ->
                    Objects.equals(p.getAuxName(), PRODUCT_SPECIFICATION_BOOK)).toList();
            List<SysFileRelated> fileRelateds = specificationBooks.stream().map(fileResp -> {
                SysFileRelated sysFileRelated = new SysFileRelated();
                BeanUtils.copyProperties(fileResp, sysFileRelated);
                sysFileRelated.setRelatedId(null);
                sysFileRelated.setObjId(null);
                sysFileRelated.setObjType(FileObjTypeEnum.EXPORT_ORDER.getObjType());
                sysFileRelated.setCreateTime(new Date());
                return sysFileRelated;
            }).toList();
            BizFileReq bizFileReq = new BizFileReq();
            bizFileReq.setAddFileList(fileRelateds);
            bizFileReq.setObjType(FileObjTypeEnum.EXPORT_ORDER.getObjType());
            bizFileReq.setObjId(null);
            result.setFileReq(Collections.singletonList(bizFileReq));
        }
        return result;
    }

    /**
     * 订单金额(人民币) < 系统参数中的 SALE_TYPE_ORDER_AMOUNT 则表示是新签单
     * 无历史数据(出口内销对应的产品数据) 则表示是签单
     * 有历史数据(当前客户下的产品数据(执行中，已完成、已关闭的单子))，复购产品的金额 > 新产品的金额 则是复购
     * 反之则是新签单子
     *
     * @param base     出口订单单据
     * @param products 单据对应产品
     */
    public void updateContinuationType(BizExportOrderBase base, List<BizExportOrderProduct> products) {
        SysParamSetting saleTypeOrderAmount = sysParamSettingService.getParamValueByKeyAndOrg(SysParamKeyEnum.SALE_TYPE_ORDER_AMOUNT.getParamKey(), base.getOrgId());

        // 获取已存在的产品id集合
        List<Long> pdIdList = products.stream().map(BizExportOrderProduct::getPdId).distinct().toList();
        List<Long> salePdIds = bizCommonService.queryProductIdByCustomer(base.getId(), base.getCustomerId(), pdIdList);

        // 获取复购、新增产品的订单金额
        Pair<BigDecimal, BigDecimal> pair = BizSaleOrderCommonUtil.getOldAndNewProductAmount(salePdIds, products,
                BizExportOrderProduct::getPdId, BizExportOrderProduct::getProductType, BizExportOrderProduct::getOrderAmount, BizExportOrderProduct::setContinuationType);

        Integer saleType = BizSaleOrderCommonUtil.getCommonSaleTyp(base.getBaseCurrencyOrderAmount(), base.getCurrencyName(), salePdIds, saleTypeOrderAmount, pair.getKey(), pair.getValue());
        if (Objects.nonNull(saleType)) {
            base.setSaleType(saleType);
        }
    }

    /**
     * 报价单费用信息转换出口订单费用信息
     *
     * @param expenses 报价单费用信息
     * @return 出口订单费用信息
     */
    private BizCostManageVo tranGenerateExpensesData(List<BizSaleQuotationExpense> expenses) {
        BizCostManageVo result = new BizCostManageVo();
        if (CollUtil.isEmpty(expenses)) {
            result.setEditCosts(Lists.newArrayList());
            result.setAddCosts(Lists.newArrayList());
            return result;
        }

        List<Long> expenseIdList = expenses.stream().map(BizSaleQuotationExpense::getExpenseId).distinct().toList();
        //费用信息查询，从辅助资料查询,之前从基础资料迁移到辅助资料，表也需要迁移
        List<SysAuxiliary> expense = baseAuxiliaryService.selectListByIds(expenseIdList);
        Map<Long, String> expenseMap = expense.stream()
                .filter(s -> CharSequenceUtil.isNotBlank(s.getEnName()))
                .collect(Collectors.toMap(SysAuxiliary::getId, SysAuxiliary::getEnName));
        List<BizCost> addCosts = Lists.newArrayList();
        for (BizSaleQuotationExpense saleQuotation : expenses) {
            BizCost cost = new BizCost();
            cost.setBillType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
            cost.setCostName(saleQuotation.getExpenseName());
            cost.setCostEnName(expenseMap.get(saleQuotation.getExpenseId()));
            cost.setCostId(saleQuotation.getExpenseId());
            cost.setPaymentMethodId(saleQuotation.getPaymentId());
            cost.setPaymentMethodName(saleQuotation.getPaymentName());
            cost.setCollectionUnit(saleQuotation.getPayee());
            cost.setCostAmount(saleQuotation.getAmount());
            cost.setRemarks(saleQuotation.getRemark());
            cost.setCurrencyName(saleQuotation.getCurrency());
            addCosts.add(cost);
        }
        result.setBillType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        result.setAddCosts(addCosts);
        return result;
    }

    /**
     * 报价单费用信息转换出口订单交易信息
     *
     * @param sheetBases 报价单基本信息
     * @return 出口订单交易信息
     */
    private BizExportOrderTrade transGenerateTradeData(List<BizSaleQuotationSheetBase> sheetBases) {
        if (CollUtil.isEmpty(sheetBases) || Objects.isNull(sheetBases.get(0))) {
            return null;
        }
        BizExportOrderTrade trade = new BizExportOrderTrade();
        BizSaleQuotationSheetBase bizSaleQuotationSheetBase = sheetBases.get(0);
        trade.setDeliveryDate(bizSaleQuotationSheetBase.getDeliveryDate());
        trade.setDeliveryDateType(BizOrderDeliveryDateTypeEnum.SPECIFY_DATE.getValue());

        // 港口英文数据设置
        List<Long> portIdList = Lists.newArrayList(bizSaleQuotationSheetBase.getShippingPortId(), bizSaleQuotationSheetBase.getUnloadingPortId())
                .stream().filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isNotEmpty(portIdList)) {
            // 港口数据获取
            Map<Long, SysBaseData> sysBaseDataMap = baseDataService.selectListByIds(portIdList)
                    .stream().collect(Collectors.toMap(SysBaseData::getBaseDataId, Function.identity()));
            // 装运港口
            if (Objects.nonNull(bizSaleQuotationSheetBase.getShippingPortId()) && sysBaseDataMap.containsKey(bizSaleQuotationSheetBase.getShippingPortId())) {
                SysBaseData sysBaseData = sysBaseDataMap.get(bizSaleQuotationSheetBase.getShippingPortId());
                trade.setPortShipmentId(bizSaleQuotationSheetBase.getShippingPortId());
                trade.setPortShipmentCnName(bizSaleQuotationSheetBase.getShippingPortName());
                trade.setPortShipmentEnName(sysBaseData.getEnName());
            }
            // 目的港口
            if (Objects.nonNull(bizSaleQuotationSheetBase.getUnloadingPortId()) && sysBaseDataMap.containsKey(bizSaleQuotationSheetBase.getUnloadingPortId())) {
                SysBaseData sysBaseData = sysBaseDataMap.get(bizSaleQuotationSheetBase.getUnloadingPortId());
                trade.setDestinationPortId(bizSaleQuotationSheetBase.getUnloadingPortId());
                trade.setDestinationPortCnName(bizSaleQuotationSheetBase.getUnloadingPortName());
                trade.setDestinationPortEnName(sysBaseData.getEnName());
            }
        }

        // 国家英文名称设置
        if (Objects.nonNull(bizSaleQuotationSheetBase.getDestinationCountryId())) {
            SysGeographicalCountry country = countryService.getById(bizSaleQuotationSheetBase.getDestinationCountryId());
            trade.setDestinationCountryId(bizSaleQuotationSheetBase.getDestinationCountryId());
            trade.setDestinationCountryCnName(country.getCname());
            trade.setDestinationCountryEnName(country.getName());
        }

        // 贸易术语
        if (Objects.nonNull(bizSaleQuotationSheetBase.getTradTermId())) {
            trade.setTradeTerm(Math.toIntExact(bizSaleQuotationSheetBase.getTradTermId()));
        }
        return trade;
    }

    /**
     * 报价单财务信息转换出口订单财务信息
     *
     * @param financeList 报价单财务信息
     * @return 出口订单财务信息
     */
    private BizExportOrderFinance tranGenerateFinanceData(List<BizSaleQuotationFinance> financeList) {
        if (CollUtil.isEmpty(financeList)) {
            return null;
        }
        BizSaleQuotationFinance quotationFinance = financeList.get(0);
        BizExportOrderFinance result = new BizExportOrderFinance();
        BeanUtil.copyProperties(quotationFinance, result);
        return result;
    }

    /**
     * 报价单产品信息转换出口订单产品信息
     *
     * @param sheetBases 报价单基本信息
     * @param products   报价单产品信息
     * @return 出口订单产品信息
     */
    private List<BizExportOrderProduct> tranGenerateProductData(List<BizSaleQuotationSheetBase> sheetBases,
                                                                List<BizSaleQuotationProduct> products) {
        List<BizExportOrderProduct> list = Lists.newArrayList();
        Map<Long, BizSaleQuotationSheetBase> sheetBaseMap =
                sheetBases.stream().collect(Collectors.toMap(BizSaleQuotationSheetBase::getQuotationId, o -> o));
        //插入产品供货商类别
        if (CollUtil.isEmpty(products)) {
            return CollUtil.newArrayList();
        }
        for (BizSaleQuotationProduct product : products) {
            BizExportOrderProduct bizExportOrderProduct = new BizExportOrderProduct();
            bizExportOrderProduct.setSpuSnapshotId(product.getSpuSnapshotId());
            bizExportOrderProduct.setUnitPrice(product.getUnitPrice());
            bizExportOrderProduct.setQuantity(product.getPdNum());
            bizExportOrderProduct.setReceiptQuantity(BigDecimal.ZERO);
            bizExportOrderProduct.setNormalOutboundQuantity(BigDecimal.ZERO);
            bizExportOrderProduct.setRemark(product.getRemark());
            bizExportOrderProduct.setGiveawayCount(product.getGiveawayCount());
            bizExportOrderProduct.setOrderAmount(product.getOrderPrice());
            bizExportOrderProduct.setProductType(SalesOrderProductTypeEnum.STANDARD.getCode());
            bizExportOrderProduct.setHistorySpuSnapshotId(product.getHistorySpuSnapshotId());
            bizExportOrderProduct.setPdPackageId(product.getPdPackageId());
            bizExportOrderProduct.setPackageGrossWeight(product.getPackageGrossWeight());
            bizExportOrderProduct.setPackageNetWeight(product.getPackageNetWeight());
            bizExportOrderProduct.setPackageSnapshotId(product.getPackageSnapshotId());

            BizSaleQuotationSheetBase sheetBase = sheetBaseMap.get(product.getQuotationId());
            if (Objects.nonNull(sheetBase)) {
                bizExportOrderProduct.setCurrencyName(sheetBase.getCurrencyName());
                bizExportOrderProduct.setQuotationId(sheetBase.getQuotationId());
                bizExportOrderProduct.setQuotationCode(sheetBase.getSheetCode());
                bizExportOrderProduct.setQuotationValidity(sheetBase.getQuotationValidity());
            }
            list.add(bizExportOrderProduct);
        }
        return list;
    }

    /**
     * 报价单转换出口订单基本信息
     *
     * @param bizSaleQuotationSheetBase 报价单基本信息
     * @return 出口订单基本信息
     */
    private BizExportOrderBase tranGenerateBaseData(BizSaleQuotationSheetBase bizSaleQuotationSheetBase,
                                                    BigDecimal giveawayNum) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        BizExportOrderBase result = new BizExportOrderBase();
        result.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        result.setSource(BizOrderSourceEnum.GENERATE.getValue());
        result.setDocumentDate(new Date());
        result.setDocumentStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        result.setCustomerId(bizSaleQuotationSheetBase.getCustomerId());
        result.setOriginalCustomerId(bizSaleQuotationSheetBase.getOriginalCustomerId());
        result.setCustomerCode(bizSaleQuotationSheetBase.getCustomerCode());
        result.setCustomerName(bizSaleQuotationSheetBase.getCustomerName());
        result.setCustomerCountryName(bizSaleQuotationSheetBase.getCountryName());
        result.setDeptId(bizSaleQuotationSheetBase.getQuotationDeptId());
        result.setDeptName(bizSaleQuotationSheetBase.getQuotationDeptName());
        result.setContactId(bizSaleQuotationSheetBase.getContactId());
        result.setContactName(bizSaleQuotationSheetBase.getContactName());
        result.setContactPhone(bizSaleQuotationSheetBase.getContactNum());
        result.setCustomerOrderNumber(bizSaleQuotationSheetBase.getCustomerOrderNumber());
        result.setCurrencyId(bizSaleQuotationSheetBase.getCurrencyId());
        result.setCurrencyName(bizSaleQuotationSheetBase.getCurrencyName());
        result.setOrgName(bizSaleQuotationSheetBase.getQuotationUnit());
        result.setRemark(bizSaleQuotationSheetBase.getRemark());
        result.setDeliveryDate(bizSaleQuotationSheetBase.getDeliveryDate());
        result.setCreateBy(user.getUserId());
        result.setCreateName(user.getRealName());
        result.setPreparedBy(user.getUserId());
        result.setPreparedName(user.getRealName());
        result.setOrgId(bizSaleQuotationSheetBase.getOrgId());
        result.setOrderValidityPeriod(DateUtil.offsetDay(new Date(), 30));
        result.setSourceOrderId(bizSaleQuotationSheetBase.getQuotationId());
        result.setSourceOrderCode(bizSaleQuotationSheetBase.getSheetCode());
        result.setShippingTypeId(bizSaleQuotationSheetBase.getShippingTypeId());
        result.setShippingTypeName(bizSaleQuotationSheetBase.getShippingTypeName());
        // 报价单生成出口订单传递金额总计
        result.setTotalProductAmount(bizSaleQuotationSheetBase.getTotalProductAmount());
        result.setTotalExpensesAmount(bizSaleQuotationSheetBase.getTotalExpensesAmount());
        result.setTotalOrderAmount(bizSaleQuotationSheetBase.getTotalOrderAmount());
        if (ObjectUtil.isNotNull(result.getShippingTypeId())) {
            MBaseData shippingType = baseDataService.selectOneById(result.getShippingTypeId());
            if (Objects.nonNull(shippingType)) {
                result.setShippingTypeEnName(shippingType.getEnName());
            }
        }

        if (NumberUtil.isGreater(giveawayNum, BigDecimal.ZERO)) {
            result.setSaleType(4);
        }
        return result;
    }

    /**
     * 报价单生成销售订单数据校验
     *
     * @param quotationIds     报价单id
     * @param sheetBasesResult 报价单基本信息
     * @param productsResult   报价单产品信息
     * @param expensesResult   报价单费用信息
     * @return 是否有错
     */
    private BaseResult<String> checkGenerateData(List<Long> quotationIds,
                                                 BaseResult<List<BizSaleQuotationSheetBase>> sheetBasesResult,
                                                 BaseResult<List<BizSaleQuotationProduct>> productsResult,
                                                 BaseResult<List<BizSaleQuotationExpense>> expensesResult) {
        if (!sheetBasesResult.isSuccess()) {
            return BaseResult.ofFail(BusinessCenterErrorCode.QUOTATION_INFORMATION_QUERY_FAILED);
        }

        if (!productsResult.isSuccess()) {
            return BaseResult.ofFail(BusinessCenterErrorCode.QUOTATION_PRODUCT_INFORMATION_QUERY_FAILED);
        }
        if (!expensesResult.isSuccess()) {
            return BaseResult.ofFail(BusinessCenterErrorCode.QUOTATION_FEE_INFORMATION_QUERY_FAILED);
        }

        List<BizSaleQuotationSheetBase> sheetBases = sheetBasesResult.getData();
        if (!Objects.equals(sheetBases.size(), quotationIds.size())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_GENERATE_QUOTATION_NOT_EXISTS);
        }
        // 判断报单价类型是否全部都是外销订单
        long count = sheetBases.stream().filter(o -> Objects.equals(o.getQuotationType(), 0)).count();
        if (count > NumberConstants.LONG_ZERO) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_GENERATE_QUOTATION_TYPE_ERROR);
        }

        // 判断报单价是否是已逾期的状态
        count = sheetBases.stream()
                .filter(o -> !Objects.equals(o.getSheetStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                        && !Objects.equals(o.getSheetStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                        && !Objects.equals(o.getSheetStatus(), BizOrderStatusEnum.COMPLETED.getValue())).count();
        if (count > NumberConstants.LONG_ZERO) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_GENERATE_QUOTATION_EXECUTE_ERROR);
        }

        // 判断是否是同一个用户
        Set<Long> customerIds =
                sheetBases.stream().map(BizSaleQuotationSheetBase::getCustomerId).collect(Collectors.toSet());
        if (customerIds.size() > 1) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_GENERATE_CUSTOMER_ERROR);
        }

        // 判断是否是同一币别
        Set<Long> currencyIds =
                sheetBases.stream().map(BizSaleQuotationSheetBase::getCurrencyId).collect(Collectors.toSet());
        if (currencyIds.size() > 1) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_GENERATE_CURRENCY_ERROR);
        }
        return null;
    }

    /**
     * 公共数据校验
     *
     * @param orderUpsertVo 新增/修改的数据
     * @param nonGenerating 是否是有报价单生成
     * @return 是否有錯
     */
    private BaseResult<String> checkData(BizExportOrderUpsertVo orderUpsertVo, boolean nonGenerating) {
        // 基础信息校验
        BaseResult<String> baseResult = checkBase(orderUpsertVo.getBase());
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }

        // 产品信息校验 基础信息校验
        baseResult = bizExportOrderProductService.checkProduct(orderUpsertVo.getProducts(), nonGenerating);
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }

        // 交易信息判断
        baseResult = bizExportOrderTradeService.checkTrade(orderUpsertVo.getTrade());
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }

        // 财务信息
        baseResult = bizExportOrderFinanceService.checkFinance(orderUpsertVo.getFinance());
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }

        // 收款计划
        baseResult = bizExportOrderCollectionPlanService.checkCollectionPlan(orderUpsertVo.getCollectionPlans());
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }
        return bizOrderTransPlanService.checkTransPlan(orderUpsertVo.getTransPlanCard());
    }

    /**
     * 订单基本信息逻辑判断
     *
     * @param orderBase 订单基本信息
     * @return 是否错误
     */
    private BaseResult<String> checkBase(BizExportOrderBase orderBase) {
        // 判断制单人和协作人是否一致
        if (Objects.equals(orderBase.getPreparedBy(), orderBase.getCooperationBy())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_ORDER_PREPARED_COOPERATION_ERROR);
        }
        if (Objects.nonNull(orderBase.getFollowerId())) {
            SysUser user = userQueryService.getById(orderBase.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }

        // 校验客户信息
        ErrorCodeModel customerBaseErrorCode = crmCustomerBaseService.checkCustomerId(orderBase.getCustomerId());
        if (Objects.nonNull(customerBaseErrorCode)) {
            return BaseResult.ofFail(customerBaseErrorCode);
        }

        // 判断联系人
        BaseResult<String> contactResult = checkContact(orderBase);
        if (Objects.nonNull(contactResult)) {
            return contactResult;
        }

        // 部门信息判断
        if (Objects.nonNull(orderBase.getDeptId())) {
            BaseResult<SysDeptVo> dept = sysDeptService.getDeptById(orderBase.getDeptId());
            if (Objects.isNull(dept)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_DEPT_NOT_EXISTS);
            }
        }

        // 币别判断
        return checkCurrency(orderBase);
    }

    /**
     * 基本信息-联系人校验
     *
     * @param orderBase 基本信息
     * @return 是否正确
     */
    private BaseResult<String> checkContact(BizExportOrderBase orderBase) {
        if (Objects.nonNull(orderBase.getContactId())) {
            // 判断联系人是否存在
            BaseResult<SysContactVo> contactResult = sysContactService.getContactOne(orderBase.getContactId());

            // 判断联系人状态是否是启用的
            SysContactVo contact = contactResult.getData();
            if (Objects.nonNull(contact) && !Objects.equals(contact.getContactStatus(), 0)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CONTACT_STATUS_ERROR);
            }
        }
        return null;
    }

    /**
     * 基础信息-币别判断
     *
     * @param orderBase 基本信息
     * @return 是否正确
     */
    private BaseResult<String> checkCurrency(BizExportOrderBase orderBase) {
        if (Objects.nonNull(orderBase.getCurrencyId())) {
            MBaseData baseData = baseDataService.selectOneById(orderBase.getCurrencyId());
            if (null == baseData) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CURRENCY_NOT_EXISTS);
            }
            // 判断是否是启用状态
            if (!Objects.equals(baseData.getStatus(), EnableDisableEnum.ENABLE.getValue())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CURRENCY_STATUS_ERROR);
            }
            // 判断是否是币别
            if (!Objects.equals(baseData.getBaseDataType(), BaseDataTypeConstants.CURRENCY)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CURRENCY_NOT_EXISTS);
            }
        }
        return null;
    }

    /**
     * 使用原币兑本位币快照计算产品、费用及订单本位金额。
     *
     * @param orderUpsertVo 订单及产品费用
     */
    public void setAmount(BizExportOrderUpsertVo orderUpsertVo) {
        BizExportOrderBase orderBase = orderUpsertVo.getBase();
        if (Objects.isNull(orderBase)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        BigDecimal submitDateRate = orderBase.getSubmitDateRate();
        Date rateDate = ObjectUtil.defaultIfNull(orderBase.getSubmitDate(), orderBase.getCreateTime());
        List<BizExportOrderProduct> products = orderUpsertVo.getProducts();
        // 设置产品金额本位币
        BigDecimal totalBaseCurrencyProductAmount = setPdStandardMoney(products, submitDateRate);

        // 本位币产品信息计算
        orderBase.setBaseCurrencyTotalProductAmount(settingAmountFormat(totalBaseCurrencyProductAmount));

        // 设置费用本位币
        BigDecimal totalBaseCurrencyCostAmount = setCostStandardMoney(orderUpsertVo.getCost(), orderBase.getCurrencyName(),
                submitDateRate, rateDate);

        // 本位币费用合计金额
        orderBase.setBaseCurrencyTotalExpensesAmount(settingAmountFormat(totalBaseCurrencyCostAmount));

        // 本位币订单金额
        if (orderBase.getBaseCurrencyTotalProductAmount() != null || orderBase.getBaseCurrencyTotalExpensesAmount() != null) {
            BigDecimal baseCurrencyOrderAmount =
                    AmountUtil.addSevenPlaces(orderBase.getBaseCurrencyTotalProductAmount(),
                            orderBase.getBaseCurrencyTotalExpensesAmount());
            orderBase.setBaseCurrencyOrderAmount(settingAmountFormat(baseCurrencyOrderAmount));
        }

    }

    /**
     * 设置本位币
     *
     * @param products 产品信息
     */
    private BigDecimal setPdStandardMoney(List<BizExportOrderProduct> products, BigDecimal submitDateRate) {
        if (ObjectUtil.isEmpty(products)) {
            return null;
        }

        BigDecimal totalBaseCurrencyProductAmount = BigDecimal.ZERO;
        boolean hasValidConvert = false;
        for (BizExportOrderProduct product : products) {
            BigDecimal orderAmount = ObjectUtil.isEmpty(product.getOrderAmount()) ? BigDecimal.ZERO : product.getOrderAmount();
            if (StringUtils.isNotBlank(product.getCurrencyName())) {
                BigDecimal convert = CurrencyRateConvertUtil.newRuleConvertByFixedRate(product.getCurrencyName(), orderAmount, submitDateRate);
                product.setBaseCurrencyOrderAmount(convert);
                if (convert != null) {
                    totalBaseCurrencyProductAmount = totalBaseCurrencyProductAmount.add(convert);
                    hasValidConvert = true;
                }
            }
        }
        return hasValidConvert ? totalBaseCurrencyProductAmount : null;
    }

    /**
     * 费用合计金额计算
     *
     * @param cost 费用信息
     * @param fixedCurrency 主单固定汇率对应的币别
     * @param submitDateRate 主单原币兑组织本位币提交快照
     * @param rateDate 原估值日期
     */
    private BigDecimal setCostStandardMoney(BizCostManageVo cost, String fixedCurrency, BigDecimal submitDateRate, Date rateDate) {
        BigDecimal totalBaseCurrencyCostAmount = BigDecimal.ZERO;
        boolean hasValidConvert = false;
        if (Objects.isNull(cost)) {
            return null;
        }

        BigDecimal addAmount = handleAmount(cost.getAddCosts(), fixedCurrency, submitDateRate, rateDate);
        BigDecimal editAmount = handleAmount(cost.getEditCosts(), fixedCurrency, submitDateRate, rateDate);
        if (addAmount != null) {
            totalBaseCurrencyCostAmount = totalBaseCurrencyCostAmount.add(addAmount);
            hasValidConvert = true;
        }
        if (editAmount != null) {
            totalBaseCurrencyCostAmount = totalBaseCurrencyCostAmount.add(editAmount);
            hasValidConvert = true;
        }
        return hasValidConvert ? totalBaseCurrencyCostAmount : null;
    }

    /**
     * 费用信息新增修改处理
     *
     * @param costs 费用信息
     * @param fixedCurrency 主单固定汇率对应的币别
     * @param submitDateRate 主单原币兑组织本位币提交快照
     * @param rateDate 原估值日期
     */
    private BigDecimal handleAmount(List<BizCost> costs, String fixedCurrency, BigDecimal submitDateRate, Date rateDate) {
        BigDecimal totalBaseCurrencyCostAmount = BigDecimal.ZERO;
        if (CollUtil.isEmpty(costs)) {
            return null;
        }
        Set<String> sourceCurrencies = costs.stream()
                .filter(cost -> Objects.nonNull(cost.getCostAmount())
                        && cost.getCostAmount().compareTo(BigDecimal.ZERO) != 0)
                .map(BizCost::getCurrencyName)
                .collect(Collectors.toSet());
        Map<String, BigDecimal> fixedCurrencyRates = CurrencyRateConvertUtil.getFixedCurrencyRates(sourceCurrencies,
                fixedCurrency, submitDateRate, rateDate);
        for (BizCost cost : costs) {
            if (Objects.isNull(cost.getCostAmount())) {
                continue;
            }
            if (StringUtils.isNotBlank(cost.getCurrencyName())) {
                BigDecimal fixedCurrencyRate = CurrencyRateConvertUtil.getFixedCurrencyRate(fixedCurrencyRates,
                        cost.getCurrencyName());
                BigDecimal convert = CurrencyRateConvertUtil.newRuleConvertByFixedRate(cost.getCurrencyName(),
                        cost.getCostAmount(), fixedCurrencyRate);
                cost.setBaseCurrencyCostAmount(convert);
                if (convert != null) {
                    totalBaseCurrencyCostAmount = totalBaseCurrencyCostAmount.add(convert);
                }
            }
        }
        return totalBaseCurrencyCostAmount.compareTo(BigDecimal.ZERO) == 0 ? null : totalBaseCurrencyCostAmount;
    }

    /**
     * 编辑时出口订单数据校验
     *
     * @param base 基础信息
     * @return 是否错误
     */
    private BaseResult<String> checkBaseUpdate(BizExportOrderBase base) {
        BizExportOrderBase orderBase = checkAndGetOrder(base.getId());
        if (base.getSubmitDateRate() != null && base.getSubmitDate() == null) {
            base.setSubmitDate(orderBase.getSubmitDate());
        }
        // 单据状态不是未完成不允许修改
        if (!Objects.equals(orderBase.getDocumentStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_UPDATE_ERROR);
        }

        // 是否开启审批流，开启才校验审批规则
        if (BizCommonCheckUtils.isEnableApproval(base.getInstanceId())) {
            // 审批通过，包含第一级审批节点通过之后就不可编辑
            if (PcsFlowStateEnum.AGREED.getCode().equals(orderBase.getFlowState())) {
                log.info(">>> 出口订单审批状态为：{}，不可编辑！", orderBase.getFlowState());
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_UPDATE_ERROR);
            }
            // 多级审批节点下，只要第一级节点审批通过之后就不允许修改
            Boolean approved = pcsHiAssigneeService.checkWhetherFormApproved(orderBase.getId());
            if (PcsFlowStateEnum.PENDING.getCode().equals(orderBase.getFlowState()) && Boolean.TRUE.equals(approved)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_QUOTATION_APPROVED_PASS);
            }
        }
        return null;
    }

    /**
     * 批量修改单据状态
     *
     * @param idList id集合
     * @param value  单据状态
     */
    private void updateBatchDocumentStatus(List<Long> idList, Integer value) {
        update(new LambdaQueryWrapper<BizExportOrderBase>()
                .eq(BizExportOrderBase::getDocumentStatus, value)
                .in(BizExportOrderBase::getId, idList));
    }

    /**
     * 费用信息处理
     *
     * @param id   出口订单主键id
     * @param cost 费用信息封装
     */
    private void handleCost(Long id, BizCostManageVo cost) {
        if (Objects.isNull(cost)) {
            return;
        }
        cost.setBillId(id);
        cost.setBillType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        bizCostService.costManage(cost);
    }

    /**
     * 运输方案调整
     *
     * @param id            出口订单主键id
     * @param code          单据编号
     * @param transPlanCard 运输方案
     * @param currencyId    币别id
     * @param currencyName  币别id
     */
    private void handleTransPlan(Long id, String code, BizOrderTransPlanCard transPlanCard, Long currencyId, String currencyName) {
        if (Objects.isNull(transPlanCard)) {
            return;
        }
        transPlanCard.setBillId(id);
        transPlanCard.setBillType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        transPlanCard.setBillCode(code);
        setTransPlanCurrency(transPlanCard.getTransPlans(), currencyId, currencyName);
        transPlanCard.setIsSaleOrderModifiable(Boolean.TRUE);
        bizOrderTransPlanService.transPlanManage(transPlanCard);
    }

    /**
     * 设置运输方案币别信息
     *
     * @param transPlanList 运输方案
     * @param currencyId    币别id
     * @param currencyName  币别名称
     */
    private void setTransPlanCurrency(List<BizOrderTransPlan> transPlanList, Long currencyId, String currencyName) {
        if (CollUtil.isEmpty(transPlanList) || Objects.isNull(currencyId)) {
            return;
        }
        for (BizOrderTransPlan orderTransPlan : transPlanList) {
            orderTransPlan.setCurrencyId(currencyId);
            orderTransPlan.setCurrencyName(currencyName);
        }
    }

    /**
     * 出口订单溯源信息添加
     *
     * @param quotationIds        报价单id
     * @param id                  出口订单id
     * @param inquiryQuotationVos
     */
    private void generateTraceability(List<Long> quotationIds, Long id, String orderCode, List<BizGenerateInquiryQuotationVo> inquiryQuotationVos) {
        List<WmsOrderTrace> traceList = Lists.newArrayList();
        if (CollUtil.isEmpty(quotationIds)) {
            if (CollUtil.isEmpty(inquiryQuotationVos)) {
                traceList.add(getWmsOrderTrace(NumberConstants.LONG_ZERO, id, orderCode));
            } else {
                traceList.add(getWmsOrderTrace(inquiryQuotationVos.get(0).getInquiryId(), id, orderCode));
            }
        } else {
            for (Long quotationId : quotationIds) {
                traceList.add(getWmsOrderTrace(quotationId, id, orderCode));
            }
        }
        orderTraceService.insertBatch(traceList);
    }

    /**
     * 生成溯源数据
     *
     * @param preOrderId 前置订单ID
     * @param orderId    订单id
     * @return 溯源信息
     */
    private WmsOrderTrace getWmsOrderTrace(Long preOrderId, Long orderId, String orderCode) {
        WmsOrderTrace wmsOrderTrace = new WmsOrderTrace();
        wmsOrderTrace.setOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        wmsOrderTrace.setOrderId(orderId);
        wmsOrderTrace.setOrderCode(orderCode);
        wmsOrderTrace.setPreOrderId(preOrderId);
        return wmsOrderTrace;
    }

    /**
     * 退款申请单选单
     *
     * @param page    分页模型
     * @param keyword 单据编号
     * @param orgId   组织id
     * @return 选单列表
     */
    public Page<FmsApplyBillSelectBillPageVO> choiceBill(Page<FmsApplyBillSelectBillPageVO> page,
                                                         String keyword, Long orgId) {
        return baseMapper.choiceBill(page, keyword, orgId);
    }

    /**
     * 新增出口订单 设置交货日期
     *
     * @param trade 出口订单交易信息
     * @return 交货日期
     */
    private Date getDeliveryDate(BizExportOrderTrade trade) {
        if (Objects.isNull(trade)) {
            return null;
        }
        Date deliveryDate = Optional.of(trade)
                .map(BizExportOrderTrade::getDeliveryDate)
                .orElse(null);
        if (Objects.nonNull(deliveryDate) && Objects.nonNull(trade.getDeliveryDateType())
                && Objects.equals(NumberConstants.ZERO, trade.getDeliveryDateType())) {
            return deliveryDate;
        }
        return null;
    }

    /**
     * 更新交货日期
     *
     * @param base         基础信息
     * @param deliveryDate 交货日期
     */
    private void updateDeliveryDate(BizExportOrderBase base, Date deliveryDate) {
        if (Objects.isNull(base.getDeliveryDate()) || Objects.nonNull(deliveryDate)) {
            return;
        }
        LambdaUpdateWrapper<BizExportOrderBase> updateWrapper = new LambdaUpdateWrapper<BizExportOrderBase>()
                .set(BizExportOrderBase::getDeliveryDate, null)
                .eq(BizExportOrderBase::getId, base.getId());
        update(updateWrapper);
    }

    /**
     * 获取订单附件
     *
     * @param orderId 订单id
     * @return 订单附件
     */
    private List<BizFileResp> getOrderAttachment(Long orderId) {
        return fileRelatedSearchService.getFullFileByObjId(orderId);
    }

    /**
     * 获取产品关联文件
     *
     * @param orderId 订单id
     * @return 产品关联文件
     */
    private List<BizFileResp> getOrderProductAttachment(Long orderId) {
        List<BizExportOrderProduct> products = bizExportOrderProductService.getProductDetailListByOrderId(orderId);
        List<Long> pdIds = products.stream().map(BizExportOrderProduct::getPdId).collect(Collectors.toList());
        return fileRelatedSearchService.queryFileRespByObj(pdIds, FileObjTypeEnum.RELEVANT_FILE.getObjType());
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
        List<BizExportOrderBase> manages = this.list(new LambdaQueryWrapper<BizExportOrderBase>()
                .in(BizExportOrderBase::getId, ids));
        for (BizExportOrderBase info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getCode());
            model.setObjId(info.getId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 编辑时部分信息不修改 置为null
     *
     * @param base 订单基础信息
     */
    private void setDefaultNull(BizExportOrderBase base) {
        base.setCreateBy(null);
        base.setCreateTime(null);
        if (Objects.isNull(base.getCooperationBy())) {
            base.setCooperationBy(NumberConstants.LONG_ZERO);
        }
    }

    public void clearSubmitDate(Long id) {
        baseMapper.clearSubmitDate(id);
    }

    /**
     * 打印模板赠品商品处理
     *
     * @param products 订单商品信息
     */
    private void handlerProducts(List<BizExportOrderProductDetailRespVo> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }

        int index = 1;
        ListIterator<BizExportOrderProductDetailRespVo> iterator = products.listIterator();
        while (iterator.hasNext()) {
            BizExportOrderProductDetailRespVo product = iterator.next();
            product.setNumber(index++);
            // 纯赠品
            if (SalesOrderProductTypeEnum.GIFT.getCode().equals(product.getProductType())) {
                product.setQuantity(product.getGiveawayCount());
            } else if (Objects.nonNull(product.getGiveawayCount()) && product.getGiveawayCount().compareTo(BigDecimal.ZERO) > 0) {
                // 包含赠品
                BizExportOrderProductDetailRespVo giveawayProduct = new BizExportOrderProductDetailRespVo();
                BeanUtil.copyProperties(product, giveawayProduct);
                giveawayProduct.setQuantity(product.getGiveawayCount());
                giveawayProduct.setNumber(index++);
                giveawayProduct.setUnitPrice(BigDecimal.ZERO);
                giveawayProduct.setOrderAmount(BigDecimal.ZERO);
                iterator.add(giveawayProduct);
                // 拆行插入的赠品行不会再次进入循环，需按赠品数量单独计算包装件数、包装毛重
                giveawayProduct.setPackageNum(PackageCalcUtil.calcPackageNum(giveawayProduct.getQuantity(), giveawayProduct.getPackageCount()));
                giveawayProduct.setPackageGrossWeight(PackageCalcUtil.calcPackageGrossWeight(
                        giveawayProduct.getQuantity(), giveawayProduct.getPackageCount(), giveawayProduct.getPackageGrossWeight()));
            }

            // 填充包装件数、包装毛重（包装毛重 = 包装数 × 单件包装毛重），数据无效时为空
            BigDecimal unitGrossWeight = product.getPackageGrossWeight();
            product.setPackageNum(PackageCalcUtil.calcPackageNum(product.getQuantity(), product.getPackageCount()));
            product.setPackageGrossWeight(PackageCalcUtil.calcPackageGrossWeight(
                    product.getQuantity(), product.getPackageCount(), unitGrossWeight));
        }
    }


    /**
     * 查询执行中订单个数
     *
     * @param orgId 组织id
     * @return 订单数量
     */
    public long checkOrderInExecution(Long orgId) {
        return count(new LambdaQueryWrapper<BizExportOrderBase>()
                .eq(BizExportOrderBase::getDocumentStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .eq(BizExportOrderBase::getOrgId, orgId));
    }

    /**
     * 校验订单是否存在
     *
     * @param id 订单id
     * @return 订单信息
     */
    public BizExportOrderBase checkAndGetOrder(Long id) {
        BizExportOrderBase orderBase = getById(id);
        if (Objects.isNull(orderBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_EXPORT_ORDER_NO_FOUND);
        }
        return orderBase;
    }

    public BaseResult<Object> markedDirectShipments(Long id) {
        checkAndGetOrder(id);
        if (purchaseOrderService.checkPurchaseOrderIsMerge(id)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECT_ORDER_HAVE_BEEN_COMBINED);
        }

        update(new LambdaUpdateWrapper<BizExportOrderBase>()
                .set(BizExportOrderBase::getIsFactoryDirect, Boolean.TRUE)
                .eq(BizExportOrderBase::getId, id));
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> unflagDirectShipments(Long id) {
        checkAndGetOrder(id);
        if (purchaseOrderService.checkPurchaseOrderIsMerge(id)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECT_ORDER_HAVE_BEEN_COMBINED);
        }

        update(new LambdaUpdateWrapper<BizExportOrderBase>()
                .set(BizExportOrderBase::getIsFactoryDirect, Boolean.FALSE)
                .eq(BizExportOrderBase::getId, id));
        return BaseResult.ofSuccess();
    }

    /**
     * 修改 协作人
     *
     * @param reqVo 修改信息
     * @return 修改结果
     */
    public BaseResult<Object> updateBatchCoordinator(BizExportOrderCoordinatorReqVo reqVo) {
        List<BizExportOrderBase> result = Lists.newArrayList();
        SecurityUserInfo user = SecurityUtil.getUser();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(reqVo.getOrderIds())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CANCEL_VOID_NUMBER_ERROR);
            }
            // 根据订单id获取订单信息
            List<BizExportOrderBase> orderBaseList = listByIds(reqVo.getOrderIds());
            result.addAll(orderBaseList);
        } else {
            BizExportOrderSelVo orderSelVo = reqVo.getReqVo();
            setData(orderSelVo, user);
            Page<BizExportOrderVo> page = new Page<>(NumberConstants.INTEGER_ONE, Integer.MAX_VALUE);
            Page<BizExportOrderVo> bizExportOrderVoPage = baseMapper.pageExportOrder(page, orderSelVo);
            result.addAll(bizExportOrderVoPage.getRecords());
        }
        if (CollUtil.isEmpty(result)) {
            return BaseResult.ofSuccess();
        }
        List<Long> idList = result.stream().map(BizExportOrderBase::getId).toList();
        return QuickSqlUtil.updateBatchCoordinator(baseMapper, idList, reqVo.getCooperationBy(), ColumnUtil.getFieldNameToUnderlineCase(BizExportOrderBase::getId));
    }

    /**
     * 设置赠品订单数据
     *
     * @param records 出口订单数据
     */
    private void setGiveaway(List<BizExportOrderVo> records) {
        List<Long> orderIds = records.stream().map(BizExportOrderVo::getId).toList();
        List<BizGiveawayOrderBasePageVo> giveOrders = giveawayOrderBaseService.getGiveOrderByOrderIds(orderIds);
        List<BizExportGiveawayPageVo> giveawayPageVos = CollUtil.trans(giveOrders, g -> {
            BizExportGiveawayPageVo exportGiveawayPageVo = new BizExportGiveawayPageVo();
            BeanUtil.copyProperties(g, exportGiveawayPageVo);
            exportGiveawayPageVo.setCode(g.getOrderCode());
            exportGiveawayPageVo.setDocumentStatus(g.getOrderStatus());
            exportGiveawayPageVo.setDocumentDate(g.getOrderDate());
            exportGiveawayPageVo.setCurrencyName(g.getCurrencyType());
            exportGiveawayPageVo.setCustomerCountryName(g.getCountryName());
            exportGiveawayPageVo.setReceiptStatus(g.getSaleOrderReceiptStatus());
            return exportGiveawayPageVo;
        }).stream().toList();
        Map<Long, List<BizExportGiveawayPageVo>> saleOrderMap = giveawayPageVos.stream().filter(v -> v.getSaleOrderId() != null)
                .collect(Collectors.groupingBy(BizExportGiveawayPageVo::getSaleOrderId));
        List<BizSaleOrderProductCountVo> bizSaleOrderProductCountVos = bizExportOrderProductService.selectProductCountByOrderId(orderIds);
        Map<Long, BigDecimal> orderProductCountMap = bizSaleOrderProductCountVos.stream()
                .filter(vo -> Objects.nonNull(vo.getProductCount()))
                .collect(Collectors.toMap(BizSaleOrderProductCountVo::getOrderId, BizSaleOrderProductCountVo::getProductCount));
        for (BizExportOrderVo exportOrderVo : records) {
            exportOrderVo.setGiveawayOrderBaseList(saleOrderMap.getOrDefault(exportOrderVo.getId(), Lists.newArrayList()));
            exportOrderVo.setOrderProductCount(orderProductCountMap.getOrDefault(exportOrderVo.getId(), BigDecimal.ZERO));
        }
    }

    /**
     * 设置协作人、创建人名称信息
     *
     * @param records 订单数据
     */
    private void setUserName(List<BizExportOrderVo> records) {
        Set<Long> userIds = records.stream().map(BizExportOrderVo::getCooperationBy)
                .filter(coo -> !Objects.equals(coo, NumberConstants.LONG_ZERO))
                .collect(Collectors.toSet());
        userIds.addAll(records.stream().map(BizExportOrderVo::getCreateBy)
                .filter(pre -> !Objects.equals(pre, NumberConstants.LONG_ONE))
                .collect(Collectors.toSet()));

        // 跟单员信息
        userIds.addAll(records.stream().map(BizExportOrderVo::getFollowerId)
                .filter(pre -> !Objects.equals(pre, NullDefaultConstants.NULL_LONG))
                .collect(Collectors.toSet()));


        if (CollUtil.isEmpty(userIds)) {
            return;
        }

        // 获取用户数据
        List<SysUser> sysUsers = userQueryService.listByIds(userIds);
        Map<Long, String> userMap = sysUsers.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
        userMap.put(CommonConstants.SYSTEM_BY, i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
        for (BizExportOrderVo r : records) {
            r.setCooperationName(userMap.getOrDefault(r.getCooperationBy(), r.getCooperationName()));
            r.setCreateName(userMap.getOrDefault(r.getCreateBy(), r.getCreateName()));
            r.setFollowerName(userMap.getOrDefault(r.getFollowerId(), r.getFollowerName()));
        }
    }

    public List<BizExportOrderProduct> getPdPackageSnapshot(List<Long> exportOrderIds, List<Long> exportPdIds) {
        return bizExportOrderProductService.selectProductByOrderPdId(exportOrderIds, exportPdIds);
    }

    /**
     * 付款申请单选单
     *
     * @param page  分页模型
     * @param reqVO 查询参数
     * @return 结果
     */
    public Page<FmsApplyBillSelectBillPageVO> choiceBill(Page<FmsApplyBillSelectBillPageVO> page,
                                                         FmsApplyBillSelectBillReqVO reqVO) {
        return baseMapper.choiceBillForPaymentApply(page, reqVO);
    }

    public Page<FmsOtherReceiptChoiceBillRespVo> choiceBillOtherReceipt(Page<FmsOtherReceiptChoiceBillRespVo> page, FmsOtherReceiptChoiceBillPageVo pageVo) {
        return baseMapper.choiceBillOtherReceipt(page, pageVo);
    }

    public List<BizExportOrderBase> getExportOrdersByOrderIdsAndStatus(List<Long> sourceOrderIds, List<Integer> status) {
        return baseMapper.selectList(new LambdaQueryWrapper<BizExportOrderBase>().in(BizExportOrderBase::getId, sourceOrderIds)
                .in(BizExportOrderBase::getDocumentStatus, status)
                .eq(BizExportOrderBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
    }

    public List<BizSaleFollowerRespVo> querySaleFollower(List<Long> saleIds) {
        return baseMapper.querySaleFollower(saleIds);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<BizFileResp>> uploadFile(List<BizFileReq> fileReq) {
        boolean b = sysFileService.updateFileRelated(fileReq, null);
        if (b) {
            Long objId = fileReq.get(0).getObjId();
            // ── 备案库资料同步触发点 4：出口订单合同附件变更（订单→电子报关单→备案库）
            filingMaterialTriggerService.syncOnSourceAttachmentChanged(
                    com.huake.erp.model.base.enums.FileObjTypeEnum.EXPORT_ORDER.getObjType(), List.of(objId));
            List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjId(objId);
            return BaseResult.ofSuccess(fileRespList);
        }

        return BaseResult.ofFail(FileErrorCode.STREAM_FILE_UPLOAD_FAILED);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> deleteFile(List<BizFileReq> fileReq) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (CollUtil.isEmpty(fileReq)) {
            return BaseResult.ofSuccess();
        }
        BizFileReq bizFileReq = fileReq.get(0);
        List<Long> deleteIdList = bizFileReq.getDeleteIdList();
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjId(bizFileReq.getObjId());
        for (BizFileResp bizFileResp : fileRespList) {
            if (deleteIdList.contains(bizFileResp.getRelatedId())) {
                if (!bizFileResp.getCreateBy().equals(user.getUserId())) {
                    return BaseResult.ofFail(FmsErrorCode.PAYMENT_BILL_ATTACHMENTS_UPLOADED_BY_OTHERS_CANNOT_DELETED);
                }
            }
        }
        sysFileService.updateFileRelated(fileReq);
        // ── 备案库资料同步触发点 4：出口订单合同附件删除
        filingMaterialTriggerService.syncOnSourceAttachmentChanged(
                com.huake.erp.model.base.enums.FileObjTypeEnum.EXPORT_ORDER.getObjType(), List.of(bizFileReq.getObjId()));
        return BaseResult.ofSuccess();
    }

    private void handlerCustomerInfo(BizExportOrderBase base) {
        if (ObjectUtil.isNull(base.getCustomerId())) {
            return;
        }

        CrmCustomerBase customerBase = crmCustomerBaseService.getById(base.getCustomerId());
        if (ObjectUtil.isNotNull(customerBase)) {
            base.setCustomerName(customerBase.getCustomerName());
            base.setCustomerCode(customerBase.getCustomerCode());
            base.setOriginalCustomerId(base.getCustomerId());
        }

        CrmCustomerDetail crmDetail = customerDetailService.getOne(new LambdaQueryWrapper<CrmCustomerDetail>()
                .eq(CrmCustomerDetail::getCustomerId, base.getCustomerId()));
        if (ObjectUtil.isNotNull(crmDetail) && CharSequenceUtil.isNotBlank(crmDetail.getCountryName())) {
            base.setCustomerCountryName(crmDetail.getCountryName());
        }
    }

    /**
     * 处理币别符号
     *
     * @param printVo 内销订单信息
     */
    private void handlerCurrencySymbol(BizExportOrderDetailPrintVo printVo) {
        BizExportOrderVo orderBase = printVo.getBase();
        String currencySymbol = StringUtils.isBlank(orderBase.getCurrencySymbol()) ? StringUtils.EMPTY : orderBase.getCurrencySymbol();
        if (CollUtil.isNotEmpty(printVo.getProducts())) {
            printVo.getProducts().forEach(product -> product.setCurrencySymbol(currencySymbol));
        }
        if (CollUtil.isNotEmpty(printVo.getCosts())) {
            printVo.getCosts().forEach(cost -> cost.setCurrencySymbol(currencySymbol));
        }
    }

    public List<BizSaleOrderProductAndCostRespVo.ProductRespVo> getAllProductInfosBySaleOrderId(Long saleOrderId) {
        return bizExportOrderProductService.getAllProductInfosBySaleOrderId(saleOrderId);
    }

    public Map<Long, List<BizSaleOrderProductAndCostRespVo.ProductRespVo>> getAllProductInfosBySaleOrderIds(List<Long> exportOrderIds) {
        List<BizSaleOrderProductAndCostRespVo.ProductRespVo> productFlatList =  bizExportOrderProductService.getAllProductInfosBySaleOrderIds(exportOrderIds);
        return productFlatList.stream()
                .collect(Collectors.groupingBy(
                        BizSaleOrderProductAndCostRespVo.ProductRespVo::getOrderId
                ));
    }

    public void batchUpdateInvoiceStatus(Integer invoicedStatus, List<Long> idList) {
        baseMapper.batchUpdateInvoiceStatus(invoicedStatus, idList);
    }
}
