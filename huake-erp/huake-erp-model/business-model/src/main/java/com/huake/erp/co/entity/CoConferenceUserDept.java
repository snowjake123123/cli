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
import java.io.Serializable;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-29
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("会议参会部门或人员关联信息实体类")
@TableName("co_conference_user_dept")
public class CoConferenceUserDept implements Serializable {
    @Serial
    private static final long serialVersionUID = -6052422813644742642L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("conference_id")
    @ApiModelProperty("会议id")
    private Long conferenceId;

    @TableField("dept_or_usr_id")
    @ApiModelProperty("部门或用户id")
    private Long deptOrUsrId;

    @TableField("dept_or_usr_type")
    @ApiModelProperty("部门或用户类型;0：部门，1：用户")
    private Integer deptOrUsrType;

    @TableField("dept_or_usr_name")
    @ApiModelProperty("部门或用户名称")
    private String deptOrUsrName;

    @TableField("invited_status")
    @ApiModelProperty("用户受邀状态：1 接受、2 暂定、3 拒绝")
    private Integer invitedStatus;

    @TableField("is_sign_in")
    @ApiModelProperty("是否签到")
    private Boolean signIn;

    @TableField("is_compere")
    @ApiModelProperty("是否是主持人")
    private Boolean compere;

}
