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
 * 资产归还单明细行入参
 * <p>
 * 归还数量恒为 1 且只读，故不接收 returnNum；资产快照与领用明细归属由服务端按 {@code assetId}
 * 与头表关联领用单判定，暂存阶段不做任何数据校验（提交时统一按库里的行判）。资产分类取前端单值
 * （未传时回退档案首个末级分类），保存时校验该分类确实是档案挂载的分类。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetReturnDetailReqVo", description = "资产归还单明细行入参")
public class AssetReturnDetailReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("明细行id，每次提交覆盖式重建，前端可原样带回也可能被后端重新生成")
    private Long returnDetailId;

    @ApiModelProperty(value = "资产档案id（可选范围=在用）", required = true)
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.AssetReturnDetailReqVo.assetId}")
    private Long assetId;

    @ApiModelProperty("归还位置（档案当前存放地点带出可改；审核通过写入档案存放地点）")
    private String returnPosition;

    @ApiModelProperty("验收结果 1正常 2损坏 3丢失，不传按正常")
    private Integer checkResult;

    @ApiModelProperty("资产分类id（档案首个末级分类带出可改；须是该档案挂载的分类）")
    private Long categoryId;
}
