package com.huake.erp.edm.entity;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;

/**
 * Email封装类
 */
@ToString
@Getter
@Setter
public class EdmEmail implements Serializable {

    @Serial
    private static final long serialVersionUID = -72516997033319313L;

    @ApiModelProperty("发送记录ID")
    private Long sendId;

    @ApiModelProperty("发送人ID")
    private Long senderId;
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
     * 客户ID
     */
    @ApiModelProperty("客户ID")
    private Long customerId;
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
    //From
    private String senderAddress;
    //Reply
    private String replyAddress;
    //主题
    private String subject;
    //邮件内容
    private String content;
    //模板
    private String template;
    // 自定义参数
    private HashMap<String, String> kvMap;

}
