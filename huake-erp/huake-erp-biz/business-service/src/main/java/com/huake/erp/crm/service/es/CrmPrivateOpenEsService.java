package com.huake.erp.crm.service.es;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.enums.CustomerDateTypeEnum;
import com.huake.erp.crm.util.DateEsConvertUtils;
import com.huake.erp.crm.util.ElasticSearchFunnelUtil;
import com.huake.erp.crm.util.ElasticSearchParamUtil;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.i18n.I18nParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import lombok.extern.slf4j.Slf4j;
import org.apache.lucene.search.join.ScoreMode;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.script.Script;
import org.elasticsearch.search.sort.ScriptSortBuilder;
import org.elasticsearch.search.sort.SortBuilder;
import org.elasticsearch.search.sort.SortBuilders;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.FetchSourceFilterBuilder;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.data.elasticsearch.core.query.SourceFilter;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 私海团队客户与可见公海客户合并 ES 查询服务。
 *
 * @author heyangyang
 * @since 2026-09-28
 */
@Slf4j
@Service
public class CrmPrivateOpenEsService {

    @Resource
    private ElasticSearchUtils elasticSearchUtils;
    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;

    /**
     * 按统一的客户索引分页查询两类客户。
     *
     * @param reqVo 查询条件
     * @return 客户分页数据
     */
    public Page<CrmCustomerListVo> pageCustomerFromEs(CrmCustomerBaseDynamicDataPageSelVo reqVo) {
        Set<Long> scopeUserIds = getScopeUserIds();
        BoolQueryBuilder query = buildQuery(reqVo, scopeUserIds);
        NativeSearchQueryBuilder builder = new NativeSearchQueryBuilder()
                .withQuery(query)
                .withTrackTotalHits(Boolean.TRUE);
        SourceFilter sourceFilter = new FetchSourceFilterBuilder()
                .withIncludes(CrmEsConstant.PRIVATE_OPEN_INCLUDE_FIELDS).build();
        builder.withSourceFilter(sourceFilter);
        builder.withSorts(buildSort(reqVo, scopeUserIds));
        builder.withPageable(PageRequest.of(reqVo.getPageNum() - NumberConstants.ONE, reqVo.getPageSize()));
        NativeSearchQuery searchQuery = builder.build();
        SearchHits<CrmCustomerBaseEsVo> hits = elasticSearchUtils.search(searchQuery,
                CrmCustomerBaseEsVo.class, reqVo.getOrgId());
        List<CrmCustomerListVo> records = hits.getSearchHits().stream().map(hit -> {
            CrmCustomerBaseEsVo content = hit.getContent();
            CrmCustomerListVo result = new CrmCustomerListVo();
            BeanUtils.copyProperties(content, result);
            if (Objects.equals(content.getCustomerStatus(), NumberConstants.ONE)) {
                result.setReleaseDate(content.getReleaseTime());
            } else {
                // 对齐 MySQL userAllSql：优先当前有效分管记录，再取最新释放记录。
                CrmChargeUserEsVo chargeUser = selectPrivateChargeUser(content.getChargeUsers(), reqVo, scopeUserIds);
                if (chargeUser != null) {
                    result.setReleaseDate(chargeUser.getReleaseDate());
                    if (Boolean.TRUE.equals(reqVo.getFollowedUp())) {
                        result.setFollowedUpReason(chargeUser.getFollowedUpReason());
                        I18nParam reasonI18n = DateEsConvertUtils.toI18nParam(chargeUser.getFollowedUpReasonI18n());
                        result.setFollowedUpReasonI18n(reasonI18n);
                    }
                }
            }
            return result;
        }).toList();
        Page<CrmCustomerListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize(), hits.getTotalHits());
        page.setRecords(records);
        return page;
    }

    /**
     * 构建私海与公海的权限和筛选条件。
     *
     * @param reqVo 查询条件
     * @param scopeUserIds 当前菜单下允许查看的分管人范围，空集合表示不限制
     * @return ES 查询条件
     */
    private BoolQueryBuilder buildQuery(CrmCustomerBaseDynamicDataPageSelVo reqVo, Set<Long> scopeUserIds) {
        BoolQueryBuilder query = QueryBuilders.boolQuery();
        ElasticSearchParamUtil.queryBaseOrg(query, reqVo.getOrgId(), reqVo.getTenantId());
        ElasticSearchParamUtil.buildGeneralQuery(reqVo.getKeyword(), query, reqVo.getLang());
        ElasticSearchParamUtil.buildAdvancedQuery(reqVo.getAdvancedList(), query, reqVo.getLang());
        ElasticSearchParamUtil.buildMailQuery(reqVo.getMailKeyword(), query);
        query.filter(QueryBuilders.termQuery("recycleType", NumberConstants.ZERO));
        if (CollUtil.isNotEmpty(reqVo.getCustomerIds())) {
            query.filter(QueryBuilders.termsQuery("customerId", reqVo.getCustomerIds()));
        }
        if (CollUtil.isNotEmpty(reqVo.getDealStatusList())) {
            query.filter(QueryBuilders.termsQuery("dealStatus", reqVo.getDealStatusList()));
        }
        if (CollUtil.isNotEmpty(reqVo.getCustomerLevelList())) {
            query.filter(QueryBuilders.termsQuery("customerLevel", reqVo.getCustomerLevelList()));
        }
        if (Objects.nonNull(reqVo.getCustomerIdentity())) {
            query.filter(QueryBuilders.termQuery("customerIdentity", reqVo.getCustomerIdentity()));
        }
        ElasticSearchFunnelUtil.collNullStrHandler(query, reqVo.getTraceStatusList(), CrmCustomerBaseEsVo::getTraceStatusName);
        ElasticSearchFunnelUtil.collNullStrHandler(query, reqVo.getCustomerSourceList(), CrmCustomerBaseEsVo::getCustomerSourceName);
        ElasticSearchFunnelUtil.collNullStrHandler(query, reqVo.getBusinessTypeList(), CrmCustomerBaseEsVo::getBusinessTypeName);
        ElasticSearchFunnelUtil.collNullStrHandler(query, reqVo.getCustomerTypeList(), CrmCustomerBaseEsVo::getCustomerTypeName);
        ElasticSearchFunnelUtil.collNullStrHandler(query, reqVo.getStarLevelList(), CrmCustomerBaseEsVo::getStarLevelName);
        ElasticSearchFunnelUtil.collNullNestedStrHandler(query, reqVo.getCustomerTagList(),
                CrmEsConstant.CUSTOMER_TAGS, CrmEsConstant.CUSTOMER_TAG_FIELD_NAME);
        if (Objects.nonNull(reqVo.getHasSupervise())) {
            query.filter(QueryBuilders.termQuery("hasSupervise", reqVo.getHasSupervise()));
        }
        if (Objects.nonNull(reqVo.getHasRed())) {
            query.filter(QueryBuilders.termQuery("hasRed", reqVo.getHasRed()));
        }
        buildTimeQuery(query, reqVo, scopeUserIds);

        BoolQueryBuilder privateQuery = QueryBuilders.boolQuery()
                .filter(QueryBuilders.termQuery("customerStatus", NumberConstants.ZERO))
                .filter(QueryBuilders.nestedQuery(CrmEsConstant.CUSTOMER_CHANGER_USER,
                        buildPrivateChargeUserScope(reqVo, scopeUserIds), ScoreMode.None));

        BoolQueryBuilder openQuery = QueryBuilders.boolQuery()
                .filter(QueryBuilders.termQuery("customerStatus", NumberConstants.ONE));
        if (CollUtil.isNotEmpty(reqVo.getOpenPoolAuthDeptIds())) {
            openQuery.filter(QueryBuilders.nestedQuery(CrmEsConstant.CUSTOMER_DEPT,
                    QueryBuilders.termsQuery(CrmEsConstant.CUSTOMER_DEPT_FIELD_NAME,
                            reqVo.getOpenPoolAuthDeptIds()), ScoreMode.None));
        }
        query.filter(QueryBuilders.boolQuery().should(privateQuery).should(openQuery)
                .minimumShouldMatch(NumberConstants.ONE));
        return query;
    }

    /**
     * 构建合并列表排序。释放时间在私海、公海使用不同索引字段，需要脚本按客户状态取值。
     *
     * @param reqVo 查询条件
     * @param scopeUserIds 当前菜单下允许查看的分管人范围，空集合表示不限制
     * @return ES 排序条件
     */
    private List<SortBuilder<?>> buildSort(CrmCustomerBaseDynamicDataPageSelVo reqVo, Set<Long> scopeUserIds) {
        List<SortBuilder<?>> sorts = new java.util.ArrayList<>();
        if (isSortOrder(reqVo.getCreateDateSort())) {
            sorts.add(SortBuilders.fieldSort("createTime").order(sortOrder(reqVo.getCreateDateSort())));
        } else if (isSortOrder(reqVo.getUpdateDateSort())) {
            sorts.add(SortBuilders.fieldSort("updateTime").order(sortOrder(reqVo.getUpdateDateSort())));
        } else if (isSortOrder(reqVo.getContactDataSort())) {
            sorts.add(SortBuilders.fieldSort("contactTime").order(sortOrder(reqVo.getContactDataSort())));
        } else if (isSortOrder(reqVo.getReleaseDataSort())) {
            boolean ascending = "asc".equals(reqVo.getReleaseDataSort());
            Script script = new Script(Script.DEFAULT_SCRIPT_TYPE, Script.DEFAULT_SCRIPT_LANG,
                    """
                            if (doc['customerStatus'].value == 1) {
                              return doc['releaseTime'].size() == 0 ? params.missingValue : doc['releaseTime'].value.toInstant().toEpochMilli();
                            }
                            // Follows the repository's existing source-backed script-sort convention.
                            if (params._source.chargeUsers == null) return params.missingValue;
                            boolean found = false;
                            long selectedReleaseTime = 0L;
                            for (def user : params._source.chargeUsers) {
                              if (user.deleteFlag != null && user.deleteFlag != 0) continue;
                              if (!params.scopeUserIds.isEmpty() &&
                                  (user.userId == null || !params.scopeUserIds.contains(user.userId))) continue;
                              if (!params.chargeUserIds.isEmpty() &&
                                  (user.userId == null || !params.chargeUserIds.contains(user.userId))) continue;
                              if (params.followedUp && user.isFollowedUp != true) continue;
                              if (!params.followedUpTypes.isEmpty() &&
                                  (user.followedUpType == null || !params.followedUpTypes.contains(user.followedUpType))) continue;
                              if (user.releaseTimeStamp == null) return params.missingValue;
                              long releaseTime = user.releaseTimeStamp * 1000L;
                              if (!found || releaseTime > selectedReleaseTime) {
                                selectedReleaseTime = releaseTime;
                                found = true;
                              }
                            }
                            return found ? selectedReleaseTime : params.missingValue;
                            """, Map.of("missingValue", ascending ? Long.MAX_VALUE : Long.MIN_VALUE,
                            "scopeUserIds", List.copyOf(scopeUserIds),
                            "chargeUserIds", CollUtil.isEmpty(reqVo.getChargeUserIds())
                                    ? List.of() : reqVo.getChargeUserIds(),
                            "followedUp", Boolean.TRUE.equals(reqVo.getFollowedUp()),
                            "followedUpTypes", CollUtil.isEmpty(reqVo.getFollowedUpTypeList())
                                    ? List.of() : reqVo.getFollowedUpTypeList()));
            ScriptSortBuilder scriptSort = new ScriptSortBuilder(script, ScriptSortBuilder.ScriptSortType.NUMBER)
                    .order(ascending ? SortOrder.ASC : SortOrder.DESC);
            sorts.add(scriptSort);
        } else if (isSortOrder(reqVo.getMinChargeDateSort())) {
            sorts.add(SortBuilders.fieldSort("minChargeDate")
                    .order(sortOrder(reqVo.getMinChargeDateSort())).missing("_last"));
        }
        sorts.add(SortBuilders.fieldSort("contactTime").order(SortOrder.DESC));
        sorts.add(SortBuilders.fieldSort("customerId").order(SortOrder.DESC));
        return sorts;
    }

    private boolean isSortOrder(String sortOrder) {
        return "asc".equals(sortOrder) || "desc".equals(sortOrder);
    }

    private SortOrder sortOrder(String sortOrder) {
        return "desc".equals(sortOrder) ? SortOrder.DESC : SortOrder.ASC;
    }

    /**
     * 选择与 MySQL 私海分管记录筛选一致的记录。
     *
     * @param chargeUsers ES 分管人集合
     * @param reqVo       查询条件
     * @param scopeUserIds 当前菜单下允许查看的分管人范围，空集合表示不限制
     * @return 选中的有效分管记录
     */
    private CrmChargeUserEsVo selectPrivateChargeUser(List<CrmChargeUserEsVo> chargeUsers,
                                                       CrmCustomerBaseDynamicDataPageSelVo reqVo,
                                                       Set<Long> scopeUserIds) {
        if (CollUtil.isEmpty(chargeUsers)) {
            return null;
        }
        return chargeUsers.stream()
                .filter(user -> CollUtil.isEmpty(scopeUserIds) || scopeUserIds.contains(user.getUserId()))
                .filter(user -> CollUtil.isEmpty(reqVo.getChargeUserIds())
                        || reqVo.getChargeUserIds().contains(user.getUserId()))
                .filter(user -> !Boolean.TRUE.equals(reqVo.getFollowedUp()) || Boolean.TRUE.equals(user.getIsFollowedUp()))
                .filter(user -> CollUtil.isEmpty(reqVo.getFollowedUpTypeList())
                        || reqVo.getFollowedUpTypeList().contains(user.getFollowedUpType()))
                .min(Comparator.comparing((CrmChargeUserEsVo user) -> Objects.nonNull(user.getReleaseDate()))
                        .thenComparing(CrmChargeUserEsVo::getReleaseDate,
                                Comparator.nullsLast(Comparator.reverseOrder())))
                .orElse(null);
    }

    /**
     * 构建私海分管记录级权限与筛选条件，确保多个分管人条件命中同一条嵌套记录。
     *
     * @param reqVo 查询条件
     * @param scopeUserIds 当前菜单下允许查看的分管人范围，空集合表示不限制
     * @return 分管人嵌套查询条件
     */
    private BoolQueryBuilder buildPrivateChargeUserScope(CrmCustomerBaseDynamicDataPageSelVo reqVo,
                                                          Set<Long> scopeUserIds) {
        BoolQueryBuilder chargeScope = QueryBuilders.boolQuery();
        if (CollUtil.isNotEmpty(scopeUserIds)) {
            chargeScope.filter(QueryBuilders.termsQuery(CrmEsConstant.CUSTOMER_CHANGER_USER_FIELD_NAME,
                    scopeUserIds));
        }
        if (CollUtil.isNotEmpty(reqVo.getChargeUserIds())) {
            chargeScope.filter(QueryBuilders.termsQuery(CrmEsConstant.CUSTOMER_CHANGER_USER_FIELD_NAME,
                    reqVo.getChargeUserIds()));
        }
        if (Boolean.TRUE.equals(reqVo.getFollowedUp())) {
            chargeScope.filter(QueryBuilders.termQuery("chargeUsers.isFollowedUp", Boolean.TRUE));
        }
        if (CollUtil.isNotEmpty(reqVo.getFollowedUpTypeList())) {
            chargeScope.filter(QueryBuilders.termsQuery("chargeUsers.followedUpType", reqVo.getFollowedUpTypeList()));
        }
        // 兼容尚未回灌 deleteFlag 的索引文档，新数据则排除已删除分管记录。
        chargeScope.filter(QueryBuilders.boolQuery()
                .should(QueryBuilders.termQuery("chargeUsers.deleteFlag", NumberConstants.ZERO))
                .should(QueryBuilders.boolQuery().mustNot(QueryBuilders.existsQuery("chargeUsers.deleteFlag")))
                .minimumShouldMatch(NumberConstants.ONE));
        return chargeScope;
    }

    /**
     * 处理创建、联系和释放时间筛选。
     *
     * @param query 查询条件
     * @param reqVo 查询参数
     */
    private void buildTimeQuery(BoolQueryBuilder query, CrmCustomerBaseDynamicDataPageSelVo reqVo,
                                Set<Long> scopeUserIds) {
        if (ObjectUtil.hasNull(reqVo.getStartDate(), reqVo.getEndDate(), reqVo.getDateType())) {
            return;
        }
        if (CustomerDateTypeEnum.isCreate(reqVo.getDateType())) {
            query.filter(ElasticSearchParamUtil.queryDateGte("createTime", reqVo.getStartDate()));
            query.filter(ElasticSearchParamUtil.queryDateLt("createTime", reqVo.getEndDate()));
        } else if (CustomerDateTypeEnum.isCharge(reqVo.getDateType())) {
            // 团队私海使用索引中的最早分管时间，公海没有该字段，因此自然不会命中。
            query.filter(ElasticSearchParamUtil.queryDateGte("minChargeDate", reqVo.getStartDate()));
            query.filter(ElasticSearchParamUtil.queryDateLt("minChargeDate", reqVo.getEndDate()));
        } else if (CustomerDateTypeEnum.isContact(reqVo.getDateType())) {
            query.filter(ElasticSearchParamUtil.queryDateGte("contactTime", reqVo.getStartDate()));
            query.filter(ElasticSearchParamUtil.queryDateLt("contactTime", reqVo.getEndDate()));
        } else if (CustomerDateTypeEnum.isRelease(reqVo.getDateType())) {
            // SQL 先按权限和待跟进条件筛分管记录，再选释放时间为空优先、否则释放时间最新的一条。
            // 等价于：区间内存在候选释放记录，且不存在空释放时间或 >= endDate 的更优候选记录。
            BoolQueryBuilder selectedPrivateReleaseQuery = QueryBuilders.boolQuery()
                    .filter(QueryBuilders.nestedQuery(CrmEsConstant.CUSTOMER_CHANGER_USER,
                            buildPrivateChargeUserScope(reqVo, scopeUserIds)
                                    .filter(ElasticSearchParamUtil.queryDateGte(
                                            "chargeUsers.releaseDate", reqVo.getStartDate())), ScoreMode.None))
                    .mustNot(QueryBuilders.nestedQuery(CrmEsConstant.CUSTOMER_CHANGER_USER,
                            buildPrivateChargeUserScope(reqVo, scopeUserIds)
                                    .mustNot(QueryBuilders.existsQuery("chargeUsers.releaseDate")), ScoreMode.None))
                    .mustNot(QueryBuilders.nestedQuery(CrmEsConstant.CUSTOMER_CHANGER_USER,
                            buildPrivateChargeUserScope(reqVo, scopeUserIds)
                                    .filter(QueryBuilders.rangeQuery("chargeUsers.releaseDate")
                                            .gte(reqVo.getEndDate())), ScoreMode.None));
            BoolQueryBuilder privateReleaseQuery = QueryBuilders.boolQuery()
                    .filter(QueryBuilders.termQuery("customerStatus", NumberConstants.ZERO))
                    .filter(selectedPrivateReleaseQuery);
            BoolQueryBuilder releaseQuery = QueryBuilders.boolQuery()
                    .should(privateReleaseQuery)
                    .should(QueryBuilders.boolQuery()
                            .filter(QueryBuilders.termQuery("customerStatus", NumberConstants.ONE))
                            .filter(ElasticSearchParamUtil.queryDateGte("releaseTime", reqVo.getStartDate()))
                            .filter(ElasticSearchParamUtil.queryDateLt("releaseTime", reqVo.getEndDate())))
                    .minimumShouldMatch(NumberConstants.ONE);
            query.filter(releaseQuery);
        }
    }

    /**
     * 获取当前菜单下的数据权限用户。空集合与 ES 数据权限切面保持一致，表示不限制分管人范围。
     */
    private Set<Long> getScopeUserIds() {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user == null || user.isOrgGeneralManager()) {
            return Collections.emptySet();
        }
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
        HttpServletRequest request = attributes.getRequest();
        Set<Long> scopeUserIds = roleDataPermissionService.getCurrentUserAuthScopeUser(
                user, request.getHeader(CommonConstants.MENU_KEY));
        if (CollUtil.isEmpty(scopeUserIds) || scopeUserIds.contains(NumberConstants.LONG_ZERO)) {
            return Collections.emptySet();
        }
        return scopeUserIds;
    }
}
