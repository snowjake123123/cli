package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 付款单列表用户信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-31
 */
@Getter
@Setter
@ToString
@ApiModel("付款单列表用户信息响应实体类")
public class FmsPaymentBillUserInfoVo implements Serializable {
    private static final long serialVersionUID = -256997078835573721L;

    @ApiModelProperty("用户id")
    private Long userId;

    @ApiModelProperty("用户姓名")
    private String userName;

}
