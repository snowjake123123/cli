package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 重复客户抽屉详情（客户卡片）
 *
 * @author lwk
 * @since 2026-03-04
 */
@Getter
@Setter
@ApiModel(value = "CrmDuplicateGroupDetailRespVo", description = "重复客户抽屉详情")
public class CrmDuplicateGroupDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("冲突组ID")
    private Long groupId;

    @ApiModelProperty("冲突字段标识")
    private String duplicateField;

    @ApiModelProperty("冲突字段名称")
    private String duplicateFieldName;

    @ApiModelProperty("冲突值")
    private String duplicateValue;

    @ApiModelProperty("处理状态：0=待处理, 1=已忽略")
    private Integer processStatus;



    @Getter
    @Setter
    @ApiModel("冲突客户明细卡片")
    public static class CustomerCard implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @ApiModelProperty("客户ID")
        private Long customerId;

        @ApiModelProperty("客户名称")
        private String customerName;

        @ApiModelProperty("客户编码")
        private String customerCode;

        @ApiModelProperty("分管人姓名")
        private String chargeUserName;

        @ApiModelProperty("联系时间")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date contactTime;

        @ApiModelProperty("忽略标签：0=无, 1=已忽略, 2=曾忽略")
        private Integer ignoreTag;

        @ApiModelProperty("客户状态 (0:私海 1:公海 2:静默客户 3:黑名单客户)")
        private Integer customerStatus;

        @ApiModelProperty("客户类型")
        private String customerType;

        @ApiModelProperty("客户类型名称")
        private String customerTypeName;

        @ApiModelProperty("客户分级")
        private Integer customerLevel;

        @ApiModelProperty("业务类型")
        private Long businessType;

        @ApiModelProperty("业务类型名称")
        private String businessTypeName;

        @ApiModelProperty("所属国家名称")
        private String countryName;

        @ApiModelProperty("所属部门名称")
        private String deptName;

        @ApiModelProperty("客户来源")
        private String customerSourceName;

        @ApiModelProperty("跟进状态名称")
        private String traceStatusName;
    }
}
