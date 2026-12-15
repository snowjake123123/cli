package com.huake.erp.crm.service.es;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.BooleanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.util.ElasticSearchFunnelUtil;
import com.huake.erp.crm.util.ElasticSearchParamUtil;
import com.huake.erp.crm.util.ElasticSearchSortUtil;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.req.CrmChatPageReqVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserEsVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.crm.vo.resp.CrmChatPageRespVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerDeptEsVo;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import org.apache.lucene.search.join.ScoreMode;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.NestedQueryBuilder;
import org.elasticsearch.index.query.QueryBuilder;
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
 * WhatsApp联系人es查询服务类
 *
 * @author heyangyang
 * @since 2025-12-02
 */

@Service
public class CrmChatEsService {

    @Resource
    private EsDataScopeService esDataScopeService;
    @Resource
    private ElasticSearchUtils elasticSearchUtils;

    /**
     * 分页数据处理
     *
     * @param reqVo 请求参数
     * @return 返回查询到的结果
     */
    public Page<CrmChatPageRespVo> page(CrmChatPageReqVo reqVo) {
        // 分页
        PageRequest pageRequest = PageRequest.of(reqVo.getPageNum() - NumberConstants.ONE, reqVo.getPageSize());

        // 排序
        List<SortBuilder<?>> sort = getSort(reqVo.getCustomerIdSort());

        // 设置源字段过滤
        SourceFilter sourceFilter = new FetchSourceFilterBuilder().withIncludes(CrmEsConstant.CHAT_INCLUDE_FIELDS).build();

        // 查询条件设置
        NativeSearchQueryBuilder boolQueryBuilder = setBoolQueryParam(reqVo);

        // 添加分管人权限过滤
        addChargeUserParam(boolQueryBuilder, reqVo);

        // 添加分管人查询条件
        NativeSearchQuery query = boolQueryBuilder
                .withSourceFilter(sourceFilter)
                .withPageable(pageRequest)
                .withSorts(sort)
                .withTrackTotalHits(Boolean.TRUE)
                .build();
        SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(query, CrmCustomerBaseEsVo.class, reqVo.getOrgId());
        // 全部数据返回
        List<CrmChatPageRespVo> list = searchHits.getSearchHits().stream().map(s -> {
            CrmChatPageRespVo chatPageRespVo = new CrmChatPageRespVo();
            BeanUtils.copyProperties(s.getContent(), chatPageRespVo);

            // 设置分管人
            List<CrmChargeUserEsVo> chargeUsers = s.getContent().getChargeUsers();
            if (CollUtil.isNotEmpty(chargeUsers)) {
                List<CrmChargeUserVo> crmChargeUserVos = Lists.newArrayList();
                for (CrmChargeUserEsVo chargeUser : chargeUsers) {
                    if (BooleanUtil.isTrue(chargeUser.getIsLastPersonCharge())) {
                        continue;
                    }
                    CrmChargeUserVo userVo = BeanUtil.copyProperties(chargeUser, CrmChargeUserVo.class, "followedUpReasonI18n");
                    userVo.setRealName(chargeUser.getUserName());
                    crmChargeUserVos.add(userVo);
                }
                chatPageRespVo.setChargeUsers(crmChargeUserVos);
            }
            // 设置部门id
            List<CrmCustomerDeptEsVo> depts = s.getContent().getDepts();
            if (CollUtil.isNotEmpty(depts)) {
                chatPageRespVo.setDeptIds(depts.stream().filter(Objects::nonNull).map(CrmCustomerDeptEsVo::getDeptId).toList());
            }
            return chatPageRespVo;
        }).toList();
        Page<CrmChatPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize(), searchHits.getTotalHits());
        page.setRecords(list);
        return page;
    }

    /**
     * 添加分管人/部门查询条件
     *
     * @param boolQueryBuilder 查询条件
     * @param reqVo            请求参数
     */
    public void addChargeUserParam(NativeSearchQueryBuilder boolQueryBuilder, CrmChatPageReqVo reqVo) {
        // 1. 获取已有的查询条件
        NativeSearchQuery existingQuery = boolQueryBuilder.build();
        QueryBuilder existingBoolQuery = existingQuery.getQuery();

        // 2. 构建分管人查询条件
        BoolQueryBuilder chargeUserQueryBuilder = QueryBuilders.boolQuery();
        chargeUserParam(chargeUserQueryBuilder, reqVo);

        // 3. 创建一个新的 BoolQuery，将已有的查询条件和分管人条件组合起来
        BoolQueryBuilder newBoolQuery = QueryBuilders.boolQuery();
        if (existingBoolQuery != null) {
            newBoolQuery.must(existingBoolQuery); // 保留原有的所有查询条件
        }
        newBoolQuery.must(chargeUserQueryBuilder); // 添加分管人查询条件

        // 4. 将新的查询条件设置回构建器
        boolQueryBuilder.withQuery(newBoolQuery);
    }

    /**
     * 构建私海+or+公海+or+静默客户的各自的查询条件
     *
     * @param boolQueryBuilder 查询条件
     */
    public void chargeUserParam(BoolQueryBuilder boolQueryBuilder, CrmChatPageReqVo reqVo) {
        // 私海客户
        BoolQueryBuilder privateBoolQueryBuilder = buildPrivateQuery(reqVo);
        // 公海客户
        BoolQueryBuilder openBoolQueryBuilder = buildOpenQuery(reqVo);
        BoolQueryBuilder should = QueryBuilders.boolQuery();
        if (privateBoolQueryBuilder.hasClauses()) {
            should.should(privateBoolQueryBuilder);
        }
        if (openBoolQueryBuilder.hasClauses()) {
            should.should(openBoolQueryBuilder);
        }
        if (should.hasClauses()) {
            should.minimumShouldMatch(NumberConstants.ONE);
            boolQueryBuilder.filter(should);
        }
    }

    /**
     * 私海客户
     *
     * @return {@link BoolQueryBuilder }
     */
    public BoolQueryBuilder buildPrivateQuery(CrmChatPageReqVo reqVo) {
        // 根据用户以及部门的漏斗筛选
        BoolQueryBuilder privateBoolQueryBuilder = QueryBuilders.boolQuery();
        privateBoolQueryBuilder.filter(QueryBuilders.termQuery("customerStatus", NumberConstants.ZERO));
        // 分管人嵌套查询
        BoolQueryBuilder chargeBboolQueryBuilder = QueryBuilders.boolQuery();
        if (CollUtil.isNotEmpty(reqVo.getUserIds())) {
            chargeBboolQueryBuilder.filter(QueryBuilders.termsQuery("chargeUsers.userId", reqVo.getUserIds()));
        }
        esDataScopeService.handleDataScope(chargeBboolQueryBuilder, "", "chargeUsers.userId");
        // 如果没有查询条件则不拼接，如果有再拼接
        if (chargeBboolQueryBuilder.hasClauses()) {
            NestedQueryBuilder chargeUsersNestedQueryBuilder = QueryBuilders.nestedQuery("chargeUsers", chargeBboolQueryBuilder, ScoreMode.None);
            privateBoolQueryBuilder.filter(chargeUsersNestedQueryBuilder);
        }
        return privateBoolQueryBuilder;
    }

    /**
     * 公海客户
     *
     * @param reqVo 查询提哦啊见
     * @return {@link BoolQueryBuilder }
     */
    public BoolQueryBuilder buildOpenQuery(CrmChatPageReqVo reqVo) {
        BoolQueryBuilder openBoolQueryBuilder = QueryBuilders.boolQuery();
        if (CollUtil.isNotEmpty(reqVo.getUserIds()) && !reqVo.getUserIds().contains(NullDefaultConstants.NULL_LONG)) {
            return openBoolQueryBuilder;
        }
        openBoolQueryBuilder.filter(QueryBuilders.termQuery("customerStatus", NumberConstants.ONE));
        // 部门过滤
        ElasticSearchFunnelUtil.collNullNestedLongHandler(openBoolQueryBuilder,
                reqVo.getDeptIds(), CrmEsConstant.CUSTOMER_DEPT, CrmEsConstant.CUSTOMER_DEPT_FIELD_NAME);
        return openBoolQueryBuilder;
    }

    /**
     * 构建查询条件
     *
     * @param reqVo 请求参数
     * @return 查询条件
     */
    public NativeSearchQueryBuilder setBoolQueryParam(CrmChatPageReqVo reqVo) {
        NativeSearchQueryBuilder nativeSearchQueryBuilder = new NativeSearchQueryBuilder();
        BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery();
        // 客户所在位置0:私海，1:公海，2:静默客户，3:黑名单
        if (CollUtil.isNotEmpty(reqVo.getCustomerStatuses())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("customerStatus", reqVo.getCustomerStatuses()));
        }
        // 组织 + 租户id
        ElasticSearchParamUtil.queryBaseOrg(boolQueryBuilder, reqVo.getOrgId(), reqVo.getTenantId());
        // 不在回收站
        boolQueryBuilder.filter(QueryBuilders.termQuery("recycleType", NormalDeleteEnum.NORMAL.getKey()));
        return nativeSearchQueryBuilder.withQuery(boolQueryBuilder);
    }

    /**
     * 获取排序
     *
     * @param customerIdListSort 主键排序
     * @return 排序后的查询条件
     */
    private List<SortBuilder<?>> getSort(List<Long> customerIdListSort) {
        List<SortBuilder<?>> sortBuilders = ElasticSearchSortUtil.customerIdAscSort(customerIdListSort);
        sortBuilders.addAll(ElasticSearchSortUtil.sort(null, null, null));
        return sortBuilders;
    }
}
