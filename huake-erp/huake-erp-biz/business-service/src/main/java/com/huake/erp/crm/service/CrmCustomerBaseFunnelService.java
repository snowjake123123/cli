package com.huake.erp.crm.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.CrmCustomerBaseFunnelMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.service.es.CrmPrivateEsFunnelService;
import com.huake.erp.crm.service.es.CrmPrivateEsService;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerBaseFunnelVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDictTypeService;
import lombok.extern.slf4j.Slf4j;
import com.huake.erp.common.tools.util.TriFunction;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.function.BiFunction;

/**
 * 客户来源服务类
 *
 * @author heyangyang
 * @since 2023-12-21
 */
@Service
@Slf4j
public class CrmCustomerBaseFunnelService extends ServiceImpl<CrmCustomerBaseFunnelMapper, CrmCustomerBase> {

    @Resource
    private SysDictTypeService dictTypeService;
    @Resource
    private CrmCustomerBaseTwoService crmCustomerBaseTwoService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmPrivateEsFunnelService crmPrivateEsFunnelService;
    @Resource
    private CrmPrivateEsService crmPrivateEsService;
    @Resource
    private CrmCommonService crmCommonService;
    @Resource
    private CrmFollowupQueryService crmFollowupQueryService;

    /**
     * 返回我的客户 / 全部客户
     *
     * @return 我的客户
     */
    public BaseResult<Integer> myCustomer(CrmCustomerBaseFunnelVo paramVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        paramVo.setUserId(user.getUserId());
        paramVo.setOrgId(user.getOrgId());
        Integer count = baseMapper.countMyCustomer(paramVo);
        return BaseResult.ofSuccess(count > 0 ? NumberConstants.ONE : NumberConstants.TWO);
    }

    /**
     * 客户来源获取
     *
     * @return 客户来源
     */
    public BaseResult<Page<String>> funnelSource(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        Page<String> result = commonFunnelQuery(
                crmPrivateEsFunnelService::funnelSource,
                crmCustomerBaseTwoService.getBaseMapper()::funnelSource,
                crmCustomerBasePageSelVo
        );
        return BaseResult.ofSuccess(result);
    }

    /**
     * 跟进状态获取
     *
     * @return 跟进状态
     */
    public BaseResult<Page<String>> funnelTraceStatus(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        Page<String> result = commonFunnelQuery(
                crmPrivateEsFunnelService::funnelTraceStatus,
                crmCustomerBaseTwoService.getBaseMapper()::funnelTraceStatus,
                crmCustomerBasePageSelVo
        );
        return BaseResult.ofSuccess(result);
    }

    /**
     * 客户业务类型获取
     *
     * @param queryVo 客户列表查询条件
     * @return 客户业务类型
     */
    public BaseResult<Page<String>> funnelBusinessType(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        Page<String> result = commonFunnelQuery(
                crmPrivateEsFunnelService::funnelBusinessType,
                crmCustomerBaseTwoService.getBaseMapper()::funnelBusinessType,
                crmCustomerBasePageSelVo
        );
        return BaseResult.ofSuccess(result);
    }

    /**
     * 客户业务类型获取
     *
     * @return 客户业务类型
     */
    public BaseResult<Page<String>> funnelCustomerTagName(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        Page<String> result = commonFunnelQuery(
                crmPrivateEsFunnelService::funnelCustomerTagNames,
                crmCustomerBaseTwoService.getBaseMapper()::funnelCustomerTagNames,
                crmCustomerBasePageSelVo
        );
        return BaseResult.ofSuccess(result);
    }

    /**
     * 客户业务类型获取
     *
     * @return 客户业务类型
     */
    public BaseResult<Page<SysUser>> funnelFollower(CrmCustomerBaseDynamicDataPageSelVo queryVo) {
        // 设置基础参数
        crmCustomerBaseTwoService.setPageParam(queryVo);
        boolean followupQuery = crmFollowupQueryService.normalizeDynamicFilters(queryVo);
        if (followupQuery) {
            queryVo.setIgnorePermission(false);
        }
        // 部门/分管人筛选换算（与列表入口口径一致），无命中人员时直接返回空
        if (crmCustomerBaseService.setParamUserIds(queryVo)) {
            return BaseResult.ofSuccess(new Page<>(queryVo.getPageNum(), queryVo.getPageSize()));
        }
        List<String> allUserIds;
        if (dictTypeService.selectEsEnabledDictData() && crmPrivateEsService.supportsEsQuery(queryVo)) {
            allUserIds = crmPrivateEsFunnelService.funnelFollowerId(queryVo, false);
        } else {
            allUserIds = crmCustomerBaseTwoService.getBaseMapper().funnelFollowerId(queryVo, false);
        }
        return BaseResult.ofSuccess(crmCommonService.getPageUserResult(queryVo, allUserIds));
    }

    /**
     * 获取当前列表分管人信息
     *
     * @param crmCustomerBasePageSelVo 客户列表查询条件
     * @return 当前列表分管人信息
     */
    public BaseResult<Page<SysUser>> funnelChargeUser(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        List<String> allUserIdList;
        crmCustomerBaseTwoService.setPageParam(crmCustomerBasePageSelVo);
        boolean followupQuery = crmFollowupQueryService.normalizeDynamicFilters(crmCustomerBasePageSelVo);
        if (followupQuery) {
            crmCustomerBasePageSelVo.setIgnorePermission(false);
        }
        // 部门/分管人筛选换算（与列表入口口径一致），无命中人员时直接返回空
        if (crmCustomerBaseService.setParamUserIds(crmCustomerBasePageSelVo)) {
            return BaseResult.ofSuccess(new Page<>(crmCustomerBasePageSelVo.getPageNum(), crmCustomerBasePageSelVo.getPageSize()));
        }
        if (dictTypeService.selectEsEnabledDictData() && crmPrivateEsService.supportsEsQuery(crmCustomerBasePageSelVo)) {
            allUserIdList = crmPrivateEsFunnelService.funnelChargeUser(crmCustomerBasePageSelVo, false);
        } else {
            allUserIdList = crmCustomerBaseTwoService.getBaseMapper().funnelChargeUser(crmCustomerBasePageSelVo, false);
        }
        return BaseResult.ofSuccess(crmCommonService.getPageUserResult(crmCustomerBasePageSelVo, allUserIdList));
    }

    /**
     * 客户所属部门信息
     *
     * @param crmCustomerBasePageSelVo 客户列表查询条件
     * @return 客户所属部门信息
     */
    public BaseResult<Page<SysDept>> funnelDept(CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo) {
        crmCustomerBaseTwoService.setPageParam(crmCustomerBasePageSelVo);
        boolean followupQuery = crmFollowupQueryService.normalizeDynamicFilters(crmCustomerBasePageSelVo);
        if (followupQuery) {
            crmCustomerBasePageSelVo.setIgnorePermission(false);
        }
        // 部门/分管人筛选换算（与列表入口口径一致），无命中人员时直接返回空
        if (crmCustomerBaseService.setParamUserIds(crmCustomerBasePageSelVo)) {
            return BaseResult.ofSuccess(new Page<>(crmCustomerBasePageSelVo.getPageNum(), crmCustomerBasePageSelVo.getPageSize()));
        }
        List<String> allUserIds;
        if (dictTypeService.selectEsEnabledDictData() && crmPrivateEsService.supportsEsQuery(crmCustomerBasePageSelVo)) {
            allUserIds = crmPrivateEsFunnelService.funnelChargeUser(crmCustomerBasePageSelVo, false);
        } else {
            allUserIds = crmCustomerBaseTwoService.getBaseMapper().allChargeUserId(crmCustomerBasePageSelVo, false);
        }

        return BaseResult.ofSuccess(crmCommonService.getPageDeptResult(crmCustomerBasePageSelVo, allUserIds));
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
        boolean followupQuery = crmFollowupQueryService.normalizeDynamicFilters(queryVo);
        if (followupQuery) {
            queryVo.setIgnorePermission(false);
        }
        // 部门/分管人筛选换算（与列表入口 dynamicDataPage 口径一致），无命中人员时漏斗应为空
        if (crmCustomerBaseService.setParamUserIds(queryVo)) {
            return new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        }
        if (dictTypeService.selectEsEnabledDictData() && crmPrivateEsService.supportsEsQuery(queryVo)) {
            return esQuery.apply(queryVo, true);
        }
        Page<String> page = new Page<>(queryVo.getPageNum(), queryVo.getPageSize());
        return dbQuery.apply(page, queryVo, true);
    }
}
