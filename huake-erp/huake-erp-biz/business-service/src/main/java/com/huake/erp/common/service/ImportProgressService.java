package com.huake.erp.common.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.model.base.constants.ImportRedisConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import lombok.extern.slf4j.Slf4j;
import org.apache.fory.util.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 导入进度公共服务类
 *
 * @author heyangyang
 * @since 2025-12-09
 */

@Service
@Slf4j
public class ImportProgressService {

    /**
     * 开始导入
     *
     * @return 进度对象
     */
    public ImportProcess start() {
        long taskId = IdWorker.getId();
        ImportProcess processInfo = new ImportProcess(taskId);
        setProgress(processInfo);
        return processInfo;
    }

    /**
     * 设置导入进度
     *
     * @param importProcess 进度对象
     */
    public void setProgress(ImportProcess importProcess) {
        String importProcessStr = JSON.toJSONString(importProcess);
        RedisUtil.strSet(ImportRedisConstants.REDIS_IMPORT_PROGRESS_KEY_PREFIX + importProcess.getTaskId(), importProcessStr, NumberConstants.LONG_SIX_HUNDRED);
    }

    /**
     * 设置导入状态
     *
     * @param taskId 任务ID
     */
    public void setImportStatus(Long taskId) {
        RedisUtil.strSet(ImportRedisConstants.REDIS_IMPORT_PROGRESS_CANCEL + taskId, "1", NumberConstants.LONG_SIX_HUNDRED);
    }


    /**
     * 结束导入进度
     *
     * @param importProcess 进度对象
     */
    public void endProgress(ImportProcess importProcess) {
        importProcess.setProgress(100.0);
        importProcess.end();
        setProgress(importProcess);
    }

    /**
     * 获取导入进度
     *
     * @param taskId 进度对象
     */
    public ImportProcess getProgress(Long taskId) {
        String importProcessStr = RedisUtil.strGet(ImportRedisConstants.REDIS_IMPORT_PROGRESS_KEY_PREFIX + taskId);
        if (StringUtils.isNotBlank(importProcessStr)) {
            ImportProcess importProcess = JSON.parseObject(importProcessStr, ImportProcess.class);
            return importProcess;
        }
        return null;
    }

    /**
     * 逐行循环的进度：从 from 走到 to，只在进度整数变化时（以及最后一行）检查取消并写一次进度。
     * 每行都写的话，每行要读一次取消状态、再把含全部提示的结果整份序列化写一次，5 万行约 10 万次 Redis 往返。
     *
     * @param importProcess 导入进度
     * @param irList        导入结果
     * @param from          起始进度
     * @param to            结束进度
     * @param total         总行数
     * @return 每处理完一行调用一次 {@link RowProgress#advance()}
     */
    public RowProgress rowProgress(ImportProcess importProcess, List<ImportValidatorResult> irList, int from, int to, int total) {
        return new RowProgress(importProcess, irList, from, to, total);
    }

    /**
     * 逐行进度
     */
    public final class RowProgress {
        private final ImportProcess importProcess;
        private final List<ImportValidatorResult> irList;
        private final int from;
        private final int to;
        private final int total;
        private int done;
        private int reported;

        private RowProgress(ImportProcess importProcess, List<ImportValidatorResult> irList, int from, int to, int total) {
            this.importProcess = importProcess;
            this.irList = irList;
            this.from = from;
            this.to = to;
            this.total = total;
            this.reported = from;
        }

        /**
         * 处理完一行
         */
        public void advance() {
            done++;
            int current = total == 0 ? to : from + (int) ((long) (to - from) * done / total);
            if (current != reported || done >= total) {
                reported = current;
                importProcess.setProcessWithResult(current, irList);
                setProgress(importProcess);
            }
        }
    }
}
