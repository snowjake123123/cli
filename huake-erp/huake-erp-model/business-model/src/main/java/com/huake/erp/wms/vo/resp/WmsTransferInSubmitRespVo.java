package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 调拨入库提交响应
 *
 * @author sunxk
 * @since 2026-08-10
 */
@Getter
@Setter
@ToString
@ApiModel(value = "WmsTransferInSubmitRespVo", description = "调拨入库提交响应")
public class WmsTransferInSubmitRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("调拨入库单 ID")
    private Long inOrderId;

    @ApiModelProperty("本次库存生效操作 ID，只用于当前响应和故障追踪，不写入调拨入库业务表")
    private String operationId;

    @ApiModelProperty("当前库存生效处理状态")
    private Integer status;

    @ApiModelProperty("按 sourceLineKey 返回本次结果，禁止按数组下标匹配")
    private List<WmsTransferInSubmitItemRespVo> items;

}
