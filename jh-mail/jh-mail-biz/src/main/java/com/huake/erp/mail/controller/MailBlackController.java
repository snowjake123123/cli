package com.huake.erp.mail.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.mail.service.MailAccountSettingService;
import com.huake.erp.mail.service.MailBlackService;
import com.huake.erp.mail.vo.black.MailBlackAddVo;
import com.huake.erp.mail.vo.black.MailBlackReqVo;
import com.huake.erp.mail.vo.black.MailBlackRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 邮件黑名单服务
 *
 * @author xiaokang
 * @since 2024-10-30
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "black")
@Api(tags = "邮件黑名单")
public class MailBlackController {

    @Resource
    private MailBlackService mailBlackService;

    @Resource
    private MailAccountSettingService accountSettingService;

    /**
     * 批量查询是否在黑名单列表
     *
     * @param blackReqVo 查询发件人
     * @return 单条数据
     */
    @PostMapping("inBlackList")
    @ApiOperation(value = "批量查询是否在黑名单列表")
    public BaseResult<MailBlackReqVo> inBlackList(@Validated @RequestBody MailBlackReqVo blackReqVo) {
        mailBlackService.inBlackList(blackReqVo);
        return BaseResult.ofSuccess(blackReqVo);
    }


    /**
     * 拉黑邮件
     *
     * @param blackReqVo 拉黑邮件入参
     * @return 删除拉黑成功
     */
    @PostMapping(value = "addBlacklist")
    @ApiOperation(value = "拉黑邮件")
    @SysLog(value = "拉黑邮件", logType = LogEnumType.INSERT)
    public BaseResult<Object> addBlacklist(@RequestBody @Validated MailBlackAddVo blackReqVo) {
        return mailBlackService.addBlacklist(blackReqVo);
    }


    /**
     * 查询我拉黑的邮箱地址
     *
     * @return 拉黑的邮箱地址
     */
    @PostMapping(value = "getMyBlacklist")
    @ApiOperation(value = "查询我拉黑的邮箱地址")
    public BaseResult<Page<MailBlackRespVo>> getMyBlacklist(@RequestBody PageVO pageVO) {
        return BaseResult.ofSuccess(accountSettingService.getMyBlacklist(pageVO));
    }


    /**
     * 移除黑名单
     *
     * @return 是否移除成功
     */
    @PostMapping(value = "removeBlack")
    @ApiOperation(value = "移除黑名单")
    public BaseResult<Boolean> removeBlacklist(@RequestParam(value = "mailAddress") String mailAddress) {
        return BaseResult.ofSuccess(mailBlackService.removeBlack(mailAddress));
    }


}

