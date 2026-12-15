package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 调拨入库落位明细项：一个来源批次落到一个目的仓位
 *
 * @author sunxk
 * @since 2026-08-10
 */
@Getter
@Setter
@ToString
@ApiModel(value = "WmsTransferInPlacementItemRespVo", description = "调拨入库落位明细项")
public class WmsTransferInPlacementItemRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ERP wms_transfer_in_product_detail.id，新增草稿前为空；不是 WMS 主键
     */
    @ApiModelProperty("ERP wms_transfer_in_product_detail.id，新增草稿前为空；不是 WMS 主键")
    private Long placementId;

    /**
     * 目的仓库 ID；固定等于单头目的仓库
     */
    @ApiModelProperty("目的仓库 ID；固定等于单头目的仓库")
    private Long warehouseId;

    /**
     * 目的仓库名称
     */
    @ApiModelProperty("目的仓库名称")
    private String warehouseName;

    /**
     * 目的仓位 ID；未启用仓位管理时为 0
     */
    @ApiModelProperty("目的仓位 ID；未启用仓位管理时为 0")
    private Long positionId;

    /**
     * 目的仓位编码
     */
    @ApiModelProperty("目的仓位编码")
    private String positionCode;

    /**
     * 仓位所属区域 ID，只读回显
     */
    @ApiModelProperty("仓位所属区域 ID，只读回显")
    private Long warehouseAreaId;

    /**
     * 仓位所属区域名称，只读回显
     */
    @ApiModelProperty("仓位所属区域名称，只读回显")
    private String warehouseAreaName;

    /**
     * 仓位所属货架 ID，只读回显
     */
    @ApiModelProperty("仓位所属货架 ID，只读回显")
    private Long warehouseShelfId;

    /**
     * 仓位所属货架名称，只读回显
     */
    @ApiModelProperty("仓位所属货架名称，只读回显")
    private String warehouseShelfName;

    /**
     * 当前来源批次落到该仓位的草稿数量
     */
    @ApiModelProperty("当前来源批次落到该仓位的草稿数量")
    private BigDecimal quantity;

    /**
     * 来源系统批次号只读快照；批次开关关闭时为 null
     */
    @ApiModelProperty("来源系统批次号只读快照；批次开关关闭时为 null")
    private String systemBatchNo;

    /**
     * 来源外部批次号只读快照；批次开关关闭时为 null
     */
    @ApiModelProperty("来源外部批次号只读快照；批次开关关闭时为 null")
    private String externalBatchNo;

    /**
     * 生产日期只读回显；按来源行在途外部批次效期快照回填，来源无外部批次或未维护时为 null
     */
    @ApiModelProperty("生产日期只读回显；按来源行在途外部批次效期快照回填，来源无外部批次或未维护时为 null")
    private LocalDate productionDate;

    /**
     * 失效日期只读回显；按来源行在途外部批次效期快照回填，来源无外部批次或未维护时为 null
     */
    @ApiModelProperty("失效日期只读回显；按来源行在途外部批次效期快照回填，来源无外部批次或未维护时为 null")
    private LocalDate expiryDate;

    /**
     * 仓位当前可用；仓位已停用或删除时为 false，重新保存或提交必须重选
     */
    @ApiModelProperty("仓位当前可用；仓位已停用或删除时为 false，重新保存或提交必须重选")
    private Boolean positionAvailableFlag;

}
