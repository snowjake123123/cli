package com.huake.erp.hr.vo.resp.interview;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-05
 */
@Getter
@Setter
@ToString
@ApiModel("面试管理标签列表数据")
public class RecruitLabelManagePageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -8059115885442445235L;

    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("标签类型")
    private Integer type;

    @ApiModelProperty("标签颜色")
    private String colour;

    @ApiModelProperty("信息值")
    private String description;

    @ApiModelProperty("信息状态")
    private Boolean status;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建人时间")
    private Date createTime;

}
