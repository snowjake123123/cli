package com.huake.erp.crm.vo.resp;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 客户运营统计表
 *
 * @author xiaokang
 * @since 2023-08-23
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmOperationStatisticVo", description = "客户运营统计表")
@ColumnWidth(25)
public class CrmOperationStatisticVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3025020560398265993L;

    @ApiModelProperty("用户id")
    @ExcelIgnore
    private Long userId;

    @ApiModelProperty("用户姓名")
    @ExcelProperty(value = "用户姓名", order = 1)
    private String userName;

    @ApiModelProperty("新增客户数")
    @ExcelProperty(value = "新增客户数", order = 2)
    private Long newAddCustomNumber = NumberConstants.LONG_ZERO;

    @ApiModelProperty("优化客户数")
    @ExcelProperty(value = "优化客户数", order = 3)
    private Long optimizeCustomNumber = NumberConstants.LONG_ZERO;

    @ApiModelProperty("未建档客户数")
    @ExcelProperty(value = "未建档客户数", order = 4)
    private Long unArchivesCustomNumber = NumberConstants.LONG_ZERO;

    @ApiModelProperty("未建档潜客数")
    private Long undocumentedCustomer = NumberConstants.LONG_ZERO;

    @ApiModelProperty("成交客户数")
    @ExcelProperty(value = "成交客户数", order = 5)
    private Long dealCustomNumber = NumberConstants.LONG_ZERO;

    @ApiModelProperty("未成交客户数")
    @ExcelProperty(value = "未成交客户数", order = 6)
    private Long unDealCustomNumber = NumberConstants.LONG_ZERO;

    @ApiModelProperty("私海客户数")
    @ExcelProperty(value = "私海客户数", order = 7)
    private Long privateCustomNumber = NumberConstants.LONG_ZERO;

    @ApiModelProperty("公海客户数")
    @ExcelProperty(value = "公海客户数", order = 8)
    private Long publicCustomNumber = NumberConstants.LONG_ZERO;

    @ApiModelProperty("跟进客户数")
    @ExcelProperty(value = "跟进客户数")
    private Long followCustomNumber = NumberConstants.LONG_ZERO;

    @ApiModelProperty("领取客户数")
    @ExcelProperty(value = "领取客户数", order = 9)
    private Long receiveCustomNumber = NumberConstants.LONG_ZERO;

    @ApiModelProperty("释放客户数")
    @ExcelProperty(value = "释放客户数", order = 10)
    private Long releaseCustomNumber = NumberConstants.LONG_ZERO;

    @ApiModelProperty("强开客户数")
    @ExcelProperty(value = "强开客户数", order = 11)
    private Long forceCustomNumber = NumberConstants.LONG_ZERO;

    @ApiModelProperty("档案完善率")
    @ExcelProperty(value = "档案完善率", order = 12)
    private String archivesRate;

    @ApiModelProperty("邮件跟进客户数")
    @ExcelProperty(value = "邮件跟进客户数", order = 13)
    private Long mailCustomNumber = NumberConstants.LONG_ZERO;

    @ApiModelProperty("电话跟进客户数")
    @ExcelProperty(value = "电话跟进客户数", order = 14)
    private Long phoneCustomNumber = NumberConstants.LONG_ZERO;

    @ApiModelProperty("在线跟进客户数")
    @ExcelProperty(value = "在线跟进客户数", order = 15)
    private Long onlineCustomNumber = NumberConstants.LONG_ZERO;

    @ApiModelProperty("面谈跟进客户数")
    @ExcelProperty(value = "面谈跟进客户数", order = 16)
    private Long faceCustomNumber = NumberConstants.LONG_ZERO;

    @ApiModelProperty("收件数量")
    @ExcelProperty(value = "收件数量", order = 17)
    private Long receiveMailNumber = NumberConstants.LONG_ZERO;

    @ApiModelProperty("发件数量")
    @ExcelProperty(value = "发件数量", order = 18)
    private Long sendMailNumber = NumberConstants.LONG_ZERO;

    @ApiModelProperty("邮件回复率")
    @ExcelProperty(value = "邮件回复率", order = 19)
    private String mailResponseRate;

    @ApiModelProperty("营销数量")
    @ExcelProperty(value = "营销数量", order = 20)
    private Long marketingNumber = NumberConstants.LONG_ZERO;

    @ExcelIgnore
    private List<CrmOperationStatisticVo> children;

}
