package com.huake.erp.mail.folder;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮箱文件夹信息
 *
 * @author xiaokang
 * @since 2025-08-07
 */
@Getter
@Setter
@ToString
public class FolderInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1808912454371232611L;

    /**
     * 邮箱文件夹ID
     */
    @ApiModelProperty("邮箱文件夹ID")
    private Long folderId;
    /**
     * 文件夹名称
     */
    @ApiModelProperty("文件夹名称")
    private String folderName;
    /**
     * 文件夹序号
     */
    @ApiModelProperty("文件夹序号")
    private Integer folderOrder;
    /**
     * 文件夹类型：1-收件箱，2-发件箱，3-垃圾箱，4-草稿箱，5-已删除，6-自定义文件夹
     */
    @ApiModelProperty("文件夹类型：1-收件箱，2-发件箱，3-垃圾箱，4-草稿箱，5-已删除，6-自定义文件夹")
    private Integer folderType;
    /**
     * 父文件夹ID
     */
    @ApiModelProperty("父文件夹ID")
    private Long parentFolderId;
    /**
     * 文件夹全路径
     */
    @ApiModelProperty("文件夹全路径")
    private String folderFullName;

    /**
     * 文件夹最后同步的uid
     */
    @ApiModelProperty("文件夹最后同步的uid")
    private long lastSyncUid;

}
