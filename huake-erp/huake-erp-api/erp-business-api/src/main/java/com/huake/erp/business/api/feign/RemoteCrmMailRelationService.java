package com.huake.erp.business.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * 客户邮件关联远程服务
 *
 * @author 杨海生
 * @since 2026-01-27
 */
@FeignClient(contextId = "remoteCrmMailRelationService", value = ServiceNameConstants.BUSINESS_SERVICE, path = ApiUrlConstant.CRM + "mail-relation")
public interface RemoteCrmMailRelationService {

    /**
     * 根据邮件ID列表删除关联
     *
     * @param mailIds 邮件ID列表
     * @return 结果
     */
    @PostMapping("deleteByMailIds")
    BaseResult<Boolean> deleteByMailIds(@RequestBody List<Long> mailIds);
}
