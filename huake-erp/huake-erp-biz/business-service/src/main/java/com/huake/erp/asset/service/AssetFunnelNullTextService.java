package com.huake.erp.asset.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 文本列动态漏斗的空值候选与前端回传值互转
 * <p>
 * 按名称过滤的列（供应商）没有 id 哨兵可用，SQL 两侧统一写
 * {@code ifnull(nullif(col, ''), '空')}：候选值把 null 与空串归成一条「未填写」，
 * 筛选条件也按同一个表达式比对，所以「只勾未填写」这种组合不需要额外的布尔入参。
 * 面板展示要按当前语言换成 {@link NullDefaultConstants#NULL} 的文案（中文「空」、英文 Empty），
 * 前端勾选后原样回传的正是那个文案，两个方向都必须经这里换算——
 * 拿界面上的 Empty 去比 SQL 里的字面量 '空' 恒不命中，选「未填写」会筛出零条。
 * <p>
 * 代价：名称真叫「空」的行与该哨兵分不开，这是按名称过滤换掉供货商 id 的成本。
 *
 * @author heyangyang
 * @since 2026-11-04
 */
@Service
public class AssetFunnelNullTextService {

    @Resource
    private I18nConverter i18nConverter;

    /**
     * 候选值里的空值哨兵换成当前语言文案（原地替换，返回同一个列表）
     *
     * @param candidates 漏斗候选值，可为空
     * @return 入参集合本身
     */
    public List<String> nullValueToI18n(List<String> candidates) {
        if (CollUtil.isEmpty(candidates)) {
            return candidates;
        }
        String nullText = nullText();
        for (int i = 0; i < candidates.size(); i++) {
            if (NullDefaultConstants.NULL_STR.equals(candidates.get(i))) {
                candidates.set(i, nullText);
            }
        }
        return candidates;
    }

    /**
     * 前端回传的空值文案换回 SQL 字面量；未勾选时原样返回，让 XML 的 if 判空整段不拼
     *
     * @param selected 已勾选的候选值
     * @return 可直接进 SQL 的值集合
     */
    public List<String> selectedToSqlValues(List<String> selected) {
        if (CollUtil.isEmpty(selected)) {
            return selected;
        }
        String nullText = nullText();
        return selected.stream().filter(CharSequenceUtil::isNotBlank)
                .map(item -> nullText.equals(item) ? NullDefaultConstants.NULL_STR : item)
                .distinct().toList();
    }

    /**
     * 当前语言下的「空」文案
     */
    private String nullText() {
        return i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
    }
}
