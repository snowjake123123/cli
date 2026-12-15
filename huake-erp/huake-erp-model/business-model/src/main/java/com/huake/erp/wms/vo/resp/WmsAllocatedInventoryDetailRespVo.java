package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 库存分配仓库仓位批次明细。
 *
 * @author kimi0614
 * @since 2026-08-11
 */
@Getter
@Setter
@ApiModel("库存分配仓库仓位批次明细")
public class WmsAllocatedInventoryDetailRespVo {

    @ApiModelProperty("仓库类型")
    private Integer warehouseType;
    @ApiModelProperty("仓库 ID")
    private Long warehouseId;
    @ApiModelProperty("仓库名称")
    private String warehouseName;
    @ApiModelProperty("仓位 ID")
    private Long positionId;
    @ApiModelProperty("仓位编码")
    private String positionCode;
    @ApiModelProperty("仓位名称")
    private String positionName;
    @ApiModelProperty("系统批次号")
    private String systemBatchNo;
    @ApiModelProperty("系统批次来源类型")
    private Integer systemBatchType;
    @ApiModelProperty("外部批次号")
    private String externalBatchNo;
    @ApiModelProperty("生产日期")
    private LocalDate productionDate;
    @ApiModelProperty("失效日期")
    private LocalDate expiryDate;
    @ApiModelProperty("剩余有效天数")
    private Integer remainingDays;
    @ApiModelProperty("效期状态: 1 正常 2 已过期 -99 空")
    private Integer expiryStatus;
    @ApiModelProperty("本次分配数量")
    private BigDecimal allocatedQuantity;
    @ApiModelProperty("退货数量（供应退货批次本次退货数量，仅退货出库弹窗填充，其余出口为空）")
    private BigDecimal returnQuantity;

    /**
     * 获取效期状态。
     *
     * <p>WMS 内部未知状态 3 及空值统一转换为前端空值哨兵 -99 返回，其余状态原样输出；
     * Lombok 对已手写的 getter 不再重复生成，各出口序列化时自动生效。</p>
     *
     * @return 效期状态，未知或空返回 -99
     */
    public Integer getExpiryStatus() {
        // 未知状态 3 或效期未录入（null）时，对前端输出空值哨兵 -99，与前端空值筛选口径保持一致
        return expiryStatus == null || Integer.valueOf(3).equals(expiryStatus) ? -99 : expiryStatus;
    }
}
