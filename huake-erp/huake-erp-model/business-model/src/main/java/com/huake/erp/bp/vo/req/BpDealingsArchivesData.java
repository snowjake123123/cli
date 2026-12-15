package com.huake.erp.bp.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 服务商档案导入数据实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-05
 */
@Getter
@Setter
@ToString
public class BpDealingsArchivesData implements Serializable {
    @Serial
    private static final long serialVersionUID = -6507347641106765828L;

    @ExcelProperty("服务商编码")
    private String dealingsCode;

    @ExcelProperty("服务商名称")
    private String dealingsName;

    @ExcelProperty("服务商简称")
    private String dealingsShortName;

    /**
     * 分管人id
     */
    @ExcelIgnore
    private List<Long> chargeUserIds;

    @ExcelProperty("分管人")
    private String chargeUserCode;

    /**
     * 分类id
     */
    @ExcelIgnore
    private List<Long> categoryIds;

    @ExcelProperty("供货商分类编码")
    private String categoryCode;

    @ExcelProperty("服务商等级")
    private String levelName;

    /**
     * 创建人id
     */
    @ExcelIgnore
    private Long createBy;

    @ExcelProperty("创建人编号")
    private String createCode;

    /**
     * 创建人姓名
     */
    @ExcelIgnore
    private String createName;

    @ExcelIgnore
    private Date createTime;

    @ExcelProperty("创建日期")
    private String formatCreateTime;

    @ExcelProperty("地理区域")
    private String region;

    /**
     * 国家id
     */
    @ExcelIgnore
    private Long countryId;

    @ExcelProperty("国家")
    private String countryName;

    /**
     * 省/州id
     */
    @ExcelIgnore
    private Long provinceId;

    @ExcelProperty("省/州")
    private String provinceName;

    /**
     * 城市id
     */
    @ExcelIgnore
    private Long cityId;

    @ExcelProperty("城市")
    private String cityName;

    @ExcelProperty("经营地址")
    private String businessAddress;

    @ExcelProperty("邮政编码")
    private String postCode;

    @ExcelProperty("公司网址")
    private String dealingsWebsite;

    @ExcelProperty("法人代表")
    private String legalPerson;

    @ExcelProperty("统一社会信用代码")
    private String certificatesNo;

    @ExcelIgnore
    private Date establishDate;

    @ExcelProperty("成立日期")
    private String formatEstablishDate;

    @ExcelProperty("注册资本")
    private String registeredCapital;

    @ExcelProperty("经营范围")
    private String businessScope;
}
