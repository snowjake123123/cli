package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 岗位序列 (SysPostSeq) 实体类
 *
 * @author lwk
 * @since 2026-05-29
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("sys_post_seq")
@ApiModel(value = "SysPostSeq对象", description = "岗位序列表")
public class SysPostSeq extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("seq_code")
    @ApiModelProperty("序列编码")
    private String seqCode;

    @TableField("seq_name")
    @ApiModelProperty("序列名称")
    private String seqName;

    @TableField("parent_id")
    @ApiModelProperty("上级序列ID，0表示顶级")
    private Long parentId;

    @TableField("enable")
    @ApiModelProperty("启用状态：0-启用，1-禁用")
    private Integer enable;

    @TableField("sort_order")
    @ApiModelProperty("排序值")
    private Integer sortOrder;

    @TableField("org_id")
    @ApiModelProperty("所属组织ID")
    private Long orgId;
}
