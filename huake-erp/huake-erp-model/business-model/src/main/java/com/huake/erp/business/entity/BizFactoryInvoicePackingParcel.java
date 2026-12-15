package com.huake.erp.business.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 工厂发货单包裹信息表(BizFactoryInvoicePackingParcelGroup)实体类
 *
 * @author kimi
 * @since 2024-07-02
 **/
@Setter
@Getter
@ToString
@TableName(value = "biz_factory_invoice_packing_parcel")
@ApiModel(value = "BizFactoryInvoicePackingParcel", description = "工厂发货单包裹信息表-实体类")
public class BizFactoryInvoicePackingParcel implements Serializable {

    @Serial
    private static final long serialVersionUID = -3053774818554269110L;

    @TableId(value = "parcel_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long parcelId;

    @ApiModelProperty("包裹组id")
    private Long parcelGroupId;

    @ApiModelProperty("包裹编码")
    private String parcelCode;
}
