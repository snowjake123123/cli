package com.huake.erp.risk.model.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 风控-人机交互验证规则分页查询VO
 *
 * @author workbuddy
 * @since 2026-08-10
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "RiskCaptchaRuleReqVo", description = "风控-人机交互验证规则-查询VO")
public class RiskCaptchaRuleReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1690100200200202002L;

    @ApiModelProperty("关键字(模块名)")
    private String keyword;

    @ApiModelProperty("启用状态过滤 0/1/null")
    private Integer enabled;

    @ApiModelProperty("受控模块ID集合")
    private List<Long> moduleIds;

    @ApiModelProperty("组织ID（服务端从登录上下文注入，前端无需传）")
    private Long orgId;

}