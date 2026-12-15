package com.huake.erp.hr.vo.resp.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 假期余额分页结果（动态列头 + 员工行分页）。
 *
 * <p>列头随行分页一起返回且空页同样返回，前端渲染表头不依赖当前页数据（PRD 3.4.13.1）。</p>
 *
 * @author lwk
 * @since 2026-09-14
 */
@Getter
@Setter
@ApiModel("假期余额分页结果")
public class HrAttBalancePageResultVo {

    /**
     * 动态列头（按假期展示顺序）
     */
    @ApiModelProperty("动态列头（按假期展示顺序）")
    private List<HrAttBalanceColumnVo> columns;

    /**
     * 员工行分页
     */
    @ApiModelProperty("员工行分页")
    private Page<HrAttBalancePageRespVo> page;
}
