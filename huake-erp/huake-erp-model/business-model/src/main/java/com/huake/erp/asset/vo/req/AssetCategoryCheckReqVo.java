package com.huake.erp.asset.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 资产档案归属分类校验入参（领用/归还/处置单选完分类后调用）
 * <p>
 * 分类id 必填校验走服务端（{@code 94010}），不挂 Bean Validation，避免这条只读校验接口
 * 与单据保存的 {@code SubmitGroup} 口径分叉；档案id 集合允许为空，空集合按「全部匹配」返回。
 *
 * @author heyangyang
 * @since 2026-10-26
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetCategoryCheckReqVo", description = "资产档案归属分类校验入参")
public class AssetCategoryCheckReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "待校验的资产档案id集合", required = true)
    private List<Long> assetIdList;

    @ApiModelProperty(value = "明细行选中的资产分类id", required = true)
    private Long categoryId;
}
