package com.huake.erp.workflow.dao.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 自定义表单字段列信息
 *
 * @author 杨海生
 * @since 2026-04-09
 */
@Getter
@Setter
@ToString
public class CustomFormFieldColumnDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 字段ID
     */
    private Long id;

    /**
     * 字段编码
     */
    private String fieldCode;

    /**
     * 字段名称
     */
    private String fieldName;
}
