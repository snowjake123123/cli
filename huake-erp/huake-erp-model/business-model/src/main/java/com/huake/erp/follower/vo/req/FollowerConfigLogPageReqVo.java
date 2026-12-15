package com.huake.erp.follower.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 跟单/制单配置修改记录分页查询
 *
 * @author system
 * @since 2026-04-15
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "FollowerConfigLogPageReqVo", description = "跟单/制单配置修改记录分页查询 VO")
public class FollowerConfigLogPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "跟单/制单配置ID")
    private Long configId;
}
