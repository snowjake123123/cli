package com.huake.erp.wms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 拣配包装分配物理货源明细。
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("拣配包装分配物理货源明细")
public class WmsPackingAllocationItemRespVo {

    /**
     * 请求内行键；批次开启时标识仓库、仓位和批次，关闭时标识仓库、仓位。
     * 历史非标准仓只读明细增加仓别前缀，不作为标准仓换配目标。
     */
    @ApiModelProperty("请求内行键；批次开启时标识物理货源，关闭时标识仓库、仓位范围")
    private String lineKey;

    /**
     * 实际仓库类型：1 标准仓、2 赠品仓、3 次品仓、4 直发仓；历史非标准仓仅供查看。
     */
    @ApiModelProperty("实际仓库类型：1 标准仓、2 赠品仓、3 次品仓、4 直发仓；历史非标准仓仅供查看")
    private Integer warehouseType;

    /**
     * 仓库 ID。
     */
    @ApiModelProperty("仓库 ID")
    private Long warehouseId;

    /**
     * 仓库编码。
     */
    @ApiModelProperty("仓库编码")
    private String warehouseCode;

    /**
     * 仓库名称。
     */
    @ApiModelProperty("仓库名称")
    private String warehouseName;

    /**
     * 仓位 ID，未启用仓位时为 0。
     */
    @ApiModelProperty("仓位 ID，未启用仓位时为 0")
    private Long positionId;

    /**
     * 仓位编码。
     */
    @ApiModelProperty("仓位编码")
    private String positionCode;

    /**
     * 仓位名称。
     */
    @ApiModelProperty("仓位名称")
    private String positionName;

    /**
     * 系统批次号，无批次库存为空。
     */
    @ApiModelProperty("系统批次号，无批次库存为空")
    private String systemBatchNo;

    /**
     * 外部批次号。
     */
    @ApiModelProperty("外部批次号")
    private String externalBatchNo;

    /**
     * 外部批次 ID，批次开启且无外部批次时为 -99，批次关闭时为空。
     */
    @ApiModelProperty("外部批次 ID，批次开启且无外部批次时为 -99，批次关闭时为空")
    private Long externalBatchId;

    /**
     * 生产日期。
     */
    @ApiModelProperty("生产日期")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate productionDate;

    /**
     * 失效日期。
     */
    @ApiModelProperty("失效日期")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate expiryDate;

    /**
     * 剩余有效天数，无失效日期为空。
     */
    @ApiModelProperty("剩余有效天数，无失效日期为空")
    private Integer remainingDays;

    /**
     * 效期状态：1 正常、2 已过期；批次开启时未知为 -99，批次关闭时为空。
     */
    @ApiModelProperty("效期状态：1 正常、2 已过期；批次开启时未知为 -99，批次关闭时为空")
    private Integer expiryStatus;

    /**
     * 本次分配数量上限（现有分配量加实时可新增量）；已提交或含历史非标准仓分配时为空。
     */
    @ApiModelProperty("本次分配数量上限（现有分配量加实时可新增量）")
    private BigDecimal maxTargetAllocationQty;

    /**
     * 分配数量，详情页签为当前已分配量，推荐结果为推荐分配量。
     */
    @ApiModelProperty("分配数量，详情页签为当前已分配量，推荐结果为推荐分配量")
    private BigDecimal allocationQty;

    /**
     * 分配备注。
     */
    @ApiModelProperty("分配备注")
    private String remark;

}
