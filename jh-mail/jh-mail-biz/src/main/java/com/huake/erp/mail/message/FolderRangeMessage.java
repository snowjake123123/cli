package com.huake.erp.mail.message;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 邮件文件夹分组消息，例如：
 * 第1组: [收件箱: [1,2000], 垃圾箱: [1,100]]
 * 第2组: [发件箱: [1,300], 草稿箱: [1,50]]
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FolderRangeMessage implements Serializable {

    /**
     * 批次id
     */
    private long batchId;

    /**
     * 文件夹id
     */
    private long folderId;

    /**
     * uidValidity
     */
    private long uidValidity;

    /**
     * 文件夹全路径
     */
    private String folderFullName;

    /**
     * 开始uid
     */

    private long startUid;

    /**
     * 结束uid
     */
    private long endUid;

    /**
     * 是否是最后的uid
     */
    private boolean isLastUid;

    /**
     * 文件夹类型：1-收件箱，2-发件箱，3-垃圾箱，4-草稿箱，5-已删除，6-自定义文件夹
     */
    private int folderType;

    /**
     * 是否拆分同一个文件夹下的邮件进行同步，如果一个文件夹下的邮件超过一次同步的数量，如10次，则进行拆分同步，
     * 一次同步的数量为配置参数：mail.sync.uid.batch.size（uidBatchSize），默认为10次
     */
    private boolean isSplitSync = false;

    /**
     * 同一个文件夹下，拆分同步的批次
     */
    private int splitBatch = 1;

}
