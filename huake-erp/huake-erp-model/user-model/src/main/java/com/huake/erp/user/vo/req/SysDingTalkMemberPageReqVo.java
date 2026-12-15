package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.List;

/**
 * 钉钉成员分页请求VO
 *
 * @author lwk
 * @since 2026-07-22
 */
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
public class SysDingTalkMemberPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("绑定状态：1未绑定 2已绑定")
    private List<Integer> bindingStatus;

    @ApiModelProperty("钉钉用户姓名漏斗筛选值（已选中的钉钉成员ID列表）")
    private List<Long> funnelDingTalkName;

    @ApiModelProperty("久火用户姓名漏斗筛选值（已选中的久火用户ID列表）")
    private List<Long> funnelErpUserName;
}
