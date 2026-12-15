package com.huake.erp.model.edm.vo.umail.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "CrmPageAdvancedConditionVo", description = "客户高级搜索条件对象")
public class EdmUmailAdvancedConditionVo implements Serializable {

    @ApiModelProperty("字段名称，例：customerCode-客户编码")
    private String key;

    @ApiModelProperty("条件：0-包含，1-不包含，2-介于，3-小于，4-大于，5-小于等于，6-大于等于")
    private Integer condition;

    @ApiModelProperty("值")
    private List<AdvancedValue> value;

    @Getter
    @Setter
    @ToString
    @ApiModel("值对象")
    public static class AdvancedValue implements Serializable {
        @Serial
        private static final long serialVersionUID = -6853250428429568263L;
        @ApiModelProperty("id")
        private Long id;
        @ApiModelProperty("值")
        private Object label;
    }
}
