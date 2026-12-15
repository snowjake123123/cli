package com.huake.erp.wecom.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * 企微客户关联ERP档案分页查询参数。
 *
 * <p>除企微组织绑定和外部联系人标识外，筛选字段与沟通模块档案分页保持一致。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("企微客户关联ERP档案分页查询参数")
public class ExternalCustomerArchivePageReqVo extends PageVO {

    @NotNull
    @ApiModelProperty(value = "ERP组织与企微组织绑定ID", required = true)
    private Long orgBindId;

    @NotNull
    @ApiModelProperty(value = "企微外部联系人ID", required = true)
    private Long externalCustomerId;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("0-全部 1-仅自己 2-按部门 3-按人员")
    private Integer dataScopeType;

    @ApiModelProperty("按部门过滤")
    private List<Long> deptIds;

    @ApiModelProperty("按人员过滤")
    private Collection<Long> userIds;

    @ApiModelProperty("客户所在位置：0私海、1公海、2静默客户、3黑名单")
    private List<Integer> customerStatuses;

    @ApiModelProperty("档案分类ID集合")
    private List<Long> categoryIds;

    @ApiModelProperty("分管人ID集合")
    private List<Long> changeUserIds;

    @ApiModelProperty("是否查询无分管人档案")
    private Boolean changeUserIsNull;

    @ApiModelProperty("启用禁用：0启用、1禁用、2回收站")
    private Integer status;

    @ApiModelProperty("供货商类型：0采购单位、1生产单位、2委外单位")
    private Integer supplierType;
}
