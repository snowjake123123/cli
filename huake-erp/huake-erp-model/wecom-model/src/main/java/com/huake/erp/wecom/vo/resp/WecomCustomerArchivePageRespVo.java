package com.huake.erp.wecom.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 企微客户关联ERP客户档案分页结果。
 *
 * <p>字段与沟通模块 {@code CrmChatPageRespVo} 保持一致。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel("企微客户关联ERP客户档案分页结果")
public class WecomCustomerArchivePageRespVo extends BaseModel {

    private Long customerId;
    private String customerCode;
    private String customerName;
    private String customerShortName;
    private String dealStatus;
    private Long traceStatus;
    private String traceStatusName;
    private Integer customerStatus;
    private Integer customerLevel;
    private Long customerSource;
    private String customerSourceName;
    private String customerSourceType;
    private String customerType;
    private String customerTypeName;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date contactTime;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date dealTime;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deleteDate;

    private Long businessType;
    private String businessTypeName;
    private Integer recycleType;
    private BigDecimal customerCompletionRate;
    private Long orgId;
    private String followedUpReason;
    private Integer source;
    private String merchandiser;
    private Boolean hasSupervise;
    private Boolean hasRed;
    private Integer customerIdentity;
    private Integer starLevel;
    private String starLevelName;

    @ApiModelProperty("国家名称")
    private String countryName;

    @ApiModelProperty("分管人用户集合")
    private List<WecomArchiveOwnerRespVo> chargeUsers;

    @ApiModelProperty("所属团队")
    private String teamName;

    @ApiModelProperty("关联状态：0主关联、1普通关联、2未关联")
    private Integer relationStatus;

    private List<Long> deptIds;
}
