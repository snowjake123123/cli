package com.huake.erp.crm.service.es;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.util.ElasticSearchParamUtil;
import com.huake.erp.crm.util.ElasticSearchSortUtil;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.req.CustomerOrderExternalReqVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserEsVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.crm.vo.resp.CustomerOrderExternalRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.response.BaseResult;
import org.apache.commons.compress.utils.Lists;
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

/**
 * 订单客户es服务类
 *
 * @author heyangyang
 * @since 2024-06-04
 */

@Service
public class CustomerBaseOrderEsService {

    @Resource
    private ElasticSearchUtils elasticSearchUtils;
    @Resource
    private EsDataScopeService esDataScopeService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;

    /**
     * 外部订单分页查询
     *
     * @param reqVo 请求参数
     * @return 分页结果
     */
    public BaseResult<Page<CustomerOrderExternalRespVo>> externalOrderPage(CustomerOrderExternalReqVo reqVo) {
        // 设置分页数据
        PageRequest pageRequest = PageRequest.of(reqVo.getPageNum() - NumberConstants.ONE, reqVo.getPageSize());

        // 设置排序
        List<SortBuilder<?>> sort = ElasticSearchSortUtil.sort(null, null, null);

        // 设置源字段过滤
        SourceFilter sourceFilter = new FetchSourceFilterBuilder().withIncludes(CrmEsConstant.ORDER_INCLUDE_FIELDS).build();

        // 查询条件设置
        BoolQueryBuilder boolQueryBuilder = setBoolQueryParam(reqVo);

        NativeSearchQuery query = new NativeSearchQueryBuilder()
                .withQuery(boolQueryBuilder)
                .withSourceFilter(sourceFilter)
                .withPageable(pageRequest)
                .withSorts(sort)
                .withTrackTotalHits(Boolean.TRUE)
                .build();

        SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(query, CrmCustomerBaseEsVo.class, reqVo.getOrgId());

        // 全部数据返回
        List<CustomerOrderExternalRespVo> list = searchHits.getSearchHits().stream().map(s -> {
            CustomerOrderExternalRespVo crmCustomerListVo = new CustomerOrderExternalRespVo();
            BeanUtils.copyProperties(s.getContent(), crmCustomerListVo);

            // 分管人設置
            if (!Objects.isNull(s) && !Objects.isNull(s.getContent()) &&
                    CollectionUtils.isNotEmpty(s.getContent().getChargeUsers())) {
                List<CrmChargeUserVo> chargeUsers = Lists.newArrayList();
                for (CrmChargeUserEsVo chargeUser : s.getContent().getChargeUsers()) {
                    CrmChargeUserVo userVo = new CrmChargeUserVo();
                    userVo.setRealName(chargeUser.getUserName());
                    userVo.setUserId(chargeUser.getUserId());
                    chargeUsers.add(userVo);
                }
                crmCustomerListVo.setChargeUsers(chargeUsers);
            }

            return crmCustomerListVo;
        }).toList();
        Page<CustomerOrderExternalRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize(), searchHits.getTotalHits());
        page.setRecords(list);

        if (CollUtil.isNotEmpty(list)) {
            // 设置成交状态
            crmCustomerBaseService.setDealStatusName(list);
        }
        return BaseResult.ofSuccess(page);
    }

    private BoolQueryBuilder setBoolQueryParam(CustomerOrderExternalReqVo reqVo) {
        BoolQueryBuilder builder = QueryBuilders.boolQuery();
        // 跟单员选择全部档案时，不做数据范围过滤，直接查全部客户
        boolean selectAllArchive = Boolean.TRUE.equals(reqVo.getSelectAllArchive());
        // 数据范围过滤
        if (!selectAllArchive && Objects.isNull(reqVo.getCustomerQueryType())) {
            esDataScopeService.handleDataScope(builder, "chargeUsers", "chargeUsers.userId");
        }
        // 不在回收站
        builder.filter(QueryBuilders.termQuery("recycleType", NormalDeleteEnum.NORMAL.getKey()));
        // 私海客户
        if (Objects.isNull(reqVo.getCustomerQueryType())) {
            builder.filter(QueryBuilders.termQuery("customerStatus", CustomerStatusEnum.NORMAL.getValue()));
        } else {
            builder.filter(QueryBuilders.termsQuery("customerStatus", List.of(CustomerStatusEnum.NORMAL.getValue(),
                    CustomerStatusEnum.PUBLIC.getValue())));
        }
        ElasticSearchParamUtil.queryBaseOrg(builder, reqVo.getOrgId(), reqVo.getTenantId());

        List<Long> customerIds = CollUtil.isEmpty(reqVo.getCustomerIds()) ? Lists.newArrayList()
                : reqVo.getCustomerIds().stream().filter(Objects::nonNull).toList();
        if (CollUtil.isNotEmpty(customerIds)) {
            builder.filter(QueryBuilders.termsQuery("customerId", customerIds));
            return builder;
        }

        // 搜索框搜索
        keywordBuilder(builder, reqVo);
        return builder;
    }

    /**
     * 搜索框搜索
     *
     * @param builder 查询条件
     * @param reqVo   请求参数
     */
    private void keywordBuilder(BoolQueryBuilder builder, CustomerOrderExternalReqVo reqVo) {
        if (StringUtils.isBlank(reqVo.getKeyword())) {
            return;
        }
        BoolQueryBuilder keywordBuilder = ObjectUtil.equals(reqVo.getCustomerQueryType(), NumberConstants.ONE) ?
                QueryBuilders.boolQuery().should(ElasticSearchParamUtil.queryAnalyzer("customerName", reqVo.getKeyword()))
                        .should(ElasticSearchParamUtil.queryAnalyzerWildcard("customerName", reqVo.getKeyword())) : QueryBuilders.boolQuery()
                .should(ElasticSearchParamUtil.queryLike("customerCode", reqVo.getKeyword()))
                .should(ElasticSearchParamUtil.queryAnalyzer("customerName", reqVo.getKeyword()))
                .should(ElasticSearchParamUtil.queryAnalyzerWildcard("customerName", reqVo.getKeyword()))
                .should(ElasticSearchParamUtil.queryLike("countryName", reqVo.getKeyword()))
                .should(QueryBuilders.nestedQuery("contacts",
                        QueryBuilders.boolQuery()
                                .should(ElasticSearchParamUtil.queryAnalyzer("contacts.contactName", reqVo.getKeyword()))
                                .should(ElasticSearchParamUtil.queryAnalyzerWildcard("contacts.contactName", reqVo.getKeyword()))
                                .should(ElasticSearchParamUtil.queryLike("contacts.commonMail", reqVo.getKeyword()))
                                .should(ElasticSearchParamUtil.queryLike("contacts.alternativeMail", reqVo.getKeyword())),
                        ScoreMode.None))
                .should(QueryBuilders.nestedQuery("chargeUsers",
                        QueryBuilders.boolQuery()
                                .should(ElasticSearchParamUtil.queryLike("chargeUsers.userName", reqVo.getKeyword())),
                        ScoreMode.None));
        // 至少一个条件匹配
        keywordBuilder.minimumShouldMatch(1);
        builder.filter(keywordBuilder);
    }
}
