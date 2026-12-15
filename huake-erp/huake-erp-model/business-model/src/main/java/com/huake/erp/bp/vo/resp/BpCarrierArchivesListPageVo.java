package com.huake.erp.bp.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 承运商列表响应视图类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-02
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("承运商列表响应视图类")
public class BpCarrierArchivesListPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1964686613010989719L;

    @ApiModelProperty("承运商id；主键id")
    private Long carrierId;

    @ApiModelProperty("承运商编码")
    private String carrierCode;

    @ApiModelProperty("承运商分类名称，以 , 分隔")
    private String categoryName;

    @ApiModelProperty("承运商名称")
    private String carrierName;

    @ApiModelProperty("承运商简称")
    private String carrierShortName;

    @ApiModelProperty("承运商等级;5为五颗星，4为四颗星，3为三颗星，2为两颗星，1为一颗星")
    private Integer carrierLevel;

    @ApiModelProperty("承运商官网")
    private String carrierWebsite;

    @ApiModelProperty("客服总机")
    private String serviceTelephone;

    @ApiModelProperty("默认联系人")
    private String defaultContact;

    @ApiModelProperty("固定座机")
    private String contactTelephone;

    @ApiModelProperty("联系电话")
    private String contactMobilePhone;

    @ApiModelProperty("分类名称")
    private List<String> categoryNames;

    @ApiModelProperty("分管人名称，多个以 ‘,’ 分隔")
    private String chargeUserName;


}
