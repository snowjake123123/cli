package com.huake.erp.wms.service.inv;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.service.imports.BizImportBatchService;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.entity.BizImportBatch;
import com.huake.erp.common.entity.BizImportBatchRecord;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.HuakePingYinUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.ImportResultTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.service.wms.InventorySkuSnapshotAssembler;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.api.dto.InboundBillInfoDto;
import com.huake.erp.wms.api.dto.InboundBillProductInfoDto;
import com.huake.erp.wms.api.dto.InboundExternalBatchItemDto;
import com.huake.erp.wms.api.dto.InboundPositionItemDto;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmItemRespDto;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmReqDto;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmRespDto;
import com.huake.erp.wms.api.dto.InboundReceiptItemDto;
import com.huake.erp.wms.api.dto.InventorySkuSnapshotItemDto;
import com.huake.erp.wms.api.dto.WarehouseBatchSyncItemDto;
import com.huake.erp.wms.api.dto.WarehouseBatchSyncReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.api.enums.InboundBatchResolveMode;
import com.huake.erp.wms.api.feign.RemoteWmsOperateService;
import com.huake.erp.wms.api.feign.RemoteWmsWarehouseService;
import com.huake.erp.wms.dao.WmsInitialImportRecordMapper;
import com.huake.erp.wms.entity.WmsInitialImportRecord;
import com.huake.erp.wms.util.ImportProcessExcelWriteUtil;
import com.huake.erp.wms.vo.req.WmsInvIbdParam;
import com.huake.erp.wms.vo.req.WmsInvPos;
import com.huake.erp.wms.vo.resp.inv.WmsInvImportVo;
import com.huake.erp.wms.vo.resp.inv.WmsJiuFireInvImportVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.jetbrains.annotations.NotNull;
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
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.model.base.constants.ImportConstants.IMPORT_DATA_FAILED;
import static com.huake.erp.model.base.constants.ImportConstants.INVENTORY_QUANTITY_NOT_ZERO;
import static com.huake.erp.model.base.constants.ImportConstants.INVENTORY_QUANTITY_ZERO;
import static com.huake.erp.model.base.constants.ImportConstants.INVENTORY_SUM_ZERO;
import static com.huake.erp.model.base.constants.ImportConstants.WAREHOUSE_NOT_EXIST_AUTO_CREATE;

/**
 * 库存导入服务
 *
 * @author wangkai
 * @since 2023-09-14
 */
@Slf4j
@Service("wmsInvImportService")
public class WmsInvImportService {
    @Resource
    private ImportMessageConverter importMessageConverter;
    @Resource
    private SysWarehouseService sysWarehouseService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private BizImportBatchService importBatchService;
    @Resource
    private DataSourceTransactionManager dataSourceTransactionManager;
    @Resource
    private TransactionDefinition transactionDefinition;
    @Resource
    private ImportProcessExcelWriteUtil excelExportUtil;
    @Resource
    private ImportProgressService importProgressService;
    @Resource
    private RemoteWmsOperateService remoteWmsOperateService;
    @Resource
    private RemoteWmsWarehouseService remoteWmsWarehouseService;
    @Resource
    private InventorySkuSnapshotAssembler inventorySkuSnapshotAssembler;
    @Resource
    private WmsOpeningCostBaselineService openingCostBaselineService;
    @Resource
    private WmsInitialImportRecordMapper initialImportRecordMapper;

    private static void checkPdInfo(Map<String, PdInfoSku> pdSkuMap, Map<String, List<WmsJiuFireInvImportVo>> pdDuplicateMap, WmsJiuFireInvImportVo importVo, List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(importVo.getPdSkuCode())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.SKU_CODE_NOT_EMPTY)));
        }
        if (CharSequenceUtil.isNotBlank(importVo.getPdSkuCode())) {
            if (!pdSkuMap.containsKey(importVo.getPdSkuCode())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.SKU_CODE_NOT_EXIST), importVo.getPdSkuCode()));
            }
            String duplicateKey = importVo.getPdSkuCode() + importVo.getWarehouseName();
            if (pdDuplicateMap.containsKey(duplicateKey)) {
                List<WmsJiuFireInvImportVo> wmsJiuFireInvImportVos = pdDuplicateMap.get(duplicateKey);
                Set<Integer> rowIndexes = wmsJiuFireInvImportVos.stream().map(WmsJiuFireInvImportVo::getRowIndex).collect(Collectors.toSet());
                rowIndexes.remove(importVo.getRowIndex());
                if (CollUtil.isNotEmpty(rowIndexes)) {
                    String rowIndexStr = CollUtil.join(rowIndexes, ",");
                    results.add(ImportResult.error(importMessageMap.get(ImportConstants.SKU_CODE_DUPLICATE), importVo.getPdSkuCode(), rowIndexStr));
                }
            }
        }
    }

    private static void checkPrice(WmsJiuFireInvImportVo importVo, List<ImportResult> results, Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(importVo.getPriceStr())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.INBOUND_PRICE_NOT_EMPTY)));
        } else {
            try {
                BigDecimal price = new BigDecimal(importVo.getPriceStr());
                if (NumberUtil.isGreater(BigDecimal.ZERO, price)) {
                    results.add(ImportResult.error(importMessageMap.get(ImportConstants.INBOUND_PRICE_NOT_NEGATIVE)));
                }
            } catch (Exception e) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.INBOUND_PRICE_ONLY_NUMBER)));
            }
        }
    }

    @NotNull
    private static Map<String, WmsInvIbdParam> buildInvIbdParamMap(List<WmsJiuFireInvImportVo> dataList, Map<String, PdInfoSku> pdSkuMap, List<SysWarehouse> warehouseList) {
        //插入数据库操作
        Map<String, Long> warehouseMap = warehouseList.stream().collect(Collectors.toMap(SysWarehouse::getWarehouseName, SysWarehouse::getWarehouseId));
        Map<String, WmsInvIbdParam> ibdParamMap = new HashMap<>();
        dataList.forEach(d ->

        {
            BigDecimal invCount = new BigDecimal(d.getInvCountStr());
            if (pdSkuMap.containsKey(d.getPdSkuCode()) && !NumberUtil.equals(invCount, BigDecimal.ZERO)) {
                WmsInvIbdParam iip = new WmsInvIbdParam();
                PdInfoSku pdInfoSku = pdSkuMap.get(d.getPdSkuCode());
                iip.setPdId(pdInfoSku.getPdId());
                iip.setSkuPdId(pdInfoSku.getSkuPdId());
                iip.setWarehouseId(warehouseMap.get(d.getWarehouseName()));
                // 设置默认仓位库存
                WmsInvPos ip = new WmsInvPos();
                ip.setCount(invCount);

                if (ibdParamMap.containsKey(iip.getSkuUniqueKey())) {
                    WmsInvIbdParam oldIip = ibdParamMap.get(iip.getSkuUniqueKey());
                    BigDecimal posCount = oldIip.getPosList().get(0).getCount();
                    oldIip.getPosList().get(0).setCount(posCount.add(ip.getCount()));
                    ip.setCount(ip.getCount().add(posCount));
                }
                iip.setPosList(CollUtil.toList(ip));
                BigDecimal price = new BigDecimal(d.getPriceStr());
                iip.setUnitPrice(price);
                ibdParamMap.put(iip.getSkuUniqueKey(), iip);
            }
        });
        return ibdParamMap;
    }

    /**
     * 睿贝库存导入：读取睿贝模板（产品编码、仓库、数量，无价格列），加锁后异步执行
     * WMS 期初收货与零成本基线建立。
     *
     * @param file 导入文件
     * @return 导入进度
     */
    public BaseResult<ImportProcess> excelImport(MultipartFile file) throws IOException {
        ImportProcess importProcess = importProgressService.start();
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(WmsInvImportVo.class);
        importVo.setDataRowIndex(3);
        importVo.setHeadRowIndex(3);
        importVo.setFileName(file.getOriginalFilename());
        ByteArrayOutputStream bos = ImportProcessExcelWriteUtil.getBos(file.getInputStream());
        InputStream inputStream = new ByteArrayInputStream(bos.toByteArray());
        List<WmsInvImportVo> dataList = ExcelImportUtil.read(inputStream, importVo);
        // 过滤空行与模板末尾的合计行（销售总价值/成本总价值）
        dataList = dataList.stream()
                .filter(d -> CharSequenceUtil.isNotBlank(d.getPdCode()))
                .filter(d -> !d.getPdCode().startsWith("销售总价值") && !d.getPdCode().startsWith("成本总价值"))
                .collect(Collectors.toList());
        importProcess.setProcessWithResult(10, Lists.newArrayList());
        importProgressService.setProgress(importProcess);
        if (CollUtil.isEmpty(dataList)) {
            return BaseResult.ofFail(CommonErrorCode.ZERO_DATA_RECORDS_DETECTED);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 加锁
        String processKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(), "inv", user.getOrgId());
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        Map<String, String> importMessageMap = importMessageConverter.getMessage();
        Locale locale = UserLocaleContextHolder.getLocale();

        // 拿到锁就执行
        if (Boolean.TRUE.equals(tryLock)) {
            List<WmsInvImportVo> finalDataList = dataList;
            threadPoolTaskExecutor.execute(() -> {
                TransactionStatus transactionStatus = dataSourceTransactionManager.getTransaction(transactionDefinition);
                try {
                    HuakeSecurityContextHolder.setContext(user);
                    UserLocaleContextHolder.setLocale(locale);
                    doExcelImport(finalDataList, importProcess, user, importMessageMap);
                    if (importProcess.getProgress() == 100.0) {
                        importProcess.setImportStatus(true);
                    }
                    importProgressService.setProgress(importProcess);
                    dataSourceTransactionManager.commit(transactionStatus);
                } catch (ServiceException e) {
                    log.error("睿贝库存导入失败", e);
                    importProcess.getImportResultList().add(ImportValidatorResult.error(
                            importMessageConverter.convertMessage(e.getResultCode(), locale)));
                    dataSourceTransactionManager.rollback(transactionStatus);
                    // 设置错误文件
                    if (importProcess.getImportResultList().stream().anyMatch(r -> Objects.nonNull(r.getRowNumber())
                            && ImportResult.containErrorResult(r.getResults()))) {
                        importProcess.setIsNeedErrorFile(Boolean.TRUE);
                        importProcess.setErrorExcelFileName(file.getOriginalFilename());
                        importProcess.setHeadRowIndex(2);
                        try {
                            excelExportUtil.writeErrorExcel1(3, importProcess, bos.toByteArray(),
                                    user.getTenantId(), user.getOrgId());
                            importProcess.setProgress(75.0);
                            importProgressService.setProgress(importProcess);
                        } catch (IOException ex) {
                            log.error("导出错误文件失败", ex);
                        }
                    }
                } catch (Exception e) {
                    throw new ServiceException(e);
                } finally {
                    RedisUtil.unlock(processKey, 1);
                    HuakeSecurityContextHolder.clearContext();
                    UserLocaleContextHolder.clear();
                    importProgressService.endProgress(importProcess);
                }
            });
        } else {
            return BaseResult.ofFail(CommonErrorCode.IMPORT_UN_FINISHED);
        }
        return BaseResult.ofSuccess(importProcess);
    }

    public BaseResult<ImportProcess> jiuFireImportFile(MultipartFile file) throws IOException {
        ImportProcess importProcess = importProgressService.start();
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(WmsJiuFireInvImportVo.class);
        importVo.setDataRowIndex(3);
        importVo.setHeadRowIndex(3);
        importVo.setFileName(file.getOriginalFilename());
        ByteArrayOutputStream bos = ImportProcessExcelWriteUtil.getBos(file.getInputStream());
        InputStream inputStream = new ByteArrayInputStream(bos.toByteArray());
        List<WmsJiuFireInvImportVo> dataList = ExcelImportUtil.read(inputStream, importVo);
        importProcess.setProcessWithResult(10, Lists.newArrayList());
        importProgressService.setProgress(importProcess);
        if (CollUtil.isEmpty(dataList)) {
            return BaseResult.ofFail(CommonErrorCode.ZERO_DATA_RECORDS_DETECTED);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 加锁
        String processKey = String.format(CommonCachePrefix.IMPORT_LOCK, SecurityUtil.getUser().getTenantId(), "inv", SecurityUtil.getUser().getOrgId());
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        Map<String, String> importMessageMap = importMessageConverter.getMessage();
        Locale locale = UserLocaleContextHolder.getLocale();


        //拿到锁就执行
        if (Boolean.TRUE.equals(tryLock)) {
            threadPoolTaskExecutor.execute(() -> {
                TransactionStatus transactionStatus = dataSourceTransactionManager.getTransaction(transactionDefinition);
                try {
                    HuakeSecurityContextHolder.setContext(user);
                    UserLocaleContextHolder.setLocale(locale);
                    jiuFireDoExcelImport(dataList, importProcess, user, importMessageMap);
                    if (importProcess.getProgress() == 100.0) {
                        importProcess.setImportStatus(true);
                    }
                    importProgressService.setProgress(importProcess);
                    dataSourceTransactionManager.commit(transactionStatus);
                } catch (ServiceException e) {
                    log.error("导入失败", e);
                    importProcess.getImportResultList().add(ImportValidatorResult.error(importMessageConverter.convertMessage(e.getResultCode(), locale)));
                    dataSourceTransactionManager.rollback(transactionStatus);
                    // 设置错误文件
                    if (importProcess.getImportResultList().stream().anyMatch(r -> Objects.nonNull(r.getRowNumber())
                            && ImportResult.containErrorResult(r.getResults()))) {
                        importProcess.setIsNeedErrorFile(Boolean.TRUE);
                        importProcess.setErrorExcelFileName(file.getOriginalFilename());
                        importProcess.setHeadRowIndex(2);
                        try {
                            excelExportUtil.writeErrorExcel1(8, importProcess, bos.toByteArray(), user.getTenantId(), user.getOrgId());
                            importProcess.setProgress(75.0);
                            importProgressService.setProgress(importProcess);
                        } catch (IOException ex) {
                            log.error("导出错误文件失败", ex);
                        }
                    }
                } catch (Exception e) {
                    throw new ServiceException(e);
                } finally {
                    RedisUtil.unlock(processKey, 1);
                    HuakeSecurityContextHolder.clearContext();
                    UserLocaleContextHolder.clear();
                    importProgressService.endProgress(importProcess);
                }
            });
        } else {
            return BaseResult.ofFail(CommonErrorCode.IMPORT_UN_FINISHED);
        }
        return BaseResult.ofSuccess(importProcess);
    }
    private void jiuFireDoExcelImport(List<WmsJiuFireInvImportVo> dataList,
                                      ImportProcess importProcess,
                                      SecurityUserInfo user, Map<String, String> importMessageMap) {
        log.info("check inv import data");
        List<ImportValidatorResult> irList = new ArrayList<>();
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.DETECTING_MSG), dataList.size()));
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.ANALYZING)));
        //查询启用状态且未删除的满足条件的仓库信息
        List<SysWarehouse> existsWhsList = sysWarehouseService.findByNames(dataList.stream()
                .map(WmsJiuFireInvImportVo::getWarehouseName).distinct().toList(), user.getOrgId());
        //根据产品编码查询产品信息
        List<String> importPdCodeList = dataList.stream().map(WmsJiuFireInvImportVo::getPdSkuCode).distinct().toList();
        List<PdInfoSku> existPdList = pdInfoSkuService.selectByPdSkuCodeList(importPdCodeList, user.getOrgId());

        if (CollUtil.isEmpty(existPdList)) {
            irList.add(ImportValidatorResult.error(importMessageMap.get(ImportConstants.ALL_PRODUCTS_NOT_ARCHIVED)));
        }
        if (dataList.stream().noneMatch(d -> Objects.nonNull(d.getWarehouseName()))) {
            irList.add(ImportValidatorResult.error(importMessageMap.get(ImportConstants.ALL_WAREHOUSE_NAME_EMPTY)));
        }
        if (dataList.stream().noneMatch(d -> Objects.nonNull(d.getInvCountStr()))) {
            irList.add(ImportValidatorResult.error(importMessageMap.get(ImportConstants.ALL_INVENTORY_QUANTITY_EMPTY)));
        }
        if (dataList.stream().noneMatch(d -> Objects.nonNull(d.getPriceStr()))) {
            irList.add(ImportValidatorResult.error(importMessageMap.get(ImportConstants.ALL_INBOUND_PRICE_EMPTY)));
        }
        if (ImportValidatorResult.containErrorResult(irList)) {
            irList.add(ImportValidatorResult.error(importMessageMap.get(ImportConstants.IMPORT_FAILED_100_PERCENT_ERROR)));
            importProcess.setImportResultList(irList);
            importProgressService.setProgress(importProcess);
            throw new ServiceException(CommonErrorCode.IMPORT_FAILED);
        }
        //同名产品优先取在售商品，同在售取第一个
        Map<String, PdInfoSku> pdMap = existPdList.stream()
                .collect(Collectors.toMap(PdInfoSku::getSkuPdCode, Function.identity(), (k, v) -> k));
        Map<String, List<WmsJiuFireInvImportVo>> pdDuplicateMap = dataList.stream()
                .collect(Collectors.groupingBy(r -> r.getPdSkuCode() + r.getWarehouseName()));

        //同名仓库优先取未启用仓位仓库，都未启用取第一个
        Map<String, SysWarehouse> existsWhsMap = MapUtil.newHashMap();
        if (CollUtil.isNotEmpty(existsWhsList)) {
            existsWhsMap = existsWhsList.stream().collect(Collectors.toMap(SysWarehouse::getWarehouseName, Function.identity(),
                    (k, v) -> Objects.equals(k.getPositionManagement(), EnableDisableEnum.DISABLE.getValue()) ? k : v));
        }
        List<SysWarehouse> warehouseList = new ArrayList<>(existsWhsList);
        List<SysWarehouse> needInsertWarehouses = new ArrayList<>();
        validateData(dataList, importProcess, user, irList, pdMap, pdDuplicateMap, existsWhsMap, needInsertWarehouses, importMessageMap);
        if (ImportValidatorResult.containErrorResult(irList)) {
            List<ImportValidatorResult> validatorResultList = irList.stream()
                    .filter(i -> i.getState() == ImportResultTypeEnum.ERROR.getValue() && Objects.nonNull(i.getRowNumber()))
                    .toList();
            if (CollUtil.isNotEmpty(validatorResultList)) {
                irList.add(ImportValidatorResult.error(importMessageMap.get(IMPORT_DATA_FAILED), validatorResultList.size()));
                importProcess.setImportResultList(irList);
            }
            throw new ServiceException(CommonErrorCode.IMPORT_FAILED);
        }


        importProcess.setProcessWithResult(35, irList);
        importProgressService.setProgress(importProcess);

        warehouseList.addAll(needInsertWarehouses);
        // 构建 ibdParamMap
        Map<String, WmsInvIbdParam> ibdParamMap = buildInvIbdParamMap(dataList, pdMap, warehouseList);
        if (CollUtil.isNotEmpty(needInsertWarehouses)) {
            // 生成仓库
            sysWarehouseService.getBaseMapper().insertBatchSomeColumn(needInsertWarehouses);
        }
        importProcess.setProcessWithResult(40, irList);
        importProgressService.setProgress(importProcess);

        if (CollUtil.isNotEmpty(ibdParamMap)) {
            // 1. 创建稳定导入批次身份，作为期初收货执行单据（inboundBillId）
            Long importBatchId = createImportBatch(ibdParamMap.size(), user);
            String importBatchNo = importBatchService.getById(importBatchId).getBatchNo();
            // 2. 同步仓库快照到 WMS，避免收货时仓库快照缺失
            syncWarehouseSnapshots(warehouseList, user);
            // 3. 组装全部 SKU 快照（WMS 仅对缺失快照建立），主数据缺失时整单失败
            List<InventorySkuSnapshotItemDto> skuSnapshotItems = buildSkuSnapshots(user, ibdParamMap);
            // 4. 全量合并行组装单个期初收货请求，WMS 单事务全成或全败
            WarehouseOperationReqDto<InboundReceiptConfirmReqDto> receiptRequest = buildOpeningReceiptRequest(
                    importBatchId, importBatchNo, user, ibdParamMap, skuSnapshotItems);
            importProcess.setProcessWithResult(55, irList);
            importProgressService.setProgress(importProcess);
            // 5. 调用 WMS 期初收货（receiptCategory=2，全量单请求）
            BaseResult<InboundReceiptConfirmRespDto> receiptResult = remoteWmsOperateService.confirmReceipt(receiptRequest);
            assertWmsSuccess(receiptResult, "WMS 期初收货失败");
            // 6. 全部收货成功后按 WMS 实收事实建立 FIFO 层、双成本池和 opening 双账结转
            openingCostBaselineService.settle(receiptRequest, receiptResult.getData(), ibdParamMap, user);
            // 7. 保存导入批次记录（billId 存合并行序号）并按行落库期初导入行记录表
            saveImportBatchRecords(importBatchId, ibdParamMap, receiptResult.getData(), user);
            irList.add(ImportValidatorResult.success(
                    importMessageMap.get(ImportConstants.IMPORT_COMPLETE_PRODUCT_INFO), ibdParamMap.size()));
        }
        importProcess.setProcessWithResult(100.0, irList);
        importProgressService.setProgress(importProcess);
    }

    /**
     * 睿贝导入异步执行体：逐行校验后组装合并行（零成本），与久火导入同链完成
     * WMS 期初收货、零成本基线与批次记录；运行在导入线程的手动事务内。
     *
     * @param dataList         导入行（已过滤空行与合计行）
     * @param importProcess    导入进度
     * @param user             当前用户
     * @param importMessageMap 国际化消息
     */
    public void doExcelImport(List<WmsInvImportVo> dataList, ImportProcess importProcess,
                              SecurityUserInfo user, Map<String, String> importMessageMap) {
        log.info("ruibei inv import data check, orgId:{}, rowCount:{}", user.getOrgId(), dataList.size());
        List<ImportValidatorResult> irList = new ArrayList<>();
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.DETECTING_MSG), dataList.size()));
        irList.add(ImportValidatorResult.normal(importMessageMap.get(ImportConstants.ANALYZING)));
        // 1. 查询仓库与产品主数据，同名仓库优先取未启用仓位管理的记录
        List<SysWarehouse> existsWhsList = sysWarehouseService.findByNames(dataList.stream()
                .map(WmsInvImportVo::getWarehouseName).distinct().toList(), user.getOrgId());
        Map<String, PdInfoSku> pdSkuMap = pdInfoSkuService.selectByPdSkuCodeList(dataList.stream()
                        .map(WmsInvImportVo::getPdCode).distinct().toList(), user.getOrgId()).stream()
                .collect(Collectors.toMap(PdInfoSku::getSkuPdCode, Function.identity(), (left, right) -> left));
        Map<String, SysWarehouse> existsWhsMap = MapUtil.newHashMap();
        if (CollUtil.isNotEmpty(existsWhsList)) {
            existsWhsMap = existsWhsList.stream().collect(Collectors.toMap(SysWarehouse::getWarehouseName,
                    Function.identity(), (left, right) -> Objects.equals(left.getPositionManagement(),
                            EnableDisableEnum.DISABLE.getValue()) ? left : right));
        }
        // 2. 逐行校验并组装自动创建仓库，存在错误行时整单失败
        List<SysWarehouse> needInsertWarehouses = checkRuibeiRows(dataList, pdSkuMap, existsWhsMap, user,
                irList, importMessageMap);
        if (ImportValidatorResult.containErrorResult(irList)) {
            importProcess.setImportResultList(irList);
            importProgressService.setProgress(importProcess);
            throw new ServiceException(CommonErrorCode.IMPORT_FAILED);
        }
        importProcess.setProcessWithResult(60, irList);
        importProgressService.setProgress(importProcess);
        // 3. 组装合并行（睿贝模板无价格列，按零成本建立期初基线），缺失仓库落库
        List<SysWarehouse> warehouseList = new ArrayList<>(existsWhsList);
        warehouseList.addAll(needInsertWarehouses);
        Map<String, WmsInvIbdParam> ibdParamMap = buildRuibeiIbdParamMap(dataList, pdSkuMap, warehouseList);
        if (CollUtil.isNotEmpty(needInsertWarehouses)) {
            sysWarehouseService.getBaseMapper().insertBatchSomeColumn(needInsertWarehouses);
        }
        importProcess.setProcessWithResult(70, irList);
        importProgressService.setProgress(importProcess);
        // 4. WMS 期初收货 + 零成本基线 + 批次记录（与久火导入同链）
        if (CollUtil.isNotEmpty(ibdParamMap)) {
            Long importBatchId = createImportBatch(ibdParamMap.size(), user);
            String importBatchNo = importBatchService.getById(importBatchId).getBatchNo();
            syncWarehouseSnapshots(warehouseList, user);
            List<InventorySkuSnapshotItemDto> skuSnapshotItems = buildSkuSnapshots(user, ibdParamMap);
            WarehouseOperationReqDto<InboundReceiptConfirmReqDto> receiptRequest = buildOpeningReceiptRequest(
                    importBatchId, importBatchNo, user, ibdParamMap, skuSnapshotItems);
            importProcess.setProcessWithResult(80, irList);
            importProgressService.setProgress(importProcess);
            BaseResult<InboundReceiptConfirmRespDto> receiptResult = remoteWmsOperateService.confirmReceipt(receiptRequest);
            assertWmsSuccess(receiptResult, "WMS 期初收货失败");
            openingCostBaselineService.settle(receiptRequest, receiptResult.getData(), ibdParamMap, user);
            saveImportBatchRecords(importBatchId, ibdParamMap, receiptResult.getData(), user);
            irList.add(ImportValidatorResult.success(
                    importMessageMap.get(ImportConstants.IMPORT_COMPLETE_PRODUCT_INFO), ibdParamMap.size()));
        }
        importProcess.setProcessWithResult(100.0, irList);
        importProgressService.setProgress(importProcess);
    }

    /**
     * 睿贝模板逐行校验：产品编码、库存数量、仓库名称，缺失仓库自动创建并提示警告。
     * 校验错误写入 irList 由调用方统一判失败；全表数量合计为 0 视为错误。
     *
     * @param dataList         导入行
     * @param pdSkuMap         已归档产品（SKU 编码 -> 产品）
     * @param existsWhsMap     已存在仓库（名称 -> 仓库）
     * @param user             当前用户
     * @param irList           校验结果收集
     * @param importMessageMap 国际化消息
     * @return 需自动创建的仓库列表
     */
    private List<SysWarehouse> checkRuibeiRows(List<WmsInvImportVo> dataList, Map<String, PdInfoSku> pdSkuMap,
                                               Map<String, SysWarehouse> existsWhsMap, SecurityUserInfo user,
                                               List<ImportValidatorResult> irList, Map<String, String> importMessageMap) {
        Date now = new Date();
        BigDecimal zero = BigDecimal.ZERO;
        List<SysWarehouse> needInsertWarehouses = new ArrayList<>();
        for (WmsInvImportVo importVo : dataList) {
            ImportValidatorResult importValidatorResult = new ImportValidatorResult();
            importValidatorResult.setRowNumber(importVo.getRowIndex());
            List<ImportResult> results = new ArrayList<>();
            // 产品编码必填且必须已归档
            if (CharSequenceUtil.isBlank(importVo.getPdCode())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.PRODUCT_CODE_NOT_EMPTY)));
            } else if (!pdSkuMap.containsKey(importVo.getPdCode())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.PRODUCT_NOT_ARCHIVED)));
            }
            // 库存数量必填、不可为负、必须为数字，0 数量仅提示警告
            if (CharSequenceUtil.isBlank(importVo.getInvCount())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.INVENTORY_QUANTITY_NOT_EMPTY)));
            } else {
                try {
                    BigDecimal invCount = new BigDecimal(importVo.getInvCount());
                    if (NumberUtil.equals(BigDecimal.ZERO, invCount)) {
                        results.add(ImportResult.warn(importMessageMap.get(INVENTORY_QUANTITY_ZERO)));
                    }
                    if (NumberUtil.isGreater(BigDecimal.ZERO, invCount)) {
                        results.add(ImportResult.error(importMessageMap.get(ImportConstants.INVENTORY_QUANTITY_NOT_NEGATIVE)));
                    }
                    zero = AmountUtil.addSevenPlaces(zero, invCount);
                } catch (Exception e) {
                    results.add(ImportResult.error(importMessageMap.get(ImportConstants.INVENTORY_QUANTITY_ONLY_NUMBER)));
                }
            }
            // 仓库名称必填，已有仓库启用仓位管理的不允许导入，缺失仓库自动创建
            if (CharSequenceUtil.isBlank(importVo.getWarehouseName())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.WAREHOUSE_NAME_NOT_EMPTY)));
            } else if (existsWhsMap.containsKey(importVo.getWarehouseName())) {
                SysWarehouse whs = existsWhsMap.get(importVo.getWarehouseName());
                if (Objects.equals(EnableDisableEnum.ENABLE.getValue(), whs.getPositionManagement())) {
                    results.add(ImportResult.error(
                            importMessageMap.get(ImportConstants.WAREHOUSE_POSITION_MANAGEMENT_ENABLED), whs.getWarehouseName()));
                }
            } else if (needInsertWarehouses.stream()
                    .noneMatch(w -> Objects.equals(w.getWarehouseName(), importVo.getWarehouseName()))) {
                results.add(ImportResult.warn(importMessageMap.get(WAREHOUSE_NOT_EXIST_AUTO_CREATE), importVo.getWarehouseName()));
                needInsertWarehouses.add(buildRuibeiWarehouse(user, importVo, now));
            }
            if (CollUtil.isNotEmpty(results)) {
                importValidatorResult.setResults(results);
                irList.add(importValidatorResult);
            }
        }
        if (NumberUtil.equals(zero, BigDecimal.ZERO)) {
            irList.add(ImportValidatorResult.error(importMessageMap.get(INVENTORY_SUM_ZERO)));
        }
        return needInsertWarehouses;
    }

    /**
     * 构建睿贝导入自动创建的标品仓库，编码按导入行号生成。
     *
     * @param user     当前用户
     * @param importVo 导入行
     * @param now      创建时间
     * @return 待插入仓库
     */
    private SysWarehouse buildRuibeiWarehouse(SecurityUserInfo user, WmsInvImportVo importVo, Date now) {
        // insertBatchSomeColumn 批量插入要求落库前具备主键，与既有库存导入建仓口径一致
        SysWarehouse sysWarehouse = new SysWarehouse(
                IdWorker.getId(),
                importVo.getWarehouseName(),
                sysWarehouseService.createCode("库存导入-", importVo.getRowIndex()),
                EnableDisableEnum.ENABLE.getValue(),
                WarehouseTypeEnum.STANDARD.getValue(),
                null,
                null,
                EnableDisableEnum.DISABLE.getValue(),
                "库存导入自动创建",
                user.getOrgId(),
                Boolean.TRUE);
        sysWarehouse.setTenantId(user.getTenantId());
        sysWarehouse.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        sysWarehouse.setCreateBy(user.getUserId());
        sysWarehouse.setUpdateBy(user.getUserId());
        sysWarehouse.setCreateTime(now);
        sysWarehouse.setUpdateTime(now);
        return sysWarehouse;
    }

    /**
     * 组装睿贝导入合并行（SKU+仓库维度合并数量）；模板无价格列，按零成本处理。
     *
     * @param dataList     导入行（已通过校验）
     * @param pdSkuMap     已归档产品（SKU 编码 -> 产品）
     * @param warehouseList 全部仓库（含自动创建）
     * @return 合并行（键为 SKU+仓库唯一键）
     */
    private static Map<String, WmsInvIbdParam> buildRuibeiIbdParamMap(List<WmsInvImportVo> dataList,
                                                                      Map<String, PdInfoSku> pdSkuMap,
                                                                      List<SysWarehouse> warehouseList) {
        Map<String, Long> warehouseMap = warehouseList.stream()
                .collect(Collectors.toMap(SysWarehouse::getWarehouseName, SysWarehouse::getWarehouseId, (l, r) -> l));
        Map<String, WmsInvIbdParam> ibdParamMap = new HashMap<>();
        dataList.forEach(d -> {
            BigDecimal invCount = new BigDecimal(d.getInvCount());
            if (pdSkuMap.containsKey(d.getPdCode()) && !NumberUtil.equals(invCount, BigDecimal.ZERO)) {
                PdInfoSku pdInfoSku = pdSkuMap.get(d.getPdCode());
                WmsInvIbdParam iip = new WmsInvIbdParam();
                iip.setPdId(pdInfoSku.getPdId());
                iip.setSkuPdId(pdInfoSku.getSkuPdId());
                iip.setWarehouseId(warehouseMap.get(d.getWarehouseName()));
                WmsInvPos ip = new WmsInvPos();
                ip.setCount(invCount);
                if (ibdParamMap.containsKey(iip.getSkuUniqueKey())) {
                    WmsInvIbdParam oldIip = ibdParamMap.get(iip.getSkuUniqueKey());
                    BigDecimal posCount = oldIip.getPosList().get(0).getCount();
                    oldIip.getPosList().get(0).setCount(posCount.add(ip.getCount()));
                    ip.setCount(ip.getCount().add(posCount));
                }
                iip.setPosList(CollUtil.toList(ip));
                iip.setUnitPrice(BigDecimal.ZERO);
                ibdParamMap.put(iip.getSkuUniqueKey(), iip);
            }
        });
        return ibdParamMap;
    }

    /**
     * 创建期初导入批次身份
     *
     * @param billCount 合并行数
     * @param user      当前用户
     * @return 导入批次 ID
     */
    private Long createImportBatch(int billCount, SecurityUserInfo user) {
        BizImportBatch importBatch = new BizImportBatch();
        long batchId = IdWorker.getId();
        importBatch.setBatchId(batchId);
        importBatch.setBatchNo("DRPC_" + DateUtil.format(new Date(), DatePattern.PURE_DATETIME_PATTERN) + "_期初库存");
        importBatch.setBillType(BizSourceBillTypeEnum.INVENTORY.getValue());
        importBatch.setBillCount(billCount);
        importBatch.setCreateTime(new Date());
        importBatch.setCreateBy(user.getCreateBy());
        importBatch.setCreateByName(user.getRealName());
        importBatch.setDeleteFlag(false);
        importBatch.setOrgId(user.getOrgId());
        importBatch.setTenantId(user.getTenantId());
        importBatchService.getBaseMapper().insert(importBatch);
        return batchId;
    }

    /**
     * 同步仓库快照到 WMS，确保期初收货时仓库快照可用
     *
     * @param warehouseList 本次涉及的全部仓库（含自动创建）
     * @param user          当前用户
     */
    private void syncWarehouseSnapshots(List<SysWarehouse> warehouseList, SecurityUserInfo user) {
        List<WarehouseBatchSyncItemDto> warehouseItems = warehouseList.stream().map(whs -> {
            WarehouseBatchSyncItemDto item = new WarehouseBatchSyncItemDto();
            item.setLineKey(String.valueOf(whs.getWarehouseId()));
            item.setWarehouseId(whs.getWarehouseId());
            item.setWarehouseCode(whs.getWarehouseCode());
            item.setWarehouseName(whs.getWarehouseName());
            item.setWarehouseBarcode("WN" + whs.getWarehouseCode());
            item.setWarehouseType(WarehouseTypeEnum.STANDARD.getValue());
            item.setPositionEnabled(Boolean.FALSE);
            item.setStatus(EnableDisableEnum.ENABLE.getValue());
            item.setSourceVersion(System.currentTimeMillis());
            item.setSourceUpdatedAt(LocalDateTime.now());
            return item;
        }).collect(Collectors.toList());
        WarehouseBatchSyncReqDto data = new WarehouseBatchSyncReqDto();
        data.setWarehouseItems(warehouseItems);
        WarehouseOperationReqDto<WarehouseBatchSyncReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId("ERP-WHS-SYNC-" + IdWorker.getId());
        request.setOrgId(user.getOrgId());
        request.setEffectiveAt(LocalDateTime.now());
        request.setData(data);
        assertWmsSuccess(remoteWmsWarehouseService.batchSyncWarehouse(request), "WMS 仓库快照同步失败");
    }

    /**
     * 组装期初收货涉及的 SKU 快照，主数据缺失时整单失败
     *
     * @param user        当前用户
     * @param ibdParamMap 合并行
     * @return SKU 快照列表
     */
    private List<InventorySkuSnapshotItemDto> buildSkuSnapshots(SecurityUserInfo user,
                                                                Map<String, WmsInvIbdParam> ibdParamMap) {
        List<Long> skuPdIds = ibdParamMap.values().stream().map(WmsInvIbdParam::getSkuPdId).distinct().toList();
        return inventorySkuSnapshotAssembler.assemble(user.getOrgId(), skuPdIds);
    }

    /**
     * 组装全量期初收货请求：receiptCategory=2，无外部批次、无仓位，系统批次由 WMS 自动生成
     *
     * @param importBatchId    导入批次 ID（作为入库单据 ID）
     * @param importBatchNo    导入批次编号
     * @param user             当前用户
     * @param ibdParamMap      合并行（SKU+仓库）
     * @param skuSnapshotItems SKU 快照
     * @return 期初收货请求
     */
    private WarehouseOperationReqDto<InboundReceiptConfirmReqDto> buildOpeningReceiptRequest(
            Long importBatchId, String importBatchNo, SecurityUserInfo user,
            Map<String, WmsInvIbdParam> ibdParamMap, List<InventorySkuSnapshotItemDto> skuSnapshotItems) {
        Map<Long, Integer> expiryEnabledBySku = skuSnapshotItems.stream().collect(Collectors.toMap(
                InventorySkuSnapshotItemDto::getSkuPdId, InventorySkuSnapshotItemDto::getExpiryEnabled));
        InboundBillInfoDto inboundBill = new InboundBillInfoDto();
        inboundBill.setInboundBillType(BizSourceBillTypeEnum.NONE.getValue());
        inboundBill.setInboundBillId(importBatchId);
        inboundBill.setInboundBillCode(importBatchNo);
        inboundBill.setInboundBillCreatorId(user.getUserId());

        List<InboundReceiptItemDto> receiptItems = new ArrayList<>();
        List<InboundExternalBatchItemDto> externalBatchItems = new ArrayList<>();
        List<InboundPositionItemDto> positionItems = new ArrayList<>();
        LocalDateTime businessTime = LocalDateTime.now();
        int seq = 1;
        for (WmsInvIbdParam param : ibdParamMap.values()) {
            // 行级稳定身份：期初无来源单据行，使用导入批次内行序号
            String lineKey = String.valueOf(seq);
            Long sourceBillPdId = (long) seq;
            seq++;

            InboundBillProductInfoDto product = new InboundBillProductInfoDto();
            product.setInboundBillPdId(sourceBillPdId);
            product.setLineKey(lineKey);

            InboundReceiptItemDto receiptItem = new InboundReceiptItemDto();
            receiptItem.setInboundBillProduct(product);
            receiptItem.setPdId(param.getPdId());
            receiptItem.setSkuPdId(param.getSkuPdId());
            receiptItem.setReceivedQuantity(param.getCount());
            receiptItem.setReceiptCategory(2);
            receiptItem.setBatchResolveMode(InboundBatchResolveMode.CREATE.getCode());
            receiptItem.setInTransitOffsetQuantity(BigDecimal.ZERO);
            receiptItem.setBusinessTime(businessTime);
            receiptItems.add(receiptItem);

            // 文件未提供外部批次和效期，不伪造；启用效期的 SKU 效期状态为 2 未知，未启用为 0 不适用
            InboundBillProductInfoDto externalProduct = new InboundBillProductInfoDto();
            externalProduct.setInboundBillPdId(sourceBillPdId);
            externalProduct.setLineKey(lineKey);
            InboundExternalBatchItemDto externalBatchItem = new InboundExternalBatchItemDto();
            externalBatchItem.setDetailKey(lineKey);
            externalBatchItem.setInboundBillProduct(externalProduct);
            externalBatchItem.setExternalBatchDraftKey(lineKey);
            externalBatchItem.setExpiryDataStatus(Objects.equals(1, expiryEnabledBySku.get(param.getSkuPdId())) ? 2 : 0);
            externalBatchItem.setQuantity(param.getCount());
            externalBatchItems.add(externalBatchItem);

            InboundPositionItemDto positionItem = new InboundPositionItemDto();
            positionItem.setDetailKey(lineKey);
            positionItem.setWarehouseId(param.getWarehouseId());
            // 文件无仓位列，按契约传 0 表示无仓位（inventory_balance_detail.position_id 非空，WMS 不做 null 兜底）
            positionItem.setPositionId(NumberConstants.LONG_ZERO);
            positionItem.setExternalBatchDraftKey(lineKey);
            positionItem.setQuantity(param.getCount());
            positionItems.add(positionItem);
        }
        InboundReceiptConfirmReqDto data = new InboundReceiptConfirmReqDto();
        data.setInboundBill(inboundBill);
        data.setReceiptItems(receiptItems);
        data.setExternalBatchItems(externalBatchItems);
        data.setPositionItems(positionItems);
        data.setSkuSnapshotItems(skuSnapshotItems);

        WarehouseOperationReqDto<InboundReceiptConfirmReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId("ERP-INIT-" + IdWorker.getId());
        request.setOrgId(user.getOrgId());
        request.setEffectiveAt(businessTime);
        request.setData(data);
        return request;
    }

    /**
     * 保存导入批次记录（billId 存合并行序号），并按行落库期初导入行记录表，
     * 供期初数据列表展示与批次追溯；行序号与收货请求 lineKey 保持一致。
     *
     * @param importBatchId 导入批次 ID
     * @param ibdParamMap   合并行（与 buildOpeningReceiptRequest 遍历顺序一致，行序号即 lineKey）
     * @param receiptResult WMS 期初收货返回结果（按 lineKey 回填系统批次号）
     * @param user          当前用户
     */
    private void saveImportBatchRecords(Long importBatchId, Map<String, WmsInvIbdParam> ibdParamMap,
                                        InboundReceiptConfirmRespDto receiptResult, SecurityUserInfo user) {
        int rowCount = ibdParamMap.size();
        List<BizImportBatchRecord> recordList = new ArrayList<>(rowCount);
        List<WmsInitialImportRecord> lineRecords = new ArrayList<>(rowCount);
        // 按 lineKey 索引收货返回，回填 WMS 生成的期初系统批次号
        Map<String, InboundReceiptConfirmItemRespDto> respByLineKey = receiptResult.getItems().stream()
                .collect(Collectors.toMap(InboundReceiptConfirmItemRespDto::getLineKey, Function.identity()));
        Date now = new Date();
        int seq = 1;
        for (WmsInvIbdParam param : ibdParamMap.values()) {
            BizImportBatchRecord record = new BizImportBatchRecord();
            record.setRecordId(IdWorker.getId());
            record.setBatchId(importBatchId);
            record.setBillId((long) seq);
            recordList.add(record);

            String lineKey = String.valueOf(seq);
            InboundReceiptConfirmItemRespDto resp = respByLineKey.get(lineKey);
            WmsInitialImportRecord lineRecord = new WmsInitialImportRecord();
            lineRecord.setRecordId(IdWorker.getId());
            lineRecord.setBatchId(importBatchId);
            lineRecord.setLineSeq(seq);
            lineRecord.setPdId(param.getPdId());
            lineRecord.setSkuPdId(param.getSkuPdId());
            lineRecord.setWarehouseId(param.getWarehouseId());
            lineRecord.setImportQuantity(param.getCount());
            lineRecord.setUnitPrice(param.getUnitPrice());
            lineRecord.setSystemBatchNo(resp == null ? null : resp.getSystemBatchNo());
            lineRecord.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            lineRecord.setCreateBy(user.getUserId());
            lineRecord.setUpdateBy(user.getUserId());
            lineRecord.setCreateTime(now);
            lineRecord.setUpdateTime(now);
            lineRecord.setOrgId(user.getOrgId());
            lineRecord.setTenantId(user.getTenantId());
            lineRecords.add(lineRecord);
            seq++;
        }
        if (CollUtil.isNotEmpty(recordList)) {
            importBatchService.getBaseMapper().saveBatchRecord(recordList);
        }
        if (CollUtil.isNotEmpty(lineRecords)) {
            initialImportRecordMapper.insertBatchSomeColumn(lineRecords);
        }
    }

    /**
     * 校验 WMS 远程调用结果，失败时抛出业务异常
     *
     * @param result  WMS 返回结果
     * @param message 失败提示
     */
    private void assertWmsSuccess(BaseResult<?> result, String message) {
        if (result == null) {
            throw new ServiceException(new ErrorCodeModel(500, message + "，WMS 返回为空"));
        }
        if (!result.isSuccess()) {
            throw new ServiceException(new ErrorCodeModel(result.getCode(), result.getMsg()));
        }
    }

    private void validateData(List<WmsJiuFireInvImportVo> dataList,
                              ImportProcess importProcess,
                              SecurityUserInfo user,
                              List<ImportValidatorResult> irList,
                              Map<String, PdInfoSku> pdSkuMap,
                              Map<String, List<WmsJiuFireInvImportVo>> pdDuplicateMap,
                              Map<String, SysWarehouse> existsWhsMap,
                              List<SysWarehouse> needInsertWarehouses, Map<String, String> importMessageMap) {
        Date now = new Date();
        double process = 20;
        importProcess.setProcessWithResult(process, irList);
        importProgressService.setProgress(importProcess);
        double div = NumberUtil.div(15, dataList.size(), 5, RoundingMode.HALF_UP);
        BigDecimal zero = BigDecimal.ZERO;
        AtomicInteger whsCode = new AtomicInteger(1);
        //校验及组装待插入仓库
        for (WmsJiuFireInvImportVo importVo : dataList) {
            ImportValidatorResult importValidatorResult = new ImportValidatorResult();
            importValidatorResult.setRowNumber(importVo.getRowIndex());
            List<ImportResult> results = new ArrayList<>();
            // 过滤产品编码为空的数据
            checkPdInfo(pdSkuMap, pdDuplicateMap, importVo, results, importMessageMap);
            // 过滤库存名称为空的数据
            checkWhs(user, existsWhsMap, needInsertWarehouses, now, importVo, results, whsCode, importMessageMap);
            // 过滤库存数量错误的数据
            if (CharSequenceUtil.isBlank(importVo.getInvCountStr())) {
                results.add(ImportResult.error(importMessageMap.get(ImportConstants.INVENTORY_QUANTITY_NOT_EMPTY)));
            } else {
                try {
                    BigDecimal invCount = new BigDecimal(importVo.getInvCountStr());
                    if (NumberUtil.equals(BigDecimal.ZERO, invCount)) {
                        results.add(ImportResult.warn(importMessageMap.get(INVENTORY_QUANTITY_NOT_ZERO)));
                    }
                    if (NumberUtil.isGreater(BigDecimal.ZERO, invCount)) {
                        results.add(ImportResult.error(importMessageMap.get(ImportConstants.INVENTORY_QUANTITY_NOT_NEGATIVE)));
                    }
                    zero = AmountUtil.addSevenPlaces(zero, invCount);
                } catch (Exception e) {
                    results.add(ImportResult.error(importMessageMap.get(ImportConstants.INVENTORY_QUANTITY_ONLY_NUMBER)));
                }
            }
            checkPrice(importVo, results, importMessageMap);
            if (CollUtil.isNotEmpty(results)) {
                importValidatorResult.setResults(results);
                irList.add(importValidatorResult);
            }
            process = process + div;
            importProcess.setProcessWithResult(process < 35 ? BigDecimal.valueOf(process).intValue() : 35, irList);
            importProgressService.setProgress(importProcess);
        }
        if (NumberUtil.equals(zero, BigDecimal.ZERO)) {
            irList.add(ImportValidatorResult.error(importMessageMap.get(INVENTORY_SUM_ZERO)));
            importProcess.setImportResultList(irList);
            importProgressService.setProgress(importProcess);
        }
    }

    private void checkWhs(SecurityUserInfo user,
                          Map<String, SysWarehouse> existsWhsMap,
                          List<SysWarehouse> needInsertWarehouses,
                          Date now, WmsJiuFireInvImportVo importVo,
                          List<ImportResult> results, AtomicInteger whsCode,
                          Map<String, String> importMessageMap) {
        if (CharSequenceUtil.isBlank(importVo.getWarehouseName())) {
            results.add(ImportResult.error(importMessageMap.get(ImportConstants.WAREHOUSE_NAME_NOT_EMPTY)));
            return;
        }

        if (existsWhsMap.containsKey(importVo.getWarehouseName())) {
            SysWarehouse whs = existsWhsMap.get(importVo.getWarehouseName());
            if (Objects.equals(EnableDisableEnum.ENABLE.getValue(), whs.getPositionManagement())) {
                results.add(ImportResult.error(
                        importMessageMap.get(ImportConstants.WAREHOUSE_POSITION_MANAGEMENT_ENABLED),
                        whs.getWarehouseName() // 传入仓库名称作为占位符参数
                ));
            }
        } else {
            results.add(ImportResult.warn(importMessageMap.get(WAREHOUSE_NOT_EXIST_AUTO_CREATE), importVo.getWarehouseName()));
            if (needInsertWarehouses.stream().noneMatch(w -> Objects.equals(w.getWarehouseName(), importVo.getWarehouseName()))) {
                SysWarehouse sysWarehouse = new SysWarehouse(
                        IdWorker.getId(),
                        importVo.getWarehouseName(),
                        HuakePingYinUtil.getPinYinHeadChar(importVo.getWarehouseName()) + String.format("-" + "%03d", whsCode.getAndIncrement()),
                        EnableDisableEnum.ENABLE.getValue(),
                        WarehouseTypeEnum.STANDARD.getValue(),
                        null,
                        null,
                        EnableDisableEnum.DISABLE.getValue(),
                        "库存导入自动创建",
                        user.getOrgId(),
                        Boolean.TRUE);
                sysWarehouse.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
                sysWarehouse.setTenantId(user.getTenantId());
                sysWarehouse.setCreateBy(user.getUserId());
                sysWarehouse.setUpdateBy(user.getUserId());
                sysWarehouse.setCreateTime(now);
                sysWarehouse.setUpdateTime(now);
                needInsertWarehouses.add(sysWarehouse);
            }
        }
    }
}
