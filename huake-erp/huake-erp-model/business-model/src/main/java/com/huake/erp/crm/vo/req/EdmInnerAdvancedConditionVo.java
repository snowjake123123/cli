package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "CrmPageAdvancedConditionVo", description = "客户高级搜索条件对象")
public class EdmInnerAdvancedConditionVo implements Serializable {

    @ApiModelProperty("字段：customerCode-客户编码，dealStatus-成交状态，traceStatus-跟进状态，customerSource-客户来源，" +
            "customerLevel-客户等级，customerType-客户类型，businessType-业务类型，chargeUser-分管人，regionName-地理区域，" +
            "countryName-国家，cityName-城市，createName-创建人，focusProduct-关注产品，mainIndustrys-关注行业，contactTime-联系时间" +
            "hasEmail-是否有邮箱，banCustomer-屏蔽客户")
    private String key;

    @ApiModelProperty("条件：0-包含，1-不包含，2-介于，3-小于，4-大于，5-小于等于，6-大于等于")
    private Integer condition;

    @ApiModelProperty("值")
    private List<Object> value;
}
