package com.huake.erp.business.entity;


import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 工厂发货单产品与包裹关联表(BizFactoryInvoiceParcelGroupRelation)实体类
 *
 * @author kimi
 * @since 2024-07-02
 **/
@Setter
@Getter
@ToString
@TableName(value = "biz_factory_invoice_parcel_group_relation")
@ApiModel(value = "BizFactoryInvoiceParcelGroupRelation", description = "工厂发货单产品与包裹组关联表-实体类")
public class BizFactoryInvoiceParcelGroupRelation implements Serializable {

    @Serial
    private static final long serialVersionUID = -52707804724762626L;
    /**
     * 包裹id
     */
    @ApiModelProperty("包裹组id")
    private Long parcelGroupId;
    /**
     * 拣配包装单产品关联id
     */
    @ApiModelProperty("工厂发货单产品关联id")
    private Long receiptProductId;
    /**
     * 打包数量
     */
    @ApiModelProperty("打包数量")
    private BigDecimal packingNum;

    @TableField(exist = false)
    private String pdCode;

    /**
     * skuId
     */
    @ApiModelProperty("skuId")
    @TableField(exist = false)
    private Long skuPdId;

    /**
     * 工厂发货单id
     */
    @ApiModelProperty("工厂发货单id")
    @TableField(exist = false)
    private Long noticeId;

    @ApiModelProperty("产品中文名称")
    @TableField(exist = false)
    private String pdCnName;

    @ApiModelProperty("产品包装快照id")
    private String packageSnapshotId;

    @ApiModelProperty("产品包装数量")
    @TableField(exist = false)
    private BigDecimal packageCount;

    @ApiModelProperty("产品包装单位")
    @TableField(exist = false)
    private String packageUnit;

}
