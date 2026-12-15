package com.huake.erp.co.controller;

import com.huake.erp.co.entity.CoHoliday;
import com.huake.erp.co.service.CoHolidayService;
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
 * 法定节假日管理表控制层
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@RestController
@RequestMapping(ApiUrlConstant.CO + "holiday")
@Api(tags = "法定节假日管理")
public class CoHolidayController {

    @Resource
    private CoHolidayService coholidayService;

    /**
     * 查询法定节假日
     *
     * @return 单条数据
     */
    @GetMapping("list/{year}")
    @ApiOperation(value = "查询工作时间详情")
    public BaseResult<List<CoHoliday>> getHolidays(@PathVariable String year) {
        return BaseResult.ofSuccess(coholidayService.getHolidaysByYear(year));
    }
}


