package com.huake.erp.file.service;

import com.huake.erp.file.api.vo.FileTypeModel;

import java.util.List;
import java.util.Set;

/**
 * 获取文件业务编码接口
 *
 * @author zhangfan
 * @since 2024-05-23
 */
public interface IFileObjService {


    /**
     * 获取业务单据编码
     *
     * @param ids 业务主键集合
     * @return 业务信息集合
     */
    Set<FileTypeModel> getObjCode(List<Long> ids);

}
