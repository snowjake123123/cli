package com.huake.erp.business.api.feign;

import com.huake.erp.business.api.dto.ArchiveRelationArchiveInfoDto;
import com.huake.erp.business.api.dto.ArchiveRelationStatusDto;
import com.huake.erp.business.api.dto.ChatContactQueryReqDto;
import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * @author jiangzc
 * @since 2025-11-28
 */
@FeignClient(contextId = "remoteChatContactArchiveService", value = ServiceNameConstants.BUSINESS_SERVICE, path = ApiUrlConstant.COMMON + "contact/archive")
public interface RemoteChatContactArchiveService {

    @PostMapping({"/status"})
    List<ArchiveRelationStatusDto> getChatContactArchiveStatus(@RequestBody ChatContactQueryReqDto reqVo);

    @GetMapping({"/info"})
    ArchiveRelationArchiveInfoDto getChatContactArchiveStatusAndCompany(@RequestParam("whatsAppContactId") Long whatsAppContactId);
}
