package com.huake.erp.system.api.vo;

import com.huake.erp.model.system.vo.mail.MailFollowedVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author 杨海生
 * @since 2025-07-11
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@ApiModel("接收邮件待跟进请求")
public class ReceiveMailFollowedUpReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -8518240093445966858L;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("接收账号用户id")
    private List<Long> userIds;

    @ApiModelProperty("邮件处理跟进Vo")
    private List<MailFollowedVo> mailFollowedVos;

    @ApiModelProperty("是否关联crm客户")
    private boolean isRelationCrm;
}
