package com.huake.erp.business.controller;

import com.huake.erp.business.entity.BizSaleQuotationExpense;
import com.huake.erp.business.service.BizSaleQuotationExpenseService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 销售报价单相关费用信息接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-13
 */
@Api(tags = "销售报价单相关费用信息接口")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "quotation/expense")
public class BizSaleQuotationExpenseController {

    @Resource
    private BizSaleQuotationExpenseService expenseService;

    /**
     * 根据报价单id的集合获取报价单费用信息
     *
     * @param ids 报价单id集合
     * @return 报价单费用信息集合
     */
    @ApiOperation("根据报价单id的集合获取报价单费用信息")
    @PostMapping("/get/list")
    public BaseResult<List<BizSaleQuotationExpense>> findByQuotationIds(@RequestBody List<Long> ids) {
        return expenseService.findByQuotationIds(ids);
    }

}
