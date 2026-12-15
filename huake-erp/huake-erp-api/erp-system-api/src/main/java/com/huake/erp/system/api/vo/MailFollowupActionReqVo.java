package com.huake.erp.system.api.vo;

import com.huake.erp.model.system.vo.mail.MailFollowedVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 邮件服务已经成功的业务事实，重投必须沿用原身份和成功时间。
 *
 * @author 杨海生
 * @since 2026-10-29
 */
@Getter
@Setter
@ApiModel("邮件待跟进成功事实")
public class MailFollowupActionReqVo implements Serializable {

    /**
     * 组织。
     */
    @ApiModelProperty("组织 ID")
    private Long orgId;

    /**
     * 租户。
     */
    @ApiModelProperty("租户 ID")
    private Long tenantId;

    /**
     * 实际操作人员。
     */
    @ApiModelProperty("原操作人 ID")
    private Long userId;

    /**
     * 动作：3发送成功、4标为已处理、0来源失效。
     */
    @ApiModelProperty("成功动作类型")
    private Integer actionType;

    /**
     * 原业务成功时间。
     */
    @ApiModelProperty("原成功时间")
    private Date effectiveAt;

    /**
     * 原业务动作版本，发送为1，标处理为该次成功时间毫秒值。
     */
    @ApiModelProperty("原动作版本")
    private Long sourceVersion;

    /**
     * 转发时的原来信，禁止按新收件人归属客户。
     */
    @ApiModelProperty("被转发原来信 ID")
    private Long originMailId;

    /**
     * 原来信来源类型。
     */
    @ApiModelProperty("原来信分发类型")
    private Integer originDispenseType;

    /**
     * 单显成功副本所属主邮件，仅补展示关系，不另计成功时间。
     */
    @ApiModelProperty("群发聚合邮件 ID")
    private Long aggregateMailId;

    /**
     * 发送成功来源或实际标处理来源；转发时邮箱取原来信地址。
     */
    @ApiModelProperty("成功来源及客户邮箱")
    private List<MailFollowedVo> mailFollowedVos;
}
