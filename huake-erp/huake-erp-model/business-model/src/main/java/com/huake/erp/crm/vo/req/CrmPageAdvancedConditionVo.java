package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@ApiModel(value = "CrmPageAdvancedConditionVo", description = "客户高级搜索条件对象")
public class CrmPageAdvancedConditionVo implements Serializable {

    @ApiModelProperty("字段：0-客户编码，1-成交状态，2-跟进状态，3-客户来源，4-客户等级，5-客户类型，6-业务类型，7-分管人，" +
            "8-地理区域，9-国家，10-城市，11-创建人，12-关注产品，13-关注行业")
    private Integer key;

    @ApiModelProperty("条件：0-包含，1-不包含，2-介于，3-小于，4-大于，5-小于等于，6-大于等于")
    private Integer condition;

    @ApiModelProperty("值，城市和关注行业支持数组或逗号分隔的多关键词")
    private List<Object> value;
}
