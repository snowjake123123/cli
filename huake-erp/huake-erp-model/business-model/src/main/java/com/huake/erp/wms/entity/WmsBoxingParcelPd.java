package com.huake.erp.wms.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 装箱单产品包装表(WmsBoxingParcelPd)实体类
 *
 * @author jiangzc
 * @since 2024-03-21
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "wms_boxing_parcel_pd")
@ApiModel(value = "WmsBoxingParcelPd", description = "装箱单产品包装表-实体类")
public class WmsBoxingParcelPd {

    /**
     * 合同id
     */
    @ApiModelProperty("主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 合同id
     */
    @ApiModelProperty("装箱单id")
    private Long boxingId;
    /**
     * 单据编号
     */
    @ApiModelProperty("拣配包装单id")
    private Long packingId;

    @ApiModelProperty("包裹id")
    private Long parcelGroupId;

    @ApiModelProperty("包裹编码")
    private String parcelGroupCode;

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    @ApiModelProperty("产品英文名称")
    private String pdEnName;

    @ApiModelProperty("产品海关编码")
    private String customsCode;

    /**
     * 打包数量
     */
    @ApiModelProperty("包装数量")
    private BigDecimal packingNum;

    @ApiModelProperty("产品净重")
    private BigDecimal pdNetWeight;
    /**
     * 包装毛重
     */
    @ApiModelProperty("包装毛重")
    private BigDecimal grossWeight;

    /**
     * 包装单位
     */
    @ApiModelProperty("包装单位")
    private String parcelGroupUnitName;
    /**
     * 长
     */
    @ApiModelProperty("长")
    private BigDecimal length;
    /**
     * 宽
     */
    @ApiModelProperty("宽")
    private BigDecimal width;
    /**
     * 高
     */
    @ApiModelProperty("高")
    private BigDecimal height;
    /**
     * 体积
     */
    @ApiModelProperty("体积")
    private String volume;


}
