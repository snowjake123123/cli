package com.huake.erp.model.system.vo.req.logistics;

import com.huake.erp.model.system.vo.resp.ExpressageCompanyResponse;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 物流查询参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-05-16
 */
@Getter
@Setter
@ToString
@ApiModel("物流查询参数实体类")
public class SysLogisticsQueryReqVO implements Serializable {
    @Serial
    private static final long serialVersionUID = -6019007155865643875L;

    @ApiModelProperty("物流单号")
    private String numbers;

    @ApiModelProperty("手机号, 顺丰必填")
    private String phone;

    private List<ExpressageCompanyResponse.ExpressCompany> expressCompanies;

}
