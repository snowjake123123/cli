package com.huake.erp.business.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.business.vo.mail.MailArchiveInfo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Collection;

/**
 * 业务档案远程服务
 *
 * @author 杨海生
 * @since 2025-07-28
 */
@FeignClient(contextId = "remoteBusinessArchivesService", value = ServiceNameConstants.BUSINESS_SERVICE, path = ApiUrlConstant.COMMON + "archives")
public interface RemoteBusinessArchivesService {

    /**
     * 设置档案分管人信息
     *
     * @param mailArchiveInfoSet 邮件档案信息集合
     */
    @PostMapping("updateArchivesCharge")
    BaseResult<Collection<MailArchiveInfo>> updateArchivesCharge(@RequestBody Collection<MailArchiveInfo> mailArchiveInfoSet);
}
