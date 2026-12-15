package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.purchase.BizPurInquiryProductSpu;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 生成采购询价单vo
 *
 * @author lwk
 * @since 2025-07-11
 */
@Getter
@Setter
@ToString
@ApiModel("生成采购询价单vo")
public class BizGeneratePurInquiryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4639841608610588020L;

    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("询价人/制单人")
    private Long preparedBy;

    @ApiModelProperty("询价人/制单人姓名")
    private String preparedName;

    @ApiModelProperty("询价结果ID集合")
    private List<Long> inquiryResultIds;

    @ApiModelProperty("询价产品集合")
    private List<BizPurInquiryProductSpu> productSpuList;
}
