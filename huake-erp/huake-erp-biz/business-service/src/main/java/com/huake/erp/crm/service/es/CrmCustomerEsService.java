package com.huake.erp.crm.service.es;

import com.huake.erp.crm.service.CrmFollowupRecalculatedListener;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.mail.MailAccount;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.config.InternalMailConfig;
import com.huake.erp.common.config.NotifyMailAccount;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.crm.dao.CrmCustomerBaseMapper;
import com.huake.erp.crm.dao.CrmCustomerEsMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.enums.FollowedUpCustomerEnum;
import com.huake.erp.crm.service.CrmCustomerDetailService;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.resp.CrmChargeUserEsVo;
import com.huake.erp.crm.vo.resp.CrmContactEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerDeptEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerScheduleEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerSuggestionEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerTagEsVo;
import com.huake.erp.crm.vo.resp.CrmMainIndustryEsVo;
import com.huake.erp.mail.api.dto.MailSendDto;
import com.huake.erp.mail.api.feign.RemoteMailSendService;
import com.huake.erp.mail.api.vo.send.MailSendResultDto;
import com.huake.erp.model.base.annotation.ReflectionMethod;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.IResultCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysOrganizationService;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.action.admin.indices.settings.put.UpdateSettingsRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.indices.GetMappingsRequest;
import org.elasticsearch.client.indices.GetMappingsResponse;
import org.elasticsearch.client.indices.PutMappingRequest;
import org.elasticsearch.cluster.metadata.MappingMetadata;
import org.elasticsearch.common.settings.Settings;
import org.elasticsearch.xcontent.XContentType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.elasticsearch.core.ElasticsearchRestTemplate;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;

/**
 * 增删改es数据
 *
 * @author lw
 * @since 2024-05-20
 */
@Service
@Slf4j
public class CrmCustomerEsService extends ServiceImpl<CrmCustomerBaseMapper, CrmCustomerBase> {
    /**
     * 失败次数统计,失败超过
     */
    private final AtomicInteger failedCount = new AtomicInteger(0);
    /**
     * 预警次数统计,只预警一次
     */
    private final AtomicReference<LocalDateTime> warnSendDateTime = new AtomicReference<>();
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private CrmCustomerEsMapper crmCustomerEsMapper;
    @Resource
    private CrmFollowupEsProjectionService followupEsProjectionService;
    @Resource
    private CrmFollowupRecalculatedListener followupRecalculatedListener;
    @Resource
    private ElasticsearchRestTemplate elasticsearchRestTemplate;
    @Resource
    private ElasticSearchUtils elasticSearchUtils;
    @Resource
    private InternalMailConfig emailConfig;
    @Resource
    private SysOrganizationService sysOrganizationService;
    @Resource
    private RemoteMailSendService remoteMailSendService;
    @Resource
    private HuakePasswordEncoder passwordEncoder;
    /**
     * 是否开启了es查询，默认为false关闭
     */
    @Value("${huake.elasticsearch.enabled:false}")
    private boolean esEnabled;

    /**
     * 本次迭代新增字段的 mapping 增量登记：字段名 -&gt; mapping 片段（JSON，与 template_mapping.json 中同名字段定义严格一致）。
     * <p>
     * 只登记新增字段和必要的父层结构，避免全量提交映射与存量索引冲突。
     * 新增字段三件套（缺一不可）：① CrmCustomerBaseEsVo 加 @Field 注解；② elasticsearch 目录下三份 mapping json
     * （template_mapping.json 运行时加载、template_all.json 与 template_settingAndMapping.json 手工重建模板用）都要加同名字段定义，
     * 三份定义必须逐字段一致（以 json 为准，normalizer 别漏）；③ 本登记表加映射片段。
     * <p>
     * 客户日程 scheduleInfos、指导建议 guidanceSuggestions 用于高级筛选，映射与 template_mapping.json 一致。
     * 待跟进字段一并登记，映射同步和启动回填版本使用同一份定义。
     */
    private static final Map<String, String> BASE_INCREMENT_FIELDS = Map.of(
            "scheduleInfos", "{\"properties\":{\"customerId\":{\"type\":\"long\"},\"scheduleId\":{\"type\":\"long\"},"
                    + "\"createTime\":{\"type\":\"date\",\"format\":\"yyyy-MM-dd'T'HH:mm:ss.SSSX\"},"
                    + "\"executeTime\":{\"type\":\"date\",\"format\":\"yyyy-MM-dd'T'HH:mm:ss.SSSX\"}}}",
            "guidanceSuggestions", "{\"properties\":{\"customerId\":{\"type\":\"long\"},\"suggestionId\":{\"type\":\"long\"},"
                    + "\"createTime\":{\"type\":\"date\",\"format\":\"yyyy-MM-dd'T'HH:mm:ss.SSSX\"}}}",
            "chargeUsers", """
                {"type":"nested","properties":{
                   "assignmentVersion":{"type":"long"}, "followupPeriods":{"type":"object","enabled":false},
                   "pendingRecordReasonTypes":{"type":"integer"}, "pendingRecordSummaries":{"type":"object","enabled":false}}}
                """,
            "followupSearchFacts", "{\"type\":\"keyword\",\"index\":false}",
            "followupBackfillVersion", "{\"type\":\"integer\"}",
            "followupScheduleExecutions", "{\"type\":\"object\",\"enabled\":false}");

    private static final Map<String, String> INCREMENT_FIELDS = declareIncrementFields();

    private static Map<String, String> declareIncrementFields() {
        Map<String, String> fields = new HashMap<>(BASE_INCREMENT_FIELDS);
        JSONObject chargeUsers = JSON.parseObject(fields.get("chargeUsers"));
        chargeUsers.getJSONObject("properties").put("followupDeadlineFacts", JSON.parseObject("""
                {"type":"object","dynamic":false,"properties":{
                    "newStartAt":{"type":"long"}, "contactRule":{"type":"integer"}, "contactStartAt":{"type":"long"},
                    "retainedContactAt":{"type":"long"}, "retainedContactOffset":{"type":"long"}, "retainedContactWarningAt":{"type":"long"},
                    "orderRule":{"type":"integer"}, "orderStartAt":{"type":"long"},
                    "frozenOrder":{"type":"boolean"}, "frozenOrderWarningAt":{"type":"long"},
                    "retainedOrderAt":{"type":"long"}, "retainedOrderWarningAt":{"type":"long"}}}
                """));
        fields.put("chargeUsers", chargeUsers.toJSONString());
        fields.put("followupActiveRecordTypes", "{\"type\":\"integer\"}");
        fields.put("followupIndexedSchedules", """
                {"type":"nested","dynamic":false,"properties":{"userId":{"type":"long"},"executeAt":{"type":"long"}}}
                """);
        return Map.copyOf(fields);
    }

    /**
     * 增量字段回填完成版本（Redis）：记录最近一次全量回填完成时的字段集版本，避免重复回填
     */
    private static final String BACKFILL_VERSION_KEY = "crm:es:increment:backfill:version";
    /**
     * 增量字段回填分布式锁（Redis）：多实例部署时保证只有一个实例执行回填
     */
    private static final String BACKFILL_LOCK_KEY = "crm:es:increment:backfill:lock";

    /**
     * 构建保存Es的客户数据
     *
     * @param crmCustomerBaseEsVos 数据库中客户的基础数据
     */
    public void buildEsCustomer(List<CrmCustomerBaseEsVo> crmCustomerBaseEsVos) {
        if (CollUtil.isEmpty(crmCustomerBaseEsVos)) {
            log.error("构建保存Es的客户数据不能为空！");
            return;
        }
        List<Long> customerIds = crmCustomerBaseEsVos.stream().map(CrmCustomerBaseEsVo::getCustomerId).collect(Collectors.toList());
        //客户组织（公海池查询使用）
        List<CrmCustomerDeptEsVo> customerDeptEsVos = crmCustomerEsMapper.getCustomerDeptByCustomerIds(customerIds);
        Map<Long, List<CrmCustomerDeptEsVo>> deptEsVoMap = customerDeptEsVos.stream().collect(Collectors.groupingBy(CrmCustomerDeptEsVo::getCustomerId));
        // 分管人
        List<CrmChargeUserEsVo> chargeUserEsVos = crmCustomerEsMapper.getChargeUserByCustomerIds(customerIds);
        Map<Long, List<CrmChargeUserEsVo>> chargeUserEsVosMap = chargeUserEsVos.stream().collect(Collectors.groupingBy(CrmChargeUserEsVo::getCustomerId));
        // 联系人
        List<CrmContactEsVo> crmContactEsVos = crmCustomerEsMapper.getContactsByCustomerIds(customerIds);
        Map<Long, List<CrmContactEsVo>> crmContactEsVosMap = crmContactEsVos.stream()
                .peek(c -> {
                    if (StrUtil.isEmpty(c.getCommonMail())) {
                        c.setCommonMail(null);
                    }
                    if (StrUtil.isEmpty(c.getAlternativeMail())) {
                        c.setAlternativeMail(null);
                    }
                })
                .collect(Collectors.groupingBy(CrmContactEsVo::getCustomerId));
        // 主营行业
        List<CrmMainIndustryEsVo> industryEsVos = crmCustomerEsMapper.getIndustryByCustomerIds(customerIds);
        Map<Long, List<CrmMainIndustryEsVo>> industryEsVosMap = industryEsVos.stream().collect(Collectors.groupingBy(CrmMainIndustryEsVo::getCustomerId));
        Map<String, List<Long>> customerStatusMap = crmCustomerBaseEsVos.stream()
                .collect(Collectors.groupingBy(c -> c.getCustomerStatus() + ":" + c.getRecycleType(),
                        mapping(CrmCustomerBaseEsVo::getCustomerId, toList())));
        // 客户标签
        List<CrmCustomerTagEsVo> crmCustomerTags = crmCustomerEsMapper.getCustomerTagsByCustomerIds(customerIds);
        Map<Long, List<CrmCustomerTagEsVo>> customerTagMap = crmCustomerTags.stream().collect(Collectors.groupingBy(CrmCustomerTagEsVo::getCustomerId));
        // 客户日程（主键+创建时间+日程日期，高级搜索按日程日期筛选用）
        List<CrmCustomerScheduleEsVo> scheduleEsVos = crmCustomerEsMapper.getScheduleInfosByCustomerIds(customerIds);
        Map<Long, List<CrmCustomerScheduleEsVo>> scheduleEsVoMap = scheduleEsVos.stream()
                .collect(Collectors.groupingBy(CrmCustomerScheduleEsVo::getCustomerId));
        // 客户指导建议（主键+创建时间，内容非空，高级搜索筛选用）
        List<CrmCustomerSuggestionEsVo> suggestionEsVos = crmCustomerEsMapper.getSuggestionsByCustomerIds(customerIds);
        Map<Long, List<CrmCustomerSuggestionEsVo>> suggestionEsVoMap = suggestionEsVos.stream()
                .collect(Collectors.groupingBy(CrmCustomerSuggestionEsVo::getCustomerId));
        // 公海释放原因
        Map<Long, Map<String, Object>> openCustomerMap = new HashMap<>();
        if (customerStatusMap.containsKey("1:0")) {
            openCustomerMap = crmCustomerEsMapper.getOpenCustomerByCustomeIds(customerStatusMap.get("1:0"));
        }
        // 黑名单拉黑原因
        Map<Long, Map<String, Object>> blackCustomerMap = new HashMap<>();
        if (customerStatusMap.containsKey("3:0")) {
            blackCustomerMap = crmCustomerEsMapper.getBlackCustomerByCustomerIds(customerStatusMap.get("3:0"));
        }
        for (CrmCustomerBaseEsVo crmCustomerBaseEsVo : crmCustomerBaseEsVos) {
            List<CrmChargeUserEsVo> crmChargeUserEsVos = chargeUserEsVosMap.get(crmCustomerBaseEsVo.getCustomerId());
            crmCustomerBaseEsVo.setChargeUsers(crmChargeUserEsVos);
            crmCustomerBaseEsVo.setContacts(crmContactEsVosMap.get(crmCustomerBaseEsVo.getCustomerId()));
            crmCustomerBaseEsVo.setMainIndustrys(industryEsVosMap.get(crmCustomerBaseEsVo.getCustomerId()));
            crmCustomerBaseEsVo.setCustomerTags(customerTagMap.get(crmCustomerBaseEsVo.getCustomerId()));
            crmCustomerBaseEsVo.setScheduleInfos(scheduleEsVoMap.get(crmCustomerBaseEsVo.getCustomerId()));
            crmCustomerBaseEsVo.setGuidanceSuggestions(suggestionEsVoMap.get(crmCustomerBaseEsVo.getCustomerId()));
            // 网址归一化（按;拆分，去除协议头/www/末尾斜杠，存为数组）
            crmCustomerBaseEsVo.setWebsiteClean(CrmCustomerDetailService.getSplitWebsites(crmCustomerBaseEsVo.getWebsite()));
            if (crmCustomerBaseEsVo.getRecycleType() == 0) {
                if (CustomerStatusEnum.NORMAL.getValue().equals(crmCustomerBaseEsVo.getCustomerStatus())) {
                    Integer temFollowedUpType = Objects.requireNonNullElse(crmChargeUserEsVos, List.<CrmChargeUserEsVo>of()).stream()
                            .filter(c -> c.getIsFollowedUp() && Objects.nonNull(c.getReleaseTimeStamp()))
                            .min(Comparator.comparingLong(CrmChargeUserEsVo::getReleaseTimeStamp))
                            .map(CrmChargeUserEsVo::getFollowedUpType)
                            .orElseGet(FollowedUpCustomerEnum.FILING_OF_NEW_CUSTOMERS::getReasonType);
                    crmCustomerBaseEsVo.setTeamFollowedUpType(temFollowedUpType);
                }
                if (CustomerStatusEnum.PUBLIC.getValue().equals(crmCustomerBaseEsVo.getCustomerStatus())) {
                    if (openCustomerMap == null || !openCustomerMap.containsKey(crmCustomerBaseEsVo.getCustomerId())) {
                        log.info("公海/客户池数据有问题，id:{}", crmCustomerBaseEsVo.getCustomerId());
                    }
                    if (openCustomerMap != null && openCustomerMap.containsKey(crmCustomerBaseEsVo.getCustomerId())) {
                        Object reason = openCustomerMap.get(crmCustomerBaseEsVo.getCustomerId()).get("reason");
                        if (Objects.nonNull(reason)) {
                            crmCustomerBaseEsVo.setReason(reason.toString());
                        }
                        Object releaseDate = openCustomerMap.get(crmCustomerBaseEsVo.getCustomerId()).get("releaseTime");
                        crmCustomerBaseEsVo.setReleaseTime(DateUtil.parse(DateUtil.format(DateUtil.parse(releaseDate.toString()), DatePattern.NORM_DATETIME_FORMATTER)));
                    }
                    //添加部门信息
                    if (CollUtil.isNotEmpty(deptEsVoMap) && deptEsVoMap.containsKey(crmCustomerBaseEsVo.getCustomerId())) {
                        crmCustomerBaseEsVo.setDepts(deptEsVoMap.get(crmCustomerBaseEsVo.getCustomerId()));
                    }
                }
                if (CustomerStatusEnum.BLACK_LIST.getValue().equals(crmCustomerBaseEsVo.getCustomerStatus())) {
                    if (blackCustomerMap == null || !blackCustomerMap.containsKey(crmCustomerBaseEsVo.getCustomerId())) {
                        log.info("黑名单数据有问题，id:{}", crmCustomerBaseEsVo.getCustomerId());
                    }
                    if (blackCustomerMap != null && blackCustomerMap.containsKey(crmCustomerBaseEsVo.getCustomerId())) {
                        Object reason = blackCustomerMap.get(crmCustomerBaseEsVo.getCustomerId()).get("reason");
                        if (Objects.nonNull(reason)) {
                            crmCustomerBaseEsVo.setReason(reason.toString());
                        }
                    }
                }
            }
            // 团队分管人数据填充
            handlerChargeUserInfo(crmCustomerBaseEsVo, chargeUserEsVosMap);
        }
    }

    /**
     * 团队分管人数据填充
     *
     * @param crmCustomerBaseEsVo 客户
     * @param chargeUserEsVosMap  团队
     */
    private void handlerChargeUserInfo(CrmCustomerBaseEsVo crmCustomerBaseEsVo, Map<Long, List<CrmChargeUserEsVo>> chargeUserEsVosMap) {
        List<CrmChargeUserEsVo> crmChargeUserEsVos = chargeUserEsVosMap.get(crmCustomerBaseEsVo.getCustomerId());
        if (CollUtil.isEmpty(crmChargeUserEsVos) || !Objects.equals(crmCustomerBaseEsVo.getCustomerStatus(), CustomerStatusEnum.NORMAL.getValue())) {
            return;
        }
        crmChargeUserEsVos.stream().map(CrmChargeUserEsVo::getCreateTime)
                .filter(Objects::nonNull)
                .min(Comparator.naturalOrder())
                .ifPresent(crmCustomerBaseEsVo::setMinChargeDate);
        crmChargeUserEsVos.stream().map(CrmChargeUserEsVo::getReleaseDate)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .ifPresent(crmCustomerBaseEsVo::setMaxReleaseDate);
    }

    /**
     * 提交组织全量客户同步，待基础文档和原因事实均已刷新后恢复 ES 查询。
     *
     * @param orgId 组织 ID
     */
    public void syncCustomerToEsByOrgId(Long orgId) {
        if (!esEnabled) {
            log.info("ES 未启用，跳过客户同步，orgId={}", orgId);
            return;
        }
        syncCustomerToEsByOrgId(orgId, requireOrgTenant(orgId));
    }

    /**
     * 使用已查出的租户提交组织全量同步，供批量组织操作复用。
     *
     * @param orgId 组织 ID
     * @param tenantId 租户 ID
     */
    public void syncCustomerToEsByOrgId(Long orgId, Long tenantId) {
        if (esEnabled) {
            submitOrgCustomerSync(orgId, tenantId, true);
        }
    }

    /**
     * 在后台同步客户文档，并记录同步结果。
     */
    private void submitOrgCustomerSync(Long orgId, Long tenantId, boolean resync) {
        threadPoolTaskExecutor.execute(() -> {
            try {
                long processed = syncOrgCustomerDocuments(orgId, tenantId, NumberConstants.FIVE_HUNDRED, true, resync);
                log.info("客户 ES 全量同步完成，orgId={}, processed={}", orgId, processed);
            } catch (RuntimeException e) {
                log.error("客户 ES 全量同步失败，orgId={}", orgId, e);
            }
        });
    }

    /**
     * 获取管理端指定组织的租户身份。
     */
    private Long requireOrgTenant(Long orgId) {
        Long tenantId = sysOrganizationService.getAllOrganizationMap().get(orgId);
        if (tenantId == null) {
            throw new ServiceException(CustomerErrorCode.E26703);
        }
        return tenantId;
    }

    /**
     * 根据客户id批量获取客户信息
     *
     * @param customerIds 客户id集合
     * @return {@link CrmCustomerBaseEsVo }
     */
    public List<CrmCustomerBaseEsVo> getAndBuildCustomersList(List<Long> customerIds) {
        List<CrmCustomerBaseEsVo> customers = crmCustomerEsMapper.getCustomersByCustomerIds(customerIds);
        if (!customers.isEmpty()) {
            buildEsCustomer(customers);
        }
        return customers;
    }

    /**
     * 根据客户id获取客户信息
     *
     * @param customerId 客户id
     * @return {@link CrmCustomerBaseEsVo }
     */
    public CrmCustomerBaseEsVo getCustomerByCustomerId(Long customerId) {
        CrmCustomerBaseEsVo crmCustomerBaseEsVo = crmCustomerEsMapper.getCustomerByCustomerId(customerId);
        buildEsCustomer(Lists.newArrayList(crmCustomerBaseEsVo));
        return crmCustomerBaseEsVo;
    }

    /**
     * 保存单个客户到 ES，业务事务内登记完整同步，管理端直接更新基础文档。
     *
     * @param customerId 客户 ID
     * @return 客户文档
     * @throws ServiceException 客户索引同步失败
     */
    public CrmCustomerBaseEsVo buildAndSaveCustomerToEs(Long customerId) throws ServiceException {
        if (!esEnabled) {
            return null;
        }
        CrmCustomerBaseEsVo customer = crmCustomerEsMapper.getCustomerByCustomerId(customerId);
        if (customer == null) {
            log.warn("客户索引同步未查到客户，customerId={}", customerId);
            return new CrmCustomerBaseEsVo();
        }
        try {
            if (TransactionSynchronizationManager.isActualTransactionActive()) {
                followupRecalculatedListener.enqueue(customer.getTenantId(), customer.getOrgId(), List.of(customerId), true);
                buildEsCustomer(List.of(customer));
                return customer;
            }
            return syncCustomerDocuments(customer.getTenantId(), customer.getOrgId(), List.of(customerId))
                    .stream().findFirst().orElseGet(CrmCustomerBaseEsVo::new);
        } catch (Exception e) {
            failedCount.incrementAndGet();
            sendMsg(Lists.newArrayList(customer.getCustomerCode()), "单个保存ES", e);
            log.error("单个客户索引同步失败，customerId={}", customerId, e);
            throw new ServiceException(CustomerErrorCode.E26706, e.getMessage());
        }
    }

    /**
     * 批量保存客户索引，导入客户按实际组织分别同步。
     *
     * @param allCustomerIds 客户 ID
     * @throws ServiceException 客户不存在或索引同步失败
     */
    public void buildAndSaveCustomerListToEs(List<Long> allCustomerIds) {
        if (!esEnabled) {
            return;
        }
        if (!syncOrganizations(allCustomerIds, false, CustomerErrorCode.E26707)) {
            log.warn("批量保存客户索引未查到客户，customerCount={}", allCustomerIds.size());
            throw new ServiceException(CustomerErrorCode.E26707, allCustomerIds);
        }
    }

    /**
     * 刷新客户索引，已经开启的业务事务合并登记完整同步消息。
     *
     * @param customerIds 客户 ID
     * @throws ServiceException 客户索引同步失败
     */
    public void updateCustomerToEs(List<Long> customerIds) throws ServiceException {
        updateCustomerToEs(customerIds, false);
    }

    /**
     * 刷新客户索引，领取客户在业务提交后同步刷新以维持列表可见性。
     *
     * @param customerIds 客户 ID
     * @param immediate 是否立即刷新组织索引
     * @throws ServiceException 客户索引同步失败
     */
    public void updateCustomerToEs(List<Long> customerIds, boolean immediate) throws ServiceException {
        if (esEnabled && CollUtil.isNotEmpty(customerIds)) {
            syncOrganizations(customerIds, immediate, CustomerErrorCode.E26708);
        }
    }

    private boolean syncOrganizations(List<Long> customerIds, boolean immediate, IResultCode errorCode) {
        List<CrmCustomerBaseEsVo> customers = new ArrayList<>();
        try {
            // 1. 只读取路由信息，实际写入的数据由投影服务在客户锁内读取。
            Lists.partition(customerIds, NumberConstants.FIVE_HUNDRED).stream()
                    .map(crmCustomerEsMapper::getCustomersByCustomerIds)
                    .flatMap(List::stream)
                    .forEach(customers::add);
            // 2. 使用实际客户组织写入索引，业务事务内的刷新合并到提交边界。
            customers.stream().collect(Collectors.groupingBy(CrmCustomerBaseEsVo::getOrgId))
                    .forEach((orgId, batch) -> {
                        Long tenantId = batch.get(0).getTenantId();
                        List<Long> ids = batch.stream().map(CrmCustomerBaseEsVo::getCustomerId).toList();
                        if (TransactionSynchronizationManager.isActualTransactionActive()) {
                            followupRecalculatedListener.enqueue(tenantId, orgId, ids, true);
                            if (immediate) {
                                refreshReceivedCustomersAfterCommit(orgId, ids);
                            }
                        } else {
                            syncCustomerDocuments(tenantId, orgId, ids);
                            if (immediate) {
                                handlerRefreshIndex(orgId);
                            }
                        }
                    });
            log.info("客户索引同步已处理，customerCount={}, immediate={}", customers.size(), immediate);
            return !customers.isEmpty();
        } catch (Exception e) {
            failedCount.incrementAndGet();
            sendMsg(customers.stream().map(CrmCustomerBaseEsVo::getCustomerCode).toList(), "更新ES", e);
            log.error("批量更新客户索引失败，customerCount={}", customerIds.size(), e);
            throw new ServiceException(errorCode, e.getMessage());
        }
    }

    private List<CrmCustomerBaseEsVo> syncCustomerDocuments(Long tenantId, Long orgId, List<Long> customerIds) {
        List<CrmCustomerBaseEsVo> customers = followupEsProjectionService.writeCustomerDocuments(
                orgId, customerIds, this::getAndBuildCustomersList);
        if (!customers.isEmpty()) {
            followupRecalculatedListener.enqueue(tenantId, orgId, customers.stream().map(CrmCustomerBaseEsVo::getCustomerId).toList());
        }
        return customers;
    }

    private void refreshReceivedCustomersAfterCommit(Long orgId, List<Long> ids) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    followupEsProjectionService.writeCustomerDocuments(orgId, ids, CrmCustomerEsService.this::getAndBuildCustomersList);
                    handlerRefreshIndex(orgId);
                } catch (RuntimeException e) {
                    log.warn("领取客户后立即刷新索引失败，由已登记消息继续同步，orgId={}, customerCount={}", orgId, ids.size(), e);
                }
            }
        });
    }

    /**
     * 反射调用，批量修改es中的客户数据
     *
     * @param customerIds 客户id
     */
    public void updateReflectionCustomerToEs(List<Long> customerIds) throws Exception {
        updateCustomerToEs(customerIds);
    }

    /**
     * 按组织同步永久删除，事务内登记完整消息并由消费者核对已提交状态。
     *
     * @param customerIds 客户 ID
     * @param orgId 组织 ID，未指定时根据客户查询
     * @throws ServiceException 索引删除失败
     */
    public void deleteIdForEsByOrgId(List<Long> customerIds, Long orgId) throws ServiceException {
        if (!esEnabled) {
            log.info("----ES未启用，不进行同步----");
            return;
        }
        if (CollUtil.isEmpty(customerIds)) {
            log.error("客户数据为空，无法删除ES！");
            return;
        }
        log.info("客户索引删除开始，orgId={}, customerCount={}", orgId, customerIds.size());
        try {
            // 1. 定位被删除客户所属的索引。
            if (orgId == null) {
                orgId = crmCustomerEsMapper.getOrgIdByCustomerId(customerIds.get(0));
            }
            // 2. 已提交操作同步删除，未提交操作交给提交后的完整刷新。
            if (TransactionSynchronizationManager.isActualTransactionActive()) {
                followupRecalculatedListener.enqueue(requireOrgTenant(orgId), orgId, customerIds, true);
            } else {
                doDeleteIdForEs(customerIds, orgId);
            }
        } catch (Exception e) {
            // 删除失败，发送邮件
            failedCount.incrementAndGet();
            List<CrmCustomerBaseEsVo> customers = crmCustomerEsMapper.getCustomersByCustomerIds(customerIds);
            sendMsg(customers.stream().map(CrmCustomerBaseEsVo::getCustomerCode).collect(toList()), "删除ES", e);
            log.error("客户数据删除ES失败，异常信息", e);
            throw new ServiceException(CustomerErrorCode.E26710, e);
        }
    }

    /**
     * 根据客户所属组织删除索引文档。
     *
     * @param customerIds 客户 ID
     * @throws ServiceException 索引删除失败
     */
    public void deleteIdForEs(List<Long> customerIds) throws ServiceException {
        deleteIdForEsByOrgId(customerIds, null);
    }

    /**
     * 删除指定客户文档，与普通刷新共用客户锁。
     *
     * @param customerIds 客户 ID
     * @param orgId 组织 ID
     */
    public void doDeleteIdForEs(List<Long> customerIds, Long orgId) {
        followupEsProjectionService.deleteCustomerDocuments(orgId, customerIds);
        log.info("客户索引删除完成，orgId={}, customerCount={}", orgId, customerIds.size());
    }


    private void sendMsg(List<String> crmCustomerCodes, String operation, Exception e) {
        LocalDateTime now = LocalDateTime.now();
        if (failedCount.get() >= emailConfig.getFailCount() &&
                (Objects.isNull(warnSendDateTime.get()) || warnSendDateTime.get().plusHours(emailConfig.getInterval()).isBefore(now))) {
            MailAccount mailAccount = new NotifyMailAccount(emailConfig, passwordEncoder);
            String content = "<html><head><meta charset='UTF-8'></head><body>" + emailConfig.convertContent(crmCustomerCodes, operation, e) + "</body></html>";
            MailSendDto mailSendDto = MailSendDto.builder()
                    .mailAccount(mailAccount)
                    .from(emailConfig.getFrom())
                    .to(emailConfig.getTo())
                    .replayTo(emailConfig.getReplayTo())
                    .subject(emailConfig.getSubject())
                    .content(content)
                    .build();
            BaseResult<MailSendResultDto> result = remoteMailSendService.sendMail(mailSendDto);
            if (!result.isSuccess()) {
                log.error("发送邮件失败，异常信息：{}", result.getMsg());
            }
            failedCount.set(NumberConstants.ZERO);
            warnSendDateTime.set(now);
        }
    }

    /**
     * 仅重建所选组织的索引，并提交对应的数据同步。
     *
     * @param excludeOrgIds 排除的组织 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void rebuildEsForExcludeOrg(List<Long> excludeOrgIds) {
        log.info("----重建ES开始----");
        log.info("排除组织：{}", excludeOrgIds);
        Map<Long, Long> allOrganizationMap = sysOrganizationService.getAllOrganizationMap();
        if (CollUtil.isEmpty(allOrganizationMap)) {
            log.info("无可用组织，无需重建ES索引！");
            return;
        }
        Set<Long> rebuildOrgIds;
        if (CollUtil.isEmpty(excludeOrgIds)) {
            rebuildOrgIds = allOrganizationMap.keySet();
        } else {
            rebuildOrgIds = allOrganizationMap.keySet().stream().filter(orgId -> !excludeOrgIds.contains(orgId)).collect(Collectors.toSet());
        }
        if (CollUtil.isEmpty(rebuildOrgIds)) {
            log.info("无可用组织，无需重建ES索引！");
            return;
        }
        // 重建索引模板
        log.info("重建ES索引模板开始");
        boolean createSuccess = elasticSearchUtils.createTemplate(ElasticSearchUtils.CRM_TEMPLATE_NAME, ElasticSearchUtils.CRM_INDEX_PATTERNS,
                ElasticSearchUtils.CRM_TEMPLATE_ALIAS, ElasticSearchUtils.CRM_TEMPLATE_MAPPING_PATH, ElasticSearchUtils.CRM_TEMPLATE_SETTING_PATH);
        if (!createSuccess) {
            log.error("重建索引模板失败！");
            return;
        }
        log.info("重建ES索引模板结束");
        // 按组织处理
        for (Long orgId : rebuildOrgIds) {
            rebuildEsIndexAndSyncData(orgId, allOrganizationMap.get(orgId));
        }
    }

    /**
     * 按启动重建开关重新创建客户索引并提交数据同步。
     */
    @Transactional(rollbackFor = Exception.class)
    public void rebuildEs() {
        Map<Long, Long> allOrganizationMap = sysOrganizationService.getAllOrganizationMap();
        if (CollUtil.isEmpty(allOrganizationMap)) {
            log.info("无可用组织，无需重建ES索引！");
            return;
        }
        // 删除所有ES索引
        Set<String> allIndexNameByAlias = elasticSearchUtils.getAllIndexNameByAlias(ElasticSearchUtils.CRM_TEMPLATE_ALIAS);
        if (CollUtil.isNotEmpty(allIndexNameByAlias)) {
            log.info("删除ES索引开始");
            allIndexNameByAlias.forEach(indexName -> {
                elasticSearchUtils.delete(indexName);
            });
            log.info("删除ES索引结束");
        }
        // 重建索引模板
        log.info("重建ES索引模板开始");
        boolean createSuccess = elasticSearchUtils.createTemplate(ElasticSearchUtils.CRM_TEMPLATE_NAME, ElasticSearchUtils.CRM_INDEX_PATTERNS,
                ElasticSearchUtils.CRM_TEMPLATE_ALIAS, ElasticSearchUtils.CRM_TEMPLATE_MAPPING_PATH, ElasticSearchUtils.CRM_TEMPLATE_SETTING_PATH);
        if (!createSuccess) {
            log.error("重建索引模板失败！");
            return;
        }
        log.info("重建ES索引模板结束");
        // 按组织处理
        for (Map.Entry<Long, Long> orgEntry : allOrganizationMap.entrySet()) {
            rebuildEsIndexAndSyncData(orgEntry.getKey(), orgEntry.getValue());
        }
    }

    /**
     * 重建指定组织的 ES 索引，并提交客户文档同步任务。
     *
     * @param orgId 组织 ID
     */
    public void rebuildEsIndexAndSyncData(Long orgId) {
        if (esEnabled) {
            rebuildEsIndexAndSyncData(orgId, requireOrgTenant(orgId));
        }
    }

    /**
     * 新组织初始化和管理端重建均在建索引后提交组织同步。
     *
     * @param orgId 组织 ID
     * @param tenantId 租户 ID
     */
    @ReflectionMethod
    public void rebuildEsIndexAndSyncData(Long orgId, Long tenantId) {
        if (!esEnabled) {
            return;
        }
        if (elasticSearchUtils.createCrmIndex(orgId)) {
            submitOrgCustomerSync(orgId, tenantId, false);
            log.info("客户 ES 索引已创建，已提交同步任务，orgId={}", orgId);
        } else {
            log.error("客户 ES 索引创建失败，orgId={}", orgId);
        }
    }

    /**
     * 增量同步 mapping 到所有存量客户索引，并同步更新索引模板（不重建索引、不中断服务）。
     * <p>
     * 只提交 {@link #INCREMENT_FIELDS} 登记的新增字段片段，天然幂等，可重复执行：
     * 启动时由 CrmEsMappingIncrementInit 自动触发，也可由管理端 /applyMappingIncrement 手工补跑。
     * 单索引失败不阻断，只记录失败明细；模板只影响新建索引，存量索引逐个 PUT 后两个动作才都生效。
     *
     * @return 各存量索引执行结果与模板更新结果
     */
    public Map<String, Object> applyMappingIncrement() {
        Map<String, Object> result = new HashMap<>();
        if (!esEnabled) {
            log.info("----ES未启用，跳过增量mapping同步----");
            return result;
        }
        if (CollUtil.isEmpty(INCREMENT_FIELDS)) {
            log.info("无增量字段登记，跳过mapping同步（新增字段请登记INCREMENT_FIELDS，并同步实体注解与template_mapping.json）");
            return result;
        }
        String incrementJson = buildIncrementJson(INCREMENT_FIELDS);
        // 枚举所有存量索引（走别名，能覆盖到孤儿索引，比遍历组织更稳）
        String indexPrefix = elasticSearchUtils.getIndexName(0L).replaceFirst("0$", "");
        Set<String> indexNames = elasticSearchUtils.getAllIndexNameByAlias(ElasticSearchUtils.CRM_TEMPLATE_ALIAS).stream()
                .filter(index -> index.startsWith(indexPrefix) && index.substring(indexPrefix.length()).matches("\\d+"))
                .collect(Collectors.toSet());
        // 先批量读一次 mapping：已含全部登记字段的索引直接跳过，只补齐缺字段的（幂等对齐，正常情况只输出一行汇总）
        Set<String> needUpdateIndexNames = indexNames.isEmpty() ? Set.of() : resolveIndexNamesNeedUpdate(indexNames);
        int alignedCount = indexNames.size() - needUpdateIndexNames.size();
        List<String> successIndexNames = new ArrayList<>();
        Map<String, String> failedIndexNames = new HashMap<>();
        List<String> missingIndexNames = new ArrayList<>();
        for (String indexName : needUpdateIndexNames) {
            try {
                PutMappingRequest request = new PutMappingRequest(indexName);
                request.source(incrementJson, XContentType.JSON);
                boolean acknowledged = elasticsearchRestTemplate.execute(
                        client -> client.indices().putMapping(request, RequestOptions.DEFAULT).isAcknowledged());
                if (!acknowledged) {
                    throw new IllegalStateException("ES 未确认增量 mapping");
                }
                successIndexNames.add(indexName);
                log.info("增量mapping补齐 index={} fields={}", indexName, INCREMENT_FIELDS.keySet());
            } catch (Exception e) {
                // 枚举后被并发删除（多半是同时在重建索引）：跳过即可，新建索引会从模板继承新字段
                if (String.valueOf(e.getMessage()).contains("no such index")) {
                    missingIndexNames.add(indexName);
                    continue;
                }
                // 单个索引失败不阻断：缺新字段只影响新查询，不影响存量查询
                failedIndexNames.put(indexName, e.getMessage());
                log.error("增量mapping补齐失败 index={} {}", indexName, e.getMessage());
            }
        }
        if (!missingIndexNames.isEmpty()) {
            log.warn("增量mapping跳过{}个已不存在的索引（可能正在重建，新索引会继承模板字段）：{}", missingIndexNames.size(), missingIndexNames);
        }
        // 同步更新索引模板（复用现有 createTemplate，原子覆盖，对存量索引无影响）
        boolean templateUpdated = elasticSearchUtils.createTemplate(ElasticSearchUtils.CRM_TEMPLATE_NAME, ElasticSearchUtils.CRM_INDEX_PATTERNS,
                ElasticSearchUtils.CRM_TEMPLATE_ALIAS, ElasticSearchUtils.CRM_TEMPLATE_MAPPING_PATH, ElasticSearchUtils.CRM_TEMPLATE_SETTING_PATH);
        if (templateUpdated && failedIndexNames.isEmpty()) {
            followupEsProjectionService.markMappingReady();
        }
        if (needUpdateIndexNames.isEmpty()) {
            log.info("增量mapping已对齐{}个索引，无需补齐，fields={}，模板更新：{}", alignedCount, INCREMENT_FIELDS.keySet(), templateUpdated);
        } else {
            log.info("增量mapping同步结束，已对齐{}个，补齐成功{}个，失败{}个，跳过{}个，模板更新：{}", alignedCount,
                    successIndexNames.size(), failedIndexNames.size(), missingIndexNames.size(), templateUpdated);
        }
        result.put("fields", INCREMENT_FIELDS.keySet());
        result.put("aligned", alignedCount);
        result.put("success", successIndexNames);
        result.put("failed", failedIndexNames);
        result.put("missing", missingIndexNames);
        result.put("templateUpdated", templateUpdated);
        return result;
    }

    /**
     * 批量读取索引 mapping，挑出缺少登记字段、需要补齐的索引；读取失败时退化为全部索引都补一遍。
     *
     * @param indexNames 别名下所有存量索引
     * @return 需要补齐的索引
     */
    private Set<String> resolveIndexNamesNeedUpdate(Set<String> indexNames) {
        try {
            GetMappingsRequest request = new GetMappingsRequest().indices(indexNames.toArray(new String[0]));
            GetMappingsResponse response = elasticsearchRestTemplate.execute(
                    client -> client.indices().getMapping(request, RequestOptions.DEFAULT));
            Map<String, MappingMetadata> mappings = response.mappings();
            Map<?, ?> expected = JSON.parseObject(buildIncrementJson(INCREMENT_FIELDS)).getJSONObject("properties");
            Set<String> needUpdate = new LinkedHashSet<>();
            for (String indexName : indexNames) {
                MappingMetadata metadata = mappings.get(indexName);
                Map<String, Object> source = metadata == null ? null : metadata.sourceAsMap();
                Object properties = source == null ? null : source.get("properties");
                boolean aligned = properties instanceof Map<?, ?> fields && containsMapping(expected, fields);
                if (!aligned) {
                    needUpdate.add(indexName);
                }
            }
            return needUpdate;
        } catch (Exception e) {
            log.warn("批量读取索引mapping失败，退化为逐个索引补齐：{}", e.getMessage());
            return new LinkedHashSet<>(indexNames);
        }
    }

    /**
     * 映射中的对象可省略默认的 object 类型。其余属性及子字段全部检查。
     */
    private boolean containsMapping(Map<?, ?> expected, Map<?, ?> actual) {
        for (Map.Entry<?, ?> entry : expected.entrySet()) {
            Object expectedValue = entry.getValue();
            Object value = actual.get(entry.getKey());
            if (expectedValue instanceof Map<?, ?> children) {
                if (!(value instanceof Map<?, ?> actualChildren) || !containsMapping(children, actualChildren)) {
                    return false;
                }
            } else if (!Objects.equals(expectedValue, value)
                    // ES 7.10 将 dynamic 布尔值序列化为字符串。
                    && !(expectedValue instanceof Boolean && expectedValue.toString().equals(value))
                    && !("type".equals(entry.getKey()) && "object".equals(expectedValue) && value == null)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 拼装增量 mapping JSON（包级可见，便于单测覆盖任意字段集合）
     *
     * @param incrementFields 字段名 -&gt; mapping 片段（JSON）
     * @return 增量 mapping JSON 字符串
     */
    static String buildIncrementJson(Map<String, String> incrementFields) {
        JSONObject properties = new JSONObject();
        incrementFields.forEach((fieldName, fieldMapping) -> properties.put(fieldName, JSON.parseObject(fieldMapping)));
        JSONObject incrementJson = new JSONObject();
        incrementJson.put("properties", properties);
        return incrementJson.toJSONString();
    }

    /**
     * 当前增量字段集的版本号：由字段登记内容计算，登记变化时自动变化，用于判断是否需要回填存量数据
     *
     * @return 字段集版本号
     */
    public static String getIncrementFieldsVersion() {
        return CrmFollowupEsProjectionService.VERSION + "-" + Integer.toUnsignedString(INCREMENT_FIELDS.hashCode());
    }

    /**
     * 启动后补齐待跟进索引事实。已完成的组织按版本跳过，失败的组织从已写入的游标续跑。
     */
    public void backfillIncrementFieldsIfNeeded() {
        if (!esEnabled || CollUtil.isEmpty(INCREMENT_FIELDS)) {
            return;
        }
        String scope = ":" + elasticSearchUtils.getIndexName(0L);
        String lock = BACKFILL_LOCK_KEY + scope;
        String versionKey = BACKFILL_VERSION_KEY + scope;
        try {
            if (!RedissonUtil.tryLock(lock)) {
                log.info("增量字段回填已由其他实例执行，跳过");
                return;
            }
        } catch (Exception e) {
            log.error("增量字段回填抢占分布式锁失败，跳过本次回填", e);
            return;
        }
        try {
            // 1. 检查旧版基础字段是否已经回填。
            String currentVersion = getIncrementFieldsVersion();
            Object doneVersion = RedisUtil.strGet(versionKey);
            String baseVersionKey = versionKey + ":base";
            Object baseVersion = RedisUtil.strGet(baseVersionKey);
            if (baseVersion == null) {
                baseVersion = RedisUtil.strGet(BACKFILL_VERSION_KEY);
            }
            String currentBaseVersion = Integer.toUnsignedString(BASE_INCREMENT_FIELDS.hashCode());
            boolean fillBaseFields = !currentBaseVersion.equals(String.valueOf(baseVersion));
            log.info("增量字段回填开始，字段版本={}，上次完成版本={}", currentVersion, doneVersion);
            long start = System.currentTimeMillis();
            // 2. 按组织推进增量，保留已完成的组织。
            if (backfillAllOrgCustomerEs(fillBaseFields)) {
                RedisUtil.strSet(baseVersionKey, currentBaseVersion);
                RedisUtil.strSet(versionKey, currentVersion);
                log.info("增量字段回填完成，字段版本={}，耗时={}ms", currentVersion, System.currentTimeMillis() - start);
            } else {
                log.error("增量字段回填存在失败组织，不记录完成版本，下次启动自动重试");
            }
        } catch (Exception e) {
            log.error("增量字段回填异常，不记录完成版本，下次启动自动重试", e);
        } finally {
            RedissonUtil.unlock(lock);
        }
    }

    /**
     * 组织分别提交回填结果，启动过程中按租户约束事实查询。
     */
    private boolean backfillAllOrgCustomerEs(boolean fillBaseFields) {
        Map<Long, Long> allOrganizationMap = sysOrganizationService.getAllOrganizationMap();
        if (CollUtil.isEmpty(allOrganizationMap)) {
            log.info("无可用组织，无需回填客户ES数据");
            return true;
        }
        int totalOrgs = allOrganizationMap.size();
        int index = 0;
        int failedOrgs = 0;
        for (Map.Entry<Long, Long> organization : allOrganizationMap.entrySet()) {
            Long orgId = organization.getKey();
            index++;
            try {
                long processed = syncOrgCustomerDocuments(orgId, organization.getValue(),
                        NumberConstants.FIVE_HUNDRED, fillBaseFields, false);
                log.info("客户ES回填组织完成 orgId={} ({}/{}) 本次客户数={}", orgId, index, totalOrgs, processed);
            } catch (Exception e) {
                failedOrgs++;
                log.error("客户ES回填组织失败 orgId={} ({}/{})", orgId, index, totalOrgs, e);
            }
        }
        log.info("客户ES回填结束，组织总数={}，失败组织数={}", totalOrgs, failedOrgs);
        return failedOrgs == 0;
    }

    /**
     * 手动续跑指定组织的待跟进索引回填。
     *
     * @param orgId 组织 ID
     * @param tenantId 租户 ID
     * @param batchSize 每批客户数
     * @return 本次处理的客户数
     */
    public long backfillFollowupEs(Long orgId, Long tenantId, int batchSize) {
        if (!esEnabled) {
            throw new IllegalStateException("ES 未启用");
        }
        return syncOrgCustomerDocuments(orgId, tenantId, batchSize, false, false);
    }

    /**
     * 启动和手动同步共用组织游标，按目标组织的租户身份查询事实。
     */
    private long syncOrgCustomerDocuments(Long orgId, Long tenantId, int batchSize, boolean fillBaseFields, boolean resync) {
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        try {
            HuakeSecurityContextHolder.setContext(SecurityUserInfo.build(tenantId, orgId, -1L));
            return followupEsProjectionService.backfill(orgId, batchSize,
                    this::getAndBuildCustomersList, fillBaseFields, resync);
        } finally {
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
        }
    }


    /**
     * 批量导入前优化索引设置
     *
     * @param indexName 索引名称
     */
    public void optimizeBeforeBulkImport(String indexName) {
        // 1. 关闭自动刷新并禁用副本
        Map<String, Object> settingMap = buildOptimizedSettings();
        // 2. 异步Translog配置
        settingMap.putAll(buildAsyncTranslogSettings());
        updateIndexSettings(indexName, settingMap);
    }

    /**
     * 数据导入后恢复默认设置
     *
     * @param indexName 索引名称
     */
    public void restoreAfterBulkImport(String indexName) {
        // 1. 恢复自动刷新和副本数
        Map<String, Object> settingMap = buildDefaultSettings();
        // 2. 恢复Translog默认策略
        settingMap.putAll(buildDefaultTranslogSettings());
        updateIndexSettings(indexName, settingMap);
    }

    /**
     * 通用索引设置更新方法
     *
     * @param indexName  索引名称
     * @param settingMap 索引设置
     */
    private void updateIndexSettings(String indexName, Map<String, Object> settingMap) {
        Settings settings = Settings.builder().loadFromMap(settingMap).build();
        UpdateSettingsRequest updateSettingsRequest = new UpdateSettingsRequest(settings, indexName);
        elasticsearchRestTemplate.execute(client -> {
            client.indices().putSettings(updateSettingsRequest, RequestOptions.DEFAULT);
            return true;
        });
    }


    /**
     * 设置自动刷新频率（默认 1s），副本数
     *
     * @return {@link Map }<{@link String }, {@link Object }>
     */
    private Map<String, Object> buildOptimizedSettings() {
        Map<String, Object> settings = new HashMap<>();
        settings.put("refresh_interval", "-1");
        return settings;
    }

    /**
     * 默认设置 自动刷新频率（默认 1s），副本数
     *
     * @return {@link Map }<{@link String }, {@link Object }>
     */
    private Map<String, Object> buildDefaultSettings() {
        Map<String, Object> settings = new HashMap<>();
        settings.put("refresh_interval", "1s");
        return settings;
    }


    /**
     * Translog异步设置
     *
     * @return {@link Map }<{@link String }, {@link Object }>
     */
    private Map<String, Object> buildAsyncTranslogSettings() {
        Map<String, Object> translog = new HashMap<>();
        translog.put("durability", "async");
        translog.put("sync_interval", "60s");
        return Collections.singletonMap("translog", translog);
    }

    /**
     * Translog默认设置
     *
     * @return {@link Map }<{@link String }, {@link Object }>
     */
    private Map<String, Object> buildDefaultTranslogSettings() {
        Map<String, Object> translog = new HashMap<>();
        translog.put("durability", "request");
        translog.put("sync_interval", "5s");
        return Collections.singletonMap("translog", translog);
    }

    /**
     * 让领取后已写入的客户文档立即可供查询。
     *
     * @param orgId 组织 ID
     */
    public void handlerRefreshIndex(Long orgId) {
        try {
            IndexCoordinates indexCoordinates = elasticSearchUtils.getIndexCoordinates(orgId);
            elasticsearchRestTemplate.indexOps(indexCoordinates).refresh();
            log.info("客户领取 ES索引刷新完成，orgId: {}", orgId);
        } catch (Exception e) {
            log.error("刷新索引失败! orgId: {}", orgId, e);
        }
    }
}
