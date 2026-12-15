package com.huake.erp.mail.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.mail.service.MailReceiveDispenseService;
import com.huake.erp.mail.vo.receive.MailDispenseAccountVo;
import com.huake.erp.mail.vo.receive.MailDispenseRecordVo;
import com.huake.erp.mail.vo.receive.MailDispenseReqVo;
import com.huake.erp.mail.vo.receive.MailDispenseSearchVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 邮件分发服务
 *
 * @author xiaokang
 * @since 2024-04-24
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "dispense")
@Slf4j
@Api(tags = "邮件分发服务")
public class MailDispenseController {

    @Resource
    private MailReceiveDispenseService mailReceiveDispenseService;


    /**
     * 邮件分发
     *
     * @param reqVo 分发入参
     * @return 删除是否成功
     */
    @PostMapping("do")
    @ApiOperation(value = "邮件分发")
    @SysLog(value = "邮件分发", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> dispenseMail(@Validated @RequestBody MailDispenseReqVo reqVo) {
        return mailReceiveDispenseService.dispenseMail(reqVo);
    }


    /**
     * 取消分发
     *
     * @param sourceMailId 分发源邮件ID
     * @return 取消分发是否成功
     */
    @GetMapping(value = "undo/{sourceMailId}/{dispenseType}")
    @ApiOperation(value = "取消分发")
    @SysLog(value = "取消分发", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> undoDispenseMail(@PathVariable("sourceMailId") Long sourceMailId, @PathVariable("dispenseType") Integer dispenseType) {
        return mailReceiveDispenseService.undoDispenseMail(sourceMailId, dispenseType);
    }


    /**
     * 查询邮件分发记录
     *
     * @param sourceMailId 被分发邮件ID
     * @return 分发的邮件ID集合
     */
    @GetMapping(value = "record/{sourceMailId}/{dispenseType}")
    @ApiOperation(value = "查询邮件分发记录")
    public BaseResult<List<MailDispenseAccountVo>> dispenseRecord(@PathVariable("sourceMailId") Long sourceMailId, @PathVariable("dispenseType") Integer dispenseType) {
        return BaseResult.ofSuccess(mailReceiveDispenseService.getDispenseRecord(sourceMailId, dispenseType));
    }


    /**
     * 查询管辖范围内的邮件分发记录
     *
     * @return 分发的邮件ID集合
     */
    @PostMapping(value = "auth/record")
    @ApiOperation(value = "查询管辖范围内的邮件分发记录")
    public BaseResult<Page<MailDispenseRecordVo>> getAuthDispenseRecord(@Validated @RequestBody MailDispenseSearchVo searchVo) {
        return BaseResult.ofSuccess(mailReceiveDispenseService.getAuthDispenseRecord(searchVo));
    }


    /**
     * 查询管辖范围内的邮件分发记录的被分发人
     *
     * @return 被分发人
     */
    @PostMapping(value = "funnel/dispensePerson")
    @ApiOperation(value = "查询管辖范围内的邮件分发记录的被分发人")
    public BaseResult<List<DownListVo>> getAuthDispensePerson(@Validated @RequestBody MailDispenseSearchVo searchVo) {
        return BaseResult.ofSuccess(mailReceiveDispenseService.getAuthDispensePerson(searchVo));
    }


    /**
     * 查询管辖范围内的邮件分发记录的分发人
     *
     * @return 分发人
     */
    @PostMapping(value = "funnel/sourcePerson")
    @ApiOperation(value = "查询管辖范围内的邮件分发记录的分发人")
    public BaseResult<List<DownListVo>> getAuthSourcePerson(@Validated @RequestBody MailDispenseSearchVo searchVo) {
        return BaseResult.ofSuccess(mailReceiveDispenseService.getAuthSourcePerson(searchVo));
    }


}

