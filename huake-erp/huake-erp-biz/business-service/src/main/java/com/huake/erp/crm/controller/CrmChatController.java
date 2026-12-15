package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.CrmChatService;
import com.huake.erp.crm.vo.req.CrmChatPageReqVo;
import com.huake.erp.crm.vo.resp.CrmChatPageRespVo;
import com.huake.erp.crm.vo.resp.CrmChatPermissionRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * chat列表查询服务类
 *
 * @author heyangyang
 * @since 2025-12-02
 */

@Api(tags = "chat查询客户信息控制层")
@RestController
@RequestMapping(ApiUrlConstant.CRM + "chat/")
public class CrmChatController {

    @Resource
    private CrmChatService crmChatService;

    @PostMapping("page")
    @ApiOperation("分页列表查询")
    public BaseResult<Page<CrmChatPageRespVo>> page(@RequestBody CrmChatPageReqVo reqVo) {
        return crmChatService.page(reqVo);
    }

    @GetMapping("permission/{customerId}")
    @ApiOperation("查询详情")
    public BaseResult<CrmChatPermissionRespVo> getPermissionByCustomerId(@PathVariable("customerId") Long customerId) {
        return crmChatService.getPermissionByCustomerId(customerId);
    }

}
