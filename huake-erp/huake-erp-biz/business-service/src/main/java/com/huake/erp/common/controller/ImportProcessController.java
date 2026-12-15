package com.huake.erp.common.controller;

import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.ImportProcessTask;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * @author xiaokang
 * @since 2024-01-10
 */
@Slf4j
@RestController
@RequestMapping(ApiUrlConstant.COMMON + "import/process")
@Api(tags = "导入进度")
public class ImportProcessController {

    @Resource
    private ImportProgressService importProgressService;

    /**
     * 查询客户导入进度
     *
     * @param taskId 任务ID
     * @return 导入进度信息
     */
    @GetMapping("/{taskId}")
    @ApiOperation(value = "查询导入进度")
    public BaseResult<ImportProcess> getCrmImportProcess(@PathVariable("taskId") long taskId) {
        ImportProcess importProcess = ImportProcessTask.getProcessInfo(taskId);
        if (Objects.isNull(importProcess)) {
            return BaseResult.ofSuccess();
        }
        if (Boolean.TRUE.equals(importProcess.getIsEnd())) {
            ImportProcessTask.deleteProcessInfo(taskId);
        }
        return BaseResult.ofSuccess(importProcess);
    }

    /**
     * 取消导入
     *
     * @param taskId 任务ID
     * @return 导入进度信息
     */
    @GetMapping("cancel/{taskId}")
    @ApiOperation(value = "取消导入")
    public BaseResult<ImportProcess> cancelImport(@PathVariable("taskId") long taskId) {
        ImportProcess importProcess = ImportProcessTask.getProcessInfo(taskId);
        if (Objects.isNull(importProcess)) {
            return BaseResult.ofSuccess();
        }
        if (Boolean.TRUE.equals(importProcess.getIsEnd()) && Boolean.TRUE.equals(importProcess.getImportStatus())) {
            ImportProcessTask.deleteProcessInfo(taskId);
            return BaseResult.ofFail(CommonErrorCode.CANCELLATION_FAILED);
        }
        importProcess.setIsCancel(Boolean.TRUE);
        return BaseResult.ofSuccess(importProcess);
    }

    /**
     * 查询客户导入进度
     *
     * @param taskId 任务ID
     * @return 导入进度信息
     */
    @GetMapping("/redis/{taskId}")
    @ApiOperation(value = "查询导入进度")
    public BaseResult<ImportProcess> getRedisImportProcess(@PathVariable("taskId") long taskId) {
        ImportProcess importProcess = importProgressService.getProgress(taskId);
        if (Objects.isNull(importProcess)) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofSuccess(importProcess);
    }

    /**
     * 取消导入
     *
     * @param taskId 任务ID
     * @return 导入进度信息
     */
    @GetMapping("cancel/redis/{taskId}")
    @ApiOperation(value = "取消导入")
    public BaseResult<ImportProcess> cancelRedisImport(@PathVariable("taskId") long taskId) {
        ImportProcess importProcess = importProgressService.getProgress(taskId);
        if (Objects.isNull(importProcess)) {
            return BaseResult.ofSuccess();
        }
        if (Boolean.TRUE.equals(importProcess.getIsEnd()) && Boolean.TRUE.equals(importProcess.getImportStatus())) {
            return BaseResult.ofFail(CommonErrorCode.CANCELLATION_FAILED, importProcess);
        }
        importProgressService.setImportStatus(taskId);
        return BaseResult.ofSuccess(importProcess);
    }

}
