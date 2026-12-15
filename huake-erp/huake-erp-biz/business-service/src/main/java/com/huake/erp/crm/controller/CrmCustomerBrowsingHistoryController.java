package com.huake.erp.crm.controller;

import com.huake.erp.crm.service.CrmCustomerBrowsingHistoryService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 客户-用户浏览记录信息 服务类
 *
 * @author heyangyang
 * @since 2023-08-23
 */
@RestController
@RequestMapping(ApiUrlConstant.CRM + "customer/browsing")
@Api(tags = "客户-用户浏览记录信息")
public class CrmCustomerBrowsingHistoryController {

    @Resource
    private CrmCustomerBrowsingHistoryService crmCustomerBrowsingHistoryService;

    /**
     * 是否可以访问客户详情
     *
     * @param customerId 客户id
     * @return 是否可以访问客户详情
     */
    @ApiOperation("是否可以访问客户详情")
    @GetMapping("access/{customerId}")
    @SysLog(value = "是否可以访问客户详情", logType = LogEnumType.UPDATE)
    public BaseResult<Object> access(@PathVariable("customerId") Long customerId) {
        return crmCustomerBrowsingHistoryService.access(customerId);
    }
}
