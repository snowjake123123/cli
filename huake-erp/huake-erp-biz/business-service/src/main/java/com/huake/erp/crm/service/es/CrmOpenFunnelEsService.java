package com.huake.erp.crm.service.es;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.vo.req.CrmOpenPoolQueryReqVo;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 公海漏斗查询服务类
 *
 * @author heyangyang
 * @since 2025-10-22
 */

@Service
public class CrmOpenFunnelEsService {

    @Resource
    private CrmOpenEsService crmOpenEsService;

    @Resource
    private CrmCommonEsService crmCommonEsService;

    /**
     * 公海最后分管人漏斗查询
     *
     * @param crmOpenPoolReqVo 漏斗查询参数
     * @return 公海最后分管人漏斗查询结果
     */
    public List<String> funnelUser(CrmOpenPoolQueryReqVo crmOpenPoolReqVo, Boolean fuzzyMatch) {

        NativeSearchQueryBuilder queryBuilder = crmOpenEsService.buildEsPageSearchQuery(crmOpenPoolReqVo);
        return crmCommonEsService.baseNestedFunnel(queryBuilder, crmOpenPoolReqVo,
                CrmEsConstant.CUSTOMER_CHANGER_USER_NAME, CrmEsConstant.CUSTOMER_CHANGER_USER_FIELD_NAME, CrmEsConstant.CUSTOMER_CHANGER_USER, fuzzyMatch);
    }

    /**
     * 公海部门列表
     *
     * @param crmOpenPoolReqVo 筛选条件
     * @return 部门id列表
     */
    public List<String> listDeptIds(CrmOpenPoolQueryReqVo crmOpenPoolReqVo, Boolean fuzzyMatch) {
        return commonNestedFunnelQueryList(crmOpenPoolReqVo, fuzzyMatch,
                CrmEsConstant.CUSTOMER_DEPT_NAME, CrmEsConstant.CUSTOMER_DEPT_FIELD_NAME, CrmEsConstant.CUSTOMER_DEPT);
    }

    /**
     * 客户来源获取
     *
     * @param crmOpenPoolQueryReqVo 查询参数
     * @return 客户来源
     */
    public Page<String> funnelSource(CrmOpenPoolQueryReqVo crmOpenPoolQueryReqVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmOpenPoolQueryReqVo, fuzzyMatch, CrmEsConstant.CUSTOMER_SOURCE_NAME);
    }

    /**
     * 获取公海客户跟进状态漏斗
     *
     * @param crmOpenPoolQueryReqVo 漏斗查询参数
     * @return 公海客户跟进状态漏斗
     */
    public Page<String> funnelTraceStatus(CrmOpenPoolQueryReqVo crmOpenPoolQueryReqVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmOpenPoolQueryReqVo, fuzzyMatch, CrmEsConstant.CUSTOMER_TRACE_STATUS);
    }

    /**
     * 获取公海客户业务类型漏斗
     *
     * @param crmOpenPoolQueryReqVo 漏斗查询参数
     * @return 公海客户业务类型漏斗
     */
    public Page<String> funnelBusinessType(CrmOpenPoolQueryReqVo crmOpenPoolQueryReqVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmOpenPoolQueryReqVo, fuzzyMatch, CrmEsConstant.CUSTOMER_BUSINESS_TYPE_NAME);
    }

    /**
     * 获取公海客户标签漏斗
     *
     * @param crmOpenPoolQueryReqVo 漏斗查询参数
     * @return 公海客户标签漏斗
     */
    public Page<String> funnelCustomerTagName(CrmOpenPoolQueryReqVo crmOpenPoolQueryReqVo, Boolean fuzzyMatch) {
        return commonNestedFunnelQuery(crmOpenPoolQueryReqVo, fuzzyMatch,
                CrmEsConstant.CUSTOMER_TAG_NAME, CrmEsConstant.CUSTOMER_TAG_FIELD_NAME, CrmEsConstant.CUSTOMER_TAGS);
    }

    /**
     * 通用漏斗查询方法
     *
     * @param crmOpenPoolQueryReqVo 查询参数
     * @param fuzzyMatch            是否模糊匹配
     * @param fieldConstant         ES字段常量
     * @return 分页结果
     */
    private Page<String> commonFunnelQuery(CrmOpenPoolQueryReqVo crmOpenPoolQueryReqVo,
                                           Boolean fuzzyMatch,
                                           String fieldConstant) {
        NativeSearchQueryBuilder queryBuilder = crmOpenEsService.buildEsPageSearchQuery(crmOpenPoolQueryReqVo);
        List<String> list = crmCommonEsService.baseFunnel(queryBuilder, crmOpenPoolQueryReqVo, fieldConstant, fuzzyMatch);
        return PageUtil.getPage(list, crmOpenPoolQueryReqVo.getPageNum(), crmOpenPoolQueryReqVo.getPageSize());
    }

    /**
     * 通用嵌套漏斗查询方法
     *
     * @param crmOpenPoolQueryReqVo 查询参数
     * @param fuzzyMatch            是否模糊匹配
     * @param nameConstant          名称常量
     * @param fieldConstant         字段常量
     * @param tagsConstant          标签常量
     * @return 分页结果
     */
    private Page<String> commonNestedFunnelQuery(CrmOpenPoolQueryReqVo crmOpenPoolQueryReqVo,
                                                 Boolean fuzzyMatch,
                                                 String nameConstant,
                                                 String fieldConstant,
                                                 String tagsConstant) {
        NativeSearchQueryBuilder queryBuilder = crmOpenEsService.buildEsPageSearchQuery(crmOpenPoolQueryReqVo);
        List<String> list = crmCommonEsService.baseNestedFunnel(queryBuilder, crmOpenPoolQueryReqVo,
                nameConstant, fieldConstant, tagsConstant, fuzzyMatch);
        return PageUtil.getPage(list, crmOpenPoolQueryReqVo.getPageNum(), crmOpenPoolQueryReqVo.getPageSize());
    }

    /**
     * 通用嵌套漏斗查询方法(返回List)
     *
     * @param crmOpenPoolQueryReqVo 查询参数
     * @param fuzzyMatch            是否模糊匹配
     * @param nameConstant          名称常量
     * @param fieldConstant         字段常量
     * @param tagsConstant          标签常量
     * @return 结果列表
     */
    private List<String> commonNestedFunnelQueryList(CrmOpenPoolQueryReqVo crmOpenPoolQueryReqVo,
                                                     Boolean fuzzyMatch,
                                                     String nameConstant,
                                                     String fieldConstant,
                                                     String tagsConstant) {
        NativeSearchQueryBuilder queryBuilder = crmOpenEsService.buildEsPageSearchQuery(crmOpenPoolQueryReqVo);
        return crmCommonEsService.baseNestedFunnel(queryBuilder, crmOpenPoolQueryReqVo,
                nameConstant, fieldConstant, tagsConstant, fuzzyMatch);
    }
}