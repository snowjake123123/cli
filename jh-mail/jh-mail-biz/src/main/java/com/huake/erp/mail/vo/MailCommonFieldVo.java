package com.huake.erp.mail.vo;

import cn.hutool.core.lang.Tuple;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 邮件发件内容信息表(MailSendInfo)实体类
 *
 * @author sunxk
 * @since 2023-02-23
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "MailCommonFieldVo", description = "邮件收件、发件公共字段信息")
public class MailCommonFieldVo extends BaseModel {

    @Serial
    private static final long serialVersionUID = -10730186880629205L;

    @ApiModelProperty("邮箱账户id")
    private Long accountId;

    @ApiModelProperty("邮件msg-id")
    private String messageId;

    @ApiModelProperty("邮件uid")
    private String uid;

    @ApiModelProperty("邮箱文件夹ID")
    private Long folderId;

    @ApiModelProperty("邮箱文件夹名称")
    @TableField(exist = false)
    private String folderFullName;

    @ApiModelProperty("文件夹类型：1-收件箱，2-发件箱，3-垃圾箱，4-草稿箱，5-已删除，6-自定义文件夹")
    private Integer folderType;

    @ApiModelProperty("邮件唯一标识符")
    private String uniqueKey;

    @ApiModelProperty("邮件主题")
    private String subject;

    @ApiModelProperty("邮件正文")
    @TableField(exist = false)
    private String content;

    @ApiModelProperty("发件人IP地址")
    private String ipAddress;

    @ApiModelProperty("发件人昵称")
    private String fromPerson;

    @ApiModelProperty("发件人邮箱账号 eg:【10000@qq.com】")
    private String fromAddress;

    @ApiModelProperty("收件人")
    private String receiveAddress;

    @ApiModelProperty("抄送人")
    private String ccAddress;

    @ApiModelProperty("密送人")
    private String bccAddress;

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

    @ApiModelProperty("回复人地址")
    private String replayTo;

    @ApiModelProperty("邮件大小")
    private String mailSize;

    @ApiModelProperty("邮件优先级")
    private String priority;

    @ApiModelProperty("是否已读")
    private Boolean isSeen = false;

    @ApiModelProperty("是否需要回执")
    private Boolean isReceiptSign = false;

    @ApiModelProperty("重要邮件")
    private Boolean redFlag = false;

    @ApiModelProperty("是否包含附件")
    private Boolean hasAttachment = false;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    /**
     * @see MailFolderBoxEnum
     */
    @ApiModelProperty("邮件类型1-收件箱 2-发件箱")
    @TableField(exist = false)
    private Integer mailType;

    @ApiModelProperty("邮件附件")
    @JsonIgnore
    @TableField(exist = false)
    private List<Tuple> tuples = new ArrayList<>();

    @ApiModelProperty("是否包含内嵌附件")
    @TableField(exist = false)
    private Boolean hasCidAttachment = false;

    @ApiModelProperty("内嵌附件 k=contentID, v=fileName")
    @TableField(exist = false)
    private Map<String, String> cidAttachment = new HashMap<>();

    /**
     * 发件地址格式化为小写
     *
     * @return 发件地址
     */
    public String getFromAddress() {
        if (CharSequenceUtil.isBlank(fromAddress)) {
            return "";
        }
        return fromAddress.toLowerCase();
    }


}

