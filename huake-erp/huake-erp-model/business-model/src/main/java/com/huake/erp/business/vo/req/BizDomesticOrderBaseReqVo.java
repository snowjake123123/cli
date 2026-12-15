package com.huake.erp.business.vo.req;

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
 * 内销订单查询列表参数实体类
 *
 * @author jiangzc
 * @since 2023-03-03
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("内销订单查询列表参数实体类")
public class BizDomesticOrderBaseReqVo extends PageVO {
    private static final long serialVersionUID = 3525901299500634181L;

    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeStart;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeEnd;

    @ApiModelProperty(value = "tab", notes = "0 未完成， 1 已完成")
    private Integer tab;

    @ApiModelProperty(value = "单据日期排序标记", notes = "0:降序，1:升序")
    private Integer orderDateSortMark;

    @ApiModelProperty(value = "交货日期排序标记", notes = "0:降序，1:升序")
    private Integer deliveryDateSortMark;

    @ApiModelProperty(value = "本位币金额标记", notes = "0:降序，1:升序")
    private Integer baseCurrencyTotalOrderAmountMark;

    @ApiModelProperty(value = "单据状态", notes = "1未完成 2执行中 3已完成 4 已作废")
    private List<Integer> orderStatus;

    @ApiModelProperty(value = "制单人id")
    private List<Long> preparedByList;

    @ApiModelProperty(value = "创建人id")
    private List<Long> createIds;
    private List<Long> chargeUserIdList;

    @ApiModelProperty(hidden = true)
    private Boolean nullChargeUser;

    @ApiModelProperty(value = "协作人id")
    private List<Long> cooperationIds;

    @ApiModelProperty(value = "跟单员id")
    private List<Long> followerIds;

    @ApiModelProperty(value = "创建时间排序")
    private Integer createTimeSortMark;

    @ApiModelProperty(value = "当前操作人")
    private Long userId;

    @ApiModelProperty(value = "审核状态", notes = "0-待审核，1-审核通过，2-审核驳回，3-异常关闭，4-未提交，5-已取消")
    private List<Integer> processStatus;

    /**
     * 收款状态集合: 0 未收款 1 部分收款 2 已收款
     */
    @ApiModelProperty(value = "收款状态集合: 0 未收款 1 部分收款 2 已收款")
    private List<Integer> receiptStatuses;

    /**
     * 入库状态集合: 0 未入库 1 部分入库 2 已入库
     */
    @ApiModelProperty(value = "入库状态集合: 0 未入库 1 部分入库 2 已入库")
    private List<Integer> warehousingStatuses;

    /**
     * 出运状态集合 0 未出运 1 部分出运  2 已出运
     */
    @ApiModelProperty(value = "出运状态集合 0 未出运 1 部分出运  2 已出运")
    private List<Integer> shipmentStatuses;

    /**
     * 开票状态集合 0 未开票 1 部分开票 1 已开票
     */
    @ApiModelProperty(value = "申请开票状态集合 0 未申请 1 部分申请 2 已申请")
    private List<Integer> invoicingStatuses;

    @ApiModelProperty(value = "开票状态集合 0 未开票 1 部分开票 2 已开票")
    private List<Integer> invoicedStatuses;

    @ApiModelProperty(value = "产品类型: 0 纯赠品 1 含赠品 2 无赠品")
    private List<Integer> giftTypes;

    @ApiModelProperty("销售部门ID集")
    private List<Long> deptIds;

    @ApiModelProperty("高级搜索")
    private AdvancedSearch searchCriteria;

    /**
     * 高级搜索内部类
     *
     * @author jiangzc
     * @since 2023-03-14
     */
    @Getter
    @Setter
    @ApiModel("高级搜索内部类")
    public static class AdvancedSearch implements Serializable {
        private static final long serialVersionUID = 8315477773735805577L;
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

        @ApiModelProperty("制单人名称")
        private String preparedName;

        /**
         * 销售部门id
         */
        @ApiModelProperty(value = "销售部门")
        private Long deptId;

        /**
         * 制单人id
         */
        @ApiModelProperty(value = "制单人")
        private Long preparedId;

        @ApiModelProperty("币别")
        private String currencyType;

        @ApiModelProperty("交货日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date deliveryDate;

        @ApiModelProperty("产品编码")
        private String productCode;

        @ApiModelProperty("产品中文名称")
        private String productCnName;

        @ApiModelProperty("产品中文型号")
        private String productCnMode;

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
