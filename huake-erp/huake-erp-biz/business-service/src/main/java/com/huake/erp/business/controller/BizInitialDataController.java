package com.huake.erp.business.controller;

import com.huake.erp.business.service.imports.BizImportBatchService;
import com.huake.erp.common.vo.BizImportBatchSearchVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 期初数据-列表
 *
 * @author xiaokang
 * @since 2024-01-10
 */
@Api(tags = "期初数据-列表")
@RestController
@RequestMapping(ApiUrlConstant.INITIAL + "data")
public class BizInitialDataController {

    @Resource
    private BizImportBatchService importBatchService;

    @ApiOperation("查询导入数据列表")
    @PostMapping("/list/{billType}")
    public BaseResult<Object> getImportDataList(@PathVariable Integer billType, @RequestBody BizImportBatchSearchVo reqVo) {
        return importBatchService.getImportDataList(billType, reqVo);
    }

    @ApiOperation("查询导入数据批次号列表")
    @GetMapping("/list/batchNo/{billType}")
    public BaseResult<List<String>> getImportBatchNoList(@PathVariable Integer billType) {
        return importBatchService.getImportBatchNoList(billType);
    }

    @ApiOperation("删除导入数据")
    @PostMapping("/delete/{billType}")
    public BaseResult<List<String>> deleteImportData(@PathVariable Integer billType, @RequestBody BizImportBatchSearchVo reqVo) throws Exception {
        return importBatchService.deleteImportData(billType, reqVo.getBillIds());
    }


}
