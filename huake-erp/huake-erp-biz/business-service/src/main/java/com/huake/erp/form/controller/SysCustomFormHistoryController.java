package com.huake.erp.form.controller;

import com.huake.erp.form.service.SysCustomFormHistoryService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import io.swagger.annotations.Api;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 自定义表单历史 Controller
 *
 * @author 杨海生
 * @since 2026-03-11
 */
@RestController
@RequestMapping(ApiUrlConstant.FORM + "custom/history")
@Api(tags = "自定义表单历史")
public class SysCustomFormHistoryController {

    @Resource
    private SysCustomFormHistoryService sysCustomFormHistoryService;
}
