package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("co_conference_related_items")
@ApiModel("会议纪要、决议、复盘信息实体类")
public class CoConferenceRelatedItems {

    @Serial
    private static final long serialVersionUID = -7050068168375092662L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("conference_id")
    @ApiModelProperty("会议id")
    private Long conferenceId;

    @TableField("doc_type")
    @ApiModelProperty("文件类型 1：纪要/2：决议/3：智能转写/4：智能纪要")
    private Integer docType;

    @TableField("content")
    @ApiModelProperty("内容")
    private String content;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

}
