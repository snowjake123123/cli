package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 入库通知单列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-07
 */
@Getter
@Setter
@ToString
@ApiModel("入库通知单列表响应实体类")
public class BizArrivalWarnPageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1711850391171764948L;

    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("入库日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date storageDate;

    @ApiModelProperty("仓库Id")
    private Long warehouseId;

    @ApiModelProperty("仓库名称")
    private String warehouseName;

    @ApiModelProperty("销售订单编号")
    private String salesOrderCode;

    @ApiModelProperty("采购订单编号")
    private String purchaseOrderCode;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

    @ApiModelProperty("单据状态")
    private Integer billStatus;
}
