package com.huake.erp.asset.vo.req;

import com.huake.erp.model.system.vo.req.BizFileReq;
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
 * 资产采购单新增/修改/提交入参（暂存不校验必填，提交时由服务端按 TDD「应用层必填规则」全量校验）
 * <p>
 * 头表字段在 {@link AssetPurchaseOrderBaseVo}，明细行在 details，前端按这两层传参。
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetPurchaseOrderReqVo", description = "资产采购单新增/修改/提交入参")
public class AssetPurchaseOrderReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "头表信息", required = true)
    @NotNull
    @Valid
    private AssetPurchaseOrderBaseVo base = new AssetPurchaseOrderBaseVo();

    @ApiModelProperty("明细行集合")
    @Valid
    private List<AssetPurchaseDetailReqVo> details;

    @ApiModelProperty("采购附件（objType=205，单个）")
    @Valid
    private BizFileReq fileReq;
}
