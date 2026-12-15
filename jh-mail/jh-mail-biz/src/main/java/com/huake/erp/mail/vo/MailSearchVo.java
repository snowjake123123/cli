package com.huake.erp.mail.vo;

import cn.hutool.core.text.CharSequenceUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.mail.api.enums.MailArchivesFlagEnum;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Size;
import java.io.Serial;
import java.util.Date;
import java.util.Set;

/**
 * @author xiaokang
 * @since 2023-02-13
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class MailSearchVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 2410393478746717117L;

    @ApiModelProperty("是否回收 true-被回收 false-未回收 默认false")
    private Boolean isRecycle = false;

    @ApiModelProperty("是否弃用 true-被回收 false-未回收 默认false")
    private Boolean isDeprecated = false;

    @ApiModelProperty("是否草稿 true-草稿 false-非草稿")
    private Boolean isDraft;

    @ApiModelProperty("是否分发")
    private Boolean isDispense;

    @ApiModelProperty("是否邮箱服务器邮件")
    private Boolean isMail;

    @ApiModelProperty("是否重要邮件 true-是 false-否")
    private Boolean isRedFlag;

    /**
     * 建档标志 该字段通过前端mailType传值来设置
     */
    @ApiModelProperty("建档flag 1-已建档 4-未建档 5-疑似建档 6-限制建档 ")
    private Integer archivesFlag;

    @ApiModelProperty("是否已处理 true-已处理 false-未处理")
    private Boolean isDeal;

    @ApiModelProperty("是否已读 true-已读 false-未读")
    private Boolean isSeen;

    @ApiModelProperty("是否包含附件 true-包含 false-不包含")
    private Boolean hasAttachment;

    @ApiModelProperty("开始时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date endTime;

    @ApiModelProperty("邮箱账号id")
    private Long accountId;

    @ApiModelProperty("邮箱账号ids")
    private Set<Long> accountIds;

    @ApiModelProperty("发件人邮箱账号 精确匹配")
    private String fromAddress;

    @ApiModelProperty("收件人邮箱账号 精确匹配")
    private String receiveAddress;

    @ApiModelProperty("查询类型 0-重要邮件 1-未读邮件 2-分发邮件 3-已建档邮件 4-未建档邮件 5-疑似建档邮件 6-限制建档邮件")
    private Integer mailType;

    /**
     * @see MailFolderBoxEnum
     */
    @ApiModelProperty("文件夹类型 1-发件箱 3-垃圾箱")
    private Integer folderType;

    @ApiModelProperty("邮件正文")
    private String content;

    @ApiModelProperty("邮件备注状态 1-未备注 2-已备注")
    private Integer remarksStatus;

    @ApiModelProperty("邮件备注内容，模糊查询")
    @Size(max = 20, message = "{Size.MailSearchVo.remarksContent}")
    private String remarksContent;

    @ApiModelProperty("邮件ID")
    private Long mailId;

    @ApiModelProperty("文件夹ID")
    private Long folderId;

    @ApiModelProperty("文件夹IDs")
    private Set<Long> folderIds;

    @ApiModelProperty(value = "已删除或重要邮件 1-已删除 2-重要邮件", hidden = true)
    private Integer deprecatedOrRedFlag;

    public String getContent() {
        return CharSequenceUtil.trim(content);
    }

    public void setMailType(Integer mailType) {
        this.mailType = mailType;
        if (mailType != null) {
            if (mailType == 0) {
                this.isRedFlag = true;
            }
            if (mailType == 1) {
                this.isSeen = false;
            }
            if (mailType == 2) {
                this.isDispense = true;
            }
            if (mailType == 3) {
                // 已建档 1-已建档且包含当前分管人 2-已建档但不包含当前分管人 3-已建档公海客户 都统归于已建档
                this.archivesFlag = MailArchivesFlagEnum.ARCHIVES_WITH_OWNER.getKey();
            }
            if (mailType == 4) {
                // 未建档
                this.archivesFlag = MailArchivesFlagEnum.NO_ARCHIVES.getKey();
            }
            if (mailType == 5) {
                // 疑似建档
                this.archivesFlag = MailArchivesFlagEnum.UNCERTAIN_ARCHIVES.getKey();
            }
            if (mailType == 6) {
                // 限制建档
                this.archivesFlag = MailArchivesFlagEnum.LIMIT_ARCHIVES.getKey();
            }
        }
    }


}
