package com.huake.erp.crm.service.es;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.vo.req.CrmCustomerPoolQueryReqVo;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 客户池漏斗筛选
 *
 * @author heyangyang
 * @since 2025-10-23
 */

@Service
public class CrmPoolFunnelEsService {

    @Resource
    private CrmPoolEsService crmPoolEsService;
    @Resource
    private CrmCommonEsService crmCommonEsService;

    /**
     * 跟进状态
     *
     * @param crmCustomerPoolQueryReqVo 查询参数
     * @return {@link Page }<{@link String }>
     */
    public Page<String> funnelTraceStatus(CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmCustomerPoolQueryReqVo, fuzzyMatch, CrmEsConstant.CUSTOMER_TRACE_STATUS);
    }

    /**
     * 客户标签
     *
     * @param crmCustomerPoolQueryReqVo 筛选参数
     * @return {@link Page }<{@link String }>
     */
    public Page<String> funnelCustomerTagName(CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo, Boolean fuzzyMatch) {
        return commonNestedFunnelQuery(crmCustomerPoolQueryReqVo, fuzzyMatch,
                CrmEsConstant.CUSTOMER_TAG_NAME, CrmEsConstant.CUSTOMER_TAG_FIELD_NAME, CrmEsConstant.CUSTOMER_TAGS);
    }

    /**
     * 客户业务类型
     *
     * @param crmCustomerPoolQueryReqVo 筛选参数
     * @return {@link Page }<{@link String }>
     */
    public Page<String> funnelBusinessType(CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmCustomerPoolQueryReqVo, fuzzyMatch, CrmEsConstant.CUSTOMER_BUSINESS_TYPE_NAME);
    }

    /**
     * 客户业务类型
     *
     * @param crmCustomerPoolQueryReqVo 筛选参数
     * @return {@link Page }<{@link String }>
     */
    public Page<String> funnelSource(CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmCustomerPoolQueryReqVo, fuzzyMatch, CrmEsConstant.CUSTOMER_SOURCE_NAME);
    }

    /**
     * 通用漏斗查询方法
     *
     * @param crmCustomerPoolQueryReqVo 查询参数
     * @param fuzzyMatch                是否模糊匹配
     * @param fieldConstant             ES字段常量
     * @return 分页结果
     */
    private Page<String> commonFunnelQuery(CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo,
                                           Boolean fuzzyMatch,
                                           String fieldConstant) {
        NativeSearchQueryBuilder queryBuilder = crmPoolEsService.buildEsPageSearchQuery(crmCustomerPoolQueryReqVo);
        List<String> list = crmCommonEsService.baseFunnel(queryBuilder, crmCustomerPoolQueryReqVo, fieldConstant, fuzzyMatch);
        return PageUtil.getPage(list, crmCustomerPoolQueryReqVo.getPageNum(), crmCustomerPoolQueryReqVo.getPageSize());
    }

    /**
     * 通用嵌套漏斗查询方法
     *
     * @param crmCustomerPoolQueryReqVo 查询参数
     * @param fuzzyMatch                是否模糊匹配
     * @param nameConstant              名称常量
     * @param fieldConstant             字段常量
     * @param tagsConstant              标签常量
     * @return 分页结果
     */
    private Page<String> commonNestedFunnelQuery(CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo,
                                                 Boolean fuzzyMatch,
                                                 String nameConstant,
                                                 String fieldConstant,
                                                 String tagsConstant) {
        NativeSearchQueryBuilder queryBuilder = crmPoolEsService.buildEsPageSearchQuery(crmCustomerPoolQueryReqVo);
        // 公共方法查询
        List<String> tagNameList = crmCommonEsService.baseNestedFunnel(queryBuilder, crmCustomerPoolQueryReqVo,
                nameConstant, fieldConstant, tagsConstant, fuzzyMatch);
        return PageUtil.getPage(tagNameList, crmCustomerPoolQueryReqVo.getPageNum(), crmCustomerPoolQueryReqVo.getPageSize());
    }
}