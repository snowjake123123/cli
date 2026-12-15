package com.huake.erp.fms.controller;

import com.huake.erp.fms.service.FmsApplyBillRelationExpenseService;
import com.huake.erp.fms.vo.resp.FmsApplyBillRelationExpenseListVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 付款/退款申请单关联订单费用信息接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-01
 */
@Api(tags = "退款申请单关联订单费用信息接口")
@RestController
@RequestMapping(ApiUrlConstant.FMS + "apply_relation/expense")
public class FmsApplyBillRelationExpenseController {

    @Resource
    private FmsApplyBillRelationExpenseService applyBillRelationExpenseService;

    /**
     * 根据关联订单id查询相关费用详情
     *
     * @param id 关联订单id
     * @return 费用详情集合
     */
    @ApiOperation("根据关联订单id查询相关费用详情")
    @PostMapping("/list/expense/{id}")
    public BaseResult<List<FmsApplyBillRelationExpenseListVo>> findRelationExpenseList(@PathVariable("id") Long id) {
        return applyBillRelationExpenseService.findRelationExpenseList(id);
    }

}
