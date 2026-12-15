package com.huake.erp.crm.util;

import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import org.apache.lucene.search.join.ScoreMode;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;

import java.util.Objects;

/**
 * es时间查询工具类
 *
 * @author heyangyang
 * @since 2026-03-31
 */

public class ElasticSearchDateUtil {

    /**
     * 充电时间查询条件
     * <p>
     * chargeUsers 是 nested 类型。
     * <ul>
     * <li>我的（type=1）：必须是当前用户自己，且自己的 createTimeStamp 在范围内</li>
     * <li>团队（type=2）：取所有分管人中 createTimeStamp 的最小值，判断是否在范围内</li>
     * </ul>
     *
     * @param boolQueryBuilder 查询条件
     * @param pageQueryParam   查询参数
     */
    public static void buildPrivateChargeTime(BoolQueryBuilder boolQueryBuilder,
                                              CrmCustomerBaseDynamicDataPageSelVo pageQueryParam) {
        if (ObjectUtil.hasNull(pageQueryParam.getDateType(), pageQueryParam.getStartDate(),
                pageQueryParam.getEndDate())) {
            return;
        }
        if (Objects.isNull(pageQueryParam.getType())) {
            pageQueryParam.setType(2);
        }
        if (pageQueryParam.getType() == 1) {
            // 我的：nested query 匹配当前用户，且该用户的 createTimeStamp 在范围内
            BoolQueryBuilder nestedBool = QueryBuilders.boolQuery()
                    .filter(QueryBuilders.termQuery("chargeUsers.userId", pageQueryParam.getCurrentUserId()))
                    .filter(QueryBuilders.rangeQuery("chargeUsers.createTime")
                            .gte(pageQueryParam.getStartDate())
                            .lt(pageQueryParam.getEndDate()));
            boolQueryBuilder.filter(QueryBuilders.nestedQuery("chargeUsers", nestedBool, ScoreMode.None));
        } else {
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateGte("minChargeDate", pageQueryParam.getStartDate()));
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateLt("minChargeDate", pageQueryParam.getEndDate()));
        }
    }

    /**
     * 释放时间查询条件
     * <p>
     * chargeUsers 是 nested 类型。
     * <ul>
     * <li>我的（type=1）：必须是当前用户自己，且自己的 releaseTimeStamp 在范围内</li>
     * <li>团队（type=2）：取所有分管人中 releaseTimeStamp 最大值，判断是否在范围内</li>
     * </ul>
     *
     * @param boolQueryBuilder 查询条件
     * @param pageQueryParam   查询参数
     */
    public static void buildPrivateReleaseTime(BoolQueryBuilder boolQueryBuilder,
                                               CrmCustomerBaseDynamicDataPageSelVo pageQueryParam) {
        if (ObjectUtil.hasNull(pageQueryParam.getDateType(), pageQueryParam.getStartDate(),
                pageQueryParam.getEndDate())) {
            return;
        }
        if (Objects.isNull(pageQueryParam.getType())) {
            pageQueryParam.setType(2);
        }
        if (pageQueryParam.getType() == 1) {
            // 我的：nested query 匹配当前用户，且该用户的 releaseTimeStamp 在范围内
            BoolQueryBuilder nestedBool = QueryBuilders.boolQuery()
                    .filter(QueryBuilders.termQuery("chargeUsers.userId", pageQueryParam.getCurrentUserId()))
                    .filter(QueryBuilders.rangeQuery("chargeUsers.releaseDate")
                            .gte(pageQueryParam.getStartDate())
                            .lt(pageQueryParam.getEndDate()));
            boolQueryBuilder.filter(QueryBuilders.nestedQuery("chargeUsers", nestedBool, ScoreMode.None));
        } else {
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateGte("maxReleaseDate", pageQueryParam.getStartDate()));
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateLt("maxReleaseDate", pageQueryParam.getEndDate()));
        }

    }
}
