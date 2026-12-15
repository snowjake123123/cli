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
 * 客户日程信息Vo（ES高级搜索筛选用，仅存主键、创建时间与日程日期）
 *
 * @author heyangyang
 * @since 2026-09-16
 */
@Getter
@Setter
@ApiModel(value = "CrmCustomerScheduleEsVo", description = "客户日程信息Vo")
@Document(indexName = "crm_customer_schedule", createIndex = false)
public class CrmCustomerScheduleEsVo {

    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    @Transient
    private Long customerId;

    /**
     * 日程主键id
     */
    @ApiModelProperty("日程主键id")
    @Field(type = FieldType.Long)
    private Long scheduleId;

    /**
     * 日程创建时间
     */
    @ApiModelProperty("日程创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX", timezone = "GMT+8")
    @Field(type = FieldType.Date, format = {}, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    private Date createTime;

    /**
     * 日程日期（日程实际安排的时间，循环日程一条日程对应多条执行记录）
     */
    @ApiModelProperty("日程日期（sys_schedule_execute.execute_time）")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX", timezone = "GMT+8")
    @Field(type = FieldType.Date, format = {}, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    private Date executeTime;
}
