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

import java.io.Serial;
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
@ApiModel(value = "CrmOpenPoolPageVo", description = "公海池列表返回实体类")
public class CrmOpenPoolPageVo extends BaseVo {

    @Serial
    private static final long serialVersionUID = -3806614231156112182L;

    @ApiModelProperty
    private Long id;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty("客户名称")
    private String customerName;

    /**
     * 客户简称
     */
    @ApiModelProperty("客户简称")
    private String customerShortName;

    @ApiModelProperty("国家")
    private String countryName;

    @ApiModelProperty("国家英文名称")
    private String countryNameEn;

    @ApiModelProperty("客户来源名称")
    private String customerSourceName;

    @ApiModelProperty("公海客户最后的分管人")
    private Long userId;

    @ApiModelProperty("公海客户最后的分管人")
    private String realName;

    @ApiModelProperty("部门信息")
    private List<SysDept> deptList;

    @ApiModelProperty("成交状态")
    private String dealStatus;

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
    /**
     * 星级标签Code(字典值 sys_dict_data)
     */
    @ApiModelProperty("星级标签Code")
    private Integer starLevel;

    @ApiModelProperty("星级标签名称")
    private String starLevelName;
    /**
     * 客户标签Id(辅助资料)
     */
    @ApiModelProperty("客户标签Id")
    private Long customerTag;

    @ApiModelProperty("客户标签名称")
    private String customerTagName;

    @ApiModelProperty("联系时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    private Date contactTime;

    @ApiModelProperty("释放日期")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    private Date releaseTime;

    @ApiModelProperty("释放原因")
    private String reason;

    @ApiModelProperty("是否监管客户:0：非监管 1：监管")
    private Boolean hasSupervise;

    @ApiModelProperty("是否红旗客户：0：非红旗客户 1:红旗客户")
    private Boolean hasRed;
    /**
     * 未联系天数
     */
    @ApiModelProperty("未联系天数 目前无数据")
    private Long daysNotContacted;

    /**
     * 关注产品(此处非具体产品) 多个逗号分隔
     */
    @ApiModelProperty("关注产品(此处非具体产品) 多个逗号分隔")
    private String focusProduct;

    @ApiModelProperty("客户备注")
    private String remarks;

    @ApiModelProperty("客户标签集合")
    private List<CrmCustomerTag> customerTags;

    @ApiModelProperty("是否被收藏")
    private Boolean hasFavourite = false;
}
