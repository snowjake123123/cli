package com.huake.erp.hr.vo.req.interview;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-05
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("面试管理标签列表查询参数")
public class RecruitLabelManageReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -9160433917387266670L;

    @ApiModelProperty("标签类型；1-面试管理标签；2-人才档案标签")
    private Integer type;

    @ApiModelProperty("启用状态")
    private Boolean status;

}
