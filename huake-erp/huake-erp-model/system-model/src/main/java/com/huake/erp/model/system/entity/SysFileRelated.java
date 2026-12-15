package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 附件关联信息表(SysFileRelated)实体类
 *
 * @author sunxk
 * @since 2023-11-20
 */

@Getter
@Setter
@ToString
@EqualsAndHashCode
@TableName(value = "sys_file_related")
@ApiModel(value = "SysFileRelated", description = "附件关联信息表")
public class SysFileRelated implements Serializable {

    @Serial
    private static final long serialVersionUID = 180209570695411886L;

    @ApiModelProperty("relatedId")
    @TableId
    private Long relatedId;

    @ApiModelProperty("文件id")
    private Long fileId;

    @ApiModelProperty("文件上传名称")
    private String fileName;

    @ApiModelProperty("文件路径")
    @TableField(exist = false)
    private String filePath;

    @ApiModelProperty("文件字节数")
    private Long fileBytes;

    @ApiModelProperty("文件可读大小")
    @TableField(exist = false)
    private String fileSize;

    @ApiModelProperty("文件MD5")
    @TableField(exist = false)
    private String md5Code;

    @ApiModelProperty("使用对象类型 枚举维护")
    private Integer objType;

    @ApiModelProperty("使用对象id")
    private Long objId;

    @ApiModelProperty("文件原名称")
    @TableField(exist = false)
    private String fileRealName;
    /**
     * 文件后缀
     */
    @ApiModelProperty("文件后缀")
    @TableField(exist = false)
    private String fileExt;

    @ApiModelProperty("文件来源 OSS：oss上传 MINIO:minio上传")
    @TableField(exist = false)
    private String fileSourceType;

    @ApiModelProperty("业务外部文件名称")
    private String objFileName;

    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("关联时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "创建人")
    private Long createBy;

    @ApiModelProperty(value = "业务类型枚举 FileBizTypeEnum")
    private Integer bizType;

    @ApiModelProperty(value = "辅助资料ID")
    private Long auxId;

    @ApiModelProperty(value = "辅助资料名称")
    private String auxName;

    @ApiModelProperty(value = "备注")
    private String remarks;

    @ApiModelProperty("是否主图 0-是，1-否，默认1")
    private Integer isMain;

    /**
     * 设置文件ID
     *
     * @param fileId 文件ID
     * @return 当前对象
     */
    public SysFileRelated withFileId(Long fileId) {
        this.fileId = fileId;
        return this;
    }

    /**
     * 设置业务类型枚举
     *
     * @param bizType 业务类型枚举
     * @return 当前对象
     */
    public SysFileRelated withBizType(Integer bizType) {
        this.bizType = bizType;
        return this;
    }
}

