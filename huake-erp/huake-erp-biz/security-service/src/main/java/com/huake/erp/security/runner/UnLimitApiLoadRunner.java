package com.huake.erp.security.runner;

import com.huake.erp.user.service.SysRepeatedLimitApiService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * @author xiaokang
 * @since 2024-01-30
 */
@Slf4j
@Component
public class UnLimitApiLoadRunner implements CommandLineRunner {


    @Resource
    private SysRepeatedLimitApiService repeatedLimitApiService;

    @Override
    public void run(String... args) {
        //[API防抖提交限制表]]放入map中
        repeatedLimitApiService.loadApi2Cache();
    }

}
