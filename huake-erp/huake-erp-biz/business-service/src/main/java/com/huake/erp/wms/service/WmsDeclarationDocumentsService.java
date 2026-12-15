package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderCollectionPlan;
import com.huake.erp.business.entity.BizExportOrderFinance;
import com.huake.erp.business.entity.BizExportOrderTrade;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.enums.BizOrderRelateTypeEnum;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizSchemeNameEnum;
import com.huake.erp.business.enums.BizTradeFormCommerceNameEnum;
import com.huake.erp.business.enums.BizTradeTermNameEnum;
import com.huake.erp.business.enums.WmsOrderTraceDirectionEnum;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizExportOrderTradeService;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.vo.req.BizCostManageVo;
import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.business.vo.resp.BizExportOrderDetailVo;
import com.huake.erp.business.vo.resp.BizSaleFollowerRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.follower.service.FollowerConfigService;
import com.huake.erp.follower.service.FollowerOrderService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.entity.buildin.MMeteringUnit;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.MMeteringUnitService;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysGeographicalCountryService;
import com.huake.erp.system.service.SysHsCodeService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.system.util.DecimalFormatUtil;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wms.WmsDeclarationDocumentsSaleRelService;
import com.huake.erp.wms.dao.WmsDeclarationDocumentsMapper;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsElements;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsElementsSetting;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsParcelGroup;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsParcelGroupBack;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsParcelGroupRelation;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsProduct;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsSaleRel;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsTrade;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.vo.req.WmsDeclarationContractBaseQueryReq;
import com.huake.erp.wms.vo.req.WmsDeclarationContractPageQueryReq;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentCreateParamQueryVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentCreateVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentMergeInsertVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentPdSettingInfo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentPdSettingQueryVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentProductMergeReqVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentUpdateParcelGroup;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentUpdateParcelGroupRelation;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentUpdateVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentsBaseUpdateVo;
import com.huake.erp.wms.vo.req.WmsDeclarationOrderGenerateVo;
import com.huake.erp.wms.vo.resp.WmsBoxingOrderDetailRespGroupBack;
import com.huake.erp.wms.vo.resp.WmsDeclarationDocumentsCreateBaseParam;
import com.huake.erp.wms.vo.resp.WmsDeclarationDocumentsCreateParamRespVo;
import com.huake.erp.wms.vo.resp.WmsDeclarationDocumentsCreateProduct;
import com.huake.erp.wms.vo.resp.WmsDeclarationDocumentsCreateSourceOrdersRespVo;
import com.huake.erp.wms.vo.resp.WmsDeclarationDocumentsMergeProduct;
import com.huake.erp.wms.vo.resp.WmsPackingMarkVo;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationDocumentsDetailResp;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationDocumentsPageVo;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationDocumentsTradeResp;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.common.tools.util.HuakePingYinUtil.addToEveryCharacters;
import static com.huake.erp.follower.service.FollowerConfigService.EXPORT_FOLLOWER_TYPE;


/**
 * @author jiangzc
 * @since 2024-12-19
 */

@Service
public class WmsDeclarationDocumentsService
        extends ServiceImpl<WmsDeclarationDocumentsMapper, WmsDeclarationDocumentsBase> {
    @Resource
    private I18nConverter i18nConverter;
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
    private WmsDeclarationDocumentsElementsSettingService documentsElementsSettingService;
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
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private SysHsCodeService sysHsCodeService;
    @Resource
    private WmsOutboundDeliveryBaseService outboundDeliveryBaseService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private SysBaseDataService baseDataService;
    @Resource
    private SysGeographicalCountryService geographicalCountryService;
    @Resource
    private MMeteringUnitService mMeteringUnitService;
    @Resource
    private BizOrderTransPlanService orderTransPlanService;
    @Resource
    private BizCostService bizCostService;
    @Resource
    private BizExportOrderTradeService bizExportOrderTradeService;
    @Resource
    private WmsInvoiceService wmsInvoiceService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private FollowerOrderService followerOrderService;
    @Resource
    private FollowerConfigService followerConfigService;
    @Resource
    private SysUserQueryService sysUserQueryService;

    public BaseResult<Page<WmsDeclarationDocumentsPageVo>> getDocumentsPage(WmsDeclarationContractPageQueryReq queryReq) {
        RecordTimeUtil.task("报关单证分页查询");
        RecordTimeUtil.start("分页入参处理");
        if (ObjectUtil.isNotNull(queryReq.getOrderTimeEnd())) {
            queryReq.setOrderTimeEnd(DateUtil.endOfDay(queryReq.getOrderTimeEnd()));
        }

        if (CollUtil.isNotEmpty(queryReq.getFactoryDirectList()) && queryReq.getFactoryDirectList().size() == 1) {
            if (queryReq.getFactoryDirectList().contains(NumberConstants.ZERO)) {
                queryReq.setIsFactoryDirect(Boolean.FALSE);
            } else if (queryReq.getFactoryDirectList().contains(NumberConstants.ONE)) {
                queryReq.setIsFactoryDirect(Boolean.TRUE);
            }
        }
        queryReq.setHasNullSourceOrderType(false);
        List<Integer> orderTypes = queryReq.getSourceOrderTypes();
        if (orderTypes != null && !orderTypes.isEmpty()) {
            // 判断是否包含-1，给新增字段赋值
            if (orderTypes.contains(-1)) {
                queryReq.setHasNullSourceOrderType(true);
                orderTypes.removeIf(x -> x == -1);
            }
            queryReq.setSourceOrderTypes(orderTypes);
        }

        RecordTimeUtil.stop();
        RecordTimeUtil.start("分页查询");

        queryReq.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
        Page<WmsDeclarationDocumentsPageVo> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        Page<WmsDeclarationDocumentsPageVo> documentsPage;
        if (CollUtil.isEmpty(queryReq.getOrderIdList())) {
            documentsPage = baseMapper.getDocumentsPage(queryReq, page);
        } else {
            documentsPage = baseMapper.getDocumentsPage(page, queryReq);
        }
        List<WmsDeclarationDocumentsPageVo> records = documentsPage.getRecords();
        RecordTimeUtil.stop();
        RecordTimeUtil.start("子单查询");
        if (CollUtil.isNotEmpty(records)) {
            List<Long> parentIds = records.stream()
                    .filter(item -> BizOrderRelateTypeEnum.MERGE.getValue().equals(item.getInvoiceType()))
                    .map(WmsDeclarationDocumentsPageVo::getDocumentId).toList();
            if (CollUtil.isNotEmpty(parentIds)) {
                List<WmsDeclarationDocumentsPageVo> children = baseMapper.getDocumentsPageByParentIds(parentIds);
                Map<Long, List<WmsDeclarationDocumentsPageVo>> childrenMap = children.stream().collect(Collectors.groupingBy(WmsDeclarationDocumentsPageVo::getParentId));
                records.forEach(r -> r.setChildren(childrenMap.getOrDefault(r.getDocumentId(), new ArrayList<>())));
            }
            records.forEach(r -> {
                if (CommonConstants.SYSTEM_BY.equals(r.getCreateBy())) {
                    r.setCreateName(StringUtils.EMPTY);
                }
            });
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.printAndClear();
        return BaseResult.ofSuccess(documentsPage);
    }

    public BaseResult<List<WmsDeclarationDocumentsProduct>> getProducts(Long documentId) {
        // 查询当前保管合同的产品是否合并
        WmsDeclarationDocumentsBase documentsBase = baseMapper.selectById(documentId);
        if (ObjectUtil.isNull(documentsBase)) {
            return BaseResult.ofFail(WmsErrorCode.CUSTOMS_DOCUMENT_NOT_EXIST);
        }
        Boolean productMergedStatus = documentsBase.getProductMergedStatus();
        return BaseResult.ofSuccess(documentsProductService.getProductsByDocumentIds(Collections.singletonList(documentId), productMergedStatus));
    }


    public BaseResult<Page<SysUser>> prepared(WmsDeclarationContractBaseQueryReq reqVo) {
        Page<SysUser> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (ObjectUtil.isNotNull(reqVo.getOrderTimeEnd())) {
            reqVo.setOrderTimeEnd(DateUtil.endOfDay(reqVo.getOrderTimeEnd()));
        }
        // 查询对应的制单人
        Page<SysUser> users = baseMapper.prepared(reqVo, SecurityUtil.getUser().getOrgId(), page);
        if (!users.getRecords().isEmpty()) {
            users.getRecords().forEach(downListVo -> {
                if (Objects.equals(downListVo.getUserId(), CommonConstants.SYSTEM_BY)) {
                    downListVo.setRealName(StringUtils.EMPTY);
                } else {
                    SysUser createUser = sysUserQueryService.getById(downListVo.getUserId());
                    if (createUser != null) {
                        downListVo.setRealName(createUser.getRealName());
                    }
                }
            });
        }
        return BaseResult.ofSuccess(users);
    }

    /**
     * 跟单员列表
     *
     * @param queryReq 查询参数
     * @return 跟单员列表
     */
    public BaseResult<Page<SysUser>> follower(WmsDeclarationContractPageQueryReq queryReq) {
        Page<SysUser> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        if (ObjectUtil.isNotNull(queryReq.getOrderTimeEnd())) {
            queryReq.setOrderTimeEnd(DateUtil.endOfDay(queryReq.getOrderTimeEnd()));
        }
        Page<SysUser> users = baseMapper.follower(queryReq, SecurityUtil.getUser().getOrgId(), page);
        Locale locale = UserLocaleContextHolder.getLocale();
        users.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), NumberConstants.LONG_ZERO)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(users);
    }

    public BaseResult<WmsDeclarationDocumentsDetailResp> detail(Long documentId) {
        WmsDeclarationDocumentsBase documentsBase = baseMapper.selectById(documentId);
        // 单据属于其它组织时按不存在处理，避免用其它组织的单号探出存在性
        if (ObjectUtil.isNull(documentsBase)
                || !Objects.equals(documentsBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(WmsErrorCode.CUSTOMS_DOCUMENT_NOT_EXIST);
        }
        WmsDeclarationDocumentsDetailResp detail = new WmsDeclarationDocumentsDetailResp();

        // 获取关联销售订单信息
        List<WmsDeclarationDocumentsSaleRel> saleRelList = documentsSaleRelService.getSaleRelOrderByDocumentId(documentId);
        Set<Long> saleIds = saleRelList.stream().map(WmsDeclarationDocumentsSaleRel::getSaleOrderId).collect(Collectors.toSet());
        if (ObjectUtil.isNull(documentsBase.getSelectedSaleOrderId()) && saleIds.size() == 1) {
            Long selectedSaleOrderId = saleIds.iterator().next();
            documentsBase.setSelectedSaleOrderId(selectedSaleOrderId);
            documentsBase.setSelectedSaleType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        }
        if (Objects.nonNull(documentsBase.getCurrencyId())) {
            MBaseData data = baseDataService.selectOneById(documentsBase.getCurrencyId());
            documentsBase.setCurrencySymbol(Objects.nonNull(data) ? data.getCurrencySymbol() : "");
        }
        if (Objects.nonNull(documentsBase.getFollowerId())) {
            SysUser user = sysUserService.getById(documentsBase.getFollowerId());
            documentsBase.setFollowerName(Objects.nonNull(user) ? user.getRealName() : StringUtils.EMPTY);
        }
        if (CommonConstants.SYSTEM_BY.equals(documentsBase.getCreateBy())) {
            documentsBase.setCreateName(StringUtils.EMPTY);
        }
        detail.setBase(documentsBase);

        // 查询产品信息
        List<WmsDeclarationDocumentsProduct> allProducts = documentsProductService.getProductsByDocumentIds(Collections.singletonList(documentId), null);
        // 填充产品海关编码
        Map<Long, String> pdMap = allProducts.stream()
                .filter(Objects::nonNull)
                .filter(p -> p.getPdId() != null)
                .collect(Collectors.toMap(WmsDeclarationDocumentsProduct::getPdId,
                        WmsDeclarationDocumentsProduct::getPdCnName,
                        (oldValue, newValue) -> oldValue));
        List<Long> pdIds = allProducts.stream().map(WmsDeclarationDocumentsProduct::getPdId).filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isNotEmpty(pdIds)) {
            List<PdInfoDetail> pdInfoDetails = pdInfoDetailService.getBaseMapper().selectByIds(pdIds);
            Map<Long, PdInfoDetail> pdDatailMap = pdInfoDetails.stream().collect(Collectors.toMap(PdInfoDetail::getPdId, p -> p));
            for (WmsDeclarationDocumentsProduct product : allProducts) {
                PdInfoDetail pdInfoDetail = pdDatailMap.get(product.getPdId());
                if (ObjectUtil.isNotNull(pdInfoDetail) &&
                        ObjectUtil.equals(pdInfoDetail.getCustomsCode(), product.getCustomsCode())
                        && ObjectUtil.equals(pdInfoDetail.getCustomsCnName(), product.getCustomsCnName())) {
                    Integer i = sysHsCodeService.selectUsefulByCodeAndName(product.getCustomsCode(), product.getCustomsCnName());
                    if (NormalDeleteEnum.DELETED.getKey().equals(i)) {
                        product.setCustomsCode(product.getCustomsCode() + " [过期]");
                    }
                }
            }
        }
        // 代码需要优化（详情不需要返回如此多的数据）
        Map<Boolean, List<WmsDeclarationDocumentsProduct>> collect = allProducts.stream().collect(Collectors.groupingBy(WmsDeclarationDocumentsProduct::getProductMergedStatus));
        List<WmsDeclarationDocumentsProduct> unMergedProducts = collect.get(Boolean.FALSE);
        if (CollUtil.isNotEmpty(unMergedProducts)) {
            detail.setProducts(unMergedProducts.stream().map(product -> {
                WmsDeclarationOrderGenerateVo pr = new WmsDeclarationOrderGenerateVo();
                BeanUtils.copyProperties(product, pr);
                return pr;
            }).collect(Collectors.toList()));
        }
        List<WmsDeclarationDocumentsProduct> mergedProducts = collect.get(Boolean.TRUE);
        if (CollUtil.isNotEmpty(mergedProducts)) {
            detail.setMergedProducts(mergedProducts.stream().map(product -> {
                WmsDeclarationOrderGenerateVo pr = new WmsDeclarationOrderGenerateVo();
                BeanUtils.copyProperties(product, pr);
                return pr;
            }).collect(Collectors.toList()));
        } else {
            detail.setMergedProducts(new ArrayList<>());
        }

        List<BizCost> costs = costService.getCostListByBillId(documentId);
        detail.setCosts(costs);

        WmsDeclarationDocumentsTrade trade = documentsTradeService.getTradeByDocumentId(documentId);
        WmsDeclarationDocumentsTradeResp tradeResp = new WmsDeclarationDocumentsTradeResp();
        if (ObjectUtil.isNull(trade)) {
            tradeResp.setDocumentId(documentId);
            tradeResp.setId(IdWorker.getId());
        } else {
            BeanUtils.copyProperties(trade, tradeResp);
        }
        detail.setTrade(tradeResp);

        WmsDeclarationDocumentsElements elements = documentsElementsService.getElementsByDocumentId(documentId);
        if (ObjectUtil.isNull(elements)) {
            elements = new WmsDeclarationDocumentsElements();
            elements.setDocumentId(documentId);
            elements.setId(IdWorker.getId());
        }
        detail.setElements(elements);

        // 单证要素信息
        if (Boolean.TRUE.equals(documentsBase.getProductMergedStatus())) {
            if (CollUtil.isNotEmpty(mergedProducts)) {
                List<Long> mergedPdIds = mergedProducts.stream().map(WmsDeclarationDocumentsProduct::getPdId).toList();
                List<WmsDeclarationDocumentPdSettingInfo> pdSettings = documentsElementsSettingService.buildDetailElementsResultByPdIds(mergedPdIds, pdMap);
                detail.setSettings(pdSettings);
            }
        } else {
            if (CollUtil.isNotEmpty(unMergedProducts)) {
                List<Long> unMergedPdIds = unMergedProducts.stream().map(WmsDeclarationDocumentsProduct::getPdId).toList();
                List<WmsDeclarationDocumentPdSettingInfo> pdSettings = documentsElementsSettingService.buildDetailElementsResultByPdIds(unMergedPdIds, pdMap);
                detail.setSettings(pdSettings);
            }
        }

        //包裹组信息
        List<WmsDeclarationDocumentUpdateParcelGroup> parcelGroups = documentsParcelGroupService.findParcelGroupsByDocumentIds(Collections.singletonList(documentId));
        detail.setParcelGroups(parcelGroups.stream().filter(item -> ObjectUtil.equals(item.getProductMergedStatus(), Boolean.FALSE)).toList());
        detail.setMergedParcelGroups(parcelGroups.stream().filter(item -> ObjectUtil.equals(item.getProductMergedStatus(), Boolean.TRUE)).toList());

        //设置唛头信息
        List<BizFileResp> markFiles = fileRelatedSearchService.getFullFileByObjId(documentsBase.getSelectedSaleOrderId());
        BizExportMarkVo markVo = exportOrderBaseService.getMarkByOrderId(documentsBase.getSelectedSaleOrderId(), markFiles);
        detail.setMark(markVo);

        // 附件信息
        List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjId(documentId);
        detail.setFiles(files);

        return BaseResult.ofSuccess(detail);
    }

    public BaseResult<List<WmsPackingMarkVo>> marks(Long documentId) {
        WmsDeclarationDocumentsBase documentsBase = baseMapper.selectById(documentId);
        List<WmsPackingMarkVo> marks = new ArrayList<>();
        if (ObjectUtil.isNotNull(documentsBase)) {
            // 获取关联销售订单信息
            List<WmsDeclarationDocumentsSaleRel> saleRelList = documentsSaleRelService.getSaleRelOrderByDocumentId(documentId);
            if (CollUtil.isNotEmpty(saleRelList)) {
                List<Long> longSaleIdList = saleRelList.stream().map(WmsDeclarationDocumentsSaleRel::getSaleOrderId).toList();
                List<BizExportOrderTrade> orderTrades = exportOrderTradeService.getTradeByExportOrdIdList(longSaleIdList);
                Map<Long, BizExportOrderTrade> orderTradeMap = orderTrades.stream().collect(Collectors.toMap(BizExportOrderTrade::getExportOdId, Function.identity()));

                if (CollUtil.isNotEmpty(longSaleIdList)) {
                    for (Long saleId : longSaleIdList) {
                        BizExportOrderBase exportOrderBase = exportOrderBaseService.checkAndGetOrder(saleId);
                        List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjId(saleId);
                        BizExportMarkVo mark = exportOrderBaseService.getMarkByOrderId(saleId, files);
                        WmsPackingMarkVo wmsPackingMarkVo = new WmsPackingMarkVo();
                        BeanUtil.copyProperties(mark, wmsPackingMarkVo);
                        wmsPackingMarkVo.setSaleOrderId(mark.getExportOdId());
                        wmsPackingMarkVo.setSaleOrderCode(exportOrderBase.getCode());
                        wmsPackingMarkVo.setSaleOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                        BizExportOrderTrade orderTrade = orderTradeMap.get(saleId);
                        if (ObjectUtil.isNotNull(orderTrade)) {
                            wmsPackingMarkVo.setClauseId(orderTrade.getClauseId());
                            wmsPackingMarkVo.setClauseName(orderTrade.getClauseName());
                            wmsPackingMarkVo.setTradeTerm(orderTrade.getTradeTerm());
                        }
                        marks.add(wmsPackingMarkVo);
                    }
                }
            } else {
                // 此处只会在 初始化状态来选单，不需要考虑产品合并后的场景
                List<WmsDeclarationDocumentsProduct> documentsProductList = documentsProductService.getProductsByDocumentIds(Collections.singletonList(documentId), Boolean.FALSE);
                Map<Long, String> saleOrderInfo = documentsProductList.stream()
                        .filter(item ->
                                ObjectUtil.isNotNull(item.getSourceSalesOrderId()) && ObjectUtil.isNotNull(item.getSourceSalesOrderCode()))
                        .collect(Collectors.toMap(WmsDeclarationDocumentsProduct::getSourceSalesOrderId,
                                WmsDeclarationDocumentsProduct::getSourceSalesOrderCode, (oldValue, newValue) -> newValue));
                if (CollUtil.isEmpty(saleOrderInfo)) {
                    return BaseResult.ofSuccess();
                }
                Set<Long> longs = saleOrderInfo.keySet();
                List<BizExportOrderTrade> orderTrades = exportOrderTradeService.getTradeByExportOrdIdList(new ArrayList<>(longs));
                Map<Long, BizExportOrderTrade> orderTradeMap = orderTrades.stream().collect(Collectors.toMap(BizExportOrderTrade::getExportOdId, Function.identity()));

                for (Map.Entry<Long, String> longIntegerEntry : saleOrderInfo.entrySet()) {
                    List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjId(longIntegerEntry.getKey());
                    BizExportMarkVo mark = exportOrderBaseService.getMarkByOrderId(longIntegerEntry.getKey(), files);
                    WmsPackingMarkVo wmsPackingMarkVo = new WmsPackingMarkVo();
                    BeanUtil.copyProperties(mark, wmsPackingMarkVo);
                    wmsPackingMarkVo.setSaleOrderId(mark.getExportOdId());
                    wmsPackingMarkVo.setSaleOrderCode(saleOrderInfo.get(mark.getExportOdId()));
                    wmsPackingMarkVo.setSaleOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                    BizExportOrderTrade orderTrade = orderTradeMap.get(longIntegerEntry.getKey());
                    if (ObjectUtil.isNotNull(orderTrade)) {
                        wmsPackingMarkVo.setClauseId(orderTrade.getClauseId());
                        wmsPackingMarkVo.setClauseName(orderTrade.getClauseName());
                        wmsPackingMarkVo.setTradeTerm(orderTrade.getTradeTerm());
                    }
                    marks.add(wmsPackingMarkVo);
                }
            }
        }
        return BaseResult.ofSuccess(marks);
    }

    public BaseResult<WmsDeclarationDocumentsDetailResp> getPrintDetail(Long documentId) {
        BaseResult<WmsDeclarationDocumentsDetailResp> documentsBase = this.detail(documentId);
        if (ObjectUtil.isNull(documentsBase) || ObjectUtil.isNull(documentsBase.getData())) {
            return BaseResult.ofFail(WmsErrorCode.CUSTOMS_DOCUMENT_NOT_EXIST);
        }
        WmsDeclarationDocumentsDetailResp detail = documentsBase.getData();
        WmsDeclarationDocumentsTradeResp trade = detail.getTrade();
        WmsDeclarationDocumentsBase base = detail.getBase();
        StringBuilder pdNumStr = new StringBuilder();
        StringBuilder pdOriginPlaceStr = new StringBuilder();
        AtomicBoolean isFirstPdNum = new AtomicBoolean(true);
        AtomicBoolean isFirstPdOriginPlace = new AtomicBoolean(true);
        addCount(detail, trade, base, pdNumStr, pdOriginPlaceStr, isFirstPdNum, isFirstPdOriginPlace);
        List<WmsOrderTrace> wmsOrderTraces = orderTraceService.queryTrace(
                WmsOrderTraceDirectionEnum.FORWARD.getValue(),
                CollUtil.newArrayList(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue()),
                documentId);
        if (CollUtil.isNotEmpty(wmsOrderTraces)) {
            detail.setInvoiceId(wmsOrderTraces.get(0).getOrderId());
        }
        if (ObjectUtil.isNotNull(base)) {
            detail.setPrintCustomerId(base.getCustomerId());
            detail.setPrintOrgId(base.getOrgId());
            detail.setFormId(documentId);
            // 查询销售订单的客户订单号
            // 获取关联销售订单信息
            List<WmsDeclarationDocumentsSaleRel> saleRelList = documentsSaleRelService.getSaleRelOrderByDocumentId(documentId);
            if (CollUtil.isNotEmpty(saleRelList)) {
                Set<Long> saleIdsList = saleRelList.stream().map(WmsDeclarationDocumentsSaleRel::getSaleOrderId).collect(Collectors.toSet());
                List<BizExportOrderBase> exportOrderBases = exportOrderBaseService.listByIds(saleIdsList);
                if (CollUtil.isNotEmpty(exportOrderBases)) {
                    String customerOrderNumberStr = exportOrderBases.stream()
                            .map(BizExportOrderBase::getCustomerOrderNumber)
                            .filter(CharSequenceUtil::isNotBlank)
                            .distinct()
                            .collect(Collectors.joining(StrPool.COMMA));
                    base.setCustomerOrderNumber(CharSequenceUtil.emptyToNull(customerOrderNumberStr));
                }
            }
        }
        return BaseResult.ofSuccess(detail);
    }

    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsDeclarationDocumentsBase.class, ids = "#updateVo.base.documentId", statusColumn = "document_status")
    public BaseResult<Object> updateDocuments(WmsDeclarationDocumentUpdateVo updateVo, Boolean isSubmit) {

        //修改基础信息
        WmsDeclarationDocumentsBaseUpdateVo baseUpdate = updateVo.getBase();
        WmsDeclarationDocumentsBase documentsBase = baseMapper.selectById(baseUpdate.getDocumentId());
        if (ObjectUtil.isNull(documentsBase)) {
            return BaseResult.ofFail(WmsErrorCode.CUSTOMS_DOCUMENT_NOT_EXIST);
        }
        if (Objects.nonNull(baseUpdate.getFollowerId())) {
            SysUser user = sysUserService.getById(baseUpdate.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }
        documentsBase.setFollowerId(baseUpdate.getFollowerId());
        documentsBase.setCurrencyId(baseUpdate.getCurrencyId());
        documentsBase.setCurrencyName(baseUpdate.getCurrencyName());
        documentsBase.setCustomerAddress(baseUpdate.getCustomerAddress());
        documentsBase.setRemark(baseUpdate.getRemark());
        documentsBase.setTotalProductAmount(baseUpdate.getTotalProductAmount());
        documentsBase.setTotalExpensesAmount(baseUpdate.getTotalExpensesAmount());
        if (documentsBase.getCreateBy().equals(CommonConstants.SYSTEM_BY)) {
            documentsBase.setCreateBy(SecurityUtil.getUser().getUserId());
            documentsBase.setCreateName(SecurityUtil.getUser().getRealName());
        }
        if (ObjectUtil.isNull(documentsBase.getSelectedSaleOrderId())) {
            documentsBase.setSelectedSaleOrderId(baseUpdate.getSelectedSaleOrderId());
            documentsBase.setSelectedSaleType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        }
        documentsBase.setCreateBy(baseUpdate.getCreateBy());
        documentsBase.setCreateName(baseUpdate.getCreateName());
        documentsBase.setUpdateBy(SecurityUtil.getUser().getUserId());
        documentsBase.setUpdateTime(new Date());
        documentsBase.setProductMergedStatus(baseUpdate.getProductMergedStatus());
        if (Boolean.TRUE.equals(isSubmit)) {
            documentsBase.setDocumentStatus(BizOrderStatusEnum.COMPLETED.getValue());
            if (BizOrderRelateTypeEnum.MERGE.getValue().equals(documentsBase.getInvoiceType())) {
                update(new LambdaUpdateWrapper<WmsDeclarationDocumentsBase>()
                        .set(WmsDeclarationDocumentsBase::getDocumentStatus, BizOrderStatusEnum.COMPLETED.getValue())
                        .eq(WmsDeclarationDocumentsBase::getParentId, documentsBase.getDocumentId()));
            }
        }

        // 修改产品信息，并完善总金额
        BigDecimal totalOrderAmount = BigDecimal.ZERO;
        // 此处需要判断产品是否被修改过？
        totalOrderAmount = updateProduct(updateVo, documentsBase, totalOrderAmount);

        // 修改费用信息，并完善总金额
        BizCostManageVo orderCosts = updateVo.getOrderCosts();
        orderCosts.setBillId(documentsBase.getDocumentId());
        orderCosts.setBillType(BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue());
        costService.costManage(orderCosts);
        List<@Valid BizCost> addCosts = orderCosts.getAddCosts();
        if (CollUtil.isNotEmpty(addCosts)) {
            BigDecimal addCostAmount = addCosts.stream().map(BizCost::getCostAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            totalOrderAmount = totalOrderAmount.add(addCostAmount);
        }
        List<@Valid BizCost> editCosts = orderCosts.getEditCosts();
        if (CollUtil.isNotEmpty(editCosts)) {
            BigDecimal editCostAmount = editCosts.stream().map(BizCost::getCostAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            totalOrderAmount = totalOrderAmount.add(editCostAmount);
        }

        documentsBase.setTotalOrderAmount(totalOrderAmount);
        baseMapper.updateById(documentsBase);

        //修改交易信息
        WmsDeclarationDocumentsTrade trade = updateVo.getTrade();
        documentsTradeService.updateById(trade);

        //修改报关要素
        WmsDeclarationDocumentsElements elements = updateVo.getElements();
        documentsElementsService.updateById(elements);

        //修改相关产品包裹信息表
        resetParcelGroupAndRelations(updateVo, documentsBase);

        //修改产品的申报信息
        updateDocumentsElementsSetting(updateVo);

        //修改附件信息
        BizFileReq fileReq = updateVo.getFileReq();
        sysFileService.updateFileRelated(fileReq, documentsBase.getDocumentId());

        // 修改对应的出库单报关状态（仅自动生成的单据需要去修改）
        if (Boolean.TRUE.equals(isSubmit)) {
            List<WmsDeclarationDocumentsBase> children = baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                    .eq(WmsDeclarationDocumentsBase::getParentId, documentsBase.getDocumentId()));
            if (CollUtil.isNotEmpty(children)) {
                List<Long> sourceOrderIds = children.stream()
                        .filter(item -> BizOrderSourceEnum.GENERATE.getValue().equals(item.getSource()))
                        .map(WmsDeclarationDocumentsBase::getSourceOrderId).toList();
                outboundDeliveryBaseService.updateOutboundDeliveryDocumentStatus(sourceOrderIds, BizOrderStatusEnum.COMPLETED.getValue());
            } else {
                if (BizOrderSourceEnum.GENERATE.getValue().equals(documentsBase.getSource())) {
                    outboundDeliveryBaseService.updateOutboundDeliveryDocumentStatus(Collections.singletonList(documentsBase.getSourceOrderId()), BizOrderStatusEnum.COMPLETED.getValue());
                }
            }
        }
        return BaseResult.ofSuccess();
    }

    private BigDecimal updateProduct(WmsDeclarationDocumentUpdateVo updateVo, WmsDeclarationDocumentsBase documentsBase, BigDecimal totalOrderAmount) {
        if (Boolean.TRUE.equals(documentsBase.getProductMergedStatus())) {
            // 清除历史合并产品信息
            documentsProductService.delMergeProducts(documentsBase.getDocumentId());

            List<WmsDeclarationDocumentsProduct> mergedProducts = updateVo.getMergedProducts();
            if (CollUtil.isNotEmpty(mergedProducts)) {
                for (WmsDeclarationDocumentsProduct mergedProduct : mergedProducts) {
                    mergedProduct.setProductMergedStatus(Boolean.TRUE);
                    totalOrderAmount = totalOrderAmount.add(mergedProduct.getOrderAmount());
                }
                documentsProductService.saveOrUpdateBatch(mergedProducts);
            }
        } else {
            if (BizOrderSourceEnum.GENERATE.getValue().equals(documentsBase.getSource())) {
                // 更新现有产品
                List<WmsDeclarationDocumentsProduct> productsUpdate = updateVo.getProducts();
                List<WmsDeclarationDocumentsProduct> list = new ArrayList<>(productsUpdate.size());
                for (WmsDeclarationDocumentsProduct productUpdateVo : productsUpdate) {
                    WmsDeclarationDocumentsProduct product = new WmsDeclarationDocumentsProduct();
                    BeanUtil.copyProperties(productUpdateVo, product);
                    totalOrderAmount = totalOrderAmount.add(product.getOrderAmount());
                    list.add(product);
                }
                documentsProductService.updateBatchById(list);
                // 清除合并产品信息
                documentsProductService.delMergeProducts(documentsBase.getDocumentId());
            } else {
                // 全量替换：删除所有产品信息，重新保存
                // 删除历史产品信息
                documentsProductService.delOldProducts(documentsBase.getDocumentId());
                // 重新新增新的产品信息
                List<WmsDeclarationDocumentsProduct> productsUpdate = updateVo.getProducts();
                List<WmsDeclarationDocumentsProduct> list = new ArrayList<>(productsUpdate.size());
                for (WmsDeclarationDocumentsProduct productUpdateVo : productsUpdate) {
                    WmsDeclarationDocumentsProduct product = new WmsDeclarationDocumentsProduct();
                    BeanUtil.copyProperties(productUpdateVo, product);
                    product.setDocumentId(documentsBase.getDocumentId());
                    totalOrderAmount = totalOrderAmount.add(product.getOrderAmount());
                    list.add(product);
                }
                documentsProductService.saveBatch(list);
            }
        }
        return totalOrderAmount;
    }

    private void updateDocumentsElementsSetting(WmsDeclarationDocumentUpdateVo updateVo) {
        List<WmsDeclarationDocumentPdSettingInfo> pdSettings = updateVo.getSettings();
        if (CollUtil.isNotEmpty(pdSettings)) {
            List<Long> deletePdIds = pdSettings.stream().map(WmsDeclarationDocumentPdSettingInfo::getPdId).distinct().toList();
            documentsElementsSettingService.getBaseMapper().delete(
                    new LambdaQueryWrapper<WmsDeclarationDocumentsElementsSetting>()
                            .in(WmsDeclarationDocumentsElementsSetting::getPdId, deletePdIds));

            List<WmsDeclarationDocumentsElementsSetting> elementsSettingEntities = pdSettings.stream()
                    .filter(pdSetting -> !pdSetting.getSettingInfos().isEmpty())
                    .flatMap(pdSetting -> pdSetting.getSettingInfos().stream()
                            .map(settingInfo -> {
                                WmsDeclarationDocumentsElementsSetting elementsSetting = new WmsDeclarationDocumentsElementsSetting();
                                elementsSetting.setPdId(pdSetting.getPdId());
                                elementsSetting.setSettingName(settingInfo.getSettingName());
                                elementsSetting.setSettingDesc(settingInfo.getSettingDesc());
                                elementsSetting.setSort(settingInfo.getSort());
                                return elementsSetting;
                            })).toList();

            if (CollUtil.isNotEmpty(elementsSettingEntities)) {
                documentsElementsSettingService.saveBatch(elementsSettingEntities);
            }
        }
    }

    private void resetParcelGroupAndRelations(WmsDeclarationDocumentUpdateVo updateVo, WmsDeclarationDocumentsBase documentsBase) {
        if (Boolean.FALSE.equals(documentsBase.getProductMergedStatus())) {
            // 修改产品包裹信息表
            documentsParcelGroupService.resetParcelGroupAndRelations(documentsBase.getDocumentId(), updateVo.getParcelGroups(), documentsBase.getProductMergedStatus());
        } else {
            // 修改合并产品包裹信息表
            List<WmsDeclarationDocumentUpdateParcelGroup> mergedParcelGroups = updateVo.getMergedParcelGroups();
            if (CollUtil.isNotEmpty(mergedParcelGroups)) {
                for (WmsDeclarationDocumentUpdateParcelGroup mergedParcelGroup : mergedParcelGroups) {
                    mergedParcelGroup.setProductMergedStatus(Boolean.TRUE);
                }
            }
            documentsParcelGroupService.resetParcelGroupAndRelations(documentsBase.getDocumentId(), mergedParcelGroups, documentsBase.getProductMergedStatus());
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submitDocuments(WmsDeclarationDocumentUpdateVo updateVo) {
        return this.updateDocuments(updateVo, Boolean.TRUE);
    }

    //修改报关合同打印状态及打印次数
    public void submitPrintTimes(WmsDeclarationDocumentsBase base) {
        if (ObjectUtil.isNull(base) || ObjectUtil.isNull(base.getDocumentId())) {
            return;
        }
        WmsDeclarationDocumentsBase contractBase = baseMapper.selectById(base.getDocumentId());
        Integer printTimes = contractBase.getPrintTimes();
        contractBase.setPrintStatus(NumberConstants.ONE);
        contractBase.setPrintTimes(printTimes == null ? NumberConstants.ONE : printTimes + NumberConstants.ONE);
        baseMapper.updateById(contractBase);
    }

    //计算金额
    public WmsDeclarationDocumentsDetailResp.BaseFieldInfo addCount(WmsDeclarationDocumentsDetailResp detail,
                                                                    WmsDeclarationDocumentsTradeResp trade,
                                                                    WmsDeclarationDocumentsBase base,
                                                                    StringBuilder pdNumStr,
                                                                    StringBuilder pdOriginPlaceStr, AtomicBoolean isFirstPdNum,
                                                                    AtomicBoolean isFirstPdOriginPlace) {
        List<WmsDeclarationDocumentUpdateParcelGroup> parcelGroups;
        if (Boolean.FALSE.equals(base.getProductMergedStatus())) {
            parcelGroups = detail.getParcelGroups();
        } else {
            parcelGroups = detail.getMergedParcelGroups();
        }
        // 查询对应的产品信息
        List<WmsDeclarationDocumentUpdateParcelGroupRelation> allRelations = parcelGroups.stream()
                .flatMap(group -> group.getRelations().stream()) // 将每个group的relations流扁平化处理
                .collect(Collectors.toList());

        Map<Long, PdInfoSpu> pdMap = new HashMap<>();
        List<Long> pdIds = allRelations.stream().map(WmsDeclarationDocumentUpdateParcelGroupRelation::getPdId).toList();
        if (CollUtil.isNotEmpty(pdIds)) {
            List<PdInfoSpu> productList = pdInfoSpuService.getProductListByPdIds(pdIds);
            if (CollUtil.isNotEmpty(productList)) {
                pdMap.putAll(productList.stream().collect(Collectors.toMap(PdInfoSpu::getPdId, Function.identity())));
            }
        }
        // 将包裹转换为打印需要的格式
        List<WmsBoxingOrderDetailRespGroupBack> parcels = buildPrintParcels(detail, parcelGroups, pdMap);
        //报关单证产品信息总金额
        WmsDeclarationDocumentsDetailResp.BaseFieldInfo baseFieldInfo = new WmsDeclarationDocumentsDetailResp.BaseFieldInfo();

        // 产品处理
        List<WmsDeclarationOrderGenerateVo> products = buildProducts(detail, trade, base, pdNumStr, pdOriginPlaceStr, isFirstPdNum, isFirstPdOriginPlace, baseFieldInfo);

        SysOrganization organization = organizationService.getById(base.getOrgId());
        baseFieldInfo.setEntrustingParty(null != organization ? organization.getOrgName() : null);
        baseFieldInfo.setProductNumStr(pdNumStr.toString());
        baseFieldInfo.setOriginPlace(pdOriginPlaceStr.toString());
        String pdNameStr = products.stream().map(WmsDeclarationDocumentsProduct::getPdCnName)
                .collect(Collectors.joining("/"));
        baseFieldInfo.setProductStr(pdNameStr);
        String customsCodeStr = products.stream().map(WmsDeclarationDocumentsProduct::getCustomsCode)
                .filter(StrUtil::isNotEmpty).collect(Collectors.joining("/"));
        baseFieldInfo.setHsCode(customsCodeStr);

        // 贸易术语
        baseFieldInfo.setTradeTermName(ObjectUtil.isNull(trade) || ObjectUtil.isNull(trade.getTradeTerm()) ? null : BizTradeTermNameEnum.getDescByValue(trade.getTradeTerm()));
        //贸易方式 0:一般贸易 1:来料加工 2:进料加工 3:其他贸易
        baseFieldInfo.setFormCommerce(ObjectUtil.isNull(trade) || ObjectUtil.isNull(trade.getFormCommerce()) ? null : BizTradeFormCommerceNameEnum.getDescByValue(trade.getFormCommerce()));

        if (ObjectUtil.isNotNull(baseFieldInfo) || CollectionUtils.isNotEmpty(parcels)) {
            List<Long> usedParcels = new ArrayList<>();
            for (WmsDeclarationDocumentsParcelGroupBack parcel : parcels) {
                parcel.setLength(Objects.nonNull(parcel.getLength()) ? parcel.getLength().
                        setScale(NumberConstants.TWO, RoundingMode.HALF_UP) : null);
                parcel.setWidth(Objects.nonNull(parcel.getWidth()) ? parcel.getWidth().
                        setScale(NumberConstants.TWO, RoundingMode.HALF_UP) : null);
                parcel.setHeight(Objects.nonNull(parcel.getHeight()) ? parcel.getHeight().
                        setScale(NumberConstants.TWO, RoundingMode.HALF_UP) : null);
                parcel.setActualParcelGroupCopyNum(parcel.getParcelGroupCopyNum());
                if (usedParcels.contains(parcel.getParcelGroupId())) {
                    parcel.setGrossWeight(BigDecimal.ZERO);
                    parcel.setNetWeight(BigDecimal.ZERO);
                    parcel.setLength(BigDecimal.ZERO);
                    parcel.setWidth(BigDecimal.ZERO);
                    parcel.setHeight(BigDecimal.ZERO);
                    parcel.setParcelGroupCopyNum(0);
                    parcel.setVolume(null);
                }
                usedParcels.add(parcel.getParcelGroupId());
                //装箱单-数量合计
                baseFieldInfo.setPackingNumCount(AmountUtil.addSevenPlaces(baseFieldInfo.getPackingNumCount(),
                        ObjectUtil.isNotNull(parcel.getPackingNum()) ? parcel.getPackingNum() : BigDecimal.ZERO));
                //装箱单-净重总计
                baseFieldInfo.setPdNetWeightCount(AmountUtil.add(baseFieldInfo.getPdNetWeightCount(),
                        ObjectUtil.isNotNull(parcel.getPdNetWeight()) ? parcel.getPdNetWeight() : BigDecimal.ZERO));
                //装箱单-包装净重总计
                baseFieldInfo.setNetWeightAmount(AmountUtil.add(baseFieldInfo.getNetWeightAmount(),
                        ObjectUtil.isNotNull(parcel.getNetWeight()) ? parcel.getNetWeight() : BigDecimal.ZERO));
                //装箱单-毛重总计
                baseFieldInfo.setGrossWeightAmount(AmountUtil.add(baseFieldInfo.getGrossWeightAmount(),
                        ObjectUtil.isNotNull(parcel.getGrossWeight()) ? parcel.getGrossWeight() : BigDecimal.ZERO));
            }
            String packageTypeStr = parcels.stream().map(WmsDeclarationDocumentsParcelGroupBack::getParcelGroupUnitName)
                    .filter(StrUtil::isNotEmpty).collect(Collectors.joining("/"));
            baseFieldInfo.setPackageType(packageTypeStr);
        }


        if (ObjectUtil.isNotNull(base) && ObjectUtil.isNotNull(base.getSelectedSaleOrderId())) {
            BaseResult<BizExportOrderDetailVo> exportOrderDetail = exportOrderBaseService.getOrderById(base.getSelectedSaleOrderId());
            if (exportOrderDetail.isSuccess() && ObjectUtil.isNotNull(exportOrderDetail.getData())) {
                BizExportOrderDetailVo detailVo = exportOrderDetail.getData();
                //结算类型(中、英文)
                List<BizExportOrderCollectionPlan> collectionPlans = detailVo.getCollectionPlans();
                if (CollUtil.isNotEmpty(collectionPlans)) {
                    String collectionMethod = collectionPlans.stream().map(BizExportOrderCollectionPlan::getAbbreviation).collect(Collectors.joining(","));
                    baseFieldInfo.setSettlementMethodName(collectionMethod);

                    String settlementMethodEnNameStr = collectionPlans.stream().map(BizExportOrderCollectionPlan::getSettlementMethodEnName).collect(Collectors.joining(","));
                    baseFieldInfo.setSettlementMethodEnName(settlementMethodEnNameStr);
                }
                // 销售订单制单人
                detail.setPrintSaleUserId(ObjectUtil.isNotNull(detailVo.getBase()) ? detailVo.getBase().getCreateBy() : null);
                // 银行信息
                BizExportOrderFinance finance = detailVo.getFinance();
                baseFieldInfo.setBankAccount(ObjectUtil.isNotNull(finance) ? finance.getBankAccount() : null);
                baseFieldInfo.setBankName(ObjectUtil.isNotNull(finance) ? finance.getBankName() : null);
                baseFieldInfo.setBankAddress(ObjectUtil.isNotNull(finance) ? finance.getBankAddress() : null);
            }
        }

        //费用合计
        List<BizCost> costs = detail.getCosts();
        if (CollectionUtils.isNotEmpty(costs)) {
            for (BizCost cost : costs) {
                baseFieldInfo.setTotalCostAmount(AmountUtil.addSevenPlaces(baseFieldInfo.getTotalCostAmount(),
                        ObjectUtil.isNotNull(cost.getCostAmount()) ? cost.getCostAmount() : BigDecimal.ZERO));
            }
        }
        addEnData(trade, products, parcels);
        //唛头描述
        baseFieldInfo.setMarksDescription("N/M");
        detail.setBaseFieldInfo(baseFieldInfo);
        //合计金额-产品金额 + 费用金额
        baseFieldInfo.setTotalAlloyAmount(AmountUtil.setSevenDecimalPlaces(AmountUtil.addSevenPlaces(baseFieldInfo.getTotalAmount(),
                ObjectUtil.isNotNull(baseFieldInfo.getTotalCostAmount()) ? baseFieldInfo.getTotalCostAmount() : BigDecimal.ZERO)));
        return baseFieldInfo;
    }

    @NotNull
    private static List<WmsDeclarationOrderGenerateVo> buildProducts(WmsDeclarationDocumentsDetailResp detail,
                                                                     WmsDeclarationDocumentsTradeResp trade,
                                                                     WmsDeclarationDocumentsBase base,
                                                                     StringBuilder pdNumStr, StringBuilder pdOriginPlaceStr,
                                                                     AtomicBoolean isFirstPdNum, AtomicBoolean isFirstPdOriginPlace,
                                                                     WmsDeclarationDocumentsDetailResp.BaseFieldInfo baseFieldInfo) {
        List<WmsDeclarationOrderGenerateVo> printProducts;
        if (Boolean.FALSE.equals(base.getProductMergedStatus())) {
            printProducts = detail.getProducts();
        } else {
            printProducts = detail.getMergedProducts();
        }

        if (CollUtil.isEmpty(printProducts)) {
            List<WmsDeclarationOrderGenerateVo> empty = new ArrayList<>();
            detail.setProducts(empty);
            return empty;
        }

        // 获取
        BigDecimal avgFreight;
        BigDecimal freight = ObjectUtil.isNotNull(trade) ? trade.getFreight() : null;
        if (ObjectUtil.isNotNull(freight)) {
            BigDecimal bigDecimal = AmountUtil.divideSevenPlaces(freight, new BigDecimal(printProducts.size()));
            avgFreight = DecimalFormatUtil.settingAmountFormat(bigDecimal);
        } else {
            avgFreight = BigDecimal.ZERO;
        }

        List<WmsDeclarationOrderGenerateVo> products = printProducts.stream().map(product -> {
            WmsDeclarationOrderGenerateVo generate = new WmsDeclarationOrderGenerateVo();
            BeanUtils.copyProperties(product, generate);
            generate.setShareEquallyAmount(AmountUtil.add(product.getOrderAmount(), avgFreight));
            if (ObjectUtil.isNotNull(product.getOrderNum())) {
                if (!isFirstPdNum.get()) {
                    pdNumStr.append("/" + "\n");
                } else {
                    isFirstPdNum.set(false);
                }
                pdNumStr.append(product.getOrderNum().stripTrailingZeros().toPlainString());
                pdNumStr.append(product.getMeterUnitName());
            }
            if (ObjectUtil.isNotNull(product.getGoodsSource())) {
                if (!isFirstPdOriginPlace.get()) {
                    pdOriginPlaceStr.append("/" + "\n");
                } else {
                    isFirstPdOriginPlace.set(false);
                }
                pdOriginPlaceStr.append(product.getGoodsSource());
            }
            baseFieldInfo.setTotalAmount(AmountUtil.addSevenPlaces(baseFieldInfo.getTotalAmount(),
                    ObjectUtil.isNotNull(product.getOrderAmount()) ? product.getOrderAmount() : BigDecimal.ZERO));
            generate.setExemptionNature(ObjectUtil.isNotNull(detail.getElements()) ? detail.getElements().getExemptionNature() : null);
            generate.setDestinationCountry(ObjectUtil.isNotNull(trade) ? trade.getDestinationCountry() : null);
            return generate;
        }).toList();
        detail.setProducts(products);
        return products;
    }

    @NotNull
    private static List<WmsBoxingOrderDetailRespGroupBack> buildPrintParcels(WmsDeclarationDocumentsDetailResp detail,
                                                                             List<WmsDeclarationDocumentUpdateParcelGroup> parcelGroups,
                                                                             Map<Long, PdInfoSpu> pdMap) {
        List<WmsBoxingOrderDetailRespGroupBack> parcels = new ArrayList<>();
        for (WmsDeclarationDocumentUpdateParcelGroup parcel : parcelGroups) {
            List<WmsDeclarationDocumentUpdateParcelGroupRelation> relations = parcel.getRelations();
            for (WmsDeclarationDocumentUpdateParcelGroupRelation relation : relations) {
                WmsBoxingOrderDetailRespGroupBack groupBack = new WmsBoxingOrderDetailRespGroupBack();
                // 此处因为模板中包装信息下缺失对应的产品英文名称，而且打印中使用英文名称，此处做代码特殊处理
                groupBack.setId(IdWorker.getId());
                groupBack.setParcelGroupId(parcel.getParcelGroupId());
                if (pdMap.containsKey(relation.getPdId())) {
                    PdInfoSpu pdInfoSpu = pdMap.get(relation.getPdId());
                    groupBack.setPdCnName(pdInfoSpu.getPdEnName());
                }
                groupBack.setPackingNum(relation.getPackingNum());
                groupBack.setParcelGroupCopyNum(parcel.getParcelGroupCopyNum());
                groupBack.setPdNetWeight(ObjectUtil.isNull(relation.getPdNetWeight()) ? null : relation.getPdNetWeight());
                groupBack.setNetWeight(parcel.getNetWeight());
                groupBack.setGrossWeight(parcel.getGrossWeight());
                groupBack.setLength(parcel.getLength());
                groupBack.setHeight(parcel.getHeight());
                groupBack.setWidth(parcel.getWidth());
                groupBack.setVolume(parcel.getVolume());
                groupBack.setPackageModes(relation.getPackageModes());
                groupBack.setParcelGroupUnitName(parcel.getParcelGroupUnitName());
                if (ObjectUtil.isNotNull(relation.getPackageCount())) {
                    groupBack.setPackageCount(relation.getPackageCount().stripTrailingZeros());
                }
                if (ObjectUtil.isNotNull(relation.getTotalPackingNum())) {
                    groupBack.setTotalPackingNum(relation.getTotalPackingNum().stripTrailingZeros());

                }
                parcels.add(groupBack);
            }
        }
        detail.setParcels(parcels);
        return parcels;
    }

    public void addEnData(WmsDeclarationDocumentsTradeResp trade,
                          List<WmsDeclarationOrderGenerateVo> products, List<WmsBoxingOrderDetailRespGroupBack> parcels) {
        Set<String> unitSet = new HashSet<>(products.size() + parcels.size());
        unitSet.addAll(products.stream().map(WmsDeclarationOrderGenerateVo::getMeterUnitName).collect(Collectors.toSet()));
        unitSet.addAll(parcels.stream().map(WmsBoxingOrderDetailRespGroupBack::getParcelGroupUnitName).collect(Collectors.toSet()));
        Map<String, MMeteringUnit> unitMap = mMeteringUnitService.getUnitEnNameMap(unitSet);
        // 查询计量单位
        //Map<String, SysMeteringUnitPageVo> meterUnitMap = sysMeteringUnitService.getUnitMap();
        //运输方式名称英文
        if (ObjectUtil.isNotEmpty(trade.getTransportId())) {
            BaseResult<SysBaseDataPageVo> result = baseDataService.getBaseDataById(trade.getTransportId());
            if (result.isSuccess() && ObjectUtil.isNotNull(result.getData())) {
                trade.setTransportNameEn(result.getData().getEnName());
            }
        }
        //装运港口英文
        if (ObjectUtil.isNotEmpty(trade.getShipmentPortId())) {
            BaseResult<SysBaseDataPageVo> baseResult = baseDataService.getBaseDataById(trade.getShipmentPortId());
            if (baseResult.isSuccess() && ObjectUtil.isNotNull(baseResult.getData())) {
                trade.setShipmentPortEn(baseResult.getData().getEnName());
            }
        }
        //目的港口英文
        if (ObjectUtil.isNotEmpty(trade.getDestinationPortId())) {
            BaseResult<SysBaseDataPageVo> baseResult = baseDataService.getBaseDataById(trade.getDestinationPortId());
            if (baseResult.isSuccess() && ObjectUtil.isNotNull(baseResult.getData())) {
                trade.setDestinationPortEn(baseResult.getData().getEnName());
            }
        }
        // 目的国取英文
        if (ObjectUtil.isNotEmpty(trade.getDestinationCountryId())) {
            SysGeographicalCountry country = geographicalCountryService.getById(trade.getDestinationCountryId());
            trade.setDestinationCountryEn(ObjectUtil.isNotNull(country) ? country.getName() : null);
        }
        //计量单位
        if (MapUtils.isNotEmpty(unitMap)) {
            products.forEach(obj -> {
                MMeteringUnit meteringUnit = unitMap.get(obj.getMeterUnitName());
                obj.setMeterUnitNameEn(null != meteringUnit ? meteringUnit.getUnitNameEn() : null);
                obj.setMeterUnitNameSymbol(null != meteringUnit ? meteringUnit.getUnitSymbol() : null);
            });
            //包装单位
            parcels.forEach(obj -> {
                obj.setParcelUnitName(obj.getParcelGroupUnitName());
                MMeteringUnit meteringUnit = unitMap.get(obj.getParcelGroupUnitName());
                obj.setParcelUnitNameEn(null != meteringUnit ? meteringUnit.getUnitNameEn() : null);
                obj.setParcelUnitNameSymbol(null != meteringUnit ? meteringUnit.getUnitSymbol() : null);
            });
        }
        //处理特殊行
        products.forEach(obj -> {
            obj.setExemptionNature(addToEveryCharacters("\n", obj.getExemptionNature(), NumberConstants.SIX));
        });
    }

    public BaseResult<Object> checkBeforeMerge(List<Long> documentIds) {
        if (CollUtil.isEmpty(documentIds)) {
            return BaseResult.ofFail(WmsErrorCode.MERGED_ORDER_NOT_BE_NONE);
        }
        List<WmsDeclarationDocumentsBase> documentsBases = baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .in(WmsDeclarationDocumentsBase::getDocumentId, documentIds));
        if (CollUtil.isEmpty(documentsBases) || documentsBases.size() != documentIds.size()) {
            // 部分所选单据不存在或已被删除：计算缺失单据并返回定位信息
            Set<Long> foundIds = documentsBases.stream()
                    .map(WmsDeclarationDocumentsBase::getDocumentId)
                    .collect(Collectors.toSet());
            List<Long> missingIds = documentIds.stream().filter(id -> !foundIds.contains(id)).collect(Collectors.toList());
            return BaseResult.ofFailWithArgs(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, missingIds);
        }
        // 校验条件是否满足
        // 未完成
        long count = documentsBases.stream().filter(obj -> !ObjectUtil.equals(obj.getDocumentStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())).count();
        if (count > 0) {
            return BaseResult.ofFail(WmsErrorCode.ONLY_ALLOW_MERGE_NOT_COMPLETE_ORDER);
        }
        // 冻结中的不允许合并
        long freezeCount = documentsBases.stream().filter(obj -> ObjectUtil.equals(obj.getOrderFreezeStatus(), Boolean.TRUE)).count();
        if (freezeCount > 0) {
            return BaseResult.ofFail(WmsErrorCode.FREEZING_ORDER_NOT_BE_MERGE);
        }
        // 相同的销售单号
        WmsDeclarationDocumentsBase referenceDocumentBase = documentsBases.get(0);
        List<WmsDeclarationDocumentsSaleRel> allRelList = documentsSaleRelService.getSaleRelOrderByDocumentIds(documentIds);
        Map<Long, List<WmsDeclarationDocumentsSaleRel>> documentSaleRelMap = allRelList.stream().collect(Collectors.groupingBy(WmsDeclarationDocumentsSaleRel::getDocumentId));
        // 基准单据兜底空集合，避免null.stream()
        Set<Long> referenceSet = documentSaleRelMap
                .getOrDefault(referenceDocumentBase.getDocumentId(), Collections.emptyList())
                .stream()
                .map(WmsDeclarationDocumentsSaleRel::getSaleOrderId)
                .collect(Collectors.toSet());
        for (WmsDeclarationDocumentsBase documentsBase : documentsBases) {
            List<WmsDeclarationDocumentsSaleRel> currRelList = documentSaleRelMap.getOrDefault(documentsBase.getDocumentId(), Collections.emptyList());
            Set<Long> saleIds = currRelList.stream()
                    .map(WmsDeclarationDocumentsSaleRel::getSaleOrderId)
                    .collect(Collectors.toSet());
            if (!referenceSet.equals(saleIds)) {
                return BaseResult.ofFail(WmsErrorCode.SELECTED_SALE_ORDER_NOT_EQUAL);
            }
        }
        // 存在母单的子单不允许多次合并
        long mergedCount = documentsBases.stream().filter(obj -> Boolean.TRUE.equals(obj.getIsMerged())).count();
        if (mergedCount > 0) {
            return BaseResult.ofFail(WmsErrorCode.MERGED_ORDER_NOT_BE_MERGE_TWICE);
        }
        return BaseResult.ofSuccess();
    }

    public BaseResult<WmsDeclarationDocumentsDetailResp> merge(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(WmsErrorCode.MERGED_ORDER_NOT_BE_NONE);
        }
        List<WmsDeclarationDocumentsBase> documentsBases = baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .in(WmsDeclarationDocumentsBase::getDocumentId, idList));
        if (CollUtil.isEmpty(documentsBases) || documentsBases.size() != idList.size()) {
            // 部分所选单据不存在或已被删除：计算缺失单据并返回定位信息
            Set<Long> foundIds = documentsBases.stream()
                    .map(WmsDeclarationDocumentsBase::getDocumentId)
                    .collect(Collectors.toSet());
            List<Long> missingIds = idList.stream().filter(id -> !foundIds.contains(id)).collect(Collectors.toList());
            return BaseResult.ofFailWithArgs(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, missingIds);
        }
        // 校验条件是否满足
        // 未完成
        long count = documentsBases.stream().filter(obj -> !ObjectUtil.equals(obj.getDocumentStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())).count();
        if (count > 0) {
            return BaseResult.ofFail(WmsErrorCode.ONLY_ALLOW_MERGE_NOT_COMPLETE_ORDER);
        }
        // 冻结中的不允许合并
        long freezeCount = documentsBases.stream().filter(obj -> ObjectUtil.equals(obj.getOrderFreezeStatus(), Boolean.TRUE)).count();
        if (freezeCount > 0) {
            return BaseResult.ofFail(WmsErrorCode.FREEZING_ORDER_NOT_BE_MERGE);
        }
        // 相同的销售单号
        WmsDeclarationDocumentsBase referenceDocumentBase = documentsBases.get(0);
        List<WmsDeclarationDocumentsSaleRel> allRelList = documentsSaleRelService.getSaleRelOrderByDocumentIds(idList);
        Map<Long, List<WmsDeclarationDocumentsSaleRel>> documentSaleRelMap = allRelList.stream().collect(Collectors.groupingBy(WmsDeclarationDocumentsSaleRel::getDocumentId));
        // 基准单据兜底空集合，避免null.stream()
        Set<Long> referenceSet = documentSaleRelMap
                .getOrDefault(referenceDocumentBase.getDocumentId(), Collections.emptyList())
                .stream()
                .map(WmsDeclarationDocumentsSaleRel::getSaleOrderId)
                .collect(Collectors.toSet());
        for (WmsDeclarationDocumentsBase documentsBase : documentsBases) {
            List<WmsDeclarationDocumentsSaleRel> currRelList = documentSaleRelMap.getOrDefault(documentsBase.getDocumentId(), Collections.emptyList());
            Set<Long> saleIds = currRelList.stream()
                    .map(WmsDeclarationDocumentsSaleRel::getSaleOrderId)
                    .collect(Collectors.toSet());
            if (!referenceSet.equals(saleIds)) {
                return BaseResult.ofFail(WmsErrorCode.SELECTED_SALE_ORDER_NOT_EQUAL);
            }
        }

        // 存在母单的子单不允许多次合并
        long mergedCount = documentsBases.stream().filter(obj -> Boolean.TRUE.equals(obj.getIsMerged())).count();
        if (mergedCount > 0) {
            return BaseResult.ofFail(WmsErrorCode.MERGED_ORDER_NOT_BE_MERGE_TWICE);
        }

        // 组装数据
        WmsDeclarationDocumentsDetailResp resp = new WmsDeclarationDocumentsDetailResp();
        long mergeDocumentId = buildBaseInfoForGenerate(referenceDocumentBase, resp, documentsBases);

        // 查询所有产品信息
        List<WmsDeclarationOrderGenerateVo> productResult = new ArrayList<>();
        Map<Boolean, List<WmsDeclarationDocumentsBase>> productMergedMap = documentsBases.stream().collect(Collectors.groupingBy(WmsDeclarationDocumentsBase::getProductMergedStatus));
        List<WmsDeclarationDocumentsProduct> documentsProductList = new ArrayList<>();
        if (CollUtil.isNotEmpty(productMergedMap.get(Boolean.TRUE))) {
            List<Long> mergedDocumentIds = productMergedMap.get(Boolean.TRUE).stream().map(WmsDeclarationDocumentsBase::getDocumentId).toList();
            List<WmsDeclarationDocumentsProduct> mergedProductList = documentsProductService.getProductsByDocumentIds(mergedDocumentIds, Boolean.TRUE);
            if (CollUtil.isNotEmpty(mergedProductList)) {
                documentsProductList.addAll(mergedProductList);
            }
        }
        if (CollUtil.isNotEmpty(productMergedMap.get(Boolean.FALSE))) {
            List<Long> unMergedDocumentIds = productMergedMap.get(Boolean.FALSE).stream().map(WmsDeclarationDocumentsBase::getDocumentId).toList();
            List<WmsDeclarationDocumentsProduct> unMergedProductList = documentsProductService.getProductsByDocumentIds(unMergedDocumentIds, Boolean.FALSE);
            if (CollUtil.isNotEmpty(unMergedProductList)) {
                documentsProductList.addAll(unMergedProductList);
            }
        }

        // 获取产品对应的销售订单的提交日期
        List<Long> exportOrderIds = documentsProductList.stream().map(WmsDeclarationDocumentsProduct::getSourceSalesOrderId).distinct().toList();

        // 获取产品快照信息和产品包装快照信息
        Map<Long, Long> latestSpuSnapshotMap = new HashMap<>();
        Map<Long, Long> latestPackageSnapshotMap = new HashMap<>();
        getLatestSnapshotMap(exportOrderIds, documentsProductList, latestSpuSnapshotMap, latestPackageSnapshotMap);

        Map<Long, List<WmsDeclarationDocumentsProduct>> pdMap = documentsProductList.stream().collect(Collectors.groupingBy(WmsDeclarationDocumentsProduct::getPdId));
        Map<Long, String> pdCnNameMap = documentsProductList.stream().collect(Collectors.toMap(WmsDeclarationDocumentsProduct::getPdId,
                WmsDeclarationDocumentsProduct::getPdCnName,
                (oldValue, newValue) -> oldValue));
        buildMergeProduct(pdMap, mergeDocumentId, productResult, latestSpuSnapshotMap, latestPackageSnapshotMap);
        BigDecimal productOrderAmount = productResult.stream().map(WmsDeclarationOrderGenerateVo::getOrderAmount).filter(ObjectUtil::isNotNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        WmsDeclarationDocumentsBase base = resp.getBase();
        base.setTotalProductAmount(productOrderAmount);
        resp.setProducts(productResult);

        Map<Long, Long> pdIdMap = productResult.stream().collect(Collectors.toMap(WmsDeclarationDocumentsProduct::getPdId, WmsDeclarationDocumentsProduct::getId));
        // 费用信息
        setCosts(idList, mergeDocumentId, resp);

        buildMergeTabInfo(idList, mergeDocumentId, resp, pdIdMap, pdMap, pdCnNameMap, productMergedMap);

        BigDecimal totalOrderAmount = base.getTotalProductAmount().add(base.getTotalExpensesAmount());
        base.setTotalOrderAmount(totalOrderAmount);

        return BaseResult.ofSuccess(resp);
    }

    private long buildBaseInfoForGenerate(WmsDeclarationDocumentsBase referenceDocumentBase,
                                          WmsDeclarationDocumentsDetailResp resp,
                                          List<WmsDeclarationDocumentsBase> documentsBases) {
        WmsDeclarationDocumentsBase documentsBase = new WmsDeclarationDocumentsBase();
        long mergeDocumentId = IdWorker.getId();
        BeanUtil.copyProperties(referenceDocumentBase, documentsBase);
        documentsBase.setDocumentId(mergeDocumentId);
        documentsBase.setDocumentStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        documentsBase.setInvoiceType(BizOrderRelateTypeEnum.MERGE.getValue());
        documentsBase.setSource(BizOrderSourceEnum.GENERATE.getValue());
        SecurityUserInfo user = SecurityUtil.getUser();
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.DECLARATION_DOCUMENTS, BizSourceBillTypeEnum.DECLARATION_DOCUMENTS,
                mergeDocumentId, "", user.getOrgId(), user.getTenantId());
        documentsBase.setDocumentCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        documentsBase.setSelectedSaleOrderId(null);
        documentsBase.setSelectedSaleType(null);
        documentsBase.setSourceOrderId(null);
        documentsBase.setSourceOrderType(null);
        documentsBase.setSourceOrderCode(null);
        documentsBase.setFollowerId(null);
        documentsBase.setFollowerName(null);

        // 设置源单类型和源单单号
        List<Integer> sourceOrderTypes = documentsBases.stream().map(WmsDeclarationDocumentsBase::getSourceOrderType).distinct().toList();
        if (sourceOrderTypes.size() == 1) {
            documentsBase.setSourceOrderType(sourceOrderTypes.get(0));
        }
        List<Long> sourceOrderIds = documentsBases.stream().map(WmsDeclarationDocumentsBase::getSourceOrderId).distinct().toList();
        if (sourceOrderIds.size() == 1) {
            documentsBase.setSourceOrderId(sourceOrderIds.get(0));
            documentsBase.setSourceOrderCode(documentsBases.get(0).getSourceOrderCode());
        }

        // 是否需要重新选择销售单及唛头信息 （根据源子单查询对应的销售订单信息）
        List<WmsDeclarationDocumentsSaleRel> documentsSaleRels = documentsSaleRelService.getSaleRelOrderByDocumentId(referenceDocumentBase.getDocumentId());
        Set<Long> saleIds = documentsSaleRels.stream().map(WmsDeclarationDocumentsSaleRel::getSaleOrderId).collect(Collectors.toSet());
        if (saleIds.size() == 1) {
            Long selectedSaleOrderId = saleIds.iterator().next();
            documentsBase.setSelectedSaleOrderId(selectedSaleOrderId);
            documentsBase.setSelectedSaleType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());

            // 设置唛头展示
            List<BizFileResp> markFiles = fileRelatedSearchService.getFullFileByObjId(selectedSaleOrderId);
            BizExportMarkVo markVo = exportOrderBaseService.getMarkByOrderId(selectedSaleOrderId, markFiles);
            resp.setMark(markVo);
        }

        // 币别信息
        List<Long> currencyIds = documentsBases.stream().map(WmsDeclarationDocumentsBase::getCurrencyId).filter(ObjectUtil::isNotNull).distinct().toList();
        if (currencyIds.size() != 1) {
            documentsBase.setCurrencyId(null);
            documentsBase.setCurrencyName(null);
        } else {
            Optional<WmsDeclarationDocumentsBase> firstBase = documentsBases.stream()
                    .filter(trade -> Objects.nonNull(trade.getCurrencyId()))
                    .findFirst();
            if (firstBase.isPresent()) {
                documentsBase.setCurrencyId(firstBase.get().getCurrencyId());
                documentsBase.setCurrencyName(firstBase.get().getCurrencyName());
            } else {
                documentsBase.setCurrencyId(null);
                documentsBase.setCurrencyName(null);
            }
        }
        documentsBase.setProductMergedStatus(Boolean.FALSE);
        resp.setBase(documentsBase);
        return mergeDocumentId;
    }

    @NotNull
    private void getLatestSnapshotMap(List<Long> exportOrderIds,
                                      List<WmsDeclarationDocumentsProduct> documentsProductList,
                                      Map<Long, Long> latestSpuSnapshotMap,
                                      Map<Long, Long> latestPackageSnapshotMap) {

        if (exportOrderIds.size() == 1) {
            for (WmsDeclarationDocumentsProduct product : documentsProductList) {
                latestSpuSnapshotMap.put(product.getPdId(), product.getSpuSnapshotId());
            }
        } else {
            Date now = new Date();
            List<BizExportOrderBase> exportOrderBases = exportOrderBaseService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<BizExportOrderBase>()
                            .in(BizExportOrderBase::getId, exportOrderIds));
            Map<Long, Date> orderSubmitDateMap = exportOrderBases.stream()
                    .collect(Collectors.toMap(
                            BizExportOrderBase::getId,
                            item -> Optional.ofNullable(item.getSubmitDate()).orElse(now),
                            (existing, replacement) -> existing
                    ));
            Map<Long, Long> spuSnapshotMap = documentsProductList.stream()
                    .filter(product -> orderSubmitDateMap.containsKey(product.getSourceSalesOrderId()))
                    .collect(Collectors.groupingBy(
                            WmsDeclarationDocumentsProduct::getPdId,
                            Collectors.collectingAndThen(
                                    Collectors.maxBy(Comparator.comparing(
                                            product -> orderSubmitDateMap.get(product.getSourceSalesOrderId())
                                    )),
                                    optional -> optional.map(WmsDeclarationDocumentsProduct::getSpuSnapshotId).orElse(null)
                            )
                    ));
            latestSpuSnapshotMap.putAll(spuSnapshotMap);


            Map<Long, Long> packageSnapshotMap = documentsProductList.stream()
                    .filter(product -> orderSubmitDateMap.containsKey(product.getSourceSalesOrderId()))
                    .collect(Collectors.groupingBy(
                            WmsDeclarationDocumentsProduct::getPdId,
                            Collectors.collectingAndThen(
                                    Collectors.maxBy(Comparator.comparing(
                                            product -> orderSubmitDateMap.get(product.getSourceSalesOrderId())
                                    )),
                                    optional -> optional.map(WmsDeclarationDocumentsProduct::getPackageSnapshotId).orElse(null)
                            )
                    ));
            latestPackageSnapshotMap.putAll(packageSnapshotMap);
        }

    }

    private void setCosts(List<Long> idList, long mergeDocumentId, WmsDeclarationDocumentsDetailResp resp) {
        List<BizCost> costList = costService.getCostListByBillId(idList);
        for (BizCost cost : costList) {
            cost.setId(IdWorker.getId());
            cost.setBillType(BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue());
            cost.setBillId(mergeDocumentId);
        }
        BigDecimal costAmount = costList.stream().map(BizCost::getCostAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        WmsDeclarationDocumentsBase base = resp.getBase();
        base.setTotalExpensesAmount(costAmount);
        resp.setCosts(costList);
    }

    private void buildMergeTabInfo(List<Long> idList,
                                   long mergeDocumentId,
                                   WmsDeclarationDocumentsDetailResp resp,
                                   Map<Long, Long> pdIdMap,
                                   Map<Long, List<WmsDeclarationDocumentsProduct>> pdMap,
                                   Map<Long, String> pdCnNameMap,
                                   Map<Boolean, List<WmsDeclarationDocumentsBase>> productMergedMap) {
        // 交易信息 (根据规则生成新对象)
        WmsDeclarationDocumentsTradeResp tradeResult = documentsTradeService.buildMergedTradeResultByDocumentIds(idList);
        tradeResult.setId(IdWorker.getId());
        tradeResult.setDocumentId(mergeDocumentId);
        resp.setTrade(tradeResult);

        // 报关要素 (根据规则生成新对象)
        WmsDeclarationDocumentsElements elements = documentsElementsService.buildMergedElementsResultByDocumentIds(idList);
        elements.setId(IdWorker.getId());
        elements.setDocumentId(mergeDocumentId);
        resp.setElements(elements);

        // 包装信息 (重新组装)
        List<WmsDeclarationDocumentUpdateParcelGroup> documentsParcelGroups = new ArrayList<>();
        if (CollUtil.isNotEmpty(productMergedMap.get(Boolean.TRUE))) {
            List<Long> mergedDocumentIds = productMergedMap.get(Boolean.TRUE).stream().map(WmsDeclarationDocumentsBase::getDocumentId).toList();
            List<WmsDeclarationDocumentUpdateParcelGroup> mergedParcelGroups = documentsParcelGroupService.findParcelGroupsByDocumentIdsAndMergedStatus(mergedDocumentIds, Boolean.TRUE);
            if (CollUtil.isNotEmpty(mergedParcelGroups)) {
                documentsParcelGroups.addAll(mergedParcelGroups);
            }
        }
        if (CollUtil.isNotEmpty(productMergedMap.get(Boolean.FALSE))) {
            List<Long> unMergedDocumentIds = productMergedMap.get(Boolean.FALSE).stream().map(WmsDeclarationDocumentsBase::getDocumentId).toList();
            List<WmsDeclarationDocumentUpdateParcelGroup> unMergedParcelGroups = documentsParcelGroupService.findParcelGroupsByDocumentIdsAndMergedStatus(unMergedDocumentIds, Boolean.FALSE);
            if (CollUtil.isNotEmpty(unMergedParcelGroups)) {
                documentsParcelGroups.addAll(unMergedParcelGroups);
            }
        }

        for (WmsDeclarationDocumentUpdateParcelGroup parcelGroup : documentsParcelGroups) {
            parcelGroup.setParcelGroupId(IdWorker.getId());
            parcelGroup.setDocumentId(mergeDocumentId);
            parcelGroup.setProductMergedStatus(Boolean.FALSE);
            for (WmsDeclarationDocumentUpdateParcelGroupRelation relation : parcelGroup.getRelations()) {
                relation.setDocumentProductId(pdIdMap.get(relation.getPdId()));
            }
        }
        resp.setParcelGroups(documentsParcelGroups);

        // 单证要素(全部累加)
        List<WmsDeclarationDocumentPdSettingInfo> pdSettings = documentsElementsSettingService.buildMergedElementsResultByPdIds(CollUtil.newArrayList(pdMap.keySet()), pdCnNameMap);
        resp.setSettings(pdSettings);

        // 附件信息(全部累加)
        List<BizFileResp> files = fileRelatedSearchService.queryFileRespByObj(idList, null);
        resp.setFiles(files);
    }

    private static void buildMergeProduct(Map<Long, List<WmsDeclarationDocumentsProduct>> pdMap,
                                          long mergeDocumentId,
                                          List<WmsDeclarationOrderGenerateVo> productResult,
                                          Map<Long, Long> latestSpuSnapshotMap,
                                          Map<Long, Long> latestPackageSnapshotMap) {
        for (Map.Entry<Long, List<WmsDeclarationDocumentsProduct>> productEntry : pdMap.entrySet()) {

            WmsDeclarationOrderGenerateVo generateVoResult = new WmsDeclarationOrderGenerateVo();
            List<WmsDeclarationDocumentsProduct> products = productEntry.getValue();
            WmsDeclarationDocumentsProduct templateProduct = products.get(0);
            BeanUtil.copyProperties(templateProduct, generateVoResult);

            // 重新设置主键id及关联订单id
            generateVoResult.setId(IdWorker.getId());
            generateVoResult.setDocumentId(mergeDocumentId);
            generateVoResult.setSpuSnapshotId(latestSpuSnapshotMap.getOrDefault(productEntry.getKey(), templateProduct.getSpuSnapshotId()));
            generateVoResult.setPackageSnapshotId(latestPackageSnapshotMap.getOrDefault(productEntry.getKey(), templateProduct.getPackageSnapshotId()));

            setIfAllEqualForComparable(generateVoResult::setUnitPrice, products, WmsDeclarationDocumentsProduct::getUnitPrice);
            // 产品数量
            BigDecimal orderNumCount = computeSum(products, WmsDeclarationDocumentsProduct::getOrderNum);
            generateVoResult.setOrderNum(orderNumCount);
            if (ObjectUtil.isNotNull(generateVoResult.getUnitPrice()) && ObjectUtil.isNotNull(orderNumCount)) {
                generateVoResult.setOrderAmount(AmountUtil.formatMultiply(generateVoResult.getUnitPrice(), orderNumCount));
            } else {
                generateVoResult.setOrderAmount(null);
            }

            // 海关编码
            for (WmsDeclarationDocumentsProduct product : products) {
                if (StrUtil.isBlank(product.getCustomsCode())) {
                    product.setCustomsCode(null);
                }
            }
            setIfAllEqual(generateVoResult::setCustomsCode, products, WmsDeclarationDocumentsProduct::getCustomsCode);
            setIfAllEqual(generateVoResult::setCustomsCnName, products, WmsDeclarationDocumentsProduct::getCustomsCnName);

            // 原产国家
            List<Long> originCountries = products.stream().map(WmsDeclarationDocumentsProduct::getOriginCountryId).filter(ObjectUtil::isNotNull).distinct().toList();
            if (originCountries.size() != 1) {
                generateVoResult.setOriginCountryId(null);
                generateVoResult.setOriginCountry(null);
            } else {
                Optional<WmsDeclarationDocumentsProduct> firstProduct = products.stream()
                        .filter(trade -> Objects.nonNull(trade.getOriginCountryId()))
                        .findFirst();
                if (firstProduct.isPresent()) {
                    generateVoResult.setOriginCountryId(firstProduct.get().getOriginCountryId());
                    generateVoResult.setOriginCountry(firstProduct.get().getOriginCountry());
                } else {
                    generateVoResult.setOriginCountryId(null);
                    generateVoResult.setOriginCountry(null);
                }
            }

            // 境内货源地
            setIfAllEqual(generateVoResult::setGoodsSource, products, WmsDeclarationDocumentsProduct::getGoodsSource);

            // 备注
            String remarkStr = products.stream().map(WmsDeclarationDocumentsProduct::getRemark).filter(CharSequenceUtil::isNotBlank).collect(Collectors.joining("&"));
            generateVoResult.setRemark(remarkStr);

            generateVoResult.setProductMergedStatus(Boolean.FALSE);
            productResult.add(generateVoResult);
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

    private static <T extends Comparable<T>> void setIfAllEqualForComparable(Consumer<T> setter,
                                                                             List<WmsDeclarationDocumentsProduct> products,
                                                                             Function<WmsDeclarationDocumentsProduct, T> mapper) {
        Optional<T> firstValue = products.stream().map(mapper).filter(Objects::nonNull).findFirst();
        boolean allEqual = firstValue.isPresent() &&
                products.stream().allMatch(p -> Objects.equals(firstValue.get().compareTo(mapper.apply(p)), 0));
        if (allEqual) {
            setter.accept(firstValue.get());
        } else {
            setter.accept(null);
        }
    }

    private static <T> void setIfAllEqual(Consumer<T> setter,
                                          List<WmsDeclarationDocumentsProduct> products,
                                          Function<WmsDeclarationDocumentsProduct, T> mapper) {
        Set<T> uniqueValues = products.stream()
                .map(mapper)
                .filter(val -> {
                    if (val == null) {
                        return false;
                    }
                    if (val instanceof String) {
                        return StrUtil.isNotBlank((String) val);
                    }
                    return true;
                })
                .collect(Collectors.toSet());
        if (uniqueValues.size() != 1) {
            setter.accept(null);
        } else {
            setter.accept(uniqueValues.iterator().next());
        }
    }

    private static BigDecimal computeSum(List<WmsDeclarationDocumentsProduct> products,
                                         Function<WmsDeclarationDocumentsProduct, BigDecimal> mapper) {
        return products.stream()
                .map(mapper)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<WmsDeclarationDocumentsDetailResp> mergeInsertOrSubmit(WmsDeclarationDocumentMergeInsertVo insertVo) {
        WmsDeclarationDocumentsBase base = insertVo.getBase();
        SysUser userInfo = SecurityUtil.getUser();
        base.setInvoiceType(BizOrderRelateTypeEnum.MERGE.getValue());
        Boolean isSubmit = insertVo.getIsSubmit();
        if (Boolean.TRUE.equals(isSubmit)) {
            base.setDocumentStatus(BizOrderStatusEnum.COMPLETED.getValue());
        }
        if (CommonConstants.SYSTEM_BY.equals(base.getCreateBy())) {
            base.setCreateBy(userInfo.getUserId());
            base.setCreateName(userInfo.getRealName());
        }
        if (Objects.nonNull(base.getFollowerId())) {
            SysUser user = sysUserService.getById(base.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }
        // 填充产品信息，并完善总金额
        BigDecimal totalOrderAmount = BigDecimal.ZERO;
        List<WmsDeclarationDocumentsProduct> productEntities = new ArrayList<>();

        // 无论何时，基础产品信息都需要入库
        List<WmsDeclarationOrderGenerateVo> products = insertVo.getProducts();
        for (WmsDeclarationOrderGenerateVo product : products) {
            WmsDeclarationDocumentsProduct insertProduct = new WmsDeclarationDocumentsProduct();
            BeanUtil.copyProperties(product, insertProduct);
            productEntities.add(insertProduct);
        }

        // 如果是产品合并，需要保存合并产品
        if (Boolean.TRUE.equals(base.getProductMergedStatus())) {
            List<WmsDeclarationOrderGenerateVo> mergedProducts = insertVo.getMergedProducts();
            for (WmsDeclarationOrderGenerateVo mergedProduct : mergedProducts) {
                WmsDeclarationDocumentsProduct insertProduct = new WmsDeclarationDocumentsProduct();
                BeanUtil.copyProperties(mergedProduct, insertProduct);
                productEntities.add(insertProduct);
                totalOrderAmount = totalOrderAmount.add(mergedProduct.getOrderAmount());
            }
        } else {
            BigDecimal productAmount = products.stream()
                    .map(WmsDeclarationOrderGenerateVo::getOrderAmount)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            totalOrderAmount = totalOrderAmount.add(productAmount);
        }

        documentsProductService.saveBatch(productEntities);

        // 填充费用信息，并完善总金额
        BizCostManageVo orderCosts = insertVo.getOrderCosts();
        orderCosts.setBillId(base.getDocumentId());
        orderCosts.setBillType(BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue());
        costService.costManage(orderCosts);
        List<@Valid BizCost> addCosts = orderCosts.getAddCosts();
        if (CollUtil.isNotEmpty(addCosts)) {
            BigDecimal addCostAmount = addCosts.stream().map(BizCost::getCostAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            totalOrderAmount = totalOrderAmount.add(addCostAmount);
        }

        base.setTotalOrderAmount(totalOrderAmount);
        baseMapper.insert(base);

        // 销售订单关联单据
        List<Long> documentIds = insertVo.getNeedMergeDocumentIds();
        List<WmsDeclarationDocumentsSaleRel> documentsSaleRels = documentsSaleRelService.getSaleRelOrderByDocumentId(documentIds.get(0));

        // 合并母单的销售订单关联信息
        List<WmsDeclarationDocumentsSaleRel> mergeSaleRels = new ArrayList<>();
        for (WmsDeclarationDocumentsSaleRel documentsSaleRel : documentsSaleRels) {
            WmsDeclarationDocumentsSaleRel saleRel = new WmsDeclarationDocumentsSaleRel();
            BeanUtil.copyProperties(documentsSaleRel, saleRel);
            saleRel.setId(IdWorker.getId());
            saleRel.setDocumentId(base.getDocumentId());
            mergeSaleRels.add(saleRel);
        }
        documentsSaleRelService.saveBatch(mergeSaleRels);

        // 交易信息
        WmsDeclarationDocumentsTrade trade = insertVo.getTrade();
        trade.setDocumentId(base.getDocumentId());
        documentsTradeService.save(trade);

        // 报关要素
        WmsDeclarationDocumentsElements elements = insertVo.getElements();
        elements.setDocumentId(base.getDocumentId());
        documentsElementsService.save(elements);

        // 包装信息
        buildAllParcelGroup(insertVo.getParcelGroups(), insertVo.getMergedParcelGroups(), base);

        // 单证要素
        buildPdSetting(insertVo.getSettings());

        // 附件信息
        BizFileReq fileReq = insertVo.getFileReq();
        sysFileService.updateFileRelated(fileReq, base.getDocumentId());


        List<WmsDeclarationDocumentsBase> childDocuments = updateChildStatusAndInsertTrace(insertVo, base, userInfo, isSubmit);

        // 修改对应的出库单报关状态
        if (Boolean.TRUE.equals(isSubmit) && CollUtil.isNotEmpty(childDocuments)) {
            List<Long> sourceOrderIds = childDocuments.stream()
                    .filter(item -> BizOrderSourceEnum.GENERATE.getValue().equals(item.getSource()))
                    .map(WmsDeclarationDocumentsBase::getSourceOrderId).toList();
            outboundDeliveryBaseService.updateOutboundDeliveryDocumentStatus(sourceOrderIds, BizOrderStatusEnum.COMPLETED.getValue());
        }

        return BaseResult.ofSuccess();
    }

    private List<WmsDeclarationDocumentsBase> updateChildStatusAndInsertTrace(WmsDeclarationDocumentMergeInsertVo insertVo, WmsDeclarationDocumentsBase base, SysUser user, Boolean isSubmit) {
        // 修改子单的状态
        List<WmsOrderTrace> traceList = new ArrayList<>();
        List<Long> documentIds = insertVo.getNeedMergeDocumentIds();
        List<WmsDeclarationDocumentsBase> children = baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .in(WmsDeclarationDocumentsBase::getDocumentId, documentIds));
        for (WmsDeclarationDocumentsBase child : children) {
            child.setIsMerged(Boolean.TRUE);
            child.setParentId(base.getDocumentId());
            if (CommonConstants.SYSTEM_BY.equals(child.getCreateBy())) {
                child.setCreateBy(user.getUserId());
                child.setCreateName(user.getRealName());
            }
            child.setUpdateBy(user.getUserId());
            child.setUpdateTime(new Date());
            if (Boolean.TRUE.equals(isSubmit)) {
                child.setDocumentStatus(BizOrderStatusEnum.COMPLETED.getValue());
            }

            WmsOrderTrace trace = new WmsOrderTrace();
            trace.setOrderType(BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue());
            trace.setOrderId(base.getDocumentId());
            trace.setOrderCode(base.getDocumentCode());
            trace.setPreOrderId(child.getDocumentId());
            traceList.add(trace);
        }
        updateBatchById(children);
        // 生成订单溯源记录
        orderTraceService.insertBatch(traceList);
        return children;
    }

    private void buildPdSetting(List<WmsDeclarationDocumentPdSettingInfo> pdSettings) {
        if (CollUtil.isNotEmpty(pdSettings)) {
            List<Long> deletePdIds = pdSettings.stream().map(WmsDeclarationDocumentPdSettingInfo::getPdId).distinct().toList();
            documentsElementsSettingService.getBaseMapper().delete(
                    new LambdaQueryWrapper<WmsDeclarationDocumentsElementsSetting>()
                            .in(WmsDeclarationDocumentsElementsSetting::getPdId, deletePdIds));

            List<WmsDeclarationDocumentsElementsSetting> elementsSettingEntities = pdSettings.stream()
                    .filter(pdSetting -> !pdSetting.getSettingInfos().isEmpty())
                    .flatMap(pdSetting -> pdSetting.getSettingInfos().stream()
                            .map(settingInfo -> {
                                WmsDeclarationDocumentsElementsSetting elementsSetting = new WmsDeclarationDocumentsElementsSetting();
                                elementsSetting.setPdId(pdSetting.getPdId());
                                elementsSetting.setSettingName(settingInfo.getSettingName());
                                elementsSetting.setSettingDesc(settingInfo.getSettingDesc());
                                elementsSetting.setSort(settingInfo.getSort());
                                return elementsSetting;
                            })).toList();
            if (CollUtil.isNotEmpty(elementsSettingEntities)) {
                documentsElementsSettingService.saveBatch(elementsSettingEntities);
            }
        }
    }

    private void buildAllParcelGroup(List<WmsDeclarationDocumentUpdateParcelGroup> parcelGroups,
                                     List<WmsDeclarationDocumentUpdateParcelGroup> mergedParcelGroups,
                                     WmsDeclarationDocumentsBase base) {
        List<WmsDeclarationDocumentsParcelGroup> parcelGroupList = new ArrayList<>();
        List<WmsDeclarationDocumentsParcelGroupRelation> parcelGroupRelationList = new ArrayList<>();

        // 未合并的包裹，始终入库
        if (CollUtil.isNotEmpty(parcelGroups)) {
            for (WmsDeclarationDocumentUpdateParcelGroup parcel : parcelGroups) {
                WmsDeclarationDocumentsParcelGroup parcelGroup = new WmsDeclarationDocumentsParcelGroup();
                BeanUtil.copyProperties(parcel, parcelGroup);
                if (ObjectUtil.isNull(parcelGroup.getParcelGroupId())) {
                    parcelGroup.setParcelGroupId(IdWorker.getId());
                }
                parcelGroup.setDocumentId(base.getDocumentId());
                parcelGroupList.add(parcelGroup);

                List<WmsDeclarationDocumentUpdateParcelGroupRelation> relations = parcel.getRelations();
                for (WmsDeclarationDocumentUpdateParcelGroupRelation relation : relations) {
                    WmsDeclarationDocumentsParcelGroupRelation parcelGroupRelation = new WmsDeclarationDocumentsParcelGroupRelation();
                    BeanUtil.copyProperties(relation, parcelGroupRelation);
                    parcelGroupRelation.setParcelGroupId(parcelGroup.getParcelGroupId());
                    parcelGroupRelationList.add(parcelGroupRelation);
                }
            }
        }

        if (Boolean.TRUE.equals(base.getProductMergedStatus()) && CollUtil.isNotEmpty(mergedParcelGroups)) {
            for (WmsDeclarationDocumentUpdateParcelGroup mergeParcel : mergedParcelGroups) {
                WmsDeclarationDocumentsParcelGroup mergeParcelGroup = new WmsDeclarationDocumentsParcelGroup();
                BeanUtil.copyProperties(mergeParcel, mergeParcelGroup);
                if (ObjectUtil.isNull(mergeParcelGroup.getParcelGroupId())) {
                    mergeParcelGroup.setParcelGroupId(IdWorker.getId());
                }
                mergeParcelGroup.setDocumentId(base.getDocumentId());
                parcelGroupList.add(mergeParcelGroup);

                List<WmsDeclarationDocumentUpdateParcelGroupRelation> mergeRelations = mergeParcel.getRelations();
                for (WmsDeclarationDocumentUpdateParcelGroupRelation relation : mergeRelations) {
                    WmsDeclarationDocumentsParcelGroupRelation parcelGroupRelation = new WmsDeclarationDocumentsParcelGroupRelation();
                    BeanUtil.copyProperties(relation, parcelGroupRelation);
                    parcelGroupRelation.setParcelGroupId(mergeParcelGroup.getParcelGroupId());
                    parcelGroupRelationList.add(parcelGroupRelation);
                }
            }
        }

        documentsParcelGroupService.saveBatch(parcelGroupList);
        documentsParcelGroupRelationService.saveBatch(parcelGroupRelationList);
    }

    public BaseResult<List<WmsDeclarationDocumentsMergeProduct>> productMerge(WmsDeclarationDocumentProductMergeReqVo reqVo) {
        Long documentId = reqVo.getDocumentId();
        List<WmsDeclarationDocumentsProduct> documentsProducts = documentsProductService.getProductsByDocumentIds(List.of(documentId), Boolean.FALSE);
        if (CollUtil.isEmpty(documentsProducts)) {
            documentsProducts.addAll(reqVo.getProducts());
        }

        // 判断是否需要合并
        Map<String, Long> keyCountMap = documentsProducts.stream().collect(Collectors.groupingBy(product -> CharSequenceUtil.join(
                        StrPool.COLON,
                        product.getPdCnName(),
                        product.getCustomsCode(),
                        product.getGoodsSource()
                ),
                Collectors.counting()
        ));
        boolean needMerge = keyCountMap.values().stream().anyMatch(count -> count > 1);
        if (!needMerge) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }

        Map<String, WmsDeclarationDocumentsMergeProduct> map = new HashMap<>();
        for (WmsDeclarationDocumentsProduct documentsProduct : documentsProducts) {
            String key = CharSequenceUtil.join(StrPool.COLON, documentsProduct.getPdCnName(), documentsProduct.getCustomsCode(), documentsProduct.getGoodsSource());
            if (map.containsKey(key)) {
                WmsDeclarationDocumentsMergeProduct existingProduct = map.get(key);
                existingProduct.setOrderNum(existingProduct.getOrderNum().add(documentsProduct.getOrderNum()));
                if (ObjectUtil.isNull(existingProduct.getOrderAmount())) {
                    if (ObjectUtil.isNotNull(documentsProduct.getOrderAmount())) {
                        existingProduct.setOrderAmount(documentsProduct.getOrderAmount());
                    }
                } else {
                    if (ObjectUtil.isNotNull(documentsProduct.getOrderAmount())) {
                        existingProduct.setOrderAmount(existingProduct.getOrderAmount().add(documentsProduct.getOrderAmount()));
                    }
                }

                // 原产国家
                // 新产品 原产国家不为空需要设置，为空则不变
                if (ObjectUtil.isNotNull(documentsProduct.getOriginCountryId())) {
                    // 如果 旧产品 原产国家为空，则设置为新产品的原产国家
                    if (ObjectUtil.isNull(existingProduct.getOriginCountryId()) && Boolean.FALSE.equals(existingProduct.getHasDifferentCurrency())) {
                        existingProduct.setOriginCountryId(documentsProduct.getOriginCountryId());
                        existingProduct.setOriginCountry(documentsProduct.getOriginCountry());
                    }
                    // 如果 旧产品 原产国家和新产品的原产国家相同，则不变，不相同则设置为空
                    if (!ObjectUtil.equals(existingProduct.getOriginCountryId(), documentsProduct.getOriginCountryId())) {
                        existingProduct.setHasDifferentCurrency(Boolean.TRUE);
                        existingProduct.setOriginCountryId(null);
                        existingProduct.setOriginCountry(null);
                    }
                }

                // 计量单位（一致填充结果，不一致为空）
                String existingMeterUnit = existingProduct.getMeterUnitName();
                String currentMeterUnit = documentsProduct.getMeterUnitName();

                if (!ObjectUtil.equals(existingMeterUnit, currentMeterUnit)) {
                    // 设置字段为 null，表示存在冲突
                    existingProduct.setMeterUnitName(null);

                    // 只将非 null 的值加入候选列表
                    Set<String> meterUnitNameList = existingProduct.getMeterUnitNameList();
                    if (existingMeterUnit != null) {
                        meterUnitNameList.add(existingMeterUnit); // 添加旧值
                    }
                    if (currentMeterUnit != null) {
                        meterUnitNameList.add(currentMeterUnit);  // 添加新值
                    }
                }

                // 币别（一致填充结果，不一致为空）
                String existingCurrency = existingProduct.getCurrencyName();
                String currentCurrency = documentsProduct.getCurrencyName();

                if (!ObjectUtil.equals(existingCurrency, currentCurrency)) {
                    existingProduct.setCurrencyName(null);

                    Set<String> currencyNameList = existingProduct.getCurrencyNameList();
                    if (existingCurrency != null) {
                        currencyNameList.add(existingCurrency);
                    }
                    if (currentCurrency != null) {
                        currencyNameList.add(currentCurrency);
                    }
                }

                List<WmsDeclarationDocumentsMergeProduct.ProductSelect> productSelectList = existingProduct.getProductSelectList();
                WmsDeclarationDocumentsMergeProduct.ProductSelect productSelect = new WmsDeclarationDocumentsMergeProduct.ProductSelect();
                BeanUtil.copyProperties(documentsProduct, productSelect);
                productSelectList.add(productSelect);
            } else {
                WmsDeclarationDocumentsMergeProduct mergedProduct = new WmsDeclarationDocumentsMergeProduct();
                mergedProduct.setId(IdWorker.getId());
                mergedProduct.setDocumentId(documentId);
                mergedProduct.setPdCnName(documentsProduct.getPdCnName());
                mergedProduct.setCustomsCode(documentsProduct.getCustomsCode());
                mergedProduct.setCustomsCnName(documentsProduct.getCustomsCnName());
                mergedProduct.setGoodsSource(documentsProduct.getGoodsSource());
                mergedProduct.setOrderNum(documentsProduct.getOrderNum());
                mergedProduct.setOrderAmount(documentsProduct.getOrderAmount());

                mergedProduct.setCurrencyName(documentsProduct.getCurrencyName());
                mergedProduct.setOriginCountryId(documentsProduct.getOriginCountryId());
                mergedProduct.setMeterUnitName(documentsProduct.getMeterUnitName());
                mergedProduct.setOriginCountry(documentsProduct.getOriginCountry());
                mergedProduct.setProductMergedStatus(Boolean.TRUE);

                // 产品下拉列表
                List<WmsDeclarationDocumentsMergeProduct.ProductSelect> productSelectList = new ArrayList<>();
                WmsDeclarationDocumentsMergeProduct.ProductSelect productSelect = new WmsDeclarationDocumentsMergeProduct.ProductSelect();
                BeanUtil.copyProperties(documentsProduct, productSelect);
                productSelectList.add(productSelect);
                mergedProduct.setProductSelectList(productSelectList);

                map.put(key, mergedProduct);
            }
        }
        return BaseResult.ofSuccess(new ArrayList<>(map.values()));
    }

    public BaseResult<Page<WmsDeclarationDocumentsCreateSourceOrdersRespVo>> ordersBySourceOrderType(WmsDeclarationDocumentCreateParamQueryVo reqVo) {
        // 1. 空值防护（避免NPE）
        if (reqVo == null || ObjectUtil.isNull(reqVo.getSourceOrderType())) {
            return BaseResult.ofSuccess(new Page<>()); // 返回空分页，避免返回null
        }

        // 2. 单据类型校验
        BizSourceBillTypeEnum sourceType;
        try {
            sourceType = BizSourceBillTypeEnum.getByValue(reqVo.getSourceOrderType());
            if (!BizSourceBillTypeEnum.EXPORT_ORDER.equals(sourceType)
                    && !BizSourceBillTypeEnum.WMS_INVOICE_SHEET.equals(sourceType)
                    && !BizSourceBillTypeEnum.PACKING_SHEET.equals(sourceType)) {
                return BaseResult.ofFail(WmsErrorCode.UNSUPPORT_ORDER_TYPE);
            }
        } catch (ServiceException e) {
            return BaseResult.ofFail(WmsErrorCode.UNKNOWN_ORDER_TYPE); // 非法类型，返回空分页
        }

        // 3. 查询源单列表
        Page<WmsDeclarationDocumentsCreateSourceOrdersRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        // 无数据权限，查询当前组织下所有对应单据满足条件的单据列表
        Long orgId = SecurityUtil.getUser().getOrgId();
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Page<WmsDeclarationDocumentsCreateSourceOrdersRespVo> orders = switch (sourceType) {
            case EXPORT_ORDER -> {
                // 出口订单状态：执行中、已完成、已关闭、关闭中
                reqVo.setOrderStatus(CollUtil.newArrayList(
                        BizOrderStatusEnum.EXECUTE.getValue(),
                        BizOrderStatusEnum.COMPLETED.getValue(),
                        BizOrderStatusEnum.CLOSED.getValue(),
                        BizOrderStatusEnum.TO_CLOSE.getValue()
                ));
                Page<WmsDeclarationDocumentsCreateSourceOrdersRespVo> respVoPage = baseMapper.queryExportOrders(reqVo, page, orgId);
                if (page.getTotal() > 0) {
                    boolean expConfig = followerConfigService.isConfigEnabled(simpleUser.getOrgId(),
                            simpleUser.getTenantId(), EXPORT_FOLLOWER_TYPE);
                    if (!expConfig) {
                        respVoPage.getRecords().forEach(respVo -> {
                            respVo.setSaleFollowerId(null);
                            respVo.setSaleFollowerName(null);
                        });
                    }
                }
                yield respVoPage;
            }
            case WMS_INVOICE_SHEET -> {
                // 出运计划单状态：执行中、已完成
                reqVo.setOrderStatus(CollUtil.newArrayList(
                        BizOrderStatusEnum.EXECUTE.getValue(),
                        BizOrderStatusEnum.COMPLETED.getValue()
                ));
                Page<WmsDeclarationDocumentsCreateSourceOrdersRespVo> respVoPage = baseMapper.queryInvoiceOrders(reqVo, page, orgId);
                querySaleFollower(page, respVoPage);
                yield respVoPage;
            }
            case PACKING_SHEET -> {
                // 拣配包装单状态：执行中、已完成
                reqVo.setOrderStatus(CollUtil.newArrayList(
                        BizOrderStatusEnum.EXECUTE.getValue(),
                        BizOrderStatusEnum.COMPLETED.getValue()
                ));
                Page<WmsDeclarationDocumentsCreateSourceOrdersRespVo> respVoPage = baseMapper.queryPackingOrders(reqVo, page, orgId);
                querySaleFollower(page, respVoPage);
                yield respVoPage;
            }
            default ->
                // 理论上不会走到这里（parse已校验），兜底返回空分页
                    new Page<>();
        };
        return BaseResult.ofSuccess(orders);
    }

    private void querySaleFollower(Page<WmsDeclarationDocumentsCreateSourceOrdersRespVo> page,
                                   Page<WmsDeclarationDocumentsCreateSourceOrdersRespVo> respVoPage) {
        if (page.getTotal() > 0) {
            List<WmsDeclarationDocumentsCreateSourceOrdersRespVo> records = respVoPage.getRecords();
            Map<Integer, List<Long>> saleOrderMap = records.stream()
                    .filter(r ->
                            Objects.nonNull(r.getSelectedSaleOrderId()) && Objects.nonNull(r.getSelectedSaleOrderType()))
                    .collect(Collectors.groupingBy(
                            WmsDeclarationDocumentsCreateSourceOrdersRespVo::getSelectedSaleOrderType,
                            Collectors.mapping(WmsDeclarationDocumentsCreateSourceOrdersRespVo::getSelectedSaleOrderId, Collectors.toList())
                    ));
            Map<Long, BizSaleFollowerRespVo> saleFollowerMap = followerOrderService.getSaleFollower(saleOrderMap, BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue());
            records.forEach(r -> {
                BizSaleFollowerRespVo saleFollower = saleFollowerMap.get(r.getSelectedSaleOrderId());
                if (Objects.nonNull(saleFollower) && Boolean.FALSE.equals(r.getIsMerge())) {
                    r.setSaleFollowerId(saleFollower.getFollowerId());
                    r.setSaleFollowerName(saleFollower.getFollowerName());
                }
            });
        }
    }

    public BaseResult<Page<WmsDeclarationDocumentsCreateProduct>> orderProductsBySourceOrder(WmsDeclarationDocumentCreateParamQueryVo reqVo) {
        Page<WmsDeclarationDocumentsCreateProduct> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());

        Integer sourceOrderType = reqVo.getSourceOrderType();
        Long sourceOrderId = reqVo.getSourceOrderId();
        Long orgId = SecurityUtil.getUser().getOrgId();
        if (ObjectUtil.isNull(sourceOrderType) || ObjectUtil.isNull(sourceOrderId) || orgId == null) {
            return BaseResult.ofSuccess(page); // 参数不全，返回空分页
        }

        BizSourceBillTypeEnum sourceType;
        try {
            sourceType = BizSourceBillTypeEnum.getByValue(sourceOrderType);
            if (!BizSourceBillTypeEnum.EXPORT_ORDER.equals(sourceType)
                    && !BizSourceBillTypeEnum.WMS_INVOICE_SHEET.equals(sourceType)
                    && !BizSourceBillTypeEnum.PACKING_SHEET.equals(sourceType)) {
                return BaseResult.ofFail(WmsErrorCode.UNSUPPORT_ORDER_TYPE);
            }
        } catch (ServiceException e) {
            return BaseResult.ofFail(WmsErrorCode.UNKNOWN_ORDER_TYPE); // 非法类型，返回空分页
        }

        Page<WmsDeclarationDocumentsCreateProduct> orderProducts = switch (sourceType) {
            case EXPORT_ORDER -> baseMapper.getExportOrderProducts(sourceOrderId, page, orgId, reqVo.getKeyword());
            case WMS_INVOICE_SHEET -> baseMapper.getInvoiceSheetProducts(sourceOrderId, page, orgId, reqVo.getKeyword());
            case PACKING_SHEET -> baseMapper.getPackingSheetProducts(sourceOrderId, page, orgId, reqVo.getKeyword());
            default -> page; // 兜底，返回空分页
        };

        // 5. 统一返回（永不返回null）
        List<WmsDeclarationDocumentsCreateProduct> records = orderProducts.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            // 查询缩略图
            List<Long> pdIds = records.stream().map(WmsDeclarationDocumentsCreateProduct::getPdId).distinct().toList();
            Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);

            for (WmsDeclarationDocumentsCreateProduct record : records) {
                record.setId(IdWorker.getId());
                record.setPdMainPath(pdImgAlbumRelationMap.getOrDefault(record.getPdId(), StringUtils.EMPTY));
            }
        }
        return BaseResult.ofSuccess(orderProducts);
    }

    public BaseResult<WmsDeclarationDocumentsCreateParamRespVo> orderOtherInfoBySourceOrder(WmsDeclarationDocumentCreateParamQueryVo reqVo) {
        WmsDeclarationDocumentsCreateParamRespVo resultParam = new WmsDeclarationDocumentsCreateParamRespVo();

        WmsDeclarationDocumentsCreateBaseParam baseParam = new WmsDeclarationDocumentsCreateBaseParam();

        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(reqVo.getSourceOrderType())) {
            baseParam = baseMapper.getExportCreateBaseParam(reqVo, SecurityUtil.getUser().getOrgId());
        }

        if (BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue().equals(reqVo.getSourceOrderType())) {
            baseParam = baseMapper.getInvoiceCreateBaseParam(reqVo, SecurityUtil.getUser().getOrgId());
        }

        if (BizSourceBillTypeEnum.PACKING_SHEET.getValue().equals(reqVo.getSourceOrderType())) {
            baseParam = baseMapper.getPackingCreateBaseParam(reqVo, SecurityUtil.getUser().getOrgId());
        }
        baseParam.setSelectedSaleOrderId(reqVo.getSelectedSaleOrderId());
        baseParam.setSelectedSaleType(reqVo.getSelectedSaleOrderType());

        // 获取客户地址
        // 通过溯源获取当前单据对应的出库单、出运计划单、销售订单
        List<WmsOrderTrace> orderTraces = orderTraceService.queryTrace(WmsOrderTraceDirectionEnum.ALL.getValue(),
                CollUtil.toList(BizSourceBillTypeEnum.EXPORT_ORDER.getValue(),
                        BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(),
                        BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue()),
                reqVo.getSourceOrderId());

        // 先获取当年链路中对应得出口订单
        Optional<WmsOrderTrace> latest = orderTraces.stream()
                .filter(orderTrace ->
                        BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(orderTrace.getOrderType())
                )
                .max(Comparator.comparing(WmsOrderTrace::getTraceTime));
        WmsOrderTrace exportOrderTrace = latest.get();

        // 根据当前选中的出口订单获取上下游数据
        List<WmsOrderTrace> actualOrderTraces = orderTraceService.queryTrace(WmsOrderTraceDirectionEnum.ALL.getValue(),
                CollUtil.toList(BizSourceBillTypeEnum.EXPORT_ORDER.getValue(),
                        BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(),
                        BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue()),
                exportOrderTrace.getOrderId());

        // 按优先级顺序依次尝试
        String address = tryGetAddressByOrderType(actualOrderTraces, BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue())
                .or(() -> tryGetAddressByOrderType(actualOrderTraces, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue()))
                .or(() -> tryGetAddressByOrderType(actualOrderTraces, BizSourceBillTypeEnum.EXPORT_ORDER.getValue()))
                .orElse(null);

        if (StrUtil.isNotBlank(address)) {
            baseParam.setCustomerAddress(address);
        }
        resultParam.setBaseParam(baseParam);

        // 费用信息
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(reqVo.getSourceOrderType())) {
            List<BizCost> costList = bizCostService.getCostListByBillId(reqVo.getSourceOrderId());
            for (BizCost cost : costList) {
                cost.setId(IdWorker.getId());
            }
            resultParam.setCosts(costList);
        }

        // 运输方式
        List<WmsOrderTrace> list = orderTraces.stream()
                .filter(t -> Objects.equals(t.getOrderType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())).toList();
        Long invoiceSheetId = null;
        if (CollUtil.isNotEmpty(list)) {
            WmsOrderTrace wmsOrderTrace = list.get(0);
            invoiceSheetId = wmsOrderTrace.getOrderId();
        }
        // 交易信息
        WmsDeclarationDocumentsTrade trade = initTrade(reqVo, invoiceSheetId);
        resultParam.setTrade(trade);

        // 报关要素
        WmsDeclarationDocumentsElements elements = new WmsDeclarationDocumentsElements();
        SysOrganization organization = organizationService.getById(SecurityUtil.getUser().getOrgId());
        if (ObjectUtil.isNotNull(organization)) {
            elements.setCustomsRecordNumber(organization.getCustomsCode());
        }
        resultParam.setElements(elements);

        // 唛头信息
        List<BizFileResp> markFiles = fileRelatedSearchService.getFullFileByObjId(reqVo.getSelectedSaleOrderId());
        BizExportMarkVo markVo = exportOrderBaseService.getMarkByOrderId(reqVo.getSelectedSaleOrderId(), markFiles);
        resultParam.setMark(markVo);

        return BaseResult.ofSuccess(resultParam);
    }

    @NotNull
    private WmsDeclarationDocumentsTrade initTrade(WmsDeclarationDocumentCreateParamQueryVo reqVo, Long invoiceSheetId) {
        WmsDeclarationDocumentsTrade trade = new WmsDeclarationDocumentsTrade();
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(reqVo.getSourceOrderType())) {
            BizExportOrderTrade exportOrderTrade = bizExportOrderTradeService.getTradeByExportOrdId(reqVo.getSourceOrderId());
            trade.setDestinationCountryId(exportOrderTrade.getDestinationCountryId());
            trade.setDestinationCountry(exportOrderTrade.getDestinationCountryCnName());
            trade.setDestinationPortId(exportOrderTrade.getDestinationPortId());
            trade.setDestinationPort(exportOrderTrade.getDestinationPortCnName());
            trade.setShipmentPortId(exportOrderTrade.getPortShipmentId());
            trade.setShipmentPort(exportOrderTrade.getPortShipmentCnName());
            trade.setShipmentCountryId(null);
            trade.setShipmentCountry(null);
            trade.setDeliveryDate(exportOrderTrade.getDeliveryDate());
            trade.setClauseId(exportOrderTrade.getClauseId());
            trade.setClauseName(exportOrderTrade.getClauseName());
            trade.setTradeTerm(exportOrderTrade.getTradeTerm());

            // 从出运计划单 运输方案中获取
            BizOrderTransPlanCard transPlanByBillId = orderTransPlanService.getTransPlanByBillId(invoiceSheetId);
            if (ObjectUtil.isNotEmpty(transPlanByBillId)) {
                List<BizOrderTransPlan> transPlans = transPlanByBillId.getTransPlans();
                if (CollUtil.isNotEmpty(transPlans)) {
                    trade.setTransportId(transPlans.get(0).getTransportId());
                    trade.setTransportName(transPlans.get(0).getTransportName());
                }
            }

        } else if (BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue().equals(reqVo.getSourceOrderType())) {
            // 从出运计划单基础信息中获取
            WmsInvoiceBase invoiceBase = wmsInvoiceService.getById(reqVo.getSourceOrderId());
            trade.setDestinationCountryId(invoiceBase.getDestinationCountryId());
            trade.setDestinationCountry(invoiceBase.getDestinationCountryName());
            trade.setDestinationPortId(invoiceBase.getDestinationPortId());
            trade.setDestinationPort(invoiceBase.getDestinationPortName());
            trade.setShipmentPortId(invoiceBase.getPortShipmentId());
            trade.setShipmentPort(invoiceBase.getPortShipmentName());
            trade.setShipmentCountryId(invoiceBase.getCountryId());
            trade.setShipmentCountry(invoiceBase.getCountryName());
            if (ObjectUtil.isNotNull(invoiceBase.getDeliveryDate())) {
                trade.setDeliveryDate(new Date(invoiceBase.getDeliveryDate()));
            }

            // 从出口订单 交易信息中获取
            BizExportOrderTrade exportOrderTrade = bizExportOrderTradeService.getTradeByExportOrdId(reqVo.getSelectedSaleOrderId());
            trade.setClauseId(exportOrderTrade.getClauseId());
            trade.setClauseName(exportOrderTrade.getClauseName());
            trade.setTradeTerm(exportOrderTrade.getTradeTerm());

            // 从出运计划单 运输方案中获取
            BizOrderTransPlanCard transPlanByBillId = orderTransPlanService.getTransPlanByBillId(reqVo.getSourceOrderId());
            if (ObjectUtil.isNotEmpty(transPlanByBillId)) {
                List<BizOrderTransPlan> transPlans = transPlanByBillId.getTransPlans();
                if (CollUtil.isNotEmpty(transPlans)) {
                    trade.setTransportId(transPlans.get(0).getTransportId());
                    trade.setTransportName(transPlans.get(0).getTransportName());
                }
            }
        } else if (BizSourceBillTypeEnum.PACKING_SHEET.getValue().equals(reqVo.getSourceOrderType())) {
            // 从出运计划单基础信息中获取
            WmsInvoiceBase invoiceBase = wmsInvoiceService.getById(invoiceSheetId);
            if (ObjectUtil.isNotNull(invoiceBase)) {
                trade.setDestinationCountryId(invoiceBase.getDestinationCountryId());
                trade.setDestinationCountry(invoiceBase.getDestinationCountryName());
                trade.setDestinationPortId(invoiceBase.getDestinationPortId());
                trade.setDestinationPort(invoiceBase.getDestinationPortName());
                trade.setShipmentPortId(invoiceBase.getPortShipmentId());
                trade.setShipmentPort(invoiceBase.getPortShipmentName());
                trade.setShipmentCountryId(invoiceBase.getCountryId());
                trade.setShipmentCountry(invoiceBase.getCountryName());
                if (ObjectUtil.isNotNull(invoiceBase.getDeliveryDate())) {
                    trade.setDeliveryDate(new Date(invoiceBase.getDeliveryDate()));
                }
            }

            // 从出口订单 交易信息中获取
            BizExportOrderTrade exportOrderTrade = bizExportOrderTradeService.getTradeByExportOrdId(reqVo.getSelectedSaleOrderId());
            trade.setClauseId(exportOrderTrade.getClauseId());
            trade.setClauseName(exportOrderTrade.getClauseName());
            trade.setTradeTerm(exportOrderTrade.getTradeTerm());

            // 从出运计划单 运输方案中获取
            BizOrderTransPlanCard transPlanByBillId = orderTransPlanService.getTransPlanByBillId(invoiceSheetId);
            if (ObjectUtil.isNotEmpty(transPlanByBillId)) {
                List<BizOrderTransPlan> transPlans = transPlanByBillId.getTransPlans();
                if (CollUtil.isNotEmpty(transPlans)) {
                    trade.setTransportId(transPlans.get(0).getTransportId());
                    trade.setTransportName(transPlans.get(0).getTransportName());
                }
            }
        }
        return trade;
    }

    private Optional<String> tryGetAddressByOrderType(List<WmsOrderTrace> traces, Integer orderType) {
        // 先筛选出 orderType 匹配的记录
        List<WmsOrderTrace> candidates = traces.stream()
                .filter(t -> Objects.equals(t.getOrderType(), orderType))
                .collect(Collectors.toList());

        if (candidates.isEmpty()) {
            return Optional.empty();
        }

        // 尝试找 traceTime 不为 null 的最新记录
        Optional<WmsOrderTrace> best = candidates.stream()
                .filter(t -> t.getTraceTime() != null)
                .max(Comparator.comparing(WmsOrderTrace::getTraceTime));

        // 如果没有有效的 traceTime，就取列表中的第一个（“随便取一条”）
        WmsOrderTrace selected = best.orElse(candidates.get(0));
        Long orderId = selected.getOrderId();
        if (orderId == null) {
            return Optional.empty();
        }

        // 根据不同类型获取地址
        if (ObjectUtil.equals(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue(), orderType)) {
            WmsOutboundDeliveryBase outboundDeliveryBase = outboundDeliveryBaseService.getById(orderId);
            if (outboundDeliveryBase == null) {
                return Optional.empty();
            }

            BizOrderTransPlanCard card = orderTransPlanService.getTransPlanByBillId(outboundDeliveryBase.getBillId());
            Optional<String> outboundPlanAddress = getAddressFromTransPlanCard(card);
            if (outboundPlanAddress.isPresent()) {
                return outboundPlanAddress;
            }
            // 出库单没有，通过订单朔源查询
            if (BizSourceBillTypeEnum.PACKING_SHEET.getValue().equals(outboundDeliveryBase.getSourceBillType())) {
                // 通过订单朔源 查询查询拣配包装单出运计划单id
                List<WmsOrderTrace> wmsOrderTraces = orderTraceService.queryTrace(WmsOrderTraceDirectionEnum.FORWARD.getValue(),
                        Lists.newArrayList(BizSourceBillTypeEnum.PACKING_SHEET.getValue()), outboundDeliveryBase.getBillId());
                if (CollUtil.isEmpty(wmsOrderTraces)) {
                    return Optional.empty();
                }
                Long invoiceOrderId = wmsOrderTraces.get(0).getPreOrderId();
                if (Objects.nonNull(invoiceOrderId)) {
                    // 出运计划单有运输方案,取出运计划单运输方案，合并单一定有自己的运输方案
                    BizOrderTransPlanCard invoiceOrderTransPlanCard = orderTransPlanService.getTransPlanByBillId(invoiceOrderId);
                    Optional<String> invoicePlanAddress = getAddressFromTransPlanCard(invoiceOrderTransPlanCard);
                    if (invoicePlanAddress.isPresent()) {
                        return invoicePlanAddress;
                    }
                }
            }
            if (BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue().equals(outboundDeliveryBase.getSourceBillType())) {
                // 出运计划单有运输方案,取出运计划单运输方案，合并单一定有自己的运输方案
                BizOrderTransPlanCard invoiceOrderTransPlanCard = orderTransPlanService.getTransPlanByBillId(outboundDeliveryBase.getSourceBillId());
                Optional<String> invoicePlanAddress = getAddressFromTransPlanCard(invoiceOrderTransPlanCard);
                if (invoicePlanAddress.isPresent()) {
                    return invoicePlanAddress;
                }
                // 出运计划单、工厂发货单都没有，取销售订单运输方案
                BizOrderTransPlanCard exportOrderTransPlanCard = orderTransPlanService.getTransPlanByBillId(outboundDeliveryBase.getOrderId());
                Optional<String> salePlanAddress = getAddressFromTransPlanCard(exportOrderTransPlanCard);
                if (salePlanAddress.isPresent()) {
                    return salePlanAddress;
                }
            }

        } else if (Objects.equals(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), orderType)) {
            // 获取出运计划单的运输方案
            WmsInvoiceBase invoiceBase = wmsInvoiceService.getById(orderId);
            if (invoiceBase != null) {
                BizOrderTransPlanCard invoiceOrderTransPlanCard = orderTransPlanService.getTransPlanByBillId(orderId);
                Optional<String> invoicePlanAddress = getAddressFromTransPlanCard(invoiceOrderTransPlanCard);
                if (invoicePlanAddress.isPresent()) {
                    return invoicePlanAddress;
                }

                // 出运计划单没有，则去销售订单
                BizOrderTransPlanCard saleOrderTransPlanCard = orderTransPlanService.getTransPlanByBillId(invoiceBase.getSaleId());
                Optional<String> salePlanAddress = getAddressFromTransPlanCard(saleOrderTransPlanCard);
                if (salePlanAddress.isPresent()) {
                    return salePlanAddress;
                }
            }
        } else if (Objects.equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), orderType)) {
            BizOrderTransPlanCard exportOrderTransPlanCard = orderTransPlanService.getTransPlanByBillId(orderId);
            Optional<String> salePlanAddress = getAddressFromTransPlanCard(exportOrderTransPlanCard);
            if (salePlanAddress.isPresent()) {
                return salePlanAddress;
            }
        }
        return Optional.empty();
    }

    @Nullable
    private static Optional<String> getAddressFromTransPlanCard(BizOrderTransPlanCard card) {
        if (card == null) {
            return Optional.empty();
        }
        List<BizOrderTransPlan> transPlans = card.getTransPlans();
        if (CollUtil.isNotEmpty(transPlans)) {
            BizOrderTransPlan latestPlan = transPlans.stream()
                    .filter(tran -> Objects.equals(tran.getTransportationModeId(), BizSchemeNameEnum.CUSTOMER_SHIPPING_ADDRESS.getValue()))
                    .findFirst()
                    .orElse(null);
            if (ObjectUtil.isNotNull(latestPlan)) {
                return Optional.ofNullable(latestPlan.getReceivingAddress());
            }
        }
        return Optional.empty();
    }

    public BaseResult<List<WmsDeclarationDocumentPdSettingInfo>> productSettingByPdIds(WmsDeclarationDocumentPdSettingQueryVo queryVo) {
        List<WmsDeclarationDocumentPdSettingQueryVo.PdInfo> pdInfos = queryVo.getPdInfos();
        if (CollUtil.isEmpty(pdInfos)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        List<Long> pdIds = pdInfos.stream().map(WmsDeclarationDocumentPdSettingQueryVo.PdInfo::getPdId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> pdNameMap = pdInfos.stream()
                .filter(info -> info.getPdId() != null)
                .collect(Collectors.toMap(WmsDeclarationDocumentPdSettingQueryVo.PdInfo::getPdId, WmsDeclarationDocumentPdSettingQueryVo.PdInfo::getPdName, (name1, name2) -> name1));

        List<WmsDeclarationDocumentPdSettingInfo> pdSettings = documentsElementsSettingService.buildMergedElementsResultByPdIds(pdIds, pdNameMap);
        return BaseResult.ofSuccess(pdSettings);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> newInsert(WmsDeclarationDocumentCreateVo insertVo) {
        WmsDeclarationDocumentsBase base = insertVo.getBase();
        long documentId = IdWorker.getId();
        base.setDocumentId(documentId);
        if (Objects.nonNull(base.getFollowerId())) {
            SysUser user = sysUserService.getById(base.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        if (ObjectUtil.isNull(base.getDocumentCode())) {
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.DECLARATION_DOCUMENTS, BizSourceBillTypeEnum.DECLARATION_DOCUMENTS,
                    documentId, "", userInfo.getOrgId(), userInfo.getTenantId());
            base.setDocumentCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        } else {
            base.setDocumentCode(base.getDocumentCode());
        }
        base.setDocumentDate(new Date());
        base.setSource(BizOrderSourceEnum.CREATE.getValue());
        base.setInvoiceType(BizOrderRelateTypeEnum.NORMAL.getValue());
        Boolean isSubmit = insertVo.getIsSubmit();
        if (Boolean.TRUE.equals(isSubmit)) {
            base.setDocumentStatus(BizOrderStatusEnum.COMPLETED.getValue());
        }
        base.setCreateBy(userInfo.getUserId());
        base.setCreateName(userInfo.getRealName());
        base.setCreateTime(new Date());
        base.setUpdateTime(new Date());
        base.setOrgId(userInfo.getOrgId());

        // 填充产品信息，并完善总金额
        BigDecimal totalOrderAmount = BigDecimal.ZERO;
        List<WmsDeclarationDocumentsProduct> productEntities = new ArrayList<>();

        // 无论何时，基础产品信息都需要入库
        List<WmsDeclarationOrderGenerateVo> products = insertVo.getProducts();
        for (WmsDeclarationOrderGenerateVo product : products) {
            WmsDeclarationDocumentsProduct insertProduct = new WmsDeclarationDocumentsProduct();
            BeanUtil.copyProperties(product, insertProduct);
            insertProduct.setId(IdWorker.getId());
            insertProduct.setDocumentId(documentId);
            productEntities.add(insertProduct);
        }

        // 如果是产品合并，需要保存合并产品
        if (Boolean.TRUE.equals(base.getProductMergedStatus())) {
            List<WmsDeclarationOrderGenerateVo> mergedProducts = insertVo.getMergedProducts();
            for (WmsDeclarationOrderGenerateVo mergedProduct : mergedProducts) {
                WmsDeclarationDocumentsProduct insertProduct = new WmsDeclarationDocumentsProduct();
                BeanUtil.copyProperties(mergedProduct, insertProduct);
                insertProduct.setId(IdWorker.getId());
                insertProduct.setDocumentId(documentId);
                productEntities.add(insertProduct);
                totalOrderAmount = totalOrderAmount.add(mergedProduct.getOrderAmount());
            }
        } else {
            BigDecimal productAmount = products.stream()
                    .map(WmsDeclarationOrderGenerateVo::getOrderAmount)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            totalOrderAmount = totalOrderAmount.add(productAmount);
        }

        documentsProductService.saveBatch(productEntities);

        // 获取销售添加关联信息
        String saleIds = base.getSaleIds();
        if (StrUtil.isNotBlank(saleIds)) {
            List<Long> saleIdList = StrUtil.split(saleIds, StrUtil.COMMA).stream().map(Long::parseLong).toList();
            buildSaleRels(saleIdList, documentId, userInfo);
        }

        // 填充费用信息，并完善总金额
        BizCostManageVo orderCosts = insertVo.getOrderCosts();
        orderCosts.setBillId(documentId);
        orderCosts.setBillType(BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue());
        costService.costManage(orderCosts);
        List<@Valid BizCost> addCosts = orderCosts.getAddCosts();
        if (CollUtil.isNotEmpty(addCosts)) {
            BigDecimal addCostAmount = addCosts.stream().map(BizCost::getCostAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            totalOrderAmount = totalOrderAmount.add(addCostAmount);
        }

        base.setTotalOrderAmount(totalOrderAmount);
        baseMapper.insert(base);

        // 交易信息
        WmsDeclarationDocumentsTrade trade = insertVo.getTrade();
        trade.setDocumentId(documentId);
        documentsTradeService.save(trade);

        // 报关要素
        WmsDeclarationDocumentsElements elements = insertVo.getElements();
        elements.setDocumentId(documentId);
        documentsElementsService.save(elements);

        // 包装信息
        buildAllParcelGroup(insertVo.getParcelGroups(), insertVo.getMergedParcelGroups(), base);

        // 单证要素
        buildPdSetting(insertVo.getSettings());

        // 附件信息
        BizFileReq fileReq = insertVo.getFileReq();
        sysFileService.updateFileRelated(fileReq, documentId);

        // 溯源信息
        orderTraceService.insert(BizSourceBillTypeEnum.DECLARATION_DOCUMENTS, base.getDocumentId(), base.getDocumentCode(), base.getSourceOrderId());

        return BaseResult.ofSuccess();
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


    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(WmsErrorCode.DELETE_ORDER_NOT_BE_NONE);
        }

        // 方式一：先校验（适合需要明确提示“哪些不能删”的场景）
        List<WmsDeclarationDocumentsBase> bases = baseMapper.selectBatchIds(idList); // MP 方法
        long invalidCount = bases.stream()
                .filter(item -> !BizOrderStatusEnum.UN_COMPLETED.getValue().equals(item.getDocumentStatus()))
                .count();

        if (invalidCount > 0) {
            return BaseResult.ofFail(WmsErrorCode.ONLY_ALLOW_DELETE_NOT_COMPLETE_ORDER);
        }
        // 查询是否存在子单
        doDelete(idList);

        return BaseResult.ofSuccess(idList.size());
    }

    @Transactional(rollbackFor = Exception.class)
    public void doDelete(List<Long> idList) {
        List<WmsDeclarationDocumentsBase> children = baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .in(WmsDeclarationDocumentsBase::getParentId, idList));
        if (CollUtil.isNotEmpty(children)) {
            List<Long> childrenIds = children.stream().map(WmsDeclarationDocumentsBase::getDocumentId).collect(Collectors.toList());
            idList.addAll(childrenIds);
        }

        // 执行删除（MP 的 removeByIds 是单条 SQL，安全）
        baseMapper.deleteBatchIds(idList);
        // 删除产品信息、费用信息、交易信息、报关要素、包装信息
        documentsProductService.delAllProductsWithOrderIds(idList);
        costService.deleteByBillIds(idList);
        documentsTradeService.deleteWithDocumentIds(idList);
        documentsElementsService.deleteWithDocumentIds(idList);
        documentsParcelGroupService.deleteWithDocumentIds(idList);
        // 下游单据的父级id进行调整
        orderTraceService.updateChildTraceParentId(idList);
        // 删除溯源记录
        orderTraceService.delete(idList);
        // 删除内部备注信息
        orderRemarkService.batchDeleteRemarkAfterOrderRemove(idList, BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue());
    }

    public List<WmsDeclarationDocumentsBase> getDocumentsByExportOrderIds(List<Long> idList, List<Integer> documentStatus) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(WmsDeclarationDocumentsBase.class)
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, idList)
                .in(WmsDeclarationDocumentsBase::getDocumentStatus, documentStatus)
                .eq(WmsDeclarationDocumentsBase::getSourceOrderType, BizSourceBillTypeEnum.EXPORT_ORDER.getValue()));
    }

    public void deleteUnCompletedDeclarationDocumentsByExportOrderId(Long id) {
        List<WmsDeclarationDocumentsBase> wmsDeclarationDocumentsBases = baseMapper.selectList(new LambdaQueryWrapper<>(WmsDeclarationDocumentsBase.class)
                .eq(WmsDeclarationDocumentsBase::getSourceOrderId, id)
                .eq(WmsDeclarationDocumentsBase::getSourceOrderType, BizSourceBillTypeEnum.EXPORT_ORDER.getValue()));
        if (CollUtil.isNotEmpty(wmsDeclarationDocumentsBases)) {
            List<Long> documentIds = wmsDeclarationDocumentsBases.stream().map(WmsDeclarationDocumentsBase::getDocumentId).collect(Collectors.toList());
            doDelete(documentIds);
        }
    }

    public List<WmsDeclarationDocumentsProduct> getDocumentProductsWithSaleOrderId(Long exportSaleId) {
        return documentsProductService.getDocumentProductsWithSaleOrderId(exportSaleId);
    }

    public void updateProducts(List<WmsDeclarationDocumentsProduct> hitDocumentProducts) {
        documentsProductService.updateBatchById(hitDocumentProducts, 50);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> revoke(Long documentId) {
        //
        WmsDeclarationDocumentsBase documentsBase = baseMapper.selectById(documentId);
        if (ObjectUtil.isNull(documentsBase)) {
            return BaseResult.ofFail(WmsErrorCode.CUSTOMS_DOCUMENT_NOT_EXIST);
        }
        // 必须是已完成状态
        if (!BizOrderStatusEnum.COMPLETED.getValue().equals(documentsBase.getDocumentStatus())) {
            return BaseResult.ofFail(WmsErrorCode.ONLY_ALLOW_REVOKE_COMPLETED_ORDER);
        }

        // 修改本单状态为 未完成
        documentsBase.setDocumentStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        baseMapper.updateById(documentsBase);

        // 同步修改子单状态为未完成
        if (BizOrderRelateTypeEnum.MERGE.getValue().equals(documentsBase.getInvoiceType())) {
            baseMapper.update(new LambdaUpdateWrapper<>(WmsDeclarationDocumentsBase.class)
                    .set(WmsDeclarationDocumentsBase::getDocumentStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .eq(WmsDeclarationDocumentsBase::getParentId, documentId));
        }

        // 修改关联出库单 报关单证状态为未制单
        List<WmsDeclarationDocumentsBase> children = baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .eq(WmsDeclarationDocumentsBase::getParentId, documentsBase.getDocumentId()));
        if (CollUtil.isNotEmpty(children)) {
            List<Long> sourceOrderIds = children.stream()
                    .filter(item -> BizOrderSourceEnum.GENERATE.getValue().equals(item.getSource()))
                    .map(WmsDeclarationDocumentsBase::getSourceOrderId).toList();
            outboundDeliveryBaseService.updateOutboundDeliveryDocumentStatus(sourceOrderIds, BizOrderStatusEnum.UN_COMPLETED.getValue());
        } else {
            if (BizOrderSourceEnum.GENERATE.getValue().equals(documentsBase.getSource())) {
                outboundDeliveryBaseService.updateOutboundDeliveryDocumentStatus(Collections.singletonList(documentsBase.getSourceOrderId()), BizOrderStatusEnum.UN_COMPLETED.getValue());
            }
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 根据订单id列表查询报关单证id列表
     *
     * @param orderIdList 订单id列表
     * @return 报关单证id列表
     */
    public List<Long> queryByOrderIdList(List<Long> orderIdList) {
        if (CollUtil.isEmpty(orderIdList)) {
            return Collections.emptyList();
        }
        return baseMapper.queryByOrderIdList(orderIdList);
    }
}
