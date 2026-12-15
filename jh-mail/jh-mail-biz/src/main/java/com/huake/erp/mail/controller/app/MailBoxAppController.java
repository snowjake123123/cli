package com.huake.erp.mail.controller.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.mail.service.MailInfoService;
import com.huake.erp.mail.vo.MailSearchVo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 邮件收件记录表(MailReceiveRecord)表控制层
 *
 * @author sunxk
 * @since 2023-02-13
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL_APP + "box")
@Api(tags = "邮件查询移动端服务")
public class MailBoxAppController {

    @Resource
    private MailInfoService mailInfoService;

    /**
     * 待处理邮件分页查询 仅收件箱有待处理状态
     *
     * @param accountId    邮箱账号id
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    @PostMapping("{accountId}/receive/undeal")
    @ApiOperation(value = "待处理邮件")
    public BaseResult<Page<MailDetailVo>> unDealPage(
            @PathVariable("accountId") Long accountId,
            @Validated @RequestBody MailSearchVo mailSearchVO) {
        return mailInfoService.unDealPage(accountId, mailSearchVO);
    }

    /**
     * 收件箱邮件分页查询
     *
     * @param accountId    邮箱账号id
     * @param mailSearchVO 筛选条件
     * @return 查询结果
     */
    @PostMapping("{accountId}/receive")
    @ApiOperation(value = "收件箱邮件")
    public BaseResult<Page<MailDetailVo>> receivePage(
            @PathVariable("accountId") Long accountId,
            @Validated @RequestBody MailSearchVo mailSearchVO) {
        return mailInfoService.folderMailPage(accountId, mailSearchVO);
    }


}

