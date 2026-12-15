package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 锁单参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-26
 */
@Getter
@Setter
@ToString
@ApiModel("锁单参数实体类")
public class BizOrderLockReqVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -6705835642628713502L;

    @ApiModelProperty("单据id")
    @NotNull(message = "{NotNull.BizOrderLockReqVo.billId}")
    private Long billId;
    /**
     * see BizSourceBillTypeEnum
     */
    @ApiModelProperty("单据类型")
    @NotNull(message = "{NotNull.BizOrderLockReqVo.billType}")
    private Integer billType;

    @ApiModelProperty("制单人")
    @NotNull(message = "{NotNull.BizOrderLockReqVo.createBy}")
    private Long createBy;

    @ApiModelProperty("锁单时间 单位：秒")
    private Long seconds;

}
