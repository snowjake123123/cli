package com.huake.erp.wms.vo.resp.declaration;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 报关委托书分页查询反参
 *
 * @author jiangzc
 * @since 2023-06-03
 */

@Setter
@Getter
@ToString
@ApiModel("报关委托书分页查询反参")
public class WmsDeclarationEntrustPageVo {
    /**
     * 委托书id
     */
    @ApiModelProperty("委托书id")
    private Long entrustId;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String billCode;
    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;
    /**
     * 单据类型
     */
    @ApiModelProperty("单据类型")
    private String billType;
    /**
     * 单据状态 1-未完成 3-已完成
     */
    @ApiModelProperty("单据状态 1-未完成 3-已完成")
    private Integer billStatus;
    /**
     * 源报关合同id
     */
    @ApiModelProperty("源报关合同id")
    private Long sourceContractId;
    /**
     * 源报关合同编号
     */
    @ApiModelProperty("源报关合同编号")
    private String sourceContractCode;

    @ApiModelProperty("合同编号")
    private String contractNo;
    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;
    /**
     * 客户所在国家
     */
    @ApiModelProperty("客户所在国家")
    private String customerCountryName;

    /**
     * 包装数量
     */
    @ApiModelProperty("包装数量")
    private Integer parcelCount;
    /**
     * 包装毛重
     */
    @ApiModelProperty("包装毛重")
    private BigDecimal grossWeight;
    /**
     * 包装净重
     */
    @ApiModelProperty("包装净重")
    private BigDecimal netWeight;

    /**
     * 打印状态
     */
    @ApiModelProperty("打印状态")
    private Integer printStatus;
    /**
     * 打印次数
     */
    @ApiModelProperty("打印次数")
    private Integer printTimes;

    @ApiModelProperty("打印模板id")
    private Long printTemplate;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;
}
