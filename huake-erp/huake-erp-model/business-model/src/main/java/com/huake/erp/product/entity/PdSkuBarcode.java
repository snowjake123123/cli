package com.huake.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 产品 SKU 条码主数据。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@Setter
@TableName("pd_sku_barcode")
public class PdSkuBarcode extends BaseModel {

    /**
     * 主键
     */
    @TableId(value = "barcode_id", type = IdType.ASSIGN_ID)
    private Long barcodeId;

    /**
     * 组织ID
     */
    private Long orgId;

    /**
     * 产品ID
     */
    private Long pdId;

    /**
     * SKU产品ID
     */
    private Long skuPdId;

    /**
     * 包装规格ID
     */
    private Long packageId;

    /**
     * 组织内全生命周期不可复用条码
     */
    private String barcode;

    /**
     * 码制：1 EAN-13，2 ITF-14，3 CODE128
     */
    private Integer symbology;

    /**
     * 来源：1 厂家条码，2 系统生成
     */
    private Integer sourceType;

    /**
     * 状态：0 启用，1 停用
     */
    private Integer status;

    /**
     * 是否为当前SKU启用主条码
     */
    private Integer isPrimary;

    /**
     * 当前SKU活动主码唯一键，非主码为空
     */
    private String primaryGuardKey;

    /**
     * 条码维护说明，最多100字符
     */
    private String remark;

    /**
     * 停用原因
     */
    private String disabledReason;

    /**
     * 停用人ID
     */
    private Long disabledBy;

    /**
     * 停用时间
     */
    private Date disabledAt;
}
