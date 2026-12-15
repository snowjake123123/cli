package com.huake.erp.business.vo.req.inq;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.ExcelImageInfo;
import com.huake.erp.business.vo.req.RowIndex;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 销售询价单导入产品实体类
 *
 * @author heyangyang
 * @since 2026-01-22
 */

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(description = "销售询价单产品导入")
@ToString(callSuper = true)
public class InqSaleInquiryProductSpuImportVo extends RowIndex implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ExcelProperty(value = "产品编码", index = 0)
    @FieldName(value = "产品编码")
    private String pdCode;

    @ExcelProperty(value = "产品名称*", index = 1)
    @Size(max = 255, message = "{Size.InqSaleInquiryProductSpuImportVo.pdCnName}")
    private String pdCnName;

    @ExcelProperty(value = "产品型号", index = 2)
    @Size(max = 255, message = "{Size.InqSaleInquiryProductSpuImportVo.pdCnModel}")
    private String pdCnModel;

    @ExcelProperty(value = "产品规格", index = 3)
    @Size(max = 255, message = "{Size.InqSaleInquiryProductSpuImportVo.specsCnName}")
    private String specsCnName;

    @ExcelProperty(value = "计量单位*", index = 4)
    @Size(max = 255)
    private String meterUnitName;

    @ExcelProperty(value = "询价数量*", index = 5)
    private String pdCount;

//    @ExcelProperty(value = "客户图片", index = 6)
    private String customerImgUpload;

    // 图片字段 - 使用imageDataList存储图片信息
    @ExcelIgnore
    private ExcelImageInfo pictureData;

    @ExcelProperty(value = "销售备注", index =  6)
    @Size(max = 300, message = "{Size.InqSaleInquiryProductSpuImportVo.saleRemark}")
    private String saleRemark;

    /**
     * 询价数量合集
     */
    @ExcelIgnore
    private List<BigDecimal> pdCountList;

}