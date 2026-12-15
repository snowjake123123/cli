package com.huake.erp.mail.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * 邮件操作远程服务接口
 *
 * @author 杨海生
 * @since 2025-07-12
 */
@FeignClient(contextId = "remoteMailOperationService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "operation")
public interface RemoteMailOperationService {

    /**
     * 删除30天以上的记录
     */
    @IgnoreAuth
    @PostMapping("deleteOver30dayAddress")
    BaseResult<Void> deleteOver30dayAddress();

    /**
     * 清理邮件
     */
    @IgnoreAuth
    @PostMapping("cleanMails")
    BaseResult<Void> cleanMails();

    /**
     * 邮件账号巡检任务
     */
    @IgnoreAuth
    @PostMapping("mailInspectionJobHandler")
    BaseResult<Void> mailInspectionJobHandler();
}
