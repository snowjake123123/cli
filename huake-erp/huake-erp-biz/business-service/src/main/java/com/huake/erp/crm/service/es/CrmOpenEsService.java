package com.huake.erp.crm.service.es;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.enums.CustomerDateTypeEnum;
import com.huake.erp.crm.enums.CustomerFilterRangeTypeEnum;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.util.ElasticSearchFunnelUtil;
import com.huake.erp.crm.util.ElasticSearchParamUtil;
import com.huake.erp.crm.util.ElasticSearchSortUtil;
import com.huake.erp.crm.util.ElasticSearchUtils;
import com.huake.erp.crm.vo.req.CrmOpenPoolQueryReqVo;
import com.huake.erp.crm.vo.resp.CrmChargeUserEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.crm.vo.resp.CrmOpenPoolPageVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.lucene.search.join.ScoreMode;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.script.Script;
import org.elasticsearch.search.sort.SortBuilder;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.FetchSourceFilterBuilder;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.data.elasticsearch.core.query.ScriptField;
import org.springframework.data.elasticsearch.core.query.SourceFilter;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 公海池es服务
 *
 * @author lwk
 * @date 2024/05/28
 */
@Slf4j
@Service
public class CrmOpenEsService {
    @Resource
    private ElasticSearchUtils elasticSearchUtils;

    @Resource
    private CrmChargeUserEsService crmChargeUserEsService;

    /**
     * 私海列表es查询
     *
     * @param pageQueryParam 查询条件
     * @return {@link Page }<{@link CrmCustomerListVo }>
     */
    public Page<CrmOpenPoolPageVo> pageCustomerFromEs(CrmOpenPoolQueryReqVo pageQueryParam, Page<CrmOpenPoolPageVo> page) {
        NativeSearchQueryBuilder queryBuilder = buildEsPageSearchQuery(pageQueryParam);
        // 分页
        PageRequest pageRequest = PageRequest.of((int) (page.getCurrent() - 1), (int) page.getSize());
        queryBuilder.withPageable(pageRequest);

        // 默认联系时间倒叙
        List<SortBuilder<?>> sort = ElasticSearchSortUtil.openSort(pageQueryParam.getContactDataSort(),
                pageQueryParam.getCreateDateSort(), null, pageQueryParam.getReleaseDataSort());
        queryBuilder.withSorts(sort);

        NativeSearchQuery query = queryBuilder.withTrackTotalHits(Boolean.TRUE).build();

        SearchHits<CrmCustomerBaseEsVo> searchHits = elasticSearchUtils.search(query, CrmCustomerBaseEsVo.class, pageQueryParam.getOrgId());
        List<CrmOpenPoolPageVo> list = searchHits.getSearchHits().stream().map(s -> {
            CrmOpenPoolPageVo crmOpenPoolPageVo = new CrmOpenPoolPageVo();
            BeanUtils.copyProperties(s.getContent(), crmOpenPoolPageVo);
            crmOpenPoolPageVo.setRealName(s.getContent().getLastChargeUserName());
            // 设置最后分管人
            List<CrmChargeUserEsVo> chargeUsers = s.getContent().getChargeUsers();
            if (CollUtil.isNotEmpty(chargeUsers)) {
                crmOpenPoolPageVo.setUserId(chargeUsers.get(NumberConstants.ZERO).getUserId());
            }
            return crmOpenPoolPageVo;
        }).collect(Collectors.toList());
        Page<CrmOpenPoolPageVo> result = new Page<>(page.getCurrent(), page.getSize(), searchHits.getTotalHits());
        result.setRecords(list);
        return result;
    }

    /**
     * 获取公海池用户id
     *
     * @param userIds 用户id集合
     * @return 用户id集合
     */
    public List<Long> getOpenUserIds(List<Long> userIds, SecurityUserInfo user) {
        // 多条件构建
        BoolQueryBuilder boolQueryBuilder = QueryBuilders.boolQuery();

        ElasticSearchParamUtil.queryBaseOrg(boolQueryBuilder, user.getOrgId(), user.getTenantId());
        // 公海客户查询
        boolQueryBuilder.filter(QueryBuilders.termQuery("customerStatus", CustomerStatusEnum.PUBLIC.getValue()));
        // 不在回收站
        boolQueryBuilder.filter(QueryBuilders.termQuery("recycleType", NormalDeleteEnum.NORMAL.getKey()));
        // 根据分管人检索
        if (CollUtil.isNotEmpty(userIds)) {
            boolQueryBuilder.filter(QueryBuilders.nestedQuery("chargeUsers",
                    QueryBuilders.termsQuery("chargeUsers.userId", userIds), ScoreMode.None));
        }
        return crmChargeUserEsService.chargeUsers(boolQueryBuilder, user.getOrgId());
    }

    /**
     * 构建es分页查询条件
     *
     * @param pageQueryParam
     * @return {@link NativeSearchQuery }
     */
    public NativeSearchQueryBuilder buildEsPageSearchQuery(CrmOpenPoolQueryReqVo pageQueryParam) {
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
        if (CollUtil.isNotEmpty(pageQueryParam.getCustomerIds())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("customerId", pageQueryParam.getCustomerIds()));
        }
        // 客户状态
        boolQueryBuilder.filter(QueryBuilders.termQuery("customerStatus", NumberConstants.ONE));
        // 回收站类型
        boolQueryBuilder.filter(QueryBuilders.termQuery("recycleType", NumberConstants.ZERO));
        // 交易状态
        if (CollUtil.isNotEmpty(pageQueryParam.getDealStatusList())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("dealStatus", pageQueryParam.getDealStatusList()));
        }
        timeSearchCondition(boolQueryBuilder, pageQueryParam);
        // 高级搜索联系时间双段筛选（rangeType换算幂等兜底，ES列表与漏斗共用本入口）
        CustomerFilterRangeTypeEnum.resolvePeriod(pageQueryParam.getContactTimeFilter());
        ElasticSearchParamUtil.contactPeriodFilter(boolQueryBuilder, pageQueryParam.getContactTimeFilter());

        // 客户等级
        if (CollUtil.isNotEmpty(pageQueryParam.getCustomerLevelList())) {
            boolQueryBuilder.filter(QueryBuilders.termsQuery("customerLevel", pageQueryParam.getCustomerLevelList()));
        }
        // 是否监管客户
        if (Objects.nonNull(pageQueryParam.getHasSupervise())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("hasSupervise", pageQueryParam.getHasSupervise()));
        }
        // 是否红旗客户
        if (Objects.nonNull(pageQueryParam.getHasRed())) {
            boolQueryBuilder.filter(QueryBuilders.termQuery("hasRed", pageQueryParam.getHasRed()));
        }
        // 业务类型
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getBusinessTypeList(), CrmCustomerBaseEsVo::getBusinessTypeName);
        // 原分管人
        ElasticSearchFunnelUtil.collNullNestedLongHandler(boolQueryBuilder, pageQueryParam.getChargeUserIds(), CrmEsConstant.CUSTOMER_CHANGER_USER, CrmEsConstant.CUSTOMER_CHANGER_USER_FIELD_NAME);
        // 部门筛选
        ElasticSearchFunnelUtil.collNullNestedLongHandler(boolQueryBuilder, pageQueryParam.getDeptIds(), CrmEsConstant.CUSTOMER_DEPT, CrmEsConstant.CUSTOMER_DEPT_FIELD_NAME);
        // 客户来源
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getCustomerSourceList(), CrmCustomerBaseEsVo::getCustomerSourceName);
        // 客户类型
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getCustomerTypeList(), CrmCustomerBaseEsVo::getCustomerTypeName);
        // 跟进状态
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getTraceStatusList(), CrmCustomerBaseEsVo::getTraceStatusName);
        // 星级标签
        ElasticSearchFunnelUtil.collNullStrHandler(boolQueryBuilder, pageQueryParam.getStarLevelList(), CrmCustomerBaseEsVo::getStarLevelName);
        // 客户标签
        ElasticSearchFunnelUtil.collNullNestedStrHandler(boolQueryBuilder,
                pageQueryParam.getCustomerTagList(), CrmEsConstant.CUSTOMER_TAGS, CrmEsConstant.CUSTOMER_TAG_FIELD_NAME);
        // 设置源字段过滤
        SourceFilter sourceFilter = new FetchSourceFilterBuilder().withIncludes(CrmEsConstant.OPEN_INCLUDE_FIELDS).build();
        // 取出最后分管人的名称
        Script script = new Script(Script.DEFAULT_SCRIPT_TYPE, Script.DEFAULT_SCRIPT_LANG,
                """
                            if(params._source.chargeUsers!=null && params._source.chargeUsers.length > 0){
                              for(def user : params._source.chargeUsers) {
                                  if(user.isLastPersonCharge) {
                                      return user.userName;
                                  }
                              }
                            }
                            return null;
                        """, Collections.emptyMap());
        ScriptField scriptField = new ScriptField("lastChargeUserName", script);
        return new NativeSearchQueryBuilder()
                .withSourceFilter(sourceFilter)
                .withScriptField(scriptField)
                .withQuery(boolQueryBuilder);
    }

    /**
     * 时间查询条件
     *
     * @param boolQueryBuilder 查询条件
     * @param pageQueryParam   查询参数
     */
    private void timeSearchCondition(BoolQueryBuilder boolQueryBuilder, CrmOpenPoolQueryReqVo pageQueryParam) {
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
        // 释放时间
        if (CustomerDateTypeEnum.isRelease(pageQueryParam.getDateType())) {
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateGte("releaseTime", pageQueryParam.getStartDate()));
            boolQueryBuilder.filter(ElasticSearchParamUtil.queryDateLt("releaseTime", pageQueryParam.getEndDate()));
        }

    }
}
