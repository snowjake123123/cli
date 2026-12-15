package com.huake.erp.co.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 参会人员、参会部门响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-30
 */
@Getter
@Setter
@ToString
@ApiModel("参会人员、参会部门响应实体类")
public class CoConferenceUserDeptRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 5201699210624060180L;

    @ApiModelProperty("人员或部门id")
    private Long id;

    @ApiModelProperty("人员或部门名称")
    private String name;

    @ApiModelProperty("部门或用户类型;0：部门，1：用户")
    private Integer type;

    @ApiModelProperty("是否签到")
    private Boolean signIn;

    @ApiModelProperty("是否是主持人")
    private Boolean compere;

}
