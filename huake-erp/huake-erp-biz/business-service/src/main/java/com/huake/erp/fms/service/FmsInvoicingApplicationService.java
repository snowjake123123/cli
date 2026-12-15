package com.huake.erp.fms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.enums.BizOrderCollectionStatusEnum;
import com.huake.erp.business.enums.BizOrderComplateStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizSalePermissionScopeEnum;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizDomesticOrderProcessService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizSaleOrderService;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.BizSaleOrderOwnerPageVo;
import com.huake.erp.business.vo.req.BizSaleOrderOwnerProductAndCostReqVo;
import com.huake.erp.business.vo.req.BizSaleOrderPageVo;
import com.huake.erp.business.vo.resp.BizSaleOrderOwnerPageRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderPageRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductAndCostRespVo;
import com.huake.erp.business.vo.resp.trace.BizPaymentRecordTraceVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.fms.dao.FmsInvoicingApplicationMapper;
import com.huake.erp.fms.entity.FmsInvoicingApplication;
import com.huake.erp.fms.entity.FmsInvoicingApplicationCardCost;
import com.huake.erp.fms.entity.FmsInvoicingApplicationCardProduct;
import com.huake.erp.fms.entity.FmsInvoicingApplicationInvoiceCard;
import com.huake.erp.fms.entity.FmsInvoicingApplicationInvoiceCardDetail;
import com.huake.erp.fms.entity.FmsInvoicingApplicationRelationOrderCard;
import com.huake.erp.fms.entity.FmsInvoicingOrder;
import com.huake.erp.fms.vo.req.FmsInvoiceApplicationInvoiceCardDTO;
import com.huake.erp.fms.vo.req.FmsInvoiceApplicationInvoiceCardDetailDTO;
import com.huake.erp.fms.vo.req.FmsInvoiceApplicationSourceCardDTO;
import com.huake.erp.fms.vo.req.FmsInvoiceApplicationSourceFeeDTO;
import com.huake.erp.fms.vo.req.FmsInvoiceSourceProductDTO;
import com.huake.erp.fms.vo.req.FmsInvoicingApplicationPageReqVo;
import com.huake.erp.fms.vo.req.FmsInvoicingApplicationUpsertVo;
import com.huake.erp.fms.vo.req.FmsOutputInvoiceAppendGenerateVo;
import com.huake.erp.fms.vo.req.FmsOutputInvoiceNewGenerateVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceApplicationInvoiceCardDetailVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceApplicationInvoiceCardItemDetailVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceApplicationInvoiceCardItemPrintVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceApplicationInvoiceCardPrintVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceApplicationSourceCardDetailVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceApplicationSourceCardPrintVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceApplicationSourceExpenseDetailVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceApplicationSourceExpensePrintVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceApplicationSourceProductDetailVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceApplicationSourceProductPrintVo;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationBasePrint;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationCreatorVo;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationDeptVo;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationDetailPrintVo;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationDetailVo;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationInvoicePrint;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationOrderDetailVo;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationPageRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.SortVO;
import com.huake.erp.model.system.entity.SysHsCode;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysBaseDataReqVo;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import com.huake.erp.model.workflow.entity.PcsDeProcInst;
import com.huake.erp.model.workflow.entity.PcsDeTask;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.enums.PcsTaskEventEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysHsCodeService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.workflow.service.PcsDeProcInstService;
import com.huake.erp.workflow.service.PcsDeTaskService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 开票申请单 服务实现类
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Service
@Slf4j
@PrintTemplateData(billType = SysRuleBillCodeEnum.INVOICING_APPLICATION, dataCode = "invoiceAppliaction")
public class FmsInvoicingApplicationService
        extends ServiceImpl<FmsInvoicingApplicationMapper, FmsInvoicingApplication> implements IBizPrintService, IFileObjService {

    @Resource
    private FmsInvoicingApplicationRelationOrderCardService relationOrderCardService;
    @Resource
    private FmsInvoicingApplicationCardProductService cardProductService;
    @Resource
    private FmsInvoicingApplicationCardCostService cardCostService;
    @Resource
    private FmsInvoicingApplicationInvoiceCardService invoiceCardService;
    @Resource
    private FmsInvoicingApplicationInvoiceCardDetailService invoiceCardDetailService;
    @Resource
    private FmsInvoicingOrderService fmsInvoicingOrderService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private PcsDeProcInstService pcsDeProcInstService;
    @Resource
    private PcsDeTaskService pcsDeTaskService;
    @Resource
    private BizSaleOrderService bizSaleOrderService;
    @Resource
    private BizCostService bizCostService;
    @Resource
    private BizDomesticOrderProcessService bizDomesticOrderProcessService;

    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private FmsOutputInvoiceService fmsOutputInvoiceService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private FmsInvoicingApplicationService selfService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysHsCodeService sysHsCodeService;
    @Resource
    private SysBaseDataService sysBaseDataService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;


    /**
     * 分页获取开票申请单信息
     *
     * @param reqVo 查询条件
     * @return 开票申请单信息
     */
    public BaseResult<Page<FmsInvoicingApplicationPageRespVo>> page(FmsInvoicingApplicationPageReqVo reqVo) {
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (ObjectUtil.isNotNull(reqVo.getDocumentDateEnd())) {
            reqVo.setDocumentDateEnd(DateUtil.endOfDay(reqVo.getDocumentDateEnd()));
        }
        Page<FmsInvoicingApplicationPageRespVo> pageReq = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        // 排序字段转换
        List<SortVO> sorts = reqVo.getSorts();
        if (CollUtil.isNotEmpty(sorts)) {
            for (SortVO sort : sorts) {
                // 将驼峰转下划线
                String dbKey = StrUtil.toUnderlineCase(sort.getSortKey());
                sort.setSortKey(dbKey);
            }
        }
        Page<FmsInvoicingApplicationPageRespVo> page = baseMapper.page(pageReq, reqVo);

        // 设置关联订单信息
        setOrders(page.getRecords());
        return BaseResult.ofSuccess(page);
    }

    /**
     * 开票申请 - 获取制单人信息
     *
     * @return 制单人信息
     */
    public BaseResult<Page<FmsInvoicingApplicationCreatorVo>> creator(FmsInvoicingApplicationPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setUserId(user.getUserId());
        reqVo.setOrgId(user.getOrgId());
        if (ObjectUtil.isNotNull(reqVo.getDocumentDateEnd())) {
            reqVo.setDocumentDateEnd(DateUtil.endOfDay(reqVo.getDocumentDateEnd()));
        }
        Page<FmsInvoicingApplicationCreatorVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<FmsInvoicingApplicationCreatorVo> creators = baseMapper.creator(page, reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        creators.getRecords().forEach(i -> {
            if (Objects.equals(i.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                i.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(creators);
    }

    /**
     * 开票申请 - 获取部门信息
     *
     * @return 部门信息
     */
    public BaseResult<Page<FmsInvoicingApplicationDeptVo>> dept(FmsInvoicingApplicationPageReqVo reqVo) {

        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setUserId(user.getUserId());
        reqVo.setOrgId(user.getOrgId());
        if (ObjectUtil.isNotNull(reqVo.getDocumentDateEnd())) {
            reqVo.setDocumentDateEnd(DateUtil.endOfDay(reqVo.getDocumentDateEnd()));
        }
        if (ObjectUtil.isNotNull(reqVo.getDocumentDateEnd())) {
            reqVo.setDocumentDateEnd(DateUtil.endOfDay(reqVo.getDocumentDateEnd()));
        }
        Page<FmsInvoicingApplicationDeptVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<FmsInvoicingApplicationDeptVo> deptIdNameList = baseMapper.dept(page, reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollectionUtils.isNotEmpty(deptIdNameList.getRecords())) {
            deptIdNameList.getRecords().forEach(deptIdName -> {
                if (Objects.equals(deptIdName.getDeptId(), NullDefaultConstants.NULL_LONG)) {
                    deptIdName.setDeptId(NullDefaultConstants.NULL_LONG);
                    deptIdName.setDeptName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            });
        }
        return BaseResult.ofSuccess(deptIdNameList);
    }

    /**
     * 新增开票申请
     * <p>
     * 参考进项发票新增的实现模式：先在内存中完成全部实体组装，再按表统一批量落库，
     * 避免逐行 save 造成的大量数据库交互。整体流程：
     * <pre>
     * 1. 前置校验：源单卡片非空、源单（内销/出口订单）状态与版本、税率启用、
     *    申请开票金额合法性、开票明细行（数量/单价/税率）合法性；
     * 2. 主表数据组装：fms_invoicing_application（单据编号、单据日期、审核状态、
     *    创建人、组织/租户、乐观锁版本号、申请开票总额汇总）；
     * 3. 子表数据内存组装（数据层级：主表 -> 源单卡片 -> [产品信息 / 费用信息 / 开票卡片 -> 开票明细行]）：
     *    3-1 源单卡片             fms_invoicing_application_relation_order_card
     *    3-2 卡片产品信息         fms_invoicing_application_card_product
     *    3-3 卡片费用信息         fms_invoicing_application_card_cost
     *    3-4 开票卡片（开票明细01/02...） fms_invoicing_application_invoice_card
     *    3-5 开票明细行           fms_invoicing_application_invoice_card_detail
     * 4. 统一批量落库：主表单条 save，五张子表分别 saveBatch，任一环节失败整体回滚。
     * </pre>
     *
     * @param upsertVo 开票申请入参（表头 application + 源单卡片列表 sourceCardList）
     * @return 成功时返回新生成的开票申请单id
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(FmsInvoicingApplicationUpsertVo upsertVo) {
        // ----------------一、前置校验：不通过直接透传错误码给controller----------------
        BaseResult<Object> checkResult = checkBeforeInsert(upsertVo);
        if (!checkResult.isSuccess()) {
            return BaseResult.ofFail(checkResult.getCode(), checkResult.getMsg());
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        // ----------------二、主表数据组装----------------
        FmsInvoicingApplication application = upsertVo.getApplication();
        // 雪花id作为主键，后续子表通过 applicationId 关联主表
        Long applicationId = IdWorker.getId();
        application.setApplicationId(applicationId);

        // 单据编号：前端不传时按编码规则生成（规则类型 INVOICING_APPLICATION），传了则使用前端编码
        if (CharSequenceUtil.isBlank(application.getCode())) {
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.INVOICING_APPLICATION,
                    BizSourceBillTypeEnum.INVOICING_APPLICATION, applicationId, null, user.getOrgId(), user.getTenantId());
            application.setCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        }

        // 单据日期：前端不传时默认当前时间
        if (ObjectUtil.isNull(application.getDocumentDate())) {
            application.setDocumentDate(new Date());
        }

        // 审核状态：新增后为"未提交"，提交后进入审批流
        application.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        // 创建人、组织、租户等公共字段
        application.setCreateName(user.getRealName());
        application.setOrgId(user.getOrgId());
        application.setTenantId(user.getTenantId());
        // 订单冻结状态默认未冻结；乐观锁版本号初始值为0（新增不传，编辑必须回传），
        // 避免入库后为NULL导致乐观锁失效、展示端判空
        application.setOrderFreezeStatus(false);
        application.setVersion(0);

        // 申请开票总额 = 各源单卡片"申请开票金额"之和，由服务端汇总，不信任前端传值
        BigDecimal totalInvoiceAmount = BigDecimal.ZERO;
        for (FmsInvoiceApplicationSourceCardDTO cardDto : upsertVo.getSourceCardList()) {
            if (ObjectUtil.isNotNull(cardDto.getApplyInvoiceAmount())) {
                totalInvoiceAmount = totalInvoiceAmount.add(cardDto.getApplyInvoiceAmount());
            }
        }
        application.setTotalInvoiceAmount(totalInvoiceAmount);

        // ----------------三、四、子表内存组装 + 统一批量落库----------------
        // 保存主表（单条）；失败直接返回，不再执行子表落库
        boolean saveMain = this.save(application);
        if (!saveMain) {
            return BaseResult.ofFail(FmsErrorCode.FMS_INVOICING_APPLICATION_SAVE_FAILED);
        }

        // 循环组装所有源单卡片及其下级子数据（产品/费用/开票卡片/开票明细行），批量落库
        saveChildData(upsertVo, applicationId, user.getTenantId(), user.getOrgId());
        // 成功后回传新单id，便于前端跳转详情
        return BaseResult.ofSuccess(applicationId);
    }

    /**
     * 批量校验销售源单状态，并读取同一版本的提交汇率供保存快照使用。
     *
     * @param sourceCards        请求中的源单卡片
     * @param orderVersionMap    返回源单当前版本
     * @param orderSubmitRateMap 返回源单原币兑组织本位币的已存提交率
     * @return 源单不存在或状态异常时返回原有业务错误
     */
    private BaseResult<Object> checkSourceOrders(List<FmsInvoiceApplicationSourceCardDTO> sourceCards,
                                                 Map<Long, Integer> orderVersionMap,
                                                 Map<Long, BigDecimal> orderSubmitRateMap) {
        // 内销订单处理
        List<Long> domesticIds = sourceCards.stream()
                .filter(item -> BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()
                        .equals(item.getSourceOrderType())).map(FmsInvoiceApplicationSourceCardDTO::getSourceOrderId).toList();
        if (CollUtil.isNotEmpty(domesticIds)) {
            List<BizDomesticOrderBase> domesticOrderBases = domesticOrderBaseService.getBaseMapper().selectByIds(domesticIds);
            if (domesticIds.size() != domesticOrderBases.size()) {
                return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_DOMESTIC_ORDER_INVALID);
            }
            List<Integer> domesticOrderStatus = domesticOrderBases.stream().map(BizDomesticOrderBase::getOrderStatus).toList();
            if (domesticOrderStatus.contains(BizOrderStatusEnum.TO_CANCEL.getValue())
                    || domesticOrderStatus.contains(BizOrderStatusEnum.CHANGE_ING.getValue())) {
                return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_ORDER_PROCESSING);
            }
            if (domesticOrderStatus.contains(BizOrderStatusEnum.CANCELLED.getValue())) {
                return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_ORDER_CANCELLED);
            }
            domesticOrderBases.forEach(order -> orderSubmitRateMap.put(order.getOrderId(), order.getSubmitDateRate()));
            Map<Long, Integer> domesticOrderVersionMap = domesticOrderBases.stream()
                    .collect(Collectors.toMap(BizDomesticOrderBase::getOrderId, BizDomesticOrderBase::getVersion));
            if (CollUtil.isNotEmpty(domesticOrderVersionMap)) {
                orderVersionMap.putAll(domesticOrderVersionMap);
            }
        }
        // 出口订单处理
        List<Long> exportIds = sourceCards.stream()
                .filter(item -> BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(item.getSourceOrderType()))
                .map(FmsInvoiceApplicationSourceCardDTO::getSourceOrderId).toList();
        if (CollUtil.isNotEmpty(exportIds)) {
            List<BizExportOrderBase> exportOrderBases = exportOrderBaseService.getBaseMapper().selectByIds(exportIds);
            if (exportIds.size() != exportOrderBases.size()) {
                return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_EXPORT_ORDER_INVALID);
            }
            List<Integer> exportOrderStatus = exportOrderBases.stream().map(BizExportOrderBase::getDocumentStatus).toList();
            if (exportOrderStatus.contains(BizOrderStatusEnum.TO_CANCEL.getValue()) || exportOrderStatus.contains(BizOrderStatusEnum.CHANGE_ING.getValue())) {
                return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_ORDER_PROCESSING);
            }
            if (exportOrderStatus.contains(BizOrderStatusEnum.CANCELLED.getValue())) {
                return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_ORDER_CANCELLED);
            }
            exportOrderBases.forEach(order -> orderSubmitRateMap.put(order.getId(), order.getSubmitDateRate()));
            Map<Long, Integer> exportOrderVersionMap = exportOrderBases.stream()
                    .collect(Collectors.toMap(BizExportOrderBase::getId, BizExportOrderBase::getVersion));
            if (CollUtil.isNotEmpty(exportOrderVersionMap)) {
                orderVersionMap.putAll(exportOrderVersionMap);
            }
        }

        return BaseResult.ofSuccess();
    }

    private BaseResult<Object> checkBeforeInsert(FmsInvoicingApplicationUpsertVo upsertVo) {
        List<FmsInvoiceApplicationSourceCardDTO> sourceCardList = upsertVo.getSourceCardList();
        // 1.开票内容不能为空
        if (CollUtil.isEmpty(sourceCardList)) {
            return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_SOURCE_CARD_EMPTY);
        }
        // 2.销售订单单据状态判断
        Map<Long, Integer> orderVersionMap = new HashMap<>();
        Map<Long, BigDecimal> orderSubmitRateMap = new HashMap<>();
        BaseResult<Object> sourceCheck = checkSourceOrders(sourceCardList, orderVersionMap, orderSubmitRateMap);
        if (!sourceCheck.isSuccess()) {
            return sourceCheck;
        }

        // 3. 税率实时获取校验
        // 查询出所有启用的税率
        SysBaseDataReqVo sysBaseDataReqVo = new SysBaseDataReqVo();
        sysBaseDataReqVo.setBaseDataType("TaxRate");
        sysBaseDataReqVo.setStatus(0);
        sysBaseDataReqVo.setTenantId(SecurityUtil.getUser().getTenantId());
        BaseResult<List<SysBaseDataPageVo>> taxRate = sysBaseDataService.getBaseDataList(sysBaseDataReqVo);
        List<SysBaseDataPageVo> data = taxRate.getData();
        List<Long> taxRateIds = data.stream().map(SysBaseDataPageVo::getBaseDataId).toList();


        for (FmsInvoiceApplicationSourceCardDTO cardDTO : sourceCardList) {
            if (cardDTO.getIsSourceRevoke() != null && cardDTO.getIsSourceRevoke() == 1) {
                return BaseResult.ofFailWithArgs(FmsErrorCode.INVOICING_APPLICATION_SOURCE_ORDER_REVOKED, cardDTO.getSourceOrderNo());
            }

            if (cardDTO.getIsSourceChanged() != null && cardDTO.getIsSourceChanged() == 1) {
                return BaseResult.ofFailWithArgs(FmsErrorCode.INVOICING_APPLICATION_SOURCE_ORDER_VERSION_CHANGED_TO_APPROED, cardDTO.getSourceOrderNo());
            }

            Long sourceOrderId = cardDTO.getSourceOrderId();
            if (orderVersionMap.containsKey(sourceOrderId)) {
                Integer currentVersion = orderVersionMap.get(sourceOrderId);
                Integer cardOrderVersion = cardDTO.getSourceOrderVersion();
                if (!ObjectUtil.equals(currentVersion, cardOrderVersion)) {
                    return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_SOURCE_ORDER_VERSION_CHANGED);
                }
            }
            // 与已校验版本的源单保持一致，覆盖页面缓存的旧汇率，不按申请日重新取率。
            cardDTO.setSourceSubmitDateRate(orderSubmitRateMap.get(sourceOrderId));
            // 4.申请开票金额不能大于本位币金额，不能小于0：申请开票金额必须大于0！ or 申请开票金额必须大于0！
            BigDecimal applyInvoiceAmount = cardDTO.getApplyInvoiceAmount();
            BigDecimal baseCurrencyAmount = cardDTO.getBaseCurrencyAmount();
            if (applyInvoiceAmount == null || applyInvoiceAmount.compareTo(BigDecimal.ZERO) <= 0) {
                return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_INVOICING_AMOUNT_GREATER_ZERO);
            }

            // 允许正向误差最大0.01，超过0.01才拦截
            BigDecimal maxAllowDiff = new BigDecimal("0.01");
            BigDecimal diff = applyInvoiceAmount.subtract(baseCurrencyAmount);

            if (diff.compareTo(maxAllowDiff) > 0) {
                return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_AMOUNT_GREATER_THAN_BASE);
            }
            // 费用合并，金额必须等于本位币金额（允许0.01误差）
            if (ObjectUtil.equals(cardDTO.getFeeMergeProduct(), 1)) {
                // 差值绝对值大于0.01，才报错
                if (diff.abs().compareTo(maxAllowDiff) > 0) {
                    return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_FEE_MERGE_AMOUNT_MUST_EQUALS);
                }
            }

            List<FmsInvoiceApplicationInvoiceCardDTO> invoiceCardList = cardDTO.getInvoiceCardList();
            if (CollUtil.isEmpty(invoiceCardList)) {
                return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_INVOICE_CARD_EMPTY);
            }
            for (FmsInvoiceApplicationInvoiceCardDTO invoiceCardDTO : invoiceCardList) {
                List<FmsInvoiceApplicationInvoiceCardDetailDTO> invoiceItemDetailList = invoiceCardDTO.getInvoiceItemDetailList();
                if (CollUtil.isEmpty(invoiceItemDetailList)) {
                    return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_INVOICE_CARD_EMPTY);
                }
                for (FmsInvoiceApplicationInvoiceCardDetailDTO invoiceItemDetailDTO : invoiceItemDetailList) {
                    // 开票数量必须大于0
                    if (invoiceItemDetailDTO.getInvoiceCount() == null
                            || invoiceItemDetailDTO.getInvoiceCount().compareTo(BigDecimal.ZERO) <= 0) {
                        return BaseResult.ofFailWithArgs(FmsErrorCode.INVOICING_APPLICATION_INVOICE_ITEM_COUNT_ILLEGAL, invoiceItemDetailDTO.getSort());
                    }
                    // 税率必须选自基础资料-启用状态的税率：开票明细第{行号}行税率不合法，请检查！
                    if (!taxRateIds.contains(invoiceItemDetailDTO.getBaseDataId())) {
                        return BaseResult.ofFailWithArgs(FmsErrorCode.INVOICING_APPLICATION_TAX_RATE_NOT_ENABLED, invoiceItemDetailDTO.getSort());
                    }
                }

            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 开票申请 - 获取详情
     *
     * @param applicationId 开票主键id
     * @return 开票申请信息
     */
    public BaseResult<FmsInvoicingApplicationDetailVo> detail(Long applicationId) {
        FmsInvoicingApplicationDetailVo result = new FmsInvoicingApplicationDetailVo();
        FmsInvoicingApplication application = getById(applicationId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(application)
                || !Objects.equals(application.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_NOT_EXISTS);
        }
        // 设置基本信息
        result.setApplication(application);

        // 查询开票内容及开票内容内部信息
        List<FmsInvoicingApplicationRelationOrderCard> relationCards = relationOrderCardService.getRelationCardsByApplicationId(applicationId);
        List<FmsInvoicingApplicationCardProduct> cardProducts = cardProductService.getProductInfosByApplicationId(applicationId);
        Map<Long, List<FmsInvoicingApplicationCardProduct>> cardProductsMap = cardProducts.stream().collect(Collectors.groupingBy(FmsInvoicingApplicationCardProduct::getOrderCardId));
        List<FmsInvoicingApplicationCardCost> cardCosts = cardCostService.getCostInfosByApplicationId(applicationId);
        Map<Long, List<FmsInvoicingApplicationCardCost>> cardCostsMap = cardCosts.stream().collect(Collectors.groupingBy(FmsInvoicingApplicationCardCost::getOrderCardId));

        List<FmsInvoicingApplicationInvoiceCard> invoiceCards = invoiceCardService.getRelationCardsByApplicationId(applicationId);
        Map<Long, List<FmsInvoicingApplicationInvoiceCard>> invoiceCardsMap = invoiceCards.stream().collect(Collectors.groupingBy(FmsInvoicingApplicationInvoiceCard::getOrderCardId));

        List<FmsInvoicingApplicationInvoiceCardDetail> invoiceCardDetails = invoiceCardDetailService.getRelationCardsByApplicationId(applicationId);
        Map<Long, List<FmsInvoicingApplicationInvoiceCardDetail>> invoiceCardDetailsMap = invoiceCardDetails.stream()
                .collect(Collectors.groupingBy(FmsInvoicingApplicationInvoiceCardDetail::getInvoiceCardId));


        // 查询出系统当前支持的税率
        Map<SysHsCode, BigDecimal> hsTaxCache = new HashMap<>();
        Map<SysHsCode, String> hsTaxCacheCnName = new HashMap<>();
        Map<SysHsCode, Long> hsTaxBaseDataId = new HashMap<>();
        Map<String, List<SysHsCode>> hsCnNameMap = new HashMap<>();

        getDefaultRete(relationCards, cardProductsMap, cardCostsMap, hsTaxCache, hsTaxCacheCnName, hsTaxBaseDataId, hsCnNameMap);

        // 组装数据
        List<FmsInvoiceApplicationSourceCardDetailVo> cardList = new ArrayList<>();
        for (FmsInvoicingApplicationRelationOrderCard relationCard : relationCards) {
            FmsInvoiceApplicationSourceCardDetailVo cardVo = new FmsInvoiceApplicationSourceCardDetailVo();
            BeanUtil.copyProperties(relationCard, cardVo);

            // 卡片产品信息
            List<FmsInvoicingApplicationCardProduct> currentCardProducts = cardProductsMap.get(relationCard.getId());
            if (CollUtil.isNotEmpty(currentCardProducts)) {
                List<FmsInvoiceApplicationSourceProductDetailVo> productList = new ArrayList<>();
                for (FmsInvoicingApplicationCardProduct currentOrderProduct : currentCardProducts) {
                    FmsInvoiceApplicationSourceProductDetailVo productDetailVo = new FmsInvoiceApplicationSourceProductDetailVo();
                    BeanUtil.copyProperties(currentOrderProduct, productDetailVo);
                    productList.add(productDetailVo);
                }
                cardVo.setProductItemList(productList);
            }

            // 卡票费用信息
            List<FmsInvoicingApplicationCardCost> currentCardCosts = cardCostsMap.get(relationCard.getId());
            if (CollUtil.isNotEmpty(currentCardCosts)) {
                List<FmsInvoiceApplicationSourceExpenseDetailVo> costList = new ArrayList<>();
                for (FmsInvoicingApplicationCardCost currentOrderCost : currentCardCosts) {
                    FmsInvoiceApplicationSourceExpenseDetailVo costDetailVo = new FmsInvoiceApplicationSourceExpenseDetailVo();
                    BeanUtil.copyProperties(currentOrderCost, costDetailVo);
                    costList.add(costDetailVo);
                }
                cardVo.setSourceFeeList(costList);
            }

            // ----------------轻量化回填，纯内存操作，不传数据库，传入预构建好的缓存对象
            List<FmsInvoiceApplicationSourceProductDetailVo> productItemList = cardVo.getProductItemList();
            List<FmsInvoiceApplicationSourceExpenseDetailVo> sourceFeeList = cardVo.getSourceFeeList();
            fillDefaultRateFromCache(productItemList, sourceFeeList, hsTaxCache, hsTaxCacheCnName, hsTaxBaseDataId, hsCnNameMap);

            // 开票明细信息
            List<FmsInvoicingApplicationInvoiceCard> currentCardInvoiceCards = invoiceCardsMap.get(relationCard.getId());
            if (CollUtil.isNotEmpty(currentCardInvoiceCards)) {
                List<FmsInvoiceApplicationInvoiceCardDetailVo> invoiceCardList = new ArrayList<>();
                for (FmsInvoicingApplicationInvoiceCard currentOrderInvoiceCard : currentCardInvoiceCards) {
                    FmsInvoiceApplicationInvoiceCardDetailVo invoiceDetailVo = new FmsInvoiceApplicationInvoiceCardDetailVo();
                    BeanUtil.copyProperties(currentOrderInvoiceCard, invoiceDetailVo);
                    // 开票明细内开票行信息
                    List<FmsInvoicingApplicationInvoiceCardDetail> currentInvoiceCardDetails = invoiceCardDetailsMap.get(currentOrderInvoiceCard.getId());
                    if (CollUtil.isNotEmpty(currentInvoiceCardDetails)) {
                        List<FmsInvoiceApplicationInvoiceCardItemDetailVo> invoiceCardDetailList = new ArrayList<>();
                        for (FmsInvoicingApplicationInvoiceCardDetail currentInvoiceCardDetail : currentInvoiceCardDetails) {
                            FmsInvoiceApplicationInvoiceCardItemDetailVo invoiceCardItemDetailVo = new FmsInvoiceApplicationInvoiceCardItemDetailVo();
                            BeanUtil.copyProperties(currentInvoiceCardDetail, invoiceCardItemDetailVo);
                            invoiceCardDetailList.add(invoiceCardItemDetailVo);
                        }
                        invoiceDetailVo.setInvoiceItemDetailList(invoiceCardDetailList);
                    }
                    invoiceCardList.add(invoiceDetailVo);
                }
                cardVo.setInvoiceCardList(invoiceCardList);
            }
            cardList.add(cardVo);
        }
        result.setSourceCardList(cardList);

        return BaseResult.ofSuccess(result);
    }

    private void getDefaultRete(List<FmsInvoicingApplicationRelationOrderCard> relationCards,
                                Map<Long, List<FmsInvoicingApplicationCardProduct>> cardProductsMap,
                                Map<Long, List<FmsInvoicingApplicationCardCost>> cardCostsMap,
                                Map<SysHsCode, BigDecimal> hsTaxCache, Map<SysHsCode, String> hsTaxCacheCnName,
                                Map<SysHsCode, Long> hsTaxBaseDataId, Map<String, List<SysHsCode>> hsCnNameMap) {
        Set<String> allCnNameSet = new HashSet<>();
        for (FmsInvoicingApplicationRelationOrderCard relationCard : relationCards) {
            List<FmsInvoicingApplicationCardProduct> currentCardProducts = cardProductsMap.get(relationCard.getId());
            if (CollUtil.isNotEmpty(currentCardProducts)) {
                currentCardProducts.stream()
                        .map(FmsInvoicingApplicationCardProduct::getPdCnName)
                        .filter(StrUtil::isNotBlank)
                        .forEach(allCnNameSet::add);
            }
            List<FmsInvoicingApplicationCardCost> currentCardCosts = cardCostsMap.get(relationCard.getId());
            if (CollUtil.isNotEmpty(currentCardCosts)) {
                currentCardCosts.stream()
                        .map(FmsInvoicingApplicationCardCost::getCostName)
                        .filter(StrUtil::isNotBlank)
                        .forEach(allCnNameSet::add);
            }
        }

        // 有名称才去查询
        if (CollUtil.isNotEmpty(allCnNameSet)) {
            List<String> allNameList = new ArrayList<>(allCnNameSet);
            Long orgId = SecurityUtil.getUser().getOrgId();
            Long tenantId = SecurityUtil.getUser().getTenantId();

            List<SysHsCode> sysHsCodes = sysHsCodeService.queryByListForProduct(orgId, allNameList);

            SysBaseDataReqVo sysBaseDataReqVo = new SysBaseDataReqVo();
            sysBaseDataReqVo.setBaseDataType("TaxRate");
            sysBaseDataReqVo.setStatus(0);
            sysBaseDataReqVo.setTenantId(tenantId);
            BaseResult<List<SysBaseDataPageVo>> taxRate = sysBaseDataService.getBaseDataList(sysBaseDataReqVo);

            if (taxRate.isSuccess() && CollUtil.isNotEmpty(taxRate.getData())) {
                List<SysBaseDataPageVo> data = taxRate.getData();
                List<SysBaseDataPageVo> sysTaxRateVoList = data.stream()
                        .filter(vo -> vo.getTaxRate() != null)
                        .collect(Collectors.toList());

                // 税率字典预构建map，避免循环多次stream
                List<SysHsCode> filteredHsCodes = sysHsCodes.stream()
                        .filter(hsCode -> {
                            String taxStr = hsCode.getHsValueAddedTax();
                            if (taxStr == null || taxStr.isBlank()) {
                                return false;
                            }
                            BigDecimal hsTax;
                            try {
                                hsTax = new BigDecimal(taxStr.trim());
                            } catch (NumberFormatException e) {
                                return false;
                            }
                            return sysTaxRateVoList.stream()
                                    .anyMatch(vo -> vo.getTaxRate().compareTo(hsTax) == 0);
                        })
                        .collect(Collectors.toList());

                for (SysHsCode hsCode : filteredHsCodes) {
                    String taxStr = hsCode.getHsValueAddedTax().trim();
                    BigDecimal hsTax = new BigDecimal(taxStr);
                    // 找到匹配税率的字典vo
                    Optional<SysBaseDataPageVo> matchTaxVo = sysTaxRateVoList.stream()
                            .filter(vo -> vo.getTaxRate().compareTo(hsTax) == 0)
                            .findFirst();
                    if (matchTaxVo.isPresent()) {
                        SysBaseDataPageVo taxVo = matchTaxVo.get();
                        hsTaxCache.put(hsCode, hsTax);
                        hsTaxCacheCnName.put(hsCode, taxVo.getCnName());
                        hsTaxBaseDataId.put(hsCode, taxVo.getBaseDataId());
                    }
                }
                // 按商品名称分组
                hsCnNameMap.putAll(filteredHsCodes.stream()
                        .collect(Collectors.groupingBy(SysHsCode::getHsCnName)));
            }
        }
    }

    /**
     * 纯内存回填税率，map在外层已经全部生成好
     */
    private void fillDefaultRateFromCache(List<FmsInvoiceApplicationSourceProductDetailVo> productItemList,
                                          List<FmsInvoiceApplicationSourceExpenseDetailVo> sourceFeeList,
                                          Map<SysHsCode, BigDecimal> hsTaxCache,
                                          Map<SysHsCode, String> hsTaxCacheCnName,
                                          Map<SysHsCode, Long> hsTaxBaseDataId,
                                          Map<String, List<SysHsCode>> hsCnNameMap) {

        if (CollUtil.isEmpty(hsCnNameMap)) {
            return;
        }

        //回填产品
        if (CollUtil.isNotEmpty(productItemList)) {
            for (FmsInvoiceApplicationSourceProductDetailVo productRespVo : productItemList) {
                List<SysHsCode> pdHsCodes = hsCnNameMap.get(productRespVo.getPdCnName());
                if (CollUtil.isNotEmpty(pdHsCodes) && pdHsCodes.size() == 1) {
                    SysHsCode code = pdHsCodes.get(0);
                    productRespVo.setDefaultTaxRate(hsTaxCache.get(code));
                    productRespVo.setDefaultTaxRateCnName(hsTaxCacheCnName.get(code));
                    productRespVo.setDefaultBaseDataId(hsTaxBaseDataId.get(code));
                }
            }
        }

        //回填费用
        if (CollUtil.isNotEmpty(sourceFeeList)) {
            for (FmsInvoiceApplicationSourceExpenseDetailVo costVo : sourceFeeList) {
                List<SysHsCode> costHsCodes = hsCnNameMap.get(costVo.getCostName());
                if (CollUtil.isNotEmpty(costHsCodes) && costHsCodes.size() == 1) {
                    SysHsCode code = costHsCodes.get(0);
                    costVo.setDefaultTaxRate(hsTaxCache.get(code));
                    costVo.setDefaultTaxRateCnName(hsTaxCacheCnName.get(code));
                    costVo.setDefaultBaseDataId(hsTaxBaseDataId.get(code));
                }
            }
        }
    }


    /**
     * 开票信息-编辑数据校验
     *
     * @param upsertVo 编辑入参
     * @param submit   是否提交
     * @return 是否有错
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(FmsInvoicingApplicationUpsertVo upsertVo, Boolean submit) {
        FmsInvoicingApplication application = upsertVo.getApplication();
        Long applicationId = application.getApplicationId();

        // 基础数据判断
        BaseResult<Object> checkResult = checkBeforeInsert(upsertVo);
        if (!checkResult.isSuccess()) {
            // 校验失败直接透传返回给controller
            return checkResult;
        }

        // 修改时权限校验
        checkResult = checkPermissionData(upsertVo, submit);
        if (Objects.nonNull(checkResult)) {
            return checkResult;
        }

        // 将审核驳回的单子改为未提交
        if (application.getFlowState().equals(PcsFlowStateEnum.REJECTED.getCode())) {
            processOperation.disable(applicationId);
            application.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }

        // 获取更新的数据
        application.setUpdateName(SecurityUtil.getUser().getRealName());
        // 重新计算开票金额
        BigDecimal totalInvoiceAmount = BigDecimal.ZERO;
        if (CollUtil.isNotEmpty(upsertVo.getSourceCardList())) {
            for (FmsInvoiceApplicationSourceCardDTO dto : upsertVo.getSourceCardList()) {
                if (dto.getApplyInvoiceAmount() != null) {
                    totalInvoiceAmount = totalInvoiceAmount.add(dto.getApplyInvoiceAmount());
                }
            }
        }
        application.setTotalInvoiceAmount(totalInvoiceAmount);
        // 更新基础数据
        boolean updateOk = updateApplication(application);
        // 乐观锁冲突，更新行数0，直接抛异常；事务回滚，后续子表删除新增全部不执行
        if (!updateOk) {
            return BaseResult.ofFail(FmsErrorCode.OPTIMISTIC_LOCK_FAIL);
        }

        // 更新关联订单数据
        // 删除旧子数据（卡片内所有数据信息）
        relationOrderCardService.deleteCardInfosByApplicationId(applicationId);
        cardProductService.deleteCardProductInfosByApplicationId(applicationId);
        cardCostService.deleteCardCostInfosByApplicationId(applicationId);
        invoiceCardService.deleteInvoiceCardInfosByApplicationId(applicationId);
        invoiceCardDetailService.deleteInvoiceCardDetailInfosByApplicationId(applicationId);

        // 重新保存子数据
        SecurityUserInfo user = SecurityUtil.getUser();
        saveChildData(upsertVo, applicationId, user.getTenantId(), user.getOrgId());

        return BaseResult.ofSuccess();
    }

    /**
     * 发票类型被清空（null）时 updateById 默认忽略 null 字段无法落库，
     * 合并到同一条 update(entity, wrapper) 中显式置空
     */
    private boolean updateApplication(FmsInvoicingApplication application) {
        return update(application, new LambdaUpdateWrapper<FmsInvoicingApplication>()
                .eq(FmsInvoicingApplication::getApplicationId, application.getApplicationId())
                .set(application.getInvoiceType() == null,
                        FmsInvoicingApplication::getInvoiceType, null));
    }

    /**
     * 【私有公共方法】保存所有子卡片、产品、费用、开票行、明细
     * 新增 / edit编辑 两处共用
     * <p>
     * 参考进项发票新增的实现模式：先在内存中把五张子表的数据全部组装成集合，
     * 再分别调用 saveBatch 批量入库，避免逐行 save 造成的大量数据库交互。
     * 数据层级（均通过 applicationId 关联主表，通过 orderCardId 关联所在源单卡片）：
     * <pre>
     * 源单卡片   fms_invoicing_application_relation_order_card
     *   ├─ 产品信息 fms_invoicing_application_card_product
     *   ├─ 费用信息 fms_invoicing_application_card_cost
     *   └─ 开票卡片（开票明细01/02...） fms_invoicing_application_invoice_card
     *        └─ 开票明细行 fms_invoicing_application_invoice_card_detail
     * </pre>
     *
     * @param upsertVo      新增/编辑入参
     * @param applicationId 开票申请单主键id
     * @param tenantId      租户id
     * @param orgId         组织id
     */
    private void saveChildData(FmsInvoicingApplicationUpsertVo upsertVo, Long applicationId, Long tenantId, Long orgId) {
        if (CollUtil.isEmpty(upsertVo.getSourceCardList())) {
            return;
        }

        // ----------------一、内存组装：五张子表各一个集合----------------
        List<FmsInvoicingApplicationRelationOrderCard> relationCards = new ArrayList<>();
        List<FmsInvoicingApplicationCardProduct> cardProducts = new ArrayList<>();
        List<FmsInvoicingApplicationCardCost> cardCosts = new ArrayList<>();
        List<FmsInvoicingApplicationInvoiceCard> invoiceCards = new ArrayList<>();
        List<FmsInvoicingApplicationInvoiceCardDetail> invoiceCardDetails = new ArrayList<>();

        // 逐张源单卡片组装其下级全部子数据
        for (FmsInvoiceApplicationSourceCardDTO sourceCardDto : upsertVo.getSourceCardList()) {
            assembleSourceCard(sourceCardDto, applicationId, tenantId, orgId, relationCards, cardProducts, cardCosts, invoiceCards, invoiceCardDetails);
        }

        // ----------------二、内存全部组装完成，统一批量落库----------------
        relationOrderCardService.saveBatch(relationCards);
        if (CollUtil.isNotEmpty(cardProducts)) {
            cardProductService.saveBatch(cardProducts);
        }
        if (CollUtil.isNotEmpty(cardCosts)) {
            cardCostService.saveBatch(cardCosts);
        }
        if (CollUtil.isNotEmpty(invoiceCards)) {
            invoiceCardService.saveBatch(invoiceCards);
        }
        if (CollUtil.isNotEmpty(invoiceCardDetails)) {
            invoiceCardDetailService.saveBatch(invoiceCardDetails);
        }
    }

    /**
     * 【私有公共方法】组装单张源单卡片及其下级子数据（产品/费用/开票卡片/开票明细行），
     * 组装结果分别追加到五张子表对应的集合中，由 {@link #saveChildData} 统一批量落库
     *
     * @param sourceCardDto      源单卡片入参
     * @param applicationId      开票申请单主键id
     * @param tenantId           租户id
     * @param orgId              组织id
     * @param relationCards      源单卡片集合（出参，追加）
     * @param cardProducts       产品信息集合（出参，追加）
     * @param cardCosts          费用信息集合（出参，追加）
     * @param invoiceCards       开票卡片集合（出参，追加）
     * @param invoiceCardDetails 开票明细行集合（出参，追加）
     */
    private void assembleSourceCard(FmsInvoiceApplicationSourceCardDTO sourceCardDto, Long applicationId, Long tenantId, Long orgId,
                                    List<FmsInvoicingApplicationRelationOrderCard> relationCards,
                                    List<FmsInvoicingApplicationCardProduct> cardProducts,
                                    List<FmsInvoicingApplicationCardCost> cardCosts,
                                    List<FmsInvoicingApplicationInvoiceCard> invoiceCards,
                                    List<FmsInvoicingApplicationInvoiceCardDetail> invoiceCardDetails) {
        // ----------------1. 源单卡片 fms_invoicing_application_relation_order_card----------------
        // 记录本次组装生成的卡片主键，产品/费用/开票卡片均通过 orderCardId 挂到该卡片下
        Long orderCardId = IdWorker.getId();
        FmsInvoicingApplicationRelationOrderCard relationCard = new FmsInvoicingApplicationRelationOrderCard();
        relationCard.setId(orderCardId);
        relationCard.setApplicationId(applicationId);
        // 源单（销售订单）基础快照：单据类型、编号、版本、汇率、制单人
        relationCard.setSourceOrderId(sourceCardDto.getSourceOrderId());
        relationCard.setSourceOrderNo(sourceCardDto.getSourceOrderNo());
        relationCard.setSourceOrderType(sourceCardDto.getSourceOrderType());
        relationCard.setSourceOrderVersion(sourceCardDto.getSourceOrderVersion());
        relationCard.setSourceCreatorId(sourceCardDto.getSourceCreatorId());
        relationCard.setSourceCreatorName(sourceCardDto.getSourceCreatorName());
        // 源单金额快照：订单金额/币别、本位币金额/币别、提交时汇率
        relationCard.setOrderAmount(sourceCardDto.getOrderAmount());
        relationCard.setOrderCurrency(sourceCardDto.getOrderCurrency());
        relationCard.setBaseCurrencyAmount(sourceCardDto.getBaseCurrencyAmount());
        relationCard.setBaseCurrency(
                CharSequenceUtil.blankToDefault(sourceCardDto.getBaseCurrency(), OrgBaseCurrencyContext.currentBaseCurrency()));
        relationCard.setSourceSubmitDateRate(sourceCardDto.getSourceSubmitDateRate());
        // 申请开票金额（允许0.01正向误差，校验见 checkBeforeInsert）
        relationCard.setApplyInvoiceAmount(sourceCardDto.getApplyInvoiceAmount());
        // 费用分摊：是否费用合并到产品(0否/1是)、分摊规则(1按数量比例/2按金额比例)
        relationCard.setFeeMergeProduct(sourceCardDto.getFeeMergeProduct());
        relationCard.setAllocationRule(sourceCardDto.getAllocationRule());
        // 源单状态标记：新增时源单均视为正常，冻结相关字段给默认值，避免入库后为NULL导致展示端判空
        relationCard.setIsCancel(ObjectUtil.defaultIfNull(sourceCardDto.getIsCancel(), 0));
        relationCard.setIsSourceChanged(ObjectUtil.defaultIfNull(sourceCardDto.getIsSourceChanged(), 0));
        relationCard.setIsSourceRevoke(ObjectUtil.defaultIfNull(sourceCardDto.getIsSourceRevoke(), 0));
        relationCard.setIsFreeze(0);
        relationCard.setFreezeFrequency(0);
        relationCard.setSort(sourceCardDto.getSort());
        relationCard.setTenantId(tenantId);
        relationCard.setOrgId(orgId);
        relationCards.add(relationCard);

        // ----------------2/3/4. 卡片下级子数据：产品信息、费用信息、开票卡片+开票明细行----------------
        assembleCardProducts(sourceCardDto, applicationId, orderCardId, tenantId, orgId, cardProducts);
        assembleCardCosts(sourceCardDto, applicationId, orderCardId, tenantId, orgId, cardCosts);
        assembleInvoiceCards(sourceCardDto, applicationId, orderCardId, tenantId, orgId, invoiceCards, invoiceCardDetails);
    }

    /**
     * 【私有公共方法】组装单张源单卡片的产品信息 fms_invoicing_application_card_product，
     * 保存源单产品快照（名称/型号/规格/单位/数量/单价/金额等）及费用分摊金额
     */
    private void assembleCardProducts(FmsInvoiceApplicationSourceCardDTO sourceCardDto, Long applicationId, Long orderCardId,
                                      Long tenantId, Long orgId, List<FmsInvoicingApplicationCardProduct> cardProducts) {
        if (CollUtil.isEmpty(sourceCardDto.getProductItemList())) {
            return;
        }
        for (FmsInvoiceSourceProductDTO productDto : sourceCardDto.getProductItemList()) {
            FmsInvoicingApplicationCardProduct product = new FmsInvoicingApplicationCardProduct();
            product.setId(IdWorker.getId());
            product.setApplicationId(applicationId);
            product.setOrderCardId(orderCardId);
            product.setSourceOrderId(sourceCardDto.getSourceOrderId());
            product.setTenantId(tenantId);
            product.setOrgId(orgId);

            // 产品快照：编码、中英文名称、规格、型号、计量单位
            product.setProductId(productDto.getProductId());
            product.setPdCode(productDto.getPdCode());
            product.setPdCnName(productDto.getPdCnName());
            product.setPdEnName(productDto.getPdEnName());
            product.setSpecsCnName(productDto.getSpecsCnName());
            product.setSpecsEnName(productDto.getSpecsEnName());
            product.setPdCnModel(productDto.getPdCnModel());
            product.setPdEnModel(productDto.getPdEnModel());
            product.setMeterUnitName(productDto.getMeterUnitName());
            product.setMeterUnitSymbol(productDto.getMeterUnitSymbol());
            // 数量/单价/金额快照：标准数量、赠品数量、单价、订单金额、本位币金额
            product.setStandardCount(productDto.getStandardCount());
            product.setGiveawayCount(productDto.getGiveawayCount());
            product.setPdUnitPrice(productDto.getPdUnitPrice());
            product.setPdAmount(productDto.getPdAmount());
            product.setPdBaseCurrencyAmount(productDto.getPdBaseCurrencyAmount());
            product.setPdBaseCurrencyUnitAmount(productDto.getPdBaseCurrencyUnitAmount());
            // 费用分摊到该产品的不含税金额与价税合计金额
            product.setAllocatedFee(productDto.getAllocatedFee());
            product.setAllocatedFeePriceTax(productDto.getAllocatedFeePriceTax());
            // 出库信息快照
            product.setOutboundQuantity(productDto.getOutboundQuantity());
            product.setOutboundAmount(productDto.getOutboundAmount());
            product.setSort(productDto.getSort());

            cardProducts.add(product);
        }
    }

    /**
     * 【私有公共方法】组装单张源单卡片的费用信息 fms_invoicing_application_card_cost，
     * 保存源单费用快照（费用名称、金额、币别、本位币金额）
     */
    private void assembleCardCosts(FmsInvoiceApplicationSourceCardDTO sourceCardDto, Long applicationId, Long orderCardId,
                                   Long tenantId, Long orgId, List<FmsInvoicingApplicationCardCost> cardCosts) {
        if (CollUtil.isEmpty(sourceCardDto.getSourceFeeList())) {
            return;
        }
        for (FmsInvoiceApplicationSourceFeeDTO costDto : sourceCardDto.getSourceFeeList()) {
            FmsInvoicingApplicationCardCost cost = new FmsInvoicingApplicationCardCost();
            cost.setId(IdWorker.getId());
            cost.setApplicationId(applicationId);
            cost.setOrderCardId(orderCardId);
            cost.setSourceOrderId(sourceCardDto.getSourceOrderId());
            cost.setTenantId(tenantId);
            cost.setOrgId(orgId);

            cost.setCostId(costDto.getCostId());
            cost.setCostName(costDto.getCostName());
            cost.setCostEnName(costDto.getCostEnName());
            cost.setCostAmount(costDto.getCostAmount());
            cost.setCurrencyId(costDto.getCurrencyId());
            cost.setCurrencyName(costDto.getCurrencyName());
            cost.setCostBaseCurrencyAmount(costDto.getCostBaseCurrencyAmount());
            cost.setSort(costDto.getSort());

            cardCosts.add(cost);
        }
    }

    /**
     * 【私有公共方法】组装单张源单卡片的开票卡片 fms_invoicing_application_invoice_card 及
     * 开票明细行 fms_invoicing_application_invoice_card_detail。
     * 页面上的"开票明细01/02..."，一个源单卡片下可有多张开票卡片；
     * 卡片上的三个合计（金额合计/税额合计/价税合计）由前端按明细行汇总后传入
     */
    private void assembleInvoiceCards(FmsInvoiceApplicationSourceCardDTO sourceCardDto, Long applicationId, Long orderCardId,
                                      Long tenantId, Long orgId, List<FmsInvoicingApplicationInvoiceCard> invoiceCards,
                                      List<FmsInvoicingApplicationInvoiceCardDetail> invoiceCardDetails) {
        if (CollUtil.isEmpty(sourceCardDto.getInvoiceCardList())) {
            return;
        }
        for (FmsInvoiceApplicationInvoiceCardDTO invoiceCardDto : sourceCardDto.getInvoiceCardList()) {
            // 记录本次组装生成的开票卡片主键，开票明细行通过 invoiceCardId 挂到该卡片下
            Long invoiceCardId = IdWorker.getId();
            FmsInvoicingApplicationInvoiceCard invoiceCard = new FmsInvoicingApplicationInvoiceCard();
            invoiceCard.setId(invoiceCardId);
            invoiceCard.setApplicationId(applicationId);
            invoiceCard.setOrderCardId(orderCardId);
            invoiceCard.setSourceOrderId(sourceCardDto.getSourceOrderId());
            invoiceCard.setTenantId(tenantId);
            invoiceCard.setOrgId(orgId);

            invoiceCard.setEmptySize(invoiceCardDto.getEmptySize());
            invoiceCard.setTotalAmount(invoiceCardDto.getTotalAmount());
            invoiceCard.setTotalTaxAmount(invoiceCardDto.getTotalTaxAmount());
            invoiceCard.setTotalPriceTaxAmount(invoiceCardDto.getTotalPriceTaxAmount());
            invoiceCard.setSort(invoiceCardDto.getSort());
            invoiceCards.add(invoiceCard);

            // 开票明细行：每行为 项目名称、单位、数量、单价、税率（基础资料id/税率值/名称）、税额、金额
            if (CollUtil.isEmpty(invoiceCardDto.getInvoiceItemDetailList())) {
                continue;
            }
            for (FmsInvoiceApplicationInvoiceCardDetailDTO detailDto : invoiceCardDto.getInvoiceItemDetailList()) {
                FmsInvoicingApplicationInvoiceCardDetail detail = new FmsInvoicingApplicationInvoiceCardDetail();
                detail.setId(IdWorker.getId());
                detail.setApplicationId(applicationId);
                detail.setOrderCardId(orderCardId);
                detail.setSourceOrderId(sourceCardDto.getSourceOrderId());
                detail.setInvoiceCardId(invoiceCardId);
                detail.setTenantId(tenantId);
                detail.setOrgId(orgId);

                detail.setInvoiceItemName(detailDto.getInvoiceItemName());
                detail.setInvoiceUnit(detailDto.getInvoiceUnit());
                // 开票数量、单价（数量/单价/税率合法性校验见 checkBeforeInsert）
                detail.setInvoiceCount(detailDto.getInvoiceCount());
                detail.setInvoiceUnitPrice(detailDto.getInvoiceUnitPrice());
                // 保留两位的单价：前端明确传入则使用，未传时回退为原始单价，避免打印/开票时取空
                detail.setInvoiceUnitPricePointTwo(ObjectUtil.defaultIfNull(detailDto.getInvoiceUnitPricePointTwo(),
                        detailDto.getInvoiceUnitPrice()));
                // 是否手工改价(0否/1是)
                detail.setIsManualPrice(detailDto.getIsManualPrice());
                // 税率：基础资料id、税率值、税率名称
                detail.setBaseDataId(detailDto.getBaseDataId());
                detail.setTaxRate(detailDto.getTaxRate());
                detail.setTaxRateCnName(detailDto.getTaxRateCnName());
                // 税额、金额（价税信息）：价税合计 + 不含税金额
                detail.setTaxAmount(detailDto.getTaxAmount());
                detail.setTotalPriceTax(detailDto.getTotalPriceTax());
                detail.setTotalAmount(detailDto.getTotalAmount());
                detail.setSort(detailDto.getSort());

                invoiceCardDetails.add(detail);
            }
        }
    }

    /**
     * 开票申请-删除操作
     *
     * @param idList 主键集合
     * @return 返回删除的数量
     */
    public BaseResult<Integer> delete(List<Long> idList) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 数据校验
        LambdaQueryWrapper<FmsInvoicingApplication> queryWrapper = new LambdaQueryWrapper<FmsInvoicingApplication>()
                .in(FmsInvoicingApplication::getApplicationId, idList)
                .eq(FmsInvoicingApplication::getOrgId, user.getOrgId());
        List<FmsInvoicingApplication> list = list(queryWrapper);
        // 判断删除的数据都是开票申请
        if (!NumberUtil.equals(list.size(), idList.size())) {
            return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_UNKNOWN_DATA);
        }

        // 判断状态存在不能删除的数据
        List<Integer> flowStates = list.stream().map(FmsInvoicingApplication::getFlowState).distinct().toList();
        if (flowStates.contains(PcsFlowStateEnum.AGREED.getCode())
                || flowStates.contains(PcsFlowStateEnum.PENDING.getCode())) {
            return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_DOCUMENT_STATUS_DELETE_ERROR);
        }

        // 执行删除逻辑
        removeByIds(idList);
        relationOrderCardService.deleteCardInfosByApplicationIds(idList);
        cardProductService.deleteCardProductInfosByApplicationIds(idList);
        cardCostService.deleteCardCostInfosByApplicationIds(idList);
        invoiceCardService.deleteInvoiceCardInfosByApplicationIds(idList);
        invoiceCardDetailService.deleteInvoiceCardDetailInfosByApplicationIds(idList);

        return BaseResult.ofSuccess();
    }

    /**
     * 开票申请提交
     *
     * @param upsertVo 入参
     * @return 是否有错
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(FmsInvoicingApplicationUpsertVo upsertVo) {
        log.info("[开票申请submit] 入口 applicationId={}, instanceId={}", upsertVo.getApplication().getApplicationId(), upsertVo.getApplication().getInstanceId());
        // 新增/编辑数据校验
        BaseResult<Object> result = checkSubmitData(upsertVo);
        log.info("[开票申请submit] checkSubmitData返回 result={}, applicationId={}, instanceId={}",
                result == null ? "null(成功)" : ("fail:" + result.getMsg()),
                upsertVo.getApplication().getApplicationId(), upsertVo.getApplication().getInstanceId());

        if (Objects.nonNull(result)) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return result;
        }
        // 免审直开逻辑已下线：只要开启了审批流且存在审核人，提交后必须走审批，不再因关联订单已收款而直接置为审核通过
        FmsInvoicingApplication application = upsertVo.getApplication();
        // 审批流必须存在，不存在则异常提醒
        if (Objects.isNull(upsertVo.getApplication().getInstanceId()) || Objects.equals(upsertVo.getApplication().getInstanceId(), 0L)) {
            log.info("[开票申请submit] 拦截: instanceId为空或0");
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return BaseResult.ofFail(FmsErrorCode.FMS_INVOICE_APPROVAL_NOT_OPEN);
        }
        // 审批流必须配置了审批节点（用户任务），空流程（开始->结束直连）视为未开启审批流，拦截提交
        PcsDeProcInst procInst = null;
        long userTaskCount = 0L;
        try {
            procInst = pcsDeProcInstService.getByModelId(upsertVo.getApplication().getInstanceId(), SecurityUtil.getSimpleUser().getOrgId());
            userTaskCount = Objects.isNull(procInst) ? 0L : pcsDeTaskService.count(
                    new LambdaQueryWrapper<PcsDeTask>()
                            .eq(PcsDeTask::getInstId, procInst.getId())
                            .eq(PcsDeTask::getEvent, PcsTaskEventEnum.USER.getCode()));
        } catch (Exception e) {
            log.error("[开票申请submit] getByModelId异常", e);
            throw e;
        }
        log.info("[开票申请submit] getByModelId={}, userTaskCount={}", procInst == null ? "null" : procInst.getId(), userTaskCount);
        if (userTaskCount == 0L) {
            log.info("[开票申请submit] 拦截: userTaskCount=0");
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return BaseResult.ofFail(FmsErrorCode.FMS_INVOICE_APPROVAL_NOT_OPEN);
        }

        // 填充审批流路由变量：关联销售订单收款状态
        log.info("[开票申请submit] 即将查receiptStatus applicationId={}", application.getApplicationId());
        Integer receiptStatus = getRelationOrderReceiptStatus(application.getApplicationId());
        log.info("[开票申请提交] applicationId={}, instanceId={}, receiptStatus={}", application.getApplicationId(), application.getInstanceId(), receiptStatus);
        application.setReceiptStatus(receiptStatus);
        application.setFlowState(PcsFlowStateEnum.PENDING.getCode());
        updateApplication(application);
        log.info("[开票申请submit] updateById完成, 即将createProcess, modelId={}", application.getInstanceId());

        // 开启审核流 需要走审核流程
        // 注意：状态列必须指向本单据实体，之前误写成 PmOutsourcingOrder::getFlowStatus，
        // 导致引擎回写执行的是 UPDATE pm_outsourcing_order SET flow_status=? WHERE order_id=<applicationId>，本单状态回写失效
        Integer flowState = processOperation.createProcess(getPcsSubmitParam(application))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .setStateColumn(FmsInvoicingApplication::getFlowState)
                .start();
        log.info("[开票申请submit] createProcess.start完成, applicationId={}, flowState={}", application.getApplicationId(), flowState);
        if (PcsFlowStateEnum.AGREED.getCode().equals(flowState)) {
            // 提交即结束 = 本次没有任何审批节点产生待办（分支直连结束/审批人为空自动同意），属于审批流配置问题
            log.error("[开票申请submit] 提交后流程立即结束，未产生任何待审节点！applicationId={}, instanceId={}, 请检查审批流分支连线与审批人配置",
                    application.getApplicationId(), application.getInstanceId());
        }

        return BaseResult.ofSuccess();
    }


    /**
     * 审核通过
     *
     * @param applicationId 开票申请id
     * @return 是否有误
     */
    public PcsBizEventResult approved(Long applicationId) {
        log.info("开票申请单==》审核通过了:{}", applicationId);
        FmsInvoicingApplication application = getById(applicationId);
        if (Objects.isNull(application)) {
            return PcsBizEventResult.fail(FmsErrorCode.INVOICING_APPLICATION_NOT_EXISTS);
        }
        // 审批通过前必须校验数据，如果不满足要求则禁止审批通过
        List<FmsInvoicingApplicationRelationOrderCard> relationOrderCards = relationOrderCardService.getRelationCardsByApplicationId(applicationId);
        // 1. 关联的销售订单
        // 1.1 销售订单 作废中/变更中/关闭中：该订单处理中，请稍后再试！
        long freezeCount = relationOrderCards.stream()
                .filter(item -> Objects.nonNull(item.getFreezeFrequency()) && item.getFreezeFrequency() > 0)
                .map(FmsInvoicingApplicationRelationOrderCard::getFreezeFrequency).count();
        if (freezeCount > 0) {
            return PcsBizEventResult.fail(FmsErrorCode.INVOICING_APPLICATION_ORDER_PROCESSING);
        }


        for (FmsInvoicingApplicationRelationOrderCard relationOrderCard : relationOrderCards) {
            // 1.2 销售订单 编号前被打标【作废】：{源单编号}已作废，请移除后重新提交；
            if (Objects.equals(relationOrderCard.getIsCancel(), BizOrderIsCancelEnum.CANCEL.getValue())) {
                return PcsBizEventResult.fail(FmsErrorCode.INVOICING_APPLICATION_SOURCE_ORDER_CANCELLED, relationOrderCard.getSourceOrderNo());
            }
            // 2. 如果申请单中关联的销售订单版本已经变更，则阻断提示：当前申请单关联销售订单已变更，请修改后重新提交；
            if (Objects.equals(relationOrderCard.getIsSourceChanged(), 1)) {
                return PcsBizEventResult.fail(FmsErrorCode.INVOICING_APPLICATION_SOURCE_ORDER_VERSION_CHANGED_TO_APPROED, relationOrderCard.getSourceOrderNo());
            }
            // 3. 如果申请单中关联的销售订单版本已经变更，则阻断提示：当前申请单关联销售订单已变更，请修改后重新提交；
            if (Objects.equals(relationOrderCard.getIsSourceRevoke(), 1)) {
                return PcsBizEventResult.fail(FmsErrorCode.INVOICING_APPLICATION_SOURCE_ORDER_REVOKED_TO_APPROED, relationOrderCard.getSourceOrderNo());
            }
        }


        // 3. 如果下游存在对应的销项发票，且销项发票剩余未开票金额不满足当前申请开票金额，则阻断：订单{源单编号}剩余可申请开票金额不足，无法审核通过！
        // todo 查询下游销项发票已经申请的金额

        FmsInvoicingApplication update = new FmsInvoicingApplication();
        update.setApplicationId(applicationId);
        update.setFlowState(PcsFlowStateEnum.AGREED.getCode());
        updateById(update);

        // 生成销项发票（拆分生成）
        generateOutputInvoice(application.getApplicationId());
        return PcsBizEventResult.success();
    }

    /**
     * 审核驳回
     *
     * @param applicationId 开票申请id
     * @return 是否有误
     */

    public PcsBizEventResult rejected(Long applicationId) {
        log.info("开票申请单==》驳回了:{}", applicationId);

        FmsInvoicingApplication application = getById(applicationId);
        if (Objects.isNull(application)) {
            return PcsBizEventResult.fail(FmsErrorCode.INVOICING_APPLICATION_NOT_EXISTS);
        }

        // 更新单据审核状态
        update(new LambdaUpdateWrapper<>(FmsInvoicingApplication.class)
                .set(FmsInvoicingApplication::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                .eq(FmsInvoicingApplication::getApplicationId, applicationId));

        return PcsBizEventResult.success();
    }

    /**
     * 取消提交
     *
     * @param applicationId 开票申请id
     * @return 是否有错
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancelSubmit(Long applicationId) {
        FmsInvoicingApplication application = getById(applicationId);
        if (Objects.isNull(application)) {
            return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_NOT_EXISTS);
        }

        BaseResult<Object> cancelResult = processOperation.cancel(applicationId);
        if (!cancelResult.isSuccess()) {
            return cancelResult;
        }

        FmsInvoicingApplication update = new FmsInvoicingApplication();
        update.setApplicationId(applicationId);
        update.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        updateById(update);
        return BaseResult.ofSuccess();
    }


    public BaseResult<Object> revocationCheck(Long applicationId) {
        // 校验是否满足要求
        // 本单是否满足要求
        FmsInvoicingApplication invoicingApplication = baseMapper.selectById(applicationId);
        if (ObjectUtil.isNull(invoicingApplication)) {
            return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_NOT_EXISTS);
        }

        // 未提交、驳回，无撤回入口
        if (PcsFlowStateEnum.NONE_COMMIT.getCode().equals(invoicingApplication.getFlowState())) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_SUBMIT_FORBID_REVOKE);
        }

        if (PcsFlowStateEnum.REJECTED.getCode().equals(invoicingApplication.getFlowState())) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_REJECT_NOT_NEED_REVOKE);
        }

        // 如果当前单据的审核状态为审核中，则可以直接撤回
        if (PcsFlowStateEnum.PENDING.getCode().equals(invoicingApplication.getFlowState())) {
            return BaseResult.ofSuccess();
        }
        // 如果当前单据的冻结中，则不能撤回
        if (Boolean.TRUE.equals(invoicingApplication.getOrderFreezeStatus())) {
            return BaseResult.ofFail(OrderCancelErrorCode.APPLICATION_FROZEN_FORBID_REVOKE);
        }
        // 如果是已完成，则需要校验：销项发票
        if (PcsFlowStateEnum.AGREED.getCode().equals(invoicingApplication.getFlowState())
                || PcsFlowStateEnum.EMPTY.getCode().equals(invoicingApplication.getFlowState())) {
            // 对应的销项发票状态为未开票（发票存根对应的核销明细总和为0），否则，异常提示：本单关联的销项发票已开票，请先在销项发票中完成红冲后再撤回！
            List<FmsInvoicingApplicationRelationOrderCard> relationCards = relationOrderCardService.getRelationCardsByApplicationId(applicationId);
            BaseResult<Void> checkResult = fmsOutputInvoiceService.revocationCheck(applicationId, relationCards);
            if (!checkResult.isSuccess()) {
                return BaseResult.ofFail(checkResult.getCode(), checkResult.getMsg());
            }
        }
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> revocation(Long applicationId) {
        // 校验是否满足要求
        FmsInvoicingApplication invoicingApplication = baseMapper.selectById(applicationId);
        if (ObjectUtil.isNull(invoicingApplication)) {
            return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_NOT_EXISTS);
        }
        // 审批需要作废
        if (PcsFlowStateEnum.PENDING.getCode().equals(invoicingApplication.getFlowState())) {
            processOperation.cancel(applicationId);
        } else if (PcsFlowStateEnum.AGREED.getCode().equals(invoicingApplication.getFlowState())
                || PcsFlowStateEnum.REJECTED.getCode().equals(invoicingApplication.getFlowState())
                || PcsFlowStateEnum.RETURNED.getCode().equals(invoicingApplication.getFlowState())) {
            processOperation.backEnd(applicationId);
            processOperation.disable(applicationId);
        }

        // 开票申请单审批状态会退
        invoicingApplication.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        baseMapper.updateById(invoicingApplication);

        // 逻辑删除销项发票
        fmsOutputInvoiceService.delOutInvoice(applicationId);

        return BaseResult.ofSuccess();
    }


    public void rollbackInvoicingAmount(Long applicationId) {
        List<FmsInvoicingApplicationOrderDetailVo> orders = getOrders(Collections.singletonList(applicationId));
        Map<Long, BigDecimal> orderInvoicingAmountMap = orders.stream().collect(Collectors.toMap(FmsInvoicingApplicationOrderDetailVo::getOrderId,
                FmsInvoicingApplicationOrderDetailVo::getCurrentInvoicingAmount));
        bizDomesticOrderProcessService.rollbackInvoicingInformation(orderInvoicingAmountMap);
    }

    public void initialize(Long applicationId) {
        FmsInvoicingApplication invoicingApplication = baseMapper.selectById(applicationId);

        invoicingApplication.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        baseMapper.updateById(invoicingApplication);
        // 弃用历史审批流程
        processOperation.disable(applicationId);
    }


    /**
     * 开票申请获取内销订单
     *
     * @param pageVo 检索条件
     * @return 内销订单所需数据
     */
    public BaseResult<Page<BizSaleOrderOwnerPageRespVo>> pageOwnerSaleOrder(BizSaleOrderOwnerPageVo pageVo) {
        BizSaleOrderPageVo orderPageVo = new BizSaleOrderPageVo();
        BeanUtil.copyProperties(pageVo, orderPageVo);
        if (StringUtils.isNotBlank(pageVo.getKeyword())) {
            // 设置搜索条件范围
            orderPageVo.setKeywordProperties(Lists.newArrayList(
                    "code", "prepared_name"
            ));
        }
        // 开票状态（未完成和部分完成）
        orderPageVo.setInvoicingStatusList(Lists.newArrayList(BizOrderComplateStatusEnum.INCOMPLETE.getValue(),
                BizOrderComplateStatusEnum.PARTIALLY_COMPLETED.getValue()));
        orderPageVo.setCreateBy(SecurityUtil.getUser().getUserId());
        // 实际开票状态（排除已开完票的订单：只显示未开票和部分开票的）
        orderPageVo.setInvoicedStatusList(Lists.newArrayList(0, 1));
        orderPageVo.setPermissionScope(BizSalePermissionScopeEnum.ALL.getValue());
        orderPageVo.setIsGiveaway(Boolean.FALSE);
        ArrayList<Integer> flowStateList = Lists.newArrayList(PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.EMPTY.getCode());
        orderPageVo.setFlowStateList(flowStateList);
        ArrayList<Integer> documentStatusList = Lists.newArrayList(BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue(),
                BizOrderStatusEnum.CLOSED.getValue());
        orderPageVo.setDocumentStatusList(documentStatusList);
        // 分页数据获取
        Page<BizSaleOrderPageRespVo> bizSaleOrderPageRespVoPage = bizSaleOrderService.pageData(orderPageVo);

        Page<BizSaleOrderOwnerPageRespVo> resultPage = new Page<>();
        BeanUtil.copyProperties(bizSaleOrderPageRespVoPage, resultPage);

        List<BizSaleOrderOwnerPageRespVo> records = transOwnerData(bizSaleOrderPageRespVoPage.getRecords());
        resultPage.setRecords(records);

        return BaseResult.ofSuccess(resultPage);
    }

    /**
     * 开票申请获取销售订单
     *
     * @param orderIds 订单集合
     * @return 内销订单所需数据
     */
    public List<BizSaleOrderOwnerPageRespVo> ownerSaleOrder(List<Long> orderIds) {
        BizSaleOrderPageVo orderPageVo = new BizSaleOrderPageVo();
        orderPageVo.setPageNum(1);
        orderPageVo.setPageSize(orderIds.size());
        orderPageVo.setIds(orderIds);
        orderPageVo.setIsGiveaway(Boolean.FALSE);
        // 分页数据获取
        Page<BizSaleOrderPageRespVo> bizSaleOrderPageRespVoPage = bizSaleOrderService.pageData(orderPageVo);
        return transOwnerData(bizSaleOrderPageRespVoPage.getRecords());
    }

    /**
     * 校验是否可以修改数据
     *
     * @param upsertVo 修改的数据
     * @param submit   是否提交
     * @return 是否可以修改
     */
    private BaseResult<Object> checkPermissionData(FmsInvoicingApplicationUpsertVo upsertVo, Boolean submit) {
        FmsInvoicingApplication application = upsertVo.getApplication();
        Long applicationId = application.getApplicationId();
        FmsInvoicingApplication invoicingApplication = getById(applicationId);
        if (Objects.isNull(invoicingApplication)) {
            return BaseResult.ofFail(FmsErrorCode.INVOICING_APPLICATION_NOT_EXISTS);
        }

        // 审核通过的单子不能修改
        if (Objects.equals(invoicingApplication.getFlowState(), PcsFlowStateEnum.AGREED.getCode())
                || Objects.equals(invoicingApplication.getFlowState(), PcsFlowStateEnum.EMPTY.getCode())) {
            ErrorCodeModel errorCodeModel = Boolean.TRUE.equals(submit)
                    ? FmsErrorCode.INVOICING_APPLICATION_PROCESS_APPROVED_STATUS_NOT_SUBMIT
                    : FmsErrorCode.INVOICING_APPLICATION_PROCESS_APPROVED_STATUS_NOT_UPDATE;
            return BaseResult.ofFail(errorCodeModel);
        }

        // 执行中 的单子不能修改
        if (Objects.equals(invoicingApplication.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
            ErrorCodeModel errorCodeModel = Boolean.TRUE.equals(submit)
                    ? FmsErrorCode.INVOICING_APPLICATION_PROCESS_EXECUTION_STATUS_NOT_SUBMIT
                    : FmsErrorCode.INVOICING_APPLICATION_PROCESS_EXECUTION_STATUS_NOT_UPDATE;
            return BaseResult.ofFail(errorCodeModel);
        }

        return null;
    }

    /**
     * 提交数据校验
     *
     * @param upsertVo 提交入参
     * @return 是否有错
     */
    private BaseResult<Object> checkSubmitData(FmsInvoicingApplicationUpsertVo upsertVo) {
        Long applicationId = upsertVo.getApplication().getApplicationId();

        BaseResult<Object> result;
        if (BizCommonCheckUtils.isNewOrder(applicationId)) {
            result = insert(upsertVo);
        } else {
            result = edit(upsertVo, Boolean.TRUE);
        }
        if (!result.isSuccess()) {
            return result;
        }
        return null;
    }

    /**
     * 获取关联订单信息
     *
     * @param applicationIds 开票申请id列表
     * @return 开票关联订单信息
     */
    public List<FmsInvoicingApplicationOrderDetailVo> getOrders(List<Long> applicationIds) {
        List<FmsInvoicingOrder> orders = fmsInvoicingOrderService
                .getFmsInvoicingOrderByApplication(applicationIds);
        List<FmsInvoicingApplicationOrderDetailVo> result = Lists.newArrayList();
        if (CollUtil.isEmpty(orders)) {
            return result;
        }
        List<Long> orderIds = orders.stream().map(FmsInvoicingOrder::getOrderId).toList();
        List<BizSaleOrderOwnerPageRespVo> domesticOrders = ownerSaleOrder(orderIds);
        Map<Long, BizSaleOrderOwnerPageRespVo> orderMap = domesticOrders.stream()
                .collect(Collectors.toMap(BizSaleOrderOwnerPageRespVo::getId, Function.identity()));
        for (FmsInvoicingOrder order : orders) {
            BizSaleOrderOwnerPageRespVo otherInfo = orderMap.get(order.getOrderId());
            FmsInvoicingApplicationOrderDetailVo detailVo = new FmsInvoicingApplicationOrderDetailVo();
            detailVo.setOrderId(otherInfo.getId());
            detailVo.setOrderCode(otherInfo.getCode());
            detailVo.setSourceOrderType(otherInfo.getSourceOrderType());
            detailVo.setPreparedBy(otherInfo.getCreateBy());
            detailVo.setPreparedName(otherInfo.getCreateName());
            detailVo.setTotalOrderAmount(otherInfo.getTotalOrderAmount());
            detailVo.setSaleCurrencyName(otherInfo.getSaleCurrencyName());
            detailVo.setBaseCurrencyTotalOrderAmount(otherInfo.getBaseCurrencyTotalOrderAmount());
            detailVo.setReceiptAmount(otherInfo.getReceiptAmount());
            detailVo.setInvoicingAmount(otherInfo.getInvoicingAmount());
            detailVo.setInvoicingFrozenAmount(otherInfo.getInvoicingFrozenAmount());
            if (BigDecimal.ZERO.compareTo(otherInfo.getUnvoicedAmount()) > 0) {
                detailVo.setUnvoicedAmount(BigDecimal.ZERO);
            } else {
                detailVo.setUnvoicedAmount(otherInfo.getUnvoicedAmount());
            }
            if (BigDecimal.ZERO.compareTo(otherInfo.getInvoicingAmountApplied()) > 0) {
                detailVo.setInvoicingAmountApplied(BigDecimal.ZERO);
            } else {
                detailVo.setInvoicingAmountApplied(otherInfo.getInvoicingAmountApplied());
            }

            detailVo.setApplicationId(order.getApplicationId());
            if (otherInfo.getSourceOrderStatus().equals(BizOrderStatusEnum.CANCELLED.getValue())) {
                detailVo.setIsCancel(BizOrderIsCancelEnum.CANCEL.getValue());
            } else if (otherInfo.getSourceOrderStatus().equals(BizOrderStatusEnum.CLOSED.getValue())) {
                detailVo.setIsCancel(BizOrderIsCancelEnum.CLOSE.getValue());
            } else {
                detailVo.setIsCancel(BizOrderIsCancelEnum.NORMAL.getValue());
            }
            detailVo.setOrderFreezeStatus(order.getOrderFreezeStatus());
            detailVo.setOrderId(order.getOrderId());
            detailVo.setId(order.getId());
            detailVo.setCurrentInvoicingAmount(order.getInvoicingAmount());
            result.add(detailVo);
        }
        return result;
    }

    /**
     * 获取开票申请基础信息
     *
     * @param upsertVo 入参
     * @return 开票申请基础信息
     */
    private FmsInvoicingApplication getApplication(FmsInvoicingApplicationUpsertVo upsertVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        FmsInvoicingApplication application = upsertVo.getApplication();
//        application.setInvoicingAmount(calculateAmount(upsertVo.getOrders()));
        application.setCreateName(user.getRealName());
        application.setOrgId(user.getOrgId());
        application.setApplicationId(IdWorker.getId());

        // 获取编码
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.INVOICING_APPLICATION,
                BizSourceBillTypeEnum.INVOICING_APPLICATION, application.getApplicationId(), application.getCode(), user.getOrgId(), user.getTenantId());
        application.setCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        return application;
    }

    /**
     * 汇总开票金额
     *
     * @param orders 订单数据
     * @return 汇总的开票金额
     */
    private BigDecimal calculateAmount(List<FmsInvoicingOrder> orders) {
        if (CollUtil.isEmpty(orders)) {
            return BigDecimal.ZERO;
        }
        return orders.stream().map(FmsInvoicingOrder::getInvoicingAmount).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }


    /**
     * 数据转换 由公共的销售订单返回数据调整为内销订单-开票申请所需数据
     *
     * @param records 公共数据
     * @return 开票所需数据
     */
    private List<BizSaleOrderOwnerPageRespVo> transOwnerData(List<BizSaleOrderPageRespVo> records) {
        List<BizSaleOrderOwnerPageRespVo> result = Lists.newArrayList();
        if (CollUtil.isEmpty(records)) {
            return result;
        }
        for (BizSaleOrderPageRespVo r : records) {
            BizSaleOrderOwnerPageRespVo respVo = new BizSaleOrderOwnerPageRespVo();
            BeanUtil.copyProperties(r, respVo);
            respVo.setCreateBy(r.getPreparedBy());
            respVo.setCreateName(r.getPreparedName());
            respVo.setSourceOrderStatus(r.getDocumentStatus());
            respVo.setSourceOrderType(r.getDocumentType());
            respVo.setSourceOrderVersion(r.getVersion());
            respVo.setSourceSubmitDateRate(r.getSubmitDateRate());
            result.add(respVo);
        }

        setSaleOrderAmountInfo(result);
        return result;
    }

    /**
     * 设置未开票信息
     *
     * @param records 返回的数据
     */
    private void setSaleOrderAmountInfo(List<BizSaleOrderOwnerPageRespVo> records) {
        // 计算未开票金额
        if (CollUtil.isEmpty(records)) {
            return;
        }
        for (BizSaleOrderOwnerPageRespVo r : records) {
            BigDecimal baseCurrencyTotalOrderAmount =
                    Objects.isNull(r.getBaseCurrencyTotalOrderAmount()) ? BigDecimal.ZERO : r.getBaseCurrencyTotalOrderAmount();
            BigDecimal invoicingAmount =
                    Objects.isNull(r.getInvoicingAmount()) ? BigDecimal.ZERO : r.getInvoicingAmount();
            // 设置未开票金额
            r.setUnvoicedAmount(AmountUtil.subtract(baseCurrencyTotalOrderAmount, invoicingAmount));
            // 设置可以申请的开票金额
            r.setInvoicingAmountApplied(AmountUtil.subtract(r.getUnvoicedAmount(), r.getInvoicingFrozenAmount()));
        }
    }

    /**
     * 生成销项发票
     *
     * @param applicationId 开票申请id
     */
    @Transactional(rollbackFor = Exception.class)
    public void generateOutputInvoice(Long applicationId) {
        // 获取开票申请单基础信息
        FmsInvoicingApplication application = getById(applicationId);

        // 获取开票申请单 开票内容卡片信息
        List<FmsInvoicingApplicationRelationOrderCard> relationCards = relationOrderCardService.getRelationCardsByApplicationId(applicationId);
        // 过滤出不需要生成的卡片（作废单据）
        relationCards = relationCards.stream().filter(card -> !BizOrderIsCancelEnum.CANCEL.getValue().equals(card.getIsCancel())).collect(Collectors.toList());

        List<Long> saleOrderIds = relationCards.stream()
                .map(FmsInvoicingApplicationRelationOrderCard::getSourceOrderId).toList();

        // todo 根据销售订单获取下游销项发票是否生成过
        List<Long> invoicedSaleOrderIds = fmsOutputInvoiceService.getOutputInvoiceBySaleOrderIds(saleOrderIds);
        List<FmsInvoicingApplicationRelationOrderCard> unInvoicedSaleOrderCards;
        List<FmsInvoicingApplicationRelationOrderCard> invoicedSaleOrderCards = new ArrayList<>();
        if (CollUtil.isNotEmpty(invoicedSaleOrderIds)) {
            // 1.没有生成则构造生成参数，生成新的销项发票
            unInvoicedSaleOrderCards = relationCards.stream().filter(item -> !invoicedSaleOrderIds.contains(item.getSourceOrderId())).toList();
            // 2.如果生成了，那么再下游销项发票中添加对应的开票明细card
            invoicedSaleOrderCards = relationCards.stream().filter(item -> invoicedSaleOrderIds.contains(item.getSourceOrderId())).toList();
        } else {
            unInvoicedSaleOrderCards = relationCards;
        }

        // 构建基本信息参数对象
        FmsOutputInvoiceNewGenerateVo baseGenerateVo = new FmsOutputInvoiceNewGenerateVo();
        baseGenerateVo.setInvoiceType(application.getInvoiceType());
        baseGenerateVo.setCustomerId(application.getCustomerId());
        baseGenerateVo.setOriginalCustomerId(application.getOriginalCustomerId());
        baseGenerateVo.setCustomerCode(application.getCustomerCode());
        baseGenerateVo.setCustomerName(application.getCustomerName());
        baseGenerateVo.setBillingName(application.getBillingName());
        baseGenerateVo.setTaxpayerNo(application.getTaxpayerNo());
        baseGenerateVo.setDepositBankName(application.getDepositBankName());
        baseGenerateVo.setDepositBankAccount(application.getDepositBankAccount());
        baseGenerateVo.setBillingAddress(application.getBillingAddress());
        baseGenerateVo.setContactPhone(application.getContactPhone());
        baseGenerateVo.setReceiveEmail(application.getReceiveEmail());
        baseGenerateVo.setReceivePhone(application.getReceivePhone());
        baseGenerateVo.setSourceOrderId(application.getApplicationId());
        baseGenerateVo.setSourceOrderCode(application.getCode());
        baseGenerateVo.setSourceOrderType(BizSourceBillTypeEnum.INVOICING_APPLICATION.getValue());
        baseGenerateVo.setSourceCreateName(application.getCreateName());

        // 查询出本校开票申请单 关联的产品信息、费用信息及开票明细
        List<FmsInvoicingApplicationCardProduct> allCardProducts = cardProductService.getProductInfosByApplicationId(applicationId);
        Map<Long, List<FmsInvoicingApplicationCardProduct>> orderCardProductMap = allCardProducts.stream().collect(Collectors.groupingBy(FmsInvoicingApplicationCardProduct::getOrderCardId));

        List<FmsInvoicingApplicationCardCost> allCardCosts = cardCostService.getCostInfosByApplicationId(applicationId);
        Map<Long, List<FmsInvoicingApplicationCardCost>> orderCardCostMap = allCardCosts.stream().collect(Collectors.groupingBy(FmsInvoicingApplicationCardCost::getOrderCardId));

        List<FmsInvoicingApplicationInvoiceCard> allInvoiceCards = invoiceCardService.getRelationCardsByApplicationId(applicationId);
        Map<Long, List<FmsInvoicingApplicationInvoiceCard>> orderCardInvoiceCardMap = allInvoiceCards.stream().collect(Collectors.groupingBy(FmsInvoicingApplicationInvoiceCard::getOrderCardId));

        List<FmsInvoicingApplicationInvoiceCardDetail> allInvoiceCardDetails = invoiceCardDetailService.getRelationCardsByApplicationId(applicationId);
        Map<Long, List<FmsInvoicingApplicationInvoiceCardDetail>> invoiceCardDetailMap = allInvoiceCardDetails.stream()
                .collect(Collectors.groupingBy(FmsInvoicingApplicationInvoiceCardDetail::getOrderCardId));

        // 需要直接生成新的销项发票
        List<FmsOutputInvoiceNewGenerateVo> newInsertGenerateVos = new ArrayList<>();
        for (FmsInvoicingApplicationRelationOrderCard relationCard : unInvoicedSaleOrderCards) {
            // 构建基本信息
            FmsOutputInvoiceNewGenerateVo generateVo = new FmsOutputInvoiceNewGenerateVo();
            BeanUtil.copyProperties(baseGenerateVo, generateVo);
            generateVo.setSaleOrderId(relationCard.getSourceOrderId());
            generateVo.setSaleOrderCode(relationCard.getSourceOrderNo());
            generateVo.setSaleOrderType(relationCard.getSourceOrderType());
            generateVo.setSaleOrderVersion(relationCard.getSourceOrderVersion());
            generateVo.setSaleSubmitDateRate(relationCard.getSourceSubmitDateRate());
            generateVo.setSaleOrderCreatorId(relationCard.getSourceCreatorId());
            generateVo.setSaleOrderCreatorName(relationCard.getSourceCreatorName());
            generateVo.setOrderAmount(relationCard.getOrderAmount());
            generateVo.setOrderCurrency(relationCard.getOrderCurrency());
            generateVo.setBaseCurrencyAmount(relationCard.getBaseCurrencyAmount());
            generateVo.setBaseCurrency(relationCard.getBaseCurrency());

            // 获取当前销售订单对应的产品、费用、开票明细信息
            List<FmsInvoicingApplicationCardProduct> cardProducts = orderCardProductMap.getOrDefault(relationCard.getId(), Collections.emptyList());
            List<FmsInvoicingApplicationCardCost> cardCosts = orderCardCostMap.getOrDefault(relationCard.getId(), Collections.emptyList());
            List<FmsInvoicingApplicationInvoiceCard> cardInvoiceCards = orderCardInvoiceCardMap.getOrDefault(relationCard.getId(), Collections.emptyList());
            List<FmsInvoicingApplicationInvoiceCardDetail> invoiceCardDetails = invoiceCardDetailMap.getOrDefault(relationCard.getId(), Collections.emptyList());

            generateVo.setCard(relationCard);
            generateVo.setSaleOrderProducts(cardProducts);
            generateVo.setSaleOrderCosts(cardCosts);
            generateVo.setSaleOrderInvoiceCards(cardInvoiceCards);
            generateVo.setSaleOrderInvoiceCardDetails(invoiceCardDetails);
            generateVo.setOrgId(application.getOrgId());

            newInsertGenerateVos.add(generateVo);
        }

        // 构建仅需要新增开票明细的实体类
        List<FmsOutputInvoiceAppendGenerateVo> appendGenerateVos = new ArrayList<>();
        if (CollUtil.isNotEmpty(invoicedSaleOrderCards)) {
            for (FmsInvoicingApplicationRelationOrderCard relationCard : invoicedSaleOrderCards) {
                FmsOutputInvoiceAppendGenerateVo appendVo = new FmsOutputInvoiceAppendGenerateVo();
                appendVo.setSaleOrderId(relationCard.getSourceOrderId());
                appendVo.setSourceOrderId(application.getApplicationId());
                appendVo.setSourceOrderCode(application.getCode());
                appendVo.setSourceOrderType(BizSourceBillTypeEnum.INVOICING_APPLICATION.getValue());
                appendVo.setOrgId(application.getOrgId());

                // 销项发票历史已生成：携带本申请单开票信息，由下游同步覆盖已存在销项发票
                appendVo.setInvoiceType(application.getInvoiceType());
                appendVo.setBillingName(application.getBillingName());
                appendVo.setTaxpayerNo(application.getTaxpayerNo());
                appendVo.setDepositBankName(application.getDepositBankName());
                appendVo.setDepositBankAccount(application.getDepositBankAccount());
                appendVo.setBillingAddress(application.getBillingAddress());
                appendVo.setContactPhone(application.getContactPhone());
                appendVo.setReceiveEmail(application.getReceiveEmail());
                appendVo.setReceivePhone(application.getReceivePhone());

                // 填充新的开票明细信息
                List<FmsInvoicingApplicationInvoiceCard> cardInvoiceCards = orderCardInvoiceCardMap.get(relationCard.getId());
                appendVo.setSaleOrderInvoiceCards(cardInvoiceCards);

                List<FmsInvoicingApplicationInvoiceCardDetail> invoiceCardDetails = invoiceCardDetailMap.get(relationCard.getId());
                appendVo.setSaleOrderInvoiceCardDetails(invoiceCardDetails);

                appendGenerateVos.add(appendVo);
            }
        }

        fmsOutputInvoiceService.generateOutputInvoiceFromInvoicingApplication(newInsertGenerateVos, appendGenerateVos);
    }

    /**
     * 设置关联订单信息
     *
     * @param records 根据开票申请获取关联订单信息
     */
    private void setOrders(List<FmsInvoicingApplicationPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> applicationIds = records.stream().map(FmsInvoicingApplicationPageRespVo::getApplicationId)
                .toList();
        List<FmsInvoicingApplicationRelationOrderCard> orders = relationOrderCardService.getFmsInvoicingOrderCardByApplication(applicationIds);

        Map<Long, List<FmsInvoicingApplicationRelationOrderCard>> orderMap =
                orders.stream().collect(Collectors.groupingBy(FmsInvoicingApplicationRelationOrderCard::getApplicationId));

        for (FmsInvoicingApplicationPageRespVo r : records) {
            List<FmsInvoicingApplicationRelationOrderCard> invoicingOrders = orderMap.get(r.getApplicationId());
            List<FmsInvoicingApplicationPageRespVo.RelationSaleOrders> relationSaleOrders = new ArrayList<>();
            if (CollUtil.isNotEmpty(invoicingOrders)) {
                for (FmsInvoicingApplicationRelationOrderCard invoicingOrder : invoicingOrders) {
                    FmsInvoicingApplicationPageRespVo.RelationSaleOrders relationSaleOrder = new FmsInvoicingApplicationPageRespVo.RelationSaleOrders();
                    relationSaleOrder.setSaleOrderId(invoicingOrder.getSourceOrderId());
                    relationSaleOrder.setSaleOrderCode(invoicingOrder.getSourceOrderNo());
                    relationSaleOrder.setSaleOrderType(invoicingOrder.getSourceOrderType());
                    relationSaleOrders.add(relationSaleOrder);
                }
            }
            r.setRelationSaleOrders(relationSaleOrders);
        }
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
        List<FmsInvoicingApplication> manages = this.list(new LambdaQueryWrapper<FmsInvoicingApplication>()
                .in(FmsInvoicingApplication::getApplicationId, ids));
        for (FmsInvoicingApplication info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getCode());
            model.setObjId(info.getApplicationId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 计算关联销售订单收款状态：0未收款 1部分收款 2已收款
     * 聚合口径：全部关联订单均已收款才算已收款(2)；全部未收款为未收款(0)；其余（混合/部分）为部分收款(1)
     *
     * @param applicationId 开票申请单id
     * @return 收款状态
     */
    private Integer getRelationOrderReceiptStatus(Long applicationId) {
        List<FmsInvoicingApplicationRelationOrderCard> cards =
                relationOrderCardService.getRelationCardsByApplicationId(applicationId);
        if (CollUtil.isEmpty(cards)) {
            return BizOrderCollectionStatusEnum.UN_COLLECTION.getValue();
        }
        int maxStatus = BizOrderCollectionStatusEnum.UN_COLLECTION.getValue();
        int minStatus = BizOrderCollectionStatusEnum.ALL_COLLECTION.getValue();
        for (FmsInvoicingApplicationRelationOrderCard card : cards) {
            Integer status = null;
            if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(card.getSourceOrderType())) {
                BizDomesticOrderBase order = domesticOrderBaseService.getById(card.getSourceOrderId());
                status = order == null ? null : order.getReceiptStatus();
            } else if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(card.getSourceOrderType())) {
                BizExportOrderBase order = exportOrderBaseService.getById(card.getSourceOrderId());
                status = order == null ? null : order.getReceiptStatus();
            }
            if (status != null) {
                maxStatus = Math.max(maxStatus, status);
                minStatus = Math.min(minStatus, status);
            }
        }
        if (maxStatus == BizOrderCollectionStatusEnum.UN_COLLECTION.getValue()) {
            // 全部未收款（含查询不到订单的情况，兜底为未收款，避免路由变量为空导致 E4209）
            return BizOrderCollectionStatusEnum.UN_COLLECTION.getValue();
        }
        if (minStatus == BizOrderCollectionStatusEnum.ALL_COLLECTION.getValue()) {
            // 全部已收款才算已收款
            return BizOrderCollectionStatusEnum.ALL_COLLECTION.getValue();
        }
        // 混合状态：部分收款
        return BizOrderCollectionStatusEnum.PART_COLLECTION.getValue();
    }

    /**
     * 获取提交参数
     *
     * @param application 提交参数
     * @return pcs 提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(FmsInvoicingApplication application) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(application.getInstanceId());
        p.setFormId(application.getApplicationId());
        p.setFormCode(application.getCode());
        p.setPreparedBy(application.getCreateBy());
        p.setPreparedName(application.getCreateName());
        p.setDeptId(application.getDeptId());
        p.setDeptName(application.getDeptName());
        p.setBillDate(application.getDocumentDate());
        p.setBillType(BizSourceBillTypeEnum.INVOICING_APPLICATION.getValue());
        p.setBizFormData(application);
        return p;
    }

    public List<BizPaymentRecordTraceVo.InvoicingApplicationTraceVo> getInvoicingApplicationTraceVoBySaleOrderId(Long orderId, Integer orderType) {
        return baseMapper.getInvoicingApplicationTraceVoBySaleOrderId(orderId, orderType);
    }

    /**
     * 获取销售订单产品及费用信息
     *
     * @param pageVo
     * @return
     */
    public BaseResult<BizSaleOrderProductAndCostRespVo> getSaleOrderProductAndCostInfo(BizSaleOrderOwnerProductAndCostReqVo pageVo) {
        BizSaleOrderProductAndCostRespVo respVo = new BizSaleOrderProductAndCostRespVo();
        // 获取产品基本信息
        List<BizSaleOrderProductAndCostRespVo.ProductRespVo> saleOrderProductInfos = bizSaleOrderService.getSaleOrderProductInfos(pageVo);
        BigDecimal saleOrderSubmitDateRate = pageVo.getSaleOrderSubmitDateRate();
        if (saleOrderSubmitDateRate != null) {
            saleOrderProductInfos.stream().forEach(item -> {
                BigDecimal pdUnitPrice = item.getPdUnitPrice();
                BigDecimal baseCurrencyPdUnitPrice = AmountUtil.multiplySevenPlaces(pdUnitPrice, saleOrderSubmitDateRate);
                item.setBaseCurrencyPdUnitPrice(baseCurrencyPdUnitPrice);
            });
        }
        respVo.setProductList(saleOrderProductInfos);

        // 获取费用信息
        List<BizCost> costList = bizCostService.getCostAllAmountListByBillId(pageVo.getSaleOrderId(), pageVo.getSaleOrderType());
        List<BizSaleOrderProductAndCostRespVo.CostRespVo> costRespVoList = new ArrayList<>();
        for (BizCost cost : costList) {
            BizSaleOrderProductAndCostRespVo.CostRespVo costRespVo = buildCostResq(cost);
            costRespVoList.add(costRespVo);
        }
        respVo.setCostList(costRespVoList);
        return BaseResult.ofSuccess(respVo);
    }

    @NotNull
    private static BizSaleOrderProductAndCostRespVo.CostRespVo buildCostResq(BizCost cost) {
        BizSaleOrderProductAndCostRespVo.CostRespVo costRespVo = new BizSaleOrderProductAndCostRespVo.CostRespVo();
        costRespVo.setCostId(cost.getCostId());
        costRespVo.setCostName(cost.getCostName());
        costRespVo.setCostEnName(cost.getCostEnName());
        costRespVo.setCostAmount(cost.getCostAmount());
        costRespVo.setCurrencyId(cost.getCurrencyId());
        costRespVo.setCurrencyName(cost.getCurrencyName());
        costRespVo.setBaseCurrencyCostAmount(cost.getBaseCurrencyCostAmount());
        return costRespVo;
    }

    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<FmsInvoicingApplicationDetailVo> detail = detail(orderId);
        FmsInvoicingApplicationDetailPrintVo detailPrintVo = new FmsInvoicingApplicationDetailPrintVo();
        if (detail.isSuccess()) {
            FmsInvoicingApplicationDetailVo detailData = detail.getData();
            FmsInvoicingApplication application = detailData.getApplication();
            if (Objects.nonNull(application)) {
                SecurityUserInfo user = SecurityUtil.getUser();
                detailPrintVo.setPrintOrgId(user.getOrgId());
                detailPrintVo.setPrintUserId(application.getCreateBy());
                detailPrintVo.setOrderFlowStatus(application.getFlowState());
                detailPrintVo.setIsEnableApproval(Boolean.TRUE);
            }

            // 基本信息
            FmsInvoicingApplicationBasePrint basePrint = new FmsInvoicingApplicationBasePrint();
            BeanUtil.copyProperties(application, basePrint);
            detailPrintVo.setBase(basePrint);

            // 开票信息
            FmsInvoicingApplicationInvoicePrint invoiceInfo = new FmsInvoicingApplicationInvoicePrint();
            BeanUtil.copyProperties(application, invoiceInfo);
            detailPrintVo.setInvoiceInfo(invoiceInfo);

            // 卡片信息
            List<FmsInvoiceApplicationSourceCardDetailVo> sourceCardList = detailData.getSourceCardList();
            if (CollUtil.isNotEmpty(sourceCardList)) {
                List<FmsInvoiceApplicationSourceCardPrintVo> cardPrintList = sourceCardList.stream()
                        .map(this::convertSourceCardToPrint)
                        .collect(Collectors.toList());
                detailPrintVo.setSourceCardList(cardPrintList);
            }

        }
        return detailPrintVo;
    }

    private FmsInvoiceApplicationSourceCardPrintVo convertSourceCardToPrint(FmsInvoiceApplicationSourceCardDetailVo detailVo) {
        FmsInvoiceApplicationSourceCardPrintVo printVo = new FmsInvoiceApplicationSourceCardPrintVo();
        printVo.setSourceOrderNo(detailVo.getSourceOrderNo());
        printVo.setSourceOrderType(detailVo.getSourceOrderType());
        printVo.setSourceCreatorName(detailVo.getSourceCreatorName());
        printVo.setOrderAmount(detailVo.getOrderAmount());
        printVo.setOrderCurrency(detailVo.getOrderCurrency());
        printVo.setBaseCurrencyAmount(detailVo.getBaseCurrencyAmount());
        printVo.setBaseCurrency(detailVo.getBaseCurrency());
        printVo.setApplyInvoiceAmount(detailVo.getApplyInvoiceAmount());
        printVo.setFeeMergeProduct(detailVo.getFeeMergeProduct());
        printVo.setAllocationRule(detailVo.getAllocationRule());

        // 产品列表
        if (CollUtil.isNotEmpty(detailVo.getProductItemList())) {
            List<FmsInvoiceApplicationSourceProductPrintVo> productPrintList = detailVo.getProductItemList().stream()
                    .map(this::convertProductToPrint)
                    .collect(Collectors.toList());
            // 明细行冗余源单据编号（销售订单号、订单本位币金额、申请开票金额），供打印模板逐行展示
            for (FmsInvoiceApplicationSourceProductPrintVo productPrintVo : productPrintList) {
                productPrintVo.setSourceOrderNo(detailVo.getSourceOrderNo());
                productPrintVo.setSourceOrderBaseAmount(toPrintAmount(detailVo.getBaseCurrencyAmount()));
                productPrintVo.setSourceOrderApplyAmount(toPrintAmount(detailVo.getApplyInvoiceAmount()));
            }
            printVo.setProducts(productPrintList);
        }

        // 费用列表
        if (CollUtil.isNotEmpty(detailVo.getSourceFeeList())) {
            List<FmsInvoiceApplicationSourceExpensePrintVo> expensePrintList = detailVo.getSourceFeeList().stream()
                    .map(this::convertExpenseToPrint)
                    .collect(Collectors.toList());
            printVo.setCosts(expensePrintList);
        }

        // 开票行列表
        if (CollUtil.isNotEmpty(detailVo.getInvoiceCardList())) {
            List<FmsInvoiceApplicationInvoiceCardPrintVo> invoiceCardPrintList = detailVo.getInvoiceCardList().stream()
                    .map(this::convertInvoiceCardToPrint)
                    .collect(Collectors.toList());
            printVo.setInvoiceCards(invoiceCardPrintList);
            // 明细行冗余源单据编号（销售订单号），供打印模板逐行展示
            for (FmsInvoiceApplicationInvoiceCardPrintVo cardPrint : invoiceCardPrintList) {
                if (CollUtil.isNotEmpty(cardPrint.getInvoiceItemDetailList())) {
                    cardPrint.getInvoiceItemDetailList().forEach(item -> {
                        item.setSourceOrderNo(detailVo.getSourceOrderNo());
                        item.setSourceOrderBaseAmount(toPrintAmount(detailVo.getBaseCurrencyAmount()));
                        item.setSourceOrderApplyAmount(toPrintAmount(detailVo.getApplyInvoiceAmount()));
                    });
                }
            }
        }
        return printVo;
    }

    /**
     * 打印金额统一保留两位小数（四舍五入），金额为空时保持为空
     */
    private BigDecimal toPrintAmount(BigDecimal amount) {
        return Objects.isNull(amount) ? null : AmountUtil.setDecimalTwoScale(amount);
    }

    /**
     * 产品明细VO → 打印VO
     */
    private FmsInvoiceApplicationSourceProductPrintVo convertProductToPrint(FmsInvoiceApplicationSourceProductDetailVo detailVo) {
        FmsInvoiceApplicationSourceProductPrintVo printVo = new FmsInvoiceApplicationSourceProductPrintVo();
        printVo.setPdCode(detailVo.getPdCode());
        printVo.setPdCnName(detailVo.getPdCnName());
        printVo.setPdEnName(detailVo.getPdEnName());
        printVo.setPdCnModel(detailVo.getPdCnModel());
        printVo.setPdEnModel(detailVo.getPdEnModel());
        printVo.setSpecsCnName(detailVo.getSpecsCnName());
        printVo.setSpecsEnName(detailVo.getSpecsEnName());
        printVo.setMeterUnitName(detailVo.getMeterUnitName());
        printVo.setMeterUnitSymbol(detailVo.getMeterUnitSymbol());
        printVo.setStandardCount(detailVo.getStandardCount());
        printVo.setGiveawayCount(detailVo.getGiveawayCount());
        printVo.setPdCount(detailVo.getPdCount());
        printVo.setPdUnitPrice(detailVo.getPdUnitPrice());
        printVo.setPdAmount(detailVo.getPdAmount());
        printVo.setPdBaseCurrencyAmount(detailVo.getPdBaseCurrencyAmount());
        return printVo;
    }

    /**
     * 费用明细VO →打印VO
     */
    private FmsInvoiceApplicationSourceExpensePrintVo convertExpenseToPrint(FmsInvoiceApplicationSourceExpenseDetailVo detailVo) {
        FmsInvoiceApplicationSourceExpensePrintVo printVo = new FmsInvoiceApplicationSourceExpensePrintVo();
        printVo.setCostName(detailVo.getCostName());
        printVo.setCostEnName(detailVo.getCostEnName());
        printVo.setCostAmount(detailVo.getCostAmount());
        printVo.setCurrencyName(detailVo.getCurrencyName());
        printVo.setCostBaseCurrencyAmount(detailVo.getCostBaseCurrencyAmount());
        return printVo;
    }

    /**
     * 开票行VO →打印VO
     */
    private FmsInvoiceApplicationInvoiceCardPrintVo convertInvoiceCardToPrint(FmsInvoiceApplicationInvoiceCardDetailVo detailVo) {
        FmsInvoiceApplicationInvoiceCardPrintVo printVo = new FmsInvoiceApplicationInvoiceCardPrintVo();
        printVo.setTotalAmount(detailVo.getTotalAmount());
        printVo.setTotalTaxAmount(detailVo.getTotalTaxAmount());
        printVo.setTotalPriceTaxAmount(detailVo.getTotalPriceTaxAmount());

        if (CollUtil.isNotEmpty(detailVo.getInvoiceItemDetailList())) {
            List<FmsInvoiceApplicationInvoiceCardItemPrintVo> itemPrintList = detailVo.getInvoiceItemDetailList().stream()
                    .map(this::convertInvoiceItemToPrint)
                    .collect(Collectors.toList());
            printVo.setInvoiceItemDetailList(itemPrintList);
        }
        return printVo;
    }

    /**
     * 开票明细行VO →打印VO
     * 注意：打印VO取 invoiceUnitPricePointTwo，不取原始invoiceUnitPrice
     */
    private FmsInvoiceApplicationInvoiceCardItemPrintVo convertInvoiceItemToPrint(FmsInvoiceApplicationInvoiceCardItemDetailVo detailVo) {
        FmsInvoiceApplicationInvoiceCardItemPrintVo printVo = new FmsInvoiceApplicationInvoiceCardItemPrintVo();
        printVo.setInvoiceItemName(detailVo.getInvoiceItemName());
        printVo.setInvoiceUnit(detailVo.getInvoiceUnit());
        printVo.setInvoiceCount(detailVo.getInvoiceCount());
        printVo.setInvoiceUnitPricePointTwo(detailVo.getInvoiceUnitPricePointTwo());
        printVo.setTaxRate(detailVo.getTaxRate());
        printVo.setTaxRateCnName(detailVo.getTaxRateCnName());
        printVo.setTaxAmount(detailVo.getTaxAmount());
        // 打印"金额（不含税）"列取不含税金额，"价税合计"列直接取明细行价税合计
        printVo.setTotalPriceTax(detailVo.getTotalAmount());
        printVo.setPriceTax(detailVo.getTotalPriceTax());
        return printVo;
    }
}
