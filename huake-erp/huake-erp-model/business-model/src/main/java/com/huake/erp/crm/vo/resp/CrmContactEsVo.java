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
import java.util.List;

/**
 * 联系人信息表新增视图实体类
 *
 * @author kimi
 * @since 2022-11-29
 */
@Getter
@Setter
@ApiModel(value = "CrmContactEsVo", description = "联系人信息")
@Document(indexName = "crm_contact", createIndex = false)
public class CrmContactEsVo {
    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    @Transient
    private Long customerId;
    /**
     * 联系人id
     */
    @ApiModelProperty(value = "联系人id")
    @Transient
    private Long contactId;
    /**
     * 联系人名称
     */
    @ApiModelProperty(value = "联系人名称")
    @Field(type = FieldType.Keyword)
    private String contactName;
    /**
     * 常用邮箱
     */
    @ApiModelProperty(value = "常用邮箱")
    @Field(type = FieldType.Keyword)
    private String commonMail;
    /**
     * 备用邮箱
     */
    @ApiModelProperty(value = "备用邮箱")
    @Field(type = FieldType.Keyword)
    private String alternativeMail;
    /**
     * 联系方式详情集合
     */
    @ApiModelProperty("联系方式详情集合")
    @Field(type = FieldType.Nested)
    private List<CrmContactTypeFiledValueEsVo> contactTypeFiledValues;

    /**
     * 联系人状态 (0: 启用, 1: 禁用 等)
     */
    @ApiModelProperty(value = "联系人状态")
    @Field(type = FieldType.Integer)
    private Integer contactStatus;

    /**
     * 是否默认联系人(0是 1否)
     */
    @ApiModelProperty(value = "是否默认联系人(0是 1否)")
    @Field(type = FieldType.Integer)
    private Integer isDefault;

    /**
     * 性别
     */
    @ApiModelProperty(value = "性别")
    @Field(type = FieldType.Keyword)
    private String sex;

    /**
     * 职务
     */
    @ApiModelProperty(value = "职务")
    @Field(type = FieldType.Keyword)
    private String duty;

    @ApiModelProperty("客户来源名称")
    @Field(type = FieldType.Keyword)
    private String customerSourceName;

    @ApiModelProperty("星级标签Code")
    @Field(type = FieldType.Integer)
    private Integer starLevel;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @Field(type = FieldType.Date, format = {}, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    private Date createTime;

}
