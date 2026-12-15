package com.huake.erp.model.base.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * AI Agent 分页结果
 *
 * @param <T> 记录类型
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel(value = "AgentPageRespVo", description = "AI Agent分页结果")
public class AgentPageRespVo<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("记录")
    private List<T> list = new ArrayList<>();

    // 用 int 而非 long：全局 Jackson 把 long 序列化为字符串，分页数字需保持 JSON 数字

    @ApiModelProperty("页码")
    private int pageNum;

    @ApiModelProperty("每页条数")
    private int pageSize;

    @ApiModelProperty("总条数")
    private int total;

    @ApiModelProperty("是否还有下一页")
    private boolean hasMore;

    /**
     * 构造分页结果
     *
     * @param list     当前页记录
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @param total    总条数
     * @param <T>      记录类型
     * @return 分页结果
     */
    public static <T> AgentPageRespVo<T> of(List<T> list, long pageNum, long pageSize, long total) {
        AgentPageRespVo<T> page = new AgentPageRespVo<>();
        page.setList(list == null ? new ArrayList<>() : list);
        page.setPageNum((int) pageNum);
        page.setPageSize((int) pageSize);
        page.setTotal((int) Math.min(total, Integer.MAX_VALUE));
        page.setHasMore(pageNum * pageSize < total);
        return page;
    }
}
