package com.huake.erp.crm.service.es;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.vo.req.CrmBlacklistQueryReqVo;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 漏斗服务类
 *
 * @author heyangyang
 * @since 2025-10-23
 */

@Service
public class CrmBlackListFunnelEsService {

    @Resource
    private CrmBlackListEsService crmBlackListEsService;
    @Resource
    private CrmCommonEsService crmCommonEsService;

    /**
     * 客户来源
     *
     * @param crmBlacklistQueryReqVo 查询参数对象
     * @return 客户来源
     */
    public Page<String> funnelSource(CrmBlacklistQueryReqVo crmBlacklistQueryReqVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmBlacklistQueryReqVo, fuzzyMatch, CrmEsConstant.CUSTOMER_SOURCE_NAME);
    }

    /**
     * 客户跟进状态
     *
     * @param crmBlacklistQueryReqVo 跟进状态查询参数对象
     * @return 客户跟进状态
     */
    public Page<String> funnelTraceStatus(CrmBlacklistQueryReqVo crmBlacklistQueryReqVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmBlacklistQueryReqVo, fuzzyMatch, CrmEsConstant.CUSTOMER_TRACE_STATUS);
    }

    /**
     * 业务类型
     *
     * @param crmBlacklistQueryReqVo 跟进状态查询参数对象
     * @return 业务类型
     */
    public Page<String> funnelBusinessType(CrmBlacklistQueryReqVo crmBlacklistQueryReqVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmBlacklistQueryReqVo, fuzzyMatch, CrmEsConstant.CUSTOMER_BUSINESS_TYPE_NAME);
    }

    /**
     * 客户标签
     *
     * @param crmBlacklistQueryReqVo 跟进状态查询参数对象
     * @return 客户标签
     */
    public Page<String> funnelCustomerTagName(CrmBlacklistQueryReqVo crmBlacklistQueryReqVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmBlacklistQueryReqVo, fuzzyMatch, CrmEsConstant.CUSTOMER_TAG_NAME);
    }

    /**
     * 通用漏斗查询方法
     *
     * @param crmBlacklistQueryReqVo 查询参数对象
     * @param fuzzyMatch             是否模糊匹配
     * @param fieldConstant          ES字段常量
     * @return 分页结果
     */
    private Page<String> commonFunnelQuery(CrmBlacklistQueryReqVo crmBlacklistQueryReqVo,
                                           Boolean fuzzyMatch,
                                           String fieldConstant) {
        NativeSearchQueryBuilder queryBuilder = crmBlackListEsService.setBoolQueryParam(crmBlacklistQueryReqVo);
        List<String> list = crmCommonEsService.baseFunnel(queryBuilder, crmBlacklistQueryReqVo, fieldConstant, fuzzyMatch);
        return PageUtil.getPage(list, crmBlacklistQueryReqVo.getPageNum(), crmBlacklistQueryReqVo.getPageSize());
    }
}