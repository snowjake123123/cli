package com.huake.erp.file.service.proxy;

import cn.hutool.core.bean.BeanUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.mail.api.feign.RemoteMailFileService;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.ObjCodeModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 邮件文件业务远程代理服务
 *
 * @author 杨海生
 * @since 2025-01-17
 */
@Slf4j
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.MAIL_ATTACHMENT, FileObjTypeEnum.MAIL_CONTENT_ATTACHMENT})
public class MailFileObjServiceProxy implements IFileObjService {

    @Resource
    private RemoteMailFileService remoteMailFileService;

    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        try {
            BaseResult<Set<ObjCodeModel>> result = remoteMailFileService.getObjCode(ids);
            if (result.isSuccess() && result.getData() != null) {
                return result.getData().stream()
                        .map(objCodeModel -> BeanUtil.copyProperties(objCodeModel, FileTypeModel.class))
                        .collect(Collectors.toSet());
            } else {
                log.warn("远程调用邮件文件服务失败: {}", result.getMsg());
                return new HashSet<>();
            }
        } catch (Exception e) {
            log.error("调用邮件文件服务异常", e);
            return new HashSet<>();
        }
    }
}