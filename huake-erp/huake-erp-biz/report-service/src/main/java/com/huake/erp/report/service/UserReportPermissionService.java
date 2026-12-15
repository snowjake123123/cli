package com.huake.erp.report.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.business.vo.req.user.UserPermissionReportVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.report.dao.UserReportPermissionMapper;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 用户权限控制层服务类
 *
 * @author heyangyang
 * @since 2025-04-22
 */
@Service
public class UserReportPermissionService {

    @Resource
    private SysUserService userService;
    @Resource
    private UserReportPermissionMapper userReportPermissionMapper;

    /**
     * 获取用户权限信息
     *
     * @param userPermissionReportVo 查询条件
     * @return 用户权限信息
     */
    public BaseResult<List<SysUser>> getReportUserPermission(UserPermissionReportVo userPermissionReportVo) {
        setParam(userPermissionReportVo);
        return BaseResult.ofSuccess(userReportPermissionMapper.getReportUserPermission(userPermissionReportVo));
    }

    /**
     * 获取部门权限信息
     *
     * @param userPermissionReportVo 查询条件
     * @return 部门信息
     */
    public BaseResult<List<SysDept>> getUserByDeptId(UserPermissionReportVo userPermissionReportVo) {
        setParam(userPermissionReportVo);
        return BaseResult.ofSuccess(userReportPermissionMapper.getReportDeptPermission(userPermissionReportVo));
    }

    /**
     * 参数调整
     *
     * @param userPermissionReportVo 查询条件
     */
    public void setParam(UserPermissionReportVo userPermissionReportVo) {
        userPermissionReportVo.setOrgId(SecurityUtil.getUser().getOrgId());
        if (Objects.nonNull(userPermissionReportVo.getEndDate())) {
            userPermissionReportVo.setEndDate(DateUtil.endOfDay(userPermissionReportVo.getEndDate()));
        }
    }



    /**
     * 获取查询的用户信息
     *
     * @param reqVo 查询条件
     * @return 用户id集合
     */
    public List<SysUser> getQueryUserIds(UserPermissionReportVo reqVo) {
        // 用户精确搜索
        if (CollUtil.isNotEmpty(reqVo.getUserIdList())) {
            return userService.listByIds(reqVo.getUserIdList());
        }
        // 用户默认权限搜索
        return userReportPermissionMapper.getReportUserPermission(reqVo);
    }
}
