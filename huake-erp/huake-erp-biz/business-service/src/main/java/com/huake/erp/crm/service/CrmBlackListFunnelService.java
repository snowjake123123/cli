package com.huake.erp.crm.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.crm.dao.CrmBlackListMapper;
import com.huake.erp.crm.entity.CrmBlackList;
import com.huake.erp.crm.service.es.CrmBlackListFunnelEsService;
import com.huake.erp.crm.vo.req.CrmBlacklistQueryReqVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.common.tools.util.TriFunction;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.function.BiFunction;

/**
 * 客户漏斗服务类
 *
 * @author heyangyang
 * @since 2025-10-23
 */

@Service
public class CrmBlackListFunnelService extends ServiceImpl<CrmBlackListMapper, CrmBlackList> {

    @Resource
    private CrmBlackListService crmBlackListService;
    @Resource
    private CrmBlackListFunnelEsService crmBlackListFunnelEsService;
    @Resource
    private SysDictTypeService dictTypeService;

    /**
     * 客户来源
     *
     * @param crmBlackListReqVo 查询参数对象
     * @return 客户来源
     */
    public BaseResult<Page<String>> funnelSource(CrmBlacklistQueryReqVo crmBlackListReqVo) {
        Page<String> result = commonFunnelQuery(crmBlackListFunnelEsService::funnelSource,
                baseMapper::funnelSource,
                crmBlackListReqVo);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 客户跟进状态
     *
     * @param crmBlackListReqVo 跟进状态查询参数对象
     * @return 客户跟进状态
     */
    public BaseResult<Page<String>> funnelTraceStatus(CrmBlacklistQueryReqVo crmBlackListReqVo) {
        Page<String> result = commonFunnelQuery(crmBlackListFunnelEsService::funnelTraceStatus,
                baseMapper::funnelTraceStatus,
                crmBlackListReqVo);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 业务类型
     *
     * @param crmBlackListReqVo 跟进状态查询参数对象
     * @return 业务类型
     */
    public BaseResult<Page<String>> funnelBusinessType(CrmBlacklistQueryReqVo crmBlackListReqVo) {
        Page<String> result = commonFunnelQuery(crmBlackListFunnelEsService::funnelBusinessType,
                baseMapper::funnelBusinessType,
                crmBlackListReqVo);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 客户标签
     *
     * @param crmBlackListReqVo 跟进状态查询参数对象
     * @return 客户标签
     */
    public BaseResult<Page<String>> funnelCustomerTagName(CrmBlacklistQueryReqVo crmBlackListReqVo) {
        Page<String> result = commonFunnelQuery(crmBlackListFunnelEsService::funnelCustomerTagName,
                baseMapper::funnelCustomerTagName,
                crmBlackListReqVo);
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
            BiFunction<CrmBlacklistQueryReqVo, Boolean, Page<T>> esQuery,
            TriFunction<CrmBlacklistQueryReqVo, Page<String>, Boolean, Page<T>> dbQuery,
            CrmBlacklistQueryReqVo queryVo) {
        // 设置基础参数
        crmBlackListService.setParam(queryVo);
        if (dictTypeService.selectEsEnabledDictData()) {
            return esQuery.apply(queryVo, true);
        }
        Page<String> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        return dbQuery.apply(queryVo, page, true);
    }
}
