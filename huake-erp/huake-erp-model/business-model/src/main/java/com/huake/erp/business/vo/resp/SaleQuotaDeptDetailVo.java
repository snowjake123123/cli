package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.SaleQuotaDept;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 部门目标详情返参
 *
 * @author kimi
 * @since 2025-11-24
 **/
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SaleQuotaDeptDetailVo", description = "部门目标详情返参")
public class SaleQuotaDeptDetailVo extends SaleQuotaDept implements Serializable {
    @Serial
    private static final long serialVersionUID = 8800593773604770123L;

    @ApiModelProperty(value = "员工目标列表")
    private List<SaleQuotaEmpPageRespVo> empList;

}
