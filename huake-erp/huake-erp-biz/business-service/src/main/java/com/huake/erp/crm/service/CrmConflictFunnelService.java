package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmCustomerConflictMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.service.es.CrmConflictFunnelEsService;
import com.huake.erp.crm.vo.req.CrmCustomerConflictReqVo;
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
 * 客户冲突查询漏斗搜索
 *
 * @author heyangyang
 * @since 2025-10-23
 */
@Service
public class CrmConflictFunnelService extends ServiceImpl<CrmCustomerConflictMapper, CrmCustomerBase> {

    @Resource
    private CrmConflictService crmConflictService;
    @Resource
    private CrmConflictFunnelEsService crmConflictFunnelEsService;
    @Resource
    private SysDictTypeService dictTypeService;
    @Resource
    private CrmCommonService crmCommonService;
    @Resource
    private SysDeptService sysDeptService;

    /**
     * 冲突查询分管人
     *
     * @param queryVo 冲突查询条件
     * @return 分管人
     */
    public BaseResult<Page<SysUser>> funnelUser(CrmCustomerConflictReqVo queryVo) {
        // 获取全量用户id信息
        List<String> allUserIdList;
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        Integer otherCustomerCount = 0;
        crmConflictService.setParamData(queryVo, user);
        // 获取私海分管人根据分管人获取部门信息
        if (dictTypeService.selectEsEnabledDictData()) {
            allUserIdList = crmConflictFunnelEsService.selectPrivateUserId(queryVo, false);
            // 获取静默客户以及黑名单的数据
            otherCustomerCount = crmConflictFunnelEsService.countOtherCustomerCount(queryVo, false, true);
        } else {
            allUserIdList = baseMapper.selectPrivateUserId(queryVo);
            // 获取静默客户以及黑名单的数据
            otherCustomerCount = baseMapper.countOtherCustomerCount(queryVo, true);
        }
        if (otherCustomerCount > 0) {
            allUserIdList.add(StringUtils.EMPTY);
        }
        return BaseResult.ofSuccess(crmCommonService.getPageUserResult(queryVo, allUserIdList));
    }

    /**
     * 冲突查询部门
     *
     * @param queryVo 冲突查询条件
     * @return 部门
     */
    public BaseResult<Page<SysDept>> funnelDept(CrmCustomerConflictReqVo queryVo) {
        List<String> allDeptIdList;
        List<String> allUserIdList;
        Integer otherCustomerCount = 0;
        // 设置基础参数
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        crmConflictService.setParamData(queryVo, user);
        if (dictTypeService.selectEsEnabledDictData()) {
            // 获取私海客户的分管人 根据分管人获取部门信息
            allUserIdList = crmConflictFunnelEsService.selectPrivateUserId(queryVo, false);
            // 获取公海客户的部门信息
            allDeptIdList = crmConflictFunnelEsService.selectOpenDeptId(queryVo, false);
            // 获取静默客户以及黑名单的数据
            otherCustomerCount = crmConflictFunnelEsService.countOtherCustomerCount(queryVo, false, false);
        } else {
            allUserIdList = baseMapper.selectPrivateUserId(queryVo);
            // 获取公海客户的部门信息
            allDeptIdList = baseMapper.selectOpenDeptId(queryVo);
            // 获取静默客户以及黑名单的数据
            otherCustomerCount = baseMapper.countOtherCustomerCount(queryVo, false);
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
     * 冲突查询客户跟进状态
     *
     * @param crmConflictDifferentiatedReqVo 冲突查询条件
     * @return 客户跟进状态
     */
    public BaseResult<Page<String>> funnelTraceStatus(CrmCustomerConflictReqVo crmConflictDifferentiatedReqVo) {
        Page<String> result = commonFunnelQuery(crmConflictFunnelEsService::funnelTraceStatus,
                baseMapper::funnelTraceStatus,
                crmConflictDifferentiatedReqVo);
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
            BiFunction<CrmCustomerConflictReqVo, Boolean, Page<T>> esQuery,
            TriFunction<Page<String>, CrmCustomerConflictReqVo, Boolean, Page<T>> dbQuery,
            CrmCustomerConflictReqVo queryVo) {
        // 设置基础参数
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        crmConflictService.setParamData(queryVo, user);
        if (dictTypeService.selectEsEnabledDictData()) {
            return esQuery.apply(queryVo, true);
        }
        Page<String> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        return dbQuery.apply(page, queryVo, true);
    }
}
