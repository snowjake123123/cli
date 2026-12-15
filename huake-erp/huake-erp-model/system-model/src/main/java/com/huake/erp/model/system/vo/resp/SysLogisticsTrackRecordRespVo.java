package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2025-09-04
 */
@Getter
@Setter
public class SysLogisticsTrackRecordRespVo implements Serializable {

    @ApiModelProperty("快递单号")
    private String numbers;

    @ApiModelProperty("快递单号长度")
    private Integer lengthPre;

    @ApiModelProperty("是否存在成功记录")
    private Boolean hasRecord;

    @ApiModelProperty("快递公司名称")
    private String name;

    @ApiModelProperty("三方平台名称")
    private String apiCallCompanyCode;

    @ApiModelProperty("快递公司编码")
    private String comCode;

    @ApiModelProperty("物流相关电话")
    private String phone;

}
