package com.huake.erp.report.service.es;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import com.alibaba.fastjson2.JSON;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.enums.CrmReportEnum;
import com.huake.erp.crm.enums.CustomerDealStatusEnum;
import com.huake.erp.crm.enums.CustomerLevelEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.CrmOpenPoolService;
import com.huake.erp.crm.service.es.EsDataScopeService;
import com.huake.erp.crm.util.ElasticSearchParamUtil;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.req.CrmOperationStatisticReqVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.crm.vo.resp.CrmSourceStatisticRespVo;
import com.huake.erp.crm.vo.resp.CrmTypeStatisticRespVo;
import com.huake.erp.crm.vo.resp.CustomerStatisticBaseRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysDictTypeService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.apache.lucene.search.join.ScoreMode;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.Aggregations;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.aggregations.bucket.terms.TermsAggregationBuilder;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.FetchSourceFilter;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

/**
 * 客户es统计服务类型
 *
 * @author heyangyang
 * @since 2024-06-20
 */
@Service
@Slf4j
public class CrmReportStatisticEsService {

    @Resource
    private ElasticSearchUtils elasticSearchUtils;
    @Resource
    private EsDataScopeService esDataScopeService;
    @Resource
    private CrmOpenPoolService crmOpenPoolService;
    @Resource
    private SysDictTypeService dictTypeService;

    // 客户来源统计
    private static final String CUSTOMER_SOURCE_NAME = "customerSourceName";

    // 客户区域统计
    private static final String CUSTOMER_REGION_NAME = "regionName";

    // 国家名称统计
    private static final String CUSTOMER_COUNTRY_NAME = "countryName";

    // 客户来源分类统计
    private static final String CUSTOMER_SOURCE_CATEGORY_NAME = "customerSourceType";

    // 跟进状态
    private static final String CUSTOMER_TRACE_STATUS = "traceStatusName";

    // 跟进等级
    private static final String CUSTOMER_LEVEL = "customerLevel";

    // 客户类型
    private static final String CUSTOMER_TYPE_NAME = "customerTypeName";

    // 业务类型名称
    private static final String BUSINESS_TYPE_NAME = "businessTypeName";

    // 默认名称
    private static final String DEFAULT_NAME = "其他";

    /**
     * 客户运营统计表
     *
     * @param request 请求参数
     * @return 客户运营统计表
     */
    public BaseResult<CrmSourceStatisticRespVo> exportSourceStatistic(CrmOperationStatisticReqVo request) {
        CrmSourceStatisticRespVo respVo = new CrmSourceStatisticRespVo();
        SecurityUserInfo user = SecurityUtil.getUser();
        request.setOrgId(user.getOrgId());
        request.setTenantId(user.getTenantId());
        // 按照来源渠道进行统计
        respVo.setSourceChannelList(getSourceChannelList(request, CrmReportEnum.SOURCE_STATISTIC));

        // 按照来源方式进行统计
        respVo.setSourceModeList(getSourceModeList(request, CrmReportEnum.SOURCE_STATISTIC));

        // 按照来源类别进行统计
        respVo.setSourceTypeList(getSourceTypeList(request, CrmReportEnum.SOURCE_STATISTIC));

        // 按照州统计
        respVo.setRegionList(getRegionList(request, CrmReportEnum.SOURCE_STATISTIC));

        // 按照国家统计
        respVo.setCountryList(getCountryNameList(request, CrmReportEnum.SOURCE_STATISTIC));

        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 客户分类统计表
     *
     * @param request 请求参数
     * @return 客户分类统计表
     */
    public BaseResult<CrmTypeStatisticRespVo> typeStatistic(CrmOperationStatisticReqVo request) {
        CrmTypeStatisticRespVo respVo = new CrmTypeStatisticRespVo();
        respVo.setTraceStatusNamelList(getTraceStatusNameList(request));
        respVo.setCustomerLevelList(getCustomerLevelList(request));
        respVo.setCustomerTypeNameList(getCustomerTypeNameList(request));
        respVo.setBusinessTypeNameList(getBusinessTypeNameList(request));
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 分管人Id获取
     *
     * @param request       请求参数
     * @param crmReportEnum 请求类型
     * @return 分管人Id列表
     */
    public List<CustomerStatisticBaseRespVo> group(CrmOperationStatisticReqVo request, String sourceName,
                                                   CrmReportEnum crmReportEnum) {
        // 查询条件设置
        BoolQueryBuilder builder = buildQueryBuilder(request, crmReportEnum);

        List<CustomerStatisticBaseRespVo> list = Lists.newArrayList();
        // 分组
        TermsAggregationBuilder aggregation = AggregationBuilders.terms(sourceName).field(sourceName)
                .missing(NumberConstants.NINE_HUNDRED_AND_NINETY_NINE);
        aggregation.size(NumberConstants.TEN_THOUSAND);

        NativeSearchQuery query = new NativeSearchQueryBuilder()
                .withSourceFilter(new FetchSourceFilter(new String[]{""}, null))
                .withQuery(builder)
                .withAggregations(aggregation)
                .withTrackTotalHits(Boolean.TRUE)
                .build();

        // 数据查询
        SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(query, CrmCustomerBaseEsVo.class, request.getOrgId());

        // 获取聚合结果
        Aggregations aggregations = (Aggregations) Objects.requireNonNull(searchHits.getAggregations()).aggregations();
        Terms terms = (Terms) aggregations.asMap().get(sourceName);
        for (Terms.Bucket bucket : terms.getBuckets()) {
            CustomerStatisticBaseRespVo result = new CustomerStatisticBaseRespVo();
            result.setName(bucket.getKeyAsString());
            result.setValue(bucket.getDocCount());
            list.add(result);
        }
        log.info("es查询结果：{}", JSON.toJSONString(list));
        return list;
    }


    /**
     * 查询条件组装
     * 私海客户：按照数据权限查询可以查看的创建人
     * 公海客户：按照系统参数："是否仅团队可见"  查询对应创建人的公海客户信息
     * 客户池：全部客户池
     * 回收站、黑名单的数据不进行统计
     * 只统计"成交"客户的数据
     * 时间按照客户创建时间来进行查询
     *
     * @param request       请求参数
     * @param crmReportEnum 请求数据拼装
     * @return 查询条件
     */
    private BoolQueryBuilder buildQueryBuilder(CrmOperationStatisticReqVo request, CrmReportEnum crmReportEnum) {
        BoolQueryBuilder builder = QueryBuilders.boolQuery();

        BoolQueryBuilder assembleBuilder = QueryBuilders.boolQuery();
        // 私海客户组装
        assembleBuilder.should(
                privateBuildQuery()
        );
        // 公海客户
        assembleBuilder.should(
                publicBuildQuery()
        );
        // 客户池
        assembleBuilder.should(
                poolBuildQuery()
        );

        assembleBuilder.minimumShouldMatch(NumberConstants.ONE);

        builder.filter(assembleBuilder);

        // 时间查询
        if (Objects.nonNull(request.getStartDate())) {
            builder.filter(ElasticSearchParamUtil.queryDateGte("createTime", request.getStartDate()));
        }

        if (Objects.nonNull(request.getEndDate())) {
            builder.filter(ElasticSearchParamUtil.queryDateLt("createTime",
                    DateUtils.addDays(request.getEndDate(), NumberConstants.ONE)));
        }

        // 根据参数拼装查询条件
        builderParam(builder, crmReportEnum);

        // 不在回收站
        builder.filter(QueryBuilders.termQuery("recycleType", NormalDeleteEnum.NORMAL.getKey()));
        // 组织 + 租户id
        ElasticSearchParamUtil.queryBaseOrg(builder, request.getOrgId(), request.getTenantId());
        return builder;
    }

    /**
     * 客户池查询
     *
     * @return 组装的客户池条件
     */
    private QueryBuilder poolBuildQuery() {
        BoolQueryBuilder builder = QueryBuilders.boolQuery();
        builder.filter(QueryBuilders.termQuery("customerStatus", CustomerStatusEnum.CUSTOMER_POOL.getValue()));
        return builder;
    }

    /**
     * 公海客户：按照系统参数："是否仅团队可见"  查询对应创建人的公海客户信息
     *
     * @return 组装的私海条件
     */
    private QueryBuilder privateBuildQuery() {
        BoolQueryBuilder builder = QueryBuilders.boolQuery();
        builder.filter(QueryBuilders.termQuery("customerStatus", CustomerStatusEnum.NORMAL.getValue()));
        esDataScopeService.handleDataScope(builder, StringUtils.EMPTY, "createBy");
        return builder;
    }

    /**
     * 公海客户查询
     *
     * @return 组装的公海客户条件
     */
    private QueryBuilder publicBuildQuery() {
        BoolQueryBuilder builder = QueryBuilders.boolQuery();
        builder.filter(QueryBuilders.termQuery("customerStatus", CustomerStatusEnum.PUBLIC.getValue()));
        List<Long> openAllUserIds = crmOpenPoolService.getOpenAllUserIds();
        if (CollUtil.isNotEmpty(openAllUserIds)) {
            builder.filter(QueryBuilders.nestedQuery("chargeUsers",
                    QueryBuilders.termsQuery("chargeUsers.userId", openAllUserIds), ScoreMode.None));
        }
        return builder;
    }

    /**
     * 获取来源分类信息
     *
     * @param request       请求参数
     * @param crmReportEnum 请求参数
     * @return 来源分类信息
     */
    private List<CustomerStatisticBaseRespVo> getSourceModeList(CrmOperationStatisticReqVo request,
                                                                CrmReportEnum crmReportEnum) {
        List<CustomerStatisticBaseRespVo> customerSourceList = group(request, CUSTOMER_SOURCE_NAME, crmReportEnum);
        List<CustomerStatisticBaseRespVo> result = Lists.newArrayList();
        // 如果只有一个值 则表示为来源渠道
        for (CustomerStatisticBaseRespVo customerStatisticBaseRespVo : customerSourceList) {
            String name = customerStatisticBaseRespVo.getName();
            if (name.contains(StrPool.DASHED)) {
                name = name.split(StrPool.DASHED)[NumberConstants.ONE];
            } else if (name.equals(String.valueOf(NumberConstants.NINE_HUNDRED_AND_NINETY_NINE))
                    || StringUtils.isBlank(customerStatisticBaseRespVo.getName())) {
                name = DEFAULT_NAME;
            } else {
                name = "其他";
            }

            String sourceName = name;
            CustomerStatisticBaseRespVo respVoTmp = result.stream().filter(respVo -> StringUtils.equals(respVo.getName(), sourceName))
                    .findFirst().orElse(null);

            if (Objects.isNull(respVoTmp)) {
                respVoTmp = new CustomerStatisticBaseRespVo();
                respVoTmp.setName(sourceName);
                respVoTmp.setValue(customerStatisticBaseRespVo.getValue());
                result.add(respVoTmp);
                continue;
            }
            respVoTmp.setValue(respVoTmp.getValue() + customerStatisticBaseRespVo.getValue());
        }
        return percentageCalculation(result);
    }

    /**
     * 获取来源渠道信息
     *
     * @param request       请求参数
     * @param crmReportEnum 请求类型
     * @return 来源渠道信息
     */
    private List<CustomerStatisticBaseRespVo> getSourceChannelList(CrmOperationStatisticReqVo request,
                                                                   CrmReportEnum crmReportEnum) {
        List<CustomerStatisticBaseRespVo> customerSourceList = group(request, CUSTOMER_SOURCE_NAME, crmReportEnum);
        List<CustomerStatisticBaseRespVo> result = Lists.newArrayList();
        // 如果只有一个值 则表示为来源渠道
        for (CustomerStatisticBaseRespVo customerStatisticBaseRespVo : customerSourceList) {
            String name = customerStatisticBaseRespVo.getName();
            if (name.contains(StrPool.DASHED)) {
                name = name.split(StrPool.DASHED)[NumberConstants.ZERO];
            } else if (name.equals(String.valueOf(NumberConstants.NINE_HUNDRED_AND_NINETY_NINE))
                    || StringUtils.isBlank(customerStatisticBaseRespVo.getName())) {
                name = DEFAULT_NAME;
            }

            String sourceName = name;
            CustomerStatisticBaseRespVo respVoTmp = result.stream().filter(respVo -> StringUtils.equals(respVo.getName(), sourceName))
                    .findFirst().orElse(null);

            if (Objects.isNull(respVoTmp)) {
                respVoTmp = new CustomerStatisticBaseRespVo();
                respVoTmp.setName(sourceName);
                respVoTmp.setValue(customerStatisticBaseRespVo.getValue());
                result.add(respVoTmp);
                continue;
            }

            respVoTmp.setValue(respVoTmp.getValue() + customerStatisticBaseRespVo.getValue());
        }
        return percentageCalculation(result);
    }

    /**
     * 客户类别查询条件
     *
     * @param request       查询条件
     * @param crmReportEnum 报表类型
     * @return 客户类别查询条件
     */
    private List<CustomerStatisticBaseRespVo> getSourceTypeList(CrmOperationStatisticReqVo request,
                                                                CrmReportEnum crmReportEnum) {
        List<CustomerStatisticBaseRespVo> customerSourceList = group(request, CUSTOMER_SOURCE_CATEGORY_NAME, crmReportEnum);
        List<CustomerStatisticBaseRespVo> result = Lists.newArrayList();

        // 如果只有一个值 则表示为来源渠道
        for (CustomerStatisticBaseRespVo customerStatisticBaseRespVo : customerSourceList) {
            String name = customerStatisticBaseRespVo.getName();
            if (name.contains(StrPool.DASHED)) {
                name = name.split(StrPool.DASHED)[NumberConstants.ONE];
            } else if (name.equals(String.valueOf(NumberConstants.NINE_HUNDRED_AND_NINETY_NINE))
                    || StringUtils.isBlank(customerStatisticBaseRespVo.getName())) {
                name = DEFAULT_NAME;
            } else if (StringUtils.isBlank(name)) {
                name = DEFAULT_NAME;
            }

            String sourceName = name;
            CustomerStatisticBaseRespVo respVoTmp = result.stream().filter(respVo -> StringUtils.equals(respVo.getName(), sourceName))
                    .findFirst().orElse(null);

            if (Objects.isNull(respVoTmp)) {
                respVoTmp = new CustomerStatisticBaseRespVo();
                respVoTmp.setName(sourceName);
                respVoTmp.setValue(customerStatisticBaseRespVo.getValue());
                result.add(respVoTmp);
                continue;
            }
            respVoTmp.setValue(respVoTmp.getValue() + customerStatisticBaseRespVo.getValue());
        }
        return percentageCalculation(result);
    }

    /**
     * 來源区域统计
     *
     * @param request       请求参数
     * @param crmReportEnum 报表类型枚举
     * @return 来源区域统计
     */
    private List<CustomerStatisticBaseRespVo> getRegionList(CrmOperationStatisticReqVo request,
                                                            CrmReportEnum crmReportEnum) {
        List<CustomerStatisticBaseRespVo> regionList = group(request, CUSTOMER_REGION_NAME, crmReportEnum);
        List<CustomerStatisticBaseRespVo> result = Lists.newArrayList();
        // 如果只有一个值 则表示为来源渠道
        for (CustomerStatisticBaseRespVo customerStatisticBaseRespVo : regionList) {
            if (customerStatisticBaseRespVo.getName().equals(String.valueOf(NumberConstants.NINE_HUNDRED_AND_NINETY_NINE))
                    || StringUtils.isBlank(customerStatisticBaseRespVo.getName())) {
                customerStatisticBaseRespVo.setName(DEFAULT_NAME);
            }
            String sourceName = customerStatisticBaseRespVo.getName();
            CustomerStatisticBaseRespVo respVoTmp = result.stream().filter(respVo -> StringUtils.equals(respVo.getName(), sourceName))
                    .findFirst().orElse(null);

            if (Objects.isNull(respVoTmp)) {
                respVoTmp = new CustomerStatisticBaseRespVo();
                respVoTmp.setName(sourceName);
                respVoTmp.setValue(customerStatisticBaseRespVo.getValue());
                result.add(respVoTmp);
                continue;
            }
            respVoTmp.setValue(respVoTmp.getValue() + customerStatisticBaseRespVo.getValue());
        }
        return percentageCalculation(result);
    }

    /**
     * 來源区域统计
     *
     * @param request       请求参数
     * @param crmReportEnum 报表类型枚举
     * @return 来源区域统计
     */
    private List<CustomerStatisticBaseRespVo> getCountryNameList(CrmOperationStatisticReqVo request,
                                                                 CrmReportEnum crmReportEnum) {
        List<CustomerStatisticBaseRespVo> countryNameList = group(request, CUSTOMER_COUNTRY_NAME, crmReportEnum);
        List<CustomerStatisticBaseRespVo> result = Lists.newArrayList();
        // 如果只有一个值 则表示为来源渠道
        for (CustomerStatisticBaseRespVo customerStatisticBaseRespVo : countryNameList) {
            if (customerStatisticBaseRespVo.getName().equals(String.valueOf(NumberConstants.NINE_HUNDRED_AND_NINETY_NINE))
                    || StringUtils.isBlank(customerStatisticBaseRespVo.getName())) {
                customerStatisticBaseRespVo.setName(DEFAULT_NAME);
            }
            String sourceName = customerStatisticBaseRespVo.getName();
            CustomerStatisticBaseRespVo respVoTmp = result.stream().filter(respVo -> StringUtils.equals(respVo.getName(), sourceName))
                    .findFirst().orElse(null);

            if (Objects.isNull(respVoTmp)) {
                respVoTmp = new CustomerStatisticBaseRespVo();
                respVoTmp.setName(sourceName);
                respVoTmp.setValue(customerStatisticBaseRespVo.getValue());
                result.add(respVoTmp);
                continue;
            }
            respVoTmp.setValue(respVoTmp.getValue() + customerStatisticBaseRespVo.getValue());
        }
        return percentageCalculation(result);
    }

    /**
     * 跟进状态查询条件
     *
     * @param request 请求参数
     * @return 跟进状态查询条件
     */
    private List<CustomerStatisticBaseRespVo> getTraceStatusNameList(CrmOperationStatisticReqVo request) {
        List<CustomerStatisticBaseRespVo> traceStatusList = group(request, CUSTOMER_TRACE_STATUS, CrmReportEnum.All);
        if (CollUtil.isEmpty(traceStatusList)) {
            return Lists.newArrayList();
        }
        List<CustomerStatisticBaseRespVo> result = Lists.newArrayList();


        for (CustomerStatisticBaseRespVo respVo : traceStatusList) {
            if (respVo.getName().equals(String.valueOf(NumberConstants.NINE_HUNDRED_AND_NINETY_NINE)) || StringUtils.isBlank(respVo.getName())) {
                respVo.setName(DEFAULT_NAME);
            }
            respVo.setName(respVo.getName());

            CustomerStatisticBaseRespVo respVoTmp = result.stream().filter(resp -> StringUtils.equals(resp.getName(), respVo.getName()))
                    .findFirst().orElse(null);

            if (Objects.isNull(respVoTmp)) {
                respVoTmp = new CustomerStatisticBaseRespVo();
                respVoTmp.setName(respVo.getName());
                respVoTmp.setValue(respVo.getValue());
                result.add(respVoTmp);
                continue;
            }
            respVoTmp.setValue(respVoTmp.getValue() + respVo.getValue());
        }
        return percentageCalculation(result);
    }

    /**
     * 跟进状态查询条件
     *
     * @param request 请求参数
     * @return 跟进状态查询条件
     */
    private List<CustomerStatisticBaseRespVo> getCustomerLevelList(CrmOperationStatisticReqVo request) {
        List<CustomerStatisticBaseRespVo> levelList = group(request, CUSTOMER_LEVEL, CrmReportEnum.All);
        if (CollUtil.isEmpty(levelList)) {
            return Lists.newArrayList();
        }
        List<CustomerStatisticBaseRespVo> result = Lists.newArrayList();

        for (CustomerStatisticBaseRespVo respVo : levelList) {
            if (respVo.getName().equals(String.valueOf(NumberConstants.NINE_HUNDRED_AND_NINETY_NINE))
                    || StringUtils.isBlank(respVo.getName())) {
                respVo.setName(DEFAULT_NAME);
            } else if (CustomerLevelEnum.checkValue(Integer.valueOf(String.valueOf(respVo.getName())))) {
                respVo.setName(CustomerLevelEnum.getReportNameByValue(Integer.valueOf(String.valueOf(respVo.getName()))));
            }
            CustomerStatisticBaseRespVo respVoTmp = result.stream().filter(resp -> StringUtils.equals(resp.getName(), respVo.getName()))
                    .findFirst().orElse(null);

            if (Objects.isNull(respVoTmp)) {
                respVoTmp = new CustomerStatisticBaseRespVo();
                respVoTmp.setName(respVo.getName());
                respVoTmp.setValue(respVo.getValue());
                result.add(respVoTmp);
                continue;
            }
            respVoTmp.setValue(respVoTmp.getValue() + respVo.getValue());
        }
        return percentageCalculation(result);
    }

    /**
     * 跟进状态查询条件
     *
     * @param request 请求参数
     * @return 跟进状态查询条件
     */
    private List<CustomerStatisticBaseRespVo> getCustomerTypeNameList(CrmOperationStatisticReqVo request) {
        List<CustomerStatisticBaseRespVo> levelList = group(request, CUSTOMER_TYPE_NAME, CrmReportEnum.All);
        if (CollUtil.isEmpty(levelList)) {
            return Lists.newArrayList();
        }
        List<CustomerStatisticBaseRespVo> result = Lists.newArrayList();

        for (CustomerStatisticBaseRespVo respVo : levelList) {
            if (respVo.getName().equals(String.valueOf(NumberConstants.NINE_HUNDRED_AND_NINETY_NINE))
                    || StringUtils.isBlank(respVo.getName())) {
                respVo.setName(DEFAULT_NAME);
            }
            CustomerStatisticBaseRespVo respVoTmp = result.stream().filter(resp -> StringUtils.equals(resp.getName(), respVo.getName()))
                    .findFirst().orElse(null);
            if (Objects.isNull(respVoTmp)) {
                respVoTmp = new CustomerStatisticBaseRespVo();
                respVoTmp.setName(respVo.getName());
                respVoTmp.setValue(respVo.getValue());
                result.add(respVoTmp);
                continue;
            }
            respVoTmp.setValue(respVoTmp.getValue() + respVo.getValue());
        }
        return percentageCalculation(result);
    }

    /**
     * 跟进状态查询条件
     *
     * @param request 请求参数
     * @return 跟进状态查询条件
     */
    private List<CustomerStatisticBaseRespVo> getBusinessTypeNameList(CrmOperationStatisticReqVo request) {
        List<CustomerStatisticBaseRespVo> businessTypeNameList = group(request, BUSINESS_TYPE_NAME, CrmReportEnum.All);
        if (CollUtil.isEmpty(businessTypeNameList)) {
            return Lists.newArrayList();
        }
        List<CustomerStatisticBaseRespVo> result = Lists.newArrayList();
        for (CustomerStatisticBaseRespVo respVo : businessTypeNameList) {
            if (respVo.getName().equals(String.valueOf(NumberConstants.NINE_HUNDRED_AND_NINETY_NINE))
                    || StringUtils.isBlank(respVo.getName())) {
                respVo.setName(DEFAULT_NAME);
            }
            CustomerStatisticBaseRespVo respVoTmp = result.stream().filter(resp -> StringUtils.equals(resp.getName(), respVo.getName()))
                    .findFirst().orElse(null);
            if (Objects.isNull(respVoTmp)) {
                respVoTmp = new CustomerStatisticBaseRespVo();
                respVoTmp.setName(respVo.getName());
                respVoTmp.setValue(respVo.getValue());
                result.add(respVoTmp);
                continue;
            }
            respVoTmp.setValue(respVoTmp.getValue() + respVo.getValue());
        }
        return percentageCalculation(result);
    }

    /**
     * 百分比计算
     *
     * @param list 数据
     * @return 计算好的百分比
     */
    private List<CustomerStatisticBaseRespVo> percentageCalculation(List<CustomerStatisticBaseRespVo> list) {
        long sum = list.stream().map(CustomerStatisticBaseRespVo::getValue).mapToLong(Long::longValue).sum();
        for (CustomerStatisticBaseRespVo respVo : list) {
            respVo.setPercent(
                    new BigDecimal(respVo.getValue())
                            .multiply(NumberConstants.DECIMAL_ONE_HUNDRED)
                            .divide(new BigDecimal(sum), NumberConstants.TWO, RoundingMode.HALF_UP));
        }

        list.sort((o1, o2) -> o2.getPercent().compareTo(o1.getPercent()));
        return list;
    }

    /**
     * 组装参数
     *
     * @param builder       查询条件
     * @param crmReportEnum 报表枚举
     */
    private void builderParam(BoolQueryBuilder builder, CrmReportEnum crmReportEnum) {
        if (Objects.isNull(crmReportEnum)) {
            return;
        }

        // 成交状态
        if (crmReportEnum == CrmReportEnum.SOURCE_STATISTIC) {
            builder.filter(QueryBuilders.termQuery("dealStatus", CustomerDealStatusEnum.CLOSED.getDealStatus()));
        }
    }
}
