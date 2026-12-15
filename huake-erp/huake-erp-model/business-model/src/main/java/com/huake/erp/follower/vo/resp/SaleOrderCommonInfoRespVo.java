package com.huake.erp.follower.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "SaleOrderCommonInfoRespVo")
public class SaleOrderCommonInfoRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    private Long orderId;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("制单人ID")
    private Long preparedBy;

    @ApiModelProperty("部门id")
    private Long deptId;

}
