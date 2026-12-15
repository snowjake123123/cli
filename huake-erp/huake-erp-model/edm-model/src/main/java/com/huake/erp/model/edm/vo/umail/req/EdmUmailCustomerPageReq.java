package com.huake.erp.model.edm.vo.umail.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * UMail客群新建时动态查询客户分页参数
 *
 * @author lwk
 * @since 2026-03-20
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("UMail客群客户分页查询参数")
public class EdmUmailCustomerPageReq extends PageVO {

    @ApiModelProperty("搜索关键词(名称、编号等)")
    private String keyword;

    @ApiModelProperty("客户画像条件（customerStatus/dealStatus/traceStatus/customerSource/customerLevel/starTags/customerTypeName/" +
            "businessTypeName/regionName/countryName/cityName/createTime等）")
    private List<EdmUmailAdvancedConditionVo> customerProfile;

    @ApiModelProperty("联系人画像条件（gender/duty/customerSource/starTags/createTime/emailType/defaultContact/hasEmail等）")
    private List<EdmUmailAdvancedConditionVo> contactProfile;

    @ApiModelProperty("客户跟进条件（traceStatus/contactTime/moveToOpenSea/enterOpenSeaWay/nextEnterOpenSeaTime等）")
    private List<EdmUmailAdvancedConditionVo> followUpProfile;

    @ApiModelProperty("兴趣偏好条件（focusProduct/mainIndustrys等）")
    private List<EdmUmailAdvancedConditionVo> interestProfile;

    @ApiModelProperty("交易行为条件（dealStatus/buyProduct/orderCount/orderAmount/orderTime等）")
    private List<EdmUmailAdvancedConditionVo> dealProfile;
}
