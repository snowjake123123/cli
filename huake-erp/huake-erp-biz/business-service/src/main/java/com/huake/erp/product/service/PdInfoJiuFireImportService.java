package com.huake.erp.product.service;

import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.huake.erp.business.service.imports.BizImportBatchService;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.product.service.imports.PdImportCellImages;
import com.huake.erp.product.service.imports.PdImportColumn;
import com.huake.erp.product.service.imports.PdImportImageStore;
import com.huake.erp.product.service.imports.PdImportIssues;
import com.huake.erp.product.service.imports.PdImportMerger;
import com.huake.erp.product.service.imports.PdImportProduct;
import com.huake.erp.product.service.imports.PdImportReadListener;
import com.huake.erp.product.service.imports.PdImportResolver;
import com.huake.erp.product.service.imports.PdImportRow;
import com.huake.erp.product.service.imports.PdImportRowRules;
import com.huake.erp.product.service.imports.PdImportWriter;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.util.ImportProcessExcelWriteUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 期初数据：产品档案导入（DES-0005）。
 * <p>
 * 流程：加锁（导入锁 + 组织产品修改锁）→ 按表头读表 → 拆旧「|」写法、校验单元格、解析供货商 → 同一产品多行合并 →
 * 识别已有产品、校验条码 → 有错误整批不导并生成错误文件 → 存图片（事务外）→ 一个事务写库 → 释放锁。
 * 已有产品按字段更新（填了的覆盖、空着的不动、备注追加），不删除任何已有数据；期初批次只记本次新建的产品。
 * </p>
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Slf4j
@Service
public class PdInfoJiuFireImportService {

    private static final String SUFFIX_XLSX = ".xlsx";
    private static final String SUFFIX_XLS = ".xls";
    private static final String PRODUCT_PAGE_CACHE = "product:productPage";

    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private PlatformTransactionManager transactionManager;
    @Resource
    private ImportProgressService importProgressService;
    @Resource
    private ImportMessageConverter importMessageConverter;
    @Resource
    private ImportProcessExcelWriteUtil excelExportUtil;
    @Resource
    private PdInfoPrintService pdInfoPrintService;
    @Resource
    private BizImportBatchService bizImportBatchService;
    @Resource
    private PdImportResolver pdImportResolver;
    @Resource
    private PdImportImageStore pdImportImageStore;
    @Resource
    private PdImportWriter pdImportWriter;
    @Resource
    private CacheManager cacheManager;

    /**
     * 久火产品信息导入：提交后台任务，返回进度
     *
     * @param file 导入文件
     * @return 进度
     * @throws IOException 保存上传文件失败
     */
    public BaseResult<Object> baseProductExcelImport(MultipartFile file) throws IOException {
        String fileName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String lowerName = fileName.toLowerCase(Locale.ROOT);
        if (!lowerName.endsWith(SUFFIX_XLSX) && !lowerName.endsWith(SUFFIX_XLS)) {
            return BaseResult.ofFail(CommonErrorCode.IMPORT_SUFFIX_ERROR);
        }
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        String importLock = importLockKey(user);
        if (!Boolean.TRUE.equals(RedisUtil.tryLock(importLock, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS))) {
            return BaseResult.ofFail(CommonErrorCode.IMPORT_UN_FINISHED);
        }
        Path upload = null;
        boolean modifyLocked = false;
        boolean submitted = false;
        try {
            // 导入会改已有产品，与「批量修改产品」同一把组织锁：期间页面编辑、上下架、批量修改都会提示稍后重试
            pdInfoPrintService.productModifyLock(List.of(user.getOrgId()), RedisLockKeyEnum.SYNC_BATCH_MODIFY_LOCK.getLeaseTime());
            modifyLocked = true;
            upload = Files.createTempFile("pd-import-", lowerName.endsWith(SUFFIX_XLSX) ? SUFFIX_XLSX : SUFFIX_XLS);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, upload, StandardCopyOption.REPLACE_EXISTING);
            }
            ImportProcess importProcess = importProgressService.start();
            Locale locale = UserLocaleContextHolder.getLocale();
            Path task = upload;
            threadPoolTaskExecutor.execute(() -> run(task, fileName, importProcess, user, locale));
            submitted = true;
            return BaseResult.ofSuccess(importProcess);
        } finally {
            if (!submitted) {
                releaseLocks(importLock, user, modifyLocked);
                if (upload != null) {
                    Files.deleteIfExists(upload);
                }
            }
        }
    }

    private void run(Path upload, String fileName, ImportProcess importProcess, SecurityUserInfo user, Locale locale) {
        List<ImportValidatorResult> irList = new ArrayList<>();
        String importLock = importLockKey(user);
        try {
            HuakeSecurityContextHolder.setContext(user);
            UserLocaleContextHolder.setLocale(locale);
            PdImportIssues issues = new PdImportIssues(importMessageConverter.getMessage());
            doImport(upload, fileName, importProcess, irList, issues, user);
        } catch (ServiceException e) {
            log.warn("期初数据-产品档案导入失败：{}", e.getMessage(), e);
            irList.add(ImportValidatorResult.error(importMessageConverter.convertMessage(e.getResultCode(), locale)));
            importProcess.setImportResultList(irList);
        } catch (Exception e) {
            log.error("期初数据-产品档案导入异常", e);
            irList.add(ImportValidatorResult.error(importMessageConverter.convertMessage(CommonErrorCode.IMPORT_FAILED, locale)));
            importProcess.setImportResultList(irList);
        } finally {
            releaseLocks(importLock, user, true);
            try {
                Files.deleteIfExists(upload);
            } catch (IOException e) {
                log.warn("删除导入临时文件失败：{}", upload, e);
            }
            HuakeSecurityContextHolder.clearContext();
            UserLocaleContextHolder.clear();
            importProgressService.endProgress(importProcess);
        }
    }

    private void doImport(Path upload, String fileName, ImportProcess importProcess, List<ImportValidatorResult> irList,
                          PdImportIssues issues, SecurityUserInfo user) throws IOException {
        PdImportReadListener sheet = read(upload);
        if (!sheet.missingRequiredHeaders().isEmpty()) {
            issues.errorGeneral(ImportConstants.PD_IMPORT_TEMPLATE_MISSING_COLUMN, String.join("、", sheet.missingRequiredHeaders()));
            fail(issues, irList, importProcess);
            return;
        }
        if (sheet.getRows().isEmpty()) {
            throw new ServiceException(BpErrorCode.BP_IMPORT_DATA_EMPTY);
        }
        irList.add(ImportValidatorResult.normal(issues.text(ImportConstants.DETECTING_MSG), sheet.getRows().size()));
        progress(importProcess, irList, 5);

        List<PdImportProduct> products;
        try (PdImportCellImages cellImages = openCellImages(upload, sheet, issues)) {
            products = validate(sheet, cellImages, importProcess, irList, issues, user);
            if (issues.hasError()) {
                fail(issues, irList, importProcess);
                writeErrorFile(upload, fileName, sheet.getHeaderCount(), importProcess, user);
                return;
            }
            irList.add(ImportValidatorResult.normal(issues.text(ImportConstants.ANALYSIS_FINISHED_VALID_PENDING_SAVE),
                    products.size()));
            storeImages(products, sheet, cellImages, importProcess, irList, issues, user);
        }

        progress(importProcess, irList, 70);
        PdImportWriter.Result result = new TransactionTemplate(transactionManager).execute(status -> {
            PdImportWriter.Result written = pdImportWriter.write(products, user, issues);
            // 只更新已有产品时没有新建的数据，不记期初批次
            if (!written.batchBillIds().isEmpty()) {
                bizImportBatchService.saveImportBatch(BizSourceBillTypeEnum.PRODUCT_ARCHIVES.getValue(), written.batchBillIds());
            }
            return written;
        });
        // 产品列表缓存在提交后清：请求进来时就清的话，后台写库期间列表又会被缓存成旧数据
        Cache productPage = cacheManager.getCache(PRODUCT_PAGE_CACHE);
        if (productPage != null) {
            productPage.clear();
        }
        issues.drainTo(irList);
        irList.add(ImportValidatorResult.success(issues.text(ImportConstants.IMPORT_COMPLETE_PRODUCT_INFO), result.createdCount()));
        if (result.updatedCount() > 0) {
            irList.add(ImportValidatorResult.success(issues.text(ImportConstants.PD_IMPORT_UPDATED), result.updatedCount()));
        }
        importProcess.setImportStatus(true);
        progress(importProcess, irList, 100);
    }

    private static PdImportReadListener read(Path upload) {
        PdImportReadListener listener = new PdImportReadListener();
        try {
            EasyExcelFactory.read(upload.toFile(), listener).sheet(0).headRowNumber(PdImportReadListener.HEAD_ROW_NUMBER).doRead();
        } catch (ExcelAnalysisException e) {
            if (e.getCause() instanceof ServiceException serviceException) {
                throw serviceException;
            }
            throw new ServiceException(CommonErrorCode.IMPORT_READ_ERROR);
        }
        return listener;
    }

    /**
     * xlsx 定位插入的图片；xls 不读插入的图片（图片链接照常导入），模板里有图片列时提醒一次
     */
    private PdImportCellImages openCellImages(Path upload, PdImportReadListener sheet, PdImportIssues issues) {
        if (!upload.toString().endsWith(SUFFIX_XLSX)) {
            if (sheet.getIndexByColumn().containsKey(PdImportColumn.MAIN_IMAGE)
                    || sheet.getIndexByColumn().containsKey(PdImportColumn.DETAIL_IMAGE)) {
                issues.warnGeneral(ImportConstants.PD_IMPORT_IMAGE_XLS);
            }
            return null;
        }
        try {
            PdImportCellImages cellImages = PdImportCellImages.open(upload);
            pdImportImageStore.warnImagesOutsideImageColumns(cellImages, sheet.getHeaders(), sheet.getIndexByColumn(), issues);
            return cellImages;
        } catch (IOException e) {
            log.warn("产品导入读取 Excel 图片失败", e);
            throw new ServiceException(CommonErrorCode.IMPORT_READ_ERROR);
        }
    }

    /**
     * 校验：拆旧写法、单元格格式、供货商 → 合并 → 已有产品、必填、条码。全部在内存里一次查完，一次列出全部错误
     */
    private List<PdImportProduct> validate(PdImportReadListener sheet, PdImportCellImages cellImages, ImportProcess importProcess,
                                           List<ImportValidatorResult> irList, PdImportIssues issues, SecurityUserInfo user) {
        // 先按原始行校验格式（拆分「|」写法后同一行会有多份，错误不能重复报）
        ImportProgressService.RowProgress rowProgress = importProgressService.rowProgress(importProcess, irList, 5, 30,
                sheet.getRows().size());
        for (PdImportRow row : sheet.getRows()) {
            PdImportRowRules.checkCells(row, issues);
            rowProgress.advance();
        }
        List<PdImportRow> rows = PdImportRowRules.expandPipes(sheet.getRows(), issues);
        pdImportResolver.resolveSuppliers(rows, user, issues);
        progress(importProcess, irList, 35);
        Map<PdImportColumn, Integer> indexByColumn = sheet.getIndexByColumn();
        List<PdImportProduct> products = PdImportMerger.merge(rows, (rowNumber, column) -> cellImages != null
                && indexByColumn.containsKey(column) && !cellImages.at(rowNumber, indexByColumn.get(column)).isEmpty(), issues);
        pdImportResolver.resolveExisting(products, user, issues);
        products.forEach(product -> PdImportRowRules.checkProduct(product, issues));
        pdImportResolver.loadExistingData(products);
        pdImportResolver.planBarcodes(products, user, issues);
        progress(importProcess, irList, 45);
        return products;
    }

    private void storeImages(List<PdImportProduct> products, PdImportReadListener sheet, PdImportCellImages cellImages,
                             ImportProcess importProcess, List<ImportValidatorResult> irList, PdImportIssues issues,
                             SecurityUserInfo user) {
        Map<Integer, PdImportRow> rows = new HashMap<>();
        sheet.getRows().forEach(row -> rows.putIfAbsent(row.getRowNumber(), row));
        int imageCount = (int) products.stream().flatMap(p -> p.getSourceRows().keySet().stream())
                .filter(c -> c.getLevel() == PdImportColumn.Level.IMAGE).count();
        ImportProgressService.RowProgress imageProgress = importProgressService.rowProgress(importProcess, irList, 45, 70, imageCount);
        pdImportImageStore.store(products, rows, cellImages, sheet.getIndexByColumn(), user, issues, imageProgress::advance);
    }

    /**
     * 有错误：整批不导，错误和提醒按行列出
     */
    private static void fail(PdImportIssues issues, List<ImportValidatorResult> irList, ImportProcess importProcess) {
        long errorRows = issues.errorRowCount();
        issues.drainTo(irList);
        irList.add(ImportValidatorResult.error(issues.text(ImportConstants.IMPORT_DATA_FAILED), errorRows));
        importProcess.setImportResultList(irList);
    }

    /**
     * 错误文件：原文件每行最后一列后面写错误原因，列位置按实际表头列数计算
     */
    private void writeErrorFile(Path upload, String fileName, int headerCount, ImportProcess importProcess, SecurityUserInfo user)
            throws IOException {
        boolean hasRowErrors = importProcess.getImportResultList().stream()
                .anyMatch(r -> r.getRowNumber() != null && ImportResult.containErrorResult(r.getResults()));
        if (!hasRowErrors || !upload.toString().endsWith(SUFFIX_XLSX)) {
            return;
        }
        importProcess.setIsNeedErrorFile(Boolean.TRUE);
        importProcess.setErrorExcelFileName(fileName);
        importProcess.setHeadRowIndex(PdImportReadListener.HEAD_ROW_INDEX);
        excelExportUtil.writeErrorExcel1(headerCount, importProcess, Files.readAllBytes(upload), user.getTenantId(), user.getOrgId());
    }

    private void progress(ImportProcess importProcess, List<ImportValidatorResult> irList, int percent) {
        importProcess.setProcessWithResult(percent, irList);
        importProgressService.setProgress(importProcess);
    }

    private static String importLockKey(SecurityUserInfo user) {
        return String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(), "pd", user.getOrgId());
    }

    private static void releaseLocks(String importLock, SecurityUserInfo user, boolean modifyLocked) {
        RedisUtil.unlock(importLock, 1);
        if (modifyLocked) {
            RedisUtil.unlock(RedisLockKeyEnum.SYNC_BATCH_MODIFY_LOCK.getRealKey(user.getOrgId()), 1);
        }
    }
}
