package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-09-04
 */
@Getter
@Setter
@TableName("sys_logistics_track_record")
public class SysLogisticsTrackRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 运单号（如：SF123456789）
     */
    @TableField("logistics_no")
    private String logisticsNo;

    /**
     * 系统内物流公司名称（如：顺丰速运）
     */
    @TableField("sys_logistics_company_name")
    private String sysLogisticsCompanyName;

    /**
     * 系统内物流公司编码（如：sf-express）
     */
    @TableField("sys_logistics_company_code")
    private String sysLogisticsCompanyCode;

    /**
     * 三方接口公司编码（如：kuaidi100, sf-openapi）
     */
    @TableField("api_call_company_code")
    private String apiCallCompanyCode;

    /**
     * 实际查询的快递公司编码（如：shunfeng, yunda）
     */
    @TableField("api_call_relation_code")
    private String apiCallRelationCode;


    @TableField("logistics_phone")
    private String logisticsPhone;

    /**
     * 查询发起时间
     */
    @TableField("query_time")
    private Date queryTime;

    /**
     * 三方查询结果状态
     */
    @TableField("api_query_status")
    private String apiQueryStatus;

    /**
     * 查询结果：1=成功，0=失败
     */
    @TableField("query_result")
    private Boolean queryResult;

    @TableField("tenant_id")
    private Long tenantId;
}
