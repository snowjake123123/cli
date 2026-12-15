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
import java.util.Date;

/**
 * 面谈签字确认记录表
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("hr_talk_sign_record")
@ApiModel(value = "HrTalkSignRecord对象", description = "面谈签字确认记录表")
public class HrTalkSignRecord extends BaseModel {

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
     * 签字/驳回人账号id
     */
    @TableField("sign_user_id")
    @ApiModelProperty("签字/驳回人账号id")
    private Long signUserId;

    /**
     * 签字/驳回人姓名
     */
    @TableField("sign_user_name")
    @ApiModelProperty("签字/驳回人姓名")
    private String signUserName;

    /**
     * 签字角色: 1 被面谈人 2 主谈人
     */
    @TableField("sign_role")
    @ApiModelProperty("签字角色: 1 被面谈人 2 主谈人")
    private Integer signRole;

    /**
     * 动作类型: 1 提交签字确认 2 签字 3 驳回
     */
    @TableField("action_type")
    @ApiModelProperty("动作类型: 1 提交签字确认 2 签字 3 驳回")
    private Integer actionType;

    /**
     * 驳回原因（仅驳回时填写）
     */
    @TableField("reject_reason")
    @ApiModelProperty("驳回原因(仅驳回时填写)")
    private String rejectReason;

    /**
     * 签字时点签章文件路径快照（实时取章，历史展示快照）
     */
    @TableField("seal_url")
    @ApiModelProperty("签字时点签章文件路径快照(实时取章,历史展示快照)")
    private String sealUrl;

    /**
     * 操作时间
     */
    @TableField("sign_time")
    @ApiModelProperty("操作时间")
    private Date signTime;

    /**
     * 组织id
     */
    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;
}
