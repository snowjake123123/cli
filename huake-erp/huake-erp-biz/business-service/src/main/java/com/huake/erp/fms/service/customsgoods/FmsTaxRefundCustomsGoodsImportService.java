package com.huake.erp.fms.service.customsgoods;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.dao.BizImportBatchMapper;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.ByteArrayMultipartFile;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.customsgoods.entity.FmsTaxRefundCustomsGoodsContainer;
import com.huake.erp.fms.customsgoods.entity.FmsTaxRefundCustomsGoodsDeclaration;
import com.huake.erp.fms.customsgoods.entity.FmsTaxRefundCustomsGoodsItem;
import com.huake.erp.fms.customsgoods.enums.DuplicateStrategyEnum;
import com.huake.erp.fms.service.customsgoods.parser.FmsTaxRefundCustomsGoodsBatchFileParser;
import com.huake.erp.fms.service.customsgoods.parser.FmsTaxRefundCustomsGoodsSingleFileParser;
import com.huake.erp.fms.service.customsgoods.parser.FmsTaxRefundCustomsGoodsOriginalQrParser;
import com.huake.erp.fms.customsgoods.vo.req.FmsTaxRefundCustomsGoodsImportConfirmReqVo;
import com.huake.erp.fms.customsgoods.vo.req.FmsTaxRefundCustomsGoodsImportReqVo;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsImportCheckRespVo;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsImportConfirmRespVo;
import com.huake.erp.fms.customsgoods.vo.resp.FmsTaxRefundCustomsGoodsImportValidateRespVo;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsGoodsContainerMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsGoodsDeclarationMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsGoodsItemMapper;
import com.huake.erp.fms.service.filing.FmsTaxRefundFilingService;
import com.huake.erp.fms.service.workbench.FmsTaxRefundOperationLogService;
import com.huake.erp.fms.workbench.enums.TaxRefundOperationTypeEnum;
import com.huake.erp.wms.util.ImportProcessExcelWriteUtil;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.constants.BaseDataTypeConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.SysFileVo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.validation.ConstraintViolation;
import javax.validation.Validator;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * 货物报关单单证导入服务。
 * 当前实现批量导入（BATCH）：单一窗口导出模板（HTML 格式 .xls / 真 Excel）解析、
 * 行级校验（仅海关编号缺失阻断，其余警示不阻断，4.7.1）、库内重复数据覆盖/跳过策略（R-08）、
 * 单证原件二维码识别匹配挂票（R-05/D-06）、导入批次写入与操作记录埋点。
 * check → confirm 两段式；confirm 同步执行并整体事务回滚（大数据量异步优化预留）。
 * 单一导入（SINGLE）为本期后续实现，见 TODO。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Slf4j
@Service
public class FmsTaxRefundCustomsGoodsImportService {

    /** 校验条目作用范围 */
    private static final String SCOPE_ROW = "ROW";
    private static final String SCOPE_FILE = "FILE";
    private static final String SCOPE_ORIGINAL = "ORIGINAL";

    /** 报关状态固定枚举（静态漏斗口径：暂存/放行/结关） */
    private static final Set<String> CUSTOMS_STATUS_ENUMS = Set.of("暂存", "放行", "结关");

    /** 组织内重复二次确认窗口（秒）：思考锁/票据 TTL = 10分30秒，比前端倒计时多 30 秒，用于覆盖网络与操作损耗 */
    private static final long CONFIRM_WAIT_SECONDS = 630L;

    /** 前端倒计时秒数（10 分钟）：needConfirmExpireSeconds 返回值，与确认窗口的差值即损耗缓冲 */
    private static final int CONFIRM_COUNTDOWN_SECONDS = 600;

    /** 业务键：批量导入（Redis 锁/票据/缓存后缀） */
    private static final String BIZ_KEY_BATCH = "customsGoodsBatch";

    /** 业务键：单一导入（Redis 锁/票据/缓存后缀） */
    private static final String BIZ_KEY_SINGLE = "customsGoodsSingle";

    /** 日期支持格式：YYYY-MM-DD 与 YYYY/MM/DD，统一转 YYYY-MM-DD 存储（R-02） */
    private static final List<String> DATE_PATTERNS = List.of("yyyy-MM-dd", "yyyy/MM/dd");

    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileService fileService;
    @Resource
    private FmsTaxRefundCustomsGoodsDeclarationMapper declarationMapper;
    @Resource
    private FmsTaxRefundCustomsGoodsItemMapper itemMapper;
    @Resource
    private FmsTaxRefundCustomsGoodsContainerMapper containerMapper;
    @Resource
    private BizImportBatchMapper bizImportBatchMapper;
    @Resource
    private FmsTaxRefundCustomsGoodsImportBatchService importBatchService;
    @Resource
    private DataSourceTransactionManager transactionManager;
    @Resource
    private ImportProgressService importProgressService;
    @Resource
    private ImportMessageConverter importMessageConverter;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private SysBaseDataService sysBaseDataService;
    @Resource
    private ImportProcessExcelWriteUtil importProcessExcelWriteUtil;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private FmsTaxRefundOperationLogService operationLogService;
    @Resource
    private FmsTaxRefundFilingService filingService;
    @Resource
    private com.huake.erp.fms.service.FmsCustomsDictService customsDictService;
    @Resource
    private Validator validator;

    // ==================== 对外接口 ====================

    /**
     * 批量导入入口（薄封装）：纯校验返回校验报告，逻辑见 {@link #importEntryCheck}。
     */
    public FmsTaxRefundCustomsGoodsImportValidateRespVo importBatchCheck(FmsTaxRefundCustomsGoodsImportReqVo req) {
        return importEntryCheck(req, BIZ_KEY_BATCH, () -> buildCheckContext(req));
    }

    /**
     * 单一导入入口（薄封装，一文件一票多文件提交）：纯校验返回校验报告，逻辑见 {@link #importEntryCheck}，
     * 校验逻辑见 {@link #buildSingleCheckContext}（跨文件海关编号重复报错 AC-35）。
     */
    public FmsTaxRefundCustomsGoodsImportValidateRespVo importSingleCheck(FmsTaxRefundCustomsGoodsImportReqVo req) {
        return importEntryCheck(req, BIZ_KEY_SINGLE, () -> buildSingleCheckContext(req));
    }

    /**
     * 导入校验统一入口（批量/单一共用骨架，产品确认口径 2026-11-07 二次修订），返回校验报告 FmsTaxRefundCustomsGoodsImportValidateRespVo：
     * <p><b>纯校验、永不写库</b>——无论能否导入都需要用户确认后调 /{bizKey}/confirm 执行导入（confirm 是唯一导入入口，
     * 届时才返回 ImportProcess/taskId）：</p>
     * <ul>
     *   <li>行级错误/文件级失败（海关编号缺失、文件内报关单号重复、格式非法等）仅剔除该行/该文件并在
     *       checkResults 展示，不影响其他数据；</li>
     *   <li>返回 needConfirm（true=与组织内已有数据重复，confirm 时必须选择覆盖/跳过策略；false=无重复，confirm 直接执行）、
     *       duplicates（组织内重复列表）、totalRows/validRows/abnormalCount/duplicateCount（数量口径）、
     *       confirmTicket（一次性确认凭证，所有情况发放，confirm 必传）与 needConfirmExpireSeconds（前端倒计时，
     *       窗口内未确认则凭证过期需重新校验）；</li>
     *   <li>思考锁（TTL=确认窗口 630 秒）校验完成后保持，窗口内冻结同组织其他导入，超时自动解冻；</li>
     *   <li>本次导入请求（文件引用）同步缓存（TTL=630 秒），confirm 无需前端重传附件。</li>
     * </ul>
     *
     * 两种情况不进入确认阶段：（文件级失败 templateError / 可导入 0 条 preparedMap 空）：
     * 立即释放思考锁、不发放确认凭证与请求缓存（confirmTicket=null，前端仅展示错误明细、隐藏确认按钮），
     * 避免 630 秒无意义的组织级导入冻结与 0 条批次留痕。</p>
     *
     * @param req         导入请求（SysFile 引用）
     * @param bizKey      业务键（Redis 锁/票据/缓存后缀：customsGoodsBatch / customsGoodsSingle）
     * @param checkLoader 校验上下文构建器（批量/单一各自的解析校验）
     * @return 校验报告（不写库，导入统一由 confirm 执行）
     */
    private FmsTaxRefundCustomsGoodsImportValidateRespVo importEntryCheck(FmsTaxRefundCustomsGoodsImportReqVo req, String bizKey, Supplier<CheckContext> checkLoader) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 思考期锁（短 TTL = 确认窗口 630 秒）：校验完成后保持给用户确认倒计时，超时自动过期避免长期冻结组织导入；
        // 执行锁（长 TTL 30 分钟）仅在 confirm 异步写库时使用，本方法纯校验不涉及
        String lockKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(), bizKey, user.getOrgId());
        String ticketKey = String.format(CommonCachePrefix.IMPORT_LOCK,
                user.getTenantId(), bizKey + "Ticket", user.getOrgId());
        // 思考锁 value = 本次导入唯一 token：兼作思考锁释放匹配值、确认票据值、前端回传确认凭证（三者同源）
        String lockToken = String.valueOf(IdWorker.getId());
        Boolean locked = RedisUtil.tryLock(lockKey, lockToken, CONFIRM_WAIT_SECONDS, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(locked)) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_IMPORT_CONCURRENT);
        }
        try {
            CheckContext ctx = checkLoader.get();
            FmsTaxRefundCustomsGoodsImportValidateRespVo resp = new FmsTaxRefundCustomsGoodsImportValidateRespVo();
            // 统计兜底：文件级失败（无附件/文件读取失败/模板错误）时 loader 未设置 statistics，
            // 统一按 0 返回结构化统计（totalRows/validRows/abnormalCount 等恒有值），前端无需对 null 特判
            FmsTaxRefundCustomsGoodsImportCheckRespVo.Statistics stats = ctx.checkResp.getStatistics();
            resp.setTotalRows(stats == null ? 0 : stats.getTotalRows());
            resp.setValidRows(ctx.preparedMap.size());
            resp.setAbnormalCount(countRowScopeErrors(ctx.checkResp) + ctx.skippedIeFlagRows);
            resp.setDuplicateCount(ctx.checkResp.getDuplicates().size());
            resp.setDuplicates(ctx.checkResp.getDuplicates());
            resp.setOriginalMatches(ctx.checkResp.getOriginalMatches());
            // 确认凭证 + 请求缓存（所有情况发放，TTL=确认窗口 630 秒）：confirm 是唯一导入入口，无需前端重传附件；
            // 文件实体已在上传服务，confirm 受理后按缓存引用重新加载解析（以最新库内状态实时判定）
            RedisUtil.strSet(ticketKey, lockToken, CONFIRM_WAIT_SECONDS);
            String reqCacheKey = String.format(CommonCachePrefix.IMPORT_LOCK,
                    user.getTenantId(), bizKey + "Req", user.getOrgId());
            RedisUtil.strSet(reqCacheKey, JSON.toJSONString(req), CONFIRM_WAIT_SECONDS);
            // 校验面板数据：行级错误/警示逐条透传（rowNumber/code/fileName 完整）
            List<ImportValidatorResult> checkResults = new ArrayList<>();
            for (FmsTaxRefundCustomsGoodsImportCheckRespVo.Item error : ctx.checkResp.getErrors()) {
                ImportValidatorResult result = ImportValidatorResult.error(error.getMsg());
                result.setRowNumber(error.getRowNumber());
                result.setCode(error.getCode());
                result.setFileName(error.getFileName());
                checkResults.add(result);
            }
            for (FmsTaxRefundCustomsGoodsImportCheckRespVo.Item warn : ctx.checkResp.getWarns()) {
                ImportValidatorResult result = ImportValidatorResult.warn(warn.getMsg());
                result.setRowNumber(warn.getRowNumber());
                result.setCode(warn.getCode());
                result.setFileName(warn.getFileName());
                checkResults.add(result);
            }
            // 校验汇总（数量口径：可导入数/异常数/组织内重复数）；
            // 模板不符时对齐发票存根失败形态：仅剩错误条目，不再输出「校验完成…」汇总；
            // 单一导入按文件口径措辞并带文件名（批量无文件上下文，fileName 为空）
            if (!ctx.templateError) {
                ImportValidatorResult summary = ImportValidatorResult.normal(String.format(
                        ctx.fileNames.isEmpty()
                                ? "校验完成：可导入 %d 条，异常 %d 条，与组织内已有数据重复 %d 条，请确认后导入"
                                : "校验完成：可导入 %d 个文件，异常 %d 个，与组织内已有数据重复 %d 个，请确认后导入",
                        resp.getValidRows(), resp.getAbnormalCount(), resp.getDuplicateCount()));
                if (!ctx.fileNames.isEmpty()) {
                    summary.setFileName(String.join("、", ctx.fileNames.values()));
                }
                checkResults.add(summary);
            }
            resp.setCheckResults(checkResults);
            // 错误信息回写 Excel（对齐发票存根 writeErrorExcel1）：存在行级错误时，把 HTML 模板数据重建为
            // 真 xlsx（行索引=rowNumber-1 与工具约定吻合），在末尾新列写红色错误信息并上传，供用户下载修正后重导；
            // 仅批量模式生成（单一为多文件、模板错误无行号，均不适用）
            boolean hasRowErrors = ctx.checkResp.getErrors().stream()
                    .anyMatch(e -> e.getRowNumber() != null);
            if (BIZ_KEY_BATCH.equals(bizKey) && hasRowErrors && ctx.parseResult != null) {
                try {
                    ImportProcess carrier = new ImportProcess();
                    carrier.setImportResultList(checkResults);
                    carrier.setHeadRowIndex(1);
                    carrier.setErrorExcelFileName(req.getExcelFiles().get(0).getFileRealName());
                    importProcessExcelWriteUtil.writeErrorExcel1(19, carrier,
                            rebuildTemplateXlsx(ctx.parseResult), user.getTenantId(), user.getOrgId());
                    resp.setErrorExcelUrl(carrier.getUrl());
                    resp.setErrorExcelName(carrier.getErrorExcelFileName());
                } catch (Exception e) {
                    // 回写失败（文件服务异常等）不影响校验结果，仅前端无下载入口
                    log.warn("货物报关单导入错误信息回写 Excel 失败, bizKey={}", bizKey, e);
                }
            }
            // 文件级失败（模板不符/全部文件失败）或可导入 0 条：不进入确认阶段——
            // 立即释放思考锁（同组织他人与本人修正文件后可立即重新校验，不再空锁 630 秒）；
            // 不发放确认凭证与请求缓存（confirmTicket=null，前端据此仅展示错误明细、隐藏确认按钮）；
            // 无凭证即无法 confirm，天然不产生 0 条批次留痕
            if (ctx.templateError || ctx.preparedMap.isEmpty()) {
                RedisUtil.unlock(lockKey, lockToken);
                return resp;
            }
            resp.setNeedConfirm(ctx.needConfirm);
            resp.setNeedConfirmExpireSeconds(CONFIRM_COUNTDOWN_SECONDS);
            resp.setConfirmTicket(lockToken);
            return resp;
        } catch (Exception e) {
            // 校验/组装异常：释放思考锁后抛出（思考锁短 TTL 亦兜底自动过期）
            RedisUtil.unlock(lockKey, lockToken);
            throw e;
        }
    }
    /**
     * 批量导入二次确认
     */
    public ImportProcess importBatchConfirm(FmsTaxRefundCustomsGoodsImportConfirmReqVo req) {
        return importConfirmEntry(req, BIZ_KEY_BATCH, "customsGoodsBatchReq");
    }

    /**
     * 单一导入二次确认
     */
    public ImportProcess importSingleConfirm(FmsTaxRefundCustomsGoodsImportConfirmReqVo req) {
        return importConfirmEntry(req, BIZ_KEY_SINGLE, "customsGoodsSingleReq");
    }

    /**
     * 批量导入取消（薄封装）：用户在校验报告上放弃导入时调用，立即归还组织导入权。
     */
    public boolean importBatchCancel(FmsTaxRefundCustomsGoodsImportConfirmReqVo req) {
        return importCancelEntry(req, BIZ_KEY_BATCH, "customsGoodsBatchReq");
    }

    /**
     * 单一导入取消（薄封装）：用户在校验报告上放弃导入时调用，立即归还组织导入权。
     */
    public boolean importSingleCancel(FmsTaxRefundCustomsGoodsImportConfirmReqVo req) {
        return importCancelEntry(req, BIZ_KEY_SINGLE, "customsGoodsSingleReq");
    }

    /**
     * 取消校验/导入统一入口（幂等）：用户在校验报告阶段放弃导入时，主动清理确认窗口的三把 key
     * （思考锁/确认票据/请求缓存），立即归还组织导入权——否则思考锁最长占用 10 分钟阻塞同组织导入。
     * <ul>
     *   <li>凭证匹配（= 本次校验发起者本人）才执行清理，防止他人破坏进行中的确认窗口；</li>
     *   <li>confirm 受理后票据已消费、思考锁已释放，此时调取消凭证不匹配 → 幂等返回 false（导入已在执行不提供中途取消）；</li>
     *   <li>用户未调取消（如直接关闭页面）时由 630 秒自然过期兜底，本接口仅是「立即归还」的优化。</li>
     * </ul>
     *
     * @param req            取消请求（仅需 confirmTicket；confirm 受理后票据已消费，取消返回 false）
     * @param bizKey         业务键（锁/票据后缀）
     * @param reqCacheSuffix 请求缓存后缀（与 importEntry 写入的一致）
     * @return true=取消成功（key 已清理）；false=无需取消（窗口已过期/凭证不匹配/confirm 已受理/重复取消）
     */
    private boolean importCancelEntry(FmsTaxRefundCustomsGoodsImportConfirmReqVo req, String bizKey, String reqCacheSuffix) {
        SecurityUserInfo user = SecurityUtil.getUser();
        String ticketKey = String.format(CommonCachePrefix.IMPORT_LOCK,
                user.getTenantId(), bizKey + "Ticket", user.getOrgId());
        String lockKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(), bizKey, user.getOrgId());
        // 幂等：票据不存在（已过期/已消费/重复取消）直接返回 false，不视为错误
        String ticket = RedisUtil.strGet(ticketKey);
        if (StrUtil.isBlank(ticket) || StrUtil.isBlank(req.getConfirmTicket())
                || !req.getConfirmTicket().equals(ticket)) {
            return false;
        }
        // 本人取消：清理三把 key——删票据/请求缓存 + 按凭证值释放思考锁（匹配释放，不会误删他人锁）
        RedisUtil.delete(ticketKey);
        String reqCacheKey = String.format(CommonCachePrefix.IMPORT_LOCK,
                user.getTenantId(), reqCacheSuffix, user.getOrgId());
        RedisUtil.delete(reqCacheKey);
        RedisUtil.unlock(lockKey, ticket);
        return true;
    }

    /**
     * @param req            确认请求（confirmTicket + duplicateStrategy，无需重传附件——文件引用已在确认窗口内缓存）
     * @param bizKey         业务键（锁/票据后缀）
     * @param reqCacheSuffix 请求缓存后缀（与 importEntry 写入的一致）
     * @return 导入任务（taskId，前端轮询全局 common/import/process/redis/{taskId}）
     */
    private ImportProcess importConfirmEntry(FmsTaxRefundCustomsGoodsImportConfirmReqVo req, String bizKey, String reqCacheSuffix) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 确认凭证校验：importEntry 校验完成时发放的一次性凭证（TTL 与思考锁一致 630 秒），请求携带的凭证须与
        // Redis 中的票据严格匹配——他人重新校验会覆盖票据使旧凭证自动失效，防止超时确认搭便车
        String ticketKey = String.format(CommonCachePrefix.IMPORT_LOCK,
                user.getTenantId(), bizKey + "Ticket", user.getOrgId());
        String ticket = RedisUtil.strGet(ticketKey);
        if (StrUtil.isBlank(req.getConfirmTicket()) || !req.getConfirmTicket().equals(ticket)) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_CONFIRM_EXPIRED);
        }
        // 取回入口时缓存的导入请求（文件引用）：confirm 无需前端重传附件，
        // 文件实体已在上传服务，受理后按缓存引用重新加载解析（以最新库内状态实时判定）
        String reqCacheKey = String.format(CommonCachePrefix.IMPORT_LOCK,
                user.getTenantId(), reqCacheSuffix, user.getOrgId());
        String cachedReqJson = RedisUtil.strGet(reqCacheKey);
        if (StrUtil.isBlank(cachedReqJson)) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_CONFIRM_EXPIRED);
        }
        FmsTaxRefundCustomsGoodsImportReqVo cachedReq = JSON.parseObject(cachedReqJson, FmsTaxRefundCustomsGoodsImportReqVo.class);
        if (cachedReq == null || CollUtil.isEmpty(cachedReq.getExcelFiles())) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_IMPORT_EXCEL_REQUIRED);
        }
        // 本次确认选择的重复策略（1 覆盖导入默认 / 2 跳过导入；needConfirm=false 时可不传，默认覆盖）
        DuplicateStrategyEnum strategy = req.getDuplicateStrategy() != null
                && req.getDuplicateStrategy() == DuplicateStrategyEnum.SKIP.getValue()
                ? DuplicateStrategyEnum.SKIP : DuplicateStrategyEnum.COVER;
        // 执行锁（长 TTL）：写库互斥，异步任务结束 finally 释放；思考锁/票据保留至自然过期
        String confirmLockKey = String.format(CommonCachePrefix.IMPORT_LOCK,
                user.getTenantId(), bizKey + "Confirm", user.getOrgId());
        // 思考锁 key（confirm 受理时主动释放：思考期结束，后续导入由执行锁正确互斥）
        String lockKey = String.format(CommonCachePrefix.IMPORT_LOCK, user.getTenantId(), bizKey, user.getOrgId());
        Boolean locked = RedisUtil.tryLock(confirmLockKey, 1, NumberConstants.HALF_HOURS_SECONDS, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(locked)) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_IMPORT_CONCURRENT);
        }
        // 一次性消费凭证与请求缓存 + 确认受理即结束思考期：删票据（防同凭证重复确认）、释放思考锁（value=凭证匹配）
        RedisUtil.delete(ticketKey);
        RedisUtil.delete(reqCacheKey);
        RedisUtil.unlock(lockKey, req.getConfirmTicket());
        // 全局标准：confirm 返回并缓存基类 ImportProcess（taskId/进度/逐行结果），汇总统计在 parsedData
        ImportProcess process = importProgressService.start();
        java.util.Locale locale = UserLocaleContextHolder.getLocale();
        threadPoolTaskExecutor.execute(() -> {
            TransactionStatus status = transactionManager.getTransaction(defaultDefinition());
            try {
                HuakeSecurityContextHolder.setContext(user);
                UserLocaleContextHolder.setLocale(locale);
                List<ImportValidatorResult> irList = new ArrayList<>();
                irList.add(ImportValidatorResult.normal("解析导入文件..."));
                process.setProcessWithResult(20, irList);
                importProgressService.setProgress(process);

                // 根据不同的业务键构建不同的校验上下文
                CheckContext ctx = BIZ_KEY_SINGLE.equals(bizKey)
                        ? buildSingleCheckContext(cachedReq) : buildCheckContext(cachedReq);
                // 兜底：重新解析后无可导入数据（文件级失败或 0 条可导入）——正常情况下校验阶段已拦截
                // （不发凭证无法 confirm），此处防御异常调用：抛业务异常走 catch 回滚（零落库、不写批次），
                // 前端展示 i18n 文案，执行锁由 finally 释放
                if (ctx.templateError || ctx.preparedMap.isEmpty()) {
                    throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_IMPORT_EMPTY);
                }
                // 进度推进点（45%）：基类 setProcessWithResult 自动检查取消标记（用户点取消 → 抛
                // IMPORT_CANCELLED → 回滚零落库），同时把「校验完成、即将写库」状态推给前端
                process.setProcessWithResult(45, irList);
                FmsTaxRefundCustomsGoodsImportConfirmRespVo resp = doImportWrite(ctx, cachedReq,
                        BIZ_KEY_SINGLE.equals(bizKey)
                                ? FmsTaxRefundCustomsGoodsImportBatchService.BATCH_TYPE_GOODS_IMPORT_SINGLE
                                : FmsTaxRefundCustomsGoodsImportBatchService.BATCH_TYPE_GOODS_IMPORT_BATCH,
                        strategy, user, process, irList,
                        BIZ_KEY_SINGLE.equals(bizKey)
                                ? TaxRefundOperationTypeEnum.GOODS_SINGLE_FILE_IMPORT
                                : TaxRefundOperationTypeEnum.GOODS_LIST_FILE_IMPORT);
                // 外层唯一物理提交点：commit 成功=数据已入库；提交成功后仅做通知类动作（全部吞异常），
                // 保证「报成功=已入库、报失败=未入库」铁律
                transactionManager.commit(status);
                try {
                    // 汇总统计（成功/失败/重复策略/原件份数/批次号）随进度返回，前端从 parsedData 读取
                    process.setParsedData(JSON.parseObject(JSON.toJSONString(resp)));
                    process.setImportStatus(true);
                    importProgressService.setProgress(process);
                } catch (Exception notifyEx) {
                    // 已提交成功：通知失败（Redis 抖动）仅记日志，不得把导入报成失败
                    log.warn("货物报关单导入已成功但结果上报失败, batchNo={}", resp.getBatchNo(), notifyEx);
                }
            } catch (ServiceException e) {
                log.error("货物报关单导入确认失败(业务异常), bizKey={}", bizKey, e);
                // rollback 防御：事务已提交/已回滚时不再重复回滚，避免掩盖真实异常
                if (status != null && !status.isCompleted()) {
                    transactionManager.rollback(status);
                }
                // 取消（IMPORT_CANCELLED，基类 setter 已置 cancelStatus 并添加「导入已取消！」条目）：
                // 此路径严禁再调 process 的 setter（基类发现 isCancel 会再次抛出造成递归），
                // 直接用 service 层 setProgress 写终态（无检查）
                boolean cancelled = Boolean.TRUE.equals(process.getCancelStatus());
                if (!cancelled) {
                    // 非取消业务异常：展示 i18n 文案（对齐 BP 供应商导入先例）
                    process.getImportResultList().add(ImportValidatorResult.error(
                            importMessageConverter.convertMessage(e.getResultCode(), locale)));
                    process.setImportStatus(false);
                }
                importProgressService.setProgress(process);
            } catch (DataIntegrityViolationException e) {
                log.error("货物报关单导入确认失败(数据约束), bizKey={}", bizKey, e);
                if (status != null && !status.isCompleted()) {
                    transactionManager.rollback(status);
                }
                // 数据库约束拒绝（字段超长/数值越界等）：友好文案兜底——正常已被注解守门拦截，此处为最后防线
                process.getImportResultList().add(ImportValidatorResult.error(
                        "导入失败：存在字段超长或数值越界的数据，数据库拒绝写入，请修正后重新导入"));
                process.setImportStatus(false);
                process.setProgress(100.0);
                importProgressService.setProgress(process);
            } catch (Exception e) {
                log.error("货物报关单导入确认失败(系统异常), bizKey={}", bizKey, e);
                // rollback 防御：事务已提交/已回滚时不再重复回滚，避免掩盖真实异常
                if (status != null && !status.isCompleted()) {
                    transactionManager.rollback(status);
                }
                try {
                    process.setImportStatus(false);
                    process.getImportResultList().add(ImportValidatorResult.error("导入失败：" + e.getMessage()));
                    process.setProgress(100.0);
                    importProgressService.setProgress(process);
                } catch (Exception notifyEx) {
                    // 失败态上报失败（Redis 抖动）仅记日志
                    log.warn("货物报关单导入失败态上报失败, bizKey={}", bizKey, notifyEx);
                }
            } finally {
                HuakeSecurityContextHolder.clearContext();
                UserLocaleContextHolder.clear();
                importProgressService.endProgress(process);
                // 异步任务结束（成功/失败）即释放执行锁；思考锁/票据自然过期
                RedisUtil.unlock(confirmLockKey, 1);
            }
        });
        return process;
    }

    /**
     * 导入进度查询复用全局接口：GET {@code common/import/process/redis/{taskId}}
     * （ImportProcessController → ImportProgressService.getProgress，Redis key import:progress:{taskId}），
     * 本服务不再单独提供进度接口。
     */

    // ==================== 校验上下文构建 ====================

    /**
     * 解析 + 行级校验 + 库内查重 + 原件识别匹配，产出 check 面板数据与 confirm 可执行上下文。
     */
    private CheckContext buildCheckContext(FmsTaxRefundCustomsGoodsImportReqVo req) {
        CheckContext ctx = new CheckContext();
        FmsTaxRefundCustomsGoodsImportCheckRespVo resp = new FmsTaxRefundCustomsGoodsImportCheckRespVo();
        resp.setErrors(new ArrayList<>());
        resp.setWarns(new ArrayList<>());
        resp.setDuplicates(new ArrayList<>());
        resp.setOriginalMatches(new ArrayList<>());
        ctx.checkResp = resp;

        // 1. 文件基础校验（导入模式由调用接口区分：/importBatch 批量、/importOriginal 原件、/importSingle 单一[本期后续]）；
        //    扩展名/大小对齐发票存根 basicValidate 模式：HTTP 层直接 ofFail 拒绝（74109/74110）
        if (CollUtil.isEmpty(req.getExcelFiles())) {
            resp.getErrors().add(item(SCOPE_FILE, null, null,
                    "fms.customsGoods.import.excelRequired", "请上传报关数据 Excel 文件"));
            return ctx;
        }
        SysFile excelSysFile = req.getExcelFiles().get(0);
        String excelExt = StrUtil.subAfter(StrUtil.nullToEmpty(excelSysFile.getFileRealName()), ".", true).toLowerCase();
        if (!"xls".equals(excelExt) && !"xlsx".equals(excelExt)) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_TEMPLATE_SUFFIX);
        }
        byte[] excelBytes = loadFileBytes(excelSysFile);
        if (excelBytes == null || excelBytes.length == 0) {
            resp.getErrors().add(item(SCOPE_FILE, null, excelSysFile.getFileRealName(),
                    "fms.customsGoods.import.fileEmpty", "Excel 文件读取失败或内容为空"));
            return ctx;
        }
        if (excelBytes.length > FmsTaxRefundCustomsGoodsBatchFileParser.MAX_FILE_SIZE) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_TEMPLATE_SIZE);
        }

        // 2. 模板解析与表头校验（文件级，任一不通过整体不导入）；
        //    模板不符对齐发票存根口径：主 ERROR 为「导入失败:请检查模板是否正确」（IMPORT_TEMPLATE_ERROR，i18n），
        //    紧随一条精确原因（本 parser 可定位到具体列），并标记 templateError——校验报告不再输出
        //    「校验完成…」汇总（与发票存根失败时仅剩错误条目的形态一致）
        FmsTaxRefundCustomsGoodsBatchFileParser.BatchParseResult parseResult =
                FmsTaxRefundCustomsGoodsBatchFileParser.parse(excelBytes, excelSysFile.getFileRealName());
        if (StrUtil.isNotBlank(parseResult.getFileError())) {
            Map<String, String> importMessageMap = importMessageConverter.getMessage();
            resp.getErrors().add(item(SCOPE_FILE, null, excelSysFile.getFileRealName(),
                    "fms.customsGoods.import.templateError",
                    importMessageMap.get(ImportConstants.IMPORT_TEMPLATE_ERROR)));
            resp.getErrors().add(item(SCOPE_FILE, null, excelSysFile.getFileRealName(),
                    "fms.customsGoods.import.parseFail", parseResult.getFileError()));
            ctx.templateError = true;
            return ctx;
        }
        ctx.parseResult = parseResult;

        // 3. 行级校验（海关编号缺失/文件内重复行 → 错误该行不导入；其余必填缺失仅警示不阻断，4.7.1）
        Map<String, Integer> inFileDialog = new LinkedHashMap<>();
        for (FmsTaxRefundCustomsGoodsBatchFileParser.RowData row : parseResult.getRows()) {
            validateRow(row, resp, inFileDialog, ctx);
        }

        // 3.1 实体注解预检（@Size/@Digits 统一守门，替代原 8 列长度白名单并覆盖全部入库列）：
        //     违例行整行剔除（对齐"超长该行不导入"口径），文案带行号与中文列名；被剔行不再参与组织内查重
        for (Map.Entry<String, Integer> entry : new ArrayList<>(inFileDialog.entrySet())) {
            PreparedGoods prepared = ctx.preparedMap.get(entry.getKey());
            if (prepared == null) {
                continue;
            }
            List<String> violations = validatePrepared(prepared, "第 " + entry.getValue() + " 行");
            if (!violations.isEmpty()) {
                for (String msg : violations) {
                    resp.getErrors().add(item(SCOPE_ROW, entry.getValue(), null,
                            "fms.customsGoods.import.dataInvalid", msg + "，该行不导入"));
                }
                inFileDialog.remove(entry.getKey());
                ctx.preparedMap.remove(entry.getKey());
            }
        }

        // 4. 库内查重（与组织内已有数据重复 → needConfirm=true，用户确认策略后调 /importBatch/confirm）
        if (!inFileDialog.isEmpty()) {
            ctx.existingMap = selectExistingMap(inFileDialog.keySet());
            for (Map.Entry<String, Integer> entry : inFileDialog.entrySet()) {
                if (ctx.existingMap.containsKey(entry.getKey())) {
                    FmsTaxRefundCustomsGoodsImportCheckRespVo.Duplicate dup = new FmsTaxRefundCustomsGoodsImportCheckRespVo.Duplicate();
                    dup.setCustomsNo(entry.getKey());
                    dup.setFrom("文件第 " + entry.getValue() + " 行");
                    resp.getDuplicates().add(dup);
                }
            }
            if (!resp.getDuplicates().isEmpty()) {
                ctx.needConfirm = true;
            }
        }

        // 5. 原件识别匹配（可空；匹配目标 = 本批票号 ∪ 库内既有票号，R-05）
        matchOriginals(req.getOriginalFiles(), ctx, inFileDialog.keySet());

        // 6. 统计（validRows 以 preparedMap 为准：文件内重复组整组剔除后不再计入可导入行）
        FmsTaxRefundCustomsGoodsImportCheckRespVo.Statistics statistics = new FmsTaxRefundCustomsGoodsImportCheckRespVo.Statistics();
        statistics.setTotalRows(parseResult.getRows().size());
        statistics.setValidRows(ctx.preparedMap.size());
        statistics.setDuplicateCount(resp.getDuplicates().size());
        resp.setStatistics(statistics);
        ctx.validRows = new ArrayList<>(ctx.preparedMap.keySet());
        return ctx;
    }

    /**
     * 单一导入校验上下文（一文件一票，多文件提交，表 4-2b/4.7.2~4.7.4）：
     * 文件级失败（缺页签/报关单号缺失/格式非法）该文件不导入其余文件继续（R-09 按文件校验）；
     * 进出口标志异常文件跳过并警示；跨文件海关编号重复 → 错误「文件名A和文件名B，海关编号重复，无法导入！」
     * 涉及文件不导入（AC-35）；与组织内重复 → needConfirm（from 为文件名）。
     */
    private CheckContext buildSingleCheckContext(FmsTaxRefundCustomsGoodsImportReqVo req) {
        CheckContext ctx = new CheckContext();
        FmsTaxRefundCustomsGoodsImportCheckRespVo resp = new FmsTaxRefundCustomsGoodsImportCheckRespVo();
        resp.setErrors(new ArrayList<>());
        resp.setWarns(new ArrayList<>());
        resp.setDuplicates(new ArrayList<>());
        resp.setOriginalMatches(new ArrayList<>());
        ctx.checkResp = resp;

        if (CollUtil.isEmpty(req.getExcelFiles())) {
            resp.getErrors().add(item(SCOPE_FILE, null, null,
                    "fms.customsGoods.import.excelRequired", "请上传单一窗口导出的单个导入文件"));
            return ctx;
        }
        // 逐文件解析（文件名 → 解析数据，保持提交顺序）；单一模板仅支持 .xlsx（表 4-2b 文件级），逐文件报错不阻断其他文件
        Map<String, FmsTaxRefundCustomsGoodsSingleFileParser.SingleGoodsData> dataMap = new LinkedHashMap<>();
        Map<String, String> dataFileNames = new LinkedHashMap<>();
        for (SysFile sysFile : req.getExcelFiles()) {
            String fileName = sysFile == null ? "" : StrUtil.nullToEmpty(sysFile.getFileRealName());
            String fileExt = StrUtil.subAfter(fileName, ".", true).toLowerCase();
            if (!"xlsx".equals(fileExt)) {
                resp.getErrors().add(item(SCOPE_FILE, null, fileName,
                        "fms.customsGoods.import.suffixInvalid", "《" + fileName + "》：仅支持 .xlsx 格式的单一导入模板"));
                continue;
            }
            byte[] bytes = loadFileBytes(sysFile);
            if (bytes == null || bytes.length == 0) {
                resp.getErrors().add(item(SCOPE_FILE, null, fileName,
                        "fms.customsGoods.import.fileEmpty", "《" + fileName + "》文件读取失败或内容为空"));
                continue;
            }
            if (bytes.length > FmsTaxRefundCustomsGoodsSingleFileParser.MAX_FILE_SIZE) {
                resp.getErrors().add(item(SCOPE_FILE, null, fileName,
                        "fms.customsGoods.import.fileTooLarge", "《" + fileName + "》文件超过 20MB 大小限制"));
                continue;
            }
            FmsTaxRefundCustomsGoodsSingleFileParser.SingleParseResult parsed =
                    FmsTaxRefundCustomsGoodsSingleFileParser.parse(bytes, fileName);
            if (parsed.getFileError() != null) {
                resp.getErrors().add(item(SCOPE_FILE, null, fileName,
                        "fms.customsGoods.import.fileInvalid", parsed.getFileError()));
                continue;
            }
            for (String warn : parsed.getWarns()) {
                resp.getWarns().add(item(SCOPE_FILE, null, fileName,
                        "fms.customsGoods.import.ieFlagAbnormal", warn));
            }
            // 数值格式非法按 0 入库的警示（运费/保费/杂费/法定第二数量）：不阻断该文件导入，仅提示
            for (String warn : parsed.getNumberWarns()) {
                resp.getWarns().add(item(SCOPE_FILE, null, fileName,
                        "fms.customsGoods.import.numberInvalid", warn));
            }
            if (parsed.getData() == null) {
                // 仅警示跳过（进出口标志异常），计入失败文件数
                ctx.skippedIeFlagRows++;
                continue;
            }
            FmsTaxRefundCustomsGoodsSingleFileParser.SingleGoodsData data = parsed.getData();
            // 跨文件海关编号重复（AC-35）：涉及文件均不导入；fileName 结构化字段记录两个文件名便于前端定位
            if (dataMap.containsKey(data.getCustomsNo())) {
                String fileNameA = dataFileNames.get(data.getCustomsNo());
                resp.getErrors().add(item(SCOPE_FILE, null, fileNameA + "、" + fileName,
                        "fms.customsGoods.import.duplicateBetweenFiles",
                        fileNameA + "和" + fileName + "，海关编号重复，无法导入！"));
                dataFileNames.remove(data.getCustomsNo());
                dataMap.remove(data.getCustomsNo());
                ctx.preparedMap.remove(data.getCustomsNo());
                continue;
            }
            dataMap.put(data.getCustomsNo(), data);
            dataFileNames.put(data.getCustomsNo(), fileName);
            ctx.fileNames.put(data.getCustomsNo(), fileName);
            ctx.preparedMap.put(data.getCustomsNo(), buildSinglePrepared(data));
        }

        // 实体注解预检（@Size/@Digits 统一守门，覆盖全部入库列）：违规文件整文件剔除
        // （对齐"该文件不导入"口径，文案带文件名与中文列名），同步清理 dataMap/dataFileNames
        for (String customsNo : new ArrayList<>(ctx.preparedMap.keySet())) {
            List<String> violations = validatePrepared(ctx.preparedMap.get(customsNo),
                    "《" + StrUtil.nullToEmpty(dataFileNames.get(customsNo)) + "》海关编号" + customsNo);
            if (!violations.isEmpty()) {
                for (String msg : violations) {
                    resp.getErrors().add(item(SCOPE_FILE, null, dataFileNames.get(customsNo),
                            "fms.customsGoods.import.dataInvalid", msg + "，该文件不导入"));
                }
                ctx.preparedMap.remove(customsNo);
                dataMap.remove(customsNo);
                dataFileNames.remove(customsNo);
            }
        }

        // 币别基础资料匹配：仅对最终保留的票执行（跨文件重复已剔除的票不产生币别警示）；
        // 基础资料一次拉取全文件复用，匹配结果随校验上下文缓存，confirm 写库直接复用
        if (!dataMap.isEmpty()) {
            Map<String, MBaseData> currencyIndex = buildCurrencyIndex(loadEnabledCurrencies());
            for (String customsNo : dataMap.keySet()) {
                applyCurrencyMatch(ctx.preparedMap.get(customsNo), dataFileNames.get(customsNo), currencyIndex, resp);
            }
        }

        // 组织内查重（同批量口径；重复来源为文件名）
        if (!dataMap.isEmpty()) {
            ctx.existingMap = selectExistingMap(dataMap.keySet());
            for (Map.Entry<String, FmsTaxRefundCustomsGoodsSingleFileParser.SingleGoodsData> entry : dataMap.entrySet()) {
                if (ctx.existingMap.containsKey(entry.getKey())) {
                    FmsTaxRefundCustomsGoodsImportCheckRespVo.Duplicate dup = new FmsTaxRefundCustomsGoodsImportCheckRespVo.Duplicate();
                    dup.setCustomsNo(entry.getKey());
                    dup.setFrom("文件《" + dataFileNames.get(entry.getKey()) + "》");
                    resp.getDuplicates().add(dup);
                }
            }
            if (!resp.getDuplicates().isEmpty()) {
                ctx.needConfirm = true;
            }
        }
        ctx.validRows = new ArrayList<>(ctx.preparedMap.keySet());
        matchOriginals(req.getOriginalFiles(), ctx, ctx.preparedMap.keySet());

        FmsTaxRefundCustomsGoodsImportCheckRespVo.Statistics statistics = new FmsTaxRefundCustomsGoodsImportCheckRespVo.Statistics();
        statistics.setTotalRows(req.getExcelFiles().size());
        statistics.setValidRows(ctx.preparedMap.size());
        statistics.setDuplicateCount(resp.getDuplicates().size());
        resp.setStatistics(statistics);
        return ctx;
    }

    /** 批量、单一导入共用原件识别，确认时沿用同一规则重新解析。 */
    private void matchOriginals(List<SysFile> originalFiles, CheckContext ctx, Set<String> customsNos) {
        if (CollUtil.isEmpty(originalFiles)) {
            return;
        }
        List<FmsTaxRefundCustomsGoodsOriginalQrParser.OriginalInput> inputs = loadOriginalInputs(originalFiles);
        FmsTaxRefundCustomsGoodsOriginalQrParser.ParseResult result = FmsTaxRefundCustomsGoodsOriginalQrParser.parse(inputs);
        ctx.originalParsed = result.getParsed();
        FmsTaxRefundCustomsGoodsImportCheckRespVo resp = ctx.checkResp;
        for (String error : result.getErrors()) {
            resp.getErrors().add(item(SCOPE_ORIGINAL, null, null, "fms.customsGoods.import.originalInvalid", error));
        }

        Set<String> matchTargets = new HashSet<>(customsNos);
        matchTargets.addAll(ctx.existingMap.keySet());
        for (FmsTaxRefundCustomsGoodsOriginalQrParser.OriginalParsed parsed : ctx.originalParsed) {
            FmsTaxRefundCustomsGoodsImportCheckRespVo.OriginalMatch match = new FmsTaxRefundCustomsGoodsImportCheckRespVo.OriginalMatch();
            match.setFileName(parsed.getFileName());
            match.setCustomsNo(parsed.getCustomsNo());
            match.setMatched(parsed.getCustomsNo() != null && matchTargets.contains(parsed.getCustomsNo()));
            resp.getOriginalMatches().add(match);
            if (parsed.getCustomsNo() == null) {
                // 原件未识别到报关单号时只记录原件错误，继续导入单证信息。
                resp.getErrors().add(item(SCOPE_ORIGINAL, null, parsed.getFileName(),
                        "fms.customsGoods.import.originalNoMatch", parsed.getFileName() + "：未识别到报关单号，不挂票"));
            }
        }
    }

    /**
     * 单行校验（4.7.1）：海关编号阻断项、文本长度、双格式日期、数字列、枚举警示、进出口标志、文件内重复。
     * 可导入行登记进 inFileDialog（报关单号 → 行号）并装配 PreparedGoods（批量模板无商品/集装箱明细）。
     */
    private void validateRow(FmsTaxRefundCustomsGoodsBatchFileParser.RowData row, FmsTaxRefundCustomsGoodsImportCheckRespVo resp,
                             Map<String, Integer> inFileDialog, CheckContext ctx) {
        int rowNumber = row.getRowNumber();
        String customsNo = row.getCell("海关编号");
        if (StrUtil.isBlank(customsNo)) {
            resp.getErrors().add(item(SCOPE_ROW, rowNumber, null,
                    "fms.customsGoods.import.customsNoBlank", "第 " + rowNumber + " 行：海关编号未填写，该行不导入"));
            return;
        }
        customsNo = customsNo.trim();

        // 文本长度不再在本方法逐列校验：由实体 @Size 注解统一守门（buildCheckContext 步骤 3.1 预检剔除，
        // 覆盖全部入库列且与单一导入共用一套声明，避免双份维护）

        // 进出口日期（缺失警示不阻断；双格式转换；非法该行报错）
        Date exportDate = null;
        String dateStr = row.getCell("进出口日期");
        if (StrUtil.isBlank(dateStr)) {
            resp.getWarns().add(item(SCOPE_ROW, rowNumber, null,
                    "fms.customsGoods.import.exportDateBlank", "第 " + rowNumber + " 行：进出口日期为空！"));
        } else {
            exportDate = parseFlexibleDate(dateStr.trim());
            if (exportDate == null) {
                resp.getErrors().add(item(SCOPE_ROW, rowNumber, null,
                        "fms.customsGoods.import.dateInvalid", "第 " + rowNumber + " 行：进出口日期格式错误（" + dateStr + "）"));
                return;
            }
        }

        // 商品项数（正整数）/ 集装箱数（非负整数），非法该行报错
        Integer goodsCount = parseIntCell(row.getCell("商品项数"), false);
        if (goodsCount == null && StrUtil.isNotBlank(row.getCell("商品项数"))) {
            resp.getErrors().add(item(SCOPE_ROW, rowNumber, null,
                    "fms.customsGoods.import.numberInvalid", "第 " + rowNumber + " 行：商品项数必须为正整数"));
            return;
        }
        Integer containerCount = parseIntCell(row.getCell("集装箱数"), true);
        if (containerCount == null && StrUtil.isNotBlank(row.getCell("集装箱数"))) {
            resp.getErrors().add(item(SCOPE_ROW, rowNumber, null,
                    "fms.customsGoods.import.numberInvalid", "第 " + rowNumber + " 行：集装箱数必须为非负整数"));
            return;
        }

        // 报关状态枚举警示（模板为中文原值，未匹配不阻断）
        String customsStatus = StrUtil.trimToNull(row.getCell("报关状态"));
        if (customsStatus != null && !CUSTOMS_STATUS_ENUMS.contains(customsStatus)) {
            resp.getWarns().add(item(SCOPE_ROW, rowNumber, null,
                    "fms.customsGoods.import.statusUnknown",
                    "第 " + rowNumber + " 行：报关状态「" + customsStatus + "」未匹配枚举（暂存/放行/结关）"));
        }

        // 进出口标志：缺失警示；非「出口」跳过不导入并警示（R-02，本模块仅导入出口）
        String ieFlagText = row.getCell("进出口标志");
        boolean skipRow = false;
        if (StrUtil.isBlank(ieFlagText)) {
            resp.getWarns().add(item(SCOPE_ROW, rowNumber, null,
                    "fms.customsGoods.import.ieFlagBlank", "第 " + rowNumber + " 行：进出口标志为空！"));
        } else if (!"出口".equals(ieFlagText.trim())) {
            resp.getWarns().add(item(SCOPE_ROW, rowNumber, null,
                    "fms.customsGoods.import.ieFlagAbnormal", "第 " + rowNumber + " 行，进出口标志异常！"));
            skipRow = true;
        }

        // 文件内报关单号重复（产品确认口径 2026-11-07：无法判定重复行哪行数据正确，
        // 重复组内所有行均报错剔除、整组不导入，不影响其他行；替代 PRD R-02「重复行警示」）
        if (inFileDialog.containsKey(customsNo)) {
            // 首次发现该组重复：首现行同步补报错误并从可导入装配中移除（报错对称，两行都提醒）
            if (ctx.dupHandledNos.add(customsNo)) {
                Integer firstRow = inFileDialog.get(customsNo);
                ctx.preparedMap.remove(customsNo);
                resp.getErrors().add(item(SCOPE_ROW, firstRow, null,
                        "fms.customsGoods.import.duplicateInFile",
                        "第 " + firstRow + " 行：报关单号 " + customsNo + " 在文件内重复，该行不导入"));
            }
            resp.getErrors().add(item(SCOPE_ROW, rowNumber, null,
                    "fms.customsGoods.import.duplicateInFile",
                    "第 " + rowNumber + " 行：报关单号 " + customsNo + " 与第 " + inFileDialog.get(customsNo)
                            + " 行重复，该行不导入"));
            return;
        }
        inFileDialog.put(customsNo, rowNumber);
        if (skipRow) {
            ctx.skippedIeFlagRows++;
        } else {
            ctx.preparedMap.put(customsNo, buildBatchPrepared(row, exportDate, goodsCount, containerCount));
        }
    }

    /**
     * 批量模板单行 → 统一写库装配体（表头业务字段 + 空明细；批量模板无商品/集装箱数据，4.7.1）。
     */
    private PreparedGoods buildBatchPrepared(FmsTaxRefundCustomsGoodsBatchFileParser.RowData row, Date exportDate,
                                             Integer goodsCount, Integer containerCount) {
        FmsTaxRefundCustomsGoodsDeclaration entity = new FmsTaxRefundCustomsGoodsDeclaration();
        entity.setCustomsNo(row.getCell("海关编号").trim());
        entity.setUnifiedNo(trimToNull(row.getCell("统一编号")));
        entity.setOperateUnit(trimToNull(row.getCell("境内收发货人")));
        entity.setBillNo(trimToNull(row.getCell("提运单号")));
        entity.setExportDate(exportDate);
        // 监管方式：模板导出为中文简称（如「一般贸易」），按海关字典反查为标准 code 入库（如 0110）、
        // 未命中存 null——与单一导入（code 正向校验）统一为"库内只存字典 code"口径，展示/漏斗由查询侧翻译
        entity.setSuperviseMode(customsDictService.customsTradeCodeOrNull(row.getCell("监管方式")));
        entity.setContractNo(trimToNull(row.getCell("合同协议号")));
        entity.setGoodsCount(goodsCount);
        entity.setTransportName(trimToNull(row.getCell("运输工具名称")));
        entity.setVoyageNo(trimToNull(row.getCell("航次号")));
        entity.setCustomsStatus(trimToNull(row.getCell("报关状态")));
        entity.setDeclareUnit(trimToNull(row.getCell("申报单位名称")));
        entity.setIeFlag("E");
        entity.setDistrictCustoms(trimToNull(row.getCell("申报地海关")));
        entity.setContainerCount(containerCount);
        // 批量模板未涵盖字段（申报日期/合计金额/币别/贸易国/成交方式/境外收发货人等）保持空，可经单一导入补全（4.7.6）；
        // 覆盖已有票时这些字段不动（非空覆盖 + 派生字段仅单一导入回填，见 doImportWrite / applyDerivedFieldsOnCover）
        // 批量导入不关联币别基础资料：新票币别及币别ID为空（币别仅由单一导入采集并匹配）
        entity.setCurrency(null);
        entity.setCurrencyId(null);
        entity.setImportSource(1);
        return new PreparedGoods(entity);
    }

    /**
     * 单一模板单票 → 统一写库装配体（表头业务字段 + 商品明细 + 集装箱明细，4.7.2/4.7.3/4.7.4）。
     */
    private PreparedGoods buildSinglePrepared(FmsTaxRefundCustomsGoodsSingleFileParser.SingleGoodsData data) {
        FmsTaxRefundCustomsGoodsDeclaration entity = new FmsTaxRefundCustomsGoodsDeclaration();
        entity.setCustomsNo(data.getCustomsNo());
        entity.setUnifiedNo(data.getUnifiedNo());
        entity.setContractNo(data.getContractNo());
        entity.setExportDate(data.getExportDate());
        entity.setDeclareDate(data.getDeclareDate());
        entity.setTotalAmount(data.getTotalAmount());
        // 费用三项（运费/保费/杂费数值，单一导入新增）：合计金额已含（商品总价和+三费，费用非法按 0）
        entity.setFreightValue(data.getFreightValue());
        entity.setInsuranceValue(data.getInsuranceValue());
        entity.setOtherChargeValue(data.getOtherChargeValue());
        // 表头币别不取解析汇总值：由 applyCurrencyMatch 按商品行基础资料匹配结果汇总回填（一致才存，不一致整票置空）
        // 商品项数按商品行数统计（单一口径，覆盖导入时以本次来源口径回填，4.7.6）
        entity.setGoodsCount(data.getGoodsCount());
        entity.setContainerCount(data.getContainerCount());
        entity.setBillNo(data.getBillNo());
        // ── 海关代码类字段统一归一（GGXM-5459）：单一模板为海关代码,字典命中校验后存标准 code、缺项存 null；
        //    批量导入的中文简称走同一方法的名称反查路径；转换在装配阶段执行,校验与 confirm 重解析均按最新字典校验
        entity.setTransportMode(customsDictService.customsTransportCodeOrNull(data.getTransportMode()));
        entity.setTransportName(data.getTransportName());
        entity.setVoyageNo(data.getVoyageNo());
        entity.setSuperviseMode(customsDictService.customsTradeCodeOrNull(data.getSuperviseMode()));
        entity.setDealMode(customsDictService.customsDealModeCodeOrNull(data.getDealMode()));
        entity.setTradeCountry(data.getTradeCountry());
        entity.setDeclareUnit(data.getDeclareUnit());
        entity.setOperateUnit(data.getOperateUnit());
        entity.setOverseasConsignor(data.getOverseasConsignor());
        entity.setIeFlag(data.getIeFlag());
        entity.setDistrictCustoms(data.getDistrictCustoms());
        entity.setRecordNo(data.getRecordNo());
        entity.setLoadingPort(data.getLoadingPort());
        entity.setLevyType(customsDictService.customsLevyTypeCodeOrNull(data.getLevyType()));
        entity.setPackages(data.getPackages());
        entity.setPackagingType(customsDictService.customsPackagingTypeCodeOrNull(data.getPackagingType()));
        entity.setGrossWeight(data.getGrossWeight());
        entity.setNetWeight(data.getNetWeight());
        entity.setRemark(data.getRemark());
        entity.setImportSource(2);
        PreparedGoods prepared = new PreparedGoods(entity);
        for (FmsTaxRefundCustomsGoodsSingleFileParser.SingleItem source : data.getItems()) {
            FmsTaxRefundCustomsGoodsItem item = new FmsTaxRefundCustomsGoodsItem();
            item.setCustomsNo(data.getCustomsNo());
            item.setLineNo(source.getLineNo());
            item.setGoodsCode(source.getGoodsCode());
            item.setGoodsName(source.getGoodsName());
            item.setSpecModel(source.getSpecModel());
            item.setQty(source.getQty());
            item.setUnit(source.getUnit());
            item.setUnitPrice(source.getUnitPrice());
            item.setTotalPrice(source.getTotalPrice());
            item.setCurrency(source.getCurrency());
            item.setLegalQty(source.getLegalQty());
            item.setLegalUnit(source.getLegalUnit());
            item.setLegalSecondQty(source.getLegalSecondQty());
            item.setLegalSecondUnit(source.getLegalSecondUnit());
            // 征免方式（商品行,customs_levy_mode 字典）：同表头海关代码类字段统一归一口径
            item.setLevyMode(customsDictService.customsLevyModeCodeOrNull(source.getLevyMode()));
            item.setDestCountry(source.getDestCountry());
            item.setOriginCountry(source.getOriginCountry());
            item.setDomesticSource(source.getDomesticSource());
            prepared.getItems().add(item);
        }
        for (FmsTaxRefundCustomsGoodsSingleFileParser.SingleContainer source : data.getContainers()) {
            FmsTaxRefundCustomsGoodsContainer container = new FmsTaxRefundCustomsGoodsContainer();
            container.setCustomsNo(data.getCustomsNo());
            container.setContainerNo(source.getContainerNo());
            container.setSpec(source.getSpec());
            container.setWeightKg(source.getWeightKg());
            container.setLclFlag(source.getLclFlag());
            container.setItemRelation(source.getItemRelation());
            prepared.getContainers().add(container);
        }
        return prepared;
    }

    // ==================== 币别基础资料匹配（仅单一导入） ====================

    /**
     * 拉取启用的币别基础资料（m_base_data，baseDataType=Currency；内置资料无租户隔离）。
     * 基础资料服务异常时降级为空集——全部商品行按“未匹配”处理（警示+置空），不阻断导入。
     */
    private List<MBaseData> loadEnabledCurrencies() {
        try {
            List<MBaseData> list = sysBaseDataService.getBuildInInformation(
                    BaseDataTypeConstants.CURRENCY, EnableDisableEnum.ENABLE.getValue());
            return list == null ? Collections.emptyList() : list;
        } catch (Exception e) {
            log.warn("货物报关单单一导入：加载币别基础资料失败，按全部未匹配处理", e);
            return Collections.emptyList();
        }
    }

    /**
     * 构建币别匹配索引：英文名（如 USD）/基础资料代码/中文名（如 美元）三键，统一 trim + 小写，
     * 指向同一条基础资料；键冲突先到先得。单一窗口导出的“币制”为 3 位代码，中文名作兜底匹配。
     */
    private Map<String, MBaseData> buildCurrencyIndex(List<MBaseData> currencies) {
        Map<String, MBaseData> index = new HashMap<>();
        for (MBaseData currency : currencies) {
            for (String key : Arrays.asList(currency.getEnName(), currency.getBaseDataCode(), currency.getCnName())) {
                if (StrUtil.isNotBlank(key)) {
                    index.putIfAbsent(key.trim().toLowerCase(), currency);
                }
            }
        }
        return index;
    }

    /**
     * 单票币别基础资料匹配（单一导入，校验阶段执行，结果随校验上下文缓存供 confirm 写库复用）：
     * <ol>
     *   <li>逐行匹配：商品行币制与币别基础资料匹配——匹配上存原文 + currencyId；
     *       匹配不上 → 行级警示，该行 currency/currencyId 置空（该行其余字段照常导入）；</li>
     *   <li>表头汇总：匹配后行级币别去重——恰好 1 种 → 表头存该币别 + currencyId；
     *       多于 1 种（同一报关单内多行币别不一致）→ 票级警示，整票（全部商品行 + 表头）币别置空；
     *       0 种（均未填写/均未匹配）→ 表头置空。</li>
     * </ol>
     *
     * @param prepared      单票写库装配体（表头 + 商品行实体，直接回填 currency/currencyId）
     * @param fileName      来源文件名（警示定位）
     * @param currencyIndex 币别匹配索引（buildCurrencyIndex）
     * @param resp          校验反参（警示写入 warns）
     */
    private void applyCurrencyMatch(PreparedGoods prepared, String fileName, Map<String, MBaseData> currencyIndex,
                                    FmsTaxRefundCustomsGoodsImportCheckRespVo resp) {
        FmsTaxRefundCustomsGoodsDeclaration declaration = prepared.getDeclaration();
        String customsNo = declaration.getCustomsNo();
        // 1. 逐行匹配
        int goodsRowNumber = 0;
        for (FmsTaxRefundCustomsGoodsItem goodsItem : prepared.getItems()) {
            goodsRowNumber++;
            String raw = StrUtil.trimToNull(goodsItem.getCurrency());
            goodsItem.setCurrency(raw);
            goodsItem.setCurrencyId(null);
            if (raw == null) {
                continue;
            }
            MBaseData matched = currencyIndex.get(raw.toLowerCase());
            if (matched == null) {
                int itemNumber = ObjectUtil.defaultIfNull(goodsItem.getLineNo(), goodsRowNumber);
                resp.getWarns().add(item(SCOPE_ROW, itemNumber, fileName,
                        "fms.customsGoods.import.currencyNotMatch",
                        "《" + fileName + "》海关编号" + customsNo + " 第 " + itemNumber
                                + " 项商品：币别「" + raw + "」未匹配到币别基础资料，该行币别置空"));
                goodsItem.setCurrency(null);
            } else {
                goodsItem.setCurrencyId(matched.getBaseDataId());
            }
        }
        // 2. 表头汇总（按 currencyId 去重，原文大小写差异视为同一币别）
        Map<Long, String> distinct = new LinkedHashMap<>();
        for (FmsTaxRefundCustomsGoodsItem goodsItem : prepared.getItems()) {
            if (goodsItem.getCurrencyId() != null) {
                distinct.putIfAbsent(goodsItem.getCurrencyId(), goodsItem.getCurrency());
            }
        }
        if (distinct.size() == 1) {
            Map.Entry<Long, String> only = distinct.entrySet().iterator().next();
            declaration.setCurrencyId(only.getKey());
            declaration.setCurrency(only.getValue());
            return;
        }
        if (distinct.size() > 1) {
            resp.getWarns().add(item(SCOPE_FILE, null, fileName,
                    "fms.customsGoods.import.currencyInconsistent",
                    "《" + fileName + "》海关编号" + customsNo + "：同一报关单内多行商品币别不一致（"
                            + String.join("、", distinct.values()) + "），该票币别置空"));
            for (FmsTaxRefundCustomsGoodsItem goodsItem : prepared.getItems()) {
                goodsItem.setCurrency(null);
                goodsItem.setCurrencyId(null);
            }
        }
        declaration.setCurrency(null);
        declaration.setCurrencyId(null);
    }

    // ==================== 确认导入执行 ====================

    /**
     * 编程式整体事务执行写库：新票 insert / 覆盖票 update（batch_id 与 create_by/create_time 改写为新批次）/
     * SKIP 重复跳过 → 批次与明细 → 原件挂票 → 操作记录埋点。
     * process/irList 为 confirm 异步导入的进度载体（恒非空）；process 判空保留为防御。
     */
    private FmsTaxRefundCustomsGoodsImportConfirmRespVo doImportWrite(CheckContext ctx, FmsTaxRefundCustomsGoodsImportReqVo req,
                                                   Integer billType, DuplicateStrategyEnum strategy,
                                                   SecurityUserInfo user, ImportProcess process,
                                                   List<ImportValidatorResult> irList,
                                                   TaxRefundOperationTypeEnum importOpType) {
        FmsTaxRefundCustomsGoodsImportConfirmRespVo resp = new FmsTaxRefundCustomsGoodsImportConfirmRespVo();
        resp.setSuccessCount(0);
        resp.setFailCount(0);
        resp.setDuplicateCount(0);
        resp.setDuplicateStrategy(strategy.name());

        // 按策略分组
        List<String> toInsertNos = new ArrayList<>();
        List<String> toUpdateNos = new ArrayList<>();
        int skippedByStrategy = 0;
        for (String customsNo : ctx.validRows) {
            if (ctx.existingMap.containsKey(customsNo)) {
                if (strategy == DuplicateStrategyEnum.COVER) {
                    toUpdateNos.add(customsNo);
                } else {
                    skippedByStrategy++;
                }
            } else {
                toInsertNos.add(customsNo);
            }
        }

        long batchId = IdWorker.getId();
        String batchNo = "DRPC_" + DateUtil.format(new Date(), DatePattern.PURE_DATETIME_PATTERN)
                + "_" + BizSourceBillTypeEnum.CUSTOMS_GOODS.getDesc();
        Date now = new Date();
        List<Long> writtenIds = new ArrayList<>();
        Map<String, Long> writtenNoToId = new LinkedHashMap<>();

        // 写库前最后防线（guardSummary=null=全部通过）：正常已被校验阶段剔除（批量行剔/单一文件剔），
        // 此处防御绕过校验直接 confirm 的异常调用——违例即整体回滚，
        // 严禁让超长/越界数据到达 INSERT 被 MySQL 严格模式以裸 SQL 错误拒绝
        String guardSummary = guardWrite(ctx);
        if (guardSummary != null) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_IMPORT_DATA_INVALID, guardSummary);
        }

        // 校验完成，开始写库
        if (process != null) {
            process.setProcessWithResult(50, irList);
            importProgressService.setProgress(process);
        }
        TransactionStatus status = transactionManager.getTransaction(defaultDefinition());
        try {
            // 写库进度推进（每 100 票一次）：基类 setProcessWithResult 自动检查取消标记，
            // 用户点取消 → 抛 IMPORT_CANCELLED → 整体回滚零落库
            int totalPlanned = toInsertNos.size() + toUpdateNos.size();
            int writtenPlanned = 0;
            // 1. 新票：循环内仅装配（ID 预赋值 + NOT NULL 列默认值——insertBatchSomeColumn 将全部列
            //    显式写入 INSERT，null 不再落库默认值），收集后按批 insertBatchSomeColumn（5000 票 5000 次
            //    往返 → 10 次往返）；明细行同步收集，统一批量插入
            List<FmsTaxRefundCustomsGoodsDeclaration> insertList = new ArrayList<>(toInsertNos.size());
            List<FmsTaxRefundCustomsGoodsItem> insertItems = new ArrayList<>();
            List<FmsTaxRefundCustomsGoodsContainer> insertContainers = new ArrayList<>();
            for (String customsNo : toInsertNos) {
                PreparedGoods prepared = ctx.preparedMap.get(customsNo);
                FmsTaxRefundCustomsGoodsDeclaration entity = prepared.getDeclaration();
                entity.setId(IdWorker.getId());
                entity.setOrgId(user.getOrgId());
                entity.setTenantId(user.getTenantId());
                entity.setVersion(0);
                if (entity.getTotalAmount() == null) {
                    entity.setTotalAmount(BigDecimal.ZERO);
                }
                entity.setBatchId(batchId);
                entity.setCreateBy(user.getUserId());
                entity.setCreateTime(now);
                entity.setUpdateBy(user.getUserId());
                entity.setUpdateTime(now);
                insertList.add(entity);
                prepareDetailRows(prepared, entity, user, now, insertItems, insertContainers);
                writtenIds.add(entity.getId());
                writtenNoToId.put(customsNo, entity.getId());
                writtenPlanned++;
                advanceProgress(process, irList, writtenPlanned, totalPlanned);
            }
            // 2. 覆盖票 update：表头业务字段非空覆盖（单一导入可为批量票补全 4.7.6，未填字段不清旧值），
            //    batch_id/create_by/create_time 改写为新批次（PRD「每次做覆盖处理」）；
            //    派生字段（币别/费用）内存回填后与表头合并为一次 update（原 updateById+派生同步两次往返合并）；
            //    批量模板不含的字段（币别/费用/明细）覆盖时一律不动：批量覆盖不删旧明细，
            //    仅单一导入的商品/集装箱明细以本次为准（批量删旧 + 统一批量插入）
            List<Long> coverIds = new ArrayList<>(toUpdateNos.size());
            for (String customsNo : toUpdateNos) {
                PreparedGoods prepared = ctx.preparedMap.get(customsNo);
                FmsTaxRefundCustomsGoodsDeclaration entity = ctx.existingMap.get(customsNo);
                BeanUtil.copyProperties(prepared.getDeclaration(), entity,
                        CopyOptions.create().setIgnoreNullValue(true));
                entity.setBatchId(batchId);
                entity.setCreateBy(user.getUserId());
                entity.setCreateTime(now);
                entity.setUpdateBy(user.getUserId());
                entity.setUpdateTime(now);
                applyDerivedFieldsOnCover(entity, prepared.getDeclaration());
                boolean singleImport = Integer.valueOf(2).equals(entity.getImportSource());
                // 合并 update：entity 非空字段生成 SET；派生字段为 null 时（updateById 会跳过导致旧值残留）
                // 由 wrapper 显式置 NULL（仅单一导入；批量模板不含这些字段，不得置空），非 null 时 wrapper 条件为 false 跳过、由 entity SET 覆盖——无重复列
                LambdaUpdateWrapper<FmsTaxRefundCustomsGoodsDeclaration> coverUpdate = new LambdaUpdateWrapper<FmsTaxRefundCustomsGoodsDeclaration>()
                        .set(singleImport && entity.getCurrency() == null, FmsTaxRefundCustomsGoodsDeclaration::getCurrency, null)
                        .set(singleImport && entity.getCurrencyId() == null, FmsTaxRefundCustomsGoodsDeclaration::getCurrencyId, null)
                        .set(singleImport && entity.getFreightValue() == null,
                                FmsTaxRefundCustomsGoodsDeclaration::getFreightValue, null)
                        .set(singleImport && entity.getInsuranceValue() == null,
                                FmsTaxRefundCustomsGoodsDeclaration::getInsuranceValue, null)
                        .set(singleImport && entity.getOtherChargeValue() == null,
                                FmsTaxRefundCustomsGoodsDeclaration::getOtherChargeValue, null)
                        .eq(FmsTaxRefundCustomsGoodsDeclaration::getId, entity.getId());
                declarationMapper.update(entity, coverUpdate);
                prepareDetailRows(prepared, entity, user, now, insertItems, insertContainers);
                if (singleImport) {
                    coverIds.add(entity.getId());
                }
                writtenIds.add(entity.getId());
                writtenNoToId.put(customsNo, entity.getId());
                writtenPlanned++;
                advanceProgress(process, irList, writtenPlanned, totalPlanned);
            }
            // 2.1 单一导入覆盖票明细删旧（一次 IN 删除，原逐票 2 条 DELETE 合并；批量覆盖票不在 coverIds 内，旧明细保留）
            deleteDetailsBatch(coverIds);
            // 2.2 表头/明细批量写入（每批 500 行，多值 INSERT；分批循环推进进度并检查取消标记）
            for (List<FmsTaxRefundCustomsGoodsDeclaration> partition : ListUtil.partition(insertList, 500)) {
                declarationMapper.insertBatchSomeColumn(partition);
                if (process != null) {
                    process.setProcessWithResult(50 + 40.0 * writtenPlanned / Math.max(totalPlanned, 1), irList);
                }
            }
            insertDetailsBatch(insertItems, insertContainers);
            // 3. 导入批次 + 明细 + 源文件关联（全局标准字段 R-07；批次无条件写入——
            //    全剔除/全跳过的导入也留痕展示（bill_count=0）；bill_count=实际成功写入数，对齐公共批次服务口径）
            importBatchService.saveImportBatchAndRecords(billType, batchId, batchNo,
                    writtenIds, user, now);
            // 3.1 导入源文件关联（批量 1 个文件、单一多个文件，各写一条 related 行）
            saveSourceFileRelated(req, batchId, user, now);
            // 4./90%/备案库：原件挂票（未匹配不挂票不阻断，D-06）→ 取消检查点 → 备案库登记与主表 ID 回填
            List<String> unmatchedOriginals = new ArrayList<>();
            int originalSuccess = writeOriginalsAndRegisterFiling(ctx, user, batchId, writtenNoToId, process, irList,
                    unmatchedOriginals);
            int originalFail = ctx.originalParsed == null ? 0 : (int) ctx.originalParsed.stream()
                    .filter(p -> p.getCustomsNo() == null || !writtenNoToId.containsKey(p.getCustomsNo())).count();
            transactionManager.commit(status);
            // 5./6. 事务收尾后的通知类动作（埋点 + 进度面板）：全部吞异常——本事务为参与型（物理提交由外层
            // importConfirmEntry 的 commit 决定），收尾后任何异常都不允许把已写好的数据拖入回滚，
            // 保证「报失败=数据未入库」的铁律不被 Redis 抖动等旁路破坏
            try {
                if (!writtenIds.isEmpty()) {
                    operationLogService.record(importOpType, writtenIds.size());
                }
                if (originalSuccess > 0) {
                    operationLogService.record(TaxRefundOperationTypeEnum.GOODS_ORIGINAL_IMPORT, originalSuccess);
                }
                if (irList != null) {
                    appendCheckResults(ctx, irList);
                    // 汇总文案按导入来源区分语境：批量=行口径、单一=文件口径（一文件一票）
                    boolean singleMode = ctx.preparedMap.values().stream()
                            .anyMatch(p -> p.getDeclaration().getImportSource() != null
                                    && p.getDeclaration().getImportSource() == 2);
                    irList.add(ImportValidatorResult.success(String.format(
                            singleMode
                                    ? "导入完成：成功 %d 票（文件），失败 %d 个文件（含进出口标志异常跳过 %d 个），重复数据按%s处理 %d 票，批次号 %s"
                                    : "导入完成：成功 %d 单，失败 %d 行（含进出口标志异常跳过 %d 行），重复数据按%s处理 %d 票，批次号 %s",
                            writtenIds.size(),
                            countRowScopeErrors(ctx.checkResp) + ctx.skippedIeFlagRows,
                            ctx.skippedIeFlagRows,
                            strategy == DuplicateStrategyEnum.COVER ? "覆盖导入" : "跳过导入",
                            skippedByStrategy + toUpdateNos.size(), batchNo)));
                    if (ctx.originalParsed != null) {
                        irList.add(ImportValidatorResult.success(String.format(
                                "原件导入：成功 %d 份，失败 %d 份", originalSuccess, originalFail)));
                    }
                    if (process != null) {
                        process.setProcessWithResult(100, irList);
                    }
                }
            } catch (Exception notifyEx) {
                // 事务已收尾：通知失败（含 Redis 抖动）仅记日志，不影响导入结果
                log.warn("货物报关单导入完成但结果通知失败, batchNo={}", batchNo, notifyEx);
            }
            resp.setSuccessCount(writtenIds.size());
            resp.setFailCount(countRowScopeErrors(ctx.checkResp) + ctx.skippedIeFlagRows);
            resp.setDuplicateStrategy(strategy.name());
            resp.setDuplicateCount(skippedByStrategy + toUpdateNos.size());
            resp.setOriginalSuccessCount(ctx.originalParsed == null ? null : originalSuccess);
            resp.setOriginalFailCount(ctx.originalParsed == null ? null : originalFail);
            resp.setUnmatchedOriginals(unmatchedOriginals);
            resp.setBatchNo(batchNo);
            return resp;
        } catch (Exception e) {
            // rollback 防御：异常若发生在事务收尾/提交之后（如通知段被上层再抛），对已完成事务重复
            // rollback 会抛 IllegalTransactionStateException 掩盖真实原因
            if (status != null && !status.isCompleted()) {
                transactionManager.rollback(status);
            }
            log.error("货物报关单导入写库失败, batchNo={}", batchNo, e);
            // 原样上抛（含取消 IMPORT_CANCELLED / 取消时基类已置 cancelStatus 并添加「导入已取消！」条目），
            // 文案由外层 importConfirmEntry 统一做 i18n 转换（对齐 BP 供应商导入先例）
            throw e;
        }
    }

    /**
     * 写入匹配成功的原件（含 zip 内条目的文件上传），返回成功份数；未匹配清单收集进 unmatchedOriginals。
     */
    private int writeOriginals(CheckContext ctx, SecurityUserInfo user, long batchId,
                               Map<String, Long> writtenNoToId, List<String> unmatchedOriginals) {
        // 待上传的 zip 内条目（fileId 为空）
        List<FmsTaxRefundCustomsGoodsOriginalQrParser.OriginalParsed> needUpload = ctx.originalParsed.stream()
                .filter(p -> p.getFileId() == null && p.getCustomsNo() != null && writtenNoToId.containsKey(p.getCustomsNo()))
                .collect(Collectors.toList());
        if (!needUpload.isEmpty()) {
            MultipartFile[] files = new MultipartFile[needUpload.size()];
            for (int i = 0; i < needUpload.size(); i++) {
                files[i] = new ByteArrayMultipartFile(needUpload.get(i).getContent(), needUpload.get(i).getFileName());
            }
            List<SysFileVo> uploadedFiles = fileService.batchUploadFile(files,
                    FileObjTypeEnum.GOODS_CUSTOMS_ORIGINAL.getObjType(), null, false,
                    user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName());
            for (int i = 0; i < needUpload.size() && i < uploadedFiles.size(); i++) {
                if (uploadedFiles.get(i) != null) {
                    needUpload.get(i).setFileId(uploadedFiles.get(i).getFileId());
                }
            }
        }
        int success = 0;
        Set<String> md5Seen = new HashSet<>();
        for (FmsTaxRefundCustomsGoodsOriginalQrParser.OriginalParsed parsed : ctx.originalParsed) {
            if (parsed.getCustomsNo() == null || !writtenNoToId.containsKey(parsed.getCustomsNo())) {
                unmatchedOriginals.add(parsed.getFileName());
                continue;
            }
            if (parsed.getFileId() == null) {
                // zip 内条目上传失败/无 fileId，视为失败不挂票
                unmatchedOriginals.add(parsed.getFileName());
                continue;
            }
            // 同批次 MD5 去重
            if (!md5Seen.add(parsed.getMd5())) {
                continue;
            }
            // 原件挂票：sys_file_related（objType=204 货物报关单单证原件，objId=报关单主键），
            // 快照式写入（对齐发票存根导入挂原件的 BeanUtil.copyProperties(file, related) 模式）
            Long declarationId = writtenNoToId.get(parsed.getCustomsNo());
            SysFile fileEntity = sysFileService.getById(parsed.getFileId());
            SysFileRelated related = new SysFileRelated();
            if (fileEntity != null) {
                BeanUtil.copyProperties(fileEntity, related);
            }
            related.setFileId(parsed.getFileId());
            related.setObjType(FileObjTypeEnum.GOODS_CUSTOMS_ORIGINAL.getObjType());
            related.setObjId(declarationId);
            related.setFileName(parsed.getFileName());
            related.setCreateBy(user.getUserId());
            related.setCreateTime(new Date());
            related.setTenantId(user.getTenantId());
            related.setOrgId(user.getOrgId());
            sysFileRelatedService.saveFileRelated(java.util.Collections.singletonList(related));
            success++;
        }
        return success;
    }

    // ==================== 私有工具 ====================

    /**
     * 装配单票明细行到批量收集器（declaration_id/customs_no 回填 + NOT NULL 列默认值 + 审计字段；
     * ID 由 IdWorker 预赋值——insertBatchSomeColumn 全列写入，不依赖数据库生成）。
     * 只收集不写库，由 {@link #insertDetailsBatch} 统一按批插入（新票与覆盖票明细共用）。
     */
    private void prepareDetailRows(PreparedGoods prepared, FmsTaxRefundCustomsGoodsDeclaration entity,
                                   SecurityUserInfo user, Date now,
                                   List<FmsTaxRefundCustomsGoodsItem> itemsOut,
                                   List<FmsTaxRefundCustomsGoodsContainer> containersOut) {
        for (FmsTaxRefundCustomsGoodsItem item : prepared.getItems()) {
            item.setId(IdWorker.getId());
            item.setOrgId(user.getOrgId());
            item.setTenantId(user.getTenantId());
            item.setVersion(0);
            item.setDeclarationId(entity.getId());
            item.setCreateBy(user.getUserId());
            item.setCreateTime(now);
            item.setUpdateBy(user.getUserId());
            item.setUpdateTime(now);
            itemsOut.add(item);
        }
        for (FmsTaxRefundCustomsGoodsContainer container : prepared.getContainers()) {
            container.setId(IdWorker.getId());
            container.setOrgId(user.getOrgId());
            container.setTenantId(user.getTenantId());
            container.setVersion(0);
            container.setDeclarationId(entity.getId());
            container.setCreateBy(user.getUserId());
            container.setCreateTime(now);
            container.setUpdateBy(user.getUserId());
            container.setUpdateTime(now);
            containersOut.add(container);
        }
    }

    /**
     * 明细统一批量插入（新票 + 覆盖票共用）：每批 500 行多值 INSERT
     * （insertBatchSomeColumn 全列写入，NOT NULL 列默认值已在 {@link #prepareDetailRows} 补齐）。
     */
    private void insertDetailsBatch(List<FmsTaxRefundCustomsGoodsItem> items,
                                    List<FmsTaxRefundCustomsGoodsContainer> containers) {
        for (List<FmsTaxRefundCustomsGoodsItem> partition : ListUtil.partition(items, 500)) {
            itemMapper.insertBatchSomeColumn(partition);
        }
        for (List<FmsTaxRefundCustomsGoodsContainer> partition : ListUtil.partition(containers, 500)) {
            containerMapper.insertBatchSomeColumn(partition);
        }
    }

    /**
     * 批量逻辑删除票下既有商品/集装箱明细（覆盖导入时明细以本次为准，删旧插新；
     * 本批全部覆盖票的 declaration_id 一次 IN 删除，替代原逐票 2 条 DELETE）。
     */
    private void deleteDetailsBatch(List<Long> declarationIds) {
        if (CollUtil.isEmpty(declarationIds)) {
            return;
        }
        itemMapper.delete(new LambdaQueryWrapper<FmsTaxRefundCustomsGoodsItem>()
                .in(FmsTaxRefundCustomsGoodsItem::getDeclarationId, declarationIds));
        containerMapper.delete(new LambdaQueryWrapper<FmsTaxRefundCustomsGoodsContainer>()
                .in(FmsTaxRefundCustomsGoodsContainer::getDeclarationId, declarationIds));
    }

    /**
     * 单票注解约束校验（@Size/@Digits 统一守门，按 DDL 列定义全量声明在实体上）：
     * 违例文案自带中文列名与上限（注解 message），拼接行/文件上下文后返回；空列表=通过。
     * 校验阶段（行/文件剔除）与写库前（最后防线）共用本方法，杜绝散落的逐字段校验与双份维护。
     *
     * @param prepared    单票装配体（表头 + 商品行 + 集装箱行）
     * @param ticketLabel 上下文前缀（批量="第 N 行"、单一="《文件名》"、写库守门="海关编号 xxx"）
     * @return 违例文案列表（ Human-readable，可直接进 checkResults / 业务异常消息 ）
     */
    private List<String> validatePrepared(PreparedGoods prepared, String ticketLabel) {
        List<String> violations = new ArrayList<>();
        for (ConstraintViolation<FmsTaxRefundCustomsGoodsDeclaration> v : validator.validate(prepared.getDeclaration())) {
            violations.add(ticketLabel + "：" + v.getMessage());
        }
        int goodsRowNumber = 0;
        for (FmsTaxRefundCustomsGoodsItem goodsItem : prepared.getItems()) {
            goodsRowNumber++;
            int itemNumber = ObjectUtil.defaultIfNull(goodsItem.getLineNo(), goodsRowNumber);
            for (ConstraintViolation<FmsTaxRefundCustomsGoodsItem> v : validator.validate(goodsItem)) {
                violations.add(ticketLabel + "第 " + itemNumber + " 项商品：" + v.getMessage());
            }
        }
        for (FmsTaxRefundCustomsGoodsContainer container : prepared.getContainers()) {
            for (ConstraintViolation<FmsTaxRefundCustomsGoodsContainer> v : validator.validate(container)) {
                violations.add(ticketLabel + "集装箱" + (StrUtil.isBlank(container.getContainerNo())
                        ? "" : "（" + container.getContainerNo() + "）") + "：" + v.getMessage());
            }
        }
        return violations;
    }

    /**
     * 写库前守门：全部待写票过注解约束（@Size/@Digits）。
     * 最后防线——严禁让超长/越界数据到达 INSERT 被 MySQL 严格模式以裸 SQL 错误拒绝。
     *
     * @return 违例汇总文案（null=全部通过）
     */
    private String guardWrite(CheckContext ctx) {
        List<String> violations = new ArrayList<>();
        for (Map.Entry<String, PreparedGoods> preparedEntry : ctx.preparedMap.entrySet()) {
            violations.addAll(validatePrepared(preparedEntry.getValue(), "海关编号 " + preparedEntry.getKey()));
        }
        if (violations.isEmpty()) {
            return null;
        }
        return String.join("；", violations.subList(0, Math.min(violations.size(), 5)))
                + (violations.size() > 5 ? " 等共 " + violations.size() + " 项" : "");
    }

    /**
     * 事务内收尾写库：原件挂票（zip 内条目 fileId 为空需上传文件服务；未匹配不挂票不阻断，D-06）
     * → 取消检查点（90%，物理提交前最后一道，取消即抛 IMPORT_CANCELLED 参与型事务回滚零落库）
     * → 备案库首次登记（仅处理本次写入且尚未登记的票）。
     *
     * @return 原件成功挂票份数
     */
    private int writeOriginalsAndRegisterFiling(CheckContext ctx, SecurityUserInfo user, long batchId,
                                                Map<String, Long> writtenNoToId, ImportProcess process,
                                                List<ImportValidatorResult> irList, List<String> unmatchedOriginals) {
        int originalSuccess = 0;
        if (CollUtil.isNotEmpty(ctx.originalParsed)) {
            originalSuccess = writeOriginals(ctx, user, batchId, writtenNoToId, unmatchedOriginals);
        }
        if (process != null) {
            process.setProcessWithResult(90, irList);
        }
        filingService.registerFromCustomsGoods(writtenNoToId.keySet(), user.getOrgId());
        return originalSuccess;
    }

    /**
     * 写库进度推进（装配阶段每 100 票一次）：基类 setProcessWithResult 自动检查取消标记，
     * 用户点取消 → 抛 IMPORT_CANCELLED → 整体回滚零落库。
     */
    private void advanceProgress(ImportProcess process, List<ImportValidatorResult> irList,
                                 int writtenPlanned, int totalPlanned) {
        if (process != null && writtenPlanned % 100 == 0) {
            process.setProcessWithResult(50 + 40.0 * writtenPlanned / Math.max(totalPlanned, 1), irList);
        }
    }

    /**
     * 校验面板结果回填进度列表（错误+警示逐条透传 rowNumber/code/fileName，汇总文案由调用方追加）。
     */
    private void appendCheckResults(CheckContext ctx, List<ImportValidatorResult> irList) {
        for (FmsTaxRefundCustomsGoodsImportCheckRespVo.Item error : ctx.checkResp.getErrors()) {
            ImportValidatorResult result = ImportValidatorResult.error(error.getMsg());
            result.setRowNumber(error.getRowNumber());
            result.setCode(error.getCode());
            result.setFileName(error.getFileName());
            irList.add(result);
        }
        for (FmsTaxRefundCustomsGoodsImportCheckRespVo.Item warn : ctx.checkResp.getWarns()) {
            ImportValidatorResult result = ImportValidatorResult.warn(warn.getMsg());
            result.setRowNumber(warn.getRowNumber());
            result.setCode(warn.getCode());
            result.setFileName(warn.getFileName());
            irList.add(result);
        }
    }

    /**
     * 覆盖导入时派生字段内存回填（仅改 entity 值，不执行 update——由调用处与表头合并为一次 update）。
     * 不适用表头“非空覆盖”口径：update 语句对 null 派生字段显式置 NULL（见 doImportWrite coverUpdate）。
     * 仅单一导入（import_source=2）触发；批量模板不含币别/费用，批量覆盖时一律不动旧值：
     * <ul>
     *   <li>币别/币别ID：商品行派生字段（单一导入不一致/未匹配时置空，与本次明细保持一致）；</li>
     *   <li>运费/保费/杂费数值：合计金额的组成部分——单一导入覆盖时合计金额按本次重算，费用须随本次同步
     *       （含未填置空），否则旧费用残留与合计金额对不上。</li>
     * </ul>
     *
     * @param entity   库内既有票（已完成非空覆盖拷贝）
     * @param incoming 本次导入装配的表头
     */
    private void applyDerivedFieldsOnCover(FmsTaxRefundCustomsGoodsDeclaration entity,
                                           FmsTaxRefundCustomsGoodsDeclaration incoming) {
        if (Integer.valueOf(2).equals(incoming.getImportSource())) {
            entity.setCurrency(incoming.getCurrency());
            entity.setCurrencyId(incoming.getCurrencyId());
            entity.setFreightValue(incoming.getFreightValue());
            entity.setInsuranceValue(incoming.getInsuranceValue());
            entity.setOtherChargeValue(incoming.getOtherChargeValue());
        }
    }

    /**
     * 批量查询库内既有票（tenant/org 隔离由底层插件处理），返回 报关单号 → 实体。
     */
    private Map<String, FmsTaxRefundCustomsGoodsDeclaration> selectExistingMap(Set<String> customsNos) {
        if (customsNos.isEmpty()) {
            return Map.of();
        }
        List<FmsTaxRefundCustomsGoodsDeclaration> list = declarationMapper.selectList(
                new LambdaQueryWrapper<FmsTaxRefundCustomsGoodsDeclaration>()
                        .in(FmsTaxRefundCustomsGoodsDeclaration::getCustomsNo, customsNos));
        return list.stream().collect(Collectors.toMap(FmsTaxRefundCustomsGoodsDeclaration::getCustomsNo,
                Function.identity(), (a, b) -> a));
    }

    /**
     * 加载 SysFile 引用的文件字节（前端先上传文件服务，导入按 fileStoragePath 加载）。
     */
    private byte[] loadFileBytes(SysFile sysFile) {
        if (sysFile == null || StrUtil.isBlank(sysFile.getFileStoragePath())) {
            return null;
        }
        return sysFileService.getFileInputStream(sysFile.getFileStoragePath());
    }

    /**
     * SysFile 引用列表 → 原件解析输入。
     */
    private List<FmsTaxRefundCustomsGoodsOriginalQrParser.OriginalInput> loadOriginalInputs(List<SysFile> sysFiles) {
        List<FmsTaxRefundCustomsGoodsOriginalQrParser.OriginalInput> inputs = new ArrayList<>(sysFiles.size());
        for (SysFile sysFile : sysFiles) {
            if (sysFile == null) {
                continue;
            }
            byte[] bytes = loadFileBytes(sysFile);
            if (bytes == null || bytes.length == 0) {
                continue;
            }
            inputs.add(new FmsTaxRefundCustomsGoodsOriginalQrParser.OriginalInput(
                    sysFile.getFileId(), sysFile.getFileRealName(), bytes));
        }
        return inputs;
    }

    /**
     * 双格式日期解析（YYYY-MM-DD / YYYY/MM/DD，严格模式），非法返回 null。
     */
    private Date parseFlexibleDate(String value) {
        for (String pattern : DATE_PATTERNS) {
            SimpleDateFormat df = new SimpleDateFormat(pattern);
            df.setLenient(false);
            try {
                return df.parse(value);
            } catch (ParseException ignored) {
                // 尝试下一格式
            }
        }
        return null;
    }

    /**
     * 整数解析：allowZero=true 非负整数（集装箱数），false 正整数（商品项数）；空白返回 null，非法返回 null（由调用方区分警示文案）。
     */
    private Integer parseIntCell(String value, boolean allowZero) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        String v = value.trim();
        if (!v.matches("\\d+")) {
            return null;
        }
        int n = Integer.parseInt(v);
        if (!allowZero && n <= 0) {
            return null;
        }
        return n;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }

    private FmsTaxRefundCustomsGoodsImportCheckRespVo.Item item(String scope, Integer rowNumber, String fileName, String code, String msg) {
        FmsTaxRefundCustomsGoodsImportCheckRespVo.Item result = new FmsTaxRefundCustomsGoodsImportCheckRespVo.Item();
        result.setScope(scope);
        result.setRowNumber(rowNumber);
        result.setFileName(fileName);
        result.setCode(code);
        result.setMsg(msg);
        return result;
    }

    /**
     * 统计行级错误数（failCount 口径：仅 ROW 作用域；ORIGINAL 级为原件失败不占行）。
     */
    private int countRowScopeErrors(FmsTaxRefundCustomsGoodsImportCheckRespVo resp) {
        return (int) resp.getErrors().stream().filter(e -> SCOPE_ROW.equals(e.getScope())).count();
    }

    private DefaultTransactionDefinition defaultDefinition() {
        DefaultTransactionDefinition def = new DefaultTransactionDefinition();
        def.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        return def;
    }

    /**
     * 导入源文件关联（sys_file_related，objType=205 货物报关单导入源文件，objId=批次 ID）：
     * 批次↔原始 Excel 永久可追溯（票的 batch_id 随覆盖改写，源文件追溯随之指向最新批次）；
     * 批量 1 个文件、单一多个文件——每个提交的 Excel 各写一条 related 行（同一批次可多源文件）；
     * Apifox 手填引用可能无 fileId，跳过源文件关联（不影响导入）。
     */
    private void saveSourceFileRelated(FmsTaxRefundCustomsGoodsImportReqVo req, long batchId,
                                       SecurityUserInfo user, Date now) {
        if (CollUtil.isEmpty(req.getExcelFiles())) {
            return;
        }
        List<SysFileRelated> sourceRelatedList = new ArrayList<>();
        for (SysFile sourceSysFile : req.getExcelFiles()) {
            if (sourceSysFile == null || sourceSysFile.getFileId() == null) {
                continue;
            }
            SysFile sourceFileEntity = sysFileService.getById(sourceSysFile.getFileId());
            SysFileRelated sourceRelated = new SysFileRelated();
            if (sourceFileEntity != null) {
                BeanUtil.copyProperties(sourceFileEntity, sourceRelated);
            }
            sourceRelated.setFileId(sourceSysFile.getFileId());
            sourceRelated.setObjType(FileObjTypeEnum.GOODS_CUSTOMS_IMPORT_FILE.getObjType());
            sourceRelated.setObjId(batchId);
            sourceRelated.setFileName(sourceSysFile.getFileRealName());
            sourceRelated.setCreateBy(user.getUserId());
            sourceRelated.setCreateTime(now);
            sourceRelated.setTenantId(user.getTenantId());
            sourceRelated.setOrgId(user.getOrgId());
            sourceRelatedList.add(sourceRelated);
        }
        if (CollUtil.isNotEmpty(sourceRelatedList)) {
            sysFileRelatedService.saveFileRelated(sourceRelatedList);
        }
    }

    /**
     * 将批量模板解析结果重建为真 xlsx 字节（HTML 格式 .xls 无法被 POI XSSFWorkbook 读写，
     * 错误信息回写工具 writeErrorExcel1 仅支持真 Excel）：标题行 + 18 列表头 + 数据行，
     * 行索引 = rowNumber-1（与 writeErrorExcel1 的行定位约定吻合）。
     */
    private byte[] rebuildTemplateXlsx(FmsTaxRefundCustomsGoodsBatchFileParser.BatchParseResult parseResult) {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            XSSFSheet sheet = workbook.createSheet("Table");
            XSSFRow titleRow = sheet.createRow(0);
            titleRow.createCell(0).setCellValue("单一窗口海关数据");
            XSSFRow headerRow = sheet.createRow(1);
            List<String> headers = FmsTaxRefundCustomsGoodsBatchFileParser.EXPECTED_HEADERS;
            for (int c = 0; c < headers.size(); c++) {
                headerRow.createCell(c).setCellValue(headers.get(c));
            }
            for (FmsTaxRefundCustomsGoodsBatchFileParser.RowData row : parseResult.getRows()) {
                XSSFRow dataRow = sheet.createRow(row.getRowNumber() - 1);
                int c = 0;
                for (String header : headers) {
                    dataRow.createCell(c).setCellValue(row.getCell(header));
                    c++;
                }
            }
            workbook.write(bos);
            return bos.toByteArray();
        } catch (IOException e) {
            throw new ServiceException(FmsErrorCode.CUSTOMS_GOODS_IMPORT_PARSE_FAIL);
        }
    }

    /**
     * 统一写库装配体：表头业务字段（不含批次/审计，写库时统一设置）+ 商品明细 + 集装箱明细。
     * 批量模板仅表头（明细为空集），单一模板含完整明细（4.7.1/4.7.3/4.7.4）。
     */
    private static class PreparedGoods {

        private final FmsTaxRefundCustomsGoodsDeclaration declaration;

        private final List<FmsTaxRefundCustomsGoodsItem> items = new ArrayList<>();

        private final List<FmsTaxRefundCustomsGoodsContainer> containers = new ArrayList<>();

        PreparedGoods(FmsTaxRefundCustomsGoodsDeclaration declaration) {
            this.declaration = declaration;
        }

        FmsTaxRefundCustomsGoodsDeclaration getDeclaration() {
            return declaration;
        }

        List<FmsTaxRefundCustomsGoodsItem> getItems() {
            return items;
        }

        List<FmsTaxRefundCustomsGoodsContainer> getContainers() {
            return containers;
        }
    }

    /**
     * 校验/导入共享上下文（confirm 复用 check 结果，与发票存根「重新解析」口径一致）。
     */
    private static class CheckContext {

        /** 校验面板数据 */
        private FmsTaxRefundCustomsGoodsImportCheckRespVo checkResp;

        /** 可导入（非错误行、非进口跳过行）的报关单号（文件内去重后） */
        private List<String> validRows = new ArrayList<>();

        /** 报关单号 → 统一写库装配体（批量/单一共用，含表头业务字段与商品/集装箱明细） */
        private final Map<String, PreparedGoods> preparedMap = new LinkedHashMap<>();

        /** 报关单号 → 来源文件名（单一导入填充；批量无文件上下文为空），校验汇总的文件口径与 fileName 用 */
        private final Map<String, String> fileNames = new LinkedHashMap<>();

        /** 库内既有票（报关单号 → 实体），confirm 覆盖更新用 */
        private Map<String, FmsTaxRefundCustomsGoodsDeclaration> existingMap = Map.of();

        /** 原件解析结果（可空） */
        private List<FmsTaxRefundCustomsGoodsOriginalQrParser.OriginalParsed> originalParsed;

        /** 与组织内已有数据重复（需二次确认后调 /importBatch/confirm） */
        private boolean needConfirm;

        /** 模板不符（文件级失败，对齐发票存根 IMPORT_TEMPLATE_ERROR 口径）：校验报告不出「校验完成…」汇总 */
        private boolean templateError;

        /** 批量模板解析结果（错误信息回写 Excel 重建工作簿用；单一/模板错误场景为 null） */
        private FmsTaxRefundCustomsGoodsBatchFileParser.BatchParseResult parseResult;

        /** 文件内重复已处理的报关单号（首次发现组重复时补报首现行错误，防止同组多次补报） */
        private final Set<String> dupHandledNos = new HashSet<>();

        /** 进出口标志异常跳过的行数（计入失败数量） */
        private int skippedIeFlagRows;
    }
}
