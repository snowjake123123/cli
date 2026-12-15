package com.huake.erp.asset.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 资产分类树入参
 *
 * @author heyangyang
 * @since 2026-10-21
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetCategoryTreeVo", description = "资产分类树入参")
public class AssetCategoryTreeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("初始化分类「未分组」可见性，语义与 1.2 分页完全一致（同一弹窗左右两侧要传同一个值）："
            + "0=不返回，1=未分组下有数据才返回，2或不传=恒返回；不筛启用停用，启停用走 1.2 的 statusList")
    private Integer settingUp;
}
