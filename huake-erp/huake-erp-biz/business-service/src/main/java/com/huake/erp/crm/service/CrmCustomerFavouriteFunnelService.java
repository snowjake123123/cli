package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.crm.dao.CrmCustomerFavouriteMapper;
import com.huake.erp.crm.entity.CrmCustomerFavourite;
import com.huake.erp.crm.vo.req.CrmCustomerFavouriteSearchVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDeptService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 我的收藏漏斗筛选服务类
 *
 * @author heyangyang
 * @since 2025-10-23
 */

@Service
public class CrmCustomerFavouriteFunnelService extends ServiceImpl<CrmCustomerFavouriteMapper, CrmCustomerFavourite> {

    @Resource
    private CrmCustomerBaseTwoService crmCustomerBaseTwoService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private CrmCommonService crmCommonService;

    /**
     * 收藏列表分管人漏斗筛选
     *
     * @param searchVo 搜索条件
     * @return 分管人信息
     */
    public BaseResult<Page<SysUser>> funnelChargeUser(CrmCustomerFavouriteSearchVo searchVo) {
        setParam(searchVo);
        List<String> allUserIdList = baseMapper.funnelChargeUser(searchVo, false);
        return BaseResult.ofSuccess(crmCommonService.getPageUserResult(searchVo, allUserIdList));
    }

    /**
     * 收藏列表分管人漏斗筛选
     *
     * @param searchVo 搜索条件
     * @return 分管人信息
     */
    public BaseResult<Page<SysUser>> funnelFavouriteUser(CrmCustomerFavouriteSearchVo searchVo) {
        setParam(searchVo);
        List<String> allUserIdList = baseMapper.funnelFavouriteUser(searchVo, false);
        return BaseResult.ofSuccess(crmCommonService.getPageUserResult(searchVo, allUserIdList));
    }

    /**
     * 收藏列表部门漏斗筛选
     *
     * @param searchVo 搜索条件
     * @return 部门信息
     */
    public BaseResult<Page<SysDept>> funnelDept(CrmCustomerFavouriteSearchVo searchVo) {
        setParam(searchVo);
        List<String> allUserIdList = baseMapper.funnelChargeUser(searchVo, false);
        return BaseResult.ofSuccess(crmCommonService.getPageDeptResult(searchVo, allUserIdList));
    }

    /**
     * 收藏列表客户来源漏斗筛选
     *
     * @param searchVo 搜索条件
     * @return 客户来源信息
     */
    public BaseResult<Page<String>> funnelSource(CrmCustomerFavouriteSearchVo searchVo) {
        setParam(searchVo);
        Page<String> page = new Page<>(searchVo.getPageNum(), searchVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelSource(page, searchVo, true));
    }

    /**
     * 跟进状态漏斗筛选
     *
     * @param searchVo 搜索条件
     * @return 跟进状态信息
     */
    public BaseResult<Page<String>> funnelTraceStatus(CrmCustomerFavouriteSearchVo searchVo) {
        setParam(searchVo);
        Page<String> page = new Page<>(searchVo.getPageNum(), searchVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelTraceStatus(page, searchVo, true));
    }

    /**
     * 业务类型漏斗筛选
     *
     * @param searchVo 搜索条件
     * @return 业务类型
     */
    public BaseResult<Page<String>> funnelBusinessType(CrmCustomerFavouriteSearchVo searchVo) {
        setParam(searchVo);
        Page<String> page = new Page<>(searchVo.getPageNum(), searchVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelBusinessType(page, searchVo, true));
    }

    private void setParam(CrmCustomerFavouriteSearchVo searchVo) {
        crmCustomerBaseTwoService.setPageParam(searchVo);
        // 如果有部门漏斗则转换成分管人，查询部门下所有人员id
        if (CollUtil.isNotEmpty(searchVo.getDeptIds())) {
            List<Long> deptIds = searchVo.getDeptIds();
            List<Long> userIds = sysDeptService.getUserIdsByDeptIds(deptIds);
            searchVo.getChargeUserIds().addAll(userIds);
        }
    }
}
