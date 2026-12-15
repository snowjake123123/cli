package com.huake.erp.crm.service.es;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.util.ElasticSearchParamUtil;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.req.EdmInnerAdvancedConditionVo;
import com.huake.erp.crm.vo.req.EdmInnerCustomerAdvancePageVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.model.base.constants.NumberConstants;
import lombok.extern.slf4j.Slf4j;
import org.apache.lucene.search.join.ScoreMode;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.NestedQueryBuilder;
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

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 内部客群es服务 (私海全部+公海+静默客户)
 *
 * @author lwk
 * @date 2024/07/25
 */
@Slf4j
@Service
public class CrmInnerCustomerEsService {

    @Resource
    private ElasticSearchUtils elasticSearchUtils;
    @Resource
    private EsDataScopeService esDataScopeService;

    /**
     * 私海列表es查询
     *
     * @param pageQueryParam 查询条件
     * @return {@link Page }<{@link CrmCustomerListVo }>
     */
    public Page<CrmCustomerListVo> pageCustomerFromEs(EdmInnerCustomerAdvancePageVo pageQueryParam) {
        NativeSearchQuery query = buildEsPageSearchQuery(pageQueryParam);
        SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(query, CrmCustomerBaseEsVo.class, pageQueryParam.getOrgId());
        List<CrmCustomerListVo> list = searchHits.getSearchHits().stream().map(s -> {
            CrmCustomerListVo crmCustomerListVo = new CrmCustomerListVo();
            BeanUtils.copyProperties(s.getContent(), crmCustomerListVo);
            return crmCustomerListVo;
        }).collect(Collectors.toList());
        Page<CrmCustomerListVo> result = new Page<>(pageQueryParam.getPageNum(),
                pageQueryParam.getPageSize(), searchHits.getTotalHits());
        result.setRecords(list);
        return result;
    }

    /**
     * 构建es分页查询条件
     *
     * @param pageQueryParam
     * @return {@link NativeSearchQuery }
     */
    public NativeSearchQuery buildEsPageSearchQuery(EdmInnerCustomerAdvancePageVo pageQueryParam) {
        NativeSearchQueryBuilder nativeSearchQueryBuilder = new NativeSearchQueryBuilder();
        // 分页
        PageRequest pageRequest = PageRequest.of(pageQueryParam.getPageNum() - 1, pageQueryParam.getPageSize());
        // 多条件构建
        BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery();
        // 常规查询条件
        ElasticSearchParamUtil.buildMailQuery(pageQueryParam.getKeyword(), boolQueryBuilder);
        // 高级查询条件
        buildInnerAdvancedQuery(pageQueryParam.getAdvancedList(), boolQueryBuilder);
        // 交易状态
        if (CollUtil.isNotEmpty(pageQueryParam.getDealStatusList())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("dealStatus", pageQueryParam.getDealStatusList()));
        }
        // 组织id
        if (Objects.nonNull(pageQueryParam.getOrgId())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("orgId", pageQueryParam.getOrgId()));
        }
        // 构建私海+or+公海+or+静默客户的各自的查询条件
        buildCustomerStatusQuery(boolQueryBuilder, pageQueryParam);
        // 回收站类型
        boolQueryBuilder.filter(QueryBuilders.termQuery("recycleType", NumberConstants.ZERO));
        // 设置源字段过滤
        List<SortBuilder<?>> sortBuilders = new ArrayList<>();
        SourceFilter sourceFilter = new FetchSourceFilterBuilder().withIncludes(CrmEsConstant.INNER_CUSTOMER_INCLUDE_FIELDS).build();
        buildInnerSort(pageQueryParam.getInnerCustomerIds(), sortBuilders);
        sortBuilders.add(SortBuilders.fieldSort("createTime").order(SortOrder.DESC));
        return nativeSearchQueryBuilder
                .withSourceFilter(sourceFilter)
                .withQuery(boolQueryBuilder)
                .withPageable(pageRequest)
                .withSorts(sortBuilders)
                .withTrackTotalHits(Boolean.TRUE)
                .build();
    }

    /**
     * 构建内部客群存在时排在最后，脚本排序
     *
     * @param customerIds  客群id
     * @param sortBuilders sortBuilders
     */
    private void buildInnerSort(List<Long> customerIds, List<SortBuilder<?>> sortBuilders) {
        if (CollUtil.isNotEmpty(customerIds)) {
            Script orderScript = new Script(Script.DEFAULT_SCRIPT_TYPE, Script.DEFAULT_SCRIPT_LANG,
                    """
                             if (params.customerIds.contains(params._source.customerId)) {
                                return 2;
                             } else {
                                return 1;
                             }
                            """, Map.of("customerIds", customerIds));

            ScriptSortBuilder scriptSortBuilder = new ScriptSortBuilder(orderScript, ScriptSortBuilder.ScriptSortType.NUMBER);
            sortBuilders.add(scriptSortBuilder);
        }
    }


    /**
     * 构建内部客群高级查询条件
     *
     * @param advancedList     高级查询条件
     * @param boolQueryBuilder builder
     */
    public void buildInnerAdvancedQuery(List<EdmInnerAdvancedConditionVo> advancedList, BoolQueryBuilder boolQueryBuilder) {
        if (CollUtil.isNotEmpty(advancedList)) {
            for (EdmInnerAdvancedConditionVo edmInnerCustomerAdvancePageVo : advancedList) {
                String key = edmInnerCustomerAdvancePageVo.getKey();
                // 条件：0-包含，1-不包含，2-介于，3-小于，4-大于，5-小于等于，6-大于等于
                Integer condition = edmInnerCustomerAdvancePageVo.getCondition();
                List<Object> value = edmInnerCustomerAdvancePageVo.getValue();
                switch (key) {
                    case "customerCode" ->
                            boolQueryBuilder.must(ElasticSearchParamUtil.queryLike("customerCode", value.get(0).toString()));
                    case "dealStatus" -> boolQueryBuilder.must(QueryBuilders.termsQuery("dealStatus", value));
                    case "banCustomer" -> boolQueryBuilder.mustNot(QueryBuilders.termsQuery("customerId", value));
                    case "traceStatus", "customerSource", "customerLevel", "customerTypeName", "businessTypeName", "createName",
                            "chargeUser", "regionName", "countryName", "cityName", "focusProduct", "mainIndustrys" -> {
                        // 包含
                        if (0 == condition) {
                            buildAdvancedContainQuery(key, value, boolQueryBuilder);
                        } else if (1 == condition) {
                            buildAdvancedNotContainQuery(key, value, boolQueryBuilder);
                        }
                    }
                    case "contactTime" ->
                            ElasticSearchParamUtil.buildAdvanceTimeQuery(key, condition, value, boolQueryBuilder);
                    case "hasEmail" -> {
                        if (1 == (Integer) value.get(0)) {
                            boolQueryBuilder.must(QueryBuilders.nestedQuery("contacts",
                                    QueryBuilders.boolQuery()
                                            .should(QueryBuilders.existsQuery("contacts.commonMail"))
                                            .should(QueryBuilders.existsQuery("contacts.alternativeMail")), ScoreMode.None));
                        } else {
                            boolQueryBuilder.mustNot(QueryBuilders.nestedQuery("contacts",
                                    QueryBuilders.boolQuery()
                                            .should(QueryBuilders.existsQuery("contacts.commonMail"))
                                            .should(QueryBuilders.existsQuery("contacts.alternativeMail")), ScoreMode.None));
                        }
                    }
                    default -> log.error("高级搜索字段异常，字段：contactTime，条件：{}，值：{}", condition, value);
                }
            }

        }
    }

    /**
     * 构建私海+or+公海+or+静默客户的各自的查询条件
     *
     * @param boolQueryBuilder 查询条件
     */
    public void buildCustomerStatusQuery(BoolQueryBuilder boolQueryBuilder, EdmInnerCustomerAdvancePageVo pageQueryParam) {
        BoolQueryBuilder typeQueryBuilder = QueryBuilders.boolQuery();
        // 私海客户
        BoolQueryBuilder privateBoolQueryBuilder = buildPrivateQuery();
        // 公海客户
        BoolQueryBuilder openBoolQueryBuilder = buildOpenQuery(pageQueryParam.getDeptIds());
        typeQueryBuilder.should(privateBoolQueryBuilder).should(openBoolQueryBuilder);
        // 静默客户
        if (pageQueryParam.getAdvancedChargeUser() == null) {
            BoolQueryBuilder poolBoolQueryBuilder = buildPoolQuery();
            typeQueryBuilder.should(poolBoolQueryBuilder);
        }
        boolQueryBuilder.filter(typeQueryBuilder);
    }

    /**
     * 私海客户
     *
     * @return {@link BoolQueryBuilder }
     */
    public BoolQueryBuilder buildPrivateQuery() {
        BoolQueryBuilder privateBoolQueryBuilder = QueryBuilders.boolQuery();
        privateBoolQueryBuilder.filter(QueryBuilders.termQuery("customerStatus", NumberConstants.ZERO));
        // 分管人嵌套查询
        BoolQueryBuilder chargeBboolQueryBuilder = QueryBuilders.boolQuery();
        esDataScopeService.handleDataScope(chargeBboolQueryBuilder, "", "chargeUsers.userId");
        if (chargeBboolQueryBuilder.hasClauses()) {
            NestedQueryBuilder chargeUsersNestedQueryBuilder = QueryBuilders.nestedQuery("chargeUsers", chargeBboolQueryBuilder, ScoreMode.None);
            privateBoolQueryBuilder.filter(chargeUsersNestedQueryBuilder);
        }
        return privateBoolQueryBuilder;
    }

    /**
     * 公海客户
     *
     * @param deptIds 部门id
     * @return {@link BoolQueryBuilder }
     */
    public BoolQueryBuilder buildOpenQuery(List<Long> deptIds) {
        BoolQueryBuilder openBoolQueryBuilder = QueryBuilders.boolQuery();
        openBoolQueryBuilder.filter(QueryBuilders.termQuery("customerStatus", NumberConstants.ONE));
        // 部门嵌套查询
        if (CollUtil.isNotEmpty(deptIds)) {
            openBoolQueryBuilder.filter(QueryBuilders.nestedQuery("depts",
                    QueryBuilders.termsQuery("depts.deptId", deptIds), ScoreMode.None));
        }
        return openBoolQueryBuilder;
    }

    /**
     * 静默客户
     *
     * @return {@link BoolQueryBuilder }
     */
    public BoolQueryBuilder buildPoolQuery() {
        BoolQueryBuilder poolBoolQueryBuilder = QueryBuilders.boolQuery();
        poolBoolQueryBuilder.filter(QueryBuilders.termQuery("customerStatus", NumberConstants.TWO));
        return poolBoolQueryBuilder;
    }

    /**
     * 构建高级搜索-包含条件的查询
     *
     * @param key              字段标识
     * @param value            值
     * @param boolQueryBuilder builder
     */
    public static void buildAdvancedContainQuery(String key, List<Object> value, BoolQueryBuilder boolQueryBuilder) {
        switch (key) {
            case "traceStatus" -> boolQueryBuilder.must(QueryBuilders.termsQuery("traceStatus", value));
            case "customerSource" -> boolQueryBuilder.must(QueryBuilders.termsQuery("customerSourceName", value));
            case "customerLevel" -> boolQueryBuilder.must(QueryBuilders.termsQuery("customerLevel", value));
            case "customerTypeName" -> boolQueryBuilder.must(QueryBuilders.termsQuery("customerType", value));
            case "businessTypeName" -> boolQueryBuilder.must(QueryBuilders.termsQuery("businessTypeName", value));
            case "chargeUser" -> boolQueryBuilder.must(QueryBuilders.nestedQuery("chargeUsers",
                    QueryBuilders.termsQuery("chargeUsers.userId", value), ScoreMode.None));
            case "regionName" -> boolQueryBuilder.must(QueryBuilders.termsQuery("regionName", value));
            case "countryName" -> boolQueryBuilder.must(QueryBuilders.termsQuery("countryName", value));
            case "cityName" -> boolQueryBuilder.must(
                    QueryBuilders.boolQuery().should(ElasticSearchParamUtil.queryLike("cityName", value.get(0).toString()))
                            .should(ElasticSearchParamUtil.queryLike("provinceName", value.get(0).toString()))
                            .should(ElasticSearchParamUtil.queryLike("businessAddress", value.get(0).toString())));
            case "createName" ->
                    boolQueryBuilder.must(ElasticSearchParamUtil.queryLike("createName", value.get(0).toString()));
            case "focusProduct" -> boolQueryBuilder.must(
                    QueryBuilders.boolQuery().should(ElasticSearchParamUtil.queryLike("focusProduct", value.get(0).toString()))
                            .should(ElasticSearchParamUtil.queryLike("companyProfile", value.get(0).toString()))
                            .should(ElasticSearchParamUtil.queryLike("businessScope", value.get(0).toString())));
            case "mainIndustrys" -> boolQueryBuilder.must(QueryBuilders.boolQuery().should(
                            QueryBuilders.nestedQuery("mainIndustrys", QueryBuilders.termsQuery("mainIndustrys.name", value), ScoreMode.None)
                    ).should(ElasticSearchParamUtil.queryLike("companyProfile", value.get(0).toString()))
                    .should(ElasticSearchParamUtil.queryLike("businessScope", value.get(0).toString())));
            default -> log.info("搜索范围有误");
        }
    }

    /**
     * 构建高级搜索-不包含条件的查询
     * // 字段：0-客户编码，1-成交状态，2-跟进状态，3-客户来源，4-客户等级，5-客户类型，6-业务类型，7-分管人，
     * // 8-地理区域，9-国家，10-城市，11-创建人，12-关注产品，13-关注行业，14-联系时间
     *
     * @param key              字段标识
     * @param value            值
     * @param boolQueryBuilder builder
     */
    public static void buildAdvancedNotContainQuery(String key, List<Object> value, BoolQueryBuilder boolQueryBuilder) {
        switch (key) {
            case "traceStatus" -> boolQueryBuilder.mustNot(QueryBuilders.termsQuery("traceStatus", value));
            case "customerSource" -> boolQueryBuilder.mustNot(QueryBuilders.termsQuery("customerSourceName", value));
            case "customerLevel" -> boolQueryBuilder.mustNot(QueryBuilders.termsQuery("customerLevel", value));
            case "customerTypeName" -> boolQueryBuilder.mustNot(QueryBuilders.termsQuery("customerType", value));
            case "businessTypeName" -> boolQueryBuilder.mustNot(QueryBuilders.termsQuery("businessTypeName", value));
            case "chargeUser" -> boolQueryBuilder.mustNot(QueryBuilders.nestedQuery("chargeUsers",
                    QueryBuilders.termsQuery("chargeUsers.userId", value), ScoreMode.None));
            case "regionName" -> boolQueryBuilder.mustNot(QueryBuilders.termsQuery("regionName", value));
            case "countryName" -> boolQueryBuilder.mustNot(QueryBuilders.termsQuery("countryName", value));
            case "cityName" -> boolQueryBuilder.mustNot(
                    QueryBuilders.boolQuery().should(ElasticSearchParamUtil.queryLike("cityName", value.get(0).toString()))
                            .should(ElasticSearchParamUtil.queryLike("provinceName", value.get(0).toString()))
                            .should(ElasticSearchParamUtil.queryLike("businessAddress", value.get(0).toString())));
            case "createName" ->
                    boolQueryBuilder.mustNot(ElasticSearchParamUtil.queryLike("createName", value.get(0).toString()));
            case "focusProduct" -> boolQueryBuilder.mustNot(
                    QueryBuilders.boolQuery().should(ElasticSearchParamUtil.queryLike("focusProduct", value.get(0).toString()))
                            .should(ElasticSearchParamUtil.queryLike("companyProfile", value.get(0).toString()))
                            .should(ElasticSearchParamUtil.queryLike("businessScope", value.get(0).toString())));
            case "mainIndustrys" -> boolQueryBuilder.mustNot(QueryBuilders.boolQuery().should(
                            QueryBuilders.nestedQuery("mainIndustrys", QueryBuilders.termsQuery("mainIndustrys.name", value), ScoreMode.None)
                    ).should(ElasticSearchParamUtil.queryLike("companyProfile", value.get(0).toString()))
                    .should(ElasticSearchParamUtil.queryLike("businessScope", value.get(0).toString())));
            default -> log.info("搜索范围有误");
        }
    }
}
