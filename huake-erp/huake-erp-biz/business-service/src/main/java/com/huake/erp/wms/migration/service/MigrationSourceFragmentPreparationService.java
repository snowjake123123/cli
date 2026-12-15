package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.wms.api.dto.migration.MigrationScopeDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceFragmentAcceptReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationStageCodeEnum;
import com.huake.erp.wms.api.dto.migration.MigrationStageManifestDto;
import com.huake.erp.wms.api.dto.migration.MigrationTableWatermarkDto;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.entity.WmsMigrationSourceFragment;
import com.huake.erp.wms.migration.enums.MigrationPrepareMode;
import com.huake.erp.wms.migration.model.MigrationSourceFragmentBuildCommand;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * ERP 来源对象规范化、分片和来源清单封存准备服务。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Service
public class MigrationSourceFragmentPreparationService {

    /**
     * 来源载荷通常包含大段 JSON，限制单次 JDBC batch 大小，避免单个 SQL 包阻塞连接。
     */
    private static final int SOURCE_FRAGMENT_WRITE_BATCH_SIZE = 50;

    private static final DateTimeFormatter DIGEST_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS");

    @Resource
    private WmsMigrationBatchMapper migrationBatchMapper;

    @Resource
    private MigrationSourceFragmentPersistenceService persistenceService;

    @Resource
    private MigrationDigestService migrationDigestService;

    @Resource
    private MigrationWmsGateway migrationWmsGateway;

    /**
     * 规范化并持久化一个批次的来源分片。输入顺序和来源对象内容必须已由适配器固定。
     *
     * @param batchId         ERP 批次 ID
     * @param commands        来源分片命令
     * @param tableWatermarks 来源表水位
     * @return 已持久化来源分片
     */
    @Transactional(rollbackFor = Exception.class)
    public List<WmsMigrationSourceFragment> prepare(Long batchId,
                                                    List<MigrationSourceFragmentBuildCommand> commands,
                                                    List<MigrationTableWatermarkDto> tableWatermarks) {
        WmsMigrationBatch batch = requireBatch(batchId);
        if (!JHLongUtil.isNotNullOrZero(batch.getWmsMigrationBatchId()) || commands == null
                || commands.isEmpty() || tableWatermarks == null || tableWatermarks.isEmpty()) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        List<WmsMigrationSourceFragment> existing = persistenceService.list(Wrappers.<WmsMigrationSourceFragment>lambdaQuery()
                .eq(WmsMigrationSourceFragment::getMigrationBatchId, batchId)
                .eq(WmsMigrationSourceFragment::getDeleteFlag, 0));
        if (existing.stream().anyMatch(item -> item.getSendStatus() != null && item.getSendStatus() != 0)) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        commands = expandCommandsByScope(commands, batch);
        validateCommands(commands);
        LocalDateTime now = LocalDateTime.now();
        long buildStart = System.currentTimeMillis();
        List<WmsMigrationSourceFragment> newFragments = buildFragments(commands, batch, now);
        ensureNoDuplicateFragments(existing, newFragments);
        List<WmsMigrationSourceFragment> allFragments = new ArrayList<>(existing);
        allFragments.addAll(newFragments);
        long stageDigestStart = System.currentTimeMillis();
        assignStageDigests(allFragments);
        long requestDigestStart = System.currentTimeMillis();
        assignRequestDigests(allFragments, newFragments, batch);
        long writeStart = System.currentTimeMillis();
        if (!newFragments.isEmpty()) {
            saveFragmentsInChunks(newFragments);
        }
        if (!existing.isEmpty()) {
            persistenceService.updateBatchById(existing);
        }
        long manifestStart = System.currentTimeMillis();
        Map<String, Object> manifest = buildManifest(allFragments, tableWatermarks);
        String manifestPayload = JSON.toJSONString(manifest);
        // 水位与来源清单一起固化，重试时禁止重新读取变化中的旧库边界。
        batch.setTableWatermarks(JSON.toJSONString(tableWatermarks));
        batch.setSourceManifest(manifestPayload);
        batch.setSourceManifestDigest(migrationDigestService.digestPayload(manifestDigestPayload(batch, manifest)));
        batch.setSourceFragmentCount((long) allFragments.size());
        batch.setSourceStatus(1);
        batch.setUpdateTime(now);
        migrationBatchMapper.updateById(batch);
        // 阶段内相位计时（只读观测日志）：定位装配/阶段摘要/请求摘要/落库/清单各段耗时
        log.info("ERP来源分片准备计时，batchId={}，newCount={}，totalCount={}，buildMs={}，stageDigestMs={}，"
                        + "requestDigestMs={}，writeMs={}，manifestMs={}",
                batchId, newFragments.size(), allFragments.size(), stageDigestStart - buildStart,
                requestDigestStart - stageDigestStart, writeStart - requestDigestStart,
                manifestStart - writeStart, System.currentTimeMillis() - manifestStart);
        log.info("ERP来源分片准备完成，batchId={}，fragmentCount={}", batchId, allFragments.size());
        return newFragments;
    }

    /**
     * 追加尚未生成的来源阶段。追加阶段不会绕过最终全阶段封存校验，适用于分阶段扫描旧库来源。
     *
     * @param batchId         ERP 批次 ID
     * @param commands        本次新增来源分片
     * @param tableWatermarks 来源表水位
     * @return 本次新增来源分片
     */
    @Transactional(rollbackFor = Exception.class)
    public List<WmsMigrationSourceFragment> append(Long batchId,
                                                   List<MigrationSourceFragmentBuildCommand> commands,
                                                   List<MigrationTableWatermarkDto> tableWatermarks) {
        return append(batchId, commands, tableWatermarks, (String) null);
    }

    /**
     * 追加来源分片并可选地在同一事务内推进续跑检查点。
     *
     * @param completedStageCode 本次追加后已完成的最末阶段编码；null 表示不推进续跑游标
     */
    @Transactional(rollbackFor = Exception.class)
    public List<WmsMigrationSourceFragment> append(Long batchId,
                                                   List<MigrationSourceFragmentBuildCommand> commands,
                                                   List<MigrationTableWatermarkDto> tableWatermarks,
                                                   String completedStageCode) {
        WmsMigrationBatch batch = requireBatch(batchId);
        if (!JHLongUtil.isNotNullOrZero(batch.getWmsMigrationBatchId()) || commands == null
                || commands.isEmpty() || tableWatermarks == null || tableWatermarks.isEmpty()) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        long existingLoadStart = System.currentTimeMillis();
        List<WmsMigrationSourceFragment> existing = persistenceService.list(Wrappers.<WmsMigrationSourceFragment>
                        lambdaQuery().eq(WmsMigrationSourceFragment::getMigrationBatchId, batchId)
                .eq(WmsMigrationSourceFragment::getDeleteFlag, 0)
                .select(WmsMigrationSourceFragment.class, field -> !"payload".equals(field.getProperty())
                        && !"requestPayload".equals(field.getProperty())));
        // 存量报文不再加载；缺失原请求摘要时阻断，禁止用空载荷补算新的请求身份。
        if (existing.stream().anyMatch(item -> (item.getSendStatus() != null && item.getSendStatus() != 0)
                || item.getRequestDigest() == null || item.getRequestDigest().isBlank())) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        commands = limitForTestMode(commands, batch.getPrepareMode());
        commands = expandCommandsByScope(commands, batch);
        validatePartialCommands(commands, existing);
        LocalDateTime now = LocalDateTime.now();
        long buildStart = System.currentTimeMillis();
        List<WmsMigrationSourceFragment> newFragments = buildFragments(commands, batch, now);
        ensureNoDuplicateFragments(existing, newFragments);
        List<WmsMigrationSourceFragment> allFragments = new ArrayList<>(existing);
        allFragments.addAll(newFragments);
        long stageDigestStart = System.currentTimeMillis();
        assignStageDigests(allFragments);
        long requestDigestStart = System.currentTimeMillis();
        assignRequestDigests(allFragments, newFragments, batch);
        long writeStart = System.currentTimeMillis();
        if (!newFragments.isEmpty()) {
            saveFragmentsInChunks(newFragments);
        }
        // 追加模式禁止向既有阶段追加分片（validatePartialCommands 保证），存量分片的
        // stageDigest/requestDigest 组员与值均不变，无需回写；大字段也不再加载。
        long manifestStart = System.currentTimeMillis();
        Map<String, Object> manifest = buildManifest(allFragments, tableWatermarks);
        // 追加阶段仍沿用同一批次的不可变水位，确保最终 seal 的摘要稳定。
        batch.setTableWatermarks(JSON.toJSONString(tableWatermarks));
        batch.setSourceManifest(JSON.toJSONString(manifest));
        batch.setSourceManifestDigest(migrationDigestService.digestPayload(manifestDigestPayload(batch, manifest)));
        batch.setSourceFragmentCount((long) allFragments.size());
        batch.setSourceStatus(1);
        if (completedStageCode != null) {
            // 续跑游标：current_stage_code 记录已完成的最末阶段（该列在来源生成阶段原生空闲）。
            batch.setCurrentStageCode(completedStageCode);
        }
        batch.setUpdateTime(now);
        migrationBatchMapper.updateById(batch);
        // 阶段内相位计时（只读观测日志）：定位存量加载/装配/阶段摘要/请求摘要/落库/清单各段耗时
        log.info("ERP来源分片追加计时，batchId={}，newCount={}，totalCount={}，existingLoadMs={}，buildMs={}，"
                        + "stageDigestMs={}，requestDigestMs={}，writeMs={}，manifestMs={}",
                batchId, newFragments.size(), allFragments.size(), buildStart - existingLoadStart,
                stageDigestStart - buildStart, requestDigestStart - stageDigestStart,
                writeStart - requestDigestStart, manifestStart - writeStart,
                System.currentTimeMillis() - manifestStart);
        log.info("ERP来源阶段追加完成，batchId={}，newFragmentCount={}，totalFragmentCount={}", batchId,
                newFragments.size(), allFragments.size());
        return newFragments;
    }

    /**
     * 统计批次已固化的主数据来源分片数，用于续跑时跳过主数据阶段。
     */
    public long countMasterFragments(Long batchId) {
        return persistenceService.count(Wrappers.<WmsMigrationSourceFragment>lambdaQuery()
                .eq(WmsMigrationSourceFragment::getMigrationBatchId, batchId)
                .eq(WmsMigrationSourceFragment::getDeleteFlag, 0)
                .likeRight(WmsMigrationSourceFragment::getStageCode, "MASTER"));
    }

    /**
     * 分段写入来源分片，避免将所有大字段载荷拼接为单个 JDBC 批次包。
     *
     * @param fragments 待写入分片
     */
    private void saveFragmentsInChunks(List<WmsMigrationSourceFragment> fragments) {
        for (int from = 0; from < fragments.size(); from += SOURCE_FRAGMENT_WRITE_BATCH_SIZE) {
            int to = Math.min(from + SOURCE_FRAGMENT_WRITE_BATCH_SIZE, fragments.size());
            List<WmsMigrationSourceFragment> chunk = fragments.subList(from, to);
            persistenceService.saveBatch(chunk, SOURCE_FRAGMENT_WRITE_BATCH_SIZE);
            log.info("ERP来源分片批量写入完成，from={}，to={}，total={}", from, to, fragments.size());
        }
    }

    /**
     * 测试模式限制每个阶段的分片数量；FULL 保持原始全量行为。
     *
     * @param commands 来源分片命令
     * @param mode     准备模式
     * @return 截断后的命令
     */
    private List<MigrationSourceFragmentBuildCommand> limitForTestMode(
            List<MigrationSourceFragmentBuildCommand> commands, MigrationPrepareMode mode) {
        if (mode == null || mode == MigrationPrepareMode.FULL || mode == MigrationPrepareMode.SOURCE_ONLY) {
            return commands;
        }
        int limit = mode == MigrationPrepareMode.SMOKE ? 1 : 5;
        return commands.stream()
                .collect(Collectors.groupingBy(MigrationSourceFragmentBuildCommand::stageCode,
                        LinkedHashMap::new, Collectors.toList()))
                .values().stream()
                .map(items -> items.stream().limit(limit).toList())
                .flatMap(items -> {
                    if (items.isEmpty()) {
                        return java.util.stream.Stream.<MigrationSourceFragmentBuildCommand>empty();
                    }
                    List<MigrationSourceFragmentBuildCommand> limited = new ArrayList<>(items);
                    MigrationSourceFragmentBuildCommand last = limited.get(limited.size() - 1);
                    limited.set(limited.size() - 1, new MigrationSourceFragmentBuildCommand(last.stageCode(),
                            last.fragmentNo(), true, last.sourceCursorStart(), last.sourceCursorEnd(), last.records(),
                            last.childRecordCount(), last.tenantId(), last.orgId()));
                    return limited.stream();
                })
                .toList();
    }

    /**
     * 有序并行装配来源分片。
     *
     * <p>buildFragment 为无共享状态的纯转换（batch/now/scopes 均为只读入参，摘要服务内部
     * 使用 ThreadLocal MessageDigest），可安全并行；collect 保持命令原始顺序，
     * 后续阶段摘要链的输入顺序与串行版本完全一致。checkpointPayload 只解析一次并透传，
     * 避免每个分片重复解析。</p>
     *
     * @param commands 来源分片命令
     * @param batch    迁移批次
     * @param now      本批统一时间戳
     * @return 已装配来源分片（顺序与命令一致）
     */
    private List<WmsMigrationSourceFragment> buildFragments(List<MigrationSourceFragmentBuildCommand> commands,
                                                            WmsMigrationBatch batch, LocalDateTime now) {
        List<MigrationScopeDto> scopes = batch.getCheckpointPayload() == null ? null
                : JSON.parseArray(batch.getCheckpointPayload(), MigrationScopeDto.class);
        return commands.parallelStream()
                .map(command -> buildFragment(command, batch, now, scopes))
                .collect(Collectors.toList());
    }

    private WmsMigrationSourceFragment buildFragment(MigrationSourceFragmentBuildCommand command,
                                                     WmsMigrationBatch batch, LocalDateTime now,
                                                     List<MigrationScopeDto> scopes) {
        if (command.records() == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Map<String, Object> payloadObject = new LinkedHashMap<>();
        payloadObject.put("sourceSchemaVersion", batch.getSourceSchemaVersion());
        payloadObject.put("ruleVersion", batch.getRuleVersion());
        payloadObject.put("stageCode", command.stageCode());
        payloadObject.put("records", command.records());
        String payload = migrationDigestService.canonicalize(payloadObject);
        String payloadDigest = migrationDigestService.digestPayload(payload);
        MigrationScopeDto scope = resolveScope(command, scopes);
        Map<String, Object> operationIdentity = new LinkedHashMap<>();
        operationIdentity.put("batchId", batch.getId());
        operationIdentity.put("stageCode", command.stageCode());
        operationIdentity.put("tenantId", scope == null ? batch.getTenantId() : scope.getTenantId());
        operationIdentity.put("orgId", scope == null ? batch.getOrgId() : scope.getOrgId());
        operationIdentity.put("fragmentNo", command.fragmentNo());
        operationIdentity.put("payloadDigest", payloadDigest);
        WmsMigrationSourceFragment fragment = new WmsMigrationSourceFragment();
        fragment.setMigrationBatchId(batch.getId());
        fragment.setScopeId(scope == null ? null : scope.getId());
        if (scope != null) {
            fragment.setTenantId(scope.getTenantId());
            fragment.setOrgId(scope.getOrgId());
        }
        fragment.setMigrationBatchNo(batch.getMigrationBatchNo());
        fragment.setOperationId(migrationDigestService.stableOperationId("MIG-FRAG", operationIdentity));
        fragment.setStageCode(command.stageCode());
        fragment.setFragmentNo(command.fragmentNo());
        fragment.setFinalFragmentFlag(command.finalFragmentFlag() ? 1 : 0);
        fragment.setSourceCursorStart(command.sourceCursorStart());
        fragment.setSourceCursorEnd(command.sourceCursorEnd());
        fragment.setSourceCutoffAt(batch.getSourceCutoffAt());
        fragment.setSourceSchemaVersion(batch.getSourceSchemaVersion());
        fragment.setRuleVersion(batch.getRuleVersion());
        fragment.setRecordCount(command.records().size());
        fragment.setChildRecordCount(command.childRecordCount() == null ? 0 : command.childRecordCount());
        fragment.setQuantityDigest(migrationDigestService.digest(command.records()));
        fragment.setPayloadDigest(payloadDigest);
        fragment.setPayload(payload);
        fragment.setSendStatus(0);
        fragment.setRetryCount(0);
        fragment.setWmsFragmentId(0L);
        fragment.setVersion(0L);
        fragment.setDeleteFlag(0);
        fragment.setCreateTime(now);
        fragment.setUpdateTime(now);
        fragment.setCreateBy(batch.getOperatorId());
        fragment.setUpdateBy(batch.getOperatorId());
        if (scope == null) {
            fragment.setOrgId(batch.getOrgId());
            fragment.setTenantId(batch.getTenantId());
        }
        return fragment;
    }

    /**
     * 将混合租户组织的来源记录拆成独立 scope 分片。
     */
    private List<MigrationSourceFragmentBuildCommand> expandCommandsByScope(
            List<MigrationSourceFragmentBuildCommand> commands, WmsMigrationBatch batch) {
        if (commands == null || commands.isEmpty() || batch.getCheckpointPayload() == null) {
            return commands;
        }
        List<MigrationScopeDto> scopes = JSON.parseArray(batch.getCheckpointPayload(), MigrationScopeDto.class);
        Map<String, Long> nextNumbers = new LinkedHashMap<>();
        List<MigrationSourceFragmentBuildCommand> expanded = new ArrayList<>();
        for (MigrationSourceFragmentBuildCommand command : commands) {
            if (command.records() == null || command.records().isEmpty()) {
                for (MigrationScopeDto scope : scopes) {
                    String identity = scope.getTenantId() + ":" + scope.getOrgId();
                    long fragmentNo = nextNumbers.merge(command.stageCode() + ":" + identity, 1L, Long::sum);
                    expanded.add(new MigrationSourceFragmentBuildCommand(command.stageCode(), fragmentNo,
                            false, command.sourceCursorStart(), command.sourceCursorEnd(), command.records(),
                            command.childRecordCount(), scope.getTenantId(), scope.getOrgId()));
                }
                continue;
            }
            Map<String, List<Object>> grouped = new LinkedHashMap<>();
            for (Object record : command.records()) {
                JSONObject json = (JSONObject) JSON.toJSON(record);
                Long tenantId = json.getLong("tenantId");
                Long orgId = json.getLong("orgId");
                if (tenantId == null || orgId == null) {
                    throw new IllegalStateException("MIGRATION_SOURCE_SCOPE_FIELDS_MISSING:" + command.stageCode());
                }
                grouped.computeIfAbsent(tenantId + ":" + orgId, ignored -> new ArrayList<>()).add(record);
            }
            for (Map.Entry<String, List<Object>> entry : grouped.entrySet()) {
                long fragmentNo = nextNumbers.merge(command.stageCode() + ":" + entry.getKey(), 1L, Long::sum);
                String[] parts = entry.getKey().split(":", 2);
                Long tenantId = Long.valueOf(parts[0]);
                Long orgId = Long.valueOf(parts[1]);
                if (scopes.stream().noneMatch(scope -> Objects.equals(scope.getTenantId(), tenantId)
                        && Objects.equals(scope.getOrgId(), orgId))) {
                    throw new IllegalStateException("MIGRATION_SCOPE_NOT_FOUND:" + entry.getKey());
                }
                expanded.add(new MigrationSourceFragmentBuildCommand(command.stageCode(), fragmentNo,
                        false, command.sourceCursorStart(), command.sourceCursorEnd(),
                        entry.getValue(), command.childRecordCount(), tenantId, orgId));
            }
        }
        addMissingScopeStageClosures(commands, scopes, expanded, nextNumbers);
        Map<String, Long> lastFragmentNumbers = expanded.stream()
                .collect(Collectors.groupingBy(this::stageScopeKey,
                        Collectors.mapping(MigrationSourceFragmentBuildCommand::fragmentNo,
                                Collectors.collectingAndThen(Collectors.maxBy(Long::compareTo),
                                        value -> value.orElse(1L)))));
        return expanded.stream().map(command -> new MigrationSourceFragmentBuildCommand(
                command.stageCode(), command.fragmentNo(),
                Objects.equals(command.fragmentNo(), lastFragmentNumbers.get(stageScopeKey(command))),
                command.sourceCursorStart(), command.sourceCursorEnd(), command.records(),
                command.childRecordCount(), command.tenantId(), command.orgId())).toList();
    }

    private void addMissingScopeStageClosures(List<MigrationSourceFragmentBuildCommand> commands,
                                              List<MigrationScopeDto> scopes,
                                              List<MigrationSourceFragmentBuildCommand> expanded,
                                              Map<String, Long> nextNumbers) {
        java.util.Set<String> stageCodes = commands.stream()
                .map(MigrationSourceFragmentBuildCommand::stageCode).collect(Collectors.toSet());
        java.util.Set<String> existingKeys = expanded.stream().map(this::stageScopeKey).collect(Collectors.toSet());
        for (String stageCode : stageCodes) {
            for (MigrationScopeDto scope : scopes) {
                String identity = scope.getTenantId() + ":" + scope.getOrgId();
                String key = stageCode + ":" + identity;
                if (existingKeys.add(key)) {
                    long fragmentNo = nextNumbers.merge(key, 1L, Long::sum);
                    expanded.add(new MigrationSourceFragmentBuildCommand(stageCode, fragmentNo, false,
                            "0", "0", List.of(), 0, scope.getTenantId(), scope.getOrgId()));
                }
            }
        }
    }

    /**
     * 校验分片只包含一个租户组织，并解析对应 WMS scope（scopes 由调用方解析一次后透传）。
     */
    private MigrationScopeDto resolveScope(MigrationSourceFragmentBuildCommand command,
                                           List<MigrationScopeDto> scopes) {
        if (command == null || scopes == null) {
            return null;
        }
        if (command.tenantId() != null && command.orgId() != null) {
            return scopes.stream().filter(scope -> Objects.equals(scope.getTenantId(), command.tenantId())
                            && Objects.equals(scope.getOrgId(), command.orgId()))
                    .findFirst().orElseThrow(() -> new IllegalStateException("MIGRATION_SCOPE_NOT_FOUND:"
                            + command.tenantId() + ":" + command.orgId()));
        }
        if (command.records() == null || command.records().isEmpty()) {
            return null;
        }
        java.util.Set<String> identities = command.records().stream().map(record -> {
            com.alibaba.fastjson2.JSONObject json = (com.alibaba.fastjson2.JSONObject) JSON.toJSON(record);
            return json.getLong("tenantId") + ":" + json.getLong("orgId");
        }).collect(Collectors.toSet());
        if (identities.size() > 1) {
            throw new IllegalStateException("MIGRATION_FRAGMENT_SCOPE_MIXED:" + identities);
        }
        String identity = identities.iterator().next();
        return scopes.stream().filter(scope -> (scope.getTenantId() + ":" + scope.getOrgId()).equals(identity))
                .findFirst().orElseThrow(() -> new IllegalStateException("MIGRATION_SCOPE_NOT_FOUND:" + identity));
    }

    private void assignStageDigests(List<WmsMigrationSourceFragment> fragments) {
        Map<String, List<WmsMigrationSourceFragment>> groups = fragments.stream()
                .collect(Collectors.groupingBy(this::stageScopeKey));
        groups.values().forEach(items -> {
            List<WmsMigrationSourceFragment> ordered = items.stream()
                    .sorted(Comparator.comparing(WmsMigrationSourceFragment::getFragmentNo)).toList();
            String stageDigest = calculateScopeStageDigest(ordered);
            ordered.forEach(item -> item.setStageDigest(stageDigest));
        });
    }

    private String calculateScopeStageDigest(List<WmsMigrationSourceFragment> fragments) {
        WmsMigrationSourceFragment first = fragments.get(0);
        // 摘要 JSON 必须使用固定键序 Map：Map.of 迭代序跨 JVM 随机，会导致同一数据在不同进程算出不同摘要。
        List<Map<String, Object>> values = fragments.stream().map(item -> {
            Map<String, Object> value = new LinkedHashMap<>();
            value.put("fragmentNo", item.getFragmentNo());
            value.put("payloadDigest", item.getPayloadDigest());
            value.put("recordCount", item.getRecordCount());
            return value;
        }).toList();
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("stageCode", first.getStageCode());
        root.put("tenantId", first.getTenantId());
        root.put("orgId", first.getOrgId());
        root.put("fragments", values);
        return migrationDigestService.digestPayload(JSON.toJSONString(root));
    }

    /**
     * 装配来源分片接收请求摘要：新增分片有序并行装配；存量分片仅对摘要缺失者防御性补算。
     *
     * <p>请求摘要的输入（分片自身字段 + stageDigest）与分片内容一一对应，且追加模式禁止向
     * 既有阶段追加分片（validatePartialCommands 拒绝），存量分片的 stageDigest 组员不变、
     * 重算恒为等值，跳过可避免对全量累计分片（含 MB 级载荷）重复 canonicalize/digest。
     * 追加路径加载时已排除 request_payload 大字段，缺失补算只以 requestDigest 为准。</p>
     *
     * @param allFragments 累计全量分片（新 + 存量）
     * @param newFragments 本次新增分片
     * @param batch        迁移批次
     */
    private void assignRequestDigests(List<WmsMigrationSourceFragment> allFragments,
                                      List<WmsMigrationSourceFragment> newFragments,
                                      WmsMigrationBatch batch) {
        newFragments.parallelStream().forEach(fragment -> fillRequestDigest(fragment, batch));
        allFragments.stream()
                .filter(fragment -> fragment.getRequestDigest() == null)
                .forEach(fragment -> fillRequestDigest(fragment, batch));
    }

    private void fillRequestDigest(WmsMigrationSourceFragment fragment, WmsMigrationBatch batch) {
        MigrationSourceFragmentAcceptReqDto request = migrationWmsGateway.buildSourceFragmentRequest(fragment, batch);
        String requestDigest = migrationDigestService.digestRequest(request, "requestDigest");
        fragment.setRequestDigest(requestDigest);
        request.setRequestDigest(requestDigest);
        fragment.setRequestPayload(migrationDigestService.canonicalize(request));
    }

    private void ensureNoDuplicateFragments(List<WmsMigrationSourceFragment> existing,
                                            List<WmsMigrationSourceFragment> newFragments) {
        java.util.Set<String> keys = existing.stream()
                .map(item -> item.getStageCode() + ":" + item.getTenantId() + ":" + item.getOrgId()
                        + ":" + item.getFragmentNo()).collect(Collectors.toSet());
        boolean duplicated = newFragments.stream()
                .map(item -> item.getStageCode() + ":" + item.getTenantId() + ":" + item.getOrgId()
                        + ":" + item.getFragmentNo())
                .anyMatch(item -> !keys.add(item));
        if (duplicated) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
    }

    private Map<String, Object> buildManifest(List<WmsMigrationSourceFragment> fragments,
                                              List<MigrationTableWatermarkDto> tableWatermarks) {
        List<MigrationStageManifestDto> stageManifests = new ArrayList<>();
        fragments.stream().collect(Collectors.groupingBy(WmsMigrationSourceFragment::getStageCode))
                .forEach((stageCode, values) -> stageManifests.add(toStageManifest(stageCode, values)));
        stageManifests.sort(Comparator.comparing(MigrationStageManifestDto::getStageCode));
        Map<String, Object> manifest = new LinkedHashMap<>();
        manifest.put("tableWatermarks", tableWatermarks);
        manifest.put("stageManifests", stageManifests);
        return manifest;
    }

    private MigrationStageManifestDto toStageManifest(String stageCode,
                                                      List<WmsMigrationSourceFragment> sourceFragments) {
        List<WmsMigrationSourceFragment> fragments = sourceFragments.stream()
                .sorted(Comparator.comparing(WmsMigrationSourceFragment::getTenantId)
                        .thenComparing(WmsMigrationSourceFragment::getOrgId)
                        .thenComparing(WmsMigrationSourceFragment::getFragmentNo)).toList();
        MigrationStageManifestDto manifest = new MigrationStageManifestDto();
        manifest.setStageCode(stageCode);
        manifest.setFragmentCount(fragments.size());
        manifest.setRootRecordCount(fragments.stream().mapToLong(item -> item.getRecordCount()).sum());
        manifest.setChildRecordCount(fragments.stream().mapToLong(item -> item.getChildRecordCount()).sum());
        manifest.setStageDigest(calculateStageDigest(stageCode, fragments));
        // 摘要 JSON 必须使用固定键序 Map：Map.of 迭代序跨 JVM 随机，会导致同一数据在不同进程算出不同摘要。
        List<Map<String, Object>> values = fragments.stream().map(item -> {
            Map<String, Object> value = new LinkedHashMap<>();
            value.put("tenantId", item.getTenantId());
            value.put("orgId", item.getOrgId());
            value.put("fragmentNo", item.getFragmentNo());
            value.put("quantityDigest", item.getQuantityDigest());
            value.put("recordCount", item.getRecordCount());
            return value;
        }).toList();
        Map<String, Object> quantityRoot = new LinkedHashMap<>();
        quantityRoot.put("stageCode", stageCode);
        quantityRoot.put("fragments", values);
        manifest.setQuantityDigest(migrationDigestService.digestPayload(JSON.toJSONString(quantityRoot)));
        return manifest;
    }

    private String calculateStageDigest(String stageCode, List<WmsMigrationSourceFragment> fragments) {
        // 摘要 JSON 必须使用固定键序 Map：Map.of 迭代序跨 JVM 随机，会导致同一数据在不同进程算出不同摘要。
        List<Map<String, Object>> scopes = fragments.stream()
                .collect(Collectors.groupingBy(this::stageScopeKey))
                .values().stream()
                .map(items -> {
                    WmsMigrationSourceFragment first = items.get(0);
                    Map<String, Object> scope = new LinkedHashMap<>();
                    scope.put("tenantId", first.getTenantId());
                    scope.put("orgId", first.getOrgId());
                    scope.put("stageDigest", first.getStageDigest());
                    return scope;
                })
                .sorted(Comparator.comparing(item -> String.valueOf(item.get("tenantId")) + ":"
                        + String.valueOf(item.get("orgId"))))
                .toList();
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("stageCode", stageCode);
        root.put("scopes", scopes);
        return migrationDigestService.digestPayload(JSON.toJSONString(root));
    }

    private String stageScopeKey(WmsMigrationSourceFragment fragment) {
        return fragment.getStageCode() + ":" + fragment.getTenantId() + ":" + fragment.getOrgId();
    }

    private String manifestDigestPayload(WmsMigrationBatch batch, Map<String, Object> manifest) {
        // 摘要 JSON 必须使用固定键序 Map：Map.of 迭代序跨 JVM 随机，会导致同一数据在不同进程算出不同摘要。
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("sourceCutoffTime", DIGEST_TIME_FORMATTER.format(batch.getSourceCutoffAt()));
        root.put("snapshotReference", batch.getSourceSnapshotRef());
        List<Map<String, Object>> stages = JSON.parseArray(JSON.toJSONString(manifest.get("stageManifests")))
                .stream().map(item -> {
                    Map<String, Object> map = (Map<String, Object>) item;
                    Map<String, Object> stage = new LinkedHashMap<>();
                    stage.put("stageCode", map.get("stageCode"));
                    stage.put("stageDigest", map.get("stageDigest"));
                    return stage;
                }).sorted(Comparator.comparing(item -> String.valueOf(item.get("stageCode")))).toList();
        root.put("stages", stages);
        return JSON.toJSONString(root);
    }

    private void validateCommands(List<MigrationSourceFragmentBuildCommand> commands) {
        java.util.Set<String> requiredStages = java.util.Arrays.stream(MigrationStageCodeEnum.values())
                .map(Enum::name).collect(Collectors.toSet());
        Map<String, List<MigrationSourceFragmentBuildCommand>> grouped = commands.stream()
                .collect(Collectors.groupingBy(this::stageScopeKey));
        java.util.Set<String> actualStages = commands.stream()
                .map(MigrationSourceFragmentBuildCommand::stageCode)
                .collect(Collectors.toSet());
        if (!actualStages.equals(requiredStages)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        grouped.forEach((stageCode, values) -> {
            if (stageCode == null || stageCode.isBlank()) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            List<Long> numbers = values.stream().map(MigrationSourceFragmentBuildCommand::fragmentNo)
                    .sorted().toList();
            for (int index = 0; index < numbers.size(); index++) {
                if (!Objects.equals(numbers.get(index), (long) index + 1)) {
                    throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
                }
            }
            long finalCount = values.stream().filter(MigrationSourceFragmentBuildCommand::finalFragmentFlag).count();
            if (finalCount != 1 || !values.stream().max(Comparator.comparing(MigrationSourceFragmentBuildCommand::fragmentNo))
                    .orElseThrow().finalFragmentFlag()) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
        });
    }

    private void validatePartialCommands(List<MigrationSourceFragmentBuildCommand> commands,
                                         List<WmsMigrationSourceFragment> existing) {
        Map<String, List<WmsMigrationSourceFragment>> existingByStage = existing.stream()
                .collect(Collectors.groupingBy(WmsMigrationSourceFragment::getStageCode));
        Map<String, List<MigrationSourceFragmentBuildCommand>> grouped = commands.stream()
                .collect(Collectors.groupingBy(this::stageScopeKey));
        grouped.forEach((stageCode, values) -> {
            String actualStage = values.get(0).stageCode();
            if (actualStage == null || actualStage.isBlank() || existingByStage.containsKey(actualStage)) {
                throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
            }
            List<Long> numbers = values.stream().map(MigrationSourceFragmentBuildCommand::fragmentNo)
                    .sorted().toList();
            for (int index = 0; index < numbers.size(); index++) {
                if (!Objects.equals(numbers.get(index), (long) index + 1)) {
                    throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
                }
            }
            long finalCount = values.stream().filter(MigrationSourceFragmentBuildCommand::finalFragmentFlag).count();
            if (finalCount != 1 || !values.stream()
                    .max(Comparator.comparing(MigrationSourceFragmentBuildCommand::fragmentNo))
                    .orElseThrow().finalFragmentFlag()) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
        });
    }

    /**
     * Scope 拆片后分片号在每个租户组织内独立递增，校验必须使用同一维度，不能把不同 scope 合并。
     * 空分片没有来源身份，仍按阶段归入 GLOBAL 组。
     */
    private String stageScopeKey(MigrationSourceFragmentBuildCommand command) {
        if (command == null || command.stageCode() == null) {
            return "";
        }
        if (command.tenantId() != null && command.orgId() != null) {
            return command.stageCode() + ":" + command.tenantId() + ":" + command.orgId();
        }
        if (command.records() == null || command.records().isEmpty()) {
            return command.stageCode() + ":GLOBAL";
        }
        java.util.Set<String> identities = command.records().stream().map(record -> {
            JSONObject json = (JSONObject) JSON.toJSON(record);
            return json.getLong("tenantId") + ":" + json.getLong("orgId");
        }).collect(Collectors.toSet());
        if (identities.size() != 1) {
            throw new IllegalStateException("MIGRATION_FRAGMENT_SCOPE_MIXED:" + identities);
        }
        return command.stageCode() + ":" + identities.iterator().next();
    }

    private WmsMigrationBatch requireBatch(Long batchId) {
        if (!JHLongUtil.isNotNullOrZero(batchId)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // 迁移批次是全租户全局行（tenant_id=0/org_id=0），只能按批次 ID 定位，不得按请求组织过滤。
        WmsMigrationBatch batch = migrationBatchMapper.selectOne(Wrappers.<WmsMigrationBatch>lambdaQuery()
                .eq(WmsMigrationBatch::getId, batchId)
                .eq(WmsMigrationBatch::getDeleteFlag, 0));
        if (batch == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return batch;
    }
}

