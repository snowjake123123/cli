package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * id与对应参数value 格式的返回参数
 *
 * @author jiangzc
 * @since 2023-01-09
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("id与对应参数value 格式的返回参数")
public class DownListVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3791885320796500065L;

    @ApiModelProperty("对应id")
    private Long id;

    @ApiModelProperty("对应value")
    private String value;

    @ApiModelProperty("对应code")
    private String code;


    public DownListVo(Long id, String value) {
        this.id = id;
        this.value = value;
    }
}
