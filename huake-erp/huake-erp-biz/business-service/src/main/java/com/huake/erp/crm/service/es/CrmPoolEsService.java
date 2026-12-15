package com.huake.erp.crm.service.es;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.enums.CustomerDateTypeEnum;
import com.huake.erp.crm.enums.CustomerFilterRangeTypeEnum;
import com.huake.erp.crm.util.ElasticSearchFunnelUtil;
import com.huake.erp.crm.util.ElasticSearchParamUtil;
import com.huake.erp.crm.util.ElasticSearchSortUtil;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.req.CrmCustomerPoolQueryReqVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.crm.vo.resp.CrmCustomerPoolPageVo;
import com.huake.erp.model.base.constants.NumberConstants;
import lombok.extern.slf4j.Slf4j;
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
import java.util.stream.Collectors;

/**
 * 客户池es服务
 *
 * @author lwk
 * @date 2024/05/28
 */
@Slf4j
@Service
public class CrmPoolEsService {

    @Resource
    private ElasticSearchUtils elasticSearchUtils;

    /**
     * 私海列表es查询
     *
     * @param pageQueryParam 查询条件
     * @return {@link Page }<{@link CrmCustomerListVo }>
     */
    public Page<CrmCustomerPoolPageVo> pageCustomerFromEs(CrmCustomerPoolQueryReqVo pageQueryParam, Page<CrmCustomerPoolPageVo> page) {
        NativeSearchQueryBuilder queryBuilder = buildEsPageSearchQuery(pageQueryParam);

        // 分页
        PageRequest pageRequest = PageRequest.of((int) (page.getCurrent() - 1), (int) page.getSize());
        queryBuilder.withPageable(pageRequest);

        // 默认联系时间倒叙
        List<SortBuilder<?>> sort = ElasticSearchSortUtil.sort(pageQueryParam.getContactDataSort(),
                pageQueryParam.getCreateDateSort(), null);
        queryBuilder.withSorts(sort);

        NativeSearchQuery query = queryBuilder.withTrackTotalHits(Boolean.TRUE).build();
        SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(query, CrmCustomerBaseEsVo.class, pageQueryParam.getOrgId());
        List<CrmCustomerPoolPageVo> list = searchHits.getSearchHits().stream().map(s -> {
            CrmCustomerPoolPageVo customerPoolPageVo = new CrmCustomerPoolPageVo();
            BeanUtils.copyProperties(s.getContent(), customerPoolPageVo);
            return customerPoolPageVo;
        }).collect(Collectors.toList());
        Page<CrmCustomerPoolPageVo> result = new Page<>(page.getCurrent(), page.getSize(), searchHits.getTotalHits());
        result.setRecords(list);
        return result;
    }

    /**
     * 构建es分页查询条件
     *
     * @param pageQueryParam
     * @return {@link NativeSearchQuery }
     */
    public NativeSearchQueryBuilder buildEsPageSearchQuery(CrmCustomerPoolQueryReqVo pageQueryParam) {
        // 多条件构建
        BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery();
        // 常规查询条件
        ElasticSearchParamUtil.buildGeneralQuery(pageQueryParam.getKeyword(), boolQueryBuilder, pageQueryParam.getLang());
        // 高级查询条件
        ElasticSearchParamUtil.buildAdvancedQuery(pageQueryParam.getAdvancedList(), boolQueryBuilder, pageQueryParam.getLang());
        // 邮箱模糊查询
        ElasticSearchParamUtil.buildMailQuery(pageQueryParam.getMailKeyword(), boolQueryBuilder);
        // 组织id
        if (Objects.nonNull(pageQueryParam.getOrgId())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("orgId", pageQueryParam.getOrgId()));
        }
        // 客户状态
        boolQueryBuilder.filter(QueryBuilders.termQuery("customerStatus", NumberConstants.TWO));
        // 回收站类型
        boolQueryBuilder.filter(QueryBuilders.termQuery("recycleType", NumberConstants.ZERO));
        // 交易状态
        if (CollUtil.isNotEmpty(pageQueryParam.getDealStatusList())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("dealStatus", pageQueryParam.getDealStatusList()));
        }
        // 跟进状态
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getTraceStatusList(), CrmCustomerBaseEsVo::getTraceStatusName);
        timeSearchCondition(boolQueryBuilder, pageQueryParam);
        // 高级搜索联系时间双段筛选（rangeType换算幂等兜底，ES列表与漏斗共用本入口）
        CustomerFilterRangeTypeEnum.resolvePeriod(pageQueryParam.getContactTimeFilter());
        ElasticSearchParamUtil.contactPeriodFilter(boolQueryBuilder, pageQueryParam.getContactTimeFilter());
        // 客户来源
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getCustomerSourceList(), CrmCustomerBaseEsVo::getCustomerSourceName);
        // 客户等级
        if (CollUtil.isNotEmpty(pageQueryParam.getCustomerLevelList())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("customerLevel", pageQueryParam.getCustomerLevelList()));
        }
        // 业务类型
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getBusinessTypeList(), CrmCustomerBaseEsVo::getBusinessTypeName);
        // 客户类型
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getCustomerTypeList(), CrmCustomerBaseEsVo::getCustomerTypeName);
        // 星级标签
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getStarLevelList(), CrmCustomerBaseEsVo::getStarLevelName);
        // 客户标签
        ElasticSearchFunnelUtil.collNullNestedStrHandler(boolQueryBuilder,
                pageQueryParam.getCustomerTagList(), CrmEsConstant.CUSTOMER_TAGS, CrmEsConstant.CUSTOMER_TAG_FIELD_NAME);
        // 是否监管客户
        if (Objects.nonNull(pageQueryParam.getHasSupervise())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("hasSupervise", pageQueryParam.getHasSupervise()));
        }
        // 是否红旗客户
        if (Objects.nonNull(pageQueryParam.getHasRed())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("hasRed", pageQueryParam.getHasRed()));
        }
        // 设置源字段过滤
        SourceFilter sourceFilter = new FetchSourceFilterBuilder().withIncludes(CrmEsConstant.POOL_INCLUDE_FIELDS).build();
        return new NativeSearchQueryBuilder()
                .withSourceFilter(sourceFilter)
                .withQuery(boolQueryBuilder);
    }

    /**
     * 时间查询条件
     *
     * @param boolQueryBuilder 查询条件
     * @param pageQueryParam   查询参数
     */
    private void timeSearchCondition(BoolQueryBuilder boolQueryBuilder, CrmCustomerPoolQueryReqVo pageQueryParam) {
        if (ObjectUtil.hasNull(pageQueryParam.getStartDate(), pageQueryParam.getStartDate(), pageQueryParam.getDateType())) {
            return;
        }
        // 创建时间排序
        if (CustomerDateTypeEnum.isCreate(pageQueryParam.getDateType())) {
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateGte("createTime", pageQueryParam.getStartDate()));
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateLt("createTime", pageQueryParam.getEndDate()));
        }
        // 联系时间
        if (CustomerDateTypeEnum.isContact(pageQueryParam.getDateType())) {
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateGte("contactTime", pageQueryParam.getStartDate()));
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateLt("contactTime", pageQueryParam.getEndDate()));
        }

    }
}
