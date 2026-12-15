package com.huake.erp.business.controller;

import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.vo.req.BizCostManageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 费用信息关联表(BizCost)表控制层
 *
 * @author sunxk
 * @since 2023-05-04
 */
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "cost")
@Api(tags = "费用信息")
public class BizCostController {

    @Resource
    private BizCostService bizCostService;

    /**
     * 查询单据费用列表信息
     *
     * @param billId   单据id
     * @param billType 单据类型
     * @return 查询结果
     */
    @PostMapping("list/{billId}")
    @ApiOperation(value = "查询单据费用列表信息")
    public BaseResult<List<BizCost>> getCostPage(@PathVariable("billId") Long billId,
                                                 @RequestParam(value = "billType", required = false) Integer billType) {
        return this.bizCostService.getCostList(billId, billType);
    }


    /**
     * 单据费用信息维护
     *
     * @param costManageVo 实体
     * @return 新增结果
     */
    @PostMapping(value = "manage")
    @ApiOperation(value = "单据费用信息维护")
    @SysLog(value = "单据费用信息维护", logType = LogEnumType.UPDATE)
    public BaseResult<Object> manage(@Validated @RequestBody BizCostManageVo costManageVo) {
        return this.bizCostService.costManage(costManageVo);
    }

}

