package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerTag;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 冲突查询列表数据返回查询返回数据
 *
 * @author heyangyang
 * @since 2023-01-06
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmCustomerConflictPageVo", description = "CrmCustomerConflictPageVo对象")
public class CrmCustomerConflictPageVo extends CrmCustomerBase implements Serializable {

    /**
     * 国家信息
     */
    @ApiModelProperty("国家信息")
    private String countryName;

    @ApiModelProperty("国家英文名称")
    private String countryNameEn;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;

    /**
     * 客户来源
     */
    @ApiModelProperty("客户来源名称")
    private String customerSourceName;

    /**
     * 分管人用户集合
     */
    @ApiModelProperty("分管人用户集合")
    private List<CrmChargeUserVo> chargeUsers;

    /**
     * 成交状态名称 (字典值 sys_dict_data)
     */
    @ApiModelProperty("成交状态名称")
    private String dealStatusName;

    /**
     * 跟进状态名称 (字典值 sys_dict_data)
     */
    @ApiModelProperty("跟进状态名称")
    private String traceStatusName;

    /**
     * 客户类型名称 (字典值 sys_dict_data)
     */
    @ApiModelProperty("客户类型名称")
    private String customerTypeName;

    /**
     * 业务类型名称
     */
    @ApiModelProperty("业务类型名称")
    private String businessTypeName;

    /**
     * 联系时间
     */
    @ApiModelProperty("联系时间 需要从邮件及联系时间取最新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date contactTime;

    /**
     * 所属团队
     */
    @ApiModelProperty("所属团队")
    private String teamName;

    /**
     * 所属位置
     */
    @ApiModelProperty("所属位置")
    private String position;

    @ApiModelProperty("所属部门id集合")
    private List<Long> deptIds;

    @ApiModelProperty("客户标签集合")
    private List<CrmCustomerTag> customerTags;

    @ApiModelProperty("是否被收藏")
    private Boolean hasFavourite = false;

    @ApiModelProperty("释放日期")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    private Date releaseTime;
}
