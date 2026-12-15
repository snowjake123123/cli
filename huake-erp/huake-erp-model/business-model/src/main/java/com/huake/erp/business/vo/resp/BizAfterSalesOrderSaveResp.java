package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 售后服务单-详情数据
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Data
@ToString
@ApiModel(value = "bizAfterSalesOrderSaveResp", description = "售后服务单-详情数据")
public class BizAfterSalesOrderSaveResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 4871071706954848325L;

    @ApiModelProperty("售后服务单ID")
    private Long id;

    @ApiModelProperty("售后服务单编码")
    private String orderCode;

    @ApiModelProperty("聊天群组id")
    private Long chatGroupId;
}

