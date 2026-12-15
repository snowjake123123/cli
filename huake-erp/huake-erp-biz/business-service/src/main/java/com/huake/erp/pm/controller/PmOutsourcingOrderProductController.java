package com.huake.erp.pm.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.pm.service.PmOutsourcingOrderProductService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
* 委外订单-产品信息表 服务类
*
* @author heyangyang
* @since 2025-08-05
*/
@RestController
@RequestMapping(ApiUrlConstant.PM + "outsourcing/order/product")
public class PmOutsourcingOrderProductController {

    @Resource
    private PmOutsourcingOrderProductService pmOutsourcingOrderProductService;

}
