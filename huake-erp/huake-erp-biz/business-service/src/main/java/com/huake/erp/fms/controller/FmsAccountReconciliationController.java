package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.service.FmsAccountReconciliationService;
import com.huake.erp.fms.vo.req.FmsAccountReconciliationReqVo;
import com.huake.erp.fms.vo.resp.FmsAccountReconciliationPageVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 往来对账控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-08-29
 */
@Api(tags = "往来对账控制层")
@RestController
@RequestMapping(ApiUrlConstant.FMS + "reconciliation")
public class FmsAccountReconciliationController {

    @Resource
    private FmsAccountReconciliationService accountReconciliationService;

    /**
     * 列表查询
     *
     * @param reqVo 查询参数
     * @return 往来对账列表
     */
    @ApiOperation("列表查询")
    @PostMapping("/list")
    public BaseResult<Page<FmsAccountReconciliationPageVo>> findList(@RequestBody FmsAccountReconciliationReqVo reqVo) {
        return accountReconciliationService.listAccountReconciliation(reqVo);
    }

}
