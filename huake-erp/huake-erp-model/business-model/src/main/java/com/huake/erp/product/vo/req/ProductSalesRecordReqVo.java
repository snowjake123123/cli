package com.huake.erp.product.vo.req;

import cn.hutool.core.text.CharSequenceUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 产品档案销售记录分页查询实体类
 *
 * @author jiangzc
 * @since 2023-03-23
 */

@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "产品档案销售记录分页查询实体类")
public class ProductSalesRecordReqVo extends PageVO {

    private static final long serialVersionUID = -1786998712969682682L;

    @ApiModelProperty(value = "产品id")
    private Long productId;


    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeStart;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeEnd;

    @ApiModelProperty(value = "单据状态", notes = "1未完成 2执行中 3已完成 4 已作废")
    private List<Integer> orderStatus;

    @ApiModelProperty(value = "高级搜索")
    private AdvancedSearch searchCriteria;

    /**
     * 高级搜索内部类
     *
     * @author jiangzc
     * @since 2023-03-14
     */
    @Getter
    @Setter
    @ApiModel("销售记录高级搜索内部类")
    public static class AdvancedSearch implements Serializable {
        private static final long serialVersionUID = 4882142095775605971L;
        @ApiModelProperty("单据日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date orderDate;

        @ApiModelProperty("单据编号")
        private String orderCode;

        @ApiModelProperty("客户名称")
        private String customerName;

        @ApiModelProperty("城市")
        private String customerCity;

        @ApiModelProperty("销售部门")
        private String saleDepartment;

        @ApiModelProperty("制单人")
        private String preparedName;

        @ApiModelProperty("币别")
        private String currencyType;

        @ApiModelProperty("交货日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date deliveryDate;

        public String getOrderCode() {
            return CharSequenceUtil.trim(orderCode);
        }

        public String getCustomerName() {
            return CharSequenceUtil.trim(customerName);
        }

        public String getCustomerCity() {
            return CharSequenceUtil.trim(customerCity);
        }

        public String getSaleDepartment() {
            return CharSequenceUtil.trim(saleDepartment);
        }

        public String getPreparedName() {
            return CharSequenceUtil.trim(preparedName);
        }

    }

}
