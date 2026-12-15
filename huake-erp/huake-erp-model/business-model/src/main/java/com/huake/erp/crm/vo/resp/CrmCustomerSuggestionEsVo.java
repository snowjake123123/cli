package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Transient;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.util.Date;

/**
 * 客户指导建议信息Vo（ES高级搜索筛选用，仅存主键与创建时间）
 *
 * @author heyangyang
 * @since 2026-09-16
 */
@Getter
@Setter
@ApiModel(value = "CrmCustomerSuggestionEsVo", description = "客户指导建议信息Vo")
@Document(indexName = "crm_customer_suggestion", createIndex = false)
public class CrmCustomerSuggestionEsVo {

    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    @Transient
    private Long customerId;

    /**
     * 指导建议主键id
     */
    @ApiModelProperty("指导建议主键id")
    @Field(type = FieldType.Long)
    private Long suggestionId;

    /**
     * 指导建议创建时间
     */
    @ApiModelProperty("指导建议创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX", timezone = "GMT+8")
    @Field(type = FieldType.Date, format = {}, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    private Date createTime;
}
