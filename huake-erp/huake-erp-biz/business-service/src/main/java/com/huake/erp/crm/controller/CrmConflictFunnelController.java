package com.huake.erp.crm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.service.CrmConflictFunnelService;
import com.huake.erp.crm.vo.req.CrmCustomerConflictReqVo;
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
 * 客户冲突控制器
 *
 * @author heyangyang
 * @since 2022-12-30
 */
@RestController
@RequestMapping(ApiUrlConstant.CRM + "conflict/funnel")
@Api(tags = "客户冲突查询漏斗")
public class CrmConflictFunnelController {

    @Resource
    private CrmConflictFunnelService crmConflictFunnelService;

    @PostMapping(value = "user")
    @ApiOperation("获取冲突查询分管人信息")
    public BaseResult<Page<SysUser>> funnelUser(@RequestBody CrmCustomerConflictReqVo crmConflictDifferentiatedReqVo) {
        return crmConflictFunnelService.funnelUser(crmConflictDifferentiatedReqVo);
    }

    @PostMapping(value = "dept")
    @ApiOperation("获取冲突查询部门信息")
    public BaseResult<Page<SysDept>> funnelDept(@RequestBody CrmCustomerConflictReqVo crmConflictDifferentiatedReqVo) {
        return crmConflictFunnelService.funnelDept(crmConflictDifferentiatedReqVo);
    }


    @ApiOperation("冲突查询客户跟进状态")
    @PostMapping("/trace_status")
    public BaseResult<Page<String>> funnelTraceStatus(@RequestBody CrmCustomerConflictReqVo crmConflictDifferentiatedReqVo) {
        return crmConflictFunnelService.funnelTraceStatus(crmConflictDifferentiatedReqVo);
    }

}
