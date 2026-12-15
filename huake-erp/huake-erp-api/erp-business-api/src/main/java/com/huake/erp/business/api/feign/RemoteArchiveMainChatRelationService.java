package com.huake.erp.business.api.feign;


import com.huake.erp.business.api.dto.DeleteArchiveMainChatDto;
import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 档案主聊天关联关系远程服务
 */
@FeignClient(
        contextId = "remoteArchiveMainChatRelationService",
        value = ServiceNameConstants.BUSINESS_SERVICE,
        path = ApiUrlConstant.BIZ + "archive/mainChat"
)
public interface RemoteArchiveMainChatRelationService {

    /**
     * 根据AccountIds删除archive_main_chat_relation表数据
     *
     * @param dto 包含要删除的账号ID列表
     * @return 操作结果
     */
    @PostMapping("delete/by/account/ids")
    BaseResult<Void> deleteByAccountIds(@RequestBody DeleteArchiveMainChatDto dto);
}
