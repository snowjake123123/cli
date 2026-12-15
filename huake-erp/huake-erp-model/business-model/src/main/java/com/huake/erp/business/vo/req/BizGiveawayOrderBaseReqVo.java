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

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 赠品订单查询列表参数实体类
 *
 * @author jiangzc
 * @since 2023-09-18
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("赠品订单查询列表参数实体类")
public class BizGiveawayOrderBaseReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 8275271093304638287L;

    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeStart;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeEnd;

    @ApiModelProperty(value = "tab")
    private Integer tab;

    @ApiModelProperty(value = "单据日期排序标记 0:降序，1:升序")
    private Integer orderDateSortMark;

    @ApiModelProperty(value = "交货日期排序标记 0:降序，1:升序")
    private Integer deliveryDateSortMark;

    @ApiModelProperty(value = "单据状态 1未完成 2执行中 3已完成 4 已作废")
    private List<Integer> orderStatus;

    @ApiModelProperty(value = "制单人id")
    private List<Long> userIds;

    @ApiModelProperty(value = "主单类型 12内销订单 13出口订单")
    private List<Integer> sourceOrderTypes;

    @ApiModelProperty(value = "审批状态 0-待审批，1-审批通过，2-审批驳回，3-异常关闭，4-未提交，5-已取消")
    private List<Integer> flowStatus;

    /**
     * 主单收款状态集合: 0 未收款 1 部分收款 2 已收款
     */
    @ApiModelProperty(value = "主单收款状态集合: 0 未收款 1 部分收款 2 已收款")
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


    @ApiModelProperty("高级搜索")
    private AdvancedSearch searchCriteria;

    /**
     * 高级搜索内部类
     *
     * @author jiangzc
     * @since 2023-09-19
     */
    @Getter
    @Setter
    @ApiModel("赠品订单 高级搜索内部类")
    public static class AdvancedSearch implements Serializable {
        @Serial
        private static final long serialVersionUID = -5835698036065956907L;

        @ApiModelProperty("单据日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date orderDate;

        @ApiModelProperty("单据编号")
        private String orderCode;

        @ApiModelProperty("客户名称")
        private String customerName;

        @ApiModelProperty("制单人")
        private String createName;

        @ApiModelProperty("币别")
        private Long currencyTypeId;

        @ApiModelProperty("交货日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date deliveryDate;

        public String getOrderCode() {
            return CharSequenceUtil.trim(orderCode);
        }

        public String getCustomerName() {
            return CharSequenceUtil.trim(customerName);
        }

        public String getCreateName() {
            return CharSequenceUtil.trim(createName);
        }
    }
}
