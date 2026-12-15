package com.huake.erp.product.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.service.PdBomOperationRecordService;
import com.huake.erp.product.vo.req.PdBomOperationRecordPageReqVo;
import com.huake.erp.product.vo.resp.PdBomOperationRecordPageRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * bom 辅料表 服务类
 *
 * @author heyangyang
 * @since 2025-07-02
 */
@Api(tags = "BOM操作记录")
@RestController
@RequestMapping(ApiUrlConstant.BOM + "record")
public class PdBomOperationRecordController {

    @Resource
    private PdBomOperationRecordService pdBomOperationRecordService;

    @ApiOperation("添加BOM操作记录")
    @PostMapping("/page")
    public BaseResult<Page<PdBomOperationRecordPageRespVo>> insert(@RequestBody @Validated PdBomOperationRecordPageReqVo reqVo) {
        return pdBomOperationRecordService.page(reqVo);
    }

}
