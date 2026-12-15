package com.huake.erp.job.jobhandler.file;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.file.service.SysFileService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 无引用文件定时删除任务
 *
 * @author xiaokang
 * @since 2023-04-06
 */
@Slf4j
@Component
public class DeleteUnRelatedFileJob {

    @Resource
    private SysFileService sysFileService;


    /**
     * 无引用文件标记删除 && 无引用文件执行删除
     */
    @XxlJob("deleteUnRelatedFileJobHandler")
    public void deleteUnRelatedFileJobHandler() {
        XxlJobHelper.log("定时任务【无引用文件定时删除任务】============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));


        // 标记删除
        log.info("定时任务start【无引用文件标记删除】==========================={}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        sysFileService.scanAndFlagUnRelatedFile();
        log.info("定时任务end【无引用文件标记删除】==========================={}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));

        // 执行删除
        log.info("定时任务start【无引用文件执行删除】==========================={}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        sysFileService.physicalDeleteUnRelatedFile();
        log.info("定时任务end【无引用文件执行删除】==========================={}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));

    }


    /**
     * 定时清理 OSS 临时目录 temp/（任务名沿用调度中心已配置的名称）
     */
    @XxlJob("deleteTempPreviewFileJobHandler")
    public void deleteTempPreviewFileJobHandler() {
        log.info("定时任务start【定时清理临时文件】==========================={}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        sysFileService.deleteTempFiles();
        log.info("定时任务end【定时清理临时文件】==========================={}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
    }

}
