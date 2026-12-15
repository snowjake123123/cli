package com.huake.erp.user.vo.resp;

import com.alibaba.excel.annotation.write.style.ColumnWidth;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * SysUserDetailVo
 *
 * @author kimi
 * @since 2024-08-23
 **/
@Getter
@Setter
@ToString
@ApiModel(value = "SysUserDetailVo", description = "SysUserDetailVo对象")
@ColumnWidth(25)
public class SysUserDetailVo {
    @ApiModelProperty("员工信息")
    private SysUserRespVo user;

    @ApiModelProperty("个人信息")
    private SysAccountRespVo account;

    @ApiModelProperty("文件信息")
    private List<BizFileRespVo> fileResp;
}
