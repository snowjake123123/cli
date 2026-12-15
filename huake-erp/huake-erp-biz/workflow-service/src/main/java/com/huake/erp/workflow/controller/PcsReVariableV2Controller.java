package com.huake.erp.workflow.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.entity.PcsReVariable;
import com.huake.erp.workflow.service.PcsReVariableService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author wangkai
 * @since 2023-03-10
 */
@RestController
@Api(tags = "流程变量管理V2.0")
@RequestMapping(ApiUrlConstant.WORKFLOW + "v2/re/variable")
public class PcsReVariableV2Controller {

    @Resource
    private PcsReVariableService variableService;

    /**
     * 查询所有
     *
     * @param billId 单据ID
     * @return 结果
     */
    @GetMapping("list/{billId}")
    @ApiOperation(value = "查询所有事件", notes = "categoryId")
    public BaseResult<List<PcsReVariable>> list(@PathVariable("billId") Long billId) {
        return variableService.list(billId);
    }

}
