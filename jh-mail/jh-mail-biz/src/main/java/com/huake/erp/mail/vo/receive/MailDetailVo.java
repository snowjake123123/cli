package com.huake.erp.mail.vo.receive;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ArrayUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.vo.mail.MailArchiveInfo;
import com.huake.erp.mail.api.checker.EmailAliasChecker;
import com.huake.erp.mail.api.checker.MailIdUtil;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailReceiveDispense;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;


/**
 * 邮件详情VO
 *
 * @author xiaokang
 * @since 2023-02-13
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "MailDetailVo", description = "邮件详情VO")
public class MailDetailVo extends MailInfo {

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
    private MailReceiveDispense mailReceiveDispense;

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

    @ApiModelProperty("群发单显任务id")
    private Long taskId;

    @ApiModelProperty("群发单显任务版本")
    private Long taskVersion;

    @ApiModelProperty("群发单显任务状态")
    private String taskState;

    @ApiModelProperty("群发单显定时任务是否仍可编辑")
    private Boolean editable;

    @ApiModelProperty("发件人邮箱")
    private List<String> fromMailList;

    @ApiModelProperty("收件人邮箱")
    private List<String> receiveMailList;

    @ApiModelProperty("抄送人邮箱")
    private List<String> ccMailList;

    @ApiModelProperty("密送人邮箱")
    private List<String> bccMailList;

    public void setArchiveInfos(Set<MailArchiveInfo> archiveInfos) {
        this.archiveInfos = MailArchiveInfo.sort(archiveInfos);
    }

    public boolean isSendMail() {
        return MailFolderBoxEnum.SEND.getKey().equals(this.getFolderType());
    }


    public void setReplyTo() {
        // 判断发件人和回复地址是否相同
        boolean same = EmailAliasChecker.isSameEmailAccount(this.getFromAddress(), this.getReplayTo());
        // 发件人和回复地址相同 则回复地址为空 前端不显示 否则 前端显示并回复邮件时用回复地址
        if (same) {
            super.setReplayTo("");
        }
    }

    public String getFirstReplyTo() {
        if (CharSequenceUtil.isNotBlank(getReplayTo())) {
            String[] relayToArr = getReplayTo().split(StrPool.COMMA);
            return MailIdUtil.handleContactAddress(relayToArr[0]);
        }
        return null;
    }

    @Override
    public List<String> getAllReplyTo() {
        if (CharSequenceUtil.isNotBlank(this.getReplayTo())) {
            String[] relayToArr = this.getReplayTo().split(StrPool.COMMA);
            if (ArrayUtil.isNotEmpty(relayToArr)) {
                return MailIdUtil.handleContactAddress(Arrays.stream(relayToArr).toList());
            }
        }
        return new ArrayList<>();
    }

    /**
     * 发件地址格式化为小写
     *
     * @return 发件地址
     */
    @Override
    public String getFromAddress() {
        if (CharSequenceUtil.isBlank(super.getFromAddress())) {
            return "";
        }
        return super.getFromAddress().toLowerCase();
    }

    /**
     * 获取所有收件地址 包括发件人、所有回复地址、收件人、抄送人
     *
     * @return 获取除发件人外所有收件地址
     */
    public Set<String> getAllAddress() {
        Set<String> allAddress = new HashSet<>();
        // 发件地址
        if (CharSequenceUtil.isNotBlank(this.getFromAddress())) {
            allAddress.add(MailIdUtil.handleContactAddress(this.getFromAddress()));
        }
        // 回复地址
        allAddress.addAll(getAllReplyTo());
        // 收件人地址
        if (CharSequenceUtil.isNotBlank(getReceiveAddress())) {
            allAddress.addAll(MailIdUtil.handleContactAddress(CollUtil.toList(getReceiveAddress().split(StrPool.COMMA))));
        }
        // 抄送人地址
        if (CharSequenceUtil.isNotBlank(getCcAddress())) {
            allAddress.addAll(MailIdUtil.handleContactAddress(CollUtil.toList(getCcAddress().split(StrPool.COMMA))));
        }
        return allAddress;
    }

    /**
     * 获取收件人邮箱
     *
     * @return 收件地址列表
     */
    public List<String> getReceiveMailList() {
        return convertMailList(receiveMailList, getReceiveAddress());
    }

    /**
     * 获取抄送人邮箱
     *
     * @return 抄送地址列表
     */
    public List<String> getCcMailList() {
        return convertMailList(ccMailList, getCcAddress());
    }

    /**
     * 获取密送人邮箱
     *
     * @return 密送地址列表
     */
    public List<String> getBccMailList() {
        return convertMailList(bccMailList, getBccAddress());
    }

    /**
     * 获取发件人邮箱
     *
     * @return 发件地址列表
     */
    public List<String> getFromMailList() {
        return convertMailList(fromMailList, getFromAddress());
    }

    /**
     * 转换邮箱列表
     *
     * @param mailList 邮箱列表
     * @param mail     邮箱
     * @return 转换后的邮箱列表
     */
    public List<String> convertMailList(List<String> mailList, String mail) {
        if (Objects.isNull(mailList)) {
            mailList = Lists.newArrayList();
        }
        if (StringUtils.isBlank(mail)) {
            return mailList;
        }
        mailList.addAll(MailIdUtil.handleContactAddress(CollUtil.toList(mail.split(StrPool.COMMA))));
        return mailList;
    }
}
