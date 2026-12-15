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

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 产品列表页查询分页条件
 *
 * @author heyangyang
 * @since 2023-02-08
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "ProductPageSelVo", description = "产品列表页查询分页条件")
public class ProductPageSelVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = -312975336212081220L;

    /**
     * 产品分类
     */
    @ApiModelProperty(value = "产品分类")
    @NotNull(message = "{NotNull.ProductPageSelVo.categoryId}")
    private Long categoryId;
    
    @ApiModelProperty("是否询价单查询")
    private Boolean isInquiryQuery;
    /**
     * 产品分类集合
     */
    @ApiModelProperty(value = "产品分类集合", hidden = true)
    private List<Long> categoryIds = new ArrayList<>();

    /**
     * 产品id集合
     */
    @ApiModelProperty(value = "产品id集合", hidden = true)
    private List<Long> productIds;

    /**
     * 产品分类集合
     */
    @ApiModelProperty("图集ID")
    private Long albumId;

    @ApiModelProperty(value = "产品id")
    private Long pdId;

    @ApiModelProperty(value = "产品id", hidden = true)
    private List<Long> pdIds;

    /**
     * 产品高级搜索
     */
    @ApiModelProperty(value = "产品高级搜索")
    private AdvancedVo advanced;

    /**
     * 所属组织id
     */
    @ApiModelProperty(value = "所属组织id", hidden = true)
    private Long orgId;

    /**
     * 产品属性 在售/下架/回收站
     */
    @ApiModelProperty(value = "产品类型 0:在售 1:下架 2:回收站", hidden = true)
    private List<Integer> pdTypeList;

    /**
     * 创建时间开始
     */
    @ApiModelProperty("创建时间开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeStart;

    /**
     * 创建时间结束
     */
    @ApiModelProperty("创建时间结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeEnd;

    /**
     * 主供货商id
     */
    @ApiModelProperty("主供货商id 供采购订单使用")
    private Long mainSupplierId;

    /**
     * true-当前，false-全部
     */
//    @ApiModelProperty("分类筛选icon")
//    private Boolean onlyMySelf;

    @ApiModelProperty("是否全部")
    private Boolean isAllCategory;

    @ApiModelProperty(value = "忽略的skuId集合", hidden = true)
    private List<Long> ignoreSkuPdIds;

    @ApiModelProperty(value = "是否走分类权限", hidden = true)
    private Boolean isCategoryAuth = true;

    @ApiModelProperty(value = "供货类型：0:采购，1:生产 2：委外")
    private Integer supplierType;

    @ApiModelProperty(value = "供应商id")
    private Long supplierId;

    @ApiModelProperty(value = "是否查询下架产品")
    private Boolean queryDown;

}

/**
 * 客户分页高级查询条件
 *
 * @author heyangyang
 * @since 2022-12-02
 */
@Setter
@ApiModel(value = "AdvancedSearchVo", description = "产品高级搜索")
class AdvancedVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2337596077744292826L;

    /**
     * 产品编码
     */
    @ApiModelProperty("产品编码")
    private String pdCode;
    
    @ApiModelProperty("产品分类")
    private String categoryName;
    /**
     * 中文名称
     */
    @ApiModelProperty("中文名称")
    private String pdCnName;

    /**
     * 英文名称
     */
    @ApiModelProperty("英文名称")
    private String pdEnName;

    /**
     * 中文型号
     */
    @ApiModelProperty("中文型号")
    private String pdCnModel;

    @ApiModelProperty("中文规格")
    private String specsCnName;

    /**
     * 中文规格
     */
    @ApiModelProperty("中文规格")
    private List<String> specsCnNames;

    /**
     * 主供货商
     */
    @ApiModelProperty("主供货商")
    private String supplierName;

    public String getPdCode() {
        return CharSequenceUtil.trim(pdCode);
    }

    public String getCategoryName() {
        return CharSequenceUtil.trim(categoryName);
    }

    public String getPdCnName() {
        return CharSequenceUtil.trim(pdCnName);
    }

    public String getPdEnName() {
        return CharSequenceUtil.trim(pdEnName);
    }

    public String getPdCnModel() {
        return CharSequenceUtil.trim(pdCnModel);
    }

    public String getSpecsCnName() {
        return CharSequenceUtil.trim(specsCnName);
    }
    public List<String> getSpecsCnNames() {
        if (specsCnNames == null || specsCnNames.isEmpty()) {
            return null;
        }
        // 过滤、去首尾空格、剔除空白值
        return specsCnNames.stream()
                .map(item -> CharSequenceUtil.trim(item)) // 每个元素去空格
                .filter(item -> CharSequenceUtil.isNotBlank(item)) // 过滤空、纯空格
                .collect(Collectors.toList());
    }

    public String getSupplierName() {
        return CharSequenceUtil.trim(supplierName);
    }
}
