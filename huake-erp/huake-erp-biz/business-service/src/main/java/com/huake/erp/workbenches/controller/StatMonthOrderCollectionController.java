package com.huake.erp.workbenches.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.workbenches.service.StatMonthOrderCollectionService;
import com.huake.erp.workbenches.vo.resp.StatMonthOrderCollectionTopVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 月收款信息表 服务类
 *
 * @author heyangyang
 * @since 2023-07-13
 */
@RestController
@RequestMapping(ApiUrlConstant.WORK_BENCH + "month/order/collection")
@Api(tags = "当月top")
public class StatMonthOrderCollectionController {

    @Resource
    private StatMonthOrderCollectionService statMonthOrderCollectionService;

    /**
     * 当月top数据获取
     *
     * @return 当月top数据获取
     */
    @GetMapping(value = "top")
    @ApiOperation("工作台-当月top数据获取")
    public BaseResult<List<StatMonthOrderCollectionTopVo>> top() {
        return statMonthOrderCollectionService.top();
    }

}
