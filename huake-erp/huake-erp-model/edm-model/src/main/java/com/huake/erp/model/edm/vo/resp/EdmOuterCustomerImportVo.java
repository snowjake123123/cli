package com.huake.erp.model.edm.vo.resp;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2024-07-05
 */
@Getter
@Setter
public class EdmOuterCustomerImportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -5068487735254036231L;

    @ExcelIgnore
    private Integer rowIndex;

    @ExcelProperty(value = "*联系邮箱", index = 1)
    private String email;

    @ExcelProperty(value = "客户名称（公司）", index = 2)
    private String name;


    /**
     * 跟进状态label
     */
    @ExcelProperty(value = "主联系人", index = 3)
    private String contactName;

    /**
     * 所属国家
     */
    @ApiModelProperty("所属国家 id")
    @ExcelIgnore
    private Long countryId;
    /**
     * 所属国家
     */
    @ExcelProperty(value = "国家", index = 4)
    @Size(max = 50, message = "{Size.EdmOuterCustomerImportVo.countryName}")
    private String countryName;

    /**
     * 分管人姓名
     */
    @ExcelProperty(value = "联系电话", index = 5)
    private String phone;

    /**
     * 所属省份|所在州 名称
     */
    @ExcelProperty(value = "公司网址", index = 6)
    private String website;

    /**
     * 所属省份|所在州 名称
     */
    @ExcelProperty(value = "备注", index = 7)
    @Size(max = 255, message = "{Size.EdmOuterCustomerImportVo.remarks}")
    private String remarks;

}
