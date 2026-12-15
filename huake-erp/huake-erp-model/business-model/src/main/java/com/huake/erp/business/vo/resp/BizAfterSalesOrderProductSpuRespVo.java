package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-06-08
 */

@Data
@ApiModel(value = "BizAfterSalesOrderProductSpuVO", description = "售后单产品SPU关联快照VO")
public class BizAfterSalesOrderProductSpuRespVo {

    @ApiModelProperty(value = "主键ID")
    private Long id;

    @ApiModelProperty(value = "售后单ID")
    private Long billId;

    @ApiModelProperty(value = "来源单据ID")
    private Long sourceBillId;

    @ApiModelProperty(value = "来源单据类型")
    private Integer sourceBillType;

    @ApiModelProperty(value = "来源单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sourceBillDate;

    @ApiModelProperty(value = "订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty(value = "赠品数量")
    private BigDecimal giveawayCount;

    @ApiModelProperty(value = "已发运数量")
    private BigDecimal sentCount;

    @ApiModelProperty(value = "排序")
    private Integer sort;

    @ApiModelProperty(value = "来源")
    private Integer source;

    @ApiModelProperty(value = "产品缩略图")
    private String pdMainPath;

    // ===================== 以下是 SPU 快照表字段 =====================
    @ApiModelProperty(value = "SPU快照ID")
    private Long spuSnapshotId;

    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "产品中文名称")
    private String pdCnName;

    @ApiModelProperty(value = "产品英文名称")
    private String pdEnName;

    @ApiModelProperty(value = "规格中文名称")
    private String specsCnName;

    @ApiModelProperty(value = "规格英文名称")
    private String specsEnName;

    @ApiModelProperty(value = "产品中文型号")
    private String pdCnModel;

    @ApiModelProperty(value = "产品英文型号")
    private String pdEnModel;

    @ApiModelProperty(value = "计量单位中文名称")
    private String meterUnitName;

    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    @ApiModelProperty(value = "计量单位符号")
    private String meterUnitSymbol;

    @ApiModelProperty(value = "保质期")
    private Integer sellByDate;

    @ApiModelProperty(value = "质保截止日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date warrantyDeadline;

    @ApiModelProperty(value = "品牌ID")
    private List<BizAfterSalesOrderProductSkuRespVo> skuItemList;

}
