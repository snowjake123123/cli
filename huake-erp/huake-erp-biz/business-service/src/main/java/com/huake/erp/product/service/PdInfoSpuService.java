package com.huake.erp.product.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.business.service.BizOrderLockService;
import com.huake.erp.business.vo.req.BizAfterSalesSelectProductReq;
import com.huake.erp.business.vo.req.inq.InqSaleInquiryRecordReqVo;
import com.huake.erp.business.vo.resp.BizAfterSaleSpuProductSelectRespVo;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryRecordVo;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.ExcelExportUtil;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.annotation.SysBatchEdit;
import com.huake.erp.model.base.annotation.SysEdit;
import com.huake.erp.model.base.constants.BaseDataTypeConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.RedisCachePreFixEnum;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.enums.TablePreFixEnum;
import com.huake.erp.model.base.model.KeyValuePair;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.PopErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysBrand;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.entity.SysMeteringUnit;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.DocCategoryAuthTypeEnum;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.model.system.vo.req.BatchGeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.BizBillIdAndBillCode;
import com.huake.erp.model.system.vo.req.ExcelExportVo;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysBaseDataReqVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import com.huake.erp.product.dao.PdInfoSpuMapper;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.product.entity.PdSkuBarcode;
import com.huake.erp.product.dao.PdSkuBarcodeMapper;
import com.huake.erp.product.entity.PdBaseCategory;
import com.huake.erp.product.entity.PdImgAlbumRelation;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoInventory;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.entity.PdPriceSku;
import com.huake.erp.product.entity.PdPriceSpu;
import com.huake.erp.product.entity.ProductCategory;
import com.huake.erp.product.entity.ProductMainIndustry;
import com.huake.erp.product.enums.PdPriceTypeEnum;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.product.enums.ProductTypeEnum;
import com.huake.erp.product.enums.SupplierTypeEnum;
import com.huake.erp.product.service.wms.ProductSkuModifiedDispatchService;
import com.huake.erp.product.util.PdCodeUtil;
import com.huake.erp.product.util.PdImportValidUtil;
import com.huake.erp.product.vo.req.PdExportReqVo;
import com.huake.erp.product.vo.req.PdExportVo;
import com.huake.erp.product.vo.req.PdImportVo;
import com.huake.erp.product.vo.req.PdInfoInventoryUpsertVo;
import com.huake.erp.product.vo.req.PdReqVo;
import com.huake.erp.product.vo.req.PdSkuUpsertVo;
import com.huake.erp.product.vo.req.PdSpuArchiveVo;
import com.huake.erp.product.vo.req.PdSupplierReqVo;
import com.huake.erp.product.vo.req.PdSupplierSelVo;
import com.huake.erp.product.vo.req.ProductAfterSalesRecordReqVo;
import com.huake.erp.product.vo.req.ProductBaseUpsertVo;
import com.huake.erp.product.vo.req.ProductDetailUpsertVo;
import com.huake.erp.product.vo.req.ProductEditDataVo;
import com.huake.erp.product.vo.req.ProductExternalOrderReqVo;
import com.huake.erp.product.vo.req.ProductInquiryRecordReqVo;
import com.huake.erp.product.vo.req.ProductModifyFieldParam;
import com.huake.erp.product.vo.req.ProductModifyFieldVo;
import com.huake.erp.product.vo.req.ProductPageSelVo;
import com.huake.erp.product.vo.req.ProductPurchaseRecordReqVo;
import com.huake.erp.product.vo.req.ProductQuotationRecordReqVo;
import com.huake.erp.product.vo.req.ProductSalesRecordReqVo;
import com.huake.erp.product.vo.req.ProductUpsertSimpleVo;
import com.huake.erp.product.vo.req.ProductUpsertVo;
import com.huake.erp.product.vo.resp.PdHsInfoVo;
import com.huake.erp.product.vo.resp.PdInfoInventoryRespVo;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import com.huake.erp.product.vo.resp.PdSkuRespVo;
import com.huake.erp.product.vo.resp.PdSpuTreeVo;
import com.huake.erp.product.vo.resp.PdSupplierRespVo;
import com.huake.erp.product.vo.resp.ProductAfterSalesRecordRespVo;
import com.huake.erp.product.vo.resp.ProductExternalOrderRespVo;
import com.huake.erp.product.vo.resp.ProductInfoAppRespVo;
import com.huake.erp.product.vo.resp.ProductInfoCopyRespVo;
import com.huake.erp.product.vo.resp.ProductInfoDetailRespVo;
import com.huake.erp.product.vo.resp.ProductInfoOtherRespVo;
import com.huake.erp.product.vo.resp.ProductInfoRespVo;
import com.huake.erp.product.vo.resp.ProductInfoSpuRespVo;
import com.huake.erp.product.vo.resp.ProductInquiryRecordRespVo;
import com.huake.erp.product.vo.resp.ProductPackageVo;
import com.huake.erp.product.vo.resp.ProductPageRespVo;
import com.huake.erp.product.vo.resp.ProductPurchaseRecordRespVo;
import com.huake.erp.product.vo.resp.ProductQuotationRecordRespVo;
import com.huake.erp.product.vo.resp.ProductSalesRecordRespVo;
import com.huake.erp.product.vo.resp.ProductSkuListResp;
import com.huake.erp.product.vo.resp.ProductSpuListResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.DocCategoryAuthorizeService;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysBrandService;
import com.huake.erp.system.service.SysGeographicalAreaService;
import com.huake.erp.system.service.SysGeographicalCountryService;
import com.huake.erp.system.service.SysMeteringUnitService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.service.rule.BatchGetCodeService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import com.huake.erp.wms.enums.WmsInspectionTypeEnum;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import io.netty.util.internal.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 产品基本信息表 服务实现类
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Slf4j
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.PRODUCT_IMAGE, FileObjTypeEnum.RELEVANT_FILE})
public class PdInfoSpuService extends ServiceImpl<PdInfoSpuMapper, PdInfoSpu> implements IFileObjService {
    @Resource
    private final PdInfoPrintService pdInfoPrintService = new PdInfoPrintService();
    @Resource
    private PdInfoSpuService pdInfoService;
    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private BatchGetCodeService batchGetCodeService;
    @Resource
    private PdBaseCategoryService pdBaseCategoryService;
    @Resource
    private ProductCategoryService productCategoryService;
    @Resource
    private PdPackageService pdPackageService;
    @Resource
    private PdInfoInventoryService pdInfoInventoryService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private PdSkuBarcodeMapper pdSkuBarcodeMapper;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private PdPriceSpuService pdSpuPriceService;
    @Resource
    private PdImportValidUtil pdImportValidUtil;
    @Resource
    private SysBrandService sysBrandService;
    @Resource
    private SysGeographicalAreaService sysGeographicalAreaService;
    @Resource
    private SysGeographicalCountryService sysGeographicalCountryService;
    @Resource
    private SysBaseDataService sysBaseDataService;
    @Resource
    private SysParamSettingService paramSettingService;
    @Resource
    private BpSupplierArchivesService supplierService;
    @Resource
    private PdBaseCategoryService baseCategoryService;
    @Resource
    private DocCategoryAuthorizeService categoryAuthorizeService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private PdCompletionRateService completionRateService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private SysMeteringUnitService sysMeteringUnitService;
    @Resource
    private ProductMainIndustryService productMainIndustryService;
    @Resource
    private PdImgAlbumRelationService imgAlbumRelationService;
    @Resource
    private ProductSkuModifiedDispatchService productSkuModifiedDispatchService;

    public BaseResult<String> getSkuPdCode(Long pdId) {
        PdInfoSpu pdInfoSpu = baseMapper.selectById(pdId);
        if (ObjectUtil.isNull(pdInfoSpu)) {
            return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
        }
        AtomicInteger skuNumRecord = new AtomicInteger(pdInfoSpu.getSkuNumRecord());
        String code = pdInfoSpu.getPdCode() + String.format("-K%03d", skuNumRecord.incrementAndGet());
        pdInfoSpu.setSkuNumRecord(skuNumRecord.get());
        baseMapper.updateById(pdInfoSpu);
        return BaseResult.ofSuccess(code);
    }

    public BaseResult<Boolean> getIsAllowRelatedCustomsParams() {
        SysParamSetting paramSetting = paramSettingService.getParamValueByKeyAndOrg(SysParamKeyEnum.IS_ALLOW_RELATED_CUSTOMS.getParamKey(),
                SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(Boolean.valueOf(paramSetting.getParamValue()));
    }

    //    @Cacheable(cacheNames = "product:productPage", keyGenerator = "dataScopeKeyGenerator", sync = true)
    public Page<ProductPageRespVo> getProductPageRespVoPage(ProductPageSelVo productPage) {
        Page<ProductPageRespVo> page = new Page<>(productPage.getPageNum(), productPage.getPageSize());
        return baseMapper.pageProduct(page, productPage);
    }

    public List<ProductPageRespVo> getProductRespList(ProductPageSelVo productPage) {
        return baseMapper.pageProduct(productPage);
    }

    /**
     * 设置产品主图
     *
     * @param records 产品记录列表
     */
    private void setPdMainPath(List<ProductPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        // 查询产品图库关联基本信息
        List<PdImgAlbumRelation> pdImgAlbumRelations = pdImgAlbumRelationService.getPdImgAlbumRelationByPdId(getPdIds(records));
        Map<Long, PdImgAlbumRelation> albumRelationMap = pdImgAlbumRelations.stream().collect(
                Collectors.toMap(PdImgAlbumRelation::getPdId, Function.identity(), (existingValue, newValue) -> newValue));
        // 设置产品主图 或
        for (ProductPageRespVo product : records) {
            PdImgAlbumRelation pdImgAlbumRelation = albumRelationMap.get(product.getPdId());
            if (Objects.nonNull(pdImgAlbumRelation)) {
                product.setAlbumId(pdImgAlbumRelation.getAlbumId());
                product.setAlbumCode(pdImgAlbumRelation.getAlbumCode());
            }
        }
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(records, ProductPageRespVo::getPdId, "imgMainPath");
    }

    /**
     * 查询产品信息（分页）:入参：分类id，产品ids
     *
     * @param reqVo 入参
     * @return 产品信息
     */
    public Page<ProductSkuListResp> findSkuPds(PdReqVo reqVo, Boolean setPdMainPath) {
        Page<ProductSkuListResp> pds = baseMapper.findPds(new Page<>(reqVo.getPageNum(), reqVo.getPageSize()), reqVo);
        List<Long> pdIds = pds.getRecords().stream().map(ProductSkuListResp::getPdId).toList();
        if (CollUtil.isEmpty(pdIds)) {
            return pds;
        }
        if (setPdMainPath) {
            Map<Long, String> pdMainImgMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
            pds.getRecords().forEach(p -> p.setPdMainPath(pdMainImgMap.getOrDefault(p.getPdId(), StringUtils.EMPTY)));
        }
        return pds;
    }

    /**
     * 反射调用，勿删
     */
    @ReflectionMethod
    public ProductEditDataVo getEditData(Long id) {
        List<ProductEditDataVo> editBase = getEditData(CollUtil.newArrayList(id));
        return CollUtil.isEmpty(editBase) ? null : editBase.get(0);
    }

    /**
     * 产品分页
     *
     * @param productPage 列表页搜索条件
     * @return 返回产品分页数据
     */
    public BaseResult<Page<ProductPageRespVo>> pageProduct(ProductPageSelVo productPage) {
        RecordTimeUtil.task("产品分页加载");
        productParam(productPage);
        Page<ProductPageRespVo> productPageRespPage = pdInfoService.getProductPageRespVoPage(productPage);
        RecordTimeUtil.stop();
        // 空数据直接返回
        List<ProductPageRespVo> records = productPageRespPage.getRecords();
        if (CollUtil.isEmpty(records)) {
            RecordTimeUtil.printAndClear();
            return BaseResult.ofSuccess(productPageRespPage);
        }
        // 设置产品主图信息
        RecordTimeUtil.start("设置产品主图信息");
        setPdMainPath(records);
        RecordTimeUtil.stop();
        // 设置产品sku信息
        RecordTimeUtil.start("设置产品sku信息");
        setSku(records);
        RecordTimeUtil.stop();
        // 设置分类
        RecordTimeUtil.start("设置分类");
        setCategoryAndCreateName(records);
        RecordTimeUtil.stop();
        // 设置行业应用
        RecordTimeUtil.start("设置行业应用");
        setIndustryApply(records);
        RecordTimeUtil.stop();

        RecordTimeUtil.printAndClear();
        return BaseResult.ofSuccess(productPageRespPage);
    }

    public BaseResult<List<DownListVo>> pageCategoryFunnel(Long categoryId) {
        // 查询权限范围内的所有 分类
        List<Long> authCategoryIds = categoryAuthorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        // 查询当前组织的子分类
        List<DownListVo> subCategories = baseCategoryService.getSubCategories(categoryId);
        ProductCategory category = productCategoryService.getById(categoryId);
        if (ObjectUtil.isNotNull(category)) {
            subCategories.add(0, new DownListVo(category.getCategoryId(), category.getCategoryCnName()));
        }
        subCategories = subCategories.stream().filter(item -> authCategoryIds.contains(item.getId())).toList();
        return BaseResult.ofSuccess(subCategories);
    }

    private void setIndustryApply(List<ProductPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> pdIds = getPdIds(records);
        List<ProductMainIndustry> mainIndustries = productMainIndustryService.listMainIndustryByPdIds(pdIds);
        Map<Long, List<ProductMainIndustry>> mainIndustry = mainIndustries.stream()
                .collect(Collectors.groupingBy(ProductMainIndustry::getPdId));
        records.forEach(product -> product.setIndustryNames(mainIndustry.getOrDefault(product.getPdId(), Lists.newArrayList())
                .stream().map(ProductMainIndustry::getName).distinct().collect(Collectors.joining("、"))));
    }

    public ProductPageSelVo productParam(ProductPageSelVo productPage) {
        // 产品状态为空 查询在售及下架产品
        if (CollUtil.isEmpty(productPage.getPdTypeList())) {
            productPage.setPdTypeList(
                    Lists.newArrayList(ProductTypeEnum.OFF_SHELF.getType(), ProductTypeEnum.ON_SALE.getType())
            );
        }
        // 设置最后时间的判断
        if (Objects.nonNull(productPage.getCreateTimeEnd())) {
            productPage.setCreateTimeEnd(DateUtils.addDays(productPage.getCreateTimeEnd(), NumberConstants.ONE));
        }
        RecordTimeUtil.start("查询分类信息");
        List<Long> authCategoryIds = categoryAuthorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (CollUtil.isEmpty(authCategoryIds) && !user.isOrgGeneralManager()) {
            return null;
        }
        // 选择单个分类
        if (!NumberConstants.LONG_ZERO.equals(productPage.getCategoryId())) {
            List<Long> categoryIds = Collections.singletonList(productPage.getCategoryId());
            // 如果查询的是全部，则查询相关的下级分类
            if (Boolean.TRUE.equals(productPage.getIsAllCategory())) {
                // 获取分类及子分类数据
                categoryIds = productCategoryService.getParentAndSonIdByCategoryId(productPage.getCategoryId());
            }
            authCategoryIds = categoryIds.stream().filter(authCategoryIds::contains).toList();
            if (user.isOrgGeneralManager()) {
                authCategoryIds = categoryIds.stream().filter(Objects::nonNull).toList();
            }
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.start("查询产品信息");
        if (Objects.nonNull(productPage.getAlbumId())) {
            // 查询指定的图库对应的产品信息
            productPage.setProductIds(pdImgAlbumRelationService.getPdIdsByAlbumId(productPage.getAlbumId()));
        }
        productPage.setCategoryIds(authCategoryIds);
        productPage.setCategoryId(null);
        productPage.setOrgId(user.getOrgId());
        return productPage;
    }

    public List<ProductPageRespVo> getProductList(ProductPageSelVo productPage) {
        productParam(productPage);
        return pdInfoService.getProductRespList(productPage);
    }

    /**
     * 获取详情
     *
     * @param id 主键
     * @return 详情
     */
    public BaseResult<ProductInfoRespVo> getProductById(Long id) {
        BaseResult<ProductInfoRespVo> resultBase = getBaseProductById(id);
        if (!resultBase.isSuccess()) {
            return resultBase;
        }
        ProductInfoRespVo result = resultBase.getData();
        // 设置进本信息其他信息
        setOtherBase(result.getBase());
        // 设置详细信息其他信息
        setOtherDetail(result.getDetail());

        // 设置库存及效期信息
        result.setInventory(pdInfoInventoryService.getInventoryRespVo(id));

        // 设置主图
        result.setPdFilePath(pdImgAlbumRelationService.getPdMainImgPathByPdId(id));
        // 获取附件信息
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjId(id);
        result.setFileResps(fileRespList.stream().filter(v -> v.getIsMain() != null && v.getIsMain() == 0).toList());
        return BaseResult.ofSuccess(result);
    }

    public List<PdInfoSpu> getProductListByPdIds(List<Long> pdIds) {
        return list(new LambdaQueryWrapper<PdInfoSpu>().in(PdInfoSpu::getPdId, pdIds).eq(PdInfoSpu::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
    }

    /**
     * 产品新增
     *
     * @param product 新增的产品数据
     * @return 新增成功/失败的返回信息
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    public BaseResult<Object> insert(ProductUpsertVo product) {
        // 数据校验
        BaseResult<Object> baseResult = checkData(product);
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 新增基础信息
        PdInfoSpu insertBase = new PdInfoSpu();
        BeanUtils.copyProperties(product.getBase(), insertBase);
        insertBase.setCreateBy(user.getUserId());
        insertBase.setCreateName(user.getRealName());
        insertBase.setOrgId(user.getOrgId());
        if (insertBase.getPdId() == null) {
            insertBase.setPdId(IdWorker.getId());
        }
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PRODUCT_ARCHIVES, BizSourceBillTypeEnum.PRODUCT_ARCHIVES,
                insertBase.getPdId(), insertBase.getPdCode(), user.getOrgId(), user.getTenantId());
        insertBase.setPdCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        super.save(insertBase);
        // 中文单位缺失主键或英文展示信息时，按「中文名+英文名」复合键解析单位（自建优先、内置兜底），
        // 回填单位 ID、英文名与符号，保证库存 SKU 快照拥有稳定的单位主键。
        if (product.getDetail().getMeterUnitId() == null || StringUtils.isEmpty(product.getDetail().getMeterUnitEnName())) {
            SysMeteringUnit meteringUnit = sysMeteringUnitService.resolveUnit(product.getDetail().getMeterUnitName(),
                    StringUtils.isEmpty(product.getDetail().getMeterUnitEnName()) ? null : product.getDetail().getMeterUnitEnName());
            if (Objects.nonNull(meteringUnit)) {
                if (product.getDetail().getMeterUnitId() == null) {
                    product.getDetail().setMeterUnitId(meteringUnit.getUnitId());
                }
                product.getDetail().setMeterUnitEnName(meteringUnit.getUnitNameEn());
                product.getDetail().setMeterUnitSymbol(meteringUnit.getUnitSymbol());
            }
        }
        // 新增产品详情信息
        pdInfoDetailService.insert(insertBase.getPdId(), product.getDetail(), product.getFileReq());
        // 新增分类信息
        pdBaseCategoryService.insert(insertBase.getPdId(), product.getBase().getCategoryIds());
        // 新增包装信息
        pdPackageService.insert(insertBase.getPdId(), product.getPacks(), PdSpuSkuEnum.SPU.getType());

        // 新增其他信息
        pdInfoInventoryService.insert(insertBase.getPdId(), product.getInventory());
        // 新增指导价信息
        pdSpuPriceService.updateBatch(insertBase.getPdId(), product.getPriceList());
        // 新增供货商
        pdInfoSkuService.updateBatch(insertBase.getPdId(), insertBase.getPdCode(), product.getSupplierList());
        // 设置完善率
        setPdPerfectionRate(insertBase, user);
        return BaseResult.ofSuccess(insertBase);
    }

    @Transactional(rollbackFor = Exception.class)
    public PdInfoSpu purInquiryCreateProductFile(ProductUpsertSimpleVo productVo) {
        // 校验产品唯一性
        List<PdInfoSpu> pdInfoSpus = baseMapper.verifyProductUnique(productVo);
        if (CollUtil.isNotEmpty(pdInfoSpus)) {
            PdInfoSpu pdInfoSpu = pdInfoSpus.get(0);
            String mainImgPath = pdImgAlbumRelationService.getPdMainImgPathByPdId(pdInfoSpu.getPdId());
            pdInfoSpu.setMainImage(mainImgPath);
            pdInfoSpu.setIsExist(Boolean.TRUE);
            return pdInfoSpus.get(0);
        }
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 新增基础信息
        PdInfoSpu newPdInfoSpu = new PdInfoSpu();
        BeanUtils.copyProperties(productVo, newPdInfoSpu);
        newPdInfoSpu.setOrgId(user.getOrgId());
        if (newPdInfoSpu.getPdId() == null) {
            newPdInfoSpu.setPdId(IdWorker.getId());
        }
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PRODUCT_ARCHIVES, BizSourceBillTypeEnum.PRODUCT_ARCHIVES,
                newPdInfoSpu.getPdId(), newPdInfoSpu.getPdCode(), user.getOrgId(), user.getTenantId());
        newPdInfoSpu.setPdCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        super.save(newPdInfoSpu);
        // 按「中文名+英文名」复合键解析计量单位（入参英文名参与精确匹配），自建优先、内置兜底
        SysMeteringUnit meteringUnit = sysMeteringUnitService.resolveUnit(productVo.getMeterUnitName(), productVo.getMeterUnitEnName());
        // 新增产品详情信息
        ProductDetailUpsertVo newPdInfoDetail = new ProductDetailUpsertVo();
        BeanUtils.copyProperties(productVo, newPdInfoDetail);
        if (Objects.nonNull(meteringUnit)) {
            newPdInfoDetail.setMeterUnitId(meteringUnit.getUnitId());
            newPdInfoDetail.setMeterUnitEnName(meteringUnit.getUnitNameEn());
            newPdInfoDetail.setMeterUnitSymbol(meteringUnit.getUnitSymbol());
            newPdInfoDetail.setCustomsUnitName(meteringUnit.getUnitNameCn());
        }
        if (CollUtil.isNotEmpty(productVo.getFileReq())) {
            productVo.getFileReq().forEach(fileReq -> {
                fileReq.setObjId(newPdInfoSpu.getPdId());
                fileReq.setObjType(22);
                fileReq.getAddFileList().forEach(file -> {
                    file.setRelatedId(null);
                    file.setObjId(null);
                    file.setBizType(12);
                    file.setIsMain(0);
                    newPdInfoDetail.setFileId(file.getFileId());
                });
            });
        }
        pdInfoDetailService.insert(newPdInfoSpu.getPdId(), newPdInfoDetail, productVo.getFileReq());
        // 新增分类信息
        pdBaseCategoryService.insert(newPdInfoSpu.getPdId(), productVo.getCategoryIds());
        // 设置完善率
        setPdPerfectionRate(newPdInfoSpu, user);
        // 设置免检
        PdInfoInventoryUpsertVo inventory = new PdInfoInventoryUpsertVo();
        inventory.setInWarehouseType(2);
        inventory.setOutWarehouseType(2);
        pdInfoInventoryService.insert(newPdInfoSpu.getPdId(), inventory);
        String mainImgPath = pdImgAlbumRelationService.getPdMainImgPathByPdId(newPdInfoSpu.getPdId());
        newPdInfoSpu.setMainImage(mainImgPath);
        return newPdInfoSpu;
    }

    /**
     * 强制创建产品档案（跳过唯一性检查）
     * 用于用户确认要建档即使存在疑似重复产品的场景
     *
     * @param productVo 产品信息
     * @return 新建的产品
     */
    @Transactional(rollbackFor = Exception.class)
    public PdInfoSpu purInquiryForceCreateProductFile(ProductUpsertSimpleVo productVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 直接新增基础信息（不做唯一性校验）
        PdInfoSpu newPdInfoSpu = new PdInfoSpu();
        BeanUtils.copyProperties(productVo, newPdInfoSpu);
        newPdInfoSpu.setOrgId(user.getOrgId());
        if (newPdInfoSpu.getPdId() == null) {
            newPdInfoSpu.setPdId(IdWorker.getId());
        }
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(
                SysRuleBillCodeEnum.PRODUCT_ARCHIVES,
                BizSourceBillTypeEnum.PRODUCT_ARCHIVES,
                newPdInfoSpu.getPdId(),
                newPdInfoSpu.getPdCode(),
                user.getOrgId(),
                user.getTenantId());
        newPdInfoSpu.setPdCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        super.save(newPdInfoSpu);
        // 按「中文名+英文名」复合键解析计量单位（入参英文名参与精确匹配），自建优先、内置兜底
        SysMeteringUnit meteringUnit = sysMeteringUnitService.resolveUnit(productVo.getMeterUnitName(), productVo.getMeterUnitEnName());
        // 新增产品详情信息
        ProductDetailUpsertVo newPdInfoDetail = new ProductDetailUpsertVo();
        BeanUtils.copyProperties(productVo, newPdInfoDetail);
        if (Objects.nonNull(meteringUnit)) {
            newPdInfoDetail.setMeterUnitId(meteringUnit.getUnitId());
            newPdInfoDetail.setMeterUnitEnName(meteringUnit.getUnitNameEn());
            newPdInfoDetail.setMeterUnitSymbol(meteringUnit.getUnitSymbol());
            newPdInfoDetail.setCustomsUnitName(meteringUnit.getUnitNameCn());
        }
        productVo.getFileReq().forEach(fileReq -> {
            fileReq.setObjId(newPdInfoSpu.getPdId());
            fileReq.setObjType(22);
            fileReq.getAddFileList().forEach(file -> {
                file.setRelatedId(null);
                file.setObjId(null);
                file.setBizType(12);
                file.setIsMain(0);
                newPdInfoDetail.setFileId(file.getFileId());
            });
        });
        pdInfoDetailService.insert(newPdInfoSpu.getPdId(), newPdInfoDetail, productVo.getFileReq());
        // 新增分类信息
        pdBaseCategoryService.insert(newPdInfoSpu.getPdId(), productVo.getCategoryIds());
        // 设置完善率
        setPdPerfectionRate(newPdInfoSpu, user);
        // 设置免检
        PdInfoInventoryUpsertVo inventory = new PdInfoInventoryUpsertVo();
        inventory.setInWarehouseType(2);
        inventory.setOutWarehouseType(2);
        pdInfoInventoryService.insert(newPdInfoSpu.getPdId(), inventory);
        String mainImgPath = pdImgAlbumRelationService.getPdMainImgPathByPdId(newPdInfoSpu.getPdId());
        newPdInfoSpu.setMainImage(mainImgPath);
        return newPdInfoSpu;
    }

    /**
     * 事务提交后异步计算并回写产品完善率。新增、编辑、导入产品后调用。
     *
     * @param insertBase 产品
     * @param user       当前用户
     */
    public void setPdPerfectionRate(PdInfoSpu insertBase, SecurityUserInfo user) {
        // 等待事务提交后再执行异步线程
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        threadPoolTaskExecutor.execute(() -> {
                            BigDecimal rate = completionRateService.nonTransactionalExecute(insertBase);
                            baseMapper.updatePerfectionRateByPdId(insertBase.getPdId(), rate.toString(), user.getOrgId());
                        });
                    }
                }
        );
    }

    /**
     * 设置产品详细信息
     *
     * @param detail 产品详细信息
     */
    private void setOtherDetail(ProductInfoDetailRespVo detail) {
        if (Objects.isNull(detail)) {
            return;
        }
        // 税率值设置
        SysBaseDataReqVo baseDataReqVo = new SysBaseDataReqVo();
        baseDataReqVo.setBaseDataType(BaseDataTypeConstants.TAX_RATE);
        baseDataReqVo.setStatus(EnableDisableEnum.ENABLE.getValue());
        BaseResult<List<SysBaseDataPageVo>> taxRateResp = sysBaseDataService.getBaseDataList(baseDataReqVo);
        if (taxRateResp.isSuccess()) {
            List<SysBaseDataPageVo> sysBaseDatas = taxRateResp.getData();
            Map<BigDecimal, String> baseDataMap = sysBaseDatas.stream().collect(Collectors.toMap(
                    SysBaseDataPageVo::getTaxRate, SysBaseDataPageVo::getTaxRateDetail, (o1, o2) -> o1));
            if (Objects.nonNull(detail.getValueAddedTax())) {
                String valueAddedTaxName = baseDataMap.getOrDefault(AmountUtil.setDecimal(detail.getValueAddedTax()),
                        detail.getValueAddedTax().setScale(0, RoundingMode.DOWN).stripTrailingZeros().toPlainString() + "%");
                detail.setValueAddedTaxName(valueAddedTaxName);
            }

            if (Objects.nonNull(detail.getTaxRefundRate())) {
                String taxRefundRateName = baseDataMap.getOrDefault(AmountUtil.setDecimal(detail.getTaxRefundRate()),
                        detail.getTaxRefundRate().setScale(0, RoundingMode.DOWN).stripTrailingZeros().toPlainString() + "%");
                detail.setTaxRefundRateName(taxRefundRateName);
            }
        }
        // 原产国家
        detail.setCountryName(sysGeographicalAreaService.getCountryNameByCountryId(detail.getCountryId()));
    }

    /**
     * 反射调用，勿删
     */
    @ReflectionMethod
    public List<ProductEditDataVo> getEditData(List<Long> idList) {
        List<ProductEditDataVo> productEditDataVos = new ArrayList<>();
        if (CollUtil.isEmpty(idList)) {
            return CollUtil.newArrayList();
        }
        List<PdInfoSpu> pdInfoSpus = baseMapper.selectByIds(idList);
        if (CollUtil.isEmpty(pdInfoSpus)) {
            return CollUtil.newArrayList();
        }
        Map<Long, PdInfoSpu> pdInfoSpuMap =
                pdInfoSpus.stream().collect(Collectors.toMap(PdInfoSpu::getPdId, p -> p));
        List<PdInfoDetail> pdInfoDetails = pdInfoDetailService.getBaseMapper().selectByIds(idList);
        if (CollUtil.isEmpty(pdInfoDetails)) {
            return CollUtil.newArrayList();
        }
        Map<Long, PdInfoDetail> pdInfoDetailMap =
                pdInfoDetails.stream().collect(Collectors.toMap(PdInfoDetail::getPdId, p -> p));
        List<ProductPageRespVo> productCategories = productCategoryService.getCategoryByPdIds(idList);
        Map<Long, ProductPageRespVo> categoryMap =
                productCategories.stream().collect(
                        Collectors.toMap(ProductPageRespVo::getPdId, Function.identity())
                );
        idList.forEach(id -> {
            PdInfoSpu pdInfoSpu = pdInfoSpuMap.get(id);
            PdInfoDetail pdInfoDetail = pdInfoDetailMap.get(id);
            ProductEditDataVo productEditDataVo = new ProductEditDataVo();
            BeanUtil.copyProperties(pdInfoSpu, productEditDataVo);
            BeanUtil.copyProperties(pdInfoDetail, productEditDataVo);
            productEditDataVo.setPdType(ProductTypeEnum.getDescByTypeValue(pdInfoSpu.getPdType()));
            // 历史数据里有没有分类的产品，查不到分类时按空处理
            ProductPageRespVo category = categoryMap.get(id);
            productEditDataVo.setCategoryName(category == null ? null : category.getCategoryName());
            productEditDataVo.setMeterUnitName(pdInfoDetail.getMeterUnitName());
            productEditDataVo.setCustomsUnitName(pdInfoDetail.getCustomsUnitName());
            productEditDataVo.setPdTypePair(KeyValuePair.of(pdInfoSpu.getPdType(), productEditDataVo.getPdType()));
            productEditDataVos.add(productEditDataVo);
        });
        return productEditDataVos;
    }

    /**
     * 获取产品其他信息
     *
     * @param id 产品id
     * @return 产品其他信息
     */
    public BaseResult<ProductInfoOtherRespVo> getProductOtherById(Long id) {
        PdInfoSpu base = getById(id);
        // 产品属于其它组织时按无数据处理，避免用其它组织的id查看产品
        if (Objects.isNull(base) || !Objects.equals(base.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofSuccess();
        }
        ProductInfoOtherRespVo result = new ProductInfoOtherRespVo();
        // 设置包装信息
        result.setPacks(pdPackageService.getPackageListByPdId(id, PdSpuSkuEnum.SPU.getType()));
        // 设置其他信息
        result.setInventory(pdInfoInventoryService.getInventoryRespVo(id));
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<List<ProductPackageVo>> getProductPackageById(Long id) {
        List<ProductPackageVo> packageListByPdId = pdPackageService.getPackageVosByPdId(id, PdSpuSkuEnum.SPU);
        return BaseResult.ofSuccess(packageListByPdId);
    }

    /**
     * 设置基础信息其他信息
     *
     * @param base 产品基础信息
     */
    private void setOtherBase(ProductInfoSpuRespVo base) {
        // 设置创建人姓名
        if (ObjectUtil.equals(base.getSource(), 0)) {
            base.setCreateName(StringUtil.EMPTY_STRING);
            SysUser user = sysUserQueryService.getUserById(base.getCreateBy());
            String realName = StringUtils.EMPTY;
            if (Objects.nonNull(user) && CharSequenceUtil.isNotBlank(user.getRealName())) {
                realName = user.getRealName();
            }
            base.setCreateName(realName);
        }
        // 设置品牌名称
        Long brandId = base.getBrandId();
        if (Objects.nonNull(brandId)) {
            SysBrand brand = sysBrandService.getById(brandId);
            String brandNameCn = Optional.ofNullable(brand).map(SysBrand::getBrandNameCn).orElse(StringUtils.EMPTY);
            base.setBrandNameCn(brandNameCn);
        }
    }

    /**
     * 数据校验
     *
     * @param product 产品新增/修改
     */
    private BaseResult<Object> checkData(ProductUpsertVo product) {
        BaseResult<Object> result;
        if (!product.isForceSave()) {
            // 产品重复校验
            result = checkDuplicateData(product);
            if (Objects.nonNull(result)) {
                return result;
            }
        }
        // 产品类目校验
        result = checkCategoryData(product.getBase().getCategoryIds());
        if (Objects.nonNull(result)) {
            return result;
        }
        // 指导价校验
        result = pdSpuPriceService.checkPrice(product.getPriceList());
        if (Objects.nonNull(result)) {
            return result;
        }
        // 其他信息 检验方式为抽检 抽检比例不能为空
        return checkInventory(product.getInventory());
    }

    /**
     * 更新产品新
     *
     * @param product 产品更新所传数据
     * @return 更新返回的数据
     */
    @Transactional(rollbackFor = Exception.class)
    @SysEdit(operateType = OperateTypeEnum.EDIT,
            cla = ProductEditDataVo.class, tablePreFix = TablePreFixEnum.PRODUCT,
            keyPreFix = RedisCachePreFixEnum.PRODUCT, beanClass = PdInfoSpuService.class, method = "getEditData")
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    public BaseResult<Object> edit(ProductUpsertVo product, ProductEditDataVo productEditDataVo) {
        ProductBaseUpsertVo base = product.getBase();
        PdInfoSpu pd = getById(base.getPdId());
        if (Objects.isNull(pd)) {
            return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        pdInfoPrintService.productModifyLock(List.of(user.getOrgId()), 3);
        // 校验订单锁状态
        BizOrderLockService.verifyLock(pd.getPdId(), pd.getCreateBy(), BizSourceBillTypeEnum.PRODUCT_ARCHIVES);
        // 数据校验
        BaseResult<Object> baseResult = checkData(product);
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }

        // 编辑时英文名为空，则按「中文名+英文名」复合键解析单位回填（自建优先、内置兜底），与新增口径一致
        if (StringUtils.isEmpty(product.getDetail().getMeterUnitEnName())) {
            SysMeteringUnit meteringUnit = sysMeteringUnitService.resolveUnit(product.getDetail().getMeterUnitName(), null);
            if (Objects.nonNull(meteringUnit)) {
                product.getDetail().setMeterUnitEnName(meteringUnit.getUnitNameEn());
                product.getDetail().setMeterUnitSymbol(meteringUnit.getUnitSymbol());
            }
        }
        // 更新产品明细信息
        pdInfoDetailService.edit(base.getPdId(), product.getDetail(), product.getFileReq());
        // 更新产品分类信息
        pdBaseCategoryService.edit(base.getPdId(), base.getCategoryIds());
        // 更新包装信息
        pdPackageService.edit(base.getPdId(), product.getPacks(), PdSpuSkuEnum.SPU.getType());
        // 更新其他信息
        pdInfoInventoryService.edit(base.getPdId(), product.getInventory());
        // 新增指导价信息
        pdSpuPriceService.updateBatch(base.getPdId(), product.getPriceList());
        // 新增供货商
        pdInfoSkuService.updateBatch(base.getPdId(), pd.getPdCode(), product.getSupplierList());
        // 删除主图信息
        if (BooleanUtil.isTrue(product.getDeleteMainPic()) && CollUtil.isNotEmpty(product.getFileReq())) {
            pdImgAlbumRelationService.deletePdMainImg(Collections.singletonList(base.getPdId()));
        }

        // 更新产品基础信息
        base.setPdCode(null);
        PdInfoSpu update = new PdInfoSpu();
        BeanUtil.copyProperties(base, update);
        updateById(update);
        productSkuModifiedDispatchService.dispatchSkuModifiedFields(user.getOrgId(), List.of(base.getPdId()));
        // 设置完善率
        setPdPerfectionRate(update, user);
        return BaseResult.ofSuccess(productEditDataVo);
    }

    /**
     * 根据id获取产品复制需要的信息
     *
     * @param id 产品id
     * @return 产品信息
     */
    public BaseResult<ProductInfoCopyRespVo> getCopyProductById(Long id) {
        PdInfoSpu pd = getById(id);
        if (Objects.isNull(pd)) {
            return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
        }
        BaseResult<ProductInfoRespVo> baseResult = getBaseProductById(id);
        if (!baseResult.isSuccess()) {
            return BaseResult.ofFail(baseResult.getCode(), baseResult.getMsg());
        }
        ProductInfoCopyRespVo result = new ProductInfoCopyRespVo();
        ProductInfoRespVo respVo = baseResult.getData();
        // 基础信息
        ProductInfoSpuRespVo base = respVo.getBase();
        // 设置进本信息其他信息
        setOtherBase(base);
        base.setPdId(null);
        base.setPdCode(null);
        result.setBase(base);

        // 明细信息
        ProductInfoDetailRespVo detail = respVo.getDetail();
        // 设置详细信息其他信息
        setOtherDetail(detail);
        detail.setPdId(null);
        result.setDetail(detail);
        // 包装信息、其他
        BaseResult<ProductInfoOtherRespVo> productOtherById = getProductOtherById(id);
        if (productOtherById.isSuccess()) {
            ProductInfoOtherRespVo data = productOtherById.getData();
            List<ProductPackageVo> packs = data.getPacks();
            if (CollUtil.isNotEmpty(packs)) {
                packs.forEach(pack -> {
                    pack.setPdId(null);
                    pack.setPackageId(null);
                });
                result.setPacks(packs);
            }
            PdInfoInventoryRespVo inventory = data.getInventory();
            if (Objects.nonNull(inventory)) {
                inventory.setPdId(null);
                inventory.setId(null);
                result.setInventory(inventory);
            }
        }
        // 指导价信息
        BaseResult<List<PdPriceSpu>> priceListByPdId = pdSpuPriceService.getPdPriceListByPdId(id);
        if (priceListByPdId.isSuccess()) {
            List<PdPriceSpu> priceSpuList = priceListByPdId.getData();
            if (CollUtil.isNotEmpty(priceSpuList)) {
                priceSpuList.forEach(priceSpu -> {
                    priceSpu.setPdId(null);
                    priceSpu.setPriceId(null);
                });
                result.setPriceSpuList(priceSpuList);
            }
        }
        // 供货商sku信息
        BaseResult<List<PdSkuPageVo>> skuListByPdId = pdInfoSkuService.getPdSkuList(new PdSupplierReqVo(id));
        if (skuListByPdId.isSuccess()) {
            List<PdSkuPageVo> pdSkuPageVos = skuListByPdId.getData();
            if (CollUtil.isNotEmpty(pdSkuPageVos)) {
                pdSkuPageVos.forEach(pdSkuPageVo -> {
                    pdSkuPageVo.setPdId(null);
                    pdSkuPageVo.setSkuPdId(null);
                    pdSkuPageVo.setPdCode(null);
                    pdSkuPageVo.setSkuPdCode(null);
                    List<PdPackage> packageInfos = pdSkuPageVo.getPackageInfos();
                    if (CollUtil.isNotEmpty(packageInfos)) {
                        packageInfos.forEach(packageInfo -> {
                            packageInfo.setPackageId(null);
                            packageInfo.setPdId(null);
                        });
                        pdSkuPageVo.setPackageInfos(packageInfos);
                    }
                    List<PdPriceSku> priceList = pdSkuPageVo.getPriceList();
                    if (CollUtil.isNotEmpty(priceList)) {
                        priceList.forEach(price -> {
                            price.setSkuPriceId(null);
                            price.setSkuPdId(null);
                        });
                        pdSkuPageVo.setPriceList(priceList);
                    }
                });
                result.setPdSkus(pdSkuPageVos);
            }
        }
        // 设置主图
        result.setPdFilePath(pdImgAlbumRelationService.getPdMainImgPathByPdId(id));

        // 获取附件信息
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjId(id);
        result.setFileResps(fileRespList.stream().filter(v -> v.getIsMain() != null && v.getIsMain() == 0).toList());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 其他信息数据校验
     * 检验方式为抽检：抽检比例不能为空
     *
     * @param inventory 其他信息
     * @return 是否有误
     */
    private BaseResult<Object> checkInventory(PdInfoInventoryUpsertVo inventory) {
        if (Objects.isNull(inventory)) {
            return null;
        }
        pdInfoInventoryService.validateExpiryEnabled(inventory.getExpiryEnabled());

        // 入库检验数据校验
        if (Objects.equals(WmsInspectionTypeEnum.PART_INSPECTION.getValue(), inventory.getInWarehouseType())
                && (Objects.isNull(inventory.getInWarehouseProportion()))) {
            return BaseResult.ofFail(ProductErrorCode.PD_IN_WAREHOUSE_RECEIPT_PROPORTION);
        }
        // 出库检验数据校验
        if (Objects.equals(WmsInspectionTypeEnum.PART_INSPECTION.getValue(), inventory.getOutWarehouseType())
                && (Objects.isNull(inventory.getOutWarehouseProportion()))) {
            return BaseResult.ofFail(ProductErrorCode.PD_IN_WAREHOUSE_OUTBOUND_PROPORTION);
        }
        return null;
    }

    /**
     * 产品类目校验
     *
     * @param categoryIds 产品类目id集合
     */
    private BaseResult<Object> checkCategoryData(List<Long> categoryIds) {
        // 产品类目校验
        List<ProductCategory> productCategories = productCategoryService.getProductCategoryByIds(categoryIds);
        if (!Objects.equals(categoryIds.size(), productCategories.size())) {
            throw new ServiceException(ProductErrorCode.CATEGORY_NOT_EXIST);
        }
        return null;
    }

    /**
     * 封装公共获取详情数据
     *
     * @param id 产品id
     * @return 产品信息
     */
    private BaseResult<ProductInfoRespVo> getBaseProductById(Long id) {
        PdInfoSpu pd = getById(id);
        // 产品属于其它组织时按无数据处理，避免用其它组织的id查看产品
        if (Objects.isNull(pd) || !Objects.equals(pd.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
        }
        ProductInfoRespVo result = new ProductInfoRespVo();
        ProductInfoSpuRespVo base = new ProductInfoSpuRespVo();
        BeanUtil.copyProperties(pd, base);
        // 设置所属分类
        List<Long> categoryIds = pdBaseCategoryService.getCategoryByProductId(pd.getPdId());
        base.setCategoryIds(categoryIds);
//        base.setIsCitations(isCitations(CollUtil.newArrayList(id)));
        if (CollUtil.isNotEmpty(categoryIds)) {
            List<ProductCategory> productCategories = productCategoryService.listByIds(categoryIds);
            base.setCategoryName(CollUtil.join(productCategories.stream().map(ProductCategory::getCategoryCnName).collect(Collectors.toSet()), StrPool.COMMA));
        }
        result.setBase(base);

        // 设置产品明细信息
        result.setDetail(pdInfoDetailService.getDetailByPdId(id));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 设置产品关联的类目信息
     *
     * @param records 页面返回产品信息
     */
    private void setCategoryAndCreateName(List<ProductPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> pdIds = getPdIds(records);
        List<ProductPageRespVo> productCategorys = productCategoryService.getCategoryByPdIds(pdIds);
        Map<Long, List<ProductCategory>> categoryMap =
                productCategorys.stream().collect(
                        Collectors.toMap(ProductPageRespVo::getPdId, ProductPageRespVo::getCategorys)
                );
        List<Long> createByList = records.stream().map(ProductPageRespVo::getCreateBy).toList();
        Map<Long, String> userMap = sysUserQueryService.getUserIdNameMapByUserIds(createByList);
        for (ProductPageRespVo r : records) {
            r.setCategorys(categoryMap.getOrDefault(r.getPdId(), Lists.newArrayList()));
            r.setCreateName(userMap.getOrDefault(r.getCreateBy(), r.getCreateName()));
        }
    }

    /**
     * 公共提取产品id集合
     *
     * @param records 页面返回产品信息
     * @return 公共提取产品id集合
     */
    private List<Long> getPdIds(List<ProductPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return Lists.newArrayList();
        }
        return records.stream().map(ProductPageRespVo::getPdId).toList();
    }

    private BaseResult<Object> checkDuplicateData(ProductUpsertVo product) {
        ProductBaseUpsertVo base = product.getBase();
        String pdCnName = base.getPdCnName();
        String pdCnModel = base.getPdCnModel();
        String specsCnName = base.getSpecsCnName();
        String specsEnName = base.getSpecsEnName();

        if (StringUtils.isAnyEmpty(pdCnName, pdCnModel, specsCnName, specsEnName)) {
            return null;
        }

        // 数据封装
        PdSupplierSelVo selVo = new PdSupplierSelVo();
        selVo.setPdCnName(pdCnName);
        selVo.setPdCnModel(pdCnModel);
        selVo.setSpecsCnName(specsCnName);
        selVo.setSpecsEnName(specsEnName);

        List<PdInfoSpu> pdInfoSpuList = baseMapper.selectProductByPdSupplierSelVo(selVo);
        if (CollUtil.isEmpty(pdInfoSpuList)) {
            return null;
        }
        PdSupplierRespVo result = new PdSupplierRespVo();
        result.setPdId(pdInfoSpuList.get(0).getPdId());
        result.setPdCode(pdInfoSpuList.get(0).getPdCode());
        return BaseResult.ofFailWithArgs(PopErrorCode.PD_REPEAT, result);
    }

    /**
     * 产品恢复重复校验
     *
     * @param ids 产品id
     * @return 产品是否重复
     */
    private BaseResult<Object> checkRecycleDuplicateData(List<Long> ids) {
        List<PdInfoSpu> pdInfoSpuList = baseMapper.selectRepeatProductByIds(ids, SecurityUtil.getUser().getOrgId());
        if (CollUtil.isEmpty(pdInfoSpuList)) {
            return null;
        }
        return BaseResult.ofFail(ProductErrorCode.BASE_RELATION_IMG_NAME_EXIST.getCode(),
                String.format(ProductErrorCode.BASE_RELATION_IMG_NAME_EXIST.getMessage(), pdInfoSpuList.get(0).getPdCode()));
    }

    /**
     * 设置产品主供应商信息
     *
     * @param records 页面返回产品信息
     */
    private void setSku(List<ProductPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        // 查询产品供应商关联基本信息
        List<PdSkuRespVo> suppliers = pdInfoSkuService.getSkuInfoByPdIds(getPdIds(records));
        Map<Long, List<PdSkuRespVo>> supplierMap =
                suppliers.stream().collect(Collectors.groupingBy(PdSkuRespVo::getPdId));
        // 设置主供应商id及名称
        for (ProductPageRespVo r : records) {
            List<PdSkuRespVo> skus = supplierMap.get(r.getPdId());
            if (CollUtil.isNotEmpty(skus)) {
                r.setSkus(skus);
            }
        }
    }

    private void upsertPdPrices(ProductModifyFieldVo modifyFieldVo) {
        //选定产品的已有指导价
        List<PdPriceSpu> upsertList = modifyFieldVo.getPdPriceSpu();
        List<Long> pdIds = modifyFieldVo.getProductIds();
        List<PdInfoDetail> details = pdInfoDetailService.listByIds(pdIds);
        if (CollUtil.isEmpty(details)) {
            return;
        }
        Map<Long, String> meterUnitMap = details.stream().collect(Collectors.toMap(PdInfoDetail::getPdId,
                PdInfoDetail::getMeterUnitName, (v1, v2) -> v1));
        List<PdPriceSpu> existsAll = pdSpuPriceService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<PdPriceSpu>()
                        .in(PdPriceSpu::getPdId, pdIds));
        Map<Long, List<PdPriceSpu>> priceMap = existsAll.stream().collect(Collectors.groupingBy(PdPriceSpu::getPdId));
        List<PdPriceSpu> addList = new ArrayList<>();
        List<PdPriceSpu> updateList = new ArrayList<>();
        for (Long pdId : pdIds) {
            List<PdPriceSpu> existsPrices = priceMap.get(pdId);
            if (CollUtil.isEmpty(existsPrices)) {
                upsertList.forEach(pdPrice -> {
                    PdPriceSpu price = new PdPriceSpu();
                    BeanUtils.copyProperties(pdPrice, price);
                    price.setMeterUnitName(meterUnitMap.get(pdId));
                    price.setPdId(pdId);
                    addList.add(price);
                });
                continue;
            }
            if (CollUtil.isNotEmpty(existsPrices)) {
                Map<String, PdPriceSpu> pdPriceMap = existsPrices.stream().collect(Collectors.toMap(p ->
                        p.getPdId() + p.getPriceType(), Function.identity(), (v1, v2) -> v1));
                for (PdPriceSpu pdSpuPrice : upsertList) {
                    String key = pdId + pdSpuPrice.getPriceType();

                    if (pdPriceMap.containsKey(key)) {
                        PdPriceSpu exist = pdPriceMap.get(key);
                        exist.setMaxCount(pdSpuPrice.getMaxCount());
                        exist.setMinCount(pdSpuPrice.getMinCount());
                        if (Objects.nonNull(pdSpuPrice.getSaleUnitPrice())) {
                            exist.setSaleUnitPrice(pdSpuPrice.getSaleUnitPrice());
                        }
                        updateList.add(exist);
                    } else {
                        PdPriceSpu price = new PdPriceSpu();
                        BeanUtils.copyProperties(pdSpuPrice, price);
                        price.setPdId(pdId);
                        price.setMeterUnitName(meterUnitMap.get(pdId));
                        addList.add(price);
                    }
                }
            }
        }
        if (CollUtil.isNotEmpty(addList)) {
            pdSpuPriceService.saveAll(addList);
        }
        if (CollUtil.isNotEmpty(updateList)) {
            pdSpuPriceService.updateBatchById(updateList);
        }
    }

    private void upsertPdPricesS(ProductModifyFieldVo modifyFieldVo) {
        //选定产品的已有指导价
        List<PdPriceSpu> upsertList = modifyFieldVo.getPdPriceSpu();
        List<Long> pdIds = modifyFieldVo.getProductIds();
        List<PdInfoDetail> details = pdInfoDetailService.listByIds(pdIds);
        if (CollUtil.isEmpty(details)) {
            return;
        }
        Map<Long, String> meterUnitMap = details.stream().filter(info -> StringUtils.isNotBlank(info.getMeterUnitName())).collect(Collectors.toMap(PdInfoDetail::getPdId,
                PdInfoDetail::getMeterUnitName, (v1, v2) -> v1));
        List<PdPriceSpu> existsAll = pdSpuPriceService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<PdPriceSpu>()
                        .in(PdPriceSpu::getPdId, pdIds));
        Map<Long, List<PdPriceSpu>> priceMap = existsAll.stream().collect(Collectors.groupingBy(PdPriceSpu::getPdId));
        List<PdPriceSpu> addList = new ArrayList<>();
        List<PdPriceSpu> updateList = new ArrayList<>();
        for (Long pdId : pdIds) {
            List<PdPriceSpu> existsPrices = priceMap.get(pdId);
            if (CollUtil.isEmpty(existsPrices)) {
                upsertList.forEach(pdPrice -> {
                    PdPriceSpu price = new PdPriceSpu();
                    BeanUtils.copyProperties(pdPrice, price);
                    if (StringUtils.isNotEmpty(modifyFieldVo.getMeterUnitName())) {
                        price.setMeterUnitName(modifyFieldVo.getMeterUnitName());
                    } else {
                        price.setMeterUnitName(meterUnitMap.get(pdId));
                    }
                    price.setPdId(pdId);
                    addList.add(price);
                });
                continue;
            }
            if (CollUtil.isNotEmpty(existsPrices)) {
                Map<String, PdPriceSpu> pdPriceMap = existsPrices.stream().collect(Collectors.toMap(p ->
                        p.getPdId() + p.getPriceType(), Function.identity(), (v1, v2) -> v1));
                for (PdPriceSpu pdSpuPrice : upsertList) {
                    String key = pdId + pdSpuPrice.getPriceType();
                    if (pdPriceMap.containsKey(key)) {
                        PdPriceSpu exist = pdPriceMap.get(key);
                        exist.setMaxCount(pdSpuPrice.getMaxCount());
                        exist.setMinCount(pdSpuPrice.getMinCount());
                        exist.setSaleUnitPrice(pdSpuPrice.getSaleUnitPrice());
                        SecurityUserInfo user = SecurityUtil.getUser();
                        exist.setUpdateBy(user.getUserId());
                        exist.setUpdateTime(new Date());
                        if (StringUtils.isNotEmpty(modifyFieldVo.getMeterUnitName())) {
                            exist.setMeterUnitName(modifyFieldVo.getMeterUnitName());
                        }
                        updateList.add(exist);
                    } else {
                        PdPriceSpu price = new PdPriceSpu();
                        BeanUtils.copyProperties(pdSpuPrice, price);
                        price.setPdId(pdId);
                        price.setMeterUnitName(meterUnitMap.get(pdId));
                        addList.add(price);
                    }
                }
            }
        }
        if (CollUtil.isNotEmpty(addList)) {
            pdSpuPriceService.saveAll(addList);
        }
        if (CollUtil.isNotEmpty(updateList)) {
            pdSpuPriceService.getBaseMapper().batchUpdateById(updateList);
        }
    }

    /**
     * 批量修改产品及分类关联
     *
     * @param modifyFieldVo 入参
     */
    @Transactional(rollbackFor = Exception.class)
    public void upsertCategories(ProductModifyFieldVo modifyFieldVo) {
        //选定产品的已有关联
        List<PdBaseCategory> existsAll = pdBaseCategoryService.getBaseMapper()
                .selectList(new LambdaUpdateWrapper<PdBaseCategory>()
                        .in(PdBaseCategory::getPdId, modifyFieldVo.getProductIds()));

        List<Long> deleteList = new ArrayList<>();
        Map<Long, List<Long>> insertMap = new HashMap<>();
        for (Long productId : modifyFieldVo.getProductIds()) {
            //当前产品的已有关联
            List<PdBaseCategory> pdBaseCategories = existsAll.stream()
                    .filter(e -> productId.equals(e.getPdId()))
                    .toList();

            List<Long> pdBaseCategoryIds = pdBaseCategories.stream().map(PdBaseCategory::getCategoryId)
                    .toList();
            //取单差集删除旧数据
            List<Long> redundantData = CollUtil.subtractToList(pdBaseCategoryIds, modifyFieldVo.getCategoryIds());
            deleteList.addAll(redundantData);
            //反向取单差集新增
            List<Long> newData = CollUtil.subtractToList(modifyFieldVo.getCategoryIds(), pdBaseCategoryIds);
            insertMap.put(productId, newData);
        }
        //删除失效关联
        if (CollUtil.isNotEmpty(deleteList)) {
            pdBaseCategoryService.getBaseMapper()
                    .delete(new LambdaQueryWrapper<PdBaseCategory>()
                            .in(PdBaseCategory::getCategoryId, deleteList)
                            .in(PdBaseCategory::getPdId, modifyFieldVo.getProductIds()));
        }
        //新增新关联
        if (MapUtil.isNotEmpty(insertMap)) {
            pdBaseCategoryService.insertBatch(insertMap);
        }
    }

    /**
     * 上架
     *
     * @param ids 需要上架产品ids
     * @return 上架数量
     */
    @SysBatchEdit(operateType = OperateTypeEnum.EDIT, cla = ProductEditDataVo.class,
            tablePreFix = TablePreFixEnum.PRODUCT, keyPreFix = RedisCachePreFixEnum.PRODUCT, method = "getEditData", beanClass = PdInfoSpuService.class)
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    public BaseResult<Object> saleable(List<Long> ids, ProductEditDataVo editDataVo) {
        pdInfoPrintService.productModifyLock(List.of(SecurityUtil.getUser().getOrgId()), 3);
        baseMapper.update(
                new LambdaUpdateWrapper<PdInfoSpu>()
                        .in(PdInfoSpu::getPdId, ids).set(PdInfoSpu::getPdType,
                                ProductTypeEnum.ON_SALE.getType()));
        return BaseResult.ofSuccess(editDataVo);
    }

    /**
     * 下架
     *
     * @param ids 需要下架产品ids
     * @return 下架数量
     */
    @SysBatchEdit(operateType = OperateTypeEnum.EDIT, cla = ProductEditDataVo.class,
            tablePreFix = TablePreFixEnum.PRODUCT, keyPreFix = RedisCachePreFixEnum.PRODUCT,
            beanClass = PdInfoSpuService.class, method = "getEditData")
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    public BaseResult<Object> forbidSale(List<Long> ids, ProductEditDataVo editDataVo) {
        pdInfoPrintService.productModifyLock(List.of(SecurityUtil.getUser().getOrgId()), 3);
        baseMapper.update(
                new LambdaUpdateWrapper<PdInfoSpu>()
                        .in(PdInfoSpu::getPdId, ids)
                        .set(PdInfoSpu::getPdType, ProductTypeEnum.OFF_SHELF.getType()));
        return BaseResult.ofSuccess(editDataVo);
    }

    /**
     * 批量修改
     *
     * @param idList        产品ID集合
     * @param modifyFieldVo 本次修改字段
     * @return 返回修改成功数量
     */
    @Transactional(rollbackFor = Exception.class)
    @SysBatchEdit(operateType = OperateTypeEnum.EDIT, cla = ProductEditDataVo.class,
            tablePreFix = TablePreFixEnum.PRODUCT, keyPreFix = RedisCachePreFixEnum.PRODUCT,
            beanClass = PdInfoSpuService.class, method = "getEditData")
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    public BaseResult<Object> modifyParam(List<Long> idList, ProductModifyFieldVo modifyFieldVo) {
        BaseResult<Object> result = applyModifyParam(idList, modifyFieldVo);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        productSkuModifiedDispatchService.dispatchSkuModifiedFields(simpleUser.getOrgId(), idList);
        return result;
    }

    /**
     * 执行单字段批量修改，统一返回后再冻结SKU同步事件。
     */
    private BaseResult<Object> applyModifyParam(List<Long> idList, ProductModifyFieldVo modifyFieldVo) {
        pdInfoInventoryService.validateExpiryEnabled(modifyFieldVo.getExpiryEnabled());
        List<Long> expiryChangedPdIds = pdInfoInventoryService.batchUpdateExpiryEnabled(
                idList, modifyFieldVo.getExpiryEnabled());
        //修改产品及分类关联
        if (CollUtil.isNotEmpty(modifyFieldVo.getCategoryIds())) {
            upsertCategories(modifyFieldVo);
        }
        //修改产品指导价
        if (CollUtil.isNotEmpty(modifyFieldVo.getPdPriceSpu())) {
            upsertPdPrices(modifyFieldVo);
        }

        //修改基础表信息 - 品牌ID
        if (Objects.nonNull(modifyFieldVo.getBrandId())) {
            return BaseResult.ofSuccess(baseMapper.update(new LambdaUpdateWrapper<PdInfoSpu>()
                    .in(PdInfoSpu::getPdId, idList)
                    .set(PdInfoSpu::getBrandId, modifyFieldVo.getBrandId())));
        }

        //修改详细信息
        if (Objects.nonNull(modifyFieldVo.getValueAddedTax())
                || Objects.nonNull(modifyFieldVo.getTaxRefundRate())
                || Objects.nonNull(modifyFieldVo.getMeterUnitName())) {
            // 按「中文名+英文名」复合键解析单位回填英文名与符号（自建优先、内置兜底），与批量修改口径一致
            SysMeteringUnit modifyUnit = sysMeteringUnitService.resolveUnit(modifyFieldVo.getMeterUnitName(), modifyFieldVo.getMeterUnitEnName());
            List<PdInfoDetail> detailList = new ArrayList<>();
            idList.forEach(pdId -> {
                PdInfoDetail detail = new PdInfoDetail();
                detail.setPdId(pdId);
                detail.setValueAddedTax(modifyFieldVo.getValueAddedTax());
                detail.setTaxRefundRate(modifyFieldVo.getTaxRefundRate());
                detail.setMeterUnitName(modifyFieldVo.getMeterUnitName());
                detail.setCustomsUnitName(modifyFieldVo.getMeterUnitName());
                if (Objects.nonNull(modifyUnit)) {
                    detail.setMeterUnitEnName(modifyUnit.getUnitNameEn());
                    detail.setMeterUnitSymbol(modifyUnit.getUnitSymbol());
                }
                detailList.add(detail);

            });
            pdInfoDetailService.updateBatchById(detailList, detailList.size());
            return BaseResult.ofSuccess(detailList.size());
        }

        //修改库存信息
        if (Objects.nonNull(modifyFieldVo.getWarehouseId())) {
            return BaseResult.ofSuccess(pdInfoInventoryService.update(new LambdaUpdateWrapper<PdInfoInventory>()
                    .in(PdInfoInventory::getPdId, idList)
                    .set(PdInfoInventory::getWarehouseId, modifyFieldVo.getWarehouseId())));
        }
        if (Objects.nonNull(modifyFieldVo.getExpiryEnabled())) {
            return BaseResult.ofSuccess(expiryChangedPdIds.size());
        }
        //修改期初数据字段为False
        return BaseResult.ofSuccess(baseMapper.update(new LambdaUpdateWrapper<PdInfoSpu>()
                .in(PdInfoSpu::getPdId, idList)));

    }

    /**
     * 批量修改
     */
    public void batchModifyParam(ProductModifyFieldParam param) {
        ProductModifyFieldVo parameters = this.batchAssemblyParameters(param);
        SpringUtil.getBean(PdInfoSpuService.class)
                .batchModifyParam(parameters.getProductIds(), parameters);
    }

    /**
     * Async 批量修改
     *
     * @return 返回 修改成功
     */
    public void asyncBatchModifyParam(ProductModifyFieldParam param) {
        //修改全部数据初始化查询数据
        ProductModifyFieldVo parameters = this.batchAssemblyParameters(param);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (null != parameters && CollectionUtil.isNotEmpty(parameters.getProductIds())) {
            pdInfoPrintService.productModifyLock(
                    List.of(user.getOrgId()), RedisLockKeyEnum.SYNC_BATCH_MODIFY_LOCK.getLeaseTime());
            try {
                threadPoolTaskExecutor.execute(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        SpringUtil.getBean(PdInfoSpuService.class)
                                .batchModifyParam(parameters.getProductIds(), parameters);
                    } catch (Exception e) {
                        log.error("异步批量修改产品档案失败，orgId={}, productCount={}",
                                user.getOrgId(), parameters.getProductIds().size(), e);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                        // 释放锁
                        RedisUtil.unlock(RedisLockKeyEnum.SYNC_BATCH_MODIFY_LOCK.getRealKey(user.getOrgId()), 1);
                    }
                });
            } catch (RuntimeException exception) {
                RedisUtil.unlock(RedisLockKeyEnum.SYNC_BATCH_MODIFY_LOCK.getRealKey(user.getOrgId()), 1);
                throw exception;
            }
        }
    }

    /**
     * 批量修改档案全部字段后，在同一事务内冻结SKU同步事件。
     *
     * @param idList      产品ID集合
     * @param modifyField 本次修改字段
     */
    @Transactional(rollbackFor = Exception.class)
    @SysBatchEdit(operateType = OperateTypeEnum.EDIT, cla = ProductEditDataVo.class,
            tablePreFix = TablePreFixEnum.PRODUCT, keyPreFix = RedisCachePreFixEnum.PRODUCT,
            beanClass = PdInfoSpuService.class, method = "getEditData")
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    public void batchModifyParam(List<Long> idList, ProductModifyFieldVo modifyField) {
        //处理参数
        if (CollectionUtil.isEmpty(idList) || null == modifyField) {
            return;
        }
        pdInfoInventoryService.validateExpiryEnabled(modifyField.getExpiryEnabled());
        //修改产品及分类关联
        if (CollUtil.isNotEmpty(modifyField.getCategoryIds())) {
            upsertCategories(modifyField);
        }
        //修改产品指导价
        if (CollUtil.isNotEmpty(modifyField.getPdPriceSpu())) {
            upsertPdPricesS(modifyField);
        }
        //修改基础表信息 - 品牌ID
        if (Objects.nonNull(modifyField.getBrandId())) {
            baseMapper.update(new LambdaUpdateWrapper<PdInfoSpu>()
                    .in(PdInfoSpu::getPdId, idList)
                    .set(PdInfoSpu::getBrandId, modifyField.getBrandId()));
        }
        //修改详细信息
        if (Objects.nonNull(modifyField.getValueAddedTax())
                || Objects.nonNull(modifyField.getTaxRefundRate())
                || Objects.nonNull(modifyField.getMeterUnitName())) {
            PdInfoDetail detail = new PdInfoDetail();
            if (Objects.nonNull(modifyField.getValueAddedTax())) {
                detail.setValueAddedTax(modifyField.getValueAddedTax());
            }
            if (Objects.nonNull(modifyField.getTaxRefundRate())) {
                detail.setTaxRefundRate(modifyField.getTaxRefundRate());
            }
            if (Objects.nonNull(modifyField.getMeterUnitName())) {
                detail.setMeterUnitName(modifyField.getMeterUnitName());
                // 按「中文名+英文名」复合键解析单位回填英文名与符号（自建优先、内置兜底），英文名来自前端所选行，重名时消歧
                SysMeteringUnit meteringUnit = sysMeteringUnitService.resolveUnit(modifyField.getMeterUnitName(), modifyField.getMeterUnitEnName());
                if (Objects.nonNull(meteringUnit)) {
                    detail.setMeterUnitEnName(meteringUnit.getUnitNameEn());
                    detail.setMeterUnitSymbol(meteringUnit.getUnitSymbol());
                }
                detail.setCustomsUnitName(modifyField.getMeterUnitName());
            }
            pdInfoDetailService.getBaseMapper().batchUpdateHsCode(detail, idList);
        }
        pdInfoInventoryService.batchUpdateExpiryEnabled(idList, modifyField.getExpiryEnabled());
        //修改默认仓库
        if (Objects.nonNull(modifyField.getWarehouseId())) {
            pdInfoInventoryService.update(new LambdaUpdateWrapper<PdInfoInventory>()
                    .in(PdInfoInventory::getPdId, idList)
                    .set(PdInfoInventory::getWarehouseId, modifyField.getWarehouseId()));
        }
        // 所有档案字段落库后再冻结同步，不能把旧字段附上新版本派发。
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        productSkuModifiedDispatchService.dispatchSkuModifiedFields(simpleUser.getOrgId(), idList);
    }

    public ProductModifyFieldVo batchAssemblyParameters(ProductModifyFieldParam param) {
        ProductModifyFieldVo modifyFieldVo = new ProductModifyFieldVo();
        if (null == param || CollectionUtil.isEmpty(param.getProductModifyFieldList())) {
            return modifyFieldVo;
        }
        //获取productIds
        List<Long> productIds = ObjectUtil.equals(param.getProductModifyFieldType(), NumberConstants.TWO) ?
                this.getProductList(param).stream().map(PdInfoSpu::getPdId).collect(Collectors.toList()) : param.getProductIds();
        modifyFieldVo.setProductIds(productIds);
        if (CollectionUtil.isEmpty(modifyFieldVo.getProductIds())) {
            return modifyFieldVo;
        }
        param.getProductModifyFieldList().forEach(obj -> {
            obj.setProductIds(modifyFieldVo.getProductIds());
            //修改产品及分类关联
            if (CollUtil.isNotEmpty(obj.getCategoryIds())) {
                modifyFieldVo.setCategoryIds(obj.getCategoryIds());
                modifyFieldVo.setCategoryName(obj.getCategoryName());
            }
            //修改产品指导价
            if (CollUtil.isNotEmpty(obj.getPdPriceSpu())) {
                modifyFieldVo.setPdPriceSpu(obj.getPdPriceSpu());
            }
            //修改基础表信息 - 品牌ID
            if (Objects.nonNull(obj.getBrandId())) {
                modifyFieldVo.setBrandId(obj.getBrandId());
            }
            //修改详细信息
            if (Objects.nonNull(obj.getValueAddedTax())) {
                modifyFieldVo.setValueAddedTax(obj.getValueAddedTax());
            }
            if (Objects.nonNull(obj.getTaxRefundRate())) {
                modifyFieldVo.setTaxRefundRate(obj.getTaxRefundRate());
            }
            if (Objects.nonNull(obj.getMeterUnitName())) {
                modifyFieldVo.setMeterUnitName(obj.getMeterUnitName());
                modifyFieldVo.setMeterUnitEnName(obj.getMeterUnitEnName());
                modifyFieldVo.setCustomsUnitName(obj.getMeterUnitName());
            }
            //修改库存信息
            if (Objects.nonNull(obj.getWarehouseId())) {
                modifyFieldVo.setWarehouseId(obj.getWarehouseId());
            }
            if (Objects.nonNull(obj.getExpiryEnabled())) {
                modifyFieldVo.setExpiryEnabled(obj.getExpiryEnabled());
            }
        });
        pdInfoInventoryService.validateExpiryEnabled(modifyFieldVo.getExpiryEnabled());
        return modifyFieldVo;
    }

    /**
     * 订单获取产品信息
     *
     * @param externalOrderReqVo 查询条件
     * @return 返回数据
     */
    public BaseResult<List<ProductExternalOrderRespVo>> getExternalOrderList(
            ProductExternalOrderReqVo externalOrderReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        externalOrderReqVo.setPdType(ProductTypeEnum.ON_SALE.getType());
        externalOrderReqVo.setOrgId(user.getOrgId());
        if (!user.isOrgGeneralManager()) {
            // 如果不是管理员，获取有权限的分类下的产品id
            List<Long> categoryAuthIds =
                    categoryAuthorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
            List<PdBaseCategory> pdBaseCategories = baseCategoryService
                    .list(new LambdaQueryWrapper<PdBaseCategory>().in(PdBaseCategory::getCategoryId, categoryAuthIds));
            List<Long> authPdIds = pdBaseCategories.stream().map(PdBaseCategory::getPdId).distinct().toList();
            externalOrderReqVo.setPdIds(authPdIds);
        }
        List<ProductExternalOrderRespVo> result = baseMapper.getExternalOrderList(externalOrderReqVo);
        if (CollUtil.isNotEmpty(result)) {

            List<Long> pdIds = result.stream().map(ProductExternalOrderRespVo::getPdId).toList();
            // 主图设置
            Map<Long, String> pdMainImgPathMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
            // 设置可用库存
            Map<Long, BigDecimal> map = wmsInvRemoteQueryService.queryPdInventoryMap(
                    pdIds, Collections.singletonList(WarehouseTypeEnum.STANDARD.getValue()));

            for (ProductExternalOrderRespVo productExternalOrderRespVo : result) {
                productExternalOrderRespVo.setPdFilePath(
                        pdMainImgPathMap.getOrDefault(productExternalOrderRespVo.getPdId(), StringUtils.EMPTY)
                );
                // 设置库存信息
                productExternalOrderRespVo.setAvailableStock(
                        map.getOrDefault(productExternalOrderRespVo.getPdId(), BigDecimal.ZERO));
            }
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 产品档案详情报价记录列表
     *
     * @param recordReqVo 产品档案报价记录分页查询实体类
     * @return 产品报价记录列表
     */
    public BaseResult<Page<ProductQuotationRecordRespVo>> quotationRecord(ProductQuotationRecordReqVo recordReqVo) {
        Page<ProductQuotationRecordRespVo> page = new Page<>(recordReqVo.getPageNum(), recordReqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.quotationRecord(recordReqVo, page));
    }

    /**
     * 产品档案详情销售记录
     *
     * @param salesRecordReqVo 产品档案销售记录分页查询实体类
     * @return 产品销售记录列表
     */
    public BaseResult<Page<ProductSalesRecordRespVo>> salesRecord(ProductSalesRecordReqVo salesRecordReqVo) {
        if (ObjectUtil.isNotNull(salesRecordReqVo.getOrderTimeEnd())) {
            salesRecordReqVo.setOrderTimeEnd(DateUtil.endOfDay(salesRecordReqVo.getOrderTimeEnd()));
        }
        Page<ProductSalesRecordRespVo> page = new Page<>(salesRecordReqVo.getPageNum(), salesRecordReqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.salesRecord(salesRecordReqVo, page));
    }

    /**
     * 产品档案详情采购记录
     *
     * @param reqVo 产品档案采购记录分页查询实体类
     * @return 产品采购记录列表
     */
    public BaseResult<Page<ProductPurchaseRecordRespVo>> purchaseRecord(ProductPurchaseRecordReqVo reqVo) {
        if (ObjectUtil.isNotNull(reqVo.getOrderTimeEnd())) {
            reqVo.setOrderTimeEnd(DateUtil.endOfDay(reqVo.getOrderTimeEnd()));
        }
        Page<ProductPurchaseRecordRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.purchaseRecord(reqVo, page));
    }

    /**
     * 是否被引用
     *
     * @param productIds 产品id列表
     * @return 是否被引用
     */
    public List<Long> isCitations(List<Long> productIds) {
        // 销售询价单
        List<Long> saleInquiryOrderProductUsed = baseMapper.productRelatedSaleInquiryOrderIds(productIds);
        if (CollUtil.isNotEmpty(saleInquiryOrderProductUsed)) {
            return saleInquiryOrderProductUsed;
        }
        // 采购询价单
        List<Long> purInquiryOrderProductUsed = baseMapper.productRelatedPurInquiryOrderIds(productIds);
        if (CollUtil.isNotEmpty(purInquiryOrderProductUsed)) {
            return purInquiryOrderProductUsed;
        }
        // 新询价单
        List<Long> newInquiryOrderProductUsed = baseMapper.productRelatedNewInquiryOrderIds(productIds);
        if (CollUtil.isNotEmpty(newInquiryOrderProductUsed)) {
            return newInquiryOrderProductUsed;
        }
        // 内销订单
        List<Long> domesticOrderProductUsed = baseMapper.productRelatedDomesticOrderIds(productIds);
        if (CollUtil.isNotEmpty(domesticOrderProductUsed)) {
            return domesticOrderProductUsed;
        }
        // 外销订单
        List<Long> exportOrderProductUsed = baseMapper.productRelatedExportOrderIds(productIds);
        if (CollUtil.isNotEmpty(exportOrderProductUsed)) {
            return exportOrderProductUsed;
        }
        // 赠品订单
        List<Long> giftOrderIds = baseMapper.productRelatedGiftOrderIds(productIds);
        if (CollUtil.isNotEmpty(giftOrderIds)) {
            return giftOrderIds;
        }
        // 采购订单
        List<Long> purchaseOrderProductUsed = baseMapper.productRelatedPurchaseOrderIds(productIds);
        if (CollUtil.isNotEmpty(purchaseOrderProductUsed)) {
            return purchaseOrderProductUsed;
        }
        // 委外订单
        List<Long> externalOrderProductUsed = baseMapper.productRelatedExternalOrderIds(productIds);
        if (CollUtil.isNotEmpty(externalOrderProductUsed)) {
            return externalOrderProductUsed;
        }
        // 生产订单
        List<Long> productionOrderProductUsed = baseMapper.productRelatedProductionOrderIds(productIds);
        if (CollUtil.isNotEmpty(productionOrderProductUsed)) {
            return productionOrderProductUsed;
        }
        // 采购入库单
        List<Long> purchaseInboundOrderProductUsed = baseMapper.productRelatedPurchaseInboundOrderIds(productIds);
        if (CollUtil.isNotEmpty(purchaseInboundOrderProductUsed)) {
            return purchaseInboundOrderProductUsed;
        }
        // 其它入库
        List<Long> otherInboundOrderProductUsed = baseMapper.productRelatedOtherInboundOrderIds(productIds);
        if (CollUtil.isNotEmpty(otherInboundOrderProductUsed)) {
            return otherInboundOrderProductUsed;
        }
        //
        return new ArrayList<>();
    }

    public BaseResult<Object> deleteCheck(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(ProductErrorCode.PLEASE_SELECT_THE_PRODUCT);
        }
        List<PdInfoSpu> pdInfoSpus = listByIds(ids);
        if (CollUtil.isEmpty(pdInfoSpus)) {
            return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
        }
        Map<Long, String> codeMap = pdInfoSpus.stream().collect(Collectors.toMap(PdInfoSpu::getPdId, PdInfoSpu::getPdCode));
        // 1.产品不能被库存引用
        List<Long> relatedInvs = wmsInvRemoteQueryService.pdRelatedInvs(ids);
        if (CollUtil.isNotEmpty(relatedInvs)) {
            List<String> codes = MapUtil.valuesOfKeys(codeMap, relatedInvs.iterator()).stream().distinct().toList();
            String join = CollUtil.join(codes, StrPool.COMMA);
            // 超过三个时，拼接前三个
            if (codes.size() > NumberConstants.THREE) {
                List<String> top3Codes = CollUtil.sub(codes, 0, NumberConstants.THREE);
                // 格式：编码1,编码2,编码3...
                join = CollUtil.join(top3Codes, StrPool.COMMA) + "...";
            }
            return BaseResult.ofFailWithArgs(ProductErrorCode.BASE_EXIST_BALANCE, join);
        }
        // 2.未被业务单据调用过的产品（销售询价单，采购询价单，销售报价单，内销订单，外销订单，采购订单，委外订单、生产订单、入库单、其他入库单）
        List<Long> citations = isCitations(ids);
        if (CollUtil.isNotEmpty(citations)) {
            List<String> codes = MapUtil.valuesOfKeys(codeMap, citations.iterator()).stream().distinct().toList();
            String join = CollUtil.join(codes, StrPool.COMMA);
            // 超过三个时，拼接前三个
            if (codes.size() > NumberConstants.THREE) {
                List<String> top3Codes = CollUtil.sub(codes, 0, NumberConstants.THREE);
                // 格式：编码1,编码2,编码3...
                join = CollUtil.join(top3Codes, StrPool.COMMA) + "...";
            }
            return BaseResult.ofFailWithArgs(ProductErrorCode.BASE_ORDER_USED, join);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 删除至回收站
     *
     * @return 返回放入回收站的数量
     */
    @SysBatchEdit(operateType = OperateTypeEnum.EDIT, cla = ProductEditDataVo.class,
            tablePreFix = TablePreFixEnum.PRODUCT, keyPreFix = RedisCachePreFixEnum.PRODUCT,
            beanClass = PdInfoSpuService.class, method = "getEditData")
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    public BaseResult<Object> moveToRecycleBin(List<Long> ids, ProductEditDataVo editDataVo) {
        BaseResult<Object> deletedCheck = deleteCheck(ids);
        if (!deletedCheck.isSuccess()) {
            return deletedCheck;
        }
        baseMapper.update(
                new LambdaUpdateWrapper<PdInfoSpu>()
                        .in(PdInfoSpu::getPdId, ids)
                        .set(PdInfoSpu::getPdType, ProductTypeEnum.RECYCLE_BIN.getType()));
        return BaseResult.ofSuccess(editDataVo);
    }

    @NotNull
    private static PdInfoDetail buildDetailInfo(PdImportVo pdImportVo, long pdId) {
        PdInfoDetail pdInfoDetail = new PdInfoDetail();
        pdInfoDetail.setPdId(pdId);
        pdInfoDetail.setCustomsCnName(pdImportVo.getCustomsCnName());
        pdInfoDetail.setValueAddedTax(pdImportVo.getValueAddedTaxValue());
        pdInfoDetail.setCustomsCode(pdImportVo.getCustomsCode());
        pdInfoDetail.setCustomsEnName(pdImportVo.getCustomsEnName());
        pdInfoDetail.setTaxRefundRate(pdImportVo.getTaxRefundRateValue());
        pdInfoDetail.setCountryId(pdImportVo.getCountryId());
        pdInfoDetail.setPlaceOrigin(pdImportVo.getPlaceOrigin());
        pdInfoDetail.setTenantId(SecurityUtil.getUser().getTenantId());
        return pdInfoDetail;
    }

    /**
     * 从回收站还原
     *
     * @return 还原数量
     */
    @SysBatchEdit(operateType = OperateTypeEnum.EDIT, cla = ProductEditDataVo.class,
            tablePreFix = TablePreFixEnum.PRODUCT, keyPreFix = RedisCachePreFixEnum.PRODUCT,
            beanClass = PdInfoSpuService.class, method = "getEditData")
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    public BaseResult<Object> removeFromRecycleBin(List<Long> ids, ProductEditDataVo editDataVo) {
        //判断是否存在于回收站
        Long recycleBinCount = baseMapper.selectCount(new LambdaQueryWrapper<PdInfoSpu>()
                .eq(PdInfoSpu::getPdType, ProductTypeEnum.RECYCLE_BIN.getType()).in(PdInfoSpu::getPdId, ids));
        if (recycleBinCount != ids.size()) {
            BaseResult.ofFail(ProductErrorCode.PRODUCTS_ERROR);
        }
        // 校验是否存在重复产品 存在则不能恢复
        BaseResult<Object> result = checkRecycleDuplicateData(ids);
        if (Objects.nonNull(result)) {
            return result;
        }
        //回收站还原
        baseMapper.update(
                new LambdaUpdateWrapper<PdInfoSpu>()
                        .in(PdInfoSpu::getPdId, ids)
                        .set(PdInfoSpu::getPdType, ProductTypeEnum.OFF_SHELF.getType()));
        return BaseResult.ofSuccess(editDataVo);
    }

    private BaseResult<Object> validParam(List<PdImportVo> dataList) {
        StringBuilder msg = new StringBuilder();
        //产品编码重复校验
        pdCodeValid(dataList, msg);
        SecurityUserInfo user = SecurityUtil.getUser();
        //产品分类
        List<String> categoryCnNames = dataList.stream().map(PdImportVo::getCategoryName).distinct().toList();
        List<ProductCategory> productCategories = productCategoryService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<ProductCategory>()
                        .in(ProductCategory::getCategoryCnName, categoryCnNames)
                        .eq(ProductCategory::getOrgId, user.getOrgId()));
        categoriesValid(productCategories, categoryCnNames, msg);
        Map<String, Long> categoryMap = productCategories.stream()
                .filter(item -> categoryCnNames.contains(item.getCategoryCnName()))
                .collect(Collectors.toMap(ProductCategory::getCategoryCnName,
                        ProductCategory::getCategoryId, (oldValue, newValue) -> oldValue));

        //品牌信息
        List<String> brandNames = dataList.stream().map(PdImportVo::getBrandName)
                .filter(ObjectUtil::isNotNull).distinct().toList();
        Map<String, Long> brandMap = new HashMap<>();
        if (CollUtil.isNotEmpty(brandNames)) {
            List<SysBrand> sysBrands = sysBrandService.getBaseMapper().selectList(new LambdaQueryWrapper<SysBrand>()
                    .in(SysBrand::getBrandNameCn, brandNames)
                    .eq(SysBrand::getOrgId, user.getOrgId()));
            brandValid(sysBrands, brandNames, msg);
            brandMap = sysBrands.stream().filter(item -> brandNames.contains(item.getBrandNameCn()))
                    .collect(Collectors.toMap(SysBrand::getBrandNameCn,
                            SysBrand::getBrandId, (oldValue, newValue) -> oldValue));
        }

        //基础资料-税率值/退税率校验
        taxValid(dataList, msg);

        //原产国家
        List<String> countryNames = dataList.stream().map(PdImportVo::getCountryName)
                .filter(ObjectUtil::isNotNull).distinct().toList();
        Map<String, Long> countryMap = new HashMap<>();
        if (CollUtil.isNotEmpty(countryNames)) {
            List<SysGeographicalCountry> sysGeographicalCountries = sysGeographicalCountryService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<SysGeographicalCountry>()
                            .in(SysGeographicalCountry::getCname, countryNames));
            List<String> existentCountries = sysGeographicalCountries.stream()
                    .map(SysGeographicalCountry::getCname).toList();
            Collection<String> nonexistentCountries = CollUtil.subtract(countryNames, existentCountries);
            if (CollUtil.isNotEmpty(nonexistentCountries)) {
                String errorNameStr = CharSequenceUtil.join(",", nonexistentCountries);
                msg.append("以下原产国家存在问题：").append(errorNameStr);
                throw new ServiceException(ProductErrorCode.THERE_IS_A_PROBLEM_WITH_THE_COUNTRY_OF_ORIGIN, errorNameStr);
            }
            countryMap = sysGeographicalCountries.stream().filter(item -> countryNames.contains(item.getCname()))
                    .collect(Collectors.toMap(SysGeographicalCountry::getCname,
                            SysGeographicalCountry::getId, (oldValue, newValue) -> oldValue));
        }

        //产品状态
        List<String> pdTypeNames = dataList.stream().map(PdImportVo::getPdTypeName)
                .filter(StrUtil::isNotBlank).distinct().toList();
        Map<String, Integer> pdTypeMap = new HashMap<>();
        if (CollUtil.isNotEmpty(pdTypeNames)) {
            List<String> list = pdTypeNames.stream()
                    .filter(item -> "在售".equals(item) || "下架".equals(item)).toList();
            Collection<String> nonexistentPdTypeNames = CollUtil.subtract(pdTypeNames, list);
            if (CollUtil.isNotEmpty(nonexistentPdTypeNames)) {
                String errorNameStr = CharSequenceUtil.join(",", nonexistentPdTypeNames);
                msg.append("存在未识别的产品状态：").append(errorNameStr);
                throw new ServiceException(ProductErrorCode.THERE_IS_AN_UNRECOGNIZED_PRODUCT_STATUS, errorNameStr);
            }
            pdTypeMap = Arrays.stream(ProductTypeEnum.values()).collect(Collectors.toMap(ProductTypeEnum::getDesc,
                    ProductTypeEnum::getType, (oldValue, newValue) -> oldValue));
        }

        //供货商编码
        List<String> supplierCodes = dataList.stream().map(PdImportVo::getSupplierCode).distinct().toList();
        List<BpSupplierArchivesBase> archivesBases = supplierService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BpSupplierArchivesBase>()
                        .in(BpSupplierArchivesBase::getSupplierCode, supplierCodes));
        List<String> existentSupplierCodes = archivesBases.stream()
                .map(BpSupplierArchivesBase::getSupplierCode).toList();
        Collection<String> nonexistentSupplierCodes = CollUtil.subtract(supplierCodes, existentSupplierCodes);
        if (CollUtil.isNotEmpty(nonexistentSupplierCodes)) {
            String errorNameStr = CharSequenceUtil.join(",", nonexistentSupplierCodes);
            msg.append("存在未识别的供货商编码：").append(errorNameStr);
            throw new ServiceException(ProductErrorCode.THERE_IS_AN_UNRECOGNIZED_SUPPLIER_CODE, errorNameStr);
        }
        Map<String, BpSupplierArchivesBase> supplierMap = archivesBases.stream()
                .filter(item -> existentSupplierCodes.contains(item.getSupplierCode()))
                .collect(Collectors.toMap(BpSupplierArchivesBase::getSupplierCode, p -> p));

        for (PdImportVo pdImportVo : dataList) {
            pdImportVo.setCategoryId(categoryMap.get(pdImportVo.getCategoryName()));
            pdImportVo.setBrandId(brandMap.get(pdImportVo.getBrandName()));
            pdImportVo.setCountryId(countryMap.get(pdImportVo.getCountryName()));
            pdImportVo.setPdType(pdTypeMap.get(pdImportVo.getPdTypeName() + "产品"));

            pdImportVo.setSupplierId(supplierMap.get(pdImportVo.getSupplierCode()).getSupplierId());
            pdImportVo.setSupplierName(supplierMap.get(pdImportVo.getSupplierCode()).getSupplierName());
        }
        return BaseResult.ofSuccess();
    }

    private static boolean brandValid(List<SysBrand> sysBrands, List<String> brandNames, StringBuilder msg) {
        List<String> existentBrandNames = sysBrands.stream().map(SysBrand::getBrandNameCn).toList();
        Collection<String> nonexistentBrandName = CollUtil.subtract(brandNames, existentBrandNames);
        if (CollUtil.isNotEmpty(nonexistentBrandName)) {
            String errorNameStr = CharSequenceUtil.join(",", nonexistentBrandName);
            msg.append("以下品牌信息存在问题：").append(errorNameStr);
            throw new ServiceException(ProductErrorCode.THERE_IS_A_PROBLEM_WITH_THE_BRAND_INFORMATION, errorNameStr);
        }
        return false;
    }

    /**
     * 清空产品回收站
     *
     * @return 清空数量
     */
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    public BaseResult<Integer> emptyRecycleBin() {
        List<PdInfoSpu> recycleBinProducts = baseMapper.selectList(new LambdaQueryWrapper<PdInfoSpu>()
                .eq(PdInfoSpu::getPdType, ProductTypeEnum.RECYCLE_BIN.getType()));
        if (CollUtil.isEmpty(recycleBinProducts)) {
            return BaseResult.ofSuccess();
        }
        List<Long> recycleBinProductIds = recycleBinProducts.stream().map(PdInfoSpu::getPdId).toList();

        //删除关联表数据
        pdBaseCategoryService.getBaseMapper().delete(new LambdaQueryWrapper<PdBaseCategory>()
                .in(PdBaseCategory::getPdId, recycleBinProductIds));
        //删除产品与供货商关联关系
        pdInfoSkuService.deleteByPdIdList(recycleBinProductIds);
        // 删除产品主表
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        QuickSqlUtil.deleteBatch(ColumnUtil.getFieldNameToUnderlineCase(PdInfoSpu::getPdCode),
                ColumnUtil.getFieldNameToUnderlineCase(PdInfoSpu::getPdId), recycleBinProductIds, user.getUserId(), baseMapper);
        return BaseResult.ofSuccess(NumberConstants.ONE);
    }

    private boolean taxValid(List<PdImportVo> dataList, StringBuilder msg) {
        List<BigDecimal> valueAddedTaxList = new ArrayList<>();
        List<BigDecimal> taxRefundRateList = new ArrayList<>();
        for (PdImportVo pdImportVo : dataList) {
            if (ObjectUtil.isNotNull(pdImportVo.getValueAddedTaxValue())) {
                valueAddedTaxList.add(pdImportVo.getValueAddedTaxValue());
            }
            if (ObjectUtil.isNotNull(pdImportVo.getTaxRefundRateValue())) {
                taxRefundRateList.add(pdImportVo.getTaxRefundRateValue());
            }
        }

        if (CollUtil.isNotEmpty(valueAddedTaxList) || CollUtil.isNotEmpty(taxRefundRateList)) {
            SysBaseDataReqVo sysBaseDataReqVo = new SysBaseDataReqVo();
            sysBaseDataReqVo.setBaseDataType("TaxRate");
            sysBaseDataReqVo.setStatus(0);
            BaseResult<List<SysBaseDataPageVo>> baseDataList = sysBaseDataService.getBaseDataList(sysBaseDataReqVo);
            List<BigDecimal> existentTaxRat = baseDataList.getData()
                    .stream().map(SysBaseDataPageVo::getTaxRate).toList();
            for (BigDecimal taxRat : existentTaxRat) {
                if (CollUtil.isNotEmpty(valueAddedTaxList)) {
                    valueAddedTaxList.removeIf(bigDecimal -> NumberUtil.equals(bigDecimal, taxRat));
                }
                if (CollUtil.isNotEmpty(taxRefundRateList)) {
                    taxRefundRateList.removeIf(bigDecimal -> NumberUtil.equals(bigDecimal, taxRat));
                }
            }
            if (CollUtil.isNotEmpty(valueAddedTaxList)) {
                String errorNameStr = CharSequenceUtil.join(",", valueAddedTaxList);
                msg.append("以下税率值存在问题：").append(errorNameStr);
                throw new ServiceException(ProductErrorCode.THERE_IS_A_PROBLEM_WITH_THE_TAX_RATE_VALUE, errorNameStr);
            }
            if (CollUtil.isNotEmpty(taxRefundRateList)) {
                String errorNameStr = CharSequenceUtil.join(",", taxRefundRateList);
                throw new ServiceException(ProductErrorCode.THERE_IS_A_PROBLEM_WITH_THE_TAX_REBATE_RATE, errorNameStr);
            }
        }
        return false;
    }

    private boolean categoriesValid(List<ProductCategory> productCategories, List<String> categoryCnNames, StringBuilder msg) {
        List<String> existentNames = productCategories.stream().map(ProductCategory::getCategoryCnName).toList();
        Collection<String> nonexistentCnName = CollUtil.subtract(categoryCnNames, existentNames);
        if (CollUtil.isNotEmpty(nonexistentCnName)) {
            String errorNameStr = CharSequenceUtil.join(",", nonexistentCnName);
            msg.append("以下产品分类存在问题：").append(errorNameStr);
            throw new ServiceException(ProductErrorCode.THERE_IS_A_PROBLEM_WITH_THE_PRODUCT_CATEGORY, errorNameStr);
        }
        //校验产品分类是否满足条件
        List<Long> categoryIds = productCategories.stream().map(ProductCategory::getCategoryId).toList();
        BaseResult<Object> stringBaseResult = checkCategoryData(categoryIds);
        if (Objects.nonNull(stringBaseResult)) {
            msg.append(stringBaseResult.getMsg());
            return true;
        }
        return false;
    }

    /**
     * 产品档案导入
     *
     * @param file     接受文件
     * @param response 响应对象
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    public BaseResult<Object> excelImport(MultipartFile file, HttpServletResponse response) {
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(PdImportVo.class);
        importVo.setDataRowIndex(NumberConstants.FOUR);
        List<PdImportVo> dataList = ExcelImportUtil.read(file, importVo, pdImportValidUtil, response);
        if (dataList.isEmpty()) {
            return BaseResult.ofFail(ProductErrorCode.NO_DATA_TO_BE_IMPORTED_DETECTED);
        }
        //校验参数于数据库中是否存在
        BaseResult<Object> baseResult = validParam(dataList);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }

        List<PdInfoSpu> pdBases = new ArrayList<>();
        List<PdInfoDetail> pdDetails = new ArrayList<>();
        List<PdBaseCategory> pdBaseCategories = new ArrayList<>();
        List<PdInfoSku> pdInfoSkus = new ArrayList<>();
        List<PdInfoInventory> pdInfoInventories = new ArrayList<>();
        SecurityUserInfo user = SecurityUtil.getUser();
        for (PdImportVo pdImportVo : dataList) {
            //基础信息
            long pdId = IdWorker.getId();
            PdInfoSpu pdInfoSpu = buildBaseInfo(pdImportVo, pdId);
            pdBases.add(pdInfoSpu);
            //详细信息
            PdInfoDetail pdInfoDetail = buildDetailInfo(pdImportVo, pdId);
            pdDetails.add(pdInfoDetail);
            //产品分类信息
            PdBaseCategory pdBaseCategory = new PdBaseCategory();
            pdBaseCategory.setPdId(pdId);
            pdBaseCategory.setCategoryId(pdImportVo.getCategoryId());
            pdBaseCategories.add(pdBaseCategory);
            //供货商相关信息
            PdInfoSku pdInfoSku = new PdInfoSku();
            pdInfoSku.setSkuPdId(IdWorker.getId());
            pdInfoSku.setPdId(pdId);
            pdInfoSku.setSupplierType(SupplierTypeEnum.PURCHASE.getType());
            pdInfoSku.setSupplierId(pdImportVo.getSupplierId());
            pdInfoSku.setManufacturerNo(pdImportVo.getManufacturerNo());
            pdInfoSku.setProductionCycle(pdImportVo.getProductionCycle());
            pdInfoSku.setRemarks(pdImportVo.getSupplierRemark());
            pdInfoSkus.add(pdInfoSku);
            // 其他信息数据获取
            PdInfoInventory update = new PdInfoInventory();
            update.setPdId(pdId);
            update.setInWarehouseType(WmsInspectionTypeEnum.FREE_INSPECTION.getValue());
            update.setInWarehouseProportion(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED));
            update.setOutWarehouseType(WmsInspectionTypeEnum.FREE_INSPECTION.getValue());
            update.setOutWarehouseProportion(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED));
            update.setTenantId(user.getTenantId());
            pdInfoInventories.add(update);
        }

        // 自定义编码
        List<PdInfoSpu> withCodeSpuList = pdBases.stream().filter(v -> CharSequenceUtil.isNotBlank(v.getPdCode())).collect(Collectors.toList());
        // 无自定义编码 需要系统生成编码的
        List<PdInfoSpu> withOutCodeSpuList = pdBases.stream().filter(v -> CharSequenceUtil.isBlank(v.getPdCode())).collect(Collectors.toList());

        if (CollUtil.isNotEmpty(withOutCodeSpuList)) {
            Set<BizBillIdAndBillCode> billIdAndBillCodes = new HashSet<>();
            Set<Long> billIds = new HashSet<>();
            for (PdInfoSpu pdInfoSpu : withOutCodeSpuList) {
                Long pdId = pdInfoSpu.getPdId();
                if (billIds.contains(pdId)) {
                    continue;
                }
                billIds.add(pdId);
                BizBillIdAndBillCode bill = new BizBillIdAndBillCode();
                bill.setBillId(pdInfoSpu.getPdId());
                billIdAndBillCodes.add(bill);
            }
            // 填充产品编码
            BatchGeneratorCodeParamVo paramVo = new BatchGeneratorCodeParamVo(SysRuleBillCodeEnum.PRODUCT_ARCHIVES, BizSourceBillTypeEnum.PRODUCT_ARCHIVES,
                    user.getOrgId(), user.getTenantId(), billIdAndBillCodes);
            Set<BizBillIdAndBillCode> bizBillIdAndBillCodes = batchGetCodeService.batchGetCodeThenValidRepeat(paramVo);
            Map<Long, String> billCodeMap = bizBillIdAndBillCodes.stream().collect(Collectors.toMap(BizBillIdAndBillCode::getBillId, BizBillIdAndBillCode::getBillCode));
            for (PdInfoSpu pdInfoSpu : withOutCodeSpuList) {
                pdInfoSpu.setPdCode(billCodeMap.get(pdInfoSpu.getPdId()));
            }
        }
        withCodeSpuList.addAll(withOutCodeSpuList);
        saveBatch(withCodeSpuList);
        pdInfoDetailService.saveBatch(pdDetails);
        baseCategoryService.saveBatch(pdBaseCategories);
        pdInfoSkuService.saveBatch(pdInfoSkus);
        pdInfoInventoryService.saveBatch(pdInfoInventories);
        return BaseResult.ofSuccess(pdBases.size());
    }

    @NotNull
    private PdInfoSpu buildBaseInfo(PdImportVo pdImportVo, long pdId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        PdInfoSpu pdInfoSpu = new PdInfoSpu();
        pdInfoSpu.setPdId(pdId);
        pdInfoSpu.setPdCode(pdImportVo.getPdCode());
        pdInfoSpu.setPdCnName(pdImportVo.getPdCnName());
        pdInfoSpu.setPdEnName(pdImportVo.getPdEnName());
        pdInfoSpu.setPdCnModel(pdImportVo.getPdCnModel());
        pdInfoSpu.setPdEnModel(pdImportVo.getPdEnModel());
        pdInfoSpu.setSpecsCnName(pdImportVo.getSpecsCnName());
        pdInfoSpu.setSpecsEnName(pdImportVo.getSpecsEnName());
        pdInfoSpu.setBrandId(pdImportVo.getBrandId());
        pdInfoSpu.setPdType(pdImportVo.getPdType());
        pdInfoSpu.setRemarks(pdImportVo.getProductRemark());
        pdInfoSpu.setOrgId(user.getOrgId());
        pdInfoSpu.setTenantId(user.getTenantId());
        return pdInfoSpu;
    }

    private boolean pdCodeValid(List<PdImportVo> dataList, StringBuilder msg) {
        List<String> codes = dataList.stream().map(PdImportVo::getPdCode).filter(StrUtil::isNotBlank).toList();
        long count = codes.stream().distinct().count();
        if (codes.size() != count) {
            throw new ServiceException(BusinessCenterErrorCode.PRODUCT_CODE_CONTAINS_DUPLICATE_DATA);
        }
        if (CollUtil.isNotEmpty(codes)) {
            List<PdInfoSpu> pdInfoSpus = baseMapper.selectList(new LambdaQueryWrapper<PdInfoSpu>()
                    .in(PdInfoSpu::getPdCode, codes)
                    .eq(PdInfoSpu::getOrgId, SecurityUtil.getUser().getOrgId()));
            if (CollUtil.isNotEmpty(pdInfoSpus)) {
                List<String> existentPdCode = pdInfoSpus.stream().map(PdInfoSpu::getPdCode).toList();
                String errorNameStr = CharSequenceUtil.join(",", existentPdCode);
                throw new ServiceException(ProductErrorCode.PRODUCT_CODE_ALREADY_EXISTS, errorNameStr);
            }
        }
        return false;
    }

    /**
     * 产品档案详情售后记录
     *
     * @param reqVo 产品档案售后记录分页查询实体类
     * @return 产品售后记录列表
     */
    public BaseResult<Page<ProductAfterSalesRecordRespVo>> afterSaleRecord(ProductAfterSalesRecordReqVo reqVo) {
        if (ObjectUtil.isNotNull(reqVo.getOrderTimeEnd())) {
            reqVo.setOrderTimeEnd(DateUtil.endOfDay(reqVo.getOrderTimeEnd()));
        }
        Page<ProductPurchaseRecordRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.afterSaleRecord(reqVo, page));
    }


    /**
     * 根据产品页面查询条件获取产品SKU列表
     *
     * @param reqVo 产品页面查询条件
     * @return 产品SKU列表的分页响应
     */
    public Page<ProductSkuListResp> findPdSkuPage(ProductPageSelVo reqVo) {
        RecordTimeUtil.task("产品列表加载");
        RecordTimeUtil.start("查询产品分类权限");
        // 获取当前用户信息
        SecurityUserInfo user = SecurityUtil.getUser();
        // 获取用户有权限访问的产品分类ID列表

        List<Long> authCategoryIds =
                categoryAuthorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        boolean isOrgGeneralManager = user.isOrgGeneralManager();
        // 如果请求中指定了需要进行分类权限验证
        if (Boolean.TRUE.equals(reqVo.getIsCategoryAuth())) {
            // 如果用户没有权限访问任何分类且不是组织总经理，则返回空列表
            if (CollUtil.isEmpty(authCategoryIds) && !isOrgGeneralManager) {
                return new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
            }
            // 设置查询条件中的分类ID列表为用户有权限访问的分类ID列表
            reqVo.setCategoryIds(authCategoryIds);
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.start("查询产品列表");
        // 调用Mapper方法查询产品SKU列表
        Page<ProductSkuListResp> findPdSkuPage = baseMapper.findPdSkuPage(new Page<>(reqVo.getPageNum(),
                reqVo.getPageSize()), reqVo);
        List<ProductSkuListResp> records = findPdSkuPage.getRecords();
        // 如果查询结果为空，则直接返回
        if (CollUtil.isEmpty(records)) {
            return findPdSkuPage;
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.start("查询供货商");
        // 获取所有记录中的供货商ID集合
        Set<Long> supplierIds = records.stream().map(ProductSkuListResp::getSupplierId).collect(Collectors.toSet());
        // 查询供货商信息
        List<BpSupplierArchivesBase> suppliers = supplierService.listByIds(supplierIds);
        // 将供货商信息转换为Map，以便后续查询
        Map<Long, BpSupplierArchivesBase> supplierNameMap = suppliers.stream()
                .collect(Collectors.toMap(BpSupplierArchivesBase::getSupplierId, Function.identity()));
        records.forEach(r -> {
            BpSupplierArchivesBase supplier = supplierNameMap.get(r.getSupplierId());
            if (Objects.nonNull(supplier)) {
                r.setSupplierName(supplier.getSupplierName());
                r.setSupplierCode(supplier.getSupplierCode());
            }
        });
        RecordTimeUtil.stop();
        RecordTimeUtil.start("查询产品主图");
        // 获取所有记录中的产品ID列表
        List<Long> pdIds = records.stream().map(ProductSkuListResp::getPdId).toList();
        Map<Long, String> pdMainImgMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("填充产品数据");
        List<Long> skuPdIds = records.stream().map(ProductSkuListResp::getSkuPdId).toList();
        Map<Long, BigDecimal> stockMap = wmsInvRemoteQueryService.querySkuPdInventoryMap(skuPdIds);
        // 遍历所有记录，设置产品主图和可用库存
        for (ProductSkuListResp r : records) {
            r.setPdMainPath(pdMainImgMap.getOrDefault(r.getPdId(), StringUtils.EMPTY));
            r.setAvailableStock(stockMap.getOrDefault(r.getSkuPdId(), BigDecimal.ZERO));
            r.setEntryUnitPrice(BigDecimal.ZERO);
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.start("查询产品分类");
        setCategoryName(pdIds,
                records,
                isOrgGeneralManager,
                authCategoryIds,
                ProductSkuListResp::getPdId,
                "categoryCnName");
        RecordTimeUtil.stop();
        RecordTimeUtil.printAndClear();
        // 返回查询结果
        return findPdSkuPage;
    }

    /**
     * 查询产品中心可见的 SKU 产品 ID 集合，作为手机端库存列表库存分页的收敛范围。
     *
     * <p>可见口径与 {@link #findPdSkuPage(ProductPageSelVo)} 一致：本组织、正式产品、未删除、
     * 供应商有效；keyword 命中产品编码、中英文名、中文型号、中文规格、SKU 编码或供应商编码名称。</p>
     *
     * @param reqVo 查询条件，orgId 必填，keyword 可空
     * @return 可见 SKU 产品 ID 集合
     */
    public List<Long> selectVisibleSkuIds(ProductPageSelVo reqVo) {
        return baseMapper.selectVisibleSkuIds(reqVo);
    }

    /**
     * 按 SKU 产品 ID 批量查询手机端库存列表展示行（编码、名称、型号、主图、分类名）。
     *
     * <p>只查询列表页展示字段，不填充可用库存、供货商等重字段；分类名沿用产品列表的
     * 分类权限过滤口径。</p>
     *
     * @param orgId    组织 ID
     * @param skuPdIds SKU 产品 ID 集合
     * @return 库存列表展示行
     */
    public List<ProductSkuListResp> findMobileInvRowsBySkuIds(Long orgId, List<Long> skuPdIds) {
        if (CollUtil.isEmpty(skuPdIds)) {
            return new ArrayList<>();
        }
        // 1. 查询列表页展示的基础字段。
        List<ProductSkuListResp> records = baseMapper.selectInvListRowsBySkuIds(orgId, skuPdIds);
        if (CollUtil.isEmpty(records)) {
            return records;
        }
        // 2. 批量补主图与分类名，分类名按分类权限过滤。
        List<Long> pdIds = records.stream().map(ProductSkuListResp::getPdId).toList();
        Map<Long, String> pdMainImgMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> authCategoryIds =
                categoryAuthorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        setCategoryName(pdIds, records, user.isOrgGeneralManager(), authCategoryIds,
                ProductSkuListResp::getPdId, "categoryCnName");
        records.forEach(record -> record
                .setPdMainPath(pdMainImgMap.getOrDefault(record.getPdId(), StringUtils.EMPTY)));
        return records;
    }

    /**
     * 产品分页
     *
     * @param reqVo 入参
     * @return 返回产品分页数据
     */
    public Page<ProductSpuListResp> findPdSpuPage(ProductPageSelVo reqVo) {
        RecordTimeUtil.task("产品列表加载");
        RecordTimeUtil.start("查询产品分类权限");
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        List<Long> authCategoryIds =
                categoryAuthorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        boolean isOrgGeneralManager = user.isOrgGeneralManager();
        if (CollUtil.isEmpty(authCategoryIds) && !isOrgGeneralManager) {
            return new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        }
        reqVo.setCategoryIds(authCategoryIds);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("查询产品列表");
        Page<ProductSpuListResp> findPdSpuPage = baseMapper.findPdSpuPage(new Page<>(reqVo.getPageNum(),
                reqVo.getPageSize()), reqVo);
        List<ProductSpuListResp> records = findPdSpuPage.getRecords();
        if (CollUtil.isEmpty(records)) {
            return findPdSpuPage;
        }
        List<Long> pdIds = records.stream().map(ProductSpuListResp::getPdId).toList();
        RecordTimeUtil.stop();
        RecordTimeUtil.start("查询产品主图");
        Map<Long, String> pdMainImgMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("填充产品数据");
        for (ProductSpuListResp r : records) {
            r.setPdMainPath(pdMainImgMap.getOrDefault(r.getPdId(), StringUtils.EMPTY));
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.start("查询产品分类");
        setCategoryName(pdIds,
                records,
                isOrgGeneralManager,
                authCategoryIds,
                ProductSpuListResp::getPdId,
                "categoryCnName");
        RecordTimeUtil.stop();
        RecordTimeUtil.printAndClear();
        return findPdSpuPage;
    }

    public <T> void setCategoryName(List<Long> pdIds,
                                    List<T> records,
                                    boolean isOrgGeneralManager,
                                    List<Long> authCategoryIds,
                                    Function<T, Long> pdIdField,
                                    String categoryCnName) {
        List<PdBaseCategory> pdCategoryRelations = pdBaseCategoryService.list(new LambdaQueryWrapper<PdBaseCategory>()
                .in(PdBaseCategory::getPdId, pdIds));

        if (CollUtil.isEmpty(pdCategoryRelations)) {
            return;
        }
        // 4.2 构建：产品ID -> 关联的分类ID列表
        Map<Long, List<Long>> pd2CategoryIdsMap = pdCategoryRelations.stream()
                .collect(Collectors.groupingBy(
                        PdBaseCategory::getPdId,
                        Collectors.mapping(PdBaseCategory::getCategoryId, Collectors.toList())
                ));
        List<ProductCategory> categories = productCategoryService.listByIds(pdCategoryRelations.stream().map(PdBaseCategory::getCategoryId).toList());
        Map<Long, ProductCategory> categoryMap = categories.stream().collect(Collectors.toMap(ProductCategory::getCategoryId, Function.identity()));
        records.forEach(r -> {
            //本产品的全部分类id
            List<Long> pdCategoryIds = pd2CategoryIdsMap.get(pdIdField.apply(r));
            if (CollUtil.isNotEmpty(pdCategoryIds)) {
                //本产品所有分类
                List<ProductCategory> categoryList = MapUtil.valuesOfKeys(categoryMap, pdCategoryIds.stream().iterator());
                if (!isOrgGeneralManager) {
                    categoryList = categoryList.stream().filter(c -> authCategoryIds.contains(c.getCategoryId())).toList();
                }
                if (CollUtil.isEmpty(categoryList)) {
                    return;
                }
                //当前所有父节点id
                Set<Long> parentIds = categoryList.stream().map(ProductCategory::getParentId).collect(Collectors.toSet());
                // 获取叶子节点
                List<String> leafNames = categoryList.stream()
                        .filter(c -> !parentIds.contains(c.getCategoryId())).map(ProductCategory::getCategoryCnName).toList();
                BeanUtil.setProperty(r, categoryCnName, CharSequenceUtil.join(",", leafNames));
            }
        });
    }

    /**
     * 产品资料导出
     *
     * @param file     导出模板
     * @param response response
     * @param ids      需要导出的产品id
     * @return
     */
    public BaseResult<Object> excelExpiredExport(MultipartFile file, HttpServletResponse response,
                                                 List<Long> ids) {
        List<PdExportVo> pdInfoSpus = baseMapper.selectExportInfos(ids);
        buildOtherParam(pdInfoSpus);
        try {
            ExcelExportVo<PdExportVo> excelExportVo = new ExcelExportVo<>();
            excelExportVo.setInputStream(file.getInputStream());
            excelExportVo.setSheetName("产品资料");
            excelExportVo.setDataList(pdInfoSpus);
            excelExportVo.setClazz(PdExportVo.class);
            excelExportVo.setFileName("产品资料导出");
            ExcelExportUtil.exportWithTemplate(excelExportVo, response);
        } catch (IOException e) {
            ExcelExportUtil.export("产品资料导出", PdExportVo.class, pdInfoSpus, response);
        }
        return BaseResult.ofSuccess();
    }

    public BaseResult<Object> excelExport(PdExportReqVo exportReqVo, HttpServletResponse response) {
        List<PdExportVo> pdInfoSpus;
        if (CollUtil.isNotEmpty(exportReqVo.getIds())) {
            pdInfoSpus = baseMapper.selectExportInfos(exportReqVo.getIds());
        } else {
            // 产品状态为空 查询在售及下架产品
            if (CollUtil.isEmpty(exportReqVo.getPdTypeList())) {
                exportReqVo.setPdTypeList(
                        Lists.newArrayList(ProductTypeEnum.OFF_SHELF.getType(), ProductTypeEnum.ON_SALE.getType())
                );
            }
            // 设置最后时间的判断
            if (Objects.nonNull(exportReqVo.getCreateTimeEnd())) {
                exportReqVo.setCreateTimeEnd(DateUtil.endOfDay(exportReqVo.getCreateTimeEnd()));
            }
            // 判断是否存在分类信息
            if (Objects.nonNull(exportReqVo.getCategoryId())) {
                // 获取分类及子分类数据
                List<Long> categoryIds = productCategoryService.getParentAndSonIdByCategoryId(exportReqVo.getCategoryId());
                exportReqVo.setCategoryIds(categoryIds);
                exportReqVo.setCategoryId(null);
            }
            exportReqVo.setOrgId(SecurityUtil.getUser().getOrgId());
            pdInfoSpus = baseMapper.selectExportInfosWithConditions(exportReqVo);
        }
        if (CollUtil.isEmpty(pdInfoSpus)) {
            return BaseResult.ofFail(CommonErrorCode.NO_DATA_AVAILABLE_FOR_EXPORT);
        }
        buildOtherParam(pdInfoSpus);
        ExcelExportVo<PdExportVo> excelExportVo = new ExcelExportVo<>();
        InputStream is = getClass().getClassLoader().getResourceAsStream("templates/productExportExcel.xlsx");
        if (ObjectUtil.isNull(is)) {
            ExcelExportUtil.export("产品资料导出", PdExportVo.class, pdInfoSpus, response);
            return BaseResult.ofSuccess();
        }
        excelExportVo.setInputStream(is);
        excelExportVo.setSheetName("产品资料");
        excelExportVo.setDataList(pdInfoSpus);
        excelExportVo.setClazz(PdExportVo.class);
        excelExportVo.setFileName("产品资料导出");
        ExcelExportUtil.exportWithTemplate(excelExportVo, response);
        return BaseResult.ofSuccess();
    }

    private void buildOtherParam(List<PdExportVo> pdInfoSpus) {
        //品牌名称
        List<Long> brandIds = pdInfoSpus.stream().map(PdExportVo::getBrandId).toList();
        List<SysBrand> sysBrands = sysBrandService.getBaseMapper().selectList(new LambdaQueryWrapper<SysBrand>()
                .in(SysBrand::getBrandId, brandIds));
        Map<Long, String> brandMap = sysBrands.stream()
                .collect(Collectors.toMap(SysBrand::getBrandId, SysBrand::getBrandNameCn));
        //原产国家
        List<Long> countryIds = pdInfoSpus.stream().map(PdExportVo::getCountryId).toList();
        List<SysGeographicalCountry> sysGeographicalCountries = sysGeographicalCountryService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<SysGeographicalCountry>()
                        .in(SysGeographicalCountry::getId, countryIds));
        Map<Long, String> countryMap = sysGeographicalCountries.stream()
                .collect(Collectors.toMap(SysGeographicalCountry::getId, SysGeographicalCountry::getCname));
        SysBaseDataReqVo sysBaseDataReqVo = new SysBaseDataReqVo();
        sysBaseDataReqVo.setBaseDataType("ClasificacionContable");
        sysBaseDataReqVo.setStatus(0);
        for (PdExportVo pdInfoSpu : pdInfoSpus) {
            pdInfoSpu.setBrandName(brandMap.get(pdInfoSpu.getBrandId()));
            pdInfoSpu.setCountryName(countryMap.get(pdInfoSpu.getCountryId()));
            if (ObjectUtil.isNotNull(pdInfoSpu.getPdType())) {
                pdInfoSpu.setPdTypeName(ProductTypeEnum.getDescByTypeValue(pdInfoSpu.getPdType()));
            } else {
                pdInfoSpu.setPdTypeName("-");
            }
        }
    }

    /**
     * 详情权限校验
     *
     * @param id 产品档案id
     * @return 是否成功
     */
    public BaseResult<Object> detailPermissionCheck(Long id) {
        if (ObjectUtil.isNull(id)) {
            return BaseResult.ofFail(ProductErrorCode.BASE_ID_IS_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user.isOrgGeneralManager()) {
            return BaseResult.ofSuccess();
        }
        List<Long> authCategoryIds = categoryAuthorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        int isAuth = baseMapper.detailPermissionCheck(id, user.getOrgId(), authCategoryIds);
        if (NumberConstants.ONE > isAuth) {
            return BaseResult.ofFail(ProductErrorCode.BASE_NOT_PERMISSION);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 物理删除期初导入的产品数据
     * <p>
     * 导入批次记录的 bill_id 有两种：有供货商的产品记 SKU id，没有供货商（没有 SKU）的产品记产品 id。
     * SKU id：删除这些 SKU，产品的 SKU 全部在本次列表中时连产品一起删除；
     * 产品 id：只删除仍然没有 SKU 的产品，导入后用户又补了供货商的产品不在这里删除；
     * 两类都匹配不到（已被删除）的 id 忽略。
     *
     * @param billIds 导入批次记录的单据id列表（SKU id 或产品 id）
     */
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    public void physicalDeleteImportPdInfos(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return;
        }
        List<Long> skuPdIds = pdInfoSkuService.list(new LambdaQueryWrapper<PdInfoSku>()
                        .select(PdInfoSku::getSkuPdId)
                        .in(PdInfoSku::getSkuPdId, billIds))
                .stream().map(PdInfoSku::getSkuPdId).toList();
        Set<Long> skuPdIdSet = new HashSet<>(skuPdIds);
        List<Long> candidatePdIds = billIds.stream().filter(id -> !skuPdIdSet.contains(id)).toList();

        List<Long> removePdIds = new ArrayList<>();
        if (CollUtil.isNotEmpty(skuPdIds)) {
            // 校验skuId是否被引用
            pdInfoSkuService.checkSkuPdIdQuote(skuPdIds);
            removePdIds.addAll(pdIdsWithAllSkusRemoved(skuPdIdSet));
        }
        if (CollUtil.isNotEmpty(candidatePdIds)) {
            removePdIds.addAll(baseMapper.selectPdIdsWithoutSku(candidatePdIds));
        }
        physicalDeletePdsWithRelations(removePdIds);
        if (CollUtil.isNotEmpty(skuPdIds)) {
            // 导入时挂在 SKU 上的条码和挂条码用的供货商层包装一起删，否则改好文件重导时条码会被判为已占用
            pdSkuBarcodeMapper.delete(new LambdaQueryWrapper<PdSkuBarcode>().in(PdSkuBarcode::getSkuPdId, skuPdIds));
            baseMapper.physicalDeletePdPackage(skuPdIds);
            pdInfoSkuService.delete(skuPdIds);
        }
    }

    /**
     * 找出 SKU 将被全部删除的产品
     *
     * @param skuPdIds 本次删除的skuId集合
     * @return 所有 SKU 都在本次删除范围内的产品id列表（仅未删除产品）
     */
    private List<Long> pdIdsWithAllSkusRemoved(Set<Long> skuPdIds) {
        Map<Long, List<PdInfoSku>> productSkuMap = pdInfoSkuService.selectAllSkuBySkuPdIds(new ArrayList<>(skuPdIds))
                .stream().collect(Collectors.groupingBy(PdInfoSku::getPdId));
        return productSkuMap.entrySet().stream()
                .filter(entry -> entry.getValue().stream().allMatch(sku -> skuPdIds.contains(sku.getSkuPdId())))
                .map(Map.Entry::getKey)
                .toList();
    }

    /**
     * 校验库存余额与单据引用后，物理删除产品及其关联信息
     *
     * @param pdIds 待删除的产品id列表
     */
    private void physicalDeletePdsWithRelations(List<Long> pdIds) {
        if (CollUtil.isEmpty(pdIds)) {
            return;
        }
        // 报错时带上产品编码，便于定位
        Map<Long, String> codeMap = baseMapper.selectList(new LambdaQueryWrapper<PdInfoSpu>().in(PdInfoSpu::getPdId, pdIds))
                .stream().collect(Collectors.toMap(PdInfoSpu::getPdId, PdInfoSpu::getPdCode));
        // 产品在库存不能有余额
        List<Integer> whsTypes = Arrays.asList(WmsEntryTypeEnum.GIFT.getEntryType(),
                WmsEntryTypeEnum.NORM.getEntryType(), WmsEntryTypeEnum.INFERIOR.getEntryType());
        Map<Long, BigDecimal> pdInventoryMapData = wmsInvRemoteQueryService.queryPdInventoryMap(pdIds, whsTypes);
        List<Long> existBalancePdIds = pdInventoryMapData.entrySet().stream()
                .filter(entry -> ObjectUtil.isNotNull(entry.getValue()) && entry.getValue().signum() != 0)
                .map(Map.Entry::getKey)
                .toList();
        if (CollUtil.isNotEmpty(existBalancePdIds)) {
            throw new ServiceException(ProductErrorCode.BASE_EXIST_BALANCE, PdCodeUtil.joinPdCodes(codeMap, existBalancePdIds));
        }
        // 产品被业务单据引用了
        List<Long> citations = isCitations(pdIds);
        if (CollUtil.isNotEmpty(citations)) {
            throw new ServiceException(ProductErrorCode.BASE_ORDER_USED, PdCodeUtil.joinPdCodes(codeMap, citations));
        }
        //基础信息
        baseMapper.physicalDeletePdInfos(pdIds);
        //详细信息
        baseMapper.physicalDeletePdDetails(pdIds);
        //产品和分类的关联信息
        baseMapper.physicalDeletePdCategoryRelations(pdIds);
        //产品指导价
        baseMapper.physicalDeletePdPrice(pdIds);
        //产品供货商关联信息
        baseMapper.physicalDeletePdSupplierRelations(pdIds);
        //产品包装信息
        baseMapper.physicalDeletePdPackage(pdIds);
        //产品其他信息
        baseMapper.physicalDeletePdOtherInfos(pdIds);
        //产品图片：释放文件（没有别处引用的连对象一起删），删图集关联
        sysFileService.batchDeleteFilesByObjIdsAndType(pdIds, FileObjTypeEnum.PRODUCT_IMAGE.getObjType());
        pdImgAlbumRelationService.remove(new LambdaQueryWrapper<PdImgAlbumRelation>().in(PdImgAlbumRelation::getPdId, pdIds));
    }

    public BaseResult<ProductInfoAppRespVo> getAppProductById(Long id) {
        BaseResult<ProductInfoRespVo> result = getBaseProductById(id);
        if (!result.isSuccess()) {
            return BaseResult.ofFail(result.getCode(), result.getMsg());
        }
        ProductInfoRespVo respVo = result.getData();
        ProductInfoAppRespVo appRespVo = new ProductInfoAppRespVo();
        // 设置进本信息其他信息
        setOtherBase(respVo.getBase());
        // 设置详细信息其他信息
        setOtherDetail(respVo.getDetail());
        // 设置主图
        respVo.setPdFilePath(pdImgAlbumRelationService.getPdMainImgPathByPdId(id));
        BeanUtil.copyProperties(respVo, appRespVo);
        appRespVo.setSupplierList(pdInfoSkuService.listPdSupplierList(new PdSupplierReqVo(id)));
        appRespVo.setPriceList(pdSpuPriceService.getBaseMapper().getPdPriceList(id));
        return BaseResult.ofSuccess(appRespVo);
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
        List<PdInfoSpu> manages = this.list(new LambdaQueryWrapper<PdInfoSpu>().in(PdInfoSpu::getPdId, ids));
        for (PdInfoSpu info : manages) {
            FileTypeModel model = new FileTypeModel();
            model.setCode(info.getPdCode());
            model.setObjId(info.getPdId());
            codes.add(model);
        }
        return codes;
    }

    /**
     * 查询产品spu树
     *
     * @param pdId 产品spu-id
     * @return #{@link PdSpuTreeVo}
     */
    public PdSpuTreeVo getSpuTreeByPdId(Long pdId) {
        return baseMapper.getSpuTreeByPdId(pdId);
    }


    /**
     * 查询产品海关信息
     *
     * @param pdId 产品ID
     * @return 海关信息
     */
    public PdHsInfoVo getPdHsInfo(Long pdId) {
        return pdInfoDetailService.getPdHsInfo(pdId);
    }

    /**
     * 产品新增供应商
     *
     * @param skuUpsertVo 产品供应商信息
     * @return 更新返回数据
     */
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<PdInfoSku> saveSku(PdSkuUpsertVo skuUpsertVo) {
        PdInfoSpu pd = getById(skuUpsertVo.getPdId());
        if (Objects.isNull(pd)) {
            return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
        }
        // 新增供货商
        // 查询原有的供货商信息
        List<PdSkuPageVo> pageVos = pdInfoSkuService.listPdSupplierList(new PdSupplierReqVo(skuUpsertVo.getPdId()));
        List<PdSkuUpsertVo> reqList = BeanUtil.copyToList(pageVos, PdSkuUpsertVo.class);
        // 回填原有SKU的指导价与包装信息，避免整把提交时误清空子表数据
        pdInfoSkuService.fillSkuSubTableData(reqList);
        // 模拟前端一把提交修改
        reqList.add(skuUpsertVo);
        List<PdInfoSku> pdInfoSkus = pdInfoSkuService.updateBatch(skuUpsertVo.getPdId(), pd.getPdCode(), reqList);
        return BaseResult.ofSuccess(CollUtil.getFirst(pdInfoSkus));
    }

    /**
     * 产品更新供应商
     *
     * @param skuUpsertVo 产品供应商信息
     * @return 更新返回数据
     */
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<PdInfoSku> editSku(PdSkuUpsertVo skuUpsertVo) {
        PdInfoSpu pd = getById(skuUpsertVo.getPdId());
        if (Objects.isNull(pd)) {
            return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
        }
        // 查询原有的供货商信息
        List<PdSkuPageVo> pageVos = pdInfoSkuService.listPdSupplierList(new PdSupplierReqVo(skuUpsertVo.getPdId()));
        if (CollUtil.isNotEmpty(pageVos)) {
            pageVos = pageVos.stream().filter(p -> !p.getSkuPdId().equals(skuUpsertVo.getSkuPdId())).collect(Collectors.toList());
        }
        List<PdSkuUpsertVo> reqList = BeanUtil.copyToList(pageVos, PdSkuUpsertVo.class);
        // 回填未被本次编辑SKU的指导价与包装信息，避免整把提交时误清空子表数据
        pdInfoSkuService.fillSkuSubTableData(reqList);
        // 模拟前端一把提交修改
        reqList.add(skuUpsertVo);
        List<PdInfoSku> pdInfoSkus = pdInfoSkuService.updateBatch(skuUpsertVo.getPdId(), pd.getPdCode(), reqList);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        productSkuModifiedDispatchService.dispatchSkuModifiedFields(simpleUser.getOrgId(),
                List.of(skuUpsertVo.getPdId()));
        return BaseResult.ofSuccess(CollUtil.getFirst(pdInfoSkus));
    }

    /**
     * 产品删除供应商
     *
     * @param skuPdIds 产品供应商sku主键集合
     * @return 更新返回数据
     */
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<PdInfoSku> delSku(List<Long> skuPdIds) {
        PdInfoSku pdInfoSku = pdInfoSkuService.getById(skuPdIds.get(0));
        if (Objects.isNull(pdInfoSku)) {
            return BaseResult.ofFail(ProductErrorCode.PD_HANDBOOK_SELECT_DATA_NOT_EXIST);
        }
        PdInfoSpu pd = getById(pdInfoSku.getPdId());
        if (Objects.isNull(pd)) {
            return BaseResult.ofFail(ProductErrorCode.BASE_NOT_EXIST);
        }
        // 查询原有的供货商信息
        List<PdSkuPageVo> pageVos = pdInfoSkuService.listPdSupplierList(new PdSupplierReqVo(pdInfoSku.getPdId()));
        if (CollUtil.isNotEmpty(pageVos)) {
            pageVos = pageVos.stream().filter(p -> !skuPdIds.contains(p.getSkuPdId())).collect(Collectors.toList());
        }
        List<PdSkuUpsertVo> reqList = BeanUtil.copyToList(pageVos, PdSkuUpsertVo.class);
        // 回填未被删除SKU的指导价与包装信息，避免整把提交时误清空子表数据
        pdInfoSkuService.fillSkuSubTableData(reqList);
        // 模拟前端一把提交修改
        List<PdInfoSku> pdInfoSkus = pdInfoSkuService.updateBatch(pdInfoSku.getPdId(), pd.getPdCode(), reqList);
        return BaseResult.ofSuccess(CollUtil.getFirst(pdInfoSkus));
    }

    /**
     * 产品档案详情询价记录
     *
     * @param reqVo 产品档案询价记录分页查询实体类
     * @return 产品询价记录列表
     */
    public BaseResult<Page<ProductInquiryRecordRespVo>> inquiryRecord(ProductInquiryRecordReqVo reqVo) {
        if (ObjectUtil.isNotNull(reqVo.getOrderTimeEnd())) {
            reqVo.setOrderTimeEnd(DateUtil.endOfDay(reqVo.getOrderTimeEnd()));
        }
        Page<ProductInquiryRecordRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.inquiryRecord(reqVo, page));
    }

    /**
     * 产品档案详情--销售询价记录(新)
     *
     * @param reqVo 查询条件
     * @return 销售询价记录列表
     */
    public BaseResult<Page<InqSaleInquiryRecordVo>> getSaleInquiryRecord(Long productId, InqSaleInquiryRecordReqVo reqVo) {
        reqVo.setProductId(productId);
        if (ObjectUtil.isNotNull(reqVo.getStartTime())) {
            reqVo.setStartTime(DateUtil.beginOfDay(reqVo.getStartTime()));
        }
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        Page<InqSaleInquiryRecordVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.getSaleInquiryRecord(reqVo, page));
    }

    /**
     * 根据pdinfo获取产品档案列表
     *
     * @param pdIds 产品id集合
     * @return 产品档案列表
     */
    public BaseResult<List<PdInfoSpu>> getPdInfoSpuList(List<Long> pdIds) {
        return BaseResult.ofSuccess(getPdInfoSpuDataList(pdIds));
    }

    /**
     * 获取产品档案列表
     *
     * @param pdIds 产品id集合
     * @return 产品档案列表
     */
    public List<PdInfoSpu> getPdInfoSpuDataList(List<Long> pdIds) {
        if (CollUtil.isEmpty(pdIds)) {
            return new ArrayList<>();
        }

        LambdaQueryWrapper<PdInfoSpu> wrapper = new LambdaQueryWrapper<PdInfoSpu>()
                .in(PdInfoSpu::getPdId, pdIds)
                .select(PdInfoSpu::getPdId, PdInfoSpu::getPdType, PdInfoSpu::getPdCode);
        return list(wrapper);
    }

    /**
     * 判断产品是否建档
     *
     * @param spuArchiveVos 产品属性特征
     * @return 产品档案信息
     */
    public List<PdSpuArchiveVo> getSpuArchive(List<PdSpuArchiveVo> spuArchiveVos) {
        List<PdSpuArchiveVo> pdSpuArchiveVos = baseMapper.getSpuArchive(spuArchiveVos);
        Map<String, List<PdSpuArchiveVo>> listMap = pdSpuArchiveVos.stream().collect(Collectors.groupingBy(PdSpuArchiveVo::getUniqueKey));

        List<Long> pdIds = pdSpuArchiveVos.stream().map(PdSpuArchiveVo::getPdId).toList();
        // 获取产品缩略图
        Map<Long, String> longStringMap = imgAlbumRelationService.selectPdMainImgPathMap(pdIds);

        for (PdSpuArchiveVo spuArchiveVo : spuArchiveVos) {
            spuArchiveVo.setPdId(null);
            String uniqueKey = spuArchiveVo.getUniqueKey();
            if (listMap.containsKey(uniqueKey)) {
                PdSpuArchiveVo first = CollUtil.getFirst(listMap.get(uniqueKey));
                spuArchiveVo.setPdId(first.getPdId());
                spuArchiveVo.setPdCode(first.getPdCode());
                spuArchiveVo.setPdMainPath(longStringMap.get(first.getPdId()));
            }
        }
        return pdSpuArchiveVos;
    }

    /**
     * 根据品牌ID获取品牌名称
     */
    public String getBrandNameById(Long brandId) {
        if (ObjectUtil.isNull(brandId)) {
            return null;
        }
        return Optional.ofNullable(sysBrandService.getById(brandId))
                .map(SysBrand::getBrandNameCn)
                .orElse(null);
    }

    /**
     * 根据国家ID获取国家名称
     */
    public String getCountryNameById(Long countryId) {
        if (ObjectUtil.isNull(countryId)) {
            return null;
        }
        return sysGeographicalAreaService.getCountryNameByCountryId(countryId);
    }

    /**
     * 根据产品ID获取样品价格
     */
    public BigDecimal getSamplePriceByPdId(Long pdId) {
        if (ObjectUtil.isNull(pdId)) {
            return null;
        }
        return Optional.ofNullable(pdSpuPriceService.getPdPriceListByPdId(pdId).getData())
                .orElse(Collections.emptyList()).stream()
                .filter(p -> p != null && PdPriceTypeEnum.SAMPLE_PRICE.getValue().toString().equals(p.getPriceType()))
                .findFirst()
                .map(PdPriceSpu::getSaleUnitPrice)
                .orElse(null);
    }

    public Page<BizAfterSaleSpuProductSelectRespVo> getOrgProductPageForSelect(BizAfterSalesSelectProductReq req, List<Long> needFilterPdIds) {
        Page<BizAfterSaleSpuProductSelectRespVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        req.setOrgId(SecurityUtil.getUser().getOrgId());
        return baseMapper.getOrgProductPageForSelect(needFilterPdIds, req, page);
    }
}
