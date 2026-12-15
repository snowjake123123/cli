package com.huake.erp.crm.service.es;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.util.ElasticSearchParamUtil;
import com.huake.erp.crm.vo.req.CrmFollowUpRecordModulePageSelVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseEsVo;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import org.apache.lucene.search.join.ScoreMode;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.NestedQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 跟进记录漏斗筛选
 *
 * @author heyangyang
 * @since 2025-10-24
 */

@Service
public class CrmFollowUpRecordModuleFunnelEsService {

    @Resource
    private EsDataScopeService esDataScopeService;
    @Resource
    private CrmCommonEsService crmCommonEsService;

    /**
     * 跟进来源
     *
     * @param crmFollowUpRecordModulePageSelVo 查询条件
     * @return 客户来源
     */
    public Page<String> funnelSource(CrmFollowUpRecordModulePageSelVo crmFollowUpRecordModulePageSelVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmFollowUpRecordModulePageSelVo, fuzzyMatch, CrmEsConstant.CUSTOMER_SOURCE_NAME);
    }

    /**
     * 业务类型
     *
     * @param crmFollowUpRecordModulePageSelVo 筛选条件
     * @return 业务类型
     */
    public Page<String> funnelBusinessType(CrmFollowUpRecordModulePageSelVo crmFollowUpRecordModulePageSelVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmFollowUpRecordModulePageSelVo, fuzzyMatch, CrmEsConstant.CUSTOMER_BUSINESS_TYPE_NAME);
    }

    /**
     * 通用漏斗查询方法
     *
     * @param crmFollowUpRecordModulePageSelVo 查询条件
     * @param fuzzyMatch                       是否模糊匹配
     * @param fieldConstant                    ES字段常量
     * @return 分页结果
     */
    private Page<String> commonFunnelQuery(CrmFollowUpRecordModulePageSelVo crmFollowUpRecordModulePageSelVo,
                                           Boolean fuzzyMatch,
                                           String fieldConstant) {
        NativeSearchQueryBuilder queryBuilder = setCustomerBoolQueryParam(crmFollowUpRecordModulePageSelVo);
        // 公共方法查询
        List<String> list = crmCommonEsService.baseFunnel(queryBuilder, crmFollowUpRecordModulePageSelVo, fieldConstant, fuzzyMatch);
        return PageUtil.getPage(list, crmFollowUpRecordModulePageSelVo.getPageNum(), crmFollowUpRecordModulePageSelVo.getPageSize());
    }

    /**
     * 构建查询条件
     *
     * @param pageSelVo 查询条件
     * @return 构建好的查询条件
     */
    private NativeSearchQueryBuilder setCustomerBoolQueryParam(CrmFollowUpRecordModulePageSelVo pageSelVo) {
        NativeSearchQueryBuilder queryBuilder = new NativeSearchQueryBuilder();
        BoolQueryBuilder builder = QueryBuilders.boolQuery();
        // 私海客户
        BoolQueryBuilder privateBoolQueryBuilder = buildPrivateQuery(pageSelVo);
        // 公海客户
        BoolQueryBuilder openBoolQueryBuilder = buildOpenQuery(pageSelVo);
        BoolQueryBuilder otherBoolQueryBuilder = QueryBuilders.boolQuery();
        otherBoolQueryBuilder.filter(QueryBuilders.termsQuery(ColumnUtil.getFieldName(CrmCustomerBaseEsVo::getCustomerStatus),
                CollUtil.toList(CustomerStatusEnum.CUSTOMER_POOL.getValue(), CustomerStatusEnum.BLACK_LIST.getValue())));
        BoolQueryBuilder should = QueryBuilders.boolQuery().should(privateBoolQueryBuilder)
                .should(openBoolQueryBuilder).should(otherBoolQueryBuilder);
        builder.filter(should);
        // 组织 + 租户id
        ElasticSearchParamUtil.queryBaseOrg(builder, pageSelVo.getOrgId(), pageSelVo.getTenantId());
        // 日期查询
//        if (Objects.nonNull(pageSelVo.getStartDate())) {
//            builder.filter(ElasticSearchParamUtil.queryDateGte("createTime", pageSelVo.getStartDate()));
//        }
//        // 日期查询
//        if (Objects.nonNull(pageSelVo.getEndDate())) {
//            builder.filter(ElasticSearchParamUtil.queryDateLt("createTime", pageSelVo.getEndDate()));
//        }
        // 不在回收站
        builder.filter(QueryBuilders.termQuery(ColumnUtil.getFieldName(CrmCustomerBaseEsVo::getRecycleType), NormalDeleteEnum.NORMAL.getKey()));
        return queryBuilder.withQuery(builder);
    }


    /**
     * 公海条件构建
     *
     * @param pageSelVo 查询条件
     * @return 公海的构建条件
     */
    private BoolQueryBuilder buildOpenQuery(CrmFollowUpRecordModulePageSelVo pageSelVo) {
        BoolQueryBuilder openBoolQueryBuilder = QueryBuilders.boolQuery();
        openBoolQueryBuilder.filter(QueryBuilders.termQuery(ColumnUtil.getFieldName(CrmCustomerBaseEsVo::getCustomerStatus), CustomerStatusEnum.PUBLIC.getValue()));
        List<Long> deptIds = pageSelVo.getDeptIdsPermission();
        if (CollUtil.isNotEmpty(deptIds)) {
            openBoolQueryBuilder.filter(QueryBuilders.nestedQuery("depts",
                    QueryBuilders.termsQuery("depts.deptId", deptIds), ScoreMode.None));
        }
        return openBoolQueryBuilder;
    }

    /**
     * 私海客户构建
     *
     * @param pageSelVo 查询条件
     * @return 私海的构建条件
     */
    private BoolQueryBuilder buildPrivateQuery(CrmFollowUpRecordModulePageSelVo pageSelVo) {
        BoolQueryBuilder privateBoolQueryBuilder = QueryBuilders.boolQuery();
        privateBoolQueryBuilder.filter(QueryBuilders.termQuery(ColumnUtil.getFieldName(CrmCustomerBaseEsVo::getCustomerStatus), CustomerStatusEnum.NORMAL.getValue()));
        BoolQueryBuilder chargeBboolQueryBuilder = QueryBuilders.boolQuery();
        esDataScopeService.handleDataScope(chargeBboolQueryBuilder, "", "chargeUsers.userId");
        // 如果没有查询条件则不拼接，如果有再拼接
        if (chargeBboolQueryBuilder.hasClauses()) {
            NestedQueryBuilder chargeUsersNestedQueryBuilder = QueryBuilders.nestedQuery("chargeUsers", chargeBboolQueryBuilder, ScoreMode.None);
            privateBoolQueryBuilder.filter(chargeUsersNestedQueryBuilder);
        }
        return privateBoolQueryBuilder;
    }
}