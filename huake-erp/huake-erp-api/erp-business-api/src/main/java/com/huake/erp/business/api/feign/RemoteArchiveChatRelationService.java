package com.huake.erp.business.api.feign;

import com.huake.erp.business.api.dto.ArchiveChatRelationBatchDto;
import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * whatsapp聊天远程服务
 *
 * @author heyangyang
 * @since 2025-11-24
 */

@FeignClient(contextId = "remoteArchiveChatRelationService", value = ServiceNameConstants.BUSINESS_SERVICE, path = ApiUrlConstant.COMMON + "archive/relation")
public interface RemoteArchiveChatRelationService {

    /**
     * whatsapp联系人和档案建立关联关系
     *
     * @param relationBatchDto whatsapp联系人信息
     */
    @IgnoreAuth
    @PostMapping("batch/associate/archive/relation")
    BaseResult<Void> batchAssociateArchiveRelation(@RequestBody ArchiveChatRelationBatchDto relationBatchDto);


}
