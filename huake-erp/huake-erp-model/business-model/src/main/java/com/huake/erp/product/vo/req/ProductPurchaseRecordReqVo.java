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
 * 产品档案采购分页查询实体类
 *
 * @author jiangzc
 * @since 2023-03-23
 */

@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "产品档案采购分页查询实体类")
public class ProductPurchaseRecordReqVo extends PageVO {

    private static final long serialVersionUID = 6701678880815029956L;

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
    @ApiModel("采购分页高级搜索内部类")
    public static class AdvancedSearch implements Serializable {
        private static final long serialVersionUID = 620879140218575929L;
        /**
         * 单据日期
         */
        @ApiModelProperty("单据日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date orderTime;
        /**
         * 订单编号
         */
        @ApiModelProperty("订单编号")
        private String orderCode;
        /**
         * 采购类型名称
         */
        @ApiModelProperty("采购类型名称")
        private String purchaseTypeName;
        /**
         * 单据状态
         */
        @ApiModelProperty("单据状态")
        private Integer orderStatus;
        /**
         * 制单人
         */
        @ApiModelProperty("制单人")
        private String createName;
        /**
         * 供货商编码
         */
        @ApiModelProperty("供货商编码")
        private String supplierCode;
        /**
         * 供货商名称
         */
        @ApiModelProperty("供货商名称")
        private String supplierName;
        /**
         * 交货日期
         */
        @ApiModelProperty("交货日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date deliveryDate;

        /**
         * 付款状态
         */
        @ApiModelProperty("付款状态，暂未开发下游单据，该字段忽略")
        private Integer paymentStatus;
        /**
         * 入库状态
         */
        @ApiModelProperty("入库状态，暂未开发下游单据，该字段忽略")
        private Integer storageStatus;
        /**
         * 入库状态
         */
        @ApiModelProperty("发票状态，暂未开发下游单据，该字段忽略")
        private Integer invoiceStatus;

        public String getOrderCode() {
            return CharSequenceUtil.trim(orderCode);
        }

        public String getCreateName() {
            return CharSequenceUtil.trim(createName);
        }

        public String getSupplierCode() {
            return CharSequenceUtil.trim(supplierCode);
        }

        public String getSupplierName() {
            return CharSequenceUtil.trim(supplierName);
        }
    }

}
