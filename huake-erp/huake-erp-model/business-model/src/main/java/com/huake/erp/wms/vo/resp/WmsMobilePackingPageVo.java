package com.huake.erp.wms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 拣配包装单分页查询反参
 *
 * @author jiangzc
 * @since 2023-04-26
 */
@Setter
@Getter
@ToString
@ApiModel("拣配包装单分页查询反参")
public class WmsMobilePackingPageVo {

    @ApiModelProperty("id")
    private Long packingId;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据状态 1 未完成 2执行中 3已完成 4已作废")
    private Integer billStatus;

    @ApiModelProperty("包裹数量")
    private Integer parcelCount;

    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    @ApiModelProperty("销售单号")
    private String saleOrderCode;

    @ApiModelProperty("源单类型")
    private String purchaseTypeName = "出运计划单";

    @ApiModelProperty("检验状态 0 跳过检验、1 免检、2 未检验、3 已送检、4 已检验")
    private Integer checkStatus;

    @ApiModelProperty("包装状态")
    private Integer packingStatus;

    @ApiModelProperty("订单备注")
    private String remark;

    @ApiModelProperty(value = "冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

}
