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
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.controller.BizSaleOrderCommonService;
import com.huake.erp.business.dao.BizDomesticOrderBaseMapper;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderCollectionPlan;
import com.huake.erp.business.entity.BizDomesticOrderFinancialInfo;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizDomesticOrderTrade;
import com.huake.erp.business.entity.BizExportMark;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.BizSaleQuotationSheetBase;
import com.huake.erp.business.entity.sale.BizSaleOrderChange;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizSchemeNameEnum;
import com.huake.erp.business.enums.SalesOrderProductTypeEnum;
import com.huake.erp.business.enums.WmsOrderTraceDirectionEnum;
import com.huake.erp.business.service.imports.ErpService;
import com.huake.erp.business.service.inq.InqSaleInquiryRelationService;
import com.huake.erp.business.service.inq.annotation.InqAggregateWrite;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.service.print.ExcelFileCheckService;
import com.huake.erp.business.service.printutils.HtmlToPdfUtils;
import com.huake.erp.business.service.sale.BizDomesticOrderBaseVersionService;
import com.huake.erp.business.service.sale.BizSaleOrderChangeService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.JhStringUtil;
import com.huake.erp.business.util.PackageCalcUtil;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.util.serializer.BizSaleOrderCommonUtil;
import com.huake.erp.business.vo.req.BizCostManageVo;
import com.huake.erp.business.vo.req.BizDomesticOrderAddReqVo;
import com.huake.erp.business.vo.req.BizDomesticOrderApprovalReqVo;
import com.huake.erp.business.vo.req.BizDomesticOrderBaseAdd;
import com.huake.erp.business.vo.req.BizDomesticOrderBaseReqVo;
import com.huake.erp.business.vo.req.BizDomesticOrderCollectionPlanAdd;
import com.huake.erp.business.vo.req.BizDomesticOrderCoordinatorReqVo;
import com.huake.erp.business.vo.req.BizDomesticOrderProductAdd;
import com.huake.erp.business.vo.req.BizMarkEditVo;
import com.huake.erp.business.vo.req.BizOrderApprovalReqVo;
import com.huake.erp.business.vo.req.BizOrderTransPlanEditVo;
import com.huake.erp.business.vo.resp.BizDomesticGiveawayPageVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderBaseDetailRespVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderBasePageVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderDetailOtherPrintVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderDetailPrintVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderDetailVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderHistoryPriceRespVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderProductDetailRespVo;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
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
import com.huake.erp.crm.service.CustomerBaseOrderService;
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
import com.huake.erp.inter.ErpServiceFactory;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.PvEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.response.IResultCode;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.CheckPrintDataAttachmentVo;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.SysBaseData;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.enums.AttachmentTypeEnum;
import com.huake.erp.model.system.enums.PrintExtEnum;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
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
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysContractService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.vo.resp.BizSaleOrderCollectionPlanSelRespVo;
import com.huake.erp.workflow.service.PcsHiAssigneeService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.math3.util.Pair;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 内销订单服务层
 *
 * @author jiangzc
 * @since 2023-03-03
 */
@Service("bizDomesticOrderBaseService")
@Slf4j
@PrintTemplateData(billType = SysRuleBillCodeEnum.DOMESTIC_ORDERS, dataCode = "domestic")
@FileObjTypeData(objType = {FileObjTypeEnum.DOMESTIC_ORDER})
public class BizDomesticOrderBaseService extends ServiceImpl<BizDomesticOrderBaseMapper, BizDomesticOrderBase>
        implements IBizPrintService, IFileObjService {

    @Resource
    private SysContractService sysContractService;
    @Resource
    private BizCostService bizCostService;
    @Resource
    private BizDomesticOrderBaseService selfService;
    @Resource
    private BizSaleOrderCompleteJudgeService saleOrderCompleteJudgeService;
    @Resource
    private BizDomesticOrderProcessService domesticOrderProcessService;
    @Resource
    private BizDomesticOrderTradeService tradeService;
    @Resource
    private BizDomesticOrderFinancialInfoService financialInfoService;
    @Resource
    private BizDomesticOrderCollectionPlanService collectionPlanService;
    @Resource
    private BizExportMarkService bizExportMarkService;
    @Resource
    private BizOrderTransPlanService bizOrderTransPlanService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private CrmCustomerBaseService customerBaseService;
    @Resource
    private CrmCustomerDetailService customerDetailService;
    @Resource
    private SysBaseDataService sysBaseDataService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private BizSaleOrderCommonService bizSaleOrderCommonService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private BizValidService validService;
    @Resource
    private PcsHiAssigneeService pcsHiAssigneeService;
    @Resource
    private ExcelFileCheckService fileCheckService;
    @Resource
    private BizGiveawayOrderBaseService giveawayOrderBaseService;
    @Resource
    private BizDomesticOrderProductService domesticOrderProductService;
    @Resource
    private ErpServiceFactory erpServiceFactory;
    @Resource
    private BizSaleQuotationSheetService quotationSheetService;
    @Resource
    private BizSaleOrderService saleOrderService;
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private CrmValueCommonService crmValueCommonService;
    @Resource
    private BizCommonService bizCommonService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private InqSaleInquiryRelationService saleInquiryRelationService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private BizDomesticOrderBaseVersionService domesticOrderBaseVersionService;
    @Resource
    private BizSaleOrderChangeService saleOrderChangeService;
    @Resource
    private CustomerBaseOrderService customerBaseOrderService;

    private static void setData(BizDomesticOrderBaseReqVo reqVo, SecurityUserInfo user) {
        reqVo.setUserId(user.getUserId());
        reqVo.setOrgId(user.getOrgId());
        if (ObjectUtil.isNotNull(reqVo.getOrderTimeEnd())) {
            reqVo.setOrderTimeEnd(DateUtil.endOfDay(reqVo.getOrderTimeEnd()));
        }
    }

    /**
     * 内销订单分页-漏斗【部门】
     *
     * @return
     */
    public BaseResult<Page<DeptIdName>> funnelDept(BizDomesticOrderBaseReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<DeptIdName> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<DeptIdName> deptIdNamePage = baseMapper.listDept(page, reqVo);
        List<DeptIdName> deptIdNameList = deptIdNamePage.getRecords();
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollectionUtils.isNotEmpty(deptIdNameList)) {
            deptIdNameList.forEach(deptIdName -> {
                if (Objects.equals(deptIdName.getDeptId(), NullDefaultConstants.NULL_LONG)) {
                    deptIdName.setDeptId(NullDefaultConstants.NULL_LONG);
                    deptIdName.setDeptName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            });
        }
        return BaseResult.ofSuccess(deptIdNamePage);
    }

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
            if (org.apache.commons.lang3.ObjectUtils.isEmpty(baseCurrencyOrderAmount)) {
                baseCurrencyOrderAmount = BigDecimal.ZERO;
            }
            baseCurrencyOrderAmountTotal.set(baseCurrencyOrderAmountTotal.get().add(baseCurrencyOrderAmount));
        });

        return baseCurrencyOrderAmountTotal.get();
    }

    private static void syncDate(BizDomesticOrderAddReqVo addReqVo, BizDomesticOrderBase bizDomesticOrderBase) {
        if (ObjectUtil.isNotNull(addReqVo.getOrderTrade())) {
            if (ObjectUtil.equals(NumberConstants.ZERO, addReqVo.getOrderTrade().getDeliveryDateType())) {
                bizDomesticOrderBase.setDeliveryDate(addReqVo.getOrderTrade().getDeliveryDate());
            } else {
                bizDomesticOrderBase.setDeliveryDate(null);
            }
        }
    }

    /**
     * 按同一版本的原币兑本位币快照设置订单金额。
     *
     * @param addReqVo 订单金额信息
     * @param orderBase 订单基础信息
     */
    public void setOrderAmount(BizDomesticOrderAddReqVo addReqVo, BizDomesticOrderBase orderBase) {
        if (CharSequenceUtil.isNotBlank(addReqVo.getOrderBase().getCurrencyType())) {
            setAmount(addReqVo.getOrderBase().getCurrencyType(), orderBase);
        }
    }

    /**
     * 设置订单内金额
     *
     * @param currencyTypeName 订单币别名称
     * @param orderBase        订单基础信息
     */
    private static void setAmount(String currencyTypeName, BizDomesticOrderBase orderBase) {
        BigDecimal fixedRate = orderBase.getSubmitDateRate();
        // 本位币产品金额总和
        BigDecimal totalProductAmountConvert = CurrencyRateConvertUtil.newRuleConvertByFixedRate(currencyTypeName,
                orderBase.getTotalProductAmount(), fixedRate);
        orderBase.setBaseCurrencyTotalProductAmount(settingAmountFormat(totalProductAmountConvert));
        // 本位币费用金额总和
        BigDecimal totalExpensesAmountConvert = CurrencyRateConvertUtil.newRuleConvertByFixedRate(currencyTypeName,
                orderBase.getTotalExpensesAmount(), fixedRate);
        orderBase.setBaseCurrencyTotalExpensesAmount(settingAmountFormat(totalExpensesAmountConvert));
        //总金额
        BigDecimal totalOrderAmountConvert = CurrencyRateConvertUtil.newRuleConvertByFixedRate(currencyTypeName, orderBase.getTotalOrderAmount(),
                fixedRate);
        orderBase.setBaseCurrencyTotalOrderAmount(settingAmountFormat(totalOrderAmountConvert));
    }

    public static void buildParam(List<BizDomesticOrderBase> orderBases, List<CrmCustomerBase> customerList,
                                  List<CrmCustomerDetail> customerDetails, List<SysBaseData> dataList,
                                  Integer warehousingStatus, Boolean isApprove) {
        for (BizDomesticOrderBase orderBase : orderBases) {
            for (CrmCustomerDetail customerDetail : customerDetails) {
                //客户信息更新
                if (customerDetail.getCustomerId().equals(orderBase.getCustomerId())) {
                    orderBase.setCustomerCountryName(customerDetail.getCountryName());
                    orderBase.setCustomerCity(customerDetail.getCityName());
                }
            }

            //币别更新
            for (MBaseData data : dataList) {
                if (data.getBaseDataId().equals(orderBase.getCurrencyTypeId())) {
                    orderBase.setCurrencyType(data.getEnName());
                }
            }

            //状态更新
            if (Boolean.FALSE.equals(isApprove)) {
                orderBase.setWarehousingStatus(warehousingStatus);
            }
        }
    }


    /**
     * 分页查询
     *
     * @param reqVo 筛选条件
     * @return 符合条件的列表
     */
    public BaseResult<Page<BizDomesticOrderBasePageVo>> findList(BizDomesticOrderBaseReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<BizDomesticOrderBasePageVo> reqPage = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setNullChargeUser(CollUtil.isNotEmpty(reqVo.getChargeUserIdList()) && reqVo.getChargeUserIdList().contains(NullDefaultConstants.NULL_LONG));
        Page<BizDomesticOrderBasePageVo> respPage = baseMapper.findList(reqVo, reqPage, user.getUserId());
        List<BizDomesticOrderBasePageVo> records = respPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            // 查询内销订单关联的赠品订单
            List<Long> orderIds = records.stream().map(BizDomesticOrderBasePageVo::getOrderId).toList();
            Map<Long, List<BizDomesticGiveawayPageVo>> saleOrderMap = getSaleOrderMap(orderIds);
            // 查询内销订单对应的产品数量（忽略单位，仅做数值加法）
            List<BizSaleOrderProductCountVo> bizSaleOrderProductCountVos = domesticOrderProductService.selectProductCountByOrderId(orderIds);
            Map<Long, BigDecimal> orderProductCountMap = bizSaleOrderProductCountVos.stream()
                    .filter(vo -> Objects.nonNull(vo.getProductCount()))
                    .collect(Collectors.toMap(BizSaleOrderProductCountVo::getOrderId, BizSaleOrderProductCountVo::getProductCount));
            // 查询协作人、创建人名称
            Map<Long, String> userMap = getUserMap(records);

            for (BizDomesticOrderBasePageVo order : records) {
                // 设置赠品订单和产品数量
                order.setGiveawayOrderBaseList(saleOrderMap.getOrDefault(order.getOrderId(), Lists.newArrayList()));
                order.setOrderProductCount(orderProductCountMap.getOrDefault(order.getOrderId(), BigDecimal.ZERO));
                // 实时设置协作人、创建人名称
                order.setCooperationName(userMap.getOrDefault(order.getCooperationBy(), order.getCooperationName()));
                order.setCreateName(userMap.getOrDefault(order.getCreateBy(), order.getCreateName()));
                // 实时设置 跟单员名称
                order.setFollowerName(userMap.getOrDefault(order.getFollowerId(), order.getFollowerName()));
            }

            // 设置客户分管人信息
            crmValueCommonService.setChargeUserName(records.stream().filter(r -> Objects.nonNull(r.getCustomerId())).toList(),
                    BizDomesticOrderBasePageVo::getCustomerId,
                    BizDomesticOrderBasePageVo::setChargeUsers);
            respPage.setRecords(records);
        }
        return BaseResult.ofSuccess(respPage);
    }

    @NotNull
    private Map<Long, List<BizDomesticGiveawayPageVo>> getSaleOrderMap(List<Long> orderIds) {
        List<BizGiveawayOrderBasePageVo> giveOrders = giveawayOrderBaseService.getGiveOrderByOrderIds(orderIds);
        List<BizDomesticGiveawayPageVo> giveawayPageVos = CollUtil.trans(giveOrders, g -> {
            BizDomesticGiveawayPageVo domesticGiveawayPageVo = new BizDomesticGiveawayPageVo();
            BeanUtil.copyProperties(g, domesticGiveawayPageVo);
            domesticGiveawayPageVo.setApprovalStatus(g.getFlowStatus());
            domesticGiveawayPageVo.setPreparedName(g.getCreateName());
            domesticGiveawayPageVo.setReceiptStatus(g.getSaleOrderReceiptStatus());
            return domesticGiveawayPageVo;
        }).stream().toList();
        return giveawayPageVos.stream().filter(v -> v.getSaleOrderId() != null)
                .collect(Collectors.groupingBy(BizDomesticGiveawayPageVo::getSaleOrderId));
    }

    @NotNull
    private Map<Long, String> getUserMap(List<BizDomesticOrderBasePageVo> records) {
        Set<Long> userIds = records.stream().map(BizDomesticOrderBasePageVo::getCooperationBy)
                .filter(coo -> !Objects.equals(coo, NumberConstants.LONG_ZERO))
                .collect(Collectors.toSet());
        userIds.addAll(records.stream().map(BizDomesticOrderBasePageVo::getCreateBy)
                .filter(pre -> !Objects.equals(pre, NumberConstants.LONG_MINUS_ONE))
                .collect(Collectors.toSet()));
        // 跟单员信息
        userIds.addAll(records.stream().map(BizDomesticOrderBasePageVo::getFollowerId)
                .filter(pre -> !Objects.equals(pre, NullDefaultConstants.NULL_LONG))
                .collect(Collectors.toSet()));
        if (CollUtil.isNotEmpty(userIds)) {
            // 获取用户数据
            List<SysUser> sysUsers = sysUserService.listByIds(userIds);
            Map<Long, String> collect = sysUsers.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
            if (userIds.contains(CommonConstants.SYSTEM_BY)) {
                collect.put(CommonConstants.SYSTEM_BY, i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
            }
            return collect;
        }
        return new HashMap<>();
    }


    public BaseResult<BizSaleOrderProductCountResp> findListCorrelationQuantity(BizDomesticOrderBaseReqVo reqVo) {
        BizDomesticOrderBaseReqVo.AdvancedSearch searchCriteria = reqVo.getSearchCriteria();
        BizSaleOrderProductCountResp resp = new BizSaleOrderProductCountResp();
        if (StringUtils.isBlank(reqVo.getKeyword()) && (StringUtils.isBlank(searchCriteria.getProductCode())
                && StringUtils.isBlank(searchCriteria.getProductCnName())
                && StringUtils.isBlank(searchCriteria.getProductCnMode()))) {
            return BaseResult.ofSuccess(resp);
        }
        if (ObjectUtil.isNotNull(reqVo.getOrderTimeEnd())) {
            reqVo.setOrderTimeEnd(DateUtil.endOfDay(reqVo.getOrderTimeEnd()));
        }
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
        if (ObjectUtil.isNull(searchCriteria)) {
            return BaseResult.ofSuccess(resp);
        }
        if (ObjectUtil.isNotNull(searchCriteria) && (StringUtils.isBlank(searchCriteria.getProductCode())
                && StringUtils.isBlank(searchCriteria.getProductCnName())
                && StringUtils.isBlank(searchCriteria.getProductCnMode()))) {
            return BaseResult.ofSuccess(resp);
        }
        // 查询命中产品信息
        List<Long> orderIds = allListNum.stream().map(BizSaleOrderProductCountVo::getOrderId).toList();
        if (CollUtil.isEmpty(orderIds)) {
            return BaseResult.ofSuccess(resp);
        }
        List<BizSaleOrderProductCountVo> productNum = domesticOrderProductService.findProductNum(orderIds, searchCriteria);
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

    public BaseResult<BizDomesticOrderDetailVo> detail(Long orderId, String version) {
        if (CharSequenceUtil.isBlank(version)) {
            return detail(orderId);
        }
        // 解析版本号，去掉 "V" 前缀
        String versionNum = version.toUpperCase().startsWith("V") ? version.substring(1) : version;
        // 通过 sourceOrderId 和 version 查找对应的变更单，组织参与条件避免跨组织取到同号版本
        BizSaleOrderChange changeOrder = saleOrderChangeService.getOne(
                new LambdaQueryWrapper<BizSaleOrderChange>()
                        .eq(BizSaleOrderChange::getSourceOrderId, orderId)
                        .eq(BizSaleOrderChange::getVersion, Integer.valueOf(versionNum))
                        .eq(BizSaleOrderChange::getOrgId, SecurityUtil.getUser().getOrgId())
                        .last("LIMIT 1"));
        if (changeOrder == null) {
            throw new ServiceException(BusinessCenterErrorCode.E39541);
        }
        return BaseResult.ofSuccess(domesticOrderBaseVersionService.getDomesticDetailByVersionIdWithDecorations(changeOrder.getId(), true));
    }

    /**
     * 获取内销订单详情
     *
     * @param orderId 内销订单id
     * @return 获取内销订单对象
     */
    public BaseResult<BizDomesticOrderDetailVo> detail(Long orderId) {
        BizDomesticOrderDetailVo detail = new BizDomesticOrderDetailVo();
        BizDomesticOrderBase bizDomesticOrderBase = checkAndGetOrder(orderId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (!Objects.equals(bizDomesticOrderBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NO_EXIST);
        }

        BizDomesticOrderBaseDetailRespVo baseDetail = new BizDomesticOrderBaseDetailRespVo();
        BeanUtil.copyProperties(bizDomesticOrderBase, baseDetail);
        // 实时获取创建人名称、协作人名称
        List<Long> userIds = new ArrayList<>();
        userIds.add(bizDomesticOrderBase.getCreateBy());
        userIds.add(bizDomesticOrderBase.getCooperationBy());
        userIds.add(bizDomesticOrderBase.getFollowerId());
        List<SysUser> sysUsers = sysUserService.getUserByIds(userIds);
        Map<Long, String> userMap = sysUsers.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
        if (ObjectUtil.equals(CommonConstants.SYSTEM_BY, bizDomesticOrderBase.getCreateBy())) {
            baseDetail.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
        } else {
            baseDetail.setCreateName(userMap.getOrDefault(bizDomesticOrderBase.getCreateBy(), bizDomesticOrderBase.getCreateName()));
        }
        baseDetail.setCooperationName(userMap.get(bizDomesticOrderBase.getCooperationBy()));
        baseDetail.setProcessStatus(bizDomesticOrderBase.getFlowStatus());
        baseDetail.setTotalOrderAmountInWords(HtmlToPdfUtils.convertToChinese(bizDomesticOrderBase.getTotalOrderAmount()));

        // 设置跟单员
        baseDetail.setFollowerName(userMap.get(bizDomesticOrderBase.getFollowerId()));
        if (Objects.nonNull(baseDetail.getCurrencyTypeId())) {
            MBaseData data = sysBaseDataService.selectOneById(baseDetail.getCurrencyTypeId());
            baseDetail.setCurrencySymbol(Objects.nonNull(data) ? data.getCurrencySymbol() : "");
        }
        detail.setOrderBase(baseDetail);

        //主单附件信息
        List<BizFileResp> orderFiles = fileRelatedSearchService.getFullFileByObjId(orderId);
        baseDetail.setFiles(orderFiles);

        //查询产品信息
        List<BizDomesticOrderProductDetailRespVo> products = domesticOrderProductService.getProductDetailByOrderId(orderId);
        List<Long> pdIds = products.stream().map(BizDomesticOrderProduct::getPdId).toList();
        List<BizFileResp> prodFiles = fileRelatedSearchService.queryFileRespByObj(pdIds, FileObjTypeEnum.RELEVANT_FILE.getObjType());
        if (CollUtil.isNotEmpty(prodFiles)) {
            List<BizFileResp> files = baseDetail.getFiles();
            files.addAll(prodFiles);
            baseDetail.setFiles(files);
            detail.setOrderBase(baseDetail);
        }

        detail.setOrderProducts(products);

        //查询费用信息
        List<BizCost> costs = bizCostService.getCostListByBillId(orderId);
        detail.setOrderCosts(costs);

        //查询交易信息
        BizDomesticOrderTrade trade = tradeService.getTradeByOrderId(orderId);
        detail.setOrderTrade(trade);

        //查询财务信息
        BizDomesticOrderFinancialInfo financialInfo = financialInfoService.getFinancialInfoByOrderId(orderId);
        if (ObjectUtil.isNull(financialInfo)) {
            financialInfo = new BizDomesticOrderFinancialInfo();
            financialInfo.setOrderId(orderId);
        }
        detail.setFinancialInfo(financialInfo);

        //查询收款计划
        List<BizDomesticOrderCollectionPlan> plans = collectionPlanService.getCollectionPlansByOrderId(orderId);
        detail.setCollectionPlans(plans);

        List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjId(orderId);
        //查询唛头信息
        detail.setMark(exportOrderBaseService.getMarkByOrderId(orderId, files));

        //查询运输方案
        detail.setTransPlanCards(bizOrderTransPlanService.getTransPlanBySaleId(orderId,
                Objects.equals(BizOrderStatusEnum.CANCELLED.getValue(), bizDomesticOrderBase.getOrderStatus())));
        //查询附件信息
        detail.setFiles(files);
        // 查询上游单据的结算方式
        if (Objects.nonNull(bizDomesticOrderBase.getSourceOrderId())) {
            DownListVo clearingFormById =
                    quotationSheetService.getClearingFormById(bizDomesticOrderBase.getSourceOrderId());
            baseDetail.setClearingFormId(clearingFormById.getId());
            baseDetail.setClearingFormName(clearingFormById.getValue());
        }
        return BaseResult.ofSuccess(detail);
    }


    public BaseResult<Long> prepareAdd(BizDomesticOrderAddReqVo addReqVo, Long id) {
        addReqVo.getOrderBase().setSubmitDate(null);
        addReqVo.getOrderBase().setSubmitDateRate(null);
        return selfService.add(addReqVo, id);
    }

    /**
     * 新增数据
     *
     * @param addReqVo 实例对象
     * @param id       报价单id列表
     * @return 订单主键id
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.DOMESTIC_ORDER, operateType = BizOrderOperateTypeEnum.INSERT)
    @InqAggregateWrite(adoptions = "#p0.inquiryQuotationVos", billType = BizSourceBillTypeEnum.DOMESTIC_ORDER)
    public BaseResult<Long> add(BizDomesticOrderAddReqVo addReqVo, Long id) {
        BizDomesticOrderBaseAdd orderBase = addReqVo.getOrderBase();
        boolean isGenerate = BizOrderSourceEnum.GENERATE.getValue().equals(orderBase.getSource());
        BizSaleQuotationSheetBase quotationSheetBase = quotationSheetService.getById(orderBase.getSourceOrderId());
        if (Objects.isNull(quotationSheetBase)) {
            orderBase.setSource(BizOrderSourceEnum.CREATE.getValue());
            orderBase.setSourceOrderId(null);
            orderBase.setSourceOrderCode(null);
            isGenerate = false;
        } else {
            id = quotationSheetBase.getQuotationId();
        }
        boolean quotationCompleted = Objects.nonNull(quotationSheetBase)
                && Objects.equals(BizOrderStatusEnum.COMPLETED.getValue(), quotationSheetBase.getSheetStatus());
        if (Objects.nonNull(quotationSheetBase)) {
            quotationSheetService.checkCanGenerateSaleOrderForSave(quotationSheetBase.getQuotationId());
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        boolean baseVersion = user.isBaseVersion();
        if (Boolean.FALSE.equals(addReqVo.getIsTemp()) && !baseVersion) {
            //注解校验
            validService.validWithAnno(addReqVo, UpdateGroup.class);
            //参数校验
            ErrorCodeModel errorCodeModel = paramCheck(addReqVo);
            if (Objects.nonNull(errorCodeModel)) {
                return BaseResult.ofFail(errorCodeModel);
            }
        }

        long orderId = IdWorker.getId();
        if (ObjectUtil.isNull(addReqVo.getOrderBase().getSource())) {
            addReqVo.getOrderBase().setSource(BizOrderSourceEnum.CREATE.getValue());
        }
        BizDomesticOrderBase bizDomesticOrderBase = new BizDomesticOrderBase();
        BeanUtil.copyProperties(orderBase, bizDomesticOrderBase);
        bizDomesticOrderBase.setOrderId(orderId);
        if (ObjectUtils.isNull(orderBase.getCreateBy())) {
            // 创建人为当前登陆用户（原始用户）
            orderBase.setCreateBy(user.getOriginalUser().getUserId());
        }
        handlerCustomerInfo(bizDomesticOrderBase);
        if (ObjectUtils.isNull(bizDomesticOrderBase.getFlowStatus())) {
            bizDomesticOrderBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }

        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.DOMESTIC_ORDERS, BizSourceBillTypeEnum.DOMESTIC_ORDER,
                bizDomesticOrderBase.getOrderId(), orderBase.getOrderCode(), user.getOrgId(), user.getTenantId());
        bizDomesticOrderBase.setOrderCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));

        //设置客户的城市
        CrmCustomerDetail crmDetail = customerDetailService.getById(orderBase.getCustomerId());
        if (ObjectUtil.isNotNull(crmDetail) && ObjectUtil.isNotNull(crmDetail.getCountryName())) {
            bizDomesticOrderBase.setCustomerCountryName(crmDetail.getCountryName());
        }
        if (ObjectUtil.isNotNull(crmDetail) && ObjectUtil.isNotNull(crmDetail.getCityName())) {
            bizDomesticOrderBase.setCustomerCity(crmDetail.getCityName());
        }
        if (Objects.isNull(orderBase.getOrderStatus())) {
            bizDomesticOrderBase.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        bizDomesticOrderBase.setOrgId(user.getOrgId());
        bizDomesticOrderBase.setInvoicingFrozenAmount(BigDecimal.ZERO);
        bizDomesticOrderBase.setInvoicingAmount(BigDecimal.ZERO);
        if (Objects.isNull(bizDomesticOrderBase.getPreparedBy())) {
            bizDomesticOrderBase.setPreparedBy(CommonConstants.SYSTEM_BY);
        }
        if (Objects.isNull(bizDomesticOrderBase.getCooperationBy())) {
            bizDomesticOrderBase.setCooperationBy(NumberConstants.LONG_ZERO);
        }

        //插入对应费用信息
        BizCostManageVo orderCosts = addReqVo.getOrderCosts();
        if (ObjectUtil.isNotNull(orderCosts)) {
            orderCosts.setBillId(orderId);
            orderCosts.setBillType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            bizCostService.costManage(orderCosts);
        }

        setOrderAmount(addReqVo, bizDomesticOrderBase);
        // 保存产品信息+产品快照，并返回产品总金额
        domesticOrderProductService.addProductsWithOrder(addReqVo, orderId, null);

        // 校验订单金额不能小于0
        if (Boolean.FALSE.equals(bizDomesticOrderBase.getIsTemp())) {
            if (bizDomesticOrderBase.getTotalOrderAmount() != null && bizDomesticOrderBase.getTotalOrderAmount().compareTo(BigDecimal.ZERO) < 0) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_ORDER_AMOUNT_CANNOT_BE_NEGATIVE);
            }
        }

        // 非暂存设置订单的新签/复购以及订单产品的新续类型
        this.updateContinuationType(bizDomesticOrderBase, addReqVo.getOrderProducts());

        if (ObjectUtil.isNull(bizDomesticOrderBase.getSource()) || Objects.isNull(id)) {
            bizDomesticOrderBase.setSource(BizOrderSourceEnum.CREATE.getValue());
        }

        //插入对应的交易信息
        tradeService.addTradeWithOrder(addReqVo.getOrderTrade(), orderId);
        //同步交易信息中交货日期到基础信息中
        syncDate(addReqVo, bizDomesticOrderBase);

        //插入对应的财务信息
        financialInfoService.addFinancialInfoWithOrder(addReqVo.getFinancialInfo(), orderId);

        //插入对应的收款计划
        collectionPlanService.addCollectionPlanWithOrder(addReqVo.getCollectionPlans(), orderId);

        //插入内销订单基本信息
        bizDomesticOrderBase.setIsTemp(addReqVo.getIsTemp());
        // 应收金额为0置无需收款；应开票金额为0置无需开票
        domesticOrderProcessService.applyNeedNotReceiptStatus(bizDomesticOrderBase, null);
        domesticOrderProcessService.applyNeedNotInvoicedStatus(bizDomesticOrderBase, null);
        baseMapper.insert(bizDomesticOrderBase);
        if (isGenerate) {
            // 销售订单是否从销售报价单生成
            LambdaUpdateWrapper<BizSaleQuotationSheetBase> eq = new LambdaUpdateWrapper<BizSaleQuotationSheetBase>()
                    .eq(BizSaleQuotationSheetBase::getQuotationId, orderBase.getSourceOrderId())
                    .set(BizSaleQuotationSheetBase::getSheetStatus, BizOrderStatusEnum.COMPLETED.getValue());
            if (!quotationCompleted && (Objects.isNull(quotationSheetBase.getInstanceId())
                    || quotationSheetBase.getInstanceId().equals(NumberConstants.LONG_ZERO)
                    || !Objects.equals(quotationSheetBase.getFlowState(), PcsFlowStateEnum.AGREED.getCode()))) {
                eq.set(BizSaleQuotationSheetBase::getFlowState, PcsFlowStateEnum.EMPTY.getCode());

            }
            quotationSheetService.update(eq);
        }
        // 唛头
        bizExportMarkService.insert(orderId, addReqVo.getMark());

        // 运输方案
        BizOrderTransPlanCard transPlanCard = addReqVo.getTransPlanCard();
        if (ObjectUtil.isNotNull(transPlanCard)) {
            transPlanCard.setBillId(orderId);
            transPlanCard.setBillType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            transPlanCard.setBillCode(bizDomesticOrderBase.getOrderCode());
            transPlanCard.setIsSaleOrderModifiable(Boolean.TRUE);
            transPlanAddCurrencyInfo(transPlanCard, bizDomesticOrderBase.getCurrencyTypeId(),
                    bizDomesticOrderBase.getCurrencyType());
            bizOrderTransPlanService.transPlanManage(transPlanCard);
        }

        //插入附件信息中的orderId
        sysFileService.updateFileRelated(addReqVo.getFileReq(), orderId);

        // 订单溯源信息
        saveTraceInfo(id, orderId, bizDomesticOrderBase.getOrderCode(), addReqVo.getInquiryQuotationVos());

        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(orderId, bizDomesticOrderBase.getOrderCode(), addReqVo.getWmsOrderRemark());
        // 销售询价单生成销售报价单回调
        callbackInqSaleInquiry(addReqVo, orderId);
        return BaseResult.ofSuccess(orderId);
    }


    private void callbackInqSaleInquiry(BizDomesticOrderAddReqVo orderAddReqVo, Long id) {
        List<BizGenerateInquiryQuotationVo> inquiryQuotationVos = orderAddReqVo.getInquiryQuotationVos();
        if (CollUtil.isEmpty(inquiryQuotationVos)) {
            log.warn("销售询价单生成内销订单回调，报价单产品信息为空 id {}", id);
            return;
        }
        // 全批引用一次验证和落库，不能只取第一张询价单的归属。
        saleInquiryRelationService.addFromQuotations(inquiryQuotationVos, BizSourceBillTypeEnum.DOMESTIC_ORDER, id);
    }


    private void saveTraceInfo(Long id, long orderId, String orderCode, List<BizGenerateInquiryQuotationVo> inquiryQuotationVos) {
        //插入订单溯源信息
        if (Objects.nonNull(id)) {
            WmsOrderTrace wmsOrderTrace = new WmsOrderTrace();
            wmsOrderTrace.setOrderType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            wmsOrderTrace.setOrderId(orderId);
            wmsOrderTrace.setOrderCode(orderCode);
            wmsOrderTrace.setPreOrderId(id);
            orderTraceService.insert(BizSourceBillTypeEnum.DOMESTIC_ORDER, orderId, orderCode, id);
        } else {
            orderTraceService.insert(BizSourceBillTypeEnum.DOMESTIC_ORDER, orderId, orderCode, CollUtil.isEmpty(inquiryQuotationVos)
                    ? null : inquiryQuotationVos.get(0).getInquiryId());
        }
    }

    /**
     * 修改内销订单
     *
     * @param orderAddReqVo 修改参数实体类
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizDomesticOrderBase.class, ids = "#orderAddReqVo.orderBase.orderId")
    @InqAggregateWrite(bills = "#p0.orderBase.orderId", billType = BizSourceBillTypeEnum.DOMESTIC_ORDER)
    public BaseResult<Long> edit(BizDomesticOrderAddReqVo orderAddReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        boolean baseVersion = user.isBaseVersion();
        BizDomesticOrderBaseAdd orderBase = orderAddReqVo.getOrderBase();
        Long orderId = orderBase.getOrderId();
        BizDomesticOrderBase domesticOrderBase = checkAndGetOrder(orderId);
        //基础校验
        baseCheck(domesticOrderBase);

        //校验
        if (Boolean.FALSE.equals(orderAddReqVo.getIsTemp()) && !baseVersion) {
            validService.validWithAnno(orderAddReqVo, UpdateGroup.class);
            ErrorCodeModel paramCheck = paramCheck(orderAddReqVo);
            if (Objects.nonNull(paramCheck)) {
                return BaseResult.ofFail(paramCheck);
            }
        }
        BizDomesticOrderBase bizDomesticOrderBase = new BizDomesticOrderBase();
        BeanUtil.copyProperties(orderBase, bizDomesticOrderBase);
        if (bizDomesticOrderBase.getSubmitDateRate() == null) {
            bizDomesticOrderBase.setSubmitDateRate(domesticOrderBase.getSubmitDateRate());
            if (domesticOrderBase.getSubmitDateRate() != null) {
                bizDomesticOrderBase.setSubmitDate(domesticOrderBase.getSubmitDate());
            }
        }
        if (bizDomesticOrderBase.getSubmitDate() == null) {
            bizDomesticOrderBase.setSubmitDate(domesticOrderBase.getSubmitDate());
        }
        if (Objects.isNull(bizDomesticOrderBase.getCooperationBy())) {
            bizDomesticOrderBase.setCooperationBy(NumberConstants.LONG_ZERO);
        }
        if (Objects.isNull(bizDomesticOrderBase.getPreparedBy())) {
            bizDomesticOrderBase.setPreparedBy(CommonConstants.SYSTEM_BY);
        }
        // 将审核驳回的单子改为未提交
        if (ObjectUtil.equals(domesticOrderBase.getFlowStatus(), PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(orderId);
        }

        // 此处为了适配提交的时候，如果状态为驳回，则改状态为空
        if (ObjectUtil.equals(orderBase.getFlowStatus(), PcsFlowStateEnum.EMPTY.getCode())) {
            bizDomesticOrderBase.setFlowStatus(PcsFlowStateEnum.EMPTY.getCode());
        }
        // 更新客户信息
        handlerCustomerInfo(bizDomesticOrderBase);

        // 修改产品信息，主单与产品复用同一原单牌价。
        domesticOrderProductService.updateProducts(orderAddReqVo, orderId, bizDomesticOrderBase.getSubmitDateRate());

        //插入对应费用信息
        BizCostManageVo orderCosts = orderAddReqVo.getOrderCosts();
        orderCosts.setBillId(orderId);
        orderCosts.setBillType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        bizCostService.costManage(orderAddReqVo.getOrderCosts());

        setOrderAmount(orderAddReqVo, bizDomesticOrderBase);

        // 校验订单金额不能小于0

        if (Boolean.FALSE.equals(orderAddReqVo.getIsTemp())) {
            if (bizDomesticOrderBase.getTotalOrderAmount() != null && bizDomesticOrderBase.getTotalOrderAmount().compareTo(BigDecimal.ZERO) < 0) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_ORDER_AMOUNT_CANNOT_BE_NEGATIVE);
            }
        }

        // 非暂存设置订单的新签/复购以及订单产品的新续类型
        this.updateContinuationType(bizDomesticOrderBase, orderAddReqVo.getOrderProducts());

        //修改交易信息
        tradeService.updateTrade(orderAddReqVo.getOrderTrade());
        //同步交易信息中交货日期到基础信息中
        syncDate(orderAddReqVo, bizDomesticOrderBase);

        //修改内销订单基础信息
        // 金额变化时刷新无需收款/无需开票状态（金额回到正数时回退未收款/未开票）
        domesticOrderProcessService.applyNeedNotReceiptStatus(bizDomesticOrderBase, domesticOrderBase.getReceiptStatus());
        domesticOrderProcessService.applyNeedNotInvoicedStatus(bizDomesticOrderBase, domesticOrderBase.getInvoicedStatus());
        baseMapper.updateById(bizDomesticOrderBase);

        //修改财务信息
        financialInfoService.updateFinancialInfo(orderAddReqVo.getFinancialInfo());

        //修改/插入对应的收款计划
        collectionPlanService.updateCollectionPlanWithOrder(orderAddReqVo.getCollectionPlans(), orderId);

        //修改内销订单唛头信息
        bizExportMarkService.edit(orderId, orderAddReqVo.getMark());

        //修改内销订单运输方案
        BizOrderTransPlanCard transPlanCard = orderAddReqVo.getTransPlanCard();
        if (Objects.nonNull(transPlanCard)) {
            transPlanCard.setBillId(orderId);
            transPlanCard.setBillType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            transPlanCard.setBillCode(bizDomesticOrderBase.getOrderCode());
            transPlanAddCurrencyInfo(transPlanCard, bizDomesticOrderBase.getCurrencyTypeId(),
                    bizDomesticOrderBase.getCurrencyType());
            transPlanCard.setIsSaleOrderModifiable(Boolean.TRUE);
            bizOrderTransPlanService.transPlanManage(transPlanCard);
        }

        //修改内销订单附件信
        BizFileReq fileReq = orderAddReqVo.getFileReq();
        sysFileService.updateFileRelated(fileReq, orderId);
        return BaseResult.ofSuccess();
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
    public void updateContinuationType(BizDomesticOrderBase base, List<BizDomesticOrderProductAdd> products) {
        if (Objects.isNull(base.getOrgId())) {
            base.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
        }
        SysParamSetting saleTypeOrderAmount = sysParamSettingService.getParamValueByKeyAndOrg(SysParamKeyEnum.SALE_TYPE_ORDER_AMOUNT.getParamKey(), base.getOrgId());
        // 获取产品id集合
        List<Long> pdIdList = products.stream().map(BizDomesticOrderProductAdd::getPdId).distinct().toList();
        List<Long> salePdIds = bizCommonService.queryProductIdByCustomer(base.getOrderId(), base.getCustomerId(), pdIdList);
        // 获取复购、新增产品的订单金额
        Pair<BigDecimal, BigDecimal> pair = BizSaleOrderCommonUtil.getOldAndNewProductAmount(salePdIds, products,
                BizDomesticOrderProductAdd::getPdId, BizDomesticOrderProductAdd::getProductType, BizDomesticOrderProductAdd::getOrderAmount, BizDomesticOrderProductAdd::setContinuationType);
        Integer saleType = BizSaleOrderCommonUtil.getCommonSaleTyp(base.getBaseCurrencyTotalOrderAmount(), base.getCurrencyType(), salePdIds, saleTypeOrderAmount, pair.getKey(), pair.getValue());
        if (Objects.nonNull(saleType)) {
            base.setSaleType(saleType);
        }
    }

    /**
     * 查询当前客户下的订单所有的产品信息
     *
     * @param customerId 客户id
     * @param orderId    单据id
     * @return 产品id集合
     */
    public List<Long> queryProductByCustomer(Long customerId, Long orderId) {
        return baseMapper.queryProductByCustomer(customerId, orderId);
    }

    /**
     * 为运输计划卡片补充币别信息。
     *
     * @param transPlanCard    运输计划卡片
     * @param currencyTypeId   币别id
     * @param currencyTypeName 币别名称
     */
    public void transPlanAddCurrencyInfo(BizOrderTransPlanCard transPlanCard,
                                         Long currencyTypeId, String currencyTypeName) {
        if (CollUtil.isNotEmpty(transPlanCard.getTransPlans())) {
            for (BizOrderTransPlan addTransPlan : transPlanCard.getTransPlans()) {
                addTransPlan.setCurrencyId(currencyTypeId);
                addTransPlan.setCurrencyName(currencyTypeName);
            }
        }

    }

    /**
     * 批量删除内销订单信息
     *
     * @param ids 订单id列表
     * @return 删除个数
     */
    @OperationPermissionCheck(objClass = BizDomesticOrderBase.class, ids = "#ids")
    @InqAggregateWrite(bills = "#p0", billType = BizSourceBillTypeEnum.DOMESTIC_ORDER)
    public BaseResult<Integer> delBatch(List<Long> ids) {
        //校验
        List<BizDomesticOrderBase> orderBases = baseMapper.selectList(new LambdaQueryWrapper<BizDomesticOrderBase>()
                .in(BizDomesticOrderBase::getOrderId, ids));
        if (NumberUtil.equals(orderBases.size(), ids.size())) {
            BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_ORDER_ERROR);
        }
        if (orderBases.stream().anyMatch(item -> Objects.equals(item.getSource(), 1) || ObjectUtil.isNotNull(item.getSourceOrderId()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.GENERATED_DOCUMENTS_DO_NOT_ALLOW_DELETION);
        }

        //1.如果所选单据的审核状态为待审核、审核通过时，点击"删除"按钮，弹出报错提示框："所选单据不能删除！"
        long unDelCount = orderBases.stream().filter(item -> ObjectUtil.isNull(item.getFlowStatus())
                || ObjectUtil.equals(item.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                || ObjectUtil.equals(item.getFlowStatus(), PcsFlowStateEnum.EMPTY.getCode())
                || ObjectUtil.equals(item.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())).count();
        if (unDelCount > NumberConstants.LONG_ZERO) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_DEL_STATUS_ERROR);
        }

        //存在 采购订单、生产任务单等下游单据，则不能删除
        for (Long id : ids) {
            List<WmsOrderTrace> wmsOrderTraces = orderTraceService.queryTrace(
                    WmsOrderTraceDirectionEnum.BACKWARD.getValue(),
                    CollUtil.newArrayList(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(),
                            BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue()),
                    id);
            if (CollUtil.isNotEmpty(wmsOrderTraces)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_DEL_EXISTS_DOWNSTREAM_ERROR);
            }
        }


        //删除基本信息数据
        baseMapper.deleteByIds(ids);

        //删除产品列表
        domesticOrderProductService.delProductsWithOrderIds(ids);

        //删除费用信息
        bizCostService.deleteByBillIds(ids);

        //删除交易信息
        tradeService.delTradeWithOrderIds(ids);

        //删除财务信息
        financialInfoService.delFinancialInfoWithOrderIds(ids);

        //删除收款计划
        collectionPlanService.delCollectionPlanWithOrderIds(ids);

        // 删除订单正唛/测试图片信息/删除附件
        bizExportMarkService.deleteFiles(ids);

        //删除溯源记录
        orderTraceService.delete(ids);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(ids, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());

        // 删除订单产品快照
        List<BizDomesticOrderBase> createList = orderBases.stream().filter(item -> BizOrderSourceEnum.CREATE.getValue().equals(item.getSource())).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(createList)) {
            productSpuSnapshotService.deleteByOrderIds(createList.stream().map(BizDomesticOrderBase::getOrderId).collect(Collectors.toList()));
        }
        // 删除销售询价单关联
        saleInquiryRelationService.deleteByBillIdAndBillType(ids, BizSourceBillTypeEnum.DOMESTIC_ORDER);
        return BaseResult.ofSuccess(ids.size());
    }

    /**
     * 提交审核
     *
     * @param approvalReqVo 审核入参对象
     * @return 提交审核的订单数量
     */
    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(bills = "#p0.orderInfo.orderBase.orderId", adoptions = "#p0.orderInfo.inquiryQuotationVos", billType = BizSourceBillTypeEnum.DOMESTIC_ORDER)
    public BaseResult<? extends Object> approve(BizOrderApprovalReqVo approvalReqVo) {
        // 校验产品是否下架
        BaseResult<IResultCode> baseErrorCodeBaseResult = checkProductStatus(approvalReqVo);
        if (!baseErrorCodeBaseResult.isSuccess()) {
            return baseErrorCodeBaseResult;
        }

        // 校验客户的私海权限范围
        IResultCode resultCode = checkCustomerPermission(approvalReqVo);
        if (Objects.nonNull(resultCode)) {
            return BaseResult.ofFail(resultCode);
        }

        BizDomesticOrderApprovalReqVo orderInfo = approvalReqVo.getOrderInfo();
        BizDomesticOrderAddReqVo bizDomesticOrderAddReqVo = new BizDomesticOrderAddReqVo();
        BeanUtil.copyProperties(orderInfo, bizDomesticOrderAddReqVo);

        BizDomesticOrderBaseAdd orderBase = bizDomesticOrderAddReqVo.getOrderBase();
        orderBase.setInstanceId(approvalReqVo.getInstanceId());
        // 发起审核时成对捕获日期与原币兑本位币快照，避免新日期配旧汇率。
        orderBase.setSubmitDate(new Date());
        orderBase.setSubmitDateRate(CurrencyRateConvertUtil.getCurrencyRate(orderBase.getCurrencyType()));

        Long orderId = orderInfo.getOrderBase().getOrderId();
        //存在orderId
        bizDomesticOrderAddReqVo.setIsTemp(Boolean.FALSE);
        if (!BizCommonCheckUtils.isNewOrder(orderId)) {
            //更新数据
            BaseResult<Long> edit = edit(bizDomesticOrderAddReqVo);
            if (!edit.isSuccess()) {
                return edit;
            }
        } else {
            ErrorCodeModel checkResult = paramCheck(bizDomesticOrderAddReqVo);
            if (Objects.nonNull(checkResult)) {
                return BaseResult.ofFail(checkResult);
            }
            //新增数据
            BaseResult<Long> addResult = selfService.add(bizDomesticOrderAddReqVo, null);
            if (!addResult.isSuccess()) {
                return addResult;
            }
            orderId = addResult.getData();
        }

        BizDomesticOrderBase bizDomesticOrderBase = baseMapper.selectById(orderId);
        //提交审核
        processOperation.createProcess(getPcsSubmitParam(approvalReqVo.getInstanceId(), bizDomesticOrderBase))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .setStateColumn(BizDomesticOrderBase::getFlowStatus)
                .start();
        customerBaseService.updateDomesticSalesOrdersTransactionStatus(bizDomesticOrderBase.getCustomerId(), orderId);
        return BaseResult.ofSuccess();
    }

    /**
     * 提交
     *
     * @param approvalReqVo 审核入参对象
     * @return 提交审核的订单数量
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.DOMESTIC_ORDER, operateType = BizOrderOperateTypeEnum.SUBMIT, ids = "#approvalReqVo.orderInfo.orderBase.orderId")
    @OperationPermissionCheck(objClass = BizDomesticOrderBase.class, ids = "#approvalReqVo.orderInfo.orderBase.orderId")
    @InqAggregateWrite(bills = "#p0.orderInfo.orderBase.orderId", adoptions = "#p0.orderInfo.inquiryQuotationVos", billType = BizSourceBillTypeEnum.DOMESTIC_ORDER)
    public BaseResult<? extends Object> submit(BizOrderApprovalReqVo approvalReqVo) {
        // 校验产品是否下架
        BaseResult<IResultCode> baseErrorCodeBaseResult = checkProductStatus(approvalReqVo);
        if (!baseErrorCodeBaseResult.isSuccess()) {
            return baseErrorCodeBaseResult;
        }

        // 校验客户的私海权限范围
        IResultCode resultCode = checkCustomerPermission(approvalReqVo);
        if (Objects.nonNull(resultCode)) {
            return BaseResult.ofFail(resultCode);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        ErpService erpService = (ErpService) erpServiceFactory.getErpService(PvEnum.parseValue(user.getPvId()).name());
        erpService.performBusinessLogic(approvalReqVo);
        // 提交业务完成后复查完成条件，避免无需收款订单因没有后续收款回写而停留在执行中。
        updateStatus(approvalReqVo.getOrderInfo().getOrderBase().getOrderId());
        // 提交与审批均按落库状态判断合同生成，避免受流程顺序影响。
        sysContractService.tryGenerateBusinessContract(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), approvalReqVo.getOrderInfo().getOrderBase().getOrderId(), true);
        return BaseResult.ofSuccess(approvalReqVo.getOrderInfo().getOrderBase().getOrderId());
    }

    /**
     * 审核通过之后流程调整
     *
     * @param formId 内销订单id
     * @return 是否审核通过
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.DOMESTIC_ORDER, operateType = BizOrderOperateTypeEnum.APPROVAL_AGREE, ids = "#formId")
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approved(Long formId) {
        update(new LambdaUpdateWrapper<BizDomesticOrderBase>()
                .set(BizDomesticOrderBase::getFlowStatus, PcsFlowStateEnum.AGREED.getCode())
                .eq(BizDomesticOrderBase::getOrderId, formId));
        // 提交与审批均按落库状态判断合同生成，避免受流程顺序影响。
        sysContractService.tryGenerateBusinessContract(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), formId, false);
        return PcsBizEventResult.success();
    }

    /**
     * 审核驳回之后流程调整
     *
     * @param formId 出口订单id
     * @return 是否审核通过
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult rejected(Long formId) {
        BizDomesticOrderBase base = baseMapper.selectById(formId);

        //修改订单审核状态为审核驳回
        update(new LambdaUpdateWrapper<BizDomesticOrderBase>()
                .set(BizDomesticOrderBase::getFlowStatus, PcsFlowStateEnum.REJECTED.getCode())
                .eq(BizDomesticOrderBase::getOrderId, formId));
        //驳回则将提交时间变为null
        baseMapper.clearSubmitDate(formId);

        if (PcsFlowStateEnum.PENDING.getCode().equals(base.getFlowStatus()) && base.getSubmitDate() != null) {
            bizSaleOrderCommonService.updateCustomerDealStatus(base.getCustomerId(),
                    BizSourceBillTypeEnum.DOMESTIC_ORDER, base.getOrderId());
        }
        return PcsBizEventResult.success();
    }

    /**
     * 实时修改参数
     *
     * @param id 订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void frozenData(Long id, Boolean isApprove) {
        //获取基础信息
        BizDomesticOrderBase domesticOrderBase = baseMapper.selectById(id);
        //获取财务信息
        BizDomesticOrderFinancialInfo financialInfo = financialInfoService.getFinancialInfoByOrderId(id);

        //更新产品信息
        Integer warehousingStatus = domesticOrderProductService.frozenData(id, domesticOrderBase.getCurrencyType(),
                financialInfo.getIsTax(), domesticOrderBase.getSubmitDateRate(),
                ObjectUtil.defaultIfNull(domesticOrderBase.getSubmitDate(), domesticOrderBase.getCreateTime()));

        //更新费用信息
        bizCostService.frozenData(id, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(),
                domesticOrderBase.getCurrencyType());

        //更新交易信息
        tradeService.frozenData(id);

        //更新财务信息
        financialInfoService.frozenData(id);

        //更新基础信息
        doFrozenData(id, warehousingStatus, isApprove);

    }

    /**
     * 实时修改参数
     *
     * @param id                订单id
     * @param warehousingStatus 完成标识状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void doFrozenData(Long id, Integer warehousingStatus, Boolean isApprove) {
        List<BizDomesticOrderBase> orderBases = baseMapper.selectList(new LambdaQueryWrapper<BizDomesticOrderBase>()
                .eq(BizDomesticOrderBase::getOrderId, id));
        ;

        //查询所有客户列表
        List<Long> customerIds = orderBases.stream().map(BizDomesticOrderBase::getCustomerId)
                .toList();
        List<CrmCustomerBase> customerList = customerBaseService.listByIds(customerIds);
        List<CrmCustomerDetail> customerDetails = customerDetailService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<CrmCustomerDetail>()
                        .in(CrmCustomerDetail::getCustomerId, customerIds));

        //查询所有币别列表
        List<Long> currencyTypeIds = orderBases.stream().map(BizDomesticOrderBase::getCurrencyTypeId)
                .toList();
        List<SysBaseData> dataList = sysBaseDataService.selectListByIds(currencyTypeIds);
        buildParam(orderBases, customerList, customerDetails, dataList, warehousingStatus, isApprove);

        updateBatchById(orderBases);
    }

    /**
     * 订单作废
     *
     * @param ids 订单id列表
     * @return 作废数量
     */
    @OperationPermissionCheck(objClass = BizDomesticOrderBase.class, ids = "#ids")
    public BaseResult<Integer> nullify(List<Long> ids) {
        //判断
        BaseResult<Integer> ofFail = nullifyCheck(ids);
        if (ofFail != null) {
            return ofFail;
        }
        //批量修改状态
        update(new LambdaUpdateWrapper<BizDomesticOrderBase>()
                .set(BizDomesticOrderBase::getOrderStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(BizDomesticOrderBase::getOrderId, ids));
        return BaseResult.ofSuccess(ids.size());
    }

    private BaseResult<Integer> nullifyCheck(List<Long> ids) {
        //1.单据状态不能是已作废、已完成状态
        List<BizDomesticOrderBase> orderBases = baseMapper.selectList(new LambdaQueryWrapper<BizDomesticOrderBase>()
                .in(BizDomesticOrderBase::getOrderId, ids));
        List<Integer> statusList = orderBases.stream().map(BizDomesticOrderBase::getOrderStatus)
                .toList();
        if (statusList.contains(BizOrderStatusEnum.COMPLETED.getValue())
                || statusList.contains(BizOrderStatusEnum.CANCELLED.getValue())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_VOID_STATUS_ERROR);
        }
        //2.审核状态不能是待审核/审核通过
        long unDelCount = orderBases.stream().filter(item -> ObjectUtil.isNull(item.getFlowStatus())
                || ObjectUtil.equals(item.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                || ObjectUtil.equals(item.getFlowStatus(), PcsFlowStateEnum.EMPTY.getCode())
                || ObjectUtil.equals(item.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())).count();
        if (unDelCount > NumberConstants.LONG_ZERO) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_VOID_STATUS_ERROR);
        }
        //3.不能产生下游单据

        return null;
    }

    /**
     * 订单取消作废
     *
     * @param ids 订单id列表
     * @return 过期的订单编码列表
     */
    @OperationPermissionCheck(objClass = BizDomesticOrderBase.class, ids = "#ids")
    public BaseResult<List<String>> removeNullify(List<Long> ids) {
        //判断
        //1.单据状态不能是未完成、执行中状态
        List<BizDomesticOrderBase> orderBases = baseMapper.selectList(new LambdaQueryWrapper<BizDomesticOrderBase>()
                .in(BizDomesticOrderBase::getOrderId, ids));
        List<Integer> statusList = orderBases.stream().map(BizDomesticOrderBase::getOrderStatus)
                .toList();
        if (statusList.contains(BizOrderStatusEnum.UN_COMPLETED.getValue())
                || statusList.contains(BizOrderStatusEnum.EXECUTE.getValue())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_ORDER_STATUS_INCOMPLETE_ERROR);
        }
        //2.订单中包含有效期过期的单据，提醒 "请修改订单有效期！"
        List<String> orderCodes = new ArrayList<>();
        Date now = new Date();
        for (BizDomesticOrderBase orderBase : orderBases) {
            if (DateUtil.compare(orderBase.getValidityPeriod(), now) < 0) {
                orderCodes.add(orderBase.getOrderCode());
            }
        }

        //批量修改状态
        update(new LambdaUpdateWrapper<BizDomesticOrderBase>()
                .set(BizDomesticOrderBase::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .in(BizDomesticOrderBase::getOrderId, ids));

        return BaseResult.ofSuccess(orderCodes);
    }

    /**
     * 获取满足失效条件的过期订单
     *
     * @return 满足失效条件的过期订单列表
     */
    public List<Long> getExpireOrders() {
        //获取满足条件(过期时间小于当前时间 && 订单状态不是已完成和已作废)的订单数据
        List<BizDomesticOrderBase> orderBases = baseMapper.selectList(new LambdaQueryWrapper<BizDomesticOrderBase>()
                .lt(BizDomesticOrderBase::getValidityPeriod, new Date())
                .eq(BizDomesticOrderBase::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .eq(BizDomesticOrderBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (CollUtil.isEmpty(orderBases)) {
            return CollUtil.newArrayList();
        }
        //获取审核状态为待审核/审核通过的订单id
        return orderBases.stream()
                .map(BizDomesticOrderBase::getOrderId).toList();
    }

    /**
     * 内销订单-产品历史价查询
     *
     * @param id 产品id
     * @return 产品历史价
     */
    public BaseResult<Page<BizDomesticOrderHistoryPriceRespVo>> getHistoryProductPrice(Long id, PageVO pageVO) {
        Page<BizDomesticOrderHistoryPriceRespVo> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getHistoryProductPrice(id, page));
    }

    /**
     * 取消审核
     *
     * @param id 内销订单主键id
     * @return 取消结果 true-成功 false-失败
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancel(Long id) {
        BizDomesticOrderBase orderBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(orderBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        if (!Objects.equals(orderBase.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                && !Objects.equals(orderBase.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
        }
        if (PcsFlowStateEnum.AGREED.getCode().equals(orderBase.getFlowStatus())) {
            processOperation.backEnd(id);
            BaseResult<Object> cancel = processOperation.disable(id);
            if (!cancel.isSuccess()) {
                return cancel;
            }
        } else {
            BaseResult<Object> cancel = processOperation.cancel(id);
            if (!cancel.isSuccess()) {
                return cancel;
            }
        }

        //修改订单状态为未完成
        orderBase.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        orderBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        baseMapper.updateById(orderBase);

        //取消审核则将提交时间变为null
        baseMapper.clearSubmitDate(id);

        // 判断是否需要更新客户的成交状态为未成交
        bizSaleOrderCommonService.updateCustomerDealStatus(orderBase.getCustomerId(),
                BizSourceBillTypeEnum.DOMESTIC_ORDER, orderBase.getOrderId());
        return BaseResult.ofSuccess();
    }

    /**
     * 根据内销订单id获取相关产品信息
     *
     * @param orderId 内销订单id
     * @return 产品信息列表
     */
    public BaseResult<Page<BizDomesticOrderProduct>> findProducts(Long orderId, PageVO pageVO) {
        Page<BizDomesticOrderProduct> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        return BaseResult.ofSuccess(domesticOrderProductService.findProducts(orderId, page));
    }

    /**
     * 修改订单状态
     *
     * <p>完成判定统一收口到判定服务：全赠品特例保留出运即完成，其余按组织完成条件参数逐项判断。</p>
     *
     * @param orderId 订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long orderId) {
        saleOrderCompleteJudgeService.judgeDomestic(orderId);
    }


    /**
     * 更新订单状态
     *
     * @param orderId     订单ID
     * @param orderStatus 订单状态
     */
    public void updateBaseStatus(Long orderId, Integer orderStatus) {
        update(new LambdaUpdateWrapper<BizDomesticOrderBase>()
                .set(BizDomesticOrderBase::getOrderStatus, orderStatus).eq(BizDomesticOrderBase::getOrderId, orderId));
    }

    /**
     * 唛头信息调整
     *
     * @param bizMarkEditVo 唛头信息修改
     * @return 是否更新成功
     */
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizDomesticOrderBase.class, ids = "#bizMarkEditVo.id")
    public BaseResult<Object> editMark(BizMarkEditVo bizMarkEditVo) {
        BizDomesticOrderBase orderBase = checkAndGetOrder(bizMarkEditVo.getId());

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
    @Transactional(rollbackFor = Exception.class)
    @OperationPermissionCheck(objClass = BizDomesticOrderBase.class, ids = "#transPlanEditVo.id")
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
     * 将唛头信息调整为不能修改
     *
     * @param ids 内销订单主键id
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateMarkNotModify(List<Long> ids) {
        log.info("内销订单==》内销订单不能修改唛头信息接口：{}", ids);
        update(new LambdaUpdateWrapper<BizDomesticOrderBase>()
                .set(BizDomesticOrderBase::getMarkModify, Boolean.FALSE)
                .in(BizDomesticOrderBase::getOrderId, ids));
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

    @Override
    public PrintModel getPrintData(Long orderId) {
        PrintContext printContext = PrintContextHolder.getContext();
        String versionStr = printContext != null ? printContext.getVersionStr() : null;
        BaseResult<BizDomesticOrderDetailVo> result;
        if (versionStr != null && !"v1".equalsIgnoreCase(versionStr)) {
            result = detail(orderId, versionStr);
        } else {
            result = detail(orderId);
        }
        if (!result.isSuccess()) {
            return null;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        BizDomesticOrderDetailVo data = result.getData();
        BizDomesticOrderDetailPrintVo printVo = new BizDomesticOrderDetailPrintVo();
        BeanUtil.copyProperties(data, printVo);
        BizDomesticOrderTrade orderTrade = printVo.getOrderTrade();
        if (ObjectUtil.isNotNull(orderTrade) && StringUtils.isBlank(orderTrade.getReplenishClauseContent())) {
            orderTrade.setReplenishClauseContent("/");
        }
        BizDomesticOrderBaseDetailRespVo orderBase = data.getOrderBase();
        printVo.setPrintOrgId(user.getOrgId());
        printVo.setPrintSaleUserId(orderBase.getPreparedBy());
        printVo.setPrintUserId(orderBase.getPreparedBy());
        printVo.setPrintCustomerId(orderBase.getCustomerId());
        printVo.setPrintCustomerContactId(orderBase.getCustomerUserId());
        printVo.setOrderFlowStatus(orderBase.getFlowStatus());
        printVo.setIsEnableApproval(BizCommonCheckUtils.isEnableApproval(orderBase.getInstanceId()));
        // 产品处理
        handlerProducts(printVo.getOrderProducts(), printVo.getOrderBase());

        // 其他信息设置
        // 收货人地址设置
        BizDomesticOrderDetailOtherPrintVo otherPrintVo = new BizDomesticOrderDetailOtherPrintVo();
        List<BizOrderTransPlanCard> transPlanCards = printVo.getTransPlanCards();
        if (CollUtil.isNotEmpty(transPlanCards)) {
            // TODO: 2024/11/1 待确认
            BizOrderTransPlanCard first = CollUtil.getFirst(transPlanCards);
            if (CollUtil.isNotEmpty(first.getTransPlans())) {
                BizOrderTransPlan orderTransPlan = first.getTransPlans().stream()
                        .filter(tran -> Objects.equals(tran.getTransportationModeId(), BizSchemeNameEnum.CUSTOMER_SHIPPING_ADDRESS.getValue()))
                        .findFirst().orElse(null);
                BeanUtil.copyProperties(orderTransPlan, otherPrintVo);
            }
        }

        // 其他信息设置 结算方式 使用"、" 将各结算方式名称组合起来
        otherPrintVo.setSettlementMethodName(StringUtils.EMPTY);
        if (CollUtil.isNotEmpty(printVo.getCollectionPlans())) {
            String settlementMethodName = printVo.getCollectionPlans().stream().map(BizDomesticOrderCollectionPlan::getSettlementMethodName)
                    .collect(Collectors.joining("、"));
            otherPrintVo.setSettlementMethodName(settlementMethodName);
        }

        printVo.setOtherInfo(otherPrintVo);

        // 合同内容 补充条款
        if (orderTrade != null) {
            String replenishClauseContent = StringUtils.isNotBlank(orderTrade.getReplenishClauseContent()) ? orderTrade.getReplenishClauseContent() : StrUtil.SLASH;
            orderTrade.setReplenishClauseContent(replenishClauseContent);
        }

        // 币别信息处理
        handlerCurrencySymbol(printVo);
        return printVo;
    }

    public List<BizSaleOrderCollectionPlanSelRespVo> selectPayTypeBySaleIds(Set<Long> sourceIds) {
        List<BizDomesticOrderCollectionPlan> collectionPlans = collectionPlanService
                .list(new LambdaQueryWrapper<BizDomesticOrderCollectionPlan>()
                        .in(BizDomesticOrderCollectionPlan::getOrderId, sourceIds));
        return CollUtil.trans(collectionPlans, p -> {
            BizSaleOrderCollectionPlanSelRespVo respVo = new BizSaleOrderCollectionPlanSelRespVo();
            BeanUtil.copyProperties(p, respVo);
            return respVo;
        }).stream().toList();
    }

    public BaseResult<Page<SysUser>> creators(BizDomesticOrderBaseReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<SysUser> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<SysUser> creators = baseMapper.creators(page, reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        creators.getRecords().forEach(i -> {
            if (Objects.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(creators);
    }

    public BaseResult<Page<SysUser>> follower(BizDomesticOrderBaseReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<SysUser> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<SysUser> data = baseMapper.follower(page, reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(downListVo -> {
            if (Objects.equals(downListVo.getUserId(), NumberConstants.LONG_ZERO)) {
                downListVo.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<Page<SysUser>> cooperation(BizDomesticOrderBaseReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<SysUser> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<SysUser> data = baseMapper.cooperation(page, reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(downListVo -> {
            if (Objects.equals(downListVo.getUserId(), NumberConstants.LONG_ZERO)) {
                downListVo.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<Page<SysUser>> prepared(BizDomesticOrderBaseReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<SysUser> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<SysUser> data = baseMapper.prepared(page, reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(downListVo -> {
            if (Objects.equals(downListVo.getUserId(), CommonConstants.SYSTEM_BY)) {
                downListVo.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    /**
     * 内销订单分析表部门-漏斗【部门】
     *
     * @return
     */
    public BaseResult<List<DeptIdName>> saleFunnelDept(BizDomesticOrderBaseReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<DeptIdName> deptIdNameList = baseMapper.saleFunnelDept(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollectionUtils.isNotEmpty(deptIdNameList)) {
            deptIdNameList.forEach(deptIdName -> {
                if (Objects.equals(deptIdName.getDeptId(), NullDefaultConstants.NULL_LONG)) {
                    deptIdName.setDeptId(NullDefaultConstants.NULL_LONG);
                    deptIdName.setDeptName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            });
        }
        return BaseResult.ofSuccess(deptIdNameList);
    }

    public BaseResult<List<SysUser>> saleFunnelPrepared(BizDomesticOrderBaseReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUser> data = baseMapper.saleFunnelPrepared(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollectionUtils.isNotEmpty(data)) {
            data.forEach(downListVo -> {
                if (Objects.equals(downListVo.getUserId(), CommonConstants.SYSTEM_BY)) {
                    downListVo.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            });
        }
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<Page<SysUser>> chargeUser(BizDomesticOrderBaseReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<SysUser> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<SysUser> data = baseMapper.chargeUser(page, reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(downListVo -> {
            if (Objects.equals(downListVo.getUserId(), NullDefaultConstants.NULL_LONG)) {
                downListVo.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    private void baseCheck(BizDomesticOrderBase domesticOrderBase) {
        // 执行中的订单不允许修改
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(domesticOrderBase.getOrderStatus())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_INCOMPLETE_CANNOT_MODIFIED);
        }
        // 流程id不等于0代表开启审批，才校验审批规则
        if (BizCommonCheckUtils.isEnableApproval(domesticOrderBase.getInstanceId())) {
            // 校验审批状态，已审批通过的单据不允许修改
            if (PcsFlowStateEnum.AGREED.getCode().equals(domesticOrderBase.getFlowStatus())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_APPROVAL_PASS_NOT_UPDATE);
            }
            // 多级审批节点下，只要第一级节点审批通过之后就不允许修改
            Boolean approved = pcsHiAssigneeService.checkWhetherFormApproved(domesticOrderBase.getOrderId());
            if (PcsFlowStateEnum.PENDING.getCode().equals(domesticOrderBase.getFlowStatus())
                    && Boolean.TRUE.equals(approved)) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_QUOTATION_APPROVED_PASS);
            }
        }
    }

    private ErrorCodeModel paramCheck(BizDomesticOrderAddReqVo bizDomesticOrderAddReqVo) {
        //1.订单超过有效期，则报错"所选单据已过期"
        BizDomesticOrderBaseAdd baseAdd = bizDomesticOrderAddReqVo.getOrderBase();
        Date validityPeriod = baseAdd.getValidityPeriod();
        if (DateUtil.compare(DateUtil.endOfDay(validityPeriod), new Date()) < 0) {
            return BusinessCenterErrorCode.BIZ_BASE_ORDER_EXPIRED;
        }
        if (Objects.nonNull(baseAdd.getFollowerId())) {
            SysUser user = sysUserService.getById(baseAdd.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                return BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE;
            }
        }

        // 客户校验
        ErrorCodeModel errorCodeModel = customerBaseService.checkCustomerId(baseAdd.getCustomerId());
        if (Objects.nonNull(errorCodeModel)) {
            return errorCodeModel;
        }

        //2.提交时产品必填
        List<BizDomesticOrderProductAdd> orderProducts = bizDomesticOrderAddReqVo.getOrderProducts();
        if (CollUtil.isEmpty(orderProducts)) {
            return BusinessCenterErrorCode.BIZ_BASE_ORDER_WITHOUT_PRODUCT;
        }

        for (BizDomesticOrderProductAdd product : orderProducts) {
            if (!SalesOrderProductTypeEnum.GIFT.getCode().equals(product.getProductType())) {
                if (product.getCount() == null || BigDecimal.ZERO.compareTo(product.getCount()) >= 0) {
                    return BusinessCenterErrorCode.BIZ_BASE_ORDER_WITHOUT_PRODUCT_QUANTITY;
                }
                if (product.getOrderAmount() == null || BigDecimal.ZERO.compareTo(product.getOrderAmount()) >= 0) {
                    return BusinessCenterErrorCode.BIZ_BASE_ORDER_WITHOUT_PRODUCT_AMOUNT;
                }
            }
        }

        //3.校验收款计划的付款日期
        BaseResult<String> collectionPlanCheck = collectionPlanService.checkCollectionPlan(
                bizDomesticOrderAddReqVo.getCollectionPlans());
        if (Objects.nonNull(collectionPlanCheck)) {
            return collectionPlanCheck.errorCode();
        }

        // 校验付款比例是否为100%
        List<BizDomesticOrderCollectionPlanAdd> collectionPlans = bizDomesticOrderAddReqVo.getCollectionPlans();
        if (CollUtil.isNotEmpty(collectionPlans)) {
            BigDecimal proportion = collectionPlans.stream().map(BizDomesticOrderCollectionPlanAdd::getProportion).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (proportion.compareTo(new BigDecimal(100)) != 0) {
                return BusinessCenterErrorCode.E39568;
            }
        }
        return null;
    }

    /**
     * 批量修改开票信息
     *
     * @param updateEntityList 开票信息修改信息
     */
    public void updateInvoicingInfos(List<BizDomesticOrderBase> updateEntityList) {
        baseMapper.updateInvoicingInfos(updateEntityList);
    }


    public void updateInvoicedInfos(List<BizDomesticOrderBase> updateEntityList) {
        baseMapper.updateInvoicedInfos(updateEntityList);
    }

    public void updateReceiptInfos(List<BizDomesticOrderBase> updateEntityList) {
        baseMapper.updateReceiptInfos(updateEntityList);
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
        List<BizDomesticOrderBase> manages = this.list(new LambdaQueryWrapper<BizDomesticOrderBase>()
                .in(BizDomesticOrderBase::getOrderId, ids));
        for (BizDomesticOrderBase info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getOrderCode());
            model.setObjId(info.getOrderId());
            codes.add(model);
        }
        return codes;
    }


    /**
     * 获得单据编号
     *
     * @param orderId 单据id
     * @return 单据编号
     */
    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        BizDomesticOrderBase bizDomesticOrderBase = checkAndGetOrder(orderId);
        BizDomesticOrderFinancialInfo financialInfo = financialInfoService.getFinancialInfoByOrderId(orderId);
        BizExcelPrintCodeAccountVo vo = new BizExcelPrintCodeAccountVo();
        vo.setOrderCode(bizDomesticOrderBase.getOrderCode());
        vo.setCollectionAccountId(financialInfo.getCollectionAccountId());
        return vo;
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
        //出口订单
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
        BaseResult<BizDomesticOrderDetailVo> orderBase = detail(orderId);
        if (!orderBase.isSuccess() || Objects.isNull(orderBase.getData())) {
            attachmentVo.setHasAttachment(Boolean.FALSE);
            attachmentVo.setCorruptFileNames(corruptFileNames);
            return attachmentVo;
        }
        BizDomesticOrderDetailVo vo = orderBase.getData();
        List<BizFileResp> bizFileRespList = vo.getOrderBase().getFiles();

        //主单关联产品附件添加
        List<BizDomesticOrderProduct> products = domesticOrderProductService.getProductDetailListByOrderId(orderId);
        List<Long> pdIds = products.stream().map(BizDomesticOrderProduct::getPdId).toList();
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

    @Override
    public List<String> specialFields() {
        return Lists.newArrayList("本单数据源-合同名称-交货日期中文", "本单数据源-合同名称-交货日期英文");
    }


    @Override
    public String specialProcessingFields(JSONObject obj, String printKey) {
        //如果是交易日期 交货日期类型：0:指定日期 1:预付款到帐 2:尾款到账
        if (StringUtils.equals(printKey, "本单数据源-合同名称-交货日期中文")) {

            JSONObject tradeObj = obj.getJSONObject("本单数据源-合同名称");
            if (Objects.isNull(tradeObj)) {
                return StringUtils.EMPTY;
            }
            Integer deliveryDateType = tradeObj.getInteger("deliveryDateType");
            if (Objects.isNull(deliveryDateType)) {
                return StringUtils.EMPTY;
            }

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
        } else if (StringUtils.equals(printKey, "本单数据源-合同名称-交货日期英文")) {

            JSONObject tradeObj = obj.getJSONObject("本单数据源-合同名称");
            if (Objects.isNull(tradeObj)) {
                return StringUtils.EMPTY;
            }
            Integer deliveryDateType = tradeObj.getInteger("deliveryDateType");
            if (Objects.isNull(deliveryDateType)) {
                return StringUtils.EMPTY;
            }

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
        BizDomesticOrderBase orderBase = checkAndGetOrder(orderId);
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
            default -> log.info("内销订单打印模板数据错误");
        }
        return result;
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
        List<BizDomesticOrderProduct> products = domesticOrderProductService.getProductDetailListByOrderId(orderId);
        List<Long> pdIds = products.stream().map(BizDomesticOrderProduct::getPdId).collect(Collectors.toList());
        return fileRelatedSearchService.queryFileRespByObj(pdIds, FileObjTypeEnum.RELEVANT_FILE.getObjType());
    }

    /**
     * 打印模板赠品商品处理
     *
     * @param orderProducts 订单商品信息
     * @param orderBase     订单基础信息
     */
    private void handlerProducts(List<BizDomesticOrderProductDetailRespVo> orderProducts, BizDomesticOrderBaseDetailRespVo orderBase) {
        if (CollectionUtils.isEmpty(orderProducts)) {
            return;
        }
        ListIterator<BizDomesticOrderProductDetailRespVo> iterator = orderProducts.listIterator();
        while (iterator.hasNext()) {
            BizDomesticOrderProductDetailRespVo product = iterator.next();
            product.setCurrencyType(orderBase.getCurrencyType());
            // 纯赠品
            if (SalesOrderProductTypeEnum.GIFT.getCode().equals(product.getProductType())) {
                product.setCount(product.getGiveawayCount());
            } else if (Objects.nonNull(product.getGiveawayCount()) && product.getGiveawayCount().compareTo(BigDecimal.ZERO) > 0) {
                // 包含赠品
                BizDomesticOrderProductDetailRespVo giveawayProduct = BeanUtil.copyProperties(product, BizDomesticOrderProductDetailRespVo.class);
                giveawayProduct.setCount(product.getGiveawayCount());
                giveawayProduct.setUnitPrice(BigDecimal.ZERO);
                giveawayProduct.setOrderAmount(BigDecimal.ZERO);
                giveawayProduct.setCurrencyType(orderBase.getCurrencyType());
                iterator.add(giveawayProduct);
                // 拆行插入的赠品行不会再次进入循环，需按赠品数量单独计算包装件数、包装毛重、体积
                giveawayProduct.setPackageNum(PackageCalcUtil.calcPackageNum(giveawayProduct.getCount(), giveawayProduct.getPackageCount()));
                giveawayProduct.setPackageGrossWeight(PackageCalcUtil.calcPackageGrossWeight(
                        giveawayProduct.getCount(), giveawayProduct.getPackageCount(), giveawayProduct.getPackageGrossWeight()));
                giveawayProduct.setVolume(PackageCalcUtil.calcTotalVolume(
                        giveawayProduct.getCount(), giveawayProduct.getPackageCount(), giveawayProduct.getVolume()));
            }

            // 填充包装件数、包装毛重（包装毛重 = 包装数 × 单件包装毛重）、体积（总体积 = 包装数 × 单件体积），数据无效时为空
            BigDecimal unitGrossWeight = product.getPackageGrossWeight();
            BigDecimal unitVolume = product.getVolume();
            product.setPackageNum(PackageCalcUtil.calcPackageNum(product.getCount(), product.getPackageCount()));
            product.setPackageGrossWeight(PackageCalcUtil.calcPackageGrossWeight(
                    product.getCount(), product.getPackageCount(), unitGrossWeight));
            product.setVolume(PackageCalcUtil.calcTotalVolume(product.getCount(), product.getPackageCount(), unitVolume));
        }
    }

    /**
     * 根据内销订单id获取运输方案
     *
     * @param id 主键id
     * @return 运输方案
     */
    public BaseResult<List<BizOrderTransPlanCard>> getTransPlanById(Long id) {
        BizDomesticOrderBase orderBase = checkAndGetOrder(id);
        List<BizOrderTransPlanCard> transPlans = bizOrderTransPlanService.getTransPlanBySaleId(id,
                Objects.equals(orderBase.getOrderStatus(), BizOrderStatusEnum.CANCELLED.getValue()));
        if (CollectionUtils.isEmpty(transPlans)) {
            return BaseResult.ofSuccess(transPlans);
        }
        transPlans.sort(Comparator.comparing(BizOrderTransPlanCard::getBillType, (o1, o2) -> {
            if (Objects.equals(o1, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()) && !Objects.equals(o2, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
                return -1;
            } else if (!Objects.equals(o1, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()) && Objects.equals(o2, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
                return 1;
            } else if (Objects.equals(o1, BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue()) && Objects.equals(o2, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())) {
                return -1;
            } else if (Objects.equals(o1, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue()) && Objects.equals(o2, BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue())) {
                return 1;
            }
            return 0;
        }).thenComparing(BizOrderTransPlanCard::getBillId));
        // 运输方案一致性判断赋值
        saleOrderService.differentTransPlan(transPlans, BizSourceBillTypeEnum.DOMESTIC_ORDER);
        return BaseResult.ofSuccess(transPlans);
    }

    /**
     * 获取流程提交参数
     *
     * @param instanceId           流程实例id
     * @param bizDomesticOrderBase 订单信息
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(Long instanceId, BizDomesticOrderBase bizDomesticOrderBase) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(instanceId);
        p.setFormId(bizDomesticOrderBase.getOrderId());
        p.setFormCode(bizDomesticOrderBase.getOrderCode());
        p.setPreparedBy(bizDomesticOrderBase.getPreparedBy());
        p.setPreparedName(bizDomesticOrderBase.getPreparedName());
        p.setDeptId(bizDomesticOrderBase.getSaleDepartmentId());
        p.setDeptName(bizDomesticOrderBase.getSaleDepartment());
        p.setBillDate(bizDomesticOrderBase.getOrderDate());
        p.setBillType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        p.setBizFormData(bizDomesticOrderBase);
        return p;
    }

    /**
     * 查询执行中订单个数
     *
     * @param orgId 组织id
     * @return 订单数量
     */
    public long checkOrderInExecution(Long orgId) {
        return count(new LambdaQueryWrapper<BizDomesticOrderBase>()
                .eq(BizDomesticOrderBase::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .eq(BizDomesticOrderBase::getOrgId, orgId));
    }


    public BizDomesticOrderBase checkAndGetOrder(Long id) {
        BizDomesticOrderBase orderBase = getById(id);
        if (Objects.isNull(orderBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NO_EXIST);
        }
        return orderBase;
    }

    public BaseResult<Object> markedDirectShipments(Long id) {
        checkAndGetOrder(id);
        if (purchaseOrderService.checkPurchaseOrderIsMerge(id)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECT_ORDER_HAVE_BEEN_COMBINED);
        }

        update(new LambdaUpdateWrapper<BizDomesticOrderBase>()
                .set(BizDomesticOrderBase::getIsFactoryDirect, Boolean.TRUE)
                .eq(BizDomesticOrderBase::getOrderId, id));
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> unflagDirectShipments(Long id) {
        checkAndGetOrder(id);
        // 如果有采购订单则校验采购订单是否合并
        if (purchaseOrderService.checkPurchaseOrderIsMerge(id)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECT_ORDER_HAVE_BEEN_COMBINED);
        }

        update(new LambdaUpdateWrapper<BizDomesticOrderBase>()
                .set(BizDomesticOrderBase::getIsFactoryDirect, Boolean.FALSE)
                .eq(BizDomesticOrderBase::getOrderId, id));
        return BaseResult.ofSuccess();
    }

    /**
     * 批量修改协调人
     *
     * @param reqVo
     * @return
     */
    public BaseResult<Object> updateBatchCoordinator(BizDomesticOrderCoordinatorReqVo reqVo) {
        List<Long> result = Lists.newArrayList();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(reqVo.getOrderIds())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CANCEL_VOID_NUMBER_ERROR);
            }
            result.addAll(reqVo.getOrderIds());
        } else {
            BizDomesticOrderBaseReqVo orderSelVo = reqVo.getReqVo();
            if (Objects.nonNull(orderSelVo.getOrderTimeEnd())) {
                orderSelVo.setOrderTimeEnd(DateUtil.endOfDay(orderSelVo.getOrderTimeEnd()));
            }
            SecurityUserInfo user = SecurityUtil.getUser();
            orderSelVo.setOrgId(user.getOrgId());
            List<BizDomesticOrderBasePageVo> bizExportOrderVoPage = baseMapper.findList(orderSelVo, user.getUserId());
            List<Long> orderIds = bizExportOrderVoPage.stream().map(BizDomesticOrderBasePageVo::getOrderId).toList();
            result.addAll(orderIds);
        }
        if (CollUtil.isEmpty(result)) {
            return BaseResult.ofSuccess();
        }
        return QuickSqlUtil.updateBatchCoordinator(baseMapper, result, reqVo.getCooperationBy(), ColumnUtil.getFieldNameToUnderlineCase(BizDomesticOrderBase::getOrderId));
    }

    public List<BizDomesticOrderProduct> getPdPackageSnapshot(List<Long> domesticOrderIds, List<Long> domesticPdIds) {
        return domesticOrderProductService.selectProductByOrderPdId(domesticOrderIds, domesticPdIds);
    }

    public Page<FmsApplyBillSelectBillPageVO> choiceBill(Page<FmsApplyBillSelectBillPageVO> page,
                                                         FmsApplyBillSelectBillReqVO reqVO) {
        return baseMapper.choiceBillForPaymentApply(page, reqVO);
    }

    public Page<FmsOtherReceiptChoiceBillRespVo> choiceBillOtherReceipt(Page<FmsOtherReceiptChoiceBillRespVo> page, FmsOtherReceiptChoiceBillPageVo pageVo) {
        return baseMapper.choiceBillOtherReceipt(page, pageVo);
    }

    /**
     * 校验产品状态
     *
     * @param approvalReqVo 出口订单信息
     * @return 错误信息
     */
    private BaseResult<IResultCode> checkProductStatus(BizOrderApprovalReqVo approvalReqVo) {
        List<BizDomesticOrderProductAdd> productList = approvalReqVo.getOrderInfo().getOrderProducts();
        if (CollUtil.isEmpty(productList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SPU_NOT_EXISTS);
        }
        List<Long> pdIdList = productList
                .stream().map(BizDomesticOrderProductAdd::getPdId).toList();
        return bizCommonService.checkPdSpu(pdIdList);
    }

    public List<BizDomesticOrderBase> getDomesticOrdersByOrderIdsAndStatus(List<Long> sourceOrderIds, List<Integer> status) {
        return baseMapper.selectList(new LambdaQueryWrapper<BizDomesticOrderBase>()
                .in(BizDomesticOrderBase::getOrderId, sourceOrderIds).in(BizDomesticOrderBase::getOrderStatus, status)
                .eq(BizDomesticOrderBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
    }


    public List<BizSaleFollowerRespVo> querySaleFollower(List<Long> saleIds) {
        return baseMapper.querySaleFollower(saleIds);
    }

    public BaseResult<List<BizFileResp>> uploadFile(List<BizFileReq> fileReq) {
        boolean b = sysFileService.updateFileRelated(fileReq, null);
        if (b) {
            Long objId = fileReq.get(0).getObjId();
            List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjId(objId);
            return BaseResult.ofSuccess(fileRespList);
        }

        return BaseResult.ofFail(FileErrorCode.STREAM_FILE_UPLOAD_FAILED);
    }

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
        return BaseResult.ofSuccess();
    }

    /**
     * 处理客户信息
     *
     * @param bizDomesticOrderBase 内销订单信息
     */
    private void handlerCustomerInfo(BizDomesticOrderBase bizDomesticOrderBase) {
        if (Objects.isNull(bizDomesticOrderBase.getCustomerId())) {
            return;
        }
        CrmCustomerBase customerBase = customerBaseService.getById(bizDomesticOrderBase.getCustomerId());
        if (Objects.isNull(customerBase)) {
            return;
        }
        bizDomesticOrderBase.setOriginalCustomerId(bizDomesticOrderBase.getCustomerId());
        bizDomesticOrderBase.setCustomerName(customerBase.getCustomerName());
        bizDomesticOrderBase.setCustomerCode(customerBase.getCustomerCode());

        CrmCustomerDetail crmDetail = customerDetailService.getOne(new LambdaQueryWrapper<CrmCustomerDetail>()
                .eq(CrmCustomerDetail::getCustomerId, bizDomesticOrderBase.getCustomerId()));
        if (ObjectUtil.isNotNull(crmDetail) && CharSequenceUtil.isNotBlank(crmDetail.getCountryName())) {
            bizDomesticOrderBase.setCustomerCountryName(crmDetail.getCountryName());
            bizDomesticOrderBase.setCustomerCity(crmDetail.getCityName());
        }
    }

    /**
     * 校验客户的私海权限范围
     *
     * @param approvalReqVo 内销订单信息
     * @return 错误信息
     */
    private IResultCode checkCustomerPermission(BizOrderApprovalReqVo approvalReqVo) {
        BizDomesticOrderBaseAdd base = approvalReqVo.getOrderInfo().getOrderBase();
        Long id = base.getOrderId();
        //  已审批的不做校验
        if (Objects.nonNull(id)) {
            BizDomesticOrderBase baseTmp = getById(id);
            List<Integer> flowStateList = Arrays.asList(PcsFlowStateEnum.EMPTY.getCode(), PcsFlowStateEnum.AGREED.getCode());
            if (Objects.nonNull(baseTmp) && flowStateList.contains(baseTmp.getFlowStatus())) {
                return null;
            }
        }

        return customerBaseOrderService.checkCustomerPermission(base.getCustomerId(), 0);
    }

    /**
     * 处理币别符号
     *
     * @param printVo 内销订单信息
     */
    private void handlerCurrencySymbol(BizDomesticOrderDetailPrintVo printVo) {
        BizDomesticOrderBaseDetailRespVo orderBase = printVo.getOrderBase();
        String currencySymbol = StringUtils.isBlank(orderBase.getCurrencySymbol()) ? StringUtils.EMPTY : orderBase.getCurrencySymbol();
        if (CollUtil.isNotEmpty(printVo.getOrderProducts())) {
            printVo.getOrderProducts().forEach(product -> product.setCurrencySymbol(currencySymbol));
        }
        if (CollUtil.isNotEmpty(printVo.getOrderCosts())) {
            printVo.getOrderCosts().forEach(cost -> cost.setCurrencySymbol(currencySymbol));
        }
    }

    /**
     * 根据销售订单ID获取所有产品信息
     *
     * @param saleOrderId 销售订单ID
     * @return 返回该销售订单下的所有产品信息
     */
    public List<BizSaleOrderProductAndCostRespVo.ProductRespVo> getAllProductInfosBySaleOrderId(Long saleOrderId) {
        //
        return domesticOrderProductService.getAllProductInfosBySaleOrderId(saleOrderId);
    }

    public Map<Long, List<BizSaleOrderProductAndCostRespVo.ProductRespVo>> getAllProductInfosBySaleOrderIds(List<Long> saleOrderIds) {
        List<BizSaleOrderProductAndCostRespVo.ProductRespVo> productFlatList = domesticOrderProductService.getAllProductInfosBySaleOrderIds(saleOrderIds);

        return productFlatList.stream()
                .collect(Collectors.groupingBy(
                        BizSaleOrderProductAndCostRespVo.ProductRespVo::getOrderId
                ));
    }


    public void batchUpdateInvoiceStatus(Integer invoicedStatus, List<Long> idList) {
        baseMapper.batchUpdateInvoiceStatus(invoicedStatus, idList);

    }
}
