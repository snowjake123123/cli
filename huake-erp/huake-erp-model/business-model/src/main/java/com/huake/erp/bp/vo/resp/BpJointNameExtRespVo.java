package com.huake.erp.bp.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 拼接分类名称和分管人名称响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-02-27
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@ApiModel("拼接分类名称和分管人名称响应实体类")
public class BpJointNameExtRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 4352443757460804725L;

    @ApiModelProperty("档案id")
    private Long id;

    @ApiModelProperty("拼接后分类名称")
    private String categoryNames;

    @ApiModelProperty("拼接后分管人姓名")
    private String chargeUserNames;

}
