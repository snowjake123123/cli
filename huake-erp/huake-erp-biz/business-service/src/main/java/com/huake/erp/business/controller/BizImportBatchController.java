package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.imports.BizImportBatchService;
import com.huake.erp.common.entity.BizImportBatch;
import com.huake.erp.common.vo.BizImportBatchSearchVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 批次管理
 *
 * @author xiaokang
 * @since 2024-01-10
 */
@Api(tags = "期初数据-导入批次记录")
@RestController
@RequestMapping(ApiUrlConstant.INITIAL + "import")
public class BizImportBatchController {

    @Resource
    private BizImportBatchService importBatchService;

    @ApiOperation("查询导入记录列表")
    @PostMapping("/list/{billType}")
    public BaseResult<Page<BizImportBatch>> getList(@PathVariable Integer billType, @RequestBody BizImportBatchSearchVo reqVo) {
        return importBatchService.getList(billType, reqVo);
    }

    @ApiOperation("删除导入批次")
    @DeleteMapping("/delete/{billType}/{batchId}")
    @SysLog(value = "删除导入批次", logType = LogEnumType.DEL)
    @CacheEvict(cacheNames = {"crm", "product", "bp"}, allEntries = true)
    public BaseResult<Integer> deleteImportBatch(@PathVariable Integer billType,
                                                 @PathVariable Long batchId) throws Exception {
        return importBatchService.deleteImportBatch(billType, batchId);
    }

    @ApiOperation("清空所有导入批次")
    @DeleteMapping("/empty/{billType}")
    @SysLog(value = "清空所有导入批次", logType = LogEnumType.DEL)
    @CacheEvict(cacheNames = {"crm", "product", "bp"}, allEntries = true)
    public BaseResult<Integer> emptyImportBatch(@PathVariable Integer billType) throws Exception {
        return importBatchService.emptyImportBatch(billType);
    }


}
