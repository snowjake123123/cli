package com.huake.erp.crm.service.es;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.enums.CustomerDateTypeEnum;
import com.huake.erp.crm.util.ElasticSearchParamUtil;
import com.huake.erp.crm.util.ElasticSearchSortUtil;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.req.CrmCustomerBaseRecyclePageSelVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.lucene.search.join.ScoreMode;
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
 * 回收站es服务
 *
 * @author lwk
 * @date 2024/05/28
 */
@Slf4j
@Service
public class CrmRecycleEsService {

    @Resource
    private ElasticSearchUtils elasticSearchUtils;

    /**
     * 私海列表es查询
     *
     * @param pageQueryParam 查询条件
     * @return {@link Page }<{@link CrmCustomerListVo }>
     */
    public Page<CrmCustomerListVo> pageCustomerFromEs(CrmCustomerBaseRecyclePageSelVo pageQueryParam, Page<CrmCustomerListVo> page) {
        NativeSearchQuery query = buildEsPageSearchQuery(pageQueryParam, page);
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
    public NativeSearchQuery buildEsPageSearchQuery(CrmCustomerBaseRecyclePageSelVo pageQueryParam, Page<CrmCustomerListVo> page) {
        // 分页
        PageRequest pageRequest = PageRequest.of((int) (page.getCurrent() - 1), (int) page.getSize());
        // 多条件构建
        BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery();
        // 常规模糊查询(客户编码、客户名称、分管人、国家)
        String keyword = pageQueryParam.getKeyword();
        if (StrUtil.isNotBlank(keyword)) {
            BoolQueryBuilder keywordShould = QueryBuilders.boolQuery().should(ElasticSearchParamUtil.queryLike("customerCode", keyword))
                    .should(ElasticSearchParamUtil.queryAnalyzerWildcard("customerName", keyword))
                    .should(ElasticSearchParamUtil.queryLike("countryName", keyword))
                    .should(QueryBuilders.nestedQuery("chargeUsers",
                            ElasticSearchParamUtil.queryLike("chargeUsers.userName", keyword), ScoreMode.None));
            keywordShould.minimumShouldMatch(1);
            boolQueryBuilder.filter(keywordShould);
        }
        // 组织id
        if (Objects.nonNull(pageQueryParam.getOrgId())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("orgId", pageQueryParam.getOrgId()));
        }
        // 回收站类型
        if (Objects.nonNull(pageQueryParam.getRecycleTypeList())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("recycleType", pageQueryParam.getRecycleTypeList()));
        }

        timeSearchCondition(boolQueryBuilder, pageQueryParam);

        List<SortBuilder<?>> sort = ElasticSearchSortUtil.sort(StringUtils.EMPTY, StringUtils.EMPTY, StringUtils.EMPTY);

        // 设置源字段过滤
        SourceFilter sourceFilter = new FetchSourceFilterBuilder().withIncludes(CrmEsConstant.RECYCLE_INCLUDE_FIELDS).build();
        return new NativeSearchQueryBuilder()
                .withSourceFilter(sourceFilter)
                .withQuery(boolQueryBuilder)
                .withSorts(sort)
                .withPageable(pageRequest)
                .withTrackTotalHits(Boolean.TRUE)
                .build();
    }

    /**
     * 时间查询条件
     *
     * @param boolQueryBuilder 查询条件
     * @param pageQueryParam   查询参数
     */
    private void timeSearchCondition(BoolQueryBuilder boolQueryBuilder, CrmCustomerBaseRecyclePageSelVo pageQueryParam) {
        if (ObjectUtil.hasNull(pageQueryParam.getStartDate(), pageQueryParam.getEndDate(), pageQueryParam.getDateType())) {
            return;
        }

        if (CustomerDateTypeEnum.isContact(pageQueryParam.getDateType())) {
            // 联系时间
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateGte("contactTime", pageQueryParam.getStartDate()));
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateLt("contactTime", pageQueryParam.getEndDate()));
        } else if (CustomerDateTypeEnum.isDelete(pageQueryParam.getDateType())) {
            // 联系时间
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateGte("deleteDate", pageQueryParam.getStartDate()));
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateLt("deleteDate", pageQueryParam.getEndDate()));
        }
    }
}