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
 * @since 2024-03-29
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class DeptIdName implements Serializable {

    @Serial
    private static final long serialVersionUID = -6283165576027553859L;

    private Long deptId;

    private String deptName;

    private Long parentId;

    public DeptIdName(Long deptId, String deptName) {
        this.deptId = deptId;
        this.deptName = deptName;
    }
}
