package com.huake.erp.model.edm.vo.umail.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.List;

/**
 * UMail客群分页查询请求
 *
 * @author lwk
 * @since 2026-01-07
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "EdmUmailCustomerGroupPageReq", description = "UMail客群分页查询请求")
public class EdmUmailCustomerGroupPageReq extends PageVO {

    @Serial
    private static final long serialVersionUID = 2479674797502016960L;

    @ApiModelProperty("客群名称")
    private String name;

    @ApiModelProperty("类型漏斗：1静态 2动态")
    private List<Integer> typeList;

    @ApiModelProperty("1-我的 2-团队")
    private Integer userType;
    /**
     * 创建人漏斗
     */
    @ApiModelProperty(value = "创建人漏斗")
    private List<Long> createByList;
    /**
     * 共享用户漏斗
     */
    @ApiModelProperty(value = "共享用户漏斗")
    private List<Long> shareList;
    /**
     * 更新人漏斗
     */
    @ApiModelProperty(value = "更新人漏斗")
    private List<Long> updateByList;

    @ApiModelProperty("客群id列表")
    private List<Long> idList;

    @ApiModelProperty("选择的客群id")
    private List<Long> selectIds;
}
