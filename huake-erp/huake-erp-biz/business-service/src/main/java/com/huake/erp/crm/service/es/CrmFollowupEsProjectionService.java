package com.huake.erp.crm.service.es;

import com.google.common.collect.Lists;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.crm.dao.CrmCustomerEsMapper;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.crm.vo.resp.CrmFollowupIndexFactVo;
import com.huake.erp.model.base.response.ResultCode;
import com.huake.erp.model.base.vo.PermissionParamVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.action.DocWriteResponse;
import org.elasticsearch.action.admin.indices.refresh.RefreshRequest;
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.bulk.BulkResponse;
import org.elasticsearch.action.delete.DeleteRequest;
import org.elasticsearch.action.support.WriteRequest.RefreshPolicy;
import org.elasticsearch.action.update.UpdateRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.rest.RestStatus;
import org.elasticsearch.script.Script;
import org.elasticsearch.script.ScriptType;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.elasticsearch.core.ElasticsearchRestTemplate;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.document.Document;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.crm.util.ElasticSearchUtils.FOLLOWUP_CURSOR;
import static com.huake.erp.crm.util.ElasticSearchUtils.FOLLOWUP_FILL_BASE_FIELDS;
import static com.huake.erp.crm.util.ElasticSearchUtils.FOLLOWUP_INDEX_UUID;
import static com.huake.erp.crm.util.ElasticSearchUtils.FOLLOWUP_READY;

/**
 * 客户待跟进局部索引和断点回填。
 *
 * @author 杨海生
 * @since 2026-11-25
 */
@Service
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@RequiredArgsConstructor
@Slf4j
public class CrmFollowupEsProjectionService {
    public static final int VERSION = 2;
    private static final int WRITE_BATCH_SIZE = 32;
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final List<String> OWNER_FACTS = List.of("followupPeriods", "pendingRecordReasonTypes",
            "pendingRecordSummaries", "followupDeadlineFacts");
    private volatile boolean mappingReady;
    // 每条记录以 0 表示分管关系、1 表示日程。绝对时间使用毫秒，期限规则用逗号分隔。
    private static final String PROJECT_SEARCH_FACTS = """
            List searchFacts = new ArrayList();
            Set activeRecordTypes = new HashSet();
            if (ctx._source.chargeUsers != null) {
                for (def owner : ctx._source.chargeUsers) {
                    int activeReasons = 0;
                    int legacyReasons = 0;
                    if (owner.pendingRecordSummaries != null) {
                        for (def summary : owner.pendingRecordSummaries) {
                            int reason = 1 << (int) summary.reasonType;
                            if (summary.recordCount > 0) {
                                activeReasons |= reason;
                                activeRecordTypes.add(summary.reasonType);
                            }
                            else { legacyReasons |= reason; }
                        }
                    }
                    StringBuilder fact = new StringBuilder();
                    fact.append("0|").append(owner.userId.toString()).append("|")
                        .append(activeReasons).append("|").append(legacyReasons);
                    if (owner.followupPeriods != null) {
                        for (def period : owner.followupPeriods) {
                            fact.append("|").append((int) period.ruleType).append(",").append((long) period.startAt)
                                .append(",").append(period.frozenDeadlineAt == null ? 0L : (long) period.frozenDeadlineAt)
                                .append(",").append(period.frozenWarningAt == null ? 0L : (long) period.frozenWarningAt)
                                .append(",").append(period.retainedAt == null ? "_" : period.retainedAt.toString());
                        }
                    }
                    searchFacts.add(fact.toString());
                }
            }
            if (ctx._source.followupScheduleExecutions != null) {
                for (def execution : ctx._source.followupScheduleExecutions) {
                    searchFacts.add("1|" + execution.userId + "|" + execution.executeAt);
                }
            }
            ctx._source.followupSearchFacts = searchFacts;
            if (params.indexReady) {
                ctx._source.followupActiveRecordTypes = new ArrayList(activeRecordTypes);
                ctx._source.followupIndexedSchedules = ctx._source.followupScheduleExecutions;
            }
            """;
    private static final String MERGE_DOCUMENT = """
            Map previous = new HashMap();
            if (ctx._source.chargeUsers != null) {
                for (def owner : ctx._source.chargeUsers) { previous.put(owner.id, owner); }
            }
            def schedule = ctx._source.followupScheduleExecutions;
            def schema = ctx._source.followupBackfillVersion;
            def indexedSchedules = ctx._source.followupIndexedSchedules;
            def recordTypes = ctx._source.followupActiveRecordTypes;
            ctx._source.clear();
            ctx._source.putAll(params.document);
            if (schema != null) { ctx._source.followupBackfillVersion = schema; }
            if (schedule != null) { ctx._source.followupScheduleExecutions = schedule; }
            if (indexedSchedules != null) { ctx._source.followupIndexedSchedules = indexedSchedules; }
            if (recordTypes != null) { ctx._source.followupActiveRecordTypes = recordTypes; }
            if (ctx._source.chargeUsers != null) {
                for (def owner : ctx._source.chargeUsers) {
                    def old = previous.get(owner.id);
                    if (old == null || owner.assignmentVersion != old.assignmentVersion) { continue; }
                    for (def field : params.ownerFields) {
                        if (old.containsKey(field)) { owner.put(field, old.get(field)); }
                    }
                }
            }
            """ + PROJECT_SEARCH_FACTS;
    private static final String PATCH_PROJECTION = """
            int matched = 0;
            if (ctx._source.chargeUsers != null) {
                for (def owner : ctx._source.chargeUsers) {
                    def facts = params.owners.get(owner.id.toString());
                    if (facts != null) {
                        if (owner.assignmentVersion == null) { owner.assignmentVersion = facts.assignmentVersion; }
                        if (owner.assignmentVersion != facts.assignmentVersion) { continue; }
                        for (def field : params.ownerFields) { owner.put(field, facts.get(field)); }
                        matched++;
                    } else {
                        for (def field : params.ownerFields) { owner.remove(field); }
                    }
                }
            }
            if (params.verifyAssignments && matched != params.owners.size()) {
                ctx.op = 'noop';
                return;
            }
            ctx._source.followupScheduleExecutions = params.schedule;
            ctx._source.followupBackfillVersion = params.version;
            """ + PROJECT_SEARCH_FACTS;

    private final CrmCustomerEsMapper crmCustomerEsMapper;
    private final ElasticsearchRestTemplate elasticsearchRestTemplate;
    private final ElasticSearchUtils elasticSearchUtils;
    private final RedissonClient redissonClient;
    @Value("${huake.elasticsearch.enabled:false}")
    private boolean esEnabled;

    /**
     * 启动对齐存量映射和模板成功后，允许写入可检索的待跟进字段。
     */
    void markMappingReady() {
        mappingReady = true;
    }

    /**
     * 判断组织存量待跟进索引是否已回填并刷新。
     *
     * @param orgId 组织 ID
     * @return 是否可启用待跟进 ES 查询
     */
    public boolean isSearchReady(Long orgId) {
        if (!esEnabled || !mappingReady) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(RedisUtil.hashGet(ElasticSearchUtils.followupStateKey(elasticSearchUtils.getIndexName(orgId)), FOLLOWUP_READY));
        } catch (RuntimeException e) {
            log.warn("读取待跟进索引回填状态失败，使用数据库查询，orgId={}", orgId, e);
            return false;
        }
    }

    /**
     * 在客户锁内读取并更新基础文档，保留当前分管代次的待跟进事实。
     *
     * @param orgId 组织 ID
     * @param customerIds 受影响客户 ID
     * @param loadCustomers 基础文档批量构建方法
     * @return 本次写入的客户文档
     */
    public List<CrmCustomerBaseEsVo> writeCustomerDocuments(Long orgId, List<Long> customerIds,
                                                            Function<List<Long>, List<CrmCustomerBaseEsVo>> loadCustomers) {
        return withCustomerBatches(orgId, customerIds, ids -> {
            List<CrmCustomerBaseEsVo> customers = loadCustomerDocuments(orgId, ids, loadCustomers);
            writeBaseDocuments(orgId, customers);
            return customers;
        });
    }

    /**
     * 按文档 ID 删除客户，和其他文档写入使用相同的客户锁。
     *
     * @param orgId 组织 ID
     * @param customerIds 待删除客户 ID
     */
    public void deleteCustomerDocuments(Long orgId, List<Long> customerIds) {
        withCustomerBatches(orgId, customerIds, ids -> {
            deleteDocuments(orgId, ids);
            return List.of();
        });
    }

    private List<CrmCustomerBaseEsVo> loadCustomerDocuments(Long orgId, List<Long> ids,
                                                           Function<List<Long>, List<CrmCustomerBaseEsVo>> loadCustomers) {
        return loadCustomers.apply(ids).stream().filter(customer -> Objects.equals(orgId, customer.getOrgId())).toList();
    }

    private void writeBaseDocuments(Long orgId, List<CrmCustomerBaseEsVo> customers) {
        if (customers.isEmpty()) {
            return;
        }
        // 已删除索引不能由延迟的文档 upsert 自动创建。
        if (!elasticSearchUtils.indexExists(orgId)) {
            throw new IllegalStateException("客户 ES 索引不存在，orgId=" + orgId);
        }
        BulkRequest bulk = new BulkRequest();
        String indexName = elasticSearchUtils.getIndexName(orgId);
        for (CrmCustomerBaseEsVo customer : customers) {
            Document document = elasticsearchRestTemplate.getElasticsearchConverter().mapObject(customer);
            bulk.add(new UpdateRequest(indexName, customer.getCustomerId().toString()).retryOnConflict(5)
                    .script(script(MERGE_DOCUMENT, Map.of("document", document, "ownerFields", OWNER_FACTS, "indexReady", mappingReady)))
                    .scriptedUpsert(true).upsert(Map.of()));
        }
        writeBulk(bulk, false, false);
    }

    private void deleteDocuments(Long orgId, List<Long> ids) {
        if (ids.isEmpty() || !elasticSearchUtils.indexExists(orgId)) {
            return;
        }
        BulkRequest bulk = new BulkRequest();
        String indexName = elasticSearchUtils.getIndexName(orgId);
        ids.forEach(id -> bulk.add(new DeleteRequest(indexName, id.toString())));
        writeBulk(bulk, false, false);
    }

    /**
     * 只同步受影响客户，延迟消息在客户锁内重新读取已提交事实。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @param customerIds 受影响客户 ID
     */
    public void refresh(Long tenantId, Long orgId, List<Long> customerIds) {
        refresh(tenantId, orgId, customerIds, null);
    }

    /**
     * 同步受影响客户的基础文档和待跟进事实，延迟或重复消息均读取当前业务状态。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @param customerIds 受影响客户 ID
     * @param loadCustomers 完整文档批量构建方法，null 表示仅更新待跟进事实
     */
    public void refresh(Long tenantId, Long orgId, List<Long> customerIds,
                        Function<List<Long>, List<CrmCustomerBaseEsVo>> loadCustomers) {
        if (!esEnabled || customerIds.isEmpty()) {
            return;
        }
        refresh(orgId, customerIds, RefreshPolicy.NONE, false, loadCustomers);
    }

    /**
     * 手动同步指定客户，确保返回成功后可以用 ES 查到最新数据。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @param customerId 客户 ID
     * @throws ServiceException 当前未启用 ES
     */
    public void refreshCustomer(Long tenantId, Long orgId, Long customerId) {
        if (!esEnabled) {
            log.warn("未启用 ES，无法同步客户待跟进数据，orgId={}, customerId={}", orgId, customerId);
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }
        refresh(orgId, List.of(customerId), RefreshPolicy.IMMEDIATE, false, null);
    }

    /**
     * 同一批客户从读取到写入共用客户锁，按 ID 排序加锁避免交叉批次死锁。
     */
    private <T> List<T> withCustomerBatches(Long orgId, List<Long> customerIds, Function<List<Long>, List<T>> operation) {
        String indexName = elasticSearchUtils.getIndexName(orgId);
        List<T> results = new ArrayList<>();
        for (List<Long> ids : Lists.partition(customerIds.stream().distinct().sorted().toList(), WRITE_BATCH_SIZE)) {
            results.addAll(elasticSearchUtils.withCrmIndexReadLock(indexName, () -> withCustomerLocks(indexName, ids, operation)));
        }
        return results;
    }

    private <T> List<T> withCustomerLocks(String indexName, List<Long> ids, Function<List<Long>, List<T>> operation) {
        List<RLock> acquired = new ArrayList<>(ids.size());
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        try {
            for (Long id : ids) {
                RLock lock = redissonClient.getLock("crm:followup:es:" + indexName + ":write:" + id);
                if (!lock.tryLock(Math.max(0L, deadline - System.nanoTime()), TimeUnit.NANOSECONDS)) {
                    throw new IllegalStateException("客户待跟进索引写入繁忙，index=" + indexName + ", customerId=" + id);
                }
                acquired.add(lock);
            }
            return operation.apply(ids);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("客户待跟进索引等待中断，index=" + indexName, e);
        } finally {
            unlockCustomers(acquired);
        }
    }

    private void unlockCustomers(List<RLock> acquired) {
        RuntimeException failure = null;
        for (int i = acquired.size() - 1; i >= 0; i--) {
            try {
                acquired.get(i).unlock();
            } catch (RuntimeException e) {
                // 单个 Redis 解锁异常时仍尝试释放同批其他客户。
                if (failure == null) {
                    failure = e;
                } else {
                    failure.addSuppressed(e);
                }
            }
        }
        if (failure != null) {
            throw failure;
        }
    }

    private List<Long> refresh(Long orgId, List<Long> customerIds, RefreshPolicy refreshPolicy, boolean verifyAssignments,
                               Function<List<Long>, List<CrmCustomerBaseEsVo>> loadCustomers) {
        if (!mappingReady) {
            throw new IllegalStateException("客户待跟进索引映射尚未就绪，orgId=" + orgId);
        }
        return withCustomerBatches(orgId, customerIds, ids -> loadCustomers == null
                ? writeFacts(orgId, ids, refreshPolicy, verifyAssignments)
                : refreshFullBatch(orgId, ids, refreshPolicy, verifyAssignments, loadCustomers));
    }

    private List<Long> refreshFullBatch(Long orgId, List<Long> ids, RefreshPolicy refreshPolicy, boolean verifyAssignments,
                                        Function<List<Long>, List<CrmCustomerBaseEsVo>> loadCustomers) {
        // 1. 锁内读取当前客户。完整消息也负责清理已永久删除的客户文档。
        List<CrmCustomerBaseEsVo> customers = loadCustomerDocuments(orgId, ids, loadCustomers);
        Set<Long> found = customers.stream().map(CrmCustomerBaseEsVo::getCustomerId).collect(Collectors.toSet());
        deleteDocuments(orgId, ids.stream().filter(id -> !found.contains(id)).toList());
        if (found.isEmpty()) {
            return List.of();
        }
        // 2. 完整文档合并保留同代次事实，再刷新当前待跟进事实。
        writeBaseDocuments(orgId, customers);
        return writeFacts(orgId, new ArrayList<>(found), refreshPolicy, verifyAssignments);
    }

    /**
     * 对目标组织补齐新字段，仅在整批成功后推进游标，已有索引保留原客户字段。
     *
     * @param orgId 组织 ID
     * @param batchSize 每批客户数
     * @param loadCustomers 批量构建缺失或分管关系落后的客户文档
     * @param fillBaseFields 是否同时补齐上一版登记的客户基础字段
     * @param resync 是否手动发起整组织重新同步
     * @return 本次推进游标的客户数
     */
    public long backfill(Long orgId, int batchSize,
                         Function<List<Long>, List<CrmCustomerBaseEsVo>> loadCustomers, boolean fillBaseFields, boolean resync) {
        if (!mappingReady) {
            throw new IllegalStateException("客户待跟进索引映射尚未就绪，orgId=" + orgId);
        }
        String indexName = elasticSearchUtils.getIndexName(orgId);
        String key = ElasticSearchUtils.followupStateKey(indexName);
        String lock = ElasticSearchUtils.followupBackfillLock(indexName);
        if (!RedissonUtil.tryLock(lock)) {
            throw new IllegalStateException("客户待跟进回填不可执行，orgId=" + orgId);
        }
        try {
            // 1. 新索引和手动全量同步从头扫描，按 UUID 区分同名索引。
            IndexOperations index = elasticSearchUtils.getIndexOperations(orgId);
            Map<String, Object> progress = RedisUtil.hashGet(key);
            if (!index.exists()) {
                ElasticSearchUtils.resetFollowupBackfill(key, "", true);
                if (!index.create() && !index.exists()) {
                    throw new IllegalStateException("客户 ES 索引创建失败，orgId=" + orgId);
                }
                progress = Map.of(FOLLOWUP_FILL_BASE_FIELDS, true);
            }
            String indexUuid = getIndexUuid(index);
            boolean fillBase = fillBaseFields || resync || Boolean.TRUE.equals(progress.get(FOLLOWUP_FILL_BASE_FIELDS));
            long cursor = 0L;
            if (resync || !indexUuid.equals(progress.get(FOLLOWUP_INDEX_UUID))) {
                ElasticSearchUtils.resetFollowupBackfill(key, indexUuid, fillBase);
            } else if (Boolean.TRUE.equals(progress.get(FOLLOWUP_READY))) {
                return 0L;
            } else if (progress.get(FOLLOWUP_CURSOR) instanceof Number savedCursor) {
                cursor = savedCursor.longValue();
            }
            long processed = 0L;
            log.info("待跟进索引组织回填开始，orgId={}, cursor={}", orgId, cursor);
            // 2. 按客户 ID 游标读取，整批写入成功后推进进度。
            while (true) {
                List<Long> ids = crmCustomerEsMapper.followupBackfillCustomerIds(orgId, cursor, batchSize);
                if (ids.isEmpty()) {
                    completeBackfill(orgId, key, index, indexUuid);
                    return processed;
                }
                backfillBatch(orgId, ids, loadCustomers, fillBase);
                cursor = ids.get(ids.size() - 1);
                saveProgress(key, FOLLOWUP_CURSOR, cursor);
                processed += ids.size();
                log.info("客户待跟进增量回填进度，orgId={}, cursor={}, processed={}", orgId, cursor, processed);
            }
        } finally {
            RedissonUtil.unlock(lock);
        }
    }

    private String getIndexUuid(IndexOperations index) {
        Object uuid = index.getSettings().flatten().get("index.uuid");
        if (uuid == null) {
            throw new IllegalStateException("未读取到客户 ES 索引 UUID：" + index.getIndexCoordinates());
        }
        return uuid.toString();
    }

    /**
     * 确保全部分片可查询，且回填期间索引未被替换，再启用 ES 查询。
     */
    private void completeBackfill(Long orgId, String key, IndexOperations index, String indexUuid) {
        int failedShards = elasticsearchRestTemplate.execute(client -> client.indices()
                .refresh(new RefreshRequest(elasticSearchUtils.getIndexName(orgId)), RequestOptions.DEFAULT).getFailedShards());
        if (failedShards != 0 || !indexUuid.equals(getIndexUuid(index))) {
            throw new IllegalStateException("客户 ES 索引刷新失败或已更换，orgId=" + orgId);
        }
        saveProgress(key, FOLLOWUP_READY, true);
        log.info("待跟进索引已回填并启用原生查询，orgId={}, version={}", orgId, VERSION);
    }

    /**
     * 初次升级先补局部索引。仅在需要修复基础文档时批量读取客户资料。
     */
    private void backfillBatch(Long orgId, List<Long> ids,
                               Function<List<Long>, List<CrmCustomerBaseEsVo>> loadCustomers, boolean fillBaseFields) {
        List<Long> needsBase = fillBaseFields ? ids : refresh(orgId, ids, RefreshPolicy.NONE, true, null);
        if (!needsBase.isEmpty() && !refresh(orgId, needsBase, RefreshPolicy.NONE, true, loadCustomers).isEmpty()) {
            throw new IllegalStateException("客户 ES 文档或分管关系尚未同步，orgId=" + orgId);
        }
    }

    private void saveProgress(String key, String field, Object value) {
        if (!RedisUtil.hashSet(key, field, value)) {
            throw new IllegalStateException("客户待跟进回填进度保存失败，key=" + key);
        }
    }

    /**
     * 从当前业务事实生成局部更新请求。客户被删除时允许文档缺失。
     */
    private List<Long> writeFacts(Long orgId, List<Long> customerIds, RefreshPolicy refreshPolicy, boolean verifyAssignments) {
        PermissionParamVo factsQuery = new PermissionParamVo();
        factsQuery.getParams().put("followupToday", Date.from(LocalDate.now(BUSINESS_ZONE).atStartOfDay(BUSINESS_ZONE).toInstant()));
        Map<Long, List<CrmFollowupIndexFactVo>> byCustomer = crmCustomerEsMapper
                .selectFollowupIndexFacts(factsQuery, orgId, customerIds).stream()
                .collect(Collectors.groupingBy(CrmFollowupIndexFactVo::getCustomerId));
        BulkRequest bulk = new BulkRequest();
        bulk.setRefreshPolicy(refreshPolicy);
        String indexName = elasticSearchUtils.getIndexName(orgId);
        for (Long customerId : customerIds) {
            Map<String, Map<String, Object>> owners = new HashMap<>();
            List<Map<String, Object>> schedule = new ArrayList<>();
            for (CrmFollowupIndexFactVo row : byCustomer.getOrDefault(customerId, List.of())) {
                if (row.getReasonType() == 5) {
                    schedule.add(Map.of("userId", row.getUserId(), "scheduleId", row.getScheduleId(),
                            "executeId", row.getExecuteId(), "executeAt", row.getDeadlineAt().getTime()));
                } else {
                    addOwnerFact(owners, row);
                }
            }
            bulk.add(new UpdateRequest(indexName, customerId.toString()).retryOnConflict(5)
                    .script(script(PATCH_PROJECTION, Map.of("owners", owners, "schedule", schedule,
                            "version", VERSION, "ownerFields", OWNER_FACTS, "indexReady", true, "verifyAssignments", verifyAssignments))));
        }
        // 事件同步允许客户已删除，手动同步必须确认指定文档写入成功。
        return writeBulk(bulk, refreshPolicy == RefreshPolicy.NONE, verifyAssignments);
    }

    /**
     * 按关系和代次保留全部适用期限，以及有效来信和指导建议的独立摘要。
     */
    @SuppressWarnings("unchecked")
    private void addOwnerFact(Map<String, Map<String, Object>> owners, CrmFollowupIndexFactVo row) {
        Map<String, Object> owner = owners.computeIfAbsent(row.getChargeUserId().toString(), id -> Map.of(
                "assignmentVersion", row.getAssignmentVersion(), "followupPeriods", new ArrayList<>(),
                "pendingRecordReasonTypes", new ArrayList<>(), "pendingRecordSummaries", new ArrayList<>(),
                "followupDeadlineFacts", new HashMap<String, Object>()));
        if (row.getRuleType() != null) {
            Map<String, Object> period = new LinkedHashMap<>();
            period.put("ruleType", row.getRuleType());
            period.put("reasonType", row.getReasonType());
            period.put("startAt", row.getStartAt().getTime());
            period.put("frozenDeadlineAt", millis(row.getDeadlineAt()));
            period.put("frozenWarningAt", millis(row.getWarningAt()));
            period.put("frozenThresholdDays", row.getThresholdDays());
            if (row.isRetainedPeriod()) {
                period.put("retainedAt", retainedAt(row));
            }
            ((List<Map<String, Object>>) owner.get("followupPeriods")).add(period);
            addDeadlineFact((Map<String, Object>) owner.get("followupDeadlineFacts"), row);
        } else {
            ((List<Integer>) owner.get("pendingRecordReasonTypes")).add(row.getReasonType());
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("reasonType", row.getReasonType());
            summary.put("recordCount", row.getRecordCount());
            summary.put("latestTriggeredAt", millis(row.getLatestTriggeredAt()));
            ((List<Map<String, Object>>) owner.get("pendingRecordSummaries")).add(summary);
        }
    }

    /**
     * 同一分管代次的普通起点和冻结期限写入固定字段，查询时按阈值生成范围条件。
     */
    private void addDeadlineFact(Map<String, Object> fields, CrmFollowupIndexFactVo row) {
        long start = row.getStartAt().getTime();
        int rule = row.getRuleType();
        boolean contact = row.getReasonType() == 1;
        Long warning = millis(row.getWarningAt());
        if (row.isRetainedPeriod()) {
            if (contact) {
                fields.put("retainedContactAt", retainedAt(row));
                fields.put("retainedContactOffset", row.getDeadlineAt().getTime() - start);
                fields.put("retainedContactWarningAt", warning);
            } else {
                fields.put("retainedOrderAt", retainedAt(row));
                fields.put("retainedOrderWarningAt", warning);
            }
        } else if (rule == 0) {
            fields.put("newStartAt", start);
        } else {
            String kind = contact ? "contact" : "order";
            fields.put(kind + "Rule", (long) rule);
            fields.put(kind + "StartAt", start);
            if (!contact && row.isFrozenPeriod()) {
                fields.put("frozenOrder", true);
                fields.put("frozenOrderWarningAt", warning);
            }
        }
    }

    private long retainedAt(CrmFollowupIndexFactVo row) {
        return row.getRetainedActiveAt() == null ? Long.MIN_VALUE : row.getRetainedActiveAt().getTime();
    }

    /**
     * 批量写入保留项目现有 ES 客户端；冲突重试后仍失败时交给调用方重试。
     */
    private List<Long> writeBulk(BulkRequest request, boolean allowMissing, boolean verifyAssignments) {
        BulkResponse response = elasticsearchRestTemplate.execute(client -> client.bulk(request, RequestOptions.DEFAULT));
        List<Long> incomplete = new ArrayList<>();
        for (var item : response.getItems()) {
            if (item.isFailed()) {
                // 只有缺文档允许定向补建，其他失败交给调用方重试。
                if (allowMissing && item.status() == RestStatus.NOT_FOUND
                        && item.getFailure().getCause().getMessage()
                                .startsWith("Elasticsearch exception [type=document_missing_exception,")) {
                    incomplete.add(Long.valueOf(item.getId()));
                } else {
                    throw new IllegalStateException(item.getFailureMessage());
                }
            } else if (verifyAssignments && item.getResponse().getResult() == DocWriteResponse.Result.NOOP) {
                incomplete.add(Long.valueOf(item.getId()));
            }
        }
        return incomplete;
    }

    /**
     * 统一脚本语言和参数格式。
     */
    private Script script(String source, Map<String, Object> params) {
        return new Script(ScriptType.INLINE, Script.DEFAULT_SCRIPT_LANG, source, params);
    }

    /**
     * 索引事实统一使用绝对毫秒。
     */
    private Long millis(Date value) {
        return value == null ? null : value.getTime();
    }
}
