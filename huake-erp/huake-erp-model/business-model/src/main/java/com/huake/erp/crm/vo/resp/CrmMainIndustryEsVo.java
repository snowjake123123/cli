package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Transient;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

@Getter
@Setter
@ApiModel(value = "CrmMainIndustryEsVo", description = "主营行业EsVo对象")
@Document(indexName = "crm_main_industry", createIndex = false)
public class CrmMainIndustryEsVo {

    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    @Transient
    private Long customerId;

    @ApiModelProperty(name = "主营行业id")
    @Field(type = FieldType.Long)
    private Long industryId;

    @ApiModelProperty(name = "行业名称")
    @Field(type = FieldType.Keyword)
    private String name;
}
