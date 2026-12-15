package com.huake.erp.mail.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.mail.api.dto.MailMergerDto;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 邮件合并远程服务接口
 *
 * @author 杨海生
 * @since 2025-07-12
 */
@FeignClient(contextId = "remoteMailMergerService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "merger")
public interface RemoteMailMergerService {

    /**
     * 处理冲突
     *
     * @param customerId         客户ID
     * @param conflictCustomerId 冲突客户ID
     * @param orgId              组织ID
     */
    @PostMapping("dealConflict")
    BaseResult<Void> dealConflict(@RequestParam("customerId") Long customerId,
                                  @RequestParam("conflictCustomerId") Long conflictCustomerId,
                                  @RequestParam("orgId") Long orgId);


    /**
     * 根据客户ID列表获取邮件合并记录
     *
     * @param customerIds 客户ID列表
     * @return 邮件合并记录列表
     */
    @PostMapping("getByCustomerIds")
    BaseResult<List<MailMergerDto>> getByCustomerIds(@RequestBody List<Long> customerIds);

    /**
     * 批量保存邮件合并记录
     *
     * @param mailMergers 邮件合并记录列表
     * @return 保存结果
     */
    @PostMapping("saveBatch")
    BaseResult<Boolean> saveBatch(@RequestBody List<MailMergerDto> mailMergers);
}
