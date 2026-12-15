package com.huake.erp.business.service.inq;

import org.springframework.transaction.annotation.Isolation;

import com.huake.erp.business.service.inq.annotation.InqAggregateWrite;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.dao.inq.InqSaleInquiryMapper;
import com.huake.erp.business.entity.BizChatGroup;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizSaleInquiryProduct;
import com.huake.erp.business.entity.BizSaleQuotationProduct;
import com.huake.erp.business.entity.inq.InqPurInquiryDutyRelation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.entity.inq.InqSaleInquiryPdCount;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.enums.sale.BizInquiryQuotationStatusEnum;
import com.huake.erp.business.service.BizBillRedFlagService;
import com.huake.erp.business.service.BizChatGroupService;
import com.huake.erp.business.util.PackageCalcUtil;
import com.huake.erp.business.vo.req.BizDomesticOrderProductAdd;
import com.huake.erp.business.vo.req.BizPrintQuotationListReqVo;
import com.huake.erp.business.vo.req.BizProductHistoricalPriceReqVo;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryBaseVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryInquirerVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryPageReqVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryParticipantVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryPdCountInsertVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryProductAttachVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryProductQuotationReqVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryProductSpuInsertVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryProductSpuVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryRecommendReqVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryRecommendVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryStatusVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryUpsertVo;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryVo;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.business.vo.resp.BizGenerateInquiryQuotationVo;
import com.huake.erp.business.vo.resp.BizGenerateSaleQuotationVo;
import com.huake.erp.business.vo.resp.inq.BizGenerateDomesticOrderVo;
import com.huake.erp.business.vo.resp.inq.BizGenerateExportOrderVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryPageRespVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryPrintVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryProductVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryRespVo;
import com.huake.erp.business.vo.resp.inq.InqSaleQuotationOptionVo;
import com.huake.erp.business.vo.resp.inq.InqSaleQuotationProductOptionRespVo;
import com.huake.erp.business.vo.resp.inq.InquiryProductHistoricalPricePageVo;
import com.huake.erp.business.vo.resp.inq.InquiryProductHistoricalPriceVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.PrintQuotationContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.service.CrmCustomerDetailService;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.log.enums.FieldChangeActionType;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.annotation.FieldChangeLog;
import com.huake.erp.model.base.annotation.FieldType;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.model.system.enums.SupportCurrencyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.system.entity.SysMeteringUnit;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.vo.req.ProductPageSelVo;
import com.huake.erp.product.vo.resp.ProductSpuListResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.SysExchangeRateService;
import com.huake.erp.system.service.SysFieldChangeLogService;
import com.huake.erp.system.service.SysMeteringUnitService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysUserAuthScopeService;
import com.huake.erp.user.service.SysUserCommonService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.service.WmsOrderTraceService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestBody;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 销售询价表 服务实现类
 *
 * @author heyangyang
 * @since 2026-01-08
 */
@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.INQ_SALE_INQUIRY, dataCode = "InqSaleInquiry")
@FileObjTypeData(objType = {FileObjTypeEnum.INQ_SALE_PD_IMG, FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG})
public class InqSaleInquiryService extends ServiceImpl<InqSaleInquiryMapper, InqSaleInquiry> implements IBizPrintService, IFileObjService {

    @Resource
    private SysUserAuthScopeService sysUserAuthScopeService;
    @Resource
    private InqInquiryPersonService inqInquiryPersonService;
    @Resource
    private InqChatGroupMessageService inqChatGroupMessageService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private InqSaleInquiryProductSpuService inqSaleInquiryProductSpuService;
    @Resource
    private InqSaleInquiryPdCountService inqSaleInquiryPdCountService;
    @Resource
    private SysExchangeRateService exchangeRateService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private InqPurInquirySheetService inquirySheetService;
    @Resource
    private InqSaleInquiryPermissionService inqSaleInquiryPermissionService;
    @Resource
    private InqPurInquiryProductQuotationService inqPurInquiryProductQuotationService;
    @Resource
    private InqPurInquirySheetService inqPurInquirySheetService;
    @Resource
    private SysUserCommonService sysUserCommonService;
    @Resource
    private InqPurInquiryProductSpuRecommendService inqPurInquiryProductSpuRecommendService;
    @Resource
    private BizChatGroupService bizChatGroupService;
    @Resource
    private InqSaleInquiryChangeService inqSaleInquiryChangeService;
    @Resource
    private InqSaleInquiryMessageService inqSaleInquiryMessageService;
    @Resource
    private InqInquiryMessageCountService inqInquiryMessageCountService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysOrganizationService sysOrganizationService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private InqPurInquiryQuotationPackageService inqPurInquiryQuotationPackageService;
    @Resource
    private SysFieldChangeLogService fieldChangeLogService;
    @Resource
    private InqPurInquiryProductSpuService inqPurInquiryProductSpuService;
    @Resource
    private SysMeteringUnitService sysMeteringUnitService;
    @Resource
    private InqPurInquiryDutyRelationService inqPurInquiryDutyRelationService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private BizBillRedFlagService bizBillRedFlagService;
    @Resource
    private InqSaleInquiryPartialService inqSaleInquiryPartialService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmCustomerDetailService crmCustomerDetailService;

    /**
     * 分页数据查询
     *
     * @param reqVo 查询参数
     * @return
     */
    public BaseResult<Page<InqSaleInquiryPageRespVo>> page(@RequestBody InqSaleInquiryPageReqVo reqVo) {
        setParamData(reqVo);
        Page<InqSaleInquiryPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<InqSaleInquiryPageRespVo> pageData = baseMapper.page(page, reqVo);
        suppleData(page.getRecords());
        return BaseResult.ofSuccess(pageData);
    }

    /**
     * 新增销售询价单信息
     *
     * @param reqVo 新增参数
     * @return BaseResult
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.INQ_SALE_INQUIRY, operateType = BizOrderOperateTypeEnum.INSERT)
    @FieldChangeLog(entityName = "InqSaleInquiry", actionType = "CREATE", actionTitle = "action.InqSaleInquiry.create")
    public BaseResult<Long> insert(InqSaleInquiryUpsertVo reqVo) {
        // 校验数据是否满足条件
        if (BooleanUtil.isTrue(reqVo.getWholeInquiry())) {
            checkInsertBaseInquiry(reqVo);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        // 基础信息增加
        InqSaleInquiry inquiryBase = getInquiryBase(reqVo.getBase(), user);
        save(inquiryBase);
        // 参与人信息增加
        inqInquiryPersonService.saveInquiryPerson(reqVo.getBase(), inquiryBase.getInquiryId(), user);
        // 新增产品信息
        inqSaleInquiryProductSpuService.saveInquiryProductSpu(reqVo.getProductList(), inquiryBase.getInquiryId(), user);

        // 增加溯源记录
        wmsOrderTraceService.insert(BizSourceBillTypeEnum.INQ_SALE_INQUIRY, inquiryBase.getInquiryId(), inquiryBase.getSheetCode(), null);
        //清空产品清单
//        pdShoppingCartService.clearCart();

        // 是否询价
        if (BooleanUtil.isTrue(reqVo.getWholeInquiry())) {
            // 初始化聊天群组
            initChatGroup(inquiryBase);
            inquirySheetService.generatePurInquiry(inquiryBase.getInquiryId(), null);
            // 整单询价：按询价数量自动补齐报价行（已存在相同数量+单位的报价行不重复新增）
            inquirySheetService.syncPdCountRows(inquiryBase.getInquiryId(), null);
        }
        return BaseResult.ofSuccess(inquiryBase.getInquiryId());
    }

    /**
     * 编辑销售询价单信息 (需要记录日志，准备按照触发式保存的方式记录数据)
     *
     * @param reqVo 编辑参数
     * @return BaseResult
     */
    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(sales = "#p0.base.inquiryId", salesAction = true, allowQuotationDelete = true)
    public BaseResult<?> edit(InqSaleInquiryUpsertVo reqVo) {
        InqSaleInquiryBaseVo base = reqVo.getBase();
        InqSaleInquiry inqSaleInquiry = inqSaleInquiryPermissionService.getInqSaleInquiryById(base.getInquiryId());

        setCustomerInfo(reqVo);
        // 更新询价单基础信息
        BaseResult<?> baseResult = editBase(base);
        if (!baseResult.isSuccess()) {
            throw new ServiceException(baseResult.errorCode(), baseResult.getArgs());
        }

        // 更新产品信息
        BaseResult<?> productResult = editProduct(base, reqVo.getProductList());
        if (!productResult.isSuccess()) {
            throw new ServiceException(productResult.errorCode(), productResult.getArgs());
        }

        if (Objects.nonNull(inqSaleInquiry.getPurInquiryId()) && inqSaleInquiry.getPurInquiryId().compareTo(NumberConstants.LONG_ZERO) > 0) {
            LambdaUpdateWrapper<InqPurInquirySheet> updateWrapper = new LambdaUpdateWrapper<InqPurInquirySheet>()
                    .set(InqPurInquirySheet::getCustomerId, base.getCustomerId())
                    .set(InqPurInquirySheet::getOriginalCustomerId, base.getCustomerId())
                    .set(InqPurInquirySheet::getCustomerCode, base.getCustomerCode())
                    .set(InqPurInquirySheet::getCountryId, base.getCountryId())
                    .set(InqPurInquirySheet::getCountryName, base.getCountryName())
                    .eq(InqPurInquirySheet::getInquiryId, inqSaleInquiry.getPurInquiryId());
            inqPurInquirySheetService.update(updateWrapper);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 整单整价
     *
     * @param inquiryVo 询价信息
     * @return BaseResult
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> inquiry(InqSaleInquiryVo inquiryVo) {
        // 数据校验
        Long inquiryId = inquiryVo.getInquiryId();
        InqSaleInquiry inqSaleInquiry = inqSaleInquiryPermissionService.getInqSaleInquiryById(inquiryVo.getInquiryId());
        checkEditInquiry(inquiryVo, inqSaleInquiry);
        // 初始化聊天群组
        initChatGroup(inqSaleInquiry);
        SecurityUserInfo user = SecurityUtil.getUser();
        // 整单询价
        String actionTitle = "action.InqSaleInquiry.inquiryWhole";
        String detailIdentifier = "";
        if (CollUtil.isEmpty(inquiryVo.getInquiryProductIdList())) {
            inquirySheetService.generatePurInquiry(inquiryId, null);
            // 整单询价：补齐询价数量变化导致缺失的报价行
            inquirySheetService.syncPdCountRows(inquiryId, null);
        } else {
            Long firstProductId = inquiryVo.getInquiryProductIdList().get(0);
            inquirySheetService.generatePurInquiry(inquiryId, firstProductId);
            // 部分询价：按询价产品当前数量补齐缺失报价行
            inquirySheetService.syncPdCountRows(inquiryId, CollUtil.toList(firstProductId));
            InqSaleInquiryProductSpu productSpu = inqPurInquiryProductSpuService.queryDetailById(firstProductId);
            actionTitle = "action.InqSaleInquiry.inquiryPartial";
            detailIdentifier = fieldChangeLogService.translateFieldLabel("询价产品为", "field.inquiry.productName") + productSpu.getPdCnName();
        }

        // 手动记录操作日志
        SysFieldChangeLog changeLog = new SysFieldChangeLog();
        changeLog.setEntityId(inquiryId);
        changeLog.setEntityName(FieldChangeLogEntityEnum.INQ_SALE_INQUIRY.getEntityName());
        changeLog.setDetailIdentifier(detailIdentifier);
        changeLog.setActionType(FieldChangeActionType.UPDATE.getCode());
        changeLog.setActionTitle(actionTitle);
        changeLog.fillField("inquiry", "询价", "field.inquiry.inquiry", FieldType.STRING);
        fieldChangeLogService.recordOperationLog(SimpleUserInfo.from(user), changeLog);

        // 更新询价单更新时间
        inqSaleInquiryChangeService.updateInqSaleInquiryUpdateTime(inquiryId);
        return BaseResult.ofSuccess(inquiryId);
    }

    /**
     * 销售询价单推荐产品询价
     *
     * @param recommendVo 询价信息
     * @return BaseResult
     */
    public BaseResult<Long> inquiryRecommend(InqSaleInquiryRecommendVo recommendVo) {
        InqSaleInquiry inqSaleInquiry = inqSaleInquiryPermissionService.getInqSaleInquiryById(recommendVo.getInquiryId());
        InqPurInquirySheet inqPurInquirySheet = inqPurInquirySheetService.getById(inqSaleInquiry.getPurInquiryId());
        // 获取推荐产品信息
        InqPurInquiryProductSpuRecommend recommend = inqPurInquiryProductSpuRecommendService.getById(recommendVo.getRecommendProductId());
        if (ObjectUtil.hasNull(inqPurInquirySheet, recommend)) {
            log.info("无采购询价单信息/推荐产品,不发消息");
            return BaseResult.ofSuccess();
        }
        Map<Long, List<InqPurInquiryDutyRelation>> dutyRelationMap = inqPurInquiryDutyRelationService.responsibleMap(Collections.singletonList(recommend.getInquiryProductId()));
        if (CollUtil.isEmpty(dutyRelationMap)) {
            log.info("无采购负责人信息,不发消息");
            return BaseResult.ofSuccess();
        }
        List<Long> userIdList = dutyRelationMap.values().stream().flatMap(List::stream).map(InqPurInquiryDutyRelation::getUserId).distinct().toList();
        List<SysUser> users = sysUserQueryService.getUserByIds(userIdList);
        SecurityUserInfo originalUser = SecurityUtil.getUser().getOriginalUser();
        inqChatGroupMessageService.sendPurInquiryChatMessage(inqPurInquirySheet, originalUser, users, recommend.getPdCnName(), 1);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改已询价产品信息后发送聊天消息
     * 给参与人以及采购负责人发送消息
     *
     * @param inqSaleInquiryProductSpuId 询价单产品ID
     */
    public void inquiryProductUpdateMsg(Long inqSaleInquiryProductSpuId) {
        InqSaleInquiryProductSpu product = inqSaleInquiryProductSpuService.getById(inqSaleInquiryProductSpuId);
        if (product != null) {
            inquiryProductsUpdateMsg(List.of(product));
        }
    }

    /**
     * 同一销售询价单的批量产品变化合并通知，数据库资料统一读取。
     *
     * @param products 本次已保存的产品
     */
    public void inquiryProductsUpdateMsg(List<InqSaleInquiryProductSpu> products) {
        List<InqSaleInquiryProductSpu> inquired = products.stream().filter(row -> Boolean.TRUE.equals(row.getIsInquired())).toList();
        if (inquired.isEmpty()) {
            return;
        }
        InqSaleInquiryProductSpu first = inquired.get(0);
        if (inquired.stream().anyMatch(row -> !Objects.equals(row.getSaleInquiryId(), first.getSaleInquiryId())
                || !Objects.equals(row.getPurInquiryId(), first.getPurInquiryId()))) {
            throw new ServiceException(InqErrorCode.E92099);
        }
        InqPurInquirySheet head = inqPurInquirySheetService.getById(first.getPurInquiryId());
        List<SysUser> participants = inqInquiryPersonService.getParticipantList(first.getSaleInquiryId(), null);
        Map<Long, List<InqPurInquiryDutyRelation>> duties = inqPurInquiryDutyRelationService.responsibleMap(
                inquired.stream().map(InqSaleInquiryProductSpu::getInquiryProductId).toList());
        Set<Long> users = participants.stream().map(SysUser::getUserId).collect(Collectors.toSet());
        duties.values().stream().flatMap(List::stream).map(InqPurInquiryDutyRelation::getUserId).forEach(users::add);
        List<SysUser> receivers = sysUserQueryService.getUserByIds(users);
        String codes = inquired.stream().map(InqSaleInquiryProductSpu::getPdCode).filter(Objects::nonNull).collect(Collectors.joining("、"));
        String names = inquired.stream().map(InqSaleInquiryProductSpu::getPdCnName).filter(Objects::nonNull).collect(Collectors.joining("、"));
        inqChatGroupMessageService.sendSaleInquiryChatMessage(head, SecurityUtil.getUser().getOriginalUser(), receivers,
                InqChatGroupMessageService.INQUIRY_PRODUCT_CHANGE_CHAT_MESSAGE, codes, names);
    }

    /**
     * 销售询价单生成下游产品选择
     * 仅显示：已建档 + 销售指导价不为空 + 填写了单价的产品及报价
     *
     * @param inquiryId 询价单ID
     * @return 可选产品列表
     */
    public BaseResult<List<InqSaleQuotationProductOptionRespVo>> generateProductOption(Long inquiryId) {
        return getProductInfo(inquiryId, true, null);
    }

    /**
     * 获取销售询价单报价产品信息
     * 与 generateQuotationProductOption 的区别是：也查询未建档的产品
     *
     * @param inquiryId      询价单ID
     * @param createTimeSort 产品排序方向：asc-正序（默认） desc-倒序，与详情页产品列表当前排序一致
     * @return 产品列表
     */
    public BaseResult<List<InqSaleQuotationProductOptionRespVo>> getProductInfo(Long inquiryId, String createTimeSort) {
        return getProductInfo(inquiryId, false, createTimeSort);
    }

    /**
     * 销售询价单生成下游产品选择（内部实现）
     *
     * @param inquiryId      询价单ID
     * @param filterByPdId   是否过滤未建档产品（pdId为空的产品）
     * @param createTimeSort 产品排序方向：asc-正序（默认） desc-倒序
     * @return 可选产品列表
     */
    public BaseResult<List<InqSaleQuotationProductOptionRespVo>> getProductInfo(Long inquiryId, boolean filterByPdId, String createTimeSort) {
        // 校验询价单是否存在
        InqSaleInquiry inqSaleInquiry = inqSaleInquiryPermissionService.getInqSaleInquiryById(inquiryId);
        // 校验：未报价
        if (Objects.equals(inqSaleInquiry.getQuotationStatus(), BizInquiryQuotationStatusEnum.NO_QUOTATION.getValue())) {
            return BaseResult.ofFail(InqErrorCode.E92081);
        }
        // 查询销售询价单产品信息(不含失效产品)，排序方向与详情页产品列表一致（默认正序：最早添加在前）
        boolean descSort = "desc".equalsIgnoreCase(createTimeSort);
        LambdaQueryWrapper<InqSaleInquiryProductSpu> queryWrapper = new LambdaQueryWrapper<InqSaleInquiryProductSpu>()
                .eq(InqSaleInquiryProductSpu::getSaleInquiryId, inquiryId)
                .notIn(InqSaleInquiryProductSpu::getIsQuoted, 2)
                .orderBy(true, !descSort, InqSaleInquiryProductSpu::getCreateTime)
                .orderBy(true, !descSort, InqSaleInquiryProductSpu::getInquiryProductId);
        List<InqSaleInquiryProductSpu> productSpuList = inqSaleInquiryProductSpuService.list(queryWrapper);
        if (CollUtil.isEmpty(productSpuList)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        // 获取产品ID列表
        List<Long> pdInfoIds = productSpuList.stream().map(InqSaleInquiryProductSpu::getInquiryProductId).collect(Collectors.toList());
        // 校验：部分报价/已报价但产品都未建档
        if (Objects.equals(inqSaleInquiry.getQuotationStatus(), BizInquiryQuotationStatusEnum.PARTIAL_QUOTATION.getValue())
                || Objects.equals(inqSaleInquiry.getQuotationStatus(), BizInquiryQuotationStatusEnum.ALL_QUOTATION.getValue())) {
            // 查询已报价且已建档的产品数量
            long archivedCount = inqSaleInquiryProductSpuService.count(new LambdaQueryWrapper<InqSaleInquiryProductSpu>()
                    .eq(InqSaleInquiryProductSpu::getSaleInquiryId, inquiryId)
                    .eq(InqSaleInquiryProductSpu::getIsQuoted, BizInquiryProductQuotationStatusEnum.QUOTED.getValue())
                    .isNotNull(InqSaleInquiryProductSpu::getPdId));
            if (archivedCount == 0) {
                // 报价产品里不含建档产品时校验推荐产品是否含建档产品，如果推荐产品里也不含则不能生成下游
                long recommentCount = inqPurInquiryProductSpuRecommendService.count(new LambdaQueryWrapper<InqPurInquiryProductSpuRecommend>()
                        .in(InqPurInquiryProductSpuRecommend::getInquiryProductId, pdInfoIds)
                        .isNotNull(InqPurInquiryProductSpuRecommend::getPdId));
                if (recommentCount == 0) {
                    return BaseResult.ofFail(InqErrorCode.E92082);
                }
            }
        }
        // === 校验逻辑结束 ===
        // 查询询价产品报价结果
        Map<Long, List<InqPurInquiryProductQuotation>> quotationMap = inqPurInquiryProductQuotationService.quotationInfosMapByPdInfoIds(pdInfoIds);
        // 查询推荐产品列表，按主键升序与列表保持一致
        List<InqPurInquiryProductSpuRecommend> recommendProductList = inqPurInquiryProductSpuRecommendService.list(
                new LambdaQueryWrapper<InqPurInquiryProductSpuRecommend>().in(InqPurInquiryProductSpuRecommend::getInquiryProductId, pdInfoIds)
                        .isNotNull(InqPurInquiryProductSpuRecommend::getPdId)
                        .orderByAsc(InqPurInquiryProductSpuRecommend::getId));
        // 按询价产品ID分组
        Map<Long, List<InqPurInquiryProductSpuRecommend>> recommendProductMap = CollUtil.isEmpty(recommendProductList) ? new HashMap<>() :
                recommendProductList.stream().collect(Collectors.groupingBy(InqPurInquiryProductSpuRecommend::getInquiryProductId));
        // 查询推荐产品报价结果
        List<Long> recommendProductIds = recommendProductList.stream().map(InqPurInquiryProductSpuRecommend::getId).collect(Collectors.toList());
        Map<Long, List<InqPurInquiryProductQuotation>> recommendQuotationMap = inqPurInquiryProductQuotationService.quotationInfosMapByPdInfoIds(recommendProductIds);
        // 组装返回结果
        List<InqSaleQuotationProductOptionRespVo> resultList = new ArrayList<>();
        for (InqSaleInquiryProductSpu productSpu : productSpuList) {
            // 组装产品选项VO
            InqSaleQuotationProductOptionRespVo respVO = new InqSaleQuotationProductOptionRespVo();
            respVO.setInquiryId(inquiryId);
            respVO.setPdId(productSpu.getPdId());
            respVO.setInquiryProductId(productSpu.getInquiryProductId());
            respVO.setPdCnName(productSpu.getPdCnName());
            respVO.setPdCode(productSpu.getPdCode());
            respVO.setSpecsCnName(productSpu.getSpecsCnName());
            respVO.setPdCnModel(productSpu.getPdCnModel());
            respVO.setCurrencyId(inqSaleInquiry.getCurrencyId());
            respVO.setCurrencyName(inqSaleInquiry.getCurrencyName());
            // 获取询价产品的报价
            List<InqPurInquiryProductQuotation> quotations = quotationMap.get(productSpu.getInquiryProductId());
            if (CollUtil.isNotEmpty(quotations)) {
                // 如果需要过滤，则添加pdId不为空的条件
                if (filterByPdId) {
                    if (Objects.nonNull(productSpu.getPdId())) {
                        // 过滤有单价和有销售指导价的报价
                        quotations = quotations.stream().filter(q -> q.getUnitPrice() != null && q.getSaleGuidancePrice() != null).collect(Collectors.toList());
                        // 转换报价信息
                        respVO.setQuotationList(buildQuotationOptionList(quotations));
                    }
                } else {
                    // 转换报价信息
                    respVO.setQuotationList(buildQuotationOptionList(quotations));
                }
            }
            // 组装推荐产品列表
            List<InqPurInquiryProductSpuRecommend> recommendProducts = recommendProductMap.get(productSpu.getInquiryProductId());
            if (CollUtil.isNotEmpty(recommendProducts)) {
                List<InqSaleQuotationProductOptionRespVo> recommendList = new ArrayList<>();
                for (InqPurInquiryProductSpuRecommend recommend : recommendProducts) {
                    List<InqPurInquiryProductQuotation> recQuotations = recommendQuotationMap.getOrDefault(recommend.getId(), new ArrayList<>());
                    if (filterByPdId) {
                        // 过滤有单价和有销售指导价的报价
                        recQuotations = recQuotations.stream().filter(q -> q.getUnitPrice() != null && q.getSaleGuidancePrice() != null).toList();
                    }
                    // 推荐产品也需要有报价才显示
                    if (CollUtil.isEmpty(recQuotations)) {
                        continue;
                    }
                    InqSaleQuotationProductOptionRespVo recVO = new InqSaleQuotationProductOptionRespVo();
                    recVO.setInquiryId(inquiryId);
                    recVO.setPdId(recommend.getPdId());
                    recVO.setInquiryProductId(recommend.getId());
                    recVO.setPdCnName(recommend.getPdCnName());
                    recVO.setPdCode(recommend.getPdCode());
                    recVO.setSpecsCnName(recommend.getSpecsCnName());
                    recVO.setPdCnModel(recommend.getPdCnModel());
                    recVO.setCurrencyId(inqSaleInquiry.getCurrencyId());
                    recVO.setCurrencyName(inqSaleInquiry.getCurrencyName());
                    recVO.setQuotationList(buildQuotationOptionList(recQuotations));
                    if (filterByPdId) {
                        if (Objects.nonNull(recommend.getPdId())) {
                            recommendList.add(recVO);
                        }
                    } else {
                        recommendList.add(recVO);
                    }
                }
                respVO.setRecommendList(recommendList);
            }
            // 询价产品无报价且无推荐产品报价则跳过
            if (CollUtil.isEmpty(respVO.getQuotationList()) && CollUtil.isEmpty(respVO.getRecommendList())) {
                continue;
            }
            resultList.add(respVO);
        }

        return BaseResult.ofSuccess(resultList);
    }

    /**
     * 构建报价选项列表
     *
     * @param quotations 报价信息列表
     * @return 报价选项VO列表
     */
    private List<InqSaleQuotationOptionVo> buildQuotationOptionList(List<InqPurInquiryProductQuotation> quotations) {
        if (CollUtil.isEmpty(quotations)) {
            return new ArrayList<>();
        }
        // 与产品列表保持一致：按供货商升序、数量升序（为空排最前）
        quotations = quotations.stream()
                .sorted(Comparator
                        .comparing(InqPurInquiryProductQuotation::getSupplierId, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(InqPurInquiryProductQuotation::getPdNumber, Comparator.nullsFirst(Comparator.naturalOrder())))
                .collect(Collectors.toList());

        List<InqSaleQuotationOptionVo> quotationList = new ArrayList<>();
        for (InqPurInquiryProductQuotation quotation : quotations) {
            InqSaleQuotationOptionVo optionVo = new InqSaleQuotationOptionVo();
            optionVo.setId(quotation.getId());
            optionVo.setPdNumber(quotation.getPdNumber());
            optionVo.setMeterUnitName(quotation.getMeterUnitName());
            optionVo.setSaleGuidancePrice(quotation.getSaleGuidancePrice());
            optionVo.setUnitPrice(quotation.getUnitPrice());
            optionVo.setQuotationValidity(quotation.getQuotationValidity());
            optionVo.setDeliveryCycle(quotation.getDeliveryCycle());
            optionVo.setPurchaseRemark(quotation.getPurchaseRemark());
            optionVo.setPurchaseQuoterId(quotation.getPurchaseQuoterId());
            optionVo.setPurchaseQuoterName(quotation.getPurchaseQuoterName());
            quotationList.add(optionVo);
        }
        return quotationList;
    }

    /**
     * 销售询价单生成报价单
     *
     * @param inquiryProducts 询价单产品列表
     * @return
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BaseResult<BizGenerateSaleQuotationVo> generationSaleQuotation(Long inquiryId, List<BizSaleInquiryProduct> inquiryProducts) {
        if (CollUtil.isEmpty(inquiryProducts)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }

        // 校验询价单是否存在
        InqSaleInquiry inqSaleInquiry = inqSaleInquiryPermissionService.getInqSaleInquiryById(inquiryId);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();

        BizGenerateSaleQuotationVo resultVo = new BizGenerateSaleQuotationVo();
        resultVo.setId(IdWorker.getId());
        resultVo.setSourceOrderId(inquiryId);
        resultVo.setSourceOrderCode(inqSaleInquiry.getSheetCode());
        resultVo.setCustomerId(inqSaleInquiry.getCustomerId());
        resultVo.setOriginalCustomerId(inqSaleInquiry.getOriginalCustomerId());
        resultVo.setCustomerCode(inqSaleInquiry.getCustomerCode());
        resultVo.setCustomerName(inqSaleInquiry.getCustomerName());
        resultVo.setCountryName(inqSaleInquiry.getCountryName());
        resultVo.setDeliveryDate(inqSaleInquiry.getDeliveryDate());
        resultVo.setDeliveryDateType(inqSaleInquiry.getDeliveryDateType());
        resultVo.setDeliveryDay(inqSaleInquiry.getDeliveryDay());
        resultVo.setPreparedBy(simpleUser.getUserId());
        resultVo.setPreparedName(simpleUser.getRealName());

        resultVo.setSettlementMethodId(inqSaleInquiry.getSettlementMethodId());
        resultVo.setAbbreviation(inqSaleInquiry.getAbbreviation());
        resultVo.setSettlementMethodCnName(inqSaleInquiry.getSettlementMethodCnName());

        List<Long> pdIds = inquiryProducts.stream()
                .map(BizSaleInquiryProduct::getPdId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (CollUtil.isEmpty(pdIds)) {
            return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
        }

        // 从数据库查询报价信息（使用主键id查询）
        List<Long> inquiryProductIds = inquiryProducts.stream().map(BizSaleInquiryProduct::getId).filter(Objects::nonNull).collect(Collectors.toList());
        Map<Long, InqPurInquiryProductQuotation> quotationMap =
                inqPurInquiryProductQuotationService.listByIds(inquiryProductIds).stream().collect(Collectors.toMap(InqPurInquiryProductQuotation::getId, q -> q, (a, b) -> a));

        // 组装产品信息
        ProductPageSelVo productPageSelVo = new ProductPageSelVo();
        productPageSelVo.setOrgId(simpleUser.getOrgId());
        productPageSelVo.setPdIds(pdIds);
        List<ProductSpuListResp> pdProducts = pdInfoSpuService.getBaseMapper().findPdSpuPage(productPageSelVo);
        Map<Long, ProductSpuListResp> spuListRespMap = pdProducts.stream().collect(Collectors.toMap(ProductSpuListResp::getPdId, Function.identity()));

        List<BizSaleQuotationProduct> quotationProducts = new ArrayList<>();
        List<BizGenerateInquiryQuotationVo> inquiryQuotations = new ArrayList<>();
        for (BizSaleInquiryProduct inquiryProduct : inquiryProducts) {
            if (Objects.isNull(inquiryProduct.getPdId())) {
                continue;
            }

            inquiryQuotations.add(new BizGenerateInquiryQuotationVo(inquiryProduct.getId(), inquiryProduct.getPdId(), inquiryId, BizSourceBillTypeEnum.SALES_QUOTATION_SHEET.getValue()));
            BizSaleQuotationProduct quotationProduct = new BizSaleQuotationProduct();
            ProductSpuListResp pdInfoSpu = spuListRespMap.get(inquiryProduct.getPdId());
            if (Objects.nonNull(pdInfoSpu)) {
                BeanUtil.copyProperties(pdInfoSpu, quotationProduct);
            }

            // 从数据库报价结果获取价格和数量
            InqPurInquiryProductQuotation quotation = quotationMap.get(inquiryProduct.getId());
            if (quotation != null) {
                quotationProduct.setUnitPrice(settingAmountFormat(quotation.getUnitPrice()));
                if (quotation.getPdNumber() != null) {
                    quotationProduct.setPdNum(quotation.getPdNumber());
                    // 金额 = 单价 × 数量
                    if (quotation.getUnitPrice() != null) {
                        quotationProduct.setOrderPrice(settingAmountFormat(quotationProduct.getUnitPrice().multiply(quotation.getPdNumber())));
                    }
                }
                // 若产品没有计量单位，从报价结果取
                if (CharSequenceUtil.isBlank(quotationProduct.getMeterUnitName())) {
                    quotationProduct.setMeterUnitName(quotation.getMeterUnitName());
                }
            }
            quotationProducts.add(quotationProduct);
        }
        // 设置产品主图
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(quotationProducts, BizSaleQuotationProduct::getPdId, "pdMainPath");
        resultVo.setQuotationProducts(quotationProducts);
        resultVo.setInquiryQuotationVos(inquiryQuotations);
        return BaseResult.ofSuccess(resultVo);
    }

    /**
     * 设置参数
     *
     * @param reqVo 请求参数
     */
    public void setParamData(InqSaleInquiryPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setUserId(user.getUserId());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserIdsPermission(Collections.singletonList(user.getUserId()));
        if (Objects.nonNull(reqVo.getType()) && reqVo.getType() == 2) {
            if (user.isOrgGeneralManager()) {
                reqVo.setUserIdsPermission(null);
            } else {
                Set<Long> userIdsPermission = sysUserAuthScopeService.getScopeAsLeaderWithSub(user.getOrgId(), user.getUserId());
                userIdsPermission.add(user.getUserId());
                reqVo.setUserIdsPermission(userIdsPermission.stream().toList());
            }
        }
        if (ObjectUtil.isNotNull(reqVo.getSheetTimeEnd())) {
            reqVo.setSheetTimeEnd(DateUtil.endOfDay(reqVo.getSheetTimeEnd()));
        }
    }

    /**
     * 填充数据
     *
     * @param records 页面返回数据
     */
    private void suppleData(List<InqSaleInquiryPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        // 参与人设置
        inqInquiryPersonService.setParticipantName(records, InqSaleInquiryPageRespVo::getInquiryId, InqSaleInquiryPageRespVo::setParticipantNames, BizSourceBillTypeEnum.INQ_SALE_INQUIRY);
        // 创建人名称
        sysUserCommonService.setUserName(records, InqSaleInquiryPageRespVo::getCreateBy, InqSaleInquiryPageRespVo::setCreateName);
        List<Long> inquiryIdList = records.stream().map(InqSaleInquiryPageRespVo::getInquiryId).toList();
        // 2026-01-07 销售询价单未读消息数
        Map<Long, Integer> unreadCountMap = inqInquiryMessageCountService.unreadCountMap(SecurityUtil.getUser(), inquiryIdList);
        for (InqSaleInquiryPageRespVo r : records) {
            r.setUnreadMessageCount(unreadCountMap.getOrDefault(r.getInquiryId(), 0));
        }
    }

    /**
     * 获取销售询价单基础信息
     *
     * @param base 基础参数
     * @param user 当前用户
     */
    private InqSaleInquiry getInquiryBase(InqSaleInquiryBaseVo base, SecurityUserInfo user) {
        InqSaleInquiry inqSaleInquiry = BeanUtil.copyProperties(base, InqSaleInquiry.class);
        inqSaleInquiry.setOriginalCustomerId(base.getCustomerId());
        inqSaleInquiry.setCreateBy(user.getOriginalUser().getUserId());
        inqSaleInquiry.setCreateTime(new Date());
        inqSaleInquiry.setUpdateBy(user.getOriginalUser().getUserId());
        inqSaleInquiry.setUpdateTime(new Date());
        inqSaleInquiry.setOrgId(user.getOrgId());
        inqSaleInquiry.setTenantId(user.getTenantId());
        inqSaleInquiry.setInquiryId(IdWorker.getId());
        inqSaleInquiry.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        inqSaleInquiry.setQuotedProductCount(NumberConstants.ZERO);
        inqSaleInquiry.setQuotationStatus(BizInquiryQuotationStatusEnum.NO_QUOTATION.getValue());
        inqSaleInquiry.setSheetStatus(BizOrderStatusEnum.EXECUTE.getValue());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.INQ_SALE_INQUIRY,
                BizSourceBillTypeEnum.INQ_SALE_INQUIRY, inqSaleInquiry.getInquiryId(), inqSaleInquiry.getSheetCode(),
                user.getOrgId(), user.getTenantId());
        inqSaleInquiry.setSheetCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        return inqSaleInquiry;
    }

    /**
     * 销售询价单产品历史价查询 数据范围：销售询价单+销售报价单+出口订单+内销订单
     *
     * @param reqVo 请求参数
     * @return 产品历史价VO
     */
    public BaseResult<InquiryProductHistoricalPriceVo> queryHistoricalPrice(BizProductHistoricalPriceReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Page<InquiryProductHistoricalPricePageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());

        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(user.getOrgId());

        // 分页查询
        Page<InquiryProductHistoricalPricePageVo> ipage = inqSaleInquiryProductSpuService.getBaseMapper().queryHistoricalPrice(page, reqVo);
        List<InquiryProductHistoricalPricePageVo> records = ipage.getRecords();

        // 获取提交时间
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        Set<String> submitDate = records.stream().map(InquiryProductHistoricalPricePageVo::getSubmitDate)
                .filter(Objects::nonNull).map(sdf::format).collect(Collectors.toSet());

        // 获取币别
        Set<String> currencyNames = records.stream()
                .map(InquiryProductHistoricalPricePageVo::getCurrencyName)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        if (CollUtil.isNotEmpty(records) && CollUtil.isNotEmpty(submitDate)) {
            // 本位币两跳口径：原币→CNY→本位（CNY 本位组织退化为原一跳，行为不变）
            String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();
            if (!SupportCurrencyEnum.CNY.getCurrencyNameEn().equals(baseCurrency)) {
                currencyNames.add(baseCurrency);
            }
            // 获取对应汇率
            Map<String, BigDecimal> rateMap = exchangeRateService.listBySubmitDateAndCurrency(submitDate, currencyNames);

            // 处理分页数据的本位币金额
            records.forEach(i -> {
                BigDecimal baseAmount = getStandardCurrencyAmount(i, sdf, rateMap, baseCurrency);
                i.setTotalBaseCurrencyAmount(baseAmount.toString());
            });
        }

        InquiryProductHistoricalPriceVo respVo = new InquiryProductHistoricalPriceVo();
        respVo.setPriceRespVoPage(ipage);
        return BaseResult.ofSuccess(respVo);
    }


    /**
     * 计算本位币金额
     */
    private BigDecimal getStandardCurrencyAmount(InquiryProductHistoricalPricePageVo vo, SimpleDateFormat sdf, Map<String, BigDecimal> rateMap, String baseCurrency) {
        Date submitDate = vo.getSubmitDate();
        if (Objects.isNull(submitDate)) {
            submitDate = new Date();
        }
        return CurrencyRateConvertUtil.convertToBaseWithRateMap(
                vo.getCurrencyName(), vo.getTotalProductAmount(), submitDate, sdf, rateMap, baseCurrency);
    }

    /**
     * 判断是否有查看详情的权限
     *
     * @param inqSaleInquiryId 销售询价单id
     * @return 是否有查看详情的权限
     */
    public BaseResult<Boolean> getInqSaleInquiryDetailBool(Long inqSaleInquiryId) {
        try {
            inqSaleInquiryPermissionService.getInqSaleInquiryById(inqSaleInquiryId);
        } catch (Exception e) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 获取详情
     *
     * @param inqSaleInquiryId 销售询价单id
     * @return 详情
     */
    public BaseResult<InqSaleInquiryRespVo> getInqSaleInquiryDetail(Long inqSaleInquiryId) {
        InqSaleInquiry inqSaleInquiry = inqSaleInquiryPermissionService.getInqSaleInquiryById(inqSaleInquiryId);
        InqSaleInquiryRespVo respVo = new InqSaleInquiryRespVo();
        BeanUtils.copyProperties(inqSaleInquiry, respVo);

        // 获取参与人信息
        respVo.setParticipantList(inqInquiryPersonService.getParticipantList(inqSaleInquiryId, null));
        // 设置红旗标
        respVo.setRedFlag(bizBillRedFlagService.getRedFlag(inqSaleInquiryId, BizSourceBillTypeEnum.INQ_SALE_INQUIRY));

        if (Objects.nonNull(inqSaleInquiry.getQuotationValidity())) {
            // 获取晚于报价有效期的产品最晚报价有效期
            respVo.setProductQuotationValidity(inqPurInquiryProductQuotationService.getLastProductQuotationValidity(inqSaleInquiry.getPurInquiryId()));
            if (Objects.nonNull(respVo.getProductQuotationValidity()) && Objects.nonNull(inqSaleInquiry.getQuotationValidity())
                && inqSaleInquiry.getQuotationValidity().compareTo(respVo.getProductQuotationValidity()) > 0) {
                respVo.setProductQuotationValidity(null);
            }
        }
        BizChatGroup chatGroup = bizChatGroupService.selectChatGroupByBillId(inqSaleInquiryId);
        if (Objects.nonNull(chatGroup)) {
            respVo.setChatGroupId(chatGroup.getGroupId());
        }
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 批量删除前校验
     *
     * @param inquiryIdList 询价单id列表
     * @return 删除结果
     */
    public BaseResult<Boolean> deleteBatchCheck(List<Long> inquiryIdList) {
        if (CollUtil.isEmpty(inquiryIdList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_UNSELECTED_DATA);
        }
        List<InqSaleInquiry> inqSaleInquiryList = inqSaleInquiryPermissionService.getInqSaleInquiryByIds(inquiryIdList);
        try {
            checkDelete(inqSaleInquiryList);
        } catch (ServiceException e) {
            return BaseResult.ofSuccessWithErrorCodeI18nKey(e.getResultCode(), Boolean.FALSE);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 批量删除
     *
     * @param inquiryIdList 询价单id列表
     * @return 删除结果
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.INQ_SALE_INQUIRY, operateType = BizOrderOperateTypeEnum.DELETE, ids = "#inquiryIdList")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> deleteBatch(List<Long> inquiryIdList) {
        if (CollUtil.isEmpty(inquiryIdList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_UNSELECTED_DATA);
        }
        List<InqSaleInquiry> inqSaleInquiryList = inqSaleInquiryPermissionService.getInqSaleInquiryByIds(inquiryIdList);
        checkDelete(inqSaleInquiryList);

        List<MessagePushParam> messagePushParams = inqSaleInquiryMessageService.assemblyDeleteInquiryMessage(inqSaleInquiryList);
        // 删除销售询价单数据
        removeByIds(inquiryIdList);
        // 询价单的产品数据删除
        inqSaleInquiryProductSpuService.deleteByInquiryIdList(inquiryIdList);
        // 删除溯源记录
        wmsOrderTraceService.delete(inquiryIdList);
        // 删除采购询价单信息
        inqPurInquirySheetService.deleteByInquiryIds(inquiryIdList);
        //  发送消息
        inqSaleInquiryMessageService.sendDeleteInquiryMessage(messagePushParams);
        return BaseResult.ofSuccess();
    }

    /**
     * 更新销售询价单的询价数量
     *
     * @param inquiryId 询价单id
     */
    public void updateInquiryQuantity(Long inquiryId) {
        InqSaleInquiry inqSaleInquiry = getById(inquiryId);
        if (Objects.isNull(inqSaleInquiry) || Objects.isNull(inqSaleInquiry.getPurInquiryId())) {
            return;
        }
        inqPurInquirySheetService.updateQuoteStatus(inqSaleInquiry.getPurInquiryId(), inqSaleInquiry.getInquiryId());
    }

    /**
     * 新增校验整单询价信息
     *
     * @param reqVo 请求参数
     */
    private void checkInsertBaseInquiry(InqSaleInquiryUpsertVo reqVo) {
        // 校验基础信息是否填写完成
        checkBaseRequiredData(reqVo.getBase());

        // 校验产品必填项信息
        checkProductRequiredData(reqVo.getProductList());
    }

    private void checkEditInquiry(InqSaleInquiryVo inquiryVo, InqSaleInquiry inqSaleInquiry) {
        // 校验基础信息是否填写完成
        checkBaseRequiredData(inqSaleInquiry);

        // 校验产品必填项信息
        checkProductInquiryData(inquiryVo);
    }

    /**
     * 校验基础信息必填项信息
     *
     * @param base 销售询价单基础信息
     */
    private void checkBaseRequiredData(InqSaleInquiry base) {
        if (Objects.isNull(base.getCustomerId())) {
            throw new ServiceException(InqErrorCode.E92016);
        }
    }

    /**
     * 询价产品数据校验
     *
     * @param inquiryVo 询价信息
     */
    private void checkProductInquiryData(InqSaleInquiryVo inquiryVo) {
        List<InqSaleInquiryProductSpu> inqSaleInquiryProductSpuList = inqSaleInquiryProductSpuService.getInqSaleInquiryProductSpuListByInqSaleInquiryVo(inquiryVo);

        // 不存在销售询价产品
        if (CollUtil.isEmpty(inqSaleInquiryProductSpuList)) {
            throw new ServiceException(InqErrorCode.E92071);
        }

        if ((CollUtil.isNotEmpty(inquiryVo.getInquiryProductIdList()) && !Objects.equals(inqSaleInquiryProductSpuList.size(), inquiryVo.getInquiryProductIdList().size()))
                || inqSaleInquiryProductSpuList.stream().anyMatch(i -> Objects.equals(i.getIsQuoted(),
                BizInquiryProductQuotationStatusEnum.INVALID.getValue()))) {
            throw new ServiceException(InqErrorCode.E92074);
        }
        List<Long> productIdList = inqSaleInquiryProductSpuList.stream().map(InqSaleInquiryProductSpu::getInquiryProductId).toList();
        List<InqSaleInquiryProductSpuVo> inqSaleInquiryProductSpuVosResult = BeanUtil.copyToList(inqSaleInquiryProductSpuList, InqSaleInquiryProductSpuVo.class);
        Map<Long, List<InqSaleInquiryPdCount>> pdCountMap = inqSaleInquiryPdCountService.pdMap(productIdList);
        for (InqSaleInquiryProductSpuVo inqSaleInquiryProductSpuVo : inqSaleInquiryProductSpuVosResult) {
            inqSaleInquiryProductSpuVo.setPdCountList(
                    pdCountMap.getOrDefault(inqSaleInquiryProductSpuVo.getInquiryProductId(), new ArrayList<>()));
        }
        checkProductRequiredData(inqSaleInquiryProductSpuVosResult);
    }

    /**
     * 校验产品必填项信息
     *
     * @param productList 询价产品列表
     */
    private void checkProductRequiredData(List<InqSaleInquiryProductSpuVo> productList) {
        if (CollUtil.isEmpty(productList)) {
            throw new ServiceException(InqErrorCode.E92017);
        }

        for (InqSaleInquiryProductSpuVo inqSaleInquiryProductSpuVo : productList) {
            // 校验产品名称是否存在
            if (StringUtils.isBlank(inqSaleInquiryProductSpuVo.getPdCnName())) {
                throw new ServiceException(InqErrorCode.E92018);
            }

            // 单位校验
            if (StringUtils.isBlank(inqSaleInquiryProductSpuVo.getMeterUnitName())) {
                throw new ServiceException(InqErrorCode.E92020);
            }

            // 校验产品信息是否存在
            if (CollUtil.isEmpty(inqSaleInquiryProductSpuVo.getPdCountList())) {
                throw new ServiceException(InqErrorCode.E92019);
            }
            for (InqSaleInquiryPdCount inqSaleInquiryPdCount : inqSaleInquiryProductSpuVo.getPdCountList()) {
                if (Objects.isNull(inqSaleInquiryPdCount.getCount()) || inqSaleInquiryPdCount.getCount().compareTo(BigDecimal.ZERO) <= 0) {
                    throw new ServiceException(InqErrorCode.E92019);
                }
            }
        }
    }

    /**
     * 销售询价单生成出口订单（组装数据）
     * 返回简化结构，用于出口订单新增页面数据填充
     *
     * @param inquiryId       询价单id
     * @param inquiryProducts 询价单产品列表
     * @return 出口订单数据
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BaseResult<BizGenerateExportOrderVo> generationSaleExport(Long inquiryId, List<BizSaleInquiryProduct> inquiryProducts) {
        if (CollUtil.isEmpty(inquiryProducts)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }

        // 校验询价单是否存在
        InqSaleInquiry inqSaleInquiry = inqSaleInquiryPermissionService.getInqSaleInquiryById(inquiryId);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();

        // 组装返回值
        BizGenerateExportOrderVo resultVo = new BizGenerateExportOrderVo();

        // 1. 基础信息
        resultVo.setId(IdWorker.getId());
        // 单据日期：系统当前时间
        resultVo.setDocumentDate(new Date());
        // 客户信息：来自询价单
        resultVo.setCustomerId(inqSaleInquiry.getCustomerId());
        resultVo.setOriginalCustomerId(inqSaleInquiry.getOriginalCustomerId());
        resultVo.setCustomerCode(inqSaleInquiry.getCustomerCode());
        resultVo.setCustomerName(inqSaleInquiry.getCustomerName());
        resultVo.setCustomerCountryName(inqSaleInquiry.getCountryName());
        // 交货日期：来自询价单交期
        resultVo.setDeliveryDate(inqSaleInquiry.getDeliveryDate());
        resultVo.setDeliveryDateType(inqSaleInquiry.getDeliveryDateType());
        resultVo.setDeliveryDay(inqSaleInquiry.getDeliveryDay());
        // 币别：来自询价单
        resultVo.setCurrencyId(inqSaleInquiry.getCurrencyId());
        resultVo.setCurrencyName(inqSaleInquiry.getCurrencyName());
        // 制单人：当前用户
        resultVo.setPreparedBy(simpleUser.getUserId());
        resultVo.setPreparedName(simpleUser.getRealName());
        // 来源询价单信息
        resultVo.setSourceOrderId(inquiryId);
        resultVo.setSourceOrderCode(inqSaleInquiry.getSheetCode());

        // 2. 产品信息
        List<Long> pdIds = inquiryProducts.stream().map(BizSaleInquiryProduct::getPdId).filter(Objects::nonNull).distinct().collect(Collectors.toList());

        // 校验产品是否已建档
        if (CollUtil.isEmpty(pdIds)) {
            return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
        }

        // 从数据库查询报价信息（使用主键id查询）
        List<Long> inquiryProductIds = inquiryProducts.stream().map(BizSaleInquiryProduct::getId).filter(Objects::nonNull).collect(Collectors.toList());
        Map<Long, InqPurInquiryProductQuotation> quotationMap =
                inqPurInquiryProductQuotationService.listByIds(inquiryProductIds).stream().collect(Collectors.toMap(InqPurInquiryProductQuotation::getId, q -> q, (a, b) -> a));

        // 组装产品信息
        ProductPageSelVo productPageSelVo = new ProductPageSelVo();
        productPageSelVo.setOrgId(simpleUser.getOrgId());
        productPageSelVo.setPdIds(pdIds);
        List<ProductSpuListResp> pdProducts = pdInfoSpuService.getBaseMapper().findPdSpuPage(productPageSelVo);
        Map<Long, ProductSpuListResp> spuListRespMap = pdProducts.stream().collect(Collectors.toMap(ProductSpuListResp::getPdId, Function.identity()));

        List<BizExportOrderProduct> productList = new ArrayList<>();
        List<BizGenerateInquiryQuotationVo> inquiryQuotations = new ArrayList<>();
        for (BizSaleInquiryProduct inquiryProduct : inquiryProducts) {
            if (Objects.isNull(inquiryProduct.getPdId())) {
                log.info("询价单产品未关联产品，产品名：{}", inquiryProduct.getPdCnName());
                continue;
            }

            inquiryQuotations.add(new BizGenerateInquiryQuotationVo(inquiryProduct.getId(), inquiryProduct.getPdId(), inquiryId, BizSourceBillTypeEnum.EXPORT_ORDER.getValue()));
            // 组装产品信息
            BizExportOrderProduct productVo = new BizExportOrderProduct();
            ProductSpuListResp pdInfoSpu = spuListRespMap.get(inquiryProduct.getPdId());
            if (Objects.nonNull(pdInfoSpu)) {
                BeanUtil.copyProperties(pdInfoSpu, productVo);
            }
            // 从数据库报价结果获取价格和数量
            InqPurInquiryProductQuotation quotation = quotationMap.get(inquiryProduct.getId());
            if (quotation != null) {
                productVo.setUnitPrice(settingAmountFormat(quotation.getUnitPrice()));
                if (quotation.getPdNumber() != null) {
                    productVo.setQuantity(quotation.getPdNumber());
                    // 金额 = 单价 × 数量
                    if (quotation.getUnitPrice() != null) {
                        productVo.setOrderAmount(settingAmountFormat(productVo.getUnitPrice().multiply(quotation.getPdNumber())));
                    }
                }
                // 若产品没有计量单位，从报价结果取
                if (CharSequenceUtil.isBlank(productVo.getMeterUnitName())) {
                    productVo.setMeterUnitName(quotation.getMeterUnitName());
                }
            }

            productList.add(productVo);
        }
        if (CollUtil.isEmpty(productList)) {

            return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
        }
        // 设置产品主图
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(productList, BizExportOrderProduct::getPdId, "pdMainPath");
        resultVo.setProducts(productList);
        resultVo.setInquiryQuotationVos(inquiryQuotations);
        return BaseResult.ofSuccess(resultVo);
    }

    /**
     * 销售询价单生成内销订单（组装数据）
     * 返回简化结构，用于内销订单新增页面数据填充
     *
     * @param inquiryId       询价单id
     * @param inquiryProducts 询价单产品列表
     * @return 内销订单数据
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BaseResult<BizGenerateDomesticOrderVo> generationSaleDomestic(Long inquiryId, List<BizSaleInquiryProduct> inquiryProducts) {
        if (CollUtil.isEmpty(inquiryProducts)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }

        // 校验询价单是否存在
        InqSaleInquiry inqSaleInquiry = inqSaleInquiryPermissionService.getInqSaleInquiryById(inquiryId);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();

        // 组装返回值
        BizGenerateDomesticOrderVo resultVo = new BizGenerateDomesticOrderVo();

        // 1. 基础信息
        resultVo.setId(IdWorker.getId());
        // 单据日期：系统当前时间
        resultVo.setSheetDate(new Date());
        // 客户信息：来自询价单
        resultVo.setCustomerId(inqSaleInquiry.getCustomerId());
        resultVo.setOriginalCustomerId(inqSaleInquiry.getOriginalCustomerId());
        resultVo.setCustomerCode(inqSaleInquiry.getCustomerCode());
        resultVo.setCustomerName(inqSaleInquiry.getCustomerName());
        // 交货日期：来自询价单交期
        resultVo.setDeliveryDate(inqSaleInquiry.getDeliveryDate());
        resultVo.setDeliveryDateType(inqSaleInquiry.getDeliveryDateType());
        resultVo.setDeliveryDay(inqSaleInquiry.getDeliveryDay());
        // 结算方式：来自询价单
        resultVo.setSettlementMethodId(inqSaleInquiry.getSettlementMethodId());
        resultVo.setSettlementMethodName(inqSaleInquiry.getSettlementMethodCnName());
        // 币别：来自询价单
        resultVo.setCurrencyId(inqSaleInquiry.getCurrencyId());
        resultVo.setCurrencyName(inqSaleInquiry.getCurrencyName());
        // 报价人：当前用户
        resultVo.setQuoterId(simpleUser.getUserId());
        resultVo.setQuoterName(simpleUser.getRealName());
        // 来源询价单信息
        resultVo.setSourceInquiryId(inquiryId);
        resultVo.setSourceInquiryCode(inqSaleInquiry.getSheetCode());

        // 2. 产品信息
        List<Long> pdIds = inquiryProducts.stream().map(BizSaleInquiryProduct::getPdId).filter(Objects::nonNull).distinct().collect(Collectors.toList());

        // 校验产品是否已建档
        if (CollUtil.isEmpty(pdIds)) {
            return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
        }

        // 从数据库查询报价信息（使用主键id查询）
        List<Long> inquiryProductIds = inquiryProducts.stream().map(BizSaleInquiryProduct::getId).filter(Objects::nonNull).collect(Collectors.toList());
        Map<Long, InqPurInquiryProductQuotation> quotationMap =
                inqPurInquiryProductQuotationService.listByIds(inquiryProductIds).stream().collect(Collectors.toMap(InqPurInquiryProductQuotation::getId, q -> q, (a, b) -> a));

        // 组装产品信息
        ProductPageSelVo productPageSelVo = new ProductPageSelVo();
        productPageSelVo.setOrgId(simpleUser.getOrgId());
        productPageSelVo.setPdIds(pdIds);
        List<ProductSpuListResp> pdProducts = pdInfoSpuService.getBaseMapper().findPdSpuPage(productPageSelVo);
        Map<Long, ProductSpuListResp> spuListRespMap = pdProducts.stream().collect(Collectors.toMap(ProductSpuListResp::getPdId, Function.identity()));

        List<BizDomesticOrderProductAdd> productList = new ArrayList<>();
        List<BizGenerateInquiryQuotationVo> inquiryQuotations = new ArrayList<>();
        for (BizSaleInquiryProduct inquiryProduct : inquiryProducts) {
            if (Objects.isNull(inquiryProduct.getPdId())) {
                continue;
            }
            inquiryQuotations.add(new BizGenerateInquiryQuotationVo(inquiryProduct.getId(), inquiryProduct.getPdId(), inquiryId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()));
            // 组装产品信息
            BizDomesticOrderProductAdd productVo = new BizDomesticOrderProductAdd();
            ProductSpuListResp pdInfoSpu = spuListRespMap.get(inquiryProduct.getPdId());
            if (Objects.nonNull(pdInfoSpu)) {
                BeanUtil.copyProperties(pdInfoSpu, productVo);
            }
            // 从数据库报价结果获取价格和数量
            InqPurInquiryProductQuotation quotation = quotationMap.get(inquiryProduct.getId());
            if (quotation != null) {
                productVo.setUnitPrice(settingAmountFormat(quotation.getUnitPrice()));
                if (quotation.getPdNumber() != null) {
                    productVo.setCount(quotation.getPdNumber());
                    // 金额 = 单价 × 数量
                    if (quotation.getUnitPrice() != null) {
                        productVo.setOrderAmount(settingAmountFormat(productVo.getUnitPrice().multiply(quotation.getPdNumber())));
                    }
                }
                // 若产品没有计量单位，从报价结果取
                if (CharSequenceUtil.isBlank(productVo.getMeterUnitName())) {
                    productVo.setMeterUnitName(quotation.getMeterUnitName());
                }
            }

            productList.add(productVo);
        }
        // 设置产品主图
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(productList, BizDomesticOrderProductAdd::getPdId, "pdMainPath");
        resultVo.setProducts(productList);
        resultVo.setInquiryQuotationVos(inquiryQuotations);

        return BaseResult.ofSuccess(resultVo);
    }

    /**
     * 数据校验
     *
     * @param inqSaleInquiryList 销售询价信息集合
     */
    private void checkDelete(List<InqSaleInquiry> inqSaleInquiryList) {
        if (CollUtil.isEmpty(inqSaleInquiryList)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_UNSELECTED_DATA);
        }

        // 单据状态校验
        if (inqSaleInquiryList.stream().anyMatch(inquiry -> Objects.nonNull(inquiry.getSheetStatus()) && Objects.equals(inquiry.getSheetStatus(), BizOrderStatusEnum.COMPLETED.getValue()))) {
            throw new ServiceException(InqErrorCode.E92075);
        }

        // 报价状态校验
        if (inqSaleInquiryList.stream().anyMatch(inquiry -> Objects.nonNull(inquiry.getQuotedProductCount()) && inquiry.getQuotedProductCount() > 0)) {
            throw new ServiceException(InqErrorCode.E92075);
        }

        List<Long> purInquiryIdList = inqSaleInquiryList.stream().map(InqSaleInquiry::getPurInquiryId).filter(Objects::nonNull).toList();
        if (CollUtil.isNotEmpty(purInquiryIdList)) {
            Long countQuotation = inqPurInquiryProductQuotationService.countQuotationByPurInquiryIdList(purInquiryIdList);
            if (Objects.nonNull(countQuotation) && countQuotation > 0) {
                throw new ServiceException(InqErrorCode.E92068);
            }
        }


    }

    /**
     * 历史价-制单人漏斗
     *
     * @param reqVo 条件对象
     * @return 制单人列表
     */
    public BaseResult<Page<SysUserListVo>> funnelHistoricalPrepared(BizProductHistoricalPriceReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(simpleUser.getOrgId());
        Page<SysUserListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(inqSaleInquiryProductSpuService.getBaseMapper().funnelHistoricalPrepared(page, reqVo));
    }


    /**
     * 获取打印数据
     * 一个产品有多个报价时，会展开为多行
     * 对于同一个产品的多个报价：第一行包含完整产品信息，后续行只有行号（产品信息为空），方便后续合并
     * 报价信息（单价、数量、包装方式等）正常填充
     *
     * @param orderId 业务数据ID
     * @return 打印数据
     */
    @Override
    public PrintModel getPrintData(Long orderId) {
        // 从线程上下文获取前端选择的报价产品信息及排序方向
        List<BizPrintQuotationListReqVo.InquiryProductItem> contextList = PrintQuotationContextHolder.getContext();
        String createTimeSort = PrintQuotationContextHolder.getCreateTimeSort();
        PrintQuotationContextHolder.clearContext();

        InqSaleInquiry inquiry = getById(orderId);
        if (Objects.isNull(inquiry)) {
            return null;
        }

        InqSaleInquiryPrintVo printVo = buildBasePrintVo(inquiry);

        // 如果上下文为空，返回空产品列表
        if (CollUtil.isEmpty(contextList)) {
            printVo.setProducts(new ArrayList<>());
            return printVo;
        }

        // 从上下文解析产品ID和报价ID
        PrintDataContext dataContext = parseContextList(contextList);

        // 获取产品信息（排序方向与详情页产品列表一致）
        List<InqSaleInquiryProductSpu> mainProducts = getMainProducts(orderId, dataContext.selectedMainProductIds, createTimeSort);
        List<InqPurInquiryProductSpuRecommend> recommendProducts = getRecommendProducts(dataContext.selectedRecommendProductIds);

        // 获取关联数据
        PrintDataMaps dataMaps = buildPrintDataMaps(mainProducts, recommendProducts);

        // 组装打印数据（按产品列表的排序规则排列）
        List<InqSaleInquiryProductVo> productPrintList = buildProductPrintList(
                contextList, mainProducts, recommendProducts, dataContext.pdIdToQuotationIds, dataMaps);

        // 设置每个产品的币别名称
        String currencyName = printVo.getBase().getCurrencyName();
        for (InqSaleInquiryProductVo product : productPrintList) {
            product.setCurrencyName(currencyName);
        }

        printVo.setProducts(productPrintList);
        return printVo;
    }

    /**
     * 构建基础打印VO
     */
    private InqSaleInquiryPrintVo buildBasePrintVo(InqSaleInquiry inquiry) {
        InqSaleInquiryPrintVo printVo = new InqSaleInquiryPrintVo();

        // 设置PrintModel基础字段
        SecurityUserInfo user = SecurityUtil.getUser();
        printVo.setPrintOrgId(user.getOrgId());
        printVo.setPrintUserId(inquiry.getPreparedBy());
        printVo.setPrintCustomerId(inquiry.getCustomerId());
        // 设置横向打印模式
        printVo.setLandscapeMode(true);
        // 销售询价打印按业务行号合并产品信息
        printVo.setLineNumMergeFlag(true);

        // 构建基础信息
        InqSaleInquiryPrintVo.BaseInfo baseInfo = new InqSaleInquiryPrintVo.BaseInfo();
        BeanUtil.copyProperties(inquiry, baseInfo);

        // 设置交货日期（根据交货日期类型格式化）
        String deliveryDateStr = formatDeliveryDate(inquiry);
        baseInfo.setDeliveryDate(deliveryDateStr);
        // 获取公司信息
        SysOrganization org = sysOrganizationService.getById(inquiry.getOrgId());
        if (Objects.nonNull(org)) {
            baseInfo.setTelephone(org.getFax());
            baseInfo.setCompanyEmail(org.getEmail());
            baseInfo.setOrgNameEn(org.getOrgNameEn());
            baseInfo.setAddressEn(org.getAddressEn());
        }

        // 获取询价人联系电话
        if (Objects.nonNull(inquiry.getPreparedBy())) {
            SysUser preparedUser = sysUserCommonService.getById(inquiry.getPreparedBy());
            if (Objects.nonNull(preparedUser)) {
                baseInfo.setPreparedPhone(preparedUser.getPhoneNumber());
            }
        }

        printVo.setBase(baseInfo);
        return printVo;
    }

    /**
     * 格式化交货日期
     * type 0 - 指定日期：显示实际日期
     * type 1 - 预付款到账后：显示 "In X days after receiving the advance payment"
     * type 2 - 全款到账后：显示 "Within X calendar days after full payment is received"
     */
    private String formatDeliveryDate(InqSaleInquiry inquiry) {
        Integer type = inquiry.getDeliveryDateType();
        if (type == null) {
            return "";
        }

        switch (type) {
            case 0:
                // 指定日期
                if (inquiry.getDeliveryDate() != null) {
                    return DateUtil.format(inquiry.getDeliveryDate(), "yyyy-MM-dd");
                }
                return "";
            case 1:
                // 预付款到账后
                Integer days1 = inquiry.getDeliveryDay();
                if (days1 != null) {
                    return "In " + days1 + " days after receiving the advance payment";
                }
                return "After receiving the advance payment";
            case 2:
                // 全款到账后
                Integer days2 = inquiry.getDeliveryDay();
                if (days2 != null) {
                    return "Within " + days2 + " calendar days after full payment is received";
                }
                return "After full payment is received";
            default:
                return "";
        }
    }

    /**
     * 解析上下文列表，提取产品ID和报价ID
     */
    private PrintDataContext parseContextList(List<BizPrintQuotationListReqVo.InquiryProductItem> contextList) {
        PrintDataContext context = new PrintDataContext();
        for (BizPrintQuotationListReqVo.InquiryProductItem item : contextList) {
            if (item.getInquiryProductId() != null) {
                context.selectedMainProductIds.add(item.getInquiryProductId());
                extractQuotationIds(item, context.pdIdToQuotationIds);
            }
            if (CollUtil.isNotEmpty(item.getRecommendList())) {
                for (BizPrintQuotationListReqVo.InquiryProductItem recommend : item.getRecommendList()) {
                    if (recommend.getInquiryProductId() != null) {
                        context.selectedRecommendProductIds.add(recommend.getInquiryProductId());
                        extractQuotationIds(recommend, context.pdIdToQuotationIds);
                    }
                }
            }
        }
        return context;
    }

    /**
     * 提取报价ID到映射
     */
    private void extractQuotationIds(BizPrintQuotationListReqVo.InquiryProductItem item, Map<Long, Set<Long>> pdIdToQuotationIds) {
        if (CollUtil.isNotEmpty(item.getQuotationList())) {
            Set<Long> quotationIds = item.getQuotationList().stream()
                    .map(BizPrintQuotationListReqVo.QuotationItem::getId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            pdIdToQuotationIds.put(item.getInquiryProductId(), quotationIds);
        }
    }

    /**
     * 获取主产品列表（排序方向与详情页产品列表一致，默认正序）
     */
    private List<InqSaleInquiryProductSpu> getMainProducts(Long orderId, Set<Long> selectedMainProductIds, String createTimeSort) {
        if (CollUtil.isEmpty(selectedMainProductIds)) {
            return new ArrayList<>();
        }
        boolean descSort = "desc".equalsIgnoreCase(createTimeSort);
        return inqSaleInquiryProductSpuService.list(
                new LambdaQueryWrapper<InqSaleInquiryProductSpu>()
                        .eq(InqSaleInquiryProductSpu::getSaleInquiryId, orderId)
                        .in(InqSaleInquiryProductSpu::getInquiryProductId, selectedMainProductIds)
                        .orderBy(true, !descSort, InqSaleInquiryProductSpu::getCreateTime)
                        .orderBy(true, !descSort, InqSaleInquiryProductSpu::getInquiryProductId));
    }

    /**
     * 获取推荐产品列表
     */
    private List<InqPurInquiryProductSpuRecommend> getRecommendProducts(Set<Long> selectedRecommendProductIds) {
        if (CollUtil.isEmpty(selectedRecommendProductIds)) {
            return new ArrayList<>();
        }
        return inqPurInquiryProductSpuRecommendService.list(
                new LambdaQueryWrapper<InqPurInquiryProductSpuRecommend>()
                        .in(InqPurInquiryProductSpuRecommend::getId, selectedRecommendProductIds)
                        .orderByAsc(InqPurInquiryProductSpuRecommend::getId));
    }

    /**
     * 构建打印数据映射
     */
    private PrintDataMaps buildPrintDataMaps(List<InqSaleInquiryProductSpu> mainProducts,
                                             List<InqPurInquiryProductSpuRecommend> recommendProducts) {
        PrintDataMaps maps = new PrintDataMaps();

        // 收集所有pdId
        List<Long> allPdIds = new ArrayList<>();
        allPdIds.addAll(mainProducts.stream().map(InqSaleInquiryProductSpu::getPdId).filter(Objects::nonNull).toList());
        allPdIds.addAll(recommendProducts.stream().map(InqPurInquiryProductSpuRecommend::getPdId).filter(Objects::nonNull).toList());

        if (CollUtil.isNotEmpty(allPdIds)) {
            maps.pdInfoMap = pdInfoSpuService.listByIds(allPdIds).stream()
                    .collect(Collectors.toMap(PdInfoSpu::getPdId, p -> p, (p1, p2) -> p1));
            maps.pdInfoDetailMap = pdInfoDetailService.getPdInfoDetailByPdIds(allPdIds).stream()
                    .collect(Collectors.toMap(PdInfoDetail::getPdId, p -> p));
            // 建档产品图片使用pdId查询
            maps.filedProductImgMap = buildFileMap(allPdIds, FileObjTypeEnum.PRODUCT_IMAGE.getObjType());
        }

        // 收集所有询价产品ID
        List<Long> allInquiryProductIds = new ArrayList<>();
        allInquiryProductIds.addAll(mainProducts.stream().map(InqSaleInquiryProductSpu::getInquiryProductId).toList());
        allInquiryProductIds.addAll(recommendProducts.stream().map(InqPurInquiryProductSpuRecommend::getId).toList());

        if (CollUtil.isNotEmpty(allInquiryProductIds)) {
            maps.quotationMap = inqPurInquiryProductQuotationService.quotationInfosMapByPdInfoIds(allInquiryProductIds);
            // 未建档产品图片使用inquiryProductId查询
            maps.unfiledProductImgMap = buildFileMap(allInquiryProductIds, FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType());
            maps.customerImgMap = buildFileMap(allInquiryProductIds, FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType());
        }

        // 推荐产品获取客户图片特殊处理
        if (CollUtil.isNotEmpty(recommendProducts)) {
            Map<Long, Long> productIdMap = recommendProducts.stream().collect(Collectors.toMap(InqPurInquiryProductSpuRecommend::getId, InqPurInquiryProductSpuRecommend::getInquiryProductId));
            List<Long> productIdList = productIdMap.values().stream().distinct().toList();
            Map<Long, String> customerImgMap = buildFileMap(productIdList, FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType());
            for (InqPurInquiryProductSpuRecommend recommendProduct : recommendProducts) {
                String imgPath = customerImgMap.get(recommendProduct.getInquiryProductId());
                if (StringUtils.isBlank(imgPath)) {
                    continue;
                }
                maps.customerImgMap.put(recommendProduct.getId(), imgPath);
            }
        }

        // 获取包装信息：按报价行关联sku从产品档案读取(pd_package)，packageMap按报价行id铺开
        List<InqPurInquiryProductQuotation> allQuotations = maps.quotationMap.values().stream()
                .flatMap(List::stream).toList();
        if (CollUtil.isNotEmpty(allQuotations)) {
            List<Long> skuPdIdList = allQuotations.stream()
                    .map(InqPurInquiryProductQuotation::getSkuPdId)
                    .filter(Objects::nonNull).distinct().toList();
            Map<Long, List<PdPackage>> packageMapBySku =
                    inqPurInquiryQuotationPackageService.listPackageMapBySkuPdIds(skuPdIdList);

            // 构建单位中英文映射 - 从包装信息和报价信息中收集所有中文单位名
            Set<String> allUnitNames = new HashSet<>();
            for (InqPurInquiryProductQuotation quotation : allQuotations) {
                Long skuPdId = quotation.getSkuPdId();
                List<PdPackage> packages = Objects.isNull(skuPdId) ? List.of()
                        : packageMapBySku.getOrDefault(skuPdId, List.of());
                maps.packageMap.put(quotation.getId(), packages);
                // 从包装信息中收集单位名
                for (PdPackage pkg : packages) {
                    if (CharSequenceUtil.isNotBlank(pkg.getLengthUnitName())) {
                        allUnitNames.add(pkg.getLengthUnitName());
                    }
                    if (CharSequenceUtil.isNotBlank(pkg.getGrossWeightUnit())) {
                        allUnitNames.add(pkg.getGrossWeightUnit());
                    }
                    if (CharSequenceUtil.isNotBlank(pkg.getMeterUnitName())) {
                        allUnitNames.add(pkg.getMeterUnitName());
                    }
                }
                // 从报价信息中收集计量单位名
                if (CharSequenceUtil.isNotBlank(quotation.getMeterUnitName())) {
                    allUnitNames.add(quotation.getMeterUnitName());
                }
            }

            // 查询单位中文到符号映射
            if (CollUtil.isNotEmpty(allUnitNames)) {
                maps.unitCnToSymbolMap = buildUnitCnToSymbolMap(allUnitNames);
            }
        }

        return maps;
    }

    /**
     * 构建产品打印列表（按产品列表的排序规则排列，不依赖前端传入顺序）
     * 每个主产品后面紧跟其推荐产品
     */
    private List<InqSaleInquiryProductVo> buildProductPrintList(
            List<BizPrintQuotationListReqVo.InquiryProductItem> contextList,
            List<InqSaleInquiryProductSpu> mainProducts,
            List<InqPurInquiryProductSpuRecommend> recommendProducts,
            Map<Long, Set<Long>> pdIdToQuotationIds,
            PrintDataMaps maps) {

        // 前端勾选的主产品
        Map<Long, BizPrintQuotationListReqVo.InquiryProductItem> contextItemMap = contextList.stream()
                .filter(item -> Objects.nonNull(item.getInquiryProductId()))
                .collect(Collectors.toMap(BizPrintQuotationListReqVo.InquiryProductItem::getInquiryProductId, item -> item, (item1, item2) -> item1));
        // 前端勾选的推荐产品id
        Set<Long> selectedRecommendIds = contextList.stream()
                .filter(item -> CollUtil.isNotEmpty(item.getRecommendList()))
                .flatMap(item -> item.getRecommendList().stream())
                .map(BizPrintQuotationListReqVo.InquiryProductItem::getInquiryProductId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        // 推荐产品按主产品分组，组内保持查询排序（id升序）
        Map<Long, List<InqPurInquiryProductSpuRecommend>> recommendProductMap = recommendProducts.stream()
                .collect(Collectors.groupingBy(InqPurInquiryProductSpuRecommend::getInquiryProductId));

        List<InqSaleInquiryProductVo> productPrintList = new ArrayList<>();
        Set<Long> printedRecommendIds = new HashSet<>();
        int lineNum = 1;

        // 按产品列表排序遍历主产品，主产品后紧跟其推荐产品
        for (InqSaleInquiryProductSpu product : mainProducts) {
            if (!contextItemMap.containsKey(product.getInquiryProductId())) {
                continue;
            }
            List<InqPurInquiryProductQuotation> quotations = filterQuotations(
                    maps.quotationMap.get(product.getInquiryProductId()),
                    pdIdToQuotationIds.get(product.getInquiryProductId()));
            lineNum = addMainProductRows(product, maps, quotations, lineNum, productPrintList);

            for (InqPurInquiryProductSpuRecommend recommend : recommendProductMap.getOrDefault(product.getInquiryProductId(), new ArrayList<>())) {
                if (!selectedRecommendIds.contains(recommend.getId())) {
                    continue;
                }
                printedRecommendIds.add(recommend.getId());
                List<InqPurInquiryProductQuotation> recommendQuotations = filterQuotations(
                        maps.quotationMap.get(recommend.getId()),
                        pdIdToQuotationIds.get(recommend.getId()));
                lineNum = addRecommendProductRows(recommend, maps, recommendQuotations, lineNum, productPrintList);
            }
        }

        // 主产品已不存在的推荐产品兜底输出，避免勾选数据丢失
        for (InqPurInquiryProductSpuRecommend recommend : recommendProducts) {
            if (printedRecommendIds.contains(recommend.getId())) {
                continue;
            }
            List<InqPurInquiryProductQuotation> recommendQuotations = filterQuotations(
                    maps.quotationMap.get(recommend.getId()),
                    pdIdToQuotationIds.get(recommend.getId()));
            lineNum = addRecommendProductRows(recommend, maps, recommendQuotations, lineNum, productPrintList);
        }

        return productPrintList;
    }

    /**
     * 过滤报价信息（排序与产品列表报价行保持一致：供货商升序、数量升序）
     */
    private List<InqPurInquiryProductQuotation> filterQuotations(List<InqPurInquiryProductQuotation> quotations, Set<Long> selectedIds) {
        if (CollUtil.isEmpty(quotations)) {
            return quotations;
        }
        List<InqPurInquiryProductQuotation> filtered = CollUtil.isEmpty(selectedIds) ? quotations
                : quotations.stream().filter(q -> selectedIds.contains(q.getId())).collect(Collectors.toList());
        return filtered.stream()
                .sorted(Comparator
                        .comparing(InqPurInquiryProductQuotation::getSupplierId, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(InqPurInquiryProductQuotation::getPdNumber, Comparator.nullsFirst(Comparator.naturalOrder())))
                .collect(Collectors.toList());
    }

    /**
     * 添加主产品行
     */
    private int addMainProductRows(InqSaleInquiryProductSpu product, PrintDataMaps maps,
                                   List<InqPurInquiryProductQuotation> quotations, int lineNum,
                                   List<InqSaleInquiryProductVo> productPrintList) {
        PdInfoSpu pdInfo = maps.pdInfoMap.get(product.getPdId());
        PdInfoDetail pdInfoDetail = maps.pdInfoDetailMap.get(product.getPdId());

        if (CollUtil.isEmpty(quotations)) {
            InqSaleInquiryProductVo vo = buildProductVo(product, pdInfo, pdInfoDetail, lineNum);
            setProductImages(vo, product.getPdId(), product.getInquiryProductId(), maps);
            productPrintList.add(vo);
        } else {
            boolean isFirstRow = true;
            for (InqPurInquiryProductQuotation quotation : quotations) {
                InqSaleInquiryProductVo vo = isFirstRow ? buildProductVo(product, pdInfo, pdInfoDetail, lineNum) : createEmptyRowVo(lineNum);
                if (isFirstRow) {
                    setProductImages(vo, product.getPdId(), product.getInquiryProductId(), maps);
                    isFirstRow = false;
                }
                fillQuotationInfo(vo, quotation, maps.packageMap, maps.unitCnToSymbolMap);
                productPrintList.add(vo);
            }
        }
        return lineNum + 1;
    }

    /**
     * 添加推荐产品行
     */
    private int addRecommendProductRows(InqPurInquiryProductSpuRecommend recommend, PrintDataMaps maps,
                                        List<InqPurInquiryProductQuotation> quotations, int lineNum,
                                        List<InqSaleInquiryProductVo> productPrintList) {
        PdInfoSpu pdInfo = maps.pdInfoMap.get(recommend.getPdId());

        if (CollUtil.isEmpty(quotations)) {
            InqSaleInquiryProductVo vo = buildRecommendProductVo(recommend, pdInfo, lineNum);
            setProductImages(vo, recommend.getPdId(), recommend.getId(), maps);
            productPrintList.add(vo);
        } else {
            boolean isFirstRow = true;
            for (InqPurInquiryProductQuotation quotation : quotations) {
                InqSaleInquiryProductVo vo = isFirstRow ? buildRecommendProductVo(recommend, pdInfo, lineNum) : createEmptyRowVo(lineNum);
                if (isFirstRow) {
                    setProductImages(vo, recommend.getPdId(), recommend.getId(), maps);
                    isFirstRow = false;
                }
                fillQuotationInfo(vo, quotation, maps.packageMap, maps.unitCnToSymbolMap);
                productPrintList.add(vo);
            }
        }
        return lineNum + 1;
    }

    /**
     * 创建空行VO（只有行号，其他字段为空字符串以确保单元格渲染）
     */
    private InqSaleInquiryProductVo createEmptyRowVo(int lineNum) {
        InqSaleInquiryProductVo vo = new InqSaleInquiryProductVo();
        vo.setLineNum(lineNum);
        // 产品信息字段设为空字符串
        vo.setPdCode("");
        vo.setPdCnName("");
        vo.setPdEnName("");
        vo.setPdCnModel("");
        vo.setPdEnModel("");
        vo.setSpecsCnName("");
        vo.setSpecsEnName("");
        vo.setSaleRemark("");
        vo.setProductImg("");
        vo.setCustomerImg("");
        vo.setMeterUnitName("");
        vo.setMeterUnitEnName("");
        return vo;
    }

    /**
     * 设置产品图片
     * 建档产品使用pdId从filedProductImgMap获取
     * 未建档产品使用inquiryProductId从unfiledProductImgMap获取
     */
    private void setProductImages(InqSaleInquiryProductVo vo, Long pdId, Long inquiryProductId, PrintDataMaps maps) {
        // 产品图片：优先使用建档图片，没有则使用未建档图片
        if (pdId != null && maps.filedProductImgMap.containsKey(pdId)) {
            vo.setProductImg(maps.filedProductImgMap.get(pdId));
        } else if (inquiryProductId != null) {
            vo.setProductImg(maps.unfiledProductImgMap.getOrDefault(inquiryProductId, StrUtil.EMPTY));
        }
        // 客户图片：使用inquiryProductId
        if (inquiryProductId != null) {
            vo.setCustomerImg(maps.customerImgMap.getOrDefault(inquiryProductId, StrUtil.EMPTY));
        }
    }

    /**
     * 填充报价信息
     */
    private void fillQuotationInfo(InqSaleInquiryProductVo productVo, InqPurInquiryProductQuotation quotation,
                                   Map<Long, List<PdPackage>> packageMap,
                                   Map<String, String> unitCnToSymbolMap) {
        // 格式化单价：保留2位小数，去除末尾的0
        BigDecimal price = quotation.getUnitPrice();
        if (price != null) {
            productVo.setUnitPrice(price.setScale(2, RoundingMode.HALF_UP).toPlainString());
        }
        // 格式化数量：保留2位小数，去除末尾的0
        if (quotation.getPdNumber() != null) {
            productVo.setPdNumber(quotation.getPdNumber().setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString());
        }
        productVo.setQuotationValidity(quotation.getQuotationValidity());
        // 计量单位符号
        if (CollUtil.isNotEmpty(unitCnToSymbolMap) && CharSequenceUtil.isNotBlank(quotation.getMeterUnitName())) {
            productVo.setMeterUnitSymbol(unitCnToSymbolMap.getOrDefault(quotation.getMeterUnitName(), ""));
        }
        List<PdPackage> packages = packageMap.get(quotation.getId());

        // 没有包装信息时设置空字符串，确保单元格正常渲染
        productVo.setPackageModes("");
        productVo.setPackageSize("");
        productVo.setLength("");
        productVo.setWidth("");
        productVo.setHeight("");
        productVo.setGrossWeightUnitName("");
        productVo.setLengthUnitSymbol("");
        productVo.setGrossWeightUnitSymbol("");
        productVo.setSaleGuidancePrice("");
        if (Objects.nonNull(quotation.getSaleGuidancePrice())) {
            productVo.setSaleGuidancePrice(quotation.getSaleGuidancePrice().setScale(2, RoundingMode.HALF_UP).toPlainString());
        }
        productVo.setProductInteriorQuantity("");
        productVo.setPackageGrossWeight("");

        if (CollUtil.isNotEmpty(packages)) {
            // 默认取报价行printPackageId指向的档案包装；无匹配则取第一条
            PdPackage pkg = packages.stream()
                    .filter(pack -> Objects.nonNull(quotation.getPrintPackageId())
                            && Objects.equals(pack.getPackageId(), quotation.getPrintPackageId()))
                    .findFirst().orElse(packages.get(0));
            productVo.setPackageModes(pkg.getPackageEnModes() != null ? pkg.getPackageEnModes() : "");
            if (pkg.getLength() != null && pkg.getWidth() != null && pkg.getHeight() != null) {
                // 保留2位小数
                String length = pkg.getLength().setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
                String width = pkg.getWidth().setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
                String height = pkg.getHeight().setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
                productVo.setPackageSize(length + "*" + width + "*" + height);
            }
            if (pkg.getLength() != null) {
                String length = pkg.getLength().setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
                productVo.setLength(length);
            }
            if (pkg.getWidth() != null) {
                String width = pkg.getWidth().setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
                productVo.setWidth(width);
            }
            if (pkg.getHeight() != null) {
                String height = pkg.getHeight().setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
                productVo.setHeight(height);
            }
            if (pkg.getGrossWeight() != null) {
                // 保留2位小数
                String grossWeight = pkg.getGrossWeight().setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
                productVo.setGrossWeightUnitName(grossWeight);
            }

            if (Objects.nonNull(pkg.getPackageCount())) {
                String grossWeight = pkg.getPackageCount().setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
                productVo.setProductInteriorQuantity(grossWeight);
            }

            // 包装毛重 = 包装数 × 单件包装毛重，数据无效时保持为空
            BigDecimal totalGrossWeight = PackageCalcUtil.calcPackageGrossWeight(
                    quotation.getPdNumber(), pkg.getPackageCount(), pkg.getPackageGrossWeight());
            if (Objects.nonNull(totalGrossWeight)) {
                productVo.setPackageGrossWeight(totalGrossWeight.stripTrailingZeros().toPlainString());
            }


            // 填充单位符号字段
            if (CollUtil.isNotEmpty(unitCnToSymbolMap)) {
                // 长度单位符号
                if (CharSequenceUtil.isNotBlank(pkg.getLengthUnitName())) {
                    productVo.setLengthUnitSymbol(unitCnToSymbolMap.getOrDefault(pkg.getLengthUnitName(), ""));
                }
                // 毛重单位符号
                if (CharSequenceUtil.isNotBlank(pkg.getGrossWeightUnit())) {
                    productVo.setGrossWeightUnitSymbol(unitCnToSymbolMap.getOrDefault(pkg.getGrossWeightUnit(), ""));
                }
            }
        }
    }

    /**
     * 构建推荐产品导出VO（不含报价信息）
     *
     * @param recommend 推荐产品信息
     * @param pdInfo    产品档案信息
     * @param lineNum   行号
     * @return 产品导出VO
     */
    private InqSaleInquiryProductVo buildRecommendProductVo(InqPurInquiryProductSpuRecommend recommend, PdInfoSpu pdInfo, int lineNum) {
        InqSaleInquiryProductVo exportVo = createEmptyRowVo(lineNum);
        exportVo.setPdCode(recommend.getPdCode());
        exportVo.setPdCnName(recommend.getPdCnName());
        exportVo.setPdCnModel(recommend.getPdCnModel());
        exportVo.setSpecsCnName(recommend.getSpecsCnName());
        exportVo.setIsQuoted(recommend.getIsQuoted());

        // 补充英文信息
        if (Objects.nonNull(pdInfo)) {
            exportVo.setPdEnName(pdInfo.getPdEnName());
            exportVo.setSpecsEnName(pdInfo.getSpecsEnName());
            exportVo.setPdEnModel(pdInfo.getPdEnModel());
        }

        // 转换是否报价显示名称
        if (recommend.getIsQuoted() != null) {
            exportVo.setIsQuotedName(
                    switch (recommend.getIsQuoted()) {
                        case 0 -> "未报价";
                        case 1 -> "已报价";
                        case 2 -> "已失效";
                        default -> "";
                    });
        }

        return exportVo;
    }

    /**
     * 构建文件映射
     *
     * @param objIds  对象ID列表
     * @param objType 文件对象类型
     * @return 文件路径映射
     */
    private Map<Long, String> buildFileMap(List<Long> objIds, Integer objType) {
        if (CollUtil.isEmpty(objIds)) {
            return new HashMap<>();
        }
        List<BizFileResp> files = fileRelatedSearchService.queryFileRespByObj(objIds, objType);
        if (CollUtil.isEmpty(files)) {
            return new HashMap<>();
        }
        return files.stream().filter(f -> f.getObjId() != null && f.getFilePath() != null)
                .collect(Collectors.toMap(BizFileResp::getObjId, BizFileResp::getFilePath, (p1, p2) -> p1));
    }

    /**
     * 构建单位中文到符号映射
     * 统一按中文名走启用状态单位解析（组织内自建优先、内置兜底，英文名退化匹配），
     * 来源行（包装/报价）不携带英文名，故仅按中文名解析；同名多候选时由解析方法按自建优先取值并告警。
     *
     * @param cnUnitNames 中文单位名集合
     * @return 中文到符号的映射 Map<中文单位名, 单位符号>
     */
    private Map<String, String> buildUnitCnToSymbolMap(Set<String> cnUnitNames) {
        if (CollUtil.isEmpty(cnUnitNames)) {
            return new HashMap<>();
        }
        // 1. 收集非空中文名，英文名置空走退化匹配
        Map<String, String> cnToEnMap = new HashMap<>(cnUnitNames.size());
        cnUnitNames.stream().filter(CharSequenceUtil::isNotBlank).forEach(cnName -> cnToEnMap.put(cnName, null));
        // 2. 批量解析启用状态单位
        Map<String, SysMeteringUnit> unitMap = sysMeteringUnitService.resolveUnitEnNameMap(cnToEnMap);
        Map<String, String> resultMap = new HashMap<>();
        unitMap.forEach((cnName, unit) -> resultMap.put(cnName,
                CharSequenceUtil.isNotBlank(unit.getUnitSymbol()) ? unit.getUnitSymbol() : StrUtil.EMPTY));
        // 3. 未匹配到的单位名记告警，符号由调用方 getOrDefault 按空串兜底
        if (resultMap.size() < cnToEnMap.size()) {
            log.warn("buildUnitCnToSymbolMap >>> 部分中文单位名未匹配到启用状态的计量单位，单位名: {}", cnToEnMap.keySet());
        }
        return resultMap;
    }


    /**
     * 构建产品导出VO（不含报价信息）
     *
     * @param product      产品信息
     * @param pdInfo       产品档案信息
     * @param pdInfoDetail 产品详细信息
     * @param lineNum      行号
     * @return 产品导出VO
     */
    private InqSaleInquiryProductVo buildProductVo(InqSaleInquiryProductSpu product, PdInfoSpu pdInfo, PdInfoDetail pdInfoDetail, int lineNum) {
        InqSaleInquiryProductVo exportVo = createEmptyRowVo(lineNum);
        exportVo.setPdCode(product.getPdCode() == null ? StrUtil.EMPTY : product.getPdCode());
        exportVo.setPdCnName(product.getPdCnName() == null ? StrUtil.EMPTY : product.getPdCnName());
        exportVo.setPdCnModel(product.getPdCnModel() == null ? StrUtil.EMPTY : product.getPdCnModel());
        exportVo.setSpecsCnName(product.getSpecsCnName() == null ? StrUtil.EMPTY : product.getSpecsCnName());
        exportVo.setSaleRemark(product.getSaleRemark() == null ? StrUtil.EMPTY : product.getSaleRemark());
        exportVo.setMeterUnitEnName(product.getMeterUnitEnName() == null ? StrUtil.EMPTY : product.getMeterUnitEnName());
        exportVo.setMeterUnitName(product.getMeterUnitName() == null ? StrUtil.EMPTY : product.getMeterUnitName());
        exportVo.setIsQuoted(product.getIsQuoted());
        exportVo.setIsInquired(product.getIsInquired());

        // 补充英文信息
        if (Objects.nonNull(pdInfo)) {
            exportVo.setPdEnName(StrUtil.emptyIfNull(pdInfo.getPdEnName()));
            exportVo.setSpecsEnName(StrUtil.emptyIfNull(pdInfo.getSpecsEnName()));
            exportVo.setPdEnModel(StrUtil.emptyIfNull(pdInfo.getPdEnModel()));
        }
        if (Objects.nonNull(pdInfoDetail)) {
            // 产品档案英文名为空时回退单据行上的英文名，避免中文名误填英文字段
            exportVo.setMeterUnitEnName(CharSequenceUtil.isBlank(pdInfoDetail.getMeterUnitEnName())
                    ? StrUtil.emptyIfNull(product.getMeterUnitEnName()) : pdInfoDetail.getMeterUnitEnName());
            exportVo.setMeterUnitName(StrUtil.emptyIfNull(pdInfoDetail.getMeterUnitName()));
        }

        // 转换是否报价显示名称
        if (product.getIsQuoted() != null) {
            exportVo.setIsQuotedName(
                    switch (product.getIsQuoted()) {
                        case 0 -> "未报价";
                        case 1 -> "已报价";
                        case 2 -> "已失效";
                        default -> "";
                    });
        }

        // 转换是否已询价显示名称
        if (product.getIsInquired() != null) {
            exportVo.setIsInquiredName(product.getIsInquired() ? "已询价" : "未询价");
        }

        return exportVo;
    }

    /**
     * 获得单据编号
     *
     * @param orderId 单据id
     * @return 单据编号
     */
    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        InqSaleInquiry inquiry = getById(orderId);
        if (Objects.isNull(inquiry)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NOT_EXIST);
        }
        BizExcelPrintCodeAccountVo vo = new BizExcelPrintCodeAccountVo();
        vo.setOrderCode(inquiry.getSheetCode());
        vo.setOrderId(orderId);
        // 销售询价单无收款账户
        vo.setCollectionAccountId(null);
        return vo;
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
        if (CollUtil.isEmpty(ids)) {
            return codes;
        }
        List<InqSaleInquiry> inquiries = this.list(new LambdaQueryWrapper<InqSaleInquiry>().in(InqSaleInquiry::getInquiryId, ids));
        for (InqSaleInquiry inquiry : inquiries) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(inquiry.getSheetCode());
            model.setObjId(inquiry.getInquiryId());
            codes.add(model);
        }
        return codes;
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
        //销售询价单
        if (obj.containsKey("本单数据源-基础信息")) {
            String orderCode = obj.getJSONObject("本单数据源-基础信息").getString("本单数据源-基础信息-单据编号");
            orderCodeList.add(orderCode);
        }
    }

    /**
     * 初始化群组信息
     *
     * @param inquiryBase 询价单信息
     */
    private void initChatGroup(InqSaleInquiry inquiryBase) {
        // 如果已经存在了采购询价单信息,则表示已经有了群组，无需重新建立群组信息
        if (Objects.nonNull(inquiryBase.getPurInquiryId())) {
            return;
        }

        // 获取参与人信息
        List<SysUser> participantList = inqInquiryPersonService.getParticipantList(inquiryBase.getInquiryId(), null);
        List<Long> participantIdList = participantList.stream().map(SysUser::getUserId).toList();
        inqChatGroupMessageService.initChatGroup(inquiryBase, participantIdList);
    }

    /**
     * 清空询价单币种信息
     *
     * @param saleInquiryId 销售询价单id
     */
    public void clearCurrencyInfo(Long saleInquiryId) {
        LambdaUpdateWrapper<InqSaleInquiry> updateWrapper = new LambdaUpdateWrapper<InqSaleInquiry>()
                .set(InqSaleInquiry::getCurrencyId, null)
                .set(InqSaleInquiry::getCurrencyName, null)
                .eq(InqSaleInquiry::getInquiryId, saleInquiryId);
        update(updateWrapper);
    }

    /**
     * 打印数据上下文（存储解析后的ID和映射）
     */
    private static class PrintDataContext {
        Set<Long> selectedMainProductIds = new HashSet<>();
        Set<Long> selectedRecommendProductIds = new HashSet<>();
        Map<Long, Set<Long>> pdIdToQuotationIds = new HashMap<>();
    }

    /**
     * 打印数据映射（存储各种关联数据）
     */
    private static class PrintDataMaps {
        Map<Long, PdInfoSpu> pdInfoMap = new HashMap<>();
        Map<Long, PdInfoDetail> pdInfoDetailMap = new HashMap<>();
        Map<Long, String> filedProductImgMap = new HashMap<>();   // 建档产品图片(key=pdId)
        Map<Long, String> unfiledProductImgMap = new HashMap<>(); // 未建档产品图片(key=inquiryProductId)
        Map<Long, String> customerImgMap = new HashMap<>();
        Map<Long, List<InqPurInquiryProductQuotation>> quotationMap = new HashMap<>();
        Map<Long, List<PdPackage>> packageMap = new HashMap<>();
        Map<String, String> unitCnToSymbolMap = new HashMap<>();  // 单位中文到符号映射
    }

    /**
     * 更新销售询价单基础信息
     *
     * @param base 询价单基础信息
     * @return
     */
    private BaseResult<?> editBase(InqSaleInquiryBaseVo base) {
        EditPartialVo partialVo = new EditPartialVo();
        partialVo.setId(base.getInquiryId());
        Map<String, Object> fieldMap = BeanUtil.beanToMap(base);
        // 移除不需要更新的字段
        fieldMap.remove(ColumnUtil.getFieldName(InqSaleInquiry::getInquiryId));
        fieldMap.remove(ColumnUtil.getFieldName(InqSaleInquiry::getCreateBy));
        fieldMap.remove(ColumnUtil.getFieldName(InqSaleInquiry::getCreateTime));
        fieldMap.remove(ColumnUtil.getFieldName(InqSaleInquiry::getSheetStatus));
        fieldMap.remove(ColumnUtil.getFieldName(InqSaleInquiry::getPreparedBy));
        fieldMap.remove(ColumnUtil.getFieldName(InqSaleInquiry::getPreparedName));
        fieldMap.keySet().retainAll(Set.of("sheetTime", "quotationValidity", "customerId", "originalCustomerId", "customerCode", "customerName",
                "dealStatus", "countryId", "countryName", "settlementMethodId", "abbreviation", "settlementMethodCnName",
                "currencyId", "currencyName", "deliveryDateType", "deliveryDate", "deliveryDay"));
        partialVo.setFieldMap(fieldMap);
        BaseResult<Void> result = inqSaleInquiryPartialService.editBase(partialVo);
        if (!result.isSuccess()) {
            return result;
        }
        // 更新参与人信息
        InqSaleInquiryParticipantVo participantVo = new InqSaleInquiryParticipantVo();
        participantVo.setInquiryId(base.getInquiryId());
        participantVo.setParticipantByList(base.getParticipantByList());
        BaseResult<Long> longBaseResult = inqSaleInquiryPartialService.editParticipant(participantVo);
        if (!longBaseResult.isSuccess()) {
            return longBaseResult;
        }
        // 更新询价单询价人信息
        InqSaleInquiryInquirerVo inquirerVo = new InqSaleInquiryInquirerVo();
        inquirerVo.setInquiryId(base.getInquiryId());
        inquirerVo.setPreparedBy(base.getPreparedBy());
        inquirerVo.setPreparedName(base.getPreparedName());
        BaseResult<Long> inquirerResult = inqSaleInquiryPartialService.editInquirer(inquirerVo);
        if (!inquirerResult.isSuccess()) {
            return inquirerResult;
        }
        // 更新询价单询价状态
        InqSaleInquiryStatusVo statusVo = new InqSaleInquiryStatusVo();
        statusVo.setInquiryId(base.getInquiryId());
        statusVo.setSheetStatus(base.getSheetStatus());
        BaseResult<Long> statusResult = inqSaleInquiryPartialService.editStatus(statusVo);
        if (!statusResult.isSuccess()) {
            return statusResult;
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 修改产品信息
     *
     * @param base        询价单基础信息
     * @param productList 产品列表信息
     */
    private BaseResult<?> editProduct(InqSaleInquiryBaseVo base, List<InqSaleInquiryProductSpuVo> productList) {
        InqSaleInquiryVo inquiryVo = new InqSaleInquiryVo();
        inquiryVo.setInquiryId(base.getInquiryId());
        List<InqSaleInquiryProductSpu> dbProductList = inqSaleInquiryProductSpuService.getInqSaleInquiryProductSpuListByInqSaleInquiryVo(inquiryVo);
        List<Long> dbProductIdList = dbProductList.stream().map(InqSaleInquiryProductSpu::getInquiryProductId).collect(Collectors.toList());
        List<Long> paramProductIdList = productList.stream().map(InqSaleInquiryProductSpuVo::getInquiryProductId).filter(Objects::nonNull).collect(Collectors.toList());
        Collection<Long> removeProductIdList = CollUtil.disjunction(dbProductIdList, paramProductIdList);
        // 新增产品信息
        List<InqSaleInquiryProductSpuVo> addProductList = productList.stream().filter(product -> product.getInquiryProductId() == null).toList();
        if (CollUtil.isNotEmpty(addProductList)) {
            for (InqSaleInquiryProductSpuVo inqSaleInquiryProductSpuVo : addProductList) {
                InqSaleInquiryProductSpuInsertVo insertVo = new InqSaleInquiryProductSpuInsertVo();
                BeanUtil.copyProperties(inqSaleInquiryProductSpuVo, insertVo);
                insertVo.setInquiryId(base.getInquiryId());
                BaseResult<Long> insert = inqSaleInquiryProductSpuService.insert(insertVo);
                if (!insert.isSuccess()) {
                    return insert;
                }
            }
        }

        // 删除产品信息
        if (CollUtil.isNotEmpty(removeProductIdList)) {
            BaseResult<Long> removeProductResult = inqSaleInquiryProductSpuService.deleteBatch(removeProductIdList.stream().toList());
            if (!removeProductResult.isSuccess()) {
                return removeProductResult;
            }
        }

        // 更新产品信息
        List<InqSaleInquiryProductSpuVo> updateProductList = productList.stream().filter(product -> product.getInquiryProductId() != null).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(updateProductList)) {
            // 更新产品数量信息
            List<Long> inquiryProductIdList = updateProductList.stream().map(InqSaleInquiryProductSpuVo::getInquiryProductId).collect(Collectors.toList());
            Map<Long, List<InqSaleInquiryPdCount>> productIdMap = inqSaleInquiryPdCountService.pdMap(inquiryProductIdList);

            for (InqSaleInquiryProductSpuVo inqSaleInquiryProductSpuVo : updateProductList) {
                // 更新产品信息
                EditPartialVo partialVo = new EditPartialVo();
                partialVo.setId(inqSaleInquiryProductSpuVo.getInquiryProductId());
                Map<String, Object> fieldMap = new HashMap<>();
                BeanUtil.copyProperties(inqSaleInquiryProductSpuVo, fieldMap);
                // 仅保留业务可编辑字段，防止把 @JsonIgnore 的服务端维护字段（orgId/tenantId/saleInquiryId 等）以 null 值覆盖进库
                fieldMap.keySet().retainAll(Set.of("pdId", "pdCode", "pdCnName", "pdCnModel", "specsCnName",
                        "meterUnitName", "meterUnitEnName", "meterUnitSymbol", "saleRemark"));
                partialVo.setFieldMap(fieldMap);
                BaseResult<Void> voidBaseResult = inqSaleInquiryPartialService.editProduct(partialVo);
                if (!voidBaseResult.isSuccess()) {
                    return voidBaseResult;
                }

                // 更新产品附件信息
                InqSaleInquiryProductAttachVo attrVo = new InqSaleInquiryProductAttachVo();
                attrVo.setId(inqSaleInquiryProductSpuVo.getInquiryProductId());
                attrVo.setFileAttachment(inqSaleInquiryProductSpuVo.getFileAttachment());
                attrVo.setPdImgFileReq(inqSaleInquiryProductSpuVo.getPdImgFileReq());
                attrVo.setCustomerImgFileReq(inqSaleInquiryProductSpuVo.getCustomerImgFileReq());
                BaseResult<List<BizFileResp>> attachResult = inqSaleInquiryPartialService.editProductAttach(attrVo);
                if (!attachResult.isSuccess()) {
                    return attachResult;
                }

                List<InqSaleInquiryPdCount> pdCountList = productIdMap.getOrDefault(inqSaleInquiryProductSpuVo.getInquiryProductId(), Lists.newArrayList());
                List<Long> dbPdCountIdList = pdCountList.stream().map(InqSaleInquiryPdCount::getId).collect(Collectors.toList());
                List<InqSaleInquiryPdCount> paramPdCountList = CollUtil.isNotEmpty(inqSaleInquiryProductSpuVo.getPdCountList()) ? inqSaleInquiryProductSpuVo.getPdCountList() : Lists.newArrayList();
                List<Long> paramPdCountIdList = paramPdCountList.stream().map(InqSaleInquiryPdCount::getId).collect(Collectors.toList());

                // 删除产品数量
                List<Long> removePdCountIdList = dbPdCountIdList.stream().filter(id -> !paramPdCountIdList.contains(id)).toList();
                if (CollUtil.isNotEmpty(removePdCountIdList)) {
                    BaseResult<List<Long>> deletePdCountResult = inqSaleInquiryPdCountService.deleteBatch(removePdCountIdList);
                    if (!deletePdCountResult.isSuccess()) {
                        return deletePdCountResult;
                    }
                }

                // 新增产品数量
                List<InqSaleInquiryPdCount> addSaleInquiryPdCountList = paramPdCountList.stream().filter(product -> Objects.isNull(product.getId())).toList();
                for (InqSaleInquiryPdCount inqSaleInquiryPdCount : addSaleInquiryPdCountList) {
                    InqSaleInquiryPdCountInsertVo insertVo = new InqSaleInquiryPdCountInsertVo();
                    insertVo.setInquiryProductId(inqSaleInquiryPdCount.getInquiryProductId());
                    InqSaleInquiryPdCount insertPdCount = new InqSaleInquiryPdCount();
                    BeanUtil.copyProperties(inqSaleInquiryPdCount, insertPdCount);
                    insertVo.setPdCount(insertPdCount);
                    BaseResult<Long> insertBaseResult = inqSaleInquiryPdCountService.insert(insertVo);
                    if (!insertBaseResult.isSuccess()) {
                        return insertBaseResult;
                    }
                }

                // 更新产品数量信息
//                List<InqSaleInquiryPdCount> updateSaleInquiryPdCountList = paramPdCountList.stream().filter(product -> dbPdCountIdList.contains(product.getId())).toList();
//                for (InqSaleInquiryPdCount inqSaleInquiryPdCount : updateSaleInquiryPdCountList) {
//                    EditPartialVo partialPdCountVo = new EditPartialVo();
//                    partialPdCountVo.setId(inqSaleInquiryPdCount.getId());
//                    Map<String, Object> fieldPdCountMap = new HashMap<>();
//                    BeanUtil.copyProperties(inqSaleInquiryProductSpuVo, fieldPdCountMap);
//                    partialPdCountVo.setFieldMap(fieldPdCountMap);
//                    BaseResult<Void> editPdCountResult = inqSaleInquiryPartialService.editProductCount(partialPdCountVo);
//                    if (!editPdCountResult.isSuccess()) {
//                        return editPdCountResult;
//                    }
//                }

                // 更新推荐产品报价信息
                if (CollUtil.isNotEmpty(inqSaleInquiryProductSpuVo.getRecommendQuotationList())) {
                    for (InqSaleInquiryRecommendReqVo recommendReqVo : inqSaleInquiryProductSpuVo.getRecommendQuotationList()) {
                        if (CollUtil.isEmpty(recommendReqVo.getProcutQuotationList())) {
                            continue;
                        }

                        for (InqSaleInquiryProductQuotationReqVo quotationReqVo : recommendReqVo.getProcutQuotationList()) {
                            EditPartialVo quotePartialVo = new EditPartialVo();
                            quotePartialVo.setId(quotationReqVo.getId());
                            Map<String, Object> fieldPdCountMap = new HashMap<>();
                            BeanUtil.copyProperties(quotationReqVo, fieldPdCountMap);
                            quotePartialVo.setFieldMap(fieldPdCountMap);
                            BaseResult<Void> quotationBaseResult = inqSaleInquiryPartialService.editProductQuote(quotePartialVo);
                            if (!quotationBaseResult.isSuccess()) {
                                return quotationBaseResult;
                            }
                        }
                    }
                }
                // 更新报价信息
                if (CollUtil.isNotEmpty(inqSaleInquiryProductSpuVo.getProcutQuotationList())) {
                    for (InqSaleInquiryProductQuotationReqVo quotationReqVo : inqSaleInquiryProductSpuVo.getProcutQuotationList()) {
                        EditPartialVo quotePartialVo = new EditPartialVo();
                        quotePartialVo.setId(quotationReqVo.getId());
                        Map<String, Object> quoteFieldMap = new HashMap<>();
                        BeanUtil.copyProperties(quotationReqVo, quoteFieldMap);
                        quotePartialVo.setFieldMap(quoteFieldMap);
                        BaseResult<Void> result = inqSaleInquiryPartialService.editProductQuote(quotePartialVo);
                        if (!result.isSuccess()) {
                            return result;
                        }
                    }
                }
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 设置客户信息
     *
     * @param reqVo 询价单更新VO
     */
    private void setCustomerInfo(InqSaleInquiryUpsertVo reqVo) {
        Long customerId = Optional.ofNullable(reqVo).map(InqSaleInquiryUpsertVo::getBase)
                .map(InqSaleInquiryBaseVo::getCustomerId)
                .orElse(null);

        if (Objects.isNull(customerId)) {
            return;
        }

        CrmCustomerBase customerBase = crmCustomerBaseService.getById(customerId);
        CrmCustomerDetail crmDetail = crmCustomerDetailService.getOne(new LambdaQueryWrapper<CrmCustomerDetail>()
                .eq(CrmCustomerDetail::getCustomerId, customerId));
        InqSaleInquiryBaseVo base = reqVo.getBase();
        if (Objects.nonNull(customerBase)) {
            base.setCustomerCode(customerBase.getCustomerCode());
            base.setCustomerName(customerBase.getCustomerName());
            base.setOriginalCustomerId(customerBase.getCustomerId());
            base.setDealStatus(customerBase.getDealStatus());
        }
        if (Objects.nonNull(crmDetail)) {
            base.setCountryId(crmDetail.getCountryId());
            base.setCountryName(crmDetail.getCountryName());
        }
    }
}
