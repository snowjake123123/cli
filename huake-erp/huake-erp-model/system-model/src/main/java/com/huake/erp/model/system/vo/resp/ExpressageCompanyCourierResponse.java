package com.huake.erp.model.system.vo.resp;

import com.kuaidi100.sdk.response.QueryTrackData;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * @author jiangzc
 * @since 2025-05-14
 */

@Getter
@Setter
@ToString
public class ExpressageCompanyCourierResponse {

    @ApiModelProperty("快递单号")
    private String nu;

    @ApiModelProperty("快递公司编码")
    private String companyCode;

    @ApiModelProperty("快递公司")
    private String companyCnName;

    @ApiModelProperty("快递状态")
    private String status;

    @ApiModelProperty("起点")
    private String from;

    @ApiModelProperty("终点")
    private String to;

    @ApiModelProperty("快递员名称")
    private String courierName;

    @ApiModelProperty("快递员电话")
    private String courierPhone;

    @ApiModelProperty("签收时间")
    private String signTime;

    @ApiModelProperty("物流轨迹")
    private List<QueryTrackData> tracks;

    @ApiModelProperty("提示信息")
    private String message;
}
