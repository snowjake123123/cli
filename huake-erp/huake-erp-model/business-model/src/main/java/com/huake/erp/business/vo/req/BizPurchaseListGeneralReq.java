package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 采购订单通用查询条件
 *
 * @author wangkai
 * @since 2023-06-15
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购订单通用查询条件")
public class BizPurchaseListGeneralReq extends PageVO {

    @Serial
    private static final long serialVersionUID = -155813875254069247L;

    @ApiModelProperty(value = "关键字匹配字段， 以返回数据字段名为输入")
    private List<String> keywordProperties;

    @ApiModelProperty(value = "合并采购订单id")
    private Long masterPurchaseId;
    /**
     * 开始时间
     */
    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;
    /**
     * 结束时间
     */
    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;
    /**
     * 审核状态
     */
    @ApiModelProperty("审核状态")
    private List<Integer> flowStateList;
    /**
     * 付款状态
     */
    @ApiModelProperty("付款状态")
    private List<Integer> paymentStatusList;
    /**
     * 入库状态
     */
    @ApiModelProperty("入库状态")
    private List<Integer> entryStatusList;

    /**
     * 数据权限范围 0-所有 1-仅自己
     */
    @ApiModelProperty(value = "数据权限范围 0-所有 1-仅自己 2-团队", notes = "仅自己时，只能查询到当前用户所制的销售订单")
    private Integer permissionScope;

    /**
     * 是否仅限可退货的采购订单 true-是 false-否 默认false
     */
    @ApiModelProperty(value = "是否仅限可退货的采购订单 true-是 false-否 默认false", hidden = true)
    private Boolean isOnlyReturnable = false;

    /**
     * 制单人ID
     */
    @ApiModelProperty(value = "制单人ID", hidden = true)
    private Long createBy;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

    @ApiModelProperty(value = "排序字段， 以返回参数字段名作为输入，为空时默认排序", notes = "例: 以单据日期降序， sort='billDate'，order=1")
    private String sort;

    @ApiModelProperty(value = "排序方式，0-升序 1-降序", notes = "0-升序 1-降序")
    private Integer order;
}
