package com.huake.erp.model.base.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 业务对象编码模型
 * 
 * @author 杨海生
 * @since 2025-01-17
 */
@Data
public class ObjCodeModel implements Serializable {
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