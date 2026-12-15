package com.huake.erp.hr.vo.resp.recruit;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 人力资源标签响应对象
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-26
 */
@Getter
@Setter
@ToString
@ApiModel("人力资源标签响应对象")
public class RecruitLabelRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 5267278420620755559L;

    @ApiModelProperty("id值")
    private Long id;

    @ApiModelProperty("标签信息")
    private String label;

    @ApiModelProperty("颜色")
    private String color;

}
