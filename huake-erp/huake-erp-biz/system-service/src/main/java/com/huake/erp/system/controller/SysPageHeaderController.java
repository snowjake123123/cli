package com.huake.erp.system.controller;

import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.resp.SysPageHeaderRespVo;
import com.huake.erp.user.service.SysPageHeaderService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 系统页眉数据获取控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-18
 */
@Api(tags = "系统页眉数据获取控制层")
@RestController
@RequestMapping(ApiUrlConstant.HEADER)
public class SysPageHeaderController {

    @Resource
    private SysPageHeaderService pageHeaderService;


    /**
     * 获取页眉数据
     *
     * @return 页眉数据
     */
    @ApiOperation("获取页眉数据")
    @PostMapping("logo")
    public BaseResult<SysPageHeaderRespVo> getPageHeader() {
        SysPageHeaderRespVo pageHeader = pageHeaderService.getPageHeader();
        pageHeader.setFileUploadType(SpringUtil.getProperty("file.type"));
        return BaseResult.ofSuccess(pageHeader);
    }

}
