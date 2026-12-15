package com.huake.erp.mail.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * 邮件同步定时任务
 *
 * @author xiaokang
 * @since 2025-08-23
 */
@FeignClient(contextId = "remoteMailSyncTaskService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "syncTask")
public interface RemoteMailSyncTaskService {

    /**
     * 调用邮件同步定时任务
     *
     * @return 操作结果
     */
    @IgnoreAuth
    @PostMapping("executeMailSyncTask")
    BaseResult<Void> executeMailSyncTask();

}
