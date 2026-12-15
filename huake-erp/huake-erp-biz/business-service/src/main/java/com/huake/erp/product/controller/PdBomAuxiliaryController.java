package com.huake.erp.product.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.service.PdBomAuxiliaryService;
import com.huake.erp.product.vo.resp.PdBomAuxiliaryExternalRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * bom基本信息表 服务类
 *
 * @author heyangyang
 * @since 2025-06-30
 */
@Api(tags = "BOM清单")
@RestController
@RequestMapping(ApiUrlConstant.BOM + "auxiliary")
public class PdBomAuxiliaryController {

    @Resource
    private PdBomAuxiliaryService pdBomAuxiliaryService;

    /**
     * 销售订单/其他订单获取客户团队信息数据
     */
    @ApiOperation("销售订单/其他订单获取客户团队信息数据")
    @GetMapping("/external/list/{bomId}")
    public BaseResult<List<PdBomAuxiliaryExternalRespVo>> listAuxiliaryDetailByBomId(@PathVariable Long bomId) {
        return pdBomAuxiliaryService.listAuxiliaryExternalByBomId(bomId);
    }


}
