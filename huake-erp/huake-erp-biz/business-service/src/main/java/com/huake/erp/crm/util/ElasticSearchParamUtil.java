package com.huake.erp.crm.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.huake.erp.crm.enums.CustomerContactStatusEnum;
import com.huake.erp.crm.vo.req.CrmPageAdvancedConditionVo;
import com.huake.erp.crm.vo.req.CustomerPeriodFilterVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.user.enums.LangEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.lucene.search.join.ScoreMode;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.NestedQueryBuilder;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.index.query.TermsQueryBuilder;

import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * es参数设置
 *
 * @author heyangyang
 * @since 2024-05-27
 */
@Slf4j
public class ElasticSearchParamUtil {

    /**
     * 模糊匹配
     */
    private static final String ASTERISK = "*";

    /**
     * es查询参数设置 使用使用hanlp分词器
     * 不能满足业务场景搜索出来的数据 不匹配  如搜索 西安网络科技邮箱公司  会把所有带公司的都检索出来
     *
     * @param name  查询名称
     * @param value 查询值
     * @return 查询条件
     */
    public static QueryBuilder queryAnalyzer(String name, String value) {
        return QueryBuilders.matchPhraseQuery(name, value.toLowerCase(Locale.ROOT)).slop(NumberConstants.THREE);
    }

    /**
     * es 查询参数设置 模糊搜索
     *
     * @param name  查询名称
     * @param value 查询值
     * @return 查询条件
     */
    public static QueryBuilder queryAnalyzerWildcard(String name, String value) {
        return QueryBuilders.wildcardQuery(name + ".keyword", "*" + value.toLowerCase(Locale.ROOT) + "*");
    }

    /**
     * es 查询参数设置 使用模糊搜索
     *
     * @param name  查询名称
     * @param value 查询值
     * @return 查询条件
     */
    public static QueryBuilder queryLike(String name, String value) {
        return QueryBuilders.wildcardQuery(name, "*" + value.toLowerCase(Locale.ROOT) + "*");
    }

    /**
     * es查询参数设置 日期处理
     *
     * @param name      查询名称
     * @param startDate 开始时间
     * @return 查询条件
     */
    public static QueryBuilder queryDateGte(String name, Date startDate) {
        return QueryBuilders.rangeQuery(name).gte(startDate);
    }

    /**
     * es查询参数设置 日期处理
     *
     * @param name    查询名称
     * @param endDate 结束时间
     * @return 查询条件
     */
    public static QueryBuilder queryDateLt(String name, Date endDate) {
        return QueryBuilders.rangeQuery(name).lt(endDate);
    }

    /**
     * 周期筛选是否携带已换算完成的起止时间（rangeType未经 resolvePeriod 换算时不生效）
     *
     * @param filter 周期筛选条件
     * @return boolean true/false
     */
    public static boolean hasResolvedPeriod(CustomerPeriodFilterVo filter) {
        return Objects.nonNull(filter) && Objects.nonNull(filter.getStartDate()) && Objects.nonNull(filter.getEndDate());
    }

    /**
     * 高级搜索联系时间双段筛选（时间范围+联系状态），私海/公海/静默/监管列表及漏斗共用；
     * 全部（默认）不加条件；已联系=时间段内有过联系；未联系=时间段内无联系记录（含contactTime缺失的文档）
     *
     * @param boolQueryBuilder   查询条件
     * @param contactTimeFilter  联系时间筛选（起止需已经 CustomerFilterRangeTypeEnum.resolvePeriod 换算）
     */
    public static void contactPeriodFilter(BoolQueryBuilder boolQueryBuilder, CustomerPeriodFilterVo contactTimeFilter) {
        if (!hasResolvedPeriod(contactTimeFilter)) {
            return;
        }
        BoolQueryBuilder contactRange = QueryBuilders.boolQuery()
                .filter(queryDateGte("contactTime", contactTimeFilter.getStartDate()))
                .filter(queryDateLt("contactTime", contactTimeFilter.getEndDate()));
        if (CustomerContactStatusEnum.isUncontacted(contactTimeFilter.getContactStatus())) {
            boolQueryBuilder.mustNot(contactRange);
        } else if (CustomerContactStatusEnum.isContacted(contactTimeFilter.getContactStatus())) {
            boolQueryBuilder.filter(contactRange);
        }
    }

    /**
     * es查询参数设置 组织 + 租户
     *
     * @param builder 查询条件
     * @return 查询条件
     */
    public static void queryBaseOrg(BoolQueryBuilder builder, Long orgId, Long tenantId) {
        if (ObjectUtil.hasNull(builder, orgId, tenantId)) {
            return;
        }
        builder.filter(QueryBuilders.termQuery("orgId", orgId))
                .filter(QueryBuilders.termQuery("tenantId", tenantId));
    }

    /**
     * 构建常规查询的条件
     *
     * @param keyword 关键字
     * @return {@link QueryBuilder }
     */
    public static void buildGeneralQuery(String keyword, BoolQueryBuilder boolQueryBuilder, String lang) {
        // 常规模糊查询(客户编码、客户名称、客户简称、联系人、国家、电话、邮箱、whatsapp、trademanager、微信、关注产品、关注行业)
        if (StrUtil.isNotBlank(keyword)) {
            BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery();
            if (LangEnum.localLanguage(lang)) {
                queryBuilder.should(queryLike("countryName", keyword));
            } else {
                queryBuilder.should(queryLike("countryNameEn", keyword));
            }
            BoolQueryBuilder should = queryBuilder.should(queryLike("customerCode", keyword))
                    .should(queryAnalyzer("customerName", keyword))
                    .should(queryAnalyzerWildcard("customerName", keyword))
                    .should(queryAnalyzer("customerShortName", keyword))
                    .should(queryAnalyzerWildcard("customerShortName", keyword))
                    .should(queryLike("focusProduct", keyword))
                    .should(QueryBuilders.nestedQuery("mainIndustrys",
                            queryLike("mainIndustrys.name", keyword), ScoreMode.None));
            // 处理contacts.contactTypeFiledValues的查询
            buildContactsQuery(keyword, should);
            // 至少一个条件匹配
            should.minimumShouldMatch(1);
            boolQueryBuilder.filter(should);
        }
    }

    /**
     * 构建邮箱模糊查询的条件
     *
     * @param keyword 关键字
     * @return {@link QueryBuilder }
     */
    public static void buildMailQuery(String keyword, BoolQueryBuilder boolQueryBuilder) {
        // 常规模糊查询(客户编码、客户名称、客户简称、联系人、联系人邮箱、分管人、国家、邮箱后缀)
        if (StrUtil.isNotBlank(keyword)) {
            BoolQueryBuilder should = QueryBuilders.boolQuery()
                    .should(queryLike("customerCode", keyword))
                    .should(queryAnalyzer("customerName", keyword))
                    .should(queryAnalyzerWildcard("customerName", keyword))
                    .should(queryAnalyzer("customerShortName", keyword))
                    .should(queryAnalyzerWildcard("customerShortName", keyword))
                    .should(queryLike("countryName", keyword))
                    .should(QueryBuilders.nestedQuery("chargeUsers",
                            queryLike("chargeUsers.userName", keyword), ScoreMode.None))
                    .should(QueryBuilders.nestedQuery("contacts",
                            QueryBuilders.boolQuery()
                                    .should(queryAnalyzer("contacts.contactName", keyword))
                                    .should(queryAnalyzerWildcard("contacts.contactName", keyword))
                                    .should(queryLike("contacts.commonMail", keyword))
                                    .should(queryLike("contacts.alternativeMail", keyword)),
                            ScoreMode.None
                    ));
            // 至少一个条件匹配
            should.minimumShouldMatch(1);
            boolQueryBuilder.filter(should);
        }
    }

    /**
     * 构建高级查询条件
     *
     * @param advancedList     高级查询条件
     * @param boolQueryBuilder builder
     */
    public static void buildAdvancedQuery(List<CrmPageAdvancedConditionVo> advancedList, BoolQueryBuilder boolQueryBuilder, String lang) {
        if (CollUtil.isNotEmpty(advancedList)) {
            CrmAdvancedConditionUtil.normalizeKeywordValues(advancedList);
            for (CrmPageAdvancedConditionVo crmPageAdvancedConditionVo : advancedList) {
                Integer key = crmPageAdvancedConditionVo.getKey();
                // 条件：0-包含，1-不包含，2-介于，3-小于，4-大于，5-小于等于，6-大于等于
                Integer condition = crmPageAdvancedConditionVo.getCondition();
                List<Object> value = crmPageAdvancedConditionVo.getValue();
                if (CollUtil.isEmpty(value)) {
                    continue;
                }
                switch (key) {
                    case 0 -> boolQueryBuilder.must(queryLike("customerCode", value.get(0).toString()));
                    case 1 -> boolQueryBuilder.must(QueryBuilders.termsQuery("dealStatus", value));
                    case 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13 -> {
                        // 包含
                        if (0 == condition) {
                            buildAdvancedContainQuery(key, value, boolQueryBuilder, lang);
                        } else if (1 == condition) {
                            buildAdvancedNotContainQuery(key, value, boolQueryBuilder, lang);
                        }
                    }
                    case 14 -> buildAdvanceTimeQuery("contactTime", condition, value, boolQueryBuilder);
                    default -> log.error("高级搜索字段异常，字段：contactTime，条件：{}，值：{}", condition, value);
                }
            }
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
    public static void buildAdvancedNotContainQuery(Integer key, List<Object> value, BoolQueryBuilder boolQueryBuilder, String lang) {
        switch (key) {
            case 2 -> boolQueryBuilder.mustNot(QueryBuilders.termsQuery("traceStatus", value));
            case 3 -> boolQueryBuilder.mustNot(QueryBuilders.termsQuery("customerSourceName", value));
            case 4 -> boolQueryBuilder.mustNot(QueryBuilders.termsQuery("customerLevel", value));
            case 5 -> boolQueryBuilder.mustNot(QueryBuilders.termsQuery("customerType", value));
            case 6 -> boolQueryBuilder.mustNot(QueryBuilders.termsQuery("businessTypeName", value));
            case 7 -> boolQueryBuilder.mustNot(QueryBuilders.nestedQuery("chargeUsers",
                    QueryBuilders.termsQuery("chargeUsers.userId", value), ScoreMode.None));
            case 8 -> boolQueryBuilder.mustNot(QueryBuilders.termsQuery("region", value));
            case 9 -> boolQueryBuilder.mustNot(QueryBuilders.termsQuery("countryId", value));
            case 10 -> boolQueryBuilder.mustNot(buildCityKeywordQuery(value, lang));
            case 11 -> boolQueryBuilder.mustNot(QueryBuilders.termsQuery("createBy", value));
            case 12 -> {
                BoolQueryBuilder productQuery = QueryBuilders.boolQuery();
                for (Object o : value) {
                    if (o instanceof String product && StringUtils.isNotBlank(product)) {
                        productQuery.should(queryLike("focusProduct", product));
                    }
                }
                productQuery.should(queryLike("companyProfile", value.get(0).toString()));
                productQuery.should(queryLike("businessScope", value.get(0).toString()));
                productQuery.minimumShouldMatch(1);
                boolQueryBuilder.mustNot(productQuery);
            }
            case 13 -> boolQueryBuilder.mustNot(buildIndustryKeywordQuery(value));
            default -> log.info("搜索范围有误");
        }
    }

    /**
     * 构建高级搜索-包含条件的查询
     *
     * @param key              字段标识
     * @param value            值
     * @param boolQueryBuilder builder
     */
    public static void buildAdvancedContainQuery(Integer key, List<Object> value, BoolQueryBuilder boolQueryBuilder, String lang) {
        switch (key) {
            case 2 -> boolQueryBuilder.must(QueryBuilders.termsQuery("traceStatus", value));
            case 3 -> boolQueryBuilder.must(QueryBuilders.termsQuery("customerSourceName", value));
            case 4 -> boolQueryBuilder.must(QueryBuilders.termsQuery("customerLevel", value));
            case 5 -> boolQueryBuilder.must(QueryBuilders.termsQuery("customerType", value));
            case 6 -> boolQueryBuilder.must(QueryBuilders.termsQuery("businessTypeName", value));
            case 7 -> boolQueryBuilder.must(QueryBuilders.nestedQuery("chargeUsers",
                    QueryBuilders.termsQuery("chargeUsers.userId", value), ScoreMode.None));
            case 8 -> boolQueryBuilder.must(QueryBuilders.termsQuery("region", value));
            case 9 -> boolQueryBuilder.must(QueryBuilders.termsQuery("countryId", value));
            case 10 -> boolQueryBuilder.must(buildCityKeywordQuery(value, lang));
            case 11 -> boolQueryBuilder.must(QueryBuilders.termsQuery("createBy", value));
            case 12 -> {
                BoolQueryBuilder productQuery = QueryBuilders.boolQuery();
                for (Object o : value) {
                    if (o instanceof String product && StringUtils.isNotBlank(product)) {
                        productQuery.should(queryLike("focusProduct", product));
                    }
                }
                productQuery.should(queryLike("companyProfile", value.get(0).toString()));
                productQuery.should(queryLike("businessScope", value.get(0).toString()));
                productQuery.minimumShouldMatch(1);
                boolQueryBuilder.must(productQuery);
            }
            case 13 -> boolQueryBuilder.must(buildIndustryKeywordQuery(value));
            default -> log.info("搜索范围有误");
        }
    }

    /**
     * 构建城市多关键词查询，保持原城市、省州、经营地址字段范围
     *
     * @param value 关键词集合
     * @param lang  当前语言
     * @return 城市关键词查询条件
     */
    private static BoolQueryBuilder buildCityKeywordQuery(List<Object> value, String lang) {
        BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery();
        for (Object keywordValue : value) {
            if (keywordValue == null || StringUtils.isBlank(keywordValue.toString())) {
                continue;
            }
            String keyword = keywordValue.toString();
            if (LangEnum.localLanguage(lang)) {
                queryBuilder.should(queryLike("cityName", keyword))
                        .should(queryLike("provinceName", keyword));
            } else {
                queryBuilder.should(queryLike("cityNameEn", keyword))
                        .should(queryLike("provinceNameEn", keyword));
            }
            queryBuilder.should(queryLike("businessAddress", keyword));
        }
        return queryBuilder.minimumShouldMatch(1);
    }

    /**
     * 构建关注行业多关键词查询，保持原行业、公司简介、经营范围字段范围
     *
     * @param value 关键词集合
     * @return 关注行业关键词查询条件
     */
    private static BoolQueryBuilder buildIndustryKeywordQuery(List<Object> value) {
        BoolQueryBuilder queryBuilder = QueryBuilders.boolQuery();
        for (Object keywordValue : value) {
            if (keywordValue == null || StringUtils.isBlank(keywordValue.toString())) {
                continue;
            }
            String keyword = keywordValue.toString();
            queryBuilder.should(QueryBuilders.nestedQuery("mainIndustrys",
                            queryLike("mainIndustrys.name", keyword), ScoreMode.None))
                    .should(queryLike("companyProfile", keyword))
                    .should(queryLike("businessScope", keyword));
        }
        return queryBuilder.minimumShouldMatch(1);
    }

    /**
     * 构建高级搜索联系时间查询条件
     * 2-介于，3-小于，4-大于，5-小于等于，6-大于等于
     *
     * @param condition        条件标识
     * @param value            值
     * @param boolQueryBuilder builder
     */
    public static void buildAdvanceTimeQuery(String esField, Integer condition, List<Object> value, BoolQueryBuilder boolQueryBuilder) {
        switch (condition) {
            case 2 -> boolQueryBuilder.filter(QueryBuilders.rangeQuery(esField)
                    .gte(value.get(0))
                    .lte(value.get(1))
                    .format(DatePattern.NORM_DATE_PATTERN));
            case 3 -> boolQueryBuilder.filter(QueryBuilders.rangeQuery(esField)
                    .lt(value.get(0))
                    .format(DatePattern.NORM_DATE_PATTERN));
            case 4 -> boolQueryBuilder.filter(QueryBuilders.rangeQuery(esField)
                    .gt(value.get(0))
                    .format(DatePattern.NORM_DATE_PATTERN));
            case 5 -> boolQueryBuilder.filter(QueryBuilders.rangeQuery(esField)
                    .lte(value.get(0))
                    .format(DatePattern.NORM_DATE_PATTERN));
            case 6 -> boolQueryBuilder.filter(QueryBuilders.rangeQuery(esField)
                    .gte(value.get(0))
                    .format(DatePattern.NORM_DATE_PATTERN));
            default -> log.error("高级搜索字段异常，字段：contactTime，条件：{}，值：{}", condition, value);
        }
    }

    /**
     * 构建联系人查询条件
     *
     * @param keyword          关键字
     * @param boolQueryBuilder builder
     */
    public static void buildContactsQuery(String keyword, BoolQueryBuilder boolQueryBuilder) {
        TermsQueryBuilder contactTypeTermsQuery = QueryBuilders.termsQuery("contacts.contactTypeFiledValues.contactTypeCode",
                "PHONE", "LANDLINE_PHONE", "WORK_PHONE", "WHATSAPP", "WECHAT", "TRADE_MANAGER");
        QueryBuilder contactTypeValueWildcardQuery = queryLike("contacts.contactTypeFiledValues.value", keyword);
        NestedQueryBuilder nestedContactTypeQuery = QueryBuilders.nestedQuery(
                "contacts.contactTypeFiledValues",
                QueryBuilders.boolQuery()
                        .must(contactTypeTermsQuery)
                        .must(contactTypeValueWildcardQuery),
                ScoreMode.None // 根据需要调整ScoreMode
        );
        // 处理contacts.contactName的查询（注意这里也需要NestedQueryBuilder，因为contactName在contacts数组中）
        NestedQueryBuilder nestedContactNameQuery = QueryBuilders.nestedQuery("contacts",
                QueryBuilders.boolQuery().should(nestedContactTypeQuery)
                        .should(queryAnalyzer("contacts.contactName", keyword))
                        .should(queryAnalyzerWildcard("contacts.contactName", keyword))
                        .should(queryLike("contacts.commonMail", keyword))
                        .should(queryLike("contacts.alternativeMail", keyword)),
                ScoreMode.None
        );
        // 将所有查询添加到BoolQueryBuilder的should部分
        boolQueryBuilder.should(nestedContactNameQuery);
    }

}
