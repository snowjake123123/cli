package com.huake.erp.mail.vo.send;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.annotation.JSONField;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.google.common.collect.Sets;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.enums.MailPriorityLevelEnum;
import com.huake.erp.mail.enums.MailSendTrafficClass;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.SysObjFileRelVo;
import com.huake.erp.system.api.vo.MailFollowupActionReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 发送邮件vo
 *
 * @author xiaokang
 * @since 2023-01-31
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MailSendContentVo", description = "发送邮件消息体vo")
public class MailSendContentVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2912408785749519253L;

    @ApiModelProperty("发件人邮箱账号id")
    private Long accountId;

    @ApiModelProperty("邮件id")
    private Long mailId;

    /**
     * 服务端冻结的 CRM 跟进上下文，不接受客户端传入。
     */
    @JsonIgnore
    @JSONField(deserialize = false)
    private String crmFollowupContext;

    @ApiModelProperty("发件人")
    private String from;

    @ApiModelProperty("收件人数组")
    private Set<String> tos;

    @ApiModelProperty("抄送人列表")
    private Set<String> ccs;

    @ApiModelProperty("密送人列表")
    private Set<String> bccs;

    @ApiModelProperty("回复地址")
    private String reply;

    @ApiModelProperty("是否回复邮件")
    private Boolean isReplay = false;

    /**
     * 回复时更新原信回复状态；转发时为 false，保存草稿时也须保留。
     */
    @ApiModelProperty("是否改变原信回复状态；转发及其草稿传false")
    private Boolean changeReply = true;

    @ApiModelProperty("回复邮件id")
    private Long replayMailId;

    @ApiModelProperty("回复邮件类型 1-收件箱 2-发件箱")
    private Integer replayMailBoxType;

    @ApiModelProperty("是否需要回执")
    private Boolean isReceiptSign = false;

    @ApiModelProperty("主题")
    private String title;

    @ApiModelProperty("内容")
    private String content;

    @ApiModelProperty("邮件正文内嵌图片 k=文件名, v=inputStream")
    private Map<String, ImageMailVo> inputStreamMap;

    @ApiModelProperty("是否为HTML")
    @NotNull(message = "{NotNull.MailSendContentVo.isHtml}")
    private Boolean isHtml;

    @ApiModelProperty("优先级 1-紧急 3-普通 5-低")
    private String priorityLevel = MailPriorityLevelEnum.COMMON.getKey();

    @ApiModelProperty("是否带附件")
    private Boolean hasAttachment = false;

    @ApiModelProperty("（正文内嵌图片）上传邮件附件ids")
    private List<Long> contentFileIds = new ArrayList<>();

    @ApiModelProperty(value = "邮件发送附件", hidden = true)
    private List<SysObjFileRelVo> sysFiles;

    @ApiModelProperty("时区code")
    private String utcZoneCode;

    @ApiModelProperty("所在时区发送时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private Date zoneSendTime;

    @ApiModelProperty(value = "邮件定时发送时间(北京时间)")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date sendTime;

    @ApiModelProperty(value = "邮件发送ip", hidden = true)
    private String sendIpAddress;

    @ApiModelProperty("是否草稿")
    private Boolean isDraft = false;

    @ApiModelProperty("是否定时邮件")
    private Boolean isTimed = false;

    @ApiModelProperty("是否启用群发单显模式。true：每个收件人单独发送，仅能看到自己地址；false/null：保持现有批量发送逻辑")
    private Boolean massSendSingleShow;

    @ApiModelProperty("群发单显请求幂等标识")
    private String requestId;

    @ApiModelProperty("编辑尚未开始的群发单显定时任务ID")
    private Long massSingleShowTaskId;

    @ApiModelProperty("编辑尚未开始的群发单显定时任务期望版本")
    private Long massSingleShowTaskVersion;

    @JsonIgnore
    @ApiModelProperty(value = "内部发送流量分类", hidden = true)
    private MailSendTrafficClass sendTrafficClass = MailSendTrafficClass.HIGH;

    @JsonIgnore
    @ApiModelProperty(value = "内部是否允许创建群发单显持久任务", hidden = true)
    private Boolean massSingleShowAcceptance = true;

    @ApiModelProperty("邮件msg-id")
    private String messageId;
    /**
     * 附件信息
     */
    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReq;

    /**
     * MailSendInfo 转换 MailSendContentVo
     *
     * @param mailSendInfo 原始发件信息
     * @return #{@link MailSendContentVo}
     */
    public static MailSendContentVo convertSendContent(MailInfo mailSendInfo) {
        // 组装数据
        MailSendContentVo mailContent = new MailSendContentVo();
        mailContent.setContent(mailSendInfo.getContent());
        mailContent.setAccountId(mailSendInfo.getAccountId());
        mailContent.setMailId(mailSendInfo.getMailId());
        mailContent.setCrmFollowupContext(mailSendInfo.getCrmFollowupContext());
        if (CharSequenceUtil.isNotBlank(mailSendInfo.getCrmFollowupContext())) {
            MailFollowupActionReqVo context = JSON.parseObject(mailSendInfo.getCrmFollowupContext(), MailFollowupActionReqVo.class);
            mailContent.setChangeReply(context.getOriginMailId() == null);
        }
        mailContent.setFrom(mailSendInfo.getFromAddress());

        mailContent.setTos(Sets.newHashSet(CollUtil.toList(mailSendInfo.getReceiveAddress().split(StrPool.COMMA))));
        if (CharSequenceUtil.isNotEmpty(mailSendInfo.getCcAddress())) {
            mailContent.setCcs(Sets.newHashSet(CollUtil.toList(mailSendInfo.getCcAddress().split(StrPool.COMMA))));
        }
        if (CharSequenceUtil.isNotEmpty(mailSendInfo.getBccAddress())) {
            mailContent.setBccs(Sets.newHashSet(CollUtil.toList(mailSendInfo.getBccAddress().split(StrPool.COMMA))));
        }
        mailContent.setReply(mailSendInfo.getReplayTo());
        mailContent.setReplayMailId(mailSendInfo.getReplayMailId());
        if (Objects.nonNull(mailSendInfo.getReplayMailId())) {
            mailContent.setIsReplay(true);
        }
        mailContent.setIsReceiptSign(mailSendInfo.getIsReceiptSign());
        mailContent.setTitle(mailSendInfo.getSubject());
        mailContent.setIsHtml(true);
        MailPriorityLevelEnum levelEnum = MailPriorityLevelEnum.parseByKey(mailSendInfo.getPriority());
        if (Objects.nonNull(levelEnum)) {
            mailContent.setPriorityLevel(levelEnum.getKey());
        }
        mailContent.setHasAttachment(mailSendInfo.getHasAttachment());
        mailContent.setSendIpAddress(mailSendInfo.getIpAddress());
        mailContent.setIsDraft(false);
        mailContent.setIsTimed(false);
        mailContent.setMassSendSingleShow(mailSendInfo.getMassSendSingleShow());
        return mailContent;
    }

}
