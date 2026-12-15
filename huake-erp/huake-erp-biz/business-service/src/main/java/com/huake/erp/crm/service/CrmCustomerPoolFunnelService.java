package com.huake.erp.crm.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.crm.dao.CrmCustomerPoolMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.service.es.CrmPoolFunnelEsService;
import com.huake.erp.crm.vo.req.CrmCustomerPoolQueryReqVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.common.tools.util.TriFunction;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.function.BiFunction;

/**
 * 客户池漏斗查询服务类
 *
 * @author heyangyang
 * @since 2025-10-23
 */

@Service
public class CrmCustomerPoolFunnelService extends ServiceImpl<CrmCustomerPoolMapper, CrmCustomerBase> {

    @Resource
    private CrmPoolFunnelEsService crmPoolFunnelEsService;
    @Resource
    private CrmCustomerPoolService crmCustomerPoolService;
    @Resource
    private SysDictTypeService dictTypeService;

    /**
     * 获取客户跟进状态
     *
     * @param crmCustomerPoolQueryReqVo 请求参数
     * @return 客户跟进状态
     */
    public BaseResult<Page<String>> funnelTraceStatus(CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo) {
        Page<String> result = commonFunnelQuery(crmPoolFunnelEsService::funnelTraceStatus,
                baseMapper::funnelTraceStatus,
                crmCustomerPoolQueryReqVo);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取客户标签
     *
     * @param crmCustomerPoolQueryReqVo 请求参数
     * @return 客户标签
     */
    public BaseResult<Page<String>> funnelCustomerTagName(CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo) {
        Page<String> result = commonFunnelQuery(crmPoolFunnelEsService::funnelCustomerTagName,
                baseMapper::funnelCustomerTagName,
                crmCustomerPoolQueryReqVo);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取客户业务类型
     *
     * @param crmCustomerPoolQueryReqVo 请求参数
     * @return 客户业务类型
     */
    public BaseResult<Page<String>> funnelBusinessType(CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo) {
        Page<String> result = commonFunnelQuery(crmPoolFunnelEsService::funnelBusinessType,
                baseMapper::funnelBusinessType,
                crmCustomerPoolQueryReqVo);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 客户来源漏斗
     *
     * @param crmCustomerPoolQueryReqVo 查询条件
     * @return 客户来源
     */
    public BaseResult<Page<String>> funnelSource(CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo) {
        Page<String> result = commonFunnelQuery(crmPoolFunnelEsService::funnelSource,
                baseMapper::funnelSource,
                crmCustomerPoolQueryReqVo);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 通用查询
     *
     * @param esQuery es 查询
     * @param dbQuery 数据库查询
     * @param queryVo 查询参数
     * @param <T>     返回数据类型
     * @return 查询结果
     */
    private <T> Page<T> commonFunnelQuery(
            BiFunction<CrmCustomerPoolQueryReqVo, Boolean, Page<T>> esQuery,
            TriFunction<CrmCustomerPoolQueryReqVo, Page<String>, Boolean, Page<T>> dbQuery,
            CrmCustomerPoolQueryReqVo queryVo) {
        // 设置基础参数
        crmCustomerPoolService.setParam(queryVo);
        if (dictTypeService.selectEsEnabledDictData()) {
            return esQuery.apply(queryVo, true);
        }
        Page<String> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        return dbQuery.apply(queryVo, page, true);
    }
}
