package com.huake.erp.ad.service.es;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.huake.erp.ad.vo.resp.AdCountMonthVo;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.Aggregations;
import org.elasticsearch.search.aggregations.bucket.filter.ParsedFilter;
import org.elasticsearch.search.aggregations.bucket.histogram.DateHistogramAggregationBuilder;
import org.elasticsearch.search.aggregations.bucket.histogram.DateHistogramInterval;
import org.elasticsearch.search.aggregations.bucket.histogram.Histogram;
import org.elasticsearch.search.aggregations.bucket.histogram.ParsedDateHistogram;
import org.elasticsearch.search.aggregations.bucket.nested.NestedAggregationBuilder;
import org.elasticsearch.search.aggregations.bucket.nested.ParsedNested;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.FetchSourceFilter;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 广告消费台账-新增客户数/新增联系人数 ES 统计服务。
 * <p>
 * 线上客户数据量达千万级，月度实时统计走数据库 count 会较慢；当开启 ES
 * （{@code huake.elasticsearch.enabled=true}）时，改为基于客户 ES 索引
 * （crm_customer，按组织分索引）做 date_histogram 聚合统计，按月返回计数。
 * 口径与数据库 SQL 保持一致：常规/公海/静默客户（customer_status in (0,1,2)、recycle_type=0）、
 * 来源为指定渠道（customer_source_name 兼容 渠道名/-/--复合串），创建时间在指定年份内。
 * 新增联系人数基于客户 ES 文档的嵌套字段 contacts（Nested），对其 createTime 做嵌套聚合。
 *
 * @author 苗朝府
 * @since 2026-08-12
 */
@Slf4j
@Service
public class AdConsumptionEsService {

    /** 按月聚合名称 */
    private static final String MONTH_AGG = "monthAgg";
    /** 联系人嵌套聚合名称 */
    private static final String CONTACT_NESTED_AGG = "contactNested";
    /** 联系人年份过滤聚合名称 */
    private static final String YEAR_FILTER_AGG = "yearFilter";

    @Resource
    private ElasticSearchUtils elasticSearchUtils;

    /**
     * ES 按月统计新增客户数（口径见类注释，与 countCustomersByMonth 一致）
     *
     * @param channelName 渠道名称
     * @param sourceWay   来源方式（可为空）
     * @param statYear    统计年份
     * @param orgId       组织id（ES 索引按组织隔离）
     * @return 各月（1-12）客户计数
     */
    public List<AdCountMonthVo> countCustomersByMonth(String channelName, String sourceWay, Integer statYear, Long orgId) {
        BoolQueryBuilder bool = QueryBuilders.boolQuery();
        bool.filter(QueryBuilders.termQuery("recycleType", 0));
        // 用 Arrays.asList 消除 termsQuery(int...) 与 termsQuery(Object...) 的歧义
        bool.filter(QueryBuilders.termsQuery("customerStatus", Arrays.asList(0, 1, 2)));
        bool.filter(QueryBuilders.termsQuery("customerSourceName", buildSourceNames(channelName, sourceWay)));
        // range 查询用 yyyy-MM-dd 格式 + .format() 声明，与项目 ES range 查询写法一致
        String[] range = yearRange(statYear);
        bool.filter(QueryBuilders.rangeQuery("createTime")
                .gte(range[0]).lt(range[1])
                .format(DatePattern.NORM_DATE_PATTERN));
        // date_histogram 按月聚合，用 dateHistogramInterval 兼容 ES 6.x/7.x
        DateHistogramAggregationBuilder agg = AggregationBuilders.dateHistogram(MONTH_AGG)
                .field("createTime")
                .dateHistogramInterval(new DateHistogramInterval("1M"))
                .format("MM");
        NativeSearchQuery query = new NativeSearchQueryBuilder()
                .withSourceFilter(new FetchSourceFilter(new String[]{""}, null))
                .withQuery(bool)
                .withAggregations(agg)
                .withTrackTotalHits(Boolean.TRUE)
                .build();
        SearchHits<CrmCustomerBaseEsVo> hits = elasticSearchUtils.search(query, CrmCustomerBaseEsVo.class, orgId);
        return parseMonthHistogram(hits);
    }

    /**
     * ES 按月统计新增联系人数。
     * <p>基于客户 ES 文档的嵌套字段 contacts（Nested），先按客户条件过滤，
     * 再对 contacts.createTime 做 年份过滤 + date_histogram 嵌套聚合，按月返回联系人计数。</p>
     *
     * @param channelName 渠道名称
     * @param sourceWay   来源方式（可为空）
     * @param statYear    统计年份
     * @param orgId       组织id（ES 索引按组织隔离）
     * @return 各月（1-12）联系人计数
     */
    public List<AdCountMonthVo> countContactsByMonth(String channelName, String sourceWay, Integer statYear, Long orgId) {
        BoolQueryBuilder bool = QueryBuilders.boolQuery();
        bool.filter(QueryBuilders.termQuery("recycleType", 0));
        bool.filter(QueryBuilders.termsQuery("customerStatus", Arrays.asList(0, 1, 2)));
        bool.filter(QueryBuilders.termsQuery("customerSourceName", buildSourceNames(channelName, sourceWay)));
        String[] range = yearRange(statYear);
        // 嵌套聚合：先 nested contacts，再 filter 年份范围 + 联系人自身来源，最后 date_histogram 按月
        NestedAggregationBuilder nested = AggregationBuilders.nested(CONTACT_NESTED_AGG, "contacts")
                .subAggregation(AggregationBuilders.filter(YEAR_FILTER_AGG,
                                QueryBuilders.boolQuery()
                                        // 联系人创建时间在指定年份内
                                        .filter(QueryBuilders.rangeQuery("contacts.createTime")
                                                .gte(range[0]).lt(range[1])
                                                .format(DatePattern.NORM_DATE_PATTERN))
                                        // 按联系人自身来源过滤（与客户来源口径一致），来源为空或非当前渠道的联系人剔除，避免把客户归并统计
                                        .filter(QueryBuilders.termsQuery("contacts.customerSourceName",
                                                buildSourceNames(channelName, sourceWay))))
                        .subAggregation(AggregationBuilders.dateHistogram(MONTH_AGG)
                                .field("contacts.createTime")
                                .dateHistogramInterval(new DateHistogramInterval("1M"))
                                .format("MM")));
        NativeSearchQuery query = new NativeSearchQueryBuilder()
                .withSourceFilter(new FetchSourceFilter(new String[]{""}, null))
                .withQuery(bool)
                .withAggregations(nested)
                .withTrackTotalHits(Boolean.TRUE)
                .build();
        SearchHits<CrmCustomerBaseEsVo> hits = elasticSearchUtils.search(query, CrmCustomerBaseEsVo.class, orgId);
        return parseNestedMonthHistogram(hits);
    }

    /**
     * 解析顶层 date_histogram 聚合结果（客户数统计）
     */
    private List<AdCountMonthVo> parseMonthHistogram(SearchHits<CrmCustomerBaseEsVo> hits) {
        List<AdCountMonthVo> result = new ArrayList<>();
        if (hits == null || hits.getAggregations() == null) {
            return result;
        }
        // Spring Data ES 4.x: AggregationsContainer -> org.elasticsearch Aggregations
        Aggregations aggs = (Aggregations) Objects.requireNonNull(hits.getAggregations()).aggregations();
        ParsedDateHistogram dh = (ParsedDateHistogram) aggs.asMap().get(MONTH_AGG);
        if (dh == null) {
            return result;
        }
        for (Histogram.Bucket bucket : dh.getBuckets()) {
            long cnt = bucket.getDocCount();
            if (cnt <= 0) {
                continue;
            }
            result.add(buildMonthVo(bucket));
        }
        return result;
    }

    /**
     * 解析嵌套 date_histogram 聚合结果（联系人数统计）
     */
    private List<AdCountMonthVo> parseNestedMonthHistogram(SearchHits<CrmCustomerBaseEsVo> hits) {
        List<AdCountMonthVo> result = new ArrayList<>();
        if (hits == null || hits.getAggregations() == null) {
            return result;
        }
        Aggregations aggs = (Aggregations) Objects.requireNonNull(hits.getAggregations()).aggregations();
        ParsedNested nested = (ParsedNested) aggs.asMap().get(CONTACT_NESTED_AGG);
        if (nested == null) {
            return result;
        }
        ParsedFilter yearFilter = nested.getAggregations().get(YEAR_FILTER_AGG);
        if (yearFilter == null) {
            return result;
        }
        ParsedDateHistogram dh = yearFilter.getAggregations().get(MONTH_AGG);
        if (dh == null) {
            return result;
        }
        for (Histogram.Bucket bucket : dh.getBuckets()) {
            long cnt = bucket.getDocCount();
            if (cnt <= 0) {
                continue;
            }
            result.add(buildMonthVo(bucket));
        }
        return result;
    }

    /**
     * 构建月度计数 VO（月份取 date_histogram 的 keyAsString，格式为 MM 两位数字）
     */
    private AdCountMonthVo buildMonthVo(Histogram.Bucket bucket) {
        AdCountMonthVo vo = new AdCountMonthVo();
        vo.setStatMonth(Integer.parseInt(bucket.getKeyAsString()));
        vo.setCnt((int) bucket.getDocCount());
        return vo;
    }

    /**
     * 构建来源名匹配列表（兼容 渠道名 / 渠道名-来源方式 / 渠道名--来源方式）
     */
    private List<String> buildSourceNames(String channelName, String sourceWay) {
        List<String> names = new ArrayList<>();
        names.add(channelName);
        if (StrUtil.isNotBlank(sourceWay)) {
            names.add(channelName + "-" + sourceWay);
            names.add(channelName + "--" + sourceWay);
        }
        return names;
    }

    /**
     * 计算指定年份的起止时间范围：[0]=当年1月1日, [1]=次年1月1日（yyyy-MM-dd 格式，与 ES range .format() 配合）
     */
    private String[] yearRange(Integer statYear) {
        Date startDate = DateUtil.parse(statYear + "-01-01");
        Date endDate = DateUtil.offsetMonth(startDate, 12);
        return new String[]{DateUtil.format(startDate, DatePattern.NORM_DATE_FORMAT),
                DateUtil.format(endDate, DatePattern.NORM_DATE_FORMAT)};
    }
}
