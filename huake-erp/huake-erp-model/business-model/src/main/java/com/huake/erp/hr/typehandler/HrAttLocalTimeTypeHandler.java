package com.huake.erp.hr.typehandler;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;

/**
 * SQL TIME按上海本地时刻读写，Date仅作为既有接口的时间载体。
 *
 * @author lwk
 * @since 2026-10-15
 */
public class HrAttLocalTimeTypeHandler extends BaseTypeHandler<Date> {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    @Override
    public void setNonNullParameter(PreparedStatement statement, int index, Date value, JdbcType type) throws SQLException {
        LocalTime time = value instanceof java.sql.Time ? ((java.sql.Time) value).toLocalTime()
                : value.toInstant().atZone(ZONE).toLocalTime();
        statement.setObject(index, time);
    }

    @Override
    public Date getNullableResult(ResultSet result, String column) throws SQLException {
        return carrier(result.getObject(column, LocalTime.class));
    }

    @Override
    public Date getNullableResult(ResultSet result, int column) throws SQLException {
        return carrier(result.getObject(column, LocalTime.class));
    }

    @Override
    public Date getNullableResult(CallableStatement result, int column) throws SQLException {
        return carrier(result.getObject(column, LocalTime.class));
    }

    private Date carrier(LocalTime time) {
        return time == null ? null : Date.from(LocalDate.of(1970, 1, 1).atTime(time).atZone(ZONE).toInstant());
    }
}
