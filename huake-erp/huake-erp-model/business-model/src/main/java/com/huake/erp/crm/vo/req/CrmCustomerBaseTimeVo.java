package com.huake.erp.crm.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 客户时间修改类
 *
 * @author heyangyang
 * @since 2023-08-02
 */
@Getter
@Setter
public class CrmCustomerBaseTimeVo implements Serializable {
    /**
     * 联系时间
     */
    @ApiModelProperty("联系时间")
    @JsonFormat(pattern = "yyyy-MM-dd hh:mm", timezone = "GMT+8")
    private Date contactTime;

    /**
     * 计算的联系时间
     */
    @ApiModelProperty("计算的联系时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date calculatedContactTime;

    /**
     * 成交时间
     */
    @ApiModelProperty("成交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date dealTime;

    /**
     * 计算的成交时间
     */
    @ApiModelProperty("计算的成交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date calculatedDealTime;
}
