package com.huake.erp.mail.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Set;

/**
 * 邮件收件分发信息远程服务接口
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@FeignClient(contextId = "remoteMailReceiveDispenseService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "receive/dispense")
public interface RemoteMailReceiveDispenseService {

    /**
     * 根据邮件地址和分管人删除线索邮件
     *
     * @param emails  邮件地址
     * @param userIds 用户IDs
     * @return 删除结果
     */
    @PostMapping("deleteClueMailsByEmailsAndUserIds")
    BaseResult<Void> deleteClueMailsByEmailsAndUserIds(@RequestParam("emails") Set<String> emails, @RequestParam("userIds") Set<Long> userIds);

}
