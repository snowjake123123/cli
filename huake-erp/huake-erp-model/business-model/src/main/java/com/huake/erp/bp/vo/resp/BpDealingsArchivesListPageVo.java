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
 * 服务商列表响应视图类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-02
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("服务商列表响应视图类")
public class BpDealingsArchivesListPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6906921037694164680L;

    @ApiModelProperty("服务商id；主键id")
    private Long dealingsId;

    @ApiModelProperty("服务商编码")
    private String dealingsCode;

    @ApiModelProperty("服务商分类名称，以 , 分隔")
    private String categoryName;

    @ApiModelProperty("服务商名称")
    private String dealingsName;

    @ApiModelProperty("服务商等级;5为五颗星，4为四颗星，3为三颗星，2为两颗星，1为一颗星")
    private Integer dealingsLevel;

    @ApiModelProperty("服务商官网")
    private String dealingsWebsite;

    @ApiModelProperty("默认联系人")
    private String defaultContact;

    @ApiModelProperty("联系电话")
    private String contactMobilePhone;

    @ApiModelProperty("分类id")
    private List<Long> categoryIds;

    @ApiModelProperty("分类名称")
    private List<String> categoryNames;

    @ApiModelProperty("分管人id")
    private List<Long> chargeUserIds;

    @ApiModelProperty("分管人姓名集合")
    private List<String> chargeUserNames;

    @ApiModelProperty("分管人名称，多个以 ‘,’ 分隔")
    private String chargeUserName;

}
