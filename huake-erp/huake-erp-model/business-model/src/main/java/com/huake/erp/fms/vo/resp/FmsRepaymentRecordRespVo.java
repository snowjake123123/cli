package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 还款记录信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-14
 */
@Getter
@Setter
@ToString
@ApiModel("还款记录信息响应实体类")
public class FmsRepaymentRecordRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -8224373401605649598L;

    @ApiModelProperty("关联单据")
    private String billCode;

    @ApiModelProperty("单据类型")
    private Integer billType;

    @ApiModelProperty("金额")
    private BigDecimal amount;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("关联单据制单人")
    private String createName;

    @ApiModelProperty("备注")
    private String remark;

}
