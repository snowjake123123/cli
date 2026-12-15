package com.huake.erp.wms.vo.resp;

import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 拣配包装单相关产品信息响应实体类
 *
 * @author jiangzc
 * @since 2023-04-28
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("拣配包装单相关产品信息反参")
public class WmsPackingProductResp extends WmsPackingProductBaseResp implements Serializable {

    @Serial
    private static final long serialVersionUID = -6814323855461119967L;
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    private Long packingProductId;
    /**
     * 包装单id
     */
    @ApiModelProperty("包装单id")
    private Long packingId;

    /**
     * 打包状态 已打包、部分打包 、未打包
     */
    @ApiModelProperty("打包状态 0 未打包、1 部分打包 、2 已打包")
    private Integer packingStatus;
    /**
     * 包裹编号
     */
    @ApiModelProperty("包裹编号")
    private String parcelCode;

//    /**
//     * 仓库名称
//     */
//    @ApiModelProperty("仓库名称")
//    private String warehouseNames;
//    /**
//     * 仓位信息
//     */
//    @ApiModelProperty("仓位信息")
//    private String positionInfos;

    @ApiModelProperty("skuPdIds")
    private List<Long> skuPdIds;

    @ApiModelProperty("收款状态")
    private Integer receiptStatus;

    @ApiModelProperty(value = "工厂直发数量")
    @NoFormatBigDecimal
    private BigDecimal directDeliveryNum;

    @ApiModelProperty(value = "非工厂直发数量")
    @NoFormatBigDecimal
    private BigDecimal nonDirectDeliveryNum;

    @ApiModelProperty(name = "产品包装快照id")
    private Long packageSnapshotId;

    @ApiModelProperty(value = "内装数量")
    private BigDecimal packageCount;

    @ApiModelProperty(value = "包装单位")
    private String packageUnit;
}
