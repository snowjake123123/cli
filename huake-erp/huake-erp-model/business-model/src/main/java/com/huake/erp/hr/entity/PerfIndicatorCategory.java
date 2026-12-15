package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 绩效指标分类信息表
 *
 * @author heyangyang
 * @since 2024-07-23
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("perf_indicator_category")
@ApiModel(value = "PerfIndicatorCategory对象", description = "绩效指标分类信息表")
public class PerfIndicatorCategory implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键id
    */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "category_id", type = IdType.ASSIGN_ID)
    private Long categoryId;

    /**
    * 上级节点id
    */
    @ApiModelProperty(value = "上级节点id")
    @TableField("parent_id")
    private Long parentId;

    /**
    * 分类名称
    */
    @ApiModelProperty(value = "分类名称")
    @TableField("category_name")
    private String categoryName;

    /**
    * 排序标记
    */
    @ApiModelProperty(value = "排序标记")
    @TableField("sort")
    private Integer sort;

    /**
    * 删除标志0：正常，1：删除
    */
    @ApiModelProperty(value = "删除标志0：正常，1：删除")
    @TableField("delete_flag")
    @TableLogic
    private Integer deleteFlag;

    /**
    * 组织id
    */
    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;

    /**
    * 租户id
    */
    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;

    /**
    * 创建人
    */
    @ApiModelProperty(value = "创建人")
    @TableField("create_by")
    private Long createBy;

    /**
    * 创建人姓名
    */
    @ApiModelProperty(value = "创建人姓名")
    @TableField("create_name")
    private String createName;

    /**
    * 创建时间
    */
    @ApiModelProperty(value = "创建时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    /**
    * 更新人
    */
    @ApiModelProperty(value = "更新人")
    @TableField("update_by")
    private Long updateBy;

    /**
    * 更新时间
    */
    @ApiModelProperty(value = "更新时间")
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;


}
