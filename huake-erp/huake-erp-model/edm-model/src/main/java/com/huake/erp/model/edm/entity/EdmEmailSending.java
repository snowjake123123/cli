package com.huake.erp.model.edm.entity;

import com.baomidou.mybatisplus.annotation.TableField;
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
 * 邮件营销活动发送记录表(EdmEmailSending)实体类
 *
 * @author makejava
 * @since 2024-07-05 11:47:01
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "edm_email_sending")
@ApiModel(value = "EdmEmailSending", description = "邮件营销活动发送记录表-实体类")
public class EdmEmailSending extends BaseModel {

    @Serial
    private static final long serialVersionUID = -87118111789444215L;

    /**
     * 主键ID
     */
    @ApiModelProperty("主键ID")
    private Long id;
    /**
     * 邮件营销活动ID
     */
    @ApiModelProperty("邮件营销活动ID")
    private Long campaignId;
    /**
     * 收件人邮箱地址
     */
    @ApiModelProperty("收件人邮箱地址")
    private String email;
    /**
     * 邮件主题
     */
    @ApiModelProperty("邮件主题")
    private String subject;
    /**
     * 邮件内容
     */
    @ApiModelProperty("邮件内容")
    @TableField(exist = false)
    private String content;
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
     * 客户ID
     */
    @ApiModelProperty("客户ID")
    private Long customerId;
    /**
     * 原始客户ID
     */
    @ApiModelProperty("原始客户ID")
    private Long originalCustomerId;
    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;
    /**
     * 联系人名称
     */
    @ApiModelProperty("联系人名称")
    private String contactName;
    /**
     * 国家
     */
    @ApiModelProperty("国家")
    private String country;
    /**
     * 发送状态 (0: 未发送， 1: 发送成功， 2: 发送失败)
     */
    @ApiModelProperty("发送状态 (0: 未发送， 1: 发送成功， 2: 发送失败)")
    private Integer sendStatus;
    /**
     * 发送时间
     */
    @ApiModelProperty("发送时间")
    private Date sendTime;
    /**
     * 送达状态 (0: 未送达， 1: 送达成功)
     */
    @ApiModelProperty("送达状态 (0: 未送达， 1: 送达成功)")
    private Integer deliveryStatus;
    /**
     * 打开状态 (0: 未打开， 1: 已打开)
     */
    @ApiModelProperty("打开状态 (0: 未打开， 1: 已打开)")
    private Integer openStatus;
    /**
     * 打开次数
     */
    @ApiModelProperty("打开次数")
    private Integer openCount;
    /**
     * 最后一次打开时间
     */
    @ApiModelProperty("最后一次打开时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date openTime;
    /**
     * 点击状态 (0: 未点击， 1: 已点击)
     */
    @ApiModelProperty("点击状态 (0: 未点击， 1: 已点击)")
    private Integer clickStatus;
    /**
     * 点击信息
     */
    @ApiModelProperty("点击信息")
    private String clickInfo;
    /**
     * 探针反馈 (0: 未反馈， 1: 已反馈)
     */
    @ApiModelProperty("探针反馈 (0: 未反馈， 1: 已反馈)")
    private Integer probeFeedback;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

}
