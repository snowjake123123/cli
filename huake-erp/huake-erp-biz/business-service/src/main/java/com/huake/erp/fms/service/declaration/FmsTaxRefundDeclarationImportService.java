package com.huake.erp.fms.service.declaration;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.util.ValidatorUtil;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.ByteArrayMultipartFile;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.fms.dao.FmsTaxRefundDeclarationBatchMapper;
import com.huake.erp.fms.dao.FmsTaxRefundDeclarationItemMapper;
import com.huake.erp.fms.declaration.entity.FmsTaxRefundDeclarationBatch;
import com.huake.erp.fms.declaration.entity.FmsTaxRefundDeclarationItem;
import com.huake.erp.fms.declaration.vo.req.TaxRefundDeclarationImportExcelVo;
import com.huake.erp.fms.service.filing.FmsTaxRefundFilingMaterialTriggerService;
import com.huake.erp.fms.service.filing.FmsTaxRefundFilingService;
import com.huake.erp.fms.workbench.enums.TaxRefundOperationTypeEnum;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.model.system.vo.req.SysFileVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.util.ImportProcessExcelWriteUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 退税申报单 Excel 导入服务，参考询价单导入流程：异步任务 + 进度回写 + 整批事务。
 * <p>同一文件允许多个申报批次，按（申报年月+申报批次）分组分别处理；
 * 同一批次号重复导入时，按"批次+出口货物报关单号"匹配：
 * 匹配到则覆盖该明细其余信息，新增报关单号插入，文件中已不存在的存量行物理删除；
 * 导入成功后按出口货物报关单号（剔除末3位项号）联动电子报关单，
 * 回填申报批次号、申报年月并按报关单号和商品代码前8位重算申报状态。
 * 同一文件内出现相同的"出口货物报关单号+商品项号"时，出口数量、退税额与美元离岸价累加合并为一行；
 * 同一报关单号跨多个申报批次申报时，申报数量按全部批次累加判定状态，
 * 全部批次记入关联表，主表单值列取批次号最小的主批次，与文件行顺序无关。</p>
 *
 * @author sunxk
 * @since 2026-09-11
 */
@Slf4j
@Service
public class FmsTaxRefundDeclarationImportService {

    private static final String[] DATE_FORMAT_PATTERNS = {"yyyy-MM-dd", "yyyy/MM/dd"};
    private static final String CURRENCY_CNY = "CNY";
    private static final int MAX_IMPORT_ROWS = 1000;
    /**
     * 导入文件大小上限5MB
     */
    private static final long MAX_FILE_BYTES = 5L * 1024 * 1024;
    /**
     * 覆盖提示中报关单号预览数量上限
     */
    private static final int PREVIEW_LIMIT = 10;
    /**
     * 到账状态判定容差：实际到账总额与预计退税总额相差不超过0.01视为全部到账
     */
    private static final BigDecimal ARRIVAL_TOLERANCE = new BigDecimal("0.01");
    /**
     * 批量插入分片大小
     */
    private static final int INSERT_BATCH_SIZE = 500;
    /**
     * 官方申报表中出口货物报关单号末尾3位为商品项号，移除后即为报关单号
     */
    private static final int ITEM_NO_SUFFIX_LENGTH = 3;
    /**
     * 暂不办理
     */
    private static final String SUSPEND_YES = "是";

    @Resource
    private ImportProgressService importProgressService;
    @Resource
    private ImportMessageConverter importMessageConverter;
    @Resource
    @Qualifier("virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private DataSourceTransactionManager transactionManager;
    @Resource
    private com.huake.erp.fms.service.workbench.FmsTaxRefundOperationLogService operationLogService;
    @Resource
    private DefaultTransactionDefinition transactionDefinition;
    @Resource
    private ImportProcessExcelWriteUtil excelExportUtil;
    @Resource
    private FmsTaxRefundDeclarationBatchMapper batchMapper;
    @Resource
    private FmsTaxRefundDeclarationItemMapper itemMapper;
    @Resource
    private FmsTaxRefundDeclarationRecalcService declarationRecalcService;
    @Resource
    private FmsTaxRefundFilingService filingService;
    @Resource
    private FmsTaxRefundFilingMaterialTriggerService filingMaterialTriggerService;
    @Resource
    private IFileService fileService;
    @Resource
    private SysFileRelatedService fileRelatedService;

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<ImportProcess> importList(MultipartFile file) throws IOException {
        SecurityUserInfo user = SecurityUtil.getUser();
        BaseResult<Object> check = basicValidate(file);
        if (!check.isSuccess()) {
            return BaseResult.ofFail(check.getCode(), check.getMsg());
        }
        ImportProcess importProcess = importProgressService.start();
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(TaxRefundDeclarationImportExcelVo.class);
        importVo.setHeadRowIndex(1);
        importVo.setDataRowIndex(1);
        String sourceFileName = file.getOriginalFilename();
        importVo.setFileName(sourceFileName);
        byte[] sourceFileBytes = file.getBytes();
        List<TaxRefundDeclarationImportExcelVo> dataList = ExcelImportUtil.read(new ByteArrayInputStream(sourceFileBytes), importVo);
        importProcess.setProcessWithResult(10, new ArrayList<>());
        importProgressService.setProgress(importProcess);
        // 加锁，避免同组织并发导入同一批次
        String processKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(), "taxRefundDeclaration", user.getOrgId());
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        Locale locale = UserLocaleContextHolder.getLocale();
        Map<String, String> importMessageMap = importMessageConverter.getMessage();
        String sourceFileHash = DigestUtil.md5Hex(sourceFileBytes);
        if (Boolean.TRUE.equals(tryLock)) {
            threadPoolTaskExecutor.execute(() -> {
                TransactionStatus status = transactionManager.getTransaction(transactionDefinition);
                try {
                    HuakeSecurityContextHolder.setContext(user);
                    UserLocaleContextHolder.setLocale(locale);
                    MultipartFile sourceFile = new ByteArrayMultipartFile(sourceFileBytes, sourceFileName);
                    doImport(dataList, sourceFile, sourceFileHash, importProcess, user, importMessageMap);
                    importProcess.setImportStatus(true);
                    // 操作记录埋点（R-27 类型 3：退税申报单文件导入，单文件导入数量=1）
                    operationLogService.record(TaxRefundOperationTypeEnum.DECLARATION_FILE_IMPORT, 1);
                    importProcess.setProgress(100.0);
                    importProgressService.setProgress(importProcess);
                    transactionManager.commit(status);
                } catch (Exception e) {
                    log.error("退税申报单导入异常，taskId={}", importProcess.getTaskId(), e);
                    transactionManager.rollback(status);
                    if (importProcess.getImportResultList().stream().anyMatch(r -> Objects.nonNull(r.getRowNumber())
                            && ImportResult.containErrorResult(r.getResults()))) {
                        importProcess.setIsNeedErrorFile(Boolean.TRUE);
                        importProcess.setErrorExcelFileName(sourceFileName);
                        importProcess.setHeadRowIndex(1);
                        importProgressService.setProgress(importProcess);
                        try {
                            excelExportUtil.writeErrorExcel1(13, importProcess, sourceFileBytes, user.getTenantId(), user.getOrgId());
                            importProcess.setProgress(75.0);
                            importProgressService.setProgress(importProcess);
                        } catch (IOException ex) {
                            log.error("导出错误文件失败", ex);
                        }
                    }
                } finally {
                    RedisUtil.unlock(processKey, 1);
                    HuakeSecurityContextHolder.clearContext();
                    UserLocaleContextHolder.clear();
                    importProgressService.endProgress(importProcess);
                }
            });
        } else {
            // 没有拿到锁就返回
            return BaseResult.ofFail(CommonErrorCode.IMPORT_UN_FINISHED);
        }
        return BaseResult.ofSuccess(importProcess);
    }

    private void doImport(List<TaxRefundDeclarationImportExcelVo> dataList, MultipartFile file, String sourceFileHash,
                          ImportProcess importProcess, SecurityUserInfo user, Map<String, String> importMessageMap) {
        List<ImportValidatorResult> irList = new ArrayList<>();
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.DETECTING_MSG), dataList.size()));
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.ANALYZING)));
        importProcess.setProcessWithResult(20, irList);
        importProgressService.setProgress(importProcess);

        // 1. 逐行校验并构建明细
        DeclarationImportData data = checkAndBuildData(dataList, irList, importMessageMap, user, importProcess);
        importProcess.setProcessWithResult(50, irList);
        importProgressService.setProgress(importProcess);
        if (ImportValidatorResult.containErrorResult(irList)) {
            long errorRowCount = irList.stream().filter(r -> Objects.nonNull(r.getRowNumber())
                    && ImportResult.containErrorResult(r.getResults())).count();
            irList.add(ImportValidatorResult.error(importMessageMap.get(ImportConstants.IMPORT_DATA_FAILED), errorRowCount));
            importProcess.setImportResultList(irList);
            throw new ServiceException(CustomerErrorCode.E26711);
        }

        // 2. 保存本次导入的原始文件，随后由各申报批次引用同一份文件。
        Long sourceFileId;
        try {
            sourceFileId = uploadSourceFile(file, sourceFileHash, user);
        } catch (RuntimeException e) {
            irList.add(ImportValidatorResult.error(FileErrorCode.FILE_UPLOAD_FAILED.getMessage()));
            importProcess.setImportResultList(irList);
            throw e;
        }
        saveBatchesAndItems(data, file, sourceFileHash, sourceFileId, importProcess, user);
        importProcess.setProcessWithResult(80, irList);
        importProgressService.setProgress(importProcess);

        // 3. 与删除申报批次共用回写规则，按报关单号和商品代码前8位重算申报状态
        declarationRecalcService.recalcBySysCustomsNos(user.getOrgId(), user, data.getAffectedSysCustomsNos());

        // 3.1 备案库首次登记（同事务）
        filingService.registerFromTaxRefundDeclaration(data.getAffectedSysCustomsNos(), user.getOrgId());
        filingMaterialTriggerService.syncOnRefundDeclarationCovered(data.getCoveredSysCustomsNos(), user.getOrgId());

        // 4. 覆盖内容提示，随导入结果返回前端展示
        for (BatchGroup group : data.getBatchGroups().values()) {
            if (group.isBatchCovered()) {
                irList.add(ImportValidatorResult.warn(importMessageMap.get(ImportConstants.TAX_REFUND_IMPORT_BATCH_COVERED),
                        group.getBatchNo()));
            }
            if (CollUtil.isNotEmpty(group.getFileDuplicateNos())) {
                irList.add(ImportValidatorResult.warn(importMessageMap.get(ImportConstants.TAX_REFUND_IMPORT_FILE_DUPLICATE),
                        group.getFileDuplicateNos().size(), joinPreview(group.getFileDuplicateNos())));
            }
            if (CollUtil.isNotEmpty(group.getCoveredNos())) {
                irList.add(ImportValidatorResult.warn(importMessageMap.get(ImportConstants.TAX_REFUND_IMPORT_ITEM_COVERED),
                        group.getCoveredNos().size(), joinPreview(group.getCoveredNos())));
            }
            if (CollUtil.isNotEmpty(group.getDeletedNos())) {
                irList.add(ImportValidatorResult.warn(importMessageMap.get(ImportConstants.TAX_REFUND_IMPORT_ITEM_DELETED),
                        group.getDeletedNos().size(), joinPreview(group.getDeletedNos())));
            }
        }

        int totalRowCount = data.getBatchGroups().values().stream()
                .mapToInt(group -> group.getRows().size()).sum();
        irList.add(ImportValidatorResult.success(importMessageMap.get(ImportConstants.TAX_REFUND_IMPORT_SUMMARY),
                totalRowCount, data.getInsertCount(), data.getUpdateCount(), data.getSuspendCount()));
        importProcess.setImportResultList(irList);
    }

    private DeclarationImportData checkAndBuildData(List<TaxRefundDeclarationImportExcelVo> dataList,
                                                    List<ImportValidatorResult> irList,
                                                    Map<String, String> importMessageMap,
                                                    SecurityUserInfo user,
                                                    ImportProcess importProcess) {
        if (CollUtil.isEmpty(dataList)) {
            ImportValidatorResult result = ImportValidatorResult.error(importMessageMap.get(ImportConstants.IMPORT_FAILED_NO_DATA));
            irList.add(result);
            importProcess.setImportResultList(irList);
            throw new ServiceException(CustomerErrorCode.E26711);
        }
        if (dataList.size() > MAX_IMPORT_ROWS) {
            ImportValidatorResult result = ImportValidatorResult.error(importMessageMap.get(ImportConstants.IMPORT_DATA_SIZE_EXCEEDED_1000));
            irList.add(result);
            importProcess.setImportResultList(irList);
            throw new ServiceException(CustomerErrorCode.E26711);
        }
        Long orgId = user.getOrgId();
        DeclarationImportData data = new DeclarationImportData();

        for (TaxRefundDeclarationImportExcelVo vo : dataList) {
            Integer rowIndex = vo.getRowIndex();
            List<ImportResult> results = new LinkedList<>();
            // 1. 基础 Bean Validation 校验（必填、正则、长度）
            List<ImportResult> validate = ValidatorUtil.validate(vo);
            if (CollUtil.isNotEmpty(validate)) {
                results.addAll(validate);
            }
            String yearMonth = CharSequenceUtil.trimToEmpty(vo.getYearMonth());
            String batchSeq = CharSequenceUtil.trimToEmpty(vo.getBatchSeq());
            String fullCustomsNo = CharSequenceUtil.trimToEmpty(vo.getCustomsNo());
            String sysCustomsNo = null;
            Date exportDate = null;
            BigDecimal refundAmount = null;
            BigDecimal exportQuantity = null;
            BigDecimal usdFobAmount = null;
            Integer suspendFlag = null;
            BatchGroup group = null;
            if (!ImportResult.containErrorResult(results)) {
                // 2. 按（申报年月+申报批次）分组，同一文件允许多个申报批次
                String batchSeqPadded = StrUtil.padPre(batchSeq, 3, '0');
                group = data.getBatchGroups().computeIfAbsent(yearMonth + batchSeqPadded, key -> {
                    BatchGroup batchGroup = new BatchGroup();
                    batchGroup.setTaxPeriod(yearMonth.substring(0, 4) + "-" + yearMonth.substring(4));
                    batchGroup.setBatchSeq(batchSeqPadded);
                    batchGroup.setBatchNo(yearMonth + batchSeqPadded);
                    return batchGroup;
                });
            }
            if (!ImportResult.containErrorResult(results)) {
                // 3. 报关单号拆分：移除末尾3位商品项号即为报关单号；系统内是否存在不做拦截，仅用于后续关联
                sysCustomsNo = splitSysCustomsNo(fullCustomsNo);
            }
            if (!ImportResult.containErrorResult(results)) {
                // 4. 数字字段：大于0且小数位受限
                refundAmount = processPositiveAmount(vo.getRefundAmount(), 2,
                        ImportConstants.TAX_REFUND_IMPORT_AMOUNT_ERROR, results, importMessageMap);
                exportQuantity = processPositiveAmount(vo.getExportQuantity(), 4,
                        ImportConstants.TAX_REFUND_IMPORT_QUANTITY_ERROR, results, importMessageMap);
                usdFobAmount = processPositiveAmount(vo.getUsdFobAmount(), 2,
                        ImportConstants.TAX_REFUND_IMPORT_FOB_ERROR, results, importMessageMap);
            }
            if (!ImportResult.containErrorResult(results)) {
                // 5. 出口日期，非法格式阻断；晚于当前日期仅软警告
                exportDate = processExportDate(vo.getExportDate(), results, importMessageMap);
            }
            if (!ImportResult.containErrorResult(results)) {
                // 6. 是否暂不办理
                suspendFlag = processSuspendFlag(vo.getSuspendFlag(), results, importMessageMap);
            }
            if (ImportResult.containErrorResult(results)) {
                ImportValidatorResult rowResult = new ImportValidatorResult();
                rowResult.setRowNumber(rowIndex);
                rowResult.setResults(results);
                irList.add(rowResult);
                continue;
            }
            if (CollUtil.isNotEmpty(results)) {
                // 仅软警告的行继续导入，警告随结果列表返回
                ImportValidatorResult rowResult = new ImportValidatorResult();
                rowResult.setRowNumber(rowIndex);
                rowResult.setResults(results);
                irList.add(rowResult);
            }
            // 同文件内相同"出口货物报关单号+商品项号"：数字类字段累加合并为一行，其余字段取最后一行
            FmsTaxRefundDeclarationItem item = group.getRows().get(fullCustomsNo);
            boolean duplicated = item != null;
            if (!duplicated) {
                item = new FmsTaxRefundDeclarationItem();
                group.getRows().put(fullCustomsNo, item);
            } else if (!group.getFileDuplicateNos().contains(fullCustomsNo)) {
                // 去重登记，避免同一报关单号出现 3 行以上时重复计数与重复预览
                group.getFileDuplicateNos().add(fullCustomsNo);
            }
            item.setOrgId(orgId);
            item.setCustomsNo(fullCustomsNo);
            item.setSysCustomsNo(sysCustomsNo);
            // 非数字字段沿用覆盖语义，取最后一行
            item.setExportInvoiceNo(trimToNull(vo.getExportInvoiceNo()));
            item.setAgencyExportCertNo(trimToNull(vo.getAgencyExportCertNo()));
            item.setExportDate(exportDate);
            item.setHsCode(vo.getHsCode().trim());
            item.setProductName(vo.getProductName().trim());
            item.setUnit(vo.getUnit().trim());
            item.setSuspendFlag(suspendFlag);
            // 数字字段累加合并：出口数量、美元离岸价、退税额
            item.setExportQuantity(duplicated ? sumAmount(item.getExportQuantity(), exportQuantity) : exportQuantity);
            item.setUsdFobAmount(duplicated ? sumAmount(item.getUsdFobAmount(), usdFobAmount) : usdFobAmount);
            item.setEstimatedRefundAmount(duplicated
                    ? sumAmount(item.getEstimatedRefundAmount(), refundAmount) : refundAmount);
        }
        return data;
    }

    private Long uploadSourceFile(MultipartFile file, String sourceFileHash, SecurityUserInfo user) {
        List<SysFileVo> uploaded = fileService.batchUploadFile(new MultipartFile[]{file},
                FileObjTypeEnum.TAX_REFUND_DECLARATION_IMPORT_FILE.getObjType(), null, false,
                user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName());
        if (CollUtil.isEmpty(uploaded)) {
            throw new ServiceException(FileErrorCode.FILE_UPLOAD_FAILED);
        }
        return uploaded.stream()
                .filter(item -> item != null && item.getFileId() != null && sourceFileHash.equals(item.getMd5Code())
                        && StrUtil.isNotBlank(item.getFileStoragePath()))
                .map(SysFileVo::getFileId)
                .findFirst()
                .orElseThrow(() -> new ServiceException(FileErrorCode.FILE_UPLOAD_FAILED));
    }

    private void saveBatchesAndItems(DeclarationImportData data, MultipartFile file, String sourceFileHash,
                                     Long sourceFileId, ImportProcess importProcess, SecurityUserInfo user) {
        Long orgId = user.getOrgId();
        List<Long> coveredBatchIds = new ArrayList<>();
        List<SysFileRelated> sourceFileRelations = new ArrayList<>();
        for (BatchGroup group : data.getBatchGroups().values()) {
            FmsTaxRefundDeclarationBatch batch = batchMapper.selectByPeriodAndSeq(orgId, group.getTaxPeriod(), group.getBatchSeq());
            List<FmsTaxRefundDeclarationItem> rows = new ArrayList<>(group.getRows().values());
            BigDecimal estimatedTotal = rows.stream()
                    .filter(row -> !Objects.equals(row.getSuspendFlag(), 1))
                    .map(FmsTaxRefundDeclarationItem::getEstimatedRefundAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            data.setSuspendCount(data.getSuspendCount() + (int) rows.stream()
                    .filter(row -> Objects.equals(row.getSuspendFlag(), 1)).count());
            if (batch == null) {
                batch = new FmsTaxRefundDeclarationBatch();
                batch.setOrgId(orgId);
                batch.setBatchNo(group.getBatchNo());
                batch.setTaxPeriod(group.getTaxPeriod());
                batch.setBatchSeq(group.getBatchSeq());
                batch.setCurrency(CURRENCY_CNY);
                batch.setActualReceivedAmount(BigDecimal.ZERO);
                batch.setArrivalStatus(0);
            } else {
                // 覆盖导入：以最新一次导入为准刷新批次申报信息
                group.setBatchCovered(true);
                coveredBatchIds.add(batch.getId());
                batch.setVersion(batch.getVersion() == null ? 1 : batch.getVersion() + 1);
                // 预计退税总额变化后，按最新实际到账总额重判到账状态（容差0.01）
                batch.setArrivalStatus(calcArrivalStatus(batch.getActualReceivedAmount(), estimatedTotal));
            }
            batch.setDeclarationName(user.getRealName());
            batch.setDeclarationDate(new Date());
            batch.setEstimatedRefundAmount(estimatedTotal);
            batch.setSourceFileId(sourceFileId);
            batch.setSourceFileName(file.getOriginalFilename());
            batch.setSourceFileHash(sourceFileHash);
            batch.setImportBatchNo(String.valueOf(importProcess.getTaskId()));
            if (batch.getId() == null) {
                batchMapper.insert(batch);
            } else if (batchMapper.updateById(batch) != 1) {
                throw new ServiceException(FmsErrorCode.E74200);
            }
            SysFileRelated sourceFileRelation = new SysFileRelated();
            sourceFileRelation.setObjType(FileObjTypeEnum.TAX_REFUND_DECLARATION_IMPORT_FILE.getObjType());
            sourceFileRelation.setObjId(batch.getId());
            sourceFileRelation.setFileId(sourceFileId);
            sourceFileRelation.setFileName(file.getOriginalFilename());
            sourceFileRelation.setObjFileName(file.getOriginalFilename());
            sourceFileRelation.setFileBytes(file.getSize());
            sourceFileRelation.setTenantId(user.getTenantId());
            sourceFileRelation.setOrgId(orgId);
            sourceFileRelation.setCreateBy(user.getUserId());
            sourceFileRelation.setCreateTime(batch.getDeclarationDate());
            sourceFileRelations.add(sourceFileRelation);

            // 明细按"批次+出口货物报关单号"覆盖导入，采用整批替换：先组装全部行，再按批次单删 + 分片多值批量插入
            List<FmsTaxRefundDeclarationItem> existItems = itemMapper.selectByBatchId(orgId, batch.getId());
            Set<String> validKeys = rows.stream()
                    .map(FmsTaxRefundDeclarationItem::getCustomsNo)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            Set<String> existCustomsNos = existItems.stream()
                    .map(FmsTaxRefundDeclarationItem::getCustomsNo)
                    .collect(Collectors.toSet());
            Date now = new Date();
            int lineNo = 1;
            for (FmsTaxRefundDeclarationItem row : rows) {
                row.setId(IdWorker.getId());
                row.setTenantId(user.getTenantId());
                row.setBatchId(batch.getId());
                row.setLineNo(lineNo++);
                row.setCreateBy(user.getUserId());
                row.setCreateTime(now);
                row.setUpdateBy(user.getUserId());
                row.setUpdateTime(now);
                if (existCustomsNos.contains(row.getCustomsNo())) {
                    // 该行覆盖了库中已有明细
                    group.getCoveredNos().add(row.getCustomsNo());
                    data.setUpdateCount(data.getUpdateCount() + 1);
                } else {
                    data.setInsertCount(data.getInsertCount() + 1);
                }
                collectAffectedCustomsNo(data, row.getSysCustomsNo(), group.isBatchCovered());
            }
            for (FmsTaxRefundDeclarationItem exist : existItems) {
                if (!validKeys.contains(exist.getCustomsNo())) {
                    group.getDeletedNos().add(exist.getCustomsNo());
                }
                collectAffectedCustomsNo(data, exist.getSysCustomsNo(), group.isBatchCovered());
            }
            itemMapper.deleteByBatchId(orgId, batch.getId());
            for (int start = 0; start < rows.size(); start += INSERT_BATCH_SIZE) {
                itemMapper.insertBatch(rows.subList(start, Math.min(start + INSERT_BATCH_SIZE, rows.size())));
            }
        }
        fileRelatedService.deleteFileRelatedByObjIdsAndObjType(
                coveredBatchIds, FileObjTypeEnum.TAX_REFUND_DECLARATION_IMPORT_FILE.getObjType());
        fileRelatedService.saveFileRelated(sourceFileRelations);
    }

    private BaseResult<Object> basicValidate(MultipartFile file) {
        String fileName = file.getOriginalFilename();
        if (file.isEmpty() || file.getSize() == 0 || CharSequenceUtil.isBlank(fileName)) {
            return BaseResult.ofFail(CommonErrorCode.IMPORT_READ_ERROR);
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            return BaseResult.ofFail(FmsErrorCode.E74201);
        }
        String lowerName = fileName.toLowerCase();
        if (!lowerName.endsWith(".xls") && !lowerName.endsWith(".xlsx")) {
            return BaseResult.ofFail(CommonErrorCode.IMPORT_SUFFIX_ERROR);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 出口货物报关单号拆分：移除末尾3位商品项号即为报关单号
     */
    private String splitSysCustomsNo(String fullCustomsNo) {
        String value = CharSequenceUtil.trimToEmpty(fullCustomsNo);
        if (value.length() > ITEM_NO_SUFFIX_LENGTH) {
            return value.substring(0, value.length() - ITEM_NO_SUFFIX_LENGTH);
        }
        return value;
    }

    private BigDecimal processPositiveAmount(String value, int maxScale, String errorKey,
                                             List<ImportResult> results, Map<String, String> importMessageMap) {
        try {
            BigDecimal amount = new BigDecimal(CharSequenceUtil.trimToEmpty(value).replace(",", ""));
            if (amount.compareTo(BigDecimal.ZERO) <= 0 || amount.stripTrailingZeros().scale() > maxScale) {
                results.add(ImportResult.error(importMessageMap.get(errorKey)));
                return null;
            }
            return amount;
        } catch (NumberFormatException e) {
            results.add(ImportResult.error(importMessageMap.get(errorKey)));
            return null;
        }
    }

    private Date processExportDate(String value, List<ImportResult> results, Map<String, String> importMessageMap) {
        String text = CharSequenceUtil.trimToEmpty(value);
        Date date = null;
        for (String pattern : DATE_FORMAT_PATTERNS) {
            SimpleDateFormat formatter = new SimpleDateFormat(pattern);
            formatter.setLenient(false);
            ParsePosition position = new ParsePosition(0);
            Date candidate = formatter.parse(text, position);
            // ParsePosition.parse 允许只解析前缀，必须确保整段内容都是日期。
            if (candidate != null && position.getIndex() == text.length()) {
                date = candidate;
                break;
            }
        }
        if (date == null) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.TAX_REFUND_IMPORT_DATE_ERROR)));
            return null;
        }
        if (date.after(new Date())) {
            // 出口日期晚于当前日期仅软警告，不阻断
            results.add(ImportResult.warn(importMessageMap.get(ImportConstants.TAX_REFUND_IMPORT_DATE_FUTURE_WARN)));
        }
        return date;
    }

    private Integer processSuspendFlag(String value, List<ImportResult> results, Map<String, String> importMessageMap) {
        String flag = CharSequenceUtil.trimToEmpty(value);
        if (flag.isEmpty()) {
            return 0;
        }
        if (SUSPEND_YES.equals(flag)) {
            return 1;
        }
        if ("否".equals(flag)) {
            return 0;
        }
        results.add(ImportResult.error(importMessageMap.get(ImportConstants.TAX_REFUND_IMPORT_SUSPEND_ERROR)));
        return null;
    }

    private String trimToNull(String value) {
        String trimmed = CharSequenceUtil.trimToEmpty(value);
        return trimmed.isEmpty() ? null : trimmed;
    }

    /**
     * 到账状态判定，容差0.01：实际到账总额为0为未到账，
     * 与预计退税总额相差不超过0.01（含实际超出预计）为全部到账，其余为部分到账
     */
    private Integer calcArrivalStatus(BigDecimal actual, BigDecimal estimated) {
        if (actual == null || actual.compareTo(BigDecimal.ZERO) == 0) {
            return 0;
        }
        if (estimated != null && actual.compareTo(estimated.subtract(ARRIVAL_TOLERANCE)) >= 0) {
            return 2;
        }
        return 1;
    }

    /**
     * 拼接提示预览，超过10个截断
     */
    private String joinPreview(List<String> nos) {
        if (nos.size() <= PREVIEW_LIMIT) {
            return String.join("、", nos);
        }
        return String.join("、", nos.subList(0, PREVIEW_LIMIT)) + "…";
    }

    /**
     * 登记受本次导入影响的电子报关单号（去除项号）。
     * 只承载"需要重算申报状态"的报关单号集合，不承载批次归属：
     * 批次归属统一从库中申报明细关联申报批次读取，避免同一报关单号被后写批次覆盖。
     */
    private void collectAffectedCustomsNo(DeclarationImportData data, String sysCustomsNo, boolean batchCovered) {
        if (CharSequenceUtil.isNotBlank(sysCustomsNo)) {
            data.getAffectedSysCustomsNos().add(sysCustomsNo);
            if (batchCovered) {
                data.getCoveredSysCustomsNos().add(sysCustomsNo);
            }
        }
    }

    /**
     * 文件内重复行的数字字段累加合并；成功分支入参均已通过大于0校验，空值仅作防御
     */
    private BigDecimal sumAmount(BigDecimal left, BigDecimal right) {
        return (left == null ? BigDecimal.ZERO : left).add(right == null ? BigDecimal.ZERO : right);
    }

    /**
     * 单次导入的中间数据：批次分组、受影响的电子报关单号与统计数
     */
    @Data
    private static class DeclarationImportData {
        /**
         * 按（申报年月+申报批次序号）分组的批次数据，同一文件允许多个申报批次
         */
        private Map<String, BatchGroup> batchGroups = new LinkedHashMap<>();
        /**
         * 受本次导入影响的电子报关单号（去除项号）集合：本次文件明细行 ∪ 被整批替换批次的存量明细行
         */
        private Set<String> affectedSysCustomsNos = new LinkedHashSet<>();
        /** 覆盖批次前后涉及的报关单号，用于同步退税申报表。 */
        private Set<String> coveredSysCustomsNos = new LinkedHashSet<>();
        private int insertCount;
        private int updateCount;
        private int suspendCount;
    }

    /**
     * 单个申报批次的导入数据：批次头信息与有效明细行
     */
    @Data
    private static class BatchGroup {
        /**
         * 申报年月，格式yyyy-MM
         */
        private String taxPeriod;
        /**
         * 申报批次序号，补齐3位
         */
        private String batchSeq;
        /**
         * 申报批次号，申报年月yyyyMM+3位批次序号
         */
        private String batchNo;
        /**
         * 有效明细行，key为完整出口货物报关单号；
         * 同文件重复的"报关单号+项号"按数字字段累加合并为一行，其余字段取最后一行
         */
        private Map<String, FmsTaxRefundDeclarationItem> rows = new LinkedHashMap<>();
        /**
         * 批次已存在，本次为覆盖导入
         */
        private boolean batchCovered;
        /**
         * 文件内重复报关单号，数字字段已累加合并为一行
         */
        private List<String> fileDuplicateNos = new ArrayList<>();
        /**
         * 覆盖的存量明细报关单号
         */
        private List<String> coveredNos = new ArrayList<>();
        /**
         * 因本次导入被移除的过期明细报关单号
         */
        private List<String> deletedNos = new ArrayList<>();
    }
}
