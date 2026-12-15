package com.huake.erp.crm.service.es;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.enums.CustomerFilterRangeTypeEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.util.ElasticSearchFunnelUtil;
import com.huake.erp.crm.util.ElasticSearchParamUtil;
import com.huake.erp.crm.util.ElasticSearchSortUtil;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.req.CrmBlacklistQueryReqVo;
import com.huake.erp.crm.vo.resp.CrmBlackListPageVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.sort.SortBuilder;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.FetchSourceFilterBuilder;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.data.elasticsearch.core.query.SourceFilter;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 黑名单服务类
 *
 * @author heyangyang
 * @since 2024-05-29
 */
@Service
public class CrmBlackListEsService {

    @Resource
    private ElasticSearchUtils elasticSearchUtils;

    /**
     * 黑名单分页查询
     *
     * @param reqVo 黑名单查询
     * @param page  分页参数
     * @return
     */
    public Page<CrmBlackListPageVo> page(CrmBlacklistQueryReqVo reqVo, Page<CrmBlackListPageVo> page) {
        // 分页
        PageRequest pageRequest = PageRequest.of((int) (page.getCurrent() - 1), (int) page.getSize());
        // 排序
        List<SortBuilder<?>> sort = ElasticSearchSortUtil.sort(reqVo.getContactDataSort(), reqVo.getCreateDateSort(), null);

        // 查询条件设置
        NativeSearchQueryBuilder nativeSearchQueryBuilder = setBoolQueryParam(reqVo);

        // 设置源字段过滤
        SourceFilter sourceFilter = new FetchSourceFilterBuilder().withIncludes(CrmEsConstant.BLACK_INCLUDE_FIELDS).build();

        NativeSearchQuery query = nativeSearchQueryBuilder
                .withPageable(pageRequest)
                .withSourceFilter(sourceFilter)
                .withSorts(sort)
                .withTrackTotalHits(Boolean.TRUE)
                .build();

        SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(query, CrmCustomerBaseEsVo.class, reqVo.getOrgId());

        // 全部数据返回
        List<CrmBlackListPageVo> list = searchHits.getSearchHits().stream().map(s -> {
            CrmBlackListPageVo crmCustomerListVo = new CrmBlackListPageVo();
            BeanUtils.copyProperties(s.getContent(), crmCustomerListVo);
            return crmCustomerListVo;
        }).toList();

        Page<CrmBlackListPageVo> result = new Page<>(page.getCurrent(), page.getSize(), searchHits.getTotalHits());
        result.setRecords(list);
        return result;
    }

    /**
     * 组装查询条件
     *
     * @param pageQueryParam 查询条件
     * @return 组装好的查询条件
     */
    public NativeSearchQueryBuilder setBoolQueryParam(CrmBlacklistQueryReqVo pageQueryParam) {
        NativeSearchQueryBuilder nativeSearchQueryBuilder = new NativeSearchQueryBuilder();
        BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery();

        // 日期查询
        if (Objects.nonNull(pageQueryParam.getStartDate())) {
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateGte("createTime", pageQueryParam.getStartDate()));
        }

        // 日期查询
        if (Objects.nonNull(pageQueryParam.getEndDate())) {
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateLt("createTime", pageQueryParam.getEndDate()));
        }

        // 高级搜索联系时间双段筛选（rangeType换算幂等兜底，ES列表与漏斗共用本入口）
        CustomerFilterRangeTypeEnum.resolvePeriod(pageQueryParam.getContactTimeFilter());
        ElasticSearchParamUtil.contactPeriodFilter(boolQueryBuilder, pageQueryParam.getContactTimeFilter());

        // 成交状态查询
        if (CollUtil.isNotEmpty(pageQueryParam.getDealStatusList())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("dealStatus", pageQueryParam.getDealStatusList()));
        }

        // 跟进状态查询
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getTraceStatusList(), CrmCustomerBaseEsVo::getTraceStatusName);

        // 客户等级状态查询
        if (CollUtil.isNotEmpty(pageQueryParam.getCustomerLevelList())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("customerLevel", pageQueryParam.getCustomerLevelList()));
        }

        // 客户类型
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getCustomerTypeList(), CrmCustomerBaseEsVo::getCustomerTypeName);

        // 业务类型
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getBusinessTypeList(), CrmCustomerBaseEsVo::getBusinessTypeName);

        // 客户来源
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getCustomerSourceList(), CrmCustomerBaseEsVo::getCustomerSourceName);

        // 监管客户
        if (Objects.nonNull(pageQueryParam.getHasSupervise())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("hasSupervise", pageQueryParam.getHasSupervise()));
        }

        // 红旗客户
        if (Objects.nonNull(pageQueryParam.getHasRed())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("hasRed", pageQueryParam.getHasRed()));
        }
        // 星级标签
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getStarLevelList(), CrmCustomerBaseEsVo::getStarLevelName);
        // 客户标签
        ElasticSearchFunnelUtil.collNullNestedStrHandler(boolQueryBuilder,
                pageQueryParam.getCustomerTagList(), CrmEsConstant.CUSTOMER_TAGS, CrmEsConstant.CUSTOMER_TAG_FIELD_NAME);
        boolQueryBuilder.filter(QueryBuilders.termQuery("customerStatus", CustomerStatusEnum.BLACK_LIST.getValue()));

        // 关键字查询
        ElasticSearchParamUtil.buildGeneralQuery(pageQueryParam.getKeyword(), boolQueryBuilder, pageQueryParam.getLang());
        // 高级查询条件
        ElasticSearchParamUtil.buildAdvancedQuery(pageQueryParam.getAdvancedList(), boolQueryBuilder, pageQueryParam.getLang());
        // 组织 + 租户id
        ElasticSearchParamUtil.queryBaseOrg(boolQueryBuilder, pageQueryParam.getOrgId(), pageQueryParam.getTenantId());
        return nativeSearchQueryBuilder.withQuery(boolQueryBuilder);
    }
}
