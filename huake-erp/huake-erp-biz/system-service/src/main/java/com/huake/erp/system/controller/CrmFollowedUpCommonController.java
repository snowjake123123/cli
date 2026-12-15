package com.huake.erp.system.controller;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.system.api.vo.ReceiveMailFollowedUpReqVo;
import com.huake.erp.system.api.vo.SendEmailFollowedUpReqVo;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Set;

/**
 * @author 杨海生
 * @date 2025-07-11
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "followedUp")
@Api(tags = "客户跟进公共管理")
public class CrmFollowedUpCommonController {

    @Resource
    private CrmFollowedUpCommonService crmFollowedUpCommonService;

    /**
     * 邮件已处理 会将客户从待跟进里面移出去
     *
     * @param recipientEmailList 发件邮箱集合
     */
    @PostMapping("handlerProcessedMail")
    @ApiOperation(value = "邮件已处理 会将客户从待跟进里面移出去")
    public BaseResult<Void> handlerProcessedMail(@RequestBody Set<String> recipientEmailList) {
        crmFollowedUpCommonService.handlerProcessedMail(SecurityUtil.getUser(), recipientEmailList);
        return BaseResult.ofSuccess();
    }

    /**
     * 处理接收邮件 将当前账号对应的客户进入到待跟进处理
     *
     * @param reqVo 接收邮件请求
     */
    @PostMapping("handlerReceiveMailCrmContactTime")
    @ApiOperation(value = "处理接收邮件并将客户计入待跟进")
    public BaseResult<Void> handlerReceiveMailCrmContactTime(@RequestBody ReceiveMailFollowedUpReqVo reqVo) {
        crmFollowedUpCommonService.handlerReceiveMailCrmContactTime(reqVo.getOrgId(), reqVo.getTenantId(), reqVo.getUserIds(), reqVo.getMailFollowedVos(), true);
        return BaseResult.ofSuccess();
    }

    /**
     * 发送邮件客户联系时间处理
     */
    @PostMapping("handlerSendEmailCrmContactTime")
    @ApiOperation(value = "发送邮件客户联系时间处理")
    public BaseResult<Void> handlerSendEmailCrmContactTime(@RequestBody SendEmailFollowedUpReqVo reqVo) {
        crmFollowedUpCommonService.handlerSendEmailCrmContactTime(reqVo.getOrgId(), reqVo.getTenantId(), reqVo.getUserId(),
                reqVo.getReceiveMailFollowedVos(), reqVo.getCcMailFollowedVos(), reqVo.getSendDate());
        return BaseResult.ofSuccess();
    }
}
