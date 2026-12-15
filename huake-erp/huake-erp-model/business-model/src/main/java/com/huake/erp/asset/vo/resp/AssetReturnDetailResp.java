package com.huake.erp.asset.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 资产归还单明细行响应
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetReturnDetailResp", description = "资产归还单明细行响应")
public class AssetReturnDetailResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("明细行id")
    private Long returnDetailId;

    @ApiModelProperty("对应领用明细id（未关联领用单时为空，由审核通过回调按最近一张可还明细补匹配）")
    private Long receiveDetailId;

    @ApiModelProperty("资产档案id")
    private Long assetId;

    @ApiModelProperty("资产编码快照")
    private String assetCode;

    @ApiModelProperty("资产名称快照")
    private String assetName;

    @ApiModelProperty("规格型号快照")
    private String specModel;

    @ApiModelProperty("归还数量（只读=1）")
    private Integer returnNum;

    @ApiModelProperty("归还位置（审核通过写入档案存放地点）")
    private String returnPosition;

    @ApiModelProperty("验收结果 1正常 2损坏 3丢失")
    private Integer checkResult;

    @ApiModelProperty("资产分类id（前端选择，默认取档案首个末级分类）")
    private Long categoryId;

    @ApiModelProperty("资产分类名称，只显示末级分类（不拼父级路径）")
    private String categoryName;
}
