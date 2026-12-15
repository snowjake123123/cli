package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.util.Date;

/**
 * 协同办公关联表
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Data
@TableName("co_collaborative_office")
@ApiModel(value = "CoCollaborativeOffice对象", description = "协同办公关联表")
public class CoCollaborativeOffice {

    @Serial
    private static final long serialVersionUID = 7451831524196436593L;

    /**
     * 协同办公关联表id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("协同办公关联表id")
    private Long id;

    /**
     * 当前对象主id
     */
    @ApiModelProperty("当前对象主id")
    private Long objectId;
    /**
     * 当前对象id类型(1:会议 2:计划 3:任务)
     */
    @ApiModelProperty("当前对象id类型(1:会议 2:计划 3:任务)")
    private Integer objectType;
    /**
     * 关联id
     */
    @ApiModelProperty("关联id")
    private Long relationId;
    /**
     * 关联id类型(1:会议 2:计划 3:任务)
     */
    @ApiModelProperty("关联id类型(1:会议 2:计划 3:任务)")
    private Integer relationType;

    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 创建人
     */
    @ApiModelProperty("创建人")
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

}
