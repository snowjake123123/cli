package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 客户相关记录查询入参
 *
 * @author kimi
 * @since 2023-04-11
 **/

@EqualsAndHashCode(callSuper = true)
@Getter
@Setter
@ApiModel(value = "CrmCustomerRecordProductSelVo", description = "客户相关记录产品信息查询")
public class CrmCustomerRecordProductSelVo extends CrmCustomerRecordSelVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 456295801094376401L;

    @ApiModelProperty("产品id")
    @NotNull(message = "{NotNull.CrmCustomerRecordProductSelVo.pdId}")
    private Long pdId;

    @ApiModelProperty("单据日期升序:asc 降序:desc")
    private String orderDataSort;

    @ApiModelProperty("单据状态")
    private List<Integer> sheetStatus;

}
