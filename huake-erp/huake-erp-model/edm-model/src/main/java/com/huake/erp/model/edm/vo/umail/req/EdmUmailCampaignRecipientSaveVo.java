package com.huake.erp.model.edm.vo.umail.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 活动自定义收件人保存Vo
 *
 * @author lwk
 * @since 2025-04-01
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCampaignRecipientSaveVo", description = "活动自定义收件人保存Vo")
public class EdmUmailCampaignRecipientSaveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -215613074424453547L;

    @ApiModelProperty("客户画像筛选条件")
    private List<EdmUmailAdvancedConditionVo> customerProfile;

    @ApiModelProperty("联系人画像筛选条件")
    private List<EdmUmailAdvancedConditionVo> contactProfile;

    @ApiModelProperty("客户跟进筛选条件")
    private List<EdmUmailAdvancedConditionVo> followUpProfile;

    @ApiModelProperty("兴趣偏好筛选条件")
    private List<EdmUmailAdvancedConditionVo> interestProfile;

    @ApiModelProperty("交易行为筛选条件")
    private List<EdmUmailAdvancedConditionVo> dealProfile;

    @ApiModelProperty("线索池筛选条件")
    private List<EdmUmailAdvancedConditionVo> clueProfile;

    @ApiModelProperty("静态客户数据")
    private EdmUmailCustomerGroupMemberSaveReq customerMembers;

    @ApiModelProperty("静态线索数据")
    private EdmUmailCustomerGroupMemberSaveReq clueMembers;

    @ApiModelProperty("新增的联系人列表")
    private List<EdmUmailCustomerGroupRelationSaveReq> manualMembers;

    @ApiModelProperty("导入的联系人列表")
    private List<EdmUmailCustomerGroupRelationSaveReq> importMembers;
}
