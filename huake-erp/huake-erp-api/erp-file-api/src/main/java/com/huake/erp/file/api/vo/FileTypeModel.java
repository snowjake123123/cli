package com.huake.erp.file.api.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author zhangfan
 * @since 2024-05-23
 */
@Data
public class FileTypeModel implements Serializable {
    @Serial
    private static final long serialVersionUID = 5907209993867649094L;

    /**
     * 业务id
     */
    private Long objId;

    /**
     * 业务编码
     */
    private String code;
}
