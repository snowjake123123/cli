package com.huake.erp.common;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.model.base.constants.ImportRedisConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.vo.ImportResult;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.apache.fory.util.StringUtils;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * @author xiaokang
 * @since 2024-01-09
 */
@Getter
@Setter
@ToString
@Slf4j
public class ImportProcess implements Serializable {

    @Serial
    private static final long serialVersionUID = -5612160055913490738L;

    /**
     * 任务ID
     */
    private Long taskId;

    /**
     * 数据总数
     */
    private Long totalRows;

    /**
     * 进度比例
     */
    private Double progress = 0d;

    /**
     * 导入结果
     */
    private Boolean importStatus = false;


    /**
     * 导入是否结束
     */
    private Boolean isEnd = false;

    /**
     * 取消结果
     */
    private Boolean cancelStatus = false;


    /**
     * 导入是否取消
     */
    private Boolean isCancel = false;
    /**
     * 错误提示shuju
     */
    private Boolean isNeedErrorFile = false;
    private String errorExcelFileName;
    private int headRowIndex;
    private String url;

    /**
     * 导入结果
     */
    private List<ImportValidatorResult> importResultList = Lists.newArrayList();

    private static final String REDIS_IMPORT_PROGRESS_KEY_PREFIX = "import:progress:";

    // 需要返回解析后的数据
    private JSONObject parsedData;

    public ImportProcess() {
    }

    public ImportProcess(long taskId) {
        this.taskId = taskId;
    }

    /**
     * 检查取消状态（从Redis读取最新状态）
     */
    private void checkCancelStatus() {
        log.info("任务ID:", taskId);
        if (taskId != null) {
            String importProcessStr = RedisUtil.strGet(ImportRedisConstants.REDIS_IMPORT_PROGRESS_CANCEL + taskId);
            log.info("检查取消状态: 任务ID: {}, 是否取消: {}", taskId, StringUtils.isNotBlank(importProcessStr));
            if (StringUtils.isNotBlank(importProcessStr)) {
                this.isCancel = true;
            }
        }
    }

    public void setProcessWithResult(double process, List<ImportValidatorResult> importResultList) {
        // 先从Redis检查取消状态
        checkCancelStatus();
        if (Boolean.TRUE.equals(isCancel)) {
            this.progress = process;
            importResultList.add(ImportValidatorResult.error("导入已取消！"));
            this.importResultList = importResultList;
            cancelStatus = Boolean.TRUE;
            throw new ServiceException(CommonErrorCode.IMPORT_CANCELLED);
        }
        this.progress = process;
        this.importResultList = importResultList;
    }

    public void setProgress(Double progress) {
        // 先从Redis检查取消状态
        checkCancelStatus();
        if (Boolean.TRUE.equals(isCancel)) {
            importResultList.add(ImportValidatorResult.error("导入已取消！"));
            cancelStatus = Boolean.TRUE;
            throw new ServiceException(CommonErrorCode.IMPORT_CANCELLED);
        }
        this.progress = progress;
    }

    public void setImportStatus(Boolean importStatus) {
        // 先从Redis检查取消状态
        checkCancelStatus();
        if (Boolean.TRUE.equals(isCancel)) {
            importResultList.add(ImportValidatorResult.error("导入已取消！"));
            cancelStatus = Boolean.TRUE;
            throw new ServiceException(CommonErrorCode.IMPORT_CANCELLED);
        }
        this.importStatus = importStatus;
    }

    /**
     * 设置结束导入进度
     *
     * @param errorMsg 错误信息
     */
    public void setEndImportProcess(String errorMsg) {
        List<ImportResult> results = new ArrayList<>();
        results.add(ImportResult.error(errorMsg));
        ImportValidatorResult importValidatorResult = new ImportValidatorResult();
        importValidatorResult.setResults(results);
        List<ImportValidatorResult> irList = Lists.newArrayList();
        irList.add(importValidatorResult);
        this.setProcessWithResult(100, irList);
    }

    public ImportProcess refreshImportProcess() {
        String importProcessStr = RedisUtil.strGet(REDIS_IMPORT_PROGRESS_KEY_PREFIX + taskId);
        if (StringUtils.isNotBlank(importProcessStr)) {
            ImportProcess importProcess = JSON.parseObject(importProcessStr, ImportProcess.class);
            return importProcess;
        }
        return null;
    }

    public void end() {
        this.isEnd = true;
    }

}