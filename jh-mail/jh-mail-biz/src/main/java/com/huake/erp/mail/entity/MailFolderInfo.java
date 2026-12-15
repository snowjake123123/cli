package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 邮件文件夹信息表(MailFolderInfo)实体类
 *
 * @author xiaokang
 * @since 2025-08-05 15:45:10
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "mail_folder_info")
@ApiModel(value = "MailFolderInfo", description = "邮件文件夹信息表-实体类")
public class MailFolderInfo extends BaseModel {

    @Serial
    private static final long serialVersionUID = 127382576179563842L;

    /**
     * 文件夹ID
     */
    @ApiModelProperty("文件夹ID")
    @TableId
    private Long folderId;
    /**
     * 邮箱账户ID
     */
    @ApiModelProperty("邮箱账户ID")
    private Long accountId;
    /**
     * 文件夹名称
     */
    @ApiModelProperty("文件夹名称")
    private String folderName;
    /**
     * 文件夹类型：1-收件箱，2-发件箱，3-垃圾箱，4-草稿箱，5-已删除，6-自定义文件夹
     */
    @ApiModelProperty("文件夹类型：1-收件箱，2-发件箱，3-垃圾箱，4-草稿箱，5-已删除，6-自定义文件夹")
    private Integer folderType;
    /**
     * 文件夹序号
     */
    @ApiModelProperty("文件夹序号")
    private Integer folderOrder;
    /**
     * 父文件夹ID
     */
    @ApiModelProperty("父文件夹ID")
    private Long parentFolderId;
    /**
     * 文件夹路径
     */
    @ApiModelProperty("文件夹全路径")
    private String folderFullName;
    /**
     * 最后同步时间
     */
    @ApiModelProperty("最后同步时间")
    private Date lastSyncTime;
    /**
     * 最后同步的UID
     */
    @ApiModelProperty("最后同步的UID")
    private Long lastSyncUid;
    /**
     * 文件夹状态：1-正常，2-废弃
     */
    @ApiModelProperty("文件夹状态：1-正常，2-废弃")
    private Integer folderStatus;
    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 邮件数量
     */
    @ApiModelProperty("邮件数量")
    @TableField(exist = false)
    private Integer mailCount = 0;

    @ApiModelProperty("文件夹邮件未读数")
    @TableField(exist = false)
    private int unReadNum = 0;

    /**
     * 判断是否发件 发件箱及草稿箱
     *
     * @return true 是 false 否
     */
    public boolean isSendFolder() {
        return MailFolderBoxEnum.SEND.getKey().equals(folderType);
    }

    /**
     * 判断是否垃圾箱
     *
     * @return true 是 false 否
     */
    public boolean isJunkFolder() {
        return MailFolderBoxEnum.JUNK.getKey().equals(folderType);
    }

    /**
     * 判断是否收件箱
     *
     * @return true 是 false 否
     */
    public boolean isInboxFolder() {
        return MailFolderBoxEnum.INBOX.getKey().equals(folderType);
    }

    /**
     * 判断是否自定义文件夹
     *
     * @return true 是 false 否
     */
    public boolean isCustomFolder() {
        return MailFolderBoxEnum.CUSTOM_FOLDER.getKey().equals(folderType);
    }

    public void fillAliasName() {
        if (isInboxFolder()) {
            folderName = "收件箱";
        } else if (isSendFolder()) {
            folderName = "发件箱";
        } else if (isJunkFolder()) {
            folderName = "垃圾箱";
        }
    }

}

