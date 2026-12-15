package com.huake.erp.mail.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.ObjCodeModel;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Set;

/**
 * 邮件文件远程服务接口
 *
 * @author 杨海生
 * @since 2025-01-17
 */
@FeignClient(contextId = "remoteMailFileService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "file")
public interface RemoteMailFileService {

    /**
     * 根据邮件ID获取业务编码
     */
    @PostMapping("getObjCode")
    BaseResult<Set<ObjCodeModel>> getObjCode(@RequestBody List<Long> ids);
}
