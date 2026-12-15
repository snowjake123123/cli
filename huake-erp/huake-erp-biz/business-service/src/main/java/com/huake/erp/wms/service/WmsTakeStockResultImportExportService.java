package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.util.ValidatorUtil;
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
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.ImportResultTypeEnum;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.util.ExcelUtil;
import com.huake.erp.user.util.JHCellMergeHandler;
import com.huake.erp.wms.api.dto.StocktakeInventoryDetailPageReqDto;
import com.huake.erp.wms.api.dto.StocktakeInventoryDetailPageRespDto;
import com.huake.erp.wms.api.enums.SystemBatchTypeEnum;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import com.huake.erp.wms.entity.WmsInventoryCheckBillBase;
import com.huake.erp.wms.entity.WmsInventoryCheckPdDetails;
import com.huake.erp.wms.entity.WmsInventoryCheckProduct;
import com.huake.erp.wms.vo.req.WmsInventoryCheckPdDetailsExportVo;
import com.huake.erp.wms.vo.req.WmsInventoryResultImportVo;
import com.huake.erp.wms.vo.resp.inv.WmsInventoryCheckBillRespVo;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.MessageSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_DATA_FAILED;
import static com.huake.erp.model.base.constants.ImportConstants.PRODUCT_CHINESE_NAME_ERROR;
import static com.huake.erp.model.base.constants.ImportConstants.PRODUCT_CODE_NOT_EXIST;
import static com.huake.erp.model.base.constants.ImportConstants.PRODUCT_DATA_MISSING;
import static com.huake.erp.model.base.constants.ImportConstants.PRODUCT_UNIT_NAME_ERROR;
import static com.huake.erp.model.base.constants.ImportConstants.PRODUCT_WAREHOUSE_CODE_ERROR;
import static com.huake.erp.model.base.constants.ImportConstants.PRODUCT_WAREHOUSE_CODE_TABLE_DATA_MISSING;
import static com.huake.erp.model.base.constants.ImportConstants.PRODUCT_WAREHOUSE_INFO_MISSING;
import static com.huake.erp.model.base.constants.ImportConstants.PRODUCT_WAREHOUSE_ROW_ERROR;
import static com.huake.erp.model.base.constants.ImportConstants.WAREHOUSE_CANCELLED;
import static com.huake.erp.model.base.constants.ImportConstants.WAREHOUSE_COMPLETED;
import static com.huake.erp.model.base.constants.ImportConstants.WAREHOUSE_FINISHED;
import static com.huake.erp.model.base.constants.ImportConstants.WAREHOUSE_NAME_ERROR;
import static com.huake.erp.model.base.constants.ImportConstants.WAREHOUSE_NOT_STARTED;
import static com.huake.erp.model.base.constants.ImportConstants.WAREHOUSE_POSITION_NO_INVENTORY;
import static com.huake.erp.model.base.constants.ImportConstants.WAREHOUSE_SUBMITTED;

@Slf4j
@Service
public class WmsTakeStockResultImportExportService {

    @Resource
    private WmsTakeStockBillService billService;
    @Resource
    private WmsTakeStockResultService resultService;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private DataSourceTransactionManager transactionManager;

    @Resource
    private DefaultTransactionDefinition def;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private WmsBatchSwitchService batchSwitchService;
    @Resource
    private ImportMessageConverter importMessageConverter;
    @Resource
    private ImportProgressService importProgressService;
    @Resource
    private RemoteWmsQueryService remoteWmsQueryService;
    @Resource
    private MessageSource messageSource;

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> resultImport(MultipartFile file, Long id) {
        ImportProcess importProcess = importProgressService.start();
        List<ImportValidatorResult> irList = new ArrayList<>();
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(WmsInventoryResultImportVo.class);
        importVo.setDataRowIndex(3);
        importVo.setHeadRowIndex(3);
        boolean batchManagementEnabled = batchSwitchService.enabled();
        List<WmsInventoryResultImportVo> dataList;
        importVo.setFileName(file.getOriginalFilename());
        dataList = ExcelImportUtil.read(file, importVo);
        if (CollUtil.isEmpty(dataList)) {
            return BaseResult.ofFail(CommonErrorCode.IMPORT_TEMPLATE_IS_ABNORMAL);
        }
        // 批次关闭时忽略批次模板中的三列，按仓位维度匹配盘点明细。
        if (!batchManagementEnabled) {
            dataList.forEach(row -> {
                row.setSystemBatchNo(null);
                row.setExternalBatchNo(null);
                row.setBatchSourceType(null);
            });
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        BaseResult<WmsInventoryCheckBillRespVo> baseResult = billService.findById(id);
        if (Objects.isNull(baseResult) || !baseResult.isSuccess()) {
            return BaseResult.ofFail(CommonErrorCode.INVENTORY_CHECK_FORM_DOES_NOT_EXIST);
        }
        WmsInventoryCheckBillRespVo billRespVo = baseResult.getData();
        if (billRespVo.getCheckerInfos().stream().noneMatch(c -> c.getCheckerId().equals(user.getUserId()))) {
            return BaseResult.ofFail(WmsErrorCode.E44430);
        }
        Set<Object> keys = RedisUtil.getKeys(RedisLockKeyEnum.TAKE_STOCK_PRODUCT.getRealKey(id), RedisUtil.LikeType.AFTER);
        if (CollUtil.isNotEmpty(keys)) {
            return BaseResult.ofFail(CommonErrorCode.THERE_ARE_PRODUCTS_BEING_INVENTORIED);
        }
        List<WmsInventoryCheckPdDetails> checkPdDetails = pdDetails(billRespVo.getProductInfos(),
                billRespVo.getCheckBillBase().getWarehouseId(), user);
        if (CollUtil.isEmpty(checkPdDetails)) {
            return BaseResult.ofFail(WmsErrorCode.E44436);
        }
        importProcess.setProcessWithResult(20, Lists.newArrayList());
        importProgressService.setProgress(importProcess);
        // 加锁
        String processKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(),
                "check", user.getOrgId()) + id;
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        Map<String, String> importMessageMap = importMessageConverter.getMessage();
        Locale locale = UserLocaleContextHolder.getLocale();
        //拿到锁就执行
        if (Boolean.TRUE.equals(tryLock)) {
            threadPoolTaskExecutor.execute(() -> {
                TransactionStatus status = transactionManager.getTransaction(def);
                try {
                    HuakeSecurityContextHolder.setContext(user);
                    UserLocaleContextHolder.setLocale(locale);
                    doImport(importProcess, irList, dataList, checkPdDetails, billRespVo, user, importMessageMap);
                    importProcess.setImportStatus(true);
                    importProcess.setProgress(100.0);
                    importProgressService.setProgress(importProcess);
                    transactionManager.commit(status);
                } catch (ServiceException e) {
                    log.error("盘点结果导入异常", e);
                    transactionManager.rollback(status);
                    irList.add(ImportValidatorResult.error(importMessageConverter.convertMessage(e.getResultCode(), locale)));
                } catch (Exception e) {
                    throw new ServiceException(e);
                } finally {
                    HuakeSecurityContextHolder.clearContext();
                    UserLocaleContextHolder.clear();
                    RedisUtil.unlock(processKey, 1);
                    importProgressService.endProgress(importProcess);
                }
            });
        } else {
            //没有拿到锁就返回
            return BaseResult.ofFail(CommonErrorCode.IMPORT_UN_FINISHED);
        }
        return BaseResult.ofSuccess(importProcess);
    }

    private void doImport(ImportProcess importProcess,
                          List<ImportValidatorResult> irList,
                          List<WmsInventoryResultImportVo> dataList,
                          List<WmsInventoryCheckPdDetails> checkPdDetails,
                          WmsInventoryCheckBillRespVo billRespVo,
                          SecurityUserInfo user, Map<String, String> importMessageMap) {
        WmsInventoryCheckBillBase checkBillBase = billRespVo.getCheckBillBase();
        List<WmsInventoryCheckProduct> productInfos = billRespVo.getProductInfos();
        List<WmsInventoryCheckPdDetails> updateDetailsList = validParam(irList, dataList, checkPdDetails,
                checkBillBase, productInfos, user, importMessageMap);
        //  导入数据存在报错信息
        if (ImportValidatorResult.containErrorResult(irList)) {
            List<ImportValidatorResult> validatorResultList = irList.stream().filter(i -> i.getState() ==
                    ImportResultTypeEnum.ERROR.getValue() && Objects.nonNull(i.getRowNumber())).toList();
            if (CollUtil.isNotEmpty(validatorResultList)) {
                irList.add(ImportValidatorResult.error(importMessageMap.get(IMPORT_DATA_FAILED), validatorResultList.size()));
            }
            importProcess.setProcessWithResult(50, irList);
            importProgressService.setProgress(importProcess);
            throw new ServiceException(WmsErrorCode.E44428);
        }
        importProcess.setProcessWithResult(50, irList);
        importProgressService.setProgress(importProcess);
        if (CollUtil.isNotEmpty(updateDetailsList)) {
            Map<Long, List<WmsInventoryCheckPdDetails>> detailMap = updateDetailsList.stream()
                    .collect(Collectors.groupingBy(WmsInventoryCheckPdDetails::getCheckProductId));
            resultService.batchEdit(detailMap);

        }
        importProcess.setProcessWithResult(100, irList);
        importProgressService.setProgress(importProcess);
    }

    private List<WmsInventoryCheckPdDetails> validParam(List<ImportValidatorResult> irList,
                                                        List<WmsInventoryResultImportVo> dataList,
                                                        List<WmsInventoryCheckPdDetails> checkPdDetails,
                                                        WmsInventoryCheckBillBase checkBillBase,
                                                        List<WmsInventoryCheckProduct> productInfos,
                                                        SecurityUserInfo user, Map<String, String> importMessageMap) {
        if (checkBillBase.getIsFinish() == 2) {
            irList.add(ImportValidatorResult.error(importMessageMap.get(WAREHOUSE_FINISHED)));
            return null;
        }
        if (checkBillBase.getIsFinish() == 0) {
            irList.add(ImportValidatorResult.error(importMessageMap.get(WAREHOUSE_NOT_STARTED)));
            return null;
        }
        if (checkBillBase.getCheckState() == 4) {
            irList.add(ImportValidatorResult.error(importMessageMap.get(WAREHOUSE_CANCELLED)));
            return null;
        }
        if (checkBillBase.getCheckState() == 2) {
            irList.add(ImportValidatorResult.error(importMessageMap.get(WAREHOUSE_SUBMITTED)));
            return null;
        }
        if (checkBillBase.getCheckState() == 3) {
            irList.add(ImportValidatorResult.error(importMessageMap.get(WAREHOUSE_COMPLETED)));
            return null;
        }
        for (WmsInventoryCheckPdDetails checkPdDetail : checkPdDetails) {
            // 如果盘点仓位id为0 且 仓位编码为空，则默认为 "-" 适配导入
            if (Objects.equals(checkPdDetail.getPositionId(), CommonConstants.ZERO_LONG) && CharSequenceUtil.isBlank(checkPdDetail.getPositionCode())) {
                checkPdDetail.setPositionCode("-");
            }
        }
        Map<String, List<WmsInventoryResultImportVo>> dataGroupByPdCodeMap = dataList.stream()
                .collect(Collectors.groupingBy(WmsInventoryResultImportVo::getSkuPdCode));
        Map<Long, List<WmsInventoryCheckPdDetails>> detailsGroupByPdCodeMap = checkPdDetails.stream()
                .collect(Collectors.groupingBy(WmsInventoryCheckPdDetails::getCheckProductId));
        productInfos.forEach(p -> {
            List<WmsInventoryCheckPdDetails> exists = detailsGroupByPdCodeMap.get(p.getId());
            List<WmsInventoryResultImportVo> imports = dataGroupByPdCodeMap.get(p.getSkuPdCode());
            if (CollUtil.isEmpty(imports)) {
                irList.add(ImportValidatorResult.error(importMessageMap.get(PRODUCT_WAREHOUSE_INFO_MISSING), p.getSkuPdCode()));
                return;
            }
            if (CollUtil.isEmpty(exists)) {
                irList.add(ImportValidatorResult.error(importMessageMap.get(PRODUCT_DATA_MISSING), p.getSkuPdCode()));
                return;
            }
            if (exists.size() != imports.size()) {
                irList.add(ImportValidatorResult.error(importMessageMap.get(PRODUCT_WAREHOUSE_ROW_ERROR), p.getSkuPdCode()));
            }
            List<String> existCode = exists.stream().map(WmsInventoryCheckPdDetails::getPositionCode).filter(Objects::nonNull).toList();
            List<String> importCode = imports.stream().map(WmsInventoryResultImportVo::getPositionCode).filter(Objects::nonNull).toList();
            Collection<String> needless = CollUtil.subtract(importCode, existCode);
            if (CollUtil.isNotEmpty(needless)) {
                irList.add(ImportValidatorResult.error(importMessageMap.get(PRODUCT_WAREHOUSE_CODE_ERROR), p.getSkuPdCode(), needless));
            }
            Collection<String> need = CollUtil.subtract(existCode, importCode);
            if (CollUtil.isNotEmpty(need)) {
                irList.add(ImportValidatorResult.error(importMessageMap.get(PRODUCT_WAREHOUSE_CODE_TABLE_DATA_MISSING), p.getSkuPdCode(), need));
            }
        });
        Map<String, WmsInventoryCheckPdDetails> detailsMap = checkPdDetails.stream()
                .collect(Collectors.toMap(p -> detailUniqueKey(p.getCheckProductId(), p.getPositionCode(),
                        p.getSystemBatchNo(), p.getBatchSourceType(), p.getExternalBatchNo()), Function.identity(), (o, o2) -> o2));
        // 导出模板批次来源类型列为国际化名称，导入先反查回类型编码再参与明细唯一键匹配
        Map<String, Integer> batchSourceTypeIndex = batchSourceTypeTextIndex();
        Map<String, WmsInventoryCheckProduct> pdMap = productInfos.stream()
                .collect(Collectors.toMap(WmsInventoryCheckProduct::getSkuPdCode, Function.identity(), (o, o2) -> o2));
        List<WmsInventoryCheckPdDetails> updateDetailsList = new LinkedList<>();
        for (WmsInventoryResultImportVo data : dataList) {
            if (Objects.isNull(data.getCheckAmount())) {
                data.setCheckAmount(BigDecimal.ZERO);
            }
            ImportValidatorResult importValidatorResult = new ImportValidatorResult();
            List<ImportResult> results = new ArrayList<>();
            importValidatorResult.setRowNumber(data.getRowIndex());
            importValidatorResult.setCode(data.getSkuPdCode());
            List<ImportResult> validate = ValidatorUtil.validate(data);
            if (CollUtil.isNotEmpty(validate)) {
                results.addAll(validate);
            }
            if (!pdMap.containsKey(data.getSkuPdCode())) {
                results.add(ImportResult.error(importMessageMap.get(PRODUCT_CODE_NOT_EXIST), data.getSkuPdCode()));
            }
            if (ImportResult.containErrorResult(results)) {
                importValidatorResult.setResults(results);
                irList.add(importValidatorResult);
                continue;
            }
            WmsInventoryCheckProduct product = pdMap.get(data.getSkuPdCode());
            if (!CharSequenceUtil.equals(checkBillBase.getWarehouseName(), data.getWarehouseName())) {
                results.add(ImportResult.error(importMessageMap.get(WAREHOUSE_NAME_ERROR)));
            }
            if (!CharSequenceUtil.equals(product.getPdCnName(), data.getPdCnName())) {
                results.add(ImportResult.error(importMessageMap.get(PRODUCT_CHINESE_NAME_ERROR), data.getPdCnName()));
            }
            if (!CharSequenceUtil.equals(product.getMeterUnitName(), data.getMeterUnitName())) {
                results.add(ImportResult.error(importMessageMap.get(PRODUCT_UNIT_NAME_ERROR), data.getMeterUnitName()));
            }
            Integer batchSourceType = resolveBatchSourceType(data.getBatchSourceType(), batchSourceTypeIndex);
            if (!detailsMap.containsKey(detailUniqueKey(product.getId(), data.getPositionCode(),
                    data.getSystemBatchNo(), batchSourceType, data.getExternalBatchNo()))) {
                results.add(ImportResult.error(importMessageMap.get(WAREHOUSE_POSITION_NO_INVENTORY),
                        data.getPositionCode()));
            }
            if (ImportResult.containErrorResult(results)) {
                importValidatorResult.setResults(results);
                irList.add(importValidatorResult);
                continue;
            }
            WmsInventoryCheckPdDetails details = detailsMap.get(detailUniqueKey(product.getId(), data.getPositionCode(),
                    data.getSystemBatchNo(), batchSourceType, data.getExternalBatchNo()));
            details.setCheckAmount(data.getCheckAmount());
            details.setRemark(data.getRemark());
            if (CharSequenceUtil.isBlank(details.getPositionCode())) {
                details.setPositionCode(StrPool.DASHED);
            }
            details.setCheckerId(user.getUserId());
            details.setCheckerName(user.getRealName());
            updateDetailsList.add(details);
            importValidatorResult.setResults(results);
            if (CollUtil.isNotEmpty(results)) {
                irList.add(importValidatorResult);
            }
        }
        return updateDetailsList;
    }

    /**
     * 明细唯一键：产品信息主键 + 仓位编码 + 系统批次号 + 批次来源类型 + 外部批次号
     *
     * @param checkProductId 产品信息主键id
     * @param positionCode   仓位编码
     * @param systemBatchNo  系统批次号
     * @param batchSourceType 批次来源类型
     * @param externalBatchNo 外部批次号
     * @return 明细唯一键
     */
    private String detailUniqueKey(Long checkProductId, String positionCode, String systemBatchNo,
                                   Integer batchSourceType, String externalBatchNo) {
        return checkProductId + ":" + CharSequenceUtil.nullToEmpty(positionCode) + ":"
                + CharSequenceUtil.nullToEmpty(systemBatchNo) + ":" + Objects.toString(batchSourceType, "")
                + ":" + CharSequenceUtil.nullToEmpty(externalBatchNo);
    }

    /**
     * 按批次来源类型编码翻译国际化名称。
     * <p>落库的批次来源名称是懒生成时 WMS 按当时语言返回的快照，切换语言后快照不再匹配，
     * 因此导出统一以类型编码为准重新翻译；类型编码缺失的历史行保留快照名称兜底。
     *
     * @param batchSourceType 批次来源类型编码
     * @param snapshot        落库批次来源名称快照
     * @return 国际化名称，编码与快照均缺失时返回 null
     */
    private String batchSourceTypeLabel(Integer batchSourceType, String snapshot) {
        SystemBatchTypeEnum batchType = SystemBatchTypeEnum.fromCode(batchSourceType);
        if (batchType == null) {
            return snapshot;
        }
        return messageSource.getMessage(batchType.getI18nKey(), null, batchType.getDescription(),
                UserLocaleContextHolder.getLocale());
    }

    /**
     * 构建批次来源类型文案到类型编码的反查索引。
     * <p>导出模板该列为国际化名称，导入按当前登录语言、中文、英文与中文兜底文案反查，
     * 覆盖导出与导入用户语言不一致的回传场景。
     *
     * @return 文案到类型编码的映射
     */
    private Map<String, Integer> batchSourceTypeTextIndex() {
        Locale locale = UserLocaleContextHolder.getLocale();
        List<Locale> locales = Arrays.asList(locale, Locale.SIMPLIFIED_CHINESE, Locale.ENGLISH);
        Map<String, Integer> index = new HashMap<>();
        for (SystemBatchTypeEnum batchType : SystemBatchTypeEnum.values()) {
            index.put(batchType.getDescription(), batchType.getCode());
            for (Locale candidate : locales) {
                index.put(messageSource.getMessage(batchType.getI18nKey(), null,
                        batchType.getDescription(), candidate), batchType.getCode());
            }
        }
        return index;
    }

    /**
     * 解析导入行的批次来源类型：空文本返回 null；数字文本兼容历史模板按编码直取；
     * 其余按国际化文案反查，无法识别返回 null（行级以仓位无库存校验拦截）。
     *
     * @param text  导入单元格文本
     * @param index 文案反查索引
     * @return 批次来源类型编码
     */
    private Integer resolveBatchSourceType(String text, Map<String, Integer> index) {
        if (CharSequenceUtil.isBlank(text)) {
            return null;
        }
        String value = text.trim();
        if (NumberUtil.isNumber(value)) {
            try {
                return new BigDecimal(value).intValueExact();
            } catch (ArithmeticException e) {
                return null;
            }
        }
        return index.get(value);
    }

    @SneakyThrows
    @Transactional(rollbackFor = Exception.class)
    public void resultExport(Long id, HttpServletResponse response) {
        ExcelUtil.setMetaData(response);
        boolean batchManagementEnabled = batchSwitchService.enabled();
        List<WmsInventoryCheckPdDetailsExportVo> result = getWmsInventoryCheckPdDetailsExportVos(id,
                batchManagementEnabled);
        //头策略
        WriteCellStyle headWriteCellStyle = new WriteCellStyle();
        //设置 水平居中
        headWriteCellStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
        //设置 垂直居中
        headWriteCellStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        //内容策略
        WriteCellStyle contentWriteCellStyle = new WriteCellStyle();
        //设置 水平居中
        contentWriteCellStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
        //设置 垂直居中
        contentWriteCellStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        //细实线
        contentWriteCellStyle.setBorderLeft(BorderStyle.THIN);
        contentWriteCellStyle.setBorderTop(BorderStyle.THIN);
        contentWriteCellStyle.setBorderRight(BorderStyle.THIN);
        contentWriteCellStyle.setBorderBottom(BorderStyle.THIN);
        //自动换行
        contentWriteCellStyle.setWrapped(true);
        HorizontalCellStyleStrategy horizontalCellStyleStrategy = new HorizontalCellStyleStrategy(headWriteCellStyle, contentWriteCellStyle);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (InputStream template = new ClassPathResource("templates/inventoryImportExportExcel.xlsx").getInputStream()) {
            ExcelWriter excelWriter = EasyExcelFactory.write(output)
                    .registerWriteHandler(horizontalCellStyleStrategy)
                    .registerWriteHandler(new JHCellMergeHandler(0, WmsInventoryCheckPdDetailsExportVo.class))
                    .withTemplate(template)
                    .excelType(ExcelTypeEnum.XLSX)
                    .build();
            ExcelUtil.writeSheet(excelWriter, NumberConstants.ZERO, NumberConstants.ZERO, result);
            excelWriter.finish();
        }
        byte[] content = batchManagementEnabled ? output.toByteArray() : hideBatchColumns(output.toByteArray());
        response.getOutputStream().write(content);
        response.getOutputStream().flush();
        response.getOutputStream().close();
    }

    @NotNull
    private List<WmsInventoryCheckPdDetailsExportVo> getWmsInventoryCheckPdDetailsExportVos(Long id,
                                                                                            boolean batchManagementEnabled) {
        SecurityUserInfo user = SecurityUtil.getUser();        BaseResult<WmsInventoryCheckBillRespVo> baseResult = billService.findById(id);
        if (Objects.isNull(baseResult) || !baseResult.isSuccess()) {
            throw new ServiceException(WmsErrorCode.E44429);
        }
        WmsInventoryCheckBillRespVo billRespVo = baseResult.getData();
        if (billRespVo.getCheckerInfos().stream().noneMatch(c -> c.getCheckerId().equals(user.getUserId()))) {
            throw new ServiceException(WmsErrorCode.E44430);
        }
        WmsInventoryCheckBillBase checkBillBase = billRespVo.getCheckBillBase();
        if (checkBillBase.getIsFinish() == 2) {
            throw new ServiceException(WmsErrorCode.E44431);
        }
        if (checkBillBase.getIsFinish() == 0) {
            throw new ServiceException(WmsErrorCode.E44432);
        }
        if (checkBillBase.getCheckState() == 4) {
            throw new ServiceException(WmsErrorCode.E44433);
        }
        if (checkBillBase.getCheckState() == 2) {
            throw new ServiceException(WmsErrorCode.E44434);
        }
        if (checkBillBase.getCheckState() == 3) {
            throw new ServiceException(WmsErrorCode.E44435);
        }
        List<WmsInventoryCheckProduct> productInfos = billRespVo.getProductInfos();
        Map<Long, WmsInventoryCheckProduct> checkProductMap = productInfos.stream()
                .collect(Collectors.toMap(WmsInventoryCheckProduct::getId, Function.identity()));
        List<WmsInventoryCheckPdDetails> checkPdDetails = pdDetails(productInfos, checkBillBase.getWarehouseId(), user);
        if (CollUtil.isEmpty(checkPdDetails)) {
            throw new ServiceException(WmsErrorCode.E44436);
        }
        Boolean inventoryBookVolumeCanBeViewed = sysParamSettingService.getBooleanValue(
                SysParamKeyEnum.INVENTORY_BOOK_VOLUME_CAN_BE_VIEWED, user.getOrgId());
        List<WmsInventoryCheckPdDetailsExportVo> result = new ArrayList<>(checkPdDetails.size());
        checkPdDetails.forEach(d -> {
            WmsInventoryCheckProduct product = checkProductMap.get(d.getCheckProductId());
            WmsInventoryCheckPdDetailsExportVo vo = new WmsInventoryCheckPdDetailsExportVo();
            vo.setPdCode(product.getPdCode());
            vo.setSkuPdCode(product.getSkuPdCode());
            vo.setPdCnName(product.getPdCnName());
            vo.setPdCnModel(product.getPdCnModel());
            vo.setSpecsCnName(product.getSpecsCnName());
            vo.setWarehouseName(checkBillBase.getWarehouseName());
            vo.setPositionCode(d.getPositionCode());
            if (CharSequenceUtil.isBlank(d.getPositionCode())) {
                vo.setPositionCode(StrPool.DASHED);
            }
            if (batchManagementEnabled) {
                vo.setSystemBatchNo(d.getSystemBatchNo());
                vo.setExternalBatchNo(d.getExternalBatchNo());
                // 批次来源类型导出国际化名称，不落原始类型编码
                vo.setBatchSourceType(batchSourceTypeLabel(d.getBatchSourceType(), d.getBatchSource()));
            }
            vo.setBookAmount(Objects.nonNull(d.getBookAmount()) ? d.getBookAmount().stripTrailingZeros().toPlainString() : null);
            if (Boolean.FALSE.equals(inventoryBookVolumeCanBeViewed)) {
                vo.setBookAmount(null);
            }
            vo.setCheckAmount(Objects.nonNull(d.getCheckAmount()) ? d.getCheckAmount().stripTrailingZeros().toPlainString() : null);
            vo.setMeterUnitName(product.getMeterUnitName());
            vo.setRemark(d.getRemark());
            result.add(vo);
        });
        return result;
    }

    /**
     * 批次关闭时隐藏最终工作簿中的三列，避免 EasyExcel 重写模板时丢失隐藏状态。
     *
     * @param source 原始导出工作簿
     * @return 隐藏批次列后的工作簿
     */
    private byte[] hideBatchColumns(byte[] source) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(source));
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.getSheetAt(0);
            sheet.setColumnHidden(6, true);
            sheet.setColumnHidden(7, true);
            sheet.setColumnHidden(8, true);
            workbook.write(output);
            return output.toByteArray();
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public List<WmsInventoryCheckPdDetails> pdDetails(List<WmsInventoryCheckProduct> products,
                                                      Long warehouseId, SecurityUserInfo user) {
        List<WmsInventoryCheckPdDetails> pdDetails = resultService
                .list(new LambdaQueryWrapper<WmsInventoryCheckPdDetails>()
                        .in(WmsInventoryCheckPdDetails::getCheckProductId, products.stream().map(WmsInventoryCheckProduct::getId).toList()));
        Map<Long, List<WmsInventoryCheckPdDetails>> existMap = pdDetails.stream().collect(Collectors.groupingBy(WmsInventoryCheckPdDetails::getCheckProductId));
        List<WmsInventoryCheckPdDetails> checkPdDetails = new LinkedList<>();
        List<WmsInventoryCheckPdDetails> addList = new LinkedList<>();
        boolean batchEnabled = batchSwitchService.enabled();
        products.forEach(p -> {
            if (existMap.containsKey(p.getId())) {
                List<WmsInventoryCheckPdDetails> existing = existMap.get(p.getId());
                boolean hasBatchRows = existing.stream().anyMatch(detail ->
                        CharSequenceUtil.isNotBlank(detail.getSystemBatchNo()));
                if (batchEnabled && !hasBatchRows) {
                    List<WmsInventoryCheckPdDetails> generated = generatePdDetails(p, warehouseId, user);
                    if (CollUtil.isNotEmpty(generated)) {
                        resultService.remove(new LambdaQueryWrapper<WmsInventoryCheckPdDetails>()
                                .eq(WmsInventoryCheckPdDetails::getCheckProductId, p.getId()));
                        checkPdDetails.addAll(generated);
                        addList.addAll(generated);
                        return;
                    }
                }
                List<WmsInventoryCheckPdDetails> merged = !batchEnabled ? mergeByPosition(existing) : existing;
                if (merged.size() < existing.size()) {
                    resultService.remove(new LambdaQueryWrapper<WmsInventoryCheckPdDetails>()
                            .eq(WmsInventoryCheckPdDetails::getCheckProductId, p.getId()));
                    resultService.batchInsert(p.getId(), merged);
                    checkPdDetails.addAll(merged);
                } else {
                    // 已有明细不重新查询覆盖
                    checkPdDetails.addAll(existing);
                }
                return;
            }
            // 首次懒生成：按仓位+系统批次+外部批次分页读取 WMS 账面明细并落库
            List<WmsInventoryCheckPdDetails> generated = generatePdDetails(p, warehouseId, user);
            // 未启用批次管理时按仓位聚合，不按批次拆行、不写批次字段
            if (!batchEnabled) {
                generated = mergeByPosition(generated);
            }
            checkPdDetails.addAll(generated);
            addList.addAll(generated);
        });
        if (CollUtil.isNotEmpty(addList)) {
            resultService.saveBatch(addList);
        }
        return checkPdDetails;
    }

    /**
     * 未启用批次管理时，把 WMS 仓位+批次行按仓位聚合为一行（账面数量求和、批次字段留空）
     *
     * @param rows WMS 仓位批次行
     * @return 按仓位聚合后的明细行
     */
    private List<WmsInventoryCheckPdDetails> mergeByPosition(List<WmsInventoryCheckPdDetails> rows) {
        Map<Long, WmsInventoryCheckPdDetails> merged = new LinkedHashMap<>();
        for (WmsInventoryCheckPdDetails row : rows) {
            WmsInventoryCheckPdDetails target = merged.get(row.getPositionId());
            if (target == null) {
                WmsInventoryCheckPdDetails copy = new WmsInventoryCheckPdDetails();
                // 聚合仅去除批次维度，保留商品关联及仓库、组织归属，供导入导出匹配和落库使用。
                copy.setCheckProductId(row.getCheckProductId());
                copy.setWarehouseId(row.getWarehouseId());
                copy.setOrgId(row.getOrgId());
                copy.setTenantId(row.getTenantId());
                copy.setPositionId(row.getPositionId());
                copy.setPositionCode(row.getPositionCode());
                copy.setBookAmount(row.getBookAmount());
                copy.setCheckAmount(row.getCheckAmount());
                copy.setRemark(row.getRemark());
                merged.put(row.getPositionId(), copy);
            } else {
                target.setBookAmount(addNullSafe(target.getBookAmount(), row.getBookAmount()));
                target.setCheckAmount(addNullSafe(target.getCheckAmount(), row.getCheckAmount()));
                if (CharSequenceUtil.isNotBlank(row.getRemark())
                        && (CharSequenceUtil.isBlank(target.getRemark()) || !target.getRemark().contains(row.getRemark()))) {
                    target.setRemark(CharSequenceUtil.isBlank(target.getRemark())
                            ? row.getRemark() : target.getRemark() + "；" + row.getRemark());
                }
            }
        }
        return new ArrayList<>(merged.values());
    }

    private BigDecimal addNullSafe(BigDecimal left, BigDecimal right) {
        if (left == null) {
            return right;
        }
        return right == null ? left : left.add(right);
    }

    /**
     * 按仓位+系统批次+外部批次分页读取 WMS 账面明细
     *
     * @param product     计划产品
     * @param warehouseId 盘点仓库id
     * @param user        当前用户
     * @return 仓位批次账面明细
     */
    private List<WmsInventoryCheckPdDetails> generatePdDetails(WmsInventoryCheckProduct product,
                                                               Long warehouseId, SecurityUserInfo user) {
        List<WmsInventoryCheckPdDetails> generated = new LinkedList<>();
        long pageNum = 1;
        Page<StocktakeInventoryDetailPageRespDto> page;
        do {
            StocktakeInventoryDetailPageReqDto request = new StocktakeInventoryDetailPageReqDto();
            request.setOrgId(user.getOrgId());
            request.setWarehouseId(warehouseId);
            request.setPdId(product.getPdId());
            request.setSkuPdId(product.getSkuPdId());
            request.setPageNum(pageNum);
            request.setPageSize((long) NumberConstants.TWO_HUNDRED);
            BaseResult<Page<StocktakeInventoryDetailPageRespDto>> remoteResult =
                    remoteWmsQueryService.stocktakeInventoryDetailPage(request);
            if (remoteResult == null || !remoteResult.isSuccess()) {
                throw new ServiceException(remoteResult == null ? WmsErrorCode.E44437 : remoteResult.errorCode());
            }
            page = remoteResult.getData();
            page.getRecords().forEach(row -> {
                WmsInventoryCheckPdDetails inventoryCheckPdDetails = new WmsInventoryCheckPdDetails();
                inventoryCheckPdDetails.setCheckProductId(product.getId());
                inventoryCheckPdDetails.setPositionId(row.getPositionId());
                inventoryCheckPdDetails.setPositionCode(CharSequenceUtil.isBlank(row.getPositionCode())
                        ? StrPool.DASHED : row.getPositionCode());
                inventoryCheckPdDetails.setWarehouseId(row.getWarehouseId());
                inventoryCheckPdDetails.setSystemBatchNo(row.getSystemBatchNo());
                inventoryCheckPdDetails.setExternalBatchNo(row.getExternalBatchNo());
                inventoryCheckPdDetails.setExternalBatchKey(row.getExternalBatchKey());
                inventoryCheckPdDetails.setProductionDate(row.getProductionDate());
                inventoryCheckPdDetails.setExpiryDate(row.getExpiryDate());
                inventoryCheckPdDetails.setBatchSource(row.getBatchSource());
                inventoryCheckPdDetails.setBatchSourceType(row.getBatchSourceType());
                inventoryCheckPdDetails.setBookAmount(row.getBookQty());
                inventoryCheckPdDetails.setOrgId(user.getOrgId());
                inventoryCheckPdDetails.setTenantId(user.getTenantId());
                generated.add(inventoryCheckPdDetails);
            });
            pageNum = pageNum + 1;
        } while (pageNum <= page.getPages());
        return generated;
    }
}
