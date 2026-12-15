package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.crm.entity.CrmCustomerTag;
import com.huake.erp.model.base.vo.BaseVo;
import com.huake.erp.user.entity.SysDept;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2022-12-23
 */

@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmCustomerPoolPageVo", description = "客户池列表返回实体类")
public class CrmCustomerPoolPageVo extends BaseVo {
    @ApiModelProperty("客户Id")
    private Long customerId;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("国家")
    private String countryName;

    @ApiModelProperty("国家英文名称")
    private String countryNameEn;

    @ApiModelProperty("客户来源名称")
    private String customerSourceName;

    @ApiModelProperty("跟进状态")
    private String traceStatus;

    @ApiModelProperty("跟进状态名称")
    private String traceStatusName;

    @ApiModelProperty("客户等级")
    private Integer customerLevel;

    @ApiModelProperty("客户类型id")
    private String customerType;

    @ApiModelProperty("客户类型")
    private String customerTypeName;

    @ApiModelProperty("业务类型id")
    private Long businessType;

    @ApiModelProperty("业务类型")
    private String businessTypeName;

    @ApiModelProperty("联系时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date contactTime;

    @ApiModelProperty("关注产品")
    private String focusProduct;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("是否监管客户:0：非监管 1：监管")
    private Boolean hasSupervise;

    @ApiModelProperty("是否红旗客户：0：非红旗客户 1:红旗客户")
    private Boolean hasRed;

    @ApiModelProperty("部门信息")
    private List<SysDept> deptList;

    @ApiModelProperty("成交状态")
    private String dealStatus;
    /**
     * 星级标签Code(字典值 sys_dict_data)
     */
    @ApiModelProperty("星级标签Code")
    private Integer starLevel;

    @ApiModelProperty("星级标签名称")
    private String starLevelName;

    @ApiModelProperty("客户标签集合")
    private List<CrmCustomerTag> customerTags;

    @ApiModelProperty("是否被收藏")
    private Boolean hasFavourite = false;
}
