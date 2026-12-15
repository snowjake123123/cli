package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.vo.KeywordVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 面谈任务漏斗查询请求（全量 distinct，无额外筛选）
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkFunnelReqVo", description = "面谈任务漏斗查询请求")
public class HrTalkFunnelReqVo extends KeywordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("全量数据例外(Service按数据权限范围含最大权限标识0填充,非前端传参)")
    private Boolean allDataPermission;
}
