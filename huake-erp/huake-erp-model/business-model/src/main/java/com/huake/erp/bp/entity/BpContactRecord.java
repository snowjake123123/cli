package com.huake.erp.bp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 业务伙伴联系记录信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("业务伙伴联系记录信息实体类")
@TableName("bp_contact_record")
public class BpContactRecord extends BaseModel {
    @Serial
    private static final long serialVersionUID = 5092174065358855576L;

    @TableId(value = "record_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("联系记录id")
    private Long recordId;

    @ApiModelProperty("关联id")
    @TableField("obj_id")
    private Long objId;

    @ApiModelProperty("关联类型 0：供货商，1：承运商，2：服务商")
    @TableField("obj_type")
    private Integer objType;

    @ApiModelProperty("记录主题")
    @TableField("record_theme")
    private String recordTheme;

    @ApiModelProperty("联系人id")
    @TableField("contact_id")
    private Long contactId;

    @ApiModelProperty("联系人姓名")
    @TableField("contact_name")
    private String contactName;

    @ApiModelProperty("联系方式id")
    @TableField("contact_type")
    private Long contactType;

    @ApiModelProperty("联系方式名称")
    @TableField("contact_type_name")
    private String contactTypeName;

    @ApiModelProperty("联系ID")
    @TableField("contact_num")
    private String contactNum;

    @ApiModelProperty("跟进方式id")
    @TableField("follow_up_mode_id")
    private Long followUpModeId;

    @ApiModelProperty("跟进方式名称")
    @TableField("follow_up_mode_name")
    private String followUpModeName;

    @ApiModelProperty("联系方向;1:进，2:出")
    @TableField("is_into")
    private Integer isInto;

    @ApiModelProperty("开始时间")
    @TableField("start_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @TableField("end_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("跟进内容")
    @TableField("content")
    private String content;

    @ApiModelProperty("组织结构id")
    @TableField("org_id")
    private Long orgId;

    @ApiModelProperty("创建人姓名")
    @TableField("create_name")
    private String createName;

    @ApiModelProperty("附件id集合")
    @TableField("attachment_ids")
    private String attachmentIds;

}
