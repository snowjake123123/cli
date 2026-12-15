package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 客户列表同步邮件任务提交参数
 *
 * @author mcf
 * @date 2026/12/04
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmMailSyncTaskReqVo", description = "客户列表同步邮件任务提交参数")
public class CrmMailSyncTaskReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3185052334472149821L;

    @ApiModelProperty("列表场景：private 私海客户列表，open 公海客户列表")
    private String scene;

    @ApiModelProperty("同步范围：all 当前列表查询条件命中的全部客户，selected 仅已勾选客户")
    private String scope;

    @ApiModelProperty("已勾选客户id，scope=selected 时必填")
    private List<Long> customerIds;

    @ApiModelProperty("私海客户列表查询条件（原样透传列表查询参数），scene=private 且 scope=all 时使用")
    private Map<String, Object> privateQuery;

    @ApiModelProperty("公海客户列表查询条件（原样透传列表查询参数），scene=open 且 scope=all 时使用")
    private Map<String, Object> openQuery;
}
