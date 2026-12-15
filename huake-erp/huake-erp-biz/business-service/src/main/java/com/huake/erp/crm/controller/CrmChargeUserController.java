package com.huake.erp.crm.controller;

import com.huake.erp.crm.service.CrmChargeUserService;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 客户分管人
 *
 * @author heyangyang
 * @since 2023-04-19
 */
@Api(tags = "客户分管人管理")
@RestController
@RequestMapping(ApiUrlConstant.CRM + "charge")
public class CrmChargeUserController {

    @Resource
    private CrmChargeUserService crmChargeUserService;

    /**
     * 根据客户id获取现有分管人信息(分管人去除当前登录人信息,新增客户指导建议使用)
     *
     * @param customerId 客户id
     * @return 客户现有分管人信息
     */
    @GetMapping("/user/{customerId}")
    @ApiOperation("根据客户id获取现有分管人信息")
    public BaseResult<List<CrmChargeUserVo>> getChargeUserByCustomerId(@PathVariable("customerId") Long customerId) {
        return crmChargeUserService.getCrmChargeUserByCustomIds(customerId, Boolean.FALSE);
    }

}
