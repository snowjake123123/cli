package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.date.DatePattern;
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
import com.huake.erp.business.dao.BizSaleQuotationSheetBaseMapper;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizSaleQuotationExpense;
import com.huake.erp.business.entity.BizSaleQuotationFinance;
import com.huake.erp.business.entity.BizSaleQuotationProduct;
import com.huake.erp.business.entity.BizSaleQuotationSheetBase;
import com.huake.erp.business.entity.pd.BizProductPackSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.enums.BizOrderDeliveryDateTypeEnum;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizSaleQuotationSheetSortFieldEnum;
import com.huake.erp.business.enums.SaleQuotationTypeEnum;
import com.huake.erp.business.enums.SalesOrderProductTypeEnum;
import com.huake.erp.business.service.inq.InqSaleInquiryRelationService;
import com.huake.erp.business.service.inq.annotation.InqAggregateWrite;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.service.printutils.HtmlToPdfUtils;
import com.huake.erp.business.util.BizSaleQuotationImportValidUtil;
import com.huake.erp.business.util.BizSaleQuotationProductImportValidUtil;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.PackageCalcUtil;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.BizCostManageVo;
import com.huake.erp.business.vo.req.BizDomesticOrderAddReqVo;
import com.huake.erp.business.vo.req.BizDomesticOrderBaseAdd;
import com.huake.erp.business.vo.req.BizDomesticOrderFinancialInfoAdd;
import com.huake.erp.business.vo.req.BizDomesticOrderProductAdd;
import com.huake.erp.business.vo.req.BizDomesticOrderTradeAdd;
import com.huake.erp.business.vo.req.BizSaleQuotationCoordinatorReqVo;
import com.huake.erp.business.vo.req.BizSaleQuotationData;
import com.huake.erp.business.vo.req.BizSaleQuotationProductData;
import com.huake.erp.business.vo.req.BizSaleQuotationSheetBaseVo;
import com.huake.erp.business.vo.req.BizSaleQuotationSheetReqVo;
import com.huake.erp.business.vo.req.BizSaleQuotationSheetVo;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.business.vo.resp.BizGenerateInquiryQuotationVo;
import com.huake.erp.business.vo.resp.BizSaleQuotationProductDetailRespVo;
import com.huake.erp.business.vo.resp.BizSaleQuotationSheetPageVo;
import com.huake.erp.business.vo.resp.BizSaleQuotationSheetRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.service.CommonCheckService;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.ExcelImportUtil;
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
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.mail.api.dto.MailAccountInfoDto;
import com.huake.erp.mail.api.enums.MailAccountTypeEnum;
import com.huake.erp.mail.api.feign.RemoteMailAccountInfoService;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.response.IResultCode;
import com.huake.erp.model.base.response.ResultCode;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.SysAuxiliary;
import com.huake.erp.model.system.entity.SysBaseData;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.enums.AttachmentTypeEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.enums.ProductTypeEnum;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.service.PdPackageService;
import com.huake.erp.product.service.PdShoppingCartService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysGeographicalCountryService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.service.PcsHiAssigneeService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.model.base.constants.FileConstants.PRODUCT_SPECIFICATION_BOOK;

/**
 * 销售报价单信息服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-09
 */
@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.SALES_QUOTATION_SHEET, dataCode = "saleQuotation")
@FileObjTypeData(objType = {FileObjTypeEnum.QUOTATION_ORDER})
public class BizSaleQuotationSheetService extends ServiceImpl<BizSaleQuotationSheetBaseMapper,
        BizSaleQuotationSheetBase> implements IBizPrintService, IFileObjService {

    private static final Long LONG_ZERO = NumberConstants.LONG_ZERO;
    @Resource
    private BizSaleQuotationSheetService sheetService;
    @Resource
    private BizSaleQuotationProductService productService;
    @Resource
    private PdPackageService pdPackageService;
    @Resource
    private BizSaleQuotationExpenseService expenseService;
    @Resource
    private BizDomesticOrderBaseService orderBaseService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private SysBaseDataService baseDataService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private CrmCustomerBaseService customerBaseService;
    @Resource
    private CrmCustomerDetailService customerDetailService;
    @Resource
    private SysContactService contactService;
    @Resource
    private SysDeptService deptService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysAuxiliaryService baseAuxiliaryService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private BizSaleQuotationSheetApproveService quotationSheetApproveService;
    @Resource
    private BizSaleQuotationImportValidUtil quotationImportValidUtil;
    @Resource
    private BizSaleQuotationProductImportValidUtil quotationProductImportValidUtil;
    @Resource
    private PdImgAlbumRelationService imgAlbumRelationService;
    @Resource
    private SysGeographicalCountryService countryService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private PcsHiAssigneeService pcsHiAssigneeService;
    @Resource
    private BizSaleQuotationFinanceService financeService;
    @Resource
    private SysUserService userService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private CommonCheckService commonCheckService;
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;
    @Resource
    private RemoteMailAccountInfoService remoteMailAccountInfoService;
    @Resource
    private CrmValueCommonService crmValueCommonService;
    @Resource
    private BizCommonService bizCommonService;
    @Resource
    private BizSaleInquirySheetService inquirySheetService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private InqSaleInquiryRelationService saleInquiryRelationService;
    @Resource
    private PdShoppingCartService pdShoppingCartService;
    @Resource
    private CustomerBaseOrderService customerBaseOrderService;

    private static void matchBaseInfo(BizSaleQuotationSheetBase sheetBase, MBaseData item) {
        if (ObjectUtil.isNotNull(sheetBase.getCurrencyId())
                && sheetBase.getCurrencyId().equals(item.getBaseDataId())) {
            // 币别
            sheetBase.setCurrencyName(item.getEnName());
        }
        if (ObjectUtil.isNotNull(sheetBase.getClearingFormId())
                && sheetBase.getClearingFormId().equals(item.getBaseDataId())) {
            // 结算方式
            sheetBase.setClearingFormName(item.getCnName());
        }
    }

    private static void setProductInfo(BizSaleQuotationProduct product, Iterator<PdInfoSpu> pdInfo,
                                       Map<Long, BigDecimal> taxMap, BizSaleQuotationSheetBase sheetBase) {
        PdInfoSpu pd = pdInfo.next();
        if (product.getPdId().equals(pd.getPdId())) {
            product.setPdCnName(pd.getPdCnName());
            product.setPdEnName(pd.getPdEnName());
            product.setPdCnModel(pd.getPdCnModel());
            product.setPdEnModel(pd.getPdEnModel());
            product.setCurrencyId(sheetBase.getCurrencyId());
            product.setCurrencyName(sheetBase.getCurrencyName());
            //税率
            if (ObjectUtil.isNotNull(taxMap.get(pd.getPdId()))) {
                product.setValueAddedTax(taxMap.get(pd.getPdId()));
            }
            //本位币金额计算
            BigDecimal baseCurrencyProductAmount = CurrencyRateConvertUtil
                    .convert(sheetBase.getCurrencyName(), product.getOrderPrice());
            product.setBaseCurrencyProductAmount(baseCurrencyProductAmount);
            //销售报价单没有是否含税，不填写税额

            pdInfo.remove();
        }
    }

    /**
     * 新增销售报价单信息
     *
     * @param quotationSheetVo 销售报价单信息对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(adoptions = "#p0.inquiryQuotationVos", billType = BizSourceBillTypeEnum.SALES_QUOTATION_SHEET)
    public BaseResult<Long> save(BizSaleQuotationSheetVo quotationSheetVo) {
        ErrorCodeModel errorCodeModel = checkData(quotationSheetVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        Long id = IdWorker.getId();
        SecurityUserInfo user = SecurityUtil.getUser();
        // 组装报价单基本信息
        BizSaleQuotationSheetBase sheetBase = new BizSaleQuotationSheetBase();
        // 报价单基本信息
        BizSaleQuotationSheetBaseVo quotationBaseInfoVo = quotationSheetVo.getQuotationSheetBaseVo();
        handlerCustomerData(quotationBaseInfoVo);
        // 组装报价单基本信息
        BeanUtils.copyProperties(quotationBaseInfoVo, sheetBase);
        // 手动设置 contactId，确保值被正确复制
        sheetBase.setContactId(quotationBaseInfoVo.getContactId());
        sheetBase.setQuotationId(id);
        sheetBase.setOrgId(user.getOrgId());
        if (sheetBase.getQuotationDeptId() == null) {
            sheetBase.setQuotationDeptId(0L);
        }
        if (ObjectUtil.isNotEmpty(sheetBase.getTotalOrderAmount())) {
            try {
                sheetBase.setTotalOrderAmountInWords(Convert.digitToChinese(sheetBase.getTotalOrderAmount()));
            } catch (Exception e) {
                log.warn("销售报价单总金额转大写金额过大", e);
            }
        }
        // 设置审批状态
        if (Objects.isNull(sheetBase.getFlowState())) {
            sheetBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.SALES_QUOTATION_SHEET, BizSourceBillTypeEnum.SALES_QUOTATION_SHEET,
                sheetBase.getQuotationId(), sheetBase.getSheetCode(), user.getOrgId(), user.getTenantId());
        sheetBase.setSheetCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        // 本位币
        sheetBase.setBaseCurrencyAmount(CurrencyRateConvertUtil.convert(sheetBase.getCurrencyName(), sheetBase.getTotalOrderAmount()));
        // 获取客户国家信息
        getCustomerCountry(sheetBase);
        // 处理产品信息 费用信息并 set 报价单基本信息中的费用字段
        pdInfoAndExpensesInfoHandle(id, quotationSheetVo, sheetBase);
        // 校验订单金额不能小于0
        if (sheetBase.getTotalOrderAmount() != null && sheetBase.getTotalOrderAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_ORDER_AMOUNT_CANNOT_BE_NEGATIVE);
        }
        // 保存报价单财务信息
        financeService.insert(id, quotationSheetVo.getFinance());
        // 持久化报价单基本信息
        sheetService.save(sheetBase);
        // 附件
        fileInfoHandle(id, quotationSheetVo);
        // 订单溯源
        orderTraceService.insert(BizSourceBillTypeEnum.SALES_QUOTATION_SHEET,
                sheetBase.getQuotationId(), sheetBase.getSheetCode(), sheetBase.getSourceOrderId());
        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(id, sheetBase.getSheetCode(), quotationSheetVo.getWmsOrderRemark());
        // 如果是销售询价单生成的报价单，则修改销售询价单状态未已完成
        if (ObjectUtil.isNotNull(sheetBase.getSourceOrderId())) {
            inquirySheetService.quotationInsertChangeInquiryCompleted(sheetBase.getSourceOrderId());
        }
        // 销售询价单生成销售报价单回调
        callbackInqSaleInquiry(quotationSheetVo, id);
        //清空产品清单
        pdShoppingCartService.clearCart();
        return BaseResult.ofSuccess(id);
    }

    private void callbackInqSaleInquiry(BizSaleQuotationSheetVo quotationSheetVo, Long id) {
        List<BizGenerateInquiryQuotationVo> inquiryQuotationVos = quotationSheetVo.getInquiryQuotationVos();
        if (CollUtil.isEmpty(inquiryQuotationVos)) {
            log.warn("销售报价单生成销售询价单回调，报价单产品信息为空 id {}", id);
            return;
        }
        // 全批引用一次验证和落库，不能只取第一张询价单的归属。
        saleInquiryRelationService.addFromQuotations(inquiryQuotationVos, BizSourceBillTypeEnum.SALES_QUOTATION_SHEET, id);
    }

    /**
     * 删除报价单（逻辑删除，可批量）
     *
     * @param ids 报价单id集合
     * @return 是否成功
     */
    @OperationPermissionCheck(objClass = BizSaleQuotationSheetBase.class, ids = "#ids")
    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(bills = "#p0", billType = BizSourceBillTypeEnum.SALES_QUOTATION_SHEET)
    public BaseResult<Boolean> remove(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        // 校验所选单据是否都是未提交审核
        Long sheetCount = baseMapper.selectCount(new LambdaQueryWrapper<BizSaleQuotationSheetBase>()
                .eq(BizSaleQuotationSheetBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .in(BizSaleQuotationSheetBase::getQuotationId, ids));
        if (sheetCount != ids.size()) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_DELETE);
        }
        // 逻辑删除单据
        baseMapper.deleteByIds(ids);
        // 删除财务信息
        financeService.delFinancialInfoWithOrderIds(ids);
        // 同步删除单据响应附件关联关系
        sysFileService.deleteFileByObjIds(ids);
        // 删除溯源记录
        orderTraceService.delete(ids);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(ids, BizSourceBillTypeEnum.SALES_QUOTATION_SHEET.getValue());
        // 删除销售询价单关联
        saleInquiryRelationService.deleteByBillIdAndBillType(ids, BizSourceBillTypeEnum.SALES_QUOTATION_SHEET);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改报价单信息
     *
     * @param id               报价单id
     * @param quotationSheetVo 修改参数对象
     * @return 是否成功
     */
    @OperationPermissionCheck(objClass = BizSaleQuotationSheetBase.class, ids = "#id")
    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(bills = "#p0", adoptions = "#p1.inquiryQuotationVos", billType = BizSourceBillTypeEnum.SALES_QUOTATION_SHEET)
    public BaseResult<Long> edit(Long id, BizSaleQuotationSheetVo quotationSheetVo) {
        ErrorCodeModel errorCodeModel = checkData(quotationSheetVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        BizSaleQuotationSheetBase sheetBase = baseMapper.selectById(id);
        BizSaleQuotationSheetBaseVo sheetBaseVo = quotationSheetVo.getQuotationSheetBaseVo();
        // 客户数据更新
        handlerCustomerData(sheetBaseVo);
        // 合法性校验
        editValidityCheck(id, sheetBase, sheetBaseVo);
        // 校验报价有效期，如果是待审核的单据，报价有效期不能为空且报价有效期不能小于当天时间
        if (PcsFlowStateEnum.PENDING.getCode().equals(sheetBase.getFlowState())) {
            checkQuotationValidity(sheetBaseVo.getQuotationValidity());
        }
        BeanUtils.copyProperties(sheetBaseVo, sheetBase);
        sheetBase.setTotalOrderAmountInWords(Convert.digitToChinese(sheetBase.getTotalOrderAmount()));
        if (sheetBase.getQuotationDeptId() == null) {
            sheetBase.setQuotationDeptId(0L);
        }
        // 获取客户国家信息
        getCustomerCountry(sheetBase);
        // 处理产品信息 费用信息并 set 报价单基本信息中的费用字段
        editPdInfoAndExpensesInfoHandle(id, quotationSheetVo, sheetBase);
        // 处理报价单的财务信息
        financeService.edit(id, quotationSheetVo.getFinance());
        // 审核驳回订单状态变更为未提交
        if (PcsFlowStateEnum.REJECTED.getCode().equals(sheetBase.getFlowState())) {
            sheetBase.setSheetStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
            processOperation.disable(id);
        }
        // 附件处理
        fileInfoHandle(id, quotationSheetVo);
        // 校验订单金额不能小于0
        if (sheetBase.getTotalOrderAmount() != null && sheetBase.getTotalOrderAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_ORDER_AMOUNT_CANNOT_BE_NEGATIVE);
        }
        // 更新报价单基础信息
        if (Objects.isNull(sheetBaseVo.getCooperationBy())) {
            sheetBase.setCooperationBy(CommonConstants.ZERO_LONG);
        }
        baseMapper.updateById(sheetBase);
        return BaseResult.ofSuccess(id);
    }


    private void fileInfoHandle(Long id, BizSaleQuotationSheetVo quotationSheetVo) {
        sysFileService.updateFileRelated(quotationSheetVo.getFileReq(), id);
    }

    /**
     * 分页查询报价单列表
     *
     * @param sheetReqVo 条件参数对象
     * @return 报价单列表
     */
    public BaseResult<Page<BizSaleQuotationSheetPageVo>> findList(BizSaleQuotationSheetReqVo sheetReqVo) {
        Page<BizSaleQuotationSheetPageVo> page = new Page<>(sheetReqVo.getPageNum(), sheetReqVo.getPageSize());
        if (ObjectUtil.isNotNull(sheetReqVo.getEndTime())) {
            sheetReqVo.setEndTime(DateUtil.endOfDay(sheetReqVo.getEndTime()));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        sheetReqVo.setOrgId(user.getOrgId());
        sheetReqVo.setUserId(user.getUserId());
        if (Objects.nonNull(sheetReqVo.getSortField())) {
            String sortField = BizSaleQuotationSheetSortFieldEnum.getCode(sheetReqVo.getSortField());
            sheetReqVo.setSortFieldStr(sortField);
        }
        Page<BizSaleQuotationSheetPageVo> iPage = baseMapper.findList(page, sheetReqVo);
        List<BizSaleQuotationSheetPageVo> records = iPage.getRecords();
        List<Long> creatorIds = records.stream().map(BizSaleQuotationSheetPageVo::getCreateBy).toList();
        Map<Long, String> userMap = userQueryService.getUserIdNameMapByUserIds(creatorIds);
        Locale locale = UserLocaleContextHolder.getLocale();
        String createName = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale);
        userMap.put(CommonConstants.SYSTEM_BY, createName);
        records.forEach(i -> {
            if (Objects.nonNull(i.getCreateBy())) {
                if (userMap.containsKey(i.getCreateBy())) {
                    i.setCreateName(userMap.get(i.getCreateBy()));
                }
            }
        });
        // 设置客户分管人信息
        crmValueCommonService.setChargeUserName(records.stream().filter(r -> Objects.nonNull(r.getCustomerId())).toList(),
                BizSaleQuotationSheetPageVo::getCustomerId, BizSaleQuotationSheetPageVo::setCustomerManager);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 根据id获取报价单详情
     *
     * @param id 报价单id
     * @return 报价单详情
     */
    public BaseResult<BizSaleQuotationSheetRespVo> findById(Long id) {
        // 获取报价单基本信息
        BizSaleQuotationSheetBase sheetBase = baseMapper.selectById(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (ObjectUtil.isNull(sheetBase) || !Objects.equals(sheetBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        // 获取报价单附件信息
        List<BizFileResp> fullFileByObjId = fileRelatedSearchService.getFullFileByObjId(id);
        if (Objects.nonNull(sheetBase.getCooperationBy())) {
            SysUser cooperation = userQueryService.getUserById(sheetBase.getCooperationBy());
            if (Objects.nonNull(cooperation)) {
                sheetBase.setCooperationName(cooperation.getRealName());
            }
        }
        if (Objects.nonNull(sheetBase.getCreateBy())) {
            SysUser creator = userQueryService.getUserById(sheetBase.getCreateBy());
            if (Objects.nonNull(creator)) {
                sheetBase.setCreateName(creator.getRealName());
            }
        }
        // 构建响应对象
        BizSaleQuotationSheetRespVo sheetRespVo = new BizSaleQuotationSheetRespVo();
        sheetRespVo.setQuotationSheetBase(sheetBase);
        List<BizSaleQuotationProduct> quotationProducts = productService.getByQuotationIds(Collections.singletonList(id));
        //遍历quotationProducts，把currencyName赋值为sheetBase的currencyName
        quotationProducts.forEach(quotationProduct -> {
            quotationProduct.setCurrencyName(sheetBase.getCurrencyName());
            quotationProduct.setCurrencyId(sheetBase.getCurrencyId());
        });
        if (CollUtil.isNotEmpty(quotationProducts)) {
            List<BizSaleQuotationProductDetailRespVo> productDetailRespVOs = BeanUtil.copyToList(quotationProducts, BizSaleQuotationProductDetailRespVo.class);
            List<Long> pdIds = productDetailRespVOs.stream().map(BizSaleQuotationProduct::getPdId).toList();
            Map<Long, String> pdMainImgPathMap = imgAlbumRelationService.selectPdMainImgPathMap(pdIds);

            List<Long> packageSnapshotIds = productDetailRespVOs.stream().map(BizSaleQuotationProduct::getPackageSnapshotId).filter(Objects::nonNull).toList();
            List<BizProductPackSnapshot> packageSnapshots = productService.listPackageSnapshotByPackageSnapshotIds(packageSnapshotIds);
            List<PdPackage> packages = pdPackageService.getPackageBYPdPackageIds(packageSnapshots
                    .stream().map(BizProductPackSnapshot::getPdPackageId).toList());
            Map<Long, BizProductPackSnapshot> collect = packageSnapshots.stream()
                    .collect(Collectors.toMap(BizProductPackSnapshot::getPdPackageSnapshotId, Function.identity(), (k1, k2) -> k1));
            Map<Long, PdPackage> packageMap = packages.stream().collect(Collectors.toMap(PdPackage::getPackageId, Function.identity(), (k1, k2) -> k1));
            productDetailRespVOs.forEach(i -> {
                i.setPdMainPath(pdMainImgPathMap.get(i.getPdId()));
                if (collect.containsKey(i.getPackageSnapshotId())) {
                    BizProductPackSnapshot bizProductPackSnapshot = collect.get(i.getPackageSnapshotId());
                    BeanUtils.copyProperties(bizProductPackSnapshot, i);
                    if (packageMap.containsKey(bizProductPackSnapshot.getPdPackageId())) {
                        PdPackage pdPackage = packageMap.get(bizProductPackSnapshot.getPdPackageId());
                        i.setPackageEnModes(pdPackage.getPackageEnModes());
                    }
                }
            });
            productDetailRespVOs.sort(Comparator.comparing(BizSaleQuotationProductDetailRespVo::getLineNum));
            sheetRespVo.setQuotationProducts(productDetailRespVOs);
        }
        sheetRespVo.setQuotationExpenses(expenseService.getByQuotationIds(Collections.singletonList(id)));
        sheetRespVo.setFinance(financeService.getFinanceByOrderId(id));
        sheetRespVo.setQuotationAttachments(fullFileByObjId);
        return BaseResult.ofSuccess(sheetRespVo);
    }

    /**
     * 批量操作（作废）
     *
     * @param ids 报价单ids
     * @return 是否成功
     */
    @OperationPermissionCheck(objClass = BizSaleQuotationSheetBase.class, ids = "#ids")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> cancellation(List<Long> ids) {
        List<BizSaleQuotationSheetBase> sheetBases = baseMapper.selectByIds(ids);
        List<Integer> sheetStatus = sheetBases.stream()
                .map(BizSaleQuotationSheetBase::getSheetStatus).toList();
        for (Integer state : sheetStatus) {
            if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(state)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_CANCELLATION);
            }
        }
        baseMapper.cancellation(ids);
        return BaseResult.ofSuccess();
    }

    /**
     * 批量操作（取消作废）
     *
     * @param ids 报价单ids
     * @return 是否成功
     */
    @OperationPermissionCheck(objClass = BizSaleQuotationSheetBase.class, ids = "#ids")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> regain(List<Long> ids) {
        List<BizSaleQuotationSheetBase> sheetBases = baseMapper.selectByIds(ids);
        List<Integer> sheetStatus = sheetBases.stream()
                .map(BizSaleQuotationSheetBase::getSheetStatus).toList();
        for (Integer state : sheetStatus) {
            if (!BizOrderStatusEnum.CANCELLED.getValue().equals(state)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_REGAIN);
            }
        }
        baseMapper.regain(ids);
        return BaseResult.ofSuccess();
    }

    /**
     * 根据报价单id的集合获取报价单基本信息
     *
     * @param ids 报价单id集合
     * @return 报价单基本信息集合
     */
    public BaseResult<List<BizSaleQuotationSheetBase>> findByIds(List<Long> ids) {
        List<BizSaleQuotationSheetBase> quotationSheetBaseList = baseMapper.selectByIds(ids);
        return BaseResult.ofSuccess(quotationSheetBaseList);
    }

    /**
     * 校验报价单是否允许生成销售订单。
     *
     * @param quotationId 报价单id
     */
    public void checkCanGenerateSaleOrder(Long quotationId) {
        checkCanGenerateSaleOrder(baseMapper.selectById(quotationId));
    }

    /**
     * 判断已完成报价单是否可以继续生成销售订单。
     *
     * @param quotationId 报价单id
     * @return true：报价单为已完成且不存在非作废关联销售订单，可以继续生成；
     * false：报价单不是已完成状态，或存在非作废关联销售订单
     */
    public boolean canGenerateSaleOrder(Long quotationId) {
        BizSaleQuotationSheetBase sheetBase = baseMapper.selectById(quotationId);
        if (Objects.isNull(sheetBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        return Objects.equals(sheetBase.getSheetStatus(), BizOrderStatusEnum.COMPLETED.getValue())
                && isSaleOrderGenerationAllowed(sheetBase);
    }

    /**
     * 锁定报价单后校验，防止并发生成销售订单。
     *
     * @param quotationId 报价单id
     */
    public void checkCanGenerateSaleOrderForSave(Long quotationId) {
        checkCanGenerateSaleOrder(baseMapper.findByIdForUpdate(quotationId));
    }

    private void checkCanGenerateSaleOrder(BizSaleQuotationSheetBase sheetBase) {
        if (Objects.isNull(sheetBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        if (!isSaleOrderGenerationAllowed(sheetBase)) {
            throw new ServiceException(BusinessCenterErrorCode.QUOTATION_HAS_NON_CANCELLED_SALE_ORDER);
        }
    }

    private boolean isSaleOrderGenerationAllowed(BizSaleQuotationSheetBase sheetBase) {
        // 未完成/执行中的报价单沿用原有首次生成规则；已完成报价单仅允许在无非作废订单时再次生成。
        return !Objects.equals(sheetBase.getSheetStatus(), BizOrderStatusEnum.COMPLETED.getValue())
                || !baseMapper.existsNonCancelledSaleOrder(sheetBase.getQuotationId());
    }

    /**
     * 生成内销订单
     *
     * @param id 报价单id列表
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> generateDomesticOrder(Long id) {
        BizSaleQuotationSheetBase sheetBase = baseMapper.selectById(id);
        //非空校验
        if (Objects.isNull(sheetBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        checkCanGenerateSaleOrder(id);
        if (!Objects.equals(SaleQuotationTypeEnum.DOMESTIC.getVal(), sheetBase.getQuotationType())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_CANNOT_GENERATE_DOMESTIC_ORDER);
        }
        // 产品是否在售
        List<String> pdCodes = productService.getBaseMapper().listProductOnSaleByQuotationIds(Lists.newArrayList(id));
        if (CollUtil.isNotEmpty(pdCodes)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_PRODUCT_NOT_FOR_SALE, pdCodes);
        }

        BizDomesticOrderAddReqVo bizDomesticOrderAddReqVo = getBizDomesticOrderAddReqVo(id, sheetBase);

        BaseResult<Long> insertResult = orderBaseService.add(bizDomesticOrderAddReqVo, id);
        update(new LambdaUpdateWrapper<BizSaleQuotationSheetBase>()
                .set(BizSaleQuotationSheetBase::getSheetStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .eq(BizSaleQuotationSheetBase::getQuotationId, id));
        return BaseResult.ofSuccess(insertResult.getData());
    }

    @NotNull
    private BizDomesticOrderAddReqVo getBizDomesticOrderAddReqVo(Long id,
                                                                 BizSaleQuotationSheetBase sheetBase) {
        // 获取报价单关联产品信息
        List<BizSaleQuotationProduct> quotationProducts = productService.getByQuotationIds(Lists.newArrayList(id));
        Long unused = getUnusedCount(quotationProducts);
        if (LONG_ZERO < unused) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_CONTAINS_UNUSED_PRODUCT);
        }
        // 获取报价单相关费用信息
        List<BizSaleQuotationExpense> quotationExpenses = expenseService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizSaleQuotationExpense>()
                        .in(BizSaleQuotationExpense::getQuotationId, id));
        BizDomesticOrderAddReqVo bizDomesticOrderAddReqVo = new BizDomesticOrderAddReqVo();
        //获取包含赠品单的产品数量
        long count = quotationProducts.stream().filter(item -> ObjectUtil.isNotNull(item.getGiveawayCount())).count();

        //构建基础信息
        sheetService.buildDomesticBaseInfo(sheetBase, bizDomesticOrderAddReqVo, count);
        //构建产品信息列表
        buildProducts(sheetBase, quotationProducts, bizDomesticOrderAddReqVo);
        //构建费用信息列表
        buildCosts(quotationExpenses, bizDomesticOrderAddReqVo);
        // 构建财务信息
        buildFinancialInfo(id, bizDomesticOrderAddReqVo);
        BizDomesticOrderTradeAdd tradeAdd = new BizDomesticOrderTradeAdd();
        tradeAdd.setDeliveryDate(sheetBase.getDeliveryDate());
        tradeAdd.setDeliveryDateType(BizOrderDeliveryDateTypeEnum.SPECIFY_DATE.getValue());
        bizDomesticOrderAddReqVo.setOrderTrade(tradeAdd);
        bizDomesticOrderAddReqVo.setIsTemp(Boolean.TRUE);
        // 获取报价单附件信息
        List<BizFileResp> fullFileByObjId = fileRelatedSearchService.queryFileRespByObj(Lists.newArrayList(id), FileObjTypeEnum.QUOTATION_ORDER.getObjType());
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
            bizDomesticOrderAddReqVo.setFileReq(bizFileReq);
        }
        return bizDomesticOrderAddReqVo;
    }

    /**
     * 获取不在售状态的产品数量
     *
     * @param quotationProducts 报价单关联产品信息
     * @return 不在售的产品数量
     */
    public Long getUnusedCount(List<BizSaleQuotationProduct> quotationProducts) {
        List<Long> pdIds = quotationProducts.stream().map(BizSaleQuotationProduct::getPdId).toList();
        Long count = LONG_ZERO;
        if (CollUtil.isNotEmpty(pdIds)) {
            count = pdInfoSpuService.getBaseMapper().selectCount(new LambdaQueryWrapper<PdInfoSpu>()
                    .ne(PdInfoSpu::getPdType, ProductTypeEnum.ON_SALE.getType())
                    .in(PdInfoSpu::getPdId, pdIds));
        }
        return count;
    }


    private void buildCosts(List<BizSaleQuotationExpense> quotationExpenses,
                            BizDomesticOrderAddReqVo bizDomesticOrderAddReqVo) {
        if (CollUtil.isNotEmpty(quotationExpenses)) {

            List<Long> expenseIdList = quotationExpenses.stream().map(BizSaleQuotationExpense::getExpenseId).distinct().toList();
            List<SysAuxiliary> expense = baseAuxiliaryService.selectListByIds(expenseIdList);
            Map<Long, String> expenseMap = expense.stream()
                    .filter(s -> CharSequenceUtil.isNotBlank(s.getEnName()))
                    .collect(Collectors.toMap(SysAuxiliary::getId, SysAuxiliary::getEnName));

            List<BizCost> addCosts = Lists.newArrayList();
            for (BizSaleQuotationExpense e : quotationExpenses) {
                BizCost cost = getCost(e, expenseMap);
                addCosts.add(cost);
            }
            BizCostManageVo result = new BizCostManageVo();
            result.setBillType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
            result.setAddCosts(addCosts);
            bizDomesticOrderAddReqVo.setOrderCosts(result);
        } else {
            bizDomesticOrderAddReqVo.setOrderCosts(null);
        }
    }

    /**
     * 构建财务信息
     *
     * @param id                       报价单主键集合
     * @param bizDomesticOrderAddReqVo 内销订单添加请求
     */
    private void buildFinancialInfo(Long id, BizDomesticOrderAddReqVo bizDomesticOrderAddReqVo) {
        if (Objects.isNull(id) || Objects.isNull(bizDomesticOrderAddReqVo)) {
            return;
        }
        List<BizSaleQuotationFinance> financeList = financeService.getFinanceByExportOrdIdList(Lists.newArrayList(id));
        if (CollUtil.isEmpty(financeList)) {
            return;
        }

        BizDomesticOrderFinancialInfoAdd financialInfoAdd = new BizDomesticOrderFinancialInfoAdd();
        BizSaleQuotationFinance bizSaleQuotationFinance = financeList.get(0);
        BeanUtil.copyProperties(bizSaleQuotationFinance, financialInfoAdd);
        financialInfoAdd.setIsTax(bizSaleQuotationFinance.getTax());
        bizDomesticOrderAddReqVo.setFinancialInfo(financialInfoAdd);
    }

    /**
     * 获取费用信息
     *
     * @param e          报价单费用信息
     * @param expenseMap
     * @return 费用信息对象
     */
    @NotNull
    private BizCost getCost(BizSaleQuotationExpense e, Map<Long, String> expenseMap) {
        BizCost cost = new BizCost();
        cost.setBillType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        cost.setCostName(e.getExpenseName());
        cost.setCostEnName(expenseMap.get(e.getExpenseId()));
        cost.setCostId(e.getExpenseId());
        cost.setPaymentMethodId(e.getPaymentId());
        cost.setPaymentMethodName(e.getPaymentName());
        cost.setCurrencyName(e.getCurrency());
        cost.setCollectionUnit(e.getPayee());
        cost.setCostAmount(e.getAmount());
        cost.setRemarks(e.getRemark());
        return cost;
    }

    private void buildProducts(BizSaleQuotationSheetBase sheetBase,
                               List<BizSaleQuotationProduct> quotationProducts,
                               BizDomesticOrderAddReqVo bizDomesticOrderAddReqVo) {
        //插入产品供货商类别
        if (CollUtil.isEmpty(quotationProducts)) {
            return;
        }
        List<BizDomesticOrderProductAdd> list = new ArrayList<>(quotationProducts.size());
        for (BizSaleQuotationProduct quotationProduct : quotationProducts) {
            BizDomesticOrderProductAdd orderProductAdd = new BizDomesticOrderProductAdd();
            orderProductAdd.setSpuSnapshotId(quotationProduct.getSpuSnapshotId());
            orderProductAdd.setUnitPrice(quotationProduct.getUnitPrice());
            orderProductAdd.setCount(quotationProduct.getPdNum());
            orderProductAdd.setRemark(quotationProduct.getRemark());
            orderProductAdd.setQuotationId(quotationProduct.getQuotationId());
            orderProductAdd.setGiveawayCount(quotationProduct.getGiveawayCount());
            orderProductAdd.setQuotationCode(sheetBase.getSheetCode());
            orderProductAdd.setOrderAmount(quotationProduct.getOrderPrice());
            orderProductAdd.setProductType(SalesOrderProductTypeEnum.STANDARD.getCode());
            orderProductAdd.setHistorySpuSnapshotId(quotationProduct.getHistorySpuSnapshotId());
            orderProductAdd.setPdPackageId(quotationProduct.getPdPackageId());
            orderProductAdd.setPackageNetWeight(quotationProduct.getPackageNetWeight());
            orderProductAdd.setPackageGrossWeight(quotationProduct.getPackageGrossWeight());
            orderProductAdd.setPackageSnapshotId(quotationProduct.getPackageSnapshotId());
            list.add(orderProductAdd);
        }
        bizDomesticOrderAddReqVo.setOrderProducts(list);
    }

    public void buildDomesticBaseInfo(BizSaleQuotationSheetBase quotationSheetBase,
                                      BizDomesticOrderAddReqVo bizDomesticOrderAddReqVo, Long count) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        BizDomesticOrderBaseAdd bizDomesticOrderBaseAdd = new BizDomesticOrderBaseAdd();
        bizDomesticOrderBaseAdd.setOrderDate(new Date());
        bizDomesticOrderBaseAdd.setSource(BizOrderSourceEnum.GENERATE.getValue());
        bizDomesticOrderBaseAdd.setCustomerId(quotationSheetBase.getCustomerId());
        bizDomesticOrderBaseAdd.setCustomerName(quotationSheetBase.getCustomerName());
        bizDomesticOrderBaseAdd.setCustomerCode(quotationSheetBase.getCustomerCode());
        bizDomesticOrderBaseAdd.setSaleDepartmentId(quotationSheetBase.getQuotationDeptId());
        bizDomesticOrderBaseAdd.setSaleDepartment(quotationSheetBase.getQuotationDeptName());
        CrmCustomerDetail crmDetail = customerDetailService
                .getCustomerDetailByCustomerId(quotationSheetBase.getCustomerId());
        if (ObjectUtil.isNotNull(crmDetail) && ObjectUtil.isNotNull(crmDetail.getCityName())) {
            bizDomesticOrderBaseAdd.setCustomerCity(crmDetail.getCityName());
        }
        if (count > 0) {
            bizDomesticOrderBaseAdd.setSaleType(4);
        }
        bizDomesticOrderBaseAdd.setCustomerUserId(quotationSheetBase.getContactId());
        bizDomesticOrderBaseAdd.setCustomerUser(quotationSheetBase.getContactName());
        bizDomesticOrderBaseAdd.setCustomerNumber(quotationSheetBase.getContactNum());
        bizDomesticOrderBaseAdd.setCurrencyTypeId(quotationSheetBase.getCurrencyId());
        bizDomesticOrderBaseAdd.setCurrencyType(quotationSheetBase.getCurrencyName());

        bizDomesticOrderBaseAdd.setCreateBy(user.getUserId());
        bizDomesticOrderBaseAdd.setPreparedBy(user.getUserId());
        bizDomesticOrderBaseAdd.setPreparedName(user.getRealName());
        bizDomesticOrderBaseAdd.setSaleCompany(quotationSheetBase.getQuotationUnit());
        bizDomesticOrderBaseAdd.setValidityPeriod(DateUtil.offsetDay(new Date(), 30));
        bizDomesticOrderBaseAdd.setSourceOrderId(quotationSheetBase.getQuotationId());
        bizDomesticOrderBaseAdd.setSourceOrderCode(quotationSheetBase.getSheetCode());
        bizDomesticOrderBaseAdd.setShippingTypeId(quotationSheetBase.getShippingTypeId());
        bizDomesticOrderBaseAdd.setShippingTypeName(quotationSheetBase.getShippingTypeName());
        // 报价单生成内销订单传递总金额
        bizDomesticOrderBaseAdd.setTotalOrderAmount(quotationSheetBase.getTotalOrderAmount());
        bizDomesticOrderBaseAdd.setTotalProductAmount(quotationSheetBase.getTotalProductAmount());
        bizDomesticOrderBaseAdd.setTotalExpensesAmount(quotationSheetBase.getTotalExpensesAmount());
        bizDomesticOrderAddReqVo.setOrderBase(bizDomesticOrderBaseAdd);
    }

    /**
     * 审核
     *
     * @param id 报价单id
     * @return 是否成功
     */
    @OperationPermissionCheck(objClass = BizSaleQuotationSheetBase.class, ids = "#id")
    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(bills = "#p0", adoptions = "#p1.inquiryQuotationVos", billType = BizSourceBillTypeEnum.SALES_QUOTATION_SHEET)
    public BaseResult<? extends Object> approval(Long id, BizSaleQuotationSheetVo quotationSheetVo) {
        BizSaleQuotationSheetBaseVo sheetBaseVo = quotationSheetVo.getQuotationSheetBaseVo();

        // 未开启审批不允许发起
        if (Objects.isNull(sheetBaseVo.getInstanceId()) || LONG_ZERO.equals(sheetBaseVo.getInstanceId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_APPROVE_DISABLE);
        }
        // 校验产品是否下架
        BaseResult<IResultCode> baseErrorCodeBaseResult = checkProductStatus(quotationSheetVo);
        if (!baseErrorCodeBaseResult.isSuccess()) {
            return baseErrorCodeBaseResult;
        }

        // 校验客户私海权限
        IResultCode resultCode = checkCustomerPermission(id, quotationSheetVo);
        if (Objects.nonNull(resultCode)) {
            return BaseResult.ofFail(resultCode);
        }

        // 校验报价有效期，报价有效期过的订单不允许提交审核
        checkQuotationValidity(sheetBaseVo.getQuotationValidity());

        // 处理新记录或现有记录
        id = handleNewOrExistingRecord(id, quotationSheetVo);

        // 启动审批流程
        startApprovalProcess(id, sheetBaseVo);

        return BaseResult.ofSuccess();
    }

    /**
     * 提交
     *
     * @param id 报价单id
     * @return 是否成功
     */
    @OperationPermissionCheck(objClass = BizSaleQuotationSheetBase.class, ids = "#id")
    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(bills = "#p0", adoptions = "#p1.inquiryQuotationVos", billType = BizSourceBillTypeEnum.SALES_QUOTATION_SHEET)
    public BaseResult<? extends Object> submit(Long id, BizSaleQuotationSheetVo quotationSheetVo) {

        // 校验产品是否下架
        BaseResult<IResultCode> baseErrorCodeBaseResult = checkProductStatus(quotationSheetVo);
        if (!baseErrorCodeBaseResult.isSuccess()) {
            return baseErrorCodeBaseResult;
        }

        // 校验客户私海权限
        IResultCode resultCode = checkCustomerPermission(id, quotationSheetVo);
        if (Objects.nonNull(resultCode)) {
            return BaseResult.ofFail(resultCode);
        }

        BizSaleQuotationSheetBaseVo quotationSheetBaseVo = quotationSheetVo.getQuotationSheetBaseVo();
        quotationSheetBaseVo.setSubmitDate(new Date());
        if (BizCommonCheckUtils.isNewOrder(id)) {
            if (Objects.nonNull(quotationSheetVo.getQuotationSheetBaseVo().getInstanceId())
                    && !LONG_ZERO.equals(quotationSheetVo.getQuotationSheetBaseVo().getInstanceId())) {
                // 开启了审批且未审批通过就提交（用于前端没有限制住）
                throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_APPROVED_PASS_CANNOT_SUBMIT);
            }
            // 新增并提交
            BaseResult<Long> save = save(quotationSheetVo);
            if (!save.isSuccess()) {
                return save;
            }
            id = save.getData();
        } else {
            BizSaleQuotationSheetBase sheetBase = getById(id);
            if (ObjectUtil.isNull(sheetBase)) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_QUOTATION_STATUS_EXCEPTION);
            }
            // 单据状态不为未完成不允许提交
            if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(sheetBase.getSheetStatus())
                    && !BizOrderStatusEnum.EXECUTE.getValue().equals(sheetBase.getSheetStatus())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_INCOMPLETE_CANNOT_SUBMIT);
            }
            // 开启审批且没有审批通过不允许提交
            BizSaleQuotationSheetBaseVo sheetBaseVo = quotationSheetVo.getQuotationSheetBaseVo();
            if (Objects.nonNull(sheetBaseVo.getInstanceId())
                    && !LONG_ZERO.equals(sheetBaseVo.getInstanceId())) {
                if (!PcsFlowStateEnum.AGREED.getCode().equals(sheetBase.getFlowState())) {
                    throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_APPROVED_PASS_CANNOT_SUBMIT);
                }
                handlerCustomerData(sheetBaseVo);
                // 更改订单状态
                boolean update = update(new LambdaUpdateWrapper<BizSaleQuotationSheetBase>()
                        .eq(BizSaleQuotationSheetBase::getQuotationId, id)
                        .set(BizSaleQuotationSheetBase::getUpdateTime, new Date())
                        .set(BizSaleQuotationSheetBase::getOriginalCustomerId, sheetBaseVo.getCustomerId())
                        .set(BizSaleQuotationSheetBase::getCustomerName, sheetBaseVo.getCustomerName())
                        .set(BizSaleQuotationSheetBase::getCustomerCode, sheetBaseVo.getCustomerCode())
                );
                if (!update) {
                    throw new ServiceException(BusinessCenterErrorCode.BIZ_QUOTATION_SUBMIT_FAILED);
                }
            } else {
                BaseResult<Long> edit = edit(id, quotationSheetVo);
                if (!edit.isSuccess()) {
                    return edit;
                }
            }
        }

        // 填充英文字段
        BaseResult<List<BizSaleQuotationProduct>> byQuotationIds = productService.findByQuotationIds(Collections.singletonList(id));
        List<BizSaleQuotationProduct> quotationProducts = byQuotationIds.getData();
        if (CollUtil.isNotEmpty(quotationProducts)) {
            List<Long> pdIds = quotationProducts.stream().map(BizSaleQuotationProduct::getPdId).filter(Objects::nonNull).toList();
            if (CollUtil.isNotEmpty(pdIds)) {
                List<PdInfoSpu> pdInfoSpus = pdInfoSpuService.listByIds(pdIds);
                Map<Long, PdInfoSpu> pdInfoSpuMap = pdInfoSpus.stream().collect(Collectors.toMap(PdInfoSpu::getPdId, Function.identity(), (e1, e2) -> e1));
                List<BizProductSpuSnapshot> update = new ArrayList<>();
                quotationProducts.forEach(i -> {
                    if (!pdInfoSpuMap.containsKey(i.getPdId())) {
                        return;
                    }
                    if (CharSequenceUtil.isBlank(i.getPdEnName())
                            || CharSequenceUtil.isBlank(i.getPdEnModel())
                            || CharSequenceUtil.isBlank(i.getSpecsEnName())) {
                        PdInfoSpu pdInfoSpu = pdInfoSpuMap.get(i.getPdId());
                        BizProductSpuSnapshot spuSnapshot = new BizProductSpuSnapshot();
                        spuSnapshot.setSpuSnapshotId(i.getSpuSnapshotId());
                        spuSnapshot.setCountryId(i.getCountryId());
                        if (CharSequenceUtil.isBlank(i.getPdEnName())) {
                            spuSnapshot.setPdEnName(pdInfoSpu.getPdEnName());
                        }
                        if (CharSequenceUtil.isBlank(i.getPdEnModel())) {
                            spuSnapshot.setPdEnModel(pdInfoSpu.getPdEnModel());
                        }
                        if (CharSequenceUtil.isBlank(i.getSpecsEnName())) {
                            spuSnapshot.setSpecsEnName(pdInfoSpu.getSpecsEnName());
                        }
                        update.add(spuSnapshot);
                    }
                });
                if (CollUtil.isNotEmpty(update)) {
                    productSpuSnapshotService.updateBatchById(update);
                }
            }
        }

        return BaseResult.ofSuccess(id);
    }

    /**
     * 获取实时数据锁定订单
     */
    private void realTimeGetData(Long id, String currencyName, BizSaleQuotationSheetVo quotationSheetVo) {
        if (ObjectUtil.isNotNull(quotationSheetVo.getQuotationSheetBaseVo())) {
            realTimeUpdateBase(id, quotationSheetVo.getQuotationSheetBaseVo());
        }
        if (CollUtil.isNotEmpty(quotationSheetVo.getQuotationProducts())) {
            realTimeUpdateProduct(id, quotationSheetVo.getQuotationProducts());
        }
        if (CollUtil.isNotEmpty(quotationSheetVo.getQuotationExpenses())) {
            realTimeUpdateExpense(id, currencyName, quotationSheetVo.getQuotationExpenses());
        }
        // 附件更新
        fileInfoHandle(id, quotationSheetVo);
    }

    /**
     * 实时更新基本数据
     *
     * @param id 报价单id
     */
    private void realTimeUpdateBase(Long id, BizSaleQuotationSheetBaseVo sheetBaseVo) {
        BizSaleQuotationSheetBase sheetBase = new BizSaleQuotationSheetBase();
        sheetBase.setQuotationId(id);
        // 客户信息更新
        handlerCustomerData(sheetBaseVo);
        BeanUtils.copyProperties(sheetBaseVo, sheetBase);
        // 获取当前时间实时客户信息
        getRealTimeCrmInfo(sheetBase);
        // 报价部门
        getRealTimeDeptInfo(sheetBase);
        // 基础信息id集合
        List<Long> baseIds = Arrays.asList(sheetBase.getCurrencyId(), sheetBase.getClearingFormId(),
                sheetBase.getTradTermId(), sheetBase.getShippingTypeId(), sheetBase.getShippingPortId(),
                sheetBase.getUnloadingPortId());
        List<SysBaseData> baseDataList = baseDataService.selectListByIds(baseIds);
        for (SysBaseData item : baseDataList) {
            matchBaseInfo(sheetBase, item);
            // 运输方式
            if (ObjectUtil.isNotNull(sheetBase.getShippingTypeId())
                    && sheetBase.getShippingTypeId().equals(item.getBaseDataId())) {
                sheetBase.setShippingTypeName(item.getCnName());
            }
            if (ObjectUtil.isNotNull(sheetBase.getShippingPortId())
                    && sheetBase.getShippingPortId().equals(item.getBaseDataId())) {
                // 装运港口
                sheetBase.setShippingPortName(item.getCnName());
            }
            if (ObjectUtil.isNotNull(sheetBase.getUnloadingPortId())
                    && sheetBase.getUnloadingPortId().equals(item.getBaseDataId())) {
                // 目的港口
                sheetBase.setUnloadingPortName(item.getCnName());
            }
        }
        // 更新基本信息
        baseMapper.updateById(sheetBase);
    }

    /**
     * 获取实时报价部门信息
     *
     * @param sheetBase 实时数据存储容器
     */
    private void getRealTimeDeptInfo(BizSaleQuotationSheetBase sheetBase) {
        SysDept dept = deptService.getById(sheetBase.getQuotationDeptId());
        if (ObjectUtil.isNotNull(dept)) {
            sheetBase.setQuotationDeptName(dept.getDeptName());
        }
    }

    /**
     * 获取实时客户信息
     *
     * @param sheetBase 实时数据存储容器
     */
    private void getRealTimeCrmInfo(BizSaleQuotationSheetBase sheetBase) {
        CrmCustomerBase customerBase = customerBaseService.getById(sheetBase.getCustomerId());
        sheetBase.setCustomerName(customerBase.getCustomerName());
        // 国家信息
        CrmCustomerDetail customerDetail =
                customerDetailService.getOne(new LambdaQueryWrapper<CrmCustomerDetail>()
                        .eq(CrmCustomerDetail::getCustomerId, sheetBase.getCustomerId()));
        sheetBase.setCountryName(customerDetail.getCountryName());
        // 客户联系人信息
        BaseResult<SysContactVo> data = contactService.getContactOne(sheetBase.getContactId());
        if (!data.isSuccess()) {
            throw new ServiceException(data.errorCode());
        }
        SysContactVo contact = data.getData();
        Map<String, String> contactTypeMap = contact.getContactTypeList().stream()
                .collect(Collectors.toMap(ContactTypeFiledValue::getContactTypeCode, ContactTypeFiledValue::getValue));
        sheetBase.setContactName(contact.getContactName());
        String phone = contactTypeMap.get(ContactTypeCodeConstants.PHONE);
        if (ObjectUtil.isNotNull(phone)) {
            sheetBase.setContactNum(phone);
        }
    }

    /**
     * 实时更新产品信息
     *
     * @param id 报价单id
     */
    private void realTimeUpdateProduct(Long id, List<BizSaleQuotationProduct> quotationProducts) {
        BizSaleQuotationSheetBase sheetBase = baseMapper.selectById(id);
        List<Long> pdId = quotationProducts.stream().map(BizSaleQuotationProduct::getPdId).toList();
        List<PdInfoSpu> pdInfoSpus = pdInfoSpuService.getBaseMapper().selectByIds(pdId);
        //获取产品税额
        Map<Long, BigDecimal> taxMap = pdInfoDetailService.getTaxMap(pdId);
        for (BizSaleQuotationProduct product : quotationProducts) {
            // 产品档案
            Iterator<PdInfoSpu> pdInfo = pdInfoSpus.iterator();
            while (pdInfo.hasNext()) {
                setProductInfo(product, pdInfo, taxMap, sheetBase);
            }
        }
        productService.remove(new LambdaQueryWrapper<BizSaleQuotationProduct>()
                .eq(BizSaleQuotationProduct::getQuotationId, id));
        productService.insertBatch(sheetBase, quotationProducts, NumberConstants.ONE);
    }

    /**
     * 实时更新费用信息
     *
     * @param id 报价单id
     */
    private void realTimeUpdateExpense(Long id, String currencyName, List<BizSaleQuotationExpense> quotationExpenses) {
        // 费用信息
        List<Long> expenseIds =
                quotationExpenses.stream().map(BizSaleQuotationExpense::getExpenseId).toList();
        List<SysAuxiliary> expenses = baseAuxiliaryService.getBaseMapper().selectByIds(expenseIds);
        // 付费方式
        List<Long> paymentIds =
                quotationExpenses.stream().map(BizSaleQuotationExpense::getPaymentId).toList();
        List<SysBaseData> payments = baseDataService.getBaseMapper().selectByIds(paymentIds);
        for (BizSaleQuotationExpense expense : quotationExpenses) {
            // 费用
            Iterator<SysAuxiliary> expenseIter = expenses.iterator();
            while (expenseIter.hasNext()) {
                SysAuxiliary exp = expenseIter.next();
                if (expense.getExpenseId().equals(exp.getId())) {
                    expense.setExpenseName(exp.getCnName());
                    expenseIter.remove();
                }
            }
            // 付费
            Iterator<SysBaseData> paymentIter = payments.iterator();
            while (paymentIter.hasNext()) {
                MBaseData pm = paymentIter.next();
                if (expense.getPaymentId().equals(pm.getBaseDataId())) {
                    expense.setPaymentName(pm.getCnName());
                    paymentIter.remove();
                }
            }
        }
        expenseService.remove(new LambdaQueryWrapper<BizSaleQuotationExpense>()
                .eq(BizSaleQuotationExpense::getQuotationId, id));
        expenseService.insertBatch(id, currencyName, quotationExpenses);
    }

    /**
     * 生成出口订单
     *
     * @param ids 报价单id
     * @return 出口订单id
     */
    public BaseResult<String> generateExportOrder(List<Long> ids) {
        long count = baseMapper.listGenerateSheet(ids);
        if (CollUtil.isEmpty(ids) || ids.size() != count) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_CANNOT_GENERATE_EXPORT_ORDER);
        }
        List<BizSaleQuotationSheetBase> sheetBases = baseMapper.selectByIds(ids);
        sheetBases.forEach(sheetBase -> checkCanGenerateSaleOrder(sheetBase.getQuotationId()));
        // 产品是否在售
        List<String> pdCodes = productService.getBaseMapper().listProductOnSaleByQuotationIds(ids);
        if (CollUtil.isNotEmpty(pdCodes)) {
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.BIZ_PRODUCT_NOT_FOR_SALE, pdCodes);
        }
        return exportOrderBaseService.generateSalesOrderFromQuotation(ids);
    }

    /**
     * 取消审核
     *
     * @param id 报价单id
     * @return 是否成功
     */
    @OperationPermissionCheck(objClass = BizSaleQuotationSheetBase.class, ids = "#id")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancelApproval(Long id) {
        BizSaleQuotationSheetBase quotationSheetBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(quotationSheetBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        if (PcsFlowStateEnum.AGREED.getCode().equals(quotationSheetBase.getFlowState())) {
            processOperation.backEnd(id);
            BaseResult<Object> cancel = processOperation.disable(id);
            if (!cancel.isSuccess()) {
                return cancel;
            }
        } else {
            BaseResult<Object> result = processOperation.cancel(id);
            if (!result.isSuccess()) {
                return result;
            }
        }
        // 取消审核成功，更改订单状态为未完成
        quotationSheetBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        baseMapper.updateById(quotationSheetBase);
        return BaseResult.ofSuccess();
    }

    @Override
    public List<String> specialFields() {
        return Lists.newArrayList("本单数据源-基本信息-交货日期");
    }

    @Override
    public String specialProcessingFields(JSONObject obj, String printKey) {
        //如果是交易日期 交货日期类型： 0:指定日期 1:预付款到帐 2:尾款到账
        if (StringUtils.equals(printKey, "本单数据源-基本信息-交货日期")) {

            JSONObject tradeObj = obj.getJSONObject("本单数据源-基本信息");
            Integer deliveryDateType = tradeObj.getInteger("deliveryDateType");
            if (Objects.nonNull(deliveryDateType)) {
                if (deliveryDateType == 0) {
                    //0:指定日期
                    Date date = tradeObj.getDate("本单数据源-基本信息-交货日期");
                    return DateUtil.format(date, "yyyy-MM-dd");
                } else if (deliveryDateType == 1) {
                    //1:预付款到帐
                    Integer day = tradeObj.getInteger("deliveryDay");
                    if (tradeObj.getInteger("quotationType") == 1) {
                        return "within " + day + " days after receive the initial payment";
                    } else {
                        return "预付款到账后" + day + "个自然日内";
                    }
                } else {
                    //2:尾款到账
                    Integer day = tradeObj.getInteger("deliveryDay");
                    if (tradeObj.getInteger("quotationType") == 1) {
                        return "within " + day + " days after receive the full payment";
                    } else {
                        return "全款到账后" + day + "个自然日内";
                    }
                }
            } else {
                return StringUtils.EMPTY;
            }
        } else {
            return obj.getString(printKey);
        }
    }

    /**
     * 获取打印数据
     *
     * @param orderId 业务数据ID
     * @return 打印数据
     */
    @Override
    public PrintModel getPrintData(Long orderId) {
        BizSaleQuotationSheetRespVo bizSaleQuotationSheetRespVo = findById(orderId).getData();
        BizSaleQuotationSheetBase quotationSheetBase = bizSaleQuotationSheetRespVo.getQuotationSheetBase();
        SecurityUserInfo user = SecurityUtil.getUser();
        Map<Long, SysBaseData> sysBaseDataMap = new HashMap<>();
        if (Objects.nonNull(quotationSheetBase.getShippingPortId()) || Objects.nonNull(quotationSheetBase.getUnloadingPortId())
                || Objects.nonNull(quotationSheetBase.getShippingTypeId()) || Objects.nonNull(quotationSheetBase.getCurrencyId())) {

            List<Long> portIdList = Arrays.asList(quotationSheetBase.getShippingPortId(), quotationSheetBase.getUnloadingPortId(),
                            quotationSheetBase.getShippingTypeId(), quotationSheetBase.getCurrencyId())
                    .stream()
                    .filter(Objects::nonNull).toList();
            sysBaseDataMap = baseDataService.selectListByIds(portIdList)
                    .stream().collect(Collectors.toMap(SysBaseData::getBaseDataId, Function.identity()));
        }
        // 运输方式
        if (ObjectUtil.isNotNull(quotationSheetBase.getShippingTypeId())) {
            SysBaseData shippingType = sysBaseDataMap.get(quotationSheetBase.getShippingTypeId());
            if (Objects.nonNull(shippingType)) {
                quotationSheetBase.setShippingTypeEnName(shippingType.getEnName());
            }
        }
        // 币别
        if (ObjectUtil.isNotNull(quotationSheetBase.getCurrencyId())) {
            SysBaseData currency = sysBaseDataMap.get(quotationSheetBase.getCurrencyId());
            if (Objects.nonNull(currency)) {
                quotationSheetBase.setCurrencyEnName(currency.getEnName());
                quotationSheetBase.setCurrencySymbol(currency.getCurrencySymbol());
            }
        }
        // 原产国
        if (ObjectUtil.isNotNull(quotationSheetBase.getSourceCountryId())) {
            SysGeographicalCountry country = countryService.getById(quotationSheetBase.getSourceCountryId());
            if (Objects.nonNull(country)) {
                quotationSheetBase.setSourceCountryEn(country.getName());
            }
        }
        // 装运港口
        if (ObjectUtil.isNotNull(quotationSheetBase.getShippingPortId())) {
            SysBaseData shippingPort = sysBaseDataMap.get(quotationSheetBase.getShippingPortId());
            if (Objects.nonNull(shippingPort)) {
                quotationSheetBase.setShippingPortEnName(shippingPort.getEnName());
            }
        }
        // 目的港口
        if (ObjectUtil.isNotNull(quotationSheetBase.getUnloadingPortId())) {
            SysBaseData unloadingPort = sysBaseDataMap.get(quotationSheetBase.getUnloadingPortId());
            if (ObjectUtil.isNotNull(unloadingPort)) {
                quotationSheetBase.setUnloadingPortEnName(unloadingPort.getEnName());

                // 目的国
                SysGeographicalCountry destination = countryService.getById(unloadingPort.getCountryId());
                if (Objects.nonNull(destination)) {
                    quotationSheetBase.setDestinationCountryEn(destination.getName());
                }
            }
        } else {
            if (ObjectUtil.isNotNull(quotationSheetBase.getDestinationCountryId())) {
                SysGeographicalCountry destination = countryService.getById(quotationSheetBase.getDestinationCountryId());
                if (Objects.nonNull(destination)) {
                    quotationSheetBase.setDestinationCountryEn(destination.getName());
                }
            }
        }

        // 费用信息
        List<BizSaleQuotationExpense> quotationExpenses = bizSaleQuotationSheetRespVo.getQuotationExpenses();
        List<Long> expenseIds = quotationExpenses.stream().map(BizSaleQuotationExpense::getExpenseId).toList();
        if (CollUtil.isNotEmpty(expenseIds)) {
            List<SysAuxiliary> expense = baseAuxiliaryService.selectListByIds(expenseIds);
            Map<Long, String> expenseMap = expense.stream()
                    .filter(s -> CharSequenceUtil.isNotBlank(s.getEnName()))
                    .collect(Collectors.toMap(SysAuxiliary::getId, SysAuxiliary::getEnName));
            quotationExpenses.forEach(i -> i.setExpenseEnName(expenseMap.get(i.getExpenseId())));
        }
        // 客户公司地址和邮政编码
        CrmCustomerDetail customerDetail = customerDetailService.getOne(new LambdaQueryWrapper<CrmCustomerDetail>()
                .eq(CrmCustomerDetail::getCustomerId, quotationSheetBase.getCustomerId()), false);
        if (Objects.nonNull(customerDetail)) {
            quotationSheetBase.setBusinessAddress(customerDetail.getBusinessAddress());
            quotationSheetBase.setPostCode(customerDetail.getPostCode());
        }
        // 报价人英文名称
        SysUser createUser = userService.getUserInfoByUserId(quotationSheetBase.getPreparedBy());
        if (Objects.nonNull(createUser)) {
            quotationSheetBase.setCreateEnName(createUser.getUserEnName());
            quotationSheetBase.setCreateEmail(createUser.getUserEmail());
        }
        try {
            BaseResult<MailAccountInfoDto> userMaiAccount = remoteMailAccountInfoService.getUserMailAccountByType(quotationSheetBase.getPreparedBy(), MailAccountTypeEnum.MAJOR.getKey());
            if (Objects.nonNull(userMaiAccount) && userMaiAccount.isSuccess()) {
                // 查询报价单制单人专用邮箱
                MailAccountInfoDto mailAccountInfoDto = userMaiAccount.getData();
                if (Objects.nonNull(mailAccountInfoDto)) {
                    quotationSheetBase.setCreateMajorEmail(mailAccountInfoDto.getAccountNo());
                }
            }
        } catch (Exception e) {
            log.info(e.getMessage(), e);
        }
        bizSaleQuotationSheetRespVo.setPrintOrgId(user.getOrgId());
        bizSaleQuotationSheetRespVo.setPrintUserId(quotationSheetBase.getPreparedBy());
        bizSaleQuotationSheetRespVo.setPrintCustomerId(bizSaleQuotationSheetRespVo.getQuotationSheetBase().getCustomerId());
        bizSaleQuotationSheetRespVo.setPrintCustomerContactId(bizSaleQuotationSheetRespVo.getQuotationSheetBase().getContactId());
        bizSaleQuotationSheetRespVo.setOrderFlowStatus(bizSaleQuotationSheetRespVo.getQuotationSheetBase().getFlowState());
        bizSaleQuotationSheetRespVo.setIsEnableApproval(BizCommonCheckUtils.isEnableApproval(bizSaleQuotationSheetRespVo.getQuotationSheetBase().getInstanceId()));

        // 订单金额大写操作
        // 设置总金额中文大写
        // 金额大写处理
        BigDecimal orderAmount = Optional.ofNullable(bizSaleQuotationSheetRespVo)
                .map(BizSaleQuotationSheetRespVo::getQuotationSheetBase)
                .map(BizSaleQuotationSheetBase::getTotalOrderAmount).orElse(null);
        if (Objects.nonNull(orderAmount)) {
            bizSaleQuotationSheetRespVo.getQuotationSheetBase().setTotalOrderAmountInWords(HtmlToPdfUtils.convertToChinese((orderAmount)));
        }


        //productList转为List<Long> pdIds
        List<Long> pdIds = bizSaleQuotationSheetRespVo.getQuotationProducts().stream().map(BizSaleQuotationProduct::getPdId).collect(Collectors.toList());
        Map<Long, String> pdMainImgPathMap = imgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        bizSaleQuotationSheetRespVo.getQuotationProducts().forEach(product -> {
            product.setPdMainPath(pdMainImgPathMap.get(product.getPdId()));
            if (Objects.nonNull(product.getHeight()) && Objects.nonNull(product.getWidth()) && Objects.nonNull(product.getLength())) {
                product.setVolume(product.getHeight().multiply(product.getWidth()).multiply(product.getLength()));
            }
            // 包装件数、包装毛重（包装毛重 = 包装数 × 单件包装毛重）、体积（总体积 = 包装数 × 单件体积），数据无效时为空
            BigDecimal unitGrossWeight = product.getPackageGrossWeight();
            BigDecimal unitVolume = product.getVolume();
            product.setPackageNum(PackageCalcUtil.calcPackageNum(product.getPdNum(), product.getPackageCount()));
            product.setPackageGrossWeight(PackageCalcUtil.calcPackageGrossWeight(
                    product.getPdNum(), product.getPackageCount(), unitGrossWeight));
            product.setVolume(PackageCalcUtil.calcTotalVolume(product.getPdNum(), product.getPackageCount(), unitVolume));
        });

        // 币别信息处理
        handlerCurrencySymbol(bizSaleQuotationSheetRespVo);

        return bizSaleQuotationSheetRespVo;
    }

    /**
     * 获得单据编号
     *
     * @param orderId 单据id
     * @return 单据编号
     */
    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        BizSaleQuotationSheetBase orderBase = getById(orderId);
        BizExcelPrintCodeAccountVo vo = new BizExcelPrintCodeAccountVo();
        if (Objects.isNull(orderBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NOT_EXIST);
        }
        vo.setOrderCode(orderBase.getSheetCode());
        vo.setOrderId(orderId);
        return vo;
    }

    /**
     * 导入(没写完)
     *
     * @param file 导入文件
     * @return 是否成功
     */
    @OperationPermissionCheck(objClass = BizSaleQuotationSheetBase.class, ids = "#id")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> toChannel(MultipartFile file, HttpServletResponse response) {
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(BizSaleQuotationData.class);
        importVo.setDataRowIndex(4);
        List<BizSaleQuotationData> dataList = ExcelImportUtil.read(file, importVo, quotationImportValidUtil, response);
        if (CollUtil.isEmpty(dataList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_BASE_DATA_EMPTY);
        }

        ExcelImportVo importProductVo = new ExcelImportVo();
        importVo.setSheetNo(1);
        importVo.setClazz(BizSaleQuotationProductData.class);
        importVo.setDataRowIndex(4);
        List<BizSaleQuotationProductData> productDataList = ExcelImportUtil.read(file, importProductVo,
                quotationProductImportValidUtil, response);
        if (CollUtil.isEmpty(productDataList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_PRODUCT_DATA_EMPTY);
        }

        StringBuilder msg = new StringBuilder();
        BaseResult<Object> validResult = validData(dataList, msg);
        if (!validResult.isSuccess()) {
            return validResult;
        }

        BaseResult<Object> validProductResult = validProductData(productDataList, msg);
        if (!validProductResult.isSuccess()) {
            return validProductResult;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 报价单基础信息处理
        dataList.forEach(i -> {
            BizSaleQuotationSheetBase sheetBase = new BizSaleQuotationSheetBase();
            BeanUtils.copyProperties(i, sheetBase);
            if ("内销报价".equals(i.getQuotationTypeName())) {
                sheetBase.setQuotationType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            }
            if ("出口报价".equals(i.getQuotationTypeName())) {
                sheetBase.setQuotationType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
            }
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd");
            try {
                Date deliveryDate = sdf.parse(i.getDeliveryDate());
                sheetBase.setDeliveryDate(deliveryDate);
                Date sheetTime = sdf.parse(i.getSheetTime());
                sheetBase.setSheetTime(sheetTime);
                Date quotationValidity = sdf.parse(i.getQuotationValidity());
                sheetBase.setQuotationValidity(quotationValidity);
            } catch (ParseException e) {
                throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
            }
            sheetBase.setOrgId(user.getOrgId());
            save(sheetBase);
        });
        // 报价单产品信息处理
        productDataList.forEach(i -> {

        });

        return BaseResult.ofSuccess();
    }

    /**
     * 校验导入数据
     *
     * @param productDataList 导入数据
     */
    private BaseResult<Object> validProductData(List<BizSaleQuotationProductData> productDataList, StringBuilder msg) {
        // 单据编码校验
        Set<String> sheetCodeSet = productDataList.stream().map(BizSaleQuotationProductData::getSheetCode)
                .collect(Collectors.toSet());
        List<BizSaleQuotationSheetBase> importSheetList = list(new LambdaQueryWrapper<BizSaleQuotationSheetBase>()
                .eq(BizSaleQuotationSheetBase::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(BizSaleQuotationSheetBase::getSheetCode, sheetCodeSet));
        Set<String> importSheetCodeSet = importSheetList.stream().map(BizSaleQuotationSheetBase::getSheetCode)
                .collect(Collectors.toSet());
        List<String> inexistence = CollUtil.subtractToList(sheetCodeSet, importSheetCodeSet);
        if (CollUtil.isNotEmpty(inexistence)) {
            msg.append("以下单据编号未匹配到相应单据：").append(inexistence).append(";");
            return BaseResult.ofFail(BusinessCenterErrorCode.NO_CORRESPONDING_DOCUMENTS_MATCHED, inexistence);
        }

        Map<String, Long> sheetMap = importSheetList.stream()
                .collect(Collectors.toMap(BizSaleQuotationSheetBase::getSheetCode,
                        BizSaleQuotationSheetBase::getQuotationId));
        productDataList.forEach(i -> i.setQuotationId(sheetMap.get(i.getSheetCode())));
        return BaseResult.ofSuccess();
    }

    /**
     * 校验导入数据
     *
     * @param dataList 导入数据
     */
    private BaseResult<Object> validData(List<BizSaleQuotationData> dataList, StringBuilder msg) {
        // 校验编码
        if (validCode(dataList, msg)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_DATA_CODE_DUPLICATION);
        }
        // 校验报价类型
        String s = validQuotationTypeName(dataList, msg);
        if (CharSequenceUtil.isNotBlank(s)) {
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.THE_QUOTATION_TYPE_IS_INCORRECT, s);
        }
        // 校验客户名称
        String s1 = validCustomer(dataList, msg);
        if (CharSequenceUtil.isNotBlank(s1)) {
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.THE_CUSTOMER_CODE_IS_INCORRECT, s1);
        }
        // 联系人
        Set<Long> customerIds = dataList.stream().map(BizSaleQuotationData::getCustomerId).collect(Collectors.toSet());
        List<SysContact> contactList = contactService.list(new LambdaQueryWrapper<SysContact>()
                .eq(SysContact::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(SysContact::getContactStatus, EnableDisableEnum.ENABLE.getValue())
                .in(SysContact::getModuleId, customerIds));
        Set<String> importContactCodeList = dataList.stream().map(BizSaleQuotationData::getContactCode)
                .collect(Collectors.toSet());
        Set<String> sysContactCodeList = contactList.stream().map(SysContact::getContactCode)
                .collect(Collectors.toSet());
        List<String> inexistence = CollUtil.subtractToList(importContactCodeList, sysContactCodeList);
        if (CollUtil.isNotEmpty(inexistence)) {
            msg.append("以下联系人编号有误：").append(inexistence).append(";");
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.THE_CONTACT_NUMBER_IS_INCORRECT, String.join(",", inexistence));
        } else {
            dataList.forEach(i -> contactList.forEach(e -> {
                if (i.getContactCode().equals(e.getContactCode())) {
                    i.setContactName(e.getContactName());
                }
            }));
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 校验报价类型
     *
     * @param dataList 导入数据集合
     * @param msg      错误信息
     * @return 是否合法
     */
    private String validQuotationTypeName(List<BizSaleQuotationData> dataList, StringBuilder msg) {
        Set<String> importQuotationTypeNameList = dataList.stream().map(BizSaleQuotationData::getQuotationTypeName)
                .collect(Collectors.toSet());
        List<String> sysQuotationTypeNameList = Arrays.asList("内销报价", "出口报价");
        List<String> nonexistent = CollUtil.subtractToList(importQuotationTypeNameList, sysQuotationTypeNameList);
        if (CollUtil.isNotEmpty(nonexistent)) {
            msg.append("以下报价类型有误：").append(nonexistent).append(";");
            return String.join(",", nonexistent);
        }
        return null;
    }

    /**
     * 校验报价类型
     *
     * @param dataList 导入数据集合
     * @param msg      错误信息
     * @return 是否合法
     */
    private String validCustomer(List<BizSaleQuotationData> dataList, StringBuilder msg) {
        Set<String> importCustomerCodeList = dataList.stream().map(BizSaleQuotationData::getCustomerCode)
                .collect(Collectors.toSet());
        List<CrmCustomerBase> customerList = customerBaseService.list(new LambdaQueryWrapper<CrmCustomerBase>()
                .eq(CrmCustomerBase::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(CrmCustomerBase::getCustomerCode, importCustomerCodeList));
        List<String> sysCustomerCodeList = customerList.stream().map(CrmCustomerBase::getCustomerCode).toList();
        List<String> nonexistentCodeList = CollUtil.subtractToList(importCustomerCodeList, sysCustomerCodeList);
        if (CollUtil.isNotEmpty(nonexistentCodeList)) {
            msg.append("以下客户编码有误：").append(nonexistentCodeList).append(";");
            return String.join(",", nonexistentCodeList);
        } else {
            dataList.forEach(i -> customerList.forEach(e -> {
                if (i.getCustomerCode().equals(e.getCustomerCode())) {
                    i.setCustomerId(e.getCustomerId());
                    i.setCustomerName(e.getCustomerName());
                }
            }));
        }
        return null;
    }

    /**
     * 校验编码
     *
     * @param dataList 导入数据
     * @param msg      错误信息
     * @return 是否合法
     */
    private boolean validCode(List<BizSaleQuotationData> dataList, StringBuilder msg) {
        List<String> codeList = dataList.stream().map(BizSaleQuotationData::getSheetCode).toList();
        List<String> distinctCodeList = CollUtil.distinct(codeList);
        if (codeList.size() != distinctCodeList.size()) {
            msg.append(BusinessCenterErrorCode.BIZ_IMPORT_DATA_CODE_DUPLICATION);
            return true;
        }
        long codeCount = count(new LambdaQueryWrapper<BizSaleQuotationSheetBase>()
                .eq(BizSaleQuotationSheetBase::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(BizSaleQuotationSheetBase::getSheetCode, codeList));
        if (codeCount != LONG_ZERO) {
            msg.append(BusinessCenterErrorCode.BIZ_IMPORT_DATA_CODE_DUPLICATION);
            return true;
        }
        return false;
    }

    public BaseResult<Page<DownListVo>> quitters(BizSaleQuotationSheetReqVo sheetReqVo) {
        if (ObjectUtil.isNotNull(sheetReqVo.getEndTime())) {
            sheetReqVo.setEndTime(DateUtil.endOfDay(sheetReqVo.getEndTime()));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        sheetReqVo.setOrgId(user.getOrgId());
        sheetReqVo.setUserId(user.getUserId());
        Page<DownListVo> page = new Page<>(sheetReqVo.getPageNum(), sheetReqVo.getPageSize());
        Page<DownListVo> quitters = baseMapper.quitters(page, sheetReqVo);
        if (CollUtil.isNotEmpty(quitters.getRecords())) {
            Locale locale = UserLocaleContextHolder.getLocale();
            quitters.getRecords().forEach(i -> {
                if (CommonConstants.SYSTEM_BY.equals(i.getId())) {
                    i.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            });
        }
        return BaseResult.ofSuccess(quitters);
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
        List<BizSaleQuotationSheetBase> manages = this.list(new LambdaQueryWrapper<BizSaleQuotationSheetBase>()
                .in(BizSaleQuotationSheetBase::getQuotationId, ids));
        for (BizSaleQuotationSheetBase info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getSheetCode());
            model.setObjId(info.getQuotationId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 获取客户国家信息
     *
     * @param sheetBase 报价单基本信息
     */
    private void getCustomerCountry(BizSaleQuotationSheetBase sheetBase) {
        CrmCustomerDetail crmDetail = customerDetailService
                .getOne(new LambdaQueryWrapper<CrmCustomerDetail>()
                        .eq(CrmCustomerDetail::getCustomerId, sheetBase.getCustomerId()));
        if (ObjectUtil.isNotNull(crmDetail) && CharSequenceUtil.isNotBlank(crmDetail.getCountryName())) {
            sheetBase.setCountryName(crmDetail.getCountryName());
        }
    }

    /**
     * 获取报价单产品总价并保存报价单产品信息
     *
     * @param quotationSheetVo 报价单基础信息
     * @param id               销售报价单id
     * @param sheetBase        销售报价单基础信息
     */
    private void pdInfoAndExpensesInfoHandle(Long id, BizSaleQuotationSheetVo quotationSheetVo,
                                             BizSaleQuotationSheetBase sheetBase) {
        // 新增产品信息
        productService.insertBatch(sheetBase, quotationSheetVo.getQuotationProducts(), NumberConstants.ONE);
        if (CollUtil.isNotEmpty(quotationSheetVo.getQuotationExpenses())) {
            expenseService.insertBatch(id, sheetBase.getCurrencyName(), quotationSheetVo.getQuotationExpenses());
        }
        // 设置总金额中文大写
        sheetBase.setTotalOrderAmountInWords(HtmlToPdfUtils.convertToChinese(sheetBase.getTotalOrderAmount()));
        // 设置本位币
        BigDecimal baseCurrency =
                CurrencyRateConvertUtil.convert(sheetBase.getCurrencyName(), sheetBase.getTotalOrderAmount());
        sheetBase.setBaseCurrencyAmount(baseCurrency);
    }

    /**
     * 修改产品信息、费用信息及产品总价、费用总价、订单总价
     * 设置对应本位币及金额大写数据
     *
     * @param id               报价单id
     * @param quotationSheetVo 修改后的报价单信息
     * @param sheetBase        修改前的报价单信息
     */
    private void editPdInfoAndExpensesInfoHandle(Long id,
                                                 BizSaleQuotationSheetVo quotationSheetVo,
                                                 BizSaleQuotationSheetBase sheetBase) {
        productService.updateBatch(sheetBase, quotationSheetVo.getQuotationProducts());
        // 删除关联费用信息
        expenseService.remove(new LambdaQueryWrapper<BizSaleQuotationExpense>()
                .eq(BizSaleQuotationExpense::getQuotationId, id));
        if (CollUtil.isNotEmpty(quotationSheetVo.getQuotationExpenses())) {
            // 添加关联费用信息
            expenseService.insertBatch(id,
                    quotationSheetVo.getQuotationSheetBaseVo().getCurrencyName(),
                    quotationSheetVo.getQuotationExpenses());
        }
        sheetBase.setTotalOrderAmountInWords(HtmlToPdfUtils.convertToChinese(sheetBase.getTotalOrderAmount()));
        // 设置本位币
        if (CharSequenceUtil.isNotBlank(sheetBase.getCurrencyName())) {
            BigDecimal baseCurrency = CurrencyRateConvertUtil
                    .convert(sheetBase.getCurrencyName(), sheetBase.getTotalOrderAmount());
            sheetBase.setBaseCurrencyAmount(baseCurrency);
        }
    }

    /**
     * 修改报价单合法性校验
     *
     * @param id        报价单id
     * @param sheetBase 销售报价单信息
     */
    private void editValidityCheck(Long id,
                                   BizSaleQuotationSheetBase sheetBase,
                                   BizSaleQuotationSheetBaseVo sheetBaseVo) {
        if (ObjectUtil.isNull(sheetBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        // 执行中的订单不允许修改
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(sheetBase.getSheetStatus())
                && !BizOrderStatusEnum.EXECUTE.getValue().equals(sheetBase.getSheetStatus())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_INCOMPLETE_CANNOT_MODIFIED);
        }
        // 流程id不等于0代表开启审批，才校验审批规则
        if (BizCommonCheckUtils.isEnableApproval(sheetBaseVo.getInstanceId())) {
            // 校验审批状态，已审批通过的单据不允许修改
            if (PcsFlowStateEnum.AGREED.getCode().equals(sheetBase.getFlowState())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_APPROVAL_PASS_NOT_UPDATE);
            }
            // 多级审批节点下，只要第一级节点审批通过之后就不允许修改
            Boolean approved = pcsHiAssigneeService.checkWhetherFormApproved(id);
            if (PcsFlowStateEnum.PENDING.getCode().equals(sheetBase.getFlowState()) && Boolean.TRUE.equals(approved)) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_QUOTATION_APPROVED_PASS);
            }
        }
    }

    /**
     * 校验报价有效期
     *
     * @param quotationValidity 需要修改的报价单信息
     */
    private void checkQuotationValidity(Date quotationValidity) {
        if (Objects.isNull(quotationValidity)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_QUOTATION_VALIDITY_PARAM_EXCEPTION);
        }
        String formatQuotationValidity = DateUtil.format(quotationValidity, DatePattern.NORM_DATE_PATTERN);
        if (DateUtil.today().compareTo(formatQuotationValidity) > NumberConstants.INTEGER_ZERO) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_OFFER_VALIDITY_EXPIRED);
        }
    }

    private void startApprovalProcess(Long id, BizSaleQuotationSheetBaseVo sheetBaseVo) {
        // 审批
        BizSaleQuotationSheetBase saleQuotationSheetBase = getById(id);
        processOperation.createProcess(getPcsSubmitParam(sheetBaseVo, id, saleQuotationSheetBase))
                .addTrigger(PcsHiTriggerEnum.AGREE, quotationSheetApproveService::pass)
                .addTrigger(PcsHiTriggerEnum.REJECT, quotationSheetApproveService::reject)
                .setStateColumn(BizSaleQuotationSheetBase::getFlowState)
                .start();
    }

    private Long handleNewOrExistingRecord(Long id, BizSaleQuotationSheetVo quotationSheetVo) {
        BizSaleQuotationSheetBaseVo sheetBaseVo = quotationSheetVo.getQuotationSheetBaseVo();
        sheetBaseVo.setFlowState(PcsFlowStateEnum.PENDING.getCode());
        if (BizCommonCheckUtils.isNewOrder(id)) {
            // 新建记录并直接设置为待审核状态
            BaseResult<Long> saveResult = sheetService.save(quotationSheetVo);
            if (!saveResult.isSuccess()) {
                throw new ServiceException(saveResult.errorCode());
            }
            id = saveResult.getData();
        } else {
            // 确保现有记录允许提交审核
            BizSaleQuotationSheetBase sheetBase = getById(id);
            BizCommonCheckUtils.validateExistingRecordForApproval(sheetBase.getFlowState());
            realTimeGetData(id, sheetBaseVo.getCurrencyName(), quotationSheetVo);
        }
        return id;
    }

    private void handleExistingSubmission(Long id, BizSaleQuotationSheetVo quotationSheetVo) {
        BizSaleQuotationSheetBase sheetBase = getById(id);
        if (ObjectUtil.isNull(sheetBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_QUOTATION_STATUS_EXCEPTION);
        }
        // 单据状态不为未完成不允许提交
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(sheetBase.getSheetStatus())
                && !BizOrderStatusEnum.EXECUTE.getValue().equals(sheetBase.getSheetStatus())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_INCOMPLETE_CANNOT_SUBMIT);
        }
        // 开启审批且没有审批通过不允许提交
        BizSaleQuotationSheetBaseVo sheetBaseVo = quotationSheetVo.getQuotationSheetBaseVo();
        if (Objects.nonNull(sheetBaseVo.getInstanceId())
                && !LONG_ZERO.equals(sheetBaseVo.getInstanceId())) {
            if (!PcsFlowStateEnum.AGREED.getCode().equals(sheetBase.getFlowState())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_APPROVED_PASS_CANNOT_SUBMIT);
            }
            // 更改订单状态
            boolean update = update(new LambdaUpdateWrapper<BizSaleQuotationSheetBase>()
                    .eq(BizSaleQuotationSheetBase::getQuotationId, id)
                    .set(BizSaleQuotationSheetBase::getUpdateTime, new Date()));
            if (!update) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_QUOTATION_SUBMIT_FAILED);
            }
        } else {
            sheetBaseVo.setFlowState(PcsFlowStateEnum.EMPTY.getCode());
            edit(id, quotationSheetVo);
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
        BizSaleQuotationSheetBase orderBase = getById(orderId);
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
            default -> log.info("销售报价单打印模板数据错误");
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
        // 根据报价单id获取相关产品（经快照转换补齐 pdId，biz_sale_quotation_product 表本身不落库 pd_id）
        List<BizSaleQuotationProduct> quotationProducts = CollUtil.emptyIfNull(
                productService.findByQuotationIds(Collections.singletonList(orderId)).getData());
        List<Long> pdIds = quotationProducts.stream()
                .map(BizSaleQuotationProduct::getPdId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(pdIds)) {
            return Lists.newArrayList();
        }
        return fileRelatedSearchService.queryFileRespByObj(pdIds, FileObjTypeEnum.RELEVANT_FILE.getObjType());
    }

    public DownListVo getClearingFormById(Long id) {
        BizSaleQuotationSheetBase quotationSheetBase = getById(id);
        if (Objects.isNull(quotationSheetBase)) {
            return new DownListVo();
        }
        DownListVo vo = new DownListVo();
        vo.setId(quotationSheetBase.getClearingFormId());
        vo.setValue(quotationSheetBase.getClearingFormName());
        return vo;
    }


    /**
     * 报价部门列表
     *
     * @return 报价部门列表
     */
    public BaseResult<Page<DeptIdName>> getDept(BizSaleQuotationSheetReqVo sheetReqVo) {
        if (ObjectUtil.isNotNull(sheetReqVo.getEndTime())) {
            sheetReqVo.setEndTime(DateUtil.endOfDay(sheetReqVo.getEndTime()));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        sheetReqVo.setOrgId(user.getOrgId());
        sheetReqVo.setUserId(user.getUserId());
        Page<DeptIdName> page = new Page<>(sheetReqVo.getPageNum(), sheetReqVo.getPageSize());
        Page<DeptIdName> dept = baseMapper.getDept(page, sheetReqVo);
        return BaseResult.ofSuccess(dept);
    }


    /**
     * 获取审批参数
     *
     * @param sheetBaseVo            报价单提交实体类
     * @param orderId                订单id
     * @param saleQuotationSheetBase 报价单对象
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(BizSaleQuotationSheetBaseVo sheetBaseVo, Long orderId, BizSaleQuotationSheetBase saleQuotationSheetBase) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(sheetBaseVo.getInstanceId());
        p.setFormId(orderId);
        p.setFormCode(saleQuotationSheetBase.getSheetCode());
        p.setPreparedBy(saleQuotationSheetBase.getPreparedBy());
        p.setPreparedName(saleQuotationSheetBase.getPreparedName());
        p.setBillDate(saleQuotationSheetBase.getSheetTime());
        p.setDeptId(saleQuotationSheetBase.getQuotationDeptId());
        p.setDeptName(saleQuotationSheetBase.getQuotationDeptName());
        p.setBillType(BizSourceBillTypeEnum.SALES_QUOTATION_SHEET.getValue());
        p.setBizFormData(saleQuotationSheetBase);
        return p;
    }

    public BaseResult<Page<DownListVo>> funnelCreator(BizSaleQuotationSheetReqVo sheetReqVo) {
        if (ObjectUtil.isNotNull(sheetReqVo.getEndTime())) {
            sheetReqVo.setEndTime(DateUtil.endOfDay(sheetReqVo.getEndTime()));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        sheetReqVo.setOrgId(user.getOrgId());
        sheetReqVo.setUserId(user.getUserId());
        Page<DownListVo> page = new Page<>(sheetReqVo.getPageNum(), sheetReqVo.getPageSize());
        Page<DownListVo> funnelCreator = baseMapper.funnelCreator(page, sheetReqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollUtil.isNotEmpty(funnelCreator.getRecords())) {
            funnelCreator.getRecords().forEach(i -> {
                if (CommonConstants.ZERO_LONG.equals(i.getId())) {
                    i.setValue(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
                }
            });
        }
        return BaseResult.ofSuccess(funnelCreator);
    }

    public BaseResult<Page<DownListVo>> funnelCooperation(BizSaleQuotationSheetReqVo sheetReqVo) {
        if (ObjectUtil.isNotNull(sheetReqVo.getEndTime())) {
            sheetReqVo.setEndTime(DateUtil.endOfDay(sheetReqVo.getEndTime()));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        sheetReqVo.setOrgId(user.getOrgId());
        sheetReqVo.setUserId(user.getUserId());
        Page<DownListVo> page = new Page<>(sheetReqVo.getPageNum(), sheetReqVo.getPageSize());
        Page<DownListVo> funnelCooperation = baseMapper.funnelCooperation(page, sheetReqVo);
//        if (CollUtil.isNotEmpty(funnelCooperation.getRecords())) {
//            Locale locale = UserLocaleContextHolder.getLocale();
//            funnelCooperation.getRecords().forEach(i -> {
//                if (CommonConstants.ZERO_LONG.equals(i.getId())) {
//                    i.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
//                }
//            });
//        }
        return BaseResult.ofSuccess(funnelCooperation);
    }

    public BaseResult<Page<DownListVo>> funnelCustomerManager(BizSaleQuotationSheetReqVo sheetReqVo) {
        if (ObjectUtil.isNotNull(sheetReqVo.getEndTime())) {
            sheetReqVo.setEndTime(DateUtil.endOfDay(sheetReqVo.getEndTime()));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        sheetReqVo.setOrgId(user.getOrgId());
        sheetReqVo.setUserId(user.getUserId());
        Page<DownListVo> page = new Page<>(sheetReqVo.getPageNum(), sheetReqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelCustomerManager(page, sheetReqVo));
    }

    public BaseResult<Object> updateBatchCoordinator(BizSaleQuotationCoordinatorReqVo reqVo) {
        List<Long> result = Lists.newArrayList();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(reqVo.getOrderIds())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CANCEL_VOID_NUMBER_ERROR);
            }
            result.addAll(reqVo.getOrderIds());
        } else {
            BizSaleQuotationSheetReqVo quotationSheetReqVo = reqVo.getReqVo();
            SecurityUserInfo user = SecurityUtil.getUser();
            quotationSheetReqVo.setOrgId(user.getOrgId());
            quotationSheetReqVo.setUserId(user.getUserId());
            if (ObjectUtil.isNotNull(quotationSheetReqVo.getEndTime())) {
                quotationSheetReqVo.setEndTime(DateUtil.endOfDay(quotationSheetReqVo.getEndTime()));
            }
            List<BizSaleQuotationSheetPageVo> saleInquirySheets = baseMapper.findList(quotationSheetReqVo);
            List<Long> orderIds = saleInquirySheets.stream().map(BizSaleQuotationSheetPageVo::getQuotationId).toList();
            result.addAll(orderIds);
        }
        if (CollUtil.isEmpty(result)) {
            return BaseResult.ofSuccess();
        }

        return QuickSqlUtil.updateBatchCoordinator(baseMapper, result, reqVo.getCooperationBy(), ColumnUtil.getFieldNameToUnderlineCase(BizSaleQuotationSheetBase::getQuotationId));
    }

    public BaseResult<String> submitCheckProduct(List<DownListVo> pdInfos) {
        if (CollUtil.isEmpty(pdInfos)) {
            return BaseResult.ofSuccess();
        }

        List<String> errorMsg = new ArrayList<>();
        pdInfos.forEach(i -> {
            Boolean pdCheck = commonCheckService.pdReferenceCheck(i.getId()).getData();
            if (Boolean.FALSE.equals(pdCheck)) {
                errorMsg.add(i.getValue());
            }
        });
        if (CollUtil.isNotEmpty(errorMsg)) {
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.REQUIRED_FIELDS_ARE_MISSING, String.join(",", errorMsg));
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 校验产品状态
     *
     * @param quotationSheetVo 出口订单信息
     * @return 错误信息
     */
    private BaseResult<IResultCode> checkProductStatus(BizSaleQuotationSheetVo quotationSheetVo) {
        @Valid List<BizSaleQuotationProduct> productList = quotationSheetVo.getQuotationProducts();
        if (CollUtil.isEmpty(productList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SPU_NOT_EXISTS);
        }
        List<Long> pdIdList = productList
                .stream().map(BizSaleQuotationProduct::getPdId).toList();
        return bizCommonService.checkPdSpu(pdIdList);
    }

    /**
     * 数据校验
     *
     * @param quotationSheetVo 供货计划单
     */
    private ErrorCodeModel checkData(BizSaleQuotationSheetVo quotationSheetVo) {
        ErrorCodeModel errorCodeModel = customerBaseService.checkCustomerId(quotationSheetVo.getQuotationSheetBaseVo().getCustomerId());
        if (Objects.nonNull(errorCodeModel)) {
            return errorCodeModel;
        }
        return null;
    }

    /**
     * 客户数据更新
     *
     * @param sheetBaseVo 销售报价单基础信息
     */
    private void handlerCustomerData(BizSaleQuotationSheetBaseVo sheetBaseVo) {
        if (Objects.isNull(sheetBaseVo.getCustomerId())) {
            return;
        }
        CrmCustomerBase customerBase = customerBaseService.getById(sheetBaseVo.getCustomerId());
        if (Objects.isNull(customerBase)) {
            return;
        }
        sheetBaseVo.setCustomerName(customerBase.getCustomerName());
        sheetBaseVo.setCustomerCode(customerBase.getCustomerCode());
        sheetBaseVo.setOriginalCustomerId(customerBase.getCustomerId());
    }

    /**
     * 校验客户私海权限
     *
     * @param id               销售报价单id
     * @param quotationSheetVo 销售报价单信息
     * @return 错误信息
     */
    private IResultCode checkCustomerPermission(Long id, BizSaleQuotationSheetVo quotationSheetVo) {
        if (!BizCommonCheckUtils.isNewOrder(id)) {
            BizSaleQuotationSheetBase saleQuotationSheetBase = getById(id);
            List<Integer> flowStateList = Arrays.asList(PcsFlowStateEnum.EMPTY.getCode(), PcsFlowStateEnum.AGREED.getCode());
            if (Objects.nonNull(saleQuotationSheetBase) && flowStateList.contains(saleQuotationSheetBase.getFlowState())) {
                return null;
            }
        }
        // 报价类型与订单类型口径一致：0-内销 1-出口
        return customerBaseOrderService.checkCustomerPermission(
                quotationSheetVo.getQuotationSheetBaseVo().getCustomerId(),
                quotationSheetVo.getQuotationSheetBaseVo().getQuotationType());
    }

    /**
     * 处理币别符号
     *
     * @param printVo 销售报价单信息
     */
    private void handlerCurrencySymbol(BizSaleQuotationSheetRespVo printVo) {
        BizSaleQuotationSheetBase orderBase = printVo.getQuotationSheetBase();
        String currencySymbol = StringUtils.isBlank(orderBase.getCurrencySymbol()) ? StringUtils.EMPTY : orderBase.getCurrencySymbol();
        if (CollUtil.isNotEmpty(printVo.getQuotationProducts())) {
            printVo.getQuotationProducts().forEach(product -> product.setCurrencySymbol(currencySymbol));
        }
        if (CollUtil.isNotEmpty(printVo.getQuotationExpenses())) {
            printVo.getQuotationExpenses().forEach(cost -> cost.setCurrencySymbol(currencySymbol));
        }
    }
}
