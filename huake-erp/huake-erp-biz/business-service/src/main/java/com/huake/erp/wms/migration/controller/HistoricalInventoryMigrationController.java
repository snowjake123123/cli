package com.huake.erp.wms.migration.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.migration.MigrationExecuteRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationPrecheckRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationProtocolConstants;
import com.huake.erp.wms.api.dto.migration.MigrationReconcileDifferencePageRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceSealRespDto;
import com.huake.erp.wms.migration.model.MigrationDiscardBatchResult;
import com.huake.erp.wms.migration.model.MigrationDryRunRequest;
import com.huake.erp.wms.migration.model.MigrationDryRunResponse;
import com.huake.erp.wms.migration.model.MigrationExecuteRequest;
import com.huake.erp.wms.migration.model.MigrationMasterDataPrepareRequest;
import com.huake.erp.wms.migration.model.MigrationPrepareCommand;
import com.huake.erp.wms.migration.model.MigrationPrepareRequest;
import com.huake.erp.wms.migration.model.MigrationPrepareResponse;
import com.huake.erp.wms.migration.model.MigrationPrepareResult;
import com.huake.erp.wms.migration.model.MigrationReconcileResponse;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import com.huake.erp.wms.migration.model.MigrationStatusRequest;
import com.huake.erp.wms.migration.model.MigrationStatusResponse;
import com.huake.erp.wms.migration.service.LegacyBatchInitializationService;
import com.huake.erp.wms.migration.service.MigrationBatchPreparationService;
import com.huake.erp.wms.migration.service.MigrationDiscardService;
import com.huake.erp.wms.migration.service.MigrationDryRunService;
import com.huake.erp.wms.migration.service.MigrationExecutionOrchestrationService;
import com.huake.erp.wms.migration.service.MigrationLegacySourceOrchestrationService;
import com.huake.erp.wms.migration.service.MigrationMasterDataSourceOrchestrationService;
import com.huake.erp.wms.migration.service.MigrationReconcileOrchestrationService;
import com.huake.erp.wms.migration.service.MigrationRecoveryService;
import com.huake.erp.wms.migration.service.MigrationSourceFragmentDispatchService;
import com.huake.erp.wms.migration.service.MigrationSourcePreparationOrchestrationService;
import com.huake.erp.wms.migration.service.MigrationStatusQueryService;
import com.huake.erp.wms.migration.service.MigrationWmsPrecheckService;
import com.huake.erp.wms.vo.req.WmsMigrationReconcileDiffPageReqVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import springfox.documentation.annotations.ApiIgnore;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ERP 历史库存迁移运维接口。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Slf4j
@RestController
@RequestMapping(ApiUrlConstant.WMS + "migrations")
@Api(tags = "历史库存迁移")
public class HistoricalInventoryMigrationController {

    @Resource
    private MigrationDryRunService migrationDryRunService;

    @Resource
    private MigrationBatchPreparationService migrationBatchPreparationService;

    @Resource
    private MigrationStatusQueryService migrationStatusQueryService;

    @Resource
    private MigrationWmsPrecheckService migrationWmsPrecheckService;

    @Resource
    private MigrationSourcePreparationOrchestrationService migrationSourcePreparationOrchestrationService;

    @Resource
    private MigrationSourceFragmentDispatchService migrationSourceFragmentDispatchService;

    @Resource
    private MigrationMasterDataSourceOrchestrationService migrationMasterDataSourceOrchestrationService;

    @Resource
    private MigrationExecutionOrchestrationService migrationExecutionOrchestrationService;

    @Resource
    private MigrationLegacySourceOrchestrationService migrationLegacySourceOrchestrationService;
    @Resource
    private LegacyBatchInitializationService legacyBatchInitializationService;

    @Resource
    private MigrationReconcileOrchestrationService migrationReconcileOrchestrationService;

    @Resource
    private MigrationRecoveryService migrationRecoveryService;

    @Resource
    private MigrationDiscardService migrationDiscardService;

    /**
     * 来源编排后台执行器：prepare 的分片生成/发送/封存耗时以十分钟计，必须脱开 HTTP 请求线程，
     * 避免客户端断开或网关超时中断长任务；单线程保证同批次编排串行，失败由编排服务落库阻断态。
     */
    private final ExecutorService prepareExecutor = Executors
            .newFixedThreadPool(1, runnable -> {
                Thread thread = new Thread(runnable, "migration-prepare-async");
                thread.setDaemon(true);
                return thread;
            });
    /**
     * 已提交后台编排、尚未结束的批次集合：防止同一批次被并发重复编排。
     */
    private final Set<Long> preparingBatches = ConcurrentHashMap.newKeySet();
    /**
     * 关闭来源编排后台执行器：随容器销毁释放异步线程，不中断已提交任务之外的排队任务。
     */
    @javax.annotation.PreDestroy
    public void shutdownPrepareExecutor() {
        prepareExecutor.shutdownNow();
    }

    /**
     * 查询 WMS 真实状态并恢复 ERP 结果未知批次。
     *
     * @param request 批次查询请求
     * @return 恢复后的状态
     */
    @PostMapping("/recover")
    @ApiIgnore
    @ApiOperation("恢复历史迁移结果未知批次")
    public BaseResult<MigrationStatusResponse> recover(@Valid @RequestBody MigrationStatusRequest request) {
        return BaseResult.ofSuccess(migrationRecoveryService.recover(request.getBatchId()));
    }

    /**
     * 全量物理废弃全部迁移批次（无入参，不论状态）。
     *
     * <p>WMS 侧目标事实与控制面全量物理删除，ERP 侧迁移 13 表物理清空，批次行一并删除。</p>
     *
     * @return 废弃结果汇总
     */
    @PostMapping("/discard")
    @ApiOperation("废弃历史迁移批次（全量物理清空，无需入参）")
    public BaseResult<MigrationDiscardBatchResult> discard() {
        return BaseResult.ofSuccess(migrationDiscardService.discard());
    }

    /**
     * 只读预演迁移来源和前置门禁。
     *
     * @return 预演结果
     */
    @PostMapping("/dry-run")
    @ApiOperation("全租户全组织迁移预演：只读检查，不写数据")
    public BaseResult<MigrationDryRunResponse> dryRun() {
        MigrationDryRunRequest request = new MigrationDryRunRequest();
        fillDryRunDefaults(request);
        return BaseResult.ofSuccess(migrationDryRunService.dryRun(request));
    }

    /**
     * 续跑被阻断的来源批次，或预检查成功但尚未生成分片的批次：保留原身份与封存摘要继续。
     * （仅适用于不影响已生成数据的修复；
     * 改动来源生成口径后必须 discard 重新创建批次）。
     *
     * @param body 请求体，batchId 必填
     * @return 完成
     */
    @PostMapping("/prepare-resume")
    @ApiOperation("续跑原来源批次：阻断态或预检查完成且尚无分片（body 传 batchId）")
    public BaseResult<Boolean> prepareResume(@RequestBody Map<String, Object> body) {
        if (body == null || body.get("batchId") == null) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        Long batchId = Long.valueOf(String.valueOf(body.get("batchId")));
        migrationSourcePreparationOrchestrationService.resume(batchId);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 先补齐并同步迁移所需 SKU 主数据，再同步完成来源校准和封存（无入参）。
     *
     * <p>全部技术参数与身份由系统自动生成（含 ticketNo/reviewerId 默认值）。</p>
     *
     * @return 迁移批次摘要
     */
    @PostMapping("/prepare")
    @ApiOperation("创建全租户全组织迁移总批次（无需入参，系统自动生成全部参数）")
    public BaseResult<MigrationPrepareResponse> prepare() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (simpleUser == null || simpleUser.getUserId() == null || simpleUser.getUserId() <= 0) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        MigrationPrepareRequest request = new MigrationPrepareRequest();
        request.setReviewerId(1L);
        request.setTicketNo("AUTO-TICKET-" + LocalDate.now());
        fillPrepareDefaults(request, simpleUser);
        MigrationPrepareResult result = migrationBatchPreparationService.prepare(toCommand(request, simpleUser));
        if (result.reused()) {
            // 同一 operationId 已由首个请求领取时，重复请求只能读取控制行，不能再次进入来源长事务。
            return BaseResult.ofSuccess(toResponse(result));
        }
        // 历史迁移是一次性上线前操作；来源校准失败由编排服务落库阻断态（markBatchBlocked）。
        // 编排耗时以十分钟计，放入后台单线程执行，本请求立即返回；进度用 /status 轮询，
        // 被阻断批次用 /prepare-resume 或 /discard 处置。
        // 编排内的 WMS Feign 调用与分片发送需要认证上下文与原始访问令牌：异步线程没有
        // HTTP 请求上下文，必须在请求线程捕获用户信息与 token，提交后显式安装并回填 accessToken。
        SecurityUserInfo securityUser = SecurityUtil.getUser();
        String requestToken = resolveRequestAccessToken();
        if (securityUser != null && requestToken != null && !requestToken.isBlank()) {
            securityUser.setAccessToken(requestToken);
        }
        Long batchId = result.batch().getId();
        if (preparingBatches.add(batchId)) {
            prepareExecutor.submit(() -> {
                try {
                    if (securityUser != null) {
                        SecurityUtil.setUser(securityUser);
                    }
                    try {
                        migrationSourcePreparationOrchestrationService.prepare(batchId);
                    } catch (RuntimeException exception) {
                        // 失败现场已由编排服务落库阻断态，异步线程仅补记告警日志便于排查。
                        log.warn("来源批次 {} 异步编排执行失败", batchId, exception);
                    } finally {
                        SecurityUtil.clearUser();
                    }
                } finally {
                    preparingBatches.remove(batchId);
                }
            });
        }
        return BaseResult.ofSuccess(toResponse(result));
    }

    /**
     * 从当前请求解析裸访问令牌（去 Bearer 前缀）；无请求上下文时返回 null。
     *
     * @return 访问令牌
     */
    private String resolveRequestAccessToken() {
        if (!(org.springframework.web.context.request.RequestContextHolder.getRequestAttributes()
                instanceof org.springframework.web.context.request.ServletRequestAttributes attributes)) {
            return null;
        }
        String authorization = attributes.getRequest().getHeader(SecurityCons.AUTHORIZATION);
        if (authorization == null || authorization.isBlank()) {
            authorization = attributes.getRequest().getHeader("X-Token");
        }
        if (authorization == null || authorization.isBlank()) {
            return null;
        }
        String token = authorization.trim();
        if (token.regionMatches(true, 0, SecurityCons.TOKEN_PREFIX, 0, SecurityCons.TOKEN_PREFIX.length())) {
            token = token.substring(SecurityCons.TOKEN_PREFIX.length()).trim();
        }
        return token;
    }

    /**
     * 查询 ERP 本地迁移批次状态。
     *
     * @param request 状态查询请求
     * @return 状态摘要
     */
    @PostMapping("/status")
    @ApiOperation("查询全租户全组织迁移总进度：只需批次 ID")
    public BaseResult<MigrationStatusResponse> status(@Valid @RequestBody MigrationStatusRequest request) {
        return BaseResult.ofSuccess(migrationStatusQueryService.getStatus(request.getBatchId()));
    }

    /**
     * 调用 WMS 创建或幂等返回迁移批次，不推进库存执行。
     *
     * @param request ERP 本地批次查询请求
     * @return WMS 预检查批次
     */
    @PostMapping("/wms-precheck")
    @ApiIgnore
    @ApiOperation("内部阶段：系统自动调用 WMS 预检查（运维无需调用）")
    public BaseResult<MigrationPrecheckRespDto> wmsPrecheck(
            @Valid @RequestBody MigrationStatusRequest request) {
        return BaseResult.ofSuccess(migrationWmsPrecheckService.precheck(request.getBatchId()));
    }

    /**
     * 发送 ERP 已固化的来源分片到 WMS；不执行库存回放。
     *
     * @param request ERP 批次查询请求
     * @return 本次成功接收的分片数
     */
    @PostMapping("/source-fragments/dispatch")
    @ApiIgnore
    @ApiOperation("内部阶段：系统自动发送来源分片（运维无需调用）")
    public BaseResult<Integer> dispatchSourceFragments(@Valid @RequestBody MigrationStatusRequest request) {
        return BaseResult.ofSuccess(migrationSourceFragmentDispatchService.dispatch(request.getBatchId()));
    }

    /**
     * 封存 ERP 来源清单并通知 WMS 开始异步预检查。
     *
     * @param request ERP 批次查询请求
     * @return WMS 来源封存结果
     */
    @PostMapping("/source-fragments/seal")
    @ApiIgnore
    @ApiOperation("内部阶段：系统自动封存来源分片（运维无需调用）")
    public BaseResult<MigrationSourceSealRespDto> sealSourceFragments(
            @Valid @RequestBody MigrationStatusRequest request) {
        return BaseResult.ofSuccess(migrationSourceFragmentDispatchService.seal(request.getBatchId()));
    }

    /**
     * 准备 ERP SKU 和仓库主数据来源分片；只写 ERP 迁移来源表，不调用 WMS。
     *
     * @param request 主数据来源准备请求
     * @return 新增来源分片数量
     */
    @PostMapping("/source-fragments/prepare-master-data")
    @ApiIgnore
    @ApiOperation("内部阶段：系统自动准备主数据来源（运维无需调用）")
    public BaseResult<Integer> prepareMasterData(@Valid @RequestBody MigrationMasterDataPrepareRequest request) {
        MigrationSourceScanContext context = new MigrationSourceScanContext(request.getSourceCutoffAt());
        return BaseResult.ofSuccess(migrationMasterDataSourceOrchestrationService.prepare(request.getBatchId(),
                context, request.getTableWatermarks()).size());
    }

    /**
     * 准备余额、冻结释放、绑定和出库来源分片；只写 ERP 迁移来源表。
     *
     * @param request 来源准备请求
     * @return 新增来源分片数量
     */
    @PostMapping("/source-fragments/prepare-legacy-facts")
    @ApiIgnore
    @ApiOperation("内部阶段：系统自动准备库存事实来源（运维无需调用）")
    public BaseResult<Integer> prepareLegacyFacts(@Valid @RequestBody MigrationMasterDataPrepareRequest request) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        MigrationSourceScanContext context = new MigrationSourceScanContext(request.getSourceCutoffAt());
        // 手工内部入口保留初始化兜底；自动 prepare 已在 WMS 预检查前完成相同初始化。
        migrationLegacySourceOrchestrationService.validateOutboundLineClosure(context);
        // 来源分片只消费 ERP 已封存的批次结果；重复进入时初始化服务按封存摘要幂等返回。
        legacyBatchInitializationService.initialize(request.getBatchId(), simpleUser.getUserId());
        return BaseResult.ofSuccess(migrationLegacySourceOrchestrationService.prepare(request.getBatchId(),
                context, request.getTableWatermarks()).size());
    }

    /**
     * 受理 WMS 后台历史库存回放，不在 HTTP 请求线程执行全量迁移。
     *
     * @param request 执行请求
     * @return WMS 执行受理结果
     */
    @PostMapping("/execute")
    @ApiOperation("启动全局历史库存后台回放（仅需批次 ID）")
    public BaseResult<MigrationExecuteRespDto> execute(@Valid @RequestBody MigrationExecuteRequest request) {
        return BaseResult.ofSuccess(migrationExecutionOrchestrationService.execute(request));
    }

    /**
     * 发起历史迁移对账并保存请求摘要。
     *
     * @param request 批次查询请求
     * @return 对账受理响应
     */
    @PostMapping("/reconcile")
    @ApiIgnore
    @ApiOperation("内部阶段：系统自动发起迁移对账（运维无需调用）")
    public BaseResult<MigrationReconcileResponse> reconcile(
            @Valid @RequestBody MigrationStatusRequest request) {
        return BaseResult.ofSuccess(migrationReconcileOrchestrationService.reconcile(request.getBatchId()));
    }

    /**
     * 查询并落库历史迁移对账差异。
     *
     * @param request 差异分页请求
     * @return 差异分页
     */
    @PostMapping("/reconcile/differences/page")
    @ApiOperation("查询迁移对账差异（仅需批次 ID）")
    public BaseResult<Page<MigrationReconcileDifferencePageRespDto>> pageReconcileDifferences(
            @Valid @RequestBody WmsMigrationReconcileDiffPageReqVo request) {
        return BaseResult.ofSuccess(migrationReconcileOrchestrationService.pageDifferences(request));
    }

    private MigrationPrepareCommand toCommand(MigrationPrepareRequest request, SimpleUserInfo simpleUser) {
        return new MigrationPrepareCommand(request.getMigrationType(),
                request.getReleaseId(), request.getCutoverId(), request.getInitializationNo(),
                request.getInitializationBusinessDate(), request.getSourceCutoffAt(), request.getSourceSnapshotRef(),
                request.getSourceSchemaVersion(), request.getLegacyBatchInitializationDigest(), simpleUser.getUserId(),
                request.getReviewerId(), request.getTicketNo(), request.getReasonRemark(), request.getPrepareMode());
    }

    /**
     * 补齐预演请求中的系统字段，运维不需要理解或填写这些字段。
     *
     * @param request 预演请求
     */
    private void fillDryRunDefaults(MigrationDryRunRequest request) {
        // dry-run 是全租户全组织预演；token 只用于认证，不限定业务扫描范围。
        if (request.getCutoverId() == null || request.getCutoverId().isBlank()) {
            request.setCutoverId("AUTO-CUTOVER-" + UUID.randomUUID());
        }
        if (request.getSourceCutoffAt() == null) {
            request.setSourceCutoffAt(LocalDateTime.now());
        }
        if (request.getSourceSchemaVersion() == null || request.getSourceSchemaVersion().isBlank()) {
            request.setSourceSchemaVersion(MigrationProtocolConstants.ACTION_TRACE_V2);
        }
    }

    /**
     * 补齐创建总批次所需的系统字段，运维只保留工单和复核信息。
     * 默认业务身份由同一请求的可见字段计算，重试不会重新生成不同的批次身份。
     *
     * @param request    创建批次请求
     * @param simpleUser 当前认证用户
     */
    private void fillPrepareDefaults(MigrationPrepareRequest request, SimpleUserInfo simpleUser) {
        if (request.getMigrationType() == null) {
            request.setMigrationType(0);
        }
        String defaultIdentity = buildDefaultPrepareIdentity(request, simpleUser);
        if (request.getReleaseId() == null || request.getReleaseId().isBlank()) {
            request.setReleaseId("AUTO-RELEASE-" + defaultIdentity);
        }
        if (request.getCutoverId() == null || request.getCutoverId().isBlank()) {
            request.setCutoverId("AUTO-CUTOVER-" + defaultIdentity);
        }
        if (request.getInitializationNo() == null || request.getInitializationNo().isBlank()) {
            request.setInitializationNo("AUTO-INIT-" + defaultIdentity);
        }
        if (request.getInitializationBusinessDate() == null) {
            request.setInitializationBusinessDate(LocalDate.now());
        }
        if (request.getSourceCutoffAt() == null) {
            // 技术字段不由调用方传入，使用初始化业务日终点保证建批次前失败后的重试报文稳定。
            request.setSourceCutoffAt(LocalDateTime.of(request.getInitializationBusinessDate(),
                    LocalTime.of(23, 59, 59)));
        }
        if (request.getSourceSnapshotRef() == null || request.getSourceSnapshotRef().isBlank()) {
            request.setSourceSnapshotRef("AUTO-SNAPSHOT-" + request.getCutoverId());
        }
        if (request.getSourceSchemaVersion() == null || request.getSourceSchemaVersion().isBlank()) {
            request.setSourceSchemaVersion(MigrationProtocolConstants.ACTION_TRACE_V2);
        }
        if (request.getLegacyBatchInitializationDigest() == null
                || request.getLegacyBatchInitializationDigest().isBlank()) {
            request.setLegacyBatchInitializationDigest("AUTO-PENDING");
        }
        if (request.getReasonRemark() == null || request.getReasonRemark().isBlank()) {
            request.setReasonRemark("全租户全组织历史库存迁移");
        }
    }

    /**
     * 计算无需持久化即可重放的 prepare 默认身份。
     *
     * @param request    准备请求
     * @param simpleUser 当前认证用户
     * @return 固定长度的身份片段
     */
    private String buildDefaultPrepareIdentity(MigrationPrepareRequest request, SimpleUserInfo simpleUser) {
        String identity = String.join("|",
                String.valueOf(request.getMigrationType()),
                simpleUser == null ? "" : String.valueOf(simpleUser.getUserId()),
                String.valueOf(request.getReviewerId()),
                String.valueOf(request.getTicketNo()),
                String.valueOf(request.getReasonRemark()));
        return UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8)).toString();
    }

    /**
     * 按批次范围构造来源扫描上下文；全局批次不使用 token 的租户组织值。
     *
     * @return 来源扫描上下文
     */
    private MigrationPrepareResponse toResponse(MigrationPrepareResult result) {
        var batch = result.batch();
        MigrationPrepareResponse response = new MigrationPrepareResponse();
        response.setBatchId(batch.getId());
        response.setPrecheckOperationId(batch.getPrecheckOperationId());
        response.setOrchestrationStatus(batch.getOrchestrationStatus());
        response.setSourceStatus(batch.getSourceStatus());
        response.setCreateTime(batch.getCreateTime());
        response.setReused(result.reused());
        response.setPrepareMode(batch.getPrepareMode());
        return response;
    }
}
