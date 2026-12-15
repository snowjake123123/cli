package com.huake.erp.crm.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.TriFunction;
import com.huake.erp.crm.dao.CrmOpenPoolMapper;
import com.huake.erp.crm.entity.CrmOpenPool;
import com.huake.erp.crm.service.es.CrmOpenFunnelEsService;
import com.huake.erp.crm.vo.req.CrmOpenPoolQueryReqVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDictTypeService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.function.BiFunction;

/**
 * 公海漏斗筛选
 *
 * @author heyangyang
 * @since 2025-10-22
 */
@Service
public class CrmOpenPoolFunnelService extends ServiceImpl<CrmOpenPoolMapper, CrmOpenPool> {

    @Resource
    private CrmOpenPoolService crmOpenPoolService;
    @Resource
    private CrmOpenFunnelEsService crmOpenFunnelEsService;
    @Resource
    private SysDictTypeService dictTypeService;
    @Resource
    private CrmCommonService crmCommonService;

    /**
     * 公海最后分管人漏斗查询
     *
     * @param crmOpenPoolReqVo 查询条件
     * @return
     */
    public BaseResult<Page<SysUser>> funnelUser(CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        // 设置基础参数
        crmOpenPoolService.setRange(crmOpenPoolReqVo);
        List<String> allUserIdList;
        if (dictTypeService.selectEsEnabledDictData()) {
            allUserIdList = crmOpenFunnelEsService.funnelUser(crmOpenPoolReqVo, false);
        } else {
            allUserIdList = baseMapper.funnelUser(crmOpenPoolReqVo, false);
        }
        return BaseResult.ofSuccess(crmCommonService.getPageUserResult(crmOpenPoolReqVo, allUserIdList));
    }

    /**
     * 公海部门漏斗查询
     *
     * @param crmOpenPoolReqVo 筛选条件
     * @return
     */
    public BaseResult<Page<SysDept>> funnelDept(CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        // 设置基础参数
        crmOpenPoolService.setRange(crmOpenPoolReqVo);
        List<String> allDeptIds;
        if (dictTypeService.selectEsEnabledDictData()) {
            allDeptIds = crmOpenFunnelEsService.listDeptIds(crmOpenPoolReqVo, false);
        } else {
            allDeptIds = baseMapper.listDeptIds(crmOpenPoolReqVo, false);
        }
        return BaseResult.ofSuccess(crmCommonService.getPageDeptDeptIdResult(crmOpenPoolReqVo, allDeptIds));
    }

    /**
     * 公海客户来源漏斗查询
     *
     * @param crmOpenPoolReqVo 筛选条件
     * @return
     */
    public BaseResult<Page<String>> funnelSource(CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        return BaseResult.ofSuccess(commonFunnelQuery(crmOpenFunnelEsService::funnelSource,
                baseMapper::funnelSource,
                crmOpenPoolReqVo));
    }

    /**
     * 公海客户跟踪状态漏斗查询
     *
     * @param crmOpenPoolReqVo 筛选条件
     * @return
     */
    public BaseResult<Page<String>> funnelTraceStatus(CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        return BaseResult.ofSuccess(commonFunnelQuery(crmOpenFunnelEsService::funnelTraceStatus,
                baseMapper::funnelTraceStatus,
                crmOpenPoolReqVo));
    }

    /**
     * 公海客户业务类型漏斗查询
     *
     * @param crmOpenPoolReqVo 筛选条件
     * @return
     */
    public BaseResult<Page<String>> funnelBusinessType(CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        return BaseResult.ofSuccess(commonFunnelQuery(crmOpenFunnelEsService::funnelBusinessType,
                baseMapper::funnelBusinessType,
                crmOpenPoolReqVo));
    }

    /**
     * 公海客户标签漏斗查询
     *
     * @param crmOpenPoolReqVo 筛选条件
     * @return
     */
    public BaseResult<Page<String>> funnelCustomerTagName(CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        return BaseResult.ofSuccess(commonFunnelQuery(crmOpenFunnelEsService::funnelCustomerTagName,
                baseMapper::funnelCustomerTagName,
                crmOpenPoolReqVo));
    }

    /**
     * 通用查询
     *
     * @param esQuery          es 查询
     * @param dbQuery          数据库查询
     * @param crmOpenPoolReqVo 查询参数
     * @param <T>              返回数据类型
     * @return 查询结果
     */
    private <T> Page<T> commonFunnelQuery(
            BiFunction<CrmOpenPoolQueryReqVo, Boolean, Page<T>> esQuery,
            TriFunction<CrmOpenPoolQueryReqVo, Page<String>, Boolean, Page<T>> dbQuery,
            CrmOpenPoolQueryReqVo crmOpenPoolReqVo) {
        // 设置基础参数
        crmOpenPoolService.setRange(crmOpenPoolReqVo);
        if (dictTypeService.selectEsEnabledDictData()) {
            return esQuery.apply(crmOpenPoolReqVo, true);
        }
        Page<String> page = new Page<>(crmOpenPoolReqVo.getPageNum(), crmOpenPoolReqVo.getPageSize());
        return dbQuery.apply(crmOpenPoolReqVo, page, true);
    }

}
