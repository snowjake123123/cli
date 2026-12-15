package com.huake.erp.crm.service.es;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.crm.constants.CrmEsConstant;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.elasticsearch.core.query.NativeSearchQueryBuilder;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 私海es服务
 *
 * @author lwk
 * @date 2024/05/28
 */
@Slf4j
@Service
public class CrmPrivateEsFunnelService {

    @Resource
    private CrmPrivateEsService crmPrivateEsService;
    @Resource
    private CrmCommonEsService crmCommonEsService;

    /**
     * 客户来源分页
     *
     * @param crmCustomerBasePageSelVo 查询条件
     * @param fuzzyMatch               是否模糊匹配
     * @return 分页结果
     */
    public Page<String> funnelSource(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmCustomerBasePageSelVo, fuzzyMatch, CrmEsConstant.CUSTOMER_SOURCE_NAME);
    }

    /**
     * 客户跟进状态分页
     *
     * @param crmCustomerBasePageSelVo 筛选条件
     * @return 分页结果
     */
    public Page<String> funnelTraceStatus(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmCustomerBasePageSelVo, fuzzyMatch, CrmEsConstant.CUSTOMER_TRACE_STATUS);
    }

    /**
     * 客户业务类型分页
     *
     * @param crmCustomerBasePageSelVo 筛选条件
     * @return 分页结果
     */
    public Page<String> funnelBusinessType(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo, Boolean fuzzyMatch) {
        return commonFunnelQuery(crmCustomerBasePageSelVo, fuzzyMatch, CrmEsConstant.CUSTOMER_BUSINESS_TYPE_NAME);
    }

    /**
     * 客户标签分页
     *
     * @param crmCustomerBasePageSelVo 筛选条件
     * @return 分页结果
     */
    public Page<String> funnelCustomerTagNames(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo, Boolean fuzzyMatch) {
        return commonNestedFunnelQuery(crmCustomerBasePageSelVo, fuzzyMatch,
                CrmEsConstant.CUSTOMER_TAG_NAME, CrmEsConstant.CUSTOMER_TAG_FIELD_NAME, CrmEsConstant.CUSTOMER_TAGS);
    }

    /**
     * 客户跟单员信息分页
     *
     * @param crmCustomerBasePageSelVo 筛选条件
     * @return 分页结果
     */
    public List<String> funnelFollowerId(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo, Boolean fuzzyMatch) {
        // 1. 构建基础查询（权限、高级筛选等）
        NativeSearchQueryBuilder queryBuilder = crmPrivateEsService.buildEsPageSearchQuery(crmCustomerBasePageSelVo);
        // 公共方法查询
        return crmCommonEsService.baseFunnel(queryBuilder, crmCustomerBasePageSelVo, CrmEsConstant.FOLLOWER_ID, fuzzyMatch);
    }

    /**
     * 客户分管人信息
     *
     * @param crmCustomerBasePageSelVo 筛选条件
     * @return 分页结果
     */
    public List<String> funnelChargeUser(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo, Boolean fuzzyMatch) {
        // 1. 构建基础查询（权限、高级筛选等）
        NativeSearchQueryBuilder queryBuilder = crmPrivateEsService.buildEsPageSearchQuery(crmCustomerBasePageSelVo);
        // 公共方法查询
        return crmCommonEsService.baseNestedFunnel(queryBuilder, crmCustomerBasePageSelVo,
                CrmEsConstant.CUSTOMER_CHANGER_USER_NAME, CrmEsConstant.CUSTOMER_CHANGER_USER_FIELD_NAME, CrmEsConstant.CUSTOMER_CHANGER_USER, fuzzyMatch);
    }

    /**
     * 通用漏斗查询方法
     *
     * @param crmCustomerBasePageSelVo 查询条件
     * @param fuzzyMatch               是否模糊匹配
     * @param fieldConstant            ES字段常量
     * @return 分页结果
     */
    private Page<String> commonFunnelQuery(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo,
                                           Boolean fuzzyMatch,
                                           String fieldConstant) {
        // 1. 构建基础查询（权限、高级筛选等）
        NativeSearchQueryBuilder queryBuilder = crmPrivateEsService.buildEsPageSearchQuery(crmCustomerBasePageSelVo);
        // 公共方法查询
        List<String> list = crmCommonEsService.baseFunnel(queryBuilder, crmCustomerBasePageSelVo, fieldConstant, fuzzyMatch);
        return PageUtil.getPage(list, crmCustomerBasePageSelVo.getPageNum(), crmCustomerBasePageSelVo.getPageSize());
    }

    /**
     * 通用嵌套漏斗查询方法
     *
     * @param crmCustomerBasePageSelVo 查询条件
     * @param fuzzyMatch               是否模糊匹配
     * @param nameConstant             名称常量
     * @param fieldConstant            字段常量
     * @param tagsConstant             标签常量
     * @return 分页结果
     */
    private Page<String> commonNestedFunnelQuery(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo,
                                                 Boolean fuzzyMatch,
                                                 String nameConstant,
                                                 String fieldConstant,
                                                 String tagsConstant) {
        // 1. 构建基础查询（权限、高级筛选等）
        NativeSearchQueryBuilder queryBuilder = crmPrivateEsService.buildEsPageSearchQuery(crmCustomerBasePageSelVo);
        // 公共方法查询
        List<String> list = crmCommonEsService.baseNestedFunnel(queryBuilder, crmCustomerBasePageSelVo,
                nameConstant, fieldConstant, tagsConstant, fuzzyMatch);
        return PageUtil.getPage(list, crmCustomerBasePageSelVo.getPageNum(), crmCustomerBasePageSelVo.getPageSize());
    }
}