package com.huake.erp.crm.service.es;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.vo.req.CrmCustomerConflictReqVo;
import org.elasticsearch.index.query.QueryBuilders;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * 冲突查询漏斗es查询服务类
 *
 * @author heyangyang
 * @since 2025-10-23
 */

@Service
public class CrmConflictFunnelEsService {

    @Resource
    private CrmConflictEsService crmConflictEsService;
    @Resource
    private CrmCommonEsService crmCommonEsService;

    /**
     * 查询所有用户id
     *
     * @param reqVo      冲突查询条件
     * @param fuzzyMatch 是否使用关键字匹配数据
     * @return 用户id
     */
    public List<String> selectPrivateUserId(CrmCustomerConflictReqVo reqVo, Boolean fuzzyMatch) {
        NativeSearchQueryBuilder queryBuilder = crmConflictEsService.setBoolQueryParam(reqVo);
        // 直接在现有的查询上追加条件
        queryBuilder.withQuery(QueryBuilders.boolQuery()
                .must(queryBuilder.build().getQuery())
                .filter(QueryBuilders.termQuery(ColumnUtil.getFieldName(CrmCustomerBase::getCustomerStatus), CustomerStatusEnum.NORMAL.getValue())));

        return crmCommonEsService.baseNestedFunnel(queryBuilder, reqVo,
                CrmEsConstant.CUSTOMER_CHANGER_USER_NAME, CrmEsConstant.CUSTOMER_CHANGER_USER_FIELD_NAME, CrmEsConstant.CUSTOMER_CHANGER_USER, fuzzyMatch);
    }

    /**
     * 冲突查询漏斗-公海部门
     *
     * @param reqVo      查询条件
     * @param fuzzyMatch 是否模糊匹配
     * @return 公海部门
     */
    public List<String> selectOpenDeptId(CrmCustomerConflictReqVo reqVo, Boolean fuzzyMatch) {
        NativeSearchQueryBuilder queryBuilder = crmConflictEsService.setBoolQueryParam(reqVo);
        // 直接在现有的查询上追加条件
        queryBuilder.withQuery(QueryBuilders.boolQuery()
                .must(queryBuilder.build().getQuery())
                .filter(QueryBuilders.termQuery(ColumnUtil.getFieldName(CrmCustomerBase::getCustomerStatus), CustomerStatusEnum.PUBLIC.getValue())));

        return crmCommonEsService.baseNestedFunnel(queryBuilder, reqVo,
                CrmEsConstant.CUSTOMER_DEPT_NAME, CrmEsConstant.CUSTOMER_DEPT_FIELD_NAME, CrmEsConstant.CUSTOMER_DEPT, fuzzyMatch);
    }

    /**
     * 冲突查询漏斗-静默客户+ 黑名单客户 数量
     *
     * @param reqVo              查询条件
     * @param fuzzyMatch         是否模糊匹配
     * @param existsOpenCustomer 是否存在公海客户
     * @return 公海客户数量
     */
    public Integer countOtherCustomerCount(CrmCustomerConflictReqVo reqVo, Boolean fuzzyMatch, boolean existsOpenCustomer) {
        NativeSearchQueryBuilder queryBuilder = crmConflictEsService.setBoolQueryParam(reqVo);
        ArrayList<Integer> customerStatusList = Lists.newArrayList(CustomerStatusEnum.CUSTOMER_POOL.getValue(), CustomerStatusEnum.BLACK_LIST.getValue());
        if (existsOpenCustomer) {
            customerStatusList.add(CustomerStatusEnum.PUBLIC.getValue());
        }
        // 直接在现有的查询上追加条件
        queryBuilder.withQuery(QueryBuilders.boolQuery()
                .must(queryBuilder.build().getQuery())
                .filter(QueryBuilders.termsQuery(ColumnUtil.getFieldName(CrmCustomerBase::getCustomerStatus), customerStatusList)));
        List<String> customerInfoList = crmCommonEsService.baseFunnel(queryBuilder, reqVo, CrmEsConstant.CUSTOMER_SOURCE_NAME, fuzzyMatch);
        return customerInfoList.size();

    }


    /**
     * 冲突查询漏斗-跟进状态
     *
     * @param reqVo 冲突查询条件
     * @return 冲突查询结果
     */
    public Page<String> funnelTraceStatus(CrmCustomerConflictReqVo reqVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(reqVo, fuzzyMatch, CrmEsConstant.CUSTOMER_TRACE_STATUS);
    }

    /**
     * 通用漏斗查询方法
     *
     * @param reqVo         冲突查询条件
     * @param fuzzyMatch    是否模糊匹配
     * @param fieldConstant ES字段常量
     * @return 分页结果
     */
    private Page<String> commonFunnelQuery(CrmCustomerConflictReqVo reqVo,
                                           Boolean fuzzyMatch,
                                           String fieldConstant) {
        NativeSearchQueryBuilder queryBuilder = crmConflictEsService.setBoolQueryParam(reqVo);
        List<String> list = crmCommonEsService.baseFunnel(queryBuilder, reqVo, fieldConstant, fuzzyMatch);
        return PageUtil.getPage(list, reqVo.getPageNum(), reqVo.getPageSize());
    }
}