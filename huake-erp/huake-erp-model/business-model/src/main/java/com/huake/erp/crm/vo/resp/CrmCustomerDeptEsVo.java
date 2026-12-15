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
 * @author jiangzc
 * @since 2024-07-18
 */

@Getter
@Setter
@ApiModel(value = "CrmCustomerDeptEsVo", description = "客户部门信息")
@Document(indexName = "crm_customer_dept", createIndex = false)
public class CrmCustomerDeptEsVo {

    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @Field(type = FieldType.Long)
    private Long id;
    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    @Transient
    private Long customerId;
    /**
     * 用户id
     */
    @ApiModelProperty("部门id")
    @Field(type = FieldType.Long)
    private Long deptId;
}
