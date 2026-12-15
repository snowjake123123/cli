package com.huake.erp.system.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.system.api.vo.ReceiveMailFollowedUpReqVo;
import com.huake.erp.system.api.vo.SendEmailFollowedUpReqVo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Set;

/**
 * 客户跟进公共远程服务接口
 *
 * @author 杨海生
 * @since 2025-07-11
 */
@FeignClient(contextId = "remoteCrmFollowedUpCommonService", value = ServiceNameConstants.SYSTEM_SERVICE, path = ApiUrlConstant.SYSTEM + "followedUp")
public interface RemoteCrmFollowedUpCommonService {

    /**
     * 邮件已处理 会将客户从待跟进里面移出去
     *
     * @param recipientEmailList 发件邮箱集合
     */
    @PostMapping("handlerProcessedMail")
    BaseResult<Void> handlerProcessedMail(@RequestBody Set<String> recipientEmailList);

    /**
     * 处理接收邮件 将客户对应的当前账号进入到待跟进处理
     *
     * @param reqVo 接收邮件请求
     */
    @PostMapping("handlerReceiveMailCrmContactTime")
    BaseResult<Void> handlerReceiveMailCrmContactTime(@RequestBody ReceiveMailFollowedUpReqVo reqVo);

    /**
     * 发送邮件客户联系时间处理
     */
    @PostMapping("handlerSendEmailCrmContactTime")
    BaseResult<Void> handlerSendEmailCrmContactTime(@RequestBody SendEmailFollowedUpReqVo reqVo);
}
