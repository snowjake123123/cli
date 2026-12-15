package com.huake.erp.crm.service.es;

import com.google.common.collect.Lists;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.model.base.constants.NumberConstants;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.Aggregations;
import org.elasticsearch.search.aggregations.bucket.nested.NestedAggregationBuilder;
import org.elasticsearch.search.aggregations.bucket.nested.ParsedNested;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.aggregations.bucket.terms.TermsAggregationBuilder;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.FetchSourceFilter;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * es 获取分管人服务
 *
 * @author heyangyang
 * @since 2024-06-04
 */
@Service
public class CrmChargeUserEsService {

    @Resource
    private ElasticSearchUtils elasticSearchUtils;

    /**
     * 分管人Id获取
     *
     * @param builder 查询条件
     * @return 分管人Id列表
     */
    public List<Long> chargeUsers(BoolQueryBuilder builder, Long orgId) {
        List<Long> result = Lists.newArrayList();
        // 分组
        NestedAggregationBuilder nested = AggregationBuilders.nested("chargeUsers.userId", "chargeUsers");
        TermsAggregationBuilder aggregation = AggregationBuilders.terms("chargeUserId").field("chargeUsers.userId");
        aggregation.size(NumberConstants.TEN_THOUSAND);
        nested.subAggregation(aggregation);

        NativeSearchQuery query = new NativeSearchQueryBuilder()
                .withSourceFilter(new FetchSourceFilter(new String[]{""}, null))
                .withQuery(builder)
                .withAggregations(nested)
                .withTrackTotalHits(Boolean.TRUE)
                .build();
        // 数据查询
        SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(query, CrmCustomerBaseEsVo.class, orgId);

        // 获取聚合结果
        Aggregations aggregations = (Aggregations) Objects.requireNonNull(searchHits.getAggregations()).aggregations();
        ParsedNested parsedNested = (ParsedNested) aggregations.asMap().get("chargeUsers.userId");
        Terms terms = parsedNested.getAggregations().get("chargeUserId");
        for (Terms.Bucket bucket : terms.getBuckets()) {
            // 解析切套聚合
            result.add(Long.valueOf(bucket.getKeyAsString()));
        }
        return result;
    }


    public List<Long> depts(BoolQueryBuilder builder, Long orgId) {
        List<Long> result = Lists.newArrayList();
        // 分组
        NestedAggregationBuilder nested = AggregationBuilders.nested("depts.deptId", "depts");
        TermsAggregationBuilder aggregation = AggregationBuilders.terms("deptId").field("depts.deptId");
        aggregation.size(NumberConstants.TEN_THOUSAND);
        nested.subAggregation(aggregation);

        NativeSearchQuery query = new NativeSearchQueryBuilder()
                .withSourceFilter(new FetchSourceFilter(new String[]{""}, null))
                .withQuery(builder)
                .withAggregations(nested)
                .withTrackTotalHits(Boolean.TRUE)
                .build();

        // 数据查询
        SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(query, CrmCustomerBaseEsVo.class, orgId);

        // 获取聚合结果
        Aggregations aggregations = (Aggregations) Objects.requireNonNull(searchHits.getAggregations()).aggregations();
        ParsedNested parsedNested = (ParsedNested) aggregations.asMap().get("depts.deptId");
        Terms terms = parsedNested.getAggregations().get("deptId");
        for (Terms.Bucket bucket : terms.getBuckets()) {
            // 解析切套聚合
            result.add(Long.valueOf(bucket.getKeyAsString()));
        }
        return result;
    }
}
