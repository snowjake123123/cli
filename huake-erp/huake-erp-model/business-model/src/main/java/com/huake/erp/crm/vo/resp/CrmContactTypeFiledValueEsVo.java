package com.huake.erp.crm.vo.resp;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

/**
 * 联系人联系方式字段值关联表(ContactTypeFiledValue)实体类
 *
 * @author kimi
 * @since 2023-09-08
 */
@Getter
@Setter
@ApiModel(value = "ContactTypeFiledValue", description = "联系人联系方式字段值")
@Document(indexName = "crm_contact_type_filed_value", createIndex = false)
public class CrmContactTypeFiledValueEsVo {
    /**
     * 主键
     */
    @ApiModelProperty("主键")
    @Field(type = FieldType.Long)
    private Long id;
    /**
     * 联系方式编码标识
     */
    @ApiModelProperty("联系方式编码标识")
    @Field(type = FieldType.Keyword)
    private String contactTypeCode;
    /**
     * 字段值
     */
    @ApiModelProperty("字段值")
    @Field(type = FieldType.Keyword)
    private String value;

    /**
     * 字段清洗后值
     */
    @ApiModelProperty("字段清洗后值")
    @Field(type = FieldType.Keyword)
    private String cleanValue;
}

