package com.huake.erp.user.vo.resp;

import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 文件传参统一 与system_model保持一致
 *
 * @author zhangfan
 * @since 2024-06-05
 */
@Getter
@Setter
public class BizFileRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6192874103821476664L;
    /**
     * 文件关联表主键id
     */
    @ApiModelProperty(value = "关联ID")
    @JsonProperty("id")
    private Long relatedId;
    /**
     * 业务关联id
     */
    @ApiModelProperty(value = "业务关联id")
    private Long objId;

    /**
     * 业务关联类型
     */
    @ApiModelProperty(value = "业务关联类型")
    private Long objType;

    @ApiModelProperty(value = "业务类型枚举 FileBizTypeEnum")
    private Integer bizType;

    @ApiModelProperty(value = "业务上传文件名")
    private String fileName;

    @ApiModelProperty(value = "业务外部文件名称")
    private String objFileName;

    @ApiModelProperty(value = "辅助资料ID")
    private Long auxId;

    @ApiModelProperty(value = "辅助资料名称")
    private String auxName;

    @ApiModelProperty(value = "备注")
    private String remarks;

    @ApiModelProperty(value = "是否主图")
    private Integer isMain;

    @ApiModelProperty("文件id")
    @TableId
    private Long fileId;

    @ApiModelProperty("源文件名称")
    private String fileRealName;

    @ApiModelProperty("文件来源 LOCAL：本地上传 OSS：oss上传")
    private String fileSourceType;

    /**
     * Message-Digest Algorithm 5
     */
    @ApiModelProperty("文件md5")
    private String md5Code;

    @ApiModelProperty("文件大小")
    private String fileSize;

    @ApiModelProperty("文件类型")
    private String fileExt;

    @ApiModelProperty("文件访问路径")
    private String filePath;

    @ApiModelProperty("文件存储路径")
    private String fileStoragePath;

    @ApiModelProperty("删除人")
    private Long deleteBy;

    @ApiModelProperty("删除时间")
    private Date deleteTime;

    @TableField(exist = false)
    private String createName;

    @TableField(exist = false)
    private Long updateBy;

    @TableField(exist = false)
    private Date updateTime;

    public String getFileRealName() {
        if (CharSequenceUtil.isBlank(fileRealName) && CharSequenceUtil.isNotBlank(objFileName)) {
            return objFileName;
        } else {
            return fileRealName;
        }
    }
}
