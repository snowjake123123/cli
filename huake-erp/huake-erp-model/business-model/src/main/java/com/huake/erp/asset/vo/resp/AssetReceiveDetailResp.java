package com.huake.erp.asset.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 资产领用单明细行响应
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetReceiveDetailResp", description = "资产领用单明细行响应")
public class AssetReceiveDetailResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("明细行id")
    private Long receiveDetailId;

    @ApiModelProperty("资产档案id")
    private Long assetId;

    @ApiModelProperty("资产编码快照")
    private String assetCode;

    @ApiModelProperty("资产名称快照")
    private String assetName;

    @ApiModelProperty("规格型号快照")
    private String specModel;

    @ApiModelProperty("库存数量快照（一物一卡=1，只读）")
    private Integer stockQty;

    @ApiModelProperty("领用数量（只读=1）")
    private Integer receiveNum;

    @ApiModelProperty("累计已归还数量（归还单审核通过逐件回写）")
    private Integer returnedNum;

    @ApiModelProperty("存放地点（审核通过写入档案）")
    private String location;

    @ApiModelProperty("资产分类id（前端选择，默认取档案首个末级分类）")
    private Long categoryId;

    @ApiModelProperty("资产分类名称，只显示末级分类（不拼父级路径）")
    private String categoryName;
}
