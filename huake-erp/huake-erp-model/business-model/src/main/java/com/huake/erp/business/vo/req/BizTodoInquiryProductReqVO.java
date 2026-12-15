package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;
import java.util.Set;

/**
 * 待询价产品查询列表参数实体类
 *
 * @author lwk
 * @version 1.0
 * @since 2025-07-09
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("待询价产品查询列表参数实体类")
public class BizTodoInquiryProductReqVO extends PageVO {

    @Serial
    private static final long serialVersionUID = 947416092344513447L;

    @ApiModelProperty("询价人ID集合")
    private List<Long> preparedIds;

    @ApiModelProperty("所属部门ID集合")
    private List<Long> deptIds;

    @ApiModelProperty(value = "销售询价单主键ids", hidden = true)
    private List<Long> inquiryIds;

    @ApiModelProperty("权限用户，当前登录人的所有下级用户，包含当前登录人")
    private Set<Long> authUserIds;

    @ApiModelProperty("所属部门是否包含空值")
    private Boolean deptIsNull;

    @ApiModelProperty("排序标记, 0: 正序， 1：倒叙")
    private Integer sortMark = 1;

}
