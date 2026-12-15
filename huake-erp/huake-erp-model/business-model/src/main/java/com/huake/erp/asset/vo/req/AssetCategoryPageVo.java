package com.huake.erp.asset.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 资产分类分页入参
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "AssetCategoryPageVo", description = "资产分类分页入参")
public class AssetCategoryPageVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("上级分类id，不传或传 0 查全部分类（含各级子分类）")
    private Long parentId;

    @ApiModelProperty("状态集合 0启用 1停用")
    private List<Integer> statusList;

    @ApiModelProperty("初始化分类「未分组」可见性，语义与 1.1 分类树完全一致（同一弹窗左右两侧要传同一个值）："
            + "0=不返回，1=未分组下有数据才返回，2或不传=恒返回；不筛启用停用，启停用 statusList")
    private Integer settingUp;
}
