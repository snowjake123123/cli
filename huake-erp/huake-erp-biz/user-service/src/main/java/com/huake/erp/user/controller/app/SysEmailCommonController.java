package com.huake.erp.user.controller.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.app.SysAppDeptReqVo;
import com.huake.erp.model.system.vo.resp.app.SysAppDeptRespVo;
import com.huake.erp.model.system.vo.resp.app.SysAppEmailUserRespVo;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 移动端邮件数据获取
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-18
 */
@Api(tags = "移动端邮件数据获取-部门信息")
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM_APP + "mail")
public class SysEmailCommonController {

    @Resource
    private SysDeptService deptService;
    @Resource
    private SysUserService userService;

    /**
     * app端获取全部部门信息
     *
     * @return 部门集合
     */
    @ApiOperation("app端获取全部部门信息")
    @PostMapping("/list/dept")
    public BaseResult<List<SysAppDeptRespVo>> listAppAllDept() {
        return deptService.listAppAllDept();
    }

    /**
     * app端根据部门获取员工信息
     *
     * @param reqVo 请求参数
     * @return 员工信息
     */
    @ApiOperation("app端根据部门获取员工信息")
    @PostMapping("/list/user")
    public BaseResult<Page<SysAppEmailUserRespVo>> listAppUserByDept(@RequestBody SysAppDeptReqVo reqVo) {
        return userService.listAppUserByDept(reqVo);
    }

}
