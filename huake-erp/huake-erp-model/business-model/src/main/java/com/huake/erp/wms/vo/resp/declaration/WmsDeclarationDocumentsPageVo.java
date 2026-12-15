package com.huake.erp.wms.vo.resp.declaration;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 报关单证分页查询反参
 *
 * @author jiangzc
 * @since 2023-12-19
 */
@Setter
@Getter
@ToString
@ApiModel("报关单证分页查询反参")
public class WmsDeclarationDocumentsPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -9114252569812945728L;

    @ApiModelProperty("id")
    private Long documentId;

    @ApiModelProperty(value = "发货单类型 0-普通单 1-合并单")
    private Integer invoiceType;

    @ApiModelProperty(value = "是否被合并 true-是 false-否")
    private Boolean isMerged;

    @ApiModelProperty(value = "母单ID/合并单ID，当是否被合并=1时生效")
    private Long parentId;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDate;

    @ApiModelProperty("单据编号")
    private String documentCode;

    @ApiModelProperty("单据状态 1 未完成  3已完成 ")
    private Integer documentStatus;

    @ApiModelProperty("制单人")
    private String createName;
    private Long createBy;

    @ApiModelProperty("销售单号")
    private String saleNo;

    @ApiModelProperty("销售制单人")
    private String salePreparedName;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("国家")
    private String customerCountryName;

    @ApiModelProperty("交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("币别")
    private String currencyName;

    @ApiModelProperty("源单id")
    private Long sourceOrderId;

    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty("打印状态")
    private Integer printStatus;

    @ApiModelProperty("打印次数")
    private Integer printTimes;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

    @ApiModelProperty("跟单员id")
    private Long followerId;

    @ApiModelProperty("跟单员")
    private String followerName;

    @ApiModelProperty(value = "子单")
    private List<WmsDeclarationDocumentsPageVo> children = new ArrayList<>();
}
