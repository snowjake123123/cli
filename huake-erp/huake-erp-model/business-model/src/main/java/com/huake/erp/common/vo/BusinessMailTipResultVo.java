package com.huake.erp.common.vo;

import com.google.common.collect.Sets;
import com.huake.erp.crm.vo.resp.BusinessArchiveRespVo;
import com.huake.erp.crm.vo.resp.BusinessTipRespVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * BusinessTipRespVo提示信息对象
 *
 * @author xiaokang
 * @since 2024-09-24
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "BusinessMailTipResultVo", description = "BusinessMailTipResultVo提示信息对象")
public class BusinessMailTipResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8609373877576713927L;

    @ApiModelProperty("邮件地址")
    private Set<String> mailList;

    @ApiModelProperty("提示信息")
    private Set<BusinessTipRespVo> tips = Sets.newHashSet();

    @ApiModelProperty("提示日志")
    private List<String> logs = new ArrayList<>();

    public BusinessMailTipResultVo(Set<String> mailList) {
        this.mailList = mailList;
    }

    public void addLog(String tipLog) {
        if (tipLog != null) {
            this.logs.add(tipLog);
        }
    }

    public void addTip(BusinessTipRespVo tipRespVo) {
        if (tipRespVo != null) {
            this.tips.add(tipRespVo);
        }
    }

    public void addArchiveTip(String mail, BusinessArchiveRespVo archive) {
        if (mail == null || archive == null) {
            return;
        }
        BusinessTipRespVo group = tips.stream()
                .filter(tip -> Objects.equals(mail, tip.getMail()))
                .findFirst()
                .orElseGet(() -> {
                    BusinessTipRespVo tipRespVo = new BusinessTipRespVo();
                    tipRespVo.setMail(mail);
                    tips.add(tipRespVo);
                    return tipRespVo;
                });
        group.addArchive(archive);
    }


    private static final Map<Integer, Integer> TYPE_ORDER = Map.of(
            3, 1,  // 客户
            0, 2,  // 供货商
            1, 3,  // 承运商
            2, 4   // 服务商
    );

    public void sorted() {
        if (tips.isEmpty()) {
            return;
        }

        tips = tips.stream()
                .sorted(Comparator.comparing(BusinessTipRespVo::getMail, Comparator.nullsLast(String::compareTo)))
                .peek(tip -> tip.setArchives(sortTips(tip.getArchives())))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static List<BusinessArchiveRespVo> sortTips(Collection<BusinessArchiveRespVo> source) {
        if (source == null) {
            return new ArrayList<>();
        }
        return source.stream()
                .sorted(Comparator
                        .comparing(
                                (BusinessArchiveRespVo t) -> TYPE_ORDER.getOrDefault(t.getType(), Integer.MAX_VALUE)
                        )
                        // 如果同一 type 里还要二级排序，比如 sortGroup
                        .thenComparing(BusinessArchiveRespVo::getSortGroup)
                )
                .collect(Collectors.toList());
    }

}
