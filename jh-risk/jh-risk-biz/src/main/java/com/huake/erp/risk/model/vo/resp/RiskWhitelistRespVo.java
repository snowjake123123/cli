package com.huake.erp.risk.model.vo.resp;

import com.huake.erp.risk.model.entity.RiskWhitelist;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 风控-例外白名单响应VO
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "RiskWhitelistRespVo", description = "风控-例外白名单响应VO")
public class RiskWhitelistRespVo extends RiskWhitelist {

    @Serial
    private static final long serialVersionUID = 1179394728104937503L;

    @ApiModelProperty("用户姓名")
    private String userName;

    @ApiModelProperty("用户编号")
    private String userNo;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("模块名称，module_id=0 时为“全部模块”；按人聚合时多个模块用「、」连接")
    private String moduleName;

    @ApiModelProperty(hidden = true)
    private List<Long> ids;

}
