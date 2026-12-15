package com.huake.erp.bp.vo.req;

import cn.hutool.core.text.CharSequenceUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 查询参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-02
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("服务商查询参数实体类")
public class BpDealingsArchivesReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 6311882194033754348L;

    @ApiModelProperty("服务商分类id")
    private Long categoryId;

    @ApiModelProperty("服务商编码")
    private String dealingsCode;

    @ApiModelProperty("服务商名称")
    private String dealingsName;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("供货商id集合")
    private List<Long> dealingsIds;

    @ApiModelProperty("分类id集合")
    private List<Long> categoryIds;

    @ApiModelProperty("档案状态")
    private Integer status;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("可查看数据的用户id")
    private Long userId;

    @ApiModelProperty("导出数据id集合")
    private List<Long> ids;

    /**
     * true-当前，false-全部
     */
    @ApiModelProperty("分类筛选icon")
    private Boolean onlyMySelf;

    public String getDealingsCode() {
        return CharSequenceUtil.trim(dealingsCode);
    }

    public String getDealingsName() {
        return CharSequenceUtil.trim(dealingsName);
    }
}
