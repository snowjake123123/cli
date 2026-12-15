package com.huake.erp.file.vo.resp;

import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.model.system.util.FileStorageNameUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.apache.commons.lang3.StringUtils;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 文件管理列表返回数据
 *
 * @author zhangfan
 * @since 2024-05-22
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FileManagePageRespVo", description = "文件管理列表返回数据")
public class FileManagePageRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -2807446185579200534L;

    /**
     * 文件关联id
     */
    @ApiModelProperty("文件关联id")
    private Long relatedId;

    /**
     * 文件id
     */
    @ApiModelProperty("文件id")
    private Long fileId;

    /**
     * 辅助资料ID
     */
    @ApiModelProperty("辅助资料ID")
    private Long auxId;

    /**
     * 辅助资料名称
     */
    @ApiModelProperty("辅助资料名称")
    private String auxName;

    /**
     * 源文件名称
     */
    @ApiModelProperty("源文件名称")
    private String fileRealName;

    /**
     * 外部文件名称
     */
    @ApiModelProperty("外部文件名称")
    private String externalFileName;

    /**
     * 文件上传来源
     */
    @ApiModelProperty("文件来源 LOCAL：本地上传 OSS：oss上传")
    private String fileSourceType;

    /**
     * 文件访问路径
     */
    @ApiModelProperty("文件访问路径")
    private String filePath;

    /**
     * 文件存储路径
     */
    @ApiModelProperty("文件存储路径")
    private String fileStoragePath;

    /**
     * 文件大小
     */
    @ApiModelProperty("文件大小")
    private String fileSize;

    /**
     * 文件关联类型
     */
    @ApiModelProperty("文件关联类型")
    private String fileRelatedType;

    /**
     * 文件关联类型名称
     */
    @ApiModelProperty("文件关联类型名称")
    private String fileRelatedName;

    /**
     * 使用对象类型 枚举维护
     */
    @ApiModelProperty("使用对象类型 枚举维护")
    private String objType;

    /**
     * 使用对象id
     */
    @ApiModelProperty("使用对象id")
    private String objId;

    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String code;

    /**
     * 创建人
     */
    @ApiModelProperty("创建人")
    private Long createBy;

    /**
     * 创建人名称
     */
    @ApiModelProperty("创建人名称")
    private String createName;

    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy/MM/dd", timezone = "GMT+8")
    private Date createTime;


    public String getFilePath() {
        return getOssFilePath(this.getFileStoragePath());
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
