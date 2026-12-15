package com.huake.erp.crm.vo.resp.app;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 异动单常规客户数据返回
 *
 * @author heyangyang
 * @since 2024-01-26
 */

@Getter
@Setter
@ApiModel(value = "CustomerNormalAppPageRespVo", description = "客户常规返回数据")
public class CustomerNormalAppPageRespVo extends CrmCustomerBaseAppRespVo implements Serializable {

    /**
     * 分管人用户集合
     */
    @ApiModelProperty("分管人名称")
    private String chargeUserName;

    /**
     * 释放日期
     */
    @ApiModelProperty("释放日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date releaseDate;

    /**
     * 联系时间
     */
    @ApiModelProperty("联系时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date contactTime;

}
