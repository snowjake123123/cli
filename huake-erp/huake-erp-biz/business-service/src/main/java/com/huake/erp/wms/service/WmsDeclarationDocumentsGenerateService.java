package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizExportOrderTrade;
import com.huake.erp.business.entity.BizFactoryInvoicePackingParcelGroup;
import com.huake.erp.business.entity.BizFactoryInvoiceParcelGroupRelation;
import com.huake.erp.business.entity.BizFactoryInvoiceProduct;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.service.BizExportOrderTradeService;
import com.huake.erp.business.service.BizFactoryInvoicePackingParcelGroupService;
import com.huake.erp.business.service.BizFactoryInvoiceParcelGroupRelationService;
import com.huake.erp.business.service.BizFactoryInvoiceProductService;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.follower.service.FollowerAllocationService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.product.vo.resp.PdHsInfoVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.WmsDeclarationDocumentsSaleRelService;
import com.huake.erp.wms.dao.WmsDeclarationDocumentsMapper;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsElements;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsParcelGroup;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsParcelGroupRelation;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsProduct;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsSaleRel;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsTrade;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.entity.WmsPackingParcelGroup;
import com.huake.erp.wms.entity.WmsPackingParcelGroupRelation;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentBaseGenerateVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentGenerateVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentProductGenerateVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentTradeGenerateVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2026-01-30
 */
@Service
@Slf4j
public class WmsDeclarationDocumentsGenerateService extends ServiceImpl<WmsDeclarationDocumentsMapper, WmsDeclarationDocumentsBase> {

    @Resource
    private I18nConverter i18nConverter;
    private Lock lock = new ReentrantLock();
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsOrderRemarkService orderRemarkService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private WmsDeclarationDocumentsProductService documentsProductService;
    @Resource
    private WmsDeclarationDocumentsSaleRelService documentsSaleRelService;
    @Resource
    private WmsDeclarationDocumentsTradeService documentsTradeService;
    @Resource
    private WmsDeclarationDocumentsElementsService documentsElementsService;

    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private WmsDeclarationDocumentsParcelGroupService documentsParcelGroupService;
    @Resource
    private WmsDeclarationDocumentsParcelGroupRelationService documentsParcelGroupRelationService;
    @Resource
    private BizCostService costService;
    @Resource
    private BizExportOrderTradeService exportOrderTradeService;
    @Resource
    private SysOrganizationService organizationService;

    @Resource
    private WmsPackingParcelGroupService packingParcelGroupService;
    @Resource
    private WmsPackingParcelGroupRelationService packingParcelGroupRelationService;

    @Resource
    private PdInfoDetailService pdInfoDetailService;

    @Resource
    private BizExportOrderBaseService exportOrderBaseService;

    @Resource
    private BizExportOrderProductService exportOrderProductService;

    @Resource
    private WmsEntryProductService wmsEntryProductService;
    @Resource
    private BizFactoryInvoiceProductService factoryInvoiceProductService;

    @Resource
    private BizFactoryInvoicePackingParcelGroupService factoryInvoicePackingParcelGroupService;

    @Resource
    private BizFactoryInvoiceParcelGroupRelationService factoryInvoiceParcelGroupRelationService;

    @Resource
    private FollowerAllocationService followerAllocationService;


    /**
     * 拣配生成报关合同
     *
     * @param generateVo 生成报关合同参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void generateDeclarationDocumentsFromPackingOrder(WmsDeclarationDocumentGenerateVo generateVo) {

        SecurityUserInfo user = SecurityUtil.getUser();

        // 生成报关合同编码
        long documentId = IdWorker.getId();
        //构建基础信息
        WmsDeclarationDocumentsBase base = buildBaseInfoForGenerate(generateVo, documentId, user);

        //构建产品信息(根据产品id和单价做为唯一key，如果相等，则累加数量)
        List<WmsDeclarationDocumentProductGenerateVo> productGenerateList = generateVo.getProductGenerateVos();
        if (CollUtil.isEmpty(productGenerateList)) {
            throw new ServiceException(WmsErrorCode.E44320);
        }

        Map<Long, List<Long>> oldRelationMap = new HashMap<>();
        Map<Long, Long> packingProductIdAndPdIdMap = new HashMap<>();
        buildProductInfo(productGenerateList, packingProductIdAndPdIdMap, documentId, base, oldRelationMap, new HashMap<>());

        // 构建费用信息
        // 过滤出产品中包含的销售订单Id
        buildCostInfo(generateVo, productGenerateList, documentId, base);
        baseMapper.insert(base);

        // 构建报关单证关联销售订单信息
        buildSaleRels(generateVo.getSaleOrderIds(), documentId, user);

        // 构建交易信息
        buildTradeInfo(generateVo, documentId);

        // 构建包装信息
        List<WmsDeclarationDocumentsParcelGroup> parcelGroupList = buildParcelGroupInfoFromPackingOrder(oldRelationMap, packingProductIdAndPdIdMap, documentId);

        // 构建报关要素
        buildCustomsElements(documentId, base, parcelGroupList);

        // 生成订单追溯信息
        orderTraceService.insert(BizSourceBillTypeEnum.DECLARATION_DOCUMENTS, documentId, base.getDocumentCode(),
                generateVo.getBaseGenerateVo().getSourceOrderId());

        //增加备注传递信息保存
        orderRemarkService.orderSaveAddRemark(documentId, base.getDocumentCode(), generateVo.getWmsOrderRemark());
    }

    private void buildSaleRels(List<Long> saleOrderIds, long documentId, SecurityUserInfo user) {
        if (CollUtil.isNotEmpty(saleOrderIds)) {
            List<BizExportOrderBase> bizExportOrderBases = exportOrderBaseService.getBaseMapper().selectByIds(saleOrderIds);
            List<WmsDeclarationDocumentsSaleRel> saleRelList = new ArrayList();
            for (BizExportOrderBase bizExportOrderBase : bizExportOrderBases) {
                WmsDeclarationDocumentsSaleRel saleRel = new WmsDeclarationDocumentsSaleRel();
                saleRel.setDocumentId(documentId);
                saleRel.setSaleOrderId(bizExportOrderBase.getId());
                saleRel.setSaleOrderNo(bizExportOrderBase.getCode());
                saleRel.setSaleOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                saleRel.setPreparedBy(bizExportOrderBase.getPreparedBy());
                saleRel.setPreparedName(bizExportOrderBase.getPreparedName());
                saleRel.setOrgId(user.getOrgId());
                saleRel.setTenantId(user.getTenantId());
                saleRelList.add(saleRel);
            }
            documentsSaleRelService.saveBatch(saleRelList);
        }
    }


    /**
     * 出运计划单生成报关合同
     *
     * @param generateVo
     */
    @Transactional(rollbackFor = Exception.class)
    public void generateDeclarationDocumentsFromInvoice(WmsDeclarationDocumentGenerateVo generateVo) {

        List<WmsDeclarationDocumentProductGenerateVo> productGenerateList = generateVo.getProductGenerateVos();
        if (CollUtil.isEmpty(productGenerateList)) {
            throw new ServiceException(WmsErrorCode.E44320);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        // 生成报关合同编码
        long documentId = IdWorker.getId();
        //构建基础信息
        WmsDeclarationDocumentsBase base = buildBaseInfoForGenerate(generateVo, documentId, user);

        Map<Long, List<Long>> oldRelationMap = new HashMap<>();
        Map<String, Long> keyProductIdMap = new HashMap<>();
        //构建产品信息(根据产品id和单价做为唯一key，如果相等，则累加数量)
        buildProductInfo(productGenerateList, new HashMap<>(), documentId, base, oldRelationMap, keyProductIdMap);

        // 构建报关单证关联销售订单信息
        buildSaleRels(generateVo.getSaleOrderIds(), documentId, user);

        // 构建费用信息
        // 过滤出产品中包含的销售订单Id
        buildCostInfo(generateVo, productGenerateList, documentId, base);
        baseMapper.insert(base);
        // 构建交易信息
        buildTradeInfo(generateVo, documentId);

        // 构建包装信息
        Map<Long, List<WmsDeclarationDocumentProductGenerateVo>> productMap = productGenerateList.stream()
                .collect(Collectors.groupingBy(WmsDeclarationDocumentProductGenerateVo::getSourceSalesOrderId));
        List<Long> noticeIds = Lists.newArrayList();
        for (Map.Entry<Long, List<WmsDeclarationDocumentProductGenerateVo>> entry : productMap.entrySet()) {
            Long saleId = entry.getKey();
            List<Long> pdIds = entry.getValue().stream().map(WmsDeclarationDocumentProductGenerateVo::getPdId).distinct().toList();
            // 获取到入库单工厂直发产品以及工厂发货单信息
            List<WmsEntryProduct> wmsEntryProducts = wmsEntryProductService.selectFactoryDirectDeliveryByPdIds(saleId, pdIds);
            List<Long> collect = wmsEntryProducts.stream().map(WmsEntryProduct::getNoticeId).distinct().toList();
            noticeIds.addAll(collect);
        }
        // 查询获取包裹信息条件
        // 查询产品信息
        List<BizFactoryInvoiceProduct> bizFactoryInvoiceProducts = factoryInvoiceProductService.selectCompleteFactoryInvoiceProduct(noticeIds);

        List<Long> receiptProductIds = bizFactoryInvoiceProducts.stream().map(BizFactoryInvoiceProduct::getReceiptProductId).toList();
        Map<Long, Long> receiptProductIdsMap = bizFactoryInvoiceProducts.stream().collect(Collectors.toMap(BizFactoryInvoiceProduct::getReceiptProductId, BizFactoryInvoiceProduct::getPdId));
        Map<Long, Long> receiptProductSalesMap = bizFactoryInvoiceProducts.stream().collect(Collectors.toMap(BizFactoryInvoiceProduct::getReceiptProductId, BizFactoryInvoiceProduct::getSaleId));

        List<Long> exportIds = bizFactoryInvoiceProducts.stream().map(BizFactoryInvoiceProduct::getSaleId).toList();
        List<BizExportOrderProduct> exportOrderProducts = exportOrderProductService.getProductDetailByExportOrderIds(exportIds);

        Map<Long, List<BizExportOrderProduct>> exportOrderProductMap = exportOrderProducts.stream().collect(Collectors.groupingBy(BizExportOrderProduct::getExportOdId));

        // 查询包裹
        List<BizFactoryInvoiceParcelGroupRelation> bizFactoryInvoiceParcelGroupRelations = factoryInvoiceParcelGroupRelationService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizFactoryInvoiceParcelGroupRelation>().in(BizFactoryInvoiceParcelGroupRelation::getReceiptProductId, receiptProductIds));

        // 查询组包裹
        List<Long> packingParcelGroupIds = bizFactoryInvoiceParcelGroupRelations.stream().map(BizFactoryInvoiceParcelGroupRelation::getParcelGroupId).distinct().toList();
        List<BizFactoryInvoicePackingParcelGroup> bizFactoryInvoicePackingParcelGroups = factoryInvoicePackingParcelGroupService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizFactoryInvoicePackingParcelGroup>()
                        .in(BizFactoryInvoicePackingParcelGroup::getParcelGroupId, packingParcelGroupIds));
        List<WmsDeclarationDocumentsParcelGroup> parcelGroupList = new ArrayList<>();
        Map<Long, Long> parcelGroupIdMap = new HashMap<>();
        for (BizFactoryInvoicePackingParcelGroup bizFactoryInvoicePackingParcelGroup : bizFactoryInvoicePackingParcelGroups) {
            // 构建包裹组信息
            WmsDeclarationDocumentsParcelGroup parcelGroup = new WmsDeclarationDocumentsParcelGroup();
            BeanUtil.copyProperties(bizFactoryInvoicePackingParcelGroup, parcelGroup);
            long newParcelGroupId = IdWorker.getId();
            parcelGroupIdMap.put(bizFactoryInvoicePackingParcelGroup.getParcelGroupId(), newParcelGroupId);
            parcelGroup.setParcelGroupId(newParcelGroupId);
            parcelGroup.setDocumentId(documentId);
            parcelGroupList.add(parcelGroup);
        }
        List<WmsDeclarationDocumentsParcelGroupRelation> parcelGroupRelations = new ArrayList<>();
        Map<String, WmsDeclarationDocumentsParcelGroupRelation> productPracelGroupUniqueStorageMap = new HashMap<>();
        for (BizFactoryInvoiceParcelGroupRelation factoryInvoiceParcelGroupRelation : bizFactoryInvoiceParcelGroupRelations) {
            Long receiptProductId = factoryInvoiceParcelGroupRelation.getReceiptProductId();
            Long pdId = receiptProductIdsMap.get(receiptProductId);
            Long parcelGroupId = factoryInvoiceParcelGroupRelation.getParcelGroupId();
            String key = parcelGroupId + "-" + pdId;

            if (!productPracelGroupUniqueStorageMap.containsKey(key)) {
                WmsDeclarationDocumentsParcelGroupRelation groupRelation = new WmsDeclarationDocumentsParcelGroupRelation();
                Long saleId = receiptProductSalesMap.get(receiptProductId);
                List<BizExportOrderProduct> products = exportOrderProductMap.get(saleId);
                for (BizExportOrderProduct product : products) {
                    if (ObjectUtil.equals(product.getPdId(), pdId)) {
                        BigDecimal unitPrice = product.getUnitPrice();
                        String key2 = product.getPdId() + "-" + unitPrice;
                        groupRelation.setDocumentProductId(keyProductIdMap.get(key2));
                        break;
                    }
                }

                groupRelation.setParcelGroupId(parcelGroupIdMap.get(factoryInvoiceParcelGroupRelation.getParcelGroupId()));
                groupRelation.setPdId(pdId);
                groupRelation.setPackingNum(factoryInvoiceParcelGroupRelation.getPackingNum());
                if (ObjectUtil.isNotNull(groupRelation.getDocumentProductId())) {
                    parcelGroupRelations.add(groupRelation);
                    productPracelGroupUniqueStorageMap.put(key, groupRelation);
                }
            } else {
                WmsDeclarationDocumentsParcelGroupRelation groupRelation = productPracelGroupUniqueStorageMap.get(key);
                BigDecimal add = AmountUtil.add(groupRelation.getPackingNum(), factoryInvoiceParcelGroupRelation.getPackingNum());
                groupRelation.setPackingNum(add);
            }
        }
        documentsParcelGroupService.saveBatch(parcelGroupList);
        documentsParcelGroupRelationService.saveBatch(parcelGroupRelations);

        // 构建报关要素
        buildCustomsElements(documentId, base, parcelGroupList);

        // 生成订单追溯信息
        orderTraceService.insert(BizSourceBillTypeEnum.DECLARATION_DOCUMENTS, documentId, base.getDocumentCode(),
                generateVo.getBaseGenerateVo().getSourceOrderId());
        //增加备注传递信息保存
        orderRemarkService.orderSaveAddRemark(documentId, base.getDocumentCode(), generateVo.getWmsOrderRemark());
    }

    private List<WmsDeclarationDocumentsParcelGroup> buildParcelGroupInfoFromPackingOrder(Map<Long, List<Long>> oldRelationMap, Map<Long, Long> packingProductIdAndPdIdMap, long documentId) {
        List<WmsDeclarationDocumentsParcelGroupRelation> parcelGroupRelations = new ArrayList<>();

        // 获取 拣配包装单产品主键id列表
        List<Long> oldProductIds = oldRelationMap.values().stream()
                .flatMap(List::stream)
                .collect(Collectors.toList());
        // 获取 拣配包装单所有产品主键id对应的包裹关联信息
        List<WmsPackingParcelGroupRelation> packingParcelGroupRelations = packingParcelGroupRelationService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<WmsPackingParcelGroupRelation>()
                        .in(WmsPackingParcelGroupRelation::getPackingProductId, oldProductIds));

        Map<String, WmsDeclarationDocumentsParcelGroupRelation> productPracelGroupUniqueStorageMap = new HashMap<>();
        for (WmsPackingParcelGroupRelation packingParcelGroupRelation : packingParcelGroupRelations) {
            // 获取包裹关联的 产品主键id
            Long packingProductId = packingParcelGroupRelation.getPackingProductId();
            // 获取产品主键id对应的产品id
            Long pdId = packingProductIdAndPdIdMap.get(packingProductId);
            // 获取包裹关联的 包裹组id
            Long parcelGroupId = packingParcelGroupRelation.getParcelGroupId();

            String key = parcelGroupId + "-" + pdId;

            if (!productPracelGroupUniqueStorageMap.containsKey(key)) {
                WmsDeclarationDocumentsParcelGroupRelation groupRelation = new WmsDeclarationDocumentsParcelGroupRelation();
                for (Map.Entry<Long, List<Long>> entry : oldRelationMap.entrySet()) {
                    if (entry.getValue().contains(packingProductId)) {
                        groupRelation.setDocumentProductId(entry.getKey());
                        break;
                    }
                }
                groupRelation.setParcelGroupId(packingParcelGroupRelation.getParcelGroupId());
                groupRelation.setPdId(pdId);
                groupRelation.setPackingNum(packingParcelGroupRelation.getPackingNum());
                groupRelation.setInitNum(packingParcelGroupRelation.getInitNum());
                parcelGroupRelations.add(groupRelation);
                productPracelGroupUniqueStorageMap.put(key, groupRelation);
            } else {
                WmsDeclarationDocumentsParcelGroupRelation groupRelation = productPracelGroupUniqueStorageMap.get(key);
                BigDecimal add = AmountUtil.add(groupRelation.getPackingNum(), packingParcelGroupRelation.getPackingNum());
                groupRelation.setPackingNum(add);
            }
        }
        documentsParcelGroupRelationService.saveBatch(parcelGroupRelations);

        List<Long> packingParcelGroupIds = packingParcelGroupRelations.stream().map(WmsPackingParcelGroupRelation::getParcelGroupId).distinct().toList();

        List<WmsPackingParcelGroup> packingParcelGroups = packingParcelGroupService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<WmsPackingParcelGroup>().in(WmsPackingParcelGroup::getParcelGroupId, packingParcelGroupIds));
        List<WmsDeclarationDocumentsParcelGroup> parcelGroupList = new ArrayList<>();
        for (WmsPackingParcelGroup packingParcelGroup : packingParcelGroups) {
            WmsDeclarationDocumentsParcelGroup parcelGroup = new WmsDeclarationDocumentsParcelGroup();
            BeanUtil.copyProperties(packingParcelGroup, parcelGroup);
            parcelGroup.setDocumentId(documentId);
            parcelGroupList.add(parcelGroup);
        }
        documentsParcelGroupService.saveBatch(parcelGroupList);

        return parcelGroupList;
    }

    private WmsDeclarationDocumentsBase buildBaseInfoForGenerate(WmsDeclarationDocumentGenerateVo generateVo,
                                                                 long documentId,
                                                                 SecurityUserInfo user) {
        WmsDeclarationDocumentBaseGenerateVo baseGenerateVo = generateVo.getBaseGenerateVo();
        WmsDeclarationDocumentsBase base = new WmsDeclarationDocumentsBase();
        BeanUtil.copyProperties(baseGenerateVo, base);
        base.setDocumentId(documentId);
        base.setSource(BizOrderSourceEnum.GENERATE.getValue());

        base.setOrgId(user.getOrgId());
        base.setTenantId(user.getTenantId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.DECLARATION_DOCUMENTS, BizSourceBillTypeEnum.DECLARATION_DOCUMENTS,
                documentId, "", user.getOrgId(), user.getTenantId());
        base.setDocumentCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        base.setDocumentDate(new Date());
        base.setDocumentStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        // 创建人获取逻辑修改
        Locale locale = UserLocaleContextHolder.getLocale();
        setBaseCreateUserInfo(baseGenerateVo, base, locale);

        base.setCreateTime(new Date());
        base.setUpdateTime(new Date());
        return base;
    }

    private void buildProductInfo(List<WmsDeclarationDocumentProductGenerateVo> productGenerateList,
                                  Map<Long, Long> packingProductIdAndPdIdMap,
                                  long documentId, WmsDeclarationDocumentsBase base,
                                  Map<Long, List<Long>> oldRelationMap,
                                  Map<String, Long> keyProductIdMap) {
        // 产品合并规则(新)
        // 获取所有销售订单对应的提交时间
        List<Long> exportIds = productGenerateList.stream().map(WmsDeclarationDocumentProductGenerateVo::getSourceSalesOrderId).distinct().toList();
        Map<String, Long> latestSpuSnapshotMap = new HashMap<>();
        Map<String, Long> latestPackageSnapshotMap = new HashMap<>();
        if (exportIds.size() == 1) {
            for (WmsDeclarationDocumentProductGenerateVo product : productGenerateList) {
                Long pdId = product.getPdId();
                BigDecimal unitPrice = product.getUnitPrice();
                String key = pdId + "-" + unitPrice;
                latestSpuSnapshotMap.put(key, product.getSpuSnapshotId());
                latestPackageSnapshotMap.put(key, product.getPackageSnapshotId());
            }
        } else {
            Date now = new Date();
            List<BizExportOrderBase> exportOrderBases = exportOrderBaseService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<BizExportOrderBase>()
                            .in(BizExportOrderBase::getId, exportIds));
            Map<Long, Date> orderSubmitDateMap = exportOrderBases.stream()
                    .collect(Collectors.toMap(
                            BizExportOrderBase::getId,
                            item -> Optional.ofNullable(item.getSubmitDate()).orElse(now),
                            (existing, replacement) -> existing
                    ));
            // 构建结果 Map: pdId -> latest spuSnapshotId
            Map<String, Long> spuSnapshotMap = productGenerateList.stream()
                    .filter(product -> orderSubmitDateMap.containsKey(product.getSourceSalesOrderId()))
                    .collect(Collectors.groupingBy(
                            product -> product.getPdId() + "-" + product.getUnitPrice(),
                            Collectors.collectingAndThen(
                                    Collectors.maxBy(Comparator.comparing(
                                            product -> orderSubmitDateMap.get(product.getSourceSalesOrderId())
                                    )),
                                    optional -> optional.map(WmsDeclarationDocumentProductGenerateVo::getSpuSnapshotId).orElse(null)
                            )
                    ));
            latestSpuSnapshotMap.putAll(spuSnapshotMap);

            Map<String, Long> packageSnapshotMap = productGenerateList.stream()
                    .filter(product -> orderSubmitDateMap.containsKey(product.getSourceSalesOrderId()))
                    .collect(Collectors.groupingBy(
                            product -> product.getPdId() + "-" + product.getUnitPrice(),
                            Collectors.collectingAndThen(
                                    Collectors.maxBy(Comparator.comparing(
                                            product -> orderSubmitDateMap.get(product.getSourceSalesOrderId())
                                    )),
                                    optional -> optional.map(WmsDeclarationDocumentProductGenerateVo::getPackageSnapshotId).orElse(null)
                            )
                    ));
            latestPackageSnapshotMap.putAll(packageSnapshotMap);
        }

        List<Long> pdIds = productGenerateList.stream().map(WmsDeclarationDocumentProductGenerateVo::getPdId).distinct().toList();
        Map<Long, PdHsInfoVo> pdHsInfoMap = pdInfoDetailService.getPdHsInfoMap(pdIds);

        Map<String, WmsDeclarationDocumentsProduct> productUniqueStorageMap = new HashMap<>();
        for (WmsDeclarationDocumentProductGenerateVo productGenerateVo : productGenerateList) {
            packingProductIdAndPdIdMap.put(productGenerateVo.getPackingProductPrimaryId(), productGenerateVo.getPdId());
            Long pdId = productGenerateVo.getPdId();
            BigDecimal unitPrice = productGenerateVo.getUnitPrice();
            String key = pdId + "-" + unitPrice;
            if (!productUniqueStorageMap.containsKey(key)) {
                List<Long> list = new ArrayList<>();
                list.add(productGenerateVo.getPackingProductPrimaryId());
                WmsDeclarationDocumentsProduct productEntity = new WmsDeclarationDocumentsProduct();
                BeanUtil.copyProperties(productGenerateVo, productEntity);
                long documentProductId = IdWorker.getId();
                productEntity.setId(documentProductId);
                productEntity.setDocumentId(documentId);
                productEntity.setCurrencyName(base.getCurrencyName());
                productEntity.setSpuSnapshotId(latestSpuSnapshotMap.getOrDefault(key, productGenerateVo.getSpuSnapshotId()));
                productEntity.setPackageSnapshotId(latestPackageSnapshotMap.getOrDefault(key, productGenerateVo.getPackageSnapshotId()));
                productEntity.setSaleNum(productGenerateVo.getOrderNum());
                productUniqueStorageMap.put(key, productEntity);
                oldRelationMap.put(documentProductId, list);
                keyProductIdMap.put(key, documentProductId);
            } else {
                WmsDeclarationDocumentsProduct product = productUniqueStorageMap.get(key);
                BigDecimal newOrderNum = AmountUtil.add(product.getOrderNum(), productGenerateVo.getOrderNum());
                product.setSaleNum(newOrderNum);
                product.setOrderNum(newOrderNum);
                BigDecimal newOrderAmount = AmountUtil.add(product.getOrderAmount(), productGenerateVo.getOrderAmount());
                product.setOrderAmount(newOrderAmount);
                // 填充产品的海关编码信息
                PdHsInfoVo pdHsInfoVo = pdHsInfoMap.get(pdId);
                if (ObjectUtil.isNotNull(pdHsInfoVo)) {
                    product.setCustomsCode(pdHsInfoVo.getHsCode());
                    product.setCustomsCnName(pdHsInfoVo.getHsCnName());
                }
                List<Long> oldProductIds = oldRelationMap.get(product.getId());
                oldProductIds.add(productGenerateVo.getPackingProductPrimaryId());
                oldRelationMap.put(product.getId(), oldProductIds);
            }
        }
        documentsProductService.saveBatch(productUniqueStorageMap.values());
    }

    private void buildCostInfo(WmsDeclarationDocumentGenerateVo generateVo,
                               List<WmsDeclarationDocumentProductGenerateVo> productGenerateList,
                               long documentId,
                               WmsDeclarationDocumentsBase base) {
        // 设置产品金额合计
        BigDecimal totalProductAmount = productGenerateList.stream()
                .filter(product -> ObjectUtil.isNotNull(product.getOrderAmount()))
                .map(WmsDeclarationDocumentProductGenerateVo::getOrderAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        base.setTotalProductAmount(totalProductAmount);

        List<Long> plannedSaleOrderIds = generateVo.getSaleOrderIds();
        if (CollUtil.isNotEmpty(plannedSaleOrderIds)) {
            // 获取本次需要添加的费用信息
            List<BizCost> costList = costService.getCostListByBillId(plannedSaleOrderIds);
            if (CollUtil.isNotEmpty(costList)) {
                List<BizCost> costEntities = new ArrayList<>(costList.size());
                for (BizCost cost : costList) {
                    BizCost insertCost = new BizCost();
                    BeanUtil.copyProperties(cost, insertCost);
                    insertCost.setId(IdWorker.getId());
                    insertCost.setBillId(documentId);
                    insertCost.setBillType(BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue());
                    costEntities.add(insertCost);
                }
                costService.saveBatch(costEntities);
                BigDecimal costAmount = costEntities.stream()
                        .map(BizCost::getCostAmount)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                base.setTotalExpensesAmount(costAmount);
                base.setTotalOrderAmount(AmountUtil.addSevenPlaces(totalProductAmount, costAmount));
            } else {
                base.setTotalExpensesAmount(BigDecimal.ZERO);
                base.setTotalOrderAmount(totalProductAmount);
            }
        } else {
            base.setTotalOrderAmount(totalProductAmount);
        }
    }


    private void buildCustomsElements(long documentId, WmsDeclarationDocumentsBase base, List<WmsDeclarationDocumentsParcelGroup> parcelGroups) {
        WmsDeclarationDocumentsElements insertElements = new WmsDeclarationDocumentsElements();
        insertElements.setDocumentId(documentId);
        SysOrganization organization = organizationService.getById(base.getOrgId());
        if (ObjectUtil.isNotNull(organization)) {
            insertElements.setCustomsRecordNumber(organization.getCustomsCode());
        }
        //填充报关单基础信息中净重及毛重（对应的拣配获取）
        BigDecimal totalGrossWeight = parcelGroups.stream()
                .map(pg -> {
                    BigDecimal grossWeight = pg.getGrossWeight() != null ? pg.getGrossWeight() : BigDecimal.ZERO;
                    int copyNum = pg.getParcelGroupCopyNum() != null ? pg.getParcelGroupCopyNum() : 0;
                    return grossWeight.multiply(new BigDecimal(copyNum));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        insertElements.setBillGrossWeight(totalGrossWeight);
        BigDecimal totalNetWeight = parcelGroups.stream()
                .map(pg -> {
                    BigDecimal netWeight = pg.getNetWeight() != null ? pg.getNetWeight() : BigDecimal.ZERO;
                    int copyNum = pg.getParcelGroupCopyNum() != null ? pg.getParcelGroupCopyNum() : 0;
                    return netWeight.multiply(new BigDecimal(copyNum));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        insertElements.setBillNetWeight(totalNetWeight);
        documentsElementsService.save(insertElements);
    }

    private void buildTradeInfo(WmsDeclarationDocumentGenerateVo generateVo, long documentId) {
        WmsDeclarationDocumentsTrade insertTrade = new WmsDeclarationDocumentsTrade();
        WmsDeclarationDocumentTradeGenerateVo tradeGenerateVo = generateVo.getTradeGenerateVo();
        BeanUtil.copyProperties(tradeGenerateVo, insertTrade);
        insertTrade.setDocumentId(documentId);
        Long selectedSaleOrderId = generateVo.getBaseGenerateVo().getSelectedSaleOrderId();

        // 获取销售订单的相关信息
        if (ObjectUtil.isNotNull(selectedSaleOrderId)) {
            BizExportOrderTrade orderTrade = exportOrderTradeService.getTradeByExportOrdId(selectedSaleOrderId);
            insertTrade.setClauseId(orderTrade.getClauseId());
            insertTrade.setClauseName(orderTrade.getClauseName());
            insertTrade.setTradeTerm(orderTrade.getTradeTerm());
        } else {
            Set<Long> saleIds = parseSaleIdsToLongSet(generateVo.getBaseGenerateVo().getSaleIds());
            if (CollUtil.isNotEmpty(saleIds) && saleIds.size() == 1) {
                BizExportOrderTrade orderTrade = exportOrderTradeService.getTradeByExportOrdId(saleIds.iterator().next());
                insertTrade.setClauseId(orderTrade.getClauseId());
                insertTrade.setClauseName(orderTrade.getClauseName());
                insertTrade.setTradeTerm(orderTrade.getTradeTerm());
            }
        }
        documentsTradeService.save(insertTrade);
    }

    private void setBaseCreateUserInfo(WmsDeclarationDocumentBaseGenerateVo baseGenerateVo, WmsDeclarationDocumentsBase base, Locale locale) {
        Long firstSaleId = NumberUtil.parseLong(CollUtil.getFirst(CharSequenceUtil.splitTrim(baseGenerateVo.getSaleIds(), ',')));
        base.setCreateBy(CommonConstants.SYSTEM_BY);
        base.setCreateName(StringUtils.EMPTY);
        // 销售分配规则：使用销售订单最后一次出运计划/报关单证的制单人
        SecurityUserInfo user = SecurityUtil.getUser();
        Long allocatedUserId = null;
        if (firstSaleId != null) {
            allocatedUserId = followerAllocationService.allocateSalesOrderMaker(
                    BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue(),
                    firstSaleId, user.getOrgId(), user.getTenantId());
            if (allocatedUserId != null) {
                base.setCreateBy(allocatedUserId);
                SysUser createUser = sysUserQueryService.getById(allocatedUserId);
                base.setCreateName(createUser.getRealName());
                log.info("生成报关单证-销售分配规则分配制单人: userId={}, firstSaleId={}", allocatedUserId, firstSaleId);
            }
        }
        // 发送待报关订单消息给分配到的制单人
        if (allocatedUserId != null) {
            MessagePushParam messagePushParam = new MessagePushParam();
            messagePushParam.setToIds(Collections.singleton(allocatedUserId));
            messagePushParam.setOrgId(base.getOrgId());
            messagePushParam.setTenantId(user.getTenantId());
            MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{base.getDocumentCode()});
            messagePushParam.setBodyParam(bodyParam);
            messagePushParam.setMessageJumpParamVos(
                    messagePushParam.addMessageJump(base.getDocumentId(), BizSourceBillTypeEnum.DECLARATION_DOCUMENTS, base.getDocumentCode(), allocatedUserId));
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.PENDING_DECLARATION_MSG, messagePushParam);
        }
    }

    private static Set<Long> parseSaleIdsToLongSet(String saleIds) {
        if (ObjectUtil.isNull(saleIds)) {
            return Collections.emptySet();
        }
        return Arrays.stream(saleIds.split(","))
                .map(Long::parseLong)
                .collect(Collectors.toSet());
    }
}
