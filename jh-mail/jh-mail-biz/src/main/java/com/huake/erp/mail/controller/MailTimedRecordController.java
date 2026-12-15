package com.huake.erp.mail.controller;

import com.huake.erp.mail.entity.MailTimedRecord;
import com.huake.erp.mail.service.MailTimedRecordService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 邮件定时记录控制器
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "/timed/record")
@Api(tags = "邮件定时记录服务")
public class MailTimedRecordController {

    @Resource
    private MailTimedRecordService timedRecordService;

    /**
     * 扫描所有未发送的定时邮件
     *
     * @return 定时邮件记录列表
     */
    @GetMapping("scanAllUnTimed")
    @ApiOperation(value = "扫描所有未发送的定时邮件")
    public BaseResult<List<MailTimedRecord>> scanAllUnTimed() {
        return BaseResult.ofSuccess(timedRecordService.scanAllUnTimed());
    }

    /**
     * 更新定时邮件状态
     *
     * @param timedRecords 定时邮件记录列表
     */
    @PostMapping("updateTimedStatus")
    @ApiOperation(value = "更新定时邮件状态")
    public BaseResult<Void> updateTimedStatus(@RequestBody List<MailTimedRecord> timedRecords) {
        timedRecordService.updateTimedStatus(timedRecords);
        return BaseResult.ofSuccess();
    }
}
