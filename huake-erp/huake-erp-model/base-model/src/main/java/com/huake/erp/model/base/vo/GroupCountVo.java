package com.huake.erp.model.base.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 统计分组数据
 *
 * @author kimi
 * @since 2024-10-23
 **/
@Data
public class GroupCountVo implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long id;
    private String name;
    private Long count;
}
