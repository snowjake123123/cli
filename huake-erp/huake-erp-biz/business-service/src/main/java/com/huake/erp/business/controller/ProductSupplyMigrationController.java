package com.huake.erp.business.controller;

import com.huake.erp.business.service.ProductSupplyMigrationService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 一货多供初始化控制层
 *
 * @author heyangyang
 * @since 2026-04-21
 */
@Api(tags = "一货多供历史数据迁移实现类")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "/product/supply")
public class ProductSupplyMigrationController {

    @Resource
    private ProductSupplyMigrationService productSupplyMigrationService;

    @ApiOperation("一货多供历史数据迁移")
    @PostMapping("/migration")
    @SysLog(logType = LogEnumType.INSERT, expression = "一货多供历史数据迁移")
    public BaseResult<BaseResult<Void>> migration() {
        return productSupplyMigrationService.migration();
    }

}
