package com.huake.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 产品手册信息表
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-23
 */
@Getter
@Setter
@ToString
@ApiModel("产品手册信息表")
@TableName("pd_handbook")
public class PdHandbook extends BaseModel {
    @Serial
    private static final long serialVersionUID = 1742587907550222934L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("related_id")
    @ApiModelProperty("文件关联id")
    private Long relatedId;

    @TableField("file_code")
    @ApiModelProperty("文件编号")
    private String fileCode;

    @TableField("file_name")
    @ApiModelProperty("文件名称")
    private String fileName;

    @TableField("file_type_id")
    @ApiModelProperty("文件类型id，调取辅助资料的文件类型")
    private Long fileTypeId;

    @TableField("file_type_name")
    @ApiModelProperty("文件类型名称")
    private String fileTypeName;

    @TableField("language_version")
    @ApiModelProperty("语言版本 0：中文，1：英文, 2中英文")
    private Integer languageVersion;

    @TableField("status")
    @ApiModelProperty("启用禁用 0启用 1禁用 2回收站")
    private Integer status;

    @ApiModelProperty("创建人姓名")
    @TableField("create_name")
    private String createName;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

}
