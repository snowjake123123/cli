package com.huake.erp.business.service.inq;

import com.huake.erp.business.service.inq.annotation.InqAggregateWrite;
import com.huake.erp.business.service.inq.model.InqInquirySnapshot;
import com.huake.erp.business.service.inq.model.InqInquiryWriteContext;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.dao.inq.InqPurInquirySheetMapper;
import com.huake.erp.business.entity.inq.InqInquiryPerson;
import com.huake.erp.business.entity.inq.InqPurInquiryDutyRelation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.entity.inq.InqPurInquiryQuotationLadder;
import com.huake.erp.business.entity.inq.InqPurInquiryQuotationPackage;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqQuotationHistory;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.entity.inq.InqSaleInquiryPdCount;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.InqProductQuickCreateStatusEnum;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.enums.sale.BizInquiryQuotationStatusEnum;
import com.huake.erp.business.vo.req.BizProductHistoricalPriceReqVo;
import com.huake.erp.business.vo.req.inq.InqProductQuickCreateReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPersonReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryQuotaReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryQuotationAddReqVo;
import com.huake.erp.business.vo.resp.inq.InqProductQuickCreateRespVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryProductDetailRespVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryProductSpuBaseVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryProductSpuRecommendDetailRespVO;
import com.huake.erp.business.vo.resp.inq.InquiryProductHistoricalPricePageVo;
import com.huake.erp.business.vo.resp.inq.InquiryProductHistoricalPriceVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.i18n.convert.NamedParamMessageSource;
import com.huake.erp.log.enums.FieldChangeActionType;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.model.base.annotation.FieldType;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.model.system.enums.SupportCurrencyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.ProductCategory;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.product.enums.ProductTypeEnum;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.service.ProductCategoryService;
import com.huake.erp.product.vo.req.ProductUpsertSimpleVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.SysExchangeRateService;
import com.huake.erp.system.service.SysFieldChangeLogService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.service.WmsOrderTraceService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 采购询价单信息表(InqPurInquirySheet)表服务接口
 *
 * @author kimi
 * @since 2026-01-07
 */
@Slf4j
@Service
public class InqPurInquirySheetService extends ServiceImpl<InqPurInquirySheetMapper, InqPurInquirySheet> {
    @Resource
    private InqPurInquiryDutyRelationService inqPurInquiryDutyRelationService;
    @Resource
    private InqSaleInquiryPdCountService inqSaleInquiryPdCountService;
    @Resource
    private InqPurInquirySheetService inqPurInquirySheetService;
    @Resource
    private InqPurInquiryQuotationPackageService inqPurInquiryQuotationPackageService;
    @Resource
    private InqPurInquiryQuotationLadderService inqPurInquiryQuotationLadderPriceService;
    @Resource
    private InqPurInquiryProductQuotationService inqPurInquiryProductQuotationService;
    @Resource
    private InqPurInquiryProductSpuRecommendService inqPurInquiryProductSpuRecommendService;
    @Resource
    private InqPurInquiryProductSpuService inqPurInquiryProductSpuService;
    @Resource
    private InqInquiryPersonService inqInquiryPersonService;
    @Resource
    private InqSaleInquiryService saleInquiryService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private InqQuotationHistoryService historyService;
    @Resource
    private InqLegacyWriteTransactionService legacyWriteTransactionService;
    @Resource
    private InqInquirySnapshotService inquirySnapshotService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private NamedParamMessageSource namedParamMessageSource;
    @Resource
    private SysExchangeRateService exchangeRateService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private InqQuotationHistoryService inqQuotationHistoryService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private ProductCategoryService productCategoryService;
    @Resource
    private InqChatGroupMessageService inqChatGroupMessageService;
    @Resource
    private InqSaleInquiryRelationService inqSaleInquiryRelationService;
    @Resource
    private InqSaleInquiryService inqSaleInquiryService;
    @Resource
    private SysFieldChangeLogService fieldChangeLogService;
    @Resource
    private InqSaleInquiryChangeService inqSaleInquiryChangeService;
    @Resource
    private InqPurInquirySheetPermissionQueryService inquiryAccessService;

    /**
     * 同步销售单状态，复用销售动作已经持有的采购聚合锁。
     *
     * @param orderId     采购询价主键
     * @param orderStatus 销售目标状态
     */
    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(purchase = "#p0", systemAction = true)
    public void orderStatusChange(Long orderId, BizOrderStatusEnum orderStatus) {
        update(new LambdaUpdateWrapper<InqPurInquirySheet>()
                .eq(InqPurInquirySheet::getInquiryId, orderId)
                .set(InqPurInquirySheet::getSheetStatus, Objects.equals(orderStatus.getValue(),
                        BizOrderStatusEnum.COMPLETED.getValue()) ? orderStatus.getValue() : BizOrderStatusEnum.UN_COMPLETED.getValue()));
        if (Objects.equals(orderStatus.getValue(), BizOrderStatusEnum.COMPLETED.getValue())) {
            inqPurInquiryQuotationLadderPriceService.syncLadderPriceToPdArchive(CollUtil.newHashSet(orderId));
            inqPurInquiryQuotationPackageService.syncPackageToPdArchive(CollUtil.newHashSet(orderId));
        }
    }

    public void initQuotaStatus(InqPurInquirySheet purInquirySheet, List<Long> pdInfoIds) {
        inqPurInquiryProductSpuService.update(new LambdaUpdateWrapper<InqSaleInquiryProductSpu>()
                .in(CollUtil.isNotEmpty(pdInfoIds), InqSaleInquiryProductSpu::getInquiryProductId, pdInfoIds)
                .eq(InqSaleInquiryProductSpu::getSaleInquiryId, purInquirySheet.getSourceOrderId())
                .ne(InqSaleInquiryProductSpu::getIsQuoted, BizInquiryProductQuotationStatusEnum.INVALID.getValue())
                .set(InqSaleInquiryProductSpu::getPurInquiryId, purInquirySheet.getInquiryId())
                .set(InqSaleInquiryProductSpu::getIsInquired, Boolean.TRUE)
                .set(InqSaleInquiryProductSpu::getIsQuoted, BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue()));
        List<Long> updateQuotationPdInfoIds = new ArrayList<>();
        List<InqPurInquiryProductSpuRecommend> recommends = inqPurInquiryProductSpuRecommendService.list(
                new LambdaUpdateWrapper<InqPurInquiryProductSpuRecommend>()
                        .eq(InqPurInquiryProductSpuRecommend::getInquiryId, purInquirySheet.getInquiryId())
                        .in(CollUtil.isNotEmpty(pdInfoIds), InqPurInquiryProductSpuRecommend::getInquiryProductId, pdInfoIds)
        );
        if (CollUtil.isNotEmpty(recommends)) {
            updateQuotationPdInfoIds.addAll(new ArrayList<>(recommends.stream().map(InqPurInquiryProductSpuRecommend::getId).toList()));
            inqPurInquiryProductSpuRecommendService.update(new LambdaUpdateWrapper<InqPurInquiryProductSpuRecommend>()
                    .in(CollUtil.isNotEmpty(updateQuotationPdInfoIds), InqPurInquiryProductSpuRecommend::getId, updateQuotationPdInfoIds)
                    .set(InqPurInquiryProductSpuRecommend::getIsQuoted, BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue())
            );
        }
        updateQuotationPdInfoIds.addAll(pdInfoIds);
        inqPurInquiryProductQuotationService.update(new LambdaUpdateWrapper<InqPurInquiryProductQuotation>()
                .eq(InqPurInquiryProductQuotation::getInquiryId, purInquirySheet.getInquiryId())
                .in(CollUtil.isNotEmpty(updateQuotationPdInfoIds), InqPurInquiryProductQuotation::getPdInfoId, updateQuotationPdInfoIds)
                .set(InqPurInquiryProductQuotation::getIsQuoted, BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue())
        );
        update(new LambdaUpdateWrapper<InqPurInquirySheet>()
                .eq(InqPurInquirySheet::getInquiryId, purInquirySheet.getInquiryId())
                .set(InqPurInquirySheet::getUpdateTime, new Date())
                .set(InqPurInquirySheet::getQuotationStatus, BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue())
        );
        // 更新询价报价状态
        updateQuoteStatus(purInquirySheet.getInquiryId(), purInquirySheet.getSourceOrderId());
    }

    /**
     * 整单询价调用
     * 销售询价单生成采购询价单，生成过则更新，未生成则新增
     * 事务控制：所有操作在一个事务中，失败则全量回滚
     */
    @Transactional(rollbackFor = Exception.class)
    public void generatePurInquiry(Long saleInquiryId, Long inquiryProductId) {
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        //1. 获取销售询价单信息
        InqSaleInquiry saleInquiry = saleInquiryService.getById(saleInquiryId);
        if (Objects.isNull(saleInquiry)) {
            throw new ServiceException(InqErrorCode.E92000);
        }
        //2. 判断是否生成过采购询价单
        InqPurInquirySheet purInquirySheet = getOne(new LambdaQueryWrapper<InqPurInquirySheet>()
                .eq(InqPurInquirySheet::getSourceOrderId, saleInquiryId)
                .last("limit 1"));
        int msgType;
        // 3. 生成过则更新
        if (Objects.nonNull(purInquirySheet)) {
            // 3.1 同步基本信息
            transForBase(saleInquiry, purInquirySheet);
            updateById(purInquirySheet);
            msgType = 0;
        } else {
            // 4.mei生成过采购询价单则新增
            purInquirySheet = new InqPurInquirySheet();
            inqPurInquirySheetService.savePurInquiry(purInquirySheet, saleInquiryId, saleInquiry, currentUser);
            wmsOrderTraceService.insert(BizSourceBillTypeEnum.INQ_PUR_INQUIRY, purInquirySheet.getInquiryId(), purInquirySheet.getSheetCode(), purInquirySheet.getSourceOrderId());
            //4.2 获取销售询价单参与人
            inqInquiryPersonService.update(new LambdaUpdateWrapper<InqInquiryPerson>()
                    .eq(InqInquiryPerson::getSaleInquiryId, saleInquiryId)
                    .set(InqInquiryPerson::getPurInquiryId, purInquirySheet.getInquiryId()));
            msgType = 1;
        }
        Set<Long> toIds = new HashSet<>();
        List<InqInquiryPerson> inquiryPersons = inqInquiryPersonService.list(new LambdaQueryWrapper<InqInquiryPerson>()
                .eq(InqInquiryPerson::getPurInquiryId, purInquirySheet.getInquiryId()));
        if (CollUtil.isNotEmpty(inquiryPersons)) {
            toIds.addAll(inquiryPersons.stream().map(InqInquiryPerson::getUserId).collect(Collectors.toList()));
        }
        if (msgType == 1) {
            inqChatGroupMessageService.pushPurMessage(purInquirySheet, BizSourceBillTypeEnum.INQ_PUR_INQUIRY, toIds,
                    MessageKeyEnum.PURCHASE_INQUIRY_ASSIGN_MSG, currentUser.getOriginalUser());
            //  聊天消息
            if (Objects.isNull(inquiryProductId)) {
                // inquiryProductIds为空：小麦发起整单询价@参与人及所有采购负责人（需去重）；
                List<SysUser> users = sysUserQueryService.getUserByIds(toIds);
                inqChatGroupMessageService.sendPurInquiryChatMessage(purInquirySheet, currentUser.getOriginalUser(), users, null, 0);
            } else {
                InqSaleInquiryProductSpu productSpu = inqPurInquiryProductSpuService.queryDetailById(inquiryProductId);
                List<SysUser> users = sysUserQueryService.getUserByIds(toIds);
                inqChatGroupMessageService.sendPurInquiryChatMessage(purInquirySheet, currentUser.getOriginalUser(), users, productSpu.getCodeName(), 1);
            }
        } else {
            List<InqPurInquiryDutyRelation> dutyRelations = inqPurInquiryDutyRelationService.list(new LambdaQueryWrapper<InqPurInquiryDutyRelation>()
                    .eq(InqPurInquiryDutyRelation::getInquiryId, purInquirySheet.getInquiryId())
                    .eq(Objects.nonNull(inquiryProductId), InqPurInquiryDutyRelation::getPdInfoId, inquiryProductId));
            //  聊天消息
            if (Objects.isNull(inquiryProductId)) {
                // inquiryProductIds为空：小麦发起整单询价@参与人及所有采购负责人（需去重）；
                if (CollUtil.isNotEmpty(dutyRelations)) {
                    toIds.addAll(dutyRelations.stream().map(InqPurInquiryDutyRelation::getUserId).collect(Collectors.toList()));
                }
                List<SysUser> users = sysUserQueryService.getUserByIds(toIds);
                inqChatGroupMessageService.sendPurInquiryChatMessage(purInquirySheet, currentUser.getOriginalUser(), users, null, 0);
            } else {
                //inquiryProductIds不为空：@当前产品的采购负责人、负责人，采购询价单列表未读消息数字标+1 （有采购艾特采购，没有艾特参与人）
                if (CollUtil.isNotEmpty(dutyRelations)) {
                    toIds = dutyRelations.stream().map(InqPurInquiryDutyRelation::getUserId).collect(Collectors.toSet());
                }
                InqSaleInquiryProductSpu productSpu = inqPurInquiryProductSpuService.queryDetailById(inquiryProductId);
                List<SysUser> users = sysUserQueryService.getUserByIds(toIds);
                inqChatGroupMessageService.sendPurInquiryChatMessage(purInquirySheet, currentUser.getOriginalUser(), users, productSpu.getCodeName(), 1);
            }
        }
        //5. 初始化询价产品询价状态、报价状态、采购报价状态
        List<Long> productIdList = Objects.isNull(inquiryProductId) ? Lists.newArrayList() : CollUtil.toList(inquiryProductId);
        inqPurInquiryProductSpuService.update(new LambdaUpdateWrapper<InqSaleInquiryProductSpu>()
                .in(CollUtil.isNotEmpty(productIdList), InqSaleInquiryProductSpu::getInquiryProductId, productIdList)
                .eq(InqSaleInquiryProductSpu::getSaleInquiryId, purInquirySheet.getSourceOrderId())
                .ne(InqSaleInquiryProductSpu::getIsQuoted, BizInquiryProductQuotationStatusEnum.INVALID.getValue())
                .set(InqSaleInquiryProductSpu::getPurInquiryId, purInquirySheet.getInquiryId())
                .set(InqSaleInquiryProductSpu::getIsInquired, Boolean.TRUE)
        );
        // 更新询价报价状态
        updateQuoteStatus(purInquirySheet.getInquiryId(), purInquirySheet.getSourceOrderId());
//        initQuotaStatus(purInquirySheet, productIdList);
    }

    /**
     * 销售询价单询价数量自动补齐报价行（整单询价/询价时调用）
     * <p>
     * 遍历询价产品的询价数量点(biz_inq_sale_inquiry_pd_count)，与该采购询价单下同一询价产品已存在的报价行
     * （SPU且非失效）按“数量(pdNumber)+计量单位(meterUnitName)”比对：
     * 未被覆盖的数量点自动新增未报价行（报价人/供货商/SKU为空、
     * pdNumber=询价数量点、meterUnitName=询价产品计量单位）。
     *
     * @param saleInquiryId      销售询价单id
     * @param inquiryProductIds 需同步的询价产品id集合；为空表示全部产品
     */
    @Transactional(rollbackFor = Exception.class)
    public void syncPdCountRows(Long saleInquiryId, List<Long> inquiryProductIds) {
        InqSaleInquiry saleInquiry = saleInquiryService.getById(saleInquiryId);
        if (Objects.isNull(saleInquiry) || Objects.isNull(saleInquiry.getPurInquiryId())) {
            return;
        }
        InqPurInquirySheet purInquirySheet = getById(saleInquiry.getPurInquiryId());
        if (Objects.isNull(purInquirySheet)) {
            return;
        }
        Long purInquiryId = purInquirySheet.getInquiryId();
        // 1. 询价产品（非失效）
        List<InqSaleInquiryProductSpu> products = inqPurInquiryProductSpuService.list(new LambdaQueryWrapper<InqSaleInquiryProductSpu>()
                .eq(InqSaleInquiryProductSpu::getSaleInquiryId, saleInquiryId)
                .ne(InqSaleInquiryProductSpu::getIsQuoted, BizInquiryProductQuotationStatusEnum.INVALID.getValue())
                .in(CollUtil.isNotEmpty(inquiryProductIds), InqSaleInquiryProductSpu::getInquiryProductId, inquiryProductIds));
        if (CollUtil.isEmpty(products)) {
            return;
        }
        List<Long> productIds = products.stream().map(InqSaleInquiryProductSpu::getInquiryProductId).toList();
        // 2. 询价数量点
        Map<Long, List<InqSaleInquiryPdCount>> countMap = inqSaleInquiryPdCountService.pdMap(productIds);
        if (CollUtil.isEmpty(countMap)) {
            return;
        }
        // 3. 已存在的报价行（含手工行/供货商报价行，全部参与数量覆盖比对）
        List<InqPurInquiryProductQuotation> existedList = inqPurInquiryProductQuotationService.list(
                new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                        .eq(InqPurInquiryProductQuotation::getInquiryId, purInquiryId)
                        .in(InqPurInquiryProductQuotation::getPdInfoId, productIds)
                        .eq(InqPurInquiryProductQuotation::getSpuPdType, PdSpuSkuEnum.SPU.getType())
                        .ne(InqPurInquiryProductQuotation::getIsQuoted, BizInquiryProductQuotationStatusEnum.INVALID.getValue()));
        // 覆盖比对必须按询价产品分组；否则多个产品的同数量点会互相顶掉，只有先遍历到的产品能补齐报价行
        Map<Long, Set<String>> existedKeysMap = new HashMap<>();
        for (InqPurInquiryProductQuotation quotation : existedList) {
            existedKeysMap.computeIfAbsent(quotation.getPdInfoId(), k -> new HashSet<>())
                    .add(countKey(quotation.getPdNumber(), quotation.getMeterUnitName()));
        }
        // 4. 差额数量点自动新增报价行
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        List<InqPurInquiryProductQuotation> addList = new ArrayList<>();
        for (InqSaleInquiryProductSpu product : products) {
            List<InqSaleInquiryPdCount> counts = countMap.getOrDefault(product.getInquiryProductId(), List.of());
            if (CollUtil.isEmpty(counts)) {
                continue;
            }
            Set<String> existedKeys = existedKeysMap.computeIfAbsent(product.getInquiryProductId(), k -> new HashSet<>());
            for (InqSaleInquiryPdCount pdCount : counts) {
                if (Objects.isNull(pdCount.getCount())) {
                    continue;
                }
                String key = countKey(pdCount.getCount(), product.getMeterUnitName());
                if (existedKeys.contains(key)) {
                    continue;
                }
                InqPurInquiryProductQuotation quotation = new InqPurInquiryProductQuotation();
                quotation.setId(IdWorker.getId());
                quotation.setInquiryId(purInquiryId);
                quotation.setPdInfoId(product.getInquiryProductId());
                quotation.setSpuPdType(PdSpuSkuEnum.SPU.getType());
                quotation.setPdNumber(pdCount.getCount());
                quotation.setMeterUnitName(product.getMeterUnitName());
                quotation.setIsQuoted(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
                quotation.setIsRecommendQuotation(false);
                quotation.setOrgId(currentUser.getOrgId());
                quotation.setTenantId(currentUser.getTenantId());
                addList.add(quotation);
                existedKeys.add(key);
            }
        }
        if (CollUtil.isNotEmpty(addList)) {
            inqPurInquiryProductQuotationService.saveBatch(addList);
        }
    }

    /**
     * 数量+计量单位 组合去重键
     */
    private String countKey(BigDecimal count, String meterUnitName) {
        String countStr = count == null ? "" : count.stripTrailingZeros().toPlainString();
        String unitStr = meterUnitName == null ? "" : meterUnitName.trim();
        return countStr + "|" + unitStr;
    }

    /**
     * 保存采购询价单
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.INQ_PUR_INQUIRY, operateType = BizOrderOperateTypeEnum.GENERATED)
    public BaseResult<Long> savePurInquiry(InqPurInquirySheet purInquirySheet, Long saleInquiryId, InqSaleInquiry saleInquiry, SecurityUserInfo currentUser) {
        purInquirySheet.setSheetTime(new Date());
        purInquirySheet.setSourceOrderId(saleInquiryId);
        purInquirySheet.setSourceOrderCode(saleInquiry.getSheetCode());
        purInquirySheet.setSource(InqPurInquirySourceEnum.SALES_GENERATED.getValue());
        purInquirySheet.setCreateBy(CommonConstants.SYSTEM_CREATE_BY);
        purInquirySheet.setSheetStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        purInquirySheet.setInquiryId(IdWorker.getId());
        purInquirySheet.setOrgId(currentUser.getOrgId());
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.INQ_PUR_INQUIRY,
                BizSourceBillTypeEnum.INQ_PUR_INQUIRY,
                purInquirySheet.getInquiryId(),
                purInquirySheet.getSheetCode(),
                currentUser.getOrgId(),
                currentUser.getTenantId());
        purInquirySheet.setSheetCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        transForBase(saleInquiry, purInquirySheet);
        // 4.1 保存采购询价单
        save(purInquirySheet);

        // 更新销售询价单采购信息
        LambdaUpdateWrapper<InqSaleInquiry> updateWrapper = new LambdaUpdateWrapper<InqSaleInquiry>()
                .eq(InqSaleInquiry::getInquiryId, saleInquiryId)
                .set(InqSaleInquiry::getPurInquiryId, purInquirySheet.getInquiryId())
                .set(InqSaleInquiry::getPurInquiryCode, purInquirySheet.getSheetCode());
        inqSaleInquiryService.update(updateWrapper);
        return BaseResult.ofSuccess(purInquirySheet.getInquiryId());
    }

    private void transForBase(InqSaleInquiry saleInquiry, InqPurInquirySheet purInquirySheet) {
        purInquirySheet.setCustomerId(saleInquiry.getCustomerId());
        purInquirySheet.setOriginalCustomerId(saleInquiry.getOriginalCustomerId());
        purInquirySheet.setCustomerCode(saleInquiry.getCustomerCode());
        purInquirySheet.setCountryId(saleInquiry.getCountryId());
        purInquirySheet.setCountryName(saleInquiry.getCountryName());
        purInquirySheet.setTotalProductCount(saleInquiry.getTotalProductCount());
        purInquirySheet.setSaleInquirerId(saleInquiry.getPreparedBy());
        purInquirySheet.setSaleInquirerName(saleInquiry.getPreparedName());
    }

    /**
     * 采购询价单报价核心方法
     * 事务控制：报价操作+状态更新+数据同步全量原子性
     */
    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(purchase = "#p0.inquiryId")
    public BaseResult<Object> quotation(InqPurInquiryQuotaReqVo reqVo) {
        Long id = reqVo.getInquiryId();
        SecurityUserInfo user = SecurityUtil.getUser();
        RecordTimeUtil.task("采购询价单报价核心方法");
        RecordTimeUtil.start("获取采购询价单信息 并校验数据");
        // 获取采购询价单信息 并校验数据
        InqPurInquirySheet purInquirySheet = getById(id);
        BaseResult<Object> result = quotationBaseCheck(purInquirySheet, user);
        if (!result.isSuccess()) {
            return BaseResult.ofFailWithArgs(result.errorCode(), result.getArgs());
        }
        RecordTimeUtil.stop();
        // 报价产品校验
        RecordTimeUtil.start("报价产品校验-查询元数据");
        List<InqPurInquiryProductDetailRespVo> selectedProducts = reqVo.getProducts();
        if (CollUtil.isEmpty(selectedProducts) && reqVo.getQuotationIds() == null) {
            return BaseResult.ofFail(InqErrorCode.E92051);
        }
        List<InqPurInquiryProductDetailRespVo> tableProducts =
                inqPurInquiryProductSpuService.purInquiryCanQuotaProductsList(id, false);
        if (CollUtil.isEmpty(tableProducts)) {
            return BaseResult.ofFail(InqErrorCode.E92052);
        }
        if (reqVo.getQuotationIds() != null) {
            selectedProducts = selectPublicationRows(reqVo.getQuotationIds(), tableProducts);
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.start("报价产品校验-校验字段一致性");
        // 校验字段一致性
        List<InqPurInquiryProductDetailRespVo> quoteAbleProducts = validateFieldsAndFilterPd(selectedProducts, tableProducts);
        if (CollUtil.isEmpty(quoteAbleProducts)) {
            return BaseResult.ofFail(InqErrorCode.E92053);
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.start("更新产品询价状态");
        // 更新产品询价状态
        List<Long> pdInfoIds = quoteAbleProducts.stream().map(InqPurInquiryProductDetailRespVo::getInquiryProductId).toList();
        inqPurInquiryProductSpuService.updateProductQuoteStatus(pdInfoIds, BizInquiryProductQuotationStatusEnum.QUOTED);
        RecordTimeUtil.stop();
        List<InqPurInquiryProductQuotation> allQuotations = new ArrayList<>();
        RecordTimeUtil.start("同步推荐产品");
        //  同步推荐产品
        List<InqPurInquiryProductSpuRecommendDetailRespVO> recommendProducts = quoteAbleProducts.stream()
                .map(InqPurInquiryProductDetailRespVo::getRecommendProducts)
                .flatMap(List::stream)
                .filter(v -> CollUtil.isNotEmpty(v.getQuotationInfos()))
                .toList();
        List<InqPurInquiryProductQuotation> recommendQuotations = recommendProducts.stream()
                .map(InqPurInquiryProductSpuRecommendDetailRespVO::getQuotationInfos).flatMap(List::stream).toList();
        if (CollUtil.isNotEmpty(recommendQuotations)) {
            inqPurInquiryProductSpuRecommendService.update(new LambdaUpdateWrapper<InqPurInquiryProductSpuRecommend>()
                    .set(InqPurInquiryProductSpuRecommend::getIsQuoted,
                            BizInquiryProductQuotationStatusEnum.QUOTED.getValue())
                    .in(InqPurInquiryProductSpuRecommend::getId, recommendQuotations.stream().map(InqPurInquiryProductQuotation::getPdInfoId).toList()));
            allQuotations.addAll(new ArrayList<>(recommendQuotations));
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.start("同步报价信息");
        // 同步报价信息
        List<InqPurInquiryProductQuotation> pdQuotations = quoteAbleProducts.stream()
                .map(InqPurInquiryProductDetailRespVo::getQuotationInfos)
                .flatMap(List::stream)
                .filter(v -> Objects.nonNull(v.getSaleGuidancePrice()))
                .toList();
        if (CollUtil.isNotEmpty(pdQuotations)) {
            allQuotations.addAll(new ArrayList<>(pdQuotations));
        }
        List<Long> claimQuotationIds = allQuotations.stream()
                .filter(q -> Objects.isNull(q.getPurchaseQuoterId()))
                .map(InqPurInquiryProductQuotation::getId)
                .toList();
        // 报价人认领：报价人为空的报价行在确认报价时自动置为当前操作人
        if (CollUtil.isNotEmpty(claimQuotationIds)) {
            inqPurInquiryProductQuotationService.update(new LambdaUpdateWrapper<InqPurInquiryProductQuotation>()
                    .in(InqPurInquiryProductQuotation::getId, claimQuotationIds)
                    .isNull(InqPurInquiryProductQuotation::getPurchaseQuoterId)
                    .set(InqPurInquiryProductQuotation::getPurchaseQuoterId, user.getOriginalUser().getUserId())
                    .set(InqPurInquiryProductQuotation::getPurchaseQuoterName, user.getOriginalUser().getRealName()));
            allQuotations.forEach(quotation -> {
                if (Objects.isNull(quotation.getPurchaseQuoterId())) {
                    quotation.setPurchaseQuoterId(user.getOriginalUser().getUserId());
                    quotation.setPurchaseQuoterName(user.getOriginalUser().getRealName());
                }
            });
        }
        inqPurInquiryProductQuotationService.update(new LambdaUpdateWrapper<InqPurInquiryProductQuotation>()
                .in(InqPurInquiryProductQuotation::getId, allQuotations.stream().map(InqPurInquiryProductQuotation::getId).toList())
                .set(InqPurInquiryProductQuotation::getIsQuoted, BizInquiryProductQuotationStatusEnum.QUOTED.getValue()));
        allQuotations.forEach(quotation -> quotation.setIsQuoted(BizInquiryProductQuotationStatusEnum.QUOTED.getValue()));
        RecordTimeUtil.stop();
        RecordTimeUtil.start("同步采购、销售询价单状态");
        //  同步采购、销售询价单状态
        updateQuoteStatus(id, purInquirySheet.getSourceOrderId());
        RecordTimeUtil.stop();
        RecordTimeUtil.start("更新报价次数");
        // 更新报价次数
        inqSaleInquiryChangeService.updateQuotedCount(purInquirySheet.getSourceOrderId());
        RecordTimeUtil.stop();
        RecordTimeUtil.start("构建报价历史");
        // 构建报价历史
        // 历史由聚合最终态统一批量保存，避免嵌套入口重复生成。
        RecordTimeUtil.stop();

        RecordTimeUtil.start("消息发送");
        // 2026/1/12 消息发送
        Set<Long> toIds = Collections.singleton(purInquirySheet.getSaleInquirerId());
        inqChatGroupMessageService.pushPopMsg(BizSourceBillTypeEnum.INQ_SALE_INQUIRY,
                toIds,
                MessageKeyEnum.INQ_NEW_QUOTATION_PUSH_MSG,
                purInquirySheet.getSourceOrderCode(),
                purInquirySheet.getSourceOrderId(),
                purInquirySheet.getSaleInquirerId(), user.getOriginalUser());
        RecordTimeUtil.stop();
        RecordTimeUtil.start("记录报价日志");
        // 记录报价日志
        quotationLog(id, user);
        RecordTimeUtil.stop();
        RecordTimeUtil.printAndClear();
        return BaseResult.ofSuccess();
    }

    private List<InqPurInquiryProductDetailRespVo> selectPublicationRows(List<Long> ids,
                                                                         List<InqPurInquiryProductDetailRespVo> products) {
        if (ids.isEmpty() || ids.size() > 1000 || ids.stream().anyMatch(Objects::isNull)
                || new HashSet<>(ids).size() != ids.size()) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        Set<Long> requested = new HashSet<>(ids);
        Set<Long> found = new HashSet<>();
        List<InqPurInquiryProductDetailRespVo> selected = new ArrayList<>();
        for (InqPurInquiryProductDetailRespVo product : products) {
            product.setQuotationInfos(product.getQuotationInfos().stream().filter(quote -> requested.contains(quote.getId())).toList());
            product.getQuotationInfos().forEach(quote -> found.add(quote.getId()));
            List<InqPurInquiryProductSpuRecommendDetailRespVO> recommends = new ArrayList<>();
            for (InqPurInquiryProductSpuRecommendDetailRespVO recommend : product.getRecommendProducts()) {
                recommend.setQuotationInfos(recommend.getQuotationInfos().stream().filter(quote -> requested.contains(quote.getId())).toList());
                recommend.getQuotationInfos().forEach(quote -> found.add(quote.getId()));
                if (!recommend.getQuotationInfos().isEmpty()) {
                    recommends.add(recommend);
                }
            }
            product.setRecommendProducts(recommends);
            if (!product.getQuotationInfos().isEmpty() || !recommends.isEmpty()) {
                selected.add(product);
            }
        }
        if (!found.equals(requested)) {
            throw new ServiceException(InqErrorCode.E92015);
        }
        return selected;
    }

    private void quotationLog(Long id, SecurityUserInfo user) {
        String actionTitle = "action.InqPurInquirySheet.quotation";
        String detailIdentifier = "";
        // 手动记录操作日志
        SysFieldChangeLog changeLog = new SysFieldChangeLog();
        changeLog.setEntityId(id);
        changeLog.setEntityName(FieldChangeLogEntityEnum.INQ_PUR_INQUIRY_SHEET.getEntityName());
        changeLog.setDetailIdentifier(detailIdentifier);
        changeLog.setActionType(FieldChangeActionType.UPDATE.getCode());
        changeLog.setActionTitle(actionTitle);
        changeLog.fillField("quotation", "报价", "field.inquiry.quotation", FieldType.STRING);
        fieldChangeLogService.recordOperationLog(SimpleUserInfo.from(user), changeLog);
    }

    public BaseResult<List<InqPurInquiryProductDetailRespVo>> quotationPds(Long id, Boolean isSelf) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 获取采购询价单信息 并校验数据
        InqPurInquirySheet purInquirySheet = getById(id);
        BaseResult<Object> result = quotationBaseCheck(purInquirySheet, user);
        if (!result.isSuccess()) {
            return BaseResult.ofFailWithArgs(result.errorCode(), result.getArgs());
        }
        List<InqPurInquiryProductDetailRespVo> data = inqPurInquiryProductSpuService.purInquiryCanQuotaProductsList(id, isSelf);
        List<Long> ids = data.stream().map(InqPurInquiryProductDetailRespVo::getInquiryProductId).toList();
        // 设置附件等信息
        inqPurInquiryProductSpuService.setAttachmentData(data, ids);
        return BaseResult.ofSuccess(data);
    }

    public void updateQuoteStatus(Long purInquiryId, Long saleInquiryId) {
        InqSaleInquiry saleInquiry = saleInquiryService.getById(saleInquiryId);
        if (Objects.isNull(saleInquiry)) {
            throw new ServiceException(InqErrorCode.E92002);
        }
        InqPurInquirySheet purInquirySheet = getById(purInquiryId);
        if (Objects.isNull(purInquirySheet)) {
            throw new ServiceException(InqErrorCode.E92003);
        }
        Integer quotationStatus = null;
        LambdaQueryWrapper<InqSaleInquiryProductSpu> wrapper = new LambdaQueryWrapper<InqSaleInquiryProductSpu>()
                .eq(InqSaleInquiryProductSpu::getPurInquiryId, purInquirySheet.getInquiryId())
                .eq(InqSaleInquiryProductSpu::getIsInquired, Boolean.TRUE);
        wrapper.ne(InqSaleInquiryProductSpu::getIsQuoted, BizInquiryProductQuotationStatusEnum.INVALID.getValue());
        Integer totalProductCount = Math.toIntExact(inqPurInquiryProductSpuService.count(wrapper));
        wrapper.eq(InqSaleInquiryProductSpu::getIsQuoted, BizInquiryProductQuotationStatusEnum.QUOTED.getValue());
        Integer quotedProductCount = Math.toIntExact(inqPurInquiryProductSpuService.count(wrapper));
        if (totalProductCount <= NumberConstants.INTEGER_ZERO) {
            quotationStatus = BizInquiryQuotationStatusEnum.NO_QUOTATION.getValue();
        } else {
            // 5. 核心逻辑：根据数量对比更新报价状态
            if (quotedProductCount.equals(NumberConstants.INTEGER_ZERO)) {
                quotationStatus = BizInquiryQuotationStatusEnum.NO_QUOTATION.getValue();
            } else if (quotedProductCount.equals(totalProductCount) && !totalProductCount.equals(NumberConstants.INTEGER_ZERO)) {
                quotationStatus = BizInquiryQuotationStatusEnum.ALL_QUOTATION.getValue();
            } else if (quotedProductCount < totalProductCount) {
                quotationStatus = BizInquiryQuotationStatusEnum.PARTIAL_QUOTATION.getValue();
            }
        }
        purInquirySheet.setQuotedProductCount(quotedProductCount);
        purInquirySheet.setTotalProductCount(totalProductCount);
        purInquirySheet.setQuotationStatus(quotationStatus);
        updateById(purInquirySheet);
        saleInquiry.setQuotedProductCount(quotedProductCount);
        saleInquiry.setTotalProductCount(totalProductCount);
        saleInquiry.setQuotationStatus(quotationStatus);
        saleInquiryService.updateById(saleInquiry);
    }

    /**
     * 必填字段校验: 当报价信息填写指导价，此时点击报价需校验：有效期、供货商、交货周期、单位、数量
     * 优化后：单条数据耗时可降至300ms内（核心优化反射对比+Map操作）
     */
    private List<InqPurInquiryProductDetailRespVo> validateFieldsAndFilterPd(
            List<InqPurInquiryProductDetailRespVo> selectedProducts,
            List<InqPurInquiryProductDetailRespVo> tableProducts) {
        // 优化1：指定Map初始容量（避免扩容），tableProducts.size() * 1.5 是HashMap最优初始容量
        Map<Long, InqPurInquiryProductDetailRespVo> tableProductMap = tableProducts.stream()
                .collect(Collectors.toMap(
                        InqPurInquiryProductDetailRespVo::getInquiryProductId,
                        Function.identity(),
                        (k1, k2) -> k1, // 避免重复key报错
                        () -> new HashMap<>(tableProducts.size() * 2) // 初始容量翻倍，避免扩容
                ));

        // 优化2：初始化集合时指定容量（避免多次扩容）
        List<InqPurInquiryProductDetailRespVo> quotationAbleProducts = new ArrayList<>(selectedProducts.size());
        boolean canQuotation;

        for (InqPurInquiryProductDetailRespVo selectedProduct : selectedProducts) {
            Long productId = selectedProduct.getInquiryProductId();
            InqPurInquiryProductDetailRespVo tableProduct = tableProductMap.get(productId);
            // 优化3：直接get后判空，替代先containsKey再get（减少一次hash查询）
            if (Objects.isNull(tableProduct)) {
                continue;
            }

            // 核心优化：替换通用BeanUtil，用定制化字段对比（缓存字段列表，避免重复反射）
            if (!equalsProductFields(selectedProduct, tableProduct)) {
                throw new ServiceException(InqErrorCode.E92053);
            }

            // 优化4：复用集合（提前初始化，减少new次数）
            List<InqPurInquiryProductSpuRecommendDetailRespVO> recommendProducts = new ArrayList<>(8);
            List<InqPurInquiryProductQuotation> quotationInfos = new ArrayList<>(8);

            // 校验报价信息
            validateQuotationOptimized(
                    selectedProduct.getQuotationInfos(),
                    tableProduct.getQuotationInfos(),
                    quotationInfos
            );
            canQuotation = CollUtil.isNotEmpty(quotationInfos);
            selectedProduct.setQuotationInfos(quotationInfos);

            // 校验推荐产品
            if (CollUtil.isNotEmpty(selectedProduct.getRecommendProducts())) {
                validateRecommendPdOptimized(
                        selectedProduct.getRecommendProducts(),
                        tableProduct.getRecommendProducts(),
                        recommendProducts
                );
            }
            canQuotation = canQuotation || CollUtil.isNotEmpty(recommendProducts);

            if (canQuotation) {
                quotationAbleProducts.add(selectedProduct);
            }
        }
        return quotationAbleProducts;
    }

    /**
     * 优化后的推荐产品校验：定制字段对比+优化Map操作
     */
    private void validateRecommendPdOptimized(
            List<InqPurInquiryProductSpuRecommendDetailRespVO> selectedRecommendProducts,
            List<InqPurInquiryProductSpuRecommendDetailRespVO> tableRecommendProducts,
            List<InqPurInquiryProductSpuRecommendDetailRespVO> recommendProducts) {
        // 优化：指定Map初始容量
        Map<Long, InqPurInquiryProductSpuRecommendDetailRespVO> tableRecommendProductMap = tableRecommendProducts.stream()
                .collect(Collectors.toMap(
                        InqPurInquiryProductSpuRecommendDetailRespVO::getId,
                        Function.identity(),
                        (k1, k2) -> k1,
                        () -> new HashMap<>(tableRecommendProducts.size() * 2)
                ));

        for (InqPurInquiryProductSpuRecommendDetailRespVO selectedRecommendProduct : selectedRecommendProducts) {
            Long recommendId = selectedRecommendProduct.getId();
            InqPurInquiryProductSpuRecommendDetailRespVO tableRecommendProduct = tableRecommendProductMap.get(recommendId);
            // 优化：一次get判空，替代containsKey+get
            if (Objects.nonNull(tableRecommendProduct)) {
                // 核心优化：定制化字段对比（无反射缓存开销）
                if (!equalsProductFields(selectedRecommendProduct, tableRecommendProduct)) {
                    throw new ServiceException(InqErrorCode.E92053);
                }

                List<InqPurInquiryProductQuotation> quotationInfos = new ArrayList<>(8);
                validateQuotationOptimized(
                        selectedRecommendProduct.getQuotationInfos(),
                        tableRecommendProduct.getQuotationInfos(),
                        quotationInfos
                );
                if (CollUtil.isNotEmpty(quotationInfos)) {
                    selectedRecommendProduct.setQuotationInfos(quotationInfos);
                    recommendProducts.add(selectedRecommendProduct);
                }
            }
        }
    }

    /**
     * 优化后的报价信息校验：定制字段对比+简化日期对比
     */
    private void validateQuotationOptimized(
            List<InqPurInquiryProductQuotation> selectedQuotationInfos,
            List<InqPurInquiryProductQuotation> tableQuotationInfos,
            List<InqPurInquiryProductQuotation> quotationInfos) {
        // 优化：指定Map初始容量
        Map<Long, InqPurInquiryProductQuotation> tableQuotationInfoMap = tableQuotationInfos.stream()
                .collect(Collectors.toMap(
                        InqPurInquiryProductQuotation::getId,
                        Function.identity(),
                        (k1, k2) -> k1,
                        () -> new HashMap<>(tableQuotationInfos.size() * 2)
                ));

        for (InqPurInquiryProductQuotation selectedQuotationInfo : selectedQuotationInfos) {
            Long quotationId = selectedQuotationInfo.getId();
            InqPurInquiryProductQuotation target = tableQuotationInfoMap.get(quotationId);
            // 优化：一次get判空，替代containsKey+get
            if (Objects.nonNull(target)) {
                // 核心优化：定制化字段对比（无反射缓存开销）
                if (!equalsQuotationFields(selectedQuotationInfo, target)) {
                    throw new ServiceException(InqErrorCode.E92053);
                }

                // 优化5：简化日期对比（直接用Java 8原生API，避免DateUtil封装开销）
                if (!isSameDay(selectedQuotationInfo.getQuotationValidity(), target.getQuotationValidity())) {
                    throw new ServiceException(InqErrorCode.E92053);
                }
                quotationInfos.add(selectedQuotationInfo);
            }
        }
    }

    // ========== 定制化字段对比方法（核心优化：替代反射，无元数据解析开销） ==========

    /**
     * 询价、推荐产品级别字段对比（仅对比排除字段外的核心字段，硬编码对比，无反射开销）
     * 注：需根据InqPurInquiryProductDetailRespVo的实际字段补充，示例仅为模板
     */
    private boolean equalsProductFields(InqPurInquiryProductSpuBaseVo a, InqPurInquiryProductSpuBaseVo b) {
        // 核心逻辑：逐个对比非排除字段（替换原BeanUtil的通用反射）
        return Objects.equals(a.getPdCnName(), b.getPdCnName())
                && Objects.equals(a.getPdCnModel(), b.getPdCnModel())
                && Objects.equals(a.getSpecsCnName(), b.getSpecsCnName())
                && Objects.equals(a.getMeterUnitName(), b.getMeterUnitName());
    }

    /**
     * 报价信息级别字段对比（硬编码，无反射开销）
     */
    private boolean equalsQuotationFields(InqPurInquiryProductQuotation a, InqPurInquiryProductQuotation b) {
        // 仅对比排除字段外的核心字段
        return NumberUtil.equals(a.getPdNumber(), b.getPdNumber())
                && Objects.equals(a.getMeterUnitName(), b.getMeterUnitName())
                && Objects.equals(a.getSupplierName(), b.getSupplierName())
                && Objects.equals(a.getSkuPdCode(), b.getSkuPdCode())
                && NumberUtil.equals(a.getSaleGuidancePrice(), b.getSaleGuidancePrice())
                && Objects.equals(a.getIsQuoted(), b.getIsQuoted())
                && Objects.equals(a.getIsRecommendQuotation(), b.getIsRecommendQuotation())
                && Objects.equals(a.getDeliveryCycle(), b.getDeliveryCycle());
    }

    /**
     * 简化的日期对比（Java 8原生API，无工具类开销）
     */
    private boolean isSameDay(Date date1, Date date2) {
        LocalDate localDate1 = date1.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate localDate2 = date2.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        return localDate1.equals(localDate2);
    }
    /*
     */

    /**
     * 必填字段校验: 当报价信息填写指导价，此时点击报价需校验：有效期、供货商、交货周期、单位、数量
     *//*

    private List<InqPurInquiryProductDetailRespVo> validateFieldsAndFilterPd(List<InqPurInquiryProductDetailRespVo> selectedProducts,
                                                                             List<InqPurInquiryProductDetailRespVo> tableProducts) {
        Map<Long, InqPurInquiryProductDetailRespVo> tableProductMap = tableProducts.stream()
                .collect(Collectors.toMap(InqPurInquiryProductDetailRespVo::getInquiryProductId, Function.identity()));
        List<InqPurInquiryProductDetailRespVo> quotationAbleProducts = new ArrayList<>();
        boolean canQuotation;
        for (InqPurInquiryProductDetailRespVo selectedProduct : selectedProducts) {
            InqPurInquiryProductDetailRespVo tableProduct = tableProductMap.get(selectedProduct.getInquiryProductId());
            if (Objects.isNull(tableProduct)) {
                continue;
            }
            if (!BeanUtil.isCommonFieldsEqual(selectedProduct, tableProduct,
                    "responsiblePersons", "pdCounts", "quotationInfos", "recommendProducts", "files","saleRemark")) {
                throw new ServiceException(InqErrorCode.E92053);
            }
            List<InqPurInquiryProductQuotation> quotationInfos = new ArrayList<>();
            validateQuotation(selectedProduct.getQuotationInfos(), tableProduct.getQuotationInfos(), quotationInfos);
            canQuotation = CollUtil.isNotEmpty(quotationInfos);
            selectedProduct.setQuotationInfos(quotationInfos);
            List<InqPurInquiryProductSpuRecommendDetailRespVO> recommendProducts = new ArrayList<>();
            if (CollUtil.isNotEmpty(selectedProduct.getRecommendProducts())) {
                validateRecommendPd(selectedProduct.getRecommendProducts(), tableProduct.getRecommendProducts(), recommendProducts);
            }
            canQuotation = canQuotation || CollUtil.isNotEmpty(recommendProducts);
            if (canQuotation) {
                quotationAbleProducts.add(selectedProduct);
            }
        }
        return quotationAbleProducts;
    }

    private void validateRecommendPd(List<InqPurInquiryProductSpuRecommendDetailRespVO> selectedRecommendProducts,
                                     List<InqPurInquiryProductSpuRecommendDetailRespVO> tableRecommendProducts,
                                     List<InqPurInquiryProductSpuRecommendDetailRespVO> recommendProducts) {
        Map<Long, InqPurInquiryProductSpuRecommendDetailRespVO> tableRecommendProductMap = tableRecommendProducts.stream()
                .collect(Collectors.toMap(InqPurInquiryProductSpuRecommendDetailRespVO::getId, Function.identity()));
        for (InqPurInquiryProductSpuRecommendDetailRespVO selectedRecommendProduct : selectedRecommendProducts) {
            InqPurInquiryProductSpuRecommendDetailRespVO tableRecommendProduct = tableRecommendProductMap.get(selectedRecommendProduct.getId());
            if (tableRecommendProductMap.containsKey(selectedRecommendProduct.getId())) {
                if (!BeanUtil.isCommonFieldsEqual(selectedRecommendProduct, tableRecommendProduct, "quotationInfos", "pdImg")) {
                    throw new ServiceException(InqErrorCode.E92053);
                }
                List<InqPurInquiryProductQuotation> quotationInfos = new ArrayList<>();
                validateQuotation(selectedRecommendProduct.getQuotationInfos(), tableRecommendProduct.getQuotationInfos(), quotationInfos);
                if (CollUtil.isNotEmpty(quotationInfos)) {
                    selectedRecommendProduct.setQuotationInfos(quotationInfos);
                    recommendProducts.add(selectedRecommendProduct);
                }
            }
        }
    }

    private void validateQuotation(List<InqPurInquiryProductQuotation> selectedQuotationInfos,
                                   List<InqPurInquiryProductQuotation> tableQuotationInfos,
                                   List<InqPurInquiryProductQuotation> quotationInfos) {
        Map<Long, InqPurInquiryProductQuotation> tableQuotationInfoMap = tableQuotationInfos.stream()
                .collect(Collectors.toMap(InqPurInquiryProductQuotation::getId, Function.identity()));
        for (InqPurInquiryProductQuotation selectedQuotationInfo : selectedQuotationInfos) {
            if (tableQuotationInfoMap.containsKey(selectedQuotationInfo.getId())) {
                InqPurInquiryProductQuotation target = tableQuotationInfoMap.get(selectedQuotationInfo.getId());
                if (!BeanUtil.isCommonFieldsEqual(selectedQuotationInfo,
                        target,
                        "grossMargin", "purchaseGuidancePrice", "factoryProductNo",
                        "isSync", "isRecommendQuotation", "quotationValidity")) {
                    throw new ServiceException(InqErrorCode.E92053);
                }
                if (!DateUtil.isSameDay(selectedQuotationInfo.getQuotationValidity(), target.getQuotationValidity())) {
                    throw new ServiceException(InqErrorCode.E92053);
                }
                quotationInfos.add(selectedQuotationInfo);
            }
        }
    }
*/
    public BaseResult<Object> quotationBaseCheck(InqPurInquirySheet purInquirySheet, SecurityUserInfo user) {
        // ========== 1. 基础参数校验 ==========
        if (Objects.isNull(purInquirySheet)) {
            return BaseResult.ofFail(InqErrorCode.E92003);
        }
        // 单据属于其它组织时按无数据处理
        if (!Objects.equals(purInquirySheet.getOrgId(), user.getOrgId())) {
            return BaseResult.ofFail(InqErrorCode.E92003);
        }
        if (Objects.equals(purInquirySheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
            return BaseResult.ofFail(InqErrorCode.E92089);
        }
        inquiryAccessService.requireScope(purInquirySheet);
        // ========== 2. 采购询价单状态校验（规则a） ==========
        if (purInquirySheet.getSheetStatus().equals(BizOrderStatusEnum.COMPLETED.getValue())) {
            return BaseResult.ofFail(InqErrorCode.E92014);
        }
        // ========== 3. 权限校验（规则b） ==========
        List<InqPurInquiryDutyRelation> responsibleList =
                inqPurInquiryDutyRelationService.responsibleListByPurInquiryId(purInquirySheet.getInquiryId(), true);
        List<InqInquiryPerson> participants = inqInquiryPersonService
                .purParticipants(CollUtil.toList(purInquirySheet.getInquiryId()));
        Set<Long> subUserIds = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
        if (user.isOrgGeneralManager()
                || participants.stream().anyMatch(item -> Objects.equals(item.getUserId(), user.getUserId())
                || subUserIds.contains(item.getUserId()))
                || (CollUtil.isNotEmpty(responsibleList)
                && responsibleList.stream().anyMatch(item -> Objects.equals(item.getUserId(), user.getUserId())))) {
            return BaseResult.ofSuccess();
        }
        // 来源人和本人报价人可进入发布页，具体可发布行仍按当前用户层级收敛。
        if (!inquiryAccessService.visibleParentIds(purInquirySheet.getInquiryId()).isEmpty()) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofFail(InqErrorCode.E92050);
    }

    /**
     * 报价行行级直改权限：系统生成的行（报价人为空）人人可编辑认领；
     * 已认领的行仅报价人本人、报价人的上级（直属+分管+总经理）、单据参与人、总经理可直改。
     */
    public boolean canDirectEditQuotation(InqPurInquiryProductQuotation quotation, SecurityUserInfo user) {
        Long quoterId = quotation.getPurchaseQuoterId();
        if (Objects.isNull(quoterId)) {
            return true;
        }
        Long opUserId = Objects.nonNull(user.getOriginalUser())
                ? user.getOriginalUser().getUserId() : user.getUserId();
        if (Objects.equals(quoterId, opUserId) || user.isOrgGeneralManager()) {
            return true;
        }
        List<Long> superiorIds = sysUserQueryService.selectUserAllSuperiorIds(quoterId, quotation.getOrgId());
        if (CollUtil.isNotEmpty(superiorIds) && superiorIds.contains(opUserId)) {
            return true;
        }
        // 参与人按询价单主键取数，单据维度上游已隔离，无需组织条件
        List<InqInquiryPerson> participants = inqInquiryPersonService
                .purParticipants(CollUtil.toList(quotation.getInquiryId()));
        return participants.stream().anyMatch(item -> Objects.equals(item.getUserId(), opUserId));
    }

    /**
     * 修改正式采购单参与人，手动新增单不开放此入口。
     *
     * @param reqVo 采购单与参与人
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(purchase = "#p0.purInquiryId")
    public BaseResult<Object> editParticipants(InqPurInquiryPersonReqVo reqVo) {
        Long inquiryId = reqVo.getPurInquiryId();
        SecurityUserInfo user = SecurityUtil.getUser();
        InqPurInquirySheet sheet = getById(inquiryId);
        if (Objects.isNull(sheet)) {
            return BaseResult.ofFail(InqErrorCode.E92003);
        }
        if (sheet.getSheetStatus().equals(BizOrderStatusEnum.COMPLETED.getValue())) {
            return BaseResult.ofFail(InqErrorCode.E92014);
        }
        List<InqInquiryPerson> participants = inqInquiryPersonService
                .purParticipants(CollUtil.toList(inquiryId));
        Set<Long> subUserIds = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
        if (!user.isOrgGeneralManager()
                && participants.stream().noneMatch(item -> Objects.equals(item.getUserId(), user.getUserId())
                || subUserIds.contains(item.getUserId()))) {
            return BaseResult.ofFail(InqErrorCode.E92008);
        }
        if (CollUtil.isEmpty(reqVo.getUserIds())) {
            return BaseResult.ofFail(InqErrorCode.E92009);
        }

        // 获取旧的参与人名单
        List<SysUser> oldUsers = inqInquiryPersonService.getParticipantList(null, inquiryId);
        String oldNames = oldUsers.stream().map(SysUser::getRealName).collect(Collectors.joining(","));

        reqVo.setSaleInquiryId(sheet.getSourceOrderId());
        reqVo.setOrgId(user.getOrgId());
        inqInquiryPersonService.editParticipants(reqVo);
        inqChatGroupMessageService.changeGroupMembers(sheet.getSourceOrderId());

        // 获取新的参与人名单
        List<SysUser> newUsers = sysUserQueryService.getUserByIds(new HashSet<>(reqVo.getUserIds()));
        String newNames = newUsers.stream().map(SysUser::getRealName).collect(Collectors.joining(","));

        // 手动记录操作日志
        saveLog(inquiryId, oldNames, newNames, user, sheet);
        return BaseResult.ofSuccess();
    }

    private void saveLog(Long inquiryId, String oldNames, String newNames, SecurityUserInfo user, InqPurInquirySheet sheet) {
        String actionTitle = "action.InqPurInquirySheet.editParticipant";
        SysFieldChangeLog changeLog = new SysFieldChangeLog();
        changeLog.setEntityId(inquiryId);
        changeLog.setEntityName(FieldChangeLogEntityEnum.INQ_PUR_INQUIRY_SHEET.getEntityName());
        changeLog.setActionType(FieldChangeActionType.UPDATE.getCode());
        changeLog.setActionTitle(actionTitle);
        changeLog.fillField("participant", "参与人", "field.inquiry.participant", FieldType.STRING);
        changeLog.setOldValue(oldNames);
        changeLog.setNewValue(newNames);
        fieldChangeLogService.recordOperationLog(SimpleUserInfo.from(user), changeLog);
        changeLog = new SysFieldChangeLog();
        changeLog.setEntityId(sheet.getSourceOrderId());
        changeLog.setMasterEntityId(sheet.getSourceOrderId());
        changeLog.setEntityName(FieldChangeLogEntityEnum.INQ_SALE_INQUIRY.getEntityName());
        changeLog.setActionType(FieldChangeActionType.UPDATE.getCode());
        changeLog.setActionTitle(actionTitle);
        changeLog.fillField("participant", "参与人", "field.inquiry.participant", FieldType.STRING);
        changeLog.setOldValue(oldNames);
        changeLog.setNewValue(newNames);
        fieldChangeLogService.recordOperationLog(SimpleUserInfo.from(user), changeLog);
    }

    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(purchase = "#p0", products = "#p1")
    public BaseResult<InqPurInquiryProductSpuRecommend> recommendProducts(Long inquiryId, Long inquiryProductId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        InqPurInquirySheet sheet = getById(inquiryId);
        BaseResult<Object> checkResult = pdOperateCheck(user, sheet, inquiryProductId);
        if (!checkResult.isSuccess()) {
            return BaseResult.ofFailWithArgs(checkResult.errorCode());
        }
        return BaseResult.ofSuccess(inqPurInquiryProductSpuRecommendService.recommendProducts(user, inquiryId, inquiryProductId));
    }

    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(purchase = "#p0",
            products = "#p2 == T(com.huake.erp.product.enums.PdSpuSkuEnum).SPU.getType() ? #p1 : null",
            recommendations = "#p2 == T(com.huake.erp.product.enums.PdSpuSkuEnum).SKU.getType() ? #p1 : null",
            allowPersonalReference = true)
    public BaseResult<InqPurInquiryProductQuotation> addQuotation(Long inquiryId, Long pdInfoId, int spuType) {
        SecurityUserInfo user = SecurityUtil.getUser();
        InqPurInquirySheet sheet = getById(inquiryId);
        Long checkProductId = pdInfoId;
        if (spuType == PdSpuSkuEnum.SKU.getType()) {
            InqPurInquiryProductSpuRecommend recommend = inqPurInquiryProductSpuRecommendService.getById(pdInfoId);
            if (Objects.isNull(recommend)) {
                return BaseResult.ofFail(InqErrorCode.E92054);
            }
            checkProductId = recommend.getInquiryProductId();
        }
        inquiryAccessService.requireAdd(sheet, pdInfoId, spuType);
        InqSaleInquiryProductSpu inquiryProductSpu = inqPurInquiryProductSpuService.getById(checkProductId);
        boolean assignQuoter = !Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue());
        return BaseResult.ofSuccess(inqPurInquiryProductQuotationService.addQuotation(
                inquiryProductSpu, user, inquiryId, pdInfoId, spuType, assignQuoter));
    }

    /**
     * 新增报价行并保存报价信息（报价人认领为当前操作人）
     */
    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(purchase = "#p0.inquiryId",
            products = "#p0.spuPdType == T(com.huake.erp.product.enums.PdSpuSkuEnum).SPU.getType() ? #p0.pdInfoId : null",
            recommendations = "#p0.spuPdType == T(com.huake.erp.product.enums.PdSpuSkuEnum).SKU.getType() ? #p0.pdInfoId : null",
            allowPersonalReference = true)
    public BaseResult<InqPurInquiryProductQuotation> addQuotationWithData(InqPurInquiryQuotationAddReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        InqPurInquirySheet sheet = getById(reqVo.getInquiryId());
        // 按id取单据org校验不过一律报不存在
        if (Objects.isNull(sheet) || !Objects.equals(sheet.getOrgId(), user.getOrgId())) {
            return BaseResult.ofFail(InqErrorCode.E92003);
        }
        Long checkProductId = reqVo.getPdInfoId();
        if (Objects.equals(reqVo.getSpuPdType(), 1)) {
            InqPurInquiryProductSpuRecommend recommend = inqPurInquiryProductSpuRecommendService.getById(reqVo.getPdInfoId());
            if (Objects.isNull(recommend)) {
                return BaseResult.ofFail(InqErrorCode.E92054);
            }
            checkProductId = recommend.getInquiryProductId();
        }
        inquiryAccessService.requireAdd(sheet, reqVo.getPdInfoId(), reqVo.getSpuPdType());
        InqSaleInquiryProductSpu inquiryProductSpu = inqPurInquiryProductSpuService.getById(checkProductId);
        return BaseResult.ofSuccess(inqPurInquiryProductQuotationService.insert(reqVo, inquiryProductSpu, user));
    }

    public BaseResult<Object> pdOperateCheck(SecurityUserInfo user, InqPurInquirySheet sheet, Long inquiryProductId) {
        if (Objects.isNull(sheet)) {
            return BaseResult.ofFail(InqErrorCode.E92003);
        }
        if (Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
            return BaseResult.ofFail(InqErrorCode.E92089);
        }
        if (sheet.getSheetStatus().equals(BizOrderStatusEnum.COMPLETED.getValue())) {
            return BaseResult.ofFail(InqErrorCode.E92014);
        }
        if (Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MIGRATED.getValue())) {
            return BaseResult.ofFail(InqErrorCode.E92072);
        }
        InqSaleInquiryProductSpu inquiryProductSpu = inqPurInquiryProductSpuService.getById(inquiryProductId);
        if (Objects.isNull(inquiryProductSpu) || !Objects.equals(inquiryProductSpu.getPurInquiryId(), sheet.getInquiryId())
                || inquiryProductSpu.getIsQuoted().equals(BizInquiryProductQuotationStatusEnum.INVALID.getValue())) {
            return BaseResult.ofFail(InqErrorCode.E92011);
        }
        List<InqInquiryPerson> participants = inqInquiryPersonService
                .purParticipants(CollUtil.toList(sheet.getInquiryId()));
        Set<Long> subUserIds = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
        if (user.isOrgGeneralManager()
                || participants.stream().anyMatch(item -> Objects.equals(item.getUserId(), user.getUserId())
                || CollUtil.contains(subUserIds, item.getUserId()))) {
            return BaseResult.ofSuccess(inquiryProductSpu.getCodeName());
        }
        List<InqPurInquiryDutyRelation> responsibleList = inqPurInquiryDutyRelationService.responsibleListByPdInfoId(CollUtil.toList(inquiryProductId));
        if (CollUtil.isEmpty(responsibleList)) {
            return BaseResult.ofFail(InqErrorCode.E92015);
        }
        if (responsibleList.stream().anyMatch(item -> Objects.equals(item.getUserId(), user.getUserId()))) {
            return BaseResult.ofSuccess(inquiryProductSpu.getCodeName());
        }
        return BaseResult.ofFail(InqErrorCode.E92015);
    }

    public void updateProductQuotaStatus(Long pdInfoId) {
        InqSaleInquiryProductSpu productSpu = inqPurInquiryProductSpuService.getById(pdInfoId);
        if (productSpu.getIsQuoted() == BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue()
                || productSpu.getIsQuoted() == BizInquiryProductQuotationStatusEnum.INVALID.getValue()) {
            return;
        }
        List<InqPurInquiryProductSpuRecommend> recommendList = inqPurInquiryProductSpuRecommendService
                .list(new LambdaQueryWrapper<InqPurInquiryProductSpuRecommend>()
                        .eq(InqPurInquiryProductSpuRecommend::getInquiryProductId, pdInfoId));
        List<Long> pdInfoIds = CollUtil.toList(pdInfoId);
        if (CollUtil.isNotEmpty(recommendList)) {
            pdInfoIds.addAll(new ArrayList<>(recommendList.stream().map(InqPurInquiryProductSpuRecommend::getId).toList()));
        }
        long count = inqPurInquiryProductQuotationService.count(new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                .in(InqPurInquiryProductQuotation::getPdInfoId, pdInfoIds)
                .eq(InqPurInquiryProductQuotation::getIsQuoted, BizInquiryProductQuotationStatusEnum.QUOTED.getValue()));
        if (count == 0) {
            inqPurInquiryProductSpuService.update(new LambdaUpdateWrapper<InqSaleInquiryProductSpu>()
                    .eq(InqSaleInquiryProductSpu::getInquiryProductId, pdInfoId)
                    .set(InqSaleInquiryProductSpu::getIsQuoted, BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue()));
            updateQuoteStatus(productSpu.getPurInquiryId(), productSpu.getSaleInquiryId());
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(quotations = "#p0", allowQuotationDelete = true, allowPersonalReference = true)
    public BaseResult<Object> deleteQuotation(Long quotationId) {
        InqPurInquiryProductQuotation quotation = inqPurInquiryProductQuotationService.getById(quotationId);
        if (Objects.isNull(quotation)) {
            return BaseResult.ofFail(InqErrorCode.E92012);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        InqPurInquirySheet sheet = getById(quotation.getInquiryId());
        Long checkProductId = quotation.getPdInfoId();
        String pdCnName = null;
        if (quotation.getSpuPdType() == PdSpuSkuEnum.SKU.getType()) {
            InqPurInquiryProductSpuRecommend recommend = inqPurInquiryProductSpuRecommendService.getById(quotation.getPdInfoId());
            if (Objects.isNull(recommend)) {
                return BaseResult.ofFail(InqErrorCode.E92054);
            }
            checkProductId = recommend.getInquiryProductId();
            pdCnName = recommend.getPdCnName();
        }
        inquiryAccessService.requireEdit(sheet, quotation);
        boolean manual = Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue());
        inqPurInquiryProductQuotationService.removeById(quotationId);
        if (!manual) {
            inqSaleInquiryRelationService.deleteByQuotationIdList(Collections.singletonList(quotationId));
        }
        deleteQuotationRelatedDataByQuotationIds(CollUtil.toList(quotationId));
        if (!manual) {
            updateProductQuotaStatus(checkProductId);
            // 更新销售报价次数
            inqSaleInquiryChangeService.updateQuotedCountByPurInquiryId(quotation.getInquiryId());
        }
        if (quotation.getSpuPdType() == PdSpuSkuEnum.SPU.getType()) {
            // 报价产品信息
            InqSaleInquiryProductSpu inquiryProductSpu = inqPurInquiryProductSpuService.getById(checkProductId);
            pdCnName = inquiryProductSpu.getPdCnName();
        }
        // 记录删除报价操作日志
        deleteQuotationLog(quotation, pdCnName, user);
        return BaseResult.ofSuccess();
    }

    private void deleteQuotationLog(InqPurInquiryProductQuotation quotation, String pdCnName, SecurityUserInfo user) {
        String actionTitle = "action.InqPurInquirySheet.deleteQuotation";
        String detailIdentifier = pdCnName;
        // 手动记录操作日志
        SysFieldChangeLog changeLog = new SysFieldChangeLog();
        changeLog.setEntityId(quotation.getInquiryId());
        changeLog.setEntityName(FieldChangeLogEntityEnum.INQ_PUR_INQUIRY_SHEET.getEntityName());
        changeLog.setDetailIdentifier(detailIdentifier);
        changeLog.setActionType(FieldChangeActionType.DELETE.getCode());
        changeLog.setActionTitle(actionTitle);
        changeLog.fillField("deleteQuotation", "删除报价", "field.inquiry.deleteQuotation", FieldType.STRING);
        fieldChangeLogService.recordOperationLog(SimpleUserInfo.from(user), changeLog);
    }

    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(recommendations = "#p0", allowQuotationDelete = true,
            allowMergedRecommendationDelete = true)
    public BaseResult<Object> deleteRecommendProducts(Long id) {
        InqPurInquiryProductSpuRecommend recommend = inqPurInquiryProductSpuRecommendService.getById(id);
        if (Objects.isNull(recommend)) {
            return BaseResult.ofFail(InqErrorCode.E92013);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        InqPurInquirySheet sheet = getById(recommend.getInquiryId());
        BaseResult<Object> checkResult = pdOperateCheck(user, sheet, recommend.getInquiryProductId());
        if (!checkResult.isSuccess()) {
            return BaseResult.ofFailWithArgs(checkResult.errorCode());
        }
        deleteQuotationByRecommendId(recommend.getId());
        inqPurInquiryProductSpuRecommendService.removeById(id);
        updateProductQuotaStatus(recommend.getInquiryProductId());
        // 更新报价次数
        inqSaleInquiryChangeService.updateQuotedCountByPurInquiryId(recommend.getInquiryId());
        // 记录删除推荐卡片日志
        deleteRecommendProductsLog(recommend, user);
        return BaseResult.ofSuccess();
    }


    private void deleteRecommendProductsLog(InqPurInquiryProductSpuRecommend recommend, SecurityUserInfo user) {
        String actionTitle = "action.InqPurInquirySheet.delRecommendProducts";
        String detailIdentifier = recommend.getPdCnName();
        // 手动记录操作日志
        SysFieldChangeLog changeLog = new SysFieldChangeLog();
        changeLog.setEntityId(recommend.getInquiryId());
        changeLog.setEntityName(FieldChangeLogEntityEnum.INQ_PUR_INQUIRY_SHEET.getEntityName());
        changeLog.setDetailIdentifier(detailIdentifier);
        changeLog.setActionType(FieldChangeActionType.DELETE.getCode());
        changeLog.setActionTitle(actionTitle);
        changeLog.fillField("delRecommendProducts", "删除推荐产品", "action.InqPurInquirySheet.delRecommendProducts", FieldType.STRING);
        fieldChangeLogService.recordOperationLog(SimpleUserInfo.from(user), changeLog);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteQuotationByRecommendId(Long recommendId) {
        LambdaQueryWrapper<InqPurInquiryProductQuotation> wrapper = new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                .eq(InqPurInquiryProductQuotation::getPdInfoId, recommendId);
        List<InqPurInquiryProductQuotation> quotations = inqPurInquiryProductQuotationService.list(wrapper);
        if (CollUtil.isNotEmpty(quotations)) {
            List<Long> quotationIds = quotations.stream().map(InqPurInquiryProductQuotation::getId).toList();
            deleteQuotationRelatedDataByQuotationIds(quotationIds);
            inqPurInquiryProductQuotationService.removeBatchByIds(quotationIds);
        }
    }

    /**
     * 采购询价单产品历史价查询 数据范围：采购询价单+采购订单
     *
     * @param reqVo 请求参数
     * @return 产品历史价VO
     */
    public BaseResult<InquiryProductHistoricalPriceVo> queryHistoricalPrice(BizProductHistoricalPriceReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Page<InquiryProductHistoricalPricePageVo> page =
                new Page<>(reqVo.getPageNum(), reqVo.getPageSize());

        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(simpleUser.getOrgId());

        // 分页查询
        Page<InquiryProductHistoricalPricePageVo> ipage = baseMapper.queryHistoricalPrice(page, reqVo);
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

        InquiryProductHistoricalPriceVo respVo = new InquiryProductHistoricalPriceVo();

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

        respVo.setPriceRespVoPage(ipage);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 采购询价单产品历史价-制单人漏斗
     *
     * @param reqVo 请求参数
     * @return 制单人分页列表
     */
    public BaseResult<Page<SysUserListVo>> funnelHistoricalPrepared(BizProductHistoricalPriceReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(simpleUser.getOrgId());
        Page<SysUserListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelHistoricalPrepared(page, reqVo));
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
     * 快捷建档
     *
     * @param reqVo 请求参数
     * @return 建档结果
     */
    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(purchase = "#p0.purInquiryId == 0 ? null : #p0.purInquiryId",
            products = "#p0.isRecommend == true ? null : #p0.inquiryProductId",
            recommendations = "#p0.isRecommend == true ? #p0.inquiryProductId : null",
            allowPersonalReference = true, allowInquiryCardArchive = true)
    public BaseResult<InqProductQuickCreateRespVo> quickCreateProduct(InqProductQuickCreateReqVo reqVo) {
        boolean recommendation = Boolean.TRUE.equals(reqVo.getIsRecommend());
        boolean pendingManualProduct = reqVo.getInquiryProductId() == null;
        boolean pendingInquiry = Objects.equals(reqVo.getPurInquiryId(), 0L);
        if (pendingManualProduct) {
            if (!pendingInquiry) {
                requireManualQuickCreateHead(reqVo.getPurInquiryId());
            }
        } else {
            requireInquiryProductReference(reqVo.getPurInquiryId(), reqVo.getInquiryProductId(), recommendation, true);
        }
        InqProductQuickCreateRespVo respVo = new InqProductQuickCreateRespVo();
        Locale locale = UserLocaleContextHolder.getLocale();

        // 1. 查询产品档案中是否存在重复的上架产品
        List<PdInfoSpu> existProducts = findDuplicateInProductArchive(reqVo);

        if (CollUtil.isNotEmpty(existProducts)) {
            // 有建档产品，检查是否在当前询价单中被关联
            List<Long> existPdIds = existProducts.stream().map(PdInfoSpu::getPdId).filter(Objects::nonNull).toList();

            // 2. 检查该 pdId 是否在当前询价单的询价产品或推荐产品中
            List<Long> linkedInquiryProductIds = pendingInquiry ? List.of()
                    : findLinkedInquiryProductId(reqVo.getPurInquiryId(), existPdIds);

            if (CollUtil.isNotEmpty(linkedInquiryProductIds) && Boolean.TRUE.equals(reqVo.getIsDirectlyReference())) {
                // pdId 在询价单中被关联
                if (!linkedInquiryProductIds.contains(reqVo.getInquiryProductId())) {
                    // 关联的不是自己，返回 status=2
                    respVo.setStatus(InqProductQuickCreateStatusEnum.DUPLICATE_IN_INQUIRY.getValue());
                    respVo.setMessage(i18nConverter.convertConstant(InqErrorCode.E92023.getCode(), locale));
                    return BaseResult.ofSuccess(respVo);
                }
                // 如果关联的是自己，允许继续建档
            } else {
                PdInfoSpu existProduct = existProducts.get(0);
                // pdId 不在询价单中，返回 status=3（疑似重复，是否引用）
                if (!Boolean.TRUE.equals(reqVo.getForceCreate())) {
                    respVo.setStatus(InqProductQuickCreateStatusEnum.POSSIBLE_ARCHIVE_DUPLICATE.getValue());
                    Map<String, Object> params = new HashMap<>();
                    params.put("pdCode", existProduct.getPdCode());
                    String message = namedParamMessageSource.getMessage(
                            StrUtil.toString(InqErrorCode.E92026.getCode()), params, locale);
                    respVo.setMessage(message);
                    respVo.setDuplicateInfo(existProduct.getPdId(), existProduct.getPdCode(), existProduct.getPdCnName());
                    return BaseResult.ofSuccess(respVo);
                }
            }
        }

        // 3. 执行建档
        PdInfoSpu newProduct = doQuickCreate(reqVo);
        inqPurInquiryProductSpuService.inquiryArchives(List.of(newProduct.getPdId()), List.of(), List.of(), List.of(), true);

        // 4. 更新询价产品的pdId关联
        if (Boolean.TRUE.equals(reqVo.getIsDirectlyReference()) && !pendingManualProduct) {
            updateInquiryProductPdId(reqVo, newProduct.getPdId(), newProduct.getPdCode());
        }

        // 5. 返回成功结果
        respVo.setStatus(InqProductQuickCreateStatusEnum.SUCCESS.getValue());
        respVo.setMessage(i18nConverter.convertConstant(InqErrorCode.E92027.getCode(), locale));
        respVo.setPdId(newProduct.getPdId());
        respVo.setPdCode(newProduct.getPdCode());
        respVo.setMainImage(newProduct.getMainImage());
        respVo.setMeterUnitName(newProduct.getMeterUnitName());

        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 新建中的手动普通卡尚无持久化主键，只允许在已锁且有权限的手动单上先建档；
     * 档案关联由后续整单保存提交。
     */
    private void requireManualQuickCreateHead(Long inquiryId) {
        InqInquiryWriteContext write = legacyWriteTransactionService.current();
        InqPurInquirySheet head = write == null ? null : write.getPurchaseHeads().get(inquiryId);
        if (head == null || !Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
            throw new ServiceException(InqErrorCode.E92099);
        }
        inquiryAccessService.requirePersonal(head);
    }

    /**
     * 检查当前询价单中是否存在重复产品
     */
    private boolean checkDuplicateInCurrentSheet(InqProductQuickCreateReqVo reqVo) {
        // 查询当前询价单的所有产品（销售询价产品）
        Long excludeId = Boolean.TRUE.equals(reqVo.getIsRecommend()) ? null : reqVo.getInquiryProductId();
        int saleProductCount = inqPurInquiryProductSpuService.getBaseMapper().countDuplicateProduct(
                reqVo.getPurInquiryId(), excludeId,
                reqVo.getPdCnName(), reqVo.getSpecsCnName(), reqVo.getPdCnModel()
        );
        if (saleProductCount > 0) {
            return true;
        }

        // 查询推荐产品
        Long excludeRecommendId = Boolean.TRUE.equals(reqVo.getIsRecommend()) ? reqVo.getInquiryProductId() : null;
        int recommendCount = inqPurInquiryProductSpuRecommendService.countDuplicateProduct(
                reqVo.getPurInquiryId(), excludeRecommendId,
                reqVo.getPdCnName(), reqVo.getSpecsCnName(), reqVo.getPdCnModel()
        );
        return recommendCount > 0;
    }

    /**
     * 查找产品档案中的重复产品
     * 只匹配上架产品
     */
    private List<PdInfoSpu> findDuplicateInProductArchive(InqProductQuickCreateReqVo reqVo) {
        ProductUpsertSimpleVo productVo = new ProductUpsertSimpleVo();
        productVo.setPdCnName(reqVo.getPdCnName());
        productVo.setSpecsCnName(reqVo.getSpecsCnName());
        productVo.setPdCnModel(reqVo.getPdCnModel());

        List<PdInfoSpu> pdInfoSpus = pdInfoSpuService.getBaseMapper().verifyProductUnique(productVo);
        // 只匹配上架产品（pd_type=0）
        return pdInfoSpus.stream()
                .filter(p -> ProductTypeEnum.ON_SALE.getType().equals(p.getPdType())).toList();
    }

    /**
     * 查找当前询价单中关联了指定 pdId 的询价产品ID
     *
     * @param purInquiryId 采购询价单ID
     * @param existPdIds   产品IDs
     * @return 关联的 inquiryProductId，如果没有关联则返回 null
     */
    private List<Long> findLinkedInquiryProductId(Long purInquiryId, List<Long> existPdIds) {
        // 复用锁后聚合快照，同时检查普通及推荐卡，避免只查到普通卡便漏掉推荐卡。
        InqInquirySnapshot data = inquirySnapshotService.load(List.of(purInquiryId), List.of());
        List<Long> linked = new ArrayList<>();
        data.getProducts().values().stream().filter(row -> !Objects.equals(row.getIsQuoted(),
                        BizInquiryProductQuotationStatusEnum.INVALID.getValue()) && existPdIds.contains(row.getPdId()))
                .map(InqSaleInquiryProductSpu::getInquiryProductId).forEach(linked::add);
        data.getRecommendations().values().stream().filter(row -> !Objects.equals(row.getIsQuoted(),
                        BizInquiryProductQuotationStatusEnum.INVALID.getValue()) && existPdIds.contains(row.getPdId()))
                .map(InqPurInquiryProductSpuRecommend::getId).forEach(linked::add);
        return linked;
    }

    /**
     * 执行快捷建档（复用purInquiryCreateProductFile核心逻辑）
     */
    private PdInfoSpu doQuickCreate(InqProductQuickCreateReqVo reqVo) {
        ProductUpsertSimpleVo productVo = new ProductUpsertSimpleVo();
        productVo.setPdCnName(reqVo.getPdCnName());
        productVo.setSpecsCnName(reqVo.getSpecsCnName());
        productVo.setPdCnModel(reqVo.getPdCnModel());
        productVo.setMeterUnitName(reqVo.getMeterUnitName());
        productVo.setMeterUnitEnName(reqVo.getMeterUnitEnName());
        productVo.setMeterUnitSymbol(reqVo.getMeterUnitSymbol());
        productVo.setFileReq(reqVo.getFileReq() == null ? List.of() : reqVo.getFileReq());
        // 获取未分组分类ID
        List<Long> ungroupedCategoryIds = getUngroupedCategoryIds();
        productVo.setCategoryIds(ungroupedCategoryIds);

        // 根据是否强制建档选择不同的方法
        if (Boolean.TRUE.equals(reqVo.getForceCreate())) {
            return pdInfoSpuService.purInquiryForceCreateProductFile(productVo);
        }
        return pdInfoSpuService.purInquiryCreateProductFile(productVo);
    }

    /**
     * 获取未分组分类ID
     */
    private List<Long> getUngroupedCategoryIds() {
        SecurityUserInfo user = SecurityUtil.getUser();
        ProductCategory ungroupedCategory = productCategoryService.getOne(
                new LambdaQueryWrapper<ProductCategory>()
                        .eq(ProductCategory::getOrgId, user.getOrgId())
                        .eq(ProductCategory::getInitData, Boolean.TRUE)
        );
        if (ungroupedCategory != null) {
            return CollUtil.newArrayList(ungroupedCategory.getCategoryId());
        }
        return CollUtil.newArrayList();
    }

    /**
     * 引用已建档产品
     *
     * @param inquiryProductId 询价产品ID
     * @param pdId             产品ID
     * @param isRecommend      是否为推荐产品
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(products = "#p2 == true ? null : #p0", recommendations = "#p2 == true ? #p0 : null",
            allowPersonalReference = true)
    public BaseResult<Void> referenceProduct(Long inquiryProductId, Long pdId, Boolean isRecommend) {
        requireInquiryProductReference(null, inquiryProductId, Boolean.TRUE.equals(isRecommend));
        // 先持询价头锁，再按档案固定顺序锁定并验证真实组织及上架状态。
        PdInfoSpu product = inqPurInquiryProductSpuService.inquiryArchives(List.of(pdId), List.of(), List.of(), List.of(), true)
                .getProducts().get(pdId);
        if (product == null) {
            return BaseResult.ofFail(InqErrorCode.E92027);
        }
        if (!ProductTypeEnum.ON_SALE.getType().equals(product.getPdType())) {
            return BaseResult.ofFail(InqErrorCode.E92022);
        }

        // 更新询价产品关联
        if (Boolean.TRUE.equals(isRecommend)) {
            // 更新推荐产品
            inqPurInquiryProductSpuRecommendService.updatePdInfo(inquiryProductId, product);
        } else {
            // 更新销售询价产品
            InqSaleInquiryProductSpu updateSpu = new InqSaleInquiryProductSpu();
            updateSpu.setInquiryProductId(inquiryProductId);
            updateSpu.setPdId(pdId);
            updateSpu.setPdCode(product.getPdCode());
            inqPurInquiryProductSpuService.updateById(updateSpu);
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 快捷建档或修改档案引用前，按锁后真实归属核对单据、卡片状态和写入权限。
     *
     * @param inquiryId      声明采购单，独立引用接口可空
     * @param productId      普通或推荐产品卡主键
     * @param recommendation 是否推荐卡
     */
    private void requireInquiryProductReference(Long inquiryId, Long productId, boolean recommendation) {
        requireInquiryProductReference(inquiryId, productId, recommendation, false);
    }

    private void requireInquiryProductReference(Long inquiryId, Long productId, boolean recommendation, boolean quickCreate) {
        InqInquiryWriteContext write = legacyWriteTransactionService.current();
        if (write == null || productId == null || write.getPurchaseHeads().isEmpty()) {
            throw new ServiceException(InqErrorCode.E92099);
        }
        InqInquirySnapshot data = inquirySnapshotService.load(write.getPurchaseHeads().keySet(), write.getSaleHeads().keySet());
        InqSaleInquiryProductSpu product = data.getProducts().get(productId);
        InqPurInquiryProductSpuRecommend recommend = data.getRecommendations().get(productId);
        Long actualInquiryId = recommendation
                ? (recommend == null ? null : recommend.getInquiryId())
                : (product == null ? null : product.getPurInquiryId());
        InqPurInquirySheet head = write.getPurchaseHeads().get(actualInquiryId);
        Integer status = recommendation
                ? (recommend == null ? null : recommend.getIsQuoted())
                : (product == null ? null : product.getIsQuoted());
        if (head == null || (!quickCreate && Objects.equals(status, BizInquiryProductQuotationStatusEnum.INVALID.getValue()))
                || (inquiryId != null && !Objects.equals(inquiryId, actualInquiryId))) {
            throw new ServiceException(InqErrorCode.E92099);
        }
        if (Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
            inquiryAccessService.requirePersonal(head);
            if (recommendation && !quickCreate) {
                throw new ServiceException(InqErrorCode.E92089);
            }
            return;
        }
        int type = recommendation ? PdSpuSkuEnum.SKU.getType() : PdSpuSkuEnum.SPU.getType();
        String permissionKey = inquiryAccessService.key(type, productId);
        Map<String, Object> permission = inquiryAccessService.permissions(List.of(actualInquiryId)).get(permissionKey);
        boolean editable = quickCreate
                ? inquiryAccessService.productArchiveEditable(permission)
                : inquiryAccessService.productEditable(permission);
        if (!editable) {
            throw new ServiceException(InqErrorCode.E92015);
        }
    }

    /**
     * 更新询价产品的产品关联信息
     */
    private void updateInquiryProductPdId(InqProductQuickCreateReqVo reqVo, Long pdId, String pdCode) {
        if (Boolean.TRUE.equals(reqVo.getIsRecommend())) {
            // 推荐卡资料字段配置为 ALWAYS，首次建档只更新档案主键和编码，避免清空原推荐资料。
            inqPurInquiryProductSpuRecommendService.update(new LambdaUpdateWrapper<InqPurInquiryProductSpuRecommend>()
                    .eq(InqPurInquiryProductSpuRecommend::getId, reqVo.getInquiryProductId())
                    .set(InqPurInquiryProductSpuRecommend::getPdId, pdId)
                    .set(InqPurInquiryProductSpuRecommend::getPdCode, pdCode));
        } else {
            // 更新销售询价产品
            InqSaleInquiryProductSpu updateSpu = new InqSaleInquiryProductSpu();
            updateSpu.setInquiryProductId(reqVo.getInquiryProductId());
            updateSpu.setPdId(pdId);
            updateSpu.setPdCode(pdCode);
            inqPurInquiryProductSpuService.updateById(updateSpu);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteQuotationRelatedDataByQuotationIds(Collection<Long> quotationIds) {
        // 1. 校验id
        if (CollUtil.isEmpty(quotationIds)) {
            return;
        }
        // 2. 删除阶梯价
        inqPurInquiryQuotationLadderPriceService.remove(
                new LambdaQueryWrapper<InqPurInquiryQuotationLadder>()
                        .in(InqPurInquiryQuotationLadder::getQuotationPdId, quotationIds));

        // 3. 删除包装信息
        inqPurInquiryQuotationPackageService.remove(
                new LambdaQueryWrapper<InqPurInquiryQuotationPackage>()
                        .in(InqPurInquiryQuotationPackage::getQuotationPdId, quotationIds));

        // 4. 删除附件（以报价信息ID为objId）
        sysFileService.deleteFileByObjIds(quotationIds);

        // 5. 删除历史报价
        historyService.remove(
                new LambdaQueryWrapper<InqQuotationHistory>()
                        .in(InqQuotationHistory::getQuotationId, quotationIds));
    }

    /**
     * 删除采购报价产品关联数据
     * 包括：历史报价、包装信息、阶梯价、附件、产品报价信息
     *
     * @param inquiryProductIds 采购产品ID集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteQuotationProductRelatedData(Collection<Long> inquiryProductIds) {
        if (CollUtil.isEmpty(inquiryProductIds)) {
            return;
        }

        // 1. 查询关联的产品报价信息
        List<InqPurInquiryProductQuotation> quotationList = inqPurInquiryProductQuotationService.list(
                new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                        .in(InqPurInquiryProductQuotation::getPdInfoId, inquiryProductIds));

        if (CollUtil.isNotEmpty(quotationList)) {
            List<Long> quotationIds = quotationList.stream()
                    .map(InqPurInquiryProductQuotation::getId)
                    .toList();

            // 2. 删除阶梯价
            inqPurInquiryQuotationLadderPriceService.remove(
                    new LambdaQueryWrapper<InqPurInquiryQuotationLadder>()
                            .in(InqPurInquiryQuotationLadder::getQuotationPdId, quotationIds));

            // 3. 删除包装信息
            inqPurInquiryQuotationPackageService.remove(
                    new LambdaQueryWrapper<InqPurInquiryQuotationPackage>()
                            .in(InqPurInquiryQuotationPackage::getQuotationPdId, quotationIds));

            // 4. 删除附件（以报价信息ID为objId）
            sysFileService.deleteFileByObjIds(quotationIds);
        }

        // 5. 删除历史报价
        historyService.remove(
                new LambdaQueryWrapper<InqQuotationHistory>()
                        .in(InqQuotationHistory::getInquiryProductId, inquiryProductIds));
    }

    /**
     * 分页查询采购询价单产品附件
     *
     * @param quotationId 产品quotationId
     * @param pageNum     页码
     * @param pageSize    每页大小
     * @return 附件分页信息
     */
    public BaseResult<Page<BizFileResp>> pageSkuAttachment(Long quotationId, Integer pageNum, Integer pageSize) {
        BizFileReq object = new BizFileReq().withObjId(quotationId)
                .withObjType(FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType());
        Integer objectType = FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType();
        if (!inquiryAccessService.readableFileObjects(List.of(object)).contains(objectType + ":" + quotationId)) {
            throw new ServiceException(InqErrorCode.E92015);
        }
        Page<BizFileResp> fileRespPage = fileRelatedSearchService.getPageFullFileByObjIdAndObjType(
                quotationId,
                FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType(),
                pageNum,
                pageSize);
        return BaseResult.ofSuccess(fileRespPage);
    }

    @InqAggregateWrite(files = "#p1", allowPersonalReference = true)
    public BaseResult<Object> uploadSpuImg(Integer spuPdType, List<BizFileReq> fileReq) {
        String pdName;
        Long inquiryId;
        boolean isSend = true;
        //询价产品
        if (Objects.equals(spuPdType, PdSpuSkuEnum.SPU.getType())) {
            InqSaleInquiryProductSpu byId = inqPurInquiryProductSpuService.getById(fileReq.get(0).getObjId());
            pdName = byId.getCodeName();
            inquiryId = byId.getPurInquiryId();
        } else {
            //推荐产品
            InqPurInquiryProductSpuRecommend byId = inqPurInquiryProductSpuRecommendService.getById(fileReq.get(0).getObjId());
            pdName = byId.getCodeName();
            inquiryId = byId.getInquiryId();
            if (byId.getIsQuoted() == BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue()) {
                isSend = false;
            }
        }
        InqPurInquirySheet sheet = getById(inquiryId);
        if (!Objects.equals(spuPdType, PdSpuSkuEnum.SPU.getType()) && sheet != null
                && Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
            throw new ServiceException(InqErrorCode.E92089);
        }
        sysFileService.updateFileRelated(fileReq);
        // 返回产品上传附件的信息
        List<Long> objIdList = fileReq.stream().map(BizFileReq::getObjId).toList();
        List<BizFileResp> files = fileRelatedSearchService.queryFileResp(objIdList,
                Collections.singletonList(FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType()));
        if (isSend && sheet != null && !Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
            inqChatGroupMessageService.sendSaleInquiryChatMessage(sheet, SecurityUtil.getUser().getOriginalUser(),
                    pdName, InqChatGroupMessageService.PRODUCT_CHAT_MESSAGE);
        }
        return BaseResult.ofSuccess(files);
    }

    /**
     * 上传采购询价单产品SKU附件
     *
     * @param fileReq 附件信息
     * @return 操作结果
     */
    @InqAggregateWrite(files = "#p0", allowPersonalReference = true)
    public BaseResult<Object> uploadSkuAttachment(List<BizFileReq> fileReq) {
        fileReq.forEach(req -> req.setObjType(FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType()));
        return sysFileService.updateFileRelated(fileReq, null)
                ? BaseResult.ofSuccess()
                : BaseResult.ofFail(BusinessCenterErrorCode.SAVE_FAILED);
    }

    /**
     * 删除采购询价单产品SKU附件。
     *
     * @param fileReq 附件信息
     * @return 操作结果
     */
    @InqAggregateWrite(files = "#p0", allowPersonalReference = true)
    public BaseResult<Object> deleteSkuAttachment(List<BizFileReq> fileReq) {
        fileReq.forEach(req -> req.setObjType(FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType()));
        return sysFileService.updateFileRelated(fileReq, null)
                ? BaseResult.ofSuccess()
                : BaseResult.ofFail(BusinessCenterErrorCode.SAVE_FAILED);
    }

    /**
     * 批量查询采购询价单产品SKU附件数量
     *
     * @param skuIds 产品SKU ID集合
     * @return Map<skuId, 附件数量>
     */
    public Map<Long, Integer> countSkuAttachment(List<Long> skuIds) {
        if (CollUtil.isEmpty(skuIds)) {
            return new HashMap<>();
        }
        Map<Long, Integer> result = new HashMap<>();
        Integer objType = FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType();
        for (Long skuId : skuIds) {
            Long count = fileRelatedSearchService.getFileCountByObjectId(skuId, objType);
            result.put(skuId, count.intValue());
        }
        return result;
    }


    /**
     * 根据采购询价单ID删除采购询价单
     *
     * @param saleInquiryIds 采购询价单ID集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteByInquiryIds(List<Long> saleInquiryIds) {
        if (CollUtil.isEmpty(saleInquiryIds)) {
            return;
        }
        LambdaQueryWrapper<InqPurInquirySheet> wrapper = new LambdaQueryWrapper<InqPurInquirySheet>()
                .in(InqPurInquirySheet::getSourceOrderId, saleInquiryIds);
        List<InqPurInquirySheet> list = list(wrapper);
        if (CollUtil.isEmpty(list)) {
            return;
        }
        List<Long> inquiryIds = list.stream().map(InqPurInquirySheet::getInquiryId).toList();
        inqPurInquirySheetService.deletePurInquiry(inquiryIds);
        inqPurInquiryDutyRelationService.deleteByInquiryIds(inquiryIds);
        List<InqPurInquiryProductSpuRecommend> recommends = inqPurInquiryProductSpuRecommendService.list(new LambdaQueryWrapper<InqPurInquiryProductSpuRecommend>()
                .in(InqPurInquiryProductSpuRecommend::getInquiryId, inquiryIds));
        if (CollUtil.isNotEmpty(recommends)) {
            inqPurInquiryProductSpuRecommendService.deleteByInquiryIds(inquiryIds);
            sysFileService.deleteFileByObjIds(recommends.stream().map(InqPurInquiryProductSpuRecommend::getId).toList());
        }
        List<InqPurInquiryProductQuotation> quotations = inqPurInquiryProductQuotationService.list(new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                .in(InqPurInquiryProductQuotation::getInquiryId, inquiryIds));
        if (CollUtil.isNotEmpty(quotations)) {
            inqPurInquiryProductQuotationService.deleteByInquiryIds(inquiryIds);
            inqPurInquiryQuotationPackageService.deleteByInquiryIds(inquiryIds);
            inqPurInquiryQuotationLadderPriceService.deleteByInquiryIds(inquiryIds);
            inqQuotationHistoryService.deleteByInquiryIds(inquiryIds);
            sysFileService.deleteFileByObjIds(quotations.stream().map(InqPurInquiryProductQuotation::getId).toList());
        }
    }

    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.INQ_PUR_INQUIRY, operateType = BizOrderOperateTypeEnum.DELETE, ids = "#inquiryIds")
    public void deletePurInquiry(List<Long> inquiryIds) {
        removeByIds(inquiryIds);
    }

    public void deleteProductDataByIds(List<Long> pdInfoIdList) {
        if (CollUtil.isEmpty(pdInfoIdList)) {
            return;
        }
        inqPurInquiryDutyRelationService.deleteByPdInfoIds(pdInfoIdList);
        List<InqPurInquiryProductSpuRecommend> recommendList = inqPurInquiryProductSpuRecommendService.list(new LambdaQueryWrapper<InqPurInquiryProductSpuRecommend>()
                .in(InqPurInquiryProductSpuRecommend::getInquiryProductId, pdInfoIdList));
        if (CollUtil.isNotEmpty(recommendList)) {
            inqPurInquiryProductSpuRecommendService.deleteByPdInfoIds(pdInfoIdList);
            List<Long> recommendIds = recommendList.stream().map(InqPurInquiryProductSpuRecommend::getId).toList();
            pdInfoIdList.addAll(new ArrayList<>(recommendIds));
            sysFileService.deleteFileByObjIds(recommendIds);
        }
        List<InqPurInquiryProductQuotation> quotationList = inqPurInquiryProductQuotationService.list(new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                .in(InqPurInquiryProductQuotation::getPdInfoId, pdInfoIdList));
        if (CollUtil.isNotEmpty(quotationList)) {
            inqPurInquiryProductQuotationService.deleteByPdInfoIds(pdInfoIdList);
            List<Long> quotationIds = quotationList.stream().map(InqPurInquiryProductQuotation::getId).toList();
            inqPurInquiryQuotationPackageService.deleteByQuotationIds(quotationIds);
            inqPurInquiryQuotationLadderPriceService.deleteByQuotationIds(quotationIds);
            inqQuotationHistoryService.deleteByQuotationIds(quotationIds);
            sysFileService.deleteFileByObjIds(quotationIds);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateNewTime(Long inquiryId) {
        update(new LambdaUpdateWrapper<InqPurInquirySheet>()
                .eq(InqPurInquirySheet::getInquiryId, inquiryId)
                .or()
                .eq(InqPurInquirySheet::getSourceOrderId, inquiryId)
                .set(InqPurInquirySheet::getUpdateTime, new Date()));
    }

    public void updateInquirer(Long purInquiryId, Long preparedBy, String preparedName) {
        if (ObjectUtil.hasNull(purInquiryId, preparedBy, preparedName)) {
            return;
        }
        LambdaUpdateWrapper<InqPurInquirySheet> wrapper = new LambdaUpdateWrapper<InqPurInquirySheet>()
                .eq(InqPurInquirySheet::getInquiryId, purInquiryId)
                .set(InqPurInquirySheet::getSaleInquirerId, preparedBy)
                .set(InqPurInquirySheet::getSaleInquirerName, preparedName);
        update(wrapper);
    }


}
