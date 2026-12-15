package com.huake.erp.asset.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 资产标准规格物品放大镜入参
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetStandardItemQueryVo", description = "资产标准规格物品放大镜入参")
public class AssetStandardItemQueryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("关键字：规格编号/标准品名/规格型号/计量单位，模糊匹配，不传取前 N 条启用项")
    private String keyword;
}
