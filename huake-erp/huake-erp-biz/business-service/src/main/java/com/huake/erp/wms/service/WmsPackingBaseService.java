package com.huake.erp.wms.service;


import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizGiveawayOrderBase;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.pd.BizProductPackSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizSchemeNameEnum;
import com.huake.erp.business.enums.WmsOrderTraceDirectionEnum;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.service.BizGiveawayOrderBaseService;
import com.huake.erp.business.service.BizSaleOrderService;
import com.huake.erp.business.service.pd.BizProductPackSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductAmountVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductSelectVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.service.BizOrderPreAuthorizeService;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BizOrderPreAuthorizeVo;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.vo.resp.CrmCustomerVo;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.follower.service.FollowerOrderService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysBrand;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoInventory;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.product.service.PdInfoInventoryService;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysBrandService;
import com.huake.erp.system.service.SysGeographicalCountryService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wms.api.dto.AllocatedInventoryDetailRespDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryWarehouseBatchQueryReqDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryWarehouseRespDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.PickConfirmReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.dao.WmsPackingBaseMapper;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsOrderRemark;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.entity.WmsOutQualityInspection;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProduct;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProductSku;
import com.huake.erp.wms.entity.WmsOutQualityInspectionSourceProducer;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProductSku;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.entity.WmsPackingParcel;
import com.huake.erp.wms.entity.WmsPackingParcelGroup;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.entity.WmsPackingProductSkuInfo;
import com.huake.erp.wms.enums.WmsCheckStatusEnum;
import com.huake.erp.wms.enums.WmsInspectionTypeEnum;
import com.huake.erp.wms.enums.WmsPackingStatusEnum;
import com.huake.erp.wms.internal.model.PackingPickSagaContext;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.util.WmsAllocatedPositionUtil;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentBaseGenerateVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentGenerateVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentProductGenerateVo;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentTradeGenerateVo;
import com.huake.erp.wms.vo.req.WmsOutQualityInspectionVo;
import com.huake.erp.wms.vo.req.WmsOutboundDeliveryGenerateVo;
import com.huake.erp.wms.vo.req.WmsPackingGenerateReq;
import com.huake.erp.wms.vo.req.WmsPackingInspectionReq;
import com.huake.erp.wms.vo.req.WmsPackingProductTempVo;
import com.huake.erp.wms.vo.req.WmsPackingUpdateParcelGroup;
import com.huake.erp.wms.vo.req.WmsPackingUpdateReq;
import com.huake.erp.wms.vo.req.WmsProductParcelGroupRelation;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryDetailRespVo;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventorySkuTabRespVo;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryWarehouseRespVo;
import com.huake.erp.wms.vo.resp.WmsMobilePackingPdParcelsResp;
import com.huake.erp.wms.vo.resp.WmsPackingAllocationCheckRespVo;
import com.huake.erp.wms.vo.resp.WmsPackingDetailResp;
import com.huake.erp.wms.vo.resp.WmsPackingLabelingDo;
import com.huake.erp.wms.vo.resp.WmsPackingLabelingResp;
import com.huake.erp.wms.vo.resp.WmsPackingMarkVo;
import com.huake.erp.wms.vo.resp.WmsPackingPageVo;
import com.huake.erp.wms.vo.resp.WmsPackingProductBaseResp;
import com.huake.erp.wms.vo.resp.WmsPackingProductResp;
import com.huake.erp.wms.vo.resp.WmsPackingProductsAndParcelsResp;
import com.huake.erp.wms.vo.search.WmsPackingQueryReq;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;


/**
 * 拣配包装单基础信息表(WmsPackingBase)表服务实现类
 *
 * @author jiangzc
 * @since 2023-04-28
 */

@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.PACKING_SHEET, dataCode = "packing")
@FileObjTypeData(objType = {FileObjTypeEnum.WSM_PACKING})
public class WmsPackingBaseService extends ServiceImpl<WmsPackingBaseMapper, WmsPackingBase>
        implements IBizPrintService, IFileObjService {

    /**
     * 送检批次拆行参与的仓库类型：标准、赠品、次品仓（工厂直发仓为直发，不参与送检）。
     */
    private static final List<Integer> INSPECTION_SPLIT_WAREHOUSE_TYPES = List.of(
            WarehouseTypeEnum.STANDARD.getValue(), WarehouseTypeEnum.GIVEAWAYS.getValue(),
            WarehouseTypeEnum.DEFECTIVE.getValue());

    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;

    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private WmsPackingProductService packingProductService;
    @Resource
    private WmsPackingParcelGroupService packingParcelGroupService;
    @Resource
    private WmsPackingParcelGroupRelationService packingParcelRelationService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private PdInfoInventoryService pdInfoInventoryService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private WmsOutQualityInspectionService outQualityInspectionService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private WmsBatchSwitchService batchSwitchService;
    @Resource
    private WmsOutboundDeliveryGenerateService wmsOutboundDeliveryGenerateService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private WmsInvoiceService wmsInvoiceService;
    @Resource
    private WmsInvoiceAllocationSupport invoiceAllocationSupport;
    @Resource
    private WmsInvoiceProductService invoiceProductService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private BizExportOrderProductService exportOrderProductService;
    @Resource
    private BizGiveawayOrderBaseService giveawayOrderBaseService;
    @Resource
    private WmsDeclarationDocumentsGenerateService wmsDeclarationDocumentsGenerateService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private SysGeographicalCountryService sysGeographicalCountryService;
    @Resource
    private SysBrandService brandService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private CrmCustomerBaseService customerBaseService;
    @Resource
    private WmsInvoiceQueryService invoiceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private WmsPackingProductSkuService packingProductSkuService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private WmsOutboundDeliveryBaseService outboundDeliveryBaseService;
    @Resource
    private BizProductPackSnapshotService bizPdPackageSnapshotService;
    @Resource
    private BizSaleOrderService saleOrderService;
    @Resource
    private BizProductSpuSnapshotService spuSnapshotService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private FollowerOrderService followerOrderService;
    @Resource
    private WmsPackingProductService wmsPackingProductService;
    @Resource
    private BizOrderPreAuthorizeService preAuthorizeService;
    @Resource
    private WmsPackingOperationLockService packingOperationLockService;
    @Resource
    private PackingPickSagaService packingPickSagaService;

    /**
     * 列表查询
     *
     * @param queryReq 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<WmsPackingPageVo>> getWmsPackingPageList(WmsPackingQueryReq queryReq) {
        if (ObjectUtil.isNotNull(queryReq.getOrderTimeEnd())) {
            queryReq.setOrderTimeEnd(DateUtil.endOfDay(queryReq.getOrderTimeEnd()));
        }
        queryReq.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<WmsPackingPageVo> page = new Page<>(queryReq.getPageNum(), queryReq.getPageSize());
        if (CollUtil.isNotEmpty(queryReq.getFactoryDirectList()) && queryReq.getFactoryDirectList().size() == 1) {
            if (queryReq.getFactoryDirectList().contains(NumberConstants.ZERO)) {
                queryReq.setIsFactoryDirect(Boolean.FALSE);
            } else if (queryReq.getFactoryDirectList().contains(NumberConstants.ONE)) {
                queryReq.setIsFactoryDirect(Boolean.TRUE);
            }
        }
        if (CollUtil.isNotEmpty(queryReq.getCarrierIds()) && queryReq.getCarrierIds().contains(-1L)) {
            queryReq.setIsEmptyCarrier(Boolean.TRUE);
        }
        Page<WmsPackingPageVo> wmsPackingPageList = baseMapper.getWmsPackingPageList(queryReq, page);
        List<WmsPackingPageVo> records = wmsPackingPageList.getRecords();
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(wmsPackingPageList);
        }
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale());
        // 填充 销售订单单号及销售订单创建人
        List<Long> list = records.stream().map(WmsPackingPageVo::getPackingId).toList();
        List<WmsPackingProduct> wmsPackingProducts = packingProductService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<WmsPackingProduct>().in(WmsPackingProduct::getPackingId, list));
        Map<Long, List<WmsPackingProduct>> packingProductMap = wmsPackingProducts.stream().collect(Collectors.groupingBy(WmsPackingProduct::getPackingId));
        records.forEach(vo -> {
            List<WmsPackingProduct> products = packingProductMap.get(vo.getPackingId());
            String saleOrderCodeStr = products.stream().map(WmsPackingProduct::getSaleOrderCode).distinct().collect(Collectors.joining(","));
            vo.setSaleOrderCode(saleOrderCodeStr);
            String salePreparedNameStr = products.stream().map(WmsPackingProduct::getSalePreparedName).distinct().collect(Collectors.joining(","));
            vo.setSalePreparedName(salePreparedNameStr);
            if (Objects.equals(vo.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                vo.setCreateName(systemCreator);
            }
        });

        return BaseResult.ofSuccess(wmsPackingPageList);
    }

    /**
     * 根据拣配包装单id获取相关包裹信息（产品和包裹）
     *
     * @param packingId 拣配包装单id
     * @return 产品信息列表
     */
    public BaseResult<WmsPackingProductsAndParcelsResp> findProductsAndParcelGroups(Long packingId) {
        WmsPackingProductsAndParcelsResp req = new WmsPackingProductsAndParcelsResp();
        req.setProducts(buildProducts(packingId));

        List<WmsPackingUpdateParcelGroup> parcelGroups = baseMapper.findParcelGroupsByPackingId(packingId);
        req.setParcels(parcelGroups);
        return BaseResult.ofSuccess(req);
    }

    @NotNull
    private List<WmsPackingProductResp> buildProducts(Long packingId) {
        List<WmsPackingProductResp> productResps = getWmsPackingProductResps(packingId);
        // skuPdIds
        Map<Long, List<WmsPackingProductSkuInfo>> skuMap = Collections.emptyMap();
        List<Long> packingProductIds = productResps.stream().map(WmsPackingProductResp::getPackingProductId).toList();
        if (CollUtil.isNotEmpty(packingProductIds)) {
            List<WmsPackingProductSkuInfo> skuInfos = packingProductSkuService.getSukInfosByPackingProductIds(packingProductIds);
            if (CollUtil.isNotEmpty(skuInfos)) {
                skuMap = skuInfos.stream()
                        .collect(Collectors.groupingBy(
                                WmsPackingProductSkuInfo::getPackingProductId,
                                Collectors.toList()
                        ));
            }
        }

        // 包装快照信息
        Map<Long, BizProductPackSnapshot> snapshotMap = Collections.emptyMap();
        List<Long> packageSnapshotIds = productResps.stream().map(WmsPackingProductResp::getPackageSnapshotId).filter(Objects::nonNull).toList();
        if (CollUtil.isNotEmpty(packageSnapshotIds)) {
            List<BizProductPackSnapshot> snapshots = bizPdPackageSnapshotService.getBaseMapper().selectByIds(packageSnapshotIds);
            snapshotMap = snapshots.stream().collect(Collectors.toMap(BizProductPackSnapshot::getPdPackageSnapshotId, Function.identity()));
        }

        for (WmsPackingProductResp productResp : productResps) {
            // 设置 skuPdIds
            List<WmsPackingProductSkuInfo> skus = skuMap.getOrDefault(productResp.getPackingProductId(), Collections.emptyList());
            productResp.setSkuPdIds(skus.stream().map(WmsPackingProductSkuInfo::getSkuPdId).toList());

            // 设置 packageCount & packageUnit
            Long packageSnapshotId = productResp.getPackageSnapshotId();
            BizProductPackSnapshot snapshot = snapshotMap.get(packageSnapshotId);
            if (snapshot != null) {
                productResp.setPackageCount(snapshot.getPackageCount());
                productResp.setPackageUnit(snapshot.getPackageUnit());
            }
        }
        return productResps;
    }

    public List<WmsPackingProductResp> getWmsPackingProductResps(Long packingId) {
        List<WmsPackingProductResp> products = baseMapper.findProductByPackingId(packingId);
        // 设置产品主图
        List<Long> pdIds = products.stream().map(WmsPackingProductResp::getPdId).distinct().toList();
        Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        for (WmsPackingProductResp product : products) {
            product.setPdMainPath(pdImgAlbumRelationMap.getOrDefault(product.getPdId(), StringUtils.EMPTY));
        }
        return products;
    }

    /**
     * 根据包裹id获取相关产品信息列表
     *
     * @param parcelGroupId 包裹id
     * @return 产品信息列表
     */
    public BaseResult<List<WmsPackingProductBaseResp>> findProductByParcelGroupId(Long parcelGroupId) {
        List<WmsPackingProductBaseResp> productBaseResps = baseMapper.findProductByParcelGroupId(parcelGroupId);
        if (CollUtil.isEmpty(productBaseResps)) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        // 设置产品主图
        List<Long> pdIds = productBaseResps.stream().map(WmsPackingProductBaseResp::getPdId).distinct().toList();
        Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        for (WmsPackingProductBaseResp product : productBaseResps) {
            product.setPdMainPath(pdImgAlbumRelationMap.getOrDefault(product.getPdId(), StringUtils.EMPTY));
        }

        return BaseResult.ofSuccess(productBaseResps);
    }

    /**
     * 根据拣配包装单id获取相关唛头信息
     *
     * @param packingId 包裹id
     * @return 唛头信息
     */
    public BizExportMarkVo findMarksInfos(Long packingId) {
        WmsPackingBase packingBase = getById(packingId);
        return getMarkVo(packingBase.getMarkSourceOrderId(), packingBase);
    }

    /**
     * 获取拣配包装单详情
     *
     * @param packingId 拣配包装单id
     * @return 获取拣配包装单对象
     */
    public BaseResult<WmsPackingDetailResp> detail(Long packingId) {
        log.info("查询拣配包装单详情，packingId：{}", packingId);
        // 1. 读取主表并回填跟单人、系统创建人显示名。
        WmsPackingDetailResp detailResp = new WmsPackingDetailResp();

        WmsPackingBase packingBase = baseMapper.selectById(packingId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(packingBase)
                || !Objects.equals(packingBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_NOT_EXIST);
        }
        if (Objects.nonNull(packingBase.getFollowerId())) {
            SysUser user = sysUserService.getById(packingBase.getFollowerId());
            packingBase.setFollowerName(Objects.nonNull(user) ? user.getRealName() : StringUtils.EMPTY);
        }
        if (Objects.equals(packingBase.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale());
            packingBase.setCreateName(systemCreator);
        }
        detailResp.setPackingBase(packingBase);

        // 2. 组装产品、包裹与物流唛头信息返回。
        detailResp.setProducts(buildProducts(packingId));
        List<WmsPackingUpdateParcelGroup> parcelGroups = baseMapper.findParcelGroupsByPackingId(packingId);
        detailResp.setParcels(parcelGroups);

        //判断来源是内销还是
        Long markSourceOrderId = packingBase.getMarkSourceOrderId();
        if (ObjectUtil.isNotEmpty(markSourceOrderId)) {
            BizExportMarkVo markVo = getMarkVo(markSourceOrderId, packingBase);
            detailResp.setLogistics(markVo);
        }

        log.info("查询拣配包装单详情完成，packingId：{}", packingId);
        return BaseResult.ofSuccess(detailResp);
    }

    /**
     * 获取拣配包装单箱体标签
     *
     * @param packingId 拣配包装单id
     * @return 拣配包装单箱体打印反参列表
     */
    public BaseResult<List<WmsPackingLabelingResp>> labeling(Long packingId) {
        log.info("查询拣配包装单箱体标签，packingId：{}", packingId);
        // 1. 按包裹维度合并明细行，并预取销售订单制单人姓名。
        List<WmsPackingLabelingDo> wmsPackingLabelingDos = baseMapper.selectParcelPdsByPackingId(packingId);
        //根据包裹进行合并，确定发货件数字段数值
        Map<Long, List<WmsPackingLabelingDo>> parcelDimensionMap = wmsPackingLabelingDos.stream()
                .filter(i -> Objects.nonNull(i.getParcelGroupId()))
                .sorted(Comparator.comparing(WmsPackingLabelingDo::getParcelGroupCode))
                .collect(Collectors.groupingBy(WmsPackingLabelingDo::getParcelGroupId, Collectors.toList()));
        Map<Long, String> orderCreateNames = getOrderCreateNames(wmsPackingLabelingDos);
        int size = parcelDimensionMap.size();
        int i = 1;
        List<WmsPackingLabelingResp> result = new ArrayList<>();
        // 2. 逐包裹按产品合并数量与销售订单信息，组装箱体标签。
        for (Map.Entry<Long, List<WmsPackingLabelingDo>> longListEntry : parcelDimensionMap.entrySet()) {
            //根据产品名称进行合并
            List<WmsPackingLabelingDo> value = longListEntry.getValue();
            Map<String, List<WmsPackingLabelingDo>> pdDimensionMap = value.stream()
                    .collect(Collectors.groupingBy(WmsPackingLabelingDo::getPdId, Collectors.toList()));
            for (Map.Entry<String, List<WmsPackingLabelingDo>> stringListEntry : pdDimensionMap.entrySet()) {
                WmsPackingLabelingResp resp = new WmsPackingLabelingResp();
                WmsPackingLabelingDo publicUsePdInfo = stringListEntry.getValue().get(0);
                resp.setPdName(publicUsePdInfo.getPdName());
                BigDecimal reduce = stringListEntry.getValue().stream().map(WmsPackingLabelingDo::getPackingNum)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                resp.setPdCount(reduce);
                resp.setBillCode(publicUsePdInfo.getBillCode());
                resp.setCreateName(publicUsePdInfo.getPackingCreateName());
                resp.setDescription(size + " - " + i);
                ArrayList<String> orderCodeList = new ArrayList<>();
                ArrayList<String> orderCreateNameList = new ArrayList<>();
                //遍历该产品所在的所有的销售订单信息，拼接为字符串
                for (WmsPackingLabelingDo wmsPackingLabelingDo : stringListEntry.getValue()) {
                    String saleOrderCode = wmsPackingLabelingDo.getSaleOrderCode();
                    orderCodeList.add(saleOrderCode);
                    String saleOrderCreateName = orderCreateNames.get(wmsPackingLabelingDo.getSaleOrderId());
                    orderCreateNameList.add(saleOrderCreateName);
                }
                resp.setSaleOrderCodes(StringUtils.join(orderCodeList, ","));
                resp.setSaleOrderCreateNames(StringUtils.join(orderCreateNameList, ","));
                result.add(resp);
            }
            i++;
        }
        log.info("查询拣配包装单箱体标签完成，packingId：{}，labelCount：{}", packingId, result.size());
        return BaseResult.ofSuccess(result);
    }

    private Map<Long, String> getOrderCreateNames(List<WmsPackingLabelingDo> wmsPackingLabelingDos) {
        List<Long> saleOrderIds = wmsPackingLabelingDos.stream().map(WmsPackingLabelingDo::getSaleOrderId).toList();
        List<Integer> saleOrderTypes = wmsPackingLabelingDos.stream().map(WmsPackingLabelingDo::getSaleOrderType).distinct().toList();
        Map<Long, String> map = new HashMap<>();
        if (saleOrderTypes.contains(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            List<BizDomesticOrderBase> bizDomesticOrderBases = domesticOrderBaseService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<BizDomesticOrderBase>().in(BizDomesticOrderBase::getOrderId, saleOrderIds));
            Map<Long, String> domesticCreateName = bizDomesticOrderBases.stream()
                    .collect(Collectors.toMap(BizDomesticOrderBase::getOrderId, BizDomesticOrderBase::getPreparedName));
            map.putAll(domesticCreateName);
        }
        if (saleOrderTypes.contains(BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            List<BizExportOrderBase> bizExportOrderBases = exportOrderBaseService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<BizExportOrderBase>().in(BizExportOrderBase::getId, saleOrderIds));
            Map<Long, String> exportCreateName = bizExportOrderBases.stream()
                    .collect(Collectors.toMap(BizExportOrderBase::getId, BizExportOrderBase::getCreateName));
            map.putAll(exportCreateName);
        }

        if (saleOrderTypes.contains(BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue())) {
            List<BizGiveawayOrderBase> giveawayOrderBases = giveawayOrderBaseService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<BizGiveawayOrderBase>().in(BizGiveawayOrderBase::getOrderId, saleOrderIds));
            Map<Long, String> giveawayCreateName = giveawayOrderBases.stream()
                    .collect(Collectors.toMap(BizGiveawayOrderBase::getOrderId, BizGiveawayOrderBase::getCreateName));
            map.putAll(giveawayCreateName);
        }
        return map;
    }

    public BizExportMarkVo getMarkVo(Long markSourceOrderId, WmsPackingBase packingBase) {
        List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjId(markSourceOrderId);
        BizExportMarkVo markVo;
        if (ObjectUtil.equals(packingBase.getMarkSourceOrderType(),
                BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue())) {
            BizGiveawayOrderBase orderBase = giveawayOrderBaseService.getById(markSourceOrderId);
            markVo = giveawayOrderBaseService.getGiveawayMarks(orderBase.getOrderId(), files,
                    orderBase.getSaleOrderId());
        } else {
            markVo = exportOrderBaseService.getMarkByOrderId(markSourceOrderId, files);
        }
        return markVo;
    }

    /**
     * 生成拣配包装单
     *
     * @param generateReq 拣配包装单生成入参
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> generatePackingInfo(WmsPackingGenerateReq generateReq) {
        saleQuantityGate.holdInvoices(List.of(generateReq.getSourceInfo().getSourceOrderId()));
        log.info("Invoice Generate Packing order start，source id: {}", generateReq.getSourceInfo().getSourceOrderId());
        // 1. 初始化包装单主表并按单据编码规则生成单号。
        WmsPackingBase base = new WmsPackingBase();
        BeanUtil.copyProperties(generateReq.getSourceInfo(), base);
        // 预生成拣配包装单 ID：单据编码规则与产品行、溯源信息需在落库前引用新单主键
        long packingId = IdWorker.getId();
        base.setPackingId(packingId);
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PACKING_SHEET, BizSourceBillTypeEnum.PACKING_SHEET,
                packingId, "", user.getOrgId(), user.getTenantId());
        base.setBillCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        base.setBillDate(new Date());
        base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        base.setPurchaseTypeName(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getDesc());

        base.setCreateTime(System.currentTimeMillis());
        base.setUpdateTime(System.currentTimeMillis());
        base.setOrgId(user.getOrgId());
        base.setIsFactoryDirect(generateReq.getSourceInfo().getIsFactoryDirect());

        // 产品信息的检验状态
        List<WmsPackingGenerateReq.ProductInfo> productInfos = generateReq.getProductInfos();
        base.setCreateBy(CommonConstants.SYSTEM_BY);
        // 设置制单人信息
        base.setPreparedBy(CommonConstants.SYSTEM_BY);
        //获取所有的产品订单信息
        List<Long> pdIds = productInfos.stream().map(WmsPackingGenerateReq.ProductInfo::getPdId).toList();
        //获取基于SPU的库存相关信息
        List<PdInfoInventory> inventoryList = pdInfoInventoryService.getInventoryByPdIds(pdIds);

        // 获取产品对应的包装快照信息
        Map<Integer, List<WmsPackingGenerateReq.ProductInfo>> saleOrderMap = productInfos.stream()
                .collect(Collectors.groupingBy(WmsPackingGenerateReq.ProductInfo::getSaleOrderType));
        Map<String, Long> saleOrderPdPackageSnapshot = saleOrderService.getSaleOrderPdPackageSnapshot(saleOrderMap);

        // 2. 批量保存产品 SPU/SKU 信息后落库主表。
        saveBatchProductInfo(base, productInfos, inventoryList, saleOrderPdPackageSnapshot);

        // 3. 落库主表并补全单据溯源、备注传递信息。
        baseMapper.insert(base);
        log.info("Generate Packing order Success，order id: {}", base.getPackingId());

        //添加单据溯源信息
        orderTraceService.insert(BizSourceBillTypeEnum.PACKING_SHEET, packingId, base.getBillCode(),
                generateReq.getSourceInfo().getSourceOrderId());

        //增加备注传递信息保存
        List<WmsOrderRemark> remarks = new ArrayList<>();
        wmsOrderRemarkService.orderSaveAddRemark(base.getPackingId(), base.getBillCode(), remarks);
        return BaseResult.ofSuccess(packingId);
    }

    /**
     * 新增拣配包装单的产品信息
     *
     * @param base          包装单信息
     * @param productInfos  产品信息
     * @param inventoryList 库存信息
     */
    private void saveBatchProductInfo(WmsPackingBase base, List<WmsPackingGenerateReq.ProductInfo> productInfos,
                                      List<PdInfoInventory> inventoryList, Map<String, Long> saleOrderPdPackageSnapshot) {
        // 产品检验状态
        Map<Long, PdInfoInventory> inventoryMap = inventoryList.stream()
                .collect(Collectors.toMap(PdInfoInventory::getPdId, Function.identity()));
        // 获取所有入库的产品信息
        Map<String, WmsPackingGenerateReq.ProductInfo> productSpuMap =
                productInfos.stream().collect(Collectors.toMap(this::buildPackingProductGroupKey, Function.identity()));

        List<WmsPackingProduct> insertBatchSpuList = new ArrayList<>();
        List<WmsPackingProductSkuInfo> insertBatchSkuList = new ArrayList<>();

        for (Map.Entry<String, WmsPackingGenerateReq.ProductInfo> entry : productSpuMap.entrySet()) {
            WmsPackingGenerateReq.ProductInfo productInfo = entry.getValue();
            // 新增产品spu信息
            WmsPackingProduct packingProduct = new WmsPackingProduct();
            BeanUtil.copyProperties(productInfo, packingProduct);
            packingProduct.setSpuSnapshotId(productInfo.getSpuSnapshotId());
            // 预生成产品行 ID：SKU 明细行需在批量落库前引用产品行主键建立关联
            packingProduct.setPackingProductId(IdWorker.getId());
            packingProduct.setPackingId(base.getPackingId());
            packingProduct.setSalePreparedName(productInfo.getSalePreparedName());
            packingProduct.setPackingStatus(WmsPackingStatusEnum.UN_PACKING.getValue());

            List<WmsPackingGenerateReq.ProductSkuInfo> skuList = productInfo.getSkuList();
            // 工厂直发数量
            BigDecimal factoryNum = skuList.stream().map(WmsPackingGenerateReq.ProductSkuInfo::getDirectDeliveryNum).reduce(BigDecimal.ZERO, BigDecimal::add);
            packingProduct.setDirectDeliveryNum(factoryNum);
            // 非工厂直发数量
            BigDecimal nonFactoryNum = skuList.stream().map(WmsPackingGenerateReq.ProductSkuInfo::getNonDirectDeliveryNum)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            packingProduct.setNonDirectDeliveryNum(nonFactoryNum);
            // 发货数量
            BigDecimal sendNum = skuList.stream().map(WmsPackingGenerateReq.ProductSkuInfo::getSendNum).reduce(BigDecimal.ZERO, BigDecimal::add);
            packingProduct.setSendNum(sendNum);
            if (factoryNum.compareTo(sendNum) == 0) {
                packingProduct.setOutWarehouseType(WmsInspectionTypeEnum.FREE_INSPECTION.getValue());
            }
            PdInfoInventory pdInfoInventory = inventoryMap.get(productInfo.getPdId());
            if (Objects.nonNull(pdInfoInventory)) {
                Integer outWarehouseType = pdInfoInventory.getOutWarehouseType();
                packingProduct.setOutWarehouseType(Objects.isNull(outWarehouseType)
                        ? WmsInspectionTypeEnum.FREE_INSPECTION.getValue() : outWarehouseType);
                if (WmsInspectionTypeEnum.PART_INSPECTION.getValue().equals(outWarehouseType)) {
                    packingProduct.setProportion(pdInfoInventory.getOutWarehouseProportion());
                }
            }

            // 填充 产品包装快照id
            String join = CharSequenceUtil.join(":", productInfo.getSaleOrderId(), productInfo.getSaleOrderType(),
                    productInfo.getPdId(), productInfo.getSpuSnapshotId());
            if (saleOrderPdPackageSnapshot.containsKey(join)) {
                packingProduct.setPackageSnapshotId(saleOrderPdPackageSnapshot.get(join));
            }

            insertBatchSpuList.add(packingProduct);

            // 新增产品sku信息
            for (WmsPackingGenerateReq.ProductSkuInfo skuInfo : skuList) {
                WmsPackingProductSkuInfo insertSkuInfo = new WmsPackingProductSkuInfo();
                BeanUtil.copyProperties(skuInfo, insertSkuInfo);
                insertSkuInfo.setSkuSnapshotId(skuInfo.getSkuSnapshotId());
                insertSkuInfo.setPackingProductId(packingProduct.getPackingProductId());
                insertBatchSkuList.add(insertSkuInfo);
            }
        }

        // 批量新增产品信息
        if (CollUtil.isNotEmpty(insertBatchSpuList)) {
            packingProductService.saveBatch(insertBatchSpuList);
            packingProductSkuService.saveBatch(insertBatchSkuList);

            //根据产品信息设置产品的检验状态
            base.setCheckStatus(WmsCheckStatusEnum.UN_INSPECTION.getValue());
            if (insertBatchSpuList.stream().allMatch(info ->
                    Objects.equals(info.getOutWarehouseType(), WmsInspectionTypeEnum.FREE_INSPECTION.getValue()))) {
                base.setCheckStatus(WmsCheckStatusEnum.EXEMPT_INSPECTION.getValue());
            }
        }
    }

    private String buildPackingProductGroupKey(WmsPackingGenerateReq.ProductInfo productInfo) {
        return CharSequenceUtil.join(":",
                productInfo.getSaleOrderId(),
                productInfo.getSaleOrderType(),
                productInfo.getPdId(),
                productInfo.getSpuSnapshotId());
    }

    /**
     * 修改拣配包装单
     *
     * @param updateReq            拣配包装单修改入参
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsPackingBase.class, ids = "#updateReq.base.packingId", statusColumn = "bill_status")
    public BaseResult<Object> updatePackingInfo(WmsPackingUpdateReq updateReq) {
        saleQuantityGate.holdPackings(List.of(updateReq.getBase().getPackingId()));

        log.info("修改拣配包装单，packingId：{}", updateReq.getBase().getPackingId());
        WmsPackingUpdateReq.PackingUpdateBase base = updateReq.getBase();
        WmsPackingBase packingBase = baseMapper.selectById(base.getPackingId());
        if (ObjectUtil.isNull(packingBase)) {
            throw new ServiceException(WmsErrorCode.PACKING_NOT_EXIST);
        }
        packingOperationLockService.acquire(packingBase.getTenantId(), packingBase.getOrgId(),
                packingBase.getPackingId());
        packingBase = baseMapper.selectById(base.getPackingId());
        if (packingBase == null) {
            throw new ServiceException(WmsErrorCode.PACKING_NOT_EXIST);
        }
        if (packingPickSagaService.isProcessing(packingBase.getPackingId())) {
            return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(packingBase.getBillStatus())) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_NOT_ALLOWED_SUBMIT);
        }
        updatePackingInfoLocked(updateReq, packingBase);
        log.info("修改拣配包装单完成，packingId：{}", base.getPackingId());
        return BaseResult.ofSuccess();
    }

    /**
     * 在已持有拣配单锁的事务内更新拣配基础信息和包裹明细。
     *
     * @param updateReq 拣配包装单修改入参
     * @param packingBase 锁内重读的拣配包装单
     */
    private void updatePackingInfoLocked(WmsPackingUpdateReq updateReq, WmsPackingBase packingBase) {
        WmsPackingUpdateReq.PackingUpdateBase base = updateReq.getBase();

        //校验状态必须为跳过检验/免检/已通过，才能打包裹
        if (CollUtil.isNotEmpty(updateReq.getParcels())
            && (WmsCheckStatusEnum.UN_INSPECTION.getValue().equals(base.getCheckStatus())
                || WmsCheckStatusEnum.SUBMITTED_INSPECTION.getValue().equals(base.getCheckStatus()))) {
            throw new ServiceException(WmsErrorCode.PACKING_UN_TESTED);
        }
        if (Objects.nonNull(base.getFollowerId())) {
            SysUser user = sysUserService.getById(base.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        LambdaUpdateWrapper<WmsPackingBase> update = new LambdaUpdateWrapper<WmsPackingBase>()
                .set(WmsPackingBase::getRemark, base.getRemark())
                .set(WmsPackingBase::getFollowerId, base.getFollowerId())
                .set(WmsPackingBase::getPreparedBy, base.getPreparedBy())
                .set(WmsPackingBase::getPreparedName, base.getPreparedName())
                .set(WmsPackingBase::getUpdateBy, user.getUserId())
                .set(WmsPackingBase::getUpdateTime, System.currentTimeMillis())
                .eq(WmsPackingBase::getPackingId, packingBase.getPackingId())
                .eq(WmsPackingBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue());
        // 手机端保存/提交/送检请求不携带 checkStatus，null 时不能把检验状态回写为 NULL，
        // 否则送检校验读取到 NULL 检验状态会抛空指针，历史保存也会造成检验状态数据污染
        if (ObjectUtil.isNotNull(base.getCheckStatus())) {
            update.set(WmsPackingBase::getCheckStatus, base.getCheckStatus());
        }
        if (ObjectUtil.isNull(packingBase.getMarkSourceOrderId())) {
            update.set(WmsPackingBase::getMarkSourceOrderId, base.getMarkSourceOrderId())
                    .set(WmsPackingBase::getMarkSourceOrderType, base.getMarkSourceOrderType());
        }
        if (baseMapper.update(null, update) != 1) {
            throw new ServiceException(WmsErrorCode.PACKING_IS_BEING_OPERATED);
        }

        //修改包裹组、包裹、产品关联信息
        updateParcelGroupInfos(updateReq);
    }


    private void updateParcelGroupInfos(WmsPackingUpdateReq req) {
        List<WmsPackingParcelGroup> packingParcelGroups = new ArrayList<>();
        List<WmsPackingParcel> packingParcels = new ArrayList<>();
        Map<Long, List<WmsProductParcelGroupRelation>> relationMap = new HashMap<>();
        Map<Long, Integer> groupCopyNumMap = new HashMap<>();

        // 更新包裹组、包裹及产品关联信息
        if (CollUtil.isNotEmpty(req.getParcels())) {
            List<WmsPackingUpdateParcelGroup> parcelGroups = req.getParcels().stream()
                    .sorted(Comparator.comparingInt(WmsPackingUpdateParcelGroup::getSort))
                    .toList();
            AtomicInteger atomicInteger = new AtomicInteger(0);
            for (WmsPackingUpdateParcelGroup parcelGroup : parcelGroups) {
                buildPackingParcelGroupAndRelation(parcelGroup, packingParcelGroups, relationMap, packingParcels, groupCopyNumMap, atomicInteger);
            }
        }

        // 获取拣配包装单下面的所有产品信息
        List<WmsPackingProduct> packingProductInfos =
                packingProductService.getPackingProductInfosWithPdMainPath(req.getBase().getPackingId());
        // 更新包裹组、包裹信息
        packingParcelGroupService.resetParcelGroupAndParcels(packingProductInfos, packingParcelGroups, packingParcels);
        // 更新商品与包裹的关联关系
        List<WmsPackingProduct> wmsPackingProducts =
                packingParcelRelationService.updateRelations(relationMap, groupCopyNumMap, packingProductInfos);

        // 更新商品中的打包数量及打包状态
        packingProductService.updateBatchById(wmsPackingProducts);
    }

    private static void buildPackingParcelGroupAndRelation(WmsPackingUpdateParcelGroup updateParcelGroup,
                                                           List<WmsPackingParcelGroup> packingParcelGroups,
                                                           Map<Long, List<WmsProductParcelGroupRelation>> relationMap,
                                                           List<WmsPackingParcel> packingParcels,
                                                           Map<Long, Integer> groupCopyNumMap,
                                                           AtomicInteger atomicInteger) {
        // 对所有包裹组重新组装
        WmsPackingParcelGroup packingParcelGroup = new WmsPackingParcelGroup();
        BeanUtil.copyProperties(updateParcelGroup, packingParcelGroup);
        // 预生成包裹组 ID：包裹与产品关联关系需在落库前引用包裹组主键建立关联
        long parcelGroupId = IdWorker.getId();
        packingParcelGroup.setParcelGroupId(parcelGroupId);
        if (ObjectUtil.isNotNull(packingParcelGroup.getHeight()) && ObjectUtil.isNotNull(packingParcelGroup.getWidth())
            && ObjectUtil.isNotNull(packingParcelGroup.getLength())) {
            BigDecimal volume = packingParcelGroup.getWidth().multiply(packingParcelGroup.getLength())
                    .multiply(packingParcelGroup.getHeight()).divide(NumberConstants.DECIMAL_ONE_BILLION);
            packingParcelGroup.setVolume(volume.toPlainString());
        }
        packingParcelGroups.add(packingParcelGroup);
        groupCopyNumMap.put(parcelGroupId, packingParcelGroup.getParcelGroupCopyNum());

        // 组装新包裹
        Integer parcelGroupCopyNum = packingParcelGroup.getParcelGroupCopyNum();
        for (int i = 0; i < parcelGroupCopyNum; i++) {
            WmsPackingParcel parcel = new WmsPackingParcel();
            parcel.setParcelGroupId(packingParcelGroup.getParcelGroupId());
            parcel.setParcelCode("包裹" + atomicInteger.incrementAndGet());
            packingParcels.add(parcel);
        }

        // 组装产品关联信息
        if (CollUtil.isNotEmpty(updateParcelGroup.getRelations())) {
            relationMap.put(parcelGroupId, updateParcelGroup.getRelations());
        }
    }

    /**
     * 提交拣配包装单
     *
     * @param updateReq 拣配包装单修改入参
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = WmsPackingBase.class, ids = "#updateReq.base.packingId", statusColumn = "bill_status")
    public BaseResult<Object> submit(WmsPackingUpdateReq updateReq) {
        saleQuantityGate.holdPackings(List.of(updateReq.getBase().getPackingId()));

        log.info("开始提交拣配包装单并登记整单确认拣货 Saga，packingId={}",
                updateReq == null || updateReq.getBase() == null ? null : updateReq.getBase().getPackingId());
        // 1. 获取同单据事务锁，锁内重读状态和活动 Saga。
        Long packingId = updateReq.getBase().getPackingId();
        WmsPackingBase packingBase = baseMapper.selectById(packingId);
        if (packingBase == null) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_NOT_EXIST);
        }
        packingOperationLockService.acquire(packingBase.getTenantId(), packingBase.getOrgId(), packingId);
        packingBase = baseMapper.selectById(packingId);
        if (packingBase == null) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_NOT_EXIST);
        }
        if (packingPickSagaService.isProcessing(packingId)) {
            return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(packingBase.getBillStatus())) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_NOT_ALLOWED_SUBMIT);
        }

        // 2. 保存本次提交数据，并按保存后的整单产品信息校验。
        updatePackingInfoLocked(updateReq, packingBase);
        packingBase = baseMapper.selectById(packingId);
        List<WmsPackingProduct> packingProductInfos = packingProductService.getPackingProductInfos(packingId);
        Set<Integer> collect = packingProductInfos.stream()
                .map(WmsPackingProduct::getPackingStatus).collect(Collectors.toSet());
        if (collect.contains(WmsPackingStatusEnum.UN_PACKING.getValue())
            || collect.contains(WmsPackingStatusEnum.PART_PACKING.getValue())) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_MUST_ALL_PACKED);
        }
        // 校验产品发货数量和打包数量必须是一致的才能提交
        if (packingProductInfos.stream().anyMatch(item -> item.getNonDirectDeliveryNum().compareTo(item.getPackingNum()) != 0)) {
            return BaseResult.ofFail(WmsErrorCode.PARCEL_PRODUCT_PACK_NUMBER_ERROR);
        }

        // 3. 冻结按销售订单拆分的动作 7 请求和 ERP 完成上下文。
        List<WarehouseOperationReqDto<PickConfirmReqDto>> requests =
                invoiceAllocationSupport.buildPackingPickRequests(packingId);
        PackingPickSagaContext context = buildPackingPickSagaContext(packingBase, packingProductInfos);

        // 4. 先 CAS 推进到执行中，再在同一事务登记 Saga；任一失败均整体回滚。
        boolean accepted = update(new LambdaUpdateWrapper<WmsPackingBase>()
                .set(WmsPackingBase::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .set(WmsPackingBase::getUpdateTime, System.currentTimeMillis())
                // 持久化本周期首单拣货操作号（周期代表），撤回登记动作 8 时按同一规则回溯全部订单的原拣货流水
                .set(WmsPackingBase::getPickOperationId, requests.get(0).getOperationId())
                .eq(WmsPackingBase::getPackingId, packingId)
                .eq(WmsPackingBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue()));
        if (!accepted) {
            throw new ServiceException(WmsErrorCode.PACKING_IS_BEING_OPERATED);
        }
        packingPickSagaService.register(requests, context);
        log.info("拣配包装单提交已受理，packingId={}，requestCount={}，firstOperationId={}",
                packingId, requests.size(), requests.get(0).getOperationId());
        return BaseResult.ofSuccess();
    }

    /**
     * 固化拣配包装单动作 7 成功后的 ERP 完成上下文。
     */
    private PackingPickSagaContext buildPackingPickSagaContext(
            WmsPackingBase packingBase, List<WmsPackingProduct> products) {
        PackingPickSagaContext context = new PackingPickSagaContext();
        context.setPackingId(packingBase.getPackingId());
        context.setPackingCode(packingBase.getBillCode());
        context.setSourceOrderId(packingBase.getSourceOrderId());
        context.setFactoryDirect(packingBase.getIsFactoryDirect());
        context.setProductSnapshots(products);
        List<Long> productIds = products.stream().map(WmsPackingProduct::getPackingProductId)
                .filter(Objects::nonNull).distinct().sorted().toList();
        context.setProductSkuSnapshots(packingProductSkuService.getSukInfosByPackingProductIds(productIds));
        context.setExpectedBillStatus(BizOrderStatusEnum.EXECUTE.getValue());
        context.setTenantId(packingBase.getTenantId());
        context.setOrgId(packingBase.getOrgId());
        List<WmsOrderTrace> invoiceOrders = orderTraceService.getPre(packingBase.getPackingId());
        if (CollUtil.isEmpty(invoiceOrders)) {
            context.setSaleOrderIds(List.of());
            return context;
        }
        context.setInvoiceOrderId(invoiceOrders.get(0).getOrderId());
        List<WmsOrderTrace> saleOrders = orderTraceService.queryTrace(
                WmsOrderTraceDirectionEnum.FORWARD.getValue(),
                List.of(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(),
                        BizSourceBillTypeEnum.EXPORT_ORDER.getValue()),
                packingBase.getPackingId());
        Integer saleOrderType = saleOrders.stream().anyMatch(trace ->
                BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(trace.getOrderType()))
                ? BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()
                : saleOrders.stream().anyMatch(trace ->
                        BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(trace.getOrderType()))
                        ? BizSourceBillTypeEnum.EXPORT_ORDER.getValue() : null;
        context.setSaleOrderType(saleOrderType);
        context.setSaleOrderIds(saleOrderType == null ? List.of() : saleOrders.stream()
                .filter(trace -> saleOrderType.equals(trace.getOrderType()))
                .map(WmsOrderTrace::getOrderId).filter(Objects::nonNull).distinct().sorted().toList());
        return context;
    }

    /**
     * 动作 7 成功后在一个 ERP 本地事务内完成全部下游业务。
     *
     * @param context 提交时冻结的完成上下文
     */
    @Transactional(rollbackFor = Exception.class)
    public void completePackingPickSaga(PackingPickSagaContext context) {
        log.info("开始完成拣配动作 7 的 ERP 本地步骤，packingId={}",
                context == null ? null : context.getPackingId());
        validatePackingPickContext(context);
        packingOperationLockService.acquire(context.getTenantId(), context.getOrgId(), context.getPackingId());
        WmsPackingBase packingBase = baseMapper.selectById(context.getPackingId());
        if (packingBase == null || !context.getExpectedBillStatus().equals(packingBase.getBillStatus())
                || !Objects.equals(context.getPackingCode(), packingBase.getBillCode())
                || !Objects.equals(context.getSourceOrderId(), packingBase.getSourceOrderId())
                || !Objects.equals(context.getFactoryDirect(), packingBase.getIsFactoryDirect())) {
            throw new ServiceException(WmsErrorCode.PACKING_IS_BEING_OPERATED);
        }
        // 1. 按冻结的销售来源完成下游单据生成。
        completePackingDownstream(context, packingBase);
        // 2. 有前置出运计划时回写整单拣配完成。
        if (context.getInvoiceOrderId() != null) {
            wmsInvoiceService.updatePackingStatus(context.getSourceOrderId());
        }
        // 3. 最后使用旧状态 CAS 完成拣配单，避免并发作废或人工改写被覆盖。
        boolean completed = update(new LambdaUpdateWrapper<WmsPackingBase>()
                .set(WmsPackingBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(WmsPackingBase::getUpdateTime, System.currentTimeMillis())
                .eq(WmsPackingBase::getPackingId, context.getPackingId())
                .eq(WmsPackingBase::getBillStatus, context.getExpectedBillStatus()));
        if (!completed) {
            throw new ServiceException(WmsErrorCode.PACKING_IS_BEING_OPERATED);
        }
        log.info("拣配动作 7 的 ERP 本地步骤完成，packingId={}", context.getPackingId());
    }

    /**
     * 按冻结来源生成内销或出口下游单据。
     */
    private void completePackingDownstream(PackingPickSagaContext context, WmsPackingBase packingBase) {
        if (context.getInvoiceOrderId() == null || context.getSaleOrderType() == null
                || CollUtil.isEmpty(context.getSaleOrderIds())) {
            return;
        }
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(context.getSaleOrderType())) {
            domesticOrderBaseService.updateMarkNotModify(context.getSaleOrderIds());
            domesticOrderGenerateOutbound(context);
            return;
        }
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(context.getSaleOrderType())) {
            exportOrderBaseService.updateMarkNotModify(context.getSaleOrderIds());
            exportOrderGenerateDeclarationDocuments(context.getPackingId(), context.getSaleOrderIds(), packingBase,
                    context.getProductSnapshots());
            exportOrderGenerateOutbound(context);
        }
    }

    /**
     * 校验拣配完成上下文的稳定身份字段。
     */
    private void validatePackingPickContext(PackingPickSagaContext context) {
        if (context == null || context.getPackingId() == null || context.getPackingCode() == null
                || context.getExpectedBillStatus() == null || context.getTenantId() == null
                || context.getOrgId() == null || CollUtil.isEmpty(context.getProductSnapshots())
                || CollUtil.isEmpty(context.getProductSkuSnapshots())) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_DEFINITION_INVALID);
        }
        Set<Long> productIds = context.getProductSnapshots().stream()
                .map(WmsPackingProduct::getPackingProductId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (productIds.isEmpty() || context.getProductSnapshots().stream()
                .anyMatch(product -> !Objects.equals(context.getPackingId(), product.getPackingId()))
                || context.getProductSkuSnapshots().stream()
                .anyMatch(sku -> !productIds.contains(sku.getPackingProductId()))) {
            throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN,
                    context.getPackingId(), context.getPackingCode());
        }
    }

    /**
     * 校验拣配包装单当前库存分配是否足额。
     *
     * @param packingId 拣配包装单 ID
     * @return 整单分配校验结果
     */
    public BaseResult<WmsPackingAllocationCheckRespVo> checkAllocation(Long packingId) {
        return BaseResult.ofSuccess(wmsInvoiceService.checkPackingAllocation(packingId));
    }

    private void exportOrderGenerateDeclarationDocuments(Long packingId, List<Long> orderIds,
                                                         WmsPackingBase packingBase,
                                                         List<WmsPackingProduct> packingProductInfos) {
        WmsDeclarationDocumentGenerateVo documentGenerateVo = new WmsDeclarationDocumentGenerateVo();

        //获取出口订单信息
        List<BizExportOrderBase> exportOrderBases = exportOrderBaseService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizExportOrderBase>().in(BizExportOrderBase::getId, orderIds));
        // 安全性校验
        if (CollUtil.isEmpty(exportOrderBases)) {
            log.warn("拣配生成报关单证异常：根据产品未查询到任何出口订单基础数据, packing order Id: {}", packingId);
            throw new ServiceException(WmsErrorCode.E44482);
        }

        //temporary version 1.0 随机取其中一条出口订单配置基础信息，产品信息取所有的产品信息，交易信息随机取一条出口订单的交易信息
        //temporary version 2.0 生成的时候判断，如果是多条销售订单（出口），只对产品信息取所有的产品信息，其余信息暂时不取，待修改时选中其中一条以后，再取对应的信息展示；
        //基础信息
        buildBase(packingId, documentGenerateVo, packingBase, exportOrderBases);
        Map<String, BigDecimal> pdUnitPriceMap = WmsInvoiceApproveService.getExportOrderProduct(orderIds, exportOrderProductService);
        Map<Long, BizProductSpuSnapshot> pdSnapshotMap = WmsInvoiceApproveService
                .getProductSpuSnapshot(packingProductInfos.stream().map(WmsPackingProduct::getSpuSnapshotId).toList(), spuSnapshotService);
        //产品信息(拣配包装单的所有的产品)
        buildProducts(documentGenerateVo, packingProductInfos, pdUnitPriceMap, pdSnapshotMap);

        //交易信息和费用信息(对应的出口订单所有的费用信息，若出运计划单多次拆分发货，则只在第一次生成的费用信息中展示)
        buildTrade(documentGenerateVo, packingBase, orderIds);

        wmsDeclarationDocumentsGenerateService.generateDeclarationDocumentsFromPackingOrder(documentGenerateVo);
    }

    private void buildTrade(WmsDeclarationDocumentGenerateVo documentGenerateVo,
                            WmsPackingBase packingBase,
                            List<Long> orderIds) {

        WmsDeclarationDocumentTradeGenerateVo tradeGenerateVo = new WmsDeclarationDocumentTradeGenerateVo();

        //获取出运计划单信息
        if (ObjectUtil.isNotNull(packingBase.getSourceOrderId())) {
            WmsInvoiceBase invoiceBase = invoiceService.getById(packingBase.getSourceOrderId());
            if (ObjectUtil.isNotNull(invoiceBase)) {
//                if (Boolean.TRUE.equals(invoiceBase.getIsFirst())) {
                    documentGenerateVo.setSaleOrderIds(orderIds);
//                }
                WmsInvoiceApproveService.setTradeOtherInfo(invoiceBase, tradeGenerateVo);
            }
            // 出运计划单运输方案获取
            BizOrderTransPlanCard planCard = invoiceService.getTransPlanByInvoiceId(packingBase.getSourceOrderId());
            WmsInvoiceApproveService.setTradeGenerate(tradeGenerateVo, planCard);
        }
        documentGenerateVo.setTradeGenerateVo(tradeGenerateVo);
    }

    private void buildBase(Long packingId, WmsDeclarationDocumentGenerateVo documentGenerateVo,
                           WmsPackingBase packingBase, List<BizExportOrderBase> exportOrderBases) {
        WmsDeclarationDocumentBaseGenerateVo baseGenerateVo = new WmsDeclarationDocumentBaseGenerateVo();
        // 获取出运计划单信息
        if (ObjectUtil.isNotNull(packingBase.getSourceOrderId())) {
            WmsInvoiceBase invoiceBase = invoiceService.getById(packingBase.getSourceOrderId());
            BizOrderTransPlanCard transPlanCard = invoiceService.getTransPlanByInvoiceId(packingBase.getSourceOrderId());
            if (Objects.nonNull(transPlanCard)) {
                List<BizOrderTransPlan> crmTransPlans = transPlanCard.getTransPlans().stream()
                        .filter(i -> BizSchemeNameEnum.CUSTOMER_SHIPPING_ADDRESS.getValue().equals(i.getTransportationModeId())).toList();
                if (CollUtil.isNotEmpty(crmTransPlans)) {
                    baseGenerateVo.setCustomerAddress(crmTransPlans.get(0).getReceivingAddress());
                }
            }
            if (Objects.nonNull(invoiceBase.getDeliveryDate())) {
                baseGenerateVo.setDeliveryDate(new Date(invoiceBase.getDeliveryDate()));
            }
        }

        // 获取客户信息
        BizExportOrderBase selectExportOrderBase = null;
        // 先尝试按 markSourceOrderId 查找
        if (ObjectUtil.isNotNull(packingBase.getMarkSourceOrderId())) {
            selectExportOrderBase = exportOrderBases.stream()
                    .filter(item -> item.getId().equals(packingBase.getMarkSourceOrderId()))
                    .findFirst()
                    .orElse(null);
        }
        // 如果没找到，且列表非空，则取第一个
        if (selectExportOrderBase == null && CollUtil.isNotEmpty(exportOrderBases)) {
            selectExportOrderBase = exportOrderBases.get(0);
        }

        baseGenerateVo.setCustomerId(selectExportOrderBase.getCustomerId());
        baseGenerateVo.setOriginalCustomerId(selectExportOrderBase.getOriginalCustomerId());
        baseGenerateVo.setCustomerName(selectExportOrderBase.getCustomerName());

        CrmCustomerVo customerInfo = customerBaseService
                .getDetailById(selectExportOrderBase.getCustomerId()).getData();
        if (Objects.nonNull(customerInfo.getCrmCustomerDetail().getCountryId())) {
            baseGenerateVo.setCustomerCountryId(Long.valueOf(customerInfo.getCrmCustomerDetail().getCountryId()));
        }
        if (CharSequenceUtil.isNotBlank(customerInfo.getCrmCustomerDetail().getCountryName())) {
            baseGenerateVo.setCustomerCountryName(customerInfo.getCrmCustomerDetail().getCountryName());
        }
        baseGenerateVo.setCurrencyId(selectExportOrderBase.getCurrencyId());
        baseGenerateVo.setCurrencyName(selectExportOrderBase.getCurrencyName());
        baseGenerateVo.setContactName(selectExportOrderBase.getContactName());
        baseGenerateVo.setContactPhone(selectExportOrderBase.getContactPhone());
        //订单价格
        BigDecimal reduceAmount = exportOrderBases.stream()
                .map(orderBase -> Optional.ofNullable(orderBase.getTotalOrderAmount()).orElse(BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        baseGenerateVo.setTotalOrderAmount(reduceAmount);
        //从拣配包装单获取
        baseGenerateVo.setSourceOrderId(packingId);
        baseGenerateVo.setSourceOrderCode(packingBase.getBillCode());
        baseGenerateVo.setSourceOrderType(BizSourceBillTypeEnum.PACKING_SHEET.getValue());
        baseGenerateVo.setSelectedSaleOrderId(packingBase.getMarkSourceOrderId());
        baseGenerateVo.setSelectedSaleType(packingBase.getMarkSourceOrderType());
        baseGenerateVo.setSaleIds(
                exportOrderBases.stream()
                        .sorted(Comparator.comparing(BizExportOrderBase::getCreateTime))
                        .map(order -> String.valueOf(order.getId()))
                        .collect(Collectors.joining(","))
        );
        baseGenerateVo.setSaleNo(exportOrderBases.stream()
                .sorted(Comparator.comparing(BizExportOrderBase::getCreateTime))
                .map(order -> order.getCode())
                .filter(Objects::nonNull).distinct()
                .collect(Collectors.joining(",")));
        documentGenerateVo.setBaseGenerateVo(baseGenerateVo);
    }

    private void buildProducts(WmsDeclarationDocumentGenerateVo contractGenerateVo,
                               List<WmsPackingProduct> products,
                               Map<String, BigDecimal> pdUnitPriceMap,
                               Map<Long, BizProductSpuSnapshot> pdSnapshotMap) {
        List<Long> pdIds = products.stream().map(WmsPackingProduct::getPdId).toList();

        //查询品牌信息
        List<PdInfoSpu> pdInfoSpus = pdInfoSpuService.getBaseMapper().
                selectList(new LambdaQueryWrapper<PdInfoSpu>().in(PdInfoSpu::getPdId, pdIds));
        List<Long> brandIds = pdInfoSpus.stream().map(PdInfoSpu::getBrandId).toList();
        Map<Long, SysBrand> brandMap = null;
        if (CollUtil.isNotEmpty(brandIds)) {
            List<SysBrand> sysBrands = brandService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<SysBrand>().in(SysBrand::getBrandId, brandIds));
            if (CollUtil.isNotEmpty(sysBrands)) {
                Map<Long, SysBrand> sysBrandMap = sysBrands.stream().collect(Collectors
                        .toMap(SysBrand::getBrandId, Function.identity()));
                brandMap = new HashMap<>(pdInfoSpus.size());
                for (PdInfoSpu i : pdInfoSpus) {
                    brandMap.put(i.getPdId(), sysBrandMap.get(i.getBrandId()));
                }
            }
        }

        //查询产品详情信息
        List<PdInfoDetail> pdInfoDetails = pdInfoDetailService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<PdInfoDetail>().in(PdInfoDetail::getPdId, pdIds));
        Map<Long, PdInfoDetail> pdDetailMap = pdInfoDetails.stream()
                .collect(Collectors.toMap(PdInfoDetail::getPdId, p -> p));

        //查询国家信息
        List<Long> countryIds = pdSnapshotMap.values().stream().map(BizProductSpuSnapshot::getCountryId).toList();
        Map<Long, String> countryMap = new HashMap<>();
        if (CollUtil.isNotEmpty(countryIds)) {
            List<SysGeographicalCountry> countries = sysGeographicalCountryService.
                    list(new LambdaQueryWrapper<SysGeographicalCountry>().in(SysGeographicalCountry::getId, countryIds));
            countryMap = countries.stream()
                    .collect(Collectors.toMap(SysGeographicalCountry::getId, SysGeographicalCountry::getCname));
        }

        WmsPackingProductTempVo productTempVo = new WmsPackingProductTempVo();
        productTempVo.setProducts(products);
        productTempVo.setPdUnitPriceMap(pdUnitPriceMap);
        productTempVo.setPdDetailMap(pdDetailMap);
        productTempVo.setCountryMap(countryMap);
        productTempVo.setBrandMap(brandMap);
        productTempVo.setPdSnapshotMap(pdSnapshotMap);

        List<WmsDeclarationDocumentProductGenerateVo> productList = doBuildProducts(productTempVo);
        contractGenerateVo.setProductGenerateVos(productList);
        if (products.stream().map(WmsPackingProduct::getSaleOrderId).distinct().toList().size() == 1) {
            Long saleFollowerId = followerOrderService.getSaleFollowerId(products.get(0).getSaleOrderId(),
                    products.get(0).getSaleOrderType(), BizSourceBillTypeEnum.DECLARATION_DOCUMENTS.getValue());
            contractGenerateVo.getBaseGenerateVo().setFollowerId(saleFollowerId);
        }
    }

    private List<WmsDeclarationDocumentProductGenerateVo> doBuildProducts(WmsPackingProductTempVo productTempVo) {

        List<WmsDeclarationDocumentProductGenerateVo> productList = new ArrayList<>();
        Map<Long, PdInfoDetail> pdDetailMap = productTempVo.getPdDetailMap();
        Map<Long, BizProductSpuSnapshot> pdSnapshotMap = productTempVo.getPdSnapshotMap();
        Map<String, BigDecimal> pdUnitPriceMap = productTempVo.getPdUnitPriceMap();
        Map<Long, String> countryMap = productTempVo.getCountryMap();
        for (WmsPackingProduct product : productTempVo.getProducts()) {
            WmsDeclarationDocumentProductGenerateVo productGenerateVo = new WmsDeclarationDocumentProductGenerateVo();
            BeanUtil.copyProperties(product, productGenerateVo);
            productGenerateVo.setPackingProductPrimaryId(product.getPackingProductId());
            productGenerateVo.setSourceSalesOrderId(product.getSaleOrderId());
            productGenerateVo.setSourceSalesOrderCode(product.getSaleOrderCode());
            productGenerateVo.setSpuSnapshotId(product.getSpuSnapshotId());
            productGenerateVo.setPackageSnapshotId(product.getPackageSnapshotId());
            productGenerateVo.setOrderNum(product.getSendNum());
            if (ObjectUtil.isNotNull(pdUnitPriceMap)) {
                BigDecimal unitPrice = pdUnitPriceMap.get(product.getSaleOrderId().toString()
                                                          + product.getPdId().toString());
                productGenerateVo.setUnitPrice(unitPrice);
                if (ObjectUtil.isNotNull(unitPrice)) {
                    BigDecimal orderAmount = unitPrice.multiply(product.getSendNum());
                    productGenerateVo.setOrderAmount(settingAmountFormat(orderAmount));
                }
            }
            if (pdDetailMap.containsKey(product.getPdId())) {
                PdInfoDetail pdInfoDetail = pdDetailMap.get(product.getPdId());
                productGenerateVo.setCustomsCnName(pdInfoDetail.getCustomsCnName());
                productGenerateVo.setCustomsCode(pdInfoDetail.getCustomsCode());
            }
            if (pdSnapshotMap.containsKey(product.getSpuSnapshotId())) {
                BizProductSpuSnapshot pdSnapshot = pdSnapshotMap.get(product.getSpuSnapshotId());
                productGenerateVo.setOriginCountryId(pdSnapshot.getCountryId());
                if (countryMap.containsKey(pdSnapshot.getCountryId())) {
                    productGenerateVo.setOriginCountry(countryMap.get(pdSnapshot.getCountryId()));
                }
                productGenerateVo.setGoodsSource(pdSnapshot.getPlaceOrigin());
            }
            productList.add(productGenerateVo);
        }
        return productList;
    }

    /**
     * 按动作 7 冻结上下文生成内销出库单。
     *
     * @param context 动作 7 冻结上下文
     */
    private void domesticOrderGenerateOutbound(PackingPickSagaContext context) {
        Long packingId = context.getPackingId();
        List<Long> orderIds = context.getSaleOrderIds();
        //获取内销订单信息
        List<BizDomesticOrderBase> bizDomesticOrderBases = domesticOrderBaseService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizDomesticOrderBase>()
                        .in(BizDomesticOrderBase::getOrderId, orderIds));
        if (CollUtil.isEmpty(bizDomesticOrderBases)) {
            log.error("domesticOrderGenerateOutbound failed! the orderBase is not exist domesticOrderId : {} packingId: {}",
                    orderIds, packingId);
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NO_EXIST);
        }

        WmsInvoiceBase invoiceBase = wmsInvoiceService.getBaseMapper().selectById(context.getInvoiceOrderId());
        if (Objects.isNull(invoiceBase)) {
            log.error("domesticOrderGenerateOutbound failed! the invoiceBase is not exist invoiceOrderId : {} packingId: {}",
                    context.getInvoiceOrderId(), packingId);
            throw new ServiceException(BusinessCenterErrorCode.BIZ_INVOICE_BASE_NOT_FOUND);
        }

        //生成出库单
        WmsOutboundDeliveryGenerateVo generateVo = new WmsOutboundDeliveryGenerateVo();
        // 出库订单类型
        BizDomesticOrderBase domesticOrderBase = bizDomesticOrderBases.get(0);
        if (BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(invoiceBase.getSourceOrderType())) {
            generateVo.setOrderId(invoiceBase.getSourceOrderId());
            generateVo.setOrderType(invoiceBase.getSourceOrderType());
        } else {
            generateVo.setOrderId(domesticOrderBase.getOrderId());
            generateVo.setOrderType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        }
        generateVo.setSourceBillId(packingId);
        generateVo.setSourceBillType(BizSourceBillTypeEnum.PACKING_SHEET.getValue());
        generateVo.setSourceBillCode(context.getPackingCode());
        generateVo.setIsDeclareCustoms(invoiceBase.getIsDeclareCustoms());
        generateVo.setCustomerId(domesticOrderBase.getCustomerId());
        generateVo.setOriginalCustomerId(domesticOrderBase.getOriginalCustomerId());
        generateVo.setCustomerName(domesticOrderBase.getCustomerName());
        generateVo.setAddresserId(domesticOrderBase.getPreparedBy());
        generateVo.setAddresserName(domesticOrderBase.getPreparedName());
        generateVo.setCurrencyId(domesticOrderBase.getCurrencyTypeId());
        generateVo.setCurrencyName(domesticOrderBase.getCurrencyType());
        generateVo.setShipmentDate(invoiceBase.getShipmentDate());
        // 内销出库无需报关
        generateVo.setDocumentStatus(0);
        List<WmsInvoiceProduct> products = invoiceProductService.list(new LambdaQueryWrapper<WmsInvoiceProduct>()
                .eq(WmsInvoiceProduct::getInvoiceId, invoiceBase.getInvoiceId()));
        if (CollUtil.isNotEmpty(products)) {
            generateVo.setSalePreparedName(CollUtil.join(products.stream()
                    .map(WmsInvoiceProduct::getSalePreparedName).distinct().toList(), ","));
            generateVo.setSaleCode(CollUtil.join(products.stream()
                    .map(WmsInvoiceProduct::getSaleCode).distinct().toList(), ","));
        }
        generateVo.setIsFactoryDirect(context.getFactoryDirect());
        // 组装出库产品信息
        buildWmsOutboundDeliveryProduct(generateVo, context.getProductSnapshots(), context.getProductSkuSnapshots());
        // 生成出库单
        wmsOutboundDeliveryGenerateService.generateOutboundSheet(generateVo);
    }

    /**
     * 按动作 7 冻结上下文生成出口出库单。
     *
     * @param context 动作 7 冻结上下文
     */
    private void exportOrderGenerateOutbound(PackingPickSagaContext context) {
        Long packingId = context.getPackingId();
        List<Long> orderIds = context.getSaleOrderIds();
        //获取内销订单信息
        List<BizExportOrderBase> bizExportOrderBases = exportOrderBaseService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizExportOrderBase>()
                        .in(BizExportOrderBase::getId, orderIds));
        if (CollUtil.isEmpty(bizExportOrderBases)) {
            log.error("exportOrderGenerateOutbound failed! the orderBase is not exist exportOrderId : {} packingId: {}",
                    orderIds, packingId);
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NO_EXIST);
        }

        WmsInvoiceBase invoiceBase = wmsInvoiceService.getBaseMapper().selectById(context.getInvoiceOrderId());
        if (Objects.isNull(invoiceBase)) {
            log.error("domesticOrderGenerateOutbound failed! the invoiceBase is not exist invoiceOrderId : {} packingId: {}",
                    context.getInvoiceOrderId(), packingId);
            throw new ServiceException(BusinessCenterErrorCode.BIZ_INVOICE_BASE_NOT_FOUND);
        }

        //生成出库单
        WmsOutboundDeliveryGenerateVo generateVo = new WmsOutboundDeliveryGenerateVo();
        // 出库订单类型
        BizExportOrderBase exportOrderBase = bizExportOrderBases.get(0);
        if (BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(invoiceBase.getSourceOrderType())) {
            generateVo.setOrderId(invoiceBase.getSourceOrderId());
            generateVo.setOrderType(invoiceBase.getSourceOrderType());
        } else {
            generateVo.setOrderId(exportOrderBase.getId());
            generateVo.setOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        }
        generateVo.setSourceBillId(packingId);
        generateVo.setSourceBillType(BizSourceBillTypeEnum.PACKING_SHEET.getValue());
        generateVo.setSourceBillCode(context.getPackingCode());
        generateVo.setIsDeclareCustoms(invoiceBase.getIsDeclareCustoms());
        generateVo.setCustomerId(exportOrderBase.getCustomerId());
        generateVo.setOriginalCustomerId(exportOrderBase.getOriginalCustomerId());
        generateVo.setCustomerName(exportOrderBase.getCustomerName());
        generateVo.setAddresserId(exportOrderBase.getCreateBy());
        generateVo.setAddresserName(exportOrderBase.getCreateName());
        generateVo.setCurrencyId(exportOrderBase.getCurrencyId());
        generateVo.setCurrencyName(exportOrderBase.getCurrencyName());
        generateVo.setShipmentDate(invoiceBase.getShipmentDate());
        generateVo.setDocumentStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        List<WmsInvoiceProduct> products = invoiceProductService.list(new LambdaQueryWrapper<WmsInvoiceProduct>()
                .eq(WmsInvoiceProduct::getInvoiceId, invoiceBase.getInvoiceId()));
        if (CollUtil.isNotEmpty(products)) {
            generateVo.setSalePreparedName(CollUtil.join(products.stream()
                    .map(WmsInvoiceProduct::getSalePreparedName).distinct().toList(), ","));
            generateVo.setSaleCode(CollUtil.join(products.stream()
                    .map(WmsInvoiceProduct::getSaleCode).distinct().toList(), ","));
        }
        generateVo.setIsFactoryDirect(context.getFactoryDirect());
        // 组装出库产品信息
        buildWmsOutboundDeliveryProduct(generateVo, context.getProductSnapshots(), context.getProductSkuSnapshots());
        // 生成出库单
        wmsOutboundDeliveryGenerateService.generateOutboundSheet(generateVo);
    }

    /**
     * 从拣配快照生成出库明细，普通出库跳过销售变更留下的零量占位行。
     */
    private void buildWmsOutboundDeliveryProduct(WmsOutboundDeliveryGenerateVo generateVo,
                                                 List<WmsPackingProduct> packingProductInfos,
                                                 List<WmsPackingProductSkuInfo> wmsPackingProductSkuInfos) {
        Map<Long, WmsPackingProduct> packingProductMap = packingProductInfos.stream().collect(Collectors.toMap(WmsPackingProduct::getPackingProductId, p -> p));
        boolean ordinary = !Boolean.TRUE.equals(generateVo.getIsFactoryDirect());
        List<WmsPackingProductSkuInfo> outboundSkus = ordinary ? wmsPackingProductSkuInfos.stream()
                .filter(sku -> !isZeroOutboundSku(sku)).toList() : wmsPackingProductSkuInfos;
        List<BizSaleOrderProductSelectVo> saleOrderProductSelectVos = outboundSkus.stream().map(p -> {
            WmsPackingProduct packingProduct = packingProductMap.get(p.getPackingProductId());
            BizSaleOrderProductSelectVo saleOrderProductSelectVo = new BizSaleOrderProductSelectVo();
            saleOrderProductSelectVo.setOrderId(packingProduct.getSaleOrderId());
            saleOrderProductSelectVo.setOrderType(packingProduct.getSaleOrderType());
            saleOrderProductSelectVo.setPdId(packingProduct.getPdId());
            saleOrderProductSelectVo.setSkuPdId(p.getSkuPdId());
            return saleOrderProductSelectVo;
        }).collect(Collectors.toList());
        // 获取销售订单的剩余赠品数量
        Map<String, BizSaleOrderProductAmountVo> remindGiveawayCountMap = new HashMap<>();
        if (CollUtil.isNotEmpty(saleOrderProductSelectVos)) {
            remindGiveawayCountMap = outboundDeliveryBaseService
                    .getRemindGiveawayCount(saleOrderProductSelectVos, Collections.emptyList());
        }
        Map<Long, List<WmsPackingProductSkuInfo>> skuMap = outboundSkus.stream()
                .collect(Collectors.groupingBy(WmsPackingProductSkuInfo::getPackingProductId));
        List<WmsOutboundDeliveryProduct> products = Lists.newArrayList();
        List<WmsOutboundDeliveryProductSku> productSkuList = Lists.newArrayList();
        Set<Long> saleOrderIds = new HashSet<>();
        for (WmsPackingProduct wmsPackingProduct : packingProductInfos) {
            if (ordinary && wmsPackingProduct.getSendNum() != null && wmsPackingProduct.getSendNum().signum() == 0
                    && !skuMap.containsKey(wmsPackingProduct.getPackingProductId())) {
                continue;
            }
            WmsOutboundDeliveryProduct outboundDeliveryProduct = new WmsOutboundDeliveryProduct();
            BeanUtil.copyProperties(wmsPackingProduct, outboundDeliveryProduct);
            // 预生成出库产品行 ID：SKU 明细行需在批量落库前引用产品行主键建立关联
            outboundDeliveryProduct.setOutboundDeliveryProductId(IdWorker.getId());
            saleOrderIds.add(wmsPackingProduct.getSaleOrderId());
            products.add(outboundDeliveryProduct);
            if (skuMap.containsKey(wmsPackingProduct.getPackingProductId())) {
                List<WmsPackingProductSkuInfo> packingProductSkuInfos = skuMap.get(wmsPackingProduct.getPackingProductId());
                for (WmsPackingProductSkuInfo wmsPackingProductSkuInfo : packingProductSkuInfos) {
                    WmsOutboundDeliveryProductSku productSku = new WmsOutboundDeliveryProductSku();
                    BeanUtil.copyProperties(wmsPackingProductSkuInfo, productSku);
                    // 包装 SKU 成本没有币别或切换版本，不能作为新出库单的本位币成本回显。
                    productSku.setOutboundUnitPrice(null);
                    productSku.setOutboundCost(null);
                    productSku.setUnitPriceFIFO(null);
                    productSku.setCostFIFO(null);
                    productSku.setUnitPriceMWAM(null);
                    productSku.setCostMWAM(null);
                    // 预生成出库 SKU 行 ID：赠品数量回写与批量落库需在插入前引用 SKU 行主键
                    productSku.setOutboundDeliveryProductSkuId(IdWorker.getId());
                    productSku.setOutboundDeliveryProductId(outboundDeliveryProduct.getOutboundDeliveryProductId());
//                    String key = wmsPackingProduct.getSaleOrderId() + ":" + wmsPackingProduct.getPdId() + ":" + wmsPackingProductSkuInfo.getSkuPdId();
//                    if (remindGiveawayCountMap.containsKey(key)) {
//                        BizSaleOrderProductAmountVo bizSaleOrderProductAmountVo = remindGiveawayCountMap.get(key);
//                        BigDecimal remindNum = bizSaleOrderProductAmountVo.getRemindNum();
//                        BigDecimal remindGiveawayCount = bizSaleOrderProductAmountVo.getRemindGiveawayCount();
//                        if (remindNum.compareTo(wmsPackingProductSkuInfo.getSendNum()) < 0 && remindGiveawayCount.compareTo(BigDecimal.ZERO) > 0) {
//                            BigDecimal outGiveawayCount = wmsPackingProductSkuInfo.getSendNum().subtract(remindNum);
//                            productSku.setGiveawayQuantity(outGiveawayCount);
//                            remindNum = BigDecimal.ZERO;
//                            remindGiveawayCount = remindGiveawayCount.subtract(outGiveawayCount);
//                        } else {
//                            remindNum = remindNum.subtract(wmsPackingProductSkuInfo.getSendNum());
//                            productSku.setGiveawayQuantity(BigDecimal.ZERO);
//                        }
//                        remindGiveawayCountMap.get(key).setRemindNum(remindNum);
//                        remindGiveawayCountMap.get(key).setRemindGiveawayCount(remindGiveawayCount);
//                    }
                    productSkuList.add(productSku);
                }
            }
        }
        if (ordinary && products.isEmpty()) {
            throw new ServiceException(WmsErrorCode.E44386);
        }
        if (saleOrderIds.size() == 1) {
            Long saleFollowerId = followerOrderService.getSaleFollowerId(products.get(0).getSaleOrderId(),
                    products.get(0).getSaleOrderType(), BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue());
            generateVo.setFollowerId(saleFollowerId);
        }
        generateVo.setProductList(products);
        generateVo.setProductSkuList(productSkuList);
    }

    private boolean isZeroOutboundSku(WmsPackingProductSkuInfo sku) {
        return sku.getSendNum() != null && sku.getSendNum().signum() == 0
                && sku.getNormalQuantity() != null && sku.getNormalQuantity().signum() == 0
                && sku.getGiveawayQuantity() != null && sku.getGiveawayQuantity().signum() == 0;
    }

    /**
     * 构建出库检验单产品与 SKU 明细数据。
     *
     * <p>组织开启批次管理时按 WMS 分配事实把同一 SKU 的非直发数量按
     * 系统批次+外部批次 拆为多行，批次字段只读快照落库，拆行规则由
     * {@link WmsOutQualityInspectionService#splitInspectionSkuRowsByWarehouseDetail} 统一实现；
     * 批次管理关闭或分配明细缺失时退回 SKU 聚合单行（送检数量=非直发数量，批次字段留空）。
     * 产品行仅取自身占用单据（售后单/销售订单）名下的分配事实，同一拣配单合并多张
     * 销售订单且同 SKU 多行时禁止跨占用单据混摊（OI-261012-005 实证：跨单据并集
     * 占比摊回导致行级批次归属与 WMS 真实分配错位）。批次构成权威口径仍为
     * "仓库仓位-查看"弹窗按拣配执行行实时查询 WMS。</p>
     *
     * @param spuList                       出库检验单产品集合（逐产品追加）
     * @param packingBase                   拣配包装单
     * @param productInfo                   拣配包装单产品行
     * @param wmsPackingProductSkuInfos     当前产品行的 SKU 信息
     * @param allocationDetailsByAllocatedBill 占用单据 + SKU 双层归组的仓库仓位分配明细（批次关闭时为空 Map）
     */
    private void buildWmsOutQualityInspectionProduct(List<WmsOutQualityInspectionProduct> spuList,
                                                     WmsPackingBase packingBase,
                                                     WmsPackingProduct productInfo,
                                                     List<WmsPackingProductSkuInfo> wmsPackingProductSkuInfos,
                                                     Map<Long, Map<Long, List<AllocatedInventoryDetailRespDto>>> allocationDetailsByAllocatedBill) {
        if (CollUtil.isEmpty(wmsPackingProductSkuInfos)) {
            throw new ServiceException(WmsErrorCode.PRODUCT_INFORMATION_QUERY_FAILED);
        }
        WmsOutQualityInspectionProduct product = new WmsOutQualityInspectionProduct();
        // 预生成出库检验产品行 ID：SKU 明细需在落库前引用产品行主键建立关联
        product.setId(IdWorker.getId());
        product.setSpuSnapshotId(productInfo.getSpuSnapshotId());
        product.setPackingProductId(productInfo.getPackingProductId());
        product.setOutWarehouseType(productInfo.getOutWarehouseType());
        product.setSourceBillId(packingBase.getPackingId());
        product.setSourceBillCode(packingBase.getBillCode());
        // 本产品行的占用单据（售后场景占用售后单，普通场景占用销售订单）：
        // 批次拆行事实只允许来自本占用单据名下的分配，跨占用单据同 SKU 不混摊
        Long allocatedBillId = resolveAllocatedBillId(packingBase, productInfo);
        Map<Long, List<AllocatedInventoryDetailRespDto>> allocationDetailsBySku =
                allocatedBillId == null ? Collections.emptyMap()
                        : allocationDetailsByAllocatedBill.getOrDefault(allocatedBillId, Collections.emptyMap());
        Map<Long, List<WmsPackingProductSkuInfo>> skuInfoBySkuPdId = wmsPackingProductSkuInfos.stream()
                .collect(Collectors.groupingBy(WmsPackingProductSkuInfo::getSkuPdId, LinkedHashMap::new,
                        Collectors.toList()));
        List<WmsOutQualityInspectionProductSku> skuList = new ArrayList<>();
        for (Map.Entry<Long, List<WmsPackingProductSkuInfo>> entry : skuInfoBySkuPdId.entrySet()) {
            List<WmsPackingProductSkuInfo> skuInfos = entry.getValue();
            WmsPackingProductSkuInfo firstSkuInfo = skuInfos.get(0);
            BigDecimal sendNum = skuInfos.stream().map(WmsPackingProductSkuInfo::getSendNum)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal nonDirectNum = skuInfos.stream().map(WmsPackingProductSkuInfo::getNonDirectDeliveryNum)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            // 零量SKU已退出本次拣配需求，不能生成检验行或参与合格判定。
            if (nonDirectNum.signum() <= 0) {
                continue;
            }
            WmsOutQualityInspectionProductSku template = new WmsOutQualityInspectionProductSku();
            template.setInspectionProductId(product.getId());
            template.setSkuSnapshotId(firstSkuInfo.getSkuSnapshotId());
            template.setProportion(productInfo.getProportion());
            template.setOrderNum(sendNum);
            template.setShipmentQuantityNum(nonDirectNum);
            List<AllocatedInventoryDetailRespDto> skuAllocationDetails =
                    allocationDetailsBySku.getOrDefault(entry.getKey(), Collections.emptyList());
            if (CollUtil.isNotEmpty(skuAllocationDetails)) {
                // 批次开启且有分配事实：按 系统批次+外部批次 拆行，批次字段只读快照
                skuList.addAll(outQualityInspectionService.splitInspectionSkuRowsByWarehouseDetail(
                        template, skuAllocationDetails));
            } else {
                // 批次关闭或无分配事实：保持 SKU 聚合单行
                skuList.add(template);
            }
        }
        if (!skuList.isEmpty()) {
            product.setSkuList(skuList);
            spuList.add(product);
        }
    }

    /**
     * 送检
     *
     * @param updateReq 送检参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> inspection(WmsPackingUpdateReq updateReq) {
        log.info("拣配包装单送检开始，packingId：{}", updateReq.getBase().getPackingId());
        BaseResult<Object> updateResult = updatePackingInfo(updateReq);
        if (!updateResult.isSuccess()) {
            return BaseResult.<Boolean>ofFail(updateResult.getCode(), updateResult.getMsg(), null, updateResult.getArgs())
                    .setI18nKey(updateResult.getI18nKey());
        }
        WmsPackingAllocationCheckRespVo allocationCheck =
                wmsInvoiceService.checkPackingAllocation(updateReq.getBase().getPackingId());
        if (!Boolean.TRUE.equals(allocationCheck.getSufficient())) {
            String skuCodes = allocationCheck.getShortageItems().stream()
                    .map(WmsPackingAllocationCheckRespVo.ShortageItem::getSkuPdCode)
                    .filter(Objects::nonNull).distinct().collect(Collectors.joining(","));
            return BaseResult.ofFailWithArgs(WmsErrorCode.PACKING_ALLOCATION_INSUFFICIENT, skuCodes);
        }
        List<Long> idList = CollUtil.toList(updateReq.getBase().getPackingId());
        BaseResult<Boolean> result = inspectionBatchByIds(idList);
        log.info("拣配包装单送检结束，packingId：{}，success：{}",
                updateReq.getBase().getPackingId(), result.isSuccess());
        return result;
    }

    private BaseResult<Boolean> inspectionBatchByIds(List<Long> idList) {
        List<WmsOutQualityInspectionVo> inspectionVos = new ArrayList<>();
        List<WmsPackingBase> wmsPackingBases = baseMapper
                .selectList(new LambdaQueryWrapper<WmsPackingBase>().in(WmsPackingBase::getPackingId, idList));

        if (!ObjectUtil.equals(wmsPackingBases.size(), idList.size())) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_DATA_ERROR);
        }
        if (CollUtil.isNotEmpty(wmsPackingBases.stream()
                .map(WmsPackingBase::getPreparedBy)
                .filter(preparedBy -> Objects.equals(preparedBy, CommonConstants.SYSTEM_BY)).collect(Collectors.toList()))) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_BASE_NO_PREPARED);
        }
        // 检验状态可能为 NULL（历史手机端保存已污染的数据），按“不允许送检”处理而不是抛空指针
        List<Integer> list = wmsPackingBases.stream()
                .map(WmsPackingBase::getCheckStatus)
                .filter(checkStatus -> !WmsCheckStatusEnum.UN_INSPECTION.getValue().equals(checkStatus)).toList();
        if (CollUtil.isNotEmpty(list)) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_NOT_ALLOWED_INSPECTION);
        }

        for (WmsPackingBase packingBase : wmsPackingBases) {
            packingBase.setCheckStatus(WmsCheckStatusEnum.SUBMITTED_INSPECTION.getValue());

            WmsOutQualityInspectionVo inspectionVo = new WmsOutQualityInspectionVo();
            //出库检验单基础信息
            WmsOutQualityInspection inspection = new WmsOutQualityInspection();
            // 预生成出库检验单 ID：检验单与产品信息组装时需在落库前引用主键建立关联
            inspection.setInspectionId(IdWorker.getId());
            inspection.setSourceBillType(BizSourceBillTypeEnum.PACKING_SHEET.getValue());
            inspection.setSourceInspectionId(packingBase.getPackingId());
            inspectionVo.setInspection(inspection);

            //出库检验单源制单人信息
            WmsOutQualityInspectionSourceProducer sourceProducer = new WmsOutQualityInspectionSourceProducer();
            sourceProducer.setSourceBillUserId(packingBase.getPreparedBy());
            sourceProducer.setSourceBillUserName(packingBase.getPreparedName());
            inspectionVo.setProducers(CollUtil.newArrayList(sourceProducer));

            //出库检验单产品信息
            List<WmsPackingProduct> packingProductInfos = packingProductService.getPackingProductInfos(packingBase.getPackingId());

            List<Long> productIdList = packingProductInfos.stream().map(WmsPackingProduct::getPackingProductId).toList();
            List<WmsPackingProductSkuInfo> wmsPackingProductSkuInfos = packingProductSkuService.getSukInfosByPackingProductIds(productIdList);
            Map<Long, List<WmsPackingProductSkuInfo>> skuMap = wmsPackingProductSkuInfos.stream()
                    .collect(Collectors.groupingBy(WmsPackingProductSkuInfo::getPackingProductId));

            // 组织开启批次管理时按 WMS 分配事实拆批次行，与"仓库仓位-查看"弹窗同口径
            // （占用单据 + SKU 双层归组，防跨占用单据同 SKU 混摊）
            Map<Long, Map<Long, List<AllocatedInventoryDetailRespDto>>> allocationDetailsByAllocatedBill =
                    batchSwitchService.enabled()
                            ? loadInspectionAllocationDetails(packingBase, packingProductInfos, wmsPackingProductSkuInfos)
                            : Collections.emptyMap();

            List<WmsOutQualityInspectionProduct> spuList = Lists.newArrayList();
            for (WmsPackingProduct wmsPackingProduct : packingProductInfos) {
                buildWmsOutQualityInspectionProduct(spuList, packingBase, wmsPackingProduct,
                        skuMap.getOrDefault(wmsPackingProduct.getPackingProductId(), Collections.emptyList()),
                        allocationDetailsByAllocatedBill);
            }
            if (spuList.isEmpty()) {
                return BaseResult.ofFail(WmsErrorCode.PRODUCT_INFORMATION_QUERY_FAILED);
            }
            inspectionVo.setProducts(spuList);
            inspectionVos.add(inspectionVo);
        }

        //修改拣配包装单状态
        updateBatchById(wmsPackingBases);

        return outQualityInspectionService.generateWmsOutQualityInspection(inspectionVos);
    }

    /**
     * 送检批次拆行加载拣配包装单的 WMS 仓库仓位分配明细。
     *
     * <p>与"仓库仓位-查看"弹窗同源并按执行行收敛：2026-09-11 起拣配分配的执行锚为
     * 出运计划单（18）产品行，取本拣配单来源出运计划单的全部产品行作为执行行收敛范围，
     * 避免同一销售订单多张拣配单共用占用单据时分配互相混入（JP-260929-002 与
     * JP-260929-003 同销售订单实证：全量口径把两张单的批次按占比混摊进同一检验单）；
     * 工厂直发仓为直发不参与送检批次拆行。占用单据分组后每组一次远程查询，结果按
     * 占用单据 + SKU 双层归组，产品行构建时只取自身占用单据名下的分配事实拆行，
     * 防止同一拣配单合并多张销售订单且同 SKU 多行时跨占用单据混摊
     * （OI-261012-005 实证：跨单据并集占比摊回致行级批次归属与 WMS 真实分配错位）。
     * 出运计划产品行缺失（历史数据）时降级为占用单据全量口径并记录告警。</p>
     *
     * @param packingBase              拣配包装单
     * @param packingProductInfos      拣配包装单产品行
     * @param wmsPackingProductSkuInfos 拣配包装单 SKU 信息
     * @return 占用单据 + SKU 双层归组的仓库仓位分配明细（占用单据 ID → skuPdId → 分配明细）
     */
    private Map<Long, Map<Long, List<AllocatedInventoryDetailRespDto>>> loadInspectionAllocationDetails(
            WmsPackingBase packingBase, List<WmsPackingProduct> packingProductInfos,
            List<WmsPackingProductSkuInfo> wmsPackingProductSkuInfos) {
        // 1. 产品行按占用单据分组：售后场景占用售后单，普通场景占用各自销售订单
        Map<Long, List<WmsPackingProduct>> productsByAllocatedBill = new LinkedHashMap<>();
        for (WmsPackingProduct product : packingProductInfos) {
            Long allocatedBillId = resolveAllocatedBillId(packingBase, product);
            if (allocatedBillId == null) {
                continue;
            }
            productsByAllocatedBill.computeIfAbsent(allocatedBillId, key -> new ArrayList<>()).add(product);
        }
        if (productsByAllocatedBill.isEmpty()) {
            return Collections.emptyMap();
        }
        // 2. 解析来源出运计划单产品行（分配执行锚），按执行行收敛查询范围
        List<Long> executionLineIds = packingBase.getSourceOrderId() == null ? Collections.emptyList()
                : invoiceProductService.queryByOrderId(packingBase.getSourceOrderId()).stream()
                        .map(WmsInvoiceProduct::getInvoiceProductId)
                        .filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(executionLineIds)) {
            log.warn("拣配包装单送检==》packingId {} 未解析到出运计划产品行，批次拆行降级为占用单据全量口径",
                    packingBase.getPackingId());
        }
        // 3. 每个占用单据一次远程查询（非直发仓库类型），结果按 占用单据 + SKU 双层归组：
        // 批次拆行事实与占用单据绑定，跨占用单据同 SKU 禁止互相混入
        Map<Long, Map<Long, List<AllocatedInventoryDetailRespDto>>> result = new HashMap<>();
        for (Map.Entry<Long, List<WmsPackingProduct>> entry : productsByAllocatedBill.entrySet()) {
            Set<Long> groupedProductIds = entry.getValue().stream()
                    .map(WmsPackingProduct::getPackingProductId).collect(Collectors.toSet());
            List<Long> skuPdIds = wmsPackingProductSkuInfos.stream()
                    .filter(skuInfo -> groupedProductIds.contains(skuInfo.getPackingProductId()))
                    .map(WmsPackingProductSkuInfo::getSkuPdId).distinct().toList();
            if (CollUtil.isEmpty(skuPdIds)) {
                continue;
            }
            Integer reservationBillType = resolveReservationBillType(packingBase, entry.getValue());
            List<AllocatedInventoryWarehouseRespDto> remoteResults = queryInspectionAllocations(
                    packingBase, entry.getKey(), skuPdIds, reservationBillType, executionLineIds);
            for (AllocatedInventoryWarehouseRespDto remote : remoteResults) {
                if (CollUtil.isEmpty(remote.getAllocationDetails())) {
                    continue;
                }
                result.computeIfAbsent(entry.getKey(), billKey -> new HashMap<>())
                        .computeIfAbsent(remote.getSkuPdId(), skuKey -> new ArrayList<>())
                        .addAll(remote.getAllocationDetails());
            }
        }
        return result;
    }

    /**
     * 解析拣配产品行的占用单据 ID：售后场景占用售后单，普通场景占用产品行销售订单。
     *
     * @param packingBase 拣配包装单
     * @param product     拣配包装单产品行
     * @return 占用单据 ID，产品行无销售订单且非售后场景时返回 null
     */
    private Long resolveAllocatedBillId(WmsPackingBase packingBase, WmsPackingProduct product) {
        return ObjectUtil.isNotNull(packingBase.getAfterSalesOrderId())
                ? packingBase.getAfterSalesOrderId() : product.getSaleOrderId();
    }

    /**
     * 送检分配明细查询：可解析执行行时按执行行收敛（与出库确认按执行行扣减范围一致），
     * 否则降级为占用单据全量口径。
     *
     * @param packingBase         拣配包装单
     * @param allocatedBillId     占用单据 ID
     * @param skuPdIds            SKU 产品 ID 集合
     * @param reservationBillType 占用单据类型，执行行收敛时必传
     * @param executionLineIds    出运计划产品行集合
     * @return 按 SKU 聚合的分配明细
     */
    private List<AllocatedInventoryWarehouseRespDto> queryInspectionAllocations(
            WmsPackingBase packingBase, Long allocatedBillId, List<Long> skuPdIds,
            Integer reservationBillType, List<Long> executionLineIds) {
        if (CollUtil.isNotEmpty(executionLineIds) && reservationBillType != null) {
            return wmsInvRemoteQueryService.allocatedInventoryWarehouseBatchQuery(
                    packingBase.getOrgId(), allocatedBillId, reservationBillType, skuPdIds,
                    INSPECTION_SPLIT_WAREHOUSE_TYPES, executionLineIds);
        }
        return wmsInvRemoteQueryService.allocatedInventoryWarehouseBatchQuery(
                packingBase.getOrgId(), allocatedBillId, skuPdIds, INSPECTION_SPLIT_WAREHOUSE_TYPES);
    }

    /**
     * 解析占用单据类型：售后场景为售后单，普通场景取产品行销售订单类型。
     *
     * @param packingBase 拣配包装单
     * @param products    同一占用单据下的产品行
     * @return 占用单据类型，缺失时返回 null（此时降级全量查询）
     */
    private Integer resolveReservationBillType(WmsPackingBase packingBase, List<WmsPackingProduct> products) {
        if (ObjectUtil.isNotNull(packingBase.getAfterSalesOrderId())) {
            return BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue();
        }
        return products.stream().map(WmsPackingProduct::getSaleOrderType)
                .filter(Objects::nonNull).findFirst().orElse(null);
    }

    /**
     * 动态修改产品的合格数量
     *
     * @param req 修改拣配包装单产品合格数量参数
     */
    public void updateQualifiedNum(WmsPackingInspectionReq req) {
        log.info("动态修改拣配包装单产品合格数量，packingId：{}，lineCount：{}",
                req.getPackingId(), CollUtil.size(req.getPdIdAndQualifiedNum()));

        List<WmsPackingProduct> packingProductInfos = packingProductService.getPackingProductInfos(req.getPackingId());
        List<WmsPackingInspectionReq.PdQualifiedNum> pdIdAndQualifiedNum = req.getPdIdAndQualifiedNum();
        Map<Long, BigDecimal> map = pdIdAndQualifiedNum.stream().collect(Collectors
                .toMap(WmsPackingInspectionReq.PdQualifiedNum::getPackingProductId,
                        WmsPackingInspectionReq.PdQualifiedNum::getQualifiedNum));

        //过滤处产品需要修改的参数
        List<WmsPackingProduct> needUpdateEntities = packingProductInfos.stream()
                .filter(item -> map.containsKey(item.getPackingProductId())).toList();

        for (WmsPackingProduct product : needUpdateEntities) {
            if (ObjectUtil.isNotNull(product.getQualifiedNum())) {
                if (product.getQualifiedNum().compareTo(product.getSendNum()) < 0) {
                    BigDecimal add = product.getQualifiedNum().add(map.get(product.getPackingProductId()));
                    product.setQualifiedNum(add);
                }
            } else {
                product.setQualifiedNum(map.get(product.getPackingProductId()));
            }
        }

        packingProductService.updateBatchById(needUpdateEntities);
        log.info("动态修改拣配包装单产品合格数量完成，packingId：{}，updated：{}", req.getPackingId(), needUpdateEntities.size());
    }

    /**
     * 检验通过后修改单据检验状态
     *
     * @param packingId 拣配包装单id
     */
    public void updatePackingStatus(Long packingId) {
        baseMapper.update(new LambdaUpdateWrapper<WmsPackingBase>()
                .set(WmsPackingBase::getCheckStatus, WmsCheckStatusEnum.VERIFIED.getValue())
                .eq(WmsPackingBase::getPackingId, packingId));
    }

    /**
     * 按拣配包装单产品行查询仓库仓位分配概览。
     *
     * <p>供拣配包装单"仓库仓位"弹窗查询；销售出库单"仓库仓位-查看"按来源拣配包装单
     * 转发复用（WmsOutboundDeliveryWarehouseService）。手工分配弹窗走独立的 allocation 系列接口。
     * 返参为"外层产品信息 + SKU 页签"结构（2026-08-27 对齐 allocation/detail），
     * 每页签 `allocationItems` 承载该 SKU 的仓库仓位批次明细。</p>
     *
     * @param packingProductId 商品id
     * @param packingId        拣配包装单id
     * @return 仓库仓位信息
     */
    public BaseResult<WmsAllocatedInventoryWarehouseRespVo> queryPdInfoFromPosition(
            Long packingId, Long packingProductId) {
        log.info("查询拣配包装单产品仓库仓位分配，packingId：{}，packingProductId：{}", packingId, packingProductId);
        // 1. 校验单据存在、查看权限与产品 SKU 信息。
        WmsPackingBase wmsPackingBase = baseMapper.selectById(packingId);
        if (ObjectUtil.isNull(wmsPackingBase)) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_NOT_EXIST);
        }
        BizOrderPreAuthorizeVo authorizeVo = new BizOrderPreAuthorizeVo();
        authorizeVo.setCreateBy(wmsPackingBase.getCreateBy());
        authorizeVo.setOrderId(wmsPackingBase.getPackingId());
        authorizeVo.setOrderType(BizSourceBillTypeEnum.PACKING_SHEET.getValue());
        if (!Boolean.TRUE.equals(preAuthorizeService.checkCurrentMenu(authorizeVo))) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_VIEW_PERMISSION_DENIED);
        }
        // 获取拣配包装单产品信息
        WmsPackingProduct packingProduct = packingProductService.getPackingProductsByProductId(packingProductId);
        if (Objects.isNull(packingProduct) || !Objects.equals(packingProduct.getPackingId(), packingId)) {
            return BaseResult.ofFail(WmsErrorCode.PACKING_PRODUCT_NOT_EXIST);
        }
        List<WmsPackingProductSkuInfo> productSkuInfos = packingProductSkuService.getSukInfosByPackingProductIds(Lists.newArrayList(packingProductId));
        if (CollUtil.isEmpty(productSkuInfos)) {
            return BaseResult.ofFail(WmsErrorCode.SKU_INFORMATION_QUERY_FAILED);
        }
        //获取产品档案sku信息
        List<Long> skuPdIds = productSkuInfos.stream().map(WmsPackingProductSkuInfo::getSkuPdId).distinct().toList();
        List<PdSkuPageVo> skuPageVos = pdInfoSkuService.getSkuInfoBySkuIds(skuPdIds);
        if (CollUtil.isEmpty(skuPageVos)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_PRODUCTION_MATERIAL_PRODUCT_SEL_ERROR);
        }
        Map<Long, List<WmsPackingProductSkuInfo>> skuPdIdMap = productSkuInfos.stream().collect(Collectors.groupingBy(WmsPackingProductSkuInfo::getSkuPdId));
        // 2. 按占用单据与仓库类型口径查询 WMS 分配明细。
        // 售后场景占用单据为售后单，普通场景为销售订单；执行范围查询需要占用单据类型
        Integer reservationBillType = ObjectUtil.isNotNull(wmsPackingBase.getAfterSalesOrderId())
                ? BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue()
                : packingProduct.getSaleOrderType();
        // 售后场景占用单据为售后单，普通场景为销售订单；占用单据类型缺失的历史数据不收敛，退回占用单据全量口径
        boolean scopedByExecution = reservationBillType != null;
        // 历史非直发拣配可能使用直发仓库存；仅在有效拣配且能精确收敛执行行时展示实际仓别。
        boolean actualWarehouseTypes = scopedByExecution && (Objects.equals(wmsPackingBase.getBillStatus(),
                BizOrderStatusEnum.UN_COMPLETED.getValue()) || Objects.equals(wmsPackingBase.getBillStatus(),
                BizOrderStatusEnum.EXECUTE.getValue()) || Objects.equals(wmsPackingBase.getBillStatus(),
                BizOrderStatusEnum.COMPLETED.getValue()));
        List<Integer> requestedWarehouseTypes = ObjectUtil.isNotNull(wmsPackingBase.getAfterSalesOrderId())
                || actualWarehouseTypes
                ? allWarehouseTypes() : packingWarehouseTypes(productSkuInfos);
        Map<Long, AllocatedInventoryWarehouseRespDto> remoteBySku = queryPackingWarehouseAllocations(
                wmsPackingBase, packingProduct, skuPdIds, reservationBillType, requestedWarehouseTypes);
        // 外层为产品行维度静态信息；供应商名称取 SKU 主数据去重唯一值，不一致时置空由前端按页签展示
        List<String> supplierNames = skuPageVos.stream().map(PdSkuPageVo::getSupplierName)
                .filter(CharSequenceUtil::isNotBlank).distinct().toList();
        // 3. 按产品行 + SKU 页签组装返回，数量与分配明细下沉页签。
        WmsAllocatedInventoryWarehouseRespVo result = new WmsAllocatedInventoryWarehouseRespVo();
        result.setPdId(packingProduct.getPdId());
        result.setPdCode(packingProduct.getPdCode());
        result.setPdCnName(packingProduct.getPdCnName());
        result.setMeterUnitName(packingProduct.getMeterUnitName());
        result.setOrderNum(packingProduct.getOrderNum());
        result.setSupplierName(supplierNames.size() == 1 ? supplierNames.get(0) : null);
        // 页签顺序保持 SKU 首现顺序，原 SKU 级数量与分配明细下沉页签
        List<WmsAllocatedInventorySkuTabRespVo> skuTabs = new ArrayList<>();
        // 已作废拣配包装单的分配已随作废释放，查空为预期终态而非数据缺失，返回空分配
        // 页签避免作废单详情查看报错；本方法由拣配单详情弹窗与销售出库单详情转发共用
        boolean packingCancelled = Objects.equals(wmsPackingBase.getBillStatus(),
                BizOrderStatusEnum.CANCELLED.getValue());
        boolean batchManagementEnabled = batchSwitchService.enabled();
        BigDecimal totalAllocatedQty = BigDecimal.ZERO;
        BigDecimal totalSendNum = BigDecimal.ZERO;
        BigDecimal totalPickingQty = BigDecimal.ZERO;
        for (Long skuPdId : skuPdIds) {
            WmsPackingProductSkuInfo productSkuInfo = skuPdIdMap.get(skuPdId).get(0);
            List<Integer> skuWarehouseTypes = ObjectUtil.isNotNull(wmsPackingBase.getAfterSalesOrderId())
                    || actualWarehouseTypes
                    ? requestedWarehouseTypes : packingWarehouseTypes(skuPdIdMap.get(skuPdId));
            AllocatedInventoryWarehouseRespDto remote = remoteBySku.get(skuPdId);
            List<WmsAllocatedInventoryDetailRespVo> allocationDetails = remote == null
                    ? Collections.emptyList()
                    : BeanUtil.copyToList(remote.getAllocationDetails(), WmsAllocatedInventoryDetailRespVo.class).stream()
                    .filter(detail -> skuWarehouseTypes.contains(detail.getWarehouseType())).toList();
            WmsAllocatedPositionUtil.applyBatchDisplay(allocationDetails, batchManagementEnabled);
            // 已提交单据（执行中/已完成）按提交时点冻结剩余有效天数，未完成单据保持实时口径
            WmsAllocatedPositionUtil.applyRemainingDays(allocationDetails,
                    WmsAllocatedPositionUtil.toBaseDate(wmsPackingBase.getUpdateTime()),
                    !Objects.equals(wmsPackingBase.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue()));
            if (CollUtil.isEmpty(allocationDetails) && !packingCancelled) {
                return BaseResult.ofFailWithArgs(WmsErrorCode.FROZEN_PRODUCT_INVENTORY_INFORMATION_QUERY_FAILED_EXT,
                        productSkuInfo.getSkuPdCode());
            }
            BigDecimal allocatedQty = allocationDetails.stream()
                    .map(WmsAllocatedInventoryDetailRespVo::getAllocatedQuantity)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            WmsAllocatedInventorySkuTabRespVo skuTab = new WmsAllocatedInventorySkuTabRespVo();
            skuTab.setSkuPdId(productSkuInfo.getSkuPdId());
            skuTab.setSkuPdCode(productSkuInfo.getSkuPdCode());
            // 该 SKU 全部重复行非直发数量合计，页签拣配数量与外层汇总共用同一口径
            BigDecimal skuNonDirectDeliveryNum = skuPdIdMap.get(skuPdId).stream()
                    .map(WmsPackingProductSkuInfo::getNonDirectDeliveryNum)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            skuTab.setSendNum(productSkuInfo.getSendNum());
            skuTab.setDirectDeliveryNum(productSkuInfo.getDirectDeliveryNum());
            skuTab.setNonDirectDeliveryNum(skuNonDirectDeliveryNum);
            skuTab.setAllocatedQty(allocatedQty);
            skuTab.setAllocationItems(allocationDetails);
            skuTabs.add(skuTab);
            totalAllocatedQty = totalAllocatedQty.add(allocatedQty);
            // 外层发货数量=各页签发货数量之和、拣配数量=各页签非直发数量之和，供弹窗顶部展示
            totalSendNum = totalSendNum.add(
                    ObjectUtil.defaultIfNull(productSkuInfo.getSendNum(), BigDecimal.ZERO));
            totalPickingQty = totalPickingQty.add(skuNonDirectDeliveryNum);
        }
        result.setSendNum(totalSendNum);
        result.setPickingQty(totalPickingQty);
        result.setAllocatedQty(totalAllocatedQty);
        result.setSkuTabs(skuTabs);
        log.info("查询拣配包装单产品仓库仓位分配完成，packingId：{}，skuTabCount：{}", packingId, skuTabs.size());
        return BaseResult.ofSuccess(result);
    }

    /**
     * JP查看与CK转发共用执行行和原拣货范围，聚合前排除兄弟直发分配。
     */
    private Map<Long, AllocatedInventoryWarehouseRespDto> queryPackingWarehouseAllocations(
            WmsPackingBase packing, WmsPackingProduct product, List<Long> skuPdIds,
            Integer reservationBillType, List<Integer> warehouseTypes) {
        AllocatedInventoryWarehouseBatchQueryReqDto query = new AllocatedInventoryWarehouseBatchQueryReqDto();
        query.setOrgId(packing.getOrgId());
        query.setAllocatedBillId(ObjectUtil.isNotNull(packing.getAfterSalesOrderId())
                ? packing.getAfterSalesOrderId() : product.getSaleOrderId());
        query.setReservationBillType(reservationBillType);
        query.setSkuPdIds(skuPdIds);
        query.setWarehouseTypes(warehouseTypes);
        if (reservationBillType != null) {
            List<Long> executionLineIds = invoiceProductService.queryByOrderId(packing.getSourceOrderId()).stream()
                    .filter(item -> Objects.equals(item.getPdId(), product.getPdId())
                            && Objects.equals(item.getSaleId(), product.getSaleOrderId())
                            && Objects.equals(item.getSaleType(), product.getSaleOrderType()))
                    .map(WmsInvoiceProduct::getInvoiceProductId).distinct().toList();
            if (executionLineIds.size() != 1) {
                throw new ServiceException(WmsErrorCode.WMS_SOURCE_PRODUCT_AMBIGUOUS, packing.getPackingId(), product.getPdId());
            }
            query.setExecutionBillProductIds(executionLineIds);
            ExecutionBillInfoDto pickingBill = new ExecutionBillInfoDto();
            pickingBill.setExecutionBillType(BizSourceBillTypeEnum.PACKING_SHEET.getValue());
            pickingBill.setExecutionBillId(packing.getPackingId());
            query.setPickingExecutionBill(pickingBill);
            // 标准仓仅约束未拣分量，历史其他仓别由本JP原拣货证明后召回。
            query.setWarehouseTypes(List.of(WarehouseTypeEnum.STANDARD.getValue()));
        }
        return wmsInvRemoteQueryService.allocatedInventoryWarehouseBatchQuery(query).stream()
                .collect(Collectors.toMap(AllocatedInventoryWarehouseRespDto::getSkuPdId,
                        item -> item, (left, right) -> left));
    }

    private List<Integer> packingWarehouseTypes(List<WmsPackingProductSkuInfo> skuInfos) {
        BigDecimal directQuantity = skuInfos.stream().map(WmsPackingProductSkuInfo::getDirectDeliveryNum)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal nonDirectQuantity = skuInfos.stream().map(WmsPackingProductSkuInfo::getNonDirectDeliveryNum)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<Integer> warehouseTypes = new ArrayList<>();
        if (nonDirectQuantity.signum() > 0) {
            warehouseTypes.add(WarehouseTypeEnum.STANDARD.getValue());
            warehouseTypes.add(WarehouseTypeEnum.GIVEAWAYS.getValue());
            warehouseTypes.add(WarehouseTypeEnum.DEFECTIVE.getValue());
        }
        if (directQuantity.signum() > 0) {
            warehouseTypes.add(WarehouseTypeEnum.FACTORY_DIRECT.getValue());
        }
        return warehouseTypes.isEmpty()
                ? List.of(WarehouseTypeEnum.STANDARD.getValue(), WarehouseTypeEnum.GIVEAWAYS.getValue(),
                WarehouseTypeEnum.DEFECTIVE.getValue(), WarehouseTypeEnum.FACTORY_DIRECT.getValue())
                : warehouseTypes;
    }

    /**
     * 返回只读仓库仓位查询允许展示的全部仓别。
     *
     * @return 标准、赠品、次品及直发仓别
     */
    private List<Integer> allWarehouseTypes() {
        return List.of(WarehouseTypeEnum.STANDARD.getValue(), WarehouseTypeEnum.GIVEAWAYS.getValue(),
                WarehouseTypeEnum.DEFECTIVE.getValue(), WarehouseTypeEnum.FACTORY_DIRECT.getValue());
    }

    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        WmsPackingBase orderBase = baseMapper.selectById(orderId);
        if (Objects.isNull(orderBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NOT_EXIST);
        }
        BizExcelPrintCodeAccountVo vo = new BizExcelPrintCodeAccountVo();
        vo.setOrderCode(orderBase.getBillCode());
        vo.setCollectionAccountId(null);
        return vo;
    }

    /**
     * 获取所有关联销售订单的唛头信息列表
     *
     * @param packingId 减配包装单id
     * @return 关联销售订单的唛头信息列表
     */
    public BaseResult<List<WmsPackingMarkVo>> marks(Long packingId) {
        log.info("查询拣配包装单关联销售订单唛头，packingId：{}", packingId);
        // 1. 校验单据并汇总产品行关联的销售订单身份。
        WmsPackingBase wmsPackingBase = baseMapper.selectById(packingId);
        if (ObjectUtil.isNotNull(wmsPackingBase)) {
            List<WmsPackingProduct> packingProductInfos = packingProductService.getPackingProductInfos(packingId);
            //此处出现异常现象，上有单据生成的产品中saleOrderType为null，无法识别唛头来源单据，所以这里赋值为-999，为null时候聪出运计划单中获取saleOrderType
            Map<Long, Integer> saleOrderMap = packingProductInfos.stream().filter(item -> ObjectUtil.isNotNull(item.getSaleOrderId()))
                    .collect(Collectors.toMap(WmsPackingProduct::getSaleOrderId,
                            entry -> Optional.ofNullable(entry.getSaleOrderType()).orElse(-999),
                            (oldValue, newValue) -> newValue));
            Map<Long, String> saleOrderInfo = packingProductInfos.stream()
                    .filter(item ->
                            ObjectUtil.isNotNull(item.getSaleOrderId()) && ObjectUtil.isNotNull(item.getSaleOrderCode()))
                    .collect(Collectors.toMap(WmsPackingProduct::getSaleOrderId,
                            WmsPackingProduct::getSaleOrderCode, (oldValue, newValue) -> newValue));

            if (CollUtil.isEmpty(saleOrderInfo)) {
                return BaseResult.ofSuccess();
            }
            List<WmsPackingMarkVo> marks = new ArrayList<>(saleOrderMap.size());
            // 2. 逐销售订单解析唛头来源并组装返回。
            for (Map.Entry<Long, Integer> longIntegerEntry : saleOrderMap.entrySet()) {
                List<BizFileResp> files = fileRelatedSearchService.getFullFileByObjId(longIntegerEntry.getKey());
                BizExportMarkVo mark;
                Integer saleType;
                if (ObjectUtil.equals(longIntegerEntry.getValue(), -999)) {
                    WmsInvoiceBase base = wmsInvoiceService.getById(wmsPackingBase.getSourceOrderId());
                    saleType = base.getSaleType();
                } else {
                    saleType = longIntegerEntry.getValue();
                }
                if (ObjectUtil.equals(saleType, BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue())) {
                    BizGiveawayOrderBase orderBase = giveawayOrderBaseService.getById(longIntegerEntry.getKey());
                    mark = giveawayOrderBaseService.getGiveawayMarks(orderBase.getOrderId(), files,
                            orderBase.getSaleOrderId());
                } else {
                    mark = exportOrderBaseService.getMarkByOrderId(longIntegerEntry.getKey(), files);
                }
                WmsPackingMarkVo wmsPackingMarkVo = new WmsPackingMarkVo();
                BeanUtil.copyProperties(mark, wmsPackingMarkVo);
                wmsPackingMarkVo.setSaleOrderId(mark.getExportOdId());
                wmsPackingMarkVo.setSaleOrderCode(saleOrderInfo.get(mark.getExportOdId()));
                wmsPackingMarkVo.setSaleOrderType(saleType);
                marks.add(wmsPackingMarkVo);
            }
            log.info("查询拣配包装单关联销售订单唛头完成，packingId：{}，markCount：{}", packingId, marks.size());
            return BaseResult.ofSuccess(marks);
        }
        return null;
    }

    /**
     * 查询指定拣配产品关联的包裹信息。
     *
     * @param packingId 拣配包装单 ID
     * @param packingProductId 拣配产品行 ID
     * @return 产品关联包裹列表
     */
    public List<WmsMobilePackingPdParcelsResp> parcelsByPdId(Long packingId, Long packingProductId) {
        return baseMapper.parcelsByPdId(packingId, packingProductId);
    }

    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<WmsPackingDetailResp> baseResult = this.detail(orderId);
        if (baseResult.isSuccess()) {
            WmsPackingDetailResp detailData = baseResult.getData();
            detailData.setFormId(orderId);
            SecurityUserInfo user = SecurityUtil.getUser();
            detailData.setPrintOrgId(user.getOrgId());
            detailData.setPrintUserId(detailData.getPackingBase().getPreparedBy());
            return detailData;
        }
        return null;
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
        List<WmsPackingBase> manages = this.list(new LambdaQueryWrapper<WmsPackingBase>()
                .in(WmsPackingBase::getPackingId, ids));
        for (WmsPackingBase info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getBillCode());
            model.setObjId(info.getPackingId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 获取是否开启检验
     *
     * @return true开启false否
     */
    public Boolean getOutQualityParams() {
        String paramKey = SysParamKeyEnum.OUT_QUALITY_INSPECTION.getParamKey();
        Long orgId = SecurityUtil.getUser().getOrgId();
        SysParamSetting paramSetting = sysParamSettingService.getParamValueByKeyAndOrg(paramKey, orgId);
        return Boolean.valueOf(paramSetting.getParamValue());
    }

    public List<WmsPackingProduct> getPackingProductWithSaleOrderId(Long saleId, Integer saleType) {

        return packingProductService.getPackingProductWithSaleOrderId(saleId, saleType);
    }

    /**
     * 在销售订单变更事务内批量更新关联拣配产品。
     *
     * @param hitProducts 待更新的拣配产品
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateProducts(List<WmsPackingProduct> hitProducts) {
        if (CollUtil.isEmpty(hitProducts)) {
            return;
        }
        List<Long> packingIds = hitProducts.stream().map(WmsPackingProduct::getPackingId)
                .filter(Objects::nonNull).distinct().sorted().toList();
        List<WmsPackingBase> packingBases = listByIds(packingIds);
        packingOperationLockService.acquireAll(packingBases);
        if (packingBases.size() != packingIds.size() || packingPickSagaService.isProcessing(packingIds)) {
            throw new ServiceException(WmsErrorCode.PACKING_IS_BEING_OPERATED);
        }
        packingProductService.updateBatchById(hitProducts, 50);
    }

    /**
     * 根据拣配包装单id集合物理删除拣配包装单
     *
     * @param packingIdList 拣配包装单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void physicalDelete(List<Long> packingIdList) {
        physicalDelete(packingIdList, null);
    }

    /**
     * 按ID集合物理删除拣配包装单，可排除当前撤回任务。
     * 出运计划撤回任务清理自己的下游拣配单时，传入当前任务ID，避免阻止自身处理；普通删除入口不排除任务，其他未结束任务仍会阻止删除。
     *
     * @param packingIdList 拣配包装单id集合
     * @param excludeSagaId 需要排除的 Saga 实例 ID；为空时不排除
     */
    @Transactional(rollbackFor = Exception.class)
    public void physicalDelete(List<Long> packingIdList, Long excludeSagaId) {
        if (CollUtil.isEmpty(packingIdList)) {
            return;
        }
        List<Long> distinctPackingIds = packingIdList.stream().filter(Objects::nonNull).distinct().sorted().toList();
        log.info("物理删除拣配包装单，packingIds：{}", distinctPackingIds);
        List<WmsPackingBase> packingBases = listByIds(distinctPackingIds);
        packingOperationLockService.acquireAll(packingBases);
        if (packingBases.size() != distinctPackingIds.size()
                || packingPickSagaService.isProcessing(distinctPackingIds, excludeSagaId)) {
            throw new ServiceException(WmsErrorCode.PACKING_IS_BEING_OPERATED);
        }
        // 获取产品信息
        wmsPackingProductService.deleteProductsByPackingIds(distinctPackingIds);
        // 关联单据
        orderTraceService.updateChildTraceParentId(distinctPackingIds);
        // 删除溯源记录
        orderTraceService.delete(distinctPackingIds);
        // 删除备注信息
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(distinctPackingIds,
                BizSourceBillTypeEnum.PACKING_SHEET.getValue());
        // 基础信息
        baseMapper.physicsDeleteBatchIds(distinctPackingIds);
        log.info("物理删除拣配包装单完成，count：{}", distinctPackingIds.size());
    }
}
