package com.huake.erp.common;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import lombok.Data;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Data
public class ImportProcessTask {

    private static Map<Long, ImportProcess> importProcessInfoMap = new ConcurrentHashMap<>();

    public static ImportProcess start() {
        long taskId = IdWorker.getId();
        ImportProcess processInfo = new ImportProcess(taskId);
        importProcessInfoMap.put(taskId, processInfo);
        return processInfo;
    }

    public static void deleteProcessInfo(long taskId) {
        importProcessInfoMap.remove(taskId);
    }


    public static ImportProcess getProcessInfo(long taskId) {
        return importProcessInfoMap.get(taskId);
    }


}