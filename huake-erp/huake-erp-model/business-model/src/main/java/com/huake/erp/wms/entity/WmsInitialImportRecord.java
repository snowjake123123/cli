package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 期初库存导入行记录(WmsInitialImportRecord)实体类。
 * 久火期初导入（WMS 微服务链路）每合并行一条，行序号与期初收货请求 lineKey 一致。
 *
 * @author 杨海生
 * @since 2026-08-18
 */
@Setter
@Getter
@ToString
@TableName(value = "wms_initial_import_record")
@ApiModel(value = "WmsInitialImportRecord", description = "期初库存导入行记录-实体类")
public class WmsInitialImportRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long recordId;

    /**
     * 导入批次ID
     */
    @ApiModelProperty("导入批次ID")
    private Long batchId;

    /**
     * 批次内合并行序号，与期初收货请求 lineKey 一致
     */
    @ApiModelProperty("批次内合并行序号")
    private Integer lineSeq;

    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long pdId;

    /**
     * SKU产品id
     */
    @ApiModelProperty("SKU产品id")
    private Long skuPdId;

    /**
     * 仓库id
     */
    @ApiModelProperty("仓库id")
    private Long warehouseId;

    /**
     * 导入数量
     */
    @ApiModelProperty("导入数量")
    private BigDecimal importQuantity;

    /**
     * 入库单价
     */
    @ApiModelProperty("入库单价")
    private BigDecimal unitPrice;

    /**
     * WMS生成的期初系统批次号(BB前缀)
     */
    @ApiModelProperty("期初系统批次号")
    private String systemBatchNo;

    /**
     * 删除标志: 0未删除 1已删除
     */
    @ApiModelProperty("删除标志: 0未删除 1已删除")
    private Integer deleteFlag;

    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    private Date createTime;

    /**
     * 更新人
     */
    @ApiModelProperty("更新人")
    private Long updateBy;

    /**
     * 创建人
     */
    @ApiModelProperty("创建人")
    private Long createBy;

    /**
     * 更新时间
     */
    @ApiModelProperty("更新时间")
    private Date updateTime;

    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
}
