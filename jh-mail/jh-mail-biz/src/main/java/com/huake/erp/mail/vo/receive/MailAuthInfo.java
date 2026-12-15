package com.huake.erp.mail.vo.receive;

import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.api.enums.MailReceiveProtocolEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * 邮箱账号授权信息
 *
 * @author xiaokang
 * @since 2023-02-02
 */
@Getter
@Setter
@ApiModel(value = "MailAuthInfo", description = "邮箱账号授权信息")
public class MailAuthInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3046707760301204320L;

    @ApiModelProperty("邮箱服务器地址")
    @NotBlank(message = "{NotBlank.MailAuthInfo.host}")
    private String host;

    @ApiModelProperty("邮箱服务器端口号")
    private Integer port;

    /**
     * @see MailReceiveProtocolEnum
     */
    @ApiModelProperty("邮件协议")
    @NotBlank(message = "{NotBlank.MailAuthInfo.protocol}")
    private String protocol;

    @ApiModelProperty("smtp使用SSL安全连接")
    private Boolean starttlsEnable = false;

    @ApiModelProperty("smtp使用SSL安全连接")
    private Boolean smtpEnableSsl;

    @ApiModelProperty("pop使用SSL安全连接")
    private Boolean popEnableSsl;

    @ApiModelProperty("imap使用SSL安全连接")
    private Boolean imapEnableSsl;

    @ApiModelProperty("收件人邮箱账号")
    @NotBlank(message = "{NotBlank.MailAuthInfo.user}")
    private String user;

    @ApiModelProperty("收件人邮箱账号id")
    private Long accountId;

    @ApiModelProperty("邮箱账号密码或授权码")
    @NotBlank(message = "{NotBlank.MailAuthInfo.authCode}")
    private String authCode;

    @ApiModelProperty("邮箱账号创建时间")
    private Date createTime;

    @ApiModelProperty("邮箱文件夹ID")
    private Long folderId;

    @ApiModelProperty("邮箱文件夹名称")
    private String folderFullName;

    @ApiModelProperty("文件夹类型：1-收件箱，2-发件箱，3-垃圾箱，4-草稿箱，5-已删除，6-自定义文件夹")
    private Integer folderType;

    @ApiModelProperty("垃圾邮件接收开关")
    private Boolean junkSwitch;

    @ApiModelProperty(name = "邮箱分管人id")
    private Long userId;

    @ApiModelProperty(name = "组织id")
    private Long orgId;

    @ApiModelProperty(name = "租户号")
    private Long tenantId;

    // 只在2次同步邮件内容时使用
    private Map<String, Long> uidMailIdMap;

    @ApiModelProperty("邮箱所有文件夹")
    private List<MailFolderInfo> mailFolders = new ArrayList<>();

    private Set<MailFolderInfo> filterReceiveFolders() {
        return mailFolders.stream().filter(v -> MailFolderBoxEnum.INBOX.getKey().equals(v.getFolderType())).collect(Collectors.toSet());
    }

    private Set<MailFolderInfo> excludeJunkFolders() {
        return mailFolders.stream().filter(v -> !MailFolderBoxEnum.JUNK.getKey().equals(v.getFolderType())).collect(Collectors.toSet());
    }


    public Set<MailFolderInfo> convertMailFolder() {
        if (MailReceiveProtocolEnum.POP3.getKey().equals(protocol)) {
            // pop 协议只取收件箱
            return filterReceiveFolders();
        }
        if (junkSwitch) {
            // 开启垃圾邮件接收开关，取所有文件夹
            return new HashSet<>(mailFolders);
        } else {
            // 排除掉垃圾箱
            return excludeJunkFolders();
        }
    }

    public Set<MailFolderInfo> convertAndIntersectionFolder(Collection<MailFolderInfo> mailFolders) {
        Set<MailFolderInfo> mailFolderInfos = convertMailFolder();
        Set<Long> folderIds = mailFolderInfos.stream().map(MailFolderInfo::getFolderId).collect(Collectors.toSet());
        return mailFolders.stream().filter(v -> folderIds.contains(v.getFolderId())).collect(Collectors.toSet());
    }

    public Set<Integer> judgeMailFolder() {
        if (MailReceiveProtocolEnum.POP3.getKey().equals(this.getProtocol())) {
            return MailFolderBoxEnum.RECEIVE_JUNK_BOX;
        }
        if (junkSwitch) {
            return MailFolderBoxEnum.ALL_BOX;
        }
        return MailFolderBoxEnum.RECEIVE_SEND_BOX;
    }

    @Override
    public String toString() {
        return "MailAuthInfo{" +
                "host='" + host + '\'' +
                ", port=" + port +
                ", protocol='" + protocol + '\'' +
                ", starttlsEnable=" + starttlsEnable +
                ", smtpEnableSsl=" + smtpEnableSsl +
                ", popEnableSsl=" + popEnableSsl +
                ", imapEnableSsl=" + imapEnableSsl +
                ", user='" + user + '\'' +
                ", accountId=" + accountId +
                ", createTime=" + createTime +
                ", folderId=" + folderId +
                ", folderFullName='" + folderFullName + '\'' +
                ", folderType=" + folderType +
                ", junkSwitch=" + junkSwitch +
                ", userId=" + userId +
                ", orgId=" + orgId +
                ", tenantId=" + tenantId +
                ", uidMailIdMap=" + uidMailIdMap +
                ", mailFolders=" + mailFolders +
                '}';
    }
}
