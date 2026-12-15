package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;


/**
 * 邮件收件分发信息
 *
 * @author xiaokang
 * @since 2024-03-31
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("mail_receive_dispense")
@ApiModel(value = "MailReceiveDispense", description = "邮件收件分发信息")
public class MailReceiveDispense extends BaseModel {

    @Serial
    private static final long serialVersionUID = -749084349766224487L;

    @TableId
    @ApiModelProperty("分发ID")
    private Long dispenseId;

    @ApiModelProperty("类型 1-分发 2-归并 3-线索")
    private Integer dispenseType;

    @ApiModelProperty("分发|归并模式 1-手动 2-自动")
    private Integer dispenseMode = 1;

    @ApiModelProperty("分发邮件账号ID")
    private Long dispenseAccountId;

    @ApiModelProperty("分发人名称 分发给谁")
    private String dispensePerson;

    @ApiModelProperty("源邮件ID")
    private Long sourceMailId;

    @ApiModelProperty("分发人id 谁分发的")
    private Long sourcePersonId;

    @ApiModelProperty("分发人 谁分发的")
    private String sourcePerson;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty("邮件备注信息")
    private String remarks;

    @ApiModelProperty("是否已读")
    private Boolean isSeen;

    @ApiModelProperty("阅读时间")
    private Date seenTime;

    @ApiModelProperty("是否处理")
    private Boolean isDeal;

    @ApiModelProperty("是否已回复")
    private Boolean isReplay;

    @ApiModelProperty("发件日期")
    private Date sendDate;

    @ApiModelProperty("重要邮件")
    private Boolean redFlag = false;


    @ApiModelProperty("收件人")
    private String receiveAddress;

    @ApiModelProperty("发件人")
    private String fromAddress;

}
