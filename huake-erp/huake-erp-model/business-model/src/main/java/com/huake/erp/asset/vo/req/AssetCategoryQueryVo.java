package com.huake.erp.asset.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 资产分类子级下拉入参
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetCategoryQueryVo", description = "资产分类子级下拉入参")
public class AssetCategoryQueryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("上级分类id，不传或0表示取一级分类")
    private Long parentId;

    @ApiModelProperty("层级标记，不传按 parentId 自动推算（父级层级+1），只影响回显不参与过滤")
    private Integer level;

    @ApiModelProperty("是否只取启用节点 1=只取启用，其他=全部状态。注意与 1.1 树、1.2 分页的 settingUp 无关："
            + "那两个控制「未分组」的去留，这里控制启用停用，不要混传同一个变量")
    private Integer enableOnly;
}
