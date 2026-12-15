package com.huake.erp.crm.service.es;

import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.vo.req.CrmChatPageReqVo;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * es漏斗查询服务类
 *
 * @author heyangyang
 * @since 2025-12-03
 */

@Service
public class CrmChatFunnelEsService {

    @Resource
    private CrmChatEsService crmChatEsService;
    @Resource
    private CrmCommonEsService crmCommonEsService;

    /**
     * 获取私海客户分管人信息
     *
     * @param queryVo      请求参数
     * @param fuzzyMatch 是否模糊匹配
     * @return 部门信息
     */
    public List<String> selectPrivateUserId(CrmChatPageReqVo queryVo, Boolean fuzzyMatch) {
        NativeSearchQueryBuilder nativeSearchQueryBuilder = crmChatEsService.setBoolQueryParam(queryVo);
        // 1. 获取已有的查询条件
        NativeSearchQuery existingQuery = nativeSearchQueryBuilder.build();
        QueryBuilder existingBoolQuery = existingQuery.getQuery();

        // 2. 构建分管人查询条件
        BoolQueryBuilder privateBoolQueryBuilder = crmChatEsService.buildPrivateQuery(queryVo);

        BoolQueryBuilder should = QueryBuilders.boolQuery().should(privateBoolQueryBuilder);

        // 4. 创建一个新的 BoolQuery，将已有的查询条件和分管人条件组合起来
        BoolQueryBuilder newBoolQuery = QueryBuilders.boolQuery();
        if (existingBoolQuery != null) {
            newBoolQuery.must(existingBoolQuery); // 保留原有的所有查询条件
        }
        newBoolQuery.must(should); // 添加分管人查询条件

        // 4. 将新的查询条件设置回构建器
        nativeSearchQueryBuilder.withQuery(newBoolQuery);

        return crmCommonEsService.baseNestedFunnel(nativeSearchQueryBuilder, queryVo,
                CrmEsConstant.CUSTOMER_CHANGER_USER_NAME, CrmEsConstant.CUSTOMER_CHANGER_USER_FIELD_NAME, CrmEsConstant.CUSTOMER_CHANGER_USER, fuzzyMatch);
    }

    /**
     * 获取静默客户以及黑名单的数据
     *
     * @param queryVo      获取部门参数
     * @param fuzzyMatch 是否模糊匹配
     * @return 部门信息
     */
    public Integer countOtherCustomerCount(CrmChatPageReqVo queryVo, boolean fuzzyMatch) {
        NativeSearchQueryBuilder nativeSearchQueryBuilder = crmChatEsService.setBoolQueryParam(queryVo);

        // 1. 获取已有的查询条件
        NativeSearchQuery existingQuery = nativeSearchQueryBuilder.build();
        QueryBuilder existingBoolQuery = existingQuery.getQuery();

        // 2. 构建分管人查询条件
        BoolQueryBuilder chargeUserQueryBuilder = crmChatEsService.buildOpenQuery(queryVo);

        // 3. 创建一个新的 BoolQuery，将已有的查询条件和分管人条件组合起来
        BoolQueryBuilder newBoolQuery = QueryBuilders.boolQuery();
        if (existingBoolQuery != null) {
            newBoolQuery.must(existingBoolQuery); // 保留原有的所有查询条件
        }
        newBoolQuery.must(chargeUserQueryBuilder); // 添加分管人查询条件

        // 4. 将新的查询条件设置回构建器
        nativeSearchQueryBuilder.withQuery(newBoolQuery);

        List<String> customerInfoList = crmCommonEsService.baseFunnel(nativeSearchQueryBuilder, queryVo, CrmEsConstant.CUSTOMER_SOURCE_NAME, fuzzyMatch);
        return customerInfoList.size();
    }

    /**
     * 获取公海客户部门信息
     *
     * @param queryVo      获取部门参数
     * @param fuzzyMatch 是否模糊匹配
     * @return 部门信息
     */
    public List<String> selectOpenDeptId(CrmChatPageReqVo queryVo, boolean fuzzyMatch) {
        NativeSearchQueryBuilder queryBuilder = crmChatEsService.setBoolQueryParam(queryVo);
        // 直接在现有的查询上追加条件
        queryBuilder.withQuery(QueryBuilders.boolQuery()
                .must(queryBuilder.build().getQuery())
                .filter(QueryBuilders.termQuery(ColumnUtil.getFieldName(CrmCustomerBase::getCustomerStatus), CustomerStatusEnum.PUBLIC.getValue())));

        return crmCommonEsService.baseNestedFunnel(queryBuilder, queryVo,
                CrmEsConstant.CUSTOMER_DEPT_NAME, CrmEsConstant.CUSTOMER_DEPT_FIELD_NAME, CrmEsConstant.CUSTOMER_DEPT, fuzzyMatch);
    }
}
