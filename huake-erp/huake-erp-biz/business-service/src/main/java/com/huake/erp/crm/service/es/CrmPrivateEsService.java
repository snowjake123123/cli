package com.huake.erp.crm.service.es;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.enums.CustomerDateTypeEnum;
import com.huake.erp.crm.enums.CustomerFilterRangeTypeEnum;
import com.huake.erp.crm.util.DateEsConvertUtils;
import com.huake.erp.crm.util.ElasticSearchDateUtil;
import com.huake.erp.crm.util.ElasticSearchFunnelUtil;
import com.huake.erp.crm.util.ElasticSearchParamUtil;
import com.huake.erp.crm.util.ElasticSearchSortUtil;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.req.CustomerPeriodFilterVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import lombok.extern.slf4j.Slf4j;
import org.apache.lucene.search.join.ScoreMode;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.MatchNoneQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.script.Script;
import org.elasticsearch.search.sort.NestedSortBuilder;
import org.elasticsearch.search.sort.SortBuilder;
import org.elasticsearch.search.sort.SortBuilders;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.ElasticsearchRestTemplate;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.FetchSourceFilterBuilder;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.data.elasticsearch.core.query.ScriptField;
import org.springframework.data.elasticsearch.core.query.SourceFilter;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 私海es服务
 *
 * @author lwk
 * @date 2024/05/28
 */
@Slf4j
@Service
public class CrmPrivateEsService {

    @Resource
    private ElasticSearchUtils elasticSearchUtils;
    @Resource
    private ElasticsearchRestTemplate elasticsearchRestTemplate;
    @Resource
    private EsDataScopeService esDataScopeService;
    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;
    @Resource
    private CrmFollowupEsProjectionService followupEsProjectionService;

    /**
     * 待跟进查询在组织回填完成后使用 ES。旧客户端显式查实时释放日期时沿用 MySQL。
     *
     * @param request 已规范化的私海查询
     * @return 是否支持本次 ES 查询
     */
    public boolean supportsEsQuery(CrmCustomerBaseDynamicDataPageSelVo request) {
        if (!isFollowupSelection(request)) {
            return true;
        }
        boolean releaseFilter = CustomerDateTypeEnum.isRelease(request.getDateType())
                && request.getStartDate() != null && request.getEndDate() != null;
        boolean releaseSort = StrUtil.isNotBlank(request.getReleaseDataSort())
                && Boolean.TRUE.equals(request.getReleaseHighSea());
        return !releaseFilter && !releaseSort && followupEsProjectionService.isSearchReady(request.getOrgId());
    }

    /**
     * 私海列表es查询
     *
     * @param pageQueryParam 查询条件
     * @return {@link Page }<{@link CrmCustomerListVo }>
     */
    @SuppressWarnings("unchecked")
    public Page<CrmCustomerListVo> pageCustomerFromEs(CrmCustomerBaseDynamicDataPageSelVo pageQueryParam) {
        boolean liveFollowup = isLiveFollowup(pageQueryParam);
        boolean followupSelection = isFollowupSelection(pageQueryParam);
        NativeSearchQueryBuilder queryBuilder = buildEsPageSearchQuery(pageQueryParam, true);

        // 源字段过滤
        String[] fields = CrmEsConstant.PRIVATE_INCLUDE_FIELDS;
        if (followupSelection) {
            List<String> includes = new ArrayList<>(Arrays.asList(fields));
            includes.addAll(pageQueryParam.getType() == 1
                    ? List.of("chargeUsers.userId", "chargeUsers.createTime") : List.of("minChargeDate"));
            fields = includes.toArray(String[]::new);
        }
        SourceFilter sourceFilter = new FetchSourceFilterBuilder().withIncludes(fields).build();
        queryBuilder.withSourceFilter(sourceFilter);

        // 分页
        PageRequest pageRequest = PageRequest.of(pageQueryParam.getPageNum() - 1, pageQueryParam.getPageSize());
        queryBuilder.withPageable(pageRequest);

        // 构建查询条件
        NativeSearchQuery query = queryBuilder.withTrackTotalHits(Boolean.TRUE).build();

        log.debug("查询私海列表，查询参数：{}", query.getQuery());
        log.info("查询范围类型：{}, 日期类型：{}", pageQueryParam.getType(), pageQueryParam.getDateType());
        SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(query, CrmCustomerBaseEsVo.class, pageQueryParam.getOrgId());
        List<CrmCustomerListVo> list = searchHits.getSearchHits().stream().map(s -> {
            CrmCustomerListVo crmCustomerListVo = new CrmCustomerListVo();
            CrmCustomerBaseEsVo crmCustomerBaseEsVo = s.getContent();
            BeanUtils.copyProperties(crmCustomerBaseEsVo, crmCustomerListVo);
            Map extraField = crmCustomerBaseEsVo.getExtraField();
            if (CollUtil.isNotEmpty(extraField)) {
                crmCustomerListVo.setFollowedUpReason((String) extraField.getOrDefault("followedUpReason", ""));
                crmCustomerListVo.setReleaseDate(DateEsConvertUtils.toDate(extraField.get("releaseTimeStamp")));
                crmCustomerListVo.setMinChargeDate(DateEsConvertUtils.toDate(extraField.get("createTime")));
                crmCustomerListVo.setFollowedUpReasonI18n(DateEsConvertUtils.toI18nParam(extraField.get("followedUpReasonI18n")));
            }
            if (followupSelection) {
                crmCustomerListVo.setMinChargeDate(chargeDate(pageQueryParam, crmCustomerBaseEsVo));
            } else if (liveFollowup) {
                Long liveRelease = crmCustomerBaseEsVo.getLiveReleaseAt();
                crmCustomerListVo.setReleaseDate(liveRelease == null ? null : new Date(liveRelease));
            }
            return crmCustomerListVo;
        }).collect(Collectors.toList());
        Page<CrmCustomerListVo> result = new Page<>(pageQueryParam.getPageNum(),
                pageQueryParam.getPageSize(), searchHits.getTotalHits());
        result.setRecords(list);
        return result;
    }

    /**
     * 批量选择沿用当前列表的 ES 筛选，按批读取命中的客户 ID。
     *
     * @param request 已准备好组织参数、筛选及权限的列表请求
     * @return 命中的客户 ID
     */
    public List<Long> selectCustomerIds(CrmCustomerBaseDynamicDataPageSelVo request) {
        NativeSearchQuery query = buildEsPageSearchQuery(request)
                .withSourceFilter(new FetchSourceFilterBuilder().withIncludes("customerId").build())
                .withPageable(PageRequest.of(0, 500)).build();
        List<Long> ids = new ArrayList<>();
        try (var hits = elasticsearchRestTemplate.searchForStream(query, CrmCustomerBaseEsVo.class,
                elasticSearchUtils.getIndexCoordinates(request.getOrgId()))) {
            hits.forEachRemaining(hit -> ids.add(hit.getContent().getCustomerId()));
        }
        return ids;
    }

    /**
     * 排序调整
     *
     * @param pageQueryParam 查询条件
     */
    private List<SortBuilder<?>> buildEsPageSort(CrmCustomerBaseDynamicDataPageSelVo pageQueryParam,
                                                 CrmFollowupEsQuery followupQuery) {
        List<SortBuilder<?>> sort = new ArrayList<>();
        // 实时释放日期排序与数据库共用空值及并列项顺序。
        if (followupQuery != null && StrUtil.isNotBlank(pageQueryParam.getReleaseDataSort())
                && Boolean.TRUE.equals(pageQueryParam.getReleaseHighSea())) {
            sort.add(followupQuery.releaseSort("desc".equalsIgnoreCase(pageQueryParam.getReleaseDataSort())
                    ? SortOrder.DESC : SortOrder.ASC));
            sort.add(SortBuilders.fieldSort("contactTime").order(SortOrder.DESC));
            sort.add(SortBuilders.fieldSort("customerId").order(SortOrder.DESC));
            return sort;
        }
        if (!isLiveFollowup(pageQueryParam)) {
            buildCustomerTypeSort(pageQueryParam, sort);
            if (StrUtil.isNotBlank(pageQueryParam.getReleaseDataSort())) {
                return sort;
            }
        }
        // 构建团队/个人 分管时间排序
        buildCustomerChargeDateSort(pageQueryParam, sort);
        // 根据范围不同搜索不同的数据
        buildCustomerRange(pageQueryParam, sort);
        // 排序
        sort.addAll(ElasticSearchSortUtil.sort(pageQueryParam.getContactDataSort(), pageQueryParam.getCreateDateSort(), pageQueryParam.getUpdateDateSort()));
        return sort;
    }

    /**
     * 构建es分页查询条件
     *
     * @param pageQueryParam 查询条件
     * @return 查询构造器
     */
    public NativeSearchQueryBuilder buildEsPageSearchQuery(CrmCustomerBaseDynamicDataPageSelVo pageQueryParam) {
        return buildEsPageSearchQuery(pageQueryParam, false);
    }

    private NativeSearchQueryBuilder buildEsPageSearchQuery(CrmCustomerBaseDynamicDataPageSelVo pageQueryParam, boolean list) {
        // 高级搜索周期筛选兜底换算：列表与漏斗ES共用本入口（存在直连ES查询如pageEsCustomer，未经过service统一入口），换算幂等仅首次生效
        CustomerFilterRangeTypeEnum.resolvePeriod(pageQueryParam.getContactTimeFilter());
        CustomerFilterRangeTypeEnum.resolvePeriod(pageQueryParam.getScheduleDateFilter());
        CustomerFilterRangeTypeEnum.resolvePeriod(pageQueryParam.getGuidanceFilter());
        if (pageQueryParam.getType() == null) {
            pageQueryParam.setType(2);
        }
        boolean liveFollowup = isLiveFollowup(pageQueryParam);
        boolean followupSelection = isFollowupSelection(pageQueryParam);
        List<Long> visibleOwners = liveFollowup ? visibleOwners(pageQueryParam) : null;
        CrmFollowupEsQuery releaseQuery = liveFollowup && !followupSelection
                ? new CrmFollowupEsQuery(pageQueryParam, visibleOwners) : null;
        NativeSearchQueryBuilder nativeSearchQueryBuilder = new NativeSearchQueryBuilder();
        // 多条件构建
        BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery();
        // 分管人嵌套查询(过滤时嵌套文档分管人的字段需要放在这个下面，多个字段才会默认是与的关系)
        BoolQueryBuilder chargeBoolQueryBuilder = QueryBuilders.boolQuery();
        // 常规查询条件
        ElasticSearchParamUtil.buildGeneralQuery(pageQueryParam.getKeyword(), boolQueryBuilder, pageQueryParam.getLang());
        // 高级查询条件
        ElasticSearchParamUtil.buildAdvancedQuery(pageQueryParam.getAdvancedList(), boolQueryBuilder, pageQueryParam.getLang());
        // 邮箱模糊查询
        ElasticSearchParamUtil.buildMailQuery(pageQueryParam.getMailKeyword(), boolQueryBuilder);
        // 分管人权限过滤
        if (visibleOwners != null) {
            if (visibleOwners.isEmpty()) {
                boolQueryBuilder.filter(new MatchNoneQueryBuilder());
            } else {
                chargeBoolQueryBuilder.filter(QueryBuilders.termsQuery("chargeUsers.userId", visibleOwners));
            }
        } else if (!liveFollowup && !pageQueryParam.getIgnorePermission()) {
            esDataScopeService.handleDataScope(chargeBoolQueryBuilder, "", "chargeUsers.userId");
        }
        buildWhereQuery(pageQueryParam, boolQueryBuilder);
        // 按列表漏斗筛选过滤人员信息
        BoolQueryBuilder funnelChargeFilter = QueryBuilders.boolQuery();
        if (CollUtil.isNotEmpty(pageQueryParam.getChargeUserIds())) {
            funnelChargeFilter.filter(QueryBuilders.termsQuery("chargeUsers.userId", pageQueryParam.getChargeUserIds()));
        }
        // 是否监管客户
        if (Objects.nonNull(pageQueryParam.getHasSupervise())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("hasSupervise", pageQueryParam.getHasSupervise()));
        }
        // 是否红旗客户
        if (Objects.nonNull(pageQueryParam.getHasRed())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("hasRed", pageQueryParam.getHasRed()));
        }
        if (CollUtil.isNotEmpty(pageQueryParam.getCustomerIds())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("customerId", pageQueryParam.getCustomerIds()));
        }
        // 新客户查询范围
        if (Objects.nonNull(pageQueryParam.getNewCustomerDate())) {
            boolQueryBuilder.filter(QueryBuilders.rangeQuery("createTime")
                    .gte(DateUtil.format(pageQueryParam.getNewCustomerDate(), DatePattern.NORM_DATE_FORMAT))
                    .format(DatePattern.NORM_DATE_PATTERN));
        }
        if (followupSelection && (visibleOwners == null || !visibleOwners.isEmpty())) {
            boolQueryBuilder.filter(new CrmFollowupReasonEsQuery(pageQueryParam).filter(pageQueryParam, visibleOwners));
        } else if (releaseQuery != null) {
            releaseQuery.filter(boolQueryBuilder);
        }
        if (!liveFollowup && BooleanUtil.isTrue(pageQueryParam.getFollowedUp())) {
            chargeBoolQueryBuilder.filter(QueryBuilders.termQuery("chargeUsers.isFollowedUp", pageQueryParam.getFollowedUp()));
        }
        // 待跟进类型
        if (!liveFollowup && CollUtil.isNotEmpty(pageQueryParam.getFollowedUpTypeList())) {
            if (pageQueryParam.getType() == 1) {
                funnelChargeFilter.filter(QueryBuilders.termsQuery("chargeUsers.followedUpType", pageQueryParam.getFollowedUpTypeList()));
            } else {
                boolQueryBuilder.filter(QueryBuilders.termsQuery("teamFollowedUpType", pageQueryParam.getFollowedUpTypeList()));
            }
        }
        // 查询范围 1 我的 2 团队
        if (pageQueryParam.getType() == 1) {
            chargeBoolQueryBuilder.filter(QueryBuilders.termQuery("chargeUsers.userId", pageQueryParam.getCurrentUserId()));
        } else if (liveFollowup) {
            chargeBoolQueryBuilder.filter(QueryBuilders.existsQuery("chargeUsers.userId"));
        }
        if (list) {
            nativeSearchQueryBuilder.withSorts(buildEsPageSort(pageQueryParam, releaseQuery));
            if (releaseQuery != null) {
                nativeSearchQueryBuilder.withScriptField(releaseQuery.releaseField());
                nativeSearchQueryBuilder.withScriptField(chargeDateField(pageQueryParam));
            } else if (!followupSelection) {
                buildCustomerType(pageQueryParam, chargeBoolQueryBuilder, nativeSearchQueryBuilder);
            }
        }

        // 如果没有查询条件则不拼接，如果有再拼接,先拼接数据权限
        if (chargeBoolQueryBuilder.hasClauses()) {
            boolQueryBuilder.filter(QueryBuilders.nestedQuery("chargeUsers", chargeBoolQueryBuilder, ScoreMode.None));
        }
        if (funnelChargeFilter.hasClauses()) {
            boolQueryBuilder.filter(QueryBuilders.nestedQuery("chargeUsers", funnelChargeFilter, ScoreMode.None));
        }
        return nativeSearchQueryBuilder.withQuery(boolQueryBuilder);
    }

    private Date chargeDate(CrmCustomerBaseDynamicDataPageSelVo request, CrmCustomerBaseEsVo customer) {
        if (request.getType() != 1 || customer.getChargeUsers() == null) {
            return customer.getMinChargeDate();
        }
        return customer.getChargeUsers().stream()
                .filter(owner -> Objects.equals(owner.getUserId(), request.getCurrentUserId()))
                .map(CrmChargeUserEsVo::getCreateTime).filter(Objects::nonNull).min(Date::compareTo).orElse(null);
    }

    private boolean isFollowupSelection(CrmCustomerBaseDynamicDataPageSelVo request) {
        return isLiveFollowup(request) && CollUtil.isNotEmpty(request.getReasonTypes());
    }

    private ScriptField chargeDateField(CrmCustomerBaseDynamicDataPageSelVo request) {
        Script script = new Script(Script.DEFAULT_SCRIPT_TYPE, Script.DEFAULT_SCRIPT_LANG, """
                String earliest = null;
                if (params._source.chargeUsers != null) {
                    for (def owner : params._source.chargeUsers) {
                        if (params.personal && owner.userId != params.userId) { continue; }
                        if (owner.createTime != null && (earliest == null || owner.createTime.compareTo(earliest) < 0)) {
                            earliest = owner.createTime;
                        }
                    }
                }
                return ['createTime': earliest];
                """, Map.of("personal", request.getType() == 1, "userId", request.getCurrentUserId()));
        return new ScriptField("extraField", script);
    }

    private boolean isLiveFollowup(CrmCustomerBaseDynamicDataPageSelVo request) {
        return request.getParams().get("followupNow") != null;
    }

    /**
     * 与 MySQL 私海团队查询使用相同的菜单数据权限，空集合表示当前菜单无数据权限。
     */
    private List<Long> visibleOwners(CrmCustomerBaseDynamicDataPageSelVo request) {
        if (request.getType() == 1 || request.getIgnorePermission()) {
            return null;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user.getIsTenantAdmin() || user.isOrgGeneralManager()) {
            return null;
        }
        HttpServletRequest httpRequest = HuakeSecurityContextHolder.getRequestContext();
        if (httpRequest == null) {
            httpRequest = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        }
        List<Long> userIds = new ArrayList<>(roleDataPermissionService.getCurrentUserAuthScopeUser(
                user, httpRequest.getHeader(CommonConstants.MENU_KEY)));
        return userIds.contains(NumberConstants.LONG_ZERO) ? null : userIds;
    }

    /**
     * 构建客户范围查询条件
     *
     * @param pageQueryParam 查询参数
     * @param sort           排序方式
     */
    private void buildCustomerRange(CrmCustomerBaseDynamicDataPageSelVo pageQueryParam, List<SortBuilder<?>> sort) {
        if (Objects.equals(pageQueryParam.getRange(), NumberConstants.THREE) &&
                StrUtil.isEmpty(pageQueryParam.getCreateDateSort()) &&
                StrUtil.isEmpty(pageQueryParam.getUpdateDateSort()) &&
                StrUtil.isEmpty(pageQueryParam.getContactDataSort()) &&
                StrUtil.isEmpty(pageQueryParam.getReleaseDataSort()) &&
                StrUtil.isEmpty(pageQueryParam.getMinChargeDateSort())) {
            sort.add(SortBuilders.fieldSort("createTime").order(SortOrder.DESC));
        }
    }

    /**
     * 构建客户范围查询条件
     *
     * @param pageQueryParam           查询参数
     * @param nativeSearchQueryBuilder 查询条件
     * @param sort                     排序条件
     */
    public void buildCustomerType(CrmCustomerBaseDynamicDataPageSelVo pageQueryParam, BoolQueryBuilder chargeBoolQueryBuilder,
                                  NativeSearchQueryBuilder nativeSearchQueryBuilder) {
        // 查询范围 1 我的 2 团队
        if (Objects.isNull(pageQueryParam.getType())) {
            pageQueryParam.setType(2);
        }
        if (pageQueryParam.getType() == 1) {
            // 分管人
            chargeBoolQueryBuilder.filter(QueryBuilders.termQuery("chargeUsers.userId", pageQueryParam.getCurrentUserId()));
            // 释放时间
            Script script = new Script(Script.DEFAULT_SCRIPT_TYPE, Script.DEFAULT_SCRIPT_LANG,
                    """
                            Map results = new HashMap();
                            for (user in params._source.chargeUsers) {
                                if(user.userId == params.currentUserId) {
                                    results.put("followedUpReason", user.followedUpReason);
                                    results.put("followedUpReasonI18n", user.followedUpReasonI18n);
                                    results.put("releaseTimeStamp", user.releaseTimeStamp);
                                    results.put("createTime", user.createTime);
                                    return results;
                                }
                            }
                            """, Map.of("currentUserId", pageQueryParam.getCurrentUserId()));
            ScriptField scriptField = new ScriptField("extraField", script);
            nativeSearchQueryBuilder.withScriptField(scriptField);
        } else if (pageQueryParam.getType() == 2) {
            Script script = null;
            if (BooleanUtil.isTrue(pageQueryParam.getFollowedUp())) {
                script = new Script(Script.DEFAULT_SCRIPT_TYPE, Script.DEFAULT_SCRIPT_LANG,
                        """
                                Map results = new HashMap();
                                long maxReleaseDate = 0L;
                                String followedUpReason = "";
                                String followedUpReasonI18n = "";
                                for (user in params._source.chargeUsers) {
                                  if(user.isFollowedUp == false) {
                                    continue;
                                  }
                                  if(null == user.releaseTimeStamp) {
                                    followedUpReason = user.followedUpReason;
                                    followedUpReasonI18n = user.followedUpReasonI18n;
                                    break;
                                  }
                                  if (user.releaseTimeStamp > maxReleaseDate) {
                                      followedUpReason = user.followedUpReason;
                                      followedUpReasonI18n = user.followedUpReasonI18n;
                                      maxReleaseDate = user.releaseTimeStamp;
                                  }
                                }
                                String minCreateTimeStr = null;
                                for (user in params._source.chargeUsers) {
                                  if(user.createTime != null) {
                                       if(minCreateTimeStr == null || user.createTime.compareTo(minCreateTimeStr) < 0) {
                                         minCreateTimeStr = user.createTime;
                                       }
                                  }
                                }
                                results.put("releaseTimeStamp", maxReleaseDate);
                                results.put("followedUpReason", followedUpReason);
                                results.put("followedUpReasonI18n", followedUpReasonI18n);
                                results.put("createTime", minCreateTimeStr);
                                return results;
                                """, Map.of());
            } else {
                script = new Script(Script.DEFAULT_SCRIPT_TYPE, Script.DEFAULT_SCRIPT_LANG,
                        """
                                Map results = new HashMap();
                                long maxReleaseDate = 0L;
                                for (user in params._source.chargeUsers) {
                                   if(user.releaseTimeStamp != null && user.releaseTimeStamp > maxReleaseDate) {
                                     maxReleaseDate = user.releaseTimeStamp;
                                   }
                                }
                                
                                String minCreateTimeStr = null;
                                for (user in params._source.chargeUsers) {
                                  if(user.createTime != null) {
                                       if(minCreateTimeStr == null || user.createTime.compareTo(minCreateTimeStr) < 0) {
                                         minCreateTimeStr = user.createTime;
                                       }
                                  }
                                }
                                
                                results.put("releaseTimeStamp", maxReleaseDate);
                                results.put("createTime", minCreateTimeStr);
                                return results;
                                """, Map.of());
            }
            ScriptField scriptField = new ScriptField("extraField", script);
            nativeSearchQueryBuilder.withScriptField(scriptField);
        }
    }

    /**
     * 释放时间排序调整
     *
     * @param pageQueryParam 查询参数
     * @param sort           所有排序
     */
    public void buildCustomerTypeSort(CrmCustomerBaseDynamicDataPageSelVo pageQueryParam, List<SortBuilder<?>> sort) {
        if (StrUtil.isBlank(pageQueryParam.getReleaseDataSort())) {
            return;
        }
        // 查询范围 1 我的 2 团队
        if (Objects.isNull(pageQueryParam.getType())) {
            pageQueryParam.setType(2);
        }
        if (pageQueryParam.getType() == 1) {
            // 使用 nested 排序获取当前用户的分管时间
            NestedSortBuilder nestedSort = new NestedSortBuilder("chargeUsers")
                    .setFilter(QueryBuilders.termQuery("chargeUsers.userId", pageQueryParam.getCurrentUserId()));
            SortBuilder<?> fieldSort = SortBuilders.fieldSort("chargeUsers.releaseTimeStamp")
                    .order("desc".equalsIgnoreCase(pageQueryParam.getReleaseDataSort()) ? SortOrder.DESC : SortOrder.ASC)
                    .setNestedSort(nestedSort);
            sort.add(fieldSort);
        } else if (pageQueryParam.getType() == 2) {
            sort.add(SortBuilders.fieldSort("maxReleaseDate").order("desc".equalsIgnoreCase(pageQueryParam.getReleaseDataSort()) ? SortOrder.DESC : SortOrder.ASC));

        }
    }

    /**
     * 分管时间排序调整
     *
     * @param pageQueryParam 查询参数
     * @param sort           所有排序
     */
    public void buildCustomerChargeDateSort(CrmCustomerBaseDynamicDataPageSelVo pageQueryParam, List<SortBuilder<?>> sort) {
        if (StrUtil.isBlank(pageQueryParam.getMinChargeDateSort())) {
            return;
        }
        // 查询范围 1 我的 2 团队
        if (Objects.isNull(pageQueryParam.getType())) {
            pageQueryParam.setType(2);
        }
        if (pageQueryParam.getType() == 1) {
            // 使用 nested 排序获取当前用户的分管时间
            NestedSortBuilder nestedSort = new NestedSortBuilder("chargeUsers")
                    .setFilter(QueryBuilders.termQuery("chargeUsers.userId", pageQueryParam.getCurrentUserId()));
            SortBuilder<?> fieldSort = SortBuilders.fieldSort("chargeUsers.createTime")
                    .order("desc".equalsIgnoreCase(pageQueryParam.getMinChargeDateSort()) ? SortOrder.DESC : SortOrder.ASC)
                    .setNestedSort(nestedSort);
            sort.add(fieldSort);
        } else if (pageQueryParam.getType() == 2) {
            sort.add(SortBuilders.fieldSort("minChargeDate").order("desc".equalsIgnoreCase(pageQueryParam.getMinChargeDateSort()) ? SortOrder.DESC : SortOrder.ASC));
        }
    }

    private void buildWhereQuery(CrmCustomerBaseDynamicDataPageSelVo pageQueryParam, BoolQueryBuilder boolQueryBuilder) {
        // 组织id
        if (Objects.nonNull(pageQueryParam.getOrgId())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("orgId", pageQueryParam.getOrgId()));
        }
        // 客户状态
        if (Objects.nonNull(pageQueryParam.getCustomerStatus())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("customerStatus", pageQueryParam.getCustomerStatus()));
        }
        // 回收站类型
        if (Objects.nonNull(pageQueryParam.getRecycleType())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("recycleType", pageQueryParam.getRecycleType()));
        }
        // 交易状态
        if (CollUtil.isNotEmpty(pageQueryParam.getDealStatusList())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("dealStatus", pageQueryParam.getDealStatusList()));
        }
        // 客户身份
        if (Objects.nonNull(pageQueryParam.getCustomerIdentity())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("customerIdentity", pageQueryParam.getCustomerIdentity()));
        }
        // 重点客户
        if (StrUtil.isNotBlank(pageQueryParam.getTraceStatusName())) {
            pageQueryParam.getTraceStatusList().add(pageQueryParam.getTraceStatusName());
        }
        // 时间检索
        timeSearchCondition(boolQueryBuilder, pageQueryParam);
        // 高级搜索周期筛选（联系时间段+联系状态/日程日期/指导建议，起止时间已由入口统一换算）
        periodFilterCondition(boolQueryBuilder, pageQueryParam);
        // 客户等级
        if (CollUtil.isNotEmpty(pageQueryParam.getCustomerLevelList())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("customerLevel", pageQueryParam.getCustomerLevelList()));
        }
        // 跟进状态
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getTraceStatusList(), CrmCustomerBaseEsVo::getTraceStatusName);
        // 客户来源
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getCustomerSourceList(), CrmCustomerBaseEsVo::getCustomerSourceName);
        // 业务类型
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getBusinessTypeList(), CrmCustomerBaseEsVo::getBusinessTypeName);
        // 客户类型
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getCustomerTypeList(), CrmCustomerBaseEsVo::getCustomerTypeName);
        // 星级标签
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getStarLevelList(), CrmCustomerBaseEsVo::getStarLevelName);
        // 跟单员
        ElasticSearchFunnelUtil.collNullLongHandler(boolQueryBuilder, pageQueryParam.getFollowerIdList(), CrmCustomerBaseEsVo::getFollowerId);
        // 客户标签
        ElasticSearchFunnelUtil.collNullNestedStrHandler(boolQueryBuilder,
                pageQueryParam.getCustomerTagList(), CrmEsConstant.CUSTOMER_TAGS, CrmEsConstant.CUSTOMER_TAG_FIELD_NAME);
    }

    /**
     * 时间检索
     *
     * @param boolQueryBuilder 查询条件
     * @param pageQueryParam   查询参数
     */
    private void timeSearchCondition(BoolQueryBuilder boolQueryBuilder, CrmCustomerBaseDynamicDataPageSelVo pageQueryParam) {
        if (ObjectUtil.hasNull(pageQueryParam.getStartDate(), pageQueryParam.getEndDate(), pageQueryParam.getDateType())) {
            return;
        }

        if (CustomerDateTypeEnum.isCreate(pageQueryParam.getDateType())) {
            // 创建时间排序
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateGte("createTime", pageQueryParam.getStartDate()));
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateLt("createTime", pageQueryParam.getEndDate()));
        } else if (CustomerDateTypeEnum.isContact(pageQueryParam.getDateType())) {
            // 联系时间
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateGte("contactTime", pageQueryParam.getStartDate()));
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateLt("contactTime", pageQueryParam.getEndDate()));
        } else if (CustomerDateTypeEnum.isCharge(pageQueryParam.getDateType())) {
            // 分管时间
            ElasticSearchDateUtil.buildPrivateChargeTime(boolQueryBuilder, pageQueryParam);
        } else if (CustomerDateTypeEnum.isRelease(pageQueryParam.getDateType()) && !isLiveFollowup(pageQueryParam)) {
            // 释放时间
            ElasticSearchDateUtil.buildPrivateReleaseTime(boolQueryBuilder, pageQueryParam);
        }
    }

    /**
     * 高级搜索周期筛选（联系时间段+联系状态/日程日期/指导建议），起止时间已由入口统一换算为半开区间[start,end)
     *
     * @param boolQueryBuilder 查询条件
     * @param pageQueryParam   查询参数
     */
    private void periodFilterCondition(BoolQueryBuilder boolQueryBuilder, CrmCustomerBaseDynamicDataPageSelVo pageQueryParam) {
        // 联系时间：与公海/静默/监管列表及漏斗共用同一条件构建
        ElasticSearchParamUtil.contactPeriodFilter(boolQueryBuilder, pageQueryParam.getContactTimeFilter());
        // 日程日期：时间段内有日程安排（object展平字段，起止必须合在同一条rangeQuery里——拆成两条filter会各自命中数组中不同元素，导致范围外数据被查出）
        CustomerPeriodFilterVo scheduleDateFilter = pageQueryParam.getScheduleDateFilter();
        if (ElasticSearchParamUtil.hasResolvedPeriod(scheduleDateFilter)) {
            boolQueryBuilder.filter(QueryBuilders.rangeQuery("scheduleInfos.executeTime")
                    .gte(scheduleDateFilter.getStartDate())
                    .lt(scheduleDateFilter.getEndDate()));
        }
        // 指导建议：时间段内填写过已保存且内容非空的指导建议（object展平字段，range同上须单条合写）
        CustomerPeriodFilterVo guidanceFilter = pageQueryParam.getGuidanceFilter();
        if (ElasticSearchParamUtil.hasResolvedPeriod(guidanceFilter)) {
            boolQueryBuilder.filter(QueryBuilders.rangeQuery("guidanceSuggestions.createTime")
                    .gte(guidanceFilter.getStartDate())
                    .lt(guidanceFilter.getEndDate()));
        }
    }

}
