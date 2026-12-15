package com.huake.erp.user.runner;

import com.huake.erp.user.service.SysDictTypeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * @author xiaokang
 * @since 2024-01-30
 */
@Slf4j
@Component
@AutoConfigureBefore(SysDictTypeService.class)
public class DictLoadRunner implements CommandLineRunner {

    @Resource
    private SysDictTypeService dictTypeService;

    @Override
    @Async
    public void run(String... args) {
        log.info("初始化字典数据");
        dictTypeService.resetDictCache();
        log.info("初始化字典数据完成");
    }
}
