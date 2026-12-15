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

/**
 * 资产领用单明细行入参
 * <p>
 * 一物一卡，领用数量恒为 1 且只读，故不接收 receiveNum；资产编码/名称/规格/库存数量由服务端按
 * {@code assetId} 从档案取快照，避免前端伪造快照绕过状态校验。资产分类取前端单值（未传时回退档案首个
 * 末级分类），保存时校验该分类确实是档案挂载的分类。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetReceiveDetailReqVo", description = "资产领用单明细行入参")
public class AssetReceiveDetailReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("明细行id，每次提交覆盖式重建，前端可原样带回也可能被后端重新生成")
    private Long receiveDetailId;

    @ApiModelProperty(value = "资产档案id（可选范围=在库）", required = true)
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.AssetReceiveDetailReqVo.assetId}")
    private Long assetId;

    @ApiModelProperty("存放地点（档案带出可改；审核通过写入档案存放地点）")
    private String location;

    @ApiModelProperty("资产分类id（档案首个末级分类带出可改；须是该档案挂载的分类）")
    private Long categoryId;
}
