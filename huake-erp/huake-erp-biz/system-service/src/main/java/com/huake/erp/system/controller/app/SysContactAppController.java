package com.huake.erp.system.controller.app;


import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.system.service.SysContactService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 联系人信息表(SysContact)表控制层
 *
 * @author alan
 * @since 2024-03-20
 */
@RestController
@RequestMapping(value = {ApiUrlConstant.SYSTEM_APP + "contact", ApiUrlConstant.COMMON_APP + "contact"})
@Api(tags = "app端联系人信息表管理")
public class SysContactAppController {
    /**
     * 服务对象
     */
    @Resource
    private SysContactService sysContactService;

    /**
     * app端-对联系人进行校验
     *
     * @param sysContactVo 校验的实体类
     * @return 校验结果
     */
    @PostMapping("check")
    @ApiOperation(value = "app端-对联系人进行校验", notes = "sysContactVo")
    public BaseResult<Object> check(@Validated @RequestBody SysContactVo sysContactVo) {
        return sysContactService.check(sysContactVo, sysContactVo.getModuleId());
    }

}

