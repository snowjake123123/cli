package com.huake.erp.model.edm.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 邮件营销活动表(EdmEmailCampaign)实体类
 *
 * @author makejava
 * @since 2024-07-03 19:05:16
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "edm_email_campaign")
@ApiModel(value = "EdmEmailCampaign", description = "邮件营销活动表-实体类")
public class EdmEmailCampaign extends BaseModel {
    private static final long serialVersionUID = -95841160964081401L;

    @ApiModelProperty(value = "组织id")
    private Long orgId;
    /**
     * 主键ID
     */
    @ApiModelProperty("主键ID")
    private Long id;
    /**
     * 邮件营销活动名称
     */
    @ApiModelProperty("邮件营销活动名称")
    private String name;
    /**
     * 邮件主题
     */
    @ApiModelProperty("邮件主题")
    private String subject;
    /**
     * 邮件内容
     */
    @ApiModelProperty("邮件内容")
    private String content;
    /**
     * 签名内容
     */
    @ApiModelProperty("签名内容")
    private String signaturesContent;
    /**
     * 邮箱数或客户数
     */
    @ApiModelProperty("邮箱数或客户数")
    private Long groupId;
    /**
     * 发件人ID
     */
    @ApiModelProperty("发件人ID")
    private Long senderId;
    /**
     * 回复邮箱ID
     */
    @ApiModelProperty("回复邮箱ID")
    private Long replyId;
    /**
     * 最新反馈
     */
    @ApiModelProperty("最新反馈")
    private String lastReply;
    /**
     * 发件人邮箱
     */
    @ApiModelProperty("发件人邮箱")
    private String senderAddress;
    /**
     * 回复邮箱
     */
    @ApiModelProperty("回复邮箱")
    private String replyAddress;
    /**
     * 发送时间选择 (0: 立即发送， 1: 定时发送)
     */
    @ApiModelProperty("发送时间选择 (0: 立即发送， 1: 定时发送 2:定时已发送)")
    private Integer sendTimeType;
    /**
     * 发件人昵称
     */
    @ApiModelProperty("发件人昵称")
    private String senderName;
    /**
     * 发送状态 (0: 草稿箱， 1: 进行中， 2: 已完成)
     */
    @ApiModelProperty("发送状态 (0: 草稿箱， 1: 进行中， 2: 已完成)")
    private Integer sendStatus;
    /**
     * 当地时间
     */
    @ApiModelProperty("当地时间")
    private Date sendTime;
    /**
     * 时区
     */
    @ApiModelProperty("时区")
    private String timeZone;

}

