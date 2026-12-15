package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Transient;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

/**
 * @author lwk
 * @date 2024/12/24
 */
@Getter
@Setter
@ApiModel(value = "CrmCustomerTagEsVo", description = "客户标签EsVo对象")
@Document(indexName = "crm_customer_tag", createIndex = false)
public class CrmCustomerTagEsVo {

    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    @Transient
    private Long customerId;

    @ApiModelProperty(name = "客户标签（辅助资料）id")
    @Field(type = FieldType.Long)
    private Long customerTag;

    @ApiModelProperty(name = "客户标签名称")
    @Field(type = FieldType.Keyword)
    private String customerTagName;
}
