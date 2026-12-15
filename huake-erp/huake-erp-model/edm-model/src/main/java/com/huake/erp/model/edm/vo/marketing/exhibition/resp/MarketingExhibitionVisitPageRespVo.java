package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 拜访记录分页返参。
 *
 * @author sunxk
 */
@Data
@ApiModel("拜访记录分页返参")
public class MarketingExhibitionVisitPageRespVo {

    @ApiModelProperty("拜访记录ID")
    private Long id;

    @ApiModelProperty("参展计划ID")
    private Long planId;

    @ApiModelProperty("计划名称")
    private String planName;

    @ApiModelProperty("拜访时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date visitTime;

    @ApiModelProperty("公司名称")
    private String companyName;

    @ApiModelProperty("公司类型 58客户、59供货商、60承运商、61服务商")
    private Integer companyType;

    @ApiModelProperty("跟进内容")
    private String followContent;

    @ApiModelProperty("联系人名称")
    private String contactName;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("归档状态：0未建档，1已建档")
    private Integer archiveStatus;

    @ApiModelProperty("档案类型，BizSourceBillTypeEnum：58客户、59供货商、60承运商、61服务商")
    private Integer archiveType;

    @ApiModelProperty("档案ID")
    private Long archiveId;

    @ApiModelProperty("档案名称")
    private String archiveName;

    @ApiModelProperty("现场照片数量")
    private Integer photoCount;

    /**
     * 创建人姓名，关联 sys_user.real_name。
     */
    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("乐观锁版本")
    private Integer version;

}
