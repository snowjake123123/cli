package com.huake.erp.asset.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 资产入库单明细行响应
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetEntryDetailResp", description = "资产入库单明细行响应")
public class AssetEntryDetailResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("明细行id")
    private Long entryDetailId;

    @ApiModelProperty("来源标准规格物品id")
    private Long standardItemId;

    @ApiModelProperty("标准品名")
    private String specName;

    @ApiModelProperty("资产名称")
    private String assetName;

    @ApiModelProperty("规格型号")
    private String specModel;

    @ApiModelProperty("采购数量（采购单带出，只读）")
    private Integer purchaseNum;

    @ApiModelProperty("入库数量")
    private Integer qty;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("单价")
    private BigDecimal price;

    @ApiModelProperty("入库总金额")
    private BigDecimal totalAmount;

    @ApiModelProperty("存放地点")
    private String location;

    @ApiModelProperty("对应采购明细id，非空=采购单生成行（不可增删改）")
    private Long purchaseDetailId;

    @ApiModelProperty("件级SN集合，按 seq 升序，中间未填的件为空字符串占位（按下标对位），末尾未填的件不返回；全未填时为空集合")
    private List<String> snList = new ArrayList<>();

    @ApiModelProperty("已生成档案id集合（审核通过后逐件建档，可用于判断是否已建档）")
    private List<Long> assetIds = new ArrayList<>();

    @ApiModelProperty("资产分类id集合")
    private List<Long> categoryIds = new ArrayList<>();

    @ApiModelProperty("资产分类名称，只显示末级分类（父子同挂时父级不展示），多分类以英文逗号分隔")
    private String categoryNames;
}
