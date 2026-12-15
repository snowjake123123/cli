package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 重复客户列表行数据
 *
 * @author lwk
 * @since 2026-03-04
 */
@Getter
@Setter
@ApiModel(value = "CrmDuplicateGroupRespVo", description = "重复客户列表行数据")
public class CrmDuplicateGroupRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("冲突组ID")
    private Long groupId;

    @ApiModelProperty("冲突字段标识")
    private String duplicateField;

    @ApiModelProperty("冲突字段名称")
    private String duplicateCode;

    @ApiModelProperty("冲突值")
    private String duplicateValue;

    @ApiModelProperty("客户数量")
    private Integer customerCount;

    @ApiModelProperty("风险等级：0=普通, 1=中, 2=高")
    private Integer riskLevel;

    @ApiModelProperty("处理状态：0=待处理, 1=已忽略")
    private Integer processStatus;

    @ApiModelProperty("发现日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date foundTime;

    @ApiModelProperty("客户概览（所有客户名称+分管人）")
    private List<CustomerPreview> customerPreviews;

    @Getter
    @Setter
    public static class CustomerPreview implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @ApiModelProperty("客户名称")
        private String customerName;

        @ApiModelProperty("分管人姓名")
        private String chargeUserName;
    }
}
