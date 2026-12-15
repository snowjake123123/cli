package com.huake.erp.business.service.inq;

import com.huake.erp.business.service.inq.annotation.InqAggregateWrite;
import com.huake.erp.business.dao.inq.InqInquiryDataMapper;
import com.huake.erp.business.dao.inq.InqInquiryWriteMapper;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.inq.InqSaleInquiryProductSpuMapper;
import com.huake.erp.business.dao.inq.InqSupplierPickMapper;
import com.huake.erp.business.entity.inq.InqInquiryPerson;
import com.huake.erp.business.entity.inq.InqPurInquiryDutyRelation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiryPdCount;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.service.inq.model.InqInquiryArchives;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPersonReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryProductQueryVo;
import com.huake.erp.business.vo.req.inq.InqPurInquirySupplierReqVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryProductDetailRespVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryProductSpuBaseVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryProductSpuRecommendDetailRespVO;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryQuotationImportExportListVo;
import com.huake.erp.business.vo.resp.inq.SupplierPickVo;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.model.TypeCountPair;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.product.enums.ProductTypeEnum;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.service.SysUserQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.transaction.annotation.Propagation;

/**
 * 销售询价单询价产品SPU信息表(InqSaleInquiryProductSpu)表实体类(InqSaleInquiryProductSpu)表服务接口
 *
 * @author kimi
 * @since 2026-01-07
 */
@Service
public class InqPurInquiryProductSpuService extends ServiceImpl<InqSaleInquiryProductSpuMapper, InqSaleInquiryProductSpu> {
    @Resource
    private InqPurInquirySheetService inqPurInquirySheetService;
    @Resource
    private InqPurInquiryProductQuotationService inqPurInquiryProductQuotationService;
    @Resource
    private InqPurInquiryProductSpuRecommendService inqPurInquiryProductSpuRecommendService;
    @Resource
    private InqSaleInquiryPdCountService inqSaleInquiryPdCountService;
    @Resource
    private InqInquiryPersonService inqInquiryPersonService;
    @Resource
    private InqPurInquiryDutyRelationService inqPurInquiryDutyRelationService;
    @Resource
    private SysParamSettingService paramSettingService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private InqSupplierPickMapper inqSupplierPickMapper;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private InqChatGroupMessageService inqChatGroupMessageService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private InqSaleInquiryRelationService inqSaleInquiryRelationService;
    @Resource
    private InqPurInquirySheetPermissionQueryService inquiryAccessService;
    @Resource
    private InqInquiryWriteMapper inquiryWriteMapper;
    @Resource
    private InqInquiryDataMapper inquiryDataMapper;

    /**
     * 设置附件等信息
     *
     * @param records              询价单产品信息
     * @param inquiryProductIdList 询价单产品id
     */
    public void setAttachmentData(List<? extends InqPurInquiryProductSpuBaseVo> records, List<Long> inquiryProductIdList) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        List<Integer> objTypeList = Arrays.asList(FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType(),
                FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType(), FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType());
        List<BizFileResp> files = fileRelatedSearchService.queryFileResp(inquiryProductIdList, objTypeList);
        Map<Long, List<BizFileResp>> productIdMap = files.stream().collect(Collectors.groupingBy(BizFileResp::getObjId));
        for (InqPurInquiryProductSpuBaseVo r : records) {
            List<BizFileResp> fileRespList = productIdMap.get(r.getId());
            if (CollUtil.isEmpty(fileRespList)) {
                continue;
            }
            // 客户图片
            List<BizFileResp> bizFileResp = fileRespList.stream().filter(file -> Objects.equals(file.getObjType(), (long) FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType())).toList();
            r.setCustomerImg(CollUtil.isEmpty(bizFileResp) ? null : bizFileResp.get(0));

            // 产品图片
            bizFileResp = fileRespList.stream().filter(file -> Objects.equals(file.getObjType(), (long) FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType())).toList();
            r.setPdImg(CollUtil.isEmpty(bizFileResp) ? null : bizFileResp.get(0));
            if (Objects.nonNull(r.getPdImg())) {
                r.setPdMainPath(r.getPdImg().getFilePath());
            }

            // 附件
            List<BizFileResp> list = fileRespList.stream().filter(file -> Objects.equals(file.getObjType(), (long) FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType())).toList();
            r.setAttachmentFiles(list);
        }
        // 设置产品主图
        List<? extends InqPurInquiryProductSpuBaseVo> list = records.stream().filter(product -> Objects.nonNull(product.getPdId())).toList();
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(list, InqPurInquiryProductSpuBaseVo::getPdId, "pdMainPath");
    }

    /**
     * 公共方法：处理报价列表（过滤+设置操作标志）
     *
     * @param baseVo        父类VO（DetailRespVo/RecommendDetailRespVO均继承此类）
     * @param quotationList 待处理的报价列表
     * @param userIds       当前用户及下级
     * @param canReadOthers 是否可以查看他人价格
     * @param relationMap   关联关系映射（key: pnInfoId, value: 是否生成下游单据）
     * @return 处理后的报价列表
     */
    public void handleQuotationInfos(
            InqPurInquiryProductSpuBaseVo baseVo,
            List<InqPurInquiryProductQuotation> quotationList,
            Set<Long> userIds,
            boolean canReadOthers,
            Map<Long, Boolean> relationMap) {
        // 整卡权限、来源可见和价格可见分别判断；来源归属不会展示他人价格。
        if (!canReadOthers) {
            quotationList = quotationList.stream()
                    .filter(quotation -> Objects.isNull(quotation.getPurchaseQuoterId())
                            || userIds.contains(quotation.getPurchaseQuoterId()))
                    .toList();
        }

        // 2. 公共逻辑：给每个报价项设置operatorFlag
        quotationList.forEach(quotation -> {
            quotation.setOperatorFlag(SecurityUtil.getUser().isOrgGeneralManager()
                    || Objects.isNull(quotation.getPurchaseQuoterId())
                    || userIds.contains(quotation.getPurchaseQuoterId()));
            // 填充是否生成下游单据
            quotation.setGenerateDownstream(relationMap.getOrDefault(quotation.getId(), false));
        });
        baseVo.setQuotationInfos(quotationList);
    }

    /**
     * 采购询价单查询询价产品
     *
     * @param reqVo 筛选条件
     * @return 分页结果
     */
    public Page<InqPurInquiryProductDetailRespVo> purInquiryProductPage(InqPurInquiryProductQueryVo reqVo) {
        List<InqPurInquirySheet> heads = inquiryWriteMapper.findPurchaseHeads(List.of(reqVo.getInquiryId()));
        if (heads.size() != 1 || !inquiryAccessService.visibleIds(List.of(reqVo.getInquiryId())).contains(reqVo.getInquiryId())) {
            throw new ServiceException(InqErrorCode.E92055);
        }
        if (Objects.equals(heads.get(0).getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
            return personalProductPage(reqVo, heads.get(0));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> seeQuotationUserIds = new HashSet<>();
        Long inquiryId = reqVo.getInquiryId();
        setAuth(reqVo, user);
        // 报价信息是否隔离，系统参数控制（参数隔离开启，则只查看用户及下级用户的报价信息）
        Page<InqPurInquiryProductDetailRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());

        // 1. 初始化可查看报价的用户ID集合
        if (Boolean.FALSE.equals(paramSettingService.getBooleanValue(SysParamKeyEnum.PURCHASE_RFQ_QUOTATION_ISOLATE, user.getOrgId()))) {
            seeQuotationUserIds.addAll(CollUtil.emptyIfNull(reqVo.getSeeUserIds()));
        }

        // 2. 定义通用变量，避免重复声明
        Set<Long> inquiryProductIds;
        Page<InqPurInquiryProductDetailRespVo> productDetailRespVoPage;
        boolean isAllAuth = CollUtil.isEmpty(reqVo.getSeeUserIds());
        boolean isDutyOnlyOneStatusCondition = !isAllAuth  // 条件A：是否拥有全量权限
                && CollUtil.isNotEmpty(reqVo.getQuotationStatus())// 条件B：报价状态列表非空
                && !reqVo.getQuotationStatus().contains(NumberConstants.MINUS_ONE) // 条件C：报价状态列表没有筛选全部
                && CollUtil.intersectionDistinct(reqVo.getQuotationStatus(), CollUtil.toList(
                BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue(),
                BizInquiryProductQuotationStatusEnum.QUOTED.getValue())).size() == 1; // 条件D：报价状态的值为未报价或已报价
        // 满足以上条件需要走分支1
        // 3. 分支1：筛选特定报价状态（仅为负责人或报价人，仅筛选未报价或已报价状态）
        if (isDutyOnlyOneStatusCondition) {
            inquiryProductIds = baseMapper.queryInquiryProductByUserIds(reqVo.getSeeUserIds(), inquiryId, user.getOrgId());
            if (CollUtil.isEmpty(inquiryProductIds)) {
                return page;
            }
            reqVo.setInquiryProductIds(inquiryProductIds);
            reqVo.setIsQuota(reqVo.getQuotationStatus().contains(BizInquiryProductQuotationStatusEnum.QUOTED.getValue()));
            productDetailRespVoPage = baseMapper.queryPurInquiryProducts(page, reqVo);
        } else {
            if (CollUtil.isNotEmpty(reqVo.getSeeUserIds())) {
                inquiryProductIds = baseMapper.queryInquiryProductByUserIds(reqVo.getSeeUserIds(), inquiryId, user.getOrgId());
                if (CollUtil.isEmpty(inquiryProductIds)) {
                    return page;
                }
                reqVo.setInquiryProductIds(inquiryProductIds);
            }
            productDetailRespVoPage = baseMapper.queryPurInquiryProducts(page, reqVo);
        }

        // 5. 统一处理查询结果（消除重复逻辑）
        if (CollUtil.isEmpty(productDetailRespVoPage.getRecords())) {
            return productDetailRespVoPage;
        }
        // 填充产品关联数据（附件、负责人、报价等）
        fillProductRelatedData(productDetailRespVoPage.getRecords(), seeQuotationUserIds, reqVo, inquiryId, isAllAuth,
                user.getUserId(), true);

        return productDetailRespVoPage;
    }

    private Page<InqPurInquiryProductDetailRespVo> personalProductPage(InqPurInquiryProductQueryVo request, InqPurInquirySheet head) {
        inquiryAccessService.requirePersonal(head);
        if (request.getPageNum() == null || request.getPageNum() < 1 || request.getPageSize() == null
                || request.getPageSize() < 1 || request.getPageSize() > 100) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        Page<InqPurInquiryProductDetailRespVo> page = inquiryDataMapper.personalProducts(
                new Page<>(request.getPageNum(), request.getPageSize()), request);
        if (!page.getRecords().isEmpty()) {
            fillProductRelatedData(page.getRecords(), Set.of(), request, head.getInquiryId(), true,
                    SecurityUtil.getSimpleUser().getUserId(), false);
            page.getRecords().forEach(product -> {
                product.setOperatorFlag(true);
                product.setCanAddQuotation(true);
                product.setIsQuoted(null);
                product.setIsInquired(null);
                product.setRecommendProducts(List.of());
                product.getQuotationInfos().forEach(quotation -> quotation.setOperatorFlag(true));
            });
        }
        return page;
    }

    /**
     * 统一填充产品关联数据。
     *
     * @param includeDemandCounts 是否查询销售生成单的需求数量；手动新增单没有需求数量卡片
     */
    private void fillProductRelatedData(List<InqPurInquiryProductDetailRespVo> inquiryProducts,
                                        Set<Long> seeQuotationUserIds,
                                        InqPurInquiryProductQueryVo reqVo,
                                        Long inquiryId,
                                        boolean isAllAuth, Long userId, boolean includeDemandCounts) {
        List<Long> ids = inquiryProducts.stream().map(InqPurInquiryProductDetailRespVo::getInquiryProductId).toList();
        // 设置附件等信息
        setAttachmentData(inquiryProducts, ids);

        Map<Long, List<InqSaleInquiryPdCount>> pdCountMap = includeDemandCounts
                ? inqSaleInquiryPdCountService.pdMap(ids) : Map.of();
        // 查询负责人
        Map<Long, List<InqPurInquiryDutyRelation>> responsibleMap = inqPurInquiryDutyRelationService.responsibleMap(ids);
        // 查询推荐产品
        Map<Long, List<InqPurInquiryProductSpuRecommendDetailRespVO>> recommendProductsMap =
                inqPurInquiryProductSpuRecommendService.recommendProductsMap(ids, inquiryId);
        // 推荐产品报价信息
        List<Long> recommendIds = recommendProductsMap.values()
                .stream()
                .flatMap(List::stream)
                .map(InqPurInquiryProductSpuRecommendDetailRespVO::getId)
                .toList();
        Map<Long, List<InqPurInquiryProductQuotation>> quotationInfosMap =
                inqPurInquiryProductQuotationService.quotationInfosMap(seeQuotationUserIds,
                        CollUtil.unionAll(recommendIds, ids), reqVo.getQuotationStatus(), true);
        List<Long> quotationProductIds = quotationInfosMap.values()
                .stream()
                .flatMap(List::stream)
                .map(InqPurInquiryProductQuotation::getId)
                .toList();
        // 查询产品报价或推荐报价是否生成下游单据
        List<Long> allIds = Lists.newArrayList(quotationProductIds);
        Map<Long, Boolean> relationMap = inqSaleInquiryRelationService.countInqSaleInquiryRelationByProductQuotationIdList(allIds);
        Map<String, Map<String, Object>> permissions = inquiryAccessService.permissions(List.of(inquiryId));
        Set<Long> userIds = inquiryAccessService.currentUserIds();
        boolean allowResponsible = Boolean.TRUE.equals(paramSettingService.getBooleanValue(
                SysParamKeyEnum.PURCHASE_RFQ_QUOTATION_ISOLATE, SecurityUtil.getSimpleUser().getOrgId()));
        // 填充VO数据
        for (InqPurInquiryProductDetailRespVo detailRespVO : inquiryProducts) {
            detailRespVO.setQuotationCount(detailRespVO.convertQuotationCount());
            detailRespVO.setRecommendProductCount(detailRespVO.convertRecommendProductCount());
            Long pnInfoId = detailRespVO.getInquiryProductId();
            List<InqPurInquiryDutyRelation> relationList = responsibleMap.getOrDefault(pnInfoId, new ArrayList<>());
            Map<String, Object> permission = permissions.get(inquiryAccessService.key(PdSpuSkuEnum.SPU.getType(), pnInfoId));
            detailRespVO.setOperatorFlag(inquiryAccessService.productEditable(permission));
            detailRespVO.setCanAddQuotation(inquiryAccessService.canAdd(permission));
            if (permission != null) {
                detailRespVO.setMergeFlag(((Number) permission.get("merge_flag")).intValue());
                detailRespVO.setSaleIntervened(((Number) permission.get("sale_intervened")).intValue());
            }
            detailRespVO.setResponsiblePersons(relationList);
            List<InqPurInquiryProductQuotation> productQuotationList = quotationInfosMap.getOrDefault(pnInfoId, new ArrayList<>());
            // 处理报价列表
            handleQuotationInfos(detailRespVO, productQuotationList, userIds,
                    isAllAuth || (Boolean.TRUE.equals(detailRespVO.getOperatorFlag()) && allowResponsible), relationMap);
            detailRespVO.setPdCounts(pdCountMap.getOrDefault(pnInfoId, new ArrayList<>()));
            List<InqPurInquiryProductSpuRecommendDetailRespVO> recommendProducts = recommendProductsMap.getOrDefault(pnInfoId, new ArrayList<>());
            if (CollUtil.isNotEmpty(recommendProducts)) {
                for (InqPurInquiryProductSpuRecommendDetailRespVO recommendProduct : recommendProducts) {
                    Map<String, Object> recommendPermission = permissions.get(
                            inquiryAccessService.key(PdSpuSkuEnum.SKU.getType(), recommendProduct.getId()));
                    recommendProduct.setOperatorFlag(inquiryAccessService.productEditable(recommendPermission));
                    recommendProduct.setCanAddQuotation(inquiryAccessService.canAdd(recommendPermission));
                    List<InqPurInquiryProductQuotation> recommendQuotationInfos = quotationInfosMap.getOrDefault(recommendProduct.getId(), new ArrayList<>());
                    // 处理报价列表
                    handleQuotationInfos(recommendProduct, recommendQuotationInfos, userIds,
                            isAllAuth || (Boolean.TRUE.equals(recommendProduct.getOperatorFlag()) && allowResponsible), relationMap);
                }
            }
            detailRespVO.setRecommendProducts(recommendProducts);
        }
    }

    /**
     * 采购询价单查询询价产品
     *
     * @return
     */
    public List<InqPurInquiryProductDetailRespVo> purInquiryCanQuotaProductsList(Long purInquiryId,
                                                                                 Boolean isSelf) {
        RecordTimeUtil.task("采购询价单报价核心查询报价产品");
        RecordTimeUtil.start("权限");
        InqPurInquiryProductQueryVo reqVo = new InqPurInquiryProductQueryVo();
        reqVo.setInquiryId(purInquiryId);
        reqVo.setQuotationStatus(CollUtil.toList(
                BizInquiryProductQuotationStatusEnum.QUOTED.getValue(),
                BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue()));
        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> canQuotationUserIds = new HashSet<>();
        setAuth(reqVo, user);
        if (Boolean.TRUE.equals(isSelf)) {
            canQuotationUserIds.add(user.getUserId());
        } else {
            if (!user.isOrgGeneralManager()) {
                canQuotationUserIds.addAll(inquiryAccessService.currentUserIds());
            }
        }
        // 询价产品
        List<InqPurInquiryProductDetailRespVo> inquiryProducts =
                inquiryProductListByInquiryId(reqVo);
        if (CollUtil.isEmpty(inquiryProducts)) {
            return inquiryProducts;
        }
        RecordTimeUtil.stop();
        List<Long> ids = inquiryProducts.stream().map(InqPurInquiryProductDetailRespVo::getInquiryProductId).toList();
        RecordTimeUtil.start("数据查询");
        //产品数量
        Map<Long, List<InqSaleInquiryPdCount>> pdCountMap = inqSaleInquiryPdCountService.pdMap(ids);
        // 查询负责人
        Map<Long, List<InqPurInquiryDutyRelation>> responsibleMap = inqPurInquiryDutyRelationService.responsibleMap(ids);
        // 查询推荐产品
        Map<Long, List<InqPurInquiryProductSpuRecommendDetailRespVO>> recommendProductsMap =
                inqPurInquiryProductSpuRecommendService.recommendProductsMap(ids, reqVo.getInquiryId());
        // 推荐产品报价信息
        List<Long> recommendProductIds = recommendProductsMap.values()
                .stream()
                .flatMap(List::stream)
                .map(InqPurInquiryProductSpuRecommendDetailRespVO::getId)
                .toList();
        Map<Long, List<InqPurInquiryProductQuotation>> quotationInfosMap =
                inqPurInquiryProductQuotationService.quotationInfosMap(canQuotationUserIds,
                        CollUtil.unionDistinct(ids, recommendProductIds).stream().toList(), CollUtil.toList(0), false);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("处理数据");
        List<InqPurInquiryProductDetailRespVo> canQuotationProducts = new ArrayList<>();
        for (InqPurInquiryProductDetailRespVo detailRespVO : inquiryProducts) {
            boolean canQuota;
            Long pnInfoId = detailRespVO.getInquiryProductId();
            detailRespVO.setResponsiblePersons(responsibleMap.getOrDefault(pnInfoId, new ArrayList<>()));
            detailRespVO.setPdCounts(pdCountMap.getOrDefault(pnInfoId, new ArrayList<>()));
            List<InqPurInquiryProductQuotation> quotationInfos = quotationInfosMap.getOrDefault(pnInfoId, new ArrayList<>());
            List<InqPurInquiryProductSpuRecommendDetailRespVO> recommendProducts = recommendProductsMap.getOrDefault(pnInfoId, new ArrayList<>());
            if (CollUtil.isEmpty(quotationInfos) && CollUtil.isEmpty(recommendProducts)) {
                continue;
            }
            List<InqPurInquiryProductQuotation> canQuotaQuotations = quotationInfos.stream()
                    .filter(i -> i.canQuota() && Objects.equals(i.getIsQuoted(),
                            BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue())).toList();
            canQuota = CollUtil.isNotEmpty(canQuotaQuotations);
            detailRespVO.setQuotationInfos(canQuotaQuotations);
            List<InqPurInquiryProductSpuRecommendDetailRespVO> canQuotationRecommendProducts = new ArrayList<>();
            if (CollUtil.isNotEmpty(recommendProducts)) {
                for (InqPurInquiryProductSpuRecommendDetailRespVO recommendProduct : recommendProducts) {
                    List<InqPurInquiryProductQuotation> recommendQuotations =
                            quotationInfosMap.getOrDefault(recommendProduct.getId(), new ArrayList<>());
                    if (CharSequenceUtil.isBlank(recommendProduct.getPdCnName())
                            || CharSequenceUtil.isBlank(recommendProduct.getMeterUnitName())) {
                        continue;
                    }
                    if (CollUtil.isEmpty(recommendQuotations)) {
                        continue;
                    }
                    List<InqPurInquiryProductQuotation> canQuotaRecommendQuotations = recommendQuotations.stream()
                            .filter(i -> i.canQuota() && Objects.equals(i.getIsQuoted(),
                                    BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue())).toList();
                    canQuota = canQuota || CollUtil.isNotEmpty(canQuotaRecommendQuotations);
                    if (CollUtil.isEmpty(canQuotaRecommendQuotations)) {
                        continue;
                    }
                    recommendProduct.setQuotationInfos(canQuotaRecommendQuotations);
                    canQuotationRecommendProducts.add(recommendProduct);
                }
            }
            detailRespVO.setRecommendProducts(canQuotationRecommendProducts);
            if (canQuota) {
                canQuotationProducts.add(detailRespVO);
            }
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.printAndClear();
        return canQuotationProducts;
    }

    private void setAuth(InqPurInquiryProductQueryVo reqVo, SecurityUserInfo user) {
        Set<Long> seePdUserIds = new HashSet<>();
        //参与人
        List<InqInquiryPerson> participants = inqInquiryPersonService
                .purParticipants(CollUtil.toList(reqVo.getInquiryId()));
        Long userId = user.getUserId();
        //查询用户下级
        Set<Long> subUserIds = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
        // 用户权限控制:不是总经理、参与人或参与人的上级，则只能查看自己
        if (!user.isOrgGeneralManager()
                && participants.stream().noneMatch(item -> Objects.equals(item.getUserId(), userId)
                || subUserIds.contains(item.getUserId()))) {
            seePdUserIds.addAll(subUserIds);
            seePdUserIds.add(userId);
        }
        reqVo.setSeeUserIds(seePdUserIds);
        reqVo.setUserId(userId);
    }

    public List<InqPurInquiryProductDetailRespVo> inquiryProductListByInquiryId(InqPurInquiryProductQueryVo req) {
        Long inquiryId = req.getInquiryId();
        if (CollUtil.isNotEmpty(req.getSeeUserIds())) {
            List<InqPurInquirySheet> heads = inquiryWriteMapper.findPurchaseHeads(List.of(inquiryId));
            boolean manual = heads.size() == 1
                    && Objects.equals(heads.get(0).getSource(), InqPurInquirySourceEnum.MANUAL.getValue());
            Set<Long> inquiryProductIds = manual
                    ? inquiryAccessService.visibleParentIds(inquiryId)
                    : baseMapper.queryInquiryProductByUserIds(req.getSeeUserIds(), inquiryId, SecurityUtil.getCurrentOrgId());
            if (CollUtil.isEmpty(inquiryProductIds)) {
                return new ArrayList<>();
            }
            req.setInquiryProductIds(inquiryProductIds);
        }
        return baseMapper.queryPurInquiryProducts(req);
    }

    public BaseResult<List<TypeCountPair>> inquiryProductsSum(Long purInquiryId) {
        InqPurInquiryProductQueryVo reqVo = new InqPurInquiryProductQueryVo();
        reqVo.setInquiryId(purInquiryId);
        SecurityUserInfo user = SecurityUtil.getUser();
        setAuth(reqVo, user);
        List<TypeCountPair> data = new ArrayList<>();
        // 询价产品
        List<InqPurInquiryProductDetailRespVo> productDetailRespVOList =
                inquiryProductListByInquiryId(reqVo);
        if (CollUtil.isEmpty(productDetailRespVOList)) {
            data.add(TypeCountPair.of(-1, 0));
            data.add(TypeCountPair.of(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue(), 0));
            data.add(TypeCountPair.of(BizInquiryProductQuotationStatusEnum.QUOTED.getValue(), 0));
            data.add(TypeCountPair.of(BizInquiryProductQuotationStatusEnum.INVALID.getValue(), 0));
            return BaseResult.ofSuccess(data);
        }
        data.add(TypeCountPair.of(-1, productDetailRespVOList.size()));
        if (CollUtil.isEmpty(reqVo.getSeeUserIds())) {
            Map<Integer, List<InqPurInquiryProductDetailRespVo>> pdCountMap = productDetailRespVOList
                    .stream().collect(Collectors.groupingBy(InqPurInquiryProductDetailRespVo::getIsQuoted));
            data.add(TypeCountPair.of(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue(),
                    pdCountMap.getOrDefault(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue(), new ArrayList<>()).size()));
            data.add(TypeCountPair.of(BizInquiryProductQuotationStatusEnum.QUOTED.getValue(),
                    pdCountMap.getOrDefault(BizInquiryProductQuotationStatusEnum.QUOTED.getValue(), new ArrayList<>()).size()));
        } else {
            reqVo.setQuotationStatus(CollUtil.toList(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue()));
            reqVo.setIsQuota(false);
            List<InqPurInquiryProductDetailRespVo> unQuotedProducts = inquiryProductListByInquiryId(reqVo);
            data.add(TypeCountPair.of(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue(), unQuotedProducts.size()));
            reqVo.setQuotationStatus(CollUtil.toList(BizInquiryProductQuotationStatusEnum.QUOTED.getValue()));
            reqVo.setIsQuota(true);
            List<InqPurInquiryProductDetailRespVo> quotedProducts = inquiryProductListByInquiryId(reqVo);
            data.add(TypeCountPair.of(BizInquiryProductQuotationStatusEnum.QUOTED.getValue(), quotedProducts.size()));
        }
        data.add(TypeCountPair.of(BizInquiryProductQuotationStatusEnum.INVALID.getValue(), (int) productDetailRespVOList.stream()
                .filter(item -> Objects.equals(item.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())).count()));
        return BaseResult.ofSuccess(data);
    }

    @Transactional(rollbackFor = Exception.class)
    @InqAggregateWrite(purchase = "#p0.![purInquiryId]")
    public BaseResult<Object> assign(List<InqPurInquiryPersonReqVo> reqVos) {
        if (CollUtil.isEmpty(reqVos)) {
            return BaseResult.ofFail(InqErrorCode.E92006);
        }
        if (reqVos.stream().anyMatch(reqVo -> CollUtil.isEmpty(reqVo.getInquiryProductIds()))) {
            return BaseResult.ofFail(InqErrorCode.E92006);
        }
        InqPurInquiryPersonReqVo reqVo = reqVos.get(0);
        InqPurInquirySheet sheet = inqPurInquirySheetService.getById(reqVo.getPurInquiryId());
        BaseResult<Object> result = assignCheck(reqVo);
        if (!result.isSuccess()) {
            return result;
        }
        // 重新分配负责人
        inqPurInquiryDutyRelationService.updateDuty(reqVos);
        inqChatGroupMessageService.changeGroupMembers(sheet.getSourceOrderId());
        inqChatGroupMessageService.pushPurMessage(sheet, BizSourceBillTypeEnum.INQ_PUR_INQUIRY,
                new HashSet<>(reqVos.stream().map(InqPurInquiryPersonReqVo::getUserIds).filter(CollUtil::isNotEmpty).flatMap(List::stream).toList()),
                MessageKeyEnum.PURCHASE_INQUIRY_ASSIGN_MSG, SecurityUtil.getUser().getOriginalUser());
        return BaseResult.ofSuccess();
    }

    public BaseResult<Page<InqPurInquiryProductDetailRespVo>> assignPdList(InqPurInquiryPersonReqVo reqVo) {
        BaseResult<Object> result = assignCheck(reqVo);
        if (!result.isSuccess()) {
            return BaseResult.ofFail(result.errorCode());
        }
        Page<InqPurInquiryProductDetailRespVo> data = baseMapper.assignPdList(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        List<InqPurInquiryProductDetailRespVo> records = data.getRecords();
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(data);
        }
        Map<Long, List<InqPurInquiryDutyRelation>> responsibledMap = inqPurInquiryDutyRelationService
                .responsibleMap(records.stream().map(InqPurInquiryProductDetailRespVo::getInquiryProductId).toList());
        records.forEach(item -> item.setResponsiblePersons(responsibledMap.getOrDefault(item.getInquiryProductId(), new ArrayList<>())));
        setAttachmentData(records, records.stream().map(InqPurInquiryProductDetailRespVo::getInquiryProductId).toList());
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<Object> filterPd(InqPurInquiryPersonReqVo reqVo) {
        List<String> filterPd = baseMapper.filterPd(reqVo);
        if (CollUtil.isNotEmpty(filterPd)) {
            return BaseResult.ofFailWithArgs(InqErrorCode.E92007);
        }
        return BaseResult.ofSuccess();
    }

    private BaseResult<Object> assignCheck(InqPurInquiryPersonReqVo reqVo) {
        Long inquiryId = reqVo.getPurInquiryId();
        SecurityUserInfo user = SecurityUtil.getUser();

        InqPurInquirySheet sheet = inqPurInquirySheetService.getById(inquiryId);
        if (Objects.isNull(sheet)) {
            return BaseResult.ofFail(InqErrorCode.E92003);
        }
        if (sheet.getSheetStatus().equals(BizOrderStatusEnum.COMPLETED.getValue())) {
            return BaseResult.ofFail(InqErrorCode.E92014);
        }
        List<InqInquiryPerson> participants = inqInquiryPersonService
                .purParticipants(CollUtil.toList(reqVo.getPurInquiryId()));
        if (!user.isOrgGeneralManager() && participants.stream().noneMatch(item -> Objects.equals(item.getUserId(), user.getUserId()))) {
            return BaseResult.ofFail(InqErrorCode.E92005);
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 采购询价单-供货商查询
     * <p>
     * selType=0 且无关键词时只返回关联及相关供货商，其余按权限范围分页。
     * 产品未建档时仍允许通过产品名称匹配供货商主营产品。
     *
     * @param reqVo 查询参数
     * @return 供货商级分页
     */
    public BaseResult<Page<SupplierPickVo>> supplier(InqPurInquirySupplierReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Page<SupplierPickVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Long pdId = reqVo.getPdId();
        boolean hasProductId = JHLongUtil.isNotNullOrZero(pdId);
        if (!hasProductId) {
            reqVo.setPdId(null);
        } else if (CharSequenceUtil.isBlank(reqVo.getPdCnName())) {
            // 主营产品匹配优先用传入名称，缺省时取产品档案名称。
            PdInfoSpu pdInfoSpu = pdInfoSpuService.getById(pdId);
            if (Objects.nonNull(pdInfoSpu)) {
                reqVo.setPdCnName(pdInfoSpu.getPdCnName());
            }
        }
        reqVo.setOrgId(simpleUser.getOrgId());
        // 租户管理员/总经理等数据权限放行场景默认不加过滤，避免 ${} 空引用
        reqVo.getParams().putIfAbsent("dataScope", "");
        // 独立执行总数查询，使其经过租户和数据权限拦截，全部供货商总数无需计算分组。
        page.setSearchCount(false);
        if (page.getSize() >= 0) {
            page.setTotal(inqSupplierPickMapper.countSupplierPick(reqVo));
            if (page.getTotal() == 0 || page.getCurrent() > page.getPages()) {
                return BaseResult.ofSuccess(page);
            }
        }
        Page<SupplierPickVo> result = inqSupplierPickMapper.pageSupplierPick(page, reqVo);
        if (hasProductId) {
            fillSupplierSku(result.getRecords(), pdId);
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 补充供货商在当前产品下的sku简要信息
     */
    private void fillSupplierSku(List<SupplierPickVo> records, Long pdId) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> supplierIds = records.stream()
                .map(SupplierPickVo::getSupplierId)
                .filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(supplierIds)) {
            return;
        }
        List<PdInfoSku> skus = pdInfoSkuService.list(new LambdaQueryWrapper<PdInfoSku>()
                .select(PdInfoSku::getSupplierId, PdInfoSku::getSkuPdId, PdInfoSku::getSkuPdCode,
                        PdInfoSku::getManufacturerNo, PdInfoSku::getSupplierType)
                .eq(PdInfoSku::getPdId, pdId)
                .in(PdInfoSku::getSupplierId, supplierIds));
        if (CollUtil.isEmpty(skus)) {
            return;
        }
        Map<Long, List<SupplierPickVo.SkuPickVo>> skuMap = skus.stream().collect(Collectors.groupingBy(PdInfoSku::getSupplierId,
                Collectors.mapping(sku -> {
                    SupplierPickVo.SkuPickVo pick = new SupplierPickVo.SkuPickVo();
                    pick.setSkuPdId(sku.getSkuPdId());
                    pick.setSkuPdCode(sku.getSkuPdCode());
                    pick.setManufacturerNo(sku.getManufacturerNo());
                    pick.setSupplierType(sku.getSupplierType());
                    return pick;
                }, Collectors.toList())));
        records.forEach(r -> r.setSkuList(skuMap.getOrDefault(r.getSupplierId(), new ArrayList<>())));
    }

    public void updateProductQuoteStatus(List<Long> pdInfoIds, BizInquiryProductQuotationStatusEnum allQuotation) {
        update(new LambdaUpdateWrapper<InqSaleInquiryProductSpu>()
                .in(InqSaleInquiryProductSpu::getInquiryProductId, pdInfoIds)
                .set(InqSaleInquiryProductSpu::getIsQuoted, allQuotation.getValue()));
    }

    /**
     * 按稳定主键顺序校验并锁定询价引用的产品、供货商、SKU和包装档案。
     *
     * @param productIds  产品档案主键
     * @param supplierIds 供货商档案主键
     * @param skuIds      SKU档案主键
     * @param quotations  用于校验打印包装归属的报价行
     * @param lock        是否采用锁定读
     * @return 已验证的档案数据
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public InqInquiryArchives inquiryArchives(Collection<Long> productIds, Collection<Long> supplierIds,
                                              Collection<Long> skuIds, Collection<InqPurInquiryProductQuotation> quotations, boolean lock) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Set<Long> products = sortedIds(productIds);
        Set<Long> suppliers = sortedIds(supplierIds);
        Set<Long> skus = sortedIds(skuIds);
        InqInquiryArchives archives = new InqInquiryArchives();
        if (!products.isEmpty()) {
            inquiryDataMapper.archiveProducts(products, lock).forEach(row -> {
                requireArchiveScope(row.getTenantId(), row.getOrgId(), user);
                if (!Objects.equals(row.getPdType(), ProductTypeEnum.ON_SALE.getType())) {
                    throw new ServiceException(InqErrorCode.E92094);
                }
                archives.getProducts().put(row.getPdId(), row);
            });
            inquiryDataMapper.archiveProductUnits(products).forEach(row -> archives.getUnits().put(row.getPdId(), row));
        }
        if (!suppliers.isEmpty()) {
            inquiryDataMapper.archiveSuppliers(suppliers, lock).forEach(row -> {
                requireArchiveScope(row.getTenantId(), row.getOrgId(), user);
                if (!Objects.equals(row.getStatus(), BpStatusTypeEnum.ENABLE.getVal())) {
                    throw new ServiceException(InqErrorCode.E92094);
                }
                archives.getSuppliers().put(row.getSupplierId(), row);
            });
        }
        if (!skus.isEmpty()) {
            inquiryDataMapper.archiveSkus(skus, lock).forEach(row -> {
                requireArchiveScope(row.getTenantId(), row.getOrgId(), user);
                archives.getSkus().put(row.getSkuPdId(), row);
            });
        }
        if (!archives.getProducts().keySet().containsAll(products) || !archives.getSuppliers().keySet().containsAll(suppliers)) {
            throw new ServiceException(InqErrorCode.E92094);
        }
        if (!archives.getSkus().keySet().containsAll(skus)) {
            throw new ServiceException(InqErrorCode.E92099);
        }
        requireInquiryPackages(quotations, lock, user);
        return archives;
    }

    private void requireInquiryPackages(Collection<InqPurInquiryProductQuotation> quotations, boolean lock, SimpleUserInfo user) {
        Set<Long> ids = sortedIds(quotations.stream().map(InqPurInquiryProductQuotation::getPrintPackageId).toList());
        if (ids.isEmpty()) {
            return;
        }
        Map<Long, PdPackage> packages = inquiryDataMapper.archivePackages(ids, lock).stream()
                .collect(Collectors.toMap(PdPackage::getPackageId, Function.identity()));
        for (InqPurInquiryProductQuotation quotation : quotations) {
            if (!JHLongUtil.isNotNullOrZero(quotation.getPrintPackageId())) {
                continue;
            }
            PdPackage pack = packages.get(quotation.getPrintPackageId());
            if (pack == null || !Objects.equals(pack.getRelatedType(), PdSpuSkuEnum.SKU.getType())
                    || !JHLongUtil.isNotNullOrZero(quotation.getSkuPdId()) || !Objects.equals(pack.getPdId(), quotation.getSkuPdId())
                    || !Objects.equals(pack.getTenantId(), user.getTenantId())) {
                throw new ServiceException(InqErrorCode.E92099);
            }
        }
    }

    private Set<Long> sortedIds(Collection<Long> values) {
        Set<Long> ids = new TreeSet<>();
        values.stream().filter(JHLongUtil::isNotNullOrZero).forEach(ids::add);
        return ids;
    }

    private void requireArchiveScope(Long tenantId, Long orgId, SimpleUserInfo user) {
        if (!Objects.equals(tenantId, user.getTenantId()) || !Objects.equals(orgId, user.getOrgId())) {
            throw new ServiceException(InqErrorCode.E92099);
        }
    }

    public InqSaleInquiryProductSpu queryDetailById(Long inquiryProductId) {
        return baseMapper.queryDetailById(inquiryProductId);
    }

    public List<InqPurInquiryQuotationImportExportListVo> queryPdAndQuotation(Set<Long> inquiryProductIds,
                                                                              Set<Long> seePdAndQuotationUserIds,
                                                                              Long inquiryId,
                                                                              boolean isNeedFilterInvalid) {
        return baseMapper.queryPdAndQuotation(inquiryProductIds, seePdAndQuotationUserIds, inquiryId, isNeedFilterInvalid);
    }
}
