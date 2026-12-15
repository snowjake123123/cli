package com.huake.erp.hr.typehandler;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

/**
 * 既有Date属性与SQL DATE之间的上海业务日期边界，不处理真实打卡时间。
 *
 * @author lwk
 * @since 2026-10-15
 */
public class HrAttBusinessDateTypeHandler extends BaseTypeHandler<Date> {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    @Override
    public void setNonNullParameter(PreparedStatement statement, int index, Date value, JdbcType jdbcType)
            throws SQLException {
        LocalDate day = value instanceof java.sql.Date ? ((java.sql.Date) value).toLocalDate()
                : value.toInstant().atZone(ZONE).toLocalDate();
        statement.setObject(index, day, Types.DATE);
    }

    @Override
    public Date getNullableResult(ResultSet result, String column) throws SQLException {
        return atStart(result.getObject(column, LocalDate.class));
    }

    @Override
    public Date getNullableResult(ResultSet result, int column) throws SQLException {
        return atStart(result.getObject(column, LocalDate.class));
    }

    @Override
    public Date getNullableResult(CallableStatement result, int column) throws SQLException {
        return atStart(result.getObject(column, LocalDate.class));
    }

    private Date atStart(LocalDate day) {
        return day == null ? null : Date.from(day.atStartOfDay(ZONE).toInstant());
    }
}
