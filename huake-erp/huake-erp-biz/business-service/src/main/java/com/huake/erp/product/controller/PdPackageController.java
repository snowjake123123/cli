package com.huake.erp.product.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.service.PdPackageService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 产品包装信息控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-09-04
 */
@RestController
@Api(tags = "产品包装信息控制层")
@RequestMapping(ApiUrlConstant.PRODUCT + "package")
public class PdPackageController {

    @Resource
    private PdPackageService pdPackageService;

    @ApiOperation("根据产品id查询产品包装信息")
    @PostMapping("/listByPdId/{id}")
    public BaseResult<List<PdPackage>> listByPdId(@PathVariable("id") Long id) {
        return BaseResult.ofSuccess(pdPackageService.listByPdId(id));
    }


}
