package com.huake.erp.file.service;

import com.huake.erp.common.tools.contants.FileConstant;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.config.FileConfig;
import com.huake.erp.file.util.MinIoUtil;
import com.huake.erp.file.util.OssUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 文件关联查询服务
 *
 * @author xiaokang
 * @since 2024-06-18
 */
@Slf4j
@Service
public class FileHelper {


    /**
     * 根据文件存储类型获取对应的文件访问令牌。
     *
     * @param durationSeconds 令牌的有效期，单位为秒。
     * @param objType         文件对象的类型，用于不同类型的文件操作。
     * @param objectName      文件对象的名称，用于指定具体的文件。
     * @return 返回包含令牌信息的结果对象，如果不需要令牌，则返回空令牌。
     */
    public BaseResult<Object> getOssToken(Long durationSeconds, Integer objType, String objectName, Boolean forceFresh) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();
        if (FileConstant.FILE_MINIO.equalsIgnoreCase(FileConfig.FILE_TYPE)) {
            Map<String, String> reqParams = new HashMap<>();
            reqParams.put("response-content-type", "application/json");
            return BaseResult.ofSuccess(MinIoUtil.getMiniSessionToken(durationSeconds, objectName, objType, reqParams, tenantId, orgId));
        } else if (FileConstant.FILE_OSS.equalsIgnoreCase(FileConfig.FILE_TYPE)) {
            return BaseResult.ofSuccess(OssUtil.getOssSessionToken(objType, tenantId, orgId, forceFresh));
        }
        return BaseResult.ofSuccess();
    }


}
