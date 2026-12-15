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
 * 面谈旁听人子表
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("hr_talk_attendee")
@ApiModel(value = "HrTalkAttendee对象", description = "面谈旁听人子表")
public class HrTalkAttendee extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    /**
     * 面谈任务id
     */
    @TableField("talk_id")
    @ApiModelProperty("面谈任务id")
    private Long talkId;

    /**
     * 旁听人账号id
     */
    @TableField("user_id")
    @ApiModelProperty("旁听人账号id")
    private Long userId;

    /**
     * 旁听人姓名冗余
     */
    @TableField("user_name")
    @ApiModelProperty("旁听人姓名冗余")
    private String userName;

    /**
     * 组织id
     */
    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;
}
