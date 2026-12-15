package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 产品手册列表响应对象
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-24
 */
@Getter
@Setter
@ToString
@ApiModel("产品手册列表响应对象")
public class PdHandbookPageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -4091550814033292874L;

    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("文件关联id")
    private Long relatedId;
    private Long fileId;

    @ApiModelProperty("文件路径")
    private String filePath;
    /**
     * 文件后缀
     */
    @ApiModelProperty("文件后缀")
    private String fileExt;

    @ApiModelProperty("文件编号")
    private String fileCode;

    @ApiModelProperty("文件名称")
    private String fileName;

    @ApiModelProperty("源文件名称")
    private String fileRealName;

    @ApiModelProperty("文件类型名称")
    private String fileTypeName;

    @ApiModelProperty("文件类型id，调取辅助资料的文件类型")
    private Long fileTypeId;

    @ApiModelProperty("语言版本")
    private Integer languageVersion;

    @ApiModelProperty("分类名称")
    private String categoryName;

    @ApiModelProperty("文件大小")
    private String fileSize;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人")
    private String createName;

    @ApiModelProperty("创建时间")
    private String createTime;

    @ApiModelProperty("授权部门名称")
    private String authDeptName;

    @ApiModelProperty("授权员工名称")
    private String authUserName;

}
