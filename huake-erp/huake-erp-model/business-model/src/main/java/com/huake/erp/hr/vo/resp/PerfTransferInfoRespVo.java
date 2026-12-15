package com.huake.erp.hr.vo.resp;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 评估转交信息
 *
 * @author heyangyang
 * @since 2025-03-07
 */
@Getter
@Setter
@ToString
public class PerfTransferInfoRespVo implements Serializable {

    /**
     * 是否可以转交 当前人员是被考核人不允许转交
     */
    private Boolean transfer;

    /**
     * 可转交的等级
     */
    private List<Integer> transferLeave;

}
