package com.huake.erp.asset.vo.req;

import com.huake.erp.model.base.validation.SubmitGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 资产处置单明细行入参
 * <p>
 * 原值/净值/残值/存放地点由服务端按 {@code assetId} 从档案取制单时点快照，入参里的同名字段不作数；
 * 盈亏金额（处置金额−净值）由前端算好传入，服务端原样落库不重算。资产分类取前端单值（未传时回退档案首个末级分类），
 * 保存时校验该分类确实是档案挂载的分类。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetDisposeDetailReqVo", description = "资产处置单明细行入参")
public class AssetDisposeDetailReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("明细行id，每次提交覆盖式重建，前端可原样带回也可能被后端重新生成")
    private Long disposeDetailId;

    @ApiModelProperty(value = "资产档案id（可选范围=在库）", required = true)
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.AssetDisposeDetailReqVo.assetId}")
    private Long assetId;

    @ApiModelProperty("处置金额（≥0；无偿处置填0）")
    private BigDecimal disposeAmount;

    @ApiModelProperty("盈亏金额=处置金额-净值（前端计算传入；正数盘盈、负数盘亏）")
    private BigDecimal profitLossAmount;

    @ApiModelProperty("处置方式 1报废 2调拨 3出售 4捐赠 5投资出租 6置换")
    private Integer disposeMethod;

    @ApiModelProperty("处置原因 1长期闲置 2资产老化 3资产报废 4其他")
    private Integer disposeReason;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("资产分类id（档案首个末级分类带出可改；须是该档案挂载的分类）")
    private Long categoryId;
}
