package com.huake.erp.report.controller;

import com.huake.erp.business.vo.req.user.UserPermissionReportVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.report.service.UserReportPermissionService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 用户权限控制层
 *
 * @author heyangyang
 * @since 2025-04-22
 */
@RestController
@Api(tags = "用户权限控制层")
@RequestMapping(ApiUrlConstant.REPORT)
public class UserPermissionController {

    @Resource
    private UserReportPermissionService userReportPermissionService;

    /**
     * 用户权限控制层用户数据查询
     *
     * @param userPermissionReportVo 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    @ApiOperation("用户权限控制层用户数据查询")
    @PostMapping("user/permission")
    public BaseResult<List<SysUser>> permission(@RequestBody UserPermissionReportVo userPermissionReportVo) {
        return userReportPermissionService.getReportUserPermission(userPermissionReportVo);
    }

    @ApiOperation("根据部门获取人员信息")
    @PostMapping("/dept/permission")
    public BaseResult<List<SysDept>> getUserByDeptId(@RequestBody UserPermissionReportVo userPermissionReportVo) {
        return userReportPermissionService.getUserByDeptId(userPermissionReportVo);
    }

}
