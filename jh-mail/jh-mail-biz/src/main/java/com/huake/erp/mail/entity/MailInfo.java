package com.huake.erp.mail.entity;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ArrayUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.mail.api.checker.MailIdUtil;
import com.huake.erp.mail.enums.MailSendStatusEnum;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;


/**
 * 邮件收件内容信息
 *
 * @author xiaokang
 * @since 2023-02-02
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "mail_info")
@ApiModel(value = "MailInfo", description = "邮件收件内容信息")
public class MailInfo extends BaseModel {

    @Serial
    private static final long serialVersionUID = -749084349766224487L;

    @TableId
    @ApiModelProperty("邮件id")
    private Long mailId;

    /**
     * 发送时冻结的 CRM 原操作者、转发来源，供异步发送和失败补投使用。
     */
    @ApiModelProperty(hidden = true)
    private String crmFollowupContext;

    /**
     * CRM 发送成功事实是否已经持久化到 Outbox。
     */
    @ApiModelProperty(hidden = true)
    private Boolean crmFollowupNotified;

    @ApiModelProperty("邮箱账户id")
    private Long accountId;

    @ApiModelProperty("邮箱文件夹ID")
    private Long folderId;

    @ApiModelProperty("文件夹类型：1-收件箱，2-发件箱，3-垃圾箱，4-草稿箱，5-已删除，6-自定义文件夹")
    private Integer folderType;

    @ApiModelProperty("邮件msg-id")
    private String messageId;

    @ApiModelProperty("邮件uid")
    private String uid;

    @ApiModelProperty("邮件唯一标识符")
    private String uniqueKey;

    @ApiModelProperty("邮件主题")
    private String subject;

    @ApiModelProperty("发件人昵称【张三xxx】")
    private String fromPerson;

    @ApiModelProperty("发件人邮箱账号 eg:【10000@qq.com】")
    private String fromAddress;

    @ApiModelProperty("收件人")
    private String receiveAddress;

    @ApiModelProperty("抄送人")
    private String ccAddress;

    @ApiModelProperty("密送人")
    private String bccAddress;

    @ApiModelProperty("发件人IP地址")
    private String ipAddress;

    @ApiModelProperty("发件日期")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date sendDate;

    /**
     * 实际接收时间，取 IMAP received/INTERNALDATE；
     * 仅 IMAP 同步的收件邮件写入，本系统发件、草稿为空
     */
    @ApiModelProperty("实际接收时间(收件邮件的到达时间,发件/草稿为空)")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date receivedDate;

    /**
     * @see MailSendStatusEnum
     */
    @ApiModelProperty("发送状态 0-成功 1-失败")
    private Integer sendStatus;

    @ApiModelProperty("是否群发单显邮件 0-否 1-是")
    private Boolean massSendSingleShow;

    @ApiModelProperty("群发单显关联的全部messageId，逗号分隔，用于同步去重")
    private String relatedMessageIds;

    @ApiModelProperty("是否需要回执")
    private Boolean isReceiptSign = false;

    @ApiModelProperty("是否已回执")
    private Boolean isReceipt = false;

    @ApiModelProperty("重要邮件")
    private Boolean redFlag = false;

    @ApiModelProperty("是否包含附件")
    private Boolean hasAttachment = false;

    @ApiModelProperty("是否已回复")
    private Boolean isReplay = false;

    @ApiModelProperty("回复邮件id")
    private Long replayMailId;

    @ApiModelProperty("回复人地址")
    private String replayTo;

    @ApiModelProperty("邮件大小")
    private String mailSize;

    @ApiModelProperty("邮件优先级")
    private String priority;

    @ApiModelProperty("邮件处理状态 1-已处理 0-未处理")
    private Boolean isDeal = false;

    @ApiModelProperty("是否弃用")
    private Boolean isDeprecated = false;

    @ApiModelProperty("是否回收")
    private Boolean isRecycle = false;

    @ApiModelProperty("是否被分发 即源邮件分发给别人 对源邮件的状态叫被分发")
    private Boolean isBeDispense = false;

    @ApiModelProperty("是否分发来源的邮件")
    private Boolean isDispense = false;

    @ApiModelProperty("类型 默认是无0 1-分发 2-归并 3-线索")
    private Integer dispenseType = 0;

    @ApiModelProperty("被分发类型 1-分发 2-归并")
    private Integer beDispenseType;


    @ApiModelProperty("是否已读")
    private Boolean isSeen = false;

    @ApiModelProperty("阅读时间")
    private Date seenTime;

    @ApiModelProperty("是否草稿")
    private Boolean isDraft = false;

    @ApiModelProperty("是否定时邮件")
    private Boolean isTimed = false;

    @ApiModelProperty("对方是否已读")
    private Boolean hasRead = false;

    @ApiModelProperty("邮件备注信息")
    private String remarks;

    @ApiModelProperty("所属组织id")
    private Long orgId;


    /**
     * ####################邮件表不存在的字段##########################
     */
    @ApiModelProperty("邮件正文")
    @TableField(exist = false)
    private String content;

    /**
     * 截断邮件主题
     *
     * @return
     */
    public String getSubjectSub() {
        String mailSubject = getSubject();
        if (CharSequenceUtil.isBlank(mailSubject)) {
            return "";
        }
        // 邮件主题最大截取前30个字符
        if (CharSequenceUtil.length(mailSubject) > 30) {
            return CharSequenceUtil.sub(mailSubject, 0, 30) + "...";
        }
        return mailSubject;
    }

    public List<String> getAllReplyTo() {
        if (CharSequenceUtil.isNotBlank(replayTo)) {
            String[] relayToArr = replayTo.split(StrPool.COMMA);
            if (ArrayUtil.isNotEmpty(relayToArr)) {
                return MailIdUtil.handleContactAddress(Arrays.stream(relayToArr).toList());
            }
        }
        return new ArrayList<>();
    }

}
