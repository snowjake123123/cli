package com.huake.erp.crm.service.es;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.springframework.data.elasticsearch.core.query.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 冲突查询漏斗es服务类
 *
 * @author heyangyang
 * @since 2025-10-23
 */

@Service
public class CrmMonitorFunnelEsService {

    @Resource
    private CrmMonitorEsService crmMonitorEsService;
    @Resource
    private CrmCommonEsService crmCommonEsService;

    public List<String> selectPrivateAndOpenUserId(CrmCustomerBaseDynamicDataPageSelVo queryVo, Boolean fuzzyMatch) {
        crmMonitorEsService.setOpenRange(queryVo);
        NativeSearchQueryBuilder nativeSearchQueryBuilder = crmMonitorEsService.setBoolQueryParam(queryVo);

        // 1. 获取已有的查询条件
        NativeSearchQuery existingQuery = nativeSearchQueryBuilder.build();
        QueryBuilder existingBoolQuery = existingQuery.getQuery();

        // 2. 构建分管人查询条件
        BoolQueryBuilder privateBoolQueryBuilder = crmMonitorEsService.buildPrivateQuery(queryVo);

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
     * 我的收藏查询部门信息
     *
     * @param queryVo    筛选参数
     * @param fuzzyMatch 是否模糊匹配
     * @return
     */
    public List<String> selectOpenDeptId(CrmCustomerBaseDynamicDataPageSelVo queryVo, Boolean fuzzyMatch) {
        crmMonitorEsService.setOpenRange(queryVo);
        NativeSearchQueryBuilder queryBuilder = crmMonitorEsService.setBoolQueryParam(queryVo);
        // 直接在现有的查询上追加条件
        queryBuilder.withQuery(QueryBuilders.boolQuery()
                .must(queryBuilder.build().getQuery())
                .filter(QueryBuilders.termQuery(ColumnUtil.getFieldName(CrmCustomerBase::getCustomerStatus), CustomerStatusEnum.PUBLIC.getValue())));

        return crmCommonEsService.baseNestedFunnel(queryBuilder, queryVo,
                CrmEsConstant.CUSTOMER_DEPT_NAME, CrmEsConstant.CUSTOMER_DEPT_FIELD_NAME, CrmEsConstant.CUSTOMER_DEPT, fuzzyMatch);
    }

    /**
     * 获取冲突查询客户数量
     *
     * @param queryVo 筛选参数
     * @return 客户数量
     */
    public Integer countOtherCustomerCount(CrmCustomerBaseDynamicDataPageSelVo queryVo, Boolean fuzzyMatch) {
        crmMonitorEsService.setOpenRange(queryVo);
        NativeSearchQueryBuilder nativeSearchQueryBuilder = crmMonitorEsService.setBoolQueryParam(queryVo);

        // 1. 获取已有的查询条件
        NativeSearchQuery existingQuery = nativeSearchQueryBuilder.build();
        QueryBuilder existingBoolQuery = existingQuery.getQuery();

        // 2. 构建分管人查询条件
        BoolQueryBuilder otherBoolQueryBuilder = QueryBuilders.boolQuery();
        otherBoolQueryBuilder.filter(QueryBuilders.termsQuery("customerStatus", CollUtil.toList(CustomerStatusEnum.CUSTOMER_POOL.getValue(), CustomerStatusEnum.PUBLIC.getValue())));

        // 3. 创建一个新的 BoolQuery，将已有的查询条件和分管人条件组合起来
        BoolQueryBuilder newBoolQuery = QueryBuilders.boolQuery();
        if (existingBoolQuery != null) {
            newBoolQuery.must(existingBoolQuery); // 保留原有的所有查询条件
        }
        newBoolQuery.must(otherBoolQueryBuilder); // 添加分管人查询条件

        // 4. 将新的查询条件设置回构建器
        nativeSearchQueryBuilder.withQuery(newBoolQuery);

        List<String> customerInfoList = crmCommonEsService.baseFunnel(nativeSearchQueryBuilder, queryVo, CrmEsConstant.CUSTOMER_SOURCE_NAME, fuzzyMatch);
        return customerInfoList.size();
    }

    /**
     * 获取冲突查询客户标签信息
     *
     * @param queryVo 筛选参数
     * @return 客户标签信息
     */
    public Page<String> funnelCustomerTagName(CrmCustomerBaseDynamicDataPageSelVo queryVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(queryVo, fuzzyMatch, CrmEsConstant.CUSTOMER_TAG_NAME);
    }

    /**
     * 获取冲突查询客户来源信息
     *
     * @param crmCustomerBaseDynamicDataPageSelVo 查询参数
     * @return 客户来源信息
     */
    public Page<String> funnelSource(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBaseDynamicDataPageSelVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmCustomerBaseDynamicDataPageSelVo, fuzzyMatch, CrmEsConstant.CUSTOMER_SOURCE_NAME);
    }

    /**
     * 获取冲突查询客户类型信息
     *
     * @param crmCustomerBaseDynamicDataPageSelVo 筛选参数
     * @return 客户类型信息
     */
    public Page<String> funnelTraceStatus(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBaseDynamicDataPageSelVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmCustomerBaseDynamicDataPageSelVo, fuzzyMatch, CrmEsConstant.CUSTOMER_TRACE_STATUS);
    }

    public Page<String> funnelBusinessType(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBaseDynamicDataPageSelVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmCustomerBaseDynamicDataPageSelVo, fuzzyMatch, CrmEsConstant.CUSTOMER_BUSINESS_TYPE_NAME);
    }

    /**
     * 通用漏斗查询方法
     *
     * @param queryVo       查询参数
     * @param fuzzyMatch    是否模糊匹配
     * @param fieldConstant ES字段常量
     * @return 分页结果
     */
    private Page<String> commonFunnelQuery(CrmCustomerBaseDynamicDataPageSelVo queryVo,
                                           Boolean fuzzyMatch,
                                           String fieldConstant) {
        crmMonitorEsService.setOpenRange(queryVo);
        NativeSearchQueryBuilder queryBuilder = crmMonitorEsService.setBoolQueryParam(queryVo);
        List<String> list = crmCommonEsService.baseFunnel(queryBuilder, queryVo, fieldConstant, fuzzyMatch);
        return PageUtil.getPage(list, queryVo.getPageNum(), queryVo.getPageSize());
    }
}
