package com.huake.erp.bp.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 承运商档案基础信息视图
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-02
 */
@Getter
@Setter
@ToString
@ApiModel(value = "BpCarrierArchivesBaseVo", description = "承运商档案基础信息视图")
public class BpCarrierArchivesBaseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8668049750842967324L;

    @ApiModelProperty(value = "承运商编码")
    private String carrierCode;

    @ApiModelProperty(value = "承运商名称")
    @NotNull
    private String carrierName;

    @ApiModelProperty("分管人id")
    private List<Long> chargeUserIds;

    @ApiModelProperty("承运商分类id")
    private List<Long> categoryIds;

    @ApiModelProperty(value = "承运商简称")
    private String carrierShortName;

    @ApiModelProperty(value = "承运商等级")
    private Integer carrierLevel;

    @ApiModelProperty(value = "公司网址")
    private String carrierWebsite;

    @ApiModelProperty(value = "客服总机")
    private String serviceTelephone;

    @ApiModelProperty(value = "启用禁用  0启用 1禁用")
    private Integer status;

    @ApiModelProperty(value = "组织机构id")
    private Long orgId;

    @ApiModelProperty("创建人姓名")
    private String createName;

}
