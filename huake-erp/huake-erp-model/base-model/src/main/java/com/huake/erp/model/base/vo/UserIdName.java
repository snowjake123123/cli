package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author xiaokang
 * @since 2023-08-01
 */
@Data
@NoArgsConstructor
public class UserIdName implements Serializable {

    @Serial
    private static final long serialVersionUID = 8926822581946962861L;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("用户名称")
    private String realName;


    public UserIdName(Long userId, String realName) {
        this.userId = userId;
        this.realName = realName;
    }
}
