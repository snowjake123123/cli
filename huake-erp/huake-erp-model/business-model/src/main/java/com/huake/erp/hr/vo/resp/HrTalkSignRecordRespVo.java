package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 面谈签字确认记录响应（确认记录抽屉）
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkSignRecordRespVo", description = "面谈签字确认记录响应")
public class HrTalkSignRecordRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @ApiModelProperty("主键ID")
    private Long id;

    /** 签字/驳回人账号id */
    @ApiModelProperty("签字/驳回人账号id")
    private Long signUserId;

    /** 签字/驳回人姓名 */
    @ApiModelProperty("签字/驳回人姓名")
    private String signUserName;

    /** 签字/驳回人账号头像访问路径(未设置头像为空，前端回落默认头像) */
    @ApiModelProperty("签字/驳回人账号头像访问路径(未设置头像为空，前端回落默认头像)")
    private String signUserAvatar;

    /** 签字角色: 1 被面谈人 2 主谈人 */
    @ApiModelProperty("签字角色: 1 被面谈人 2 主谈人")
    private Integer signRole;

    /** 签字角色名称 */
    @ApiModelProperty("签字角色名称")
    private String signRoleName;

    /** 动作类型: 1 提交签字确认 2 签字 3 驳回 */
    @ApiModelProperty("动作类型: 1 提交签字确认 2 签字 3 驳回")
    private Integer actionType;

    /** 动作类型名称 */
    @ApiModelProperty("动作类型名称")
    private String actionTypeName;

    /** 驳回原因(仅驳回) */
    @ApiModelProperty("驳回原因(仅驳回)")
    private String rejectReason;

    /** 签字时点签章快照URL(提交确认/驳回记录为空) */
    @ApiModelProperty("签字时点签章快照URL(提交确认/驳回记录为空)")
    private String sealUrl;

    /** 操作时间 */
    @ApiModelProperty("操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date signTime;
}
