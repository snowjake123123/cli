package com.huake.erp.mail.controller;

import cn.hutool.core.thread.ThreadUtil;
import com.huake.erp.mail.service.MailFolderInfoService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 邮箱文件夹管理
 *
 * @author xiaokang
 * @since 2025-08-11
 */
@Slf4j
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "folder")
@Api(tags = "邮箱文件夹管理")
public class MailFolderInfoController {

    @Resource
    private MailFolderInfoService mailFolderInfoService;


    /**
     * 已创建的邮箱账号，初始化账号文件夹
     */
    @ApiOperation("初始化账号文件夹")
    @GetMapping(value = "temp/initMailFolder")
    public BaseResult<Object> initMailFolder() {
        return BaseResult.ofSuccess(mailFolderInfoService.initMailFolder(null));
    }


    /**
     * 已创建的邮箱账号，初始化账号文件夹
     */
    @ApiOperation("初始化账号文件夹")
    @PostMapping(value = "temp/initMailFolderByAccountId")
    public BaseResult<Object> initMailFolderByAccountId(@RequestBody List<Long> accountIds) {
        return BaseResult.ofSuccess(mailFolderInfoService.initMailFolder(accountIds));
    }


    /**
     * test
     */
    @ApiOperation("初始化账号文件夹")
    @GetMapping(value = "test")
    public BaseResult<Object> test() {
        log.info("test begin");
        ThreadUtil.sleep(100, TimeUnit.SECONDS);
        log.info("test end");
        return BaseResult.ofSuccess();
    }

}


