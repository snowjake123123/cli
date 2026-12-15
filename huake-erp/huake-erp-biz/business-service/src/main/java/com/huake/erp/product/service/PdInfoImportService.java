package com.huake.erp.product.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.business.service.imports.BizImportBatchService;
import com.huake.erp.business.util.ValidatorUtil;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.ImportProcessTask;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.ImportResultTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.PopErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.model.system.vo.resp.SysMeteringUnitPageVo;
import com.huake.erp.product.dao.PdInfoSpuMapper;
import com.huake.erp.product.entity.PdBaseCategory;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoInventory;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.entity.PdPriceSpu;
import com.huake.erp.product.entity.ProductCategory;
import com.huake.erp.product.enums.SupplierTypeEnum;
import com.huake.erp.product.util.RebeePdImportValidUtil;
import com.huake.erp.product.vo.req.RebeePdImportVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysMeteringUnitService;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static com.huake.erp.model.base.constants.ImportConstants.ANALYSIS_FINISHED_VALID_PENDING_SAVE;
import static com.huake.erp.model.base.constants.ImportConstants.ANALYZING;
import static com.huake.erp.model.base.constants.ImportConstants.DETECTING_MSG;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_COMPLETE_PRODUCT_INFO;
import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_DATA_FAILED;
import static com.huake.erp.model.base.constants.ImportConstants.PRODUCT_CHINESE_MODEL_LENGTH_LIMIT;
import static com.huake.erp.model.base.constants.ImportConstants.PRODUCT_CHINESE_SPEC_LENGTH_LIMIT;
import static com.huake.erp.model.base.constants.ImportConstants.PRODUCT_ENGLISH_MODEL_LENGTH_LIMIT;
import static com.huake.erp.model.base.constants.ImportConstants.PRODUCT_ENGLISH_SPEC_LENGTH_LIMIT;
import static com.huake.erp.model.base.constants.ImportConstants.SUPPLIER_NOT_ARCHIVED;
import static com.huake.erp.model.base.constants.ImportConstants.SUPPLIER_NOT_EXIST;
import static com.huake.erp.model.base.constants.ImportConstants.SUPPLIER_TAX_REFUND_RATE_FORMAT_ERROR;

/**
 * 产品基本信息表 服务实现类
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Slf4j
@Service
public class PdInfoImportService extends ServiceImpl<PdInfoSpuMapper, PdInfoSpu> {

    @Resource
    private PdInfoImportService selfService;

    @Resource
    private PdInfoDetailService pdInfoDetailService;

    @Resource
    private ProductCategoryService productCategoryService;

    @Resource
    private PdPackageService pdPackageService;

    @Resource
    private PdInfoInventoryService pdInfoInventoryService;

    @Resource
    private PdInfoSkuService pdInfoSkuService;

    @Resource
    private PdPriceSpuService pdPriceService;

    @Resource
    private RebeePdImportValidUtil rebeePdImportValidUtil;

    @Resource
    private BpSupplierArchivesService supplierArchivesService;
    @Resource
    private PdBaseCategoryService baseCategoryService;

    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    @Resource
    private BizImportBatchService bizImportBatchService;
    @Resource
    private DataSourceTransactionManager dataSourceTransactionManager;
    @Resource
    TransactionDefinition transactionDefinition;
    TransactionStatus transactionStatus = null;
    @Resource
    private SysMeteringUnitService sysMeteringUnitService;
    @Resource
    private ImportMessageConverter importMessageConverter;

    private static void buildPdSupplierInfo(RebeePdImportVo pdImportVo, long pdId, List<PdPriceSpu> pdPriceVos,
                                            List<String> hasMainSupplierPdCodeList, List<PdInfoSku> suppliers) {
        PdInfoSku supplier = new PdInfoSku();
        supplier.setPdId(pdId);
        if (pdImportVo.getSupplierId() != null) {
            supplier.setSupplierId(pdImportVo.getSupplierId());
        }
        supplier.setSupplierName(pdImportVo.getSupplierName());
        supplier.setProductionCycle("30");

        if (ObjUtil.equals("是", pdImportVo.getIsMainSupplier())) {
            //指导价
            PdPriceSpu pdPrice = new PdPriceSpu();
            pdPrice.setPdId(pdId);
            pdPrice.setPriceType("样品价格");
            String sellingPriceRMB = pdImportVo.getSellingPriceRMB();
            if (CharSequenceUtil.isNotBlank(sellingPriceRMB) && NumberUtil.isNumber(sellingPriceRMB)) {
                pdPrice.setSaleUnitPrice(new BigDecimal(sellingPriceRMB));
            }
            pdPrice.setMeterUnitName(pdImportVo.getMeterUnitName());
            pdPriceVos.add(pdPrice);
        }
        supplier.setSupplierType(SupplierTypeEnum.PURCHASE.getType());
        supplier.setManufacturerNo(pdImportVo.getFactoryItemNum());
        suppliers.add(supplier);
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = "product:productPage", allEntries = true)
    public BaseResult<Object> rebeeExcelImport(MultipartFile file, HttpServletResponse response) {
        SecurityUserInfo user = SecurityUtil.getUser();
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(RebeePdImportVo.class);
        importVo.setDataRowIndex(NumberConstants.ONE);
        importVo.setHeadRowIndex(NumberConstants.ONE);
        ImportProcess importProcess = ImportProcessTask.start();
        List<RebeePdImportVo> dataList = ExcelImportUtil.read(file, importVo, rebeePdImportValidUtil, response);
        if (dataList.isEmpty()) {
            return BaseResult.ofFail(CommonErrorCode.ZERO_DATA_RECORDS_DETECTED);
        }
        importProcess.setProcessWithResult(10, Lists.newArrayList());
        transactionStatus = dataSourceTransactionManager.getTransaction(transactionDefinition);
        // 加锁
        String processKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(),
                "pd", user.getOrgId());
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        Map<String, String> importMessageMap = importMessageConverter.getMessage();
        Locale locale = UserLocaleContextHolder.getLocale();

        //拿到锁就执行
        if (Boolean.TRUE.equals(tryLock)) {
            threadPoolTaskExecutor.execute(() -> {
                try {
                    HuakeSecurityContextHolder.setContext(user);
                    UserLocaleContextHolder.setLocale(locale);
                    selfService.doExcelImport(dataList, importProcess, importMessageMap);
                    importProcess.setImportStatus(true);
                    dataSourceTransactionManager.commit(transactionStatus);
                } catch (Exception e) {
                    log.error("期初数据-产品档案导入异常：  " + e.getMessage());
                    dataSourceTransactionManager.rollback(transactionStatus);
                } finally {
                    // 释放锁
                    RedisUtil.unlock(processKey, 1);
                    HuakeSecurityContextHolder.clearContext();
                    UserLocaleContextHolder.clear();
                    importProcess.end();
                }
            });
        } else {
            return BaseResult.ofFail(CommonErrorCode.IMPORT_UN_FINISHED);
        }
        return BaseResult.ofSuccess(importProcess);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> rebeeImportCheck(MultipartFile file, HttpServletResponse response) {
        SecurityUserInfo user = SecurityUtil.getUser();
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(RebeePdImportVo.class);
        importVo.setDataRowIndex(NumberConstants.ONE);
        importVo.setHeadRowIndex(NumberConstants.ONE);
        List<RebeePdImportVo> dataList = ExcelImportUtil.read(file, importVo, rebeePdImportValidUtil, response);
        if (dataList.isEmpty()) {
            return BaseResult.ofFail(CommonErrorCode.ZERO_DATA_RECORDS_DETECTED);
        }
        //供货商编码(存在则使用，不存在则冗余该供货商名称，且id设置为-999L)
        List<String> supplierNames = dataList.stream().map(RebeePdImportVo::getSupplierName).filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(supplierNames)) {
            return BaseResult.ofFail(PopErrorCode.COMMON_POP_CONFIRM_CANCEL.getCode(), ProductErrorCode.PD_SUPPLIER_NOT_EXIST.getMessage());
        }
        List<BpSupplierArchivesBase> archivesBases = supplierArchivesService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BpSupplierArchivesBase>()
                        .in(BpSupplierArchivesBase::getSupplierName, supplierNames)
                        .eq(BpSupplierArchivesBase::getOrgId, user.getOrgId())
                        .eq(BpSupplierArchivesBase::getTenantId, user.getTenantId())
                        .eq(BpSupplierArchivesBase::getStatus, BpStatusTypeEnum.ENABLE.getVal())
                        .eq(BpSupplierArchivesBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                        .eq(BpSupplierArchivesBase::getSupplierType, SupplierTypeEnum.PURCHASE.getType()));
        Map<String, BpSupplierArchivesBase> supplierMap = archivesBases.stream()
                .collect(Collectors.toMap(BpSupplierArchivesBase::getSupplierName, p -> p,
                        (oldValue, newValue) -> oldValue));
        for (RebeePdImportVo rebeePdImportVo : dataList) {
            if (supplierMap.containsKey(rebeePdImportVo.getSupplierName())) {
                rebeePdImportVo.setSupplierId(supplierMap.get(rebeePdImportVo.getSupplierName()).getSupplierId());
            } else if (CharSequenceUtil.isNotBlank(rebeePdImportVo.getSupplierName())) {
                rebeePdImportVo.setSupplierId(CommonConstants.SYSTEM_REDUNDANCY);
            }
        }
        if (dataList.stream().noneMatch(d -> CharSequenceUtil.isNotBlank(d.getSupplierName())
                && supplierMap.containsKey(d.getSupplierName()))) {
            return BaseResult.ofFail(PopErrorCode.COMMON_POP_CONFIRM_CANCEL.getCode(), ProductErrorCode.PD_SUPPLIER_NOT_EXIST.getMessage());
        }
        return BaseResult.ofSuccess();
    }

    private void perfectData(List<RebeePdImportVo> finalDataList) {
        SecurityUserInfo user = SecurityUtil.getUser();
        //产品分类 (系统中存在，则使用对应的分类；不存在或存在多个，则修改为 导入未分组)
        List<String> categoryCnNames = finalDataList.stream().map(RebeePdImportVo::getCategoryName).distinct().toList();
        List<ProductCategory> productCategories = productCategoryService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<ProductCategory>()
                        .in(ProductCategory::getCategoryCnName, categoryCnNames)
                        .eq(ProductCategory::getOrgId, user.getOrgId()));
        List<String> existCategoryCnNames = productCategories.stream()
                .map(ProductCategory::getCategoryCnName).distinct().toList();

        Long importCategoryId;
        if (ObjectUtil.notEqual(categoryCnNames.size(), existCategoryCnNames.size())) {
            //存在未识别的产品分类，确认系统是否存在 导入未分组 分类
            ProductCategory importDefaultCategory = productCategoryService.getBaseMapper()
                    .selectOne(new LambdaQueryWrapper<ProductCategory>().eq(ProductCategory::getCategoryCnName, "导入未分组")
                            .eq(ProductCategory::getParentId, 0L)
                            .eq(ProductCategory::getInitData, Boolean.FALSE)
                            .eq(ProductCategory::getOrgId, user.getOrgId())
                            .eq(ProductCategory::getTenantId, user.getTenantId()));
            if (ObjectUtil.isNull(importDefaultCategory)) {
                ProductCategory productCategory = new ProductCategory();
                importCategoryId = IdWorker.getId();
                productCategory.setCategoryId(importCategoryId);
                productCategory.setCategoryCnName("导入未分组");
                productCategory.setParentId(0L);
                productCategory.setInitData(Boolean.FALSE);
                productCategory.setOrgId(user.getOrgId());
                productCategory.setTenantId(user.getTenantId());

                productCategoryService.getBaseMapper().insert(productCategory);
            } else {
                importCategoryId = importDefaultCategory.getCategoryId();
            }
        } else {
            importCategoryId = -1L;
        }
        Map<String, Long> categoryMap = productCategories.stream()
                .filter(item -> categoryCnNames.contains(item.getCategoryCnName()))
                .collect(Collectors.toMap(ProductCategory::getCategoryCnName,
                        ProductCategory::getCategoryId, (oldValue, newValue) -> importCategoryId));

        //供货商编码(存在则使用，不存在则冗余该供货商名称，且id设置为-999L)
        List<String> supplierNames = finalDataList.stream().map(RebeePdImportVo::getSupplierName).distinct().toList();
        List<BpSupplierArchivesBase> archivesBases = supplierArchivesService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BpSupplierArchivesBase>()
                        .in(BpSupplierArchivesBase::getSupplierName, supplierNames)
                        .eq(BpSupplierArchivesBase::getOrgId, user.getOrgId())
                        .eq(BpSupplierArchivesBase::getTenantId, user.getTenantId())
                        .eq(BpSupplierArchivesBase::getStatus, BpStatusTypeEnum.ENABLE.getVal())
                        .eq(BpSupplierArchivesBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                        .eq(BpSupplierArchivesBase::getSupplierType, SupplierTypeEnum.PURCHASE.getType()));
        Map<String, BpSupplierArchivesBase> supplierMap = archivesBases.stream()
                .collect(Collectors.toMap(BpSupplierArchivesBase::getSupplierName, p -> p,
                        (oldValue, newValue) -> oldValue));

        for (RebeePdImportVo rebeePdImportVo : finalDataList) {
            rebeePdImportVo.setCategoryId(categoryMap.getOrDefault(rebeePdImportVo.getCategoryName(), importCategoryId));

            if (supplierMap.containsKey(rebeePdImportVo.getSupplierName())) {
                rebeePdImportVo.setSupplierId(supplierMap.get(rebeePdImportVo.getSupplierName()).getSupplierId());
            } else if (CharSequenceUtil.isNotBlank(rebeePdImportVo.getSupplierName())) {
                rebeePdImportVo.setSupplierId(CommonConstants.SYSTEM_REDUNDANCY);
            }
        }
    }

    private void extracted(RebeePdImportVo pdImportVo, List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isNotBlank(pdImportVo.getPdCnModel()) && pdImportVo.getPdCnModel().length() > NumberConstants.TWO_HUNDRED) {
            results.add(ImportResult.warn(importMessageMap.get(PRODUCT_CHINESE_MODEL_LENGTH_LIMIT)));
        }
        if (CharSequenceUtil.isNotBlank(pdImportVo.getPdEnModel()) && pdImportVo.getPdEnModel().length() > NumberConstants.TWO_HUNDRED) {
            results.add(ImportResult.warn(importMessageMap.get(PRODUCT_ENGLISH_MODEL_LENGTH_LIMIT)));
        }
        if (CharSequenceUtil.isNotBlank(pdImportVo.getSpecsCnName()) && pdImportVo.getSpecsCnName().length() > NumberConstants.THREE_THOUSAND) {
            results.add(ImportResult.warn(importMessageMap.get(PRODUCT_CHINESE_SPEC_LENGTH_LIMIT)));
        }
        if (CharSequenceUtil.isNotBlank(pdImportVo.getSpecsEnName()) && pdImportVo.getSpecsEnName().length() > NumberConstants.THREE_THOUSAND) {
            results.add(ImportResult.warn(importMessageMap.get(PRODUCT_ENGLISH_SPEC_LENGTH_LIMIT)));
        }
        if (CharSequenceUtil.isBlank(pdImportVo.getSupplierName())) {
            results.add(ImportResult.warn(importMessageMap.get(SUPPLIER_NOT_EXIST)));
        }
        if (ObjectUtil.isNotNull(pdImportVo.getSupplierId()) && CommonConstants.SYSTEM_REDUNDANCY.equals(pdImportVo.getSupplierId())) {
            results.add(ImportResult.warn(importMessageMap.get(SUPPLIER_NOT_ARCHIVED), pdImportVo.getSupplierName()));
        }
        if (CharSequenceUtil.isNotBlank(pdImportVo.getTaxRefundRate())) {
            try {
                BigDecimal bigDecimal = new BigDecimal(pdImportVo.getTaxRefundRate());
                pdImportVo.setTaxRefundRateValue(bigDecimal);
            } catch (Exception e) {
                results.add(ImportResult.warn(importMessageMap.get(SUPPLIER_TAX_REFUND_RATE_FORMAT_ERROR), pdImportVo.getTaxRefundRate()));
            }
        }
    }

    private static void buildBaseInfo(RebeePdImportVo pdImportVo, long pdId, List<PdInfoSpu> pdBases) {
        PdInfoSpu pdInfoSpu = new PdInfoSpu();
        SecurityUserInfo user = SecurityUtil.getUser();
        pdInfoSpu.setPdId(pdId);
        pdInfoSpu.setPdCode(pdImportVo.getPdCode());
        pdInfoSpu.setPdCnName(pdImportVo.getPdCnName());
        pdInfoSpu.setPdEnName(pdImportVo.getPdEnName());
        pdInfoSpu.setPdCnModel(CharSequenceUtil.isNotBlank(pdImportVo.getPdCnModel()) &&
                pdImportVo.getPdCnModel().length() > 200 ? pdImportVo.getPdCnModel().substring(0, 200) : pdImportVo.getPdCnModel());
        pdInfoSpu.setPdEnModel(CharSequenceUtil.isNotBlank(pdImportVo.getPdEnModel()) &&
                pdImportVo.getPdEnModel().length() > 200 ? pdImportVo.getPdEnModel().substring(0, 200) : pdImportVo.getPdEnModel());
        pdInfoSpu.setSpecsCnName(CharSequenceUtil.isNotBlank(pdImportVo.getSpecsCnName()) &&
                pdImportVo.getSpecsCnName().length() > 500 ? pdImportVo.getSpecsCnName().substring(0, 500) : pdImportVo.getSpecsCnName());
        pdInfoSpu.setSpecsEnName(CharSequenceUtil.isNotBlank(pdImportVo.getSpecsEnName()) &&
                pdImportVo.getSpecsEnName().length() > 500 ? pdImportVo.getSpecsEnName().substring(0, 500) : pdImportVo.getSpecsEnName());
        pdInfoSpu.setOrgId(user.getOrgId());
        pdInfoSpu.setTenantId(user.getTenantId());
        pdInfoSpu.setCreateName(pdImportVo.getCreateName());
        pdInfoSpu.setSource(2);
        pdBases.add(pdInfoSpu);
    }

    private static boolean checkPd(List<String> errorPdCodes,
                                   boolean buildFlag,
                                   RebeePdImportVo pdImportVo,
                                   ImportValidatorResult importValidatorResult,
                                   List<ImportResult> results,
                                   List<ImportResult> validate,
                                   Map<String, String> importMessageMap) { // 新增入参：importMessageMap
        if (CharSequenceUtil.isBlank(pdImportVo.getPdCode())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.PD_CODE_NOT_EMPTY)));
            buildFlag = Boolean.FALSE;
        }
        importValidatorResult.setCode(pdImportVo.getPdCode());
        if (errorPdCodes.contains(pdImportVo.getPdCode())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.PD_CODE_EXISTED), pdImportVo.getPdCode()));
            buildFlag = Boolean.FALSE;
        }
        if (CharSequenceUtil.isBlank(pdImportVo.getPdCnName())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.PD_CN_NAME_NOT_EMPTY)));
            buildFlag = Boolean.FALSE;
        }
        if (CollUtil.isNotEmpty(validate)) {
            results.addAll(validate);
            buildFlag = Boolean.FALSE;
        }
        return buildFlag;
    }

    public void doExcelImport(List<RebeePdImportVo> dataList, ImportProcess importProcess, Map<String, String> importMessageMap) {
        SecurityUserInfo user = SecurityUtil.getUser();
        //查询数据库相关数据,数据库是否包含校验
        List<ImportValidatorResult> irList = new ArrayList<>();
        irList.add(ImportValidatorResult.normal(importMessageMap.get(DETECTING_MSG), dataList.size()));

        perfectData(dataList);
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ANALYZING)));
        double process = 20;
        importProcess.setProcessWithResult(process, irList);


        List<String> importPdCodes = dataList.stream().map(RebeePdImportVo::getPdCode).distinct().toList();
        List<PdInfoSpu> pdInfoSpus =
                baseMapper.selectList(new LambdaQueryWrapper<PdInfoSpu>()
                        .in(PdInfoSpu::getPdCode, importPdCodes)
                        .eq(PdInfoSpu::getDeleteFlag, 0)
                        .eq(PdInfoSpu::getOrgId, user.getOrgId()));
        List<String> errorPdCodes = pdInfoSpus.stream().map(PdInfoSpu::getPdCode).toList();

        //对象封装
        List<PdInfoSpu> pdBases = new ArrayList<>();
        List<PdInfoDetail> pdDetails = new ArrayList<>();
        List<PdBaseCategory> pdBaseCategories = new ArrayList<>();
        List<PdPackage> pdPackages = new ArrayList<>();
        List<PdInfoSku> suppliers = new ArrayList<>();
        List<PdPriceSpu> pdPriceVos = new ArrayList<>();
        List<PdInfoInventory> pdInventories = new ArrayList<>();
        // 查询计量单位
        Map<String, SysMeteringUnitPageVo> meterUnitMap = sysMeteringUnitService.getUnitMap();
        //存放产品编码和产品id的key-value关系，用于分辨供货商的所属关系
        Map<String, Long> pdCodeMap = new HashMap<>();
        List<Long> importPdIds = new ArrayList<>();
        //存放已经存在主供货商的产品编码
        List<String> hasMainSupplierPdCodeList = new ArrayList<>();
        boolean buildFlag = Boolean.TRUE;
        double div = NumberUtil.div(30, dataList.size(), 5, RoundingMode.HALF_UP);
        for (RebeePdImportVo pdImportVo : dataList) {
            ImportValidatorResult importValidatorResult = new ImportValidatorResult();
            importValidatorResult.setRowNumber(pdImportVo.getRowIndex());
            List<ImportResult> results = new ArrayList<>();
            List<ImportResult> validate = ValidatorUtil.validate(pdImportVo);

            buildFlag = checkPd(errorPdCodes, buildFlag, pdImportVo, importValidatorResult, results, validate, importMessageMap);
            extracted(pdImportVo, results, importMessageMap);

            if (Boolean.TRUE.equals(buildFlag)) {
                //对象封装
                if (!pdCodeMap.containsKey(pdImportVo.getPdCode())) {
                    //判断他产品是否已经生成基本对象，未生成则添加所有子对象，生成过则只添加供货商信息
                    long pdId = IdWorker.getId();
                    importPdIds.add(pdId);
                    buildBaseInfo(pdImportVo, pdId, pdBases);
                    //详情
                    buildDetailInfo(pdImportVo, pdId, pdDetails, results, meterUnitMap);
                    //分类
                    PdBaseCategory pdBaseCategory = new PdBaseCategory();
                    pdBaseCategory.setPdId(pdId);
                    pdBaseCategory.setCategoryId(pdImportVo.getCategoryId());
                    pdBaseCategory.setTenantId(user.getTenantId());
                    pdBaseCategories.add(pdBaseCategory);
                    //包装信息
                    buildPackages(pdPackages, pdImportVo, pdId);
                    //供货商关联信息信息
                    buildPdSupplierInfo(pdImportVo, pdId, pdPriceVos, hasMainSupplierPdCodeList, suppliers);
                    //其他信息
                    pdInventories.add(getPdInfoInventory(user, pdId));
                    pdCodeMap.put(pdImportVo.getPdCode(), pdId);
                } else {
                    //供货商信息
                    buildPdSupplierInfo(pdImportVo, pdCodeMap.get(pdImportVo.getPdCode()), pdPriceVos,
                            hasMainSupplierPdCodeList, suppliers);
                }
            }

            if (CollUtil.isNotEmpty(results)) {
                importValidatorResult.setResults(results);
                irList.add(importValidatorResult);
            }
            process = process + div;
            importProcess.setProcessWithResult(process < 50 ? BigDecimal.valueOf(process).intValue() : 50, irList);
        }

        if (ImportValidatorResult.containErrorResult(irList)) {
            List<ImportValidatorResult> validatorResultList = irList.stream()
                    .filter(i -> i.getState() == ImportResultTypeEnum.ERROR.getValue() && Objects.nonNull(i.getRowNumber()))
                    .toList();
            irList.add(ImportValidatorResult.error(importMessageMap.get(IMPORT_DATA_FAILED), validatorResultList.size()));
            importProcess.setImportResultList(irList);
            throw new ServiceException(ProductErrorCode.E59309);
        }
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ANALYSIS_FINISHED_VALID_PENDING_SAVE), dataList.size()));
        importProcess.setProcessWithResult(65, irList);

        saveBatch(pdBases);
        importProcess.setProcessWithResult(70, irList);
        pdInfoDetailService.saveBatch(pdDetails);
        importProcess.setProcessWithResult(75, irList);
        baseCategoryService.saveBatch(pdBaseCategories);
        importProcess.setProcessWithResult(77, irList);
        pdPriceService.saveBatch(pdPriceVos);
        importProcess.setProcessWithResult(80, irList);
        pdInfoSkuService.saveBatch(suppliers);
        importProcess.setProcessWithResult(83, irList);
        pdPackageService.saveBatch(pdPackages);
        importProcess.setProcessWithResult(85, irList);
        pdInfoInventoryService.saveBatch(pdInventories);
        importProcess.setProcessWithResult(90, irList);
        //插入导入记录
        bizImportBatchService.saveImportBatch(BizSourceBillTypeEnum.PRODUCT_ARCHIVES.getValue(), importPdIds);
        irList.add(ImportValidatorResult.normal(importMessageMap.get(IMPORT_COMPLETE_PRODUCT_INFO), pdBases.size()));
        importProcess.setProcessWithResult(100, irList);
    }

    private static void buildPackages(List<PdPackage> pdPackages, RebeePdImportVo pdImportVo, long pdId) {
        PdPackage pdPackage = new PdPackage();
        pdPackage.setPdId(pdId);
        pdPackage.setNetWeight(CharSequenceUtil.isNotBlank(pdImportVo.getPdUnitNetWeight())
                ? new BigDecimal(pdImportVo.getPdUnitNetWeight()) : null);
        pdPackage.setGrossWeight(CharSequenceUtil.isNotBlank(pdImportVo.getPdUnitGrossWeight())
                ? new BigDecimal(pdImportVo.getPdUnitGrossWeight()) : null);
        pdPackage.setPackageNetWeight(CharSequenceUtil.isNotBlank(pdImportVo.getPdUnitCartonNetWeight())
                ? new BigDecimal(pdImportVo.getPdUnitCartonNetWeight()) : null);
        pdPackage.setPackageGrossWeight(CharSequenceUtil.isNotBlank(pdImportVo.getPdUnitCartonGrossWeight())
                ? new BigDecimal(pdImportVo.getPdUnitCartonGrossWeight()) : null);
        pdPackage.setPackageCount(CharSequenceUtil.isNotBlank(pdImportVo.getPdUnitCartonNum())
                ? new BigDecimal(pdImportVo.getPdUnitCartonNum()) : null);
        pdPackages.add(pdPackage);
    }

    @NotNull
    private static PdInfoInventory getPdInfoInventory(SecurityUserInfo user, long pdId) {
        PdInfoInventory inventory = new PdInfoInventory();
        inventory.setPdId(pdId);
        inventory.setOutWarehouseType(2);
        inventory.setInWarehouseType(2);
        inventory.setTenantId(user.getTenantId());
        return inventory;
    }

    private static void buildDetailInfo(RebeePdImportVo pdImportVo, long pdId, List<PdInfoDetail> pdDetails,
                                        List<ImportResult> results, Map<String, SysMeteringUnitPageVo> meterUnitMap) {
        PdInfoDetail infoDetail = new PdInfoDetail();
        infoDetail.setPdId(pdId);
        infoDetail.setCustomsCode(pdImportVo.getCustomsCode());
        infoDetail.setCustomsCnName(pdImportVo.getCustomsPdCn());
        infoDetail.setCustomsEnName(pdImportVo.getCustomsPdEn());
        infoDetail.setTaxRefundRate(pdImportVo.getTaxRefundRateValue());
        infoDetail.setMeterUnitName(pdImportVo.getMeterUnitName());
        infoDetail.setCustomsUnitName(pdImportVo.getMeterUnitName());
        infoDetail.setPlaceOrigin(pdImportVo.getPdDomesticSource());
        infoDetail.setTenantId(SecurityUtil.getUser().getTenantId());
        String pdCnDesc = CharSequenceUtil.isBlank(pdImportVo.getPdCnDesc()) ? StrUtil.EMPTY : pdImportVo.getPdCnDesc();
        String pdEnDesc = CharSequenceUtil.isBlank(pdImportVo.getPdEnDesc()) ? StrUtil.EMPTY : pdImportVo.getPdEnDesc();
        String remark = CharSequenceUtil.isBlank(pdImportVo.getRemark()) ? StrUtil.EMPTY : pdImportVo.getRemark();
        String productRemark = pdCnDesc + pdEnDesc + remark;
        if (CharSequenceUtil.isNotBlank(productRemark) && productRemark.length() > 450) {
            productRemark = productRemark.substring(0, 450);
        }
        infoDetail.setRemark(productRemark);
        // 计量单位设置
        if (meterUnitMap.containsKey(pdImportVo.getMeterUnitName())) {
            SysMeteringUnitPageVo meteringUnit = meterUnitMap.get(pdImportVo.getMeterUnitName());
            // 计量单位英文匹配
            infoDetail.setMeterUnitEnName(meteringUnit.getUnitNameEn());
            infoDetail.setMeterUnitSymbol(meteringUnit.getUnitSymbol());
        }
        pdDetails.add(infoDetail);
    }

}
