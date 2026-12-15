package com.huake.erp.pm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.pm.service.PmProductionRequisitionMaterialService;
import com.huake.erp.pm.vo.req.PmProductionRequisitionMaterialReqVo;
import com.huake.erp.pm.vo.resp.PmProductionRequisitionMaterialRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 生产领料单基础信息表 服务类
 *
 * @author heyangyang
 * @since 2025-07-21
 */
@RestController
@Api(tags = "生产领料单物料管理")
@RequestMapping(ApiUrlConstant.PM + "requisition/material")
public class PmProductionRequisitionMaterialController {

    @Resource
    private PmProductionRequisitionMaterialService pmProductionRequisitionMaterialService;

    @ApiOperation("物料产品领料数量")
    @PostMapping("/page")
    public BaseResult<Page<PmProductionRequisitionMaterialRespVo>> page(@Validated @RequestBody PmProductionRequisitionMaterialReqVo reqVo) {
        return pmProductionRequisitionMaterialService.page(reqVo);
    }

}
