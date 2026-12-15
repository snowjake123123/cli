package com.huake.erp.mail.vo.account;

import com.huake.erp.mail.entity.MailAccountInfo;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author xiaokang
 * @since 2023-02-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "MailAccountVo", description = "MailAccountVo 对象")
public class MailAccountVo extends MailAccountInfo {

    @Serial
    private static final long serialVersionUID = 4281423794015808825L;

    @ApiModelProperty("是否测试通过")
    private Boolean testPassed = false;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("邮箱品牌名称")
    private String brandName;

    @ApiModelProperty("分管人姓名")
    private String chargeUserName;

    @ApiModelProperty("接收邮件服务")
    private String receiveHost;

    @ApiModelProperty("接收邮件服务端口")
    private Integer receivePort;

    @ApiModelProperty("smtp发送邮件服务器地址 ")
    private String smtpHost;

    @ApiModelProperty("smtp发送邮件服务器端口")
    private Integer smtpPort;

    @ApiModelProperty("smtp使用SSL安全连接")
    private Boolean smtpEnableSsl;

    @ApiModelProperty("smtp使用SSL安全连接类型")
    private String smtpSslType;

    @ApiModelProperty("pop使用SSL安全连接")
    private Boolean popEnableSsl;

    @ApiModelProperty("imap使用SSL安全连接")
    private Boolean imapEnableSsl;

    @ApiModelProperty("重试次数：1不自动重试，2网络不稳定可能需要重试，3需要重试")
    private Integer retryCount;

    @ApiModelProperty("是否国外重试：0重试，1不重试")
    private Integer overseasRetryEnabled;

    @ApiModelProperty("邮箱所有文件夹")
    private List<MailFolderInfo> allMailFolders = new ArrayList<>();

    public MailFolderInfo findInboxFolderThrow() {
        return allMailFolders.stream().filter(folder -> MailFolderBoxEnum.INBOX.getKey().equals(folder.getFolderType())).findFirst().orElseThrow(() -> new IllegalArgumentException("邮箱收件箱不存在"));
    }

    public MailFolderInfo findSendFolderThrow() {
        return allMailFolders.stream().filter(folder -> MailFolderBoxEnum.SEND.getKey().equals(folder.getFolderType())).findFirst().orElseThrow(() -> new IllegalArgumentException("邮箱发件箱不存在"));
    }

    public List<MailFolderInfo> findSendDraftFolderThrow() {
        return allMailFolders.stream().filter(folder -> MailFolderBoxEnum.SEND.getKey().equals(folder.getFolderType()) || MailFolderBoxEnum.DRAFT.getKey().equals(folder.getFolderType()))
                .collect(Collectors.toList());
    }

    public MailFolderInfo findJunkFolderThrow() {
        return allMailFolders.stream().filter(folder -> MailFolderBoxEnum.JUNK.getKey().equals(folder.getFolderType())).findFirst().orElseThrow(() -> new IllegalArgumentException("邮箱垃圾箱不存在"));
    }

    public MailFolderInfo findFolderThrow(Long folderId) {
        return allMailFolders.stream().filter(folder -> folderId.equals(folder.getFolderId())).findFirst().orElseThrow(() -> new IllegalArgumentException("邮箱自定义文件夹不存在"));
    }

}
