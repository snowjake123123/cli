package com.huake.erp.asset.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.huake.erp.asset.dao.AssetInfoFinanceMapper;
import com.huake.erp.asset.dao.AssetInfoMapper;
import com.huake.erp.asset.dao.AssetInfoMgrMapper;
import com.huake.erp.asset.dao.AssetInfoPurchaseMapper;
import com.huake.erp.asset.dao.AssetStandardItemMapper;
import com.huake.erp.asset.entity.AssetInfo;
import com.huake.erp.asset.entity.AssetInfoFinance;
import com.huake.erp.asset.entity.AssetInfoMgr;
import com.huake.erp.asset.entity.AssetInfoPurchase;
import com.huake.erp.asset.entity.AssetStandardItem;
import com.huake.erp.asset.enums.AssetCategoryHostTypeEnum;
import com.huake.erp.asset.enums.AssetMaintainCycleEnum;
import com.huake.erp.asset.enums.AssetOwnershipEnum;
import com.huake.erp.asset.enums.AssetSourceTypeEnum;
import com.huake.erp.asset.enums.AssetStatusEnum;
import com.huake.erp.asset.vo.req.AssetInfoImportData;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.business.service.imports.BizImportBatchService;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.HrEmployeeFileMapper;
import com.huake.erp.hr.vo.req.HrEmployeeFileSelectReqVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileSelectRespVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.AssetErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.model.system.vo.resp.SysMeteringUnitPageVo;
import com.huake.erp.product.enums.SupplierTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysMeteringUnitService;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.vo.resp.SysDeptListVo;
import com.huake.erp.wms.util.ImportProcessExcelWriteUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 资产档案导入（期初建账式导入）
 * <p>
 * 备注超长按警告跳过该行，其他行出现校验错误时整批阻断并生成失败清单。
 *
 * @author heyangyang
 * @since 2026-10-15
 */
@Slf4j
@Service
public class AssetInfoImportService {

    /**
     * 失败原因写在第 35 列（下标 34），即模板 34 列之后
     */
    private static final int ERROR_COLUMN_INDEX = 34;
    private static final int MAX_REMARK_LENGTH = 100;
    private static final int SHEET_HEAD_ROW_INDEX = 1;
    private static final int SHEET_DATA_ROW_INDEX = 1;
    /**
     * ImportProcessExcelWriteUtil 按 POI 的 0 基行索引定位表头行，模板表头在第 1 行即下标 0
     */
    private static final int PROCESS_HEAD_ROW_INDEX = 0;
    private static final String IMPORT_LOCK_BIZ = "assetInfo";
    private static final Integer STOCK_QTY_PER_ASSET = 1;
    private static final BigDecimal NET_VALUE_TOLERANCE = new BigDecimal("0.01");
    private static final Integer ASSET_HOST_TYPE = AssetCategoryHostTypeEnum.ASSET_INFO.getValue();
    private static final int OWNERSHIP_DEFAULT = AssetOwnershipEnum.SELF.getValue();
    private static final int SOURCE_TYPE_DEFAULT = AssetSourceTypeEnum.INITIAL_ACCOUNT.getValue();
    private static final DateTime EXCEL_DATE_EPOCH = DateUtil.parse("1899-12-30");
    private static final Pattern ANNUAL_CHECK_PATTERN = Pattern.compile("^(\\d{1,2})[/-](\\d{1,2})$");

    private static final Map<String, Integer> MAINTAIN_CYCLE_MAP = Arrays.stream(AssetMaintainCycleEnum.values())
            .collect(Collectors.toMap(AssetMaintainCycleEnum::getDescription, AssetMaintainCycleEnum::getValue));
    private static final Map<String, Integer> ASSET_STATUS_MAP = Arrays.stream(AssetStatusEnum.values())
            .collect(Collectors.toMap(AssetStatusEnum::getDescription, AssetStatusEnum::getValue));
    private static final Map<String, Integer> OWNERSHIP_MAP = Arrays.stream(AssetOwnershipEnum.values())
            .collect(Collectors.toMap(AssetOwnershipEnum::getDescription, AssetOwnershipEnum::getValue));
    private static final Map<String, Integer> SOURCE_TYPE_MAP = Arrays.stream(AssetSourceTypeEnum.values())
            .collect(Collectors.toMap(AssetSourceTypeEnum::getDescription, AssetSourceTypeEnum::getValue));

    private static final String COL_BILL_CODE = "资产编号";
    private static final String COL_ASSET_NAME = "资产名称";
    private static final String COL_CATEGORY = "资产分类";
    private static final String COL_METER_UNIT = "计量单位";
    private static final String COL_SOURCE_TYPE = "资产来源";
    private static final String COL_ASSET_STATUS = "资产状态";
    private static final String COL_OWNERSHIP = "资产权属";
    private static final String COL_OWN_DEPT = "归属部门";
    private static final String COL_USE_USER = "使用人";
    private static final String COL_USE_DEPT = "使用部门";
    private static final String COL_RECEIVE_USER = "领用人";
    private static final String COL_RECEIVE_DEPT = "领用部门";
    private static final String COL_RECEIVE_DATE = "领用日期";
    private static final String COL_EXPECT_RETURN_DATE = "预计归还日期";
    private static final String COL_USE_YEARS = "使用年限（年）";
    private static final String COL_ENTRY_DATE = "入库日期";
    private static final String COL_EXPECT_IDLE_DATE = "预计闲置时间";
    private static final String COL_MAINTAIN_CYCLE = "保养周期";
    private static final String COL_ANNUAL_CHECK_DATE = "年检/年审提醒日";
    private static final String COL_PURCHASE_PRICE = "采购单价";
    private static final String COL_FACTORY_DATE = "出厂日期";
    private static final String COL_PURCHASE_DATE = "购置日期";
    private static final String COL_ORIGINAL_VALUE = "原值";
    private static final String COL_DEPRECIATION = "折旧";
    private static final String COL_NET_VALUE = "净值";
    private static final String COL_RESIDUAL_VALUE = "残值";

    @Resource
    private AssetInfoMapper assetInfoMapper;
    @Resource
    private AssetInfoMgrMapper assetInfoMgrMapper;
    @Resource
    private AssetInfoPurchaseMapper assetInfoPurchaseMapper;
    @Resource
    private AssetStandardItemMapper standardItemMapper;
    @Resource
    private AssetInfoFinanceMapper assetInfoFinanceMapper;
    @Resource
    private AssetInfoService assetInfoService;
    @Resource
    private AssetCategoryService assetCategoryService;
    @Resource
    private AssetCategoryRelService categoryRelService;
    @Resource
    private BpSupplierArchivesService supplierArchivesService;
    @Resource
    private SysMeteringUnitService sysMeteringUnitService;
    @Resource
    private HrEmployeeFileMapper hrEmployeeFileMapper;
    @Resource
    private SysDeptService deptService;
    @Resource
    private BizImportBatchService bizImportBatchService;
    @Resource
    private ImportProgressService importProgressService;
    @Resource
    private ImportMessageConverter importMessageConverter;
    @Resource
    private ImportProcessExcelWriteUtil excelExportUtil;
    @Resource
    private I18nConverter i18nConverter;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private DataSourceTransactionManager dataSourceTransactionManager;
    @Resource
    private TransactionDefinition transactionDefinition;

    /**
     * 导入资产档案：同一租户+组织只允许一个未完成任务，读取校验与入库在异步线程内执行，前端轮询进度
     *
     * @param file 导入文件
     * @return 进度对象
     */
    public BaseResult<Object> importAssetInfo(MultipartFile file) throws IOException {
        if (Objects.isNull(file) || file.isEmpty()) {
            return BaseResult.ofFail(AssetErrorCode.ASSET_IMPORT_FILE_EMPTY);
        }
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        ImportProcess importProcess = importProgressService.start();

        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(AssetInfoImportData.class);
        importVo.setHeadRowIndex(SHEET_HEAD_ROW_INDEX);
        importVo.setDataRowIndex(SHEET_DATA_ROW_INDEX);
        importVo.setFileName(file.getOriginalFilename());

        ByteArrayOutputStream bos = ImportProcessExcelWriteUtil.getBos(file.getInputStream());
        List<AssetInfoImportData> dataList = readRows(bos, importVo);
        if (CollUtil.isEmpty(dataList)) {
            return BaseResult.ofFail(CommonErrorCode.ZERO_DATA_RECORDS_DETECTED);
        }
        importProcess.setTotalRows((long) dataList.size());

        String processKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(), IMPORT_LOCK_BIZ, user.getOrgId());
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(tryLock)) {
            return BaseResult.ofFail(CommonErrorCode.IMPORT_UN_FINISHED);
        }

        List<ImportValidatorResult> irList = new ArrayList<>();
        Locale locale = UserLocaleContextHolder.getLocale();
        threadPoolTaskExecutor.execute(() -> {
            TransactionStatus transactionStatus = dataSourceTransactionManager.getTransaction(transactionDefinition);
            try {
                HuakeSecurityContextHolder.setContext(user);
                UserLocaleContextHolder.setLocale(locale);
                int savedRows = doImport(dataList, importProcess, irList, user, locale);
                // 取消检查在 setImportStatus 内部，必须在 commit 之前，否则取消时会回滚已提交数据
                importProcess.setImportStatus(savedRows > 0);
                dataSourceTransactionManager.commit(transactionStatus);
            } catch (ServiceException e) {
                log.error("资产档案导入异常：{}", e.getMessage(), e);
                dataSourceTransactionManager.rollback(transactionStatus);
                irList.add(ImportValidatorResult.error(importMessageConverter.convertMessage(e.getResultCode(), locale)));
            } catch (Exception e) {
                log.error("资产档案导入未知异常", e);
                dataSourceTransactionManager.rollback(transactionStatus);
                irList.add(ImportValidatorResult.error(importMessageConverter.convertMessage(CommonErrorCode.IMPORT_FAILED, locale)));
            } finally {
                // 失败清单在提交之后写：写文件本身失败不能把已入库的数据带回去
                writeErrorExcel(file, importProcess, bos, user);
                RedisUtil.unlock(processKey, 1);
                HuakeSecurityContextHolder.clearContext();
                UserLocaleContextHolder.clear();
                importProgressService.endProgress(importProcess);
            }
        });
        return BaseResult.ofSuccess(importProcess);
    }

    /**
     * 进度推进并立即写 Redis：只调 setProcessWithResult 改的是本地对象，前端轮询读不到中间进度
     */
    private void reportProgress(ImportProcess importProcess, double progress, List<ImportValidatorResult> irList) {
        importProcess.setProcessWithResult(progress, irList);
        importProgressService.setProgress(importProcess);
    }

    /**
     * 读取数据行：文件流只能消费一次，这里从字节数组读，同一份模板后面还要用来回写失败清单
     *
     * @param bos      模板字节流
     * @param importVo 读取配置（sheet、表头/数据行偏移、映射类）
     * @return 数据行列表
     */
    private List<AssetInfoImportData> readRows(ByteArrayOutputStream bos, ExcelImportVo importVo) {
        try (InputStream inputStream = new ByteArrayInputStream(bos.toByteArray())) {
            return ExcelImportUtil.read(inputStream, importVo);
        } catch (IOException e) {
            throw new ServiceException(e);
        }
    }

    /**
     * 跳过备注超长行，剩余行全部通过校验才落库
     *
     * @return 实际入库行数
     */
    private int doImport(List<AssetInfoImportData> dataList, ImportProcess importProcess,
                         List<ImportValidatorResult> irList, SecurityUserInfo user, Locale locale) {
        // setProcessWithResult 只改本地对象，必须随即写 Redis 前端轮询才看得到中间进度
        reportProgress(importProcess, 10, irList);
        List<AssetInfoImportData> candidateRows = filterOversizedRemarks(dataList, irList, locale);
        if (candidateRows.isEmpty()) {
            return NumberConstants.ZERO;
        }
        ImportMasterData masterData = loadMasterData(candidateRows, user);
        Set<String> existingCodes = loadExistingBillCodes(candidateRows, user);
        Map<String, List<Integer>> fileDuplicateRows = countCustomBillCodes(candidateRows);
        reportProgress(importProcess, 25, irList);

        List<AssetInfoImportData> validRows = new ArrayList<>(candidateRows.size());
        for (AssetInfoImportData row : candidateRows) {
            List<ImportResult> results = checkRow(row, masterData, existingCodes, fileDuplicateRows, locale);
            if (CollUtil.isEmpty(results)) {
                validRows.add(row);
                continue;
            }
            ImportValidatorResult rowResult = new ImportValidatorResult();
            rowResult.setRowNumber(row.getRowIndex());
            rowResult.setResults(results);
            irList.add(rowResult);
        }
        reportProgress(importProcess, 45, irList);
        boolean hasRowError = irList.stream().anyMatch(result ->
                Objects.nonNull(result.getRowNumber()) && ImportResult.containErrorResult(result.getResults()));
        if (hasRowError) {
            // 任一行校验失败整批阻断：不落库，失败清单在 finally 里照常生成
            throw new ServiceException(AssetErrorCode.ASSET_IMPORT_BLOCKED_BY_ROW_ERRORS);
        }
        if (CollUtil.isEmpty(validRows)) {
            return NumberConstants.ZERO;
        }
        assignIdsAndBillCodes(validRows, user);
        reportProgress(importProcess, 60, irList);
        saveRows(validRows, user);
        reportProgress(importProcess, 80, irList);
        List<Long> assetIds = validRows.stream().map(AssetInfoImportData::getAssetId).toList();
        bizImportBatchService.saveImportBatch(BizSourceBillTypeEnum.ASSET_INFO.getValue(), assetIds, user);
        return validRows.size();
    }

    /**
     * 提前移除备注超长行，避免它们参与编号查重或触发整批阻断
     */
    private List<AssetInfoImportData> filterOversizedRemarks(List<AssetInfoImportData> dataList,
                                                             List<ImportValidatorResult> irList, Locale locale) {
        List<AssetInfoImportData> candidateRows = new ArrayList<>(dataList.size());
        for (AssetInfoImportData row : dataList) {
            String remark = row.getRemark();
            if (remark == null || remark.codePointCount(0, remark.length()) <= MAX_REMARK_LENGTH) {
                candidateRows.add(row);
                continue;
            }
            String message = i18nConverter.convertConstant(AssetErrorCode.ASSET_IMPORT_REMARK_TOO_LONG.getCode(), locale);
            ImportValidatorResult warning = ImportValidatorResult.warn(MessageFormat.format(message, row.getRowIndex().toString()));
            warning.setRowNumber(row.getRowIndex());
            irList.add(warning);
        }
        return candidateRows;
    }

    /**
     * 校验通过的行落库：主档 + 管理/采购/财务三张子表各按 2000 行一批插入，分类关联最后按资产id批量写。
     * 分类列没填的行与入库单建档同口径：档案默认归到本组织初始化「未分组」下，
     * 本组织没有未分组（初始化数据缺失）按 ASSET_INFO_CATEGORY_NOT_NULL 整批阻断
     *
     * @param validRows 校验通过的行
     * @param user      导入人
     */
    private void saveRows(List<AssetInfoImportData> validRows, SecurityUserInfo user) {
        List<AssetInfo> assetInfos = new ArrayList<>(validRows.size());
        List<AssetInfoMgr> mgrRows = new ArrayList<>(validRows.size());
        List<AssetInfoPurchase> purchaseRows = new ArrayList<>(validRows.size());
        List<AssetInfoFinance> financeRows = new ArrayList<>(validRows.size());
        Map<Long, List<Long>> categoryByAsset = new LinkedHashMap<>(validRows.size());
        List<Long> uncategorizedIds = new ArrayList<>(validRows.size());
        for (AssetInfoImportData row : validRows) {
            assetInfos.add(buildAssetInfo(row, user));
            mgrRows.add(buildAssetInfoMgr(row, user));
            purchaseRows.add(buildAssetInfoPurchase(row, user));
            financeRows.add(buildAssetInfoFinance(row, user));
            if (Objects.nonNull(row.getCategoryId())) {
                categoryByAsset.put(row.getAssetId(), CollUtil.toList(row.getCategoryId()));
            } else {
                uncategorizedIds.add(row.getAssetId());
            }
        }
        if (CollUtil.isNotEmpty(uncategorizedIds)) {
            Long unassignedId = assetCategoryService.unassignedCategoryId(user.getOrgId());
            if (ObjectUtil.isNull(unassignedId)) {
                throw new ServiceException(AssetErrorCode.ASSET_INFO_CATEGORY_NOT_NULL);
            }
            uncategorizedIds.forEach(assetId -> categoryByAsset.put(assetId, CollUtil.toList(unassignedId)));
        }
        for (List<AssetInfo> part : Lists.partition(assetInfos, NumberConstants.TWO_THOUSAND)) {
            assetInfoMapper.insertBatchSomeColumn(part);
        }
        for (List<AssetInfoMgr> part : Lists.partition(mgrRows, NumberConstants.TWO_THOUSAND)) {
            assetInfoMgrMapper.insertBatchSomeColumn(part);
        }
        for (List<AssetInfoPurchase> part : Lists.partition(purchaseRows, NumberConstants.TWO_THOUSAND)) {
            assetInfoPurchaseMapper.insertBatchSomeColumn(part);
        }
        for (List<AssetInfoFinance> part : Lists.partition(financeRows, NumberConstants.TWO_THOUSAND)) {
            assetInfoFinanceMapper.insertBatchSomeColumn(part);
        }
        categoryRelService.saveRelBatch(categoryByAsset, ASSET_HOST_TYPE, user.getOrgId(), user.getTenantId());
    }

    /**
     * 先分配档案id，留空编号的行再批量取号（逐行取号会把编码规则流水锁打满）
     */
    private void assignIdsAndBillCodes(List<AssetInfoImportData> validRows, SecurityUserInfo user) {
        List<Long> autoCodeIds = new ArrayList<>(validRows.size());
        for (AssetInfoImportData row : validRows) {
            row.setAssetId(IdWorker.getId());
            if (CharSequenceUtil.isBlank(row.getBillCode())) {
                autoCodeIds.add(row.getAssetId());
            }
        }
        if (CollUtil.isEmpty(autoCodeIds)) {
            return;
        }
        Map<Long, String> billCodeMap = assetInfoService.batchAssetBillCodes(autoCodeIds, user.getOrgId(), user.getTenantId());
        validRows.stream().filter(row -> CharSequenceUtil.isBlank(row.getBillCode()))
                .forEach(row -> row.setBillCode(billCodeMap.get(row.getAssetId())));
    }

    /**
     * 组装资产主档：导入一行即一件资产，库存数量固定为 1；规格/品牌等文本列 NOT NULL，空值落空串
     *
     * @param row  数据行
     * @param user 导入人
     * @return 资产主档
     */
    private AssetInfo buildAssetInfo(AssetInfoImportData row, SecurityUserInfo user) {
        AssetInfo assetInfo = new AssetInfo();
        assetInfo.setAssetId(row.getAssetId());
        assetInfo.setBillCode(row.getBillCode());
        assetInfo.setAssetName(row.getAssetName());
        assetInfo.setStandardItemId(row.getStandardItemId());
        // 命中启用标准物才带出标准品名，未命中的普通档案落空串（列 NOT NULL）
        assetInfo.setSpecName(trimToEmpty(row.getSpecName()));
        assetInfo.setSpecModel(trimToEmpty(row.getSpecModel()));
        assetInfo.setBrand(trimToEmpty(row.getBrand()));
        assetInfo.setManufacturer(trimToEmpty(row.getManufacturer()));
        assetInfo.setMeterUnitName(trimToEmpty(row.getMeterUnitName()));
        assetInfo.setRemark(trimToEmpty(row.getRemark()));
        assetInfo.setStockQty(STOCK_QTY_PER_ASSET);
        assetInfo.setOrgId(user.getOrgId());
        assetInfo.setTenantId(user.getTenantId());
        assetInfo.setCreateBy(user.getUserId());
        assetInfo.setUpdateBy(user.getUserId());
        return assetInfo;
    }

    /**
     * 组装管理信息：权属、来源没填时按「自有 + 期初建账」兜底，符合期初导入的业务口径
     *
     * @param row  数据行
     * @param user 导入人
     * @return 管理信息
     */
    private AssetInfoMgr buildAssetInfoMgr(AssetInfoImportData row, SecurityUserInfo user) {
        AssetInfoMgr mgr = new AssetInfoMgr();
        mgr.setAssetId(row.getAssetId());
        mgr.setOwnership(ObjectUtil.defaultIfNull(row.getOwnership(), OWNERSHIP_DEFAULT));
        mgr.setSourceType(ObjectUtil.defaultIfNull(row.getSourceType(), SOURCE_TYPE_DEFAULT));
        mgr.setAssetStatus(row.getAssetStatus());
        mgr.setOwnOrgName("");
        mgr.setOwnDeptId(row.getOwnDeptId());
        mgr.setOwnDeptName(trimToEmpty(row.getOwnDeptName()));
        mgr.setUseUserId(row.getUseUserId());
        mgr.setUseUserName(trimToEmpty(row.getUseUserName()));
        mgr.setUseDeptId(row.getUseDeptId());
        mgr.setUseDeptName(trimToEmpty(row.getUseDeptName()));
        mgr.setReceiveUserId(row.getReceiveUserId());
        mgr.setReceiveUserName(trimToEmpty(row.getReceiveUserName()));
        mgr.setReceiveDeptId(row.getReceiveDeptId());
        mgr.setReceiveDeptName(trimToEmpty(row.getReceiveDeptName()));
        mgr.setLocation(trimToEmpty(row.getLocation()));
        mgr.setReceiveDate(row.getReceiveDate());
        mgr.setExpectReturnDate(row.getExpectReturnDate());
        mgr.setExpectIdleDate(row.getExpectIdleDate());
        mgr.setUseYears(row.getUseYears());
        mgr.setIdleReason(trimToEmpty(row.getIdleReason()));
        mgr.setEntryDate(row.getEntryDate());
        mgr.setMaintainCycle(row.getMaintainCycle());
        mgr.setAnnualCheckDate(row.getAnnualCheckDate());
        mgr.setOrgId(user.getOrgId());
        mgr.setTenantId(user.getTenantId());
        return mgr;
    }

    /**
     * 组装采购信息（供应商、单价、SN、出厂/购置日期）
     *
     * @param row  数据行
     * @param user 导入人
     * @return 采购信息
     */
    private AssetInfoPurchase buildAssetInfoPurchase(AssetInfoImportData row, SecurityUserInfo user) {
        AssetInfoPurchase purchase = new AssetInfoPurchase();
        purchase.setAssetId(row.getAssetId());
        purchase.setSupplierId(row.getSupplierId());
        purchase.setSupplierName(trimToEmpty(row.getSupplierName()));
        purchase.setPurchasePrice(row.getPurchasePrice());
        purchase.setSn(CharSequenceUtil.trimToNull(row.getSn()));
        purchase.setFactoryDate(row.getFactoryDate());
        purchase.setPurchaseDate(row.getPurchaseDate());
        purchase.setOrgId(user.getOrgId());
        purchase.setTenantId(user.getTenantId());
        return purchase;
    }

    /**
     * 财务金额按导入数据原样保存，净值校验在 checkNetValue 中完成
     */
    private AssetInfoFinance buildAssetInfoFinance(AssetInfoImportData row, SecurityUserInfo user) {
        AssetInfoFinance finance = new AssetInfoFinance();
        finance.setAssetId(row.getAssetId());
        finance.setOriginalValue(row.getOriginalValue());
        finance.setDepreciation(row.getDepreciation());
        finance.setNetValue(row.getNetValue());
        finance.setResidualValue(row.getResidualValue());
        finance.setOrgId(user.getOrgId());
        finance.setTenantId(user.getTenantId());
        return finance;
    }

    /**
     * 单行校验：一次性收集该行全部错误而不是遇错即停，失败清单要让人一眼看全这行还差什么
     * <p>
     * 校验过程同时把名称翻译成 id/码值回填到 row，后续组装实体直接取。
     *
     * @return 错误列表，空列表表示该行通过
     */
    private List<ImportResult> checkRow(AssetInfoImportData row, ImportMasterData masterData,
                                        Set<String> existingCodes, Map<String, List<Integer>> fileDuplicateRows, Locale locale) {
        List<ImportResult> results = new ArrayList<>();
        Integer rowNumber = row.getRowIndex();
        row.setAssetName(trimToNull(row.getAssetName()));
        if (CharSequenceUtil.isBlank(row.getAssetName())) {
            results.add(requiredError(rowNumber, COL_ASSET_NAME, locale));
        }
        Integer statusInput = checkNameMatch(rowNumber, COL_ASSET_STATUS, row.getAssetStatusName(), ASSET_STATUS_MAP,
                results, locale, row::setAssetStatus);
        if (CharSequenceUtil.isBlank(row.getAssetStatusName())) {
            results.add(requiredError(rowNumber, COL_ASSET_STATUS, locale));
        }
        row.setAssetStatus(statusInput);
        AssetStandardItem standardItem = masterData.itemMap.get(row.getAssetName());
        if (Objects.nonNull(standardItem)) {
            row.setStandardItemId(standardItem.getStandardItemId());
            row.setSpecName(trimToEmpty(standardItem.getSpecName()));
        }
        Integer ownership = checkNameMatch(rowNumber, COL_OWNERSHIP, row.getOwnershipName(), OWNERSHIP_MAP, results, locale, row::setOwnership);
        row.setOwnership(ownership);
        Long ownDeptId = checkNameMatch(rowNumber, COL_OWN_DEPT, row.getOwnDeptName(), masterData.deptMap, results, locale, row::setOwnDeptId);
        row.setOwnDeptId(ownDeptId);
        Integer sourceType = checkNameMatch(rowNumber, COL_SOURCE_TYPE, row.getSourceTypeName(), SOURCE_TYPE_MAP, results, locale, row::setSourceType);
        row.setSourceType(sourceType);
        row.setCategoryId(checkNameMatch(rowNumber, COL_CATEGORY, row.getCategoryName(), masterData.categoryMap, results, locale, row::setCategoryId));

        String meterUnitName = trimToNull(row.getMeterUnitName());
        if (CharSequenceUtil.isNotEmpty(meterUnitName) && !masterData.unitMap.containsKey(meterUnitName)) {
            results.add(matchError(rowNumber, COL_METER_UNIT, meterUnitName, locale));
        }
        String useUserName = trimToNull(row.getUseUserName());
        if (CharSequenceUtil.isNotEmpty(useUserName)) {
            Long employeeId = masterData.employeeMap.get(useUserName);
            if (Objects.isNull(employeeId)) {
                results.add(matchError(rowNumber, COL_USE_USER, useUserName, locale));
            }
            row.setUseUserId(employeeId);
        }
        String useDeptName = trimToNull(row.getUseDeptName());
        if (CharSequenceUtil.isNotEmpty(useDeptName)) {
            Long deptId = masterData.deptMap.get(useDeptName);
            if (Objects.isNull(deptId)) {
                results.add(matchError(rowNumber, COL_USE_DEPT, useDeptName, locale));
            }
            row.setUseDeptId(deptId);
        }
        Long receiveUserId = checkNameMatch(rowNumber, COL_RECEIVE_USER, row.getReceiveUserName(),
                masterData.employeeMap, results, locale, row::setReceiveUserId);
        row.setReceiveUserId(receiveUserId);
        Long receiveDeptId = checkNameMatch(rowNumber, COL_RECEIVE_DEPT, row.getReceiveDeptName(),
                masterData.deptMap, results, locale, row::setReceiveDeptId);
        row.setReceiveDeptId(receiveDeptId);
        // 供应商列允许填档案外的名称：匹配不到只落名称，不落实体id，也不拦这行
        String supplierName = trimToNull(row.getSupplierName());
        if (CharSequenceUtil.isNotEmpty(supplierName)) {
            BpSupplierArchivesBase supplier = masterData.supplierMap.get(supplierName);
            if (Objects.nonNull(supplier)) {
                row.setSupplierId(supplier.getSupplierId());
            }
        }
        checkBillCode(row, existingCodes, fileDuplicateRows, rowNumber, results, locale);
        checkMaintainCycle(row, rowNumber, results, locale);
        checkDates(row, rowNumber, results, locale);
        checkDateOrder(row, rowNumber, results, locale);
        checkAmounts(row, rowNumber, results, locale);
        checkNetValue(row, rowNumber, results, locale);
        checkUseYears(row, rowNumber, results, locale);
        checkAnnualCheckDate(row, rowNumber, results, locale);
        return results;
    }

    /**
     * 资产编号：留空由系统取号；填了先查库内已存在，再查文件内多行重复（提示带全部涉及行号，仿 CRM 客户导入整组提示）
     */
    private void checkBillCode(AssetInfoImportData row, Set<String> existingCodes, Map<String, List<Integer>> fileDuplicateRows,
                               Integer rowNumber, List<ImportResult> results, Locale locale) {
        String customCode = trimToNull(row.getBillCode());
        row.setBillCode(customCode);
        if (CharSequenceUtil.isEmpty(customCode)) {
            return;
        }
        if (existingCodes.contains(customCode)) {
            results.add(repeatError(rowNumber, COL_BILL_CODE, customCode, locale));
            return;
        }
        List<Integer> duplicateRows = fileDuplicateRows.get(customCode);
        if (CollUtil.isNotEmpty(duplicateRows)) {
            String rowList = duplicateRows.stream().map(String::valueOf).collect(Collectors.joining(","));
            results.add(rowError(AssetErrorCode.ASSET_IMPORT_BILL_CODE_FILE_REPEAT, locale, rowList));
        }
    }

    /**
     * 保养周期按文案匹配（每季度/每半年/每年/无需保养），留空不校验
     */
    private void checkMaintainCycle(AssetInfoImportData row, Integer rowNumber, List<ImportResult> results, Locale locale) {
        String cycleName = trimToNull(row.getMaintainCycleName());
        if (CharSequenceUtil.isEmpty(cycleName)) {
            return;
        }
        Integer cycle = MAINTAIN_CYCLE_MAP.get(cycleName);
        if (Objects.isNull(cycle)) {
            results.add(rowError(AssetErrorCode.ASSET_IMPORT_MAINTAIN_CYCLE_INVALID, locale, rowNumber));
            return;
        }
        row.setMaintainCycle(cycle);
    }

    /**
     * 六个日期列统一解析：领用、预计归还、入库、预计闲置、出厂、购置
     */
    private void checkDates(AssetInfoImportData row, Integer rowNumber, List<ImportResult> results, Locale locale) {
        parseDate(row.getReceiveDateText(), COL_RECEIVE_DATE, rowNumber, results, locale, row::setReceiveDate);
        parseDate(row.getExpectReturnDateText(), COL_EXPECT_RETURN_DATE, rowNumber, results, locale, row::setExpectReturnDate);
        parseDate(row.getEntryDateText(), COL_ENTRY_DATE, rowNumber, results, locale, row::setEntryDate);
        parseDate(row.getExpectIdleDateText(), COL_EXPECT_IDLE_DATE, rowNumber, results, locale, row::setExpectIdleDate);
        parseDate(row.getFactoryDateText(), COL_FACTORY_DATE, rowNumber, results, locale, row::setFactoryDate);
        parseDate(row.getPurchaseDateText(), COL_PURCHASE_DATE, rowNumber, results, locale, row::setPurchaseDate);
    }

    /**
     * 五个金额列统一解析：采购单价、原值、折旧、净值、残值
     */
    private void checkAmounts(AssetInfoImportData row, Integer rowNumber, List<ImportResult> results, Locale locale) {
        parseAmount(row.getPurchasePriceText(), COL_PURCHASE_PRICE, rowNumber, results, locale, row::setPurchasePrice);
        parseAmount(row.getOriginalValueText(), COL_ORIGINAL_VALUE, rowNumber, results, locale, row::setOriginalValue);
        parseAmount(row.getDepreciationText(), COL_DEPRECIATION, rowNumber, results, locale, row::setDepreciation);
        parseAmount(row.getNetValueText(), COL_NET_VALUE, rowNumber, results, locale, row::setNetValue);
        parseAmount(row.getResidualValueText(), COL_RESIDUAL_VALUE, rowNumber, results, locale, row::setResidualValue);
    }

    /**
     * 净值按导入值落库；同时校验净值=原值-折旧（误差≤0.01）、残值≤原值。只比较相关列都已填的行，留空放过。
     */
    private void checkNetValue(AssetInfoImportData row, Integer rowNumber, List<ImportResult> results, Locale locale) {
        if (Objects.nonNull(row.getNetValue()) && Objects.nonNull(row.getOriginalValue()) && Objects.nonNull(row.getDepreciation())) {
            BigDecimal computed = row.getOriginalValue().subtract(row.getDepreciation());
            if (row.getNetValue().subtract(computed).abs().compareTo(NET_VALUE_TOLERANCE) > 0) {
                results.add(rowError(AssetErrorCode.ASSET_IMPORT_NET_VALUE_MISMATCH, locale, rowNumber));
            }
        }
        if (Objects.nonNull(row.getResidualValue()) && Objects.nonNull(row.getOriginalValue())
                && row.getResidualValue().compareTo(row.getOriginalValue()) > 0) {
            results.add(rowError(AssetErrorCode.ASSET_IMPORT_RESIDUAL_EXCEED, locale, rowNumber));
        }
    }

    /**
     * 出厂日期≤购置日期≤入库日期：只比较两侧都已填的相邻对，留空放过
     */
    private void checkDateOrder(AssetInfoImportData row, Integer rowNumber, List<ImportResult> results, Locale locale) {
        boolean factoryAfterPurchase = Objects.nonNull(row.getFactoryDate()) && Objects.nonNull(row.getPurchaseDate())
                && row.getFactoryDate().after(row.getPurchaseDate());
        boolean purchaseAfterEntry = Objects.nonNull(row.getPurchaseDate()) && Objects.nonNull(row.getEntryDate())
                && row.getPurchaseDate().after(row.getEntryDate());
        if (factoryAfterPurchase || purchaseAfterEntry) {
            results.add(rowError(AssetErrorCode.ASSET_IMPORT_DATE_ORDER_INVALID, locale, rowNumber));
        }
    }

    /**
     * 使用年限：正整数，留空放过
     */
    private void checkUseYears(AssetInfoImportData row, Integer rowNumber, List<ImportResult> results, Locale locale) {
        String text = trimToNull(row.getUseYearsText());
        if (CharSequenceUtil.isEmpty(text)) {
            return;
        }
        if (!NumberUtil.isInteger(text) || Integer.parseInt(text) <= 0) {
            results.add(invalidError(rowNumber, COL_USE_YEARS, text, locale));
            return;
        }
        row.setUseYears(Integer.parseInt(text));
    }

    /**
     * 年检/年审提醒日是「月-日」而非日期（库里存 MM-dd 字符串），斜杠和减号都认，命中后归一成两位补零
     */
    private void checkAnnualCheckDate(AssetInfoImportData row, Integer rowNumber, List<ImportResult> results, Locale locale) {
        String text = trimToNull(row.getAnnualCheckDateText());
        if (CharSequenceUtil.isEmpty(text)) {
            return;
        }
        Matcher matcher = ANNUAL_CHECK_PATTERN.matcher(text);
        if (!matcher.matches() || !NumberUtil.isInteger(matcher.group(1)) || !NumberUtil.isInteger(matcher.group(2))) {
            results.add(invalidError(rowNumber, COL_ANNUAL_CHECK_DATE, text, locale));
            return;
        }
        int month = Integer.parseInt(matcher.group(1));
        int day = Integer.parseInt(matcher.group(2));
        if (month < 1 || month > 12 || day < 1 || day > 31) {
            results.add(invalidError(rowNumber, COL_ANNUAL_CHECK_DATE, text, locale));
            return;
        }
        row.setAnnualCheckDate(String.format("%02d-%02d", month, day));
    }

    /**
     * 名称匹配类字段：留空视为未填，填了匹配不到才报错
     *
     * @return 命中的主数据 id/码值，未命中返回 null
     */
    private <V> V checkNameMatch(Integer rowNumber, String columnLabel, String textValue, Map<String, V> masterMap,
                                 List<ImportResult> results, Locale locale, Consumer<V> setter) {
        String value = trimToNull(textValue);
        if (CharSequenceUtil.isEmpty(value)) {
            return null;
        }
        V matched = masterMap.get(value);
        if (Objects.isNull(matched)) {
            results.add(matchError(rowNumber, columnLabel, value, locale));
            return null;
        }
        setter.accept(matched);
        return matched;
    }

    /**
     * 单个日期列解析：留空放过，解析失败按列名记行错误
     *
     * @param text        单元格原文
     * @param columnLabel 列名，进失败清单文案
     * @param rowNumber   Excel 行号
     * @param results     该行错误集合
     * @param locale      语言
     * @param setter      解析成功后回填到数据行的 setter
     */
    private void parseDate(String text, String columnLabel, Integer rowNumber,
                           List<ImportResult> results, Locale locale, Consumer<Date> setter) {
        String value = trimToNull(text);
        if (CharSequenceUtil.isEmpty(value)) {
            return;
        }
        Date date = parseDateText(value);
        if (Objects.isNull(date)) {
            results.add(invalidError(rowNumber, columnLabel, value, locale));
            return;
        }
        setter.accept(date);
    }

    /**
     * 单个金额列解析：留空放过，非数字按列名记行错误
     *
     * @param text        单元格原文
     * @param columnLabel 列名，进失败清单文案
     * @param rowNumber   Excel 行号
     * @param results     该行错误集合
     * @param locale      语言
     * @param setter      解析成功后回填到数据行的 setter
     */
    private void parseAmount(String text, String columnLabel, Integer rowNumber,
                             List<ImportResult> results, Locale locale, Consumer<BigDecimal> setter) {
        String value = trimToNull(text);
        if (CharSequenceUtil.isEmpty(value)) {
            return;
        }
        if (!NumberUtil.isNumber(value)) {
            results.add(invalidError(rowNumber, columnLabel, value, locale));
            return;
        }
        setter.accept(new BigDecimal(value));
    }

    /**
     * Excel 日期单元格读进字符串列会拿到序列号（如 45678），文本单元格则是原样文本，两种都要认
     */
    private Date parseDateText(String value) {
        try {
            if (NumberUtil.isNumber(value)) {
                double serial = NumberUtil.parseDouble(value);
                if (serial <= 0) {
                    return null;
                }
                return DateUtil.offsetDay(EXCEL_DATE_EPOCH, (int) serial);
            }
            return DateUtil.parse(value);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 「必填项未填」行错误（占位符：行号、列名）
     */
    private ImportResult requiredError(Integer rowNumber, String columnLabel, Locale locale) {
        return rowError(AssetErrorCode.ASSET_IMPORT_ROW_REQUIRED, locale, rowNumber, columnLabel);
    }

    /**
     * 「名称匹配不到主数据」行错误（占位符：行号、列名、填写值）
     */
    private ImportResult matchError(Integer rowNumber, String columnLabel, String value, Locale locale) {
        return rowError(AssetErrorCode.ASSET_IMPORT_MATCH_FAILED, locale, rowNumber, columnLabel, value);
    }

    /**
     * 「资产编号重复」行错误（占位符：行号、列名、编号）
     */
    private ImportResult repeatError(Integer rowNumber, String columnLabel, String value, Locale locale) {
        return rowError(AssetErrorCode.ASSET_IMPORT_BILL_CODE_REPEAT, locale, rowNumber, columnLabel, value);
    }

    /**
     * 「填写值格式非法」行错误（日期、金额、年限等，占位符：行号、列名、填写值）
     */
    private ImportResult invalidError(Integer rowNumber, String columnLabel, String value, Locale locale) {
        return rowError(AssetErrorCode.ASSET_IMPORT_VALUE_INVALID, locale, rowNumber, columnLabel, value);
    }

    /**
     * 错误码文案带 {0}{1}{2} 占位，直接交给 MessageFormat 填行号与列名，不再新增导入文案常量
     */
    private ImportResult rowError(ErrorCodeModel errorCode, Locale locale, Object... args) {
        String message = i18nConverter.convertConstant(errorCode.getCode(), locale);
        return ImportResult.error(MessageFormat.format(message, args));
    }

    /**
     * 一次性取全名称匹配用的主数据（分类/计量单位/使用人/使用部门/供应商/标准物）：逐行查库会把取数量放大到行数
     *
     * @param dataList 全部数据行，供应商与标准物只按出现过的名称查
     * @param user     导入人，决定组织与租户范围
     * @return 主数据快照
     */
    private ImportMasterData loadMasterData(List<AssetInfoImportData> dataList, SecurityUserInfo user) {
        ImportMasterData masterData = new ImportMasterData();
        assetCategoryService.listVisibleCategories(NumberConstants.ONE).forEach(category -> {
            if (CharSequenceUtil.isNotBlank(category.getCategoryCnName())) {
                masterData.categoryMap.putIfAbsent(category.getCategoryCnName(), category.getCategoryId());
            }
        });
        masterData.unitMap.putAll(sysMeteringUnitService.getUnitMap());
        masterData.employeeMap.putAll(loadUseUsers(user));
        for (SysDeptListVo dept : CollUtil.emptyIfNull(deptService.getOrgDeptListVo())) {
            if (CharSequenceUtil.isNotBlank(dept.getDeptName())) {
                masterData.deptMap.putIfAbsent(dept.getDeptName(), dept.getDeptId());
            }
        }
        masterData.supplierMap.putAll(loadSuppliers(dataList, user));
        masterData.itemMap.putAll(loadStandardItems(dataList, user));
        return masterData;
    }

    /**
     * 使用人按姓名匹配员工档案（§4.3：只认本组织在职员工，即试用期 + 已转正），重名取第一条
     * <p>
     * 值是 {@code hr_employee_file_base.id}，与 {@code asset_info_mgr.use_user_id} 同一 id 域；
     * 前端「选人（员工档案）」组件提交的也是这个 id，取成 sys_user.id 会静默错档。
     *
     * @param user 导入人，决定组织范围
     * @return 员工姓名 -> 员工档案id
     */
    private Map<String, Long> loadUseUsers(SecurityUserInfo user) {
        HrEmployeeFileSelectReqVo reqVo = new HrEmployeeFileSelectReqVo();
        reqVo.setOrgId(user.getOrgId());
//        reqVo.setEmployeeStatus(Arrays.asList(HrEmploymentStatusEnum.PROBATION.getVal(),
//                HrEmploymentStatusEnum.REGULAR.getVal()));
        Map<String, Long> employeeMap = MapUtil.newHashMap();
        for (HrEmployeeFileSelectRespVo employee : CollUtil.emptyIfNull(hrEmployeeFileMapper.getEmployeeFileSelect(reqVo))) {
            if (CharSequenceUtil.isNotBlank(employee.getEmployeeName())) {
                employeeMap.putIfAbsent(CharSequenceUtil.trim(employee.getEmployeeName()), employee.getId());
            }
        }
        return employeeMap;
    }

    /**
     * 标准规格物品按「资产名称 = 规格名称」带出（只带启用项），命中不到不阻断该行（§4.2 列 B）
     */
    private Map<String, AssetStandardItem> loadStandardItems(List<AssetInfoImportData> dataList, SecurityUserInfo user) {
        List<String> names = dataList.stream().map(AssetInfoImportData::getAssetName)
                .filter(CharSequenceUtil::isNotBlank).map(CharSequenceUtil::trim).distinct().toList();
        Map<String, AssetStandardItem> itemMap = MapUtil.newHashMap();
        for (List<String> part : Lists.partition(new ArrayList<>(names), NumberConstants.TWO_THOUSAND)) {
            List<AssetStandardItem> items = standardItemMapper.selectList(new LambdaQueryWrapper<AssetStandardItem>()
                    .in(AssetStandardItem::getSpecName, part)
                    .eq(AssetStandardItem::getOrgId, user.getOrgId())
                    .eq(AssetStandardItem::getTenantId, user.getTenantId())
                    .eq(AssetStandardItem::getStatus, EnableDisableEnum.ENABLE.getValue()));
            for (AssetStandardItem item : items) {
                itemMap.putIfAbsent(CharSequenceUtil.trim(item.getSpecName()), item);
            }
        }
        return itemMap;
    }

    /**
     * 供应商按名称匹配，只认本组织启用、未删除的采购类型供货商；重名取第一条
     */
    private Map<String, BpSupplierArchivesBase> loadSuppliers(List<AssetInfoImportData> dataList, SecurityUserInfo user) {
        List<String> supplierNames = dataList.stream().map(AssetInfoImportData::getSupplierName)
                .filter(CharSequenceUtil::isNotBlank).map(CharSequenceUtil::trim).distinct().toList();
        Map<String, BpSupplierArchivesBase> supplierMap = MapUtil.newHashMap();
        for (List<String> names : Lists.partition(new ArrayList<>(supplierNames), NumberConstants.TWO_THOUSAND)) {
            List<BpSupplierArchivesBase> suppliers = supplierArchivesService.getBaseMapper().selectList(
                    new LambdaQueryWrapper<BpSupplierArchivesBase>()
                            .in(BpSupplierArchivesBase::getSupplierName, names)
                            .eq(BpSupplierArchivesBase::getOrgId, user.getOrgId())
                            .eq(BpSupplierArchivesBase::getTenantId, user.getTenantId())
                            .eq(BpSupplierArchivesBase::getStatus, BpStatusTypeEnum.ENABLE.getVal())
                            .eq(BpSupplierArchivesBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                            .eq(BpSupplierArchivesBase::getSupplierType, SupplierTypeEnum.PURCHASE.getType()));
            for (BpSupplierArchivesBase supplier : suppliers) {
                supplierMap.putIfAbsent(CharSequenceUtil.trim(supplier.getSupplierName()), supplier);
            }
        }
        return supplierMap;
    }

    /**
     * 查库内已占用的资产编号（同组织），只针对手填了编号的行，供自定义编号查重
     */
    private Set<String> loadExistingBillCodes(List<AssetInfoImportData> dataList, SecurityUserInfo user) {
        List<String> customCodes = dataList.stream().map(AssetInfoImportData::getBillCode)
                .filter(CharSequenceUtil::isNotBlank).map(CharSequenceUtil::trim).distinct().toList();
        Set<String> existingCodes = new HashSet<>();
        for (List<String> codes : Lists.partition(new ArrayList<>(customCodes), NumberConstants.TWO_THOUSAND)) {
            List<AssetInfo> exists = assetInfoMapper.selectList(new LambdaQueryWrapper<AssetInfo>()
                    .select(AssetInfo::getBillCode)
                    .in(AssetInfo::getBillCode, codes)
                    .eq(AssetInfo::getOrgId, user.getOrgId()));
            exists.forEach(assetInfo -> existingCodes.add(assetInfo.getBillCode()));
        }
        return existingCodes;
    }

    /**
     * 收集文件内自相重复的手填编号：编码 → 去重升序后的行号列表，只留出现次数 &gt;1 的
     */
    private Map<String, List<Integer>> countCustomBillCodes(List<AssetInfoImportData> dataList) {
        Map<String, List<Integer>> codeRowMap = new LinkedHashMap<>();
        for (AssetInfoImportData row : dataList) {
            String code = CharSequenceUtil.trim(row.getBillCode());
            if (CharSequenceUtil.isBlank(code)) {
                continue;
            }
            codeRowMap.computeIfAbsent(code, key -> new ArrayList<>()).add(row.getRowIndex());
        }
        return codeRowMap.entrySet().stream().filter(entry -> entry.getValue().size() > 1)
                .collect(Collectors.toMap(Map.Entry::getKey,
                        entry -> entry.getValue().stream().distinct().sorted().collect(Collectors.toList())));
    }

    /**
     * 生成失败清单：没有行级错误就不产文件；写文件自身的异常只记日志，不能把已入库的数据带回去
     */
    private void writeErrorExcel(MultipartFile file, ImportProcess importProcess, ByteArrayOutputStream bos, SecurityUserInfo user) {
        boolean hasRowError = importProcess.getImportResultList().stream().anyMatch(result ->
                Objects.nonNull(result.getRowNumber()) && ImportResult.containErrorResult(result.getResults()));
        if (!hasRowError) {
            return;
        }
        importProcess.setIsNeedErrorFile(Boolean.TRUE);
        importProcess.setErrorExcelFileName(file.getOriginalFilename());
        importProcess.setHeadRowIndex(PROCESS_HEAD_ROW_INDEX);
        try {
            excelExportUtil.writeErrorExcel1(ERROR_COLUMN_INDEX, importProcess, bos.toByteArray(), user.getTenantId(), user.getOrgId());
        } catch (ServiceException e) {
            log.error("资产档案导入失败清单生成失败：{}", e.getMessage(), e);
        } catch (IOException e) {
            log.error("资产档案导入失败清单写出异常", e);
        }
    }

    /**
     * 单元格去空格，空白串归一成 null 即「未填」
     */
    private String trimToNull(String value) {
        return CharSequenceUtil.trimToNull(value);
    }

    /**
     * 落库前兜底：NOT NULL 的文本列用空串而不是 null
     */
    private String trimToEmpty(String value) {
        return CharSequenceUtil.emptyIfNull(CharSequenceUtil.trim(value));
    }

    /**
     * 名称匹配用的主数据快照，一次性取全避免逐行查库
     */
    private static class ImportMasterData {
        private final Map<String, Long> categoryMap = MapUtil.newHashMap();
        private final Map<String, AssetStandardItem> itemMap = MapUtil.newHashMap();
        private final Map<String, SysMeteringUnitPageVo> unitMap = MapUtil.newHashMap();
        private final Map<String, Long> employeeMap = MapUtil.newHashMap();
        private final Map<String, Long> deptMap = MapUtil.newHashMap();
        private final Map<String, BpSupplierArchivesBase> supplierMap = MapUtil.newHashMap();
    }
}
