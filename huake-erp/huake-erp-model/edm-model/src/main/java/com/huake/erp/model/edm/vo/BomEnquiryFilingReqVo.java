package com.huake.erp.model.edm.vo;

import com.huake.erp.crm.vo.req.CrmCustomerUpsertVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2024-09-26
 */
@Getter
@Setter
public class BomEnquiryFilingReqVo extends CrmCustomerUpsertVo implements Serializable {


    @Serial
    private static final long serialVersionUID = -751503791749466433L;
    
    @ApiModelProperty(value = "询盘id")
    private Long enquiryId;

}
