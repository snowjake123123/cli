package com.huake.erp.business.service.currency;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 本位币重算表配置（GGXM-2285）。
 *
 * <p>描述一张业务表的行级本位金额重算要素：主键、金额列、业务日期表达式、组织过滤与
 * 单号列。金额列可单独指定业务日期；表名/列名均为服务端常量（见 {@link BaseCurrencyRecalcTables}），动态 SQL 仅
 * 注入这些常量，行值全部参数绑定，无外部输入拼接。</p>
 *
 * <p>约定：主表别名 t，join 的父表别名 m；日期表达式返回 NULL 的行走兜底列并计入 E-01
 * 统计（join 型明细无自身 create_time，取父表 m.create_time；无 join 的独立表取
 * t.create_time；个别两者皆无的表显式 fallbackDate 指定）；无 org_id 的明细表通过
 * joinClause 关联父表，组织过滤挂在父表列上。</p>
 *
 * @author 杨海生
 * @since 2026-10-13
 */
public class BaseCurrencyRecalcTable {

    /**
     * 业务表名。
     */
    private final String tableName;

    /**
     * 主键列（keyset 分页与行定位）。
     */
    private final String idColumn;

    /**
     * 本位金额列（全部按同一两跳汇率换算）。
     */
    private final List<String> amountColumns;

    /**
     * 本位金额列的落库小数位数，默认 6；广告费用表使用 2。
     */
    private int amountScale = 6;

    /**
     * 复合主键第二列（如 wms_store_product 的 order_id），可空。
     */
    private String secondIdColumn;

    /**
     * 业务日期 SQL 表达式（相对别名 t/m），默认 t.create_time。
     */
    private String dateExpression;

    /**
     * 日期 NULL 兜底列表达式（相对别名 t/m），可空。解析规则：显式配置优先；
     * 未配置时 join 型明细（自身普遍无 create_time 列，2026-10-14 dev1 首跑实证）取父表
     * m.create_time，独立表取 t.create_time。
     */
    private String fallbackDateExpression;

    /**
     * 金额列专属的估值日期及兜底日期；未配置列沿用表级日期。
     */
    private final Map<String, String> amountDateExpressions = new HashMap<>();
    private final Map<String, String> amountFallbackDateExpressions = new HashMap<>();

    /**
     * 附加 JOIN 子句（父表别名 m，含 ON 条件），可空。
     */
    private String joinClause;

    /**
     * 组织过滤列表达式（如 t.org_id / m.org_id），默认 t.org_id。
     */
    private String scopeColumn = "t.org_id";

    /**
     * 无 org_id 表解析真实归属组织的 SQL 表达式；仅来自服务端常量，无法归属时返回 NULL。
     */
    private String ownerOrgExpression;

    /**
     * 是否过滤 delete_flag=0，默认 true。
     */
    private boolean deletedFiltered = true;

    /**
     * 单号列（异常清单展示用），可空。
     */
    private String billCodeColumn;

    /**
     * 本位币别标识列（重算完成后整域同步写新币别，如 layer.currency），可空。
     */
    private String currencySetColumn;

    /**
     * 订单汇率对应的交易原币表达式，用于切换后同币汇率恒等为 1。
     */
    private String rateCurrencyExpression;

    /**
     * 行级过滤 SQL 条件（相对别名 t/m，服务端常量注入），用于同一张表内不同面额列需按行
     * 限定重算范围的场景（如 fms_apply_bill_relation_order 的 apply_amount 仅采购类行
     * is_pur_expense=1 为本位币面额），可空。仅作用于行选取/统计语句，不影响按主键定向
     * 回写（updateAmountColumn）与整域币别标识写入（updateCurrencyColumn）。
     */
    private String rowFilter;

    /**
     * 构建表配置。
     *
     * @param tableName      业务表名
     * @param idColumn       主键列
     * @param amountColumns  本位金额列
     */
    public BaseCurrencyRecalcTable(String tableName, String idColumn, String... amountColumns) {
        this.tableName = tableName;
        this.idColumn = idColumn;
        this.amountColumns = new ArrayList<>(Arrays.asList(amountColumns));
    }

    /**
     * 静态工厂：配置一张重算表（组织过滤 + 逻辑删除过滤为默认值）。
     *
     * @param tableName     业务表名
     * @param idColumn      主键列
     * @param amountColumns 本位金额列
     * @return 表配置
     */
    public static BaseCurrencyRecalcTable table(String tableName, String idColumn, String... amountColumns) {
        return new BaseCurrencyRecalcTable(tableName, idColumn, amountColumns);
    }

    /**
     * 配置订单及复制快照的交易币别，表达式仅由服务端常量提供。
     *
     * @param expression 原交易币别表达式
     * @return this
     */
    public BaseCurrencyRecalcTable rateCurrency(String expression) {
        this.rateCurrencyExpression = expression;
        return this;
    }

    public String getRateCurrencyExpression() {
        return rateCurrencyExpression;
    }

    /**
     * 设置金额落库小数位数，换算结果与审计使用相同精度。
     *
     * @param amountScale 金额列小数位数
     * @return this
     */
    public BaseCurrencyRecalcTable amountScale(int amountScale) {
        this.amountScale = amountScale;
        return this;
    }

    /**
     * 设置业务日期表达式。
     *
     * @param dateExpression 业务日期 SQL 表达式
     * @return this
     */
    public BaseCurrencyRecalcTable date(String dateExpression) {
        this.dateExpression = dateExpression;
        return this;
    }

    /**
     * 显式设置日期 NULL 兜底列表达式（默认按 join 型/独立表解析，见字段注释；
     * 仅无 create_time 且无父表可依的表需要显式指定，如 wms_inv_ibd/obd_record）。
     *
     * @param fallbackDateExpression 兜底列 SQL 表达式
     * @return this
     */
    public BaseCurrencyRecalcTable fallbackDate(String fallbackDateExpression) {
        this.fallbackDateExpression = fallbackDateExpression;
        return this;
    }

    /**
     * 为单个金额列指定独立业务日期，其他金额列仍沿用表级日期。
     *
     * @param amountColumn 金额列名
     * @param dateExpression 业务日期 SQL 表达式
     * @param fallbackDateExpression 日期为空时的兜底 SQL 表达式
     * @return this
     */
    public BaseCurrencyRecalcTable dateForAmount(String amountColumn, String dateExpression,
                                                 String fallbackDateExpression) {
        if (!amountColumns.contains(amountColumn)) {
            throw new IllegalArgumentException("金额列未在重算配置中登记: " + amountColumn);
        }
        amountDateExpressions.put(amountColumn, dateExpression);
        amountFallbackDateExpressions.put(amountColumn, fallbackDateExpression);
        return this;
    }

    /**
     * 设置父表 JOIN（组织过滤列同时切到父表）。
     *
     * @param joinClause JOIN 子句（父表别名 m）
     * @param scopeColumn 组织过滤列表达式（如 m.org_id）
     * @return this
     */
    public BaseCurrencyRecalcTable join(String joinClause, String scopeColumn) {
        this.joinClause = joinClause;
        this.scopeColumn = scopeColumn;
        return this;
    }

    /**
     * 设置复合主键第二列。
     *
     * @param secondIdColumn 第二主键列
     * @return this
     */
    public BaseCurrencyRecalcTable secondId(String secondIdColumn) {
        this.secondIdColumn = secondIdColumn;
        return this;
    }

    /**
     * 设置真实父记录的组织解析表达式，同时启用租户限定和归属完整性预检。
     *
     * @param ownerOrgExpression 父记录组织 SQL 表达式，不使用创建人的当前组织推断
     * @return this
     */
    public BaseCurrencyRecalcTable ownedBy(String ownerOrgExpression) {
        this.ownerOrgExpression = ownerOrgExpression;
        return this;
    }

    /**
     * 标记无 delete_flag 列。
     *
     * @return this
     */
    public BaseCurrencyRecalcTable noDeleteFlag() {
        this.deletedFiltered = false;
        return this;
    }

    /**
     * 设置单号列。
     *
     * @param billCodeColumn 单号列
     * @return this
     */
    public BaseCurrencyRecalcTable billCode(String billCodeColumn) {
        this.billCodeColumn = billCodeColumn;
        return this;
    }

    /**
     * 设置币别标识列（切换后同步写新币别）。
     *
     * @param currencySetColumn 币别标识列
     * @return this
     */
    public BaseCurrencyRecalcTable currencyColumn(String currencySetColumn) {
        this.currencySetColumn = currencySetColumn;
        return this;
    }

    /**
     * 设置行级过滤条件（限定参与重算的行，同表混合面额列拆段用）。
     *
     * @param rowFilter 行级过滤 SQL 条件（相对别名 t/m）
     * @return this
     */
    public BaseCurrencyRecalcTable rowFilter(String rowFilter) {
        this.rowFilter = rowFilter;
        return this;
    }

    public String getTableName() {
        return tableName;
    }

    public String getIdColumn() {
        return idColumn;
    }

    public List<String> getAmountColumns() {
        return amountColumns;
    }

    public int getAmountScale() {
        return amountScale;
    }

    public String getSecondIdColumn() {
        return secondIdColumn;
    }

    public String getDateExpression() {
        return dateExpression != null ? dateExpression : "t.create_time";
    }

    public String getFallbackDateExpression() {
        if (fallbackDateExpression != null) {
            return fallbackDateExpression;
        }
        return joinClause != null ? "m.create_time" : "t.create_time";
    }

    /**
     * 获取指定金额列的估值日期表达式。
     *
     * @param amountColumn 金额列名
     * @return 列级日期或表级日期表达式
     */
    public String getDateExpressionForAmount(String amountColumn) {
        return amountDateExpressions.getOrDefault(amountColumn, getDateExpression());
    }

    /**
     * 获取指定金额列的日期兜底表达式。
     *
     * @param amountColumn 金额列名
     * @return 列级日期兜底或表级日期兜底表达式
     */
    public String getFallbackDateExpressionForAmount(String amountColumn) {
        return amountFallbackDateExpressions.getOrDefault(amountColumn, getFallbackDateExpression());
    }

    /**
     * 判断金额列是否配置了独立估值日期。
     *
     * @param amountColumn 金额列名
     * @return true=存在列级日期配置
     */
    public boolean hasAmountSpecificDate(String amountColumn) {
        return amountDateExpressions.containsKey(amountColumn);
    }

    /**
     * 判断表是否存在列级估值日期配置。
     *
     * @return true=存在列级日期配置
     */
    public boolean hasAnyAmountSpecificDate() {
        return !amountDateExpressions.isEmpty();
    }

    public String getJoinClause() {
        return joinClause;
    }

    public String getScopeColumn() {
        return scopeColumn;
    }

    public String getOwnerOrgExpression() {
        return ownerOrgExpression;
    }

    public boolean isDeletedFiltered() {
        return deletedFiltered;
    }

    public String getBillCodeColumn() {
        return billCodeColumn;
    }

    public String getCurrencySetColumn() {
        return currencySetColumn;
    }

    public String getRowFilter() {
        return rowFilter;
    }
}
