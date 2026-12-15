package com.huake.erp.fms.controller;

import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.service.FmsApplyBillRelationOrderService;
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
 * 付款/退款申请单关联订单信息接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-01
 */
@Api(tags = "付款(退款)申请单关联订单信息接口")
@RestController
@RequestMapping(ApiUrlConstant.FMS + "apply_relation/order")
public class FmsApplyBillRelationOrderController {

    @Resource
    private FmsApplyBillRelationOrderService applyBillRelationOrderService;

    /**
     * 根据申请单id查询关联订单列表
     *
     * @param id 付款申请单id
     * @return 关联订单列表
     */
    @ApiOperation("根据申请单id查询关联订单列表")
    @PostMapping("/relation_bill/{id}")
    public BaseResult<List<FmsApplyBillRelationOrder>> findRelationBills(@PathVariable("id") Long id) {
        return applyBillRelationOrderService.findByBillId(id);
    }

}
