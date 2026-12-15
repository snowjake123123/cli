package com.huake.erp.fms.service.customsgoods;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.dao.BizImportBatchMapper;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.entity.BizImportBatch;
import com.huake.erp.common.entity.BizImportBatchRecord;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.ByteArrayMultipartFile;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.IFileService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.customsgoods.vo.req.FmsTaxRefundCustomsGoodsOriginalImportReqVo;
import com.huake.erp.fms.customsgoods.entity.FmsTaxRefundCustomsGoodsDeclaration;
import com.huake.erp.fms.service.customsgoods.parser.FmsTaxRefundCustomsGoodsOriginalQrParser;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsImportConfirmRespVo;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsOriginalMatchRespVo;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsGoodsDeclarationMapper;
import com.huake.erp.fms.service.workbench.FmsTaxRefundOperationLogService;
import com.huake.erp.fms.workbench.enums.TaxRefundOperationTypeEnum;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import com.huake.erp.fms.service.filing.FmsTaxRefundFilingMaterialTriggerService;
import org.springframework.transaction.annotation.Transactional;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.SysFileVo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 货物报关单报关单证原件服务。
 * <p>
 * 原件存储遵循系统统一文件模式（对齐发票存根）：文件实体在 {@code sys_file}（MinIO/OSS），
 * "原件↔报关单"的业务关系写入统一关联表 {@code sys_file_related}
 * （objType={@link FileObjTypeEnum#GOODS_CUSTOMS_ORIGINAL}、objId=报关单主键）；
 * 原件的导入批次归属由 {@code biz_import_batch_record}（billId=related 行 id）承载，
 * 删除原件导入记录时按 record 圈定 related 行清理（票是否被后续批次覆盖以表头 batch_id 为准判断，
 * 票的 batch_id 随覆盖导入改写为最新批次——PRD「每次做覆盖处理」）。
 * </p>
 * <p>
 * 免勾选原件导入（R-06/D-21）：无需勾选报关单，二维码识别报关单号（失败回退文件名），
 * 与库内既有票匹配后挂票写入；未识别/未命中不挂票不阻断，列入清单（D-06）。
 * TODO 原件写入后联动备案库「报关单证」资料文件（R-34#4，待备案库侧实现后接入 syncAdd）。
 * </p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Slf4j
@Service
public class FmsTaxRefundCustomsGoodsOriginalService {

    @Resource
    private FmsTaxRefundFilingMaterialTriggerService materialTriggerService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileService fileService;
    @Resource
    private FmsTaxRefundCustomsGoodsDeclarationMapper declarationMapper;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private BizImportBatchMapper bizImportBatchMapper;
    @Resource
    private FmsTaxRefundOperationLogService operationLogService;
    @Resource
    private ImportProgressService importProgressService;
    @Resource
    private ImportMessageConverter importMessageConverter;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private DataSourceTransactionManager transactionManager;

    /**
     * 免勾选原件导入识别匹配（≤200 个文件，可含 1 个 zip）：二维码/文件名识别报关单号并匹配库内票，
     * 同步返回匹配结果，不写库（R-06）。
     *
     * @param req 导入请求（originalFiles）
     * @return 匹配结果（fileName/recognizeCustomsNo/matched/matchTarget）
     */
    public FmsTaxRefundCustomsGoodsOriginalMatchRespVo importOriginalMatch(FmsTaxRefundCustomsGoodsOriginalImportReqVo req) {
        FmsTaxRefundCustomsGoodsOriginalMatchRespVo resp = new FmsTaxRefundCustomsGoodsOriginalMatchRespVo();
        resp.setItems(new ArrayList<>());
        List<FmsTaxRefundCustomsGoodsOriginalQrParser.OriginalParsed> parsed = parseOriginals(req, resp);
        Set<String> existingNos = selectMatchableDeclarations(req.getSelectedIds()).keySet();
        int success = 0;
        for (FmsTaxRefundCustomsGoodsOriginalQrParser.OriginalParsed p : parsed) {
            FmsTaxRefundCustomsGoodsOriginalMatchRespVo.Item item = new FmsTaxRefundCustomsGoodsOriginalMatchRespVo.Item();
            item.setFileName(p.getFileName());
            item.setRecognizeCustomsNo(p.getCustomsNo());
            boolean matched = p.getCustomsNo() != null && existingNos.contains(p.getCustomsNo());
            item.setMatched(matched);
            item.setMatchTarget(matched ? p.getCustomsNo() : null);
            resp.getItems().add(item);
            if (matched) {
                success++;
            }
        }
        resp.setSuccessCount(success);
        resp.setFailCount(parsed.size() - success);
        return resp;
    }

    /**
     * 免勾选原件导入确认（全局标准异步模式）：立即返回 ImportProcess（taskId），
     * 异步线程内重新解析识别 → 编程式事务挂票写入 → 进度与结果上报 Redis。
     * 锁 30 分钟为上限，异步任务结束（成功/失败）finally 即释放，避免阻塞同组织后续导入。
     *
     * @param req 导入请求
     * @return 导入任务（taskId，前端轮询全局进度接口；汇总统计在 parsedData）
     */
    public ImportProcess importOriginalConfirm(FmsTaxRefundCustomsGoodsOriginalImportReqVo req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (CollUtil.isEmpty(req.getOriginalFiles())) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_IMPORT_ORIGINAL_REQUIRED);
        }
        String lockKey = String.format(CommonCachePrefix.IMPORT_LOCK,
                user.getTenantId(), "customsGoodsOriginalBatch", user.getOrgId());
        Boolean locked = RedisUtil.tryLock(lockKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(locked)) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_IMPORT_CONCURRENT);
        }
        // 全局标准：confirm 返回并缓存基类 ImportProcess（taskId/进度/逐行结果），汇总统计在 parsedData
        ImportProcess process = importProgressService.start();
        java.util.Locale locale = UserLocaleContextHolder.getLocale();
        threadPoolTaskExecutor.execute(() -> {
            TransactionStatus status = transactionManager.getTransaction(defaultDefinition());
            try {
                HuakeSecurityContextHolder.setContext(user);
                UserLocaleContextHolder.setLocale(locale);
                List<ImportValidatorResult> irList = new ArrayList<>();
                irList.add(ImportValidatorResult.normal("解析原件并识别报关单号..."));
                process.setProcessWithResult(20, irList);
                importProgressService.setProgress(process);

                FmsTaxRefundCustomsGoodsImportConfirmRespVo resp = doOriginalImport(req, user, process, irList);
                process.setParsedData(JSON.parseObject(JSON.toJSONString(resp)));
                process.setImportStatus(true);
                importProgressService.setProgress(process);
                transactionManager.commit(status);
            } catch (ServiceException e) {
                log.error("货物报关单原件导入失败(业务异常)", e);
                if (status != null && !status.isCompleted()) {
                    transactionManager.rollback(status);
                }
                // 业务异常（如 0 份命中 74111）：展示 i18n 文案（对齐批量/单一导入先例）
                process.getImportResultList().add(ImportValidatorResult.error(
                        importMessageConverter.convertMessage(e.getResultCode(), locale)));
                process.setImportStatus(false);
                process.setProgress(100.0);
                importProgressService.setProgress(process);
            } catch (DataIntegrityViolationException e) {
                log.error("货物报关单原件导入失败(数据约束)", e);
                if (status != null && !status.isCompleted()) {
                    transactionManager.rollback(status);
                }
                // 数据库约束拒绝（字段超长/数值越界等）友好文案兜底
                process.getImportResultList().add(ImportValidatorResult.error(
                        "导入失败：存在字段超长或数值越界的数据，数据库拒绝写入，请修正后重新导入"));
                process.setImportStatus(false);
                process.setProgress(100.0);
                importProgressService.setProgress(process);
            } catch (Exception e) {
                log.error("货物报关单原件导入失败", e);
                if (status != null && !status.isCompleted()) {
                    transactionManager.rollback(status);
                }
                process.setImportStatus(false);
                process.getImportResultList().add(ImportValidatorResult.error("导入失败：" + e.getMessage()));
                process.setProgress(100.0);
                importProgressService.setProgress(process);
            } finally {
                HuakeSecurityContextHolder.clearContext();
                UserLocaleContextHolder.clear();
                importProgressService.endProgress(process);
                // 异步任务结束（成功/失败）即释放锁，避免阻塞同组织后续导入
                RedisUtil.unlock(lockKey, 1);
            }
        });
        return process;
    }

    /**
     * 原件导入执行（事务内调用）：解析识别 → 匹配挂票写入 sys_file_related → 原件批次 → 操作记录。
     */
    private FmsTaxRefundCustomsGoodsImportConfirmRespVo doOriginalImport(FmsTaxRefundCustomsGoodsOriginalImportReqVo req, SecurityUserInfo user,
                                                      ImportProcess process, List<ImportValidatorResult> irList) {
        FmsTaxRefundCustomsGoodsImportConfirmRespVo resp = new FmsTaxRefundCustomsGoodsImportConfirmRespVo();
        resp.setSuccessCount(0);
        resp.setFailCount(0);
        resp.setDuplicateCount(0);

        List<FmsTaxRefundCustomsGoodsOriginalQrParser.OriginalParsed> parsed = parseOriginals(req, null);
        Map<String, FmsTaxRefundCustomsGoodsDeclaration> existingMap = selectMatchableDeclarations(req.getSelectedIds());
        int matched = (int) parsed.stream()
                .filter(p -> p.getCustomsNo() != null && existingMap.containsKey(p.getCustomsNo()))
                .count();
        irList.add(ImportValidatorResult.normal(String.format(
                "识别完成：共 %d 份，识别/命中 %d 份", parsed.size(), matched)));
        process.setProcessWithResult(50, irList);
        importProgressService.setProgress(process);
        // 0 份命中：无可导入数据——不写批次/不挂票，任务以业务异常终态结束（执行锁由 finally 释放）
        if (matched == 0) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_IMPORT_EMPTY);
        }

        long batchId = IdWorker.getId();
        String batchNo = "DRPC_" + DateUtil.format(new Date(), DatePattern.PURE_DATETIME_PATTERN)
                + "_" + BizSourceBillTypeEnum.CUSTOMS_GOODS.getDesc();
        Date now = new Date();
        List<Long> writtenRelatedIds = new ArrayList<>();
        Set<Long> affectedDeclarationIds = new java.util.HashSet<>();
        List<String> unmatched = new ArrayList<>();
        Set<String> md5Seen = new HashSet<>();

        for (FmsTaxRefundCustomsGoodsOriginalQrParser.OriginalParsed p : parsed) {
            if (p.getCustomsNo() == null || !existingMap.containsKey(p.getCustomsNo())) {
                unmatched.add(p.getFileName());
                ImportValidatorResult warn = ImportValidatorResult.warn(p.getFileName() + "：未识别/未命中报关单号，不挂票");
                warn.setFileName(p.getFileName());
                irList.add(warn);
                continue;
            }
            if (!md5Seen.add(p.getMd5())) {
                continue;
            }
            Long fileId = p.getFileId();
            if (fileId == null) {
                fileId = uploadOriginal(p, user);
                if (fileId == null) {
                    unmatched.add(p.getFileName());
                    ImportValidatorResult error = ImportValidatorResult.error(p.getFileName() + "：上传文件服务失败，不挂票");
                    error.setFileName(p.getFileName());
                    irList.add(error);
                    continue;
                }
            }
            // 原件挂票：sys_file_related（objType=204 货物报关单单证原件，objId=报关单主键），
            // 快照式写入（对齐发票存根导入挂原件的 BeanUtil.copyProperties(file, related) 模式）
            Long declarationId = existingMap.get(p.getCustomsNo()).getId();
            SysFile fileEntity = sysFileService.getById(fileId);
            SysFileRelated related = new SysFileRelated();
            if (fileEntity != null) {
                BeanUtil.copyProperties(fileEntity, related);
            }
            related.setFileId(fileId);
            related.setObjType(FileObjTypeEnum.GOODS_CUSTOMS_ORIGINAL.getObjType());
            related.setObjId(declarationId);
            related.setFileName(p.getFileName());
            related.setCreateBy(user.getUserId());
            related.setCreateTime(now);
            related.setTenantId(user.getTenantId());
            related.setOrgId(user.getOrgId());
            sysFileRelatedService.saveFileRelated(java.util.Collections.singletonList(related));
            writtenRelatedIds.add(related.getRelatedId());
            affectedDeclarationIds.add(declarationId);
        }

        // 原件批次（全局标准字段 R-07：导入数据量=实际成功导入的原件数（bill_count，对齐公共批次服务口径），
        // 明细 billId=related 行 id，删除原件导入记录时按 record 圈定 related 行清理）；
        // 批次无条件写入——全剔除/全跳过的原件导入也留痕展示（bill_count=0）
        BizImportBatch batch = new BizImportBatch();
        batch.setBatchId(batchId);
        batch.setBatchNo(batchNo);
        batch.setBillType(FmsTaxRefundCustomsGoodsImportBatchService.BATCH_TYPE_GOODS_IMPORT_ORIGINAL);
        batch.setBillCount(writtenRelatedIds.size());
        batch.setDeleteFlag(Boolean.FALSE);
        batch.setCreateBy(user.getUserId());
        batch.setCreateByName(user.getRealName());
        batch.setCreateTime(now);
        batch.setTenantId(user.getTenantId());
        batch.setOrgId(user.getOrgId());
        bizImportBatchMapper.insert(batch);

        // 原件批次明细（billId=related 行 id，删除原件导入记录时按 record 圈定 related 行清理）
        if (!writtenRelatedIds.isEmpty()) {
            List<BizImportBatchRecord> records = new ArrayList<>(writtenRelatedIds.size());
            for (Long relatedId : writtenRelatedIds) {
                BizImportBatchRecord record = new BizImportBatchRecord();
                record.setRecordId(IdWorker.getId());
                record.setBatchId(batchId);
                record.setBillId(relatedId);
                records.add(record);
            }
            bizImportBatchMapper.saveBatchRecord(records);
            materialTriggerService.syncDocuments(FilingMaterialTypeEnum.CUSTOMS_ORIGINAL,
                    affectedDeclarationIds, user.getOrgId());
            operationLogService.record(TaxRefundOperationTypeEnum.GOODS_ORIGINAL_IMPORT, writtenRelatedIds.size());
        }

        irList.add(ImportValidatorResult.success(String.format(
                "原件导入完成：成功 %d 份，失败 %d 份，批次号 %s",
                writtenRelatedIds.size(), parsed.size() - writtenRelatedIds.size(), batchNo)));
        process.setProcessWithResult(100, irList);
        importProgressService.setProgress(process);

        resp.setOriginalSuccessCount(writtenRelatedIds.size());
        resp.setOriginalFailCount(parsed.size() - writtenRelatedIds.size());
        resp.setUnmatchedOriginals(unmatched);
        resp.setBatchNo(writtenRelatedIds.isEmpty() ? null : batchNo);
        return resp;
    }

    // ==================== 私有工具 ====================

    /**
     * 加载并解析原件文件；文件级错误（格式/超限）抛 ServiceException，非空 errors 且 resp 非空时计入失败清单日志。
     */
    private List<FmsTaxRefundCustomsGoodsOriginalQrParser.OriginalParsed> parseOriginals(
            FmsTaxRefundCustomsGoodsOriginalImportReqVo req, FmsTaxRefundCustomsGoodsOriginalMatchRespVo checkResp) {
        if (CollUtil.isEmpty(req.getOriginalFiles())) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_IMPORT_ORIGINAL_REQUIRED);
        }
        List<FmsTaxRefundCustomsGoodsOriginalQrParser.OriginalInput> inputs = new ArrayList<>(req.getOriginalFiles().size());
        for (SysFile sysFile : req.getOriginalFiles()) {
            if (sysFile == null || StrUtil.isBlank(sysFile.getFileStoragePath())) {
                continue;
            }
            byte[] bytes = sysFileService.getFileInputStream(sysFile.getFileStoragePath());
            if (bytes == null || bytes.length == 0) {
                continue;
            }
            inputs.add(new FmsTaxRefundCustomsGoodsOriginalQrParser.OriginalInput(sysFile.getFileId(), sysFile.getFileRealName(), bytes));
        }
        FmsTaxRefundCustomsGoodsOriginalQrParser.ParseResult result = FmsTaxRefundCustomsGoodsOriginalQrParser.parse(inputs);
        if (checkResp != null && !result.getErrors().isEmpty()) {
            log.warn("原件导入存在文件级错误: {}", result.getErrors());
        }
        return result.getParsed();
    }

    /**
     * 上传 zip 内条目到文件服务，返回 fileId，失败返回 null。
     */
    private Long uploadOriginal(FmsTaxRefundCustomsGoodsOriginalQrParser.OriginalParsed parsed, SecurityUserInfo user) {
        try {
            MultipartFile file = new ByteArrayMultipartFile(parsed.getContent(), parsed.getFileName());
            List<SysFileVo> uploaded = fileService.batchUploadFile(new MultipartFile[]{file},
                    FileObjTypeEnum.GOODS_CUSTOMS_ORIGINAL.getObjType(), null, false,
                    user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName());
            if (CollUtil.isNotEmpty(uploaded) && uploaded.get(0) != null) {
                return uploaded.get(0).getFileId();
            }
        } catch (Exception e) {
            log.error("原件上传文件服务失败, fileName={}", parsed.getFileName(), e);
        }
        return null;
    }

    /**
     * 查询当前组织范围内全部有效票（报关单号 → 实体）。原件匹配目标为库内全部票（R-05）。
     */
    /**
     * 匹配范围内的货物报关单（报关单号 → 实体）：selectedIds 非空=仅在勾选票范围内；
     * 为空=当前组织（org_id）下全部（租户隔离由底层插件处理）。
     *
     * @param selectedIds 匹配范围（列表勾选的票 ID 集合，可空）
     * @return 报关单号 → 实体
     */
    private Map<String, FmsTaxRefundCustomsGoodsDeclaration> selectMatchableDeclarations(List<Long> selectedIds) {
        LambdaQueryWrapper<FmsTaxRefundCustomsGoodsDeclaration> wrapper = new LambdaQueryWrapper<FmsTaxRefundCustomsGoodsDeclaration>()
                .select(FmsTaxRefundCustomsGoodsDeclaration::getId, FmsTaxRefundCustomsGoodsDeclaration::getCustomsNo)
                .eq(FmsTaxRefundCustomsGoodsDeclaration::getOrgId, SecurityUtil.getUser().getOrgId());
        if (CollUtil.isNotEmpty(selectedIds)) {
            wrapper.in(FmsTaxRefundCustomsGoodsDeclaration::getId, selectedIds);
        }
        return declarationMapper.selectList(wrapper).stream().collect(Collectors.toMap(
                FmsTaxRefundCustomsGoodsDeclaration::getCustomsNo, Function.identity(), (a, b) -> a));
    }

    /**
     * 删除单票的单证原件附件（详情抽屉"附件胶囊"删除，对齐付款单 deleteFile 先例模式）：
     * <ol>
     *   <li>票存在性校验（逻辑删过滤——已删票的附件随票不可管理）；</li>
     *   <li>归属校验：待删 relatedId 必须属于该票的单证原件（objType=204），防越权删除
     *       其它票/其它模块的附件关系（与付款单先例同款；差异：不限制"仅上传人可删"——
     *       原件多为导入挂载，票数据权限已锚定可见范围）；</li>
     *   <li>物理删除关联行（sys_file_related 无软删列，系统约定；文件本体 sys_file/OSS 不动）；</li>
     *   <li>操作埋点（类型 10 原件删除）；备案库资料经惰性重建自动移除，零埋点。</li>
     * </ol>
     *
     * @param req 系统通用附件结构（objId=报关单主键；deleteIdList=待删附件的 relatedId 集合，非 fileId）
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteOriginalRelated(BizFileReq req) {
        if (req == null || req.getObjId() == null || CollUtil.isEmpty(req.getDeleteIdList())) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_ORIGINAL_DELETE_INVALID);
        }
        FmsTaxRefundCustomsGoodsDeclaration declaration = declarationMapper.selectById(req.getObjId());
        if (declaration == null) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_DECLARATION_NOT_EXIST);
        }
        Set<Long> ownRelatedIds = fileRelatedSearchService.getFullFileByObjIdAndObjType(
                        req.getObjId(), FileObjTypeEnum.GOODS_CUSTOMS_ORIGINAL.getObjType()).stream()
                .map(BizFileResp::getRelatedId).collect(Collectors.toSet());
        boolean illegal = req.getDeleteIdList().stream().anyMatch(id -> !ownRelatedIds.contains(id));
        if (illegal) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_ORIGINAL_DELETE_INVALID);
        }
        sysFileRelatedService.deleteRelatedByIds(req.getDeleteIdList());
        materialTriggerService.syncDocuments(FilingMaterialTypeEnum.CUSTOMS_ORIGINAL,
                List.of(declaration.getId()), declaration.getOrgId());
        operationLogService.record(TaxRefundOperationTypeEnum.GOODS_ORIGINAL_DELETE, req.getDeleteIdList().size());
    }

    private DefaultTransactionDefinition defaultDefinition() {
        DefaultTransactionDefinition def = new DefaultTransactionDefinition();
        def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        return def;
    }
}
