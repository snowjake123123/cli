package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.mail.api.enums.MailAccountTypeEnum;
import com.huake.erp.mail.api.enums.MailReceiveProtocolEnum;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.time.LocalDate;

/**
 * 邮箱信息配置表(MailAccountInfo)实体类
 *
 * @author sunxk
 * @since 2022-12-01
 */

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName(value = "mail_account")
@ApiModel(value = "MailAccountInfo邮箱账号", description = "邮箱账号信息表")
public class MailAccountInfo extends BaseModel {

    @Serial
    private static final long serialVersionUID = 221114035559248956L;

    @ApiModelProperty("邮箱账号id")
    @TableId
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.MailAccountInfo.accountId}")
    private Long accountId;

    /**
     * @see MailAccountTypeEnum
     */
    @ApiModelProperty("邮箱类型")
    @NotNull(message = "{NotNull.MailAccountInfo.accountType}")
    private Integer accountType;

    @ApiModelProperty("邮箱昵称")
    private String accountNickname;

    @ApiModelProperty("邮箱品牌id")
    private Long brandId;

    @ApiModelProperty("邮箱账号")
    @NotBlank(message = "{NotBlank.MailAccountInfo.accountNo}")
    @Email(message = "{Email.MailAccountInfo.accountNo}")
    private String accountNo;

    @ApiModelProperty("密码|授权码")
    @NotBlank(message = "{NotBlank.MailAccountInfo.accountPass}")
    private String accountPass;

    @ApiModelProperty("账号状态 0-启用 1-停用")
    private Integer accountStatus;

    @ApiModelProperty("所属部门id")
    private Long deptId;

    @ApiModelProperty("分管人id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long userId;

    @ApiModelProperty("是否需要用户名密码验证")
    private Boolean needAuth;

    /**
     * 暂时不考虑exchange协议
     *
     * @see MailReceiveProtocolEnum
     */
    @ApiModelProperty("协议类型 pop3 imap exchange")
    private String mailProtocol;

    @ApiModelProperty("接收频率 单位：分钟")
    private Integer receiveFrequency;

    @ApiModelProperty("默认抄送邮箱")
    private String defaultCcs;

    @ApiModelProperty("smtp用户名")
    private String smtpName;

    @ApiModelProperty("smtp密码")
    private String smtpPass;

    @ApiModelProperty("本地删除后服务器是否保留  0-保留 1-删除 默认0")
    private Integer localDelSync = 0;

    @ApiModelProperty("服务器删除后本地是否保留 0-保留 1-删除 默认0")
    private Integer serverDelSync = 0;

    @ApiModelProperty("服务器同步开关")
    private Boolean serverSyncSwitch;

    @ApiModelProperty("连续认证失败天数")
    private Integer authFailDays;

    @ApiModelProperty("最近认证失败日期")
    private LocalDate lastAuthFailDate;

    @ApiModelProperty("最近认证失败原因")
    private String lastAuthFailReason;

    @ApiModelProperty("最近认证成功日期")
    private LocalDate lastAuthSuccessDate;

    @ApiModelProperty("收件箱名称")
    private String inboxFolder;

    @ApiModelProperty("发件箱名称")
    private String sendFolder;

    @ApiModelProperty("垃圾箱名称")
    private String junkFolder;

    @ApiModelProperty("垃圾邮件接收开关")
    private Boolean junkSwitch;

    @ApiModelProperty("排序号")
    private Integer sortOrder;

    @ApiModelProperty("是否支持监控")
    private Boolean supportWatch;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @Override
    public String toString() {
        return "MailAccountInfo{" +
                "accountId=" + accountId +
                ", accountType=" + accountType +
                ", accountNickname='" + accountNickname + '\'' +
                ", brandId=" + brandId +
                ", accountNo='" + accountNo + '\'' +
                ", accountStatus=" + accountStatus +
                ", deptId=" + deptId +
                ", userId=" + userId +
                ", needAuth=" + needAuth +
                ", mailProtocol='" + mailProtocol + '\'' +
                ", receiveFrequency=" + receiveFrequency +
                ", defaultCcs='" + defaultCcs + '\'' +
                ", smtpName='" + smtpName + '\'' +
                ", smtpPass='" + smtpPass + '\'' +
                ", localDelSync=" + localDelSync +
                ", serverDelSync=" + serverDelSync +
                ", serverSyncSwitch=" + serverSyncSwitch +
                ", authFailDays=" + authFailDays +
                ", lastAuthFailDate=" + lastAuthFailDate +
                ", lastAuthSuccessDate=" + lastAuthSuccessDate +
                ", inboxFolder='" + inboxFolder + '\'' +
                ", sendFolder='" + sendFolder + '\'' +
                ", junkFolder='" + junkFolder + '\'' +
                ", junkSwitch=" + junkSwitch +
                ", sortOrder=" + sortOrder +
                ", orgId=" + orgId +
                '}';
    }
}
