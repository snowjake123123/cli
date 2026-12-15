package com.huake.erp.crm.vo.req;

import cn.hutool.core.text.CharSequenceUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 客户池高级搜索
 *
 * @author heyangyang
 * @since 2023-03-22
 */

@Getter
@Setter
@ApiModel(value = "CrmCustomerPollPageAdvancedVo", description = "客户池高级搜索对象")
public class CrmCustomerPollPageAdvancedVo implements Serializable {
    /**
     * 客户编码
     */
    @ApiModelProperty("客户编码")
    private String customerCode;

    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;

    /**
     * 国家
     */
    @ApiModelProperty("国家")
    private String countryName;

    /**
     * 客户来源
     */
    @ApiModelProperty("客户来源")
    private String customerSourceName;

    /**
     * 跟进状态
     */
    @ApiModelProperty("跟进状态")
    private String traceStatus;

    /**
     * 客户等级
     */
    @ApiModelProperty("客户等级")
    private Integer customerLevel;

    /**
     * 客户类型
     */
    @ApiModelProperty("客户类型")
    private String customerType;

    /**
     * 业务类型
     */
    @ApiModelProperty("业务类型")
    private Long businessType;

    /**
     * 联系时间
     */
    @ApiModelProperty("联系时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date contactTime;

    /**
     * 联系结束时间
     */
    @ApiModelProperty(value = "联系结束时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date contactEndTime;

    public String getCustomerCode() {
        return CharSequenceUtil.trim(customerCode);
    }

    public String getCustomerName() {
        return CharSequenceUtil.trim(customerName);
    }
}
