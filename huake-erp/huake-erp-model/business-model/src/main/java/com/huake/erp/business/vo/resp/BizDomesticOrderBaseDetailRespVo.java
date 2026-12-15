package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;


/**
 * @author jiangzc
 * @since 2023-03-13
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("内销订单基础信息详情反参实体类")
public class BizDomesticOrderBaseDetailRespVo extends BizDomesticOrderBase {

    @Serial
    private static final long serialVersionUID = -1086885869051630933L;

    @ApiModelProperty(name = "审核状态")
    private Integer processStatus;

    @ApiModelProperty(value = "订单金额大写")
    private String totalOrderAmountInWords;

    @ApiModelProperty(value = "附件信息")
    private List<BizFileResp> files;

    @ApiModelProperty("结算方式id")
    private Long clearingFormId;

    @ApiModelProperty("结算方式名称")
    private String clearingFormName;

    @ApiModelProperty("协作人")
    private String cooperationName;

    @ApiModelProperty("跟单员")
    private String followerName;
    /**
     * 币别符号
     */
    @ApiModelProperty(value = "币别符号")
    private String currencySymbol;
}
