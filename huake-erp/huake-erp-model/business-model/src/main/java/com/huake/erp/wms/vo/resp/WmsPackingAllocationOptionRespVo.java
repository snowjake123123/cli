package com.huake.erp.wms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 拣配包装手工分配级联选项。
 *
 * <p>仓库、仓位、系统批次层级只返回本级及父级定位字段；外部批次层级复用候选口径，
 * 额外带出效期与可分配量，供前端选中后直接填充分配行。</p>
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("拣配包装手工分配级联选项")
public class WmsPackingAllocationOptionRespVo {

    /**
     * 选项层级。
     */
    @ApiModelProperty("选项层级：WAREHOUSE、POSITION、SYSTEM_BATCH、EXTERNAL_BATCH")
    private String optionType;

    /**
     * SKU 产品 ID，仅外部批次层级返回。
     */
    @ApiModelProperty("SKU 产品 ID，仅外部批次层级返回，保存明细回传")
    private Long skuPdId;

    /**
     * 请求内稳定行键，仅外部批次层级返回。
     */
    @ApiModelProperty("请求内行键，仅外部批次层级返回，保存时原样回传")
    private String lineKey;

    /**
     * 仓库 ID。
     */
    @ApiModelProperty("仓库 ID，仓库层级为本级，其余层级为父级定位")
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
     * 仓位 ID。
     */
    @ApiModelProperty("仓位 ID，仓位层级为本级，仓库层级为空")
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
     * 系统批次号，批次管理关闭时为空。
     */
    @ApiModelProperty("系统批次号，仅系统批次及外部批次层级返回；空值表示无系统批次")
    private String systemBatchNo;

    /**
     * 外部批次号，批次管理关闭时为空。
     */
    @ApiModelProperty("外部批次号，仅外部批次层级返回")
    private String externalBatchNo;

    /**
     * 外部批次 ID，仅外部批次层级返回；空外部批次返回 -99，批次关闭时为空。
     */
    @ApiModelProperty("外部批次 ID，仅外部批次层级返回；空外部批次返回 -99，批次关闭时为空")
    private Long externalBatchId;

    /**
     * 生产日期，批次管理关闭时为空。
     */
    @ApiModelProperty("生产日期，仅外部批次层级返回")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate productionDate;

    /**
     * 失效日期，批次管理关闭时为空。
     */
    @ApiModelProperty("失效日期，仅外部批次层级返回")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate expiryDate;

    /**
     * 剩余有效天数，批次管理关闭时为空。
     */
    @ApiModelProperty("剩余有效天数，仅外部批次层级返回")
    private Integer remainingDays;

    /**
     * 效期状态，批次管理关闭时为空。
     */
    @ApiModelProperty("效期状态：1 正常、2 已过期、-99 空，仅外部批次层级返回")
    private Integer expiryStatus;

    /**
     * 当前包装单该 SKU 在本货源的未拣分配量。
     */
    @ApiModelProperty("当前包装单该 SKU 在本货源的未拣分配量，仅外部批次层级返回")
    private BigDecimal currentAllocationQty;

    /**
     * 本次分配数量上限。
     */
    @ApiModelProperty("本次分配数量上限（未拣分配加实时可新增量），仅外部批次层级返回")
    private BigDecimal maxTargetAllocationQty;

}
