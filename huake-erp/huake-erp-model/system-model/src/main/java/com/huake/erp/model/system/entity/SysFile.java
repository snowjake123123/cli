package com.huake.erp.model.system.entity;

import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.base.constants.PrivateFilePaths;
import com.huake.erp.model.system.util.FileStorageNameUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.apache.commons.lang3.StringUtils;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 附件信息表(SysFile)实体类
 *
 * @author sunxk
 * @since 2023-01-12
 */

@Getter
@Setter
@ToString
@EqualsAndHashCode
@TableName(value = "sys_file")
@ApiModel(value = "SysFile", description = "附件信息表")
public class SysFile implements Serializable {

    @Serial
    private static final long serialVersionUID = -20350319333837954L;

    @ApiModelProperty("文件id")
    @TableId
    private Long fileId;

    @ApiModelProperty("源文件名称")
    private String fileRealName;

    @ApiModelProperty("文件来源 OSS：oss上传 MINIO:minio上传")
    private String fileSourceType;

    @ApiModelProperty("文件md5")
    private String md5Code;

    @ApiModelProperty("文件大小")
    private String fileSize;

    @ApiModelProperty("文件字节数")
    @TableField(exist = false)
    private Long fileBytes;

    @ApiModelProperty("文件格式类型")
    private String fileExt;

    @ApiModelProperty("文件访问路径")
    private String filePath;

    @ApiModelProperty("文件存储路径")
    private String fileStoragePath;

    @ApiModelProperty("访问级别：0 公共读，1 私有读（没有永久地址，只能用限时签名地址访问）")
    private Integer privateRead;

    @ApiModelProperty("删除标志 0未刪除 1已刪除")
    private Integer deleteFlag;

    @ApiModelProperty("删除时间")
    private Date deleteTime;

    @ApiModelProperty("创建人ID（附件关联记录）")
    @TableField(exist = false)
    private Long createBy;

    @ApiModelProperty("创建时间（附件关联记录）")
    @TableField(exist = false)
    private Date createTime;

    @ApiModelProperty("创建人名称（附件关联记录）")
    @TableField(exist = false)
    private String createName;

    @TableField(exist = false)
    @JsonIgnore
    private Boolean isExists = false;

    @TableField(exist = false)
    @JsonIgnore
    private Boolean needUpdatePath = false;


    public String getFilePath() {
        return isPrivateFile() ? null : getOssFilePath(this.getFileStoragePath());
    }

    /**
     * 是否私有文件（查询没取 private_read 时按路径认，规则见 {@link PrivateFilePaths}）。
     *
     * @return 是否
     */
    @JsonIgnore
    public boolean isPrivateFile() {
        return Integer.valueOf(1).equals(privateRead) || PrivateFilePaths.isPrivate(fileStoragePath);
    }


    private String getOssFilePath(String formatFileName) {
        String baseUrl;
        if (StringUtils.equals("OSS", this.fileSourceType)) {
            baseUrl = SpringUtil.getProperty("oss.externalNet");
        } else if (StringUtils.equals("MINIO", this.fileSourceType)) {
            String minioUrl = SpringUtil.getProperty("minio.url");
            baseUrl = minioUrl == null ? null : minioUrl + "/" + SpringUtil.getProperty("minio.bucketName");
        } else {
            return filePath;
        }
        String url = FileStorageNameUtil.buildUrl(baseUrl, formatFileName);
        return url == null ? filePath : url;
    }


}

