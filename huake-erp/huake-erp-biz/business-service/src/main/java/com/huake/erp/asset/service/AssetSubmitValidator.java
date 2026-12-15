package com.huake.erp.asset.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.msg.AssetErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 资产单据提交校验的共用件：缺项列名的国际化解析、标准物存在性、全单分类授权并集。
 * <p>
 * 抽出来的直接原因是同一段逻辑在采购单与入库单各写了一遍，而列名那部分写死中文会在英文环境下
 * 给出「英文句子 + 中文列名」的夹生提示（{@code 94063/94054/94086/94085} 的模板本身有三件套，
 * 参数没有）。两域的<b>业务分支</b>（采购明细归属与超量、件级 SN、附件）仍留在各自 Service 里，
 * 这里只放两域完全同形、且改动时必须同步的部分。
 *
 * @author heyangyang
 * @since 2026-10-19
 */
@Slf4j
@Component
public class AssetSubmitValidator {

    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private AssetCategoryRelService categoryRelService;
    @Resource
    private AssetCategoryService assetCategoryService;

    /**
     * 缺项列名：按当前请求语言取文案，取不到回落中文。
     * 回落是必要的——{@code I18nConverter} 会把 {@code NoSuchMessageException} 吞成空串，
     * 空串进 {@code {0}} 就变成「提交前请完善单据信息：不能为空」，用户看不出缺哪一列。
     *
     * @param column 列
     * @return 当前语言下的列名
     */
    public String columnName(Column column) {
        String resolved = i18nConverter.convertConstant(column.i18nKey(), UserLocaleContextHolder.getLocale());
        return CharSequenceUtil.isBlank(resolved) ? column.fallback() : resolved;
    }

    /**
     * 全单分类并集必须在当前账号的授权可见集内（整单一次校验，不逐行查）
     *
     * @param detailIds 明细主键集合
     * @param hostType  rel 宿主类型（3 采购明细 / 4 入库明细）
     */
    public void requireCategoriesAuthorized(Collection<Long> detailIds, Integer hostType) {
        if (CollUtil.isEmpty(detailIds)) {
            return;
        }
        Map<Long, List<Long>> categoryByDetail = categoryRelService.mapCategoryIdsByHost(detailIds, hostType);
        assetCategoryService.checkCategoryAuthorized(categoryByDetail.values().stream()
                .flatMap(Collection::stream).filter(Objects::nonNull).collect(Collectors.toSet()));
    }

    /**
     * 明细行分类取值：入参带了分类就必须命中该档案挂载分类的<b>本级</b>（不展开子树，不匹配按行号拦整单），
     * 没带就回退档案的首个末级分类。
     * <p>
     * 本级判定与「资产档案归属分类校验」接口同源（{@link AssetCategoryService#isCategoryAttached}），
     * 默认值与档案放大镜、单据发起预填同源（{@link AssetCategoryService#mapFirstLeafCategory}），
     * 不会出现「前端剔完、提交又被拦」或「预填一个值、保存换一个值」的分叉。
     *
     * @param reqCategoryId       明细入参的分类id，可为空
     * @param attachedCategoryIds 该档案当前挂载的分类id集合
     * @param firstLeafCategoryId 该档案的首个末级分类id，可为空
     * @param rowNo               行号，只用于不匹配时的提示
     * @param checkAttachment     是否校本级归属：提交链路传 true，暂存链路传 false（带什么存什么，留到提交再拦）
     * @return 要落库的分类id；档案没有任何可用分类时返回 null（该行不写 rel）
     */
    public Long resolveDetailCategoryId(Long reqCategoryId, Collection<Long> attachedCategoryIds,
                                        Long firstLeafCategoryId, int rowNo, boolean checkAttachment) {
        if (ObjectUtil.isEmpty(reqCategoryId)) {
            return firstLeafCategoryId;
        }
        if (checkAttachment && !assetCategoryService.isCategoryAttached(attachedCategoryIds, reqCategoryId)) {
            throw new ServiceException(AssetErrorCode.ASSET_DETAIL_CATEGORY_MISMATCH, rowNo);
        }
        return reqCategoryId;
    }

    /**
     * 提交校验会报的缺项列名：key 落在 i18n 三件套（{@code asset.column.*}），中文是兜底文案。
     * 单独一套 key 而不是复用标签打印的 {@code label.field.*}：那边是标签上的字段标题，
     * 这边是「缺哪一列」的提示词，将来任一边改文案都不该牵动另一边
     */
    public enum Column {

        BILL_DATE("asset.column.billDate", "单据日期"),
        TOTAL_AMOUNT("asset.column.totalAmount", "订单总额"),
        ASSET_NAME("asset.column.assetName", "资产名称"),
        PREPARED("asset.column.preparedBy", "制单人"),
        RECEIVE_USER("asset.column.receiveUser", "领用人"),
        RECEIVE_DATE("asset.column.receiveDate", "领用日期"),
        RETURN_USER("asset.column.returnUser", "归还人"),
        RETURN_DATE("asset.column.returnDate", "归还日期"),
        RECEIVER("asset.column.receiver", "接收人"),
        EXEC_USER("asset.column.execUser", "执行人"),
        DISPOSE_DATE("asset.column.disposeDate", "处置日期"),
        DISPOSE_METHOD("asset.column.disposeMethod", "处置方式"),
        DISPOSE_REASON("asset.column.disposeReason", "处置原因"),
        DISPOSE_AMOUNT("asset.column.disposeAmount", "处置金额");

        private final String i18nKey;
        private final String fallback;

        Column(String i18nKey, String fallback) {
            this.i18nKey = i18nKey;
            this.fallback = fallback;
        }

        public String i18nKey() {
            return i18nKey;
        }

        public String fallback() {
            return fallback;
        }
    }
}
