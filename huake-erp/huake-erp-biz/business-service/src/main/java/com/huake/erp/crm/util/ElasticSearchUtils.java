package com.huake.erp.crm.util;

import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.crm.config.CrmIndexResolver;
import com.huake.erp.crm.service.es.CrmCustomerEsService;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.action.admin.indices.alias.get.GetAliasesRequest;
import org.elasticsearch.action.support.master.AcknowledgedResponse;
import org.elasticsearch.client.GetAliasesResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.indices.ComposableIndexTemplateExistRequest;
import org.elasticsearch.client.indices.DeleteComposableIndexTemplateRequest;
import org.elasticsearch.client.indices.PutComposableIndexTemplateRequest;
import org.elasticsearch.cluster.metadata.AliasMetadata;
import org.elasticsearch.cluster.metadata.ComposableIndexTemplate;
import org.elasticsearch.cluster.metadata.Template;
import org.elasticsearch.common.compress.CompressedXContent;
import org.elasticsearch.common.settings.Settings;
import org.elasticsearch.xcontent.XContentType;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.elasticsearch.core.ElasticsearchRestTemplate;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.ResourceUtil;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * CRM 客户索引、模板及文档操作工具。
 *
 * @author 杨海生
 * @since 2026-10-20
 */
@Component
@Slf4j
public class ElasticSearchUtils {
    @Resource
    ElasticsearchRestTemplate elasticsearchRestTemplate;
    @Resource
    private CrmIndexResolver crmIndexResolver;
    @Resource
    private RedissonClient redissonClient;

    /**
     * 是否启用 ES，关闭时跳过客户索引创建和租户清理中的索引删除。
     */
    @Value("${huake.elasticsearch.enabled:false}")
    private boolean esEnabled;

    public static final String FOLLOWUP_CURSOR = "cursor";
    public static final String FOLLOWUP_READY = "ready";
    public static final String FOLLOWUP_INDEX_UUID = "indexUuid";
    public static final String FOLLOWUP_FILL_BASE_FIELDS = "fillBaseFields";

    public static final String CRM_TEMPLATE_ALIAS = "crm_customer";
    public static final String CRM_INDEX_NAME_PREFIX = CRM_TEMPLATE_ALIAS + "_";
    public static final String CRM_TEMPLATE_NAME = CRM_INDEX_NAME_PREFIX + "template";
    public static final String CRM_INDEX_PATTERNS = CRM_INDEX_NAME_PREFIX + "*";
    public static final String CRM_TEMPLATE_SETTING_PATH = "elasticsearch/template_setting.json";
    public static final String CRM_TEMPLATE_MAPPING_PATH = "elasticsearch/template_mapping.json";

    /**
     * 新增索引（表）
     */
    public <T> Boolean put(T entity) {
        IndexOperations indexOperations = elasticsearchRestTemplate.indexOps(entity.getClass());
        return indexOperations.create();
    }

    /**
     * 判断索引是否存在
     */
    public <T> Boolean exists(T entity) {
        IndexOperations indexOperations = elasticsearchRestTemplate.indexOps(entity.getClass());
        return indexOperations.exists();
    }

    public IndexCoordinates getIndexCoordinates(String indexName) {
        return IndexCoordinates.of(indexName);
    }

    /**
     * 删除索引
     */
    public <T> Boolean delete(T entity) {
        IndexOperations indexOperations = elasticsearchRestTemplate.indexOps(entity.getClass());
        return indexOperations.delete();
    }

    /**
     * 删除索引
     */
    public boolean delete(String indexName) {
        IndexOperations indexOperations = elasticsearchRestTemplate.indexOps(getIndexCoordinates(indexName));
        return mutateCrmIndex(indexName, indexOperations::delete);
    }

    /**
     * 生成当前字段版本的组织回填状态键。
     */
    public static String followupStateKey(String indexName) {
        return "crm:followup:es:" + indexName + ":v" + CrmCustomerEsService.getIncrementFieldsVersion();
    }

    /**
     * 同一个索引的回填、重建和删除使用同一把锁。
     */
    public static String followupBackfillLock(String indexName) {
        return "crm:followup:es:" + indexName + ":backfill";
    }

    /**
     * 原子清除旧进度和就绪状态，避免新索引复用旧索引的就绪标记。
     */
    public static void resetFollowupBackfill(String key, String indexUuid, boolean fillBaseFields) {
        if (!RedisUtil.hashSet(key, Map.of(FOLLOWUP_CURSOR, 0L, FOLLOWUP_READY, false,
                FOLLOWUP_INDEX_UUID, indexUuid, FOLLOWUP_FILL_BASE_FIELDS, fillBaseFields))) {
            throw new IllegalStateException("客户待跟进回填状态重置失败，key=" + key);
        }
    }

    /**
     * 文档操作共享索引读锁，删除和重建索引时独占写锁。
     *
     * @param indexName 组织索引名
     * @param operation 文档读取和同步操作
     * @param <T> 操作返回类型
     * @return 文档操作结果
     */
    public <T> T withCrmIndexReadLock(String indexName, Supplier<T> operation) {
        return withCrmIndexLock(indexName, redissonClient.getReadWriteLock(crmIndexLifecycleKey(indexName)).readLock(), operation);
    }

    private String crmIndexLifecycleKey(String indexName) {
        return "crm:followup:es:" + indexName + ":lifecycle";
    }

    private <T> T withCrmIndexLock(String indexName, RLock lock, Supplier<T> operation) {
        try {
            if (!lock.tryLock(15, TimeUnit.SECONDS)) {
                throw new IllegalStateException("客户索引正在变更，index=" + indexName);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("客户索引等待中断，index=" + indexName, e);
        }
        try {
            return operation.get();
        } finally {
            lock.unlock();
        }
    }

    /**
     * 先撤销待跟进搜索资格，再修改索引。
     */
    private boolean mutateCrmIndex(String indexName, Supplier<Boolean> mutation) {
        String lock = followupBackfillLock(indexName);
        if (!RedissonUtil.tryLock(lock)) {
            throw new IllegalStateException("客户索引正在同步，index=" + indexName);
        }
        try {
            RLock lifecycle = redissonClient.getReadWriteLock(crmIndexLifecycleKey(indexName)).writeLock();
            return withCrmIndexLock(indexName, lifecycle, () -> {
                resetFollowupBackfill(followupStateKey(indexName), "", false);
                return mutation.get();
            });
        } finally {
            RedissonUtil.unlock(lock);
        }
    }

    /**
     * 修整索引字段（与实体类保持一致，一般为增加，减少字段未测试）
     */
    public <T> Boolean mapping(T entity) {
        IndexOperations indexOperations = elasticsearchRestTemplate.indexOps(entity.getClass());
        return indexOperations.putMapping();
    }

    /**
     * 插入
     */
    public <T> T save(T entity) {
        return elasticsearchRestTemplate.save(entity);
    }

    /**
     * 批量插入
     */
    public <T> Iterable<T> saveBatch(Collection<T> collectors) {
        return elasticsearchRestTemplate.save(collectors);
    }

    /**
     * 根据主键查询
     */
    public <T> Object get(String id, T entity) {
        return elasticsearchRestTemplate.get(id, entity.getClass());
    }

    /**
     * 根据主键删除
     */
    public <T> String delete(String id, T entity) {
        return elasticsearchRestTemplate.delete(id, entity.getClass());
    }

    /**
     * 多条件查询
     */
    public <T> SearchHits<T> search(NativeSearchQuery queryBuilder, Class<T> clazz) {
        return elasticsearchRestTemplate.search(queryBuilder, clazz);
    }

    // ------------------分组织的索引操作----------------------------------------------------------------
    public String getIndexName(Long orgId) {
        return crmIndexResolver.resolveIndexName(orgId);
    }

    public IndexCoordinates getIndexCoordinates(Long orgId) {
        return IndexCoordinates.of(getIndexName(orgId));
    }

    public IndexOperations getIndexOperations(Long orgId) {
        return elasticsearchRestTemplate.indexOps(getIndexCoordinates(orgId));
    }

    /**
     * 按组织多条件查询
     */
    public <T> SearchHits<T> search(NativeSearchQuery queryBuilder, Class<T> clazz, Long orgId) {
        try {
            return elasticsearchRestTemplate.search(queryBuilder, clazz, getIndexCoordinates(orgId));
        } catch (Exception e) {
            log.error("ES 查询失败，索引：{}, 查询条件：{}", getIndexCoordinates(orgId), queryBuilder.getQuery(), e);
            throw e;
        }
    }

    /**
     * 判断索引是否存在
     */
    public Boolean indexExists(Long orgId) {
        IndexOperations indexOperations = getIndexOperations(orgId);
        return indexOperations.exists();
    }

    /**
     * 创建索引模板
     *
     * @param tempName            索引模板名称
     * @param indexPatternStr     索引模板匹配
     * @param templateAlias       索引别名
     * @param templateMappingPath 索引模板映射json文件路径
     * @param templateSettingPath 索引模板设置json文件路径
     * @return boolean
     */
    public boolean createTemplate(String tempName, String indexPatternStr, String templateAlias, String templateMappingPath, String templateSettingPath) {
        String templateName = crmIndexResolver.resolveTemplateName(tempName);
        String indexPatterns = crmIndexResolver.resolveIndexPatterns(indexPatternStr);
        try {
            String templateMapping = ResourceUtil.readFileFromClasspath(templateMappingPath);
            String templateSetting = ResourceUtil.readFileFromClasspath(templateSettingPath);
            Map<String, AliasMetadata> aliases = new HashMap<>();
            aliases.put(templateAlias, AliasMetadata.builder(templateAlias).build());
            Settings settings = Settings.builder().loadFromSource(templateSetting, XContentType.JSON).build();
            Template template = new Template(settings, new CompressedXContent(templateMapping), aliases);
            ComposableIndexTemplate composableIndexTemplate = new ComposableIndexTemplate(Collections.singletonList(indexPatterns),
                    template, null, null, null, null, null);
            // 原子覆盖：不再"先删后建"。删除与重建之间存在空窗，并发建索引会读到"模板不存在"而失败（2026-10-26 事故）
            PutComposableIndexTemplateRequest request = new PutComposableIndexTemplateRequest()
                    .name(templateName)
                    .indexTemplate(composableIndexTemplate)
                    .create(false);
            return elasticsearchRestTemplate.execute(client -> {
                AcknowledgedResponse response = client.indices().putIndexTemplate(request, RequestOptions.DEFAULT);
                return response.isAcknowledged();
            });
        } catch (IOException e) {
            throw new ServiceException(CustomerErrorCode.E26701);
        }
    }

    /**
     * 索引模板是否存在
     *
     * @param tempName 模板名称
     * @return boolean
     */
    public boolean existIndexTemplate(String tempName) {
        String templateName = crmIndexResolver.resolveTemplateName(tempName);
        return elasticsearchRestTemplate.execute(client ->
                client.indices().existsIndexTemplate(new ComposableIndexTemplateExistRequest(templateName), RequestOptions.DEFAULT));
    }

    /**
     * 删除索引模板
     *
     * @param tempName 模板名称
     * @return boolean
     */
    public boolean deleteIndexTemplate(String tempName) {
        String templateName = crmIndexResolver.resolveTemplateName(tempName);
        return elasticsearchRestTemplate.execute(client -> {
            AcknowledgedResponse response = client.indices().deleteIndexTemplate(
                    new DeleteComposableIndexTemplateRequest(templateName), RequestOptions.DEFAULT);
            return response.isAcknowledged();
        });
    }


    /**
     * 创建或重建组织客户索引，ES 未启用时跳过。
     *
     * @param orgId 组织 ID
     * @return ES 未启用时返回 false，否则返回索引创建结果
     * @throws ServiceException 索引模板不存在时抛出
     */
    @ReflectionMethod
    public boolean createCrmIndex(Long orgId) {
        if (!esEnabled) {
            log.info("ES未启用，跳过创建客户索引，orgId={}", orgId);
            return false;
        }
        if (!existIndexTemplate(CRM_TEMPLATE_NAME)) {
            throw new ServiceException(CustomerErrorCode.E26702);
        }
        return mutateCrmIndex(getIndexName(orgId), () -> {
            IndexOperations index = getIndexOperations(orgId);
            if (index.exists() && !index.delete()) {
                throw new IllegalStateException("ES 未确认删除客户索引，orgId=" + orgId);
            }
            return index.create();
        });
    }

    /**
     * 删除组织的在线客户索引并复查，索引已不存在时允许原任务重试。
     *
     * @param orgId 清理任务快照中的组织 ID
     * @throws IllegalStateException 索引名无效，或索引清理、复查失败
     */
    public void deleteCrmIndex(Long orgId) {
        if (!esEnabled) {
            return;
        }

        String indexName = getIndexName(orgId);
        // 使用完整索引名，避免前缀误配置扩大删除范围。
        if (indexName.contains("*") || indexName.contains("?") || indexName.contains(",")) {
            throw new IllegalStateException("CRM 客户索引名称无效，请检查 huake.elasticsearch.prefix");
        }

        try {
            boolean deleted = mutateCrmIndex(indexName, () -> {
                IndexOperations index = elasticsearchRestTemplate.indexOps(getIndexCoordinates(indexName));
                if (!index.exists()) {
                    return false;
                }
                if (!index.delete() || index.exists()) {
                    throw new IllegalStateException("ES 未确认删除或索引仍存在");
                }
                return true;
            });

            if (deleted) {
                log.info("CRM 客户索引已删除并完成复查，index={}", indexName);
            }
        } catch (RuntimeException exception) {
            log.error("CRM 客户索引删除或复查失败，index={}", indexName, exception);
            throw new IllegalStateException(
                    "CRM 客户索引清理失败，请检查 ES 后继续原任务，索引：" + indexName, exception);
        }
    }

    public Set<String> getAllIndexNameByAlias(String alias) {
        return elasticsearchRestTemplate.execute(client -> {
            GetAliasesResponse response = client.indices().getAlias(new GetAliasesRequest(alias), RequestOptions.DEFAULT);
            return response.getAliases().keySet();
        });
    }
}
