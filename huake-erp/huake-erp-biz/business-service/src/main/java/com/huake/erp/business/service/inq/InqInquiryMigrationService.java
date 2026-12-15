package com.huake.erp.business.service.inq;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.BooleanUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.inq.InqInquiryMigrationMapper;
import com.huake.erp.business.entity.BizInquiryResult;
import com.huake.erp.business.entity.BizSaleInquiryProduct;
import com.huake.erp.business.entity.BizSaleInquiryReceiveRelate;
import com.huake.erp.business.entity.BizSaleInquirySheet;
import com.huake.erp.business.entity.inq.InqInquiryPerson;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquiryQuotationLadder;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqQuotationHistory;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.entity.inq.InqSaleInquiryPdCount;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.entity.purchase.BizPurInquiryProductSku;
import com.huake.erp.business.entity.purchase.BizPurInquiryProductSpu;
import com.huake.erp.business.entity.purchase.BizPurInquirySheet;
import com.huake.erp.business.entity.purchase.BizPurInquirySkuLadderPrice;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.CountryCurrencyEnum;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.enums.sale.BizInquiryQuotationStatusEnum;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysTenantService;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.math3.util.Pair;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 销售询价表 服务实现类
 *
 * @author heyangyang
 * @since 2026-01-08
 */
@Slf4j
@Service
public class InqInquiryMigrationService extends ServiceImpl<InqInquiryMigrationMapper, InqSaleInquiry> {

    @Resource
    private SysTenantService sysTenantService;
    @Resource
    private SysOrganizationService sysOrganizationService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private InqSaleInquiryProductSpuService inqSaleInquiryProductSpuService;
    @Resource
    private InqSaleInquiryPdCountService inqSaleInquiryPdCountService;
    @Resource
    private InqInquiryPersonService inqInquiryPersonService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private InqPurInquirySheetService inqPurInquirySheetService;
    @Resource
    private InqPurInquiryProductQuotationService inqPurInquiryProductQuotationService;
    @Resource
    private InqQuotationHistoryService inqQuotationHistoryService;
    @Resource
    private InqPurInquiryQuotationLadderService inqPurInquiryQuotationLadderService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private InqSaleInquiryService inqSaleInquiryService;

    /**
     * 销售询价单信息数据迁移
     * 1、需要特殊处理附件信息，将原询单的附件信息保存到首个产品信息中
     * 2、销售询价单聊天记录调整
     * 3、
     * <p>
     * 采购询价单信息数据迁移
     *
     * @return
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> migration() {
        List<Long> tenantIds = sysTenantService.getAllTenantId();
        for (Long tenantId : tenantIds) {
            List<SysOrganization> organizations = sysOrganizationService.getAllOrganizationByTenantId(tenantId);
            for (SysOrganization organization : organizations) {
                log.info("开始处理租户Id：{}组织：{}的询价单信息数据迁移", tenantId, organization.getOrgName());
                handlerMigration(organization.getOrgId());
            }
        }
//        handlerMigration(1922569595501891584L);
        return BaseResult.ofSuccess();
    }

    /**
     * 处理数据迁移
     *
     * @param orgId 组织Id
     */
    private void handlerMigration(Long orgId) {
        List<BizSaleInquirySheet> inquiries = baseMapper.selectHistoryInquiry(orgId);
        if (CollUtil.isEmpty(inquiries)) {
            return;
        }

        Map<Long, Long> productImgMap = new HashMap<>();

        // 销售询价单主单信息
        List<InqSaleInquiry> saleInquiries = buildInqSaleInquiry(inquiries, orgId);
        // 销售询价单产品信息+数量信息
        Pair<List<InqSaleInquiryProductSpu>, List<InqSaleInquiryPdCount>> productPair = buildInqSaleInquiryProduct(inquiries, saleInquiries, productImgMap);
        // 销售询价单产品信息
        List<InqSaleInquiryProductSpu> inqSaleInquiryProductSpus = productPair.getKey();
        // 销售询价单产品数量信息
        List<InqSaleInquiryPdCount> inqSaleInquiryPdCountList = productPair.getValue();
        // 采购询价单主单信息
        List<InqPurInquirySheet> inqPurInquirySheetList = buildInqPurInquirySheet(saleInquiries, inqSaleInquiryProductSpus);
        // 销售询价单产品附件信息
        List<BizFileReq> bizFileReqs = buildInqSaleInquiryProductSpuAttachment(inquiries, inqSaleInquiryProductSpus, productImgMap);
        // 销售询价单参与人
        List<InqInquiryPerson> inqInquiryPersonList = buildPurInquiryDutyRelationList(inquiries, saleInquiries);
        // 采购询价单报价信息
        List<InqPurInquiryProductQuotation> inqPurInquiryProductQuotationList = buildInqPurInquiryProductionQuotation(saleInquiries, inqSaleInquiryProductSpus, inqSaleInquiryPdCountList);
        // 采购询价单历史报价信息
        List<InqQuotationHistory> inqQuotationHistoryList = buildInqQuotationHistory(inquiries, inqPurInquiryProductQuotationList);
        // 采购询价单阶梯价信息
        List<InqPurInquiryQuotationLadder> inqPurInquiryQuotationLadderList = buildInqPurInquiryQuotationLadder(inquiries, inqPurInquiryProductQuotationList);
        // 报价状态调整
        handlerInqQuotationStatus(inqSaleInquiryProductSpus, saleInquiries, inqPurInquirySheetList);

        // 批量新增询价单信息
        if (CollUtil.isNotEmpty(saleInquiries)) {
            List<List<InqSaleInquiry>> partition = Lists.partition(saleInquiries, 1000);
            for (List<InqSaleInquiry> list : partition) {
                baseMapper.insertBatchSomeColumn(list);
            }
        }
        if (CollUtil.isNotEmpty(inqSaleInquiryProductSpus)) {
            List<List<InqSaleInquiryProductSpu>> partition = Lists.partition(inqSaleInquiryProductSpus, 1000);
            for (List<InqSaleInquiryProductSpu> saleInquiryProductSpuList : partition) {
                inqSaleInquiryProductSpuService.getBaseMapper().insertBatchSomeColumn(saleInquiryProductSpuList);
            }
        }
        if (CollUtil.isNotEmpty(inqSaleInquiryPdCountList)) {
            List<List<InqSaleInquiryPdCount>> partition = Lists.partition(inqSaleInquiryPdCountList, 1000);
            for (List<InqSaleInquiryPdCount> list : partition) {
                inqSaleInquiryPdCountService.getBaseMapper().insertBatchSomeColumn(list);
            }
        }
        if (CollUtil.isNotEmpty(inqInquiryPersonList)) {
            List<List<InqInquiryPerson>> partition = Lists.partition(inqInquiryPersonList, 1000);
            for (List<InqInquiryPerson> inqInquiryPeople : partition) {
                inqInquiryPersonService.getBaseMapper().insertBatchSomeColumn(inqInquiryPeople);
            }
        }
        for (BizFileReq bizFileReq : bizFileReqs) {
            sysFileService.updateFileRelated(bizFileReq);
        }
        // 采购询价单基础信息
        if (CollUtil.isNotEmpty(inqPurInquirySheetList)) {
            List<List<InqPurInquirySheet>> partition = Lists.partition(inqPurInquirySheetList, 1000);
            for (List<InqPurInquirySheet> list : partition) {
                inqPurInquirySheetService.getBaseMapper().insertBatchSomeColumn(list);
            }
        }
        // 采购报价单报价信息增加
        if (CollUtil.isNotEmpty(inqPurInquiryProductQuotationList)) {
            List<List<InqPurInquiryProductQuotation>> partition = Lists.partition(inqPurInquiryProductQuotationList, 1000);
            for (List<InqPurInquiryProductQuotation> list : partition) {
                inqPurInquiryProductQuotationService.getBaseMapper().insertBatchSomeColumn(list);
            }
        }
        // 采购询价单历史报价信息
        if (CollUtil.isNotEmpty(inqQuotationHistoryList)) {
            List<List<InqQuotationHistory>> partition = Lists.partition(inqQuotationHistoryList, 1000);
            for (List<InqQuotationHistory> inqQuotationHistories : partition) {
                inqQuotationHistoryService.getBaseMapper().insertBatchSomeColumn(inqQuotationHistories);
            }
        }
        if (CollUtil.isNotEmpty(inqPurInquiryQuotationLadderList)) {
            List<List<InqPurInquiryQuotationLadder>> partition = Lists.partition(inqPurInquiryQuotationLadderList, 1000);
            for (List<InqPurInquiryQuotationLadder> inqPurInquiryQuotationLadders : partition) {
                inqPurInquiryQuotationLadderService.getBaseMapper().insertBatchSomeColumn(inqPurInquiryQuotationLadders);

            }
        }
        log.info("数据迁移完成");

    }

    /**
     * 新的销售询价单+采购询价单报价状态调整
     *
     * @param inqSaleInquiryProductSpus 销售询价单产品信息
     * @param saleInquiries             销售询价单
     * @param inqPurInquirySheetList    采购询价单
     */
    private void handlerInqQuotationStatus(List<InqSaleInquiryProductSpu> inqSaleInquiryProductSpus,
                                           List<InqSaleInquiry> saleInquiries, List<InqPurInquirySheet> inqPurInquirySheetList) {
        if (CollUtil.isEmpty(inqSaleInquiryProductSpus)) {
            return;
        }
        Map<Long, List<InqSaleInquiryProductSpu>> inqMap = inqSaleInquiryProductSpus.stream().collect(Collectors.groupingBy(InqSaleInquiryProductSpu::getSaleInquiryId));
        Map<Long, InqSaleInquiry> inquiryMap = saleInquiries.stream().collect(Collectors.toMap(InqSaleInquiry::getInquiryId, Function.identity()));
        Map<Long, InqPurInquirySheet> purInquiryMap = inqPurInquirySheetList.stream().collect(Collectors.toMap(InqPurInquirySheet::getInquiryId, Function.identity()));
        for (Map.Entry<Long, List<InqSaleInquiryProductSpu>> entry : inqMap.entrySet()) {
            List<InqSaleInquiryProductSpu> saleInquiryProductSpuList = entry.getValue();
            // 询价数量
            long inquiredCount = saleInquiryProductSpuList.stream()
                    .filter(InqSaleInquiryProductSpu::getIsInquired)
                    .filter(pro -> !Objects.equals(pro.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue()))
                    .count();
            // 报价数量
            long quotedCount = saleInquiryProductSpuList.stream()
                    .filter(InqSaleInquiryProductSpu::getIsInquired)
                    .filter(pro -> Objects.equals(pro.getIsQuoted(), BizInquiryProductQuotationStatusEnum.QUOTED.getValue()))
                    .count();

            // 默认未报价
            int quotationStatus = BizInquiryQuotationStatusEnum.NO_QUOTATION.getValue();

            if (inquiredCount > 0L && quotedCount > 0L && inquiredCount > quotedCount) {
                quotationStatus = BizInquiryQuotationStatusEnum.PARTIAL_QUOTATION.getValue();
            } else if (inquiredCount > 0L && inquiredCount == quotedCount) {
                quotationStatus = BizInquiryQuotationStatusEnum.ALL_QUOTATION.getValue();
            }
            InqSaleInquiry inqSaleInquiry = inquiryMap.get(entry.getKey());
            inqSaleInquiry.setQuotedProductCount((int) quotedCount);
            inqSaleInquiry.setTotalProductCount((int) inquiredCount);
            inqSaleInquiry.setQuotationStatus(quotationStatus);
            InqPurInquirySheet inqPurInquirySheet = purInquiryMap.get(inqSaleInquiry.getPurInquiryId());
            if (Objects.nonNull(inqPurInquirySheet)) {
                inqPurInquirySheet.setQuotationStatus(quotationStatus);
                inqPurInquirySheet.setQuotedProductCount((int) quotedCount);
                inqPurInquirySheet.setTotalProductCount((int) inquiredCount);
            }
        }
    }

    /**
     * 构建采购询价单阶梯价信息
     *
     * @param inquiries                         销售询价单信息
     * @param inqPurInquiryProductQuotationList 报价单信息
     * @return 采购询价单阶梯价信息
     */
    private List<InqPurInquiryQuotationLadder> buildInqPurInquiryQuotationLadder(List<BizSaleInquirySheet> inquiries, List<InqPurInquiryProductQuotation> inqPurInquiryProductQuotationList) {
        List<InqPurInquiryQuotationLadder> inqPurInquiryQuotationLadderListResult = Lists.newArrayList();
        if (CollUtil.isEmpty(inquiries) || CollUtil.isEmpty(inqPurInquiryProductQuotationList)) {
            return inqPurInquiryQuotationLadderListResult;
        }
        List<Long> saleInquirieIdList = inquiries.stream().map(BizSaleInquirySheet::getInquiryId).toList();
        // 获取采购询价单信息
        List<BizPurInquiryProductSpu> bizPurInquiryProductSpuList = baseMapper.selectBizPurInquiryProduct(saleInquirieIdList);
        Map<Long, Long> pdIdInquiryIdMap = bizPurInquiryProductSpuList.stream()
                .collect(Collectors.toMap(BizPurInquiryProductSpu::getSaleInquiryProductId, BizPurInquiryProductSpu::getInquiryId, (n, o) -> o));

        // 获取原采购订单基础信息
        List<Long> purInquiryIdList = bizPurInquiryProductSpuList.stream().map(BizPurInquiryProductSpu::getInquiryId).distinct().toList();
        // 获取历史的阶梯价信息
        List<BizPurInquirySkuLadderPrice> inqPurInquiryQuotationLadderList = baseMapper.selectHistoryInquiryQuotationLadder(purInquiryIdList);
        Map<String, List<BizPurInquirySkuLadderPrice>> ladderPriceMap = inqPurInquiryQuotationLadderList.stream().collect(Collectors.groupingBy(BizPurInquirySkuLadderPrice::getPrimaryLadderKey));

        Set<String> primaryKeySet = new HashSet<>();
        for (InqPurInquiryProductQuotation inqPurInquiryProductQuotation : inqPurInquiryProductQuotationList) {
            Long purInquiryId = pdIdInquiryIdMap.get(inqPurInquiryProductQuotation.getPdInfoId());
            String primaryKey = purInquiryId + ":" + inqPurInquiryProductQuotation.getSkuPdId();

            // 去掉重复的可以
            if (primaryKeySet.contains(primaryKey) || Objects.isNull(inqPurInquiryProductQuotation.getSkuPdId())) {
                log.info("重复阶梯价信息：{}", primaryKey);
                continue;
            }
            primaryKeySet.add(primaryKey);

            List<BizPurInquirySkuLadderPrice> ladderPriceList = ladderPriceMap.get(primaryKey);
            if (CollUtil.isEmpty(ladderPriceList)) {
                continue;
            }

            for (BizPurInquirySkuLadderPrice ladderPrice : ladderPriceList) {
                InqPurInquiryQuotationLadder inqPurInquiryQuotationLadder = new InqPurInquiryQuotationLadder();
                inqPurInquiryQuotationLadder.setId(ladderPrice.getId());

                inqPurInquiryQuotationLadder.setPurInquiryId(inqPurInquiryProductQuotation.getInquiryId());
                inqPurInquiryQuotationLadder.setQuotationPdId(inqPurInquiryProductQuotation.getId());
                inqPurInquiryQuotationLadder.setPriceType(convertInteger(ladderPrice.getPriceType()));
                inqPurInquiryQuotationLadder.setMinCount(convertBigDecimal(ladderPrice.getMinCount()));
                inqPurInquiryQuotationLadder.setMaxCount(convertBigDecimal(ladderPrice.getMaxCount()));
                inqPurInquiryQuotationLadder.setMeterUnitName(ladderPrice.getMeterUnitName());
                inqPurInquiryQuotationLadder.setPurchaseUnitPrice(ladderPrice.getPurchaseUnitPrice());
                inqPurInquiryQuotationLadder.setSaleUnitPrice(ladderPrice.getSaleUnitPrice());
                inqPurInquiryQuotationLadder.setGrossMargin(ladderPrice.getGrossMargin());
                inqPurInquiryQuotationLadder.setQuotationValidity(inqPurInquiryProductQuotation.getQuotationValidity());
                inqPurInquiryQuotationLadder.setDeliveryCycle(inqPurInquiryProductQuotation.getDeliveryCycle());
                inqPurInquiryQuotationLadder.setRemarks(ladderPrice.getRemarks());
                inqPurInquiryQuotationLadder.setSort(0);
                inqPurInquiryQuotationLadder.setOrgId(inqPurInquiryProductQuotation.getOrgId());
                inqPurInquiryQuotationLadder.setTenantId(inqPurInquiryProductQuotation.getTenantId());
                inqPurInquiryQuotationLadder.setCreateBy(ladderPrice.getCreateBy());
                inqPurInquiryQuotationLadder.setCreateTime(ladderPrice.getCreateTime());
                inqPurInquiryQuotationLadder.setUpdateBy(ladderPrice.getUpdateBy());
                inqPurInquiryQuotationLadder.setUpdateTime(ladderPrice.getUpdateTime());
                inqPurInquiryQuotationLadderListResult.add(inqPurInquiryQuotationLadder);
            }
        }
        return inqPurInquiryQuotationLadderListResult;
    }

    /**
     * 构建采购询价单历史报价信息
     *
     * @param inquiries                         销售询价单信息
     * @param inqPurInquiryProductQuotationList 报价单信息
     * @return 采购询价单历史报价信息
     */
    private List<InqQuotationHistory> buildInqQuotationHistory(List<BizSaleInquirySheet> inquiries, List<InqPurInquiryProductQuotation> inqPurInquiryProductQuotationList) {
        List<InqQuotationHistory> inqQuotationHistoryList = Lists.newArrayList();
        // 询价单id集合
        // 获取历史报价单报价信息
        List<Long> bizSaleInquirySheetIdList = inquiries.stream().map(BizSaleInquirySheet::getInquiryId).toList();
        List<BizInquiryResult> bizInquiryResultList = baseMapper.selectHistoryInquiryQuotation(bizSaleInquirySheetIdList);
        Map<String, List<BizInquiryResult>> quotationIdMap = bizInquiryResultList.stream().collect(Collectors.groupingBy(BizInquiryResult::getPrimaryQuotationId));

        List<Long> inqQuotationIdList = Lists.newArrayList();
        for (InqPurInquiryProductQuotation inqPurInquiryProductQuotation : inqPurInquiryProductQuotationList) {
            String primaryQuotationId = inqPurInquiryProductQuotation.getPdInfoId() + ":" + inqPurInquiryProductQuotation.getSupplierId();
            List<BizInquiryResult> bizInquiryResults = quotationIdMap.getOrDefault(primaryQuotationId, Collections.emptyList());
            if (CollUtil.isEmpty(bizInquiryResults)) {
                continue;
            }
            bizInquiryResults.stream().sorted(Comparator.comparing(BizInquiryResult::getQuotationTime));
            for (int i = 0; i < bizInquiryResults.size(); i++) {
                BizInquiryResult bizInquiryResult = bizInquiryResults.get(i);
                if (inqQuotationIdList.contains(bizInquiryResult.getId())) {
                    continue;
                }
                inqQuotationIdList.add(bizInquiryResult.getId());
                InqQuotationHistory inqQuotationHistory = new InqQuotationHistory();
                inqQuotationHistory.setId(bizInquiryResult.getId());
                inqQuotationHistory.setInquiryId(bizInquiryResult.getSaleInquiryId());
                inqQuotationHistory.setInquiryProductId(bizInquiryResult.getSaleInquiryProductId());
                inqQuotationHistory.setQuotationId(inqPurInquiryProductQuotation.getId());
                inqQuotationHistory.setSupplierId(inqPurInquiryProductQuotation.getSupplierId());
                inqQuotationHistory.setSupplierName(inqPurInquiryProductQuotation.getSupplierName());
                inqQuotationHistory.setSupplierCode(inqPurInquiryProductQuotation.getSupplierCode());
                inqQuotationHistory.setQuantity(convertBigDecimal(bizInquiryResult.getPdNumber()));
                inqQuotationHistory.setUnitName(bizInquiryResult.getMeterUnitName());
                inqQuotationHistory.setUnitPrice(bizInquiryResult.getSaleGuidancePrice());
                inqQuotationHistory.setSaleGuidePrice(bizInquiryResult.getSaleGuidancePrice());
//                inqQuotationHistory.setPurchaseGuidePrice(bizInquiryResult.getSaleGuidancePrice());
//                inqQuotationHistory.setValidDate(convertDate(bizInquiryResult.get()));
                inqQuotationHistory.setDeliveryCycle(null);
                inqQuotationHistory.setRemark(bizInquiryResult.getPdRemark());
                inqQuotationHistory.setQuoterId(inqPurInquiryProductQuotation.getId());
                inqQuotationHistory.setQuoterName(inqPurInquiryProductQuotation.getPurchaseQuoterName());
                inqQuotationHistory.setQuoteTime(convertDate(bizInquiryResult.getQuotationTime()));
                inqQuotationHistory.setIsLatest(false);
                if (i == bizInquiryResults.size() - 1) {
                    inqQuotationHistory.setIsLatest(true);
                }
                inqQuotationHistory.setOrgId(inqPurInquiryProductQuotation.getOrgId());
                inqQuotationHistory.setTenantId(inqPurInquiryProductQuotation.getTenantId());
                inqQuotationHistory.setCreateTime(LocalDateTime.now());

                inqQuotationHistoryList.add(inqQuotationHistory);
            }
        }
        return inqQuotationHistoryList;
    }

    /**
     * 构建采购询价单报价信息
     *
     * @param saleInquiries             销售询价单信息
     * @param inqSaleInquiryProductSpus 询价单产品信息
     * @param inqSaleInquiryPdCountList 询价产品数量信息
     * @return 采购询价单报价信息
     */
    private List<InqPurInquiryProductQuotation> buildInqPurInquiryProductionQuotation(List<InqSaleInquiry> saleInquiries,
                                                                                      List<InqSaleInquiryProductSpu> inqSaleInquiryProductSpus,
                                                                                      List<InqSaleInquiryPdCount> inqSaleInquiryPdCountList) {
        List<InqPurInquiryProductQuotation> inqPurInquiryProductQuotationResult = Lists.newArrayList();
        if (CollUtil.isEmpty(inqSaleInquiryProductSpus)) {
            return inqPurInquiryProductQuotationResult;
        }

        // 询价单采购询价单Id
        Map<Long, InqSaleInquiry> inquiryMap = saleInquiries.stream().collect(Collectors.toMap(InqSaleInquiry::getInquiryId, Function.identity()));
        // 采购询价单产品id以及询价单map
        Map<Long, InqSaleInquiryProductSpu> productInquiryMap = inqSaleInquiryProductSpus.stream().collect(Collectors.toMap(InqSaleInquiryProductSpu::getInquiryProductId, Function.identity()));
        // 采购询价单产品id以及采购询价单map
        Map<Long, BigDecimal> countMap = inqSaleInquiryPdCountList.stream().collect(Collectors.toMap(InqSaleInquiryPdCount::getInquiryProductId, InqSaleInquiryPdCount::getCount));

        // 获取采购询价单产品信息
        List<Long> bizSaleInquirySheetIdList = saleInquiries.stream().map(InqSaleInquiry::getInquiryId).toList();
        Map<Long, Long> purInquiryProductSpu = getPurInquiryProductSpu(bizSaleInquirySheetIdList);

        // 获取历史报价信息
        List<Long> purInquiryProductIdHistoryList = purInquiryProductSpu.keySet().stream().toList();
        if (CollUtil.isEmpty(purInquiryProductIdHistoryList)) {
            return inqPurInquiryProductQuotationResult;
        }
        List<BizPurInquiryProductSku> bizPurInquiryProductSkus = baseMapper.selectHistoryPurInquiryProductSku(purInquiryProductIdHistoryList);


        // 获取是否报价信息
        Map<Long, List<BizInquiryResult>> bizInquiryResultMap = Collections.emptyMap();
        Map<Long, BizInquiryResult> bizInquiryResultPurMap = Collections.emptyMap();

        if (CollUtil.isNotEmpty(bizSaleInquirySheetIdList)) {
            List<BizInquiryResult> inqSaleInquiries = baseMapper.selectHistoryInquiryQuotation(bizSaleInquirySheetIdList);
            bizInquiryResultMap = inqSaleInquiries.stream().filter(result -> Objects.nonNull(result.getSaleInquiryProductId()))
                    .collect(Collectors.groupingBy(BizInquiryResult::getSaleInquiryProductId));

            List<Long> purPrepareByList = inqSaleInquiries.stream().map(BizInquiryResult::getPurPreparedBy).distinct().toList();
            if (CollUtil.isNotEmpty(purPrepareByList)) {
                List<SysUser> sysUsers = sysUserService.listByIds(purPrepareByList);
                Map<Long, String> userMap = sysUsers.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));

                for (BizInquiryResult inqSaleInquiry : inqSaleInquiries) {
                    inqSaleInquiry.setPurPreparedName(userMap.getOrDefault(inqSaleInquiry.getPurPreparedBy(), StringUtils.EMPTY));
                }
                bizInquiryResultPurMap = inqSaleInquiries.stream().collect(Collectors.toMap(BizInquiryResult::getPurInquiryId, Function.identity(), (n, o) -> n));
            }
        }

        for (BizPurInquiryProductSku purInquiryProductSku : bizPurInquiryProductSkus) {
            InqPurInquiryProductQuotation inqPurInquiryProductQuotation = new InqPurInquiryProductQuotation();


            inqPurInquiryProductQuotation.setPdInfoId(purInquiryProductSpu.get(purInquiryProductSku.getSpuId()));
            InqSaleInquiryProductSpu inqSaleInquiryProductSpu = productInquiryMap.get(inqPurInquiryProductQuotation.getPdInfoId());
            if (Objects.isNull(inqSaleInquiryProductSpu)) {
                log.info("出现脏数据了，不处理");
                // 增加失效产品
                inqSaleInquiryProductSpu = handlerInvalidData(purInquiryProductSku, inquiryMap, inqPurInquiryProductQuotation, inqSaleInquiryPdCountList, countMap);
                if (Objects.isNull(inqSaleInquiryProductSpu)) {
                    continue;
                }
                log.info("增加成功的失效产品：销售询价单id：{}, 产品编码：{}", inqSaleInquiryProductSpu.getSaleInquiryId(), inqSaleInquiryProductSpu.getPdCnName());
                inqSaleInquiryProductSpus.add(inqSaleInquiryProductSpu);
            }
            InqSaleInquiry inqSaleInquiry = inquiryMap.get(inqSaleInquiryProductSpu.getSaleInquiryId());
            inqPurInquiryProductQuotation.setId(purInquiryProductSku.getId());
            inqPurInquiryProductQuotation.setInquiryId(inqSaleInquiryProductSpu.getSaleInquiryId());
            inqPurInquiryProductQuotation.setSpuPdType(PdSpuSkuEnum.SPU.getType());
            inqPurInquiryProductQuotation.setPdNumber(countMap.get(inqPurInquiryProductQuotation.getPdInfoId()));
            inqPurInquiryProductQuotation.setMeterUnitName(inqSaleInquiryProductSpu.getMeterUnitName());
            inqPurInquiryProductQuotation.setIsRecommendQuotation(false);
            inqPurInquiryProductQuotation.setSkuPdId(purInquiryProductSku.getSkuPdId());
            inqPurInquiryProductQuotation.setSkuPdCode(purInquiryProductSku.getSkuPdCode());
            inqPurInquiryProductQuotation.setSupplierId(0L);
            if (StringUtils.isNotBlank(purInquiryProductSku.getSupplierId())) {
                inqPurInquiryProductQuotation.setSupplierId(Long.parseLong(purInquiryProductSku.getSupplierId()));
            }
            inqPurInquiryProductQuotation.setSupplierCode(purInquiryProductSku.getSupplierCode());
            inqPurInquiryProductQuotation.setSupplierName(purInquiryProductSku.getSupplierName());
            inqPurInquiryProductQuotation.setSaleGuidancePrice(purInquiryProductSku.getSaleGuidancePrice());
            inqPurInquiryProductQuotation.setPurchaseGuidancePrice(purInquiryProductSku.getUnitPrice());
            inqPurInquiryProductQuotation.setQuotationValidity(null);
            inqPurInquiryProductQuotation.setDeliveryCycle(purInquiryProductSku.getDeliveryCycle());
            inqPurInquiryProductQuotation.setFactoryProductNo(StringUtils.EMPTY);

            inqPurInquiryProductQuotation.setPurchaseQuoterId(0L);
            inqPurInquiryProductQuotation.setPurchaseQuoterName("");
            if (bizInquiryResultPurMap.containsKey(purInquiryProductSku.getInquiryId())) {
                BizInquiryResult bizInquiryResult = bizInquiryResultPurMap.get(purInquiryProductSku.getInquiryId());
                inqPurInquiryProductQuotation.setPurchaseQuoterId(bizInquiryResult.getPurPreparedBy());
                inqPurInquiryProductQuotation.setPurchaseQuoterName(bizInquiryResult.getPurPreparedName());
            }
            inqPurInquiryProductQuotation.setPurchaseRemark(purInquiryProductSku.getPdRemark());
            inqPurInquiryProductQuotation.setGrossMargin(purInquiryProductSku.getGrossMargin());
            inqPurInquiryProductQuotation.setOrgId(inqSaleInquiry.getOrgId());
            inqPurInquiryProductQuotation.setTenantId(inqSaleInquiry.getTenantId());
            inqPurInquiryProductQuotation.setIsQuoted(handlerIsQuoted(bizInquiryResultMap, inqPurInquiryProductQuotation.getPdInfoId()));
            inqPurInquiryProductQuotation.setUnitPrice(purInquiryProductSku.getSaleGuidancePrice());
            inqPurInquiryProductQuotationResult.add(inqPurInquiryProductQuotation);
        }
        return inqPurInquiryProductQuotationResult;
    }

    /**
     * 处理脏数据(失效产品数据)
     *
     * @param purInquiryProductSku          报价信息
     * @param inquiryMap
     * @param inqPurInquiryProductQuotation
     * @param inqSaleInquiryPdCountList
     * @param countMap
     * @return 失效产品数据
     */
    private InqSaleInquiryProductSpu handlerInvalidData(BizPurInquiryProductSku purInquiryProductSku, Map<Long, InqSaleInquiry> inquiryMap,
                                                        InqPurInquiryProductQuotation inqPurInquiryProductQuotation, List<InqSaleInquiryPdCount> inqSaleInquiryPdCountList,
                                                        Map<Long, BigDecimal> countMap) {
        BizPurInquiryProductSpu bizPurInquiryProductSpu = baseMapper.selectBizPurInquiryProductBySpuId(purInquiryProductSku.getSpuId());
        if (Objects.isNull(bizPurInquiryProductSpu)) {
            return null;
        }

        InqSaleInquiry inqSaleInquiry = inquiryMap.get(bizPurInquiryProductSpu.getSaleInquiryId());
        if (Objects.isNull(inqSaleInquiry)) {
            return null;
        }

        InqSaleInquiryProductSpu inqSaleInquiryProductSpu = new InqSaleInquiryProductSpu();
        BeanUtil.copyProperties(bizPurInquiryProductSpu, inqSaleInquiryProductSpu);
        inqSaleInquiryProductSpu.setInquiryProductId(inqPurInquiryProductQuotation.getPdInfoId());
        inqSaleInquiryProductSpu.setIsQuoted(BizInquiryProductQuotationStatusEnum.INVALID.getValue());
        inqSaleInquiryProductSpu.setSaleInquiryId(inqSaleInquiry.getInquiryId());
        inqSaleInquiryProductSpu.setPurInquiryId(inqSaleInquiry.getPurInquiryId());
        inqSaleInquiryProductSpu.setIsInquired(true);
        inqSaleInquiryProductSpu.setCreateTime(new Date());
        inqSaleInquiryProductSpu.setOrgId(inqSaleInquiry.getOrgId());
        inqSaleInquiryProductSpu.setTenantId(inqSaleInquiry.getTenantId());

        // 增加询价产品数量
        InqSaleInquiryPdCount inqSaleInquiryPdCount = new InqSaleInquiryPdCount();
        inqSaleInquiryPdCount.setId(IdWorker.getId());
        inqSaleInquiryPdCount.setInquiryId(inqSaleInquiryProductSpu.getSaleInquiryId());
        inqSaleInquiryPdCount.setInquiryProductId(inqSaleInquiryProductSpu.getInquiryProductId());
        inqSaleInquiryPdCount.setCount(convertBigDecimal(bizPurInquiryProductSpu.getPdNumber()));
        inqSaleInquiryPdCount.setOrgId(inqPurInquiryProductQuotation.getOrgId());
        inqSaleInquiryPdCount.setTenantId(inqSaleInquiryProductSpu.getTenantId());
        inqSaleInquiryPdCountList.add(inqSaleInquiryPdCount);

        countMap.put(inqSaleInquiryPdCount.getInquiryProductId(), inqSaleInquiryPdCount.getCount());
        return inqSaleInquiryProductSpu;
    }

    /**
     * 构建采购询价单信息
     *
     * @param saleInquiries 询价单信息
     * @return 采购询价单信息
     */
    private List<InqPurInquirySheet> buildInqPurInquirySheet(List<InqSaleInquiry> saleInquiries, List<InqSaleInquiryProductSpu> inqSaleInquiryProductSpus) {
        List<InqPurInquirySheet> inqPurInquirySheets = CollUtil.newArrayList();
        if (CollUtil.isEmpty(saleInquiries)) {
            return inqPurInquirySheets;
        }
        List<Long> saleInquirieIdList = saleInquiries.stream().map(InqSaleInquiry::getInquiryId).toList();
        // 获取采购询价单信息
        List<BizPurInquiryProductSpu> bizPurInquiryProductSpuList = baseMapper.selectBizPurInquiryProduct(saleInquirieIdList);
        // 获取原采购订单基础信息
        List<Long> purInquiryIdList = bizPurInquiryProductSpuList.stream().map(BizPurInquiryProductSpu::getInquiryId).distinct().toList();
        if (CollUtil.isEmpty(purInquiryIdList)) {
            return inqPurInquirySheets;
        }
        List<BizPurInquirySheet> purInquirySheets = baseMapper.selectPurInquirySheet(purInquiryIdList);
        // 新销售询价单
        Map<Long, List<InqSaleInquiryProductSpu>> inqSaleInquiryProductMap = inqSaleInquiryProductSpus.stream().collect(Collectors.groupingBy(InqSaleInquiryProductSpu::getSaleInquiryId));
        Map<Long, List<BizPurInquiryProductSpu>> saleInquiryIdMap = bizPurInquiryProductSpuList.stream().collect(Collectors.groupingBy(BizPurInquiryProductSpu::getSaleInquiryId));
        for (Map.Entry<Long, List<BizPurInquiryProductSpu>> entry : saleInquiryIdMap.entrySet()) {
            Long saleInquirieId = entry.getKey();
            InqSaleInquiry inqSaleInquiry = saleInquiries.stream().filter(inquiry -> inquiry.getInquiryId().equals(saleInquirieId)).findFirst().orElse(null);
            if (inqSaleInquiry == null) {
                inqSaleInquiry = saleInquiries.get(0);
            }
            // 构建采购询价单基础信息
            InqPurInquirySheet inqPurInquirySheet = new InqPurInquirySheet();
            BeanUtils.copyProperties(inqSaleInquiry, inqPurInquirySheet);
            inqPurInquirySheet.setInquiryId(IdWorker.getId());
            // 生成编码并校验
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.INQ_PUR_INQUIRY,
                    BizSourceBillTypeEnum.INQ_PUR_INQUIRY,
                    inqPurInquirySheet.getInquiryId(),
                    StringUtils.EMPTY,
                    inqSaleInquiry.getOrgId(),
                    inqSaleInquiry.getTenantId());
            inqPurInquirySheet.setSheetCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
            inqPurInquirySheet.setRedFlag(false);
            inqPurInquirySheet.setSourceOrderId(inqSaleInquiry.getInquiryId());
            inqPurInquirySheet.setSourceOrderCode(inqSaleInquiry.getSheetCode());
            inqSaleInquiry.setPurInquiryId(inqPurInquirySheet.getInquiryId());
            inqSaleInquiry.setPurInquiryCode(inqPurInquirySheet.getSheetCode());
            inqPurInquirySheet.setSaleInquirerId(inqSaleInquiry.getPreparedBy());
            inqPurInquirySheet.setSaleInquirerName(inqSaleInquiry.getPreparedName());
            inqPurInquirySheet.setChatGroupId(inqSaleInquiry.getChatGroupId());
            inqPurInquirySheet.setSource(InqPurInquirySourceEnum.MIGRATED.getValue());
            inqPurInquirySheet.setSheetStatus(0);
            // 采购询价单信息处理
            handlerLatestPurInquirySheet(inqPurInquirySheet, entry, purInquirySheets);
            // 构建采购询价单产品信息
            List<InqSaleInquiryProductSpu> inqSaleInquiryProductSpuUpd = inqSaleInquiryProductMap.get(saleInquirieId);
            for (InqSaleInquiryProductSpu inqSaleInquiryProductSpu : inqSaleInquiryProductSpuUpd) {
                if (BooleanUtil.isTrue(inqSaleInquiryProductSpu.getIsInquired())) {
                    inqSaleInquiryProductSpu.setPurInquiryId(inqPurInquirySheet.getInquiryId());
                }
            }
            inqPurInquirySheets.add(inqPurInquirySheet);
        }
        return inqPurInquirySheets;
    }

    /**
     * 获取最新的采购询价单信息
     *
     * @param inqPurInquirySheet 采购询价单信息
     * @param productSpus        采购询价单产品信息
     * @param purInquirySheets   采购询价单信息
     */
    private void handlerLatestPurInquirySheet(InqPurInquirySheet inqPurInquirySheet, Map.Entry<Long, List<BizPurInquiryProductSpu>> entry, List<BizPurInquirySheet> purInquirySheets) {
        inqPurInquirySheet.setSheetTime(new Date());
        if (Objects.isNull(purInquirySheets)) {
            return;
        }
//        BizPurInquirySheet purInquirySheet = purInquirySheets.stream()
//                .filter(inquiry -> productSpus.stream().anyMatch(product -> product.getSaleInquiryId().equals(inqPurInquirySheet.getInquiryId())))
//                .max(Comparator.comparing(BizPurInquirySheet::getInquiryId)).orElse(null);

        BizPurInquirySheet purInquirySheet = purInquirySheets.stream()
                .filter(inquiry -> entry.getValue().stream().anyMatch(inquirySheet -> inquiry.getInquiryId().equals(inquirySheet.getInquiryId())))
                .max(Comparator.comparing(BizPurInquirySheet::getInquiryId)).orElse(null);

        if (inqPurInquirySheet.getSourceOrderCode().equals("IC-250721-003")) {
            System.out.println("lll");
        }
        // 获取最新的采购询价单信息
        if (Objects.nonNull(purInquirySheet)) {
            inqPurInquirySheet.setSheetTime(purInquirySheet.getSheetTime());
            inqPurInquirySheet.setCreateBy(purInquirySheet.getCreateBy());
            inqPurInquirySheet.setCreateName(purInquirySheet.getCreateName());
            inqPurInquirySheet.setSheetStatus(purInquirySheet.getSheetStatus());
        }
    }

    /**
     * 构建采购询价单参与人信息
     *
     * @param inquiries     询价单
     * @param saleInquiries 询价单信息
     * @return 采购询价单参与人信息
     */
    private List<InqInquiryPerson> buildPurInquiryDutyRelationList(List<BizSaleInquirySheet> inquiries, List<InqSaleInquiry> saleInquiries) {
        List<InqInquiryPerson> inqInquiryPersonList = CollUtil.newArrayList();
        List<Long> bizSaleInquiryIdList = inquiries.stream().map(BizSaleInquirySheet::getInquiryId).toList();
        Map<Long, Long> inqPurIdMap = saleInquiries.stream().filter(inq -> Objects.nonNull(inq.getPurInquiryId()))
                .collect(Collectors.toMap(InqSaleInquiry::getInquiryId, InqSaleInquiry::getPurInquiryId));
        InqSaleInquiry inqSaleInquiry = saleInquiries.get(0);
        List<BizSaleInquiryReceiveRelate> bizSaleInquiryReceiveRelates = baseMapper.selectHistoryInquiryReceiveRelate(bizSaleInquiryIdList);
        for (BizSaleInquiryReceiveRelate bizSaleInquiryReceiveRelate : bizSaleInquiryReceiveRelates) {
            InqInquiryPerson inqInquiryPerson = new InqInquiryPerson();
            inqInquiryPerson.setId(IdWorker.getId());
            inqInquiryPerson.setSaleInquiryId(bizSaleInquiryReceiveRelate.getInquiryId());
            inqInquiryPerson.setPurInquiryId(inqPurIdMap.getOrDefault(bizSaleInquiryReceiveRelate.getInquiryId(), 0L));
            inqInquiryPerson.setUserId(bizSaleInquiryReceiveRelate.getUserId());
            inqInquiryPerson.setOrgId(inqSaleInquiry.getOrgId());
            inqInquiryPerson.setTenantId(inqSaleInquiry.getTenantId());
            inqInquiryPersonList.add(inqInquiryPerson);
        }

        // 讲历史汇总每个采购询价单中的参与人增加到对应新销售询价单的参与人中
        List<Long> bizSaleInquirySheetIdList = inquiries.stream().map(BizSaleInquirySheet::getInquiryId).toList();
        List<BizPurInquiryProductSpu> bizPurInquiryProductSpuList = baseMapper.selectBizPurInquiryProduct(bizSaleInquirySheetIdList);
        Map<Long, List<InqInquiryPerson>> inquiryIdMap = inqInquiryPersonList.stream().collect(Collectors.groupingBy(InqInquiryPerson::getSaleInquiryId));

        // 获取采购询价单信息
//        List<Long> purInquiryIdList = bizPurInquiryProductSpuList.stream().map(BizPurInquiryProductSpu::getInquiryId).distinct().toList();
//        if (CollUtil.isEmpty(purInquiryIdList)) {
//            return inqInquiryPersonList;
//        }
//        List<BizPurInquirySheet> purInquirySheets = baseMapper.selectPurInquirySheet(purInquiryIdList);
//        Map<Long, BizPurInquirySheet> purInquirySheetIdMap = purInquirySheets.stream().collect(Collectors.toMap(BizPurInquirySheet::getInquiryId, Function.identity()));
//
//        for (BizPurInquiryProductSpu saleInquiryProduct : bizPurInquiryProductSpuList) {
//            List<InqInquiryPerson> inquiryPersonList = inquiryIdMap.getOrDefault(saleInquiryProduct.getInquiryId(), Lists.newArrayList());
//            BizPurInquirySheet bizPurInquirySheet = purInquirySheetIdMap.get(saleInquiryProduct.getInquiryId());
//            if (Objects.isNull(bizPurInquirySheet) || inquiryPersonList.stream().noneMatch(person -> person.getUserId().equals(bizPurInquirySheet.getPreparedBy()))) {
//                continue;
//            }
//            InqInquiryPerson inqInquiryPerson = new InqInquiryPerson();
//            inqInquiryPerson.setId(IdWorker.getId());
//            inqInquiryPerson.setSaleInquiryId(saleInquiryProduct.getInquiryId());
//            inqInquiryPerson.setPurInquiryId(inqPurIdMap.getOrDefault(saleInquiryProduct.getInquiryId(), 0L));
//            inqInquiryPerson.setUserId(bizPurInquirySheet.getPreparedBy());
//            inqInquiryPerson.setOrgId(inqSaleInquiry.getOrgId());
//            inqInquiryPerson.setTenantId(inqSaleInquiry.getTenantId());
//            inqInquiryPersonList.add(inqInquiryPerson);
//        }
        return inqInquiryPersonList;
    }

    /**
     * 构建销售询价单产品附件信息
     *
     * @param inquiries              询价单
     * @param saleInquiryProductSpus 询价单产品信息
     * @param productImgMap          非建档产品图片处理
     * @return 构建产品附件信息
     */
    private List<BizFileReq> buildInqSaleInquiryProductSpuAttachment(List<BizSaleInquirySheet> inquiries, List<InqSaleInquiryProductSpu> saleInquiryProductSpus, Map<Long, Long> productImgMap) {
        List<BizFileReq> bizFileReqs = CollUtil.newArrayList();
        List<Long> bizSaleInquiryIdList = inquiries.stream().map(BizSaleInquirySheet::getInquiryId).toList();
        List<BizFileResp> fileRespList = fileRelatedSearchService.queryFileRespByObj(bizSaleInquiryIdList, FileObjTypeEnum.SALE_INQUIRY_ORDER.getObjType());
        Map<Long, List<BizFileResp>> objFileRespMap = fileRespList.stream().collect(Collectors.groupingBy(BizFileResp::getObjId));


        Map<Long, List<InqSaleInquiryProductSpu>> purocutMap = saleInquiryProductSpus.stream().collect(Collectors.groupingBy(InqSaleInquiryProductSpu::getSaleInquiryId));

        for (Map.Entry<Long, List<InqSaleInquiryProductSpu>> entry : purocutMap.entrySet()) {
            List<BizFileResp> inquiryProductSpus = objFileRespMap.get(entry.getKey());
            if (CollUtil.isEmpty(inquiryProductSpus)) {
                continue;
            }
            InqSaleInquiryProductSpu inqSaleInquiryProductSpu = entry.getValue().stream().max(Comparator.comparing(InqSaleInquiryProductSpu::getCreateTime)).orElse(null);
            if (Objects.isNull(inqSaleInquiryProductSpu)) {
                continue;
            }
            BizFileReq bizFileReq = new BizFileReq();
            bizFileReq.setObjId(inqSaleInquiryProductSpu.getInquiryProductId());
            bizFileReq.setObjType(FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType());
            List<SysFileRelated> addFileList = Lists.newArrayList();
            for (BizFileResp fileResp : inquiryProductSpus) {
                SysFileRelated fileRelated = new SysFileRelated();
                BeanUtil.copyProperties(fileResp, fileRelated);
                fileRelated.setRelatedId(IdWorker.getId());
                fileRelated.setObjId(inqSaleInquiryProductSpu.getInquiryProductId());
                fileRelated.setObjType(FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType());
                fileRelated.setFileId(fileResp.getFileId());
                fileRelated.setCreateTime(fileResp.getCreateTime());
                addFileList.add(fileRelated);
            }
            bizFileReq.setAddFileList(addFileList);
            bizFileReqs.add(bizFileReq);
        }

        if (CollUtil.isNotEmpty(productImgMap)) {
            List<Long> fileIdList = productImgMap.values().stream().toList();
            Map<Long, List<BizFileResp>> fileRelatedIdMap = fileRelatedSearchService.getFullFileMapByObjId(fileIdList, null);
            for (Map.Entry<Long, Long> entry : productImgMap.entrySet()) {
                BizFileReq bizFileReq = new BizFileReq();
                bizFileReq.setObjId(entry.getKey());
                bizFileReq.setObjType(FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType());
                List<BizFileResp> sysFileRelated = fileRelatedIdMap.get(entry.getValue());
                if (Objects.isNull(sysFileRelated)) {
                    continue;
                }
                List<SysFileRelated> addFileList = Lists.newArrayList();
                for (BizFileResp fileResp : sysFileRelated) {
                    SysFileRelated fileRelated = new SysFileRelated();
                    BeanUtil.copyProperties(fileResp, fileRelated);
                    fileRelated.setRelatedId(IdWorker.getId());
                    fileRelated.setObjId(entry.getKey());
                    fileRelated.setObjType(FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType());
                    fileRelated.setFileId(fileResp.getFileId());
                    fileRelated.setCreateTime(fileResp.getCreateTime());
                    addFileList.add(fileRelated);
                }
                bizFileReq.setAddFileList(addFileList);
                bizFileReqs.add(bizFileReq);
            }
        }

        return bizFileReqs;
    }

    /**
     * 构建销售询价单产品信息
     *
     * @param inquiries     询价单
     * @param saleInquiries 询价单信息
     * @param productImgMap 附件以及图片信息
     * @return 构建产品信息
     */
    private Pair<List<InqSaleInquiryProductSpu>, List<InqSaleInquiryPdCount>> buildInqSaleInquiryProduct(List<BizSaleInquirySheet> inquiries,
                                                                                                         List<InqSaleInquiry> saleInquiries,
                                                                                                         Map<Long, Long> productImgMap) {

        // 产品信息
        List<InqSaleInquiryProductSpu> saleInquiryProductSpuList = CollUtil.newArrayList();
        // 计量单位信息
        List<InqSaleInquiryPdCount> saleInquiryPdCounts = CollUtil.newArrayList();
        // 获取销售询价单产品信息
        List<Long> bizSaleInquirySheetIdList = inquiries.stream().map(BizSaleInquirySheet::getInquiryId).toList();
        List<BizSaleInquiryProduct> saleInquiryProducts = baseMapper.selectHistoryInquiryProduct(bizSaleInquirySheetIdList);
        InqSaleInquiry inqSaleInquiry = saleInquiries.get(0);
        // 获取是否报价信息
        Map<Long, List<BizInquiryResult>> bizInquiryResultMap = getBizInquiryResult(bizSaleInquirySheetIdList);
        // 获取询价信息
        Map<Long, Long> bizPurInquiryProductSpuMap = getPurInquiryProductSpu(bizSaleInquirySheetIdList);
        Map<Long, Long> bizPurInquiryProductSpuReverMap = bizPurInquiryProductSpuMap.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getValue, Map.Entry::getKey, (n, o) -> o));
        Date date = new Date();
        AtomicInteger index = new AtomicInteger(0);
        for (Long sheetId : bizSaleInquirySheetIdList) {
            List<BizSaleInquiryProduct> currentProducts = baseMapper.selectHistoryInquiryProduct(Collections.singletonList(sheetId));
            for (BizSaleInquiryProduct saleInquiryProduct : currentProducts) {
                InqSaleInquiryProductSpu saleInquiryProductSpu = new InqSaleInquiryProductSpu();
                BeanUtil.copyProperties(saleInquiryProduct, saleInquiryProductSpu);
                saleInquiryProductSpu.setInquiryProductId(saleInquiryProduct.getId());
                saleInquiryProductSpu.setSaleInquiryId(saleInquiryProduct.getInquiryId());
                saleInquiryProductSpu.setPurInquiryId(0L);
                saleInquiryProductSpu.setSaleRemark(saleInquiryProduct.getPdRemark());
                // 设置是否报价信息
                saleInquiryProductSpu.setIsQuoted(handlerIsQuoted(bizInquiryResultMap, saleInquiryProductSpu.getSaleInquiryId(),
                        saleInquiryProductSpu.getInquiryProductId()));
                saleInquiryProductSpu.setIsInquired(handlerIsInquired(saleInquiryProductSpu.getSaleInquiryId(),
                        saleInquiryProductSpu.getInquiryProductId(), bizPurInquiryProductSpuReverMap, bizInquiryResultMap));
                saleInquiryProductSpu.setCreateTime(DateUtil.offsetSecond(date, -index.getAndIncrement()));
                saleInquiryProductSpu.setOrgId(inqSaleInquiry.getOrgId());
                saleInquiryProductSpu.setTenantId(inqSaleInquiry.getTenantId());
                saleInquiryProductSpu.setSaleInquiryId(saleInquiryProduct.getInquiryId());
                saleInquiryProductSpuList.add(saleInquiryProductSpu);
                // 计量单位设置
                InqSaleInquiryPdCount saleInquiryPdCount = new InqSaleInquiryPdCount();
                saleInquiryPdCount.setInquiryProductId(saleInquiryProduct.getId());
                saleInquiryPdCount.setCount(BigDecimal.ZERO);
                if (StringUtils.isNotBlank(saleInquiryProduct.getPdNumber())) {
                    saleInquiryPdCount.setCount(new BigDecimal(saleInquiryProduct.getPdNumber()));
                }
                saleInquiryPdCount.setInquiryId(saleInquiryProduct.getInquiryId());
                saleInquiryPdCount.setOrgId(inqSaleInquiry.getOrgId());
                saleInquiryPdCount.setTenantId(inqSaleInquiry.getTenantId());
                saleInquiryPdCounts.add(saleInquiryPdCount);

                // 临时图片处理
                if (Objects.isNull(saleInquiryProduct.getPdId()) && Objects.nonNull(saleInquiryProduct.getTempFileObjId())) {
                    productImgMap.put(saleInquiryProductSpu.getInquiryProductId(), saleInquiryProduct.getTempFileObjId());
                }
            }
        }
        return Pair.create(saleInquiryProductSpuList, saleInquiryPdCounts);
    }

    /**
     * 询价状态判断
     *
     * @param inquiryProductId                询价产品id
     * @param bizPurInquiryProductSpuReverMap 采购询价产品id
     * @param bizInquiryResultMap             询价结果
     * @return 是否询价
     */
    private Boolean handlerIsInquired(Long saleInquiryId, Long inquiryProductId, Map<Long, Long> bizPurInquiryProductSpuReverMap, Map<Long, List<BizInquiryResult>> bizInquiryResultMap) {
        if (bizPurInquiryProductSpuReverMap.containsKey(inquiryProductId)) {
            return true;
        }
        List<BizInquiryResult> bizInquiryResultList = bizInquiryResultMap.getOrDefault(saleInquiryId, Collections.emptyList());
        return bizInquiryResultList.stream().anyMatch(result -> Objects.equals(result.getSaleInquiryProductId(), inquiryProductId));
    }

    /**
     * 构建销售询价单
     *
     * @param inquiries 询价单
     * @param orgId     组织id
     * @return 询价单
     */
    private List<InqSaleInquiry> buildInqSaleInquiry(List<BizSaleInquirySheet> inquiries, Long orgId) {
        List<InqSaleInquiry> saleInquiries = CollUtil.newArrayList();
        List<Long> bizSaleInquirySheetIdList = inquiries.stream().map(BizSaleInquirySheet::getInquiryId).toList();
        // 获取旧销售询价单产品信息
        List<BizSaleInquiryProduct> saleInquiryProducts = baseMapper.selectHistoryInquiryProduct(bizSaleInquirySheetIdList);
        Map<Long, List<BizSaleInquiryProduct>> saleInquiryProductMap = saleInquiryProducts.stream().collect(Collectors.groupingBy(BizSaleInquiryProduct::getInquiryId));

        // 历史数据报价信息表
        Map<Long, List<BizInquiryResult>> inquiryResultMap = getBizInquiryResult(bizSaleInquirySheetIdList);

        // 客户信息
        List<Long> customerIdList = inquiries.stream().map(BizSaleInquirySheet::getCustomerId).filter(Objects::nonNull).distinct().toList();
        List<CrmCustomerBase> crmCustomerBaseList = baseMapper.selectCustomerBaseByCustomerIds(customerIdList);
        List<CrmCustomerDetail> customerDetailList = baseMapper.selectCustomerDetailByCustomerIds(customerIdList);

        List<InqSaleInquiry> list = baseMapper.selectInquiryInfo(orgId);
        Set<String> existsInquiryCodeList = list.stream().map(InqSaleInquiry::getSheetCode).map(String::toLowerCase).collect(Collectors.toSet());

        for (BizSaleInquirySheet inquiry : inquiries) {
            InqSaleInquiry inqSaleInquiry = new InqSaleInquiry();
            BeanUtil.copyProperties(inquiry, inqSaleInquiry);
            if (existsInquiryCodeList.contains(inqSaleInquiry.getSheetCode().toLowerCase())) {
                inqSaleInquiry.setSheetCode(inqSaleInquiry.getSheetCode() + "(1)");
            } else {
                existsInquiryCodeList.add(inqSaleInquiry.getSheetCode());
            }
            inqSaleInquiry.setCompletedDate(null);
            // 报价状态设置
            List<BizSaleInquiryProduct> bizSaleInquiryProducts = saleInquiryProductMap.getOrDefault(inquiry.getInquiryId(), Collections.emptyList());
            List<BizInquiryResult> bizInquiryResultList = inquiryResultMap.getOrDefault(inquiry.getInquiryId(), Collections.emptyList());
            inqSaleInquiry.setQuotationStatus(handlerQuotationStatus(bizSaleInquiryProducts, bizInquiryResultList));

            // 询价产品数量
            int totalProductCount = bizSaleInquiryProducts.stream().map(BizSaleInquiryProduct::getIsInquiry)
                    .filter(Objects::nonNull).toList().size();
            inqSaleInquiry.setTotalProductCount(totalProductCount);

            // 报价产品数量
            int quotedProductCount = bizInquiryResultList.stream()
                    .filter(result -> Objects.nonNull(result.getSaleInquiryProductId()))
                    .collect(Collectors.groupingBy(BizInquiryResult::getSaleInquiryProductId)).size();
            inqSaleInquiry.setQuotedProductCount(quotedProductCount);
            int quotedCount = bizInquiryResultList.stream().map(r -> "" + r.getPdId() + r.getSupplierId()).distinct().toList().size();
            inqSaleInquiry.setQuotedCount(quotedCount);
            inqSaleInquiry.setCurrencyId(Long.valueOf(CountryCurrencyEnum.CNY.getCurrencyId()));
            inqSaleInquiry.setCurrencyName(CountryCurrencyEnum.CNY.getCurrencyNameEn());

            inqSaleInquiry.setPurInquiryId(inquiry.getPurInquiryId());
            inqSaleInquiry.setPurInquiryCode("");
            // 处理客户信息
            handlerCustomerInfo(inqSaleInquiry, inquiry, crmCustomerBaseList, customerDetailList);

//            inqSaleInquiry.setCurrencyId(0L);
//            inqSaleInquiry.setCurrencyName("");
            if (Objects.nonNull(inquiry.getLeadTime())) {
                inqSaleInquiry.setDeliveryDateType(0);
                inqSaleInquiry.setDeliveryDate(inquiry.getLeadTime());
            }
            inqSaleInquiry.setDeliveryDay(0);
            inqSaleInquiry.setChatGroupId(inquiry.getChatGroupId());
            inqSaleInquiry.setSource(BizOrderSourceEnum.IMPORT.getValue());
            saleInquiries.add(inqSaleInquiry);
        }
        return saleInquiries;
    }

    /**
     * 处理客户信息
     *
     * @param inqSaleInquiry      新销售询价单
     * @param inquiry             询价单信息
     * @param crmCustomerBaseList 客户基础信息
     * @param customerDetailList  客户详细信息
     */
    private void handlerCustomerInfo(InqSaleInquiry inqSaleInquiry, BizSaleInquirySheet inquiry, List<CrmCustomerBase> crmCustomerBaseList, List<CrmCustomerDetail> customerDetailList) {
        if (Objects.isNull(inquiry.getCustomerId())) {
            return;
        }
        CrmCustomerBase crmCustomerBase = crmCustomerBaseList.stream().filter(customer -> customer.getCustomerId().equals(inquiry.getCustomerId())).findFirst().orElse(null);
        CrmCustomerDetail customerDetail = customerDetailList.stream().filter(detail -> detail.getCustomerId().equals(inquiry.getCustomerId())).findFirst().orElse(null);

        if (Objects.nonNull(crmCustomerBase)) {
            inqSaleInquiry.setCustomerName(crmCustomerBase.getCustomerName());
            inqSaleInquiry.setCustomerCode(crmCustomerBase.getCustomerCode());
            inqSaleInquiry.setDealStatus(crmCustomerBase.getDealStatus());
            inqSaleInquiry.setCountryId(customerDetail.getCountryId());
            inqSaleInquiry.setCountryName(customerDetail.getCountryName());
        } else {
            inqSaleInquiry.setCustomerName("");
            inqSaleInquiry.setCustomerCode("");
            inqSaleInquiry.setDealStatus("0");
            inqSaleInquiry.setCountryId(0);
            inqSaleInquiry.setCountryName("");
        }
    }

    /**
     * 处理报价状态
     *
     * @param bizSaleInquiryProducts 产品信息
     * @param bizInquiryResultList   报价信息
     * @return 报价状态
     */
    private Integer handlerQuotationStatus(List<BizSaleInquiryProduct> bizSaleInquiryProducts, List<BizInquiryResult> bizInquiryResultList) {
        if (CollUtil.isNotEmpty(bizInquiryResultList) && bizInquiryResultList.size() == bizSaleInquiryProducts.size()) {
            return 2;
        } else if (CollUtil.isNotEmpty(bizInquiryResultList)) {
            return 1;
        }
        return 0;
    }

    /**
     * 获取历史数据报价信息表
     *
     * @param bizSaleInquirySheetIdList 询价单id
     * @return 报价信息
     */
    private Map<Long, List<BizInquiryResult>> getBizInquiryResult(List<Long> bizSaleInquirySheetIdList) {
        if (CollUtil.isEmpty(bizSaleInquirySheetIdList)) {
            return Collections.emptyMap();
        }
        List<BizInquiryResult> inqSaleInquiries = baseMapper.selectHistoryInquiryQuotation(bizSaleInquirySheetIdList);
        return inqSaleInquiries.stream().collect(Collectors.groupingBy(BizInquiryResult::getSaleInquiryId));
    }

    /**
     * 获取历史数据报价信息表
     *
     * @param bizSaleInquirySheetIdList 询价单id
     * @return 报价信息
     */
    private Map<Long, List<BizInquiryResult>> getBizInquiryQuotationResult(List<Long> bizSaleInquirySheetIdList) {
        if (CollUtil.isEmpty(bizSaleInquirySheetIdList)) {
            return Collections.emptyMap();
        }
        List<BizInquiryResult> inqSaleInquiries = baseMapper.selectHistoryInquiryQuotation(bizSaleInquirySheetIdList);
        return inqSaleInquiries.stream().filter(result -> Objects.nonNull(result.getSaleInquiryProductId())).collect(Collectors.groupingBy(BizInquiryResult::getSaleInquiryProductId));
    }

    /**
     * 处理是否报价信息
     *
     * @param bizInquiryResultMap 询价结果信息
     * @param saleInquiryId       询价单Id
     * @param inquiryProductId    询价产品Id
     * @return 是否报价信息
     */
    private Integer handlerIsQuoted(Map<Long, List<BizInquiryResult>> bizInquiryResultMap, Long saleInquiryId, Long inquiryProductId) {
        List<BizInquiryResult> bizInquiryResultList = bizInquiryResultMap.getOrDefault(saleInquiryId, Collections.emptyList());
        boolean b = bizInquiryResultList.stream().anyMatch(result -> Objects.equals(result.getSaleInquiryProductId(), inquiryProductId));
        return b ? 1 : 0;
    }

    /**
     * 处理是否报价信息
     *
     * @param bizInquiryResultMap 询价结果信息
     * @param inquiryProductId    询价产品Id
     * @return 是否报价信息
     */
    private Integer handlerIsQuoted(Map<Long, List<BizInquiryResult>> bizInquiryResultMap, Long inquiryProductId) {
        List<BizInquiryResult> bizInquiryResultList = bizInquiryResultMap.getOrDefault(inquiryProductId, Collections.emptyList());
        boolean b = bizInquiryResultList.stream().anyMatch(result -> Objects.equals(result.getSaleInquiryProductId(), inquiryProductId));
        return b ? 1 : 0;
    }

    /**
     * 获取采购询价单产品信息
     *
     * @param bizSaleInquirySheetIdList 询价单id
     * @return 采购询价单产品信息
     */
    private Map<Long, Long> getPurInquiryProductSpu(List<Long> bizSaleInquirySheetIdList) {
        if (CollUtil.isEmpty(bizSaleInquirySheetIdList)) {
            return Collections.emptyMap();
        }
        List<BizPurInquiryProductSpu> bizPurInquiryProductSpuList = baseMapper.selectHistoryPurInquiryProduct(bizSaleInquirySheetIdList);
        return bizPurInquiryProductSpuList.stream().filter(pro -> Objects.nonNull(pro.getSaleInquiryProductId()))
                .collect(Collectors.toMap(BizPurInquiryProductSpu::getId, BizPurInquiryProductSpu::getSaleInquiryProductId));
    }

    /**
     * 时间转换
     *
     * @param date 时间
     * @return 时间
     */
    private LocalDateTime convertDate(Date date) {
        return date == null ? null : LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
    }

    /**
     * 转换BigDecimal
     *
     * @param value 值
     * @return BigDecimal
     */
    private BigDecimal convertBigDecimal(Object value) {
        try {
            return value == null ? BigDecimal.ZERO : new BigDecimal(value.toString());
        } catch (Exception e) {
            log.error("类型转换异常:{}", value);
            return null;
        }
    }

    /**
     * 转换Long
     *
     * @param value 值
     * @return Long
     */
    private Long convertLong(Object value) {
        return value == null ? 0L : Long.parseLong(value.toString());
    }

    /**
     * 转换Long
     *
     * @param value 值
     * @return Long
     */
    private Integer convertInteger(Object value) {
        return value == null ? 0 : Integer.parseInt(value.toString());
    }
}
