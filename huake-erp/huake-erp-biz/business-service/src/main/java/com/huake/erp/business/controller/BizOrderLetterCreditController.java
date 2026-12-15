package com.huake.erp.business.controller;

import com.huake.erp.business.entity.BizOrderLetterCredit;
import com.huake.erp.business.service.BizOrderLetterCreditService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 销售订单信用证信息 服务类
 *
 * @author heyangyang
 * @since 2023-12-15
 */
@Api(tags = "出口订单")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "export/order/letter/credit")
@Slf4j
public class BizOrderLetterCreditController {

    @Resource
    private BizOrderLetterCreditService bizOrderLetterCreditService;

    /**
     * 根据订单id获取信用证信息
     *
     * @param orderId 销售订单id
     * @return 信用证信息
     */
    @PostMapping("{orderId}")
    @ApiOperation("根据订单id获取信用证信息")
    public BaseResult<BizOrderLetterCredit> getLetterCreditByOrderId(@PathVariable("orderId") Long orderId) {
        return bizOrderLetterCreditService.getLetterCreditByOrderId(orderId);
    }

    /**
     * 编辑信用证信息
     *
     * @param letterCredit 信用证信息
     * @return 编辑结果
     */
    @PostMapping("edit")
    @ApiOperation("编辑信用证信息")
    public BaseResult<Integer> edit(@RequestBody BizOrderLetterCredit letterCredit) {
        return bizOrderLetterCreditService.edit(letterCredit);
    }


}
