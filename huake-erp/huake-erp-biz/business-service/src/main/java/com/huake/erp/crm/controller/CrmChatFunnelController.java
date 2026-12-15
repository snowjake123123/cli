package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.CrmChatFunnelService;
import com.huake.erp.crm.vo.req.CrmChatPageReqVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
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

@Api(tags = "chat查询客户漏斗控制层")
@RestController
@RequestMapping(ApiUrlConstant.CRM + "chat/funnel")
public class CrmChatFunnelController {

    @Resource
    private CrmChatFunnelService crmChatFunnelService;

    @PostMapping(value = "user")
    @ApiOperation("获取chat查询客户分管人信息")
    public BaseResult<Page<SysUser>> funnelUser(@RequestBody CrmChatPageReqVo reqVo) {
        return crmChatFunnelService.funnelUser(reqVo);
    }

    @PostMapping(value = "dept")
    @ApiOperation("获取chat查询客户部门信息")
    public BaseResult<Page<SysDept>> funnelDept(@RequestBody CrmChatPageReqVo reqVo) {
        return crmChatFunnelService.funnelDept(reqVo);
    }
}
