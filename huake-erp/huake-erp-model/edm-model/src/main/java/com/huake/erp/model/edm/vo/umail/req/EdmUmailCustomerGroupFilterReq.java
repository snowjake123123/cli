package com.huake.erp.model.edm.vo.umail.req;

import com.huake.erp.crm.vo.req.EdmInnerAdvancedConditionVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 营销客群-动态筛选条件
 *
 * @author lwk
 * @since 2026-03-20
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCustomerGroupFilterReq", description = "营销客群-动态筛选条件")
public class EdmUmailCustomerGroupFilterReq implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("客户画像筛选")
    private List<EdmInnerAdvancedConditionVo> customerProfile;

    @ApiModelProperty("联系人画像筛选")
    private List<EdmInnerAdvancedConditionVo> contactProfile;

    @ApiModelProperty("客户跟进筛选")
    private List<EdmInnerAdvancedConditionVo> followUpProfile;

    @ApiModelProperty("兴趣偏好筛选")
    private List<EdmInnerAdvancedConditionVo> interestProfile;

    @ApiModelProperty("交易行为筛选")
    private List<EdmInnerAdvancedConditionVo> dealProfile;

    @ApiModelProperty("线索池筛选")
    private List<EdmInnerAdvancedConditionVo> clueProfile;
}
