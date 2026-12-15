package com.huake.erp.mail.api.vo.receive;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.vo.mail.MailArchiveInfo;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.api.vo.MailReceiveDispenseVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


/**
 * 邮件详情Dto
 *
 * @author 杨海生
 * @since 2026-3-11
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "MailDetailDto", description = "邮件详情Dto")
public class MailDetailDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 6783601735977345570L;

    @ApiModelProperty("邮箱文件夹名称")
    private String folderFullName;

    /**
     * @see MailFolderBoxEnum
     */
    @ApiModelProperty("邮件类型1-收件箱 2-发件箱")
    private Integer mailType;

    @ApiModelProperty("是否更新已读状态")
    private Boolean updateMailSeen = false;

    @ApiModelProperty("建档标志 1-已建档且包含当前分管人 2-已建档但不包含当前分管人 3-已建档公海客户 4-未建档 5-疑似建档 6-限制建档")
    private Integer archivesFlag;

    @ApiModelProperty("是否归并 默认否")
    private Boolean isMerger = false;

    @ApiModelProperty("邮箱尾缀是否建档例外")
    private Boolean isException = false;

    @ApiModelProperty("档案信息")
    private Set<MailArchiveInfo> archiveInfos = new HashSet<>();

    @ApiModelProperty("邮件分发信息")
    private MailReceiveDispenseVo mailReceiveDispense;

    @ApiModelProperty("邮件相关附件")
    private List<BizFileResp> fileResp;

    /**
     * 当邮件不是原始邮件时的邮件id
     */
    @ApiModelProperty(hidden = true)
    private Long sourceMailId;

    @ApiModelProperty("预期发送时间(北京时间)")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date expectSendTime;

    @ApiModelProperty("时区对应国家code")
    private String utcZoneCode;

    @ApiModelProperty("所在时区发送时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private Date zoneSendTime;

    @ApiModelProperty("读信状态：1-未读，2-部分已读，3-全部已读，4-已读，null-无追踪记录")
    private Integer readStatus;

    @ApiModelProperty("邮件id")
    private Long mailId;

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

    @ApiModelProperty("发送状态 0-成功 1-失败")
    private Integer sendStatus;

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
    private String content;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    private Integer deleteFlag;

    @ApiModelProperty(value = "租户id", hidden = true)
    private Long tenantId;

    @ApiModelProperty(value = "创建人", hidden = true)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "更新人", hidden = true)
    private Long updateBy;

    @ApiModelProperty(value = "更新时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;
    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    private String createName;

}
