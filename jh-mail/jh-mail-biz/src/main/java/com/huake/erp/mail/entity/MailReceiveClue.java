package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 线索邮件表
 *
 * @author 杨海生
 * @since 2025-8-1
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("mail_receive_clue")
@ApiModel(value = "MailReceiveClue", description = "线索邮件表")
public class MailReceiveClue extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId
    @ApiModelProperty("主键")
    private Long mailId;

    @ApiModelProperty("原始邮件ID")
    private Long sourceMailId;

    @ApiModelProperty("邮箱虚拟账户id")
    private Long accountId;

    @ApiModelProperty("发件人")
    private String fromAddress;

    @ApiModelProperty("发件日期")
    private Date sendDate;

    @ApiModelProperty("是否已读")
    private Boolean isSeen;

    @ApiModelProperty("阅读时间")
    private Date seenTime;

    @ApiModelProperty("是否处理")
    private Boolean isDeal;

    @ApiModelProperty("是否已回复")
    private Boolean isReplay;

    @ApiModelProperty("分发人名称 分发给谁，例如分管人姓名")
    private String dispensePerson;

    @ApiModelProperty("重要邮件")
    private Boolean redFlag;

    @ApiModelProperty("邮件备注信息")
    private String remarks;

    @ApiModelProperty("所属组织id")
    private Long orgId;
}