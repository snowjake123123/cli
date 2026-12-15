package com.huake.erp.model.base.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 部门id，名称实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-06-03
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PostIdName implements Serializable {
    @Serial
    private static final long serialVersionUID = -3073479676237555152L;

    private Long postId;

    private String postName;

}
