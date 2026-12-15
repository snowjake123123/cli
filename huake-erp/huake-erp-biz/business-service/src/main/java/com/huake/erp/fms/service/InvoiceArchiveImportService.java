package com.huake.erp.fms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.huake.erp.business.util.ValidatorUtil;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.ByteArrayMultipartFile;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.InvoiceBatchParser;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.entity.FmsInvoiceStub;
import com.huake.erp.fms.entity.FmsInvoiceStubDetail;
import com.huake.erp.fms.enums.FmsInvoiceKindEnum;
import com.huake.erp.fms.enums.FmsInvoiceRedReverseStatusEnum;
import com.huake.erp.fms.enums.FmsWriteOffStatusEnum;
import com.huake.erp.fms.vo.req.InvoiceArchiveImportExcelVo;
import com.huake.erp.fms.vo.req.InvoiceArchiveImportReqVO;
import com.huake.erp.model.base.constants.BaseDataTypeConstants;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.ImportResultTypeEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.model.system.vo.req.SysFileVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.wms.util.ImportProcessExcelWriteUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 发票存根导入服务实现
 * <p>
 * 支持Excel导入、附件批量匹配（一对多）、正数发票校验、发票号码唯一性校验
 * 每个字段处理逻辑独立提取，便于后续扩展
 * </p>
 */
@Slf4j
@Service
public class InvoiceArchiveImportService {

    private static final Set<String> EXCEL_EXTENSIONS = Set.of("xlsx", "xls");

    /**
     * 备注中被红冲蓝字数电发票号码的提取规则
     * <p>示例：被红冲蓝字数电发票号码：26322000005176392871 红字发票信息确认单编号：32032326071000304017</p>
     */
    private static final Pattern RELATED_POSITIVE_INVOICE_NUM_PATTERN =
            Pattern.compile("被红冲蓝字数电发票号码[：:]\\s*(\\d+)");

    @Resource
    private ImportProgressService importProgressService;
    @Resource
    private ImportMessageConverter importMessageConverter;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private DataSourceTransactionManager transactionManager;
    @Resource
    private DefaultTransactionDefinition transactionDefinition;
    @Resource
    private ImportProcessExcelWriteUtil excelExportUtil;
    @Resource
    private FmsInvoiceStubService invoiceStubService;
    @Resource
    private FmsInvoiceStubDetailService invoiceStubDetailService;
    @Resource
    private IFileService fileService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysBaseDataService sysBaseDataService;

    public BaseResult<ImportProcess> importInvoiceArchive(InvoiceArchiveImportReqVO reqVO) {

        SecurityUserInfo user = SecurityUtil.getUser();

        // 1. 加载Excel文件
        SysFile excelSysFile = reqVO.getExcelFile();
        if (excelSysFile == null) {
            return BaseResult.ofFail(FmsErrorCode.E70957);
        }
        byte[] excelBytes = sysFileService.getFileInputStream(excelSysFile.getFileStoragePath());
        if (excelBytes == null || excelBytes.length == 0) {
            return BaseResult.ofFail(FmsErrorCode.E70957);
        }
        MultipartFile excelFile = new ByteArrayMultipartFile(excelBytes, excelSysFile.getFileRealName());

        // 2. 加载附件文件列表
        Map<Long, MultipartFile> attachmentFiles = new HashMap<>();
        if (CollUtil.isNotEmpty(reqVO.getAttachmentFiles())) {
            List<SysFile> attachSysFiles = reqVO.getAttachmentFiles();
            if (CollUtil.isEmpty(attachSysFiles)) {
                return BaseResult.ofFail(FmsErrorCode.E70960);
            }
            attachmentFiles = new HashMap<>(attachSysFiles.size());
            for (SysFile sysFile : attachSysFiles) {
                log.info("加载附件文件 {}", sysFile.getFileRealName());
                byte[] attachBytes = sysFileService.getFileInputStream(sysFile.getFileStoragePath());
                if (attachBytes == null || attachBytes.length == 0) {
                    log.info("附件文件 {} 读取为空", sysFile.getFileRealName());
                    continue;
                }
                log.info("加载附件文件 {} 成功", sysFile.getFileRealName());
                attachmentFiles.put(sysFile.getFileId(), new ByteArrayMultipartFile(attachBytes, sysFile.getFileRealName()));
            }
        }
        if (CollUtil.isEmpty(attachmentFiles)) {
            throw new IllegalArgumentException("附件文件列表不能为空");
        }
        // ========== 以下所有代码与原实现完全一致，未做任何修改 ==========
        // 3. 基础校验
        BaseResult<Object> check = basicValidate(excelFile, attachmentFiles);
        if (!check.isSuccess()) {
            return BaseResult.ofFail(check.getCode(), check.getMsg());
        }

        // 4. 启动导入进度 + 读取Excel
        ImportProcess importProcess = importProgressService.start();
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(InvoiceArchiveImportExcelVo.class);
        // 新模板表头在第1行（index=0），数据从第2行（index=1）开始
        importVo.setHeadRowIndex(1);
        importVo.setDataRowIndex(1);
        importVo.setFileName(excelFile.getOriginalFilename());

        ByteArrayOutputStream bos = ImportProcessExcelWriteUtil.getBos(new ByteArrayInputStream(excelBytes));
        InputStream inputStream = new ByteArrayInputStream(bos.toByteArray());
        List<InvoiceArchiveImportExcelVo> dataList = ExcelImportUtil.read(inputStream, importVo);
        importProcess.setProcessWithResult(10, Lists.newArrayList());
        importProgressService.setProgress(importProcess);

        // 5. 附件解析
        Map<String, List<InvoiceBatchParser.AttachmentInfo>> attachmentMap = Collections.emptyMap();
        if (!attachmentFiles.isEmpty()) {
            try {
                attachmentMap = InvoiceBatchParser.parseFromFiles(attachmentFiles);
            } catch (ServiceException e) {
                return BaseResult.ofFail(e.getResultCode().getCode(), e.getMessage());
            } catch (Exception e) {
                log.error("附件解析异常", e);
                return BaseResult.ofFail(FmsErrorCode.E70984);
            }
        }

        // 6. 异步线程执行导入
        Map<String, String> importMessageMap = importMessageConverter.getMessage();
        Locale locale = UserLocaleContextHolder.getLocale();
        final Map<String, List<InvoiceBatchParser.AttachmentInfo>> finalAttachmentMap = attachmentMap;

        threadPoolTaskExecutor.execute(() -> {
            TransactionStatus status = transactionManager.getTransaction(transactionDefinition);
            try {
                HuakeSecurityContextHolder.setContext(user);
                UserLocaleContextHolder.setLocale(locale);
                doImport(dataList, finalAttachmentMap, importProcess, user, importMessageMap);
                importProcess.setImportStatus(true);
                importProcess.setProgress(100.0);
                importProgressService.setProgress(importProcess);
                transactionManager.commit(status);
            } catch (Exception e) {
                log.error("发票存根导入异常", e);
                transactionManager.rollback(status);
                if (importProcess.getImportResultList().stream().anyMatch(r -> Objects.nonNull(r.getRowNumber())
                        && ImportResult.containErrorResult(r.getResults()))) {
                    importProcess.setIsNeedErrorFile(Boolean.TRUE);
                    importProcess.setErrorExcelFileName(excelFile.getOriginalFilename());
                    // 新模板表头行 index=0，错误信息列追加在第27列（index=27）
                    importProcess.setHeadRowIndex(0);
                    importProgressService.setProgress(importProcess);
                    try {
                        excelExportUtil.writeErrorExcel1(27, importProcess, bos.toByteArray(), user.getTenantId(), user.getOrgId());
                        importProcess.setProgress(75.0);
                        importProgressService.setProgress(importProcess);
                    } catch (IOException ex) {
                        log.error("导出错误文件失败", ex);
                    }
                }
            } finally {
                HuakeSecurityContextHolder.clearContext();
                UserLocaleContextHolder.clear();
                importProgressService.endProgress(importProcess);
            }
        });
        return BaseResult.ofSuccess(importProcess);
    }


    // ==================== 核心导入逻辑 ====================

    private void doImport(List<InvoiceArchiveImportExcelVo> dataList,
                          Map<String, List<InvoiceBatchParser.AttachmentInfo>> attachmentMap,
                          ImportProcess importProcess,
                          SecurityUserInfo user,
                          Map<String, String> importMessageMap) throws Exception {

        List<ImportValidatorResult> irList = new ArrayList<>();
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.DETECTING_MSG), dataList.size()));
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.ANALYZING)));

        importProcess.setProcessWithResult(20, irList);
        importProgressService.setProgress(importProcess);

        // 2. 数据校验与构建
        Set<String> missingAttachmentNos = new LinkedHashSet<>();
        Map<String, Stub> stubMap = checkAndBuildDataHandler(dataList, irList, importMessageMap, user, importProcess, attachmentMap, missingAttachmentNos);
        if (CollUtil.isEmpty(stubMap)) {
            // 没有有效数据
            ImportValidatorResult result = ImportValidatorResult.error(importMessageMap.get(ImportConstants.IMPORT_FAILED_NO_VALID_DATA));
            irList.add(result);
            importProcess.setImportResultList(irList);
            throw new ServiceException(CustomerErrorCode.E26711);
        }
        // 如果没有有效数据且存在错误，则抛出异常（全部失败）
        if (ImportValidatorResult.containErrorResult(irList)) {
            checkContainErrorResult(importProcess, irList, importMessageMap);
        }

        importProcess.setProcessWithResult(70, irList);
        importProgressService.setProgress(importProcess);

        // 3. 批量保存（含附件上传 + 存根保存 + 关联关系建立）
        batchSave(stubMap, missingAttachmentNos, user, importProcess, irList, importMessageMap);

        importProcess.setProcessWithResult(100, irList);
        importProgressService.setProgress(importProcess);
    }

    // ==================== 数据校验与构建（按发票号码分组） ====================

    /**
     * 校验Excel数据并构建实体（按发票号码分组）
     * <p>每个字段独立提取方法处理，便于后续扩展</p>
     *
     * @return Map<发票号码, Stub> 按发票号码分组后的有效数据
     */
    private Map<String, Stub> checkAndBuildDataHandler(List<InvoiceArchiveImportExcelVo> dataList,
                                                       List<ImportValidatorResult> irList,
                                                       Map<String, String> importMessageMap,
                                                       SecurityUserInfo user,
                                                       ImportProcess importProcess,
                                                       Map<String, List<InvoiceBatchParser.AttachmentInfo>> attachmentMap,
                                                       Set<String> missingAttachmentNos) {

        if (CollUtil.isEmpty(dataList)) {
            ImportValidatorResult result = ImportValidatorResult.error(importMessageMap.get(ImportConstants.IMPORT_FAILED_NO_DATA));
            irList.add(result);
            importProcess.setImportResultList(irList);
            throw new ServiceException(CustomerErrorCode.E26711);
        }
        if (dataList.size() > 1000) {
            ImportValidatorResult result = ImportValidatorResult.error(importMessageMap.get(ImportConstants.IMPORT_DATA_SIZE_EXCEEDED_1000));
            irList.add(result);
            importProcess.setImportResultList(irList);
            throw new ServiceException(CustomerErrorCode.E26711);
        }
        // 预加载系统已存在的发票号码和MD5
        Set<String> importNos = dataList.stream()
                .map(InvoiceArchiveImportExcelVo::getInvoiceNumber)
                .filter(CharSequenceUtil::isNotBlank)
                .map(String::trim)
                .collect(Collectors.toSet());
        Set<String> importMd5s = attachmentMap.values().stream().flatMap(List::stream)
                .map(InvoiceBatchParser.AttachmentInfo::getMd5Code)
                .filter(CharSequenceUtil::isNotBlank)
                .collect(Collectors.toSet());
        List<FmsInvoiceStub> existNumStubs = invoiceStubService.getStubByNumsOrMd5Codes(importNos, importMd5s, user.getOrgId());
        Set<String> existNos = existNumStubs.stream()
                .map(FmsInvoiceStub::getInvoiceNum)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<String> existMd5s = existNumStubs.stream()
                .map(FmsInvoiceStub::getInvoiceFileMd5)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        //查询税率档案
        List<BigDecimal> taxRate = sysBaseDataService.taxRate(BaseDataTypeConstants.TAX_RATE);
        double process = 25;
        importProcess.setProcessWithResult(process, irList);
        importProgressService.setProgress(importProcess);
        double div = NumberUtil.div(45, dataList.size(), 5, RoundingMode.HALF_UP);
        Map<String, Stub> stubMap = new HashMap<>();
        for (InvoiceArchiveImportExcelVo vo : dataList) {
            Integer rowIndex = vo.getRowIndex();
            List<ImportResult> results = new LinkedList<>();
            // 仅提示不阻断的警告（如发票票种非法），不跳过该行
            List<ImportResult> notices = new LinkedList<>();
            // 1. 基础 Bean Validation 校验（@NotBlank, @Size 等）
            List<ImportResult> validate = ValidatorUtil.validate(vo);
            if (CollUtil.isNotEmpty(validate)) {
                results.addAll(validate);
            }
            // 创建当前行对应的实体对象（如果校验通过会被使用）
            Stub currentStub = new Stub();
            FmsInvoiceStub invoiceStub = new FmsInvoiceStub();
            FmsInvoiceStubDetail detail = new FmsInvoiceStubDetail();
            currentStub.setStub(invoiceStub);
            currentStub.setDetails(new ArrayList<>());
            // ==================== 主表字段处理 ====================
            // 1. 发票号码（含Excel内重复、系统唯一性校验）
            processInvoiceNumber(vo, invoiceStub, results, existNos, importMessageMap);
            // 2. 销方名称
            invoiceStub.setSellerName(CharSequenceUtil.isBlank(vo.getSellerName()) ? null : vo.getSellerName().trim());
            // 3. 购买方名称
            invoiceStub.setBuyerName(CharSequenceUtil.isBlank(vo.getBuyerName()) ? null : vo.getBuyerName().trim());
            // 4. 开票日期
            processInvoiceDate(vo, invoiceStub, results, importMessageMap);
            // 5. 发票来源（新模板不导入，保存时默认为手动录入）
            // 6. 发票票种（非系统内票种仅提示，不阻断导入）
            processInvoiceKind(vo, invoiceStub, notices, importMessageMap);
            // 7. 是否正数发票（支持负数发票导入）
            processPositiveFlag(vo, invoiceStub, results, importMessageMap);
            // 8. 开票人
            invoiceStub.setDrawerName(CharSequenceUtil.isBlank(vo.getDrawer()) ? null : vo.getDrawer().trim());
            // 9. 备注
            invoiceStub.setRemark(CharSequenceUtil.isBlank(vo.getRemark()) ? null : vo.getRemark().trim());
            // 10. 发票代码（新模板不导入）
            // 11. 附件匹配（含MD5唯一性校验）
            processAttachment(vo, currentStub, attachmentMap, results, missingAttachmentNos, existMd5s, importMessageMap);
            // 12. 负数发票：价税合计必须为负数，从备注解析被红冲蓝字数电发票号码
            if (Boolean.FALSE.equals(invoiceStub.getPositiveFlag())) {
                processNegativeInvoice(vo, currentStub, invoiceStub, results, notices, importMessageMap);
            }
            // ==================== 明细字段处理 ====================
            // 12. 项目名称
            detail.setItemName(CharSequenceUtil.isBlank(vo.getItemName()) ? null : vo.getItemName().trim());
            // 13. 规格型号
            detail.setSpecModel(CharSequenceUtil.isBlank(vo.getSpecModel()) ? null : vo.getSpecModel().trim());
            // 14. 单位
            processUnit(vo, detail, results);
            // 15. 数量
            processQuantity(vo, detail, results, importMessageMap);
            // 16. 单价（不含税）
            processUnitPrice(vo, detail, results, importMessageMap);
            // 17. 金额（不含税）
            processAmount(vo, detail, results, importMessageMap);
            // 18. 税率
            processTaxRate(vo, detail, results, notices, taxRate, importMessageMap);
            // 19. 税额
            processTaxAmount(vo, detail, results, importMessageMap);
            // 20. 价税合计（校验格式，返回行级数值用于按发票号码累加）
            BigDecimal rowTotalAmount = processTotalAmount(vo, results, importMessageMap);
            // 如果有错误，记录错误并跳过该行
            if (CollUtil.isNotEmpty(results)) {
                ImportValidatorResult importValidatorResult = new ImportValidatorResult();
                importValidatorResult.setRowNumber(rowIndex);
                importValidatorResult.setResults(results);
                irList.add(importValidatorResult);
                continue;
            }
            // 仅提示类警告：记录提示但不阻断，该行正常导入
            if (CollUtil.isNotEmpty(notices)) {
                ImportValidatorResult noticeResult = new ImportValidatorResult();
                noticeResult.setRowNumber(rowIndex);
                noticeResult.setResults(notices);
                irList.add(noticeResult);
            }
            // 无错误，按发票号码分组；同一发票号码的价税合计列逐行累加
            String key = invoiceStub.getInvoiceNum();
            Stub existStub = stubMap.get(key);
            if (existStub == null) {
                currentStub.setInvoiceNum(key);
                currentStub.setRowIndex(rowIndex);
                currentStub.setExcelTotalAmount(rowTotalAmount);
                currentStub.getDetails().add(detail);
                stubMap.put(key, currentStub);
            } else {
                if (rowTotalAmount != null) {
                    existStub.setExcelTotalAmount(existStub.getExcelTotalAmount() == null
                            ? rowTotalAmount : existStub.getExcelTotalAmount().add(rowTotalAmount));
                }
                existStub.getDetails().add(detail);
            }
            process = process + div;
            importProcess.setProcessWithResult(process < 70 ? BigDecimal.valueOf(process).intValue() : 70, irList);
            importProgressService.setProgress(importProcess);
        }
        return stubMap;
    }

    // ==================== 主表字段处理方法（已删除长度校验） ====================

    /**
     * 处理发票号码（Excel内重复、系统唯一性）
     */
    private void processInvoiceNumber(InvoiceArchiveImportExcelVo vo, FmsInvoiceStub stub, List<ImportResult> errors,
                                      Set<String> existNos,
                                      Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(vo.getInvoiceNumber())) {
            return;
        }
        String invoiceNumber = vo.getInvoiceNumber().trim();
        // 系统唯一性校验
        if (existNos.contains(invoiceNumber)) {
            errors.add(ImportResult.error(importMessageMap.get(ImportConstants.INVOICE_NUMBER_EXISTED), invoiceNumber));
        }

        stub.setInvoiceNum(invoiceNumber);
    }

    /**
     * 支持的开票日期格式：2024-09-10、2024/09/10（模板说明示例），兼容税局导出的日期单元格带时间的变体
     */
    private static final String[] INVOICE_DATE_PATTERNS = {"yyyy-MM-dd", "yyyy/M/d", "yyyy/MM/dd", "yyyy-MM-dd HH:mm:ss", "yyyy/M/d H:mm:ss"};

    /**
     * 处理开票日期（String转Date）
     */
    private void processInvoiceDate(InvoiceArchiveImportExcelVo vo, FmsInvoiceStub stub, List<ImportResult> errors,
                                    Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(vo.getInvoiceDate())) {
            return;
        }
        String dateStr = vo.getInvoiceDate().trim();
        for (String pattern : INVOICE_DATE_PATTERNS) {
            SimpleDateFormat format = new SimpleDateFormat(pattern);
            format.setLenient(false);
            try {
                stub.setInvoiceDate(format.parse(dateStr));
                return;
            } catch (ParseException ignore) {
                // 尝试下一种格式
            }
        }
        errors.add(ImportResult.error(importMessageMap.get(ImportConstants.INVOICE_DATE_FORMAT_ERROR)));
    }

    /**
     * 处理发票票种（字符串转Integer编码）
     * <p>非系统内票种仅提示不阻断导入：票种置空，行正常导入</p>
     */
    private void processInvoiceKind(InvoiceArchiveImportExcelVo vo, FmsInvoiceStub stub, List<ImportResult> notices,
                                    Map<String, String> importMessageMap) {
        String kindStr = vo.getInvoiceKind();
        if (CharSequenceUtil.isBlank(kindStr)) {
            return;
        }
        Integer kind = resolveInvoiceKind(kindStr.trim());
        if (kind == null) {
            notices.add(ImportResult.warn(importMessageMap.get(ImportConstants.INVOICE_KIND_FORMAT_ERROR)));
        } else {
            stub.setInvoiceKind(kind);
        }
    }

    /**
     * 处理是否正数发票
     */
    private void processPositiveFlag(InvoiceArchiveImportExcelVo vo, FmsInvoiceStub stub, List<ImportResult> errors,
                                     Map<String, String> importMessageMap) {
        String isPositive = vo.getIsPositive();
        if (CharSequenceUtil.isBlank(isPositive)) {
            return; //为空时不处理
        }
        if ("否".equals(isPositive)) {
            stub.setPositiveFlag(false);
        } else if ("是".equals(isPositive)) {
            stub.setPositiveFlag(true);
        } else {
            errors.add(ImportResult.error(importMessageMap.get(ImportConstants.POSITIVE_FLAG_FORMAT_ERROR)));
        }
    }

    /**
     * 处理负数发票行：价税合计必须为负数；从备注中解析关联的正数发票号码
     * <p>备注格式：被红冲蓝字数电发票号码：26322000005176392871 红字发票信息确认单编号：xxx</p>
     */
    private void processNegativeInvoice(InvoiceArchiveImportExcelVo vo, Stub currentStub, FmsInvoiceStub stub,
                                        List<ImportResult> errors, List<ImportResult> notices,
                                        Map<String, String> importMessageMap) {
        // 负数发票价税合计必须为负数（与手工红冲校验一致）
        if (CharSequenceUtil.isBlank(vo.getTotalAmount())) {
            // 价税合计为空：仅提示不阻断，按0元入库且不执行红冲
            notices.add(ImportResult.warn(importMessageMap.get(ImportConstants.NEGATIVE_INVOICE_AMOUNT_BLANK)));
        } else if (NumberUtil.isNumber(vo.getTotalAmount())
                && new BigDecimal(vo.getTotalAmount()).compareTo(BigDecimal.ZERO) >= 0) {
            errors.add(ImportResult.error(importMessageMap.get(ImportConstants.NEGATIVE_INVOICE_AMOUNT_MUST_NEGATIVE)));
        }
        String relatedPositiveNum = extractRelatedPositiveInvoiceNum(vo.getRemark());
        if (CharSequenceUtil.isBlank(relatedPositiveNum)) {
            // 仅提示不阻断：负数发票照常导入，红冲联动阶段不再处理
            notices.add(ImportResult.warn(importMessageMap.get(ImportConstants.NEGATIVE_INVOICE_RELATED_NUM_MISSING)));
        } else {
            currentStub.setRelatedPositiveInvoiceNum(relatedPositiveNum);
            stub.setRelatedPositiveInvoiceNum(relatedPositiveNum);
        }
    }

    /**
     * 从备注中提取被红冲蓝字数电发票号码
     *
     * @return 正数发票号码，未识别返回 null
     */
    private String extractRelatedPositiveInvoiceNum(String remark) {
        if (CharSequenceUtil.isBlank(remark)) {
            return null;
        }
        Matcher matcher = RELATED_POSITIVE_INVOICE_NUM_PATTERN.matcher(remark);
        return matcher.find() ? matcher.group(1) : null;
    }

    /**
     * 处理附件匹配（含缺失校验、MD5唯一性校验）
     */
    private void processAttachment(InvoiceArchiveImportExcelVo vo, Stub currentStub,
                                   Map<String, List<InvoiceBatchParser.AttachmentInfo>> attachmentMap,
                                   List<ImportResult> errors, Set<String> missingAttachmentNos,
                                   Set<String> existMd5s, Map<String, String> importMessageMap) {
        String invoiceNumber = vo.getInvoiceNumber();
        if (StrUtil.isBlank(invoiceNumber)) {
            return;
        }

        String trimNo = invoiceNumber.trim();
        List<InvoiceBatchParser.AttachmentInfo> attachmentInfos = attachmentMap.get(trimNo.toLowerCase());

        if (CollUtil.isEmpty(attachmentInfos)) {
            errors.add(ImportResult.warn(importMessageMap.get(ImportConstants.ATTACHMENT_MISSING_IMPORT_FAILED), invoiceNumber));
            missingAttachmentNos.add(trimNo);
            return;
        }

        // 取第一个附件（一对多场景取第一个）
        InvoiceBatchParser.AttachmentInfo firstAttach = attachmentInfos.get(0);
        String md5 = firstAttach.getMd5Code();

        // MD5系统唯一性校验
        if (CharSequenceUtil.isNotBlank(md5) && existMd5s.contains(md5)) {
            errors.add(ImportResult.error(importMessageMap.get(ImportConstants.ATTACHMENT_MD5_EXISTED), firstAttach.getFileName()));
            return;
        }

        // 设置附件信息到Stub（用于后续上传）
        currentStub.setMd5Code(md5);
        currentStub.setMultipartFile(firstAttach.getTempFile());
        currentStub.setFileId(firstAttach.getFileId());

        // 设置附件信息到主表实体
        FmsInvoiceStub stub = currentStub.getStub();
        stub.setInvoiceFileMd5(md5);
        stub.setInvoiceFileName(firstAttach.getFileName());
        if (StrUtil.isNotBlank(firstAttach.getFileName())) {
            stub.setInvoiceFileSuffix(getExtension(firstAttach.getFileName()));
        }
    }

    // ==================== 明细字段处理方法 ====================

    private void processUnit(InvoiceArchiveImportExcelVo vo, FmsInvoiceStubDetail detail, List<ImportResult> errors) {
        if (CharSequenceUtil.isBlank(vo.getUnit())) {
            return;
        }
        // 校验系统是否存在，不存在填充为空，橙色警告
        detail.setUnitName(vo.getUnit());
    }

    private void processQuantity(InvoiceArchiveImportExcelVo vo, FmsInvoiceStubDetail detail, List<ImportResult> errors,
                                 Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(vo.getQuantity())) {
            return;
        }
        if (!NumberUtil.isNumber(vo.getQuantity())) {
            errors.add(ImportResult.error(importMessageMap.get(ImportConstants.QUANTITY_FORMAT_ERROR)));
        } else {
            BigDecimal quantity = new BigDecimal(vo.getQuantity());
            // 小数位数不能超过12（允许负数）
            if (quantity.scale() > 12) {
                errors.add(ImportResult.error(importMessageMap.get(ImportConstants.QUANTITY_DECIMAL_PLACE_ERROR)));
            }
            detail.setQuantity(quantity);
        }
    }

    private void processUnitPrice(InvoiceArchiveImportExcelVo vo, FmsInvoiceStubDetail detail, List<ImportResult> errors,
                                  Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(vo.getUnitPrice())) {
            return;
        }
        if (!NumberUtil.isNumber(vo.getUnitPrice())) {
            errors.add(ImportResult.error(importMessageMap.get(ImportConstants.UNIT_PRICE_FORMAT_ERROR)));
        } else {
            BigDecimal unitPrice = new BigDecimal(vo.getUnitPrice());
            // 小数位数不能超过12（允许负数）
            if (unitPrice.scale() > 12) {
                errors.add(ImportResult.error(importMessageMap.get(ImportConstants.UNIT_PRICE_DECIMAL_PLACE_ERROR)));
            }
            detail.setUnitPriceWithoutTax(unitPrice);
        }
    }

    private void processAmount(InvoiceArchiveImportExcelVo vo, FmsInvoiceStubDetail detail, List<ImportResult> errors,
                               Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(vo.getAmount())) {
            return;
        }
        if (!NumberUtil.isNumber(vo.getAmount())) {
            errors.add(ImportResult.error(importMessageMap.get(ImportConstants.AMOUNT_FORMAT_ERROR)));
        } else {
            BigDecimal amount = new BigDecimal(vo.getAmount());
            // 小数位数不能超过12（允许负数）
            if (amount.scale() > 12) {
                errors.add(ImportResult.error(importMessageMap.get(ImportConstants.AMOUNT_DECIMAL_PLACE_ERROR)));
            }
            detail.setAmountWithoutTax(amount);
        }
    }

    private void processTaxRate(InvoiceArchiveImportExcelVo vo,
                                FmsInvoiceStubDetail detail,
                                List<ImportResult> errors,
                                List<ImportResult> notices,
                                List<BigDecimal> taxRate,
                                Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(vo.getTaxRate())) {
            return;
        }
        String taxRateStr = vo.getTaxRate().replace("%", "").trim();
        if (!NumberUtil.isNumber(taxRateStr)) {
            if (StrUtil.equals(taxRateStr, "免税")) {
                detail.setTaxRate(BigDecimal.ZERO);
                detail.setTaxRateCnName("免税");
            } else {
                errors.add(ImportResult.error(importMessageMap.get(ImportConstants.TAX_RATE_FORMAT_ERROR)));
            }
        } else {
            BigDecimal rate = new BigDecimal(taxRateStr);
            // 校验税率不能为负
            if (rate.compareTo(BigDecimal.ZERO) < 0) {
                errors.add(ImportResult.error(importMessageMap.get(ImportConstants.TAX_RATE_NEGATIVE_ERROR)));
            }
            // 校验税率小数位数不能超过2
            if (rate.scale() > 2) {
                errors.add(ImportResult.error(importMessageMap.get(ImportConstants.TAX_RATE_DECIMAL_PLACE_ERROR)));
            }
            BigDecimal finalRate = rate;
            if (taxRate.stream().noneMatch(r -> r.compareTo(finalRate) == 0)) {
                // 系统税率档案中不存在：仅橙色警告不阻断，税率置空，行正常导入
                notices.add(ImportResult.warn(importMessageMap.get(ImportConstants.TAX_RATE_NOT_EXIST)));
            } else {
                // 如果包含%或大于1，视为百分比形式，转换为小数
                if (vo.getTaxRate().contains("%") || rate.compareTo(BigDecimal.ONE) > 0) {
                    rate = rate.divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
                }
                detail.setTaxRate(rate);
                detail.setTaxRateCnName(taxRateStr + "%");
            }
        }
    }

    private void processTaxAmount(InvoiceArchiveImportExcelVo vo, FmsInvoiceStubDetail detail, List<ImportResult> errors,
                                  Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(vo.getTaxAmount())) {
            return;
        }
        if (!NumberUtil.isNumber(vo.getTaxAmount())) {
            errors.add(ImportResult.error(importMessageMap.get(ImportConstants.TAX_AMOUNT_FORMAT_ERROR)));
        } else {
            BigDecimal tax = new BigDecimal(vo.getTaxAmount());
            // 小数位数不能超过12（允许负数）
            if (tax.scale() > 12) {
                errors.add(ImportResult.error(importMessageMap.get(ImportConstants.TAX_AMOUNT_DECIMAL_PLACE_ERROR)));
            }
            detail.setTaxAmount(tax);
        }
    }

    /**
     * 处理价税合计（校验格式，返回行级数值用于按发票号码累加填充主表价税合计）
     *
     * @return 行级价税合计数值，为空或格式错误时返回 null
     */
    private BigDecimal processTotalAmount(InvoiceArchiveImportExcelVo vo, List<ImportResult> errors,
                                          Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(vo.getTotalAmount())) {
            return null;
        }
        if (!NumberUtil.isNumber(vo.getTotalAmount())) {
            errors.add(ImportResult.error(importMessageMap.get(ImportConstants.TOTAL_AMOUNT_FORMAT_ERROR)));
            return null;
        }
        BigDecimal total = new BigDecimal(vo.getTotalAmount());
        // 小数位数不能超过12（允许负数）
        if (total.scale() > 12) {
            errors.add(ImportResult.error(importMessageMap.get(ImportConstants.TOTAL_AMOUNT_DECIMAL_PLACE_ERROR)));
            return null;
        }
        return total;
    }

    // ==================== 复合校验方法 ====================

    /**
     * 校验价税合计是否与金额、税额之和一致（允许0.01元误差）
     */
    private void validateTotalAmountConsistency(InvoiceArchiveImportExcelVo vo, List<ImportResult> errors,
                                                Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(vo.getAmount()) || CharSequenceUtil.isBlank(vo.getTaxAmount())
                || CharSequenceUtil.isBlank(vo.getTotalAmount())) {
            return;
        }
        if (NumberUtil.isNumber(vo.getAmount()) && NumberUtil.isNumber(vo.getTaxAmount())
                && NumberUtil.isNumber(vo.getTotalAmount())) {
            BigDecimal amount = new BigDecimal(vo.getAmount());
            BigDecimal tax = new BigDecimal(vo.getTaxAmount());
            BigDecimal total = new BigDecimal(vo.getTotalAmount());
            BigDecimal expected = amount.add(tax);
            if (total.subtract(expected).abs().compareTo(new BigDecimal("0.01")) > 0) {
                errors.add(ImportResult.error(importMessageMap.get(ImportConstants.TOTAL_AMOUNT_INCONSISTENT)));
            }
        }
    }

    // ==================== 批量保存 ====================

    private void batchSave(Map<String, Stub> stubMap,
                           Set<String> missingAttachmentNos,
                           SecurityUserInfo user,
                           ImportProcess importProcess,
                           List<ImportValidatorResult> irList,
                           Map<String, String> importMessageMap) {

        if (CollUtil.isEmpty(stubMap)) {
            return;
        }

        List<Stub> validStubs = new ArrayList<>(stubMap.values());
        Date date = new Date();

        // 3.1 批量上传附件到文件服务器（不建立关联，objId 传 null）
        uploadAttachmentsToFileServer(validStubs, user);
        importProcess.setProcessWithResult(80, irList);
        importProgressService.setProgress(importProcess);

        List<SysFile> sysFiles = sysFileService.selectFileByFileIds(validStubs.stream()
                .map(Stub::getFileId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList()));
        Map<Long, SysFile> fileMap = sysFiles.stream().collect(Collectors.toMap(SysFile::getFileId, file -> file));

        // 3.3 保存每个发票（主表 + 明细）
        List<FmsInvoiceStub> saveStubs = new ArrayList<>();
        List<FmsInvoiceStubDetail> saveDetails = new ArrayList<>();
        List<BizFileReq> fileReqs = new ArrayList<>();

        for (Stub stubWrapper : validStubs) {
            FmsInvoiceStub stub = buildInvoiceStub(stubWrapper, user);
            List<FmsInvoiceStubDetail> details = stubWrapper.getDetails();

            // 为明细设置主表ID和组织信息
            for (FmsInvoiceStubDetail detail : details) {
                buildInvoiceStubDetail(detail, stub.getInvoiceStubId(), user);
            }
            saveStubs.add(stub);
            saveDetails.addAll(details);

            // 如果有附件，构造文件关联请求
            if (stubWrapper.getFileId() != null) {
                SysFile file = fileMap.get(stubWrapper.getFileId());
                if (file != null) {
                    BizFileReq fileReq = new BizFileReq();
                    SysFileRelated sysFileRelated = new SysFileRelated();
                    BeanUtil.copyProperties(file, sysFileRelated);
                    sysFileRelated.setFileName(file.getFileRealName());
                    sysFileRelated.setObjType(FileObjTypeEnum.INVOICE_STUB.getObjType());
                    sysFileRelated.setObjId(stub.getInvoiceStubId());
                    sysFileRelated.setCreateBy(user.getUserId());
                    sysFileRelated.setCreateTime(date);
                    sysFileRelated.setTenantId(user.getTenantId());
                    sysFileRelated.setOrgId(user.getOrgId());
                    fileReq.withObjType(FileObjTypeEnum.INVOICE_STUB.getObjType())
                            .withObjId(stub.getInvoiceStubId());
                    fileReq.setAddFileList(Collections.singletonList(sysFileRelated));
                    fileReqs.add(fileReq);
                }
            }
        }

        importProcess.setProcessWithResult(90, irList);

        if (CollUtil.isNotEmpty(saveStubs)) {
            invoiceStubService.saveBatch(saveStubs);
        }
        if (CollUtil.isNotEmpty(saveDetails)) {
            invoiceStubDetailService.saveBatch(saveDetails);
        }
        if (CollUtil.isNotEmpty(fileReqs)) {
            sysFileService.updateFileRelated(fileReqs);
        }

        // 3.4 负数发票红冲联动
        processNegativeInvoices(validStubs, user, irList, importMessageMap);

        importProcess.setProcessWithResult(100, irList);
        importProgressService.setProgress(importProcess);
    }

    /**
     * 负数发票红冲联动（存根保存后执行）
     * <p>规则：</p>
     * <ul>
     * <li>关联的正数发票未核销且红冲状态为未红冲/部分红冲：自动执行红冲（累计正数票已红冲金额、重算核销与红冲状态）</li>
     * <li>关联的正数发票已核销/部分核销：仅导入不红冲（预期业务分支，不提示）</li>
     * <li>找不到关联正数发票 / 正数票已全额红冲 / 累计红冲金额超过正数票价税合计：仅导入并记录橙色提示</li>
     * </ul>
     */
    private void processNegativeInvoices(List<Stub> validStubs, SecurityUserInfo user,
                                         List<ImportValidatorResult> irList, Map<String, String> importMessageMap) {
        List<Stub> negativeStubs = validStubs.stream()
                .filter(s -> Boolean.FALSE.equals(s.getStub().getPositiveFlag()))
                .filter(s -> CharSequenceUtil.isNotBlank(s.getRelatedPositiveInvoiceNum()))
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(negativeStubs)) {
            return;
        }
        Set<String> positiveNums = negativeStubs.stream()
                .map(Stub::getRelatedPositiveInvoiceNum)
                .collect(Collectors.toSet());
        Map<String, FmsInvoiceStub> positiveMap = invoiceStubService
                .getStubByNumsOrMd5Codes(positiveNums, Collections.emptySet(), user.getOrgId()).stream()
                .filter(s -> Boolean.TRUE.equals(s.getPositiveFlag()))
                .collect(Collectors.toMap(FmsInvoiceStub::getInvoiceNum, Function.identity(), (a, b) -> a));

        // 同一正数发票被多张负数发票红冲时，内存中累加后统一更新
        Map<Long, FmsInvoiceStub> needUpdatePositiveMap = new LinkedHashMap<>();
        // 执行了红冲联动的负票 -> 关联正票id：红冲成功后回填，与手工红冲保持一致
        Map<Long, Long> boundNegativeToPositiveMap = new LinkedHashMap<>();
        for (Stub negative : negativeStubs) {
            String positiveNum = negative.getRelatedPositiveInvoiceNum();
            FmsInvoiceStub positiveStub = positiveMap.get(positiveNum);
            if (positiveStub == null) {
                addWarnResult(irList, negative.getRowIndex(),
                        ImportResult.warn(importMessageMap.get(ImportConstants.NEGATIVE_INVOICE_RELATED_NOT_FOUND), positiveNum));
                continue;
            }
            // 已核销/部分核销：仅导入不红冲
            BigDecimal writtenOffAmount = Optional.ofNullable(positiveStub.getWrittenOffAmount()).orElse(BigDecimal.ZERO);
            if (NumberUtil.isGreater(writtenOffAmount, BigDecimal.ZERO)) {
                continue;
            }
            // 价税合计为空/0 的负数发票不红冲（行处理阶段已给出橙色提示），避免正数票空更新
            BigDecimal negativeRedAmount = Optional.ofNullable(negative.getStub().getTotalAmount())
                    .orElse(BigDecimal.ZERO).abs();
            if (negativeRedAmount.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }
            // 正数发票已全额红冲（红冲状态以数据库值为准，同批累加的一致性由超限校验兜底）
            if (Objects.equals(positiveStub.getRedReverseStatus(), FmsInvoiceRedReverseStatusEnum.FULL_REVERSE.getCode())) {
                addWarnResult(irList, negative.getRowIndex(),
                        ImportResult.warn(importMessageMap.get(ImportConstants.NEGATIVE_INVOICE_RELATED_FULL_REVERSED), positiveNum));
                continue;
            }
            // 累计红冲金额（正数票已红冲 + 本次）超过正数发票价税合计：仅导入不红冲
            BigDecimal currentRedReversed = Optional.ofNullable(positiveStub.getRedReversedAmount()).orElse(BigDecimal.ZERO);
            BigDecimal positiveTotalAmount = Optional.ofNullable(positiveStub.getTotalAmount()).orElse(BigDecimal.ZERO);
            if (NumberUtil.isGreater(currentRedReversed.add(negativeRedAmount), positiveTotalAmount)) {
                addWarnResult(irList, negative.getRowIndex(),
                        ImportResult.warn(importMessageMap.get(ImportConstants.NEGATIVE_INVOICE_REVERSE_EXCEED), positiveNum));
                continue;
            }
            // 执行红冲：累加已红冲金额并重算核销字段与红冲状态
            FmsInvoiceStub pendingPositive = needUpdatePositiveMap.computeIfAbsent(
                    positiveStub.getInvoiceStubId(), k -> positiveStub);
            BigDecimal newRedReversedAmount = Optional.ofNullable(pendingPositive.getRedReversedAmount())
                    .orElse(BigDecimal.ZERO).add(negativeRedAmount);
            pendingPositive.setRedReversedAmount(newRedReversedAmount);
            FmsInvoiceStubService.recalcWriteOffFields(pendingPositive);
            if (NumberUtil.equals(newRedReversedAmount, BigDecimal.ZERO)) {
                pendingPositive.setRedReverseStatus(FmsInvoiceRedReverseStatusEnum.NOT_REVERSE.getCode());
            } else if (NumberUtil.equals(newRedReversedAmount, positiveTotalAmount)) {
                pendingPositive.setRedReverseStatus(FmsInvoiceRedReverseStatusEnum.FULL_REVERSE.getCode());
            } else {
                pendingPositive.setRedReverseStatus(FmsInvoiceRedReverseStatusEnum.PART_REVERSE.getCode());
            }
            // 红冲联动成功：回填负票关联正票id，使其退出未绑定负票列表，防止重复红冲
            boundNegativeToPositiveMap.put(negative.getStub().getInvoiceStubId(), positiveStub.getInvoiceStubId());
        }
        if (CollUtil.isNotEmpty(needUpdatePositiveMap)) {
            invoiceStubService.updateBatchById(needUpdatePositiveMap.values());
        }
        if (CollUtil.isNotEmpty(boundNegativeToPositiveMap)) {
            // 回填负票关联正票id（核销状态导入时已初始化为红字不核销，无需重复处理）
            boundNegativeToPositiveMap.forEach((negativeId, positiveId) ->
                    invoiceStubService.update(new LambdaUpdateWrapper<FmsInvoiceStub>()
                            .eq(FmsInvoiceStub::getInvoiceStubId, negativeId)
                            .set(FmsInvoiceStub::getRelatedPositiveInvoiceId, positiveId)));
        }
    }

    /**
     * 记录行级橙色提示（不阻断导入）
     */
    private void addWarnResult(List<ImportValidatorResult> irList, Integer rowNumber, ImportResult warn) {
        ImportValidatorResult result = new ImportValidatorResult();
        result.setRowNumber(rowNumber);
        result.setResults(CollUtil.newArrayList(warn));
        irList.add(result);
    }

    private void uploadAttachmentsToFileServer(List<Stub> stubs, SecurityUserInfo user) {
        List<Stub> newStubsWithAttach = stubs.stream()
                .filter(s -> s.getMultipartFile() != null && s.getFileId() == null)
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(newStubsWithAttach)) {
            MultipartFile[] files = new MultipartFile[newStubsWithAttach.size()];
            for (int i = 0; i < newStubsWithAttach.size(); i++) {
                files[i] = newStubsWithAttach.get(i).getMultipartFile();
            }

            List<SysFileVo> uploadedFiles = fileService.batchUploadFile(
                    files,
                    FileObjTypeEnum.INVOICE_STUB.getObjType(),
                    null,
                    false,
                    user.getTenantId(),
                    user.getOrgId(),
                    user.getUserId(),
                    user.getRealName()
            );
            for (int i = 0; i < stubs.size(); i++) {
                if (i < uploadedFiles.size() && uploadedFiles.get(i) != null) {
                    newStubsWithAttach.get(i).setFileId(uploadedFiles.get(i).getFileId());
                }
            }
        }

    }

    // ==================== 实体构建方法 ====================

    private FmsInvoiceStub buildInvoiceStub(Stub stubWrapper, SecurityUserInfo user) {
        FmsInvoiceStub stub = stubWrapper.getStub();
        stub.setInvoiceStubId(IdWorker.getId());
        stub.setOrgId(user.getOrgId());
        stub.setTenantId(user.getTenantId());
        stub.setSourceBizType(2); // 导入来源
        stub.setInvoiceSource(1); // 发票来源不随模板导入，默认为手动录入

        // 汇总明细金额
        List<FmsInvoiceStubDetail> details = stubWrapper.getDetails();
        BigDecimal amountWithoutTaxTotal = BigDecimal.ZERO;
        BigDecimal taxAmountTotal = BigDecimal.ZERO;
        for (FmsInvoiceStubDetail detail : details) {
            if (detail.getAmountWithoutTax() != null) {
                amountWithoutTaxTotal = amountWithoutTaxTotal.add(detail.getAmountWithoutTax());
            }
            if (detail.getTaxAmount() != null) {
                taxAmountTotal = taxAmountTotal.add(detail.getTaxAmount());
            }
        }
        stub.setAmountWithoutTax(amountWithoutTaxTotal);
        stub.setTaxAmount(taxAmountTotal);
        // 价税合计：取Excel价税合计列按发票号码的累加值；所有行均未填写时回退明细金额+税额汇总
        if (stubWrapper.getExcelTotalAmount() != null) {
            stub.setTotalAmount(stubWrapper.getExcelTotalAmount());
        } else {
            stub.setTotalAmount(amountWithoutTaxTotal.add(taxAmountTotal));
        }

        // 初始化核销状态（负数发票不参与核销，核销字段置空）
        if (Boolean.TRUE.equals(stub.getPositiveFlag())) {
            stub.setWriteOffStatus(0); // 未核销
            stub.setWrittenOffAmount(BigDecimal.ZERO);
            stub.setUnwrittenOffAmount(stub.getTotalAmount());
        } else {
            stub.setWriteOffStatus(FmsWriteOffStatusEnum.RED_NO_WRITE_OFF.getStatus());
            stub.setWrittenOffAmount(null);
            stub.setUnwrittenOffAmount(null);
        }

        // 识别发票类型（进项/销项/其他）
        stub.setInvoiceType(resolveInvoiceType(stub.getBuyerName(), stub.getSellerName(), user.getOrgName()));

        // 初始化红冲状态（红冲状态仅正数发票有意义）
        stub.setRedReverseStatus(Boolean.TRUE.equals(stub.getPositiveFlag()) ? 0 : null);

        return stub;
    }

    private FmsInvoiceStubDetail buildInvoiceStubDetail(FmsInvoiceStubDetail detail, Long invoiceStubId, SecurityUserInfo user) {
        detail.setDetailId(IdWorker.getId());
        detail.setInvoiceStubId(invoiceStubId);
        detail.setOrgId(user.getOrgId());
        detail.setTenantId(user.getTenantId());
        return detail;
    }


    // ==================== 解析工具方法 ====================

    private Integer resolveInvoiceKind(String invoiceKind) {
        //发票票种：1.数电发票 2.数电纸质发票 3.增值税电子专用发票 4.增值税电子普通发票 5.增值税专用发票 6.增值税普通发票 7.其他票据
        if (CharSequenceUtil.equals(invoiceKind, FmsInvoiceKindEnum.E_INVOICE.getName())) {
            return FmsInvoiceKindEnum.E_INVOICE.getKind();
        }
        if (CharSequenceUtil.equals(invoiceKind, FmsInvoiceKindEnum.E_INVOICE_PAPER.getName())) {
            return FmsInvoiceKindEnum.E_INVOICE_PAPER.getKind();
        }
        if (CharSequenceUtil.equals(invoiceKind, FmsInvoiceKindEnum.VAT_E_SPECIAL.getName())) {
            return FmsInvoiceKindEnum.VAT_E_SPECIAL.getKind();
        }
        if (CharSequenceUtil.equals(invoiceKind, FmsInvoiceKindEnum.VAT_E_NORMAL.getName())) {
            return FmsInvoiceKindEnum.VAT_E_NORMAL.getKind();
        }
        if (CharSequenceUtil.equals(invoiceKind, FmsInvoiceKindEnum.VAT_PAPER_SPECIAL.getName())) {
            return FmsInvoiceKindEnum.VAT_PAPER_SPECIAL.getKind();
        }
        if (CharSequenceUtil.equals(invoiceKind, FmsInvoiceKindEnum.VAT_PAPER_NORMAL.getName())) {
            return FmsInvoiceKindEnum.VAT_PAPER_NORMAL.getKind();
        }
        if (CharSequenceUtil.equals(invoiceKind, FmsInvoiceKindEnum.OTHER.getName())) {
            return FmsInvoiceKindEnum.OTHER.getKind();
        }
        return null;
    }

    private Integer resolveInvoiceType(String buyerName, String sellerName, String orgName) {
        if (orgName.equals(buyerName)) {
            return 1; // 进项发票
        }
        if (orgName.equals(sellerName)) {
            return 2; // 销项发票
        }
        if (CharSequenceUtil.isBlank(buyerName) && CharSequenceUtil.isNotBlank(sellerName)) {
            return null;
        }
        return 3; // 其他票据
    }

    private String getExtension(String filename) {
        if (StrUtil.isBlank(filename)) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        return dot > 0 ? filename.substring(dot + 1).toLowerCase() : "";
    }

    // ==================== 基础校验 ====================

    private BaseResult<Object> basicValidate(MultipartFile excelFile, Map<Long, MultipartFile> attachmentFiles) {
        if (excelFile == null || excelFile.isEmpty()) {
            return BaseResult.ofFail(FmsErrorCode.E70957);
        }

        String excelExt = getExtension(excelFile.getOriginalFilename());
        if (!EXCEL_EXTENSIONS.contains(excelExt.toLowerCase())) {
            return BaseResult.ofFail(FmsErrorCode.E70958);
        }

        if (excelFile.getSize() > 5 * 1024 * 1024) {
            return BaseResult.ofFail(FmsErrorCode.E70959);
        }

        // 校验附件总数限制（Excel + 所有附件 ≤ 101）
        int totalFiles = 1;
        if (CollUtil.isNotEmpty(attachmentFiles)) {
            for (MultipartFile file : attachmentFiles.values()) {
                if (file == null || file.isEmpty()) {
                    continue;
                }
                String ext = getExtension(file.getOriginalFilename()).toLowerCase();
                if ("zip".equals(ext)) {
                    try {
                        totalFiles += InvoiceBatchParser.countTotalFilesInZip(file.getBytes());
                    } catch (IOException e) {
                        log.error("统计ZIP文件数失败", e);
                    }
                } else {
                    totalFiles += 1;
                }
            }
        }
        if (totalFiles > 101) {
            return BaseResult.ofFail(FmsErrorCode.E70956);
        }

        // 单个附件格式与大小校验
        if (CollUtil.isNotEmpty(attachmentFiles)) {
            for (MultipartFile file : attachmentFiles.values()) {
                if (file == null || file.isEmpty()) {
                    continue;
                }
                String attachExt = getExtension(file.getOriginalFilename()).toLowerCase();
                if (!Set.of("pdf", "ofd", "xml", "zip").contains(attachExt)) {
                    return BaseResult.ofFail(FmsErrorCode.E70960);
                }
                long limit = "zip".equals(attachExt) ? 500 * 1024 * 1024L : 50 * 1024 * 1024L;
                if (file.getSize() > limit) {
                    return BaseResult.ofFail("zip".equals(attachExt) ? FmsErrorCode.E70961 : FmsErrorCode.E70962);
                }
            }
        }

        return BaseResult.ofSuccess();
    }

    private void checkContainErrorResult(ImportProcess importProcess,
                                         List<ImportValidatorResult> irList,
                                         Map<String, String> importMessageMap) {
        if (ImportValidatorResult.containErrorResult(irList)) {
            List<ImportValidatorResult> errorList = irList.stream()
                    .filter(i -> ImportResultTypeEnum.ERROR.getValue().equals(i.getState())
                            && Objects.nonNull(i.getRowNumber()))
                    .toList();
            if (CollUtil.isNotEmpty(errorList)) {
                irList.add(ImportValidatorResult.error(
                        importMessageMap.get(ImportConstants.IMPORT_DATA_FAILED),
                        errorList.size()));
                importProcess.setImportResultList(irList);
                importProgressService.setProgress(importProcess);
            }
            throw new ServiceException(CustomerErrorCode.E26711);
        }
    }

    // ==================== 内部类 ====================

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Stub {
        private String invoiceNum;
        private String md5Code;
        private FmsInvoiceStub stub;
        private MultipartFile multipartFile;
        private List<FmsInvoiceStubDetail> details;
        private Long fileId; // 上传文件后回填，用于建立文件关联
        private Integer rowIndex; // Excel行号（1-based），用于红冲联动阶段的行级提示
        private String relatedPositiveInvoiceNum; // 负数发票从备注中解析的关联正数发票号码
        private BigDecimal excelTotalAmount; // Excel价税合计列按发票号码的累加值，所有行均未填写时为null
    }
}
