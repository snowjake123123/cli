package com.huake.erp.wms.controller;


import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.service.WmsDeclarationContractService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;


/**
 * 报关合同控制层
 *
 * @author jiangzc
 * @since 2023-05-26
 */

@RestController
@Api(tags = "报关合同")
@RequestMapping(ApiUrlConstant.WMS + "declaration/contract")
public class WmsDeclarationContractController {

    @Resource
    private WmsDeclarationContractService declarationContractBaseService;

    /**
     * 导出报检委托书
     *
     * @return 导入结果
     */
    @ApiOperation("导出报检委托书")
    @PostMapping("export")
    public BaseResult<Object> excelExport(HttpServletResponse response) throws IOException {
        return declarationContractBaseService.export(response);
    }
}


