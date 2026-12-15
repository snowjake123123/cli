package com.huake.erp.asset.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 资产分类树节点
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetCategoryTreeResp", description = "资产分类树节点")
public class AssetCategoryTreeResp implements Serializable {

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

    @ApiModelProperty("是否初始化数据")
    private Boolean isInit;

    @ApiModelProperty("本节点及子树下的资产档案数量")
    private Integer assetCount;

    @ApiModelProperty("子节点")
    private List<AssetCategoryTreeResp> children = new ArrayList<>();
}
