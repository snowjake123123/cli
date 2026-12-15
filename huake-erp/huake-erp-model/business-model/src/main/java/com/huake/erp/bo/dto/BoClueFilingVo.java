package com.huake.erp.bo.dto;

import com.huake.erp.crm.vo.req.CrmCustomerUpsertVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索建档vo
 *
 * @author lwk
 * @date 2025/03/11
 */
@EqualsAndHashCode(callSuper = true)
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "BoClueFilingVo", description = "线索建档vo")
public class BoClueFilingVo extends CrmCustomerUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6358973454678285590L;

    @ApiModelProperty(value = "线索id")
    private Long clueId;
}
