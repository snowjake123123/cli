package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 系统预置入围标准库 (MGradeStandardItemLib) 实体类
 *
 * @author lwk
 * @since 2026-06-23
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("m_grade_standard_item_lib")
@ApiModel(value = "MGradeStandardItemLib对象", description = "系统预置入围标准库表")
public class MGradeStandardItemLib implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("item_name")
    @ApiModelProperty("标准项名称")
    private String itemName;

    @TableField("enable")
    @ApiModelProperty("启用状态：1-禁用，0-启用")
    private Integer enable;

    @TableField("sort_order")
    @ApiModelProperty("排序值，数值越小越靠前")
    private Integer sortOrder;
}
