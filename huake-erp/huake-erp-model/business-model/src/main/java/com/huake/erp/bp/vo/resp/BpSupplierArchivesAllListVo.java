package com.huake.erp.bp.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 全部供货商及相关联系人响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-22
 */
@Getter
@Setter
@ToString
@ApiModel("全部供货商及相关联系人响应实体类")
public class BpSupplierArchivesAllListVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1508659574367303180L;

    @ApiModelProperty("供货商id；主键id")
    private Long supplierId;

    @ApiModelProperty("供货商编码")
    private String supplierCode;

    @ApiModelProperty("供货商名称")
    private String supplierName;

    @ApiModelProperty("付款条款")
    private Integer paymentClause;

    @ApiModelProperty(value = "付款日期(天)")
    private Integer paymentDateDay;

    @ApiModelProperty(value = "付款日期(月 0：上月 1：本月)")
    private Integer paymentDateMonth;

    @ApiModelProperty(value = "账期 天数")
    private Integer paymentDays;

    @ApiModelProperty("自定义条件")
    private String customizeCondition;

}
