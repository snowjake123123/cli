package com.huake.erp.model.edm.vo.umail.resp;

import com.huake.erp.model.base.vo.UserIdName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 客群详情响应
 *
 * @author lwk
 * @since 2026-03-17
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCustomerGroupDetailResp", description = "客群详情响应")
public class EdmUmailCustomerGroupDetailResp implements Serializable {

    @Serial
    private static final long serialVersionUID = -4041068668125088686L;

    @ApiModelProperty("客群ID")
    private Long id;

    @ApiModelProperty("客群名称")
    private String name;

    @ApiModelProperty("类型：1静态 2动态")
    private Integer type;

    @ApiModelProperty("描述")
    private String description;

    @ApiModelProperty("动态客群筛选条件（JSON格式）")
    private String filter;

    @ApiModelProperty("邮箱数量")
    private Integer emailCount;

    @ApiModelProperty("打开数量")
    private Integer openCount;

    @ApiModelProperty("点击数量")
    private Integer clickCount;

    @ApiModelProperty("订阅数量")
    private Integer subCount;

    @ApiModelProperty("退订数量")
    private Integer unsubCount;

    @ApiModelProperty("异常数量")
    private Integer exceptionCount;

    @ApiModelProperty("活动数量")
    private Integer campaignCount;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("更新时间")
    private Date updateTime;

    @ApiModelProperty("各来源数量：1客户 2线索 3新增 4导入")
    private Map<Integer, Integer> sourceCounts;

    @ApiModelProperty("去重后总地址数")
    private Integer duplicateCount;

    @ApiModelProperty("共享用户列表")
    private List<UserIdName> shareUsers;
}
