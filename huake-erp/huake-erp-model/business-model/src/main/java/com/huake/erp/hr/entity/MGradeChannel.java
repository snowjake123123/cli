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
import java.util.Date;

/**
 * 预置职级通道 (MGradeChannel) 实体类
 *
 * @author lwk
 * @since 2026-06-03
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("m_grade_channel")
@ApiModel(value = "MGradeChannel对象", description = "系统预置职级通道表")
public class MGradeChannel implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("channel_name")
    @ApiModelProperty("通道名称")
    private String channelName;

    @TableField("channel_mark")
    @ApiModelProperty("通道代码")
    private String channelMark;

    @TableField("parent_id")
    @ApiModelProperty("上级通道ID，0表示顶级")
    private Long parentId;

    @TableField("enable")
    @ApiModelProperty("启用状态：0-启用，1-禁用")
    private Integer enable;

    @TableField("sort_order")
    @ApiModelProperty("排序值，数值越小越靠前，支持拖拽")
    private Integer sortOrder;

    @TableField("delete_flag")
    @ApiModelProperty("删除标志：0-正常，1-删除")
    private Integer deleteFlag;

    @TableField("create_by")
    @ApiModelProperty("创建人ID")
    private Long createBy;

    @TableField("create_time")
    @ApiModelProperty("创建时间")
    private Date createTime;

    @TableField("update_by")
    @ApiModelProperty("修改人ID")
    private Long updateBy;

    @TableField("update_time")
    @ApiModelProperty("修改时间")
    private Date updateTime;
}
