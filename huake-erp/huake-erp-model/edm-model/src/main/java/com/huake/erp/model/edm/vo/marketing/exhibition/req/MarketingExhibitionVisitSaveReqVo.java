package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 拜访记录保存入参。
 *
 * @author sunxk
 */
@Data
@ApiModel("拜访记录保存入参")
public class MarketingExhibitionVisitSaveReqVo {

    @ApiModelProperty("参展计划ID")
    private Long planId;

    @ApiModelProperty("拜访时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date visitTime;

    @ApiModelProperty("公司名称，允许为空")
    private String companyName;

    @ApiModelProperty("企业类型;1:有限公司，2:有限责任公司，3:股份有限公司")
    private Integer companyType;

    @ApiModelProperty("公司网址")
    private String companyWebsite;

    @ApiModelProperty("公司地址")
    private String companyAddress;

    @ApiModelProperty("公司类别/档案类型：CUSTOMER/SUPPLIER/PROVIDER/CARRIER/OTHER")
    private String archiveType;

    @ApiModelProperty("档案ID，移动端可为空")
    private Long archiveId;

    @ApiModelProperty("档案名称")
    private String archiveName;

    @ApiModelProperty("跟进类型")
    private String followType;

    @ApiModelProperty("跟进内容")
    private String followContent;

    @ApiModelProperty("现场照片文件ID，最多6张")
    private List<Long> scenePhotoFileIds;

    @ApiModelProperty("联系人")
    private List<MarketingExhibitionVisitContactReqVo> contactList;
}
