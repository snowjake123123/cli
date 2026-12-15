package com.huake.erp.mail.message;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮件文件夹消息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class MailFolderMessage implements Serializable {

    @Serial
    private static final long serialVersionUID = 8314586697600646914L;

    /**
     * 文件夹id
     */
    private long folderId;

    /**
     * 文件夹全路径
     */
    private String folderFullName;

    /**
     * 文件夹最后同步的uid
     */
    private long lastSyncUid;

    /**
     * 文件夹类型：1-收件箱，2-发件箱，3-垃圾箱，4-草稿箱，5-已删除，6-自定义文件夹
     */
    private int folderType;
}
