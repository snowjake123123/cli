package com.huake.erp.crm.service.es;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.vo.PageVO;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.lucene.search.join.ScoreMode;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.aggregations.AbstractAggregationBuilder;
import org.elasticsearch.search.aggregations.Aggregation;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.Aggregations;
import org.elasticsearch.search.aggregations.BucketOrder;
import org.elasticsearch.search.aggregations.bucket.nested.ParsedNested;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.aggregations.bucket.terms.TermsAggregationBuilder;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.FetchSourceFilter;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 私海es服务
 *
 * @author lwk
 * @date 2024/05/28
 */
@Service
public class CrmCommonEsService {

    @Resource
    private ElasticSearchUtils elasticSearchUtils;

    /**
     * 公共聚合查询
     *
     * @param pageVO          查询条件
     * @param aggregationName 聚合字段名称
     * @return 分页结果
     */
    public List<String> baseFunnel(NativeSearchQueryBuilder queryBuilder, PageVO pageVO, String aggregationName, Boolean fuzzyMatch) {
        // 定义普通字段聚合的构建策略
        Function<String, AbstractAggregationBuilder> strategy = name -> {
            TermsAggregationBuilder termsAgg = AggregationBuilders
                    .terms(name)
                    .field(aggregationName) // 注意：这里 field 可能也应是 .keyword
                    .size(NumberConstants.TEN_THOUSAND)
                    .subAggregation(AggregationBuilders.max("createTime").field("createTime"))
                    .order(BucketOrder.aggregation("createTime", false));
            return termsAgg;
        };
        // 执行并返回分页结果
        List<String> result = executeAggregation(queryBuilder, pageVO, aggregationName, strategy);

        // 按照创建时间降序
        NativeSearchQuery missingQuery = new NativeSearchQueryBuilder()
                .withQuery(QueryBuilders.boolQuery()
                        .must(queryBuilder.build().getQuery())
                        .mustNot(QueryBuilders.existsQuery(aggregationName))
                )
                .withPageable(PageRequest.of(0, 1))
                .build();

        long missingCount = elasticSearchUtils.search(missingQuery, CrmCustomerBaseEsVo.class, pageVO.getOrgId()).getTotalHits();
        if (missingCount > 0 && !result.contains(StringUtils.EMPTY)) {
            result.add(0, StringUtils.EMPTY); // 插入空桶
        }
        return getFilterAndSortData(pageVO, fuzzyMatch, result);
    }

    /**
     * 嵌套聚合查询
     *
     * @param pageVO          查询条件
     * @param aggregationName 聚合字段名称
     * @param fieldName       嵌套字段名称
     * @param nestedPath      嵌套字段路径
     * @param fuzzyMatch
     * @return 分页结果
     */
    public List<String> baseNestedFunnel(NativeSearchQueryBuilder queryBuilder, PageVO pageVO, String aggregationName, String fieldName, String nestedPath, Boolean fuzzyMatch) {
        // 定义 nested 聚合的构建策略
        Function<String, AbstractAggregationBuilder> strategy = name -> {

            // Step 1: reverse_nested 回到主文档，获取 createTime
            AbstractAggregationBuilder reverseNestedAgg = AggregationBuilders.reverseNested("to_root")
                    .subAggregation(AggregationBuilders.max("mainDocCreateTime").field("createTime"));

            TermsAggregationBuilder termsAgg = AggregationBuilders
                    .terms(name) // 给一个唯一的子聚合名
                    .field(fieldName)
                    .size(NumberConstants.TEN_THOUSAND)
                    .subAggregation(reverseNestedAgg)
                    .order(BucketOrder.compound(
                            BucketOrder.aggregation("to_root>mainDocCreateTime", false),
                            BucketOrder.key(false)
                    ));
            return AggregationBuilders
                    .nested(name, nestedPath)
                    .subAggregation(termsAgg);
        };

        List<String> result = executeAggregation(queryBuilder, pageVO, aggregationName, strategy);

        // Step 2: 检查 nestedPath 不存在的文档数量
        NativeSearchQuery missingQuery = new NativeSearchQueryBuilder()
                .withQuery(QueryBuilders.boolQuery()
                        .must(queryBuilder.build().getQuery())
                        .mustNot(QueryBuilders.nestedQuery(nestedPath, QueryBuilders.existsQuery(fieldName), ScoreMode.None))
                )
                .withPageable(PageRequest.of(0, 1))
                .build();

        long missingCount = elasticSearchUtils.search(missingQuery, CrmCustomerBaseEsVo.class, pageVO.getOrgId()).getTotalHits();
        if (missingCount > 0 && !result.contains(StringUtils.EMPTY)) {
            result.add(0, StringUtils.EMPTY); // 插入空桶
        }
        return getFilterAndSortData(pageVO, fuzzyMatch, result);
    }

    /**
     * 从 Aggregations 中提取 Terms（处理 nested 包装情况）
     */
    private Terms extractTerms(Aggregations aggregations, String aggregationName) {
        // 尝试直接获取（普通字段）
        Aggregation aggregation = aggregations.get(aggregationName);
        if (aggregation != null) {
            if (aggregation instanceof Terms) {
                return (Terms) aggregation;
            } else if (aggregation instanceof ParsedNested) {
                // 如果是 Nested 类型，从其子聚合中获取 Terms
                ParsedNested parsedNested = (ParsedNested) aggregation;
                Aggregation subAggregation = parsedNested.getAggregations().get(aggregationName);
                if (subAggregation instanceof Terms) {
                    return (Terms) subAggregation;
                }
            }
            throw new IllegalArgumentException("Aggregation '" + aggregationName + "' is not of type Terms, but: " +
                    aggregation.getClass().getSimpleName());
        }

        throw new IllegalArgumentException("Aggregation not found: " + aggregationName);
    }

    /**
     * 通用聚合查询模板
     *
     * @param queryBuilder     已构建的基础查询（含权限、筛选等）
     * @param pageVO           分页与查询条件
     * @param aggregationName  聚合名称
     * @param buildAggregation 构建 Aggregation 的策略函数
     * @return 解析后的字符串列表（null 值在最前）
     */
    private List<String> executeAggregation(
            NativeSearchQueryBuilder queryBuilder,
            PageVO pageVO,
            String aggregationName,
            Function<String, AbstractAggregationBuilder> buildAggregation) {

        // 1. 构建聚合
        AbstractAggregationBuilder aggregation = buildAggregation.apply(aggregationName);


        // 2. 组装查询
        NativeSearchQuery query = queryBuilder
                .withSourceFilter(new FetchSourceFilter(new String[] {StringUtils.EMPTY}, null))
                .withAggregations(aggregation)
                .withTrackTotalHits(Boolean.TRUE)
                .build();

        // 3. 执行查询
        SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(
                query, CrmCustomerBaseEsVo.class, pageVO.getOrgId());

        // 4. 解析聚合结果（提取 Terms）
//        Aggregations aggregations = Objects.requireNonNull(searchHits.getAggregations()).aggregations();
        Aggregations aggregations = (Aggregations) Objects.requireNonNull(searchHits.getAggregations()).aggregations();
        Terms terms = extractTerms(aggregations, aggregationName);

        // 5. 转换为 List<String>，null 放最前
        List<String> result = new ArrayList<>();
        for (Terms.Bucket bucket : terms.getBuckets()) {
            String key = bucket.getKeyAsString();
            if (StringUtils.EMPTY.equals(key)) {
                result.add(0, key);
            } else {
                result.add(key);
            }
        }

        // 注意：聚合结果默认按键名排序，而非按文档排序
        // 如果需要按文档相关性排序，需要使用不同的聚合方式或在应用层处理

        return result;
    }

    /**
     * 排序处理
     *
     * @param result 结果
     * @param pageVO 排序条件
     */
    private void sort(List<String> result, PageVO pageVO) {
        List<String> strings = pageVO.getFunnelSorts();
        if (CollUtil.isEmpty(strings)) {
            return;
        }

        List<String> sortsCopy = new ArrayList<>(strings);
        List<String> reverse = CollUtil.reverse(sortsCopy);
        for (String sortStr : reverse) {
            if (result.contains(sortStr)) {
                result.remove(sortStr);
                result.add(0, sortStr);
            }
        }
    }

    /**
     * 获取过滤和排序后的数据
     *
     * @param pageVO     查询条件
     * @param fuzzyMatch 模糊匹配
     * @param result     数据
     * @return 过滤和排序后的数据
     */
    private List<String> getFilterAndSortData(PageVO pageVO, Boolean fuzzyMatch, List<String> result) {
        result = result.stream().distinct().collect(Collectors.toList());
        if (StringUtils.isNotBlank(pageVO.getFunnelKeyword()) && BooleanUtils.isTrue(fuzzyMatch)) {
            result = result.stream().filter(item -> item.contains(pageVO.getFunnelKeyword())).collect(Collectors.toList());
        }
        // 排序处理
        sort(result, pageVO);
        // 执行并返回原始列表
        return result;
    }
}
