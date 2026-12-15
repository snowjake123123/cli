package com.huake.erp.asset.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 资产分类下拉项
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetCategoryVo", description = "资产分类下拉项")
public class AssetCategoryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("分类id")
    private Long categoryId;

    @ApiModelProperty("分类编码")
    private String billCode;

    @ApiModelProperty("分类名称")
    private String categoryCnName;

    @ApiModelProperty("分类英文名称")
    private String categoryEnName;

    @ApiModelProperty("上级分类id，0=一级")
    private Long parentId;

    @ApiModelProperty("层级 1/2/3")
    private Integer level;

    @ApiModelProperty("同级排序")
    private Integer sort;

    @ApiModelProperty("状态 0启用 1停用")
    private Integer status;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
}
