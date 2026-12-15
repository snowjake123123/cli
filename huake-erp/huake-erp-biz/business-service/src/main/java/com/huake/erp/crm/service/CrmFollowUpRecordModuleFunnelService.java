package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.crm.dao.CrmFollowUpRecordModuleMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.service.es.CrmFollowUpRecordModuleFunnelEsService;
import com.huake.erp.crm.vo.req.CrmFollowUpRecordModulePageSelVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDictTypeService;
import com.huake.erp.common.tools.util.TriFunction;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.function.BiFunction;

/**
 * 跟进记录漏斗筛选分类服务类
 *
 * @author heyangyang
 * @since 2025-10-24
 */

@Service
public class CrmFollowUpRecordModuleFunnelService extends ServiceImpl<CrmFollowUpRecordModuleMapper, CrmCustomerBase> {

    @Resource
    private CrmFollowUpRecordModuleService crmFollowUpRecordModuleService;
    @Resource
    private SysDictTypeService dictTypeService;
    @Resource
    private CrmCommonService crmCommonService;
    @Resource
    private CrmFollowUpRecordModuleFunnelEsService crmFollowUpRecordModuleFunnelEsService;

    /**
     * 跟进来源获取
     *
     * @param pageSelVo 查询条件
     * @return 漏斗跟进来源获取
     */
    public BaseResult<Page<String>> funnelFollowUpModeName(CrmFollowUpRecordModulePageSelVo pageSelVo) {
        Page<String> page = setParamValue(pageSelVo);
        return BaseResult.ofSuccess(baseMapper.funnelFollowUpModeName(page, pageSelVo, true));
    }

    /**
     * 记录人
     *
     * @param pageSelVo 查询条件
     * @return 记录人
     */
    public BaseResult<Page<SysUser>> funnelFollowUpName(CrmFollowUpRecordModulePageSelVo pageSelVo) {
        setParamValue(pageSelVo);
        List<String> userIdList = baseMapper.funnelFollowUpName(pageSelVo, false);
        return BaseResult.ofSuccess(crmCommonService.getPageUserResult(pageSelVo, userIdList));
    }

    /**
     * 设置部门信息
     *
     * @param pageSelVo 查询条件
     * @return 部门信息
     */
    public BaseResult<Page<SysDept>> funnelDeptName(CrmFollowUpRecordModulePageSelVo pageSelVo) {
        setParamValue(pageSelVo);
        List<String> userIdList = baseMapper.funnelFollowUpName(pageSelVo, false);
        if (CollUtil.isEmpty(userIdList)) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofSuccess(crmCommonService.getPageDeptResult(pageSelVo, userIdList));
    }

    /**
     * 分管人信息
     *
     * @param pageSelVo 查询条件
     * @return 分管人信息
     */
    public BaseResult<Page<SysUser>> funnelChargeUser(CrmFollowUpRecordModulePageSelVo pageSelVo) {
        setParamValue(pageSelVo);
        List<String> userIdList = baseMapper.funnelChargeUser(pageSelVo, false);
        return BaseResult.ofSuccess(crmCommonService.getPageUserResult(pageSelVo, userIdList));
    }

    /**
     * 客户来源漏斗筛选
     *
     * @param pageSelVo 查询条件
     * @return 客户来源
     */
    public BaseResult<Page<String>> funnelSource(CrmFollowUpRecordModulePageSelVo pageSelVo) {
        Page<String> result = commonFunnelQuery(crmFollowUpRecordModuleFunnelEsService::funnelSource,
                baseMapper::funnelSource,
                pageSelVo);
        return BaseResult.ofSuccess(result);


    }

    /**
     * 漏斗跟进状态
     *
     * @param pageSelVo 查询条件
     * @return 跟进状态
     */
    public BaseResult<Page<String>> funnelTraceStatus(CrmFollowUpRecordModulePageSelVo pageSelVo) {
        Page<String> page = setParamValue(pageSelVo);
        return BaseResult.ofSuccess(baseMapper.funnelTraceStatus(page, pageSelVo, true));
    }

    /**
     * 漏斗业务类型
     *
     * @param pageSelVo 查询条件
     * @return 漏斗客户类型
     */
    public BaseResult<Page<String>> funnelBusinessType(CrmFollowUpRecordModulePageSelVo pageSelVo) {
        Page<String> result = commonFunnelQuery(crmFollowUpRecordModuleFunnelEsService::funnelBusinessType,
                baseMapper::funnelBusinessType,
                pageSelVo);
        return BaseResult.ofSuccess(result);
    }

    public Page<String> setParamValue(CrmFollowUpRecordModulePageSelVo pageSelVo) {
        crmFollowUpRecordModuleService.setParamValue(pageSelVo);
        Page<String> page = Page.of(pageSelVo.getPageNum(), pageSelVo.getPageSize());
        return page;
    }

    /**
     * 通用查询
     *
     * @param esQuery   es 查询
     * @param dbQuery   数据库查询
     * @param pageSelVo 查询参数
     * @param <T>       返回数据类型
     * @return 查询结果
     */
    private <T> Page<T> commonFunnelQuery(
            BiFunction<CrmFollowUpRecordModulePageSelVo, Boolean, Page<T>> esQuery,
            TriFunction<Page<String>, CrmFollowUpRecordModulePageSelVo, Boolean, Page<T>> dbQuery,
            CrmFollowUpRecordModulePageSelVo pageSelVo) {
        // 设置基础参数
        setParamValue(pageSelVo);
        if (dictTypeService.selectEsEnabledDictData()) {
            return esQuery.apply(pageSelVo, true);
        }
        Page<String> page = new Page<>(pageSelVo.getPageNum(), pageSelVo.getPageSize());
        return dbQuery.apply(page, pageSelVo, true);
    }

}
