package com.huake.erp.model.edm.vo.resp;

import com.huake.erp.model.edm.entity.BomEnquiryBase;
import com.huake.erp.model.edm.entity.BomEnquiryContactInfo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-10-06
 */

@Getter
@Setter
public class BomEnquiryDetailRespVo extends BomEnquiryBase implements Serializable {

    @Serial
    private static final long serialVersionUID = -6720192642119225228L;

    @ApiModelProperty(value = "询盘状态 0未分发，1已分发")
    private Integer enquiryStatus;

    @ApiModelProperty("联系方式详情集合")
    private List<BomEnquiryContactInfo> contactTypeList;
}
