package com.huake.erp.crm.controller;

import com.huake.erp.crm.service.CrmCustomerImportService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;

@RestController
@RequestMapping(ApiUrlConstant.CRM + "custom/base/jiuFire")
@Api(tags = "客户档案数据导入")
public class CrmCustomerImportController {

    @Resource
    private CrmCustomerImportService crmCustomerImportService;

    @PostMapping("/importPrivateCustomer")
    @SysLog(value = "私海客户档案导入", logType = LogEnumType.INSERT)
    @ApiOperation("私海客户档案导入")
    @CacheEvict(cacheNames = "crm", allEntries = true)
    public BaseResult<Object> importPrivateCustomer(@RequestParam("file") MultipartFile file) {
        return crmCustomerImportService.importPrivateCustomer(file);
    }

    @PostMapping("/importOpenCustomer")
    @SysLog(value = "公海客户档案导入", logType = LogEnumType.INSERT)
    @ApiOperation("公海客户档案导入")
    @CacheEvict(cacheNames = "crm", allEntries = true)
    public BaseResult<Object> importOpenCustomer(@RequestParam("file") MultipartFile file) {
        return crmCustomerImportService.importOpenCustomer(file);
    }

}
