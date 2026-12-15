package com.huake.erp.bp.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 业务伙伴分页查询请求VO
 * 业务伙伴包括供货商、承运商、服务商
 *
 * @author kimi
 * @since 2026-06-15
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "BpPartnerPageReqVo", description = "业务伙伴分页查询请求VO")
public class BpPartnerPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

}
