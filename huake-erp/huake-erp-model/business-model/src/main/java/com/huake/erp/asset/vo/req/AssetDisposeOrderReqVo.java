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
 * 资产处置单新增/修改/提交入参（暂存只校制单人，提交时由服务端按 TDD「应用层必填规则」全量校验）
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetDisposeOrderReqVo", description = "资产处置单新增/修改/提交入参")
public class AssetDisposeOrderReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "头表信息", required = true)
    @NotNull
    @Valid
    private AssetDisposeOrderBaseVo base = new AssetDisposeOrderBaseVo();

    @ApiModelProperty("明细行集合")
    @Valid
    private List<AssetDisposeDetailReqVo> details;

    @ApiModelProperty("处置附件（objType=208，可多个）")
    @Valid
    private BizFileReq fileReq;
}
