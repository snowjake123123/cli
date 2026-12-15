package com.huake.erp.product.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 产品手册查询条件实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-24
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("产品手册查询条件实体类")
public class PdHandbookReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 7778195078923759872L;

    @ApiModelProperty("分类id")
    private Long categoryId;

    @ApiModelProperty("分类id集合")
    private List<Long> categoryIds;

    @ApiModelProperty("产品手册id集合")
    private List<Long> handbookIds;

    @ApiModelProperty("2：回收站")
    private Integer status;

    /**
     * true-当前，false-全部
     */
    @ApiModelProperty("分类筛选icon")
    private Boolean onlyMySelf = Boolean.FALSE;

    @ApiModelProperty("是否全部分类")
    private Boolean isAllCategory;

    @ApiModelProperty("排序标记；0:降序，1:升序")
    private String sortMark = "0";

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("创建人id集合")
    private List<Long> userIds;

    @ApiModelProperty("语言版本")
    private List<Integer> languageVersions;

    @ApiModelProperty("文件类型集合")
    private List<Long> fileTypeIds;

    @ApiModelProperty("当前用户id和所属部门id")
    private List<Long> deptOrUserIds;

}
