package com.huake.erp.model.edm.vo.umail.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.List;

/**
 * UMail模板分页查询请求
 *
 * @author lwk
 * @since 2026-01-07
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "EdmUmailTemplatePageReq", description = "UMail模板分页查询请求")
public class EdmUmailTemplatePageReq extends PageVO {

    @Serial
    private static final long serialVersionUID = -687697006086065775L;

    @ApiModelProperty("模板类型：1促销活动 2新品发布 3节日祝福 4客户关怀 5产品介绍")
    private Integer type;

    @ApiModelProperty("查询类型：1我的模板 2团队模板 3推荐模板")
    private Integer queryType;

    @ApiModelProperty("主键id集合")
    private List<Long> idList;
}
