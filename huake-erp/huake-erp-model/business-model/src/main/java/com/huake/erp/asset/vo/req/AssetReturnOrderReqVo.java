package com.huake.erp.asset.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 资产归还单新增/修改/提交入参
 * <p>
 * 暂存不校验任何数据（用户确认口径）：填了非在用、重复或超量的资产也能存成草稿，
 * 全部校验集中在提交（见 {@code AssetReturnOrderService#validateSubmitReady}）。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetReturnOrderReqVo", description = "资产归还单新增/修改/提交入参")
public class AssetReturnOrderReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "头表信息", required = true)
    @NotNull
    @Valid
    private AssetReturnOrderBaseVo base = new AssetReturnOrderBaseVo();

    @ApiModelProperty("明细行集合")
    @Valid
    private List<AssetReturnDetailReqVo> details;
}
