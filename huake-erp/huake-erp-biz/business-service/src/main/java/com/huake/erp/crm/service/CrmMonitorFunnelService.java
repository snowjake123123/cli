package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmMonitorMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.service.es.CrmMonitorFunnelEsService;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysDictTypeService;
import org.apache.commons.lang3.StringUtils;
import com.huake.erp.common.tools.util.TriFunction;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.function.BiFunction;

/**
 * 客户漏斗筛选服务类
 *
 * @author heyangyang
 * @since 2025-10-23
 */

@Service
public class CrmMonitorFunnelService extends ServiceImpl<CrmMonitorMapper, CrmCustomerBase> {

    @Resource
    private SysDictTypeService dictTypeService;
    @Resource
    private CrmCommonService crmCommonService;
    @Resource
    private CrmCustomerBaseTwoService crmCustomerBaseTwoService;
    @Resource
    private CrmMonitorFunnelEsService crmMonitorFunnelEsService;
    @Resource
    private SysDeptService sysDeptService;

    /**
     * 获取冲突查询分管人信息
     *
     * @param queryVo 查询参数
     * @return 分管人信息
     */
    public BaseResult<Page<SysUser>> funnelChargeUser(CrmCustomerBaseDynamicDataPageSelVo queryVo) {
        // 设置基础参数
        crmCustomerBaseTwoService.setPageParam(queryVo);
        Integer otherCustomerCount = 0;
        List<String> allUserIdList;
        if (dictTypeService.selectEsEnabledDictData()) {
            allUserIdList = crmMonitorFunnelEsService.selectPrivateAndOpenUserId(queryVo, false);
            // 获取静默客户以及黑名单的数据
            otherCustomerCount = crmMonitorFunnelEsService.countOtherCustomerCount(queryVo, false);
        } else {
            allUserIdList = baseMapper.selectPrivateAndOpenUserId(queryVo, false);
            otherCustomerCount = baseMapper.countOtherCustomerCount(queryVo);
        }
        if (otherCustomerCount > 0) {
            allUserIdList.add(StringUtils.EMPTY);
        }
        return BaseResult.ofSuccess(crmCommonService.getPageUserResult(queryVo, allUserIdList));
    }

    /**
     * 获取冲突查询部门信息
     *
     * @param queryVo 筛选参数
     * @return 部门信息
     */
    public BaseResult<Page<SysDept>> funnelDept(CrmCustomerBaseDynamicDataPageSelVo queryVo) {
        List<String> allDeptIdList;
        List<String> allUserIdList;
        Integer otherCustomerCount = 0;
        // 设置基础参数
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        crmCustomerBaseTwoService.setPageParam(queryVo);
        if (dictTypeService.selectEsEnabledDictData()) {
            // 获取私海客户的分管人 根据分管人获取部门信息
            allUserIdList = crmMonitorFunnelEsService.selectPrivateAndOpenUserId(queryVo, false);
            // 获取公海客户的部门信息
            allDeptIdList = crmMonitorFunnelEsService.selectOpenDeptId(queryVo, false);
            // 获取静默客户以及黑名单的数据
            otherCustomerCount = crmMonitorFunnelEsService.countOtherCustomerCount(queryVo, false);
        } else {
            allUserIdList = baseMapper.selectPrivateAndOpenUserId(queryVo, false);
            // 获取公海客户的部门信息
            allDeptIdList = baseMapper.selectOpenDeptId(queryVo);
            // 获取静默客户以及黑名单的数据
            otherCustomerCount = baseMapper.countOtherCustomerCount(queryVo);
        }

        // 获取所有的部门信息
        if (CollUtil.isNotEmpty(allUserIdList)) {
            List<Long> userIdList = allUserIdList.stream().filter(StringUtils::isNotBlank).map(Long::parseLong).toList();
            List<SysDept> deptIds = sysDeptService.getDeptByUserIds(user.getOrgId(), userIdList);
            allDeptIdList.addAll(deptIds.stream().map(SysDept::getDeptId).map(String::valueOf).toList());
        }

        // 空数据
        if (otherCustomerCount > 0) {
            allDeptIdList.add(StringUtils.EMPTY);
        }
        return BaseResult.ofSuccess(crmCommonService.getPageDeptDeptIdResult(queryVo, allDeptIdList));
    }

    /**
     * 获取冲突查询客户跟进状态信息
     *
     * @param pageSel 筛选参数
     * @return 客户跟进状态信息
     */
    public BaseResult<Page<String>> funnelSource(CrmCustomerBaseDynamicDataPageSelVo pageSel) {
        Page<String> result = commonFunnelQuery(crmMonitorFunnelEsService::funnelSource,
                baseMapper::funnelSource,
                pageSel);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取冲突查询客户来源信息
     *
     * @param pageSel 筛选参数
     * @return 客户来源信息
     */
    public BaseResult<Page<String>> funnelTraceStatus(CrmCustomerBaseDynamicDataPageSelVo pageSel) {
        Page<String> result = commonFunnelQuery(crmMonitorFunnelEsService::funnelTraceStatus,
                baseMapper::funnelTraceStatus,
                pageSel);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取冲突查询客户业务类型信息
     *
     * @param pageSel 筛选参数
     * @return 客户业务类型信息
     */
    public BaseResult<Page<String>> funnelBusinessType(CrmCustomerBaseDynamicDataPageSelVo pageSel) {
        Page<String> result = commonFunnelQuery(crmMonitorFunnelEsService::funnelBusinessType,
                baseMapper::funnelBusinessType,
                pageSel);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<String>> funnelCustomerTagName(CrmCustomerBaseDynamicDataPageSelVo pageSel) {
        Page<String> result = commonFunnelQuery(crmMonitorFunnelEsService::funnelCustomerTagName,
                baseMapper::funnelCustomerTagName,
                pageSel);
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
            BiFunction<CrmCustomerBaseDynamicDataPageSelVo, Boolean, Page<T>> esQuery,
            TriFunction<Page<String>, CrmCustomerBaseDynamicDataPageSelVo, Boolean, Page<T>> dbQuery,
            CrmCustomerBaseDynamicDataPageSelVo queryVo) {
        // 设置基础参数
        crmCustomerBaseTwoService.setPageParam(queryVo);
        if (dictTypeService.selectEsEnabledDictData()) {
            return esQuery.apply(queryVo, true);
        }
        Page<String> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        return dbQuery.apply(page, queryVo, true);
    }
}
