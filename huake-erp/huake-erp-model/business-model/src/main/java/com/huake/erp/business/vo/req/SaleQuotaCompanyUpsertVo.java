package com.huake.erp.business.vo.req;

import com.huake.erp.business.entity.SaleQuotaCompany;
import com.huake.erp.business.entity.SaleQuotaDept;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 公司目标-保存入参
 *
 * @author kimi
 * @since 2025-11-21
 **/
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "SaleQuotaCompanyUpsertVo", description = "公司目标表-保存入参")
public class SaleQuotaCompanyUpsertVo extends SaleQuotaCompany implements Serializable {

    @ApiModelProperty(value = "部门目标拆解列表")
    @NotNull(message = "部门目标拆解列表不能为空")
    private List<SaleQuotaDept> quotaDeptList;
}
