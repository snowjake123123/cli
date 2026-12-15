package com.huake.erp.crm.util;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import org.apache.commons.lang3.StringUtils;
import org.apache.lucene.search.join.ScoreMode;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 漏斗处理工具类
 *
 * @author heyangyang
 * @since 2025-10-28
 */

public class ElasticSearchFunnelUtil {

    /**
     * 集合为空时，处理字段为null
     *
     * @param boolQueryBuilder esbuilder
     * @param list             集合
     * @param fn               字段
     */
    public static <T, R> void collNullStrHandler(BoolQueryBuilder boolQueryBuilder, List<String> list, SFunction<T, ? extends R> fn) {
        if (CollUtil.isEmpty(list)) {
            return;
        }

        String fieldName = ColumnUtil.getFieldName(fn);
        BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery();
        queryBuilder.should(QueryBuilders.termsQuery(fieldName, list));
        if (list.contains(StringUtils.EMPTY)) {
            queryBuilder.should(QueryBuilders.boolQuery().mustNot(QueryBuilders.existsQuery(fieldName)));
        }
        boolQueryBuilder.filter(queryBuilder);
    }

    /**
     * 集合为空时，处理字段为null
     *
     * @param boolQueryBuilder es builder
     * @param list             集合
     * @param fn               要处理的字段
     */
    public static <T, R> void collNullLongHandler(BoolQueryBuilder boolQueryBuilder, List<Long> list, SFunction<T, ? extends R> fn) {
        if (CollUtil.isEmpty(list)) {
            return;
        }
        String fieldName = ColumnUtil.getFieldName(fn);
        BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery();
        queryBuilder.should(QueryBuilders.termsQuery(fieldName, list));
        if (list.contains(NullDefaultConstants.NULL_LONG)) {
            queryBuilder.should(QueryBuilders.boolQuery().mustNot(QueryBuilders.existsQuery(fieldName)));
        }
        boolQueryBuilder.filter(queryBuilder);
    }

    /**
     * 集合为空时，处理字段为null
     *
     * @param boolQueryBuilder es builder
     * @param list             集合
     * @param nestedPath       内嵌路径
     * @param fieldName        标签字段名称
     */
    public static void collNullNestedStrHandler(BoolQueryBuilder boolQueryBuilder, List<String> list,
                                                String nestedPath, String fieldName) {
        if (CollUtil.isEmpty(list)) {
            return;
        }
        BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery();
        // 如果列表中有非空元素，则添加嵌套查询
        List<String> nonEmptyList = list.stream().filter(s -> !StringUtils.EMPTY.equals(s)).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(nonEmptyList)) {
            queryBuilder.should(QueryBuilders.nestedQuery(nestedPath, QueryBuilders.termsQuery(fieldName, list), ScoreMode.None));
        }
        // 如果列表中包含空字符串，则查询不存在该字段的情况
        if (list.contains(StringUtils.EMPTY)) {
            queryBuilder.should(QueryBuilders.boolQuery().mustNot(QueryBuilders.nestedQuery(nestedPath, QueryBuilders.existsQuery(fieldName), ScoreMode.None)));
        }
        boolQueryBuilder.filter(queryBuilder);
    }

    /**
     * 集合为空时，处理字段为null
     *
     * @param boolQueryBuilder es builder
     * @param list             集合
     * @param nestedPath       内嵌路径
     * @param fieldName        标签字段名称
     */
    public static void collNullNestedLongHandler(BoolQueryBuilder boolQueryBuilder, List<Long> list,
                                                 String nestedPath, String fieldName) {
        if (CollUtil.isEmpty(list)) {
            return;
        }
        BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery();
        // 如果列表中有非空元素，则添加嵌套查询
        List<Long> nonEmptyList = list.stream().filter(s -> NullDefaultConstants.NULL_LONG.compareTo(s) != 0).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(nonEmptyList)) {
            queryBuilder.should(QueryBuilders.nestedQuery(nestedPath, QueryBuilders.termsQuery(fieldName, list), ScoreMode.None));
        }
        // 如果列表中包含空字符串，则查询不存在该字段的情况
        if (list.contains(NullDefaultConstants.NULL_LONG)) {
            queryBuilder.should(QueryBuilders.boolQuery().mustNot(QueryBuilders.nestedQuery(nestedPath, QueryBuilders.existsQuery(fieldName), ScoreMode.None)));
        }
        boolQueryBuilder.filter(queryBuilder);
    }
}
