package com.huake.erp.user.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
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
 * 文件传参统一 与system_model保持一致
 *
 * @author zhangfan
 * @since 2024-06-05
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel(value = "SysFileRelatedVo", description = "SysFileRelatedVo对象")
public class SysFileRelatedVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9039707540021708563L;

    @ApiModelProperty("id")
    private Long id;

    @ApiModelProperty("文件id")
    private Long fileId;

    @ApiModelProperty("文件字节数")
    private Long fileBytes;

    @ApiModelProperty("使用对象类型 枚举维护")
    private Integer objType;

    @ApiModelProperty("使用对象id")
    private Long objId;

    @ApiModelProperty("文件原名称")
    @TableField(exist = false)
    private String fileRealName;

    @ApiModelProperty("业务外部文件名称")
    private String objFileName;

    @ApiModelProperty("删除标志 0未刪除 1已刪除")
    private Integer deleteFlag;

    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("关联时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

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


}
