package com.huake.erp.system.controller;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysRuleFieldWidth;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysRuleFieldWidthService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 系统字段宽度配置(SysRuleFieldWidth)表控制层
 *
 * @author sunxk
 * @since 2023-12-06
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "sysRuleFieldWidth")
@Api(tags = "表格字段宽度配置")
public class SysRuleFieldWidthController {

    @Resource
    private SysRuleFieldWidthService sysRuleFieldWidthService;

    /**
     * 分页查询
     *
     * @param pageType 页面类型
     * @return 查询结果
     */
    @GetMapping("get/{pageType}")
    @ApiOperation(value = "列表查询")
    public BaseResult<List<SysRuleFieldWidth>> getList(@PathVariable("pageType") Integer pageType, HttpServletRequest servletRequest) {
        String menuKey = servletRequest.getHeader(CommonConstants.MENU_KEY);
        SecurityUserInfo user = SecurityUtil.getUser();
        return BaseResult.ofSuccess(sysRuleFieldWidthService.getList(user.getUserId(), user.getOrgId(), menuKey, pageType));
    }


    /**
     * 配置系统字段宽度
     *
     * @param ruleFieldWidth 实体
     * @return 新增结果
     */
    @PostMapping(value = "upsert")
    @ApiOperation(value = "配置系统字段宽度")
    @SysLog(value = "配置系统字段宽度", logType = LogEnumType.INSERT)
    public BaseResult<Boolean> insertOrUpdate(@Validated @RequestBody SysRuleFieldWidth ruleFieldWidth) {
        return this.sysRuleFieldWidthService.insertOrUpdate(SecurityUtil.getUser(), ruleFieldWidth);
    }


}

