package com.huake.erp.mail.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.mail.api.dto.MailContactsDto;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * 邮件发送联系人远程服务接口
 *
 * @author 杨海生
 * @since 2025-07-12
 */
@FeignClient(contextId = "remoteMailContactsService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "contacts")
public interface RemoteMailContactsService {

    /**
     * 根据邮件ID获取联系地址
     *
     * @param mailIds 邮件ID列表
     * @return 联系地址列表
     */
    @PostMapping("getContactAddressByMailIds")
    BaseResult<List<MailContactsDto>> getContactAddressByMailIds(@RequestBody List<Long> mailIds);
}
